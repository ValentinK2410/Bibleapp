#!/usr/bin/env python3
"""
Convert interlinear-data (sixcore-droid) to PODSTR_ALEX format.
Source: https://github.com/sixcore-droid/interlinear-data (CC BY 4.0)
Target: app/src/main/assets/bible/PODSTR_ALEX/{bookId}.json
"""

import json
import os
import sys
from pathlib import Path

# Book mapping: sixcore-droid filename -> project bookId + Russian name
BOOKS = [
    ("genesis.json", "genesis", "Бытие"),
    ("exodus.json", "exodus", "Исход"),
    ("leviticus.json", "leviticus", "Левит"),
    ("numbers.json", "numbers", "Числа"),
    ("deuteronomy.json", "deuteronomy", "Второзаконие"),
    ("joshua.json", "joshua", "Иисус Навин"),
    ("judges.json", "judges", "Судьи"),
    ("ruth.json", "ruth", "Руфь"),
    ("1samuel.json", "1_samuel", "1-я Царств"),
    ("2samuel.json", "2_samuel", "2-я Царств"),
    ("1kings.json", "1_kings", "3-я Царств"),
    ("2kings.json", "2_kings", "4-я Царств"),
    ("1chronicles.json", "1_chronicles", "1-я Паралипоменон"),
    ("2chronicles.json", "2_chronicles", "2-я Паралипоменон"),
    ("ezra.json", "ezra", "Ездра"),
    ("nehemiah.json", "nehemiah", "Неемия"),
    ("esther.json", "esther", "Есфирь"),
    ("job.json", "job", "Иов"),
    ("psalms.json", "psalms", "Псалтирь"),
    ("proverbs.json", "proverbs", "Притчи"),
    ("ecclesiastes.json", "ecclesiastes", "Екклесиаст"),
    ("songofsolomon.json", "song_of_solomon", "Песня Песней"),
    ("isaiah.json", "isaiah", "Исаия"),
    ("jeremiah.json", "jeremiah", "Иеремия"),
    ("lamentations.json", "lamentations", "Плач Иеремии"),
    ("ezekiel.json", "ezekiel", "Иезекииль"),
    ("daniel.json", "daniel", "Даниил"),
    ("hosea.json", "hosea", "Осия"),
    ("joel.json", "joel", "Иоиль"),
    ("amos.json", "amos", "Амос"),
    ("obadiah.json", "obadiah", "Авдий"),
    ("jonah.json", "jonah", "Иона"),
    ("micah.json", "micah", "Михей"),
    ("nahum.json", "nahum", "Наум"),
    ("habakkuk.json", "habakkuk", "Аввакум"),
    ("zephaniah.json", "zephaniah", "Софония"),
    ("haggai.json", "haggai", "Аггей"),
    ("zechariah.json", "zechariah", "Захария"),
    ("malachi.json", "malachi", "Малахия"),
    ("matthew.json", "matthew", "От Матфея"),
    ("mark.json", "mark", "От Марка"),
    ("luke.json", "luke", "От Луки"),
    ("john.json", "john", "От Иоанна"),
    ("acts.json", "acts", "Деяния"),
    ("romans.json", "romans", "К Римлянам"),
    ("1corinthians.json", "1_corinthians", "К Коринфянам 1"),
    ("2corinthians.json", "2_corinthians", "К Коринфянам 2"),
    ("galatians.json", "galatians", "К Галатам"),
    ("ephesians.json", "ephesians", "К Ефесянам"),
    ("philippians.json", "philippians", "К Филиппиям"),
    ("colossians.json", "colossians", "К Колоссянам"),
    ("1thessalonians.json", "1_thessalonians", "К Фессалоникийцам 1"),
    ("2thessalonians.json", "2_thessalonians", "К Фессалоникийцам 2"),
    ("1timothy.json", "1_timothy", "К Тимофею 1"),
    ("2timothy.json", "2_timothy", "К Тимофею 2"),
    ("titus.json", "titus", "К Титу"),
    ("philemon.json", "philemon", "К Филимону"),
    ("hebrews.json", "hebrews", "К Евреям"),
    ("james.json", "james", "Иаков"),
    ("1peter.json", "1_peter", "1-е Петра"),
    ("2peter.json", "2_peter", "2-е Петра"),
    ("1john.json", "1_john", "1-е Иоанна"),
    ("2john.json", "2_john", "2-е Иоанна"),
    ("3john.json", "3_john", "3-е Иоанна"),
    ("jude.json", "jude", "Иуда"),
    ("revelation.json", "revelation", "Откровение"),
]


def convert_book(input_path, output_path, book_id, book_name):
    """Convert one book from sixcore-droid format to PODSTR_ALEX format."""
    with open(input_path, 'r', encoding='utf-8') as f:
        data = json.load(f)

    chapters = []
    for ch_num_str, ch_data in data['chapters'].items():
        ch_num = int(ch_num_str)
        verses = []
        verses_data = ch_data.get('verses', {})
        for v_num_str, v_data in verses_data.items():
            v_num = int(v_num_str)
            words = v_data.get('words', [])
            
            # Build verse text from words
            verse_text = ""
            for w in words:
                verse_text += w.get('text', '') + w.get('after', '')
            
            # If verse text is empty, use netFallback
            if not verse_text.strip():
                verse_text = v_data.get('netFallback', '')
            
            # Convert words
            interlinear_words = []
            for w in words:
                word = {
                    "o": w.get('text', ''),           # original
                    "t": w.get('translit', ''),        # transliteration
                    "r": w.get('gloss', ''),           # gloss (english)
                    "s": w.get('strong', None) if w.get('strong') else None,  # strong's
                }
                interlinear_words.append(word)
            
            verse = {
                "number": v_num,
                "text": verse_text,
                "words": interlinear_words,
            }
            verses.append(verse)
        
        chapter = {
            "number": ch_num,
            "verses": verses,
        }
        chapters.append(chapter)

    output = {
        "translation": "PODSTR_ALEX",
        "book": {
            "id": book_id,
            "name": book_name,
            "chapters": chapters,
        }
    }

    with open(output_path, 'w', encoding='utf-8') as f:
        json.dump(output, f, ensure_ascii=False, separators=(",", ":"))

    total_words = sum(
        len(v['words'])
        for ch in chapters
        for v in ch['verses']
    )
    print(f"  ✓ {book_name} ({book_id}): {len(chapters)} chapters, {len(verses_data) if 'verses_data' in dir() else 'N/A'} verses, {total_words} words")


def main():
    if len(sys.argv) < 3:
        print("Usage: python3 convert_interlinear.py <source_dir> <output_dir>")
        print("  source_dir: directory with sixcore-droid interlinear JSON files")
        print("  output_dir: output directory for PODSTR_ALEX JSON files")
        sys.exit(1)

    source_dir = Path(sys.argv[1])
    output_dir = Path(sys.argv[2])
    output_dir.mkdir(parents=True, exist_ok=True)

    print(f"Source: {source_dir}")
    print(f"Output: {output_dir}")
    print()

    success = 0
    failed = 0

    for filename, book_id, book_name in BOOKS:
        input_path = source_dir / filename
        output_path = output_dir / f"{book_id}.json"

        if not input_path.exists():
            print(f"  ✗ {book_name}: {filename} not found")
            failed += 1
            continue

        try:
            convert_book(input_path, output_path, book_id, book_name)
            success += 1
        except Exception as e:
            print(f"  ✗ {book_name}: {e}")
            failed += 1

    print()
    print(f"Done! {success} books converted, {failed} failed")


if __name__ == "__main__":
    main()
