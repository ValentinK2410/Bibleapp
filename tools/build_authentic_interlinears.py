#!/usr/bin/env python3
"""Build compact interlinear JSON from authentic source modules.

Sources (downloaded separately, not committed):
- Alexeev NT: BibleQuote module NT_Russian_INTL (ph4 / bqt.narod.ru), attributed to A. A. Alexeev
- Vinokurov: MyBible VinH-ru+ (Hebrew OT) and VinG-ru+ (Greek NT) from bible.in.ua, Dec 2026
- Zhuromsky: MyBible IGRBr+ from mb.igr.bible
"""

from __future__ import annotations

import json
import re
import sqlite3
import unicodedata
from collections import defaultdict
from pathlib import Path

ROOT = Path("/agent/repos/Bibleapp")
ASSETS = ROOT / "app/src/main/assets"
SRC = Path("/tmp/interlinear_src")

CANON = [
    ("genesis", "Бытие", 10),
    ("exodus", "Исход", 20),
    ("leviticus", "Левит", 30),
    ("numbers", "Числа", 40),
    ("deuteronomy", "Второзаконие", 50),
    ("joshua", "Иисус Навин", 60),
    ("judges", "Судьи", 70),
    ("ruth", "Руфь", 80),
    ("1_samuel", "1-я Царств", 90),
    ("2_samuel", "2-я Царств", 100),
    ("1_kings", "3-я Царств", 110),
    ("2_kings", "4-я Царств", 120),
    ("1_chronicles", "1-я Паралипоменон", 130),
    ("2_chronicles", "2-я Паралипоменон", 140),
    ("ezra", "Ездра", 150),
    ("nehemiah", "Неемия", 160),
    ("esther", "Есфирь", 190),
    ("job", "Иов", 220),
    ("psalms", "Псалтирь", 230),
    ("proverbs", "Притчи", 240),
    ("ecclesiastes", "Екклесиаст", 250),
    ("song_of_solomon", "Песня Песней", 260),
    ("isaiah", "Исаия", 290),
    ("jeremiah", "Иеремия", 300),
    ("lamentations", "Плач Иеремии", 310),
    ("ezekiel", "Иезекииль", 330),
    ("daniel", "Даниил", 340),
    ("hosea", "Осия", 350),
    ("joel", "Иоиль", 360),
    ("amos", "Амос", 370),
    ("obadiah", "Авдий", 380),
    ("jonah", "Иона", 390),
    ("micah", "Михей", 400),
    ("nahum", "Наум", 410),
    ("habakkuk", "Аввакум", 420),
    ("zephaniah", "Софония", 430),
    ("haggai", "Аггей", 440),
    ("zechariah", "Захария", 450),
    ("malachi", "Малахия", 460),
    ("matthew", "От Матфея", 470),
    ("mark", "От Марка", 480),
    ("luke", "От Луки", 490),
    ("john", "От Иоанна", 500),
    ("acts", "Деяния", 510),
    ("james", "Иакова", 660),
    ("1_peter", "1-е Петра", 670),
    ("2_peter", "2-е Петра", 680),
    ("1_john", "1-е Иоанна", 690),
    ("2_john", "2-е Иоанна", 700),
    ("3_john", "3-е Иоанна", 710),
    ("jude", "Иуды", 720),
    ("romans", "Римлянам", 520),
    ("1_corinthians", "1-е Коринфянам", 530),
    ("2_corinthians", "2-е Коринфянам", 540),
    ("galatians", "Галатам", 550),
    ("ephesians", "Ефесянам", 560),
    ("philippians", "Филиппийцам", 570),
    ("colossians", "Колоссянам", 580),
    ("1_thessalonians", "1-е Фессалоникийцам", 590),
    ("2_thessalonians", "2-е Фессалоникийцам", 600),
    ("1_timothy", "1-е Тимофею", 610),
    ("2_timothy", "2-е Тимофею", 620),
    ("titus", "Титу", 630),
    ("philemon", "Филимону", 640),
    ("hebrews", "Евреям", 650),
    ("revelation", "Откровение", 730),
]
BY_NUM = {num: (bid, name) for bid, name, num in CANON}
NT_IDS = {bid for bid, _, num in CANON if num >= 470}
OT_IDS = {bid for bid, _, num in CANON if num < 470}

ALEX_FILES = {
    "matthew": "01.htm",
    "mark": "02.htm",
    "luke": "03.htm",
    "john": "04.htm",
    "acts": "05.htm",
    "romans": "06.htm",
    "1_corinthians": "07.htm",
    "2_corinthians": "08.htm",
    "galatians": "09.htm",
    "ephesians": "10.htm",
    "philippians": "11.htm",
    "colossians": "12.htm",
    "1_thessalonians": "13.htm",
    "2_thessalonians": "14.htm",
    "1_timothy": "15.htm",
    "2_timothy": "16.htm",
    "titus": "17.htm",
    "philemon": "18.htm",
    "hebrews": "19.htm",
    "james": "20.htm",
    "1_peter": "21.htm",
    "2_peter": "22.htm",
    "1_john": "23.htm",
    "2_john": "24.htm",
    "3_john": "25.htm",
    "jude": "26.htm",
    "revelation": "27.htm",
}

MAX_PER_STRONG = 800
CYR = re.compile(r"[А-Яа-яЁё]")


def nfc(s: str) -> str:
    return unicodedata.normalize("NFC", s)


def write_book(folder: Path, translation: str, book_id: str, name: str, chapters: list) -> None:
    folder.mkdir(parents=True, exist_ok=True)
    payload = {
        "translation": translation,
        "book": {"id": book_id, "name": name, "chapters": chapters},
    }
    path = folder / f"{book_id}.json"
    path.write_text(json.dumps(payload, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")


def verse_text(words: list[dict]) -> str:
    glosses = [w["r"].strip() for w in words if w.get("r", "").strip()]
    if glosses:
        return " ".join(glosses)
    return " ".join(w["o"] for w in words if w.get("o"))


def normalize_strong(raw: str | None, hebrew: bool) -> str | None:
    if not raw:
        return None
    s = raw.strip()
    if not s or s.lower() == "null":
        return None
    if "+" in s:
        parts = [normalize_strong(p, hebrew) for p in s.split("+")]
        parts = [p for p in parts if p]
        return "+".join(parts) if parts else None
    prefix = None
    if s[0] in "HhGg":
        prefix = s[0].upper()
        s = s[1:]
    digits = re.sub(r"[^0-9]", "", s)
    if not digits:
        return None
    num = int(digits)
    if prefix is None:
        prefix = "H" if hebrew else "G"
    return f"{prefix}{num:04d}"


def build_concordance(folder: Path, out: Path) -> None:
    concordance: dict[str, list] = defaultdict(list)
    for path in sorted(folder.glob("*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        book_id = data["book"]["id"]
        for chapter in data["book"]["chapters"]:
            for verse in chapter["verses"]:
                seen = set()
                for word in verse.get("words") or []:
                    strong = word.get("s")
                    if not strong or strong in seen:
                        continue
                    seen.add(strong)
                    bucket = concordance[strong]
                    if len(bucket) >= MAX_PER_STRONG:
                        continue
                    bucket.append({"b": book_id, "c": chapter["number"], "v": verse["number"]})
    out.write_text(json.dumps(dict(concordance), ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"concordance {out.name}: {len(concordance)} keys, {out.stat().st_size} bytes")


# --- MyBible ---

def parse_mybible_verse(text: str, hebrew: bool) -> list[dict]:
    cleaned = re.sub(r"<f>.*?</f>", "", text, flags=re.S)
    cleaned = cleaned.replace("<pb/>", " ").replace("<pb>", " ")
    words = []
    i = 0
    n = len(cleaned)

    def skip_space(pos: int) -> int:
        while pos < n and cleaned[pos].isspace():
            pos += 1
        return pos

    def read_tag(pos: int, tag: str) -> tuple[str | None, int]:
        open_tag = f"<{tag}>"
        close_tag = f"</{tag}>"
        if not cleaned.startswith(open_tag, pos):
            return None, pos
        end = cleaned.find(close_tag, pos + len(open_tag))
        if end < 0:
            return None, pos
        return cleaned[pos + len(open_tag) : end], end + len(close_tag)

    while i < n:
        i = skip_space(i)
        if i >= n:
            break
        if cleaned[i] == "<":
            # Skip footnotes, headings and other markup that is not a word.
            end = cleaned.find(">", i)
            i = n if end < 0 else end + 1
            continue
        j = i
        while j < n and cleaned[j] != "<" and not cleaned[j].isspace():
            j += 1
        orig = cleaned[i:j].strip()
        i = j
        strong = morph = None
        gloss = ""
        while True:
            i = skip_space(i)
            val, ni = read_tag(i, "S")
            if val is not None:
                strong = val
                i = ni
                continue
            val, ni = read_tag(i, "m")
            if val is not None:
                morph = val
                i = ni
                continue
            val, ni = read_tag(i, "n")
            if val is not None:
                gloss = re.sub(r"\s+", " ", val).strip()
                i = ni
                continue
            # Punctuation may sit between the Strong tag and the gloss: Ἀβραάμ<S>11</S>. <n>…
            if i < n and cleaned[i] in ".,;·:!?…":
                k = i
                while k < n and cleaned[k] in ".,;·:!?…":
                    k += 1
                orig += cleaned[i:k]
                i = k
                continue
            break
        if not orig:
            continue
        item = {"o": nfc(orig), "t": "", "r": gloss}
        norm = normalize_strong(strong, hebrew)
        if norm:
            item["s"] = norm
        if morph:
            item["m"] = morph.strip()
        words.append(item)
    return words


def load_mybible_book(con: sqlite3.Connection, book_num: int, hebrew: bool) -> list:
    rows = con.execute(
        "SELECT chapter, verse, text FROM verses WHERE book_number=? ORDER BY chapter, verse",
        (book_num,),
    ).fetchall()
    chapters: dict[int, list] = {}
    for chapter, verse, text in rows:
        words = parse_mybible_verse(text or "", hebrew)
        chapters.setdefault(int(chapter), []).append(
            {"number": int(verse), "text": verse_text(words), "words": words}
        )
    return [{"number": ch, "verses": chapters[ch]} for ch in sorted(chapters)]


def build_vinokurov() -> None:
    out = ASSETS / "bible" / "PODSTR"
    if out.exists():
        for p in out.glob("*"):
            p.unlink()
    h = sqlite3.connect(SRC / "vinH" / "VinH-ru+.SQLite3")
    g = sqlite3.connect(SRC / "vinG" / "VinG-ru+.SQLite3")
    written = []
    for book_id, name, num in CANON:
        hebrew = num < 470
        con = h if hebrew else g
        chapters = load_mybible_book(con, num, hebrew)
        if not chapters:
            print("VIN missing", book_id)
            continue
        write_book(out, "PODSTR", book_id, name, chapters)
        written.append(book_id)
        print(f"VIN {book_id}: {len(chapters)} ch")
    h.close()
    g.close()
    build_concordance(out, ASSETS / "strongs_concordance_podstr.json")
    print("Vinokurov books", len(written))


def build_zhuromsky() -> None:
    out = ASSETS / "bible" / "PODSTR_ZHU"
    if out.exists():
        for p in out.glob("*"):
            p.unlink()
    con = sqlite3.connect(SRC / "igrb" / ".SQLite3")
    written = []
    for book_id, name, num in CANON:
        chapters = load_mybible_book(con, num, hebrew=False)
        chapters = [
            {"number": ch["number"], "verses": [v for v in ch["verses"] if v.get("words")]}
            for ch in chapters
        ]
        chapters = [ch for ch in chapters if ch["verses"]]
        if not chapters:
            print("ZHU missing", book_id)
            continue
        write_book(out, "PODSTR_ZHU", book_id, name, chapters)
        written.append(book_id)
        print(f"ZHU {book_id}: {len(chapters)} ch")
    con.close()
    build_concordance(out, ASSETS / "strongs_concordance_podstr_zhuromsky.json")
    print("Zhuromsky books", len(written))


# --- Alexeev BibleQuote ---

def parse_alex_file(path: Path) -> dict[int, dict[int, list[tuple[str, str]]]]:
    text = path.read_bytes().decode("cp1251")
    chapters_raw = [p for p in re.split(r"<hr>", text) if p.strip()]
    out: dict[int, dict[int, list[tuple[str, str]]]] = {}
    for idx, body in enumerate(chapters_raw, start=1):
        verses = {}
        for m in re.finditer(r"<p>(\d+)\s+(.*?)(?=<p>\d+\s+|\Z)", body, re.S):
            raw = re.sub(r"\s+", " ", m.group(2)).strip()
            # restore double-space splits from original by using the raw slice more carefully
            verses[int(m.group(1))] = None  # placeholder, filled below
        # reparse with original spacing
        for m in re.finditer(r"<p>(\d+)\s+(.*?)(?=<p>\d+\s+|\Z)", body, re.S):
            chunk_src = m.group(2).replace("\r", " ").replace("\n", " ")
            chunks = re.split(r" {2,}", chunk_src.strip())
            words = []
            for ch in chunks:
                ch = ch.strip()
                if not ch:
                    continue
                mm = CYR.search(ch)
                if mm:
                    greek = ch[: mm.start()].strip().strip("@#")
                    gloss = ch[mm.start() :].strip().replace("@", "").replace("#", "")
                else:
                    greek, gloss = ch.strip("@#"), ""
                if greek in {"V", "~"} and not gloss:
                    continue
                if greek or gloss:
                    words.append((greek, gloss))
            verses[int(m.group(1))] = words
        out[idx] = verses
    return out


GREEK_LETTERS = {
    "a": "α", "b": "β", "g": "γ", "d": "δ", "e": "ε", "z": "ζ", "h": "η", "q": "θ",
    "i": "ι", "k": "κ", "l": "λ", "m": "μ", "n": "ν", "x": "ξ", "o": "ο", "p": "π",
    "r": "ρ", "s": "σ", "j": "ς", "t": "τ", "u": "υ", "f": "φ", "c": "χ", "y": "ψ", "w": "ω",
    "A": "Α", "B": "Β", "G": "Γ", "D": "Δ", "E": "Ε", "Z": "Ζ", "H": "Η", "Q": "Θ",
    "I": "Ι", "K": "Κ", "L": "Λ", "M": "Μ", "N": "Ν", "X": "Ξ", "O": "Ο", "P": "Π",
    "R": "Ρ", "S": "Σ", "T": "Τ", "U": "Υ", "F": "Φ", "C": "Χ", "Y": "Ψ", "W": "Ω",
}
GREEK_MARKS = {
    ",": "\u0301",  # acute
    ".": "\u0300",  # grave
    "/": "\u0342",  # circumflex
    "=": "\u0342",
    "`": "\u0314",  # rough breathing
    "[": "\u0314",
    "]": "\u0314\u0300",  # rough + grave, e.g. ἣν
    "v": "\u0313",  # smooth breathing
    ";": "\u0313",
    "|": "\u0345",  # iota subscript
    "<": "\u0308",  # diaeresis
    ">": "\u0308",
}
GREEK_PUNCT = {"(": ",", ")": ".", ":": "·"}


def decode_greek(token: str, mapping: dict[str, str] | None = None) -> str:
    if not token:
        return token
    out: list[str] = []
    i = 0
    pending = ""
    while i < len(token):
        ch = token[i]
        if ch in "V~" and i + 1 < len(token) and token[i + 1] in GREEK_LETTERS:
            pending = "\u0313" if ch == "V" else "\u0314"
            i += 1
            continue
        if ch == "V" and out:
            # Elision: ἀφV → ἀφ’
            out.append("’")
            i += 1
            continue
        if ch in GREEK_LETTERS:
            marks = pending
            pending = ""
            j = i + 1
            while j < len(token) and token[j] in GREEK_MARKS:
                marks += GREEK_MARKS[token[j]]
                j += 1
            out.append(nfc(GREEK_LETTERS[ch] + marks))
            i = j
            continue
        if ch in GREEK_PUNCT:
            out.append(GREEK_PUNCT[ch])
            i += 1
            continue
        out.append(ch)
        i += 1
    return "".join(out)


def build_alexeev() -> None:
    src = SRC / "alexeev" / "extracted" / "NT_Russian_INTL"
    alex_books = {}
    for book_id, fname in ALEX_FILES.items():
        alex_books[book_id] = parse_alex_file(src / fname)
    mapping = None

    out = ASSETS / "bible" / "PODSTR_ALEX"
    if out.exists():
        for p in out.glob("*"):
            p.unlink()
    unmapped = 0
    total = 0
    names = {bid: name for bid, name, _ in CANON}
    for book_id, chapters in alex_books.items():
        chapter_list = []
        for ch in sorted(chapters):
            verses = []
            for vs in sorted(chapters[ch]):
                words = []
                for greek, gloss in chapters[ch][vs]:
                    total += 1
                    decoded = decode_greek(greek)
                    if greek and re.search(r"[A-Za-z]", decoded):
                        unmapped += 1
                    words.append({"o": decoded, "t": "", "r": gloss})
                verses.append({"number": vs, "text": verse_text(words), "words": words})
            chapter_list.append({"number": ch, "verses": verses})
        write_book(out, "PODSTR_ALEX", book_id, names[book_id], chapter_list)
        print(f"ALEX {book_id}: {len(chapter_list)} ch")
    print(f"Alexeev words {total}, unmapped latin tokens {unmapped}")
    # No Strong numbers in the source module.
    (ASSETS / "strongs_concordance_podstr_alexeev.json").write_text("{}", encoding="utf-8")


def main() -> None:
    build_vinokurov()
    build_zhuromsky()
    build_alexeev()


if __name__ == "__main__":
    main()
