package com.games.herti.Ferramentas;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.xmlpull.v1.XmlPullParser;

import java.util.Random;

/**
 * Carta de cristal (coringa para evoluir qualquer carta) e o ícone dela, desenhados em código.
 * O XML escolhe com {@code peca="carta"} ou {@code peca="icone"}.
 */
public class CristalDrawable extends Drawable {
    /** Área de desenho: a carta tem 100 x 145,6 (proporção das cartas do jogo). */
    private static final float LARGURA = 100f;
    private static final float ALTURA = 145.6f;
    /** Recorte do ícone: só o cristal principal. */
    private static final float ICONE = 104f;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Path f = new Path();
    private boolean icone;
    private float densidade = 1f;
    private int alfa = 255;

    /** Usado pelo XML. */
    public CristalDrawable() {
    }

    @Override
    public void inflate(@NonNull Resources res, @NonNull XmlPullParser parser, @NonNull AttributeSet attrs,
                        @Nullable Resources.Theme theme) {
        icone = "icone".equals(attrs.getAttributeValue(null, "peca"));
        densidade = res.getDisplayMetrics().density;
    }

    @Override
    public int getIntrinsicWidth() {
        return Math.round((icone ? 48 : 110) * densidade);
    }

    @Override
    public int getIntrinsicHeight() {
        return Math.round((icone ? 48 : 110 * ALTURA / LARGURA) * densidade);
    }

    @Override
    public void draw(@NonNull Canvas c) {
        Rect b = getBounds();
        if (b.isEmpty() || alfa == 0) return;
        int s = alfa < 255 ? c.saveLayerAlpha(b.left, b.top, b.right, b.bottom, alfa) : c.save();
        c.translate(b.left, b.top);
        if (icone) {
            float k = Math.min(b.width(), b.height()) / ICONE;
            c.translate((b.width() - ICONE * k) / 2, (b.height() - ICONE * k) / 2);
            c.scale(k, k);
            cristal(c, 52, 52, 1f, 14, true);
        } else {
            c.scale(b.width() / LARGURA, b.height() / ALTURA);
            carta(c);
        }
        c.restoreToCount(s);
    }

    private void carta(Canvas c) {
        int s = c.save();
        c.clipRect(0, 0, LARGURA, ALTURA);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, 0, 0, ALTURA, new int[]{0xFF2A1A66, 0xFF16235E, 0xFF0B1030}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, LARGURA, ALTURA, p);
        radial(c, 50, 64, 74, 0xB35B7DFF);
        radial(c, 22, 30, 46, 0x668E4DFF);
        radial(c, 82, 104, 48, 0x6619C8E8);
        // Raios de luz saindo de trás do cristal.
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12 + 0.13, a2 = a + 0.2;
            f.reset();
            f.moveTo(50, 66);
            f.lineTo(50 + (float) Math.cos(a) * 110, 66 + (float) Math.sin(a) * 110);
            f.lineTo(50 + (float) Math.cos(a2) * 110, 66 + (float) Math.sin(a2) * 110);
            f.close();
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(50, 66, 96, 0x4DB9D4FF, 0x00B9D4FF, Shader.TileMode.CLAMP));
            c.drawPath(f, p);
        }
        p.setShader(null);
        Random sorte = new Random(7);
        for (int i = 0; i < 26; i++) {
            p.setColor(((60 + sorte.nextInt(130)) << 24) | 0xDCE6FF);
            c.drawCircle(sorte.nextFloat() * LARGURA, sorte.nextFloat() * ALTURA, 0.4f + sorte.nextFloat() * 0.8f, p);
        }
        // Cristais menores atrás, o principal na frente e a base de pedra.
        cristal(c, 25, 94, 0.52f, -24, false);
        cristal(c, 76, 92, 0.56f, 22, false);
        cristal(c, 50, 68, 1f, 0, false);
        cristal(c, 37, 111, 0.32f, -12, false);
        cristal(c, 64, 112, 0.3f, 14, false);
        poligono(c, 0xFF1B1D45, 0, ALTURA, 0, 128, 14, 122, 30, 125, 44, 120, 60, 124, 76, 119, 90, 124, 100, 121, 100, ALTURA);
        poligono(c, 0xFF2D3170, 0, 128, 14, 122, 30, 125, 26, 131, 8, 134, 0, 136);
        poligono(c, 0xFF2D3170, 44, 120, 60, 124, 56, 131, 40, 129);
        poligono(c, 0xFF2D3170, 76, 119, 90, 124, 100, 121, 100, 129, 84, 131);
        brilho(c, 33, 40, 6.5f);
        brilho(c, 71, 30, 4.5f);
        brilho(c, 80, 62, 3.5f);
        c.restoreToCount(s);
        // Moldura fina de bronze, como a das outras cartas.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3.2f);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, 0, LARGURA, ALTURA, new int[]{0xFFC79A5A, 0xFF6E4A26, 0xFFB98B4C}, null, Shader.TileMode.CLAMP));
        c.drawRect(1.6f, 1.6f, LARGURA - 1.6f, ALTURA - 1.6f, p);
        p.setShader(null);
        p.setStrokeWidth(0.7f);
        p.setColor(0x99140A04);
        c.drawRect(3.5f, 3.5f, LARGURA - 3.5f, ALTURA - 3.5f, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** Cristal lapidado, centrado em (x, y): três faces compridas e as pontas facetadas. */
    private void cristal(Canvas c, float x, float y, float escala, float giro, boolean contorno) {
        int s = c.save();
        c.translate(x, y);
        c.rotate(giro);
        c.scale(escala, escala);
        if (!contorno) radial(c, 0, 0, 52, 0x809FC4FF);
        float[] silhueta = {0, -48, 20, -25, 18, 27, 0, 48, -18, 27, -20, -25};
        if (contorno) {
            linha(silhueta);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(6);
            p.setColor(0xFF14123A);
            c.drawPath(f, p);
            p.setStyle(Paint.Style.FILL);
        }
        face(c, 0xFF7DEBFF, 0xFF2C9BE8, -20, -25, -7, -19, -6, 31, -18, 27);
        face(c, 0xFFE4F4FF, 0xFF8C9BFF, -7, -19, 8, -20, 7, 31, -6, 31);
        face(c, 0xFFA878FF, 0xFF5A2FC4, 8, -20, 20, -25, 18, 27, 7, 31);
        poligono(c, 0xFFB5F6FF, 0, -48, -7, -19, -20, -25);
        poligono(c, 0xFFFFFFFF, 0, -48, 8, -20, -7, -19);
        poligono(c, 0xFFCBA6FF, 0, -48, 20, -25, 8, -20);
        poligono(c, 0xFF1F7CCB, 0, 48, -18, 27, -6, 31);
        poligono(c, 0xFF6C6BE8, 0, 48, -6, 31, 7, 31);
        poligono(c, 0xFF43209E, 0, 48, 7, 31, 18, 27);
        // Reflexos nas faces.
        poligono(c, 0x66FFFFFF, -4, -14, 0, -15, -1, 12, -4, 14);
        poligono(c, 0x4DFFFFFF, -17, -19, -14, -18, -13, 8, -16, 6);
        c.restoreToCount(s);
    }

    /** Estrela de quatro pontas. */
    private void brilho(Canvas c, float x, float y, float r) {
        radial(c, x, y, r * 1.3f, 0x80FFFFFF);
        float k = r * 0.16f;
        poligono(c, 0xFFFFFFFF, x, y - r, x + k, y - k, x + r, y, x + k, y + k, x, y + r, x - k, y + k, x - r, y, x - k, y - k);
    }

    private void face(Canvas c, int topo, int base, float... pontos) {
        linha(pontos);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, -25, 0, 31, topo, base, Shader.TileMode.CLAMP));
        c.drawPath(f, p);
        p.setShader(null);
    }

    private void poligono(Canvas c, int cor, float... pontos) {
        linha(pontos);
        p.setColor(cor);
        c.drawPath(f, p);
    }

    private void linha(float... pontos) {
        f.reset();
        f.moveTo(pontos[0], pontos[1]);
        for (int i = 2; i < pontos.length; i += 2) f.lineTo(pontos[i], pontos[i + 1]);
        f.close();
    }

    private void radial(Canvas c, float x, float y, float r, int cor) {
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(x, y, r, cor, cor & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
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
}
