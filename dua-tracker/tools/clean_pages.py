#!/usr/bin/env python3
"""Cut clean mushaf pages (no frame or lines) out of the printed Madinah mushaf PDF, for short surahs.

  python3 tools/clean_pages.py <big-quran.pdf> <quran-json chapters/en> [id ...]

Needs pdftoppm, opencv and numpy. PDF page = printed page + 3. The blue print becomes black ink on
transparent, 1100 px wide, holding only the surah.
"""
import os, subprocess, sys, tempfile
import cv2, numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app/src/main/assets/mushaf")
DPI, LEFT, WIDTH = 500, 616, 2678      # text block of an ordinary page at this resolution


def page(pdf, n):
    with tempfile.TemporaryDirectory() as d:
        subprocess.run(["pdftoppm", "-r", str(DPI), "-f", str(n), "-l", str(n), "-png", pdf, d + "/p"], check=True)
        return cv2.imread(os.path.join(d, os.listdir(d)[0]))


def ink(bgr):
    """The paper and its pale blue vanish; the ink and the ornament's darker blue stay."""
    return np.clip((225 - bgr[..., 2].astype(np.float32)) / 135, 0, 1)


def ink_dark(bgr):
    """For the title on the opening page, a low-resolution picture on a stronger blue."""
    r = cv2.GaussianBlur(bgr[..., 2].astype(np.float32), (0, 0), 2.2)
    a = np.clip((160 - r) / 60, 0, 1)
    n, lab, st, _ = cv2.connectedComponentsWithStats((a > .3).astype(np.uint8)); h, w = a.shape
    edge = np.array([i > 0 and (st[i, 0] < 3 or st[i, 1] < 3 or st[i, 0] + st[i, 2] > w - 3 or st[i, 1] + st[i, 3] > h - 3) for i in range(n)])
    return a * (1 - cv2.dilate(edge[lab].astype(np.uint8), np.ones((9, 9), np.uint8)))


def set_fatihah(src):
    """Al-Fatihah from the Tanzil text: its page in the PDF is too coarse to keep every dot. Same line breaks as print."""
    import json, skia
    import mushaf_pages as mp
    v = json.load(open(f"{src}/1.json", encoding="utf-8"))["verses"]
    words = [(w, x["id"] if i == len(t) - 1 else None) for x in v for t in [x["text"].translate(mp.MAP).split()] for i, w in enumerate(t)]
    counts, k, lines = [4, 4, 5, 5, 5, 4, 2], 0, []
    assert sum(counts) == len(words), len(words)
    for n in counts: lines.append([mp.unit(*w) for w in words[k:k + n]]); k += n
    W, pitch, gap = 1100, 124, 17
    s = skia.Surface(W, pitch * len(lines) + 50); c = s.getCanvas(); c.scale(1.12, 1.12)
    for i, ln in enumerate(lines):
        x = W / 1.12 / 2 + (sum(w for _, w in ln) + gap * (len(ln) - 1)) / 2
        for path, w in ln: x -= w; mp.put(c, path, x, (i * pitch + 104) / 1.12); x -= gap
    a = np.asarray(s.makeImageSnapshot().toarray())[:, :, 3].astype(np.float32) / 255
    return cv2.resize(a, (WIDTH, round(a.shape[0] * WIDTH / W)), interpolation=cv2.INTER_CUBIC)


def banners(a):
    """Rows where each surah title banner starts and ends."""
    dark = a[:, LEFT + 20:LEFT + WIDTH - 20].mean(1)
    edge = np.where(a[:, LEFT + 20:LEFT + 500].mean(1) > .30)[0]
    runs = np.split(edge, np.where(np.diff(edge) > 40)[0] + 1)
    out = []
    for r in runs:
        # The page frame can touch the first banner: keep the last 312 rows, a banner's height.
        if r[-1] - r[0] >= 200: out.append((max(r[0], r[-1] - 312), r[-1]))
    return out


def rows(a, gap=6, least=.0008):
    on = np.where(a.mean(1) > least)[0]
    return [(r[0], r[-1] + 1) for r in np.split(on, np.where(np.diff(on) > gap)[0] + 1)]


def trim(a):
    y, x = np.where(a > .3); return a[y.min():y.max() + 1, x.min():x.max() + 1]


def titled(banner, name):
    """An empty title banner with another surah's name in it."""
    b = banner.copy(); h, w = b.shape
    b[int(h * .17):int(h * .83), int(w * .345):int(w * .655)] = 0
    n = trim(name); n = cv2.resize(n, None, fx=h * .52 / n.shape[0], fy=h * .52 / n.shape[0], interpolation=cv2.INTER_AREA)
    y, x = (h - n.shape[0]) // 2, (w - n.shape[1]) // 2
    b[y:y + n.shape[0], x:x + n.shape[1]] = n
    return b


def save(sid, a):
    a = cv2.resize(a, (1100, round(a.shape[0] * 1100 / a.shape[1])), interpolation=cv2.INTER_AREA)
    a = np.vstack([a, np.zeros((12, 1100), np.float32)])
    os.makedirs(f"{OUT}/{sid}/clean", exist_ok=True)
    from PIL import Image
    m = Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8))
    Image.merge("LA", (Image.new("L", m.size, 0), m)).save(f"{OUT}/{sid}/clean/1.png", optimize=True)
    print(sid, a.shape)


def whole(a, i):
    b = banners(a); end = b[i + 1][0] - 40 if i + 1 < len(b) else None
    return a[b[i][0]:end, LEFT:LEFT + WIDTH]


def build(pdf, src, want):
    p606 = ink(page(pdf, 606))
    if "kafirun" in want: save("kafirun", whole(p606, 0))
    if "falaq" in want: save("falaq", whole(ink(page(pdf, 607)), 1))
    top = banners(p606)[0]; banner = p606[top[0]:top[1] + 1, LEFT:LEFT + WIDTH]
    if "fatihah" in want:
        name = ink_dark(page(pdf, 4)[1480:1620, 1770:2170])
        save("fatihah", np.vstack([titled(banner, name), set_fatihah(src)]))
    if "baqarah-end" in want:
        p = ink(page(pdf, 52)); name = p[448:580, 635:1085]
        # Verse 285 starts part way along the seventh line, left of the marker of 284.
        top7, end7, start = 2395, 2690, 1705   # between the lowest mark of one line and the highest of the next
        n, lab, st, cen = cv2.connectedComponentsWithStats((p > .3).astype(np.uint8))
        x0, x1, y1 = LEFT - 100, LEFT + WIDTH, 4965
        def pick(test):
            keep = np.array([i > 0 and st[i, 4] > 12 and st[i, 3] < 500 and st[i, 0] > 440 and st[i, 0] + st[i, 2] < 3190 and test(*cen[i]) for i in range(n)])
            m = cv2.dilate(keep[lab].astype(np.uint8), np.ones((5, 5), np.uint8)); return p * m
        first = pick(lambda x, y: top7 <= y < end7 and 440 < x < start)
        rest = pick(lambda x, y: end7 <= y < y1 and 440 < x < 3150)
        full = np.where(rest[:, :].max(0) > .3)[0]; left, right = full[0], full[-1]
        fx = np.where(first.max(0) > .3)[0]; shift = right - fx[-1]
        both = rest + np.roll(first, shift, 1)
        body = both[top7 - 60:y1, left:right + 1]
        w = right + 1 - left; pad = (WIDTH - w) // 2
        out = np.zeros((body.shape[0], WIDTH), np.float32); out[:, pad:pad + w] = body
        ys = np.where(out.max(1) > .3)[0]
        save("baqarah-end", np.vstack([titled(banner, name), np.zeros((50, WIDTH), np.float32), out[ys[0]:ys[-1] + 1]]))


if __name__ == "__main__":
    build(sys.argv[1], sys.argv[2], sys.argv[3:] or ["fatihah", "falaq", "kafirun", "baqarah-end"])
