#!/usr/bin/env python3
"""Set printed-style mushaf pages for a surah: same frame, ruled lines and surah header as Al-Mulk
and Al-Waqi'ah, 13 lines a page, only that surah on its pages.

  pip install skia-python uharfbuzz pillow numpy
  python3 tools/mushaf_pages.py <dir with quran-json chapters/en> [surah id ...]

Text is the Tanzil Uthmani text from quran-json, set in the app's Amiri Quran font. Frame and
header artwork come from tools/mushaf_frame.png (ink on transparent). Prints the page count to put
in Mushaf.kt.
"""
import json, os, sys
import numpy as np, skia, uharfbuzz as hb
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FONT = os.path.join(ROOT, "app/src/main/res/font/amiri_quran.ttf")
OUT = os.path.join(ROOT, "app/src/main/assets/mushaf")
MAP = str.maketrans({"\u0657": "\u08f0", "\u065e": "\u08f1", "\u0656": "\u08f2"})
# id: number, name, juz, rukus
SURAHS = {
    "kahf": (18, "الكهف", 15, 12), "yasin": (36, "يس", 22, 5), "rahman": (55, "الرحمٰن", 27, 3),
    "dhuha": (93, "الضحى", 30, 1), "ikhlas": (112, "الإخلاص", 30, 1), "nas": (114, "الناس", 30, 1),
}
W, H = 1050, 1560
TOP, PITCH, ROWS = 82.5, 109.2, 13          # inside of the frame, one ruled line, lines a page
LEFT, RIGHT = 42, 1008                       # text column
SIZE, BASE = 61, 76                          # type size, baseline below each rule
face = hb.Face(hb.Blob.from_file_path(FONT)); hbf = hb.Font(face); UPEM = face.upem
sk = skia.Font(skia.Typeface.MakeFromFile(FONT), UPEM); sk.setHinting(skia.FontHinting.kNone)
digits = lambda n: "".join(chr(0x660 + int(d)) for d in str(n))


PAUSE = "\u06d6\u06d7\u06d8\u06d9\u06da\u06db\u06dc"
rtl_num = lambda n: digits(n)[::-1]          # labels are shaped right to left, numbers are not


def shape(text, size, direction="rtl"):
    b = hb.Buffer(); b.add_str(text); b.guess_segment_properties(); b.direction = direction; b.script = "Arab"; hb.shape(hbf, b)
    p = skia.Path(); x = 0
    for i, q in zip(b.glyph_infos, b.glyph_positions):
        assert i.codepoint, text
        g = sk.getPath(i.codepoint)
        if g: p.addPath(g, x + q.x_offset, -q.y_offset)
        x += q.x_advance
    m = skia.Matrix(); m.setScale(size / UPEM, size / UPEM); p.transform(m)
    return p, x * size / UPEM


def unit(word, verse=None):
    """A word with its pause mark beside it, as this print style does, and its verse number: never split."""
    marks = [ch for ch in word if ch in PAUSE]
    p, w = shape("".join(ch for ch in word if ch not in PAUSE), SIZE)
    parts = [(p, w)]
    for ch in marks:
        g = skia.Path(sk.getPath(hbf.get_nominal_glyph(ord(ch))))
        m = skia.Matrix(); m.setScale(SIZE / UPEM, SIZE / UPEM); g.transform(m)
        b = g.computeTightBounds(); g.offset(4 - b.left(), -34 - b.bottom())
        parts.append((g, b.width() + 8))
    if verse: parts.append((skia.Path(), 5)); parts.append(shape("\u06dd" + digits(verse), SIZE * .92, "ltr"))
    out, total = skia.Path(), sum(w for _, w in parts); x = total
    for p, w in parts: x -= w; out.addPath(p, x, 0)
    return out, total


def put(c, path, x, y, bold=1.3):
    c.save(); c.translate(x, y)
    c.drawPath(path, skia.Paint(AntiAlias=True))
    if bold: c.drawPath(path, skia.Paint(AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeWidth=bold))
    c.restore()


def fit(c, text, cx, y, size, width):
    p, w = shape(text, size)
    if w > width: p, w = shape(text, size * width / w)
    b = p.computeTightBounds(); put(c, p, cx - b.centerX(), y, .8)


def frame(art, rows):
    """The frame for this many lines. Shorter ones lose a stretch of plain side border."""
    f = art[:W and 1560, :W].copy()
    k = ROWS - rows
    if k:
        d = round(k * PITCH); a = 300 if k > 3 else 330
        f = np.vstack([f[:a], f[a + d:]])
    return f


def build(sid, src, art, head):
    num, name, juz, rukus = SURAHS[sid]
    verses = json.load(open(f"{src}/{num}.json", encoding="utf-8"))["verses"]
    words = []
    for v in verses:
        t = v["text"].translate(MAP).split()
        words += [(w, None) for w in t[:-1]] + [(t[-1], v["id"])]
    items = [unit(*w) for w in words]
    gap, col = 15, RIGHT - LEFT
    lines, cur, cw = [], [], 0
    for it in items:
        need = it[1] + (gap if cur else 0)
        if cur and cw + need > col: lines.append(cur); cur, cw = [], 0; need = it[1]
        cur.append(it); cw += need
    lines.append(cur)
    pages, rest = [lines[:ROWS - 2]], lines[ROWS - 2:]
    while rest: pages.append(rest[:ROWS]); rest = rest[ROWS:]
    for old in os.listdir(f"{OUT}/{sid}") if os.path.isdir(f"{OUT}/{sid}") else []:
        if old.endswith(".png"): os.remove(f"{OUT}/{sid}/{old}")
    os.makedirs(f"{OUT}/{sid}", exist_ok=True)
    for n, page in enumerate(pages):
        first = 2 if n == 0 else 0
        rows = max(first + len(page), 4)
        f = frame(art, rows); h = f.shape[0]
        s = skia.Surface(W, h); c = s.getCanvas()
        fit(c, f"الجزء {rtl_num(juz)}", 940, 40, 34, 200)
        fit(c, rtl_num(n + 1), W / 2, 40, 36, 200)
        fit(c, f"{name} {rtl_num(num)}", 110, 40, 34, 220)
        if first:
            fit(c, f"آياتها {rtl_num(len(verses))}", 895, 158, 29, 112)
            fit(c, f"سورة {name}  ({rtl_num(num)})", 525, 158, 40, 330)
            fit(c, f"ركوعاتها {rtl_num(rukus)}", 160, 158, 29, 112)
        rule = skia.Paint(Color=skia.ColorBLACK, StrokeWidth=1.6)
        for r in range(first or 1, rows):
            if r == first and first: continue
            y = TOP + r * PITCH; c.drawLine(29, y, 1021, y, rule)
        for i, ln in enumerate(page):
            y = TOP + (first + i) * PITCH + BASE
            tw = sum(w for _, w in ln); last = n == len(pages) - 1 and i == len(page) - 1
            g = (col - tw) / max(len(ln) - 1, 1); x = RIGHT
            if last and g > gap * 2.2:
                g = gap; x = (LEFT + RIGHT) / 2 + (tw + g * (len(ln) - 1)) / 2
            for p, w in ln:
                x -= w; put(c, p, x, y); x -= g
        ink = np.asarray(s.makeImageSnapshot().toarray())[:, :, 3]
        out = np.maximum(ink, f)
        if first: out[80:80 + head.shape[0], :W] = np.maximum(out[80:80 + head.shape[0], :W], head)
        a = Image.fromarray(out); Image.merge("LA", (Image.new("L", a.size, 0), a)).save(f"{OUT}/{sid}/{n + 1}.png", optimize=True)
    print(sid, "pages =", len(pages))


if __name__ == "__main__":
    t = np.asarray(Image.open(os.path.join(ROOT, "tools/mushaf_frame.png")))
    art, head = t[:1560], t[1560:]
    for sid in sys.argv[2:] or SURAHS: build(sid, sys.argv[1], art, head)
