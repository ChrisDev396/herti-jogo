#!/usr/bin/env python3
"""
Efeitos sem música (nenhuma nota, nenhum sino): só ruído moldado.

  Entrada da partida (espiral de partículas, 2,9 s):
    particulas_a_poeira_arcana - ar se abrindo + chiado de "poeira mágica" (grãos curtinhos e agudos)
                                 cada vez mais denso; no selo as partículas se espalham num sopro
    particulas_b_rastros       - como a A, com mais rastros (mini-sopros das partículas passando)
  Detalhe da carta (bandeira da descrição desenrolando para baixo, 0,6 s, desacelerando):
    estandarte_a_tecido        - um sopro de tecido liso que escurece e perde força + leve assentar
    estandarte_b_lona          - tecido mais encorpado, com textura irregular (sem tremor periódico)
    papel_a_abrindo            - papel desdobrando: estalinhos de papel amassado que vão rareando,
                                 deslizar de folha por baixo e um "tac" de papel esticando no fim
    papel_b_pergaminho         - pergaminho grosso: estalos mais graves e macios, termina num "flap" suave
    papel_c_suave              - papel abrindo bem macio: poucos estalos abafados, o deslizar da folha
                                 na frente e um "flap" leve no fim (sem nada agudo/riscado)
    plim_a_simples             - um "plim" curto e macio (Mi agudo), parciais harmônicos (não soa como sino)
    plim_b_duplo               - dois toques rápidos subindo (Mi -> Si), estilo notificação de UI
    plim_c_cristal             - "plim" vítreo com leve brilho/coro (duas cópias quase afinadas)
    plim_d_sutil               - bem discreto: nota mais grave e quase pura, ataque macio, curto e baixo
    plim_e_sopro               - como a D, envolto num sopro de ar bem leve
    carta_a_pegar              - clássico de card game: a carta sendo puxada da mesa ("fwip" curto)
                                 com um toque leve da borda no começo
    carta_b_deslizar           - carta deslizando sobre o feltro, mais longa e macia
    carta_c_virar              - carta virando: dois toques leves de borda + sopro rápido

Uso:
  python3 ferramentas_audio/sons_particulas_estandarte.py           -> instala as escolhidas em res/raw
  python3 ferramentas_audio/sons_particulas_estandarte.py <pasta>   -> salva todas as opções na pasta
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sintetizar_sons as s  # noqa: E402
from sintetizar_sons import (TAXA, fade, mix, mult, passa_alta, passa_baixa, passa_faixa,  # noqa: E402
                             reverb, ruido, silencio)

DUR = 2.9
SELO = 0.85 * DUR  # o monte se sela no losango e as partículas disparam


def _envelope(n, fn):
    return [fn(i / TAXA) for i in range(n)]


def _grao(seg, centro, semente, tau):
    """Grão de chiado: ruído curtinho em banda aguda, ataque imediato e queda rápida."""
    g = passa_faixa(ruido(seg, semente), centro, 0.7)
    return mult(g, [min(1.0, i / 30) * math.exp(-i / (tau * TAXA)) for i in range(len(g))])


def _rastro(seg, semente, de, ate):
    """Mini-sopro de uma partícula passando: ruído com filtro subindo, sobe e some."""
    r = passa_alta(passa_baixa(ruido(seg, semente), de, ate), 900)
    return mult(r, [math.sin(math.pi * i / len(r)) ** 2 for i in range(len(r))])


def _particulas(rastros_por_s):
    seg = DUR + 0.5
    n = int(seg * TAXA)
    out = silencio(seg)
    rnd = random.Random(501)

    def cresce(t):  # 0..1 até o selo, depois solta
        return (t / SELO) ** 1.6 if t < SELO else max(0.0, 1 - (t - SELO) / 0.35)

    # 1) Ar se abrindo (a espiral girando cada vez mais rápido).
    ar = passa_alta(passa_baixa(ruido(seg, 503), 700, 4200), 300)
    mix(out, mult(ar, _envelope(n, lambda t: 0.15 + 0.85 * cresce(t) if t < SELO + 0.35 else 0.0)), 0, 0.30)

    # 2) Poeira mágica: grãos agudos cada vez mais densos.
    t = 0.05
    while t < SELO + 0.1:
        dens = 25 + 260 * (min(t, SELO) / SELO) ** 2
        g = _grao(0.03, rnd.uniform(3500, 8500), rnd.randint(0, 99999), rnd.uniform(0.004, 0.012))
        mix(out, g, t, rnd.uniform(0.15, 0.45) * (0.35 + 0.65 * cresce(t)))
        t += rnd.expovariate(dens)

    # 3) Rastros: partículas passando perto.
    t = 0.2
    while t < SELO:
        dens = rastros_por_s[0] + (rastros_por_s[1] - rastros_por_s[0]) * (t / SELO) ** 1.5
        d = rnd.uniform(0.07, 0.16)
        mix(out, _rastro(d, rnd.randint(0, 99999), rnd.uniform(800, 1500), rnd.uniform(3000, 6000)), t,
            rnd.uniform(0.10, 0.25) * (0.4 + 0.6 * cresce(t)))
        t += rnd.expovariate(dens)

    # 4) Selo: as partículas se espalham num sopro que abre e se apaga (sem batida, sem nota).
    sopro_seg = 0.7
    sopro = passa_alta(passa_baixa(ruido(sopro_seg, 509), 5000, 700), 200)
    sopro = mult(sopro, [min(1.0, i / (0.015 * TAXA)) * math.exp(-i / (0.18 * TAXA)) for i in range(len(sopro))])
    mix(out, sopro, SELO, 0.55)
    # Últimos grãos se dispersando.
    for k in range(40):
        tk = SELO + rnd.expovariate(9)
        g = _grao(0.03, rnd.uniform(3000, 7000), rnd.randint(0, 99999), 0.008)
        mix(out, g, tk, rnd.uniform(0.1, 0.3) * math.exp(-(tk - SELO) / 0.25))

    out = passa_alta(out[:n], 180)
    return fade(reverb(out, 0.18, 1.0, 0.5), 0.01, 0.3)


def particulas_a_poeira_arcana():
    return _particulas((3, 10))


def particulas_b_rastros():
    return _particulas((6, 26))


def _ruido_suave(seg, semente, taxa_var=35.0):
    """Variação aleatória lenta (não periódica) para dar textura de pano."""
    rnd = random.Random(semente)
    n = int(seg * TAXA)
    passo = int(TAXA / taxa_var)
    pontos = [rnd.uniform(0.0, 1.0) for _ in range(n // passo + 2)]
    out = []
    for i in range(n):
        j, f = divmod(i, passo)
        x = f / passo
        x = x * x * (3 - 2 * x)
        out.append(pontos[j] + (pontos[j + 1] - pontos[j]) * x)
    return out


def _estandarte(centro, largura, corpo_mistura, textura, semente):
    seg = 0.72
    n = int(seg * TAXA)
    base = ruido(seg, semente)
    # Filtro que escurece ao longo do movimento (o pano desacelerando).
    pano = passa_alta(passa_baixa(base, centro * 3.2, centro * 1.1), 250)
    corpo = passa_baixa(ruido(seg, semente + 1), 600)
    som = [a + b * corpo_mistura for a, b in zip(pano, corpo)]
    jit = _ruido_suave(seg, semente + 2)
    env = [min(1.0, (i / TAXA) / 0.02) * max(0.0, 1 - (i / TAXA) / 0.62) ** 1.6 *
           (1 - textura + textura * jit[i]) for i in range(n)]
    out = mult(som, env)
    # Começo um pouco mais nítido (a ponta do pano soltando).
    ponta = mult(passa_alta(ruido(0.03, semente + 3), 2500), [math.exp(-i / (0.006 * TAXA)) for i in range(int(0.03 * TAXA))])
    mix(out, ponta, 0.0, 0.25)
    # Assentar: sopro grave curtinho no fim (ruído grave, sem tom).
    assentar = mult(passa_baixa(ruido(0.08, semente + 4), 350), [math.exp(-i / (0.02 * TAXA)) for i in range(int(0.08 * TAXA))])
    mix(out, assentar, 0.5, 0.35)
    return fade(reverb(out[:n], 0.10, 0.6, 0.2), 0.002, 0.08)


def estandarte_a_tecido():
    return _estandarte(1400, 1.0, 0.25, 0.25, 601)


def estandarte_b_lona():
    return _estandarte(1000, 1.0, 0.6, 0.45, 611)


def _estalo_papel(rnd, centro, dur, tau, forte, ataque=8):
    """Um estalinho de papel: ruído curtíssimo em duas bandas (papel tem ressonâncias irregulares)."""
    seg = dur
    a = passa_faixa(ruido(seg, rnd.randint(0, 99999)), centro, 0.5)
    b = passa_faixa(ruido(seg, rnd.randint(0, 99999)), centro * rnd.uniform(1.4, 2.1), 0.4)
    g = [x * 0.7 + y * 0.5 for x, y in zip(a, b)]
    return mult(g, [min(1.0, i / ataque) * math.exp(-i / (tau * TAXA)) * forte for i in range(len(g))])


def _papel(semente, faixa, tau_estalo, densidade_ini, deslizar_corte, final,
           ganho_estalos=1.0, ganho_deslizar=0.35, ataque=8, corte_final=None):
    seg = 0.75
    n = int(seg * TAXA)
    out = silencio(seg)
    rnd = random.Random(semente)
    fim = 0.56  # a bandeira termina de abrir em 0,6 s (desacelerando)

    # Estalos: muitos no começo (o papel soltando as dobras), rareando até o fim.
    t = 0.0
    while t < fim:
        x = t / fim
        forca = (1 - x) ** 0.8
        # Às vezes um grupinho de 2-4 estalos colados (o "amassado" do papel).
        for _ in range(rnd.choice((1, 1, 1, 2, 2, 3, 4))):
            e = _estalo_papel(rnd, rnd.uniform(*faixa), rnd.uniform(0.006, 0.018),
                              rnd.uniform(*tau_estalo), rnd.uniform(0.35, 1.0) * forca * ganho_estalos, ataque)
            mix(out, e, t + rnd.uniform(0, 0.012), 1.0)
        t += rnd.expovariate(densidade_ini * (1 - x) ** 1.6 + 6)

    # Folha deslizando por baixo dos estalos, perdendo força junto com a animação.
    deslizar = passa_alta(passa_baixa(ruido(seg, semente + 1), deslizar_corte, deslizar_corte * 0.5), 600)
    mix(out, mult(deslizar, [min(1.0, (i / TAXA) / 0.015) * max(0.0, 1 - (i / TAXA) / fim) ** 1.4
                             for i in range(n)]), 0, ganho_deslizar)

    final(out, rnd, fim)
    out = passa_alta(out[:n], 200)
    if corte_final:
        out = passa_baixa(passa_baixa(out, corte_final), corte_final)
    return fade(reverb(out, 0.12, 0.6, 0.2), 0.004, 0.08)


def _tac(out, rnd, fim):
    """Papel esticando ao terminar de abrir: um "tac" nítido e curto."""
    tac = mult(passa_alta(ruido(0.03, 711), 1800), [math.exp(-i / (0.004 * TAXA)) for i in range(int(0.03 * TAXA))])
    corpo = mult(passa_faixa(ruido(0.05, 713), 900, 0.6), [math.exp(-i / (0.012 * TAXA)) for i in range(int(0.05 * TAXA))])
    mix(out, tac, fim - 0.02, 0.7)
    mix(out, corpo, fim - 0.02, 0.45)


def _flap(out, rnd, fim):
    """Pergaminho assentando: um "flap" macio de ar, sem estalo."""
    flap = mult(passa_baixa(passa_alta(ruido(0.09, 721), 300), 1500),
                [math.sin(math.pi * min(1.0, i / (0.01 * TAXA))) if i < 0.005 * TAXA else math.exp(-i / (0.025 * TAXA))
                 for i in range(int(0.09 * TAXA))])
    mix(out, flap, fim - 0.03, 0.55)


def papel_a_abrindo():
    return _papel(701, (1800, 5200), (0.0015, 0.004), 150, 5500, _tac)


def papel_b_pergaminho():
    return _papel(731, (900, 2600), (0.0025, 0.006), 90, 3200, _flap)


def papel_c_suave():
    return _papel(741, (800, 2200), (0.004, 0.010), 40, 2600, _flap,
                  ganho_estalos=0.45, ganho_deslizar=0.6, ataque=45, corte_final=3800)


def _plim(freq, seg=0.6, tau=0.22, desafinar=0.0, brilho=1.0, ataque_s=0.003):
    """Toque limpo: fundamental + 2ª e 3ª harmônicas (inteiras, por isso não soa como sino)."""
    n = int(seg * TAXA)
    out = [0.0] * n
    copias = (0.0,) if desafinar == 0 else (-desafinar, desafinar)
    for d in copias:
        f = freq * (1 + d)
        for mult_f, amp, t_rel in ((1, 1.0, 1.0), (2, 0.22 * brilho, 0.5), (3, 0.07 * brilho, 0.28)):
            for i in range(n):
                t = i / TAXA
                out[i] += amp * math.sin(2 * math.pi * f * mult_f * t) * math.exp(-t / (tau * t_rel))
    ataque = int(ataque_s * TAXA)
    for i in range(min(ataque, n)):
        out[i] *= i / ataque
    return out


def plim_a_simples():
    out = silencio(0.7)
    mix(out, _plim(1318.5), 0.0, 1.0)
    return fade(reverb(passa_baixa(out, 6000), 0.20, 0.8, 0.4), 0.002, 0.1)


def plim_b_duplo():
    out = silencio(0.75)
    mix(out, _plim(1318.5, 0.5, 0.12), 0.0, 0.7)
    mix(out, _plim(1975.5, 0.6, 0.22, brilho=0.8), 0.075, 0.85)
    return fade(reverb(passa_baixa(out, 6000), 0.20, 0.8, 0.4), 0.002, 0.1)


def plim_c_cristal():
    out = silencio(0.8)
    mix(out, _plim(1567.98, 0.7, 0.28, desafinar=0.0025, brilho=0.7), 0.0, 1.0)
    return fade(reverb(passa_baixa(out, 6500), 0.25, 1.0, 0.5), 0.002, 0.12)


def plim_d_sutil():
    out = silencio(0.55)
    # Lá agudo (880 Hz) quase puro, ataque de 12 ms (sem "clique"), some rápido.
    mix(out, _plim(880.0, 0.5, 0.14, brilho=0.25, ataque_s=0.012), 0.0, 1.0)
    return fade(reverb(passa_baixa(out, 3500), 0.22, 0.8, 0.35), 0.004, 0.1)


def plim_e_sopro():
    out = silencio(0.6)
    mix(out, _plim(880.0, 0.5, 0.14, brilho=0.25, ataque_s=0.015), 0.0, 1.0)
    ar = passa_alta(passa_baixa(ruido(0.3, 811), 2500), 600)
    ar = mult(ar, [math.sin(math.pi * i / len(ar)) ** 2 for i in range(len(ar))])
    mix(out, ar, 0.0, 0.18)
    return fade(reverb(passa_baixa(out, 3500), 0.25, 0.9, 0.35), 0.004, 0.1)


def _toque_borda(semente, centro=1600, tau=0.0025):
    """Toque leve da borda da carta (cartão, não papel fino): curto e abafado."""
    t = passa_faixa(ruido(0.025, semente), centro, 0.7)
    return mult(t, [min(1.0, i / 12) * math.exp(-i / (tau * TAXA)) for i in range(len(t))])


def _deslize(seg, semente, de, ate, pico_rel=0.3, baixa=4500):
    """Cartão deslizando: ruído em banda que sobe de tom, cresce rápido e some."""
    r = passa_alta(passa_baixa(ruido(seg, semente), de, ate), 700)
    r = passa_baixa(r, baixa)
    n = len(r)
    p = max(1, int(pico_rel * n))
    env = [(i / p) ** 1.5 if i < p else ((n - i) / (n - p)) ** 2 for i in range(n)]
    return mult(r, env)


def carta_a_pegar():
    out = silencio(0.35)
    mix(out, _toque_borda(901), 0.0, 0.5)
    mix(out, _deslize(0.16, 903, 1500, 4200, 0.35), 0.008, 0.8)
    return fade(reverb(out, 0.08, 0.5, 0.15), 0.002, 0.05)


def carta_b_deslizar():
    out = silencio(0.45)
    mix(out, _deslize(0.28, 911, 900, 3000, 0.4, 3500), 0.0, 0.9)
    mix(out, _toque_borda(913, 1200, 0.003), 0.26, 0.3)
    return fade(reverb(out, 0.08, 0.5, 0.15), 0.002, 0.05)


def carta_c_virar():
    out = silencio(0.35)
    mix(out, _toque_borda(921, 1800), 0.0, 0.45)
    mix(out, _deslize(0.1, 923, 1800, 4500, 0.4), 0.01, 0.6)
    mix(out, _toque_borda(925, 1400, 0.003), 0.11, 0.5)
    return fade(reverb(out, 0.08, 0.5, 0.15), 0.002, 0.05)


OPCOES = {
    "particulas_a_poeira_arcana": particulas_a_poeira_arcana,
    "particulas_b_rastros": particulas_b_rastros,
    "estandarte_a_tecido": estandarte_a_tecido,
    "estandarte_b_lona": estandarte_b_lona,
    "papel_a_abrindo": papel_a_abrindo,
    "papel_b_pergaminho": papel_b_pergaminho,
    "papel_c_suave": papel_c_suave,
    "plim_a_simples": plim_a_simples,
    "plim_b_duplo": plim_b_duplo,
    "plim_c_cristal": plim_c_cristal,
    "plim_d_sutil": plim_d_sutil,
    "plim_e_sopro": plim_e_sopro,
    "carta_a_pegar": carta_a_pegar,
    "carta_b_deslizar": carta_b_deslizar,
    "carta_c_virar": carta_c_virar,
}
INSTALAR = {
    "som_transicao_particulas": (particulas_a_poeira_arcana, 0.6),
    "som_carta_detalhe": (carta_a_pegar, 0.5),
}

if __name__ == "__main__":
    if len(sys.argv) > 1:
        s.SAIDA = sys.argv[1]
        os.makedirs(s.SAIDA, exist_ok=True)
        for nome, fn in OPCOES.items():
            s.salvar(nome, fn(), 0.6)
    else:
        for nome, (fn, pico) in INSTALAR.items():
            s.salvar(nome, fn(), pico)
