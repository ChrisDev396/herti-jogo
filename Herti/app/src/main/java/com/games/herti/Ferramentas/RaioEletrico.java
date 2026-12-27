package com.games.herti.Ferramentas;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

import java.util.Random;

/** Traço de raio usado pelas animações em Canvas: o caminho serrilhado e o desenho em três camadas. */
final class RaioEletrico {

    private RaioEletrico() {
    }

    /**
     * Caminho serrilhado entre dois pontos (x, y, x, y...), por deslocamento de ponto médio.
     * {@code tortura} é o quanto ele se desvia da reta, em relação ao comprimento.
     */
    static float[] caminho(Random r, float x1, float y1, float x2, float y2, float tortura, float dp) {
        float dist = (float) Math.hypot(x2 - x1, y2 - y1);
        int n = dist > 90f * dp ? 16 : 8;
        float[] p = new float[(n + 1) * 2];
        p[0] = x1;
        p[1] = y1;
        p[n * 2] = x2;
        p[n * 2 + 1] = y2;
        float desvio = Math.min(dist, 220f * dp) * tortura;
        for (int passo = n; passo > 1; passo /= 2) {
            for (int i = 0; i < n; i += passo) {
                int m = (i + passo / 2) * 2, a = i * 2, b = (i + passo) * 2;
                float nx = p[a + 1] - p[b + 1], ny = p[b] - p[a], len = (float) Math.hypot(nx, ny);
                float d = len > 0f ? (r.nextFloat() - 0.5f) * desvio / len : 0f;
                p[m] = (p[a] + p[b]) / 2f + nx * d;
                p[m + 1] = (p[a + 1] + p[b + 1]) / 2f + ny * d;
            }
            desvio *= 0.55f;
        }
        return p;
    }

    /**
     * Desenha o caminho em três camadas ({@code cores}: halo, corpo e miolo). Com {@code corre} abaixo
     * de 1, só o que o raio já andou, saindo das duas pontas até se encontrar no meio.
     */
    static void desenhar(Canvas canvas, Paint linha, Path path, float[] p, float corre, float largura,
                         float alpha, int[] cores) {
        if (alpha <= 0f || corre <= 0f) return;
        int n = p.length / 2 - 1, k = corre >= 1f ? n : Math.max(1, Math.round(n * corre / 2f));
        path.reset();
        path.moveTo(p[0], p[1]);
        for (int i = 1; i <= k; i++) path.lineTo(p[i * 2], p[i * 2 + 1]);
        if (corre < 1f) {
            path.moveTo(p[n * 2], p[n * 2 + 1]);
            for (int i = n - 1; i >= n - k; i--) path.lineTo(p[i * 2], p[i * 2 + 1]);
        }
        camada(canvas, linha, path, largura * 4f, cores[0], 60 * alpha);
        camada(canvas, linha, path, largura * 1.9f, cores[1], 130 * alpha);
        camada(canvas, linha, path, largura * 0.75f, cores[2], 255 * alpha);
    }

    private static void camada(Canvas canvas, Paint linha, Path path, float largura, int cor, float alpha) {
        linha.setStrokeWidth(largura);
        linha.setColor((Math.max(0, Math.min(255, (int) alpha)) << 24) | (cor & 0xFFFFFF));
        canvas.drawPath(path, linha);
    }
}
