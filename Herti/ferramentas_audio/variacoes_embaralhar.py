#!/usr/bin/env python3
"""
5 variações do som de embaralhar (transição para a partida), todas sincronizadas com
PortalTransicao.abrir (2,9 s): distribuir -> separar -> riffle -> monte bate -> leque abre
(cartas viram) -> leque fecha -> monte reunido -> selo.

Uso:  python3 ferramentas_audio/variacoes_embaralhar.py <pasta_saida>
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sintetizar_sons as s  # noqa: E402
from sintetizar_sons import (TAXA, celesta, coro, decai, env, fade, mix, mult, nota, passa_alta,  # noqa: E402
                             passa_baixa, passa_faixa, reverb, ruido, salvar, silencio, sino, timpano, tom)

D = 2.9
TOTAL = 8


# ---------------------------------------------------------------- blocos

def estalo(semente, brilho=2200, corpo=0.5, grave=230, seg=0.09, tau=0.010):
    n = int(seg * TAXA)
    papel = mult(passa_faixa(ruido(seg, semente), brilho, 1.0), decai(n, tau))
    g = mult(tom(seg, grave, "seno", freq_fim=grave * 0.65), decai(n, tau * 1.4))
    return [a + b * corpo for a, b in zip(papel, g)]


def batida_mesa(semente, grave=120, madeira=0.7):
    """Monte batendo em mesa de madeira: estalo de papel + 'toc' de madeira ressonante."""
    n = int(0.25 * TAXA)
    papel = estalo(semente, 1600, 0.6, 200)
    madeira_v = mult(passa_faixa(tom(0.25, grave * 3.1, "tri"), grave * 3.1, 0.4), decai(n, 0.03))
    corpo = mult(tom(0.25, grave, "seno", freq_fim=grave * 0.8), decai(n, 0.05))
    out = silencio(0.25)
    mix(out, papel, 0.0, 1.0)
    mix(out, madeira_v, 0.0, 0.5 * madeira)
    mix(out, corpo, 0.0, 0.7 * madeira)
    return out


def deslize(seg, semente, de=1400, ate=2600, alta=700):
    v = passa_baixa(passa_alta(ruido(seg, semente), alta), de, ate)
    return mult(v, env(len(v), seg * 0.35, 0.0, 1.0, seg * 0.6, 1.0))


def riffle(seg, semente, faixa=(1500, 2400), dens=(0.010, 0.014), grave=(260, 320), corpo=0.25, tau=0.004):
    rnd = random.Random(semente)
    out = silencio(seg + 0.05)
    t, k = 0.0, 0
    while t < seg:
        fase = t / seg
        intervalo = dens[0] + dens[1] * (1 - math.sin(math.pi * fase))
        forca = 0.35 + 0.65 * math.sin(math.pi * min(1.0, fase * 1.1))
        n = int(0.02 * TAXA)
        c = mult(passa_faixa(ruido(0.02, semente + k), rnd.uniform(*faixa), 0.9), decai(n, tau))
        g = mult(tom(0.02, rnd.uniform(*grave), "seno"), decai(n, tau * 1.2))
        mix(out, [a + b * corpo for a, b in zip(c, g)], t, forca * rnd.uniform(0.55, 0.8))
        t += intervalo
        k += 1
    return out


def ponte(seg, semente):
    """'Bridge': cartas caindo em cascata depois do riffle (zumbido de papel descendo)."""
    rnd = random.Random(semente)
    out = silencio(seg + 0.05)
    t, k = 0.0, 0
    while t < seg:
        fase = t / seg
        n = int(0.015 * TAXA)
        c = mult(passa_faixa(ruido(0.015, semente + k), 2600 - 900 * fase, 0.8), decai(n, 0.003))
        mix(out, c, t, (1 - fase * 0.6) * rnd.uniform(0.5, 0.75))
        t += 0.006 + 0.010 * fase
        k += 1
    return out


def brilho(seg, semente, dens=26, de=3800, ate=6500):
    rnd = random.Random(semente)
    out = silencio(seg)
    for _ in range(int(seg * dens)):
        t = rnd.uniform(0, seg * 0.75)
        p = mult(tom(0.09, rnd.uniform(de, ate)), decai(int(0.09 * TAXA), 0.025))
        mix(out, p, t, rnd.uniform(0.1, 0.3) * (1 - t / seg))
    return out


def sopro_grave(seg, f0=110, f1=82, ataque=0.12):
    return mult(tom(seg, f0, "seno", freq_fim=f1), env(int(seg * TAXA), ataque, 0.2, 0.6, seg * 0.55, 0.6))


def distribuir(out, base, ganho_deslize=0.25, ganho_estalo=0.55, brilho_ini=2000, passo=40, corpo=0.5):
    for i in range(TOTAL):
        tc = (0.04 + i * 0.022 + 0.15) * D
        mix(out, deslize(0.07, base + i), tc - 0.07, ganho_deslize)
        mix(out, estalo(base + 10 + i, brilho_ini + i * passo, corpo), tc - 0.01, ganho_estalo)


def virar(out, base, inicio, passo, atraso, brilho_v=2600, g=0.22, corpo=0.2):
    for k in range(TOTAL):
        mix(out, estalo(base + k, brilho_v, corpo, seg=0.06, tau=0.007), (inicio + k * passo + atraso) * D, g)


# ---------------------------------------------------------------- variações

def v1_mesa_de_madeira():
    """Taverna: cartas grossas em mesa de madeira. Mais grave e seco, 'toc' de madeira no
    monte, sem sino; o selo é só uma batida de madeira com um sopro grave curto."""
    out = silencio(3.3)
    distribuir(out, 100, 0.18, 0.6, 1500, 20, 0.9)
    mix(out, deslize(0.16, 130, 900, 1600, 500), 0.31 * D, 0.3)
    mix(out, riffle(0.34, 140, (1100, 1700), grave=(180, 230), corpo=0.5), 0.40 * D - 0.12, 0.85)
    mix(out, batida_mesa(150, 110, 1.0), 0.50 * D, 0.9)
    mix(out, deslize(0.4, 160, 1000, 1700, 500), 0.52 * D, 0.25)
    virar(out, 170, 0.55, 0.012, 0.045, 1800, 0.25, 0.5)
    mix(out, deslize(0.35, 190, 1700, 1000, 500), 0.70 * D, 0.25)
    virar(out, 200, 0.70, 0.006, 0.04, 1700, 0.2, 0.5)
    mix(out, batida_mesa(220, 95, 1.2), 0.82 * D, 1.0)
    mix(out, sopro_grave(0.6, 95, 70, 0.04), 0.84 * D, 0.25)
    return fade(reverb(out, 0.1, 0.6, 0.3), 0.003, 0.25)


def v2_riffle_com_ponte():
    """Embaralhar de verdade: riffle longo e nítido seguido da 'ponte' (cartas caindo em
    cascata), cartas virando bem audíveis e selo com um sino baixo e curto."""
    out = silencio(3.4)
    distribuir(out, 300, 0.22, 0.5, 2200, 40, 0.4)
    mix(out, deslize(0.14, 330, 1500, 2400), 0.30 * D, 0.3)
    mix(out, riffle(0.42, 340, (1800, 2800), (0.008, 0.010), corpo=0.2, tau=0.003), 0.38 * D - 0.14, 0.9)
    mix(out, ponte(0.18, 345), 0.38 * D + 0.26, 0.55)
    mix(out, estalo(350, 1500, 0.9), 0.50 * D, 0.8)
    mix(out, deslize(0.4, 360, 1500, 2600), 0.52 * D, 0.28)
    virar(out, 370, 0.55, 0.012, 0.045, 2900, 0.3, 0.15)
    mix(out, deslize(0.35, 390, 2600, 1500), 0.70 * D, 0.28)
    virar(out, 400, 0.70, 0.006, 0.04, 2700, 0.24, 0.15)
    mix(out, estalo(420, 1400, 1.0), 0.82 * D, 0.8)
    mix(out, passa_baixa(sino(1.2, nota(74), 0.3), 2800), 0.86 * D, 0.11)
    mix(out, sopro_grave(0.8, 104, 78), 0.84 * D, 0.25)
    return fade(reverb(out, 0.16, 0.9, 0.45), 0.003, 0.3)


def v3_baralho_magico():
    """Mágico: papel suave + cada carta que vira acende uma nota de celesta (arpejo subindo
    no leque, descendo ao fechar); selo com coro curto e brilho."""
    out = silencio(3.6)
    distribuir(out, 500, 0.2, 0.42, 2200, 40, 0.35)
    mix(out, deslize(0.16, 530, 1200, 2000), 0.31 * D, 0.3)
    mix(out, riffle(0.34, 540), 0.40 * D - 0.12, 0.7)
    mix(out, estalo(550, 1500, 0.9), 0.50 * D, 0.7)
    mix(out, deslize(0.4, 560, 1300, 2300), 0.52 * D, 0.25)
    escala = (69, 72, 74, 76, 79, 81, 84, 86)  # Lá menor pentatônica
    for k in range(TOTAL):
        t = (0.55 + k * 0.012 + 0.045) * D
        mix(out, estalo(570 + k, 2600, 0.2, seg=0.06, tau=0.007), t, 0.16)
        mix(out, celesta(0.6, escala[k]), t, 0.10)
    mix(out, deslize(0.35, 590, 2300, 1300), 0.70 * D, 0.25)
    for k in range(TOTAL):
        t = (0.70 + k * 0.006 + 0.04) * D
        mix(out, estalo(600 + k, 2400, 0.2, seg=0.06, tau=0.007), t, 0.14)
        if k % 2 == 0:
            mix(out, celesta(0.5, escala[TOTAL - 1 - k] - 12), t, 0.07)
    mix(out, estalo(620, 1400, 1.0), 0.82 * D, 0.7)
    mix(out, passa_baixa(coro(1.0, [57, 64, 69]), 1500), 0.83 * D, 0.10)
    mix(out, brilho(0.6, 625), 0.85 * D, 0.35)
    mix(out, sopro_grave(0.9, 110, 82), 0.84 * D, 0.22)
    return fade(reverb(out, 0.25, 1.3, 0.7), 0.003, 0.35)


def v4_rapido_de_combate():
    """Ação: cartas 'estapeadas' rápidas e com punch, whooshes curtos e um golpe final com
    tímpano grave (anuncia a batalha)."""
    out = silencio(3.4)
    distribuir(out, 700, 0.3, 0.75, 1800, 60, 0.8)
    mix(out, deslize(0.12, 730, 1800, 3200, 900), 0.31 * D, 0.4)
    mix(out, riffle(0.30, 740, (1600, 2600), (0.008, 0.009), corpo=0.4, tau=0.003), 0.40 * D - 0.10, 0.95)
    mix(out, batida_mesa(750, 130, 0.8), 0.50 * D, 0.9)
    mix(out, deslize(0.25, 760, 1800, 3400, 900), 0.52 * D, 0.35)
    virar(out, 770, 0.55, 0.012, 0.045, 2400, 0.3, 0.45)
    mix(out, deslize(0.22, 790, 3400, 1600, 900), 0.71 * D, 0.35)
    virar(out, 800, 0.70, 0.006, 0.04, 2200, 0.25, 0.45)
    mix(out, batida_mesa(820, 100, 1.2), 0.82 * D, 1.0)
    mix(out, timpano(1.2, 38, 1.0), 0.84 * D, 0.45)
    mix(out, passa_baixa(deslize(0.3, 825, 3000, 800, 300), 2500), 0.80 * D, 0.3)  # puxada antes do golpe
    return fade(reverb(out, 0.14, 0.9, 0.5), 0.003, 0.35)


def v5_suave_minimalista():
    """Minimalista e baixo: só o essencial (cartas chegando, um riffle curto, monte e um
    toque grave no selo). Sem cartas virando nem sino: discreto, não cansa."""
    out = silencio(3.2)
    for i in range(0, TOTAL, 2):
        tc = (0.04 + i * 0.022 + 0.15) * D
        mix(out, estalo(900 + i, 1700, 0.5), tc - 0.01, 0.4)
    mix(out, passa_baixa(riffle(0.30, 940, (1300, 2000), corpo=0.35), 3500), 0.40 * D - 0.10, 0.6)
    mix(out, estalo(950, 1400, 0.8), 0.50 * D, 0.55)
    mix(out, passa_baixa(deslize(0.5, 960, 1100, 1800), 2500), 0.52 * D, 0.18)
    mix(out, passa_baixa(deslize(0.4, 990, 1800, 1100), 2500), 0.70 * D, 0.16)
    mix(out, estalo(1020, 1300, 1.0), 0.82 * D, 0.6)
    mix(out, sopro_grave(0.8, 98, 73), 0.83 * D, 0.3)
    return fade(reverb(out, 0.12, 0.8, 0.4), 0.003, 0.3)


SONS = {
    "embaralhar_1_mesa_de_madeira": v1_mesa_de_madeira,
    "embaralhar_2_riffle_com_ponte": v2_riffle_com_ponte,
    "embaralhar_3_baralho_magico": v3_baralho_magico,
    "embaralhar_4_rapido_de_combate": v4_rapido_de_combate,
    "embaralhar_5_suave_minimalista": v5_suave_minimalista,
}

if __name__ == "__main__":
    s.SAIDA = sys.argv[1] if len(sys.argv) > 1 else s.SAIDA
    os.makedirs(s.SAIDA, exist_ok=True)
    for nome, fn in SONS.items():
        salvar(nome, fn(), 0.6 if "suave" in nome else 0.85)


# ---------------------------------------------------------------- suaves sem "tambor" no final
# (sem sopro_grave nem batida grave; passa-alta tira o peso do monte batendo)

def _base_suave(semente, viradas=False):
    out = silencio(3.2)
    for i in range(0, TOTAL, 2):
        tc = (0.04 + i * 0.022 + 0.15) * D
        mix(out, estalo(semente + i, 1900, 0.15), tc - 0.01, 0.4)
    mix(out, passa_baixa(riffle(0.30, semente + 40, (1400, 2100), corpo=0.15), 3500), 0.40 * D - 0.10, 0.6)
    mix(out, estalo(semente + 50, 1600, 0.2), 0.50 * D, 0.5)
    mix(out, passa_baixa(deslize(0.5, semente + 60, 1100, 1800), 2500), 0.52 * D, 0.18)
    if viradas:
        virar(out, semente + 70, 0.55, 0.012, 0.045, 2300, 0.12, 0.05)
    mix(out, passa_baixa(deslize(0.4, semente + 90, 1800, 1100), 2500), 0.70 * D, 0.16)
    if viradas:
        virar(out, semente + 100, 0.70, 0.006, 0.04, 2200, 0.1, 0.05)
    return out


def s1_so_papel():
    """Como a 5, mas o final é só um toque leve de papel (monte acertado), sem grave."""
    out = _base_suave(1100)
    mix(out, estalo(1150, 1700, 0.1), 0.82 * D, 0.45)
    mix(out, passa_baixa(deslize(0.25, 1160, 1600, 900), 2200), 0.82 * D, 0.12)
    return fade(reverb(passa_alta(out, 180), 0.12, 0.8, 0.4), 0.003, 0.3)


def s2_brilho_leve():
    """Como a 5, e no selo um brilho agudo bem baixinho (duas notas de celesta) no lugar do tambor."""
    out = _base_suave(1200)
    mix(out, estalo(1250, 1700, 0.1), 0.82 * D, 0.4)
    mix(out, celesta(0.9, 81), 0.86 * D, 0.06)
    mix(out, celesta(0.9, 88), 0.86 * D + 0.07, 0.045)
    mix(out, brilho(0.5, 1260, 14), 0.86 * D, 0.15)
    return fade(reverb(passa_alta(out, 180), 0.18, 1.0, 0.5), 0.003, 0.35)


def s3_leque_suave():
    """Suave com as cartas virando bem discretas no leque; termina num sopro de ar, sem batida."""
    out = _base_suave(1300, viradas=True)
    mix(out, estalo(1350, 1800, 0.1), 0.82 * D, 0.3)
    ar = mult(passa_faixa(ruido(0.6, 1360), 1800, 1.2), env(int(0.6 * TAXA), 0.15, 0.0, 1.0, 0.4, 1.0))
    mix(out, ar, 0.81 * D, 0.08)
    return fade(reverb(passa_alta(out, 180), 0.14, 0.9, 0.45), 0.003, 0.35)


SONS.update({
    "embaralhar_5a_suave_so_papel": s1_so_papel,
    "embaralhar_5b_suave_brilho_leve": s2_brilho_leve,
    "embaralhar_5c_suave_leque": s3_leque_suave,
})
