#!/usr/bin/env python3
"""
Generate strongs_concordance_podstr_alexeev.json from PODSTR_ALEX data.
Format: { "H0121": [{"b": "genesis", "c": 1, "v": 1}, ...], ... }
"""

import json
import os
from pathlib import Path
from collections import defaultdict

PODSTR_ALEX_DIR = Path("app/src/main/assets/bible/PODSTR_ALEX")


def main():
    concordance = defaultdict(list)
    
    # Process each book
    for json_file in sorted(PODSTR_ALEX_DIR.glob("*.json")):
        book_id = json_file.stem
        print(f"Processing {book_id}...")
        
        with open(json_file, 'r', encoding='utf-8') as f:
            data = json.load(f)
        
        chapters = data['book']['chapters']
        
        for chapter in chapters:
            ch_num = chapter['number']
            for verse in chapter['verses']:
                v_num = verse['number']
                for word in verse.get('words', []):
                    strong = word.get('s')
                    if strong:
                        # Normalize strong's number: H123 -> H0123
                        strong_normalized = normalize_strong(strong, book_id)
                        entry = {
                            "b": book_id,
                            "c": ch_num,
                            "v": v_num,
                        }
                        concordance[strong_normalized].append(entry)
    
    # Sort entries for each strong's number
    for strong_num in concordance:
        concordance[strong_num].sort(key=lambda x: (x['c'], x['v']))
    
    # Write output
    output_path = Path("app/src/main/assets/strongs_concordance_podstr_alexeev.json")
    with open(output_path, 'w', encoding='utf-8') as f:
        json.dump(dict(concordance), f, ensure_ascii=False, indent=2)
    
    print(f"\nDone! {len(concordance)} unique Strong's numbers")
    print(f"Output: {output_path}")
    
    # Stats
    h_count = sum(1 for k in concordance if k.startswith('H'))
    g_count = sum(1 for k in concordance if k.startswith('G'))
    print(f"  Hebrew (H): {h_count}")
    print(f"  Greek (G): {g_count}")


def normalize_strong(s, book_id):
    """Normalize Strong's number: H123 -> H0123, 972 -> G0972 (NT)"""
    if not s:
        return None
    
    # Handle composite Strong's (e.g., "1417+3461")
    if '+' in s:
        parts = s.split('+')
        normalized = []
        for part in parts:
            n = normalize_strong(part.strip(), book_id)
            if n:
                normalized.append(n)
        return '+'.join(normalized)
    
    # Check if starts with H or G prefix
    if s[0].upper() == 'H':
        try:
            num = int(s[1:])
            return f"H{num:04d}"
        except ValueError:
            return s
    elif s[0].upper() == 'G':
        try:
            num = int(s[1:])
            return f"G{num:04d}"
        except ValueError:
            return s
    else:
        # NT Strong's numbers have no prefix — just digits
        # NT books: matthew, mark, luke, john, acts, romans...
        nt_books = {'matthew', 'mark', 'luke', 'john', 'acts', 'romans', '1corinthians', '2corinthians',
                    'galatians', 'ephesians', 'philippians', 'colossians', '1thessalonians',
                    '2thessalonians', '1timothy', '2timothy', 'titus', 'philemon', 'hebrews',
                    'james', '1peter', '2peter', '1john', '2john', '3john', 'jude', 'revelation'}
        if s.isdigit():
            num = int(s)
            if book_id in nt_books:
                return f"G{num:04d}"
            else:
                return f"H{num:04d}"
        else:
            return s


if __name__ == "__main__":
    main()
