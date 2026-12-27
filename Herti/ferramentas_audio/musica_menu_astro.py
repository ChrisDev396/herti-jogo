#!/usr/bin/env python3
"""
Música do menu do Herti no clima da música de menu do AstroBlitz (Assets/.../Musica/Background.ogg),
composição ORIGINAL feita por código (nenhuma melodia ou trecho copiado).

O que a análise da faixa do AstroBlitz mostrou e foi seguido aqui:
  - ambiente contínuo, SEM batida (só ~0,2 ataques por segundo);
  - quase toda a energia num grave sustentado em Sol (49 Hz, Sol1) o loop inteiro;
  - pad calmo em Sol e Si (Sol maior), com notas vizinhas (Sol#, Fá#, Lá#) dando mistério;
  - som abafado (quase nada acima de 1,5 kHz) e volume estável; loop de ~37 s.
Tradução para fantasia: o grave vira órgão/contrabaixo, o pad vira cordas e coro "ooh",
e os poucos ataques viram notas soltas de harpa ao longe.

Uso: python3 ferramentas_audio/musica_menu_astro.py   -> grava res/raw/musica_menu.wav
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sintetizar_sons import (TAXA, acorde, coro, env, mix, montar_loop, mult, nota,  # noqa: E402
                             passa_baixa, salvar, tom)
from musicas_gameplay import ks  # noqa: E402

BPM = 64
COMPASSOS = 10  # 37,5 s (a do AstroBlitz tem 37,2 s)


def cordas_macias(seg, notas, corte=900, ataque=2.4):
    s = acorde(seg, [nota(n) for n in notas], "serra", corte)
    vib = tom(seg, 0.2)
    s = [v * (0.9 + 0.1 * w) for v, w in zip(s, vib)]
    return mult(s, env(len(s), ataque, 0.8, 0.85, ataque, 0.85))


def gerar(s, batida):
    compasso = 4 * batida
    total = len(s) / TAXA

    # 1) Grave contínuo em Sol (Sol1 = 49 Hz + Sol2 abafado), respirando bem devagar.
    sub = tom(total, nota(31), "seno")
    corpo = passa_baixa(tom(total, nota(43), "tri"), 180)
    respira = tom(total, 1.0 / (5 * compasso))
    mix(s, [(a * 0.95 + b * 0.12) * (0.85 + 0.15 * r) for a, b, r in zip(sub, corpo, respira)], 0.0, 0.55)

    # 2) Pad: Sol (oitavas) + a terça em destaque, que alterna maior/menor (Si / Lá#) e um
    #    vizinho (Sol#) de passagem. Cada bloco dura 2 compassos, com cauda longa.
    tercas = [59, 58, 59, 56, 59]          # Si, Lá#, Si, Sol#, Si
    vozes_altas = [67, 66, 67, 66, 67]     # Sol4, Fá#4, Sol4, Fá#4, Sol4 (coro bem baixo)
    for k in range(5):
        t0 = k * 2 * compasso
        dur = 2 * compasso + 3.0
        mix(s, cordas_macias(dur, [43, 55]), t0, 0.06)
        mix(s, cordas_macias(dur, [tercas[k], tercas[k] - 12], 800), t0, 0.075)
        mix(s, passa_baixa(coro(dur, [vozes_altas[k] - 12, vozes_altas[k]]), 1200), t0, 0.03)

    # 3) Poucas notas de harpa ao longe (~0,2 por segundo), em Sol maior pentatônico.
    soltas = [(1, 2.0, 74), (2, 3.5, 71), (4, 1.0, 79), (5, 2.5, 74),
              (7, 0.5, 76), (8, 2.0, 71), (9, 3.0, 67)]
    for c, tempo, n in soltas:
        mix(s, passa_baixa(ks(3.0, n, brilho=0.4, amortecer=0.997, semente=n), 1600),
            c * compasso + tempo * batida, 0.09)


def musica_menu_astro():
    musica = montar_loop(COMPASSOS, BPM, gerar, 0.42, 1.8)
    # Tudo abafado, como a referência (quase nada acima de 1,5 kHz).
    return passa_baixa(passa_baixa(musica, 1700), 1700)


if __name__ == "__main__":
    salvar("musica_menu", musica_menu_astro(), 0.7)
