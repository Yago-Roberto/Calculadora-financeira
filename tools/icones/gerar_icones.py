# SPDX-License-Identifier: Apache-2.0
# Copyright (C) 2026 Yago Roberto Reis Costa
"""Gera os seis ícones da interface (desenho próprio, no estilo das linhas finas e cantos redondos da One UI).

Cada ícone é descrito por traços numa grade de 24×24, com a mesma espessura e pontas redondas.
Saídas:
  app/src/main/res/drawable/ic_*.xml   vetores do Android
  --previa PASTA                       SVG e PNG de cada ícone e prévias claro/escuro no contexto das telas

Uso: python3 tools/icones/gerar_icones.py [--previa PASTA]   (a prévia requer cairosvg)
"""
import argparse
import math
import pathlib

TRACO = 1.6  # espessura do traço, em unidades da grade de 24

# Cada ícone: lista de (caminho SVG, preenchido?). Os caminhos usam só M, L, H, V, A e Z,
# que valem igual no SVG e no pathData do Android.
def _circulo(cx, cy, r):
    return f"M{cx - r:g},{cy:g} A{r:g},{r:g} 0 1 0 {cx + r:g},{cy:g} A{r:g},{r:g} 0 1 0 {cx - r:g},{cy:g} Z"


def _retangulo_redondo(x, y, w, h, r):
    return (f"M{x + r:g},{y:g} H{x + w - r:g} A{r:g},{r:g} 0 0 1 {x + w:g},{y + r:g} V{y + h - r:g} "
            f"A{r:g},{r:g} 0 0 1 {x + w - r:g},{y + h:g} H{x + r:g} A{r:g},{r:g} 0 0 1 {x:g},{y + h - r:g} "
            f"V{y + r:g} A{r:g},{r:g} 0 0 1 {x + r:g},{y:g} Z")


def _historico():
    # relógio aberto em cima à esquerda, com a seta voltando no sentido anti-horário
    r, c = 8.25, 12.0
    a0, a1 = math.radians(-150), math.radians(-200)  # do início do arco (perto das 10h) até o fim (perto das 8h)
    p0 = (c + r * math.cos(a0), c + r * math.sin(a0))
    p1 = (c + r * math.cos(a1), c + r * math.sin(a1))
    arco = f"M{p0[0]:.3f},{p0[1]:.3f} A{r:g},{r:g} 0 1 1 {p1[0]:.3f},{p1[1]:.3f}"
    # ponta da seta no início do arco, apontando no sentido anti-horário (para baixo e à esquerda)
    t = (math.sin(a0), -math.cos(a0))
    asa, abre = 3.0, math.radians(42)
    asas = []
    for sinal in (1, -1):
        ang = math.atan2(-t[1], -t[0]) + sinal * abre
        asas.append((p0[0] + asa * math.cos(ang), p0[1] + asa * math.sin(ang)))
    seta = f"M{asas[0][0]:.3f},{asas[0][1]:.3f} L{p0[0]:.3f},{p0[1]:.3f} L{asas[1][0]:.3f},{asas[1][1]:.3f}"
    ponteiros = "M12,8 V12 L14.75,13.75"
    return [(arco, False), (seta, False), (ponteiros, False)]


ICONES = {
    "ic_back": [("M19,12 H5.5", False), ("M11,6.25 L5.25,12 L11,17.75", False)],
    "ic_chevron": [("M6.5,9.5 L12,15 L17.5,9.5", False)],
    "ic_close": [("M6.5,6.5 L17.5,17.5", False), ("M17.5,6.5 L6.5,17.5", False)],
    "ic_info": [(_circulo(12, 12, 8.5), False), ("M12,11 V16.5", False), (_circulo(12, 7.85, 1.05), True)],
    "ic_history": _historico(),
    "ic_stack": [(_retangulo_redondo(4.5, 13.25, 15, 6.5, 2.25), False), ("M6.75,9.5 H17.25", False),
                 ("M9,5.75 H15", False)],
}

CABECALHO = "<!-- Desenho próprio, Apache-2.0. Gerado por tools/icones/gerar_icones.py; não edite à mão. -->\n"


def vetor_android(partes):
    linhas = [CABECALHO,
              '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" '
              'android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">\n']
    for d, cheio in partes:
        if cheio:
            linhas.append(f'    <path android:fillColor="#FF000000" android:pathData="{d}"/>\n')
        else:
            linhas.append(f'    <path android:fillColor="#00000000" android:strokeColor="#FF000000" '
                          f'android:strokeWidth="{TRACO:g}" android:strokeLineCap="round" '
                          f'android:strokeLineJoin="round" android:pathData="{d}"/>\n')
    linhas.append("</vector>\n")
    return "".join(linhas)


def grupo_svg(partes, cor, x, y, tamanho):
    s = tamanho / 24
    out = [f'<g transform="translate({x:g},{y:g}) scale({s:g})">']
    for d, cheio in partes:
        if cheio:
            out.append(f'<path d="{d}" fill="{cor}"/>')
        else:
            out.append(f'<path d="{d}" fill="none" stroke="{cor}" stroke-width="{TRACO:g}" '
                       'stroke-linecap="round" stroke-linejoin="round"/>')
    out.append("</g>")
    return "".join(out)


def _texto(x, y, t, cor, tam=15, peso=400, ancora="start"):
    return (f'<text x="{x}" y="{y}" fill="{cor}" font-family="Roboto, Noto Sans, DejaVu Sans, sans-serif" '
            f'font-size="{tam}" font-weight="{peso}" text-anchor="{ancora}">{t}</text>')


def previa(escuro):
    """Prévia em px de tela (1 dp = 2 px): ícones grandes e as quatro telas onde eles aparecem."""
    fundo = "#000000" if escuro else "#F6F6F6"
    texto = "#FAFAFA" if escuro else "#111111"
    sec = "#A0A0A0" if escuro else "#6B6B6B"
    cartao = "#252525" if escuro else "#FAFAFA"
    pilula = "#2A2A2A" if escuro else "#FFFFFF"
    ativo = "#3A3A3A" if escuro else "#E9E9E9"
    k = 2
    L, A = 1500, 1080
    g = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{L}" height="{A}" viewBox="0 0 {L} {A}">',
         f'<rect width="{L}" height="{A}" fill="{fundo}"/>',
         _texto(60, 70, "Ícones da interface" + (" · escuro" if escuro else " · claro"), texto, 30, 600)]
    nomes = [("ic_back", "Voltar"), ("ic_chevron", "Abrir/fechar"), ("ic_close", "Fechar"),
             ("ic_history", "Histórico"), ("ic_info", "Sobre"), ("ic_stack", "Pilha")]
    for i, (n, rot) in enumerate(nomes):
        x = 60 + i * 235
        g.append(f'<rect x="{x}" y="110" width="205" height="205" rx="40" fill="{cartao}"/>')
        g.append(grupo_svg(ICONES[n], texto, x + 42, 140, 120))
        g.append(_texto(x + 102, 350, rot, sec, 20, 400, "middle"))
        g.append(grupo_svg(ICONES[n], texto, x + 66, 380, 27 * k * 0.66))
        g.append(grupo_svg(ICONES[n], texto, x + 116, 384, 24 * k * 0.5))
    g.append(_texto(60, 470, "Nas telas (tamanho real em dp × 2)", sec, 20))

    # 1. topo da calculadora: histórico à esquerda, Sobre à direita
    x0, y0, w = 60, 500, 420
    g.append(f'<rect x="{x0}" y="{y0}" width="{w}" height="250" rx="28" fill="{fundo}" stroke="{ativo}" stroke-width="2"/>')
    g.append(grupo_svg(ICONES["ic_history"], texto, x0 + 26, y0 + 26, 27 * k))
    g.append(grupo_svg(ICONES["ic_info"], texto, x0 + w - 26 - 54, y0 + 26, 27 * k))
    g.append(_texto(x0 + w - 30, y0 + 190, "1.234,56", texto, 64, 300, "end"))
    g.append(_texto(x0 + 20, y0 + 236, "Calculadora", sec, 18))

    # 2. painel do histórico: fechar no topo e barra em pílula com histórico e pilha
    x0 = 520
    g.append(f'<rect x="{x0}" y="{y0}" width="{w}" height="250" rx="28" fill="{cartao}"/>')
    g.append(_texto(x0 + 28, y0 + 58, "Histórico", texto, 28, 500))
    g.append(grupo_svg(ICONES["ic_close"], sec, x0 + w - 28 - 54, y0 + 22, 27 * k))
    px, py, pw, ph = x0 + 16, y0 + 150, w - 32, 76
    g.append(f'<rect x="{px + 2}" y="{py + 5}" width="{pw}" height="{ph}" rx="38" fill="#000" opacity="0.12"/>')
    g.append(f'<rect x="{px}" y="{py}" width="{pw}" height="{ph}" rx="38" fill="{pilula}"/>')
    g.append(f'<rect x="{px + 8}" y="{py + 8}" width="{pw / 2 - 8}" height="{ph - 16}" rx="30" fill="{ativo}"/>')
    g.append(grupo_svg(ICONES["ic_history"], texto, px + 26, py + 22, 32))
    g.append(_texto(px + 66, py + 46, "Histórico", texto, 19))
    g.append(grupo_svg(ICONES["ic_stack"], texto, px + pw / 2 + 18, py + 22, 32))
    g.append(_texto(px + pw / 2 + 58, py + 46, "Pilha e memória", texto, 19))

    # 3. Sobre: voltar e informações do app
    x0 = 980
    g.append(f'<rect x="{x0}" y="{y0}" width="{w}" height="250" rx="28" fill="{fundo}" stroke="{ativo}" stroke-width="2"/>')
    g.append(grupo_svg(ICONES["ic_back"], texto, x0 + 26, y0 + 26, 28 * k))
    g.append(grupo_svg(ICONES["ic_info"], texto, x0 + w - 26 - 56, y0 + 26, 28 * k))
    g.append(_texto(x0 + w / 2, y0 + 165, "Calculadora Financeira", texto, 34, 300, "middle"))
    g.append(_texto(x0 + w / 2, y0 + 205, "Versão 1.0", sec, 19, 400, "middle"))

    # 4. licenças: voltar no topo e seta em cada cartão
    x0, y0 = 60, 790
    g.append(f'<rect x="{x0}" y="{y0}" width="1340" height="240" rx="28" fill="{fundo}" stroke="{ativo}" stroke-width="2"/>')
    g.append(grupo_svg(ICONES["ic_back"], texto, x0 + 26, y0 + 22, 28 * k))
    g.append(_texto(x0 + 96, y0 + 60, "Licenças de código aberto", texto, 30))
    for j, (nome, det, giro) in enumerate([("Calculadora Financeira", "Yago Roberto Reis Costa · Apache License 2.0", 0),
                                           ("AndroidX, Jetpack Compose", "Android Open Source Project · Apache 2.0", 180)]):
        cx = x0 + 28 + j * 660
        g.append(f'<rect x="{cx}" y="{y0 + 100}" width="630" height="110" rx="44" fill="{cartao}"/>')
        g.append(_texto(cx + 36, y0 + 150, nome, texto, 26))
        g.append(_texto(cx + 36, y0 + 184, det, sec, 19))
        cxi, cyi = cx + 630 - 36 - 40, y0 + 135
        g.append(f'<g transform="rotate({giro} {cxi + 20} {cyi + 20})">'
                 + grupo_svg(ICONES["ic_chevron"], sec, cxi, cyi, 40) + "</g>")
    g.append("</svg>")
    return "".join(g)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--previa", type=pathlib.Path)
    args = ap.parse_args()
    raiz = pathlib.Path(__file__).resolve().parents[2]
    dest = raiz / "app/src/main/res/drawable"
    for nome, partes in ICONES.items():
        (dest / f"{nome}.xml").write_text(vetor_android(partes), encoding="utf-8")
    if args.previa:
        import cairosvg
        args.previa.mkdir(parents=True, exist_ok=True)
        for nome, partes in ICONES.items():
            svg = ('<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24">'
                   + grupo_svg(partes, "#000", 0, 0, 24) + "</svg>")
            (args.previa / f"{nome}.svg").write_text(svg, encoding="utf-8")
        for escuro, nome in [(False, "previa-claro"), (True, "previa-escuro")]:
            svg = previa(escuro)
            cairosvg.svg2png(bytestring=svg.encode(), write_to=str(args.previa / f"{nome}.png"))


if __name__ == "__main__":
    main()
