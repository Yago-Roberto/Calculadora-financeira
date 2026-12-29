# SPDX-License-Identifier: Apache-2.0
# Copyright (C) 2026 Yago Roberto Reis Costa
"""Gera o ícone adaptável (frente, fundo, monocromático) em SVG e as prévias em PNG."""
import math, sys
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.boundsPen import BoundsPen
import cairosvg

OUT = sys.argv[1]
FONT = TTFont("/usr/share/fonts/opentype/inter/Inter-Bold.otf")
GS = FONT.getGlyphSet()
CMAP = FONT.getBestCmap()

def _bounds(ch):
    bp = BoundsPen(GS); GS[CMAP[ord(ch)]].draw(bp)
    return bp.bounds

CAP = 7.0  # altura das maiúsculas em dp: um tamanho só de fonte para f, g e ENTER
SCALE = CAP / (_bounds("E")[3] - _bounds("E")[1])

def glyph(ch, cx, cy, scale=None):
    """Caminho SVG do caractere, todos na mesma escala, com a caixa centrada em (cx, cy)."""
    x0, y0, x1, y1 = _bounds(ch)
    s = scale or SCALE
    tx = cx - (x0 + x1) / 2 * s
    ty = cy + (y0 + y1) / 2 * s
    sp = SVGPathPen(GS)
    GS[CMAP[ord(ch)]].draw(TransformPen(sp, (s, 0, 0, -s, tx, ty)))
    return sp.getCommands()

def circle(cx, cy, r):
    return f"M{cx - r},{cy}a{r},{r} 0 1,0 {2*r},0a{r},{r} 0 1,0 {-2*r},0z"

def pill(x, y, w, h):
    r = w / 2
    return (f"M{x},{y + r}a{r},{r} 0 0,1 {w},0v{h - 2*r}a{r},{r} 0 0,1 {-w},0z")

# grade em 108 x 108, como a referência: dois círculos iguais, pílula com a largura de um círculo e
# a altura dos dois mais o vão, vãos iguais; o conjunto ocupa ~76% do ícone visível (72 dp)
D = 25.9           # diâmetro dos círculos e largura da pílula
GAP = 3.1          # vão entre as teclas
SIDE = 2 * D + GAP
X0 = 54 - SIDE / 2
Y0 = 54 - SIDE / 2
F = (X0 + D / 2, Y0 + D / 2, D / 2)
G = (X0 + D / 2, Y0 + D + GAP + D / 2, D / 2)
P = (X0 + D + GAP, Y0, D, SIDE)

# f e g maiores que o ENTER (pedido dele), na mesma escala entre si: f com ~46% do diâmetro
FG_SCALE = 0.46 * D / (_bounds("f")[3] - _bounds("f")[1])
f_glyph = glyph("f", F[0], F[1], FG_SCALE)
g_glyph = glyph("g", G[0], G[1], FG_SCALE)
letters = "ENTER"
step = CAP * 1.26
y_first = P[1] + P[3] / 2 - step * 2
enter_glyphs = "".join(glyph(ch, P[0] + P[2] / 2, y_first + k * step) for k, ch in enumerate(letters))

shapes = {
    "f": (circle(*F), f_glyph, ("#FFB547", "#EE8400")),
    "g": (circle(*G), g_glyph, ("#5EA6FF", "#2C6BE8")),
    "enter": (pill(*P), enter_glyphs, ("#3B3B40", "#101012")),
}
bounds = {"f": (F[1] - F[2], F[1] + F[2]), "g": (G[1] - G[2], G[1] + G[2]), "enter": (P[1], P[1] + P[3])}

def defs():
    out = ["<defs>",
           '<linearGradient id="bg" x1="0" y1="0" x2="0" y2="108" gradientUnits="userSpaceOnUse">'
           '<stop offset="0" stop-color="#F5F6F9"/><stop offset="1" stop-color="#E2E5EB"/></linearGradient>']
    for k, (_, _, (c0, c1)) in shapes.items():
        y0, y1 = bounds[k]
        out.append(f'<linearGradient id="g_{k}" x1="0" y1="{y0}" x2="0" y2="{y1}" gradientUnits="userSpaceOnUse">'
                   f'<stop offset="0" stop-color="{c0}"/><stop offset="1" stop-color="{c1}"/></linearGradient>')
    out.append("</defs>")
    return "".join(out)

def background_svg():
    return '<rect x="0" y="0" width="108" height="108" fill="url(#bg)"/>'

def foreground_svg():
    parts = []
    for k, (shape, _, _) in shapes.items():  # sombra suave deslocada
        parts.append(f'<path d="{shape}" fill="#000000" fill-opacity="0.10" transform="translate(0,1.6)"/>')
        parts.append(f'<path d="{shape}" fill="#000000" fill-opacity="0.06" transform="translate(0,2.8)"/>')
    for k, (shape, glyphs, _) in shapes.items():
        parts.append(f'<path d="{shape}" fill="url(#g_{k})"/>')
        parts.append(f'<path d="{glyphs}" fill="#FFFFFF"/>')
    return "".join(parts)

def mono_svg(color="#000000"):
    return "".join(f'<path d="{shape} {glyphs}" fill="{color}" fill-rule="evenodd"/>' for shape, glyphs, _ in shapes.values())

def svg(body, view="0 0 108 108", extra_defs=""):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{view}" width="512" height="512">'
            f'{defs()}{extra_defs}{body}</svg>')

def squircle(cx=54, cy=54, r=36, n=4.2, steps=180):
    pts = []
    for k in range(steps):
        t = 2 * math.pi * k / steps
        c, s = math.cos(t), math.sin(t)
        x = cx + r * math.copysign(abs(c) ** (2 / n), c)
        y = cy + r * math.copysign(abs(s) ** (2 / n), s)
        pts.append(f"{x:.3f},{y:.3f}")
    return "M" + "L".join(pts) + "Z"

def masked(mask_path, body):
    clip = f'<clipPath id="m"><path d="{mask_path}"/></clipPath>'
    return svg(f'<g clip-path="url(#m)">{body}</g>', view="18 18 72 72", extra_defs=clip)

def png(name, data):
    cairosvg.svg2png(bytestring=data.encode(), write_to=f"{OUT}/{name}.png", output_width=512, output_height=512)

png("1_frente", svg(foreground_svg()))
png("2_fundo", svg(background_svg()))
png("3_monocromatico", svg(mono_svg()))
full = background_svg() + foreground_svg()
png("4_icone_squircle", masked(squircle(), full))
png("5_icone_redondo", masked(circle(54, 54, 36), full))
# ícone temático: o sistema pinta a camada monocromática sobre um fundo da paleta
themed = '<rect x="0" y="0" width="108" height="108" fill="#E9DDFF"/>' + mono_svg("#4F378B")
png("6_icone_tematico", masked(squircle(), themed))
open(f"{OUT}/paths.txt", "w").write(repr({k: (s, g) for k, (s, g, _) in shapes.items()}))
print("ok")

# ---------------------------------------------------------------- exportar vector drawables do Android
if len(sys.argv) > 2:
    RES = sys.argv[2]
    NS = ('xmlns:android="http://schemas.android.com/apk/res/android" '
          'xmlns:aapt="http://schemas.android.com/aapt"')
    def vec(body):
        return (f'<?xml version="1.0" encoding="utf-8"?>\n<vector {NS}\n    android:width="108dp" android:height="108dp"\n'
                f'    android:viewportWidth="108" android:viewportHeight="108">\n{body}</vector>\n')
    def grad(y0, y1, c0, c1):
        return (f'        <aapt:attr name="android:fillColor">\n'
                f'            <gradient android:type="linear" android:startX="0" android:startY="{y0:.3f}" '
                f'android:endX="0" android:endY="{y1:.3f}">\n'
                f'                <item android:offset="0" android:color="#FF{c0[1:]}"/>\n'
                f'                <item android:offset="1" android:color="#FF{c1[1:]}"/>\n'
                f'            </gradient>\n        </aapt:attr>\n')
    bg = ('    <path android:pathData="M0,0h108v108h-108z">\n' + grad(0, 108, "#F5F6F9", "#E2E5EB") + '    </path>\n')
    fg = []
    for shape, _, _ in shapes.values():
        for dy, a in ((1.6, 0.10), (2.8, 0.06)):
            fg.append(f'    <group android:translateY="{dy}">\n        <path android:pathData="{shape}" '
                      f'android:fillColor="#FF000000" android:fillAlpha="{a}"/>\n    </group>\n')
    for k, (shape, glyphs, (c0, c1)) in shapes.items():
        y0, y1 = bounds[k]
        fg.append(f'    <path android:pathData="{shape}">\n' + grad(y0, y1, c0, c1) + '    </path>\n')
        fg.append(f'    <path android:pathData="{glyphs}" android:fillColor="#FFFFFFFF"/>\n')
    mono = "".join(f'    <path android:pathData="{shape} {glyphs}" android:fillColor="#FF000000" '
                   f'android:fillType="evenOdd"/>\n' for shape, glyphs, _ in shapes.values())
    open(f"{RES}/drawable/ic_launcher_background.xml", "w").write(vec(bg))
    open(f"{RES}/drawable/ic_launcher_foreground.xml", "w").write(vec("".join(fg)))
    open(f"{RES}/drawable/ic_launcher_monochrome.xml", "w").write(vec(mono))
    print("vetores exportados")
