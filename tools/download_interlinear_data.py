#!/usr/bin/env python3
"""Download all interlinear book JSON files from sixcore-droid/interlinear-data."""

import json
import os
import urllib.request
from pathlib import Path

BOOK_FILES = [
    "genesis.json", "exodus.json", "leviticus.json", "numbers.json", "deuteronomy.json",
    "joshua.json", "judges.json", "ruth.json", "1samuel.json", "2samuel.json",
    "1kings.json", "2kings.json", "1chronicles.json", "2chronicles.json", "ezra.json",
    "nehemiah.json", "esther.json", "job.json", "psalms.json", "proverbs.json",
    "ecclesiastes.json", "songofsolomon.json", "isaiah.json", "jeremiah.json",
    "lamentations.json", "ezekiel.json", "daniel.json", "hosea.json", "joel.json",
    "amos.json", "obadiah.json", "jonah.json", "micah.json", "nahum.json",
    "habakkuk.json", "zephaniah.json", "haggai.json", "zechariah.json", "malachi.json",
    "matthew.json", "mark.json", "luke.json", "john.json", "acts.json",
    "romans.json", "1corinthians.json", "2corinthians.json", "galatians.json", "ephesians.json",
    "philippians.json", "colossians.json", "1thessalonians.json", "2thessalonians.json",
    "1timothy.json", "2timothy.json", "titus.json", "philemon.json", "hebrews.json",
    "james.json", "1peter.json", "2peter.json", "1john.json", "2john.json",
    "3john.json", "jude.json", "revelation.json",
]

BASE_URL = "https://raw.githubusercontent.com/sixcore-droid/interlinear-data/main/"
OUTPUT_DIR = Path("/tmp/alexeev_interlinear/source")


def main():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    
    print(f"Downloading {len(BOOK_FILES)} files to {OUTPUT_DIR}")
    
    success = 0
    failed = 0
    
    for i, filename in enumerate(BOOK_FILES, 1):
        url = BASE_URL + filename
        output_path = OUTPUT_DIR / filename
        
        try:
            print(f"  [{i}/{len(BOOK_FILES)}] {filename}...", end=" ")
            urllib.request.urlretrieve(url, output_path)
            size = output_path.stat().st_size
            print(f"✓ ({size / 1024 / 1024:.1f} MB)")
            success += 1
        except Exception as e:
            print(f"✗ ({e})")
            failed += 1
    
    print(f"\nDone! {success} downloaded, {failed} failed")


if __name__ == "__main__":
    main()
