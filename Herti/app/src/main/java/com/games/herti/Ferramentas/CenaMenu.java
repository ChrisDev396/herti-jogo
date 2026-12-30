package com.games.herti.Ferramentas;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import androidx.annotation.Nullable;

import java.util.Random;

/**
 * Cenários de fundo do menu, desenhados em código. São a parte parada do fundo: o EstiloDrawable
 * guarda o resultado numa imagem e só redesenha por cima os pontinhos que se movem.
 */
final class CenaMenu {
    static final int CASTELO = 1;
    static final int PORTAL = 2;
    static final int BRASA = 3;

    private final Canvas c;
    private final float w;
    private final float h;
    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final Path f = new Path();

    private CenaMenu(Canvas c, float w, float h, float d) {
        this.c = c;
        this.w = w;
        this.h = h;
        this.d = d;
    }

    static void desenhar(Canvas c, int w, int h, float d, int opcao, @Nullable Bitmap textura) {
        CenaMenu cena = new CenaMenu(c, w, h, d);
        if (opcao == CASTELO) cena.castelo();
        else if (opcao == PORTAL) cena.portal();
        else cena.brasa(textura);
    }

    // ===================== 1. Castelo ao luar =====================

    private void castelo() {
        vertical(0, h, new int[]{0xFF041428, 0xFF0C3A66, 0xFF1C5F93, 0xFF0A2745, 0xFF030C17},
                new float[]{0, 0.18f, 0.34f, 0.62f, 1});
        float cx = w * 0.5f, lua = h * 0.205f, raio = w * 0.2f;
        radial(cx, lua, raio * 3.4f, 0x665FB4F0);
        radial(cx, lua, raio * 1.6f, 0x8CBFE6FF);
        p.setShader(new LinearGradient(0, lua - raio, 0, lua + raio, 0xFFEAF6FF, 0xFF8FC4EA, Shader.TileMode.CLAMP));
        c.drawCircle(cx, lua, raio, p);
        p.setShader(null);
        p.setColor(0x2B4F8DBB);
        c.drawCircle(cx - raio * 0.42f, lua - raio * 0.3f, raio * 0.2f, p);
        c.drawCircle(cx + raio * 0.35f, lua - raio * 0.5f, raio * 0.12f, p);
        c.drawCircle(cx + raio * 0.55f, lua + raio * 0.02f, raio * 0.17f, p);
        nuvem(w * 0.2f, h * 0.245f, w * 0.34f, 0x336FAEDC);
        nuvem(w * 0.84f, h * 0.2f, w * 0.3f, 0x2B6FAEDC);

        serra(h * 0.33f, h * 0.085f, 21, 0xFF2A6C9E, 0xFF174A75, h * 0.6f, 0x4DB5E2FF);
        fortaleza(cx, h * 0.312f, w * 0.0045f);
        serra(h * 0.345f, h * 0.05f, 4, 0xFF15426A, 0xFF0C2C4B, h * 0.68f, 0x337FC0EE);
        nevoa(h * 0.36f, h * 0.12f, 0x336FB4E6);
        serra(h * 0.665f, h * 0.05f, 33, 0xFF0F3558, 0xFF071D33, h * 0.85f, 0x40679FCC);
        nevoa(h * 0.7f, h * 0.09f, 0x2E5FA6DA);
        pinheiros(h * 0.755f, 12, 0xFF08213A);
        pinheiros(h * 0.9f, 27, 0xFF030E1B);
    }

    /** Fortaleza no alto do morro, com torres pontudas e janelas acesas. */
    private void fortaleza(float cx, float base, float u) {
        int parede = 0xFF0B2A48;
        // Morro.
        f.reset();
        f.moveTo(cx - 78 * u, base + 70 * u);
        f.cubicTo(cx - 50 * u, base + 30 * u, cx - 44 * u, base + 4 * u, cx - 34 * u, base);
        f.lineTo(cx + 34 * u, base);
        f.cubicTo(cx + 46 * u, base + 6 * u, cx + 52 * u, base + 32 * u, cx + 80 * u, base + 70 * u);
        f.close();
        p.setColor(parede);
        c.drawPath(f, p);
        // x, largura, altura da torre, altura do telhado
        float[][] torres = {{-31, 9, 22, 13}, {-19, 11, 36, 17}, {0, 15, 56, 25}, {18, 11, 42, 18}, {31, 9, 26, 14}};
        c.drawRect(cx - 31 * u, base - 15 * u, cx + 31 * u, base + 2 * u, p);
        for (int i = -7; i <= 7; i++) c.drawRect(cx + (i * 4.2f - 1.2f) * u, base - 18 * u, cx + (i * 4.2f + 1.2f) * u, base - 14 * u, p);
        for (float[] t : torres) {
            float x = cx + t[0] * u, m = t[1] * u / 2, y = base - t[2] * u;
            p.setColor(parede);
            c.drawRect(x - m, y, x + m, base + 2 * u, p);
            c.drawRect(x - m * 1.28f, y, x + m * 1.28f, y + 3 * u, p);
            triangulo(x - m * 1.45f, y, x, y - t[3] * u, x + m * 1.45f, y, 0xFF0F3860);
            triangulo(x - m * 1.45f, y, x, y - t[3] * u, x - m * 0.1f, y, 0xFF2A6595);
            p.setColor(0x4D8CC8F2);
            c.drawRect(x - m, y + 3 * u, x - m * 0.62f, base, p);
            p.setColor(0xFFFFB454);
            float j = Math.max(1.1f * u, m * 0.2f);
            c.drawRoundRect(x - j, y + 8 * u, x + j, y + 8 * u + j * 3.4f, j, j, p);
            radial(x, y + 8 * u + j * 1.7f, 8 * u, 0x66FF9A3C);
        }
        // Flâmula laranja na torre do meio.
        float topo = base - 81 * u;
        p.setColor(0xFF0B2A48);
        c.drawRect(cx - 0.6f * u, topo - 11 * u, cx + 0.6f * u, topo + 3 * u, p);
        triangulo(cx + 0.6f * u, topo - 11 * u, cx + 12 * u, topo - 7.5f * u, cx + 0.6f * u, topo - 4 * u, 0xFFF08A3C);
        // Portão.
        p.setColor(0xFFFFA447);
        c.drawRoundRect(cx - 3.4f * u, base - 11 * u, cx + 3.4f * u, base + 5 * u, 3.4f * u, 3.4f * u, p);
        radial(cx, base - 4 * u, 17 * u, 0x59FF9A3C);
        p.setColor(parede);
        c.drawRect(cx - 5 * u, base + 0.5f * u, cx + 5 * u, base + 6 * u, p);
    }

    /** Linha de montanhas de ponta a ponta, com um fio de luar na crista. */
    private void serra(float y, float alto, long semente, int topo, int base, float fim, int luar) {
        int n = 64;
        float[] pontos = new float[n + 1];
        Random sorte = new Random(semente);
        pontos[0] = 0.6f;
        pontos[n] = 0.7f;
        float forca = 0.9f;
        for (int passo = n; passo > 1; passo /= 2, forca *= 0.52f) {
            for (int i = passo / 2; i < n; i += passo) {
                pontos[i] = (pontos[i - passo / 2] + pontos[i + passo / 2]) / 2 + (sorte.nextFloat() - 0.5f) * forca;
            }
        }
        Path crista = new Path();
        for (int i = 0; i <= n; i++) {
            float x = w * i / n, py = y - pontos[i] * alto;
            if (i == 0) crista.moveTo(x, py); else crista.lineTo(x, py);
        }
        f.set(crista);
        f.lineTo(w, fim);
        f.lineTo(0, fim);
        f.close();
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, y - alto, 0, fim, topo, base, Shader.TileMode.CLAMP));
        c.drawPath(f, p);
        // Abaixo da serra, a mesma cor da base até o fim da tela.
        p.setShader(new LinearGradient(0, fim, 0, h, base, base & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(0, fim, w, h, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        p.setColor(luar);
        c.drawPath(crista, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void pinheiros(float y, long semente, int tom) {
        Random sorte = new Random(semente);
        p.setColor(tom);
        c.drawRect(0, y - 4 * d, w, h, p); // cobre o vão entre as copas e o chão
        for (float x = -6 * d; x < w + 8 * d; x += (7 + sorte.nextFloat() * 9) * d) {
            // Mais altos nas laterais, para abrir espaço no meio.
            float lado = Math.abs(x / w - 0.5f) * 2;
            float alto = (15 + sorte.nextFloat() * 16 + lado * 24) * d, m = alto * 0.24f;
            for (int i = 0; i < 3; i++) {
                float t = y - alto + alto * 0.26f * i, largo = m * (0.55f + 0.25f * i);
                triangulo(x - largo, t + alto * 0.42f, x, t, x + largo, t + alto * 0.42f, tom);
            }
            c.drawRect(x - d, y - alto * 0.2f, x + d, y + d, p);
        }
    }

    // ===================== 2. Portal arcano =====================

    private void portal() {
        vertical(0, h, new int[]{0xFF0A2138, 0xFF0D2A47, 0xFF081A2D, 0xFF030A13}, new float[]{0, 0.35f, 0.7f, 1});
        float cx = w * 0.5f, chao = h * 0.665f;
        blocos(chao);
        float m = w * 0.235f, ombro = h * 0.27f, topo = h * 0.128f;
        // Luz que vaza do arco para a parede.
        radial(cx, h * 0.33f, w * 0.85f, 0x593E9BE0);
        // Moldura de pedra, com o fio dourado por dentro.
        arco(cx, m + 21 * d, topo - 24 * d, ombro, chao);
        preenche(topo - 24 * d, chao, 0xFF3B658F, 0xFF142C46);
        traco(1.6f * d, 0xFF8FBCE6);
        arco(cx, m + 4 * d, topo - 5 * d, ombro, chao);
        preenche(topo, chao, 0xFF0C1E32, 0xFF081626);
        traco(1.6f * d, 0xCCE9BE5C);
        // Miolo aceso.
        arco(cx, m, topo, ombro, chao);
        preenche(topo, chao, 0xFF1C6CAF, 0xFF0B2F55);
        int s = c.save();
        c.clipPath(f);
        radial(cx, h * 0.245f, w * 0.52f, 0xCC9BDCFF);
        radial(cx, h * 0.245f, w * 0.2f, 0x99FFFFFF);
        float fx = cx, fy = h * 0.2f;
        for (int i = 0; i < 9; i++) {
            double a = Math.PI * (0.08 + 0.105 * i), a2 = a + 0.1;
            float k = h * 0.6f;
            f.reset();
            f.moveTo(fx, fy);
            f.lineTo(fx + (float) Math.cos(a) * k, fy + (float) Math.sin(a) * k);
            f.lineTo(fx + (float) Math.cos(a2) * k, fy + (float) Math.sin(a2) * k);
            f.close();
            p.setColor(i % 2 == 0 ? 0x1FFFFFFF : 0x12FFFFFF);
            c.drawPath(f, p);
        }
        // Selo no alto do portal.
        selo(cx, h * 0.222f, w * 0.135f);
        c.restoreToCount(s);
        // Pedra-chave e runas na moldura.
        gema(cx, topo - 14 * d, 8 * d);
        for (int lado = -1; lado <= 1; lado += 2) {
            for (int i = 0; i < 9; i++) {
                float y = ombro + (chao - ombro) * (i + 0.5f) / 9;
                losango(cx + lado * (m + 12.5f * d), y, 3.4f * d, 0xB3FFD86B);
            }
        }
        piso(cx, chao, m);
        coluna(w * 0.045f, h * 0.1f, chao + 14 * d);
        coluna(w * 0.955f, h * 0.1f, chao + 14 * d);
    }

    private void blocos(float chao) {
        float alto = 30 * d, largo = 62 * d;
        Random sorte = new Random(8);
        int linha = 0;
        for (float y = 0; y < chao; y += alto, linha++) {
            for (float x = (linha % 2) * -largo / 2; x < w; x += largo) {
                p.setColor(sorte.nextInt(4) == 0 ? 0x1A7DB4E2 : 0x0A7DB4E2);
                c.drawRoundRect(x + d, y + d, x + largo - d, y + alto - d, 3 * d, 3 * d, p);
            }
        }
    }

    private void piso(float cx, float chao, float m) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, chao, 0, h, 0xFF15395C, 0xFF030A13, Shader.TileMode.CLAMP));
        c.drawRect(0, chao, w, h, p);
        p.setShader(null);
        int s = c.save();
        c.clipRect(0, chao, w, h);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        p.setColor(0x336FA8D8);
        for (int i = -9; i <= 9; i++) c.drawLine(cx + i * w * 0.075f, chao, cx + i * w * 0.32f, h, p);
        for (int i = 1; i < 9; i++) {
            float y = chao + (h - chao) * i * i / 64f;
            c.drawLine(0, y, w, y, p);
        }
        p.setStyle(Paint.Style.FILL);
        // Luz do portal no chão.
        f.reset();
        f.moveTo(cx - m, chao);
        f.lineTo(cx + m, chao);
        f.lineTo(cx + m * 1.9f, h * 0.9f);
        f.lineTo(cx - m * 1.9f, h * 0.9f);
        f.close();
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, chao, 0, h * 0.9f, 0x737CCBFF, 0x007CCBFF, Shader.TileMode.CLAMP));
        c.drawPath(f, p);
        p.setShader(null);
        c.restoreToCount(s);
        p.setColor(0x99A9D6F5);
        c.drawRect(0, chao - 0.7f * d, w, chao + 0.7f * d, p);
    }

    private void coluna(float x, float topo, float base) {
        float m = w * 0.055f;
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(x - m, 0, x + m, 0, new int[]{0xFF10263C, 0xFF3A648E, 0xFF10263C}, null, Shader.TileMode.CLAMP));
        c.drawRect(x - m, topo, x + m, base, p);
        c.drawRoundRect(x - m * 1.45f, base - 13 * d, x + m * 1.45f, base, 3 * d, 3 * d, p);
        p.setShader(null);
        p.setColor(0x40061320);
        for (int i = -1; i <= 1; i++) c.drawRect(x + i * m * 0.5f - d, topo, x + i * m * 0.5f + d, base - 14 * d, p);
        p.setColor(0xCCE9BE5C);
        c.drawRect(x - m * 1.45f, base - 14 * d, x + m * 1.45f, base - 12.6f * d, p);
    }

    /** Arco ogival: lados retos até o ombro e duas curvas que se encontram na ponta. */
    private void arco(float cx, float m, float topo, float ombro, float base) {
        f.reset();
        f.moveTo(cx - m, base);
        f.lineTo(cx - m, ombro);
        f.cubicTo(cx - m, ombro - (ombro - topo) * 0.55f, cx - m * 0.45f, topo + (ombro - topo) * 0.18f, cx, topo);
        f.cubicTo(cx + m * 0.45f, topo + (ombro - topo) * 0.18f, cx + m, ombro - (ombro - topo) * 0.55f, cx + m, ombro);
        f.lineTo(cx + m, base);
        f.close();
    }

    private void selo(float cx, float cy, float raio) {
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xB3FFFFFF);
        p.setStrokeWidth(1.5f * d);
        c.drawCircle(cx, cy, raio, p);
        p.setStrokeWidth(d);
        c.drawCircle(cx, cy, raio * 0.82f, p);
        for (int i = 0; i < 2; i++) {
            f.reset();
            for (int k = 0; k < 3; k++) {
                double a = Math.PI * (2 * k / 3.0 + i / 3.0) - Math.PI / 2;
                float x = cx + (float) Math.cos(a) * raio * 0.82f, y = cy + (float) Math.sin(a) * raio * 0.82f;
                if (k == 0) f.moveTo(x, y); else f.lineTo(x, y);
            }
            f.close();
            c.drawPath(f, p);
        }
        p.setStyle(Paint.Style.FILL);
        losango(cx, cy, raio * 0.24f, 0xE6FFFFFF);
    }

    // ===================== 3. Céu em brasa =====================

    private void brasa(@Nullable Bitmap textura) {
        vertical(0, h, new int[]{0xFF05203B, 0xFF0B3A63, 0xFF123A5C, 0xFF2A2430, 0xFF3B1808},
                new float[]{0, 0.22f, 0.45f, 0.66f, 1});
        float cx = w * 0.5f, cy = h * 0.45f;
        // Raios largos saindo de trás da carta.
        for (int i = 0; i < 18; i++) {
            double a = Math.PI * 2 * i / 18 + 0.06, a2 = a + 0.17;
            float k = h * 0.75f;
            f.reset();
            f.moveTo(cx, cy);
            f.lineTo(cx + (float) Math.cos(a) * k, cy + (float) Math.sin(a) * k);
            f.lineTo(cx + (float) Math.cos(a2) * k, cy + (float) Math.sin(a2) * k);
            f.close();
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(cx, cy, k, 0x4D6CC0F5, 0x006CC0F5, Shader.TileMode.CLAMP));
            c.drawPath(f, p);
        }
        p.setShader(null);
        radial(cx, cy, w * 0.8f, 0x4D4FA3DE);
        if (textura != null) {
            // A textura laranja sobe do rodapé e some no azul.
            float t = h * 0.56f;
            RectF alvo = new RectF(-w * 0.35f, t, w * 1.35f, h);
            int s = c.saveLayer(0, t, w, h, null);
            p.setColor(0xFF000000);
            c.drawBitmap(textura, new Rect(0, 6, textura.getWidth(), textura.getHeight() - 2), alvo, p);
            p.setColor(0x66200A02);
            c.drawRect(0, t, w, h, p);
            Paint mascara = new Paint();
            mascara.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN));
            mascara.setShader(new LinearGradient(0, t, 0, h * 0.84f, 0, 0xFF000000, Shader.TileMode.CLAMP));
            c.drawRect(0, t, w, h, mascara);
            c.restoreToCount(s);
        }
        nuvem(w * 0.14f, h * 0.262f, w * 0.36f, 0x33FFA661);
        nuvem(w * 0.88f, h * 0.285f, w * 0.34f, 0x2EFFA661);
        nuvem(w * 0.55f, h * 0.15f, w * 0.3f, 0x1F9FD4F7);
        nuvem(w * 0.2f, h * 0.655f, w * 0.46f, 0x40FF9A4D);
        nuvem(w * 0.85f, h * 0.675f, w * 0.44f, 0x33FF9A4D);
    }

    // ===================== Formas =====================

    private void vertical(float t, float b, int[] tons, float[] onde) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, t, 0, b, tons, onde, Shader.TileMode.CLAMP));
        c.drawRect(0, t, w, b, p);
        p.setShader(null);
    }

    private void nevoa(float y, float alto, int tom) {
        vertical(y - alto / 2, y + alto / 2, new int[]{tom & 0x00FFFFFF, tom, tom & 0x00FFFFFF}, null);
    }

    /** Nuvem fina e comprida: três manchas achatadas. */
    private void nuvem(float x, float y, float largo, int tom) {
        int s = c.save();
        c.scale(1, 0.13f, x, y);
        radial(x, y, largo, tom);
        radial(x - largo * 0.35f, y - largo * 0.5f, largo * 0.6f, tom);
        radial(x + largo * 0.4f, y + largo * 0.45f, largo * 0.7f, tom);
        c.restoreToCount(s);
    }

    private void radial(float x, float y, float raio, int tom) {
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(x, y, Math.max(1, raio), tom, tom & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, raio, p);
        p.setShader(null);
    }

    private void preenche(float t, float b, int topo, int base) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, t, 0, b, topo, base, Shader.TileMode.CLAMP));
        c.drawPath(f, p);
        p.setShader(null);
    }

    private void traco(float espessura, int tom) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(espessura);
        p.setColor(tom);
        c.drawPath(f, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void triangulo(float x1, float y1, float x2, float y2, float x3, float y3, int tom) {
        f.reset();
        f.moveTo(x1, y1);
        f.lineTo(x2, y2);
        f.lineTo(x3, y3);
        f.close();
        p.setColor(tom);
        c.drawPath(f, p);
    }

    private void losango(float x, float y, float raio, int tom) {
        triangulo(x - raio, y, x, y - raio, x + raio, y, tom);
        triangulo(x - raio, y, x, y + raio, x + raio, y, tom);
    }

    private void gema(float x, float y, float raio) {
        losango(x, y, raio * 1.25f, 0xFF101C2A);
        triangulo(x, y - raio, x, y, x - raio, y, 0xFFFFF6D0);
        triangulo(x, y - raio, x + raio, y, x, y, 0xFFFFDF7E);
        triangulo(x, y + raio, x - raio, y, x, y, 0xFFE9AE3A);
        triangulo(x, y + raio, x + raio, y, x, y, 0xFFB0741A);
    }
}
