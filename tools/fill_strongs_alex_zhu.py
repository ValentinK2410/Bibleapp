#!/usr/bin/env python3
"""Fill Strong's codes for Alexeev NT and repair/fill Zhuromsky interlinear JSON.

Alexeev (PODSTR_ALEX) has no Strong numbers in the source module. Greek words are
aligned monotonically against Vinokurov NT (PODSTR) after stripping diacritics
and punctuation, then canonical G#### codes are copied.

Zhuromsky (PODSTR_ZHU) already has Strong codes on most words, but a large part
of the NT was stored with Strong numbers, morphology and glosses as separate
tokens. Those verses are reconstructed first. Remaining gaps are filled only
when a Greek form maps to a single Strong code.
"""
from __future__ import annotations

import json
import re
import unicodedata
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app" / "src" / "main" / "assets"
PODSTR = ASSETS / "bible" / "PODSTR"
ALEX = ASSETS / "bible" / "PODSTR_ALEX"
ZHU = ASSETS / "bible" / "PODSTR_ZHU"

MAX_PER_STRONG = 800
GREEK_RE = re.compile(r"[\u0370-\u03FF\u1F00-\u1FFF]")
CYR_RE = re.compile(r"[А-Яа-яЁёІіѴѵЃѓ]")
STRONG_TOKEN_RE = re.compile(r"^\d{1,5}$")
MORPH_TOKEN_RE = re.compile(r"^[A-Z0-9][A-Z0-9.\-]*$")
NT_IDS = {
    "matthew", "mark", "luke", "john", "acts", "romans", "1_corinthians",
    "2_corinthians", "galatians", "ephesians", "philippians", "colossians",
    "1_thessalonians", "2_thessalonians", "1_timothy", "2_timothy", "titus",
    "philemon", "hebrews", "james", "1_peter", "2_peter", "1_john", "2_john",
    "3_john", "jude", "revelation",
}


def nfc(text: str) -> str:
    return unicodedata.normalize("NFC", text)


def normalize_strong(raw: str | None) -> str | None:
    if raw is None:
        return None
    text = str(raw).strip().upper()
    if not text or text == "NULL":
        return None
    if "+" in text:
        parts = [normalize_strong(part) for part in text.split("+")]
        parts = [part for part in parts if part]
        return "+".join(parts) if parts else None
    prefix = "G"
    if text[0] in "GH":
        prefix = text[0]
        text = text[1:]
    digits = re.sub(r"[^0-9]", "", text)
    if not digits:
        return None
    return f"{prefix}{int(digits):04d}"


def normalize_greek(text: str) -> str:
    if not text:
        return ""
    decomposed = unicodedata.normalize("NFD", text)
    letters = []
    for ch in decomposed:
        if unicodedata.category(ch) == "Mn":
            continue
        lower = ch.lower()
        if lower == "ς":
            lower = "σ"
        if "α" <= lower <= "ω" or lower in "ϊϋΐΰ":
            letters.append(lower)
    return "".join(letters)


def is_strong_token(original: str) -> bool:
    return bool(STRONG_TOKEN_RE.fullmatch((original or "").strip()))


def is_morph_token(original: str) -> bool:
    text = (original or "").strip()
    if not text or GREEK_RE.search(text) or CYR_RE.search(text):
        return False
    return bool(MORPH_TOKEN_RE.fullmatch(text))


def is_original_token(original: str) -> bool:
    text = (original or "").strip()
    if not text:
        return False
    if text in {"·", "NONE", "NONE."}:
        return True
    if GREEK_RE.search(text) or "\u0305" in text:
        return True
    return False


def verse_text(words: list[dict]) -> str:
    glosses = [w.get("r", "").strip() for w in words if w.get("r", "").strip()]
    if glosses:
        return " ".join(glosses)
    return " ".join(w.get("o", "") for w in words if w.get("o"))


def load_book(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def write_book(path: Path, data: dict) -> None:
    path.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")


def iter_verses(book: dict):
    for chapter in book["chapters"]:
        for verse in chapter["verses"]:
            yield chapter["number"], verse


def repair_zhu_words(words: list[dict]) -> tuple[list[dict], bool]:
    """Rejoin Strong/morph/gloss tokens that the importer split into words."""
    repaired: list[dict] = []
    changed = False
    i = 0
    n = len(words)
    while i < n:
        word = dict(words[i])
        original = word.get("o") or ""
        already_coded = bool(normalize_strong(word.get("s")))
        next_is_strong = i + 1 < n and is_strong_token(words[i + 1].get("o") or "")
        if already_coded or not is_original_token(original) or not next_is_strong:
            if word.get("s"):
                norm = normalize_strong(word.get("s"))
                if norm:
                    word["s"] = norm
            repaired.append(word)
            i += 1
            continue

        changed = True
        strong = normalize_strong(words[i + 1].get("o"))
        j = i + 2
        morph = word.get("m")
        if j < n and is_morph_token(words[j].get("o") or "") and not words[j].get("s"):
            morph = (words[j].get("o") or "").strip()
            j += 1
        gloss_parts: list[str] = []
        existing_gloss = (word.get("r") or "").strip()
        if existing_gloss:
            gloss_parts.append(existing_gloss)
        while j < n:
            nxt = words[j]
            nxt_o = nxt.get("o") or ""
            if nxt.get("s") or is_original_token(nxt_o) or is_strong_token(nxt_o):
                break
            if is_morph_token(nxt_o):
                break
            piece = (nxt.get("r") or nxt_o).strip()
            if piece:
                gloss_parts.append(piece)
            j += 1
        item = {"o": nfc(original), "t": word.get("t") or "", "r": " ".join(gloss_parts)}
        if strong:
            item["s"] = strong
        if morph:
            item["m"] = morph
        repaired.append(item)
        i = j
    return repaired, changed


def align_indices(src_keys: list[str], dst_keys: list[str]) -> list[int | None]:
    """Monotonic alignment: dst index -> src index, only for equal Greek keys."""
    n, m = len(src_keys), len(dst_keys)
    match, gap = 2, -1
    dp = [[0] * (m + 1) for _ in range(n + 1)]
    bt = [[0] * (m + 1) for _ in range(n + 1)]  # 0 diag, 1 up, 2 left
    for i in range(1, n + 1):
        dp[i][0] = i * gap
        bt[i][0] = 1
    for j in range(1, m + 1):
        dp[0][j] = j * gap
        bt[0][j] = 2
    for i in range(1, n + 1):
        for j in range(1, m + 1):
            same = bool(src_keys[i - 1]) and src_keys[i - 1] == dst_keys[j - 1]
            diag = dp[i - 1][j - 1] + (match if same else -1)
            up = dp[i - 1][j] + gap
            left = dp[i][j - 1] + gap
            best = diag
            direction = 0
            if up > best:
                best, direction = up, 1
            if left > best:
                best, direction = left, 2
            dp[i][j] = best
            bt[i][j] = direction
    mapping: list[int | None] = [None] * m
    i, j = n, m
    while i > 0 or j > 0:
        direction = bt[i][j]
        if i > 0 and j > 0 and direction == 0:
            if src_keys[i - 1] and src_keys[i - 1] == dst_keys[j - 1]:
                mapping[j - 1] = i - 1
            i -= 1
            j -= 1
        elif i > 0 and (j == 0 or direction == 1):
            i -= 1
        else:
            j -= 1
    return mapping


def unique_form_lexicon(books: list[dict]) -> dict[str, str]:
    counts: dict[str, Counter] = defaultdict(Counter)
    for data in books:
        for _, verse in iter_verses(data["book"]):
            for word in verse.get("words") or []:
                key = normalize_greek(word.get("o") or "")
                code = normalize_strong(word.get("s"))
                if key and code:
                    counts[key][code] += 1
    unique = {}
    for key, counter in counts.items():
        if len(counter) == 1:
            unique[key] = next(iter(counter))
    return unique


def fill_from_alignment(target_words: list[dict], source_words: list[dict]) -> int:
    src_keys = [normalize_greek(w.get("o") or "") for w in source_words]
    dst_keys = [normalize_greek(w.get("o") or "") for w in target_words]
    mapping = align_indices(src_keys, dst_keys)
    filled = 0
    for dst_i, src_i in enumerate(mapping):
        if src_i is None:
            continue
        if normalize_strong(target_words[dst_i].get("s")):
            continue
        code = normalize_strong(source_words[src_i].get("s"))
        if not code:
            continue
        target_words[dst_i]["s"] = code
        filled += 1
    return filled


def fill_from_lexicon(words: list[dict], lexicon: dict[str, str]) -> int:
    filled = 0
    for word in words:
        if normalize_strong(word.get("s")):
            continue
        key = normalize_greek(word.get("o") or "")
        code = lexicon.get(key)
        if not code:
            continue
        word["s"] = code
        filled += 1
    return filled


def coverage(folder: Path) -> tuple[int, int]:
    total = with_s = 0
    for path in folder.glob("*.json"):
        data = load_book(path)
        for _, verse in iter_verses(data["book"]):
            for word in verse.get("words") or []:
                total += 1
                if normalize_strong(word.get("s")):
                    with_s += 1
    return with_s, total


def build_concordance(folder: Path, out: Path) -> None:
    concordance: dict[str, list] = defaultdict(list)
    for path in sorted(folder.glob("*.json")):
        data = load_book(path)
        book_id = data["book"]["id"]
        for chapter in data["book"]["chapters"]:
            for verse in chapter["verses"]:
                seen = set()
                for word in verse.get("words") or []:
                    codes = []
                    raw = normalize_strong(word.get("s"))
                    if not raw:
                        continue
                    codes = raw.split("+")
                    for code in codes:
                        if code in seen:
                            continue
                        seen.add(code)
                        bucket = concordance[code]
                        if len(bucket) >= MAX_PER_STRONG:
                            continue
                        bucket.append({"b": book_id, "c": chapter["number"], "v": verse["number"]})
    out.write_text(json.dumps(dict(concordance), ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"concordance {out.name}: {len(concordance)} keys, {out.stat().st_size} bytes")


def fill_alexeev() -> None:
    vin_books = []
    filled_align = filled_lex = 0
    alex_books_data = []
    for path in sorted(ALEX.glob("*.json")):
        alex = load_book(path)
        book_id = alex["book"]["id"]
        vin_path = PODSTR / f"{book_id}.json"
        if not vin_path.exists():
            print("VIN missing for", book_id)
            continue
        vin = load_book(vin_path)
        vin_books.append(vin)
        vin_verses = {(c, v["number"]): v for c, v in iter_verses(vin["book"])}
        for chapter_num, verse in iter_verses(alex["book"]):
            source = vin_verses.get((chapter_num, verse["number"]))
            words = verse.get("words") or []
            if source:
                filled_align += fill_from_alignment(words, source.get("words") or [])
            verse["words"] = words
        alex_books_data.append((path, alex))
    lexicon = unique_form_lexicon(vin_books)
    for path, alex in alex_books_data:
        for _, verse in iter_verses(alex["book"]):
            filled_lex += fill_from_lexicon(verse.get("words") or [], lexicon)
        write_book(path, alex)
    with_s, total = coverage(ALEX)
    print(
        f"ALEX filled align={filled_align} lex={filled_lex} "
        f"coverage={with_s}/{total} ({(100 * with_s / total) if total else 0:.2f}%)"
    )


def fill_zhuromsky() -> None:
    repaired_verses = 0
    filled_align = filled_lex = 0
    vin_nt = []
    zhu_books = []
    for path in sorted(ZHU.glob("*.json")):
        data = load_book(path)
        book_id = data["book"]["id"]
        for _, verse in iter_verses(data["book"]):
            words, changed = repair_zhu_words(verse.get("words") or [])
            if changed:
                repaired_verses += 1
                verse["words"] = words
                verse["text"] = verse_text(words)
            else:
                for word in verse.get("words") or []:
                    norm = normalize_strong(word.get("s"))
                    if norm:
                        word["s"] = norm
        zhu_books.append((path, data))
        vin_path = PODSTR / f"{book_id}.json"
        if book_id in NT_IDS and vin_path.exists():
            vin_nt.append(load_book(vin_path))

    # Align remaining NT gaps against Vinokurov after repair.
    vin_by_id = {data["book"]["id"]: data for data in vin_nt}
    for path, data in zhu_books:
        book_id = data["book"]["id"]
        vin = vin_by_id.get(book_id)
        if not vin:
            continue
        vin_verses = {(c, v["number"]): v for c, v in iter_verses(vin["book"])}
        for chapter_num, verse in iter_verses(data["book"]):
            source = vin_verses.get((chapter_num, verse["number"]))
            if not source:
                continue
            filled_align += fill_from_alignment(verse.get("words") or [], source.get("words") or [])

    lexicon = unique_form_lexicon([data for _, data in zhu_books] + vin_nt)
    for path, data in zhu_books:
        for _, verse in iter_verses(data["book"]):
            filled_lex += fill_from_lexicon(verse.get("words") or [], lexicon)
        write_book(path, data)

    with_s, total = coverage(ZHU)
    print(
        f"ZHU repaired_verses={repaired_verses} filled align={filled_align} lex={filled_lex} "
        f"coverage={with_s}/{total} ({(100 * with_s / total) if total else 0:.2f}%)"
    )


def main() -> None:
    fill_alexeev()
    fill_zhuromsky()
    build_concordance(ALEX, ASSETS / "strongs_concordance_podstr_alexeev.json")
    build_concordance(ZHU, ASSETS / "strongs_concordance_podstr_zhuromsky.json")


if __name__ == "__main__":
    main()
