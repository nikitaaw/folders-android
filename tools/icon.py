#!/usr/bin/env python3
"""Рисует иконку приложения: папка с деревом внутри."""
import sys
from PIL import Image, ImageDraw, ImageFilter

S = 432          # итоговый размер
K = 4            # суперсэмплинг
W = S * K


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def main(out):
    img = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # фон: скруглённый квадрат с вертикальным градиентом
    top, bottom = (46, 56, 88), (18, 24, 40)
    bg = Image.new("RGB", (W, W))
    bd = ImageDraw.Draw(bg)
    for y in range(W):
        bd.line([(0, y), (W, y)], fill=lerp(top, bottom, y / (W - 1)))
    mask = Image.new("L", (W, W), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, W - 1, W - 1], radius=96 * K, fill=255)
    img.paste(bg, (0, 0), mask)

    # папка: задняя часть (вкладка)
    folder = (243, 246, 252)
    body = [64 * K, 158 * K, 368 * K, 336 * K]
    d.rounded_rectangle(body, radius=26 * K, fill=folder)

    # мягкая тень под папкой
    shadow = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        [64 * K, 176 * K, 368 * K, 348 * K], radius=26 * K, fill=(0, 0, 0, 70))
    shadow = shadow.filter(ImageFilter.GaussianBlur(10 * K))
    img.alpha_composite(shadow)
    d.rounded_rectangle(body, radius=26 * K, fill=folder)
    tab = [70 * K, 128 * K, 196 * K, 196 * K]
    d.rounded_rectangle(tab, radius=20 * K, fill=folder)

    # дерево внутри папки
    ink = (27, 36, 54)
    lw = 9 * K

    def node(x, y, r=13):
        d.ellipse([x * K - r * K, y * K - r * K, x * K + r * K, y * K + r * K], fill=ink)

    root = (216, 196)
    branch_y = 246
    leaves = [(132, 300), (216, 300), (300, 300)]

    d.line([(root[0] * K, root[1] * K), (root[0] * K, branch_y * K)], fill=ink, width=lw)
    d.line([(leaves[0][0] * K, branch_y * K), (leaves[-1][0] * K, branch_y * K)],
           fill=ink, width=lw)
    for lx, ly in leaves:
        d.line([(lx * K, branch_y * K), (lx * K, ly * K)], fill=ink, width=lw)
        # маленькие «папки» на концах веток
        d.rounded_rectangle([lx * K - 22 * K, ly * K - 4 * K, lx * K + 22 * K, ly * K + 20 * K],
                            radius=6 * K, fill=ink)
        d.rounded_rectangle([lx * K - 22 * K, ly * K - 10 * K, lx * K - 2 * K, ly * K + 4 * K],
                            radius=5 * K, fill=ink)
    d.ellipse([root[0] * K - 17 * K, root[1] * K - 17 * K,
               root[0] * K + 17 * K, root[1] * K + 17 * K], fill=(79, 107, 255))
    d.ellipse([root[0] * K - 7 * K, root[1] * K - 7 * K,
               root[0] * K + 7 * K, root[1] * K + 7 * K], fill=folder)
    d.ellipse([root[0] * K - 6 * K, root[1] * K - 6 * K, root[0] * K + 6 * K, root[1] * K + 6 * K],
              fill=folder)

    img = img.resize((S, S), Image.LANCZOS)
    img.save(out, "PNG", optimize=True)
    print("written", out, img.size)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "icon.png")
