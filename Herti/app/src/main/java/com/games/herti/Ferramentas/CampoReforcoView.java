package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Reforço: aura dourada no campo de batalha, plana (2D), atrás da HUD do jogador. Fica ativa até o
 * fim do turno: uma névoa quente e discreta respira junto à borda da barra e fiapos de luz e
 * pequenas partículas sobem devagar, sem contornos. Cada carta que ganha o bônus dá um surto curto
 * ({@link #reforcar}). No fim do turno a aura se apaga ({@link #desativar}) e a view se remove.
 * Mistura de cor normal (sem ADD: com ADD a luz sumia quando só esta view era redesenhada).
 */
public class CampoReforcoView extends View {

    private static final long ENTRADA_MS = 700L;
    private static final long PRONTO_MS = 450L;   // o jogo segue sem esperar a aura inteira
    private static final long SAIDA_MS = 650L;

    private final float dp;
    private final View faixa;
    private Runnable onPronto;
    private long inicioMs = -1L;
    private long ultimoMs = -1L;
    private long sumirDesdeMs = -1L;
    private float surto;          // 1 logo após um bônus, decai
    private float acumFiapo, acumBrilho;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final List<Fiapo> fiapos = new ArrayList<>();
    private final List<Brilho> brilhos = new ArrayList<>();

    /** Fiapo de luz que sobe do chão do campo. */
    private static final class Fiapo {
        float x, y, vel, comp, larg, fase, vida, vidaMax, forca;
    }

    /** Partícula pequena que sobe oscilando. */
    private static final class Brilho {
        float x, y, vel, tam, fase, vida, vidaMax;
    }

    public CampoReforcoView(Context context, View principal, View faixa, Runnable onPronto) {
        super(context);
        this.dp = context.getResources().getDisplayMetrics().density;
        this.faixa = faixa;
        this.onPronto = onPronto;
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
        linha.setStyle(Paint.Style.STROKE);
        linha.setStrokeCap(Paint.Cap.ROUND);
    }

    public boolean sumindo() {
        return sumirDesdeMs >= 0;
    }

    /** Bônus aplicado (ou outro Reforço): a névoa clareia e sobem mais fiapos por um instante. */
    public void reforcar() {
        surto = 1f;
        float base = baseY();
        int w = getWidth();
        for (int i = 0; i < 10 && w > 0; i++) fiapos.add(novoFiapo(w, base, 1.3f));
        postInvalidateOnAnimation();
    }

    public void desativar() {
        if (sumirDesdeMs >= 0) return;
        sumirDesdeMs = SystemClock.uptimeMillis();
        postInvalidateOnAnimation();
    }

    /** Chão do campo: borda de cima da faixa da HUD. */
    private float baseY() {
        if (faixa != null && faixa.isAttachedToWindow() && faixa.getHeight() > 0) {
            int[] a = new int[2];
            int[] b = new int[2];
            faixa.getLocationOnScreen(a);
            getLocationOnScreen(b);
            return a[1] - b[1];
        }
        return getHeight() * 0.74f;
    }

    private Fiapo novoFiapo(int w, float base, float forca) {
        Fiapo f = new Fiapo();
        f.x = random.nextFloat() * w;
        f.y = base - random.nextFloat() * 14f * dp;
        f.vel = (45f + random.nextFloat() * 60f) * dp;
        f.comp = (40f + random.nextFloat() * 70f) * dp;
        f.larg = (1.4f + random.nextFloat() * 2.2f) * dp;
        f.fase = random.nextFloat() * 6.28f;
        f.vida = f.vidaMax = 1.5f + random.nextFloat() * 1.1f;
        f.forca = forca;
        return f;
    }

    private Brilho novoBrilho(int w, float base) {
        Brilho b = new Brilho();
        b.x = random.nextFloat() * w;
        b.y = base - random.nextFloat() * 30f * dp;
        b.vel = (22f + random.nextFloat() * 40f) * dp;
        b.tam = (0.9f + random.nextFloat() * 1.1f) * dp;
        b.fase = random.nextFloat() * 6.28f;
        b.vida = b.vidaMax = 1.6f + random.nextFloat() * 1.4f;
        return b;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long agora = SystemClock.uptimeMillis();
        if (inicioMs < 0) {
            inicioMs = agora;
            ultimoMs = agora;
        }
        long t = agora - inicioMs;
        float dt = Math.min(0.05f, (agora - ultimoMs) / 1000f);
        ultimoMs = agora;
        if (onPronto != null && t >= PRONTO_MS) {
            Runnable r = onPronto;
            onPronto = null;
            r.run();
        }
        float sai = 1f;
        if (sumirDesdeMs >= 0) {
            sai = 1f - (agora - sumirDesdeMs) / (float) SAIDA_MS;
            if (sai <= 0f) {
                remover();
                return;
            }
        }
        int w = getWidth();
        float base = baseY();
        float seg = t / 1000f;
        float entra = Math.min(1f, t / (float) ENTRADA_MS);
        float presenca = entra * entra * (3f - 2f * entra) * sai;
        surto = Math.max(0f, surto - dt * 1.4f);

        // Névoa quente junto à barra, respirando devagar.
        float respira = 0.85f + 0.15f * (float) Math.sin(seg * 1.7f);
        float alturaNevoa = Math.min(base * 0.34f, 260f * dp) * (0.55f + 0.45f * presenca)
                * (1f + 0.12f * surto);
        float a = presenca * (respira + 0.55f * surto);
        paint.setShader(new LinearGradient(0, base, 0, base - alturaNevoa,
                new int[]{Color.argb(clamp(85 * a), 255, 196, 82), Color.argb(clamp(38 * a), 255, 184, 70),
                        Color.argb(clamp(12 * a), 255, 176, 60), Color.TRANSPARENT},
                new float[]{0f, 0.28f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, base - alturaNevoa, w, base, paint);
        paint.setShader(null);

        // Fiapos de luz subindo (nascem enquanto a aura está ativa).
        if (sumirDesdeMs < 0) {
            acumFiapo += dt * (9f + 10f * surto) * presenca;
            while (acumFiapo >= 1f) {
                acumFiapo -= 1f;
                fiapos.add(novoFiapo(w, base, 1f));
            }
            acumBrilho += dt * 7f * presenca;
            while (acumBrilho >= 1f) {
                acumBrilho -= 1f;
                brilhos.add(novoBrilho(w, base));
            }
        }
        for (int i = fiapos.size() - 1; i >= 0; i--) {
            Fiapo f = fiapos.get(i);
            f.vida -= dt;
            if (f.vida <= 0f) {
                fiapos.remove(i);
                continue;
            }
            f.y -= f.vel * dt;
            float vidaRel = 1f - f.vida / f.vidaMax;                  // 0 → 1
            float fade = (float) Math.sin(Math.PI * vidaRel);         // entra e sai suave
            float alfa = 70f * fade * f.forca * presenca;
            if (alfa < 2f) continue;
            float x = f.x + (float) Math.sin(seg * 1.3f + f.fase) * 5f * dp;
            float cabeca = f.y, cauda = f.y + f.comp;
            linha.setStrokeWidth(f.larg);
            linha.setShader(new LinearGradient(0, cauda, 0, cabeca,
                    new int[]{Color.TRANSPARENT, Color.argb(clamp(alfa), 255, 214, 120),
                            Color.argb(clamp(alfa * 0.35f), 255, 230, 160)},
                    new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawLine(x, cauda, x, cabeca, linha);
        }
        linha.setShader(null);

        // Partículas pequenas oscilando para cima.
        for (int i = brilhos.size() - 1; i >= 0; i--) {
            Brilho b = brilhos.get(i);
            b.vida -= dt;
            if (b.vida <= 0f) {
                brilhos.remove(i);
                continue;
            }
            b.y -= b.vel * dt;
            float vidaRel = 1f - b.vida / b.vidaMax;
            float fade = (float) Math.sin(Math.PI * vidaRel);
            float x = b.x + (float) Math.sin(seg * 2.1f + b.fase) * 7f * dp;
            float alfa = 150f * fade * presenca;
            paint.setColor(Color.argb(clamp(alfa * 0.22f), 255, 200, 90));
            canvas.drawCircle(x, b.y, b.tam * 3.2f, paint);
            paint.setColor(Color.argb(clamp(alfa), 255, 238, 185));
            canvas.drawCircle(x, b.y, b.tam, paint);
        }

        postInvalidateOnAnimation();
    }

    private static int clamp(float v) {
        return Math.max(0, Math.min(255, (int) v));
    }

    private boolean removendo;

    /** Remove fora do onDraw (remover durante o desenho do pai derruba o app). */
    private void remover() {
        if (removendo) return;
        removendo = true;
        post(() -> {
            if (getParent() instanceof ViewGroup) {
                ((ViewGroup) getParent()).removeView(this);
            }
        });
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        // Nunca deixa o jogo esperando a entrada da aura.
        if (onPronto != null) {
            Runnable r = onPronto;
            onPronto = null;
            r.run();
        }
    }
}
