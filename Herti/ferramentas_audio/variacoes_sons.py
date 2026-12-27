#!/usr/bin/env python3
"""
Variações para escolha: 3 sons de derrota e 3 sons de moeda (gerados por código).

Uso:  python3 ferramentas_audio/variacoes_sons.py <pasta_saida>
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sintetizar_sons as s  # noqa: E402
from sintetizar_sons import (TAXA, coro, decai, env, fade, mix, mult, nota, passa_alta,  # noqa: E402
                             passa_baixa, passa_faixa, reverb, ruido, salvar, silencio, timpano, tom)
from musicas_gameplay import trompa  # noqa: E402


# ---------------------------------------------------------------- instrumentos

def violoncelo(seg, n, ataque=0.12):
    """Violoncelo: serra com vibrato que entra devagar e corpo de madeira (formantes graves)."""
    f = nota(n)
    total = int(seg * TAXA)
    out = []
    ph = 0.0
    for i in range(total):
        t = i / TAXA
        vib = 1 + 0.007 * math.sin(2 * math.pi * 5.2 * t) * min(1.0, t / 0.35)
        ph += 2 * math.pi * f * vib / TAXA
        out.append(2 * ((ph / (2 * math.pi)) % 1.0) - 1)
    corpo = [a * 0.7 + b * 0.35 for a, b in zip(passa_faixa(out, 420, 0.9), passa_faixa(out, 1200, 0.6))]
    return mult(corpo, env(total, ataque, 0.15, 0.85, min(0.5, seg * 0.4), 0.85))


def drone_grave(seg, n, corte=220):
    v = passa_baixa(tom(seg, nota(n), "tri"), corte)
    return mult(v, env(len(v), 0.4, 0.2, 0.9, seg * 0.5, 0.9))


def harpa(seg, n):
    v = passa_baixa(tom(seg, nota(n), "tri"), 2200)
    return mult(v, decai(int(seg * TAXA), 0.35))


def sino_grave(seg, freq):
    """Sino de torre: parciais de sino real (hum, fundamental, terça menor, quinta, oitava)."""
    n = int(seg * TAXA)
    out = [0.0] * n
    for razao, amp, tau in ((0.5, 0.5, 0.9), (1.0, 1.0, 0.6), (1.2, 0.45, 0.45), (1.5, 0.3, 0.35),
                            (2.0, 0.35, 0.3), (2.66, 0.15, 0.2), (3.0, 0.1, 0.15)):
        p = mult(tom(seg, freq * razao), decai(n, tau * seg))
        out = [a + b * amp for a, b in zip(out, p)]
    batida = mult(passa_baixa(ruido(seg, 7), 1500), decai(n, 0.01))
    return [a + b * 0.2 for a, b in zip(out, batida)]


def tilim(seg, freq, semente=1, brilho=1.0):
    """Moeda: metal pequeno -> parciais inarmônicas agudas e decaimento rápido."""
    rnd = random.Random(semente)
    n = int(seg * TAXA)
    out = [0.0] * n
    for razao, amp, tau in ((1.0, 1.0, 0.16), (2.32, 0.6 * brilho, 0.10), (4.25, 0.35 * brilho, 0.06),
                            (6.63, 0.18 * brilho, 0.04)):
        f = freq * razao * rnd.uniform(0.995, 1.005)
        if f > TAXA * 0.45:
            continue
        p = mult(tom(seg, f, fase=rnd.uniform(0, 6)), decai(n, tau))
        out = [a + b * amp for a, b in zip(out, p)]
    clique = mult(passa_alta(ruido(seg, semente + 50), 4000), decai(n, 0.002))
    return [a + b * 0.25 for a, b in zip(out, clique)]


def cristal(seg, n):
    """Nota de vidro/celesta: seno + oitava suave, ataque macio."""
    f = nota(n)
    v = [a + b * 0.25 + c * 0.08 for a, b, c in zip(tom(seg, f), tom(seg, f * 2), tom(seg, f * 3.01))]
    return mult(v, env(len(v), 0.004, 0.05, 0.6, seg * 0.8, 0.6))


def brilho_magico(seg, semente=3):
    rnd = random.Random(semente)
    out = silencio(seg)
    for _ in range(int(seg * 30)):
        t = rnd.uniform(0, seg * 0.7)
        f = rnd.uniform(3500, 6500)
        p = mult(tom(0.08, f), decai(int(0.08 * TAXA), 0.02))
        mix(out, p, t, rnd.uniform(0.1, 0.3) * (1 - t / seg))
    return out[: int(seg * TAXA)]


# ---------------------------------------------------------------- derrotas

def derrota_1_lamento():
    """Lamento das cordas: violoncelo solo descendo sobre drone grave; termina em Ré menor com harpa."""
    out = silencio(4.2)
    mix(out, drone_grave(4.0, 38), 0.0, 0.35)
    t = 0.05
    for n, dur in ((57, 0.55), (58, 0.3), (57, 0.35), (55, 0.45), (53, 0.5), (52, 0.35), (50, 1.4)):
        mix(out, violoncelo(dur + 0.2, n - 12), t, 0.4)
        t += dur
    for k, n in enumerate((50, 53, 57, 62)):
        mix(out, harpa(1.6, n), 2.55 + k * 0.08, 0.12)
    mix(out, timpano(1.6, 38, 0.5), 2.5, 0.22)
    return fade(reverb(out, 0.4, 1.5, 1.2), 0.005, 0.8)


def derrota_2_trompa_caida():
    """Herói caído: tímpano diminuindo + trompa solo descendo em Lá menor e batida final."""
    out = silencio(4.2)
    for k in range(10):  # rufar que perde força
        mix(out, timpano(0.6, 33, 1.0 - k * 0.08), k * 0.07, 0.18)
    t = 0.35
    for n, dur in ((64, 0.5), (62, 0.3), (60, 0.5), (59, 0.35), (57, 1.3)):
        mix(out, trompa(dur + 0.25, n - 12), t, 0.5)
        t += dur
    mix(out, drone_grave(2.4, 33, 180), 1.7, 0.35)
    mix(out, passa_baixa(coro(2.2, [45, 48, 52]), 1200), 1.85, 0.12)
    mix(out, timpano(2.0, 33, 1.0), 2.0, 0.4)
    return fade(reverb(out, 0.38, 1.4, 1.2), 0.005, 0.8)


def derrota_3_sino_distante():
    """Sino distante: uma badalada grave, coro em Mi menor sumindo e vento baixo."""
    out = silencio(4.4)
    mix(out, sino_grave(4.0, 164.8), 0.0, 0.45)            # Mi
    mix(out, passa_baixa(coro(3.6, [40, 47, 52, 55]), 1100), 0.25, 0.16)
    vento = mult(passa_baixa(ruido(4.0, 91), 500, 250), env(int(4.0 * TAXA), 1.2, 0.5, 0.7, 2.0, 0.7))
    mix(out, vento, 0.1, 0.08)
    mix(out, drone_grave(3.8, 28, 160), 0.1, 0.3)
    return fade(reverb(out, 0.45, 1.7, 1.4), 0.005, 1.0)


# ---------------------------------------------------------------- moedas

def moeda_1_ouro_classica():
    """Duas batidas metálicas curtas (moeda pequena caindo e quicando)."""
    out = silencio(0.45)
    mix(out, tilim(0.35, 2650, 1), 0.0, 0.8)
    mix(out, tilim(0.30, 3550, 2), 0.06, 0.6)
    return fade(reverb(out, 0.12, 0.6, 0.25), 0.001, 0.08)


def moeda_2_tilintar():
    """Punhado de moedas: 3 tilintares rápidos e macios (bom para tocar várias vezes seguidas)."""
    out = silencio(0.5)
    for k, (f, t, g) in enumerate(((3100, 0.0, 0.7), (3800, 0.035, 0.5), (2700, 0.075, 0.45))):
        mix(out, tilim(0.3, f, 10 + k, 0.7), t, g)
    return fade(reverb(passa_baixa(out, 7000), 0.15, 0.7, 0.3), 0.001, 0.1)


def moeda_3_ouro_magico():
    """Ouro mágico: arpejo de cristal subindo (Mi-Si) com brilho suave, menos metálico."""
    out = silencio(0.6)
    for k, n in enumerate((88, 95)):
        mix(out, cristal(0.45, n), k * 0.05, 0.5)
    mix(out, tilim(0.25, 3200, 21, 0.5), 0.0, 0.25)
    mix(out, brilho_magico(0.4, 22), 0.03, 0.4)
    return fade(reverb(out, 0.2, 0.8, 0.35), 0.001, 0.1)


SONS = {
    "derrota_1_lamento_cordas": derrota_1_lamento,
    "derrota_2_trompa_caida": derrota_2_trompa_caida,
    "derrota_3_sino_distante": derrota_3_sino_distante,
    "moeda_1_ouro_classica": moeda_1_ouro_classica,
    "moeda_2_tilintar": moeda_2_tilintar,
    "moeda_3_ouro_magico": moeda_3_ouro_magico,
}

if __name__ == "__main__":
    s.SAIDA = sys.argv[1] if len(sys.argv) > 1 else s.SAIDA
    os.makedirs(s.SAIDA, exist_ok=True)
    for nome, fn in SONS.items():
        salvar(nome, fn())
