#!/usr/bin/env python3
"""Gzip-compress all PODSTR_ALEX JSON files to reduce APK size."""

import gzip
import shutil
from pathlib import Path

PODSTR_ALEX = Path("app/src/main/assets/bible/PODSTR_ALEX")

def main():
    total_orig = 0
    total_gz = 0
    count = 0

    for json_file in sorted(PODSTR_ALEX.glob("*.json")):
        orig_size = json_file.stat().st_size
        total_orig += orig_size
        
        gz_file = Path(str(json_file) + ".gz")
        with open(json_file, 'rb') as f_in:
            with gzip.open(gz_file, 'wb', compresslevel=9) as f_out:
                shutil.copyfileobj(f_in, f_out)
        
        gz_size = gz_file.stat().st_size
        total_gz += gz_size
        count += 1
        
        ratio = (1 - gz_size / orig_size) * 100
        print(f"  {json_file.name}: {orig_size/1024/1024:.1f}MB -> {gz_size/1024/1024:.1f}MB ({ratio:.0f}% smaller)")

    print(f"\nTotal: {total_orig/1024/1024:.1f}MB -> {total_gz/1024/1024:.1f}MB ({(1-total_gz/total_orig)*100:.0f}% smaller)")
    print(f"Files: {count}")

if __name__ == "__main__":
    main()
