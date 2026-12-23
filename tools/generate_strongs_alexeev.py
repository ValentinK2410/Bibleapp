#!/usr/bin/env python3
"""
Generate strongs_concordance_podstr_alexeev.json from PODSTR_ALEX data.
Format: { "H0121": [{"b": "genesis", "c": 1, "v": 1}, ...], ... }
На один номер не больше MAX_PER_STRONG вхождений — иначе индекс раздувается
и загрузка при тапе по слову может дать OOM.
"""

import gzip
import json
from pathlib import Path
from collections import defaultdict

PODSTR_ALEX_DIR = Path("app/src/main/assets/bible/PODSTR_ALEX")
MAX_PER_STRONG = 800

NT_BOOKS = {
    "matthew", "mark", "luke", "john", "acts", "romans", "1_corinthians", "2_corinthians",
    "galatians", "ephesians", "philippians", "colossians", "1_thessalonians",
    "2_thessalonians", "1_timothy", "2_timothy", "titus", "philemon", "hebrews",
    "james", "1_peter", "2_peter", "1_john", "2_john", "3_john", "jude", "revelation",
}


def load_book(path: Path):
    if path.name.endswith(".json.gz"):
        with gzip.open(path, "rt", encoding="utf-8") as f:
            return json.load(f)
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def iter_book_files():
    files = sorted(PODSTR_ALEX_DIR.glob("*.json")) + sorted(PODSTR_ALEX_DIR.glob("*.json.gz"))
    seen = set()
    for path in files:
        stem = path.name.replace(".json.gz", "").replace(".json", "")
        if stem in seen:
            continue
        seen.add(stem)
        yield path


def main():
    concordance = defaultdict(list)

    for json_file in iter_book_files():
        data = load_book(json_file)
        book_id = data["book"]["id"]
        print(f"Processing {book_id}...")

        for chapter in data["book"]["chapters"]:
            ch_num = chapter["number"]
            for verse in chapter["verses"]:
                v_num = verse["number"]
                for word in verse.get("words", []):
                    strong = word.get("s")
                    if not strong:
                        continue
                    strong_normalized = normalize_strong(str(strong), book_id)
                    if not strong_normalized:
                        continue
                    lst = concordance[strong_normalized]
                    if len(lst) >= MAX_PER_STRONG:
                        continue
                    lst.append({"b": book_id, "c": ch_num, "v": v_num})

    output_path = Path("app/src/main/assets/strongs_concordance_podstr_alexeev.json")
    with output_path.open("w", encoding="utf-8") as f:
        json.dump(dict(concordance), f, ensure_ascii=False, separators=(",", ":"))

    print(f"\nDone! {len(concordance)} unique Strong's numbers")
    print(f"Output: {output_path}")
    h_count = sum(1 for k in concordance if k.startswith("H"))
    g_count = sum(1 for k in concordance if k.startswith("G"))
    print(f"  Hebrew (H): {h_count}")
    print(f"  Greek (G): {g_count}")


def normalize_strong(s, book_id):
    """Normalize Strong's number: H123 -> H0123, 972 -> G0972 (NT)"""
    if not s:
        return None

    if "+" in s:
        parts = s.split("+")
        normalized = []
        for part in parts:
            n = normalize_strong(part.strip(), book_id)
            if n:
                normalized.append(n)
        return "+".join(normalized) if normalized else None

    if s[0].upper() == "H":
        try:
            num = int(s[1:])
            return f"H{num:04d}"
        except ValueError:
            return s
    elif s[0].upper() == "G":
        try:
            num = int(s[1:])
            return f"G{num:04d}"
        except ValueError:
            return s
    elif s.isdigit():
        num = int(s)
        if book_id in NT_BOOKS:
            return f"G{num:04d}"
        return f"H{num:04d}"
    return s


if __name__ == "__main__":
    main()
