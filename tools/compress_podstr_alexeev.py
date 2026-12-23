#!/usr/bin/env python3
"""Rewrite PODSTR_ALEX books as compact JSON with canonical book ids.

AAPT2 unpacks .json.gz and strips the .gz suffix, so gzip in assets does not
survive packaging. Compact JSON keeps APK smaller and matches other translations.
"""

import gzip
import json
from pathlib import Path

PODSTR_ALEX = Path("app/src/main/assets/bible/PODSTR_ALEX")

ALIASES = {
    "1samasuel": "1_samuel",
    "2samasuel": "2_samuel",
    "songofsolomon": "song_of_solomon",
}


def canonical_book_id(raw: str) -> str:
    if raw in ALIASES:
        return ALIASES[raw]
    if len(raw) >= 2 and raw[0] in "123" and raw[1] != "_" and raw[1].isalpha():
        return f"{raw[0]}_{raw[1:]}"
    return raw


def load_book(path: Path):
    if path.name.endswith(".gz"):
        with gzip.open(path, "rt", encoding="utf-8") as f:
            return json.load(f)
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def main():
    sources = sorted(PODSTR_ALEX.glob("*.json.gz")) + sorted(PODSTR_ALEX.glob("*.json"))
    written = 0
    for src in sources:
        data = load_book(src)
        book = data["book"]
        canon = canonical_book_id(book["id"])
        book["id"] = canon
        dest = PODSTR_ALEX / f"{canon}.json"
        with dest.open("w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
        written += 1
        if src.resolve() != dest.resolve():
            src.unlink()
        print(f"  {src.name} -> {dest.name}")
    print(f"Wrote {written} books")


if __name__ == "__main__":
    main()
