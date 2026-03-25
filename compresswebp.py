import os
from PIL import Image

def compress_webp(root_dir, quality=60):
    print(f"[*] Starting compression in: {root_dir}")
    count = 0
    for subdir, dirs, files in os.walk(root_dir):
        for file in files:
            if file.lower().endswith(".webp"):
                filepath = os.path.join(subdir, file)
                try:
                    with Image.open(filepath) as img:
                        original_size = os.path.getsize(filepath)
                        img.save(filepath, "WEBP", quality=quality)
                        new_size = os.path.getsize(filepath)
                        reduction = (1 - new_size/original_size) * 100
                        print(f"[OK] {file} | Reduced: {reduction:.1f}%")
                        count += 1
                except Exception as e:
                    print(f"[!] Error processing {file}: {e}")
    print(f"\n[*] Task finished. {count} images compressed.")
if __name__ == "__main__":
    res_path = os.path.join(os.getcwd(), "app/src/main/res")
    if os.path.exists(res_path):
        compress_webp(res_path)
    else:
        print("[ERROR] Path app/src/main/res not found! Run script from project root.")
