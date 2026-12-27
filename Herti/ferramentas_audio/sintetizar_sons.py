#!/usr/bin/env python3
"""
Sintetiza os efeitos sonoros e as músicas de fundo do Herti (sem dependências externas).

Gera em app/src/main/res/raw/:
  - sfx_<efeito>.wav   (efeitos de carta e da partida, 22.05 kHz mono)
  - musica_menu.wav / musica_partida.wav (loops suaves; depois convertidos para .m4a)

Uso:  python3 ferramentas_audio/sintetizar_sons.py
"""
import math
import os
import random
import struct
import wave

TAXA = 22050
RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SAIDA = os.path.join(RAIZ, "app", "src", "main", "res", "raw")
TAU = 2 * math.pi


# ---------------------------------------------------------------- utilidades básicas

def silencio(seg):
    return [0.0] * int(seg * TAXA)


def mix(base, outro, inicio=0.0, ganho=1.0):
    i0 = int(inicio * TAXA)
    fim = i0 + len(outro)
    if fim > len(base):
        base.extend([0.0] * (fim - len(base)))
    for i, v in enumerate(outro):
        base[i0 + i] += v * ganho
    return base


def env(n, a, d, s, r, nivel_s=0.6):
    """ADSR em segundos -> lista de n amostras."""
    a, d, r = int(a * TAXA), int(d * TAXA), int(r * TAXA)
    out = []
    for i in range(n):
        if i < a:
            v = i / max(1, a)
        elif i < a + d:
            v = 1 - (1 - nivel_s) * (i - a) / max(1, d)
        else:
            v = nivel_s
        if i > n - r:
            v *= max(0.0, (n - i) / max(1, r))
        out.append(v)
    return out


def decai(n, tau):
    return [math.exp(-i / (tau * TAXA)) for i in range(n)]


def tom(seg, freq, forma="seno", freq_fim=None, curva=1.0, fase=0.0):
    """Oscilador com glissando opcional (freq -> freq_fim)."""
    n = int(seg * TAXA)
    out = []
    ph = fase
    for i in range(n):
        t = i / max(1, n - 1)
        f = freq if freq_fim is None else freq + (freq_fim - freq) * (t ** curva)
        ph += TAU * f / TAXA
        if forma == "seno":
            v = math.sin(ph)
        elif forma == "tri":
            x = (ph / TAU) % 1.0
            v = 4 * abs(x - 0.5) - 1
        elif forma == "serra":
            v = 2 * ((ph / TAU) % 1.0) - 1
        else:  # quadrada
            v = 1.0 if math.sin(ph) >= 0 else -1.0
        out.append(v)
    return out


def ruido(seg, semente=1):
    rnd = random.Random(semente)
    return [rnd.uniform(-1, 1) for _ in range(int(seg * TAXA))]


def passa_baixa(sinal, corte, corte_fim=None):
    out, y = [], 0.0
    n = len(sinal)
    for i, x in enumerate(sinal):
        c = corte if corte_fim is None else corte + (corte_fim - corte) * i / max(1, n - 1)
        a = 1 - math.exp(-TAU * c / TAXA)
        y += a * (x - y)
        out.append(y)
    return out


def passa_alta(sinal, corte):
    a = math.exp(-TAU * corte / TAXA)
    out, y, xa = [], 0.0, 0.0
    for x in sinal:
        y = a * (y + x - xa)
        xa = x
        out.append(y)
    return out


def passa_faixa(sinal, centro, largura=0.6):
    return passa_alta(passa_baixa(sinal, centro * (1 + largura)), centro * (1 - largura / 2))


def mult(a, b):
    return [x * y for x, y in zip(a, b)]


def ganho(sinal, g):
    return [x * g for x in sinal]


def reverb(sinal, mistura=0.25, tamanho=1.0, cauda=0.8):
    """Reverb simples (4 combs + 2 allpass, à la Schroeder)."""
    atrasos = [int(d * tamanho) for d in (1116, 1188, 1277, 1356)]
    n = len(sinal) + int(cauda * TAXA)
    seco = sinal + [0.0] * (n - len(sinal))
    molhado = [0.0] * n
    for d in atrasos:
        buf = [0.0] * d
        idx, filtro = 0, 0.0
        for i in range(n):
            saida = buf[idx]
            filtro = saida * 0.7 + filtro * 0.3
            buf[idx] = seco[i] + filtro * 0.78
            idx = (idx + 1) % d
            molhado[i] += saida * 0.25
    for d, g in ((556, 0.5), (441, 0.5)):
        buf = [0.0] * d
        idx = 0
        for i in range(n):
            b = buf[idx]
            saida = -molhado[i] + b
            buf[idx] = molhado[i] + b * g
            idx = (idx + 1) % d
            molhado[i] = saida
    return [s * (1 - mistura) + w * mistura for s, w in zip(seco, molhado)]


def normalizar(sinal, pico=0.85):
    m = max(1e-9, max(abs(x) for x in sinal))
    return [x * pico / m for x in sinal]


def fade(sinal, entrada=0.005, saida=0.03):
    n = len(sinal)
    a, b = int(entrada * TAXA), int(saida * TAXA)
    for i in range(min(a, n)):
        sinal[i] *= i / max(1, a)
    for i in range(min(b, n)):
        sinal[n - 1 - i] *= i / max(1, b)
    return sinal


def salvar(nome, sinal, pico=0.85):
    sinal = fade(normalizar(sinal, pico))
    caminho = os.path.join(SAIDA, nome + ".wav")
    with wave.open(caminho, "w") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(TAXA)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, x)) * 32767)) for x in sinal))
    print("ok", nome, "%.2fs" % (len(sinal) / TAXA))


# ---------------------------------------------------------------- blocos de som

def whoosh(seg, de=400, ate=2500, semente=3):
    n = ruido(seg, semente)
    filtrado = passa_baixa(n, de, ate)
    e = env(len(filtrado), seg * 0.55, 0.0, 1.0, seg * 0.45, 1.0)
    return mult(filtrado, e)


def impacto(seg=0.35, grave=70, semente=5):
    corpo = mult(tom(seg, grave * 2.2, freq_fim=grave), decai(int(seg * TAXA), 0.09))
    estalo = mult(passa_baixa(ruido(seg, semente), 2200, 300), decai(int(seg * TAXA), 0.035))
    return [a * 0.9 + b * 0.7 for a, b in zip(corpo, estalo)]


def sino(seg, freq, brilho=1.0):
    n = int(seg * TAXA)
    s = [0.0] * n
    for mult_f, amp, tau in ((1, 1.0, 0.9), (2.76, 0.45 * brilho, 0.35), (5.4, 0.22 * brilho, 0.18), (8.93, 0.1 * brilho, 0.1)):
        parcial = mult(tom(seg, freq * mult_f), decai(n, tau * seg))
        s = [a + b * amp for a, b in zip(s, parcial)]
    return s


def faisca(seg, freq_base=1800, semente=7):
    rnd = random.Random(semente)
    s = silencio(seg)
    for _ in range(int(seg * 22)):
        t = rnd.uniform(0, seg * 0.85)
        f = freq_base * rnd.uniform(0.8, 2.2)
        p = mult(tom(0.06, f), decai(int(0.06 * TAXA), 0.015))
        mix(s, p, t, rnd.uniform(0.15, 0.4))
    return s[: int(seg * TAXA)]


def crepitar(seg, semente=9, densidade=180):
    rnd = random.Random(semente)
    s = silencio(seg)
    for _ in range(int(seg * densidade)):
        t = rnd.uniform(0, seg)
        clique = mult(ruido(0.004, rnd.randint(0, 9999)), decai(int(0.004 * TAXA), 0.001))
        mix(s, clique, t, rnd.uniform(0.2, 1.0))
    return passa_alta(s[: int(seg * TAXA)], 900)


def acorde(seg, freqs, forma="tri", corte=1800):
    n = int(seg * TAXA)
    s = [0.0] * n
    for k, f in enumerate(freqs):
        for det in (-0.004, 0.004):
            v = tom(seg, f * (1 + det), forma, fase=k * 0.7)
            s = [a + b for a, b in zip(s, v)]
    return passa_baixa(s, corte)


# ---------------------------------------------------------------- efeitos de carta

def sfx_bola_fogo():  # lançamento: chama ganhando força
    s = whoosh(0.7, 250, 2600, 11)
    rugido = mult(passa_baixa(ruido(0.7, 16), 600, 1500), env(int(0.7 * TAXA), 0.4, 0.1, 0.8, 0.2))
    mix(s, rugido, 0.0, 0.6)
    mix(s, crepitar(0.7, 12, 220), 0.0, 0.35)
    return reverb(s, 0.15, 0.9, 0.4)


def sfx_bola_fogo_explosao():  # impacto: explosão grande com estilhaços de fogo
    s = silencio(1.8)
    mix(s, impacto(0.9, 42, 13), 0.0, 1.6)
    estouro = mult(passa_baixa(ruido(0.25, 17), 5000, 1200), decai(int(0.25 * TAXA), 0.04))
    mix(s, estouro, 0.0, 1.0)
    ronco = mult(passa_baixa(ruido(1.6, 14), 1100, 90), decai(int(1.6 * TAXA), 0.35))
    mix(s, ronco, 0.0, 1.3)
    mix(s, crepitar(1.2, 15, 160), 0.08, 0.5)
    return reverb(s, 0.25, 1.3, 0.9)


def sfx_carta_sedenta():  # ácido / tóxico borbulhando
    s = silencio(0.9)
    rnd = random.Random(21)
    for _ in range(14):
        t = rnd.uniform(0, 0.7)
        f = rnd.uniform(220, 520)
        bolha = mult(tom(0.09, f, freq_fim=f * 2.4, curva=0.6), env(int(0.09 * TAXA), 0.005, 0.02, 0.6, 0.05))
        mix(s, bolha, t, rnd.uniform(0.3, 0.6))
    chiado = mult(passa_faixa(ruido(0.9, 22), 3200, 0.8), env(int(0.9 * TAXA), 0.05, 0.2, 0.4, 0.5))
    mix(s, chiado, 0, 0.35)
    return reverb(s, 0.18, 0.8, 0.4)


def sfx_baunica_a():  # caveiras: sopro sombrio + chocalho de ossos
    s = mult(acorde(1.1, [73.4, 110, 155.6], "serra", 700), env(int(1.1 * TAXA), 0.15, 0.3, 0.6, 0.5))
    s = ganho(s, 0.5)
    mix(s, whoosh(0.8, 200, 900, 23), 0.05, 0.6)
    rnd = random.Random(24)
    for k in range(9):
        t = 0.25 + k * 0.06 + rnd.uniform(-0.01, 0.01)
        osso = mult(passa_faixa(ruido(0.05, 30 + k), 1400, 0.7), decai(int(0.05 * TAXA), 0.012))
        mix(s, osso, t, 0.9)
    return reverb(s, 0.3, 1.1, 0.8)


def sfx_baunica_b():  # espíritos: lamento etéreo
    n = 1.3
    s = silencio(n)
    for f, atraso in ((440, 0), (554, 0.12), (660, 0.24)):
        voz = tom(n - atraso, f, "seno", freq_fim=f * 0.82, curva=1.3)
        vib = tom(n - atraso, 5.5)
        voz = [v * (0.8 + 0.2 * w) for v, w in zip(voz, vib)]
        mix(s, mult(voz, env(len(voz), 0.25, 0.3, 0.5, 0.5)), atraso, 0.35)
    mix(s, whoosh(1.0, 600, 2400, 25), 0.1, 0.25)
    return reverb(s, 0.45, 1.3, 1.0)


def sfx_belia_a():  # luz sagrada: brilho subindo + sino
    s = mult(acorde(1.0, [523, 659, 784, 1046], "tri", 4000), env(int(1.0 * TAXA), 0.35, 0.2, 0.5, 0.4))
    s = ganho(s, 0.35)
    mix(s, faisca(0.9, 2200, 26), 0.1, 0.6)
    mix(s, sino(0.9, 1046), 0.3, 0.6)
    return reverb(s, 0.35, 1.2, 0.9)


def sfx_belia_b():  # luz descendo em feixe + impacto suave
    s = mult(tom(0.5, 1800, "seno", freq_fim=600, curva=0.7), env(int(0.5 * TAXA), 0.01, 0.1, 0.6, 0.2))
    s = ganho(s, 0.4)
    mix(s, sino(0.8, 784, 1.3), 0.35, 0.8)
    mix(s, sino(0.8, 1175, 1.0), 0.42, 0.5)
    mix(s, impacto(0.4, 90, 27), 0.35, 0.5)
    return reverb(s, 0.35, 1.2, 0.9)


def sfx_dalcur_a():  # morcegos: bater de asas + guinchos
    s = silencio(1.0)
    rnd = random.Random(31)
    for k in range(16):
        t = k * 0.055 + rnd.uniform(0, 0.02)
        asa = mult(passa_baixa(ruido(0.05, 40 + k), 1200), env(int(0.05 * TAXA), 0.01, 0.01, 0.5, 0.03))
        mix(s, asa, t, 0.7)
    for k in range(4):
        t = 0.1 + k * 0.2 + rnd.uniform(0, 0.05)
        f = rnd.uniform(3200, 4200)
        guincho = mult(tom(0.08, f, freq_fim=f * 1.3), env(int(0.08 * TAXA), 0.005, 0.02, 0.5, 0.04))
        mix(s, guincho, t, 0.3)
    return reverb(s, 0.2, 0.9, 0.5)


def sfx_dalcur_b():  # corte sombrio
    s = whoosh(0.3, 900, 5000, 32)
    corte = mult(passa_faixa(ruido(0.25, 33), 4200, 0.5), decai(int(0.25 * TAXA), 0.05))
    mix(s, corte, 0.2, 1.0)
    grave = mult(tom(0.6, 110, "serra", freq_fim=55), env(int(0.6 * TAXA), 0.01, 0.2, 0.4, 0.3))
    mix(s, passa_baixa(grave, 600), 0.2, 0.5)
    return reverb(s, 0.25, 1.0, 0.6)


def sfx_souzar_a():  # raio: estalo elétrico
    s = silencio(0.8)
    zap = mult(tom(0.35, 1800, "serra", freq_fim=200, curva=0.5), decai(int(0.35 * TAXA), 0.08))
    mix(s, passa_baixa(zap, 6000), 0.0, 0.5)
    mix(s, crepitar(0.6, 34, 400), 0.0, 0.8)
    mix(s, impacto(0.5, 60, 35), 0.06, 0.6)
    return reverb(s, 0.2, 1.0, 0.6)


def sfx_souzar_b():  # trovão grande
    s = silencio(1.8)
    mix(s, crepitar(0.4, 36, 500), 0.0, 0.9)
    estrondo = mult(passa_baixa(ruido(1.7, 37), 500, 80), env(int(1.7 * TAXA), 0.02, 0.3, 0.5, 1.0))
    mix(s, estrondo, 0.05, 1.2)
    mix(s, impacto(0.8, 45, 38), 0.05, 0.9)
    return reverb(s, 0.3, 1.4, 1.0)


def sfx_machado():  # golpe de machado: swing + corte
    s = whoosh(0.28, 500, 3500, 41)
    golpe = mult(passa_faixa(ruido(0.2, 42), 1800, 0.6), decai(int(0.2 * TAXA), 0.03))
    mix(s, golpe, 0.24, 1.0)
    metal = mult(sino(0.4, 620, 0.6), decai(int(0.4 * TAXA), 0.08))
    mix(s, metal, 0.24, 0.35)
    mix(s, impacto(0.3, 90, 43), 0.24, 0.6)
    return reverb(s, 0.15, 0.8, 0.4)


def sfx_clava():  # pancada pesada
    s = whoosh(0.32, 250, 1500, 44)
    mix(s, impacto(0.5, 50, 45), 0.28, 1.4)
    madeira = mult(passa_faixa(ruido(0.12, 46), 700, 0.6), decai(int(0.12 * TAXA), 0.03))
    mix(s, madeira, 0.28, 0.8)
    return reverb(s, 0.15, 0.9, 0.5)


def sfx_fantasma():  # sopro fantasmagórico
    n = 1.0
    voz = tom(n, 330, "seno", freq_fim=520, curva=0.5)
    vib = tom(n, 7)
    voz = [v * (0.7 + 0.3 * w) for v, w in zip(voz, vib)]
    s = ganho(mult(voz, env(len(voz), 0.2, 0.3, 0.6, 0.4)), 0.5)
    mix(s, whoosh(0.9, 800, 2600, 47), 0.05, 0.5)
    return reverb(s, 0.45, 1.3, 1.0)


def sfx_mana():  # ganho de mana: arpejo cristalino subindo
    s = silencio(0.9)
    for k, f in enumerate((659, 784, 988, 1318)):
        mix(s, sino(0.5, f, 0.7), k * 0.07, 0.55)
    mix(s, faisca(0.7, 2600, 48), 0.05, 0.4)
    return reverb(s, 0.3, 1.0, 0.7)


def sfx_pocao():  # poção: gole/borbulha + cura
    s = silencio(1.0)
    rnd = random.Random(51)
    for _ in range(7):
        t = rnd.uniform(0, 0.3)
        f = rnd.uniform(300, 600)
        bolha = mult(tom(0.07, f, freq_fim=f * 2, curva=0.5), env(int(0.07 * TAXA), 0.003, 0.02, 0.5, 0.04))
        mix(s, bolha, t, 0.5)
    cura = mult(acorde(0.7, [523, 659, 784], "seno", 5000), env(int(0.7 * TAXA), 0.15, 0.15, 0.6, 0.35))
    mix(s, cura, 0.25, 0.45)
    mix(s, faisca(0.6, 2000, 52), 0.3, 0.35)
    return reverb(s, 0.3, 1.0, 0.7)


def sfx_injecao():  # injeção: chiado curto + "ping" químico
    s = mult(passa_faixa(ruido(0.25, 53), 5000, 0.5), env(int(0.25 * TAXA), 0.02, 0.05, 0.6, 0.12))
    s = ganho(s, 0.6)
    ping = mult(tom(0.4, 1400, "seno", freq_fim=1900), decai(int(0.4 * TAXA), 0.08))
    mix(s, ping, 0.18, 0.5)
    mix(s, sfx_carta_sedenta()[: int(0.4 * TAXA)], 0.25, 0.4)
    return reverb(s, 0.2, 0.9, 0.5)


def sfx_veigar_a():  # projétil arcano (suave: senoides e ar, sem onda quadrada)
    s = mult(tom(0.45, 520, "seno", freq_fim=980, curva=0.6), env(int(0.45 * TAXA), 0.03, 0.1, 0.6, 0.2))
    s = ganho(s, 0.3)
    mix(s, mult(tom(0.45, 780, "seno", freq_fim=1470, curva=0.6), env(int(0.45 * TAXA), 0.03, 0.1, 0.6, 0.2)), 0, 0.15)
    mix(s, whoosh(0.4, 600, 2800, 54), 0.0, 0.5)
    mix(s, sino(0.6, 880, 0.6), 0.32, 0.35)
    return reverb(s, 0.35, 1.1, 0.8)


def sfx_magia_bot():  # magia inimiga: sussurro sombrio que cresce e se solta no alvo
    s = silencio(1.5)
    sombra = acorde(0.9, [nota(45), nota(52), nota(56)], "tri", 700)
    mix(s, mult(sombra, env(len(sombra), 0.45, 0.1, 0.8, 0.35)), 0.0, 0.35)
    mix(s, mult(passa_faixa(ruido(0.9, 211), 1500, 1.0), env(int(0.9 * TAXA), 0.5, 0.1, 0.7, 0.3)), 0.0, 0.3)
    mix(s, whoosh(0.4, 400, 2200, 212), 0.55, 0.6)
    golpe = mult(tom(0.5, 160, "seno", freq_fim=60, curva=0.5), decai(int(0.5 * TAXA), 0.12))
    mix(s, golpe, 0.9, 0.7)
    mix(s, faisca(0.5, 1300, 213), 0.9, 0.25)
    return reverb(s, 0.4, 1.3, 1.0)


def sfx_veigar_b():  # explosão arcana
    s = silencio(1.4)
    carga = mult(tom(0.45, 200, "serra", freq_fim=900, curva=1.5), env(int(0.45 * TAXA), 0.3, 0.0, 1.0, 0.05, 1.0))
    mix(s, passa_baixa(carga, 2000), 0.0, 0.4)
    mix(s, impacto(0.7, 50, 55), 0.45, 1.0)
    bolha = mult(passa_baixa(ruido(0.9, 56), 1400, 150), decai(int(0.9 * TAXA), 0.22))
    mix(s, bolha, 0.45, 0.8)
    mix(s, faisca(0.8, 1600, 57), 0.5, 0.5)
    return reverb(s, 0.3, 1.2, 0.9)


# ---------------------------------------------------------------- sons gerais da partida

def sfx_carta_jogar():  # carta pousando na mesa
    s = whoosh(0.16, 900, 4000, 61)
    tapa = mult(passa_baixa(ruido(0.08, 62), 2500), decai(int(0.08 * TAXA), 0.015))
    mix(s, tapa, 0.13, 1.0)
    mix(s, impacto(0.2, 140, 63), 0.13, 0.3)
    return reverb(s, 0.1, 0.7, 0.3)


def sfx_carta_comprar():  # carta deslizando da pilha
    s = mult(passa_faixa(ruido(0.22, 64), 3000, 0.9), env(int(0.22 * TAXA), 0.05, 0.05, 0.6, 0.1))
    return reverb(s, 0.1, 0.7, 0.3)


def sfx_dano():  # golpe acertando
    s = impacto(0.3, 85, 65)
    mix(s, mult(passa_faixa(ruido(0.1, 66), 1500, 0.6), decai(int(0.1 * TAXA), 0.02)), 0, 0.7)
    return reverb(s, 0.1, 0.8, 0.3)


def sfx_cura():
    s = silencio(0.8)
    for k, f in enumerate((784, 988, 1175)):
        mix(s, sino(0.5, f, 0.5), k * 0.06, 0.5)
    return reverb(s, 0.3, 1.0, 0.6)


def sfx_ataque():  # investida de uma carta
    s = whoosh(0.25, 400, 3000, 67)
    mix(s, impacto(0.3, 75, 68), 0.2, 0.9)
    return reverb(s, 0.12, 0.8, 0.3)


def sfx_destruir():  # carta destruída
    s = impacto(0.4, 60, 69)
    rnd = random.Random(70)
    for k in range(10):
        caco = mult(passa_faixa(ruido(0.06, 71 + k), rnd.uniform(1500, 4000), 0.5), decai(int(0.06 * TAXA), 0.015))
        mix(s, caco, 0.03 + k * 0.025, 0.4)
    mix(s, whoosh(0.4, 1500, 300, 72), 0.05, 0.3)
    return reverb(s, 0.2, 1.0, 0.5)


def sfx_turno():  # troca de turno: puxada de ar, batida grave e um "shing" curto
    s = silencio(1.3)
    subida = mult(passa_baixa(ruido(0.38, 91), 300, 3500), env(int(0.38 * TAXA), 0.36, 0.0, 1.0, 0.02, 1.0))
    mix(s, subida, 0.0, 0.55)
    tambor = mult(tom(0.6, 130, "seno", freq_fim=48, curva=0.4), decai(int(0.6 * TAXA), 0.16))
    pele = mult(passa_baixa(ruido(0.08, 92), 1200), decai(int(0.08 * TAXA), 0.015))
    mix(s, tambor, 0.36, 1.2)
    mix(s, pele, 0.36, 0.6)
    shing = mult(passa_faixa(ruido(0.5, 93), 6500, 0.4), decai(int(0.5 * TAXA), 0.09))
    for f, g in ((2850, 0.25), (4170, 0.18), (5600, 0.1)):
        mix(shing, mult(tom(0.5, f), decai(int(0.5 * TAXA), 0.12)), 0.0, g)
    mix(s, shing, 0.37, 0.35)
    return reverb(s, 0.25, 1.1, 0.7)


def sfx_vitoria():
    s = silencio(2.0)
    for k, f in enumerate((523, 659, 784)):
        mix(s, sino(0.6, f, 0.9), k * 0.12, 0.6)
    final = mult(acorde(1.4, [523, 659, 784, 1046], "tri", 3500), env(int(1.4 * TAXA), 0.05, 0.3, 0.6, 0.8))
    mix(s, final, 0.36, 0.5)
    mix(s, faisca(1.2, 2400, 73), 0.4, 0.4)
    return reverb(s, 0.35, 1.2, 1.0)


def sfx_derrota():
    """Derrota em clima de fantasia: tímpano grave, cordas descendo e coro em Ré menor."""
    s = silencio(3.4)
    mix(s, timpano(2.4, 38, 1.0), 0.0, 0.55)          # Ré grave
    # Linha descendente das cordas (Lá -> Sol -> Fá -> Mi), legato e abafada.
    t = 0.05
    for n, dur in ((57, 0.42), (55, 0.42), (53, 0.42), (52, 0.7)):
        v = passa_baixa(tom(dur + 0.25, nota(n), "tri"), 900)
        mix(s, mult(v, env(len(v), 0.08, 0.1, 0.8, 0.25, 0.8)), t, 0.28)
        t += dur
    # Acorde final de Ré menor nas cordas graves + coro baixinho.
    final = cordas_graves(2.0, [38, 45, 50, 53], 600)
    mix(s, final, 1.55, 0.3)
    mix(s, passa_baixa(coro(1.9, [50, 53, 57]), 1300), 1.6, 0.12)
    mix(s, timpano(1.6, 38, 0.6), 1.55, 0.3)
    return fade(reverb(s, 0.38, 1.4, 1.0), 0.005, 0.6)


def sfx_clique():  # toque de botão/UI
    s = mult(tom(0.06, 1800, "seno", freq_fim=1200), decai(int(0.06 * TAXA), 0.012))
    mix(s, mult(passa_alta(ruido(0.02, 74), 3000), decai(int(0.02 * TAXA), 0.004)), 0, 0.3)
    return s


def sfx_moeda():
    s = sino(0.45, 1568, 1.2)
    mix(s, sino(0.45, 2093, 1.0), 0.07, 0.8)
    return reverb(s, 0.2, 0.9, 0.4)


# ---------------------------------------------------------------- transição para a partida

def estalo_carta(semente, brilho=2200, corpo_grave=0.5):
    """Carta de papel batendo: estalo seco com corpo (não só chiado agudo)."""
    n = int(0.09 * TAXA)
    papel = mult(passa_faixa(ruido(0.09, semente), brilho, 1.0), decai(n, 0.010))
    grave = mult(tom(0.09, 230, "seno", freq_fim=150), decai(n, 0.014))
    return [a + b * corpo_grave for a, b in zip(papel, grave)]


def deslize_carta(seg, semente, de=1400, ate=2600):
    """Carta deslizando sobre outra: sopro de papel curto e macio."""
    v = passa_baixa(passa_alta(ruido(seg, semente), 700), de, ate)
    return mult(v, env(len(v), seg * 0.35, 0.0, 1.0, seg * 0.6, 1.0))


def riffle(seg, semente):
    """Riffle: estalos de papel bem juntos, acelerando e desacelerando (sem chiado uniforme)."""
    rnd = random.Random(semente)
    s = silencio(seg + 0.05)
    t = 0.0
    k = 0
    while t < seg:
        fase = t / seg
        intervalo = 0.010 + 0.014 * (1 - math.sin(math.pi * fase))  # mais denso no meio
        forca = 0.35 + 0.65 * math.sin(math.pi * min(1.0, fase * 1.1))
        n = int(0.02 * TAXA)
        c = mult(passa_faixa(ruido(0.02, semente + k), rnd.uniform(1500, 2400), 0.9), decai(n, 0.004))
        g = mult(tom(0.02, rnd.uniform(260, 320), "seno"), decai(n, 0.005))
        mix(s, [a + b * 0.25 for a, b in zip(c, g)], t, forca * rnd.uniform(0.55, 0.8))
        t += intervalo
        k += 1
    return s


def sfx_transicao_baralho():
    """Sincronizado com PortalTransicao.abrir (2,9 s): distribuir, riffle, leque,
    leque fechando, monte batendo e o selo no losango dourado (sem herói)."""
    d = 2.9
    s = silencio(3.4)
    total = 8
    for i in range(total):  # cartas chegando na pilha
        tc = (0.04 + i * 0.022 + 0.15) * d
        mix(s, deslize_carta(0.07, 100 + i), tc - 0.07, 0.25)
        mix(s, estalo_carta(110 + i, 2000 + i * 40), tc - 0.01, 0.55)
    mix(s, deslize_carta(0.16, 130, 1200, 2000), 0.31 * d, 0.35)   # metades se separando
    mix(s, riffle(0.34, 140), 0.40 * d - 0.12, 0.85)              # intercalando
    mix(s, estalo_carta(150, 1500, 0.9), 0.50 * d, 0.8)           # monte batendo na mesa
    mix(s, deslize_carta(0.4, 160, 1300, 2300), 0.52 * d, 0.3)    # leque abrindo
    for k in range(total):  # cartas virando de face
        mix(s, estalo_carta(170 + k, 2600, 0.2), (0.55 + k * 0.012 + 0.045) * d, 0.22)
    mix(s, deslize_carta(0.35, 190, 2300, 1300), 0.70 * d, 0.3)   # leque fechando
    for k in range(total):  # cartas virando de costas
        mix(s, estalo_carta(200 + k, 2400, 0.2), (0.70 + k * 0.006 + 0.04) * d, 0.18)
    mix(s, estalo_carta(220, 1400, 1.0), 0.82 * d, 0.75)          # monte reunido
    # Selo: sino suave e um "uom" grave e quente quando o losango aparece.
    mix(s, passa_baixa(sino(1.4, nota(81), 0.35), 3500), 0.86 * d, 0.12)
    mix(s, passa_baixa(sino(1.4, nota(76), 0.35), 3500), 0.88 * d, 0.09)
    uom = mult(tom(0.9, 110, "seno", freq_fim=82), env(int(0.9 * TAXA), 0.12, 0.2, 0.6, 0.5, 0.6))
    mix(s, uom, 0.84 * d, 0.3)
    return fade(reverb(s, 0.18, 1.0, 0.5), 0.003, 0.3)


def sfx_transicao_portas():
    """Sincronizado com PortalTransicao.revelar (0.78 s): corte dourado e portas abrindo."""
    s = silencio(1.4)
    shing = mult(passa_faixa(ruido(0.6, 190), 7000, 0.4), decai(int(0.6 * TAXA), 0.12))
    for f, g in ((3100, 0.3), (4650, 0.2)):
        mix(shing, mult(tom(0.6, f), decai(int(0.6 * TAXA), 0.15)), 0.0, g)
    mix(s, shing, 0.0, 0.5)
    mix(s, impacto(0.6, 55, 191), 0.05, 0.9)
    abrir = mult(passa_baixa(ruido(0.8, 192), 2500, 400), env(int(0.8 * TAXA), 0.1, 0.2, 0.6, 0.4))
    mix(s, abrir, 0.1, 0.6)
    return reverb(s, 0.3, 1.2, 0.8)


# ---------------------------------------------------------------- músicas (loops suaves)

def nota(n):  # MIDI -> Hz
    return 440.0 * 2 ** ((n - 69) / 12)


def pad(seg, notas, corte, ataque=1.2):
    s = acorde(seg, [nota(n) for n in notas], "serra", corte)
    lfo = tom(seg, 0.18)
    s = [v * (0.85 + 0.15 * w) for v, w in zip(s, lfo)]
    return mult(s, env(len(s), ataque, 0.5, 0.85, ataque * 1.3, 0.85))


def pluck(seg, n, brilho=1.0):
    f = nota(n)
    corpo = [a * 0.6 + b * 0.25 * brilho for a, b in zip(tom(seg, f, "tri"), tom(seg, f * 2, "seno"))]
    return mult(corpo, decai(int(seg * TAXA), 0.35))


def montar_loop(compassos, bpm, gerar, mistura_reverb=0.35, tamanho_reverb=1.4):
    batida = 60.0 / bpm
    duracao = compassos * 4 * batida
    s = silencio(duracao)
    gerar(s, batida)
    s = s[: int(duracao * TAXA)]
    # Reverb com cauda "dobrada" para o começo: o loop fecha sem emenda audível.
    molhado = reverb(s, mistura_reverb, tamanho_reverb, 3.0)
    n = int(duracao * TAXA)
    loop = molhado[:n]
    for i, v in enumerate(molhado[n:]):
        loop[i % n] += v
    return loop


def musica_menu_v1():
    # (versão anterior, mantida para referência)
    # Ambiente quase imperceptível: pads lentos e abafados, ar suave e uma nota de sino rara.
    # Ré maior, 60 bpm, 16 compassos (64 s). Sem percussão nem arpejo.
    acordes = [[50, 57, 62, 66], [47, 54, 59, 62], [43, 50, 55, 59], [45, 52, 57, 61]]

    def gerar(s, batida):
        compasso = 4 * batida
        for c in range(0, 16, 2):
            i = (c // 2) % 4
            t0 = c * compasso
            dur = compasso * 2 + 2.5
            p = acorde(dur, [nota(n) for n in acordes[i]], "tri", 520)
            mix(s, mult(p, env(len(p), 2.5, 1.0, 0.85, 2.5)), t0, 0.16)
            grave = tom(dur, nota(acordes[i][0] - 12), "seno")
            mix(s, mult(grave, env(len(grave), 2.5, 1.0, 0.8, 2.5)), t0, 0.12)
        # Movimento lento sem ruído: uma quinta aguda bem baixinha que "respira".
        brilho = [a * (0.5 + 0.5 * b) for a, b in zip(tom(len(s) / TAXA, nota(74), "seno"), tom(len(s) / TAXA, 0.0625))]
        mix(s, passa_baixa(brilho, 900), 0.0, 0.02)
        for c, n in ((5, 78), (11, 81)):
            mix(s, passa_baixa(sino(3.0, nota(n), 0.3), 2500), c * compasso + batida, 0.035)

    return montar_loop(16, 60, gerar, 0.45, 1.6)


def timpano(seg, n, forca=1.0):
    """Tímpano: senoide grave com leve queda de afinação + pele (ruído abafado)."""
    f = nota(n)
    corpo = mult(tom(seg, f * 1.02, "seno", freq_fim=f, curva=0.3), decai(int(seg * TAXA), 0.55))
    harm = mult(tom(seg, f * 1.5, "seno"), decai(int(seg * TAXA), 0.25))
    pele = mult(passa_baixa(ruido(seg, int(f * 7)), 600), decai(int(seg * TAXA), 0.03))
    return [(a + b * 0.3 + c * 0.5) * forca for a, b, c in zip(corpo, harm, pele)]


def cordas_graves(seg, notas, corte=480):
    """Cordas graves (cello/contrabaixo) com arco lento: serras desafinadas e vibrato leve."""
    s = acorde(seg, [nota(n) for n in notas], "serra", corte)
    vib = tom(seg, 0.22)
    s = [v * (0.88 + 0.12 * w) for v, w in zip(s, vib)]
    return mult(s, env(len(s), 2.2, 0.8, 0.85, 2.2, 0.85))


def celesta(seg, n):
    """Nota de celesta/harpa aguda: sino suave + triângulo, bem abafado."""
    f = nota(n)
    corpo = [a * 0.6 + b * 0.4 for a, b in zip(sino(seg, f, 0.25), tom(seg, f, "tri"))]
    return passa_baixa(mult(corpo, decai(int(seg * TAXA), 0.45)), 3200)


def musica_menu():
    # "Salão Sombrio": a mesma ideia da música do AstroCrawler (drone grave em Lá menor,
    # pulsação que cresce a cada 2 compassos, brilhos agudos esparsos), traduzida para
    # fantasia: drone de órgão/contrabaixo, cordas graves e coro em vez de sintetizador,
    # rufar de tímpano no lugar do pulso eletrônico e celesta no lugar dos bipes.
    # Lá menor, 64 bpm, 10 compassos (37,5 s; o Astro tem 37,2 s).
    # Am | F | G | Em | Am  (cada acorde dura 2 compassos)
    harmonia = [(45, [57, 60, 64]), (41, [57, 60, 65]), (43, [55, 59, 62]),
                (40, [55, 59, 64]), (45, [57, 60, 64])]
    brilhos = [(2, 1.0, [81, 76]), (4, 2.5, [84, 79, 77]), (6, 0.5, [83, 79]),
               (8, 2.0, [81, 84, 88, 81])]

    def gerar(s, batida):
        compasso = 4 * batida
        total = len(s) / TAXA
        # Drone contínuo em Lá (55 Hz + 110 Hz) que "respira" devagar, como o sub do Astro.
        drone = [a * 0.8 + b * 0.35 for a, b in zip(tom(total, 55.0, "seno"), passa_baixa(tom(total, 110.0, "tri"), 260))]
        respira = tom(total, 1.0 / (2 * compasso))
        mix(s, [v * (0.78 + 0.22 * w) for v, w in zip(drone, respira)], 0.0, 0.34)
        for k, (baixo, notas) in enumerate(harmonia):
            t0 = k * 2 * compasso
            dur = 2 * compasso + 2.4
            # Cordas graves: baixo uma oitava abaixo + acorde.
            mix(s, cordas_graves(dur, [baixo, baixo + 7]), t0, 0.11)
            mix(s, cordas_graves(dur, notas, 700), t0, 0.06)
            # Coro "ooh" baixinho a partir do segundo acorde.
            if k >= 1:
                mix(s, passa_baixa(coro(dur, [n - 12 for n in notas]), 1400), t0, 0.035)
            # Pulso: rufar de tímpano que cresce até a virada do acorde (a cada 2 compassos).
            rufar_ini = t0 + 2 * compasso - 1.6
            if k < len(harmonia) - 1:
                for i in range(14):
                    tt = rufar_ini + i * (1.6 / 14)
                    mix(s, timpano(0.5, 33 if k % 2 else 40, 0.15 + 0.85 * (i / 13) ** 2), tt, 0.06)
            # Batida que fecha o rufar, no 1º tempo de cada acorde.
            if k > 0:
                mix(s, timpano(2.2, 33 if k % 2 == 0 else 40, 1.0), t0, 0.16)
        mix(s, timpano(2.2, 33, 1.0), 0.0, 0.16)
        # Brilhos agudos esparsos (celesta), no lugar dos bipes do Astro.
        for c, tempo, notas in brilhos:
            for i, n in enumerate(notas):
                mix(s, celesta(2.4, n), c * compasso + (tempo + i * 0.5) * batida, 0.05)

    return montar_loop(10, 64, gerar, 0.4, 1.7)


def trompa(seg, n):
    """Metal macio: senoide + triângulo abafado, ataque lento."""
    f = nota(n)
    v = [a * 0.7 + b * 0.35 for a, b in zip(tom(seg, f, "seno"), tom(seg, f, "tri"))]
    vib = tom(seg, 4.8)
    v = [a * (0.94 + 0.06 * b) for a, b in zip(v, vib)]
    return mult(passa_baixa(v, 1400), env(len(v), 0.18, 0.2, 0.75, 0.3))


def coro(seg, notas):
    """Coro "ah": serras filtradas em duas formantes (700 Hz e 1150 Hz), ataque lento."""
    base = acorde(seg, [nota(n) for n in notas], "serra", 3000)
    vogal = [a * 0.6 + b * 0.4 for a, b in zip(passa_faixa(base, 700, 0.5), passa_faixa(base, 1150, 0.5))]
    return mult(vogal, env(len(vogal), 1.2, 0.5, 0.85, 1.2))


def flauta(seg, n):
    f = nota(n)
    v = tom(seg, f, "seno")
    vib = tom(seg, 5.2)
    v = [a * (0.92 + 0.08 * b) for a, b in zip(v, vib)]
    mix(v, ganho(tom(seg, f * 2, "seno"), 0.12), 0.0)
    return mult(v[: int(seg * TAXA)], env(int(seg * TAXA), 0.08, 0.15, 0.8, 0.2))


PARTIDA_COM_FLAUTA = False


def musica_partida():
    # Batalha suave de RPG em Mi menor, 100 bpm, 16 compassos.
    # Cordas graves em spiccato contínuo, tambores de moldura em padrão de marcha,
    # coro "ah" sustentado, flauta com o tema e glissando de harpa a cada 4 compassos.
    progressao = [40, 36, 38, 40, 40, 36, 38, 35]  # Em C D Em | Em C D B
    acordes = {40: [52, 55, 59, 64], 36: [48, 52, 55, 60], 38: [50, 54, 57, 62], 35: [47, 51, 54, 59]}
    tema = [(76, 1), (79, 1), (78, 2), (76, 1), (74, 1), (71, 2),
            (72, 1), (74, 1), (76, 1.5), (74, 0.5), (71, 4),
            (76, 1), (79, 1), (81, 2), (79, 1), (78, 1), (76, 2),
            (74, 1), (72, 1), (71, 1.5), (74, 0.5), (75, 4)]

    def gerar(s, batida):
        compasso = 4 * batida
        bumbo = [a + b * 0.4 for a, b in zip(
            mult(tom(0.8, 80, "seno", freq_fim=46, curva=0.5), decai(int(0.8 * TAXA), 0.22)),
            mult(passa_baixa(ruido(0.8, 501), 350), decai(int(0.8 * TAXA), 0.025)))]
        tom_medio = mult(tom(0.35, 160, "seno", freq_fim=120), decai(int(0.35 * TAXA), 0.08))
        for c in range(16):
            raiz = progressao[c % 8]
            notas = acordes[raiz]
            t0 = c * compasso
            # Cordas graves em spiccato (colcheias), padrão de batalha.
            padrao = [0, 0, 2, 0, 1, 0, 2, 3]
            for k, idx in enumerate(padrao):
                n = notas[idx] - 12
                sp = passa_baixa(tom(batida * 0.42, nota(n), "serra"), 900)
                sp = mult(sp, env(len(sp), 0.01, 0.06, 0.4, 0.08))
                mix(s, sp, t0 + k * batida / 2, 0.07 if k % 2 else 0.1)
            # Contrabaixo longo.
            cb = passa_baixa(tom(compasso, nota(raiz - 12), "tri"), 250)
            mix(s, mult(cb, env(len(cb), 0.2, 0.3, 0.8, 0.4)), t0, 0.2)
            # Coro a partir do compasso 3.
            if c >= 2:
                mix(s, coro(compasso + 1.2, notas), t0, 0.05)
            # Tambores de moldura: boom (1), boom (2.5), boom (3), tom leve (4 e 4.5).
            mix(s, bumbo, t0, 0.4)
            mix(s, bumbo, t0 + 1.5 * batida, 0.25)
            mix(s, bumbo, t0 + 2 * batida, 0.32)
            mix(s, tom_medio, t0 + 3 * batida, 0.14)
            mix(s, tom_medio, t0 + 3.5 * batida, 0.1)
            # Harpa subindo no início de cada frase.
            if c % 4 == 0:
                for k in range(8):
                    n = notas[k % 4] + 12 * (k // 4)
                    hp = mult(tom(1.2, nota(n), "tri"), decai(int(1.2 * TAXA), 0.3))
                    mix(s, passa_baixa(hp, 2500), t0 + k * 0.06, 0.06)
        # Flauta com o tema na segunda metade: desligada (soava como um assobio estranho
        # entrando aos 19 s). Mude PARTIDA_COM_FLAUTA para True para voltar.
        if PARTIDA_COM_FLAUTA:
            t = 8 * compasso
            for n, tempos in tema:
                mix(s, flauta(tempos * batida + 0.1, n), t, 0.09)
                t += tempos * batida

    return montar_loop(16, 100, gerar, 0.3, 1.4)


# ---------------------------------------------------------------- geração

EFEITOS_CARTA = {
    "som_carta_bola_fogo": sfx_bola_fogo,
    "som_carta_bola_fogo_explosao": sfx_bola_fogo_explosao,
    "som_carta_sedenta": sfx_carta_sedenta,
    "som_carta_baunica_a": sfx_baunica_a,
    "som_carta_baunica_b": sfx_baunica_b,
    "som_carta_belia_a": sfx_belia_a,
    "som_carta_belia_b": sfx_belia_b,
    "som_carta_dalcur_a": sfx_dalcur_a,
    "som_carta_dalcur_b": sfx_dalcur_b,
    "som_carta_souzar_a": sfx_souzar_a,
    "som_carta_souzar_b": sfx_souzar_b,
    "som_carta_machado": sfx_machado,
    "som_carta_clava": sfx_clava,
    "som_carta_fantasma": sfx_fantasma,
    "som_carta_mana": sfx_mana,
    "som_carta_pocao": sfx_pocao,
    "som_carta_injecao": sfx_injecao,
    "som_carta_veigar_a": sfx_veigar_a,
    "som_carta_veigar_b": sfx_veigar_b,
}

EFEITOS_GERAIS = {
    "som_carta_jogar": sfx_carta_jogar,
    "som_carta_comprar": sfx_carta_comprar,
    "som_dano": sfx_dano,
    "som_cura": sfx_cura,
    "som_ataque": sfx_ataque,
    "som_destruir": sfx_destruir,
    "som_turno": sfx_turno,
    "som_vitoria": sfx_vitoria,
    "som_derrota": sfx_derrota,
    "som_clique": sfx_clique,
    "som_moeda": sfx_moeda,
    "som_magia_bot": sfx_magia_bot,
    "som_transicao_baralho": lambda: __import__("variacoes_embaralhar").s2_brilho_leve(),  # escolhida (5b, brilho leve, sem tambor); antiga: sfx_transicao_baralho
    "som_transicao_portas": sfx_transicao_portas,
}

if __name__ == "__main__":
    import sys
    os.makedirs(SAIDA, exist_ok=True)
    so_musica = "--musica" in sys.argv
    if not so_musica:
        for nome, fn in {**EFEITOS_CARTA, **EFEITOS_GERAIS}.items():
            salvar(nome, fn(), 0.6 if nome == "som_transicao_baralho" else 0.85)
    if "--sem-musica" not in sys.argv:
        if "--so-partida" not in sys.argv:
            salvar("musica_menu", musica_menu(), 0.7)
        salvar("musica_partida", musica_partida(), 0.7)
