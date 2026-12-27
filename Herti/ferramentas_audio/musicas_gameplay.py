#!/usr/bin/env python3
"""
Três propostas ORIGINAIS de música de fundo para a partida (gameplay), geradas por código.
Cada uma segue só o *estilo* de um jogo de referência (gênero, instrumentação, andamento);
nenhuma melodia, harmonia ou trecho das trilhas originais é usado.

  A) "Fenda Arcana"   - estilo MOBA de fantasia (ref.: League of Legends): orquestral épico
                        e misterioso, ostinato de cordas, coro, trompas, taikos.
  B) "Arena de Duelo" - estilo duelo de anime (ref.: Yu-Gi-Oh! Duel Links): rápido,
                        bateria de rock, baixo sintetizado, guitarra, metais e lead heroico.
  C) "Taverna"        - estilo taverna aconchegante (ref.: Hearthstone): alaúde, rabeca,
                        baixo dedilhado e bodhrán em compasso ternário.

Uso:  python3 ferramentas_audio/musicas_gameplay.py [pasta_saida]
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sintetizar_sons as s  # noqa: E402
from sintetizar_sons import (TAXA, acorde, coro, decai, env, mix, montar_loop, mult,  # noqa: E402
                             nota, passa_alta, passa_baixa, passa_faixa, ruido, salvar, sino, tom)


# ---------------------------------------------------------------- instrumentos

def ks(seg, n, brilho=0.6, amortecer=0.996, semente=1):
    """Corda dedilhada (Karplus-Strong): alaúde, violão, harpa, baixo acústico."""
    f = nota(n)
    # O filtro de média atrasa meia amostra: compensa para a nota sair afinada.
    periodo = max(2, int(round(TAXA / f - 0.5)))
    rnd = random.Random(semente + n * 31)
    buf = [rnd.uniform(-1, 1) for _ in range(periodo)]
    # Excitação mais escura -> som mais macio.
    for _ in range(int((1 - brilho) * 4)):
        buf = [(buf[i] + buf[i - 1]) * 0.5 for i in range(periodo)]
    total = int(seg * TAXA)
    out = [0.0] * total
    for i in range(total):
        j = i % periodo
        v = buf[j]
        out[i] = v
        buf[j] = amortecer * 0.5 * (v + buf[j - 1])
    return out


def bumbo(seg=0.5, forca=1.0):
    corpo = mult(tom(seg, 120, "seno", freq_fim=45, curva=0.35), decai(int(seg * TAXA), 0.13))
    clique = mult(passa_baixa(ruido(seg, 11), 3000), decai(int(seg * TAXA), 0.004))
    return [(a + b * 0.35) * forca for a, b in zip(corpo, clique)]


def caixa(seg=0.3, forca=1.0, semente=21):
    corpo = mult(tom(seg, 210, "tri", freq_fim=170), decai(int(seg * TAXA), 0.05))
    esteira = mult(passa_alta(ruido(seg, semente), 1500), decai(int(seg * TAXA), 0.07))
    return [(a * 0.5 + b * 0.8) * forca for a, b in zip(corpo, esteira)]


def chimbal(seg=0.08, forca=1.0, semente=31, aberto=False):
    tau = 0.09 if aberto else 0.018
    return [v * forca for v in mult(passa_alta(ruido(seg, semente), 6500), decai(int(seg * TAXA), tau))]


def prato(seg=1.6, forca=1.0):
    return [v * forca for v in mult(passa_alta(ruido(seg, 41), 4500), decai(int(seg * TAXA), 0.5))]


def taiko(seg=1.0, forca=1.0, grave=58):
    corpo = mult(tom(seg, grave * 1.6, "seno", freq_fim=grave, curva=0.25), decai(int(seg * TAXA), 0.3))
    pele = mult(passa_baixa(ruido(seg, 51), 900), decai(int(seg * TAXA), 0.03))
    return [(a + b * 0.6) * forca for a, b in zip(corpo, pele)]


def bodhran(seg=0.4, forca=1.0, grave=95):
    corpo = mult(tom(seg, grave * 1.3, "seno", freq_fim=grave, curva=0.3), decai(int(seg * TAXA), 0.09))
    pele = mult(passa_faixa(ruido(seg, 61), 700, 0.8), decai(int(seg * TAXA), 0.02))
    return [(a + b * 0.5) * forca for a, b in zip(corpo, pele)]


def pandeirola(seg=0.15, forca=1.0, semente=71):
    return [v * forca for v in mult(passa_faixa(ruido(seg, semente), 7500, 0.5), decai(int(seg * TAXA), 0.04))]


def baixo_synth(seg, n, corte=520):
    v = passa_baixa(tom(seg, nota(n), "serra"), corte)
    sub = tom(seg, nota(n), "seno")
    v = [a * 0.7 + b * 0.5 for a, b in zip(v, sub)]
    return mult(v, env(len(v), 0.005, 0.08, 0.7, 0.03, 0.7))


def guitarra(seg, n):
    """Power chord (raiz + quinta + oitava) com distorção suave."""
    v = [0.0] * int(seg * TAXA)
    for k, iv in enumerate((0, 7, 12)):
        for det in (-0.003, 0.003):
            o = tom(seg, nota(n + iv) * (1 + det), "serra", fase=k)
            v = [a + b for a, b in zip(v, o)]
    v = [math.tanh(x * 1.8) for x in v]
    v = passa_baixa(v, 2400)
    return mult(v, env(len(v), 0.004, 0.06, 0.55, 0.04, 0.55))


def metais(seg, notas):
    v = acorde(seg, [nota(n) for n in notas], "serra", 2600)
    return mult(v, env(len(v), 0.012, 0.1, 0.5, 0.08, 0.5))


def lead(seg, n):
    """Lead de sintetizador heroico: serra + quadrada filtradas, vibrato atrasado."""
    f = nota(n)
    total = int(seg * TAXA)
    out = []
    ph1 = ph2 = 0.0
    for i in range(total):
        t = i / TAXA
        vib = 1 + 0.006 * math.sin(2 * math.pi * 5.5 * t) * min(1.0, t / 0.25)
        ph1 += 2 * math.pi * f * vib / TAXA
        ph2 += 2 * math.pi * f * 1.004 * vib / TAXA
        serra = 2 * ((ph1 / (2 * math.pi)) % 1.0) - 1
        quad = 1.0 if math.sin(ph2) >= 0 else -1.0
        out.append(serra * 0.6 + quad * 0.3)
    out = passa_baixa(out, 3200)
    return mult(out, env(total, 0.01, 0.12, 0.75, 0.08, 0.75))


def trompa(seg, n):
    f = nota(n)
    v = [a * 0.7 + b * 0.35 for a, b in zip(tom(seg, f, "seno"), tom(seg, f, "serra"))]
    v = passa_baixa(v, 1100)
    return mult(v, env(len(v), 0.35, 0.3, 0.8, 0.5, 0.8))


def cordas(seg, notas, corte=1600, ataque=0.8):
    v = acorde(seg, [nota(n) for n in notas], "serra", corte)
    vib = tom(seg, 5.0)
    v = [a * (0.95 + 0.05 * b) for a, b in zip(v, vib)]
    return mult(v, env(len(v), ataque, 0.4, 0.85, ataque, 0.85))


def spiccato(seg, n):
    v = passa_baixa(tom(seg, nota(n), "serra"), 1100)
    return mult(v, env(len(v), 0.008, 0.05, 0.35, 0.06, 0.35))


def rabeca(seg, n):
    """Rabeca/violino folk: serra com vibrato e corpo em formantes."""
    f = nota(n)
    total = int(seg * TAXA)
    out = []
    ph = 0.0
    for i in range(total):
        t = i / TAXA
        vib = 1 + 0.008 * math.sin(2 * math.pi * 6.0 * t) * min(1.0, t / 0.15)
        ph += 2 * math.pi * f * vib / TAXA
        out.append(2 * ((ph / (2 * math.pi)) % 1.0) - 1)
    corpo = [a * 0.6 + b * 0.5 for a, b in zip(passa_faixa(out, 900, 0.9), passa_faixa(out, 2600, 0.7))]
    return mult(corpo, env(total, 0.05, 0.1, 0.8, 0.08, 0.8))


# ---------------------------------------------------------------- A) Fenda Arcana

def musica_fenda_arcana():
    # Ré menor, 84 bpm, 16 compassos (~45,7 s). Dm | Bb | F | C (um por compasso).
    prog = [(38, [62, 65, 69]), (34, [62, 65, 70]), (41, [60, 65, 69]), (36, [60, 64, 67])]
    # Tema da trompa (original), notas longas: (nota, tempos)
    tema = [(69, 3), (67, 1), (65, 4), (62, 2), (65, 2), (64, 4),
            (69, 3), (72, 1), (70, 4), (69, 2), (67, 2), (69, 4)]

    def gerar(sinal, batida):
        compasso = 4 * batida
        for c in range(16):
            baixo, notas = prog[c % 4]
            t0 = c * compasso
            # Ostinato de cordas graves em colcheias (raiz, raiz, quinta, raiz...).
            padrao = [0, 0, 7, 0, 12, 0, 7, 0]
            for k, iv in enumerate(padrao):
                mix(sinal, spiccato(batida * 0.45, baixo + iv), t0 + k * batida / 2, 0.075 if k % 2 else 0.1)
            # Contrabaixo longo.
            cb = passa_baixa(tom(compasso, nota(baixo - 12), "tri"), 200)
            mix(sinal, mult(cb, env(len(cb), 0.2, 0.3, 0.85, 0.4, 0.85)), t0, 0.22)
            # Cordas sustentadas.
            mix(sinal, cordas(compasso + 0.8, notas, 1400), t0, 0.045)
            # Coro a partir do compasso 5.
            if c >= 4:
                mix(sinal, coro(compasso + 1.0, [n - 12 for n in notas]), t0, 0.045)
            # Taikos: 1 e "e" do 3; virada no fim de cada 4 compassos.
            mix(sinal, taiko(1.0, 1.0), t0, 0.32)
            mix(sinal, taiko(0.8, 0.6, 70), t0 + 2.5 * batida, 0.22)
            if c % 4 == 3:
                for k in range(4):
                    mix(sinal, taiko(0.5, 0.4 + 0.15 * k, 80), t0 + (3 + k * 0.25) * batida, 0.18)
            # Brilho de harpa/celesta a cada 2 compassos.
            if c % 2 == 0:
                for k, n in enumerate([notas[0] + 12, notas[1] + 12, notas[2] + 12, notas[1] + 24]):
                    mix(sinal, passa_baixa(sino(1.8, nota(n), 0.3), 3000), t0 + (2 + k * 0.5) * batida, 0.025)
        # Trompas com o tema na segunda metade (compassos 9-16).
        t = 8 * compasso
        for n, tempos in tema:
            mix(sinal, trompa(tempos * batida + 0.3, n - 12), t, 0.11)
            t += tempos * batida

    return montar_loop(16, 84, gerar, 0.35, 1.6)


# ---------------------------------------------------------------- B) Arena de Duelo

def musica_arena_duelo():
    # Lá menor, 140 bpm, 16 compassos (~27,4 s). Am | F | G | E
    prog = [(45, [57, 60, 64]), (41, [57, 60, 65]), (43, [55, 59, 62]), (40, [56, 59, 64])]
    # Melodia heroica original para o lead (compassos 9-16): (nota, tempos)
    melodia = [(76, 1.5), (74, 0.5), (72, 1), (71, 1), (72, 2), (69, 2),
               (71, 1.5), (72, 0.5), (74, 1), (76, 1), (74, 3), (71, 1),
               (76, 1.5), (79, 0.5), (77, 1), (76, 1), (74, 2), (72, 2),
               (71, 1), (72, 1), (74, 1), (76, 1), (80, 4)]

    def gerar(sinal, batida):
        compasso = 4 * batida
        for c in range(16):
            baixo, notas = prog[c % 4]
            t0 = c * compasso
            # Bateria: bumbo 1 e 3 (+ "e" do 3), caixa 2 e 4, chimbal em colcheias.
            for k in range(8):
                mix(sinal, chimbal(0.08, 1.0 if k % 2 == 0 else 0.6, 31 + k), t0 + k * batida / 2, 0.06)
            mix(sinal, bumbo(), t0, 0.5)
            mix(sinal, bumbo(), t0 + 2 * batida, 0.45)
            mix(sinal, bumbo(0.5, 0.7), t0 + 2.5 * batida, 0.3)
            mix(sinal, caixa(), t0 + batida, 0.28)
            if c % 8 == 7:
                for k in range(4):
                    mix(sinal, caixa(0.25, 0.6 + 0.1 * k, 23 + k), t0 + (3 + k * 0.25) * batida, 0.22)
            else:
                mix(sinal, caixa(), t0 + 3 * batida, 0.28)
            if c % 8 == 0:
                mix(sinal, prato(), t0, 0.08)
            # Baixo sintetizado em colcheias (oitava alternada).
            for k in range(8):
                n = baixo - 12 + (12 if k % 2 else 0)
                mix(sinal, baixo_synth(batida * 0.45, n), t0 + k * batida / 2, 0.16)
            # Guitarra: palhetada em colcheias com acento no 1 e no "e" do 2.
            for k in range(8):
                ac = 1.0 if k in (0, 3, 6) else 0.55
                mix(sinal, guitarra(batida * 0.42, baixo), t0 + k * batida / 2, 0.035 * ac)
            # Metais em contratempo nos compassos 1-8.
            if c < 8:
                for k in (1.5, 3.5):
                    mix(sinal, metais(batida * 0.4, notas), t0 + k * batida, 0.05)
            else:
                mix(sinal, cordas(compasso, notas, 2200, 0.15), t0, 0.03)
        # Lead heroico na segunda metade.
        t = 8 * compasso
        for n, tempos in melodia:
            mix(sinal, lead(tempos * batida * 0.95, n), t, 0.06)
            t += tempos * batida

    return montar_loop(16, 140, gerar, 0.18, 1.1)


# ---------------------------------------------------------------- C) Taverna

def musica_taverna():
    # Sol maior (com toque mixolídio), 3/4 a 120 bpm, 24 compassos (36 s).
    # G | C | D | G | Em | C | D | D  (x3, com variação)
    prog = [(43, [55, 59, 62]), (48, [55, 60, 64]), (50, [54, 57, 62]), (43, [55, 59, 62]),
            (40, [52, 55, 59]), (48, [55, 60, 64]), (50, [54, 57, 62]), (50, [53, 57, 62])]
    # Melodia original da rabeca (compassos 9-24), em tempos de semínima.
    melodia = [(74, 1), (76, 1), (78, 1), (79, 2), (74, 1), (76, 1.5), (74, 0.5), (72, 1), (74, 3),
               (71, 1), (72, 1), (74, 1), (76, 2), (72, 1), (74, 2), (72, 0.5), (71, 0.5), (69, 3),
               (74, 1), (76, 1), (78, 1), (79, 2), (81, 1), (79, 1.5), (77, 0.5), (76, 1), (74, 3),
               (72, 1), (71, 1), (69, 1), (71, 2), (72, 1), (69, 2), (66, 1), (67, 3)]

    def gerar(sinal, batida):
        compasso = 3 * batida
        for c in range(24):
            baixo, notas = prog[c % 8]
            t0 = c * compasso
            # Alaúde: arpejo em colcheias (6 por compasso).
            arpejo = [notas[0], notas[1], notas[2], notas[1] + 12, notas[2], notas[1]]
            for k, n in enumerate(arpejo):
                mix(sinal, ks(1.0, n, 0.55, 0.995, c * 7 + k), t0 + k * batida / 2, 0.09 if k else 0.12)
            # Baixo dedilhado no 1º tempo e quinta no 3º.
            mix(sinal, passa_baixa(ks(1.4, baixo - 12, 0.3, 0.997, c), 600), t0, 0.32)
            mix(sinal, passa_baixa(ks(0.9, baixo - 5, 0.3, 0.996, c + 99), 600), t0 + 2 * batida, 0.2)
            # Bodhrán: forte no 1, leves no 2 e 3 (e "e" do 3).
            mix(sinal, bodhran(0.4, 1.0), t0, 0.22)
            mix(sinal, bodhran(0.3, 0.5, 120), t0 + batida, 0.15)
            mix(sinal, bodhran(0.3, 0.5, 120), t0 + 2 * batida, 0.15)
            mix(sinal, bodhran(0.25, 0.35, 130), t0 + 2.5 * batida, 0.12)
            # Pandeirola leve nos contratempos a partir do compasso 9.
            if c >= 8:
                for k in (1, 3, 5):
                    mix(sinal, pandeirola(0.15, 1.0, 71 + k), t0 + k * batida / 2, 0.035)
            # Acordeão/harmônio suave (pad de palheta) segurando o acorde.
            pad = passa_baixa(acorde(compasso + 0.3, [nota(n) for n in notas], "quadrada", 1300), 1100)
            mix(sinal, mult(pad, env(len(pad), 0.15, 0.2, 0.8, 0.2, 0.8)), t0, 0.012)
        # Rabeca com a melodia a partir do compasso 9.
        t = 8 * compasso
        for n, tempos in melodia:
            mix(sinal, rabeca(tempos * batida * 0.97, n), t, 0.075)
            t += tempos * batida

    # montar_loop conta compassos de 4 tempos: 24 compassos de 3/4 = 18 de 4/4.
    return montar_loop(18, 120, gerar, 0.28, 1.2)


# ================================================================ versão 2: ação/combate, bem leve
# Pedido: menos "arcade" (sem leads de onda quadrada/serra brilhante, sem bateria de rock),
# clima de combate, e bem baixinho, quase de fundo. Tudo abafado (filtro final ~1,8 kHz)
# e salvo num volume médio baixo (~-27 dB RMS, contra ~-16 dB da atual).

def pizz(seg, n, brilho=0.35):
    """Pizzicato grave (cello/contrabaixo) via corda dedilhada abafada."""
    return passa_baixa(ks(seg, n, brilho, 0.993, n * 3), 700)


def cordas_curtas(seg, n, corte=750):
    """Cordas em staccato macio (triângulo + seno, sem serra brilhante)."""
    f = nota(n)
    v = [a * 0.6 + b * 0.5 for a, b in zip(tom(seg, f, "tri"), tom(seg, f * 2, "seno"))]
    v = passa_baixa(v, corte)
    return mult(v, env(len(v), 0.012, 0.06, 0.3, 0.06, 0.3))


def pad_escuro(seg, notas, corte=600, ataque=1.5):
    v = acorde(seg, [nota(n) for n in notas], "tri", corte)
    return mult(v, env(len(v), ataque, 0.5, 0.85, ataque, 0.85))


def tambor_abafado(seg=0.6, forca=1.0, grave=62):
    corpo = mult(tom(seg, grave * 1.5, "seno", freq_fim=grave, curva=0.3), decai(int(seg * TAXA), 0.16))
    pele = mult(passa_baixa(ruido(seg, int(grave)), 500), decai(int(seg * TAXA), 0.02))
    return [(a + b * 0.35) * forca for a, b in zip(corpo, pele)]


def escovinha(seg=0.12, forca=1.0, semente=81):
    return [v * forca for v in mult(passa_faixa(ruido(seg, semente), 3000, 0.8), decai(int(seg * TAXA), 0.03))]


def swell_metais(seg, notas):
    """Metais distantes crescendo (sem ataque): só um 'sopro' de tensão."""
    v = acorde(seg, [nota(n) for n in notas], "tri", 700)
    return mult(v, env(len(v), seg * 0.75, 0.0, 1.0, seg * 0.25, 1.0))


def musica_fenda_arcana_v2():
    # A2 "Fenda Arcana — Tensão": Ré menor, 92 bpm, 16 compassos (~41,7 s).
    # Dm | Dm | Bb | C  -> ostinato de cordas em semicolcheias suaves, taiko distante,
    # pad grave e metais que só "respiram" a cada 4 compassos. Sem melodia em primeiro plano.
    prog = [(38, [50, 53, 57]), (38, [50, 53, 57]), (34, [50, 53, 58]), (36, [48, 52, 55])]

    def gerar(sinal, batida):
        compasso = 4 * batida
        for c in range(16):
            baixo, notas = prog[c % 4]
            t0 = c * compasso
            padrao = [0, 12, 7, 12, 0, 12, 7, 15] * 2
            for k, iv in enumerate(padrao):
                mix(sinal, cordas_curtas(batida * 0.22, baixo + 12 + iv, 900), t0 + k * batida / 4,
                    0.1 if k % 4 == 0 else 0.065)
            mix(sinal, pad_escuro(compasso + 1.0, notas, 650), t0, 0.06)
            cb = passa_baixa(tom(compasso, nota(baixo), "tri"), 260)
            mix(sinal, mult(cb, env(len(cb), 0.3, 0.3, 0.85, 0.4, 0.85)), t0, 0.12)
            mix(sinal, taiko(1.2, 1.0, 66), t0, 0.2)
            mix(sinal, taiko(0.8, 0.5, 76), t0 + 2.75 * batida, 0.11)
            if c % 4 == 3:
                mix(sinal, swell_metais(compasso, [n - 12 for n in prog[0][1]]), t0, 0.05)
                for k in range(6):
                    mix(sinal, taiko(0.5, 0.25 + 0.12 * k, 70), t0 + (2.5 + k * 0.25) * batida, 0.1)

    return montar_loop(16, 92, gerar, 0.4, 1.7)


def musica_arena_duelo_v2():
    # B2 "Arena — Confronto": Lá menor, 116 bpm, 16 compassos (~33 s).
    # Pulso de ação contido: pizzicato grave em colcheias, cordas em staccato abafado,
    # tambor de moldura grave no 1 e "e" do 2, escovinha leve, pad tenso (Am / Fmaj7 / Dm / E).
    prog = [(45, [57, 60, 64]), (41, [57, 60, 64]), (38, [57, 62, 65]), (40, [56, 59, 64])]

    def gerar(sinal, batida):
        compasso = 4 * batida
        for c in range(16):
            baixo, notas = prog[c % 4]
            t0 = c * compasso
            for k in range(8):
                n = baixo - 12 + (7 if k in (3, 7) else 0)
                mix(sinal, pizz(0.7, n), t0 + k * batida / 2, 0.16 if k % 2 == 0 else 0.11)
            for k in range(16):
                if k % 4 in (0, 2, 3):
                    n = notas[(k // 2) % 3] - 12
                    mix(sinal, cordas_curtas(batida * 0.2, n, 650), t0 + k * batida / 4, 0.03)
            mix(sinal, pad_escuro(compasso + 0.8, notas, 550, 0.8), t0, 0.04)
            mix(sinal, tambor_abafado(0.7, 1.0), t0, 0.26)
            mix(sinal, tambor_abafado(0.5, 0.6, 70), t0 + 1.5 * batida, 0.16)
            mix(sinal, tambor_abafado(0.6, 0.8), t0 + 2 * batida, 0.2)
            for k in (1, 3):
                mix(sinal, escovinha(0.12, 1.0, 81 + k), t0 + k * batida, 0.05)
            if c % 8 == 7:
                mix(sinal, swell_metais(compasso, [n - 12 for n in notas]), t0, 0.06)

    return montar_loop(16, 116, gerar, 0.32, 1.4)


def musica_taverna_v2():
    # C2 "Taverna — Briga": Mi menor, 6/8 (semínima pontuada = 88 bpm), 32 compassos (~43,6 s).
    # Folk de combate: bodhrán tocando o "galope" de 6/8, alaúde abafado em arpejos,
    # drone grave e rabeca em notas longas e graves bem ao fundo (sem melodia saltitante).
    prog = [(40, [52, 55, 59]), (40, [52, 55, 59]), (36, [52, 55, 60]), (38, [50, 54, 57]),
            (40, [52, 55, 59]), (43, [50, 55, 59]), (38, [50, 54, 57]), (35, [51, 54, 59])]
    longas = [64, 64, 60, 62, 64, 67, 66, 63]

    def gerar(sinal, batida):
        # batida = colcheia; compasso de 6/8 = 6 colcheias.
        compasso = 6 * batida
        total = 32 * compasso
        drone = passa_baixa(tom(total, nota(28), "tri"), 160)
        mix(sinal, drone, 0.0, 0.07)
        for c in range(32):
            baixo, notas = prog[c % 8]
            t0 = c * compasso
            for k, n in enumerate([notas[0], notas[1], notas[2], notas[1], notas[2], notas[1]]):
                mix(sinal, passa_baixa(ks(0.8, n, 0.4, 0.993, c * 11 + k), 1300), t0 + k * batida,
                    0.08 if k in (0, 3) else 0.05)
            mix(sinal, pizz(1.2, baixo - 12), t0, 0.24)
            mix(sinal, pizz(0.9, baixo - 12), t0 + 3 * batida, 0.16)
            for k, forca in ((0, 1.0), (2, 0.45), (3, 0.75), (5, 0.45)):
                mix(sinal, bodhran(0.35, forca, 85 if k in (0, 3) else 115), t0 + k * batida, 0.2)
            if c >= 4:
                mix(sinal, passa_baixa(rabeca(compasso * 0.98, longas[c % 8] - 12), 1200), t0, 0.04)

    return montar_loop(32 * 6 / 4, 88 * 3, gerar, 0.3, 1.3)


def salvar_baixo(nome, sinal, rms_db=-27.0, corte_final=1800):
    """Abafa o conjunto e salva num volume baixo (música de fundo 'quase sem ouvir')."""
    sinal = passa_baixa(passa_baixa(sinal, corte_final), corte_final * 1.3)
    rms = math.sqrt(sum(v * v for v in sinal) / max(1, len(sinal)))
    g = (10 ** (rms_db / 20)) / max(1e-9, rms)
    sinal = [math.tanh(v * g / 0.9) * 0.9 for v in sinal]
    import struct
    import wave
    caminho = os.path.join(s.SAIDA, nome + ".wav")
    with wave.open(caminho, "w") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(TAXA)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, x)) * 32767)) for x in sinal))
    print("ok", nome, "%.2fs" % (len(sinal) / TAXA))


MUSICAS_V2 = {
    "gameplay_v2_a_fenda_arcana": musica_fenda_arcana_v2,
    "gameplay_v2_b_arena_duelo": musica_arena_duelo_v2,
    "gameplay_v2_c_taverna": musica_taverna_v2,
}


MUSICAS = {
    "gameplay_a_fenda_arcana": musica_fenda_arcana,
    "gameplay_b_arena_duelo": musica_arena_duelo,
    "gameplay_c_taverna": musica_taverna,
}

if __name__ == "__main__":
    saida = sys.argv[1] if len(sys.argv) > 1 else s.SAIDA
    s.SAIDA = saida
    os.makedirs(saida, exist_ok=True)
    so = [a for a in sys.argv[2:]]
    if "v1" in so:
        for nome, fn in MUSICAS.items():
            salvar(nome, fn(), 0.7)
    for nome, fn in MUSICAS_V2.items():
        if so and "v1" not in so and not any(x in nome for x in so):
            continue
        salvar_baixo(nome, fn())
