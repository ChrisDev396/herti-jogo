package com.games.herti.Ferramentas;

import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.xmlpull.v1.XmlPullParser;

import java.util.Random;

/**
 * Peças da interface (painéis, botões, abas, barras e fundos), todas desenhadas em código: painéis
 * azuis de cantos côncavos com gemas e fios amarelos, e botões laranja lisos. A peça vem do XML
 * ({@code <drawable class="...EstiloDrawable" peca="..." />}).
 */
public class EstiloDrawable extends Drawable {
    private static final int NORMAL = 0;
    private static final int OURO = 1;
    private static final int CINZA = 2;
    /** Intervalo entre os quadros dos pontinhos (cerca de 30 por segundo, para poupar bateria). */
    private static final long QUADRO_MS = 33;

    private String peca = "painel";
    private float d = 1f;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path forma = new Path();
    private final Path aux = new Path();
    private final RectF r = new RectF();
    private int alfa = 255;
    private boolean pressionado;
    private boolean selecionado;
    private boolean desativado;
    private final Runnable proximoQuadro = this::invalidateSelf;

    /** Usado pelo XML. */
    public EstiloDrawable() {
    }

    public EstiloDrawable(Resources res, String peca) {
        this.peca = peca;
        this.d = res.getDisplayMetrics().density;
    }

    @Override
    public void inflate(@NonNull Resources res, @NonNull XmlPullParser parser, @NonNull AttributeSet attrs,
                        @Nullable Resources.Theme theme) {
        String valor = attrs.getAttributeValue(null, "peca");
        if (valor != null) peca = valor;
        d = res.getDisplayMetrics().density;
    }

    // ===================== Estado =====================

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(@NonNull int[] estado) {
        boolean ativo = false;
        boolean toque = false;
        boolean marcado = false;
        for (int s : estado) {
            if (s == android.R.attr.state_enabled) ativo = true;
            else if (s == android.R.attr.state_pressed) toque = true;
            else if (s == android.R.attr.state_selected) marcado = true;
        }
        boolean mudou = toque != pressionado || marcado != selecionado || desativado == ativo;
        pressionado = toque;
        selecionado = marcado;
        desativado = !ativo;
        if (mudou) invalidateSelf();
        return mudou;
    }

    @Override
    public void setAlpha(int alpha) {
        if (alfa == alpha) return;
        alfa = alpha;
        invalidateSelf();
    }

    @Override
    public int getAlpha() {
        return alfa;
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filtro) {
        p.setColorFilter(filtro);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    private boolean ehMarcador() {
        return peca.startsWith("marcador");
    }

    @Override
    public int getIntrinsicWidth() {
        return ehMarcador() ? Math.round(16 * d) : -1;
    }

    @Override
    public int getIntrinsicHeight() {
        return ehMarcador() ? Math.round(16 * d) : -1;
    }

    /** Sombra (elevation) no contorno da peça. */
    @Override
    public void getOutline(@NonNull Outline outline) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        switch (peca) {
            case "medalha":
            case "medalha_ativa":
            case "circulo":
            case "turno":
            case "desistir":
            case "brasao":
                outline.setOval(b);
                break;
            case "nav_topo":
                outline.setRect(b);
                break;
            case "botao":
                outline.setRoundRect(b, raioBotao(b.height()));
                break;
            case "capsula":
            case "moedas":
                outline.setRoundRect(b, b.height() * 0.35f);
                break;
            default:
                outline.setRoundRect(b, 12 * d);
                break;
        }
        outline.setAlpha(1f);
    }

    // ===================== Desenho =====================

    @Override
    public void draw(@NonNull Canvas c) {
        Rect b = getBounds();
        if (b.isEmpty() || alfa == 0) return;
        int salvo = alfa < 255
                ? c.saveLayerAlpha(b.left, b.top, b.right, b.bottom, alfa) : c.save();
        r.set(b);
        switch (peca) {
            case "botao": botao(c, NORMAL); break;
            case "botao_ouro": botao(c, OURO); break;
            case "botao_cinza": botao(c, CINZA); break;
            case "cabecalho": cabecalho(c); break;
            case "filete": filete(c); break;
            case "opcao": opcao(c); break;
            case "abas": abas(c); break;
            case "aba_ativa": abaAtiva(c); break;
            case "circulo": medalha(c, false, false); break;
            case "medalha": medalha(c, true, false); break;
            case "medalha_ativa": medalha(c, true, true); break;
            case "capsula": capsula(c); break;
            case "moedas": moedas(c); break;
            case "nav_topo": faixa(c, false); break;
            case "nav_base": faixa(c, true); break;
            case "fundo": fundo(c); break;
            case "marcador": marcador(c, false); break;
            case "marcador_ativo": marcador(c, true); break;
            case "trilho": trilho(c, false); break;
            case "trilho_cheio": trilho(c, true); break;
            case "turno": turno(c); break;
            case "brasao": medalha(c, true, true); break;
            case "desistir": desistir(c); break;
            case "hud_barra": faixa(c, true); break;
            case "hud_bandeja": bandeja(c); break;
            default: painel(c); break;
        }
        c.restoreToCount(salvo);
    }

    // ---------- Painel ----------

    private void painel(Canvas c) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom;
        float raio = 13 * d;
        concavo(forma, l + 1.5f * d, t + 1.5f * d, rr - 1.5f * d, b - 1.5f * d, raio);
        cheio(c, forma, 0xFF284766, 0xFF0F1C2B, t, b);
        int s = c.save();
        c.clipPath(forma);
        radial(c, r.centerX(), b, largura() * 0.7f, 0x2E3F8FD0, 0);
        c.restoreToCount(s);
        traco(c, forma, 2f * d, 0xFF8FBCE6, 0xFF3A6592, t, b);
        concavo(forma, l + 5 * d, t + 5 * d, rr - 5 * d, b - 5 * d, raio);
        traco(c, forma, 0.8f * d, 0x59FFD86B, 0x26FFD86B, t, b);
        if (altura() > 60 * d) {
            float g = 5.2f * d;
            gema(c, l + g, t + g, 4.6f * d);
            gema(c, rr - g, t + g, 4.6f * d);
            gema(c, l + g, b - g, 4.6f * d);
            gema(c, rr - g, b - g, 4.6f * d);
        }
        if (pressionado) escurecer(c, 0x1AFFFFFF);
    }

    /** Faixa de título: encaixada por dentro da moldura (a view fica a 1dp da borda do painel). */
    private void cabecalho(Canvas c) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom;
        float m = 1.6f * d;
        float raio = 13 * d;
        aux.reset();
        aux.moveTo(l + m, b);
        aux.lineTo(l + m, t + m + raio);
        aux.quadTo(l + m + raio * 0.75f, t + m + raio * 0.75f, l + m + raio, t + m);
        aux.lineTo(rr - m - raio, t + m);
        aux.quadTo(rr - m - raio * 0.75f, t + m + raio * 0.75f, rr - m, t + m + raio);
        aux.lineTo(rr - m, b);
        aux.close();
        cheio(c, aux, 0xFF3F6288, 0xFF28425D, t, b);
        int s = c.save();
        c.clipPath(aux);
        // Círculos de runa apagados, à direita do título.
        float cx = rr - 46 * d, cy = r.centerY();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        p.setColor(0x33A9CCEE);
        for (int i = 1; i <= 3; i++) c.drawCircle(cx, cy, i * 13 * d, p);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4;
            losango(c, cx + (float) Math.cos(a) * 26 * d, cy + (float) Math.sin(a) * 26 * d, 2.2f * d, 0x59FFE9A8);
        }
        c.restoreToCount(s);
    }

    private void filete(Canvas c) {
        float m = 1.6f * d;
        int forte = 0xFFFFD86B;
        int fraca = 0x33F2C14E;
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(r.left, 0, r.right, 0, new int[]{fraca, forte, fraca}, null, Shader.TileMode.CLAMP));
        c.drawRect(r.left + m, r.top, r.right - m, r.bottom, p);
        p.setShader(null);
    }

    // ---------- Botões ----------

    private void botao(Canvas c, int variante) {
        if (desativado && variante == NORMAL) variante = CINZA;
        float h = altura();
        float afunda = pressionado ? Math.min(2 * d, h * 0.04f) : 0;
        r.top += afunda;
        desenharBotao(c, variante);
        if (pressionado) escurecer(c, 0x40000000);
        r.top -= afunda;
    }

    private float raioBotao(float h) {
        return Math.min(16 * d, h * 0.27f);
    }

    /** Botão liso e sem moldura, com reflexos e uma base mais escura embaixo. */
    private void desenharBotao(Canvas c, int variante) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, h = altura();
        float raio = raioBotao(h);
        int[] corpo = variante == CINZA ? new int[]{0xFF8A93A0, 0xFF535C68}
                : variante == OURO ? new int[]{0xFFF3CF63, 0xFFBE8C26} : new int[]{0xFFF59A4E, 0xFFBC561D};
        int base = variante == CINZA ? 0xFF353C46 : variante == OURO ? 0xFF7A5512 : 0xFF75300D;

        // Espessura do botão: a mesma forma, mais escura, aparecendo só embaixo.
        redondo(forma, l, t, rr, b, raio);
        cor(c, forma, base);
        b -= Math.max(2 * d, h * 0.07f);
        float hb = b - t;
        redondo(forma, l, t, rr, b, raio);
        cheio(c, forma, corpo[0], corpo[1], t, b);
        int s = c.save();
        c.clipPath(forma);
        linhaFade(c, l, t, rr, t + hb * 0.5f, 0x40FFFFFF, 0x0AFFFFFF);
        reflexos(c, l + (rr - l) * 0.2f, t, b, hb);
        c.restoreToCount(s);
        // Ao apertar, escurece o botão inteiro, com a base.
        redondo(aux, l, t, rr, r.bottom, raio);
        forma.op(aux, Path.Op.UNION);
    }

    /** Reflexos inclinados. */
    private void reflexos(Canvas c, float x, float t, float b, float h) {
        poligono(c, 0x1FFFFFFF, x, t, x + h * 0.45f, t, x + h * 0.1f, b, x - h * 0.35f, b);
        poligono(c, 0x14FFFFFF, x + h * 0.6f, t, x + h * 0.75f, t, x + h * 0.4f, b, x + h * 0.25f, b);
    }

    // ---------- Linhas, abas e cápsulas ----------

    private void contorno(float m, float canto) {
        concavo(forma, r.left + m, r.top + m, r.right - m, r.bottom - m, canto * 0.8f);
    }

    private void opcao(Canvas c) {
        contorno(0.7f * d, 7 * d);
        int realce = 0xF2C14E;
        int borda = 0x6E9CC6;
        if (pressionado) cor(c, forma, 0x59000000 | realce);
        else if (selecionado) cheio(c, forma, 0x4D000000 | realce, 0x1F000000 | realce, r.top, r.bottom);
        else cor(c, forma, 0x47060E18);
        tracoCor(c, forma, 1.2f * d, (selecionado || pressionado ? 0xE6000000 : 0x73000000) | borda);
        if (selecionado) tracoCor(c, forma, 1.2f * d, 0xCC000000 | realce);
    }

    private void abas(Canvas c) {
        contorno(0, 11 * d);
        cheio(c, forma, 0xF2223850, 0xF20E1A27, r.top, r.bottom);
        contorno(d, 11 * d);
        traco(c, forma, 1.6f * d, 0xFF7FADD8, 0xFF34587D, r.top, r.bottom);
    }

    private void abaAtiva(Canvas c) {
        contorno(d, 9 * d);
        float t = r.top, b = r.bottom;
        cheio(c, forma, 0xFF4A759F, 0xFF29476A, t, b);
        traco(c, forma, 1.4f * d, 0xFFFFE08A, 0xFFB98B2C, t, b);
    }

    /** Saldo na barra do topo: encaixe escuro que começa atrás da moeda, que é maior que ele. */
    private void moedas(Canvas c) {
        float h = altura();
        float l = r.left + h * 0.4f, t = r.top + h * 0.16f, rr = r.right, b = r.bottom - h * 0.16f;
        redondo(forma, l, t, rr, b, (b - t) * 0.32f);
        cheio(c, forma, 0xFF081019, 0xFF15273A, t, b);
        int s = c.save();
        c.clipPath(forma);
        linhaFade(c, l, t, rr, t + h * 0.22f, 0x80000000, 0);
        c.restoreToCount(s);
        traco(c, forma, d, 0x40000000, 0x4D9CC8EE, t, b);
    }

    private void bordaDourada(Canvas c, float espessura) {
        traco(c, forma, espessura, 0xFFE9BE5C, 0xFF8A6424, r.top, r.bottom);
    }

    /** Cápsula do botão de XP. */
    private void capsula(Canvas c) {
        float h = altura();
        float t = r.top, b = r.bottom;
        bico(forma, r.left + d, t + d, r.right - d, b - d, h * 0.3f);
        cheio(c, forma, 0xE60A1420, 0xE6213A54, t, b);
        bordaDourada(c, 2 * d);
        if (pressionado) cor(c, forma, 0x26FFFFFF);
    }

    /** Botão redondo de ícone: disco azul de aro dourado, com gemas nas quatro pontas. */
    private void medalha(Canvas c, boolean moldura, boolean forte) {
        float cx = r.centerX(), cy = r.centerY();
        float raio = Math.min(largura(), altura()) / 2;
        float t = cy - raio, b = cy + raio;
        float m = moldura ? Math.max(1.6f * d, raio * (forte ? 0.1f : 0.075f)) : d;
        float disco = moldura ? raio * 0.93f : raio;
        circulo(c, cx, cy, disco, forte ? 0xFFFFE9A8 : 0xFFE9BE5C, forte ? 0xFFB98B2C : 0xFF8A6424);
        circulo(c, cx, cy, disco - m, 0xFF2C4A68, 0xFF0D1926);
        if (moldura) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(0.8f * d);
            p.setColor(0x59FFD86B);
            c.drawCircle(cx, cy, disco - m * 2.1f, p);
            p.setStyle(Paint.Style.FILL);
            float g = raio * 0.13f;
            gema(c, cx, t + g, g);
            gema(c, cx, b - g, g);
            gema(c, cx - raio + g, cy, g);
            gema(c, cx + raio - g, cy, g);
        }
        if (pressionado) {
            p.setColor(0x33FFFFFF);
            c.drawCircle(cx, cy, raio - m, p);
        }
    }

    private void marcador(Canvas c, boolean ativo) {
        float cx = r.centerX(), cy = r.centerY(), u = Math.min(largura(), altura()) / 16f;
        if (ativo) {
            losango(c, cx, cy, 8 * u, 0x40FFD45E);
            gema(c, cx, cy, 6 * u);
        } else {
            losango(c, cx, cy, 5.6f * u, 0xFF8FA6BB);
            losango(c, cx, cy, 4 * u, 0xFF142333);
        }
    }

    private void trilho(Canvas c, boolean cheio) {
        float m = cheio ? 0 : 0.7f * d;
        redondo(forma, r.left + m, r.top + m, r.right - m, r.bottom - m, altura() / 2);
        if (cheio) {
            cheio(c, forma, 0xFF9FE3FF, 0xFF4FA8FF, r.top, r.bottom);
        } else {
            cor(c, forma, 0xE6080504);
            bordaDourada(c, 1.4f * d);
        }
    }

    // ---------- Barras de ponta a ponta ----------

    /** Barra do topo, das abas de baixo e da HUD; a linha de metal fica no lado que toca a tela. */
    private void faixa(Canvas c, boolean linhaEmCima) {
        c.clipRect(r);
        float l = r.left, t = r.top, rr = r.right, b = r.bottom;
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        float e = 3 * d;
        float y = linhaEmCima ? t : b - e;
        cheio(c, forma, 0xFF2A4663, 0xFF0F1C2B, t, b);
        radial(c, r.centerX(), t, largura() * 0.55f, 0x4D4E9AD8, 0);
        estrelas(c, 26, 3);
        int sombra = linhaEmCima ? 0x4D000000 : 0x59000000;
        if (linhaEmCima) linhaFade(c, l, t + e, rr, t + e + 5 * d, sombra, 0);
        else linhaFade(c, l, y - 5 * d, rr, y, 0, sombra);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(l, 0, rr, 0, new int[]{0xFF8A6424, 0xFFFFD86B, 0xFF8A6424}, null,
                Shader.TileMode.CLAMP));
        c.drawRect(l, y + d * 0.5f, rr, y + e - d * 0.5f, p);
        p.setShader(null);
    }

    /** Fundo da mão, embaixo da barra da partida. */
    private void bandeja(Canvas c) {
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        cheio(c, forma, 0xFF1B2F44, 0xFF080F18, r.top, r.bottom);
        estrelas(c, 40, 5);
    }

    // ---------- Fundo do menu ----------

    /** Fundo das telas do menu. A imagem fica de cabeça para baixo no layout, então desenha invertido. */
    private void fundo(Canvas c) {
        c.rotate(180, r.centerX(), r.centerY());
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, w = largura(), h = altura();
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        cheio(c, forma, 0xFF06223C, 0xFF020A14, t, b);
        radial(c, l + w * 0.15f, t + h * 0.25f, w * 0.85f, 0x5C0F5C9C, 0);
        radial(c, l + w * 0.95f, t + h * 0.7f, w * 0.8f, 0x4D1B4F86, 0);
        estrelas(c, 110, 9);
        // Círculo mágico apagado atrás das cartas.
        float cx = r.centerX(), cy = t + h * 0.45f, raio = w * 0.62f;
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0x24FFD86B);
        p.setStrokeWidth(1.4f * d);
        c.drawCircle(cx, cy, raio, p);
        c.drawCircle(cx, cy, raio * 0.86f, p);
        for (int i = 0; i < 2; i++) {
            aux.reset();
            for (int k = 0; k <= 3; k++) {
                double a = Math.PI * (2 * k / 3.0 + i / 3.0) - Math.PI / 2;
                float x = cx + (float) Math.cos(a) * raio * 0.86f, y = cy + (float) Math.sin(a) * raio * 0.86f;
                if (k == 0) aux.moveTo(x, y); else aux.lineTo(x, y);
            }
            c.drawPath(aux, p);
        }
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * i / 6;
            losango(c, cx + (float) Math.cos(a) * raio * 0.93f, cy + (float) Math.sin(a) * raio * 0.93f, 4 * d, 0x33FFE08A);
        }
    }

    // ---------- Passar turno ----------

    private void turno(Canvas c) {
        medalha(c, true, true);
        float cx = r.centerX(), cy = r.centerY(), u = Math.min(largura(), altura()) / 100f;
        int claro = 0xFFFFF6DA;
        // Ampulheta.
        p.setColor(claro);
        c.drawRoundRect(cx - 19 * u, cy - 28 * u, cx + 19 * u, cy - 22 * u, 2 * u, 2 * u, p);
        c.drawRoundRect(cx - 19 * u, cy + 22 * u, cx + 19 * u, cy + 28 * u, 2 * u, 2 * u, p);
        aux.reset();
        aux.moveTo(cx - 14 * u, cy - 21 * u);
        aux.lineTo(cx + 14 * u, cy - 21 * u);
        aux.cubicTo(cx + 14 * u, cy - 7 * u, cx + 3 * u, cy - 5 * u, cx + 3 * u, cy);
        aux.cubicTo(cx + 3 * u, cy + 5 * u, cx + 14 * u, cy + 7 * u, cx + 14 * u, cy + 21 * u);
        aux.lineTo(cx - 14 * u, cy + 21 * u);
        aux.cubicTo(cx - 14 * u, cy + 7 * u, cx - 3 * u, cy + 5 * u, cx - 3 * u, cy);
        aux.cubicTo(cx - 3 * u, cy - 5 * u, cx - 14 * u, cy - 7 * u, cx - 14 * u, cy - 21 * u);
        aux.close();
        tracoCor(c, aux, 3 * u, claro);
        poligono(c, claro, cx - 8 * u, cy - 10 * u, cx + 8 * u, cy - 10 * u, cx, cy - u, cx, cy - u);
        poligono(c, claro, cx - 10 * u, cy + 18 * u, cx + 10 * u, cy + 18 * u, cx, cy + 8 * u, cx, cy + 8 * u);
    }

    /** Bandeira branca no mesmo medalhão dos outros botões. */
    private void desistir(Canvas c) {
        medalha(c, true, false);
        float cx = r.centerX(), cy = r.centerY(), u = Math.min(largura(), altura()) / 100f;
        int salvo = c.save();
        c.rotate(-12, cx, cy);
        p.setColor(0xFFF7F2E8);
        c.drawRoundRect(cx - 18 * u, cy - 26 * u, cx - 14 * u, cy + 28 * u, 2 * u, 2 * u, p);
        aux.reset();
        aux.moveTo(cx - 14 * u, cy - 24 * u);
        aux.cubicTo(cx - 2 * u, cy - 32 * u, cx + 8 * u, cy - 14 * u, cx + 24 * u, cy - 22 * u);
        aux.lineTo(cx + 18 * u, cy - 9 * u);
        aux.lineTo(cx + 24 * u, cy + 4 * u);
        aux.cubicTo(cx + 8 * u, cy + 12 * u, cx - 2 * u, cy - 6 * u, cx - 14 * u, cy + 2 * u);
        aux.close();
        cor(c, aux, 0xFFF7F2E8);
        c.restoreToCount(salvo);
    }

    // ===================== Ornamentos =====================

    private void gema(Canvas c, float x, float y, float raio) {
        losango(c, x, y, raio * 1.25f, 0xFF101C2A);
        poligono(c, 0xFFFFF6D0, x, y - raio, x, y, x - raio, y, x - raio, y);
        poligono(c, 0xFFFFDF7E, x, y - raio, x + raio, y, x, y, x, y);
        poligono(c, 0xFFE9AE3A, x, y + raio, x - raio, y, x, y, x, y);
        poligono(c, 0xFFB0741A, x, y + raio, x + raio, y, x, y, x, y);
    }

    /**
     * Pontinhos de luz que sobem devagar, balançam para os lados e cintilam. Cada um some perto das
     * bordas de cima e de baixo, para não aparecer nem sumir de repente ao dar a volta.
     */
    private void estrelas(Canvas c, int quantas, long semente) {
        boolean anima = animacoesLigadas();
        double s = anima ? SystemClock.uptimeMillis() / 1000.0 : 0;
        float w = largura(), h = altura();
        float borda = Math.min(24 * d, h * 0.2f);
        Random sorte = new Random(semente);
        for (int i = 0; i < quantas; i++) {
            int opacidade = 50 + sorte.nextInt(130);
            float x = sorte.nextFloat() * w;
            float y = sorte.nextFloat() * h;
            float raio = (0.4f + sorte.nextFloat() * 0.9f) * d;
            float velocidade = (5 + sorte.nextFloat() * 11) * d;
            double fase = sorte.nextFloat() * 2 * Math.PI;
            double ritmo = 0.5 + sorte.nextFloat() * 0.9;
            if (anima) {
                y = (float) ((((y - velocidade * s) % h) + h) % h);
                x += (float) Math.sin(s * ritmo + fase) * 5 * d;
                float perto = Math.min(1f, Math.min(y, h - y) / borda);
                opacidade = Math.round(opacidade * perto * (float) (0.8 + 0.4 * Math.sin(s * ritmo * 2.3 + fase)));
            }
            p.setColor(Color.argb(opacidade, 214, 206, 255));
            c.drawCircle(r.left + x, r.top + y, raio, p);
        }
        // Só o próprio desenho pede o próximo quadro: fora da tela, a animação para sozinha.
        unscheduleSelf(proximoQuadro);
        if (anima && isVisible()) scheduleSelf(proximoQuadro, SystemClock.uptimeMillis() + QUADRO_MS);
    }

    /** Respeita a opção do aparelho de remover animações. */
    private static boolean animacoesLigadas() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
    }

    // ===================== Formas e tintas =====================

    private float largura() {
        return r.width();
    }

    private float altura() {
        return r.height();
    }

    private static void concavo(Path f, float l, float t, float rr, float b, float raio) {
        float k = Math.max(0, Math.min(raio, Math.min(rr - l, b - t) / 2));
        float q = k * 0.75f;
        f.reset();
        f.moveTo(l + k, t);
        f.lineTo(rr - k, t);
        f.quadTo(rr - q, t + q, rr, t + k);
        f.lineTo(rr, b - k);
        f.quadTo(rr - q, b - q, rr - k, b);
        f.lineTo(l + k, b);
        f.quadTo(l + q, b - q, l, b - k);
        f.lineTo(l, t + k);
        f.quadTo(l + q, t + q, l + k, t);
        f.close();
    }

    private static void redondo(Path f, float l, float t, float rr, float b, float raio) {
        float k = Math.max(0, raio);
        f.reset();
        f.addRoundRect(l, t, rr, b, k, k, Path.Direction.CW);
    }

    private static void bico(Path f, float l, float t, float rr, float b, float ponta) {
        float cy = (t + b) / 2;
        f.reset();
        f.moveTo(l + ponta, t);
        f.lineTo(rr - ponta, t);
        f.lineTo(rr, cy);
        f.lineTo(rr - ponta, b);
        f.lineTo(l + ponta, b);
        f.lineTo(l, cy);
        f.close();
    }

    private void losango(Canvas c, float x, float y, float raio, int tom) {
        poligono(c, tom, x, y - raio, x + raio, y, x, y + raio, x - raio, y);
    }

    private void poligono(Canvas c, int tom, float... pontos) {
        aux.reset();
        aux.moveTo(pontos[0], pontos[1]);
        for (int i = 2; i < pontos.length; i += 2) aux.lineTo(pontos[i], pontos[i + 1]);
        aux.close();
        cor(c, aux, tom);
    }

    private void circulo(Canvas c, float x, float y, float raio, int topo, int base) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, y - raio, 0, y + raio, topo, base, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, raio, p);
        p.setShader(null);
    }

    private void cheio(Canvas c, Path f, int topo, int base, float t, float b) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, t, 0, b, topo, base, Shader.TileMode.CLAMP));
        c.drawPath(f, p);
        p.setShader(null);
    }

    private void cor(Canvas c, Path f, int tom) {
        p.setColor(tom);
        c.drawPath(f, p);
    }

    private void traco(Canvas c, Path f, float espessura, int topo, int base, float t, float b) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, t, 0, b, topo, base, Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(espessura);
        c.drawPath(f, p);
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
    }

    private void tracoCor(Canvas c, Path f, float espessura, int tom) {
        traco(c, f, espessura, tom, tom, r.top, r.bottom);
    }

    private void linhaFade(Canvas c, float l, float t, float rr, float b, int de, int ate) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, t, 0, b, de, ate, Shader.TileMode.CLAMP));
        c.drawRect(l, t, rr, b, p);
        p.setShader(null);
    }

    private void radial(Canvas c, float x, float y, float raio, int centro, int borda) {
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(x, y, Math.max(1, raio), centro, borda == 0 ? centro & 0x00FFFFFF : borda,
                Shader.TileMode.CLAMP));
        c.drawCircle(x, y, raio, p);
        p.setShader(null);
    }

    /** Clareia ou escurece a peça inteira ao toque (só dentro da última forma desenhada). */
    private void escurecer(Canvas c, int tom) {
        cor(c, forma, tom);
    }

}
