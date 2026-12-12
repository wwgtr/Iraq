#!/usr/bin/env python3
"""Builds app/src/main/assets/database/quran.db from the source data that lived in the
Flutter project (assets/quran.json, warsh.json, kfgqpc_hafs.json, tafsir/*, and the
lib/quran/data/*.dart tables). Run once at build time (or whenever the source data changes);
the resulting .db is bundled as a read-only Room asset — see QuranDatabase.createFromAsset().

Usage: python3 build_quran_db.py <path-to-flutter-project> <output-db-path>
"""
import gzip
import json
import re
import sqlite3
import sys
from pathlib import Path

#: Written to mirror Room's own generated DDL style as closely as possible (explicit NOT NULL,
#: trailing PRIMARY KEY(...) clause) since Room validates a prepackaged (createFromAsset)
#: database's structural schema — column names, types, nullability, primary keys — against what
#: each @Entity/@Fts4 class expects, and throws at runtime if they don't match. There is a
#: Robolectric test (QuranDatabaseTest) that opens this exact file through Room in CI, which is
#: the real check; if it ever fails, fix whichever table it names here.
SCHEMA = """
CREATE TABLE surahs (
    id INTEGER NOT NULL,
    nameEnglish TEXT NOT NULL,
    nameArabic TEXT NOT NULL,
    ayahCount INTEGER NOT NULL,
    place TEXT NOT NULL,
    PRIMARY KEY(id)
);

CREATE TABLE verses (
    surah INTEGER NOT NULL,
    ayah INTEGER NOT NULL,
    textHafs TEXT NOT NULL,
    textWarsh TEXT NOT NULL,
    flatIndex INTEGER NOT NULL,
    PRIMARY KEY(surah, ayah)
);

CREATE TABLE verses_mushaf (
    surah INTEGER NOT NULL,
    ayah INTEGER NOT NULL,
    textGlyph TEXT NOT NULL,
    PRIMARY KEY(surah, ayah)
);

CREATE VIRTUAL TABLE verses_fts USING FTS4(
    searchText TEXT NOT NULL, surah INTEGER NOT NULL, ayah INTEGER NOT NULL,
    textHafs TEXT NOT NULL, textWarsh TEXT NOT NULL, flatIndex INTEGER NOT NULL
);

CREATE TABLE page_segments (
    id INTEGER NOT NULL,
    riwayah TEXT NOT NULL,
    page INTEGER NOT NULL,
    seq INTEGER NOT NULL,
    surah INTEGER NOT NULL,
    ayahStart INTEGER NOT NULL,
    ayahEnd INTEGER NOT NULL,
    PRIMARY KEY(id)
);

CREATE TABLE juz_ranges (
    id INTEGER NOT NULL,
    juz INTEGER NOT NULL,
    surah INTEGER NOT NULL,
    ayahStart INTEGER NOT NULL,
    ayahEnd INTEGER NOT NULL,
    PRIMARY KEY(id)
);

CREATE TABLE hizb_quarters (
    id INTEGER NOT NULL,
    quarterIndex INTEGER NOT NULL,
    surah INTEGER NOT NULL,
    ayah INTEGER NOT NULL,
    PRIMARY KEY(id)
);

CREATE TABLE sajdah_verses (
    surah INTEGER NOT NULL,
    ayah INTEGER NOT NULL,
    PRIMARY KEY(surah)
);

CREATE TABLE tafsir_books (
    id TEXT NOT NULL,
    title TEXT NOT NULL,
    author TEXT NOT NULL,
    PRIMARY KEY(id)
);

CREATE TABLE tafsir_entries (
    bookId TEXT NOT NULL,
    surah INTEGER NOT NULL,
    ayahStart INTEGER NOT NULL,
    ayahEnd INTEGER NOT NULL,
    text TEXT NOT NULL,
    PRIMARY KEY(bookId, surah, ayahStart)
);

CREATE TABLE tafsir_intros (
    bookId TEXT NOT NULL,
    surah INTEGER NOT NULL,
    text TEXT NOT NULL,
    PRIMARY KEY(bookId, surah)
);
"""


#: Arabic diacritics (tashkeel), quranic annotation signs, and tatweel — stripped for search
#: matching only; the original, fully-diacritized text is always what's shown to the user.
_DIACRITICS_RE = re.compile(
    "[" "ً-ٟ" "ٰ" "ۖ-ۭ" "ࣔ-ࣿ" "ـ" "]"
)
_ALEF_VARIANTS_RE = re.compile("[آأإٱ]")  # آ أ إ ٱ -> ا


def normalize_arabic(text: str) -> str:
    """Normalizes Quran text for *search matching only* — strips diacritics/tatweel and folds
    the alef variants together, so a query typed without diacritics (or with a different alef
    form) still matches the fully-diacritized stored text. Must be mirrored exactly by the
    Kotlin-side `normalizeArabic()` used to normalize what the user types."""
    text = _DIACRITICS_RE.sub("", text)
    text = _ALEF_VARIANTS_RE.sub("ا", text)
    return text


def load_json(path: Path):
    with path.open(encoding="utf-8") as f:
        return json.load(f)


def load_gz_json(path: Path):
    with gzip.open(path) as f:
        return json.load(f)


def parse_dart_surah_table(path: Path):
    """Parses lib/quran/data/surah_data.dart's list-of-maps literal."""
    text = path.read_text(encoding="utf-8")
    entries = []
    for block in re.findall(r"\{([^{}]*)\}", text):
        row = {}
        for m in re.finditer(r"'(\w+)':\s*(\"[^\"]*\"|'[^']*'|\d+)", block):
            key, raw = m.group(1), m.group(2)
            if raw.startswith(("'", '"')):
                row[key] = raw[1:-1]
            else:
                row[key] = int(raw)
        if "id" in row:
            entries.append(row)
    return entries


def parse_dart_page_table(path: Path):
    """Parses hafs_page_data.dart / warsh_page_data.dart's
    `const List<List<Map<String, int>>> ... = [ [ {...}, {...} ], [ {...} ], ... ];`
    literal: one outer-list entry per mushaf page, each an inner list of
    {'surah':, 'start':, 'end':} segments. Returns a list of pages, each a list of dicts."""
    text = path.read_text(encoding="utf-8")
    outer_start = text.index("[")
    pages: list[list[dict]] = []
    sq_depth = 0  # square-bracket ([ ]) nesting depth
    current_page: list[dict] | None = None
    i = outer_start
    n = len(text)
    while i < n:
        c = text[i]
        if c == "[":
            sq_depth += 1
            if sq_depth == 2:
                current_page = []
        elif c == "]":
            if sq_depth == 2 and current_page is not None:
                pages.append(current_page)
                current_page = None
            sq_depth -= 1
            if sq_depth == 0:
                break
        elif c == "{" and sq_depth == 2:
            j = text.index("}", i)
            seg_text = text[i + 1 : j]
            seg = {m.group(1): int(m.group(2)) for m in re.finditer(r"'(\w+)':\s*(\d+)", seg_text)}
            assert current_page is not None
            current_page.append(seg)
            i = j
        i += 1
    return pages


def split_balanced_braces(text: str):
    """Yields the text of each top-level, brace-balanced {...} block found in `text`."""
    depth = 0
    start = None
    for i, c in enumerate(text):
        if c == "{":
            if depth == 0:
                start = i
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0 and start is not None:
                yield text[start : i + 1]
                start = None


def parse_dart_juz_table(path: Path):
    text = path.read_text(encoding="utf-8")
    # The whole file is `const ... = [ {...}, {...}, ... ];` — each top-level {...} is one juz.
    out = []
    for block in split_balanced_braces(text):
        id_match = re.search(r"'id':\s*(\d+)", block)
        if not id_match:
            continue
        juz_id = int(id_match.group(1))
        # 'surahs': [1, 2] has no colon inside the brackets, so this pattern only ever
        # matches inside the 'verses': {surah: [start, end], ...} section of the block.
        for m in re.finditer(r"(\d+):\s*\[(\d+),\s*(\d+)\]", block):
            surah, start, end = int(m.group(1)), int(m.group(2)), int(m.group(3))
            out.append((juz_id, surah, start, end))
    return out


def parse_dart_hizb_table(path: Path):
    text = path.read_text(encoding="utf-8")
    out = []
    for idx, m in enumerate(re.finditer(r"\((\d+),\s*(\d+)\)", text)):
        out.append((idx, int(m.group(1)), int(m.group(2))))
    return out


def parse_dart_sajdah_table(path: Path):
    text = path.read_text(encoding="utf-8")
    out = []
    for m in re.finditer(r"(\d+):\s*(\d+),", text):
        out.append((int(m.group(1)), int(m.group(2))))
    return out


def main():
    if len(sys.argv) != 3:
        print(__doc__)
        sys.exit(1)
    flutter_root = Path(sys.argv[1])
    out_path = Path(sys.argv[2])
    out_path.parent.mkdir(parents=True, exist_ok=True)
    if out_path.exists():
        out_path.unlink()

    conn = sqlite3.connect(out_path)
    conn.executescript(SCHEMA)

    # --- surahs ---
    surah_rows = parse_dart_surah_table(flutter_root / "lib/quran/data/surah_data.dart")
    conn.executemany(
        "INSERT INTO surahs (id, nameEnglish, nameArabic, ayahCount, place) VALUES (?,?,?,?,?)",
        [(r["id"], r["name"], r["arabic"], r["aya"], r["place"]) for r in surah_rows],
    )

    # --- verses (hafs + warsh plain text) ---
    hafs = load_json(flutter_root / "assets/quran.json")
    warsh = load_json(flutter_root / "assets/warsh.json")
    flat = 0
    verse_rows = []
    for surah_str in sorted(hafs.keys(), key=int):
        surah = int(surah_str)
        ayahs = hafs[surah_str]
        warsh_ayahs = warsh.get(surah_str, {})
        for ayah_str in sorted(ayahs.keys(), key=int):
            ayah = int(ayah_str)
            flat += 1
            verse_rows.append((surah, ayah, ayahs[ayah_str], warsh_ayahs.get(ayah_str, ayahs[ayah_str]), flat))
    conn.executemany(
        "INSERT INTO verses (surah, ayah, textHafs, textWarsh, flatIndex) VALUES (?,?,?,?,?)",
        verse_rows,
    )
    conn.executemany(
        "INSERT INTO verses_fts (searchText, surah, ayah, textHafs, textWarsh, flatIndex) "
        "VALUES (?,?,?,?,?,?)",
        [(normalize_arabic(hafs_text), surah, ayah, hafs_text, warsh_text, flat_idx)
         for (surah, ayah, hafs_text, warsh_text, flat_idx) in verse_rows],
    )

    # --- mushaf (PUA glyph) text ---
    mushaf = load_json(flutter_root / "assets/kfgqpc_hafs.json")
    mushaf_rows = []
    for surah_str, ayahs in mushaf.items():
        surah = int(surah_str)
        for ayah_str, text in ayahs.items():
            mushaf_rows.append((surah, int(ayah_str), text))
    conn.executemany(
        "INSERT INTO verses_mushaf (surah, ayah, textGlyph) VALUES (?,?,?)", mushaf_rows
    )

    # --- page layout (hafs + warsh) ---
    for riwayah, filename in (("hafs", "hafs_page_data.dart"), ("warsh", "warsh_page_data.dart")):
        pages = parse_dart_page_table(flutter_root / "lib/quran/data" / filename)
        rows = []
        for page_num, segs in enumerate(pages, start=1):
            for seq, seg in enumerate(segs):
                rows.append((riwayah, page_num, seq, seg["surah"], seg["start"], seg["end"]))
        conn.executemany(
            "INSERT INTO page_segments (riwayah, page, seq, surah, ayahStart, ayahEnd) "
            "VALUES (?,?,?,?,?,?)",
            rows,
        )

    # --- juz / hizb / sajdah ---
    juz_rows = parse_dart_juz_table(flutter_root / "lib/quran/data/juz_data.dart")
    conn.executemany(
        "INSERT INTO juz_ranges (juz, surah, ayahStart, ayahEnd) VALUES (?,?,?,?)", juz_rows
    )
    hizb_rows = parse_dart_hizb_table(flutter_root / "lib/quran/data/hizb_data.dart")
    conn.executemany(
        "INSERT INTO hizb_quarters (quarterIndex, surah, ayah) VALUES (?,?,?)", hizb_rows
    )
    sajdah_rows = parse_dart_sajdah_table(flutter_root / "lib/quran/data/sajdah_verses.dart")
    conn.executemany("INSERT INTO sajdah_verses (surah, ayah) VALUES (?,?)", sajdah_rows)

    # --- tafsir ---
    books = load_json(flutter_root / "assets/tafsir/books.json")["books"]
    conn.executemany(
        "INSERT INTO tafsir_books (id, title, author) VALUES (?,?,?)",
        [(b["id"], b["title"], b.get("author", "")) for b in books],
    )
    for book in books:
        book_id = book["id"]
        book_dir = flutter_root / "assets/tafsir" / book_id
        if not book_dir.is_dir():
            continue
        entry_rows = []
        intro_rows = []
        for gz_file in sorted(book_dir.glob("*.json.gz")):
            data = load_gz_json(gz_file)
            surah = int(data["surah"])
            intro = data.get("intro") or ""
            if intro:
                intro_rows.append((book_id, surah, intro))
            for entry in data.get("entries", []):
                entry_rows.append(
                    (book_id, surah, entry["start"], entry["end"], entry["text"])
                )
        conn.executemany(
            "INSERT INTO tafsir_entries (bookId, surah, ayahStart, ayahEnd, text) "
            "VALUES (?,?,?,?,?)",
            entry_rows,
        )
        conn.executemany(
            "INSERT INTO tafsir_intros (bookId, surah, text) VALUES (?,?,?)", intro_rows
        )

    # Deliberately not creating room_master_table ourselves — Room creates and populates it
    # (with its own computed identity hash) the first time it opens and validates this database.

    conn.commit()
    conn.close()
    print(f"Wrote {out_path} ({out_path.stat().st_size / 1_000_000:.1f} MB)")
    print(f"  surahs={len(surah_rows)} verses={len(verse_rows)} mushaf={len(mushaf_rows)}")
    print(f"  juz_ranges={len(juz_rows)} hizb_quarters={len(hizb_rows)} sajdah={len(sajdah_rows)}")


if __name__ == "__main__":
    main()
