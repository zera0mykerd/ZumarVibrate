import socket
import threading
import signal
import sys
import time

class ZumarServer:
    def __init__(self, host='0.0.0.0', port=8080):
        self.host = host
        self.port = port
        self.server_socket = None
        self.clients = []
        self.clients_lock = threading.Lock()
        self.running = True
    def start(self):
        signal.signal(signal.SIGINT, self._shutdown_handler)
        try:
            self.server_socket = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
            self.server_socket.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            self.server_socket.setsockopt(socket.SOL_SOCKET, socket.SO_KEEPALIVE, 1)
            try:
                self.server_socket.bind((self.host, self.port))
            except PermissionError:
                print(f"[FATAL] Permission denied on port {self.port}.")
                return
            self.server_socket.listen(50)
            self.server_socket.settimeout(1.0)
            print(f"[*] SERVER ACTIVE on {self.host}:{self.port}")
            print("[*] Awaiting connections. Press CTRL+C to stop.")
            while self.running:
                try:
                    conn, addr = self.server_socket.accept()
                    thread = threading.Thread(target=self._handle_client, args=(conn, addr))
                    thread.daemon = True
                    thread.start()
                except socket.timeout:
                    continue
                except Exception as e:
                    if self.running:
                        print(f"[!] Accept error: {e}")
        except Exception as e:
            print(f"[FATAL] Startup error: {e}")
        finally:
            self._cleanup()
    def _broadcast(self, message, sender_address):
        with self.clients_lock:
            if not self.clients:
                return
            msg_text = message.decode(errors='ignore').strip()
            print(f"[BROADCAST] Propagating: '{msg_text}' to {len(self.clients)} clients")
            for client in self.clients[:]:
                try:
                    client.sendall(message)
                except:
                    self._remove_client(client)
    def _handle_client(self, conn, addr):
        print(f"[+] Device connected: {addr}")
        conn.settimeout(None)
        with self.clients_lock:
            if conn not in self.clients:
                self.clients.append(conn)
        try:
            while self.running:
                data = conn.recv(1024)
                if not data:
                    break
                self._broadcast(data, addr)
        except (ConnectionResetError, ConnectionAbortedError):
            pass
        except Exception as e:
            print(f"[!] Client error {addr}: {e}")
        finally:
            self._remove_client(conn)
            print(f"[-] Link removed: {addr}")
    def _remove_client(self, conn):
        with self.clients_lock:
            if conn in self.clients:
                try:
                    conn.close()
                except:
                    pass
                self.clients.remove(conn)
    def _cleanup(self):
        if not self.running: return
        print("\n[*] Shutting down system...")
        self.running = False
        with self.clients_lock:
            for conn in self.clients:
                try:
                    conn.close()
                except:
                    pass
            self.clients.clear()
        if self.server_socket:
            self.server_socket.close()
        print("[*] Resources released. Server offline.")
    def _shutdown_handler(self, sig, frame):
        self._cleanup()
        sys.exit(0)
if __name__ == "__main__":
    server = ZumarServer()
    server.start()
