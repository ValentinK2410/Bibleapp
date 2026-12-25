#!/usr/bin/env python3
"""Таймкоды на начало каждого стиха для книг Ветхого Завета.

Тот же приём, что для Нового Завета в align_ru_fa_timemarks.py и
align_greek_timemarks.py: принудительное выравнивание MMS_FA. Метка ставится
чуть раньше первой буквы стиха. Аудио в репозиторий не кладётся.

Дорожки, для которых есть озвучка Ветхого Завета:
  SYN  Синодальный, диктор Бондаренко, bible.by (syn-bondarenko)
  NRT  Новый русский, bible.by (new-russian)
  RBO  РБО, bible.by (rbo-orgin)
  BTI  Кулаковых, bible.by (bti-prozorovsky)
  WEB  английский WordProject (читает KJV), wordpocket.org
  HEB  иврит Mechon Mamre; в комплект пишется как дорожка GRK перевода PODSTR,
       потому что подстрочник ищет файл align-книга-GRK-глава

Нет озвучки Ветхого Завета: греческий (greek-nt), Ефимов (syn-efimov).
Козлов и «Свет на Востоке» читают тот же Синодальный текст другим голосом;
как и в Новом Завете, комплект один — по Бондаренко.

Псалтирь. Синодальный, РБО и Кулаковых: нумерация Септуагинты, файл главы N
читает псалом N. Надписание, где оно есть в тексте, — стих 1, диктор читает
его в начале. WEB и KJV: еврейская нумерация (псалом 23 — «Господь пастырь»),
надписание в стих не входит, его забирает пауза перед первым стихом.
Новый русский: диктор тоже объявляет синодальный номер, но в assets с 40-й
главы текст часто уже другой псалом. Такие главы пропускаются, а не
размечаются наугад. Псалом 151 есть только в Синодальном тексте, файла нет.

  python3 tools/align_ot_timemarks.py genesis
  python3 tools/align_ot_timemarks.py psalms --chapters 1-75 --tracks SYN,WEB
  python3 tools/align_ot_timemarks.py --spot genesis SYN 1 22
"""

from __future__ import annotations

import fcntl
import json
import os
import re
import subprocess
import sys
import threading
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import align_greek_timemarks as grk  # noqa: E402
import align_john_timemarks as base  # noqa: E402
import align_ru_fa_timemarks as ru  # noqa: E402

ROOT = base.ROOT
ASSETS = base.ASSETS
OUT = base.OUT
DOCS = base.DOCS
FILES_DIR = base.FILES_DIR
WORK = Path(os.environ.get("OT_ALIGN_DIR", "/tmp/ot-align"))
AUDIO = WORK / "audio"
KJV_URL = "https://raw.githubusercontent.com/thiagobodruk/bible/master/json/en_kjv.json"
UPDATED_AT = 1796256000000
UA = base.UA

# bookId -> (номер в сетке канона и у WordProject для ВЗ, индекс в KJV-json,
# заголовок, префикс файла Mechon Mamre, число глав протестантского канона)
BOOKS = {
    "genesis": (1, 0, "Бытие", "01", 50),
    "exodus": (2, 1, "Исход", "02", 40),
    "leviticus": (3, 2, "Левит", "03", 27),
    "numbers": (4, 3, "Числа", "04", 36),
    "deuteronomy": (5, 4, "Второзаконие", "05", 34),
    "joshua": (6, 5, "Иисус Навин", "06", 24),
    "judges": (7, 6, "Судьи", "07", 21),
    "ruth": (8, 7, "Руфь", "29", 4),
    "1_samuel": (9, 8, "1-я Царств", "08a", 31),
    "2_samuel": (10, 9, "2-я Царств", "08b", 24),
    "1_kings": (11, 10, "3-я Царств", "09a", 22),
    "2_kings": (12, 11, "4-я Царств", "09b", 25),
    "1_chronicles": (13, 12, "1-я Паралипоменон", "25a", 29),
    "2_chronicles": (14, 13, "2-я Паралипоменон", "25b", 36),
    "ezra": (15, 14, "Ездра", "35a", 10),
    "nehemiah": (16, 15, "Неемия", "35b", 13),
    "esther": (17, 16, "Есфирь", "33", 10),
    "job": (18, 17, "Иов", "27", 42),
    "psalms": (19, 18, "Псалтирь", "26", 150),
    "proverbs": (20, 19, "Притчи", "28", 31),
    "ecclesiastes": (21, 20, "Екклесиаст", "31", 12),
    "song_of_solomon": (22, 21, "Песнь Песней", "30", 8),
    "isaiah": (23, 22, "Исаия", "10", 66),
    "jeremiah": (24, 23, "Иеремия", "11", 52),
    "lamentations": (25, 24, "Плач Иеремии", "32", 5),
    "ezekiel": (26, 25, "Иезекииль", "12", 48),
    "daniel": (27, 26, "Даниил", "34", 12),
    "hosea": (28, 27, "Осия", "13", 14),
    "joel": (29, 28, "Иоиль", "14", 3),
    "amos": (30, 29, "Амос", "15", 9),
    "obadiah": (31, 30, "Авдий", "16", 1),
    "jonah": (32, 31, "Иона", "17", 4),
    "micah": (33, 32, "Михей", "18", 7),
    "nahum": (34, 33, "Наум", "19", 3),
    "habakkuk": (35, 34, "Аввакум", "20", 3),
    "zephaniah": (36, 35, "Софония", "21", 3),
    "haggai": (37, 36, "Аггей", "22", 2),
    "zechariah": (38, 37, "Захария", "23", 14),
    "malachi": (39, 38, "Малахия", "24", 4),
}

# code, narratorId, папка bible.by или "" для особого URL, подпись
TRACKS = [
    ("SYN", "bondarenko", "syn-bondarenko", "Синодальный · Бондаренко"),
    ("NRT", "new-russian", "new-russian", "Новый русский"),
    ("RBO", "rbo", "rbo-orgin", "РБО"),
    ("BTI", "bti", "bti-prozorovsky", "Кулаковых"),
    ("WEB", "web", "", "WEB (англ.)"),
    ("HEB", "hebrew-ot", "", "Иврит"),
]

# Подстрочник ВЗ слушает иврит, а файл комплекта ищется как GRK.
HEB_FILE_TRACK = "GRK"
HEB_TRANSLATION = "PODSTR"

NIQQUD = re.compile(r"[\u0591-\u05c7]")
# В конце Псалтири Нового русского в текст стиха попал скрипт страницы и «Примечания».
TAIL_JUNK = re.compile(r"\s*(?:\(function\(\)|Примечания к тексту).*$", re.DOTALL)
HEBREW_LETTER = {
    "א": "a", "ב": "b", "ג": "g", "ד": "d", "ה": "h", "ו": "v", "ז": "z",
    "ח": "h", "ט": "t", "י": "y", "כ": "k", "ך": "k", "ל": "l", "מ": "m",
    "ם": "m", "נ": "n", "ן": "n", "ס": "s", "ע": "a", "פ": "p", "ף": "p",
    "צ": "ts", "ץ": "ts", "ק": "q", "ר": "r", "ש": "sh", "ת": "t",
}
# Глава есть в тексте, но файл озвучки читает не её: короче и без части стихов.
# Исход 6 РБО на bible.by — около 103 с и обрывается на стихе 9, родословия нет.
SKIP_AUDIO = {
    ("RBO", "exodus", 6),
}

# Стихи есть в тексте, но диктор их не читает.
# Синодальный Иисус Навин 24:34–36 — добавка Септуагинты. Бондаренко
# заканчивает на 24:33, как еврейский и английский текст.
UNREAD_VERSES = {
    ("SYN", "joshua", 24): {34, 35, 36},
}

CONTENT_STOP = set(
    """и в во на не ни что он она они его ее её их к ко с со а но то это как по
    из у о об же бы ли да за от до для при или я ты мы вы мне тебя господа
    господь господу псалом давида дирижеру хора наставление потомков мотив
    аллилуйя хвалите славьте""".split()
)


def parse_chapters(spec: str | None) -> set[int] | None:
    if not spec:
        return None
    out: set[int] = set()
    for part in spec.split(","):
        part = part.strip()
        if not part:
            continue
        if "-" in part:
            left, right = part.split("-", 1)
            out.update(range(int(left), int(right) + 1))
        else:
            out.add(int(part))
    return out


def download(url: str, dest: Path, referer: str) -> bool:
    """bible.by отдаёт файл только с Sec-Fetch-Site: same-origin, без этого — 403."""
    if dest.exists() and dest.stat().st_size > 1024:
        return True
    dest.parent.mkdir(parents=True, exist_ok=True)
    tmp = dest.with_suffix(".part")
    cmd = [
        "curl", "-fsSL", "--retry", "6", "--retry-all-errors", "--retry-delay", "2",
        "--connect-timeout", "20", "--speed-limit", "1500", "--speed-time", "30",
        "--max-time", "300", "-A", UA,
        "-H", "Sec-Fetch-Site: same-origin",
        "-H", "Sec-Fetch-Mode: no-cors",
        "-H", "Sec-Fetch-Dest: audio",
        "-H", "Accept: */*",
        "-o", str(tmp), url,
    ]
    if referer and "bible.by" not in url:
        cmd[1:1] = ["-e", referer]
    try:
        subprocess.check_call(cmd, stdout=subprocess.DEVNULL)
    except subprocess.CalledProcessError:
        tmp.unlink(missing_ok=True)
        return False
    if not tmp.exists() or tmp.stat().st_size < 1024:
        tmp.unlink(missing_ok=True)
        return False
    tmp.replace(dest)
    return True


def audio_url(track: tuple, book_num: int, chapter: int) -> tuple[str, str]:
    code, _narrator, folder, _label = track
    if code == "WEB":
        return (
            f"https://www.wordpocket.org/bibles/app/audio/1/{book_num}/{chapter}.mp3",
            "https://www.wordpocket.org/",
        )
    if code == "HEB":
        prefix = {"genesis": "01", "psalms": "26", "isaiah": "10"}
        # book id is resolved by the caller via the path; prefix passed in folder field? 
        # We pass the book id separately. See hebrew_url.
        raise RuntimeError("hebrew url")
    return (
        f"https://bible.by/i/php/audio-stream.php?audio={folder}&book={book_num}&chapter={chapter}",
        "https://bible.by/",
    )


def hebrew_url(book_id: str, chapter: int) -> str:
    prefix = BOOKS[book_id][3]
    if book_id == "psalms":
        if chapter <= 99:
            body = f"{chapter:02d}"
        elif chapter == 150:
            body = "f0"
        else:
            idx = chapter - 100
            body = f"{chr(ord('a') + idx // 10)}{idx % 10}"
    else:
        body = f"{chapter:02d}"
    return f"https://www.mechon-mamre.org/mp3/t{prefix}{body}.mp3"


def load_chapters(code: str, book_id: str) -> dict[int, list[dict]]:
    path = ASSETS / "bible" / ("PODSTR" if code == "HEB" else code) / f"{book_id}.json"
    data = json.loads(path.read_text(encoding="utf-8"))
    chapters: dict[int, list[dict]] = {}
    for chapter in data["book"]["chapters"]:
        verses = []
        for verse in chapter["verses"]:
            if code == "HEB":
                words = verse.get("words") or []
                text = " ".join(word.get("o", "") for word in words).strip()
                if not text:
                    text = verse.get("text") or ""
            else:
                text = TAIL_JUNK.sub("", verse.get("text") or "").strip()
            verses.append({"number": int(verse["number"]), "text": text})
        chapters[int(chapter["number"])] = verses
    return chapters


def load_kjv() -> list | None:
    dest = WORK / "en_kjv.json"
    try:
        if not dest.exists():
            dest.parent.mkdir(parents=True, exist_ok=True)
            subprocess.check_call(
                ["curl", "-fsSL", "--max-time", "60", "-o", str(dest), KJV_URL],
                stdout=subprocess.DEVNULL,
            )
        return json.loads(dest.read_text(encoding="utf-8-sig"))
    except Exception as exc:
        print(f"KJV unavailable ({exc}); WEB text only", flush=True)
        return None


def kjv_verses(kjv, book_index: int, chapter: int) -> list[dict] | None:
    try:
        raw = kjv[book_index]["chapters"][chapter - 1]
    except (IndexError, KeyError, TypeError):
        return None
    return [
        {"number": i, "text": re.sub(r"[{}\[\]]", "", text)}
        for i, text in enumerate(raw, start=1)
    ]


def romanize_en(text: str) -> list[str]:
    return re.findall(r"[a-z']+", text.lower())


def romanize_he(text: str) -> list[str]:
    out = []
    for token in text.split():
        raw = NIQQUD.sub("", token)
        roman = "".join(HEBREW_LETTER.get(ch, "") for ch in raw)
        if roman:
            out.append(roman)
    return out


def content_sig(verses: list[dict]) -> set[str]:
    words = []
    for verse in verses:
        text = verse["text"].lower().replace("ё", "е")
        text = re.sub(r"[^a-zа-я0-9 ]", " ", text)
        for word in text.split():
            if len(word) > 3 and word not in CONTENT_STOP:
                words.append(word)
            if len(words) >= 50:
                return set(words)
    return set(words)


def nrt_psalm_matches_audio(nrt: dict[int, list[dict]], syn: dict[int, list[dict]]) -> set[int]:
    """Главы, где текст Нового русского — тот же псалом, что читает диктор.

    Диктор объявляет синодальный номер. С 40-й главы в assets текст часто
    сдвинут на другой псалом; такую главу нельзя размечать по этому аудио.
    """
    syn_sig = {num: content_sig(verses) for num, verses in syn.items()}
    good = set()
    for num, verses in nrt.items():
        own_words = content_sig(verses)
        if not own_words or num not in syn_sig:
            continue
        own = len(own_words & syn_sig[num]) / len(own_words)
        best_num, best = max(
            ((other, len(own_words & words) / len(own_words)) for other, words in syn_sig.items()),
            key=lambda item: item[1],
        )
        if best_num == num or own >= 0.22:
            good.add(num)
    return good


def alignment_verses(code: str, book_id: str, chapter: int, verses: list[dict], kjv) -> tuple[list[dict], list[dict], str]:
    """Текст для выравнивания и стихи, которым нужна метка.

    Возвращает (spoken_for_align, verses_to_emit, text_label).
    Лишний стих KJV остаётся в выравнивании, но метку не получает.
    Стихи WEB сверх KJV ставятся сразу за последним прочитанным.
    """
    if code == "WEB" and kjv is not None:
        book_index = BOOKS[book_id][1]
        kjv_chapter = kjv_verses(kjv, book_index, chapter)
        if kjv_chapter and len(kjv_chapter) == len(verses):
            return kjv_chapter, verses, "KJV"
        if kjv_chapter and len(kjv_chapter) > len(verses):
            return kjv_chapter, verses, "KJV+extra"
        if kjv_chapter and len(kjv_chapter) < len(verses):
            return kjv_chapter, verses, "KJV+tail"
    label = "HE" if code == "HEB" else code
    spoken = [verse for verse in verses if not ru.MISSING.match(verse["text"]) and verse["text"].strip()]
    return spoken, verses, label


def romanizer_for(code: str):
    if code == "WEB":
        return romanize_en
    if code == "HEB":
        return romanize_he
    return ru.romanize


def build_cues(emit: list[dict], starts: dict[int, float], length: float, spoken_numbers: set[int]) -> list[dict]:
    cues = []
    last = -1.0
    for verse in emit:
        number = verse["number"]
        if number in starts and number in spoken_numbers:
            moment = max(0.0, starts[number] - 0.08)
        elif number in starts:
            moment = max(0.0, starts[number] - 0.08)
        else:
            moment = max(last, 0.0)
        if cues and moment < last + 0.2:
            moment = last + 0.2
        moment = min(moment, max(length - 0.05, 0.0))
        cues.append({"timeMs": int(round(moment * 1000)), "verseStart": number})
        last = moment
    return cues


def file_track(code: str) -> str:
    return HEB_FILE_TRACK if code == "HEB" else code


def translation_code(code: str) -> str:
    return HEB_TRANSLATION if code == "HEB" else code


def write_project(book_id: str, book_num: int, title: str, code: str, narrator: str, label: str, chapter: int, cues: list[dict]) -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    DOCS.mkdir(parents=True, exist_ok=True)
    track = file_track(code)
    trans = translation_code(code)
    audio_name = f"{book_num:02d}_{chapter:02d}.mp3"
    project_id = f"align-{book_id}-{track}-{chapter:02d}"
    project = {
        "id": project_id,
        "translationCode": trans,
        "bookId": book_id,
        "chapter": chapter,
        "title": f"{title} {chapter} · {label}",
        "audioFilePath": f"{FILES_DIR}/bible_audio/{narrator}/{audio_name}",
        "updatedAt": UPDATED_AT,
        "cues": [
            {"timeMs": cue["timeMs"], "verseStart": cue["verseStart"], "attachments": []}
            for cue in cues
        ],
    }
    (OUT / f"{project_id}.json").write_text(
        json.dumps(project, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    portable = {
        "id": f"gh_{trans.lower()}_{book_id}_{chapter}",
        "translationCode": trans,
        "bookId": book_id,
        "chapter": chapter,
        "title": project["title"],
        "narratorId": narrator,
        "audioFileName": audio_name,
        "cues": [{"timeMs": cue["timeMs"], "verseStart": cue["verseStart"]} for cue in cues],
    }
    (DOCS / f"{trans.lower()}_{book_id}_{chapter}.json").write_text(
        json.dumps(portable, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )


def log_stat(row: dict) -> None:
    path = WORK / "stats.jsonl"
    path.parent.mkdir(parents=True, exist_ok=True)
    line = json.dumps(row, ensure_ascii=False) + "\n"
    with open(path, "a", encoding="utf-8") as fh:
        fcntl.flock(fh, fcntl.LOCK_EX)
        fh.write(line)
        fh.flush()
        fcntl.flock(fh, fcntl.LOCK_UN)


class Prefetch:
    def __init__(self):
        self.thread: threading.Thread | None = None
        self.ok = False

    def start(self, url: str, dest: Path, referer: str) -> None:
        def run() -> None:
            self.ok = download(url, dest, referer)

        self.thread = threading.Thread(target=run, daemon=True)
        self.thread.start()

    def wait(self) -> bool:
        if self.thread is not None:
            self.thread.join()
        return self.ok


def align_in_halves(fa, dest: Path, verses: list[dict], romanize, length: float):
    """Если букв больше, чем кадров звука, выравниваем главу двумя половинами."""
    if len(verses) < 2:
        raise RuntimeError("ctc split needs two verses")

    def weight(group: list[dict]) -> int:
        return sum(len("".join(romanize(verse["text"]))) for verse in group) or 1

    mid = max(1, len(verses) // 2)
    left, right = verses[:mid], verses[mid:]
    cut = length * weight(left) / (weight(left) + weight(right))
    cut = min(max(cut, 1.0), max(length - 1.0, 1.0))
    left_path = dest.with_suffix(".left.wav")
    right_path = dest.with_suffix(".right.wav")
    subprocess.check_call(
        ["ffmpeg", "-y", "-v", "error", "-i", str(dest), "-t", f"{cut:.3f}", "-ac", "1", "-ar", "16000", str(left_path)],
        stdout=subprocess.DEVNULL,
    )
    subprocess.check_call(
        ["ffmpeg", "-y", "-v", "error", "-ss", f"{cut:.3f}", "-i", str(dest), "-ac", "1", "-ar", "16000", str(right_path)],
        stdout=subprocess.DEVNULL,
    )
    try:
        first, conf_left = grk.forced_align(fa, left_path, left, romanize=romanize)
        second, conf_right = grk.forced_align(fa, right_path, right, romanize=romanize)
    finally:
        left_path.unlink(missing_ok=True)
        right_path.unlink(missing_ok=True)
    starts = dict(first)
    confidence = dict(conf_left)
    for number, moment in second.items():
        starts[number] = moment + cut
        confidence[number] = conf_right[number]
    return starts, confidence


def align_chapter(fa, code: str, dest: Path, align_verses: list[dict], emit: list[dict], text_label: str, length: float):
    romanize = romanizer_for(code)
    try:
        starts, confidence = grk.forced_align(fa, dest, align_verses, romanize=romanize)
    except RuntimeError as exc:
        if "too long for CTC" not in str(exc):
            raise
        starts, confidence = align_in_halves(fa, dest, align_verses, romanize, length)
    spoken_numbers = {verse["number"] for verse in align_verses}
    # Если KJV длиннее WEB, лишние номера не попадают в emit.
    # Если KJV короче, хвост WEB не имеет starts и встаёт следом.
    if text_label == "KJV+tail":
        spoken_numbers = {verse["number"] for verse in align_verses}
    cues = build_cues(emit, starts, length, spoken_numbers)
    conf_values = [confidence[verse["number"]] for verse in emit if verse["number"] in confidence]
    mean = sum(conf_values) / max(len(conf_values), 1)
    weak = [verse["number"] for verse in emit if confidence.get(verse["number"], 0) < grk.CONFIDENT]
    return cues, mean, weak


def main() -> None:
    args = sys.argv[1:]
    force = "--force" in args
    spot = "--spot" in args
    args = [arg for arg in args if arg not in {"--force", "--spot"}]
    chapters_only = None
    tracks_only = None
    books = []
    i = 0
    while i < len(args):
        arg = args[i]
        if arg == "--chapters":
            chapters_only = parse_chapters(args[i + 1])
            i += 2
            continue
        if arg == "--tracks":
            tracks_only = {part.strip().upper() for part in args[i + 1].split(",") if part.strip()}
            i += 2
            continue
        books.append(arg)
        i += 1
    if not books:
        books = ["genesis", "psalms", "isaiah"]
    unknown = [book for book in books if book not in BOOKS]
    if unknown:
        raise SystemExit(f"unknown books: {unknown}")
    if spot:
        spot_check(books, tracks_only, chapters_only)
        return

    import torch

    torch.set_num_threads(int(os.environ.get("ALIGN_THREADS", "2")))
    print("loading MMS_FA", flush=True)
    fa = grk.load_fa()
    kjv = load_kjv()
    texts = {}
    for book_id in books:
        for code, _narrator, _folder, _label in TRACKS:
            if tracks_only and code not in tracks_only:
                continue
            if code == "HEB" and book_id == "psalms":
                continue
            texts[(code, book_id)] = load_chapters(code, book_id)
    nrt_ok = None
    if ("NRT", "psalms") in texts and ("SYN", "psalms") in texts:
        nrt_ok = nrt_psalm_matches_audio(texts[("NRT", "psalms")], texts[("SYN", "psalms")])
        print(f"NRT psalms matching audio: {len(nrt_ok)}", flush=True)
    elif ("NRT", "psalms") in texts:
        syn = load_chapters("SYN", "psalms")
        nrt_ok = nrt_psalm_matches_audio(texts[("NRT", "psalms")], syn)
        print(f"NRT psalms matching audio: {len(nrt_ok)}", flush=True)

    for book_id in books:
        book_num, _kjv_index, title, _prefix, chapter_count = BOOKS[book_id]
        for track in TRACKS:
            code, narrator, _folder, label = track
            if tracks_only and code not in tracks_only:
                continue
            if code == "HEB" and book_id == "psalms":
                print("HEB psalms: skip, подстрочник не в еврейской нумерации", flush=True)
                log_stat({"book": book_id, "code": code, "skip": "podstr-psalm-numbering"})
                continue
            chapters = texts.get((code, book_id))
            if chapters is None:
                continue
            missing = [n for n in range(1, chapter_count + 1) if n not in chapters]
            if missing:
                print(f"{code} {book_id}: нет текста для глав {missing}", flush=True)
                for chapter in missing:
                    log_stat({"book": book_id, "code": code, "chapter": chapter, "skip": "no-text"})
            numbers = sorted(chapters)
            jobs = []
            for chapter in numbers:
                if chapters_only and chapter not in chapters_only:
                    continue
                if (code, book_id, chapter) in SKIP_AUDIO:
                    target = OUT / f"align-{book_id}-{file_track(code)}-{chapter:02d}.json"
                    target.unlink(missing_ok=True)
                    doc = DOCS / f"{translation_code(code).lower()}_{book_id}_{chapter}.json"
                    doc.unlink(missing_ok=True)
                    row = {"book": book_id, "code": code, "chapter": chapter, "skip": "audio-not-this-chapter"}
                    log_stat(row)
                    print(f"{code} {book_id} {chapter}: skip, озвучка не эта глава", flush=True)
                    continue
                if book_id == "psalms" and code == "NRT" and nrt_ok is not None and chapter not in nrt_ok:
                    row = {"book": book_id, "code": code, "chapter": chapter, "skip": "text-not-this-psalm"}
                    log_stat(row)
                    print(f"{code} {book_id} {chapter}: skip, текст не тот псалом", flush=True)
                    continue
                target = OUT / f"align-{book_id}-{file_track(code)}-{chapter:02d}.json"
                if target.exists() and not force:
                    print(f"{code} {book_id} {chapter}: already done", flush=True)
                    continue
                jobs.append(chapter)
            prefetch = Prefetch()
            for index, chapter in enumerate(jobs):
                if code == "HEB":
                    url, referer = hebrew_url(book_id, chapter), "https://www.mechon-mamre.org/"
                else:
                    url, referer = audio_url(track, book_num, chapter)
                dest = AUDIO / narrator / f"{book_num:02d}_{chapter:02d}.mp3"
                started = time.time()
                if index == 0:
                    ok = download(url, dest, referer)
                else:
                    ok = prefetch.wait()
                if index + 1 < len(jobs):
                    nxt = jobs[index + 1]
                    if code == "HEB":
                        nurl, nref = hebrew_url(book_id, nxt), "https://www.mechon-mamre.org/"
                    else:
                        nurl, nref = audio_url(track, book_num, nxt)
                    ndest = AUDIO / narrator / f"{book_num:02d}_{nxt:02d}.mp3"
                    prefetch = Prefetch()
                    prefetch.start(nurl, ndest, nref)
                if not ok:
                    row = {"book": book_id, "code": code, "chapter": chapter, "skip": "no-audio"}
                    log_stat(row)
                    print(f"{code} {book_id} {chapter}: no audio", flush=True)
                    continue
                length = base.duration_sec(dest)
                if length < 1:
                    row = {"book": book_id, "code": code, "chapter": chapter, "skip": "short-audio"}
                    log_stat(row)
                    print(f"{code} {book_id} {chapter}: short audio", flush=True)
                    continue
                verses = chapters[chapter]
                unread = UNREAD_VERSES.get((code, book_id, chapter))
                if unread:
                    verses = [verse for verse in verses if verse["number"] not in unread]
                align_src, emit, text_label = alignment_verses(code, book_id, chapter, verses, kjv)
                try:
                    cues, mean, weak = align_chapter(fa, code, dest, align_src, emit, text_label, length)
                except RuntimeError as exc:
                    row = {
                        "book": book_id, "code": code, "chapter": chapter,
                        "skip": "align-failed", "error": str(exc)[:180],
                    }
                    log_stat(row)
                    print(f"{code} {book_id} {chapter}: align failed: {exc}", flush=True)
                    continue
                if len(cues) != len(emit):
                    raise RuntimeError(f"{code} {book_id} {chapter}: {len(cues)} cues != {len(emit)} verses")
                write_project(book_id, book_num, title, code, narrator, label, chapter, cues)
                row = {
                    "book": book_id,
                    "code": code,
                    "chapter": chapter,
                    "verses": len(cues),
                    "confident": len(cues) - len(weak),
                    "weak": weak,
                    "meanConfidence": round(mean, 3),
                    "duration": round(length, 1),
                    "firstCue": cues[0]["timeMs"] / 1000 if cues else 0,
                    "lastCue": cues[-1]["timeMs"] / 1000 if cues else 0,
                    "text": text_label,
                    "seconds": round(time.time() - started, 1),
                }
                log_stat(row)
                print(json.dumps({k: row[k] for k in row if k != "weak"}, ensure_ascii=False), flush=True)


def load_audio_window(path: Path, start: float, dur: float):
    import numpy as np

    raw = subprocess.check_output(
        [
            "ffmpeg", "-nostdin", "-v", "error", "-ss", f"{start:.3f}", "-t", f"{dur:.3f}",
            "-i", str(path), "-f", "s16le", "-ac", "1", "-ar", "16000", "-",
        ]
    )
    return np.frombuffer(raw, np.int16).astype(np.float32) / 32768.0


def spot_check(books: list[str], tracks_only: set[str] | None, chapters_only: set[int] | None) -> None:
    from faster_whisper import WhisperModel

    threads = int(os.environ.get("WHISPER_CPU_THREADS", "4"))
    model = WhisperModel(os.environ.get("WHISPER_MODEL", "small"), device="cpu", compute_type="int8", cpu_threads=threads)
    totals = {"ok": 0, "miss": 0, "empty": 0}
    for book_id in books:
        book_num = BOOKS[book_id][0]
        for code, narrator, _folder, _label in TRACKS:
            if tracks_only and code not in tracks_only:
                continue
            if code == "HEB" and book_id == "psalms":
                continue
            chapters = load_chapters(code, book_id)
            lang = "en" if code == "WEB" else "he" if code == "HEB" else "ru"
            for chapter, verses in sorted(chapters.items()):
                if chapters_only and chapter not in chapters_only:
                    continue
                path = OUT / f"align-{book_id}-{file_track(code)}-{chapter:02d}.json"
                audio = AUDIO / narrator / f"{book_num:02d}_{chapter:02d}.mp3"
                if not path.exists() or not audio.exists():
                    print(f"{code} {book_id} {chapter}: no files", flush=True)
                    continue
                cues = {cue["verseStart"]: cue["timeMs"] for cue in json.loads(path.read_text())["cues"]}
                picks = [verses[0], verses[len(verses) // 2], verses[-1]]
                seen = set()
                for verse in picks:
                    if verse["number"] in seen:
                        continue
                    seen.add(verse["number"])
                    if verse["number"] not in cues:
                        continue
                    if ru.MISSING.match(verse["text"]):
                        continue
                    start = max(0.0, cues[verse["number"]] / 1000 - 0.3)
                    segments, _info = model.transcribe(
                        load_audio_window(audio, start, 6.0),
                        language=lang,
                        beam_size=1,
                        vad_filter=False,
                        temperature=0.0,
                        without_timestamps=True,
                    )
                    heard = " ".join(segment.text for segment in segments)
                    verdict = opening_verdict(code, verse["text"], heard)
                    totals[verdict] += 1
                    print(f"{code} {book_id} {chapter}:{verse['number']} {verdict} | {heard[:140]}", flush=True)
    checked = sum(totals.values())
    ok = totals["ok"]
    print(
        f"spot {ok}/{checked} ok ({(100 * ok / checked) if checked else 0:.0f}%), "
        f"miss {totals['miss']}, empty {totals['empty']}",
        flush=True,
    )


def opening_words(code: str, text: str) -> list[str]:
    if code == "HEB":
        return romanize_he(text)[:4]
    if code == "WEB":
        return [word for word in romanize_en(text) if word not in {"the", "a", "and", "of", "to"}][:4]
    words = [word for word in ru.romanize(text) if word not in {"i", "v", "na", "ne", "gospod"} and len(word) > 2]
    return (words or ru.romanize(text))[:4]


def opening_verdict(code: str, verse_text: str, heard_text: str) -> str:
    if code == "HEB":
        heard = romanize_he(heard_text)
        # whisper hebrew comes out in Hebrew letters; romanize_he handles that.
        # If whisper returned latin, fall through to a loose compare.
        if not heard:
            heard = romanize_en(heard_text)
    elif code == "WEB":
        heard = romanize_en(heard_text)
    else:
        heard = ru.romanize(heard_text)
    if not heard:
        return "empty"
    goals = opening_words(code, verse_text)
    if not goals:
        return "empty"
    window = [word for word in heard[:10] if len(word) >= 4]
    if not window:
        return "empty"
    hit = 0
    for goal in goals[:3]:
        if len(goal) < 4:
            continue
        if any(goal == word or goal in word or word in goal for word in window):
            hit += 1
    return "ok" if hit >= 1 else "miss"


if __name__ == "__main__":
    main()
