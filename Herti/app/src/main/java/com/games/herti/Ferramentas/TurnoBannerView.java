package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

/**
 * Aviso de troca de turno: uma faixa translúcida, com filetes finos que se abrem do centro e um
 * losango em cada ponta, atravessa o campo de quem vai jogar (perto da HUD no turno do jogador,
 * no alto da mesa no turno do bot). O texto entra com o espaçamento se fechando e um brilho passa
 * por ele; no fim a faixa se recolhe. Dourado no turno do jogador, carmim no do bot. Tudo em Canvas.
 */
public class TurnoBannerView extends View {

    public static final long ABRIR_MS = 380L;
    public static final long PAUSA_MS = 820L;
    public static final long FECHAR_MS = 340L;
    public static final long TOTAL_MS = ABRIR_MS + PAUSA_MS + FECHAR_MS;

    public static final int COR_OURO = 0, COR_CARMIM = 1, COR_AZUL = 2;
    private static final long CICLO_BRILHO_MS = 2800L;

    private final float dp;
    private final String texto;
    private final float centroY;
    private final Runnable aoTerminar;
    /** Fixa (tela de resultado): abre e fica, respirando; sem saída automática. */
    private boolean fixo;
    private String subtitulo;
    private final Paint paintSub = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintAditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintTexto = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint paintContorno = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Path path = new Path();
    private float tamanhoTexto;

    private long inicioMs = -1L;
    private boolean terminou;

    // Cores: claro, médio, escuro, brilho.
    // (paleta azul: vitória; carmim: derrota e turno do bot; ouro: turno do jogador)
    private final int corClara, corMedia, corEscura, corBrilho;

    public TurnoBannerView(Context context, String texto, boolean jogador, float centroY,
                           Typeface fonte, Runnable aoTerminar) {
        // O tamanho da fonte é o mesmo nos dois turnos: calculado pelo texto mais longo
        // ("seu turno" x "turno do oponente"), para a faixa não mudar de tamanho entre eles.
        this(context, maiusculas(texto), jogador ? COR_AZUL : COR_CARMIM, centroY, fonte, 34f, aoTerminar,
                maiusculas(Textos.t(Textos.TURNO_SEU)),
                maiusculas(Textos.t(Textos.TURNO_OPONENTE)));
    }

    private static String maiusculas(String s) {
        return s == null ? null : s.toUpperCase(java.util.Locale.getDefault());
    }

    /**
     * Faixa fixa para o resultado da partida ({@code centroY} &lt; 0 = centro da view). O texto
     * ocupa até 78% da largura.
     */
    public static TurnoBannerView resultado(Context context, String titulo, String subtitulo, boolean vitoria,
                                            Typeface fonte, float centroY) {
        // Mesmo tamanho da faixa de turno (34dp, medido pelos textos de turno também).
        TurnoBannerView v = new TurnoBannerView(context, titulo, vitoria ? COR_AZUL : COR_CARMIM, centroY, fonte, 34f, null,
                titulo, maiusculas(Textos.t(Textos.TURNO_SEU)), maiusculas(Textos.t(Textos.TURNO_OPONENTE)));
        v.fixo = true;
        v.subtitulo = subtitulo;
        v.paintSub.setTypeface(fonte);
        v.paintSub.setTextAlign(Paint.Align.CENTER);
        v.paintSub.setTextSize(v.tamanhoTexto * 0.32f);
        return v;
    }

    /** Altura que a faixa fixa precisa (para o layout). */
    public int alturaFixa() {
        return Math.round(tamanhoTexto * (subtitulo != null ? 2.9f : 2.3f) + 12f * dp);
    }

    private TurnoBannerView(Context context, String texto, int paleta, float centroY,
                            Typeface fonte, float tamanhoDp, Runnable aoTerminar,
                            String... textosReferencia) {
        super(context);
        this.dp = context.getResources().getDisplayMetrics().density;
        this.texto = texto;
        this.centroY = centroY;
        this.aoTerminar = aoTerminar;
        if (paleta == COR_AZUL) {
            corClara = Color.parseColor("#FFE4F4FF");
            corMedia = Color.parseColor("#FF7CC4FF");
            corEscura = Color.parseColor("#FF2563B8");
            corBrilho = Color.rgb(90, 170, 255);
        } else if (paleta == COR_OURO) {
            corClara = Color.parseColor("#FFF7E3A8");
            corMedia = Color.parseColor("#FFE0B45A");
            corEscura = Color.parseColor("#FF9C6A22");
            corBrilho = Color.rgb(255, 205, 110);
        } else {
            corClara = Color.parseColor("#FFF6D2CC");
            corMedia = Color.parseColor("#FFD8685C");
            corEscura = Color.parseColor("#FF7E2328");
            corBrilho = Color.rgb(255, 90, 80);
        }
        float largura = context.getResources().getDisplayMetrics().widthPixels;
        float tam = Math.min(tamanhoDp * dp, largura * (tamanhoDp > 40f ? 0.14f : 0.085f));
        paintTexto.setTypeface(fonte);
        paintTexto.setTextAlign(Paint.Align.CENTER);
        paintTexto.setTextSize(tam);
        // O texto (e o espaçamento) nunca passam de 78% da largura. Mede o mais longo entre
        // o próprio texto e os de referência, para que todos usem o mesmo tamanho.
        float medido = paintTexto.measureText(texto);
        for (String ref : textosReferencia) {
            if (ref != null) {
                medido = Math.max(medido, paintTexto.measureText(ref.trim()));
            }
        }
        if (medido > largura * 0.78f && medido > 0) {
            tam *= largura * 0.78f / medido;
        }
        tamanhoTexto = tam;
        paintTexto.setTextSize(tam);
        paintContorno.setTypeface(fonte);
        paintContorno.setTextAlign(Paint.Align.CENTER);
        paintContorno.setStyle(Paint.Style.STROKE);
        paintContorno.setStrokeJoin(Paint.Join.ROUND);
        paintAditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
    }

    private static float suave(float f) {
        f = Math.max(0f, Math.min(1f, f));
        return f * f * (3f - 2f * f);
    }

    private static float saidaCubica(float f) {
        f = Math.max(0f, Math.min(1f, f));
        float u = 1f - f;
        return 1f - u * u * u;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long agora = SystemClock.uptimeMillis();
        if (inicioMs < 0) inicioMs = agora;
        long t = agora - inicioMs;
        int w = getWidth();
        if (w <= 0) return;
        if (!fixo && t >= TOTAL_MS) {
            terminar();
            return;
        }

        float abre = saidaCubica(t / (float) ABRIR_MS);                       // 0..1 na entrada
        float fecha = fixo ? 0f : suave((t - ABRIR_MS - PAUSA_MS) / (float) FECHAR_MS);    // 0..1 na saída
        float presenca = 1f - fecha;
        float respira = fixo && t > ABRIR_MS ? 0.85f + 0.15f * (float) Math.sin((t - ABRIR_MS) / 700.0) : 1f;
        float cx = w / 2f;
        float cy = centroY >= 0 ? centroY : getHeight() / 2f;
        float altFaixa = (subtitulo != null ? tamanhoTexto * 2.7f : tamanhoTexto * 2.1f) * (1f - 0.55f * fecha);
        float yTitulo = subtitulo != null ? cy - tamanhoTexto * 0.28f : cy;
        float meiaLarg = w * 0.5f * abre;

        // Faixa escura translúcida, sumindo nas pontas.
        int aFaixa = (int) (150 * presenca * abre);
        paint.setShader(new LinearGradient(cx - w / 2f, 0, cx + w / 2f, 0,
                new int[]{Color.TRANSPARENT, Color.argb(aFaixa, 8, 10, 18), Color.argb(aFaixa, 8, 10, 18), Color.TRANSPARENT},
                new float[]{0f, 0.28f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(cx - meiaLarg, cy - altFaixa / 2f, cx + meiaLarg, cy + altFaixa / 2f, paint);
        paint.setShader(null);

        // Halo da cor do turno atrás do texto.
        float raioHalo = Math.max(1f, w * 0.42f * abre);
        int aHalo = (int) (60 * presenca * abre * respira);
        paintAditivo.setShader(new RadialGradient(cx, cy, raioHalo,
                new int[]{Color.argb(aHalo, Color.red(corBrilho), Color.green(corBrilho), Color.blue(corBrilho)), Color.TRANSPARENT},
                null, Shader.TileMode.CLAMP));
        canvas.save();
        canvas.scale(1f, 0.28f, cx, cy);
        canvas.drawCircle(cx, cy, raioHalo, paintAditivo);
        canvas.restore();
        paintAditivo.setShader(null);

        // Filetes de cima e de baixo, abrindo do centro, com losangos nas pontas.
        float yCima = cy - altFaixa / 2f;
        float yBaixo = cy + altFaixa / 2f;
        desenharFilete(canvas, w, cx, yCima, meiaLarg * 0.92f, presenca);
        desenharFilete(canvas, w, cx, yBaixo, meiaLarg * 0.92f, presenca);

        // Texto: entra com o espaçamento se fechando e sobe um pouco; sai subindo e apagando.
        float entraTexto = saidaCubica((t - ABRIR_MS * 0.35f) / (float) (ABRIR_MS * 0.9f));
        float aTexto = entraTexto * presenca;
        if (aTexto > 0.01f) {
            paintContorno.setTextSize(tamanhoTexto);
            Paint.FontMetrics fm = paintTexto.getFontMetrics();
            float base = yTitulo - (fm.ascent + fm.descent) / 2f + (1f - entraTexto) * 6f * dp - fecha * 8f * dp;
            float metade = paintTexto.measureText(texto) / 2f;


            // Preenchimento em degradê (claro em cima, mais forte embaixo).
            paintTexto.setShader(new LinearGradient(0, base + fm.ascent * 0.8f, 0, base + fm.descent,
                    // Letras brancas no turno e no resultado (o colorido fica só na faixa/brilho).
                    new int[]{Color.WHITE, Color.WHITE, Color.rgb(232, 232, 232)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            paintTexto.setAlpha((int) (255 * aTexto));
            canvas.drawText(texto, cx, base, paintTexto);
            paintTexto.setShader(null);

            // Brilho que atravessa as letras logo depois de entrarem (na faixa fixa, de tempos em tempos).
            long tb = (long) (t - ABRIR_MS * 0.8f);
            if (fixo && tb > 0) tb %= CICLO_BRILHO_MS;
            float fb = tb / 620f;
            if (fb > 0f && fb < 1f) {
                float bx = cx - metade - tamanhoTexto + (metade * 2f + tamanhoTexto * 2f) * fb;
                float lb = tamanhoTexto * 1.2f;
                paintTexto.setShader(new LinearGradient(bx - lb, 0, bx + lb, 0,
                        new int[]{Color.TRANSPARENT, Color.argb((int) (170 * aTexto), 255, 250, 235), Color.TRANSPARENT},
                        null, Shader.TileMode.CLAMP));
                paintTexto.setAlpha(255);
                paintTexto.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
                canvas.drawText(texto, cx, base, paintTexto);
                paintTexto.setXfermode(null);
                paintTexto.setShader(null);
            }
            if (subtitulo != null) {
                Paint.FontMetrics fs = paintSub.getFontMetrics();
                float baseSub = base + fm.descent + (-fs.ascent) + tamanhoTexto * 0.12f;
                paintSub.setColor(withAlpha(Color.WHITE, (int) (235 * aTexto)));
                paintSub.clearShadowLayer();
                canvas.drawText(subtitulo, cx, baseSub, paintSub);
            }
        }
        postInvalidateOnAnimation();
    }

    private void desenharFilete(Canvas canvas, int w, float cx, float y, float meia, float presenca) {
        if (meia <= 1f) return;
        int a = (int) (230 * presenca);
        float esp = Math.max(1f, 1.2f * dp);
        paint.setShader(new LinearGradient(cx - meia, 0, cx + meia, 0,
                new int[]{Color.TRANSPARENT, withAlpha(corMedia, a), withAlpha(corClara, a), withAlpha(corMedia, a), Color.TRANSPARENT},
                new float[]{0f, 0.25f, 0.5f, 0.75f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(cx - meia, y - esp / 2f, cx + meia, y + esp / 2f, paint);
        paint.setShader(null);
        // Losango no centro do filete.
        float r = 3.6f * dp;
        paint.setColor(withAlpha(corClara, a));
        path.reset();
        path.moveTo(cx, y - r);
        path.lineTo(cx + r * 1.6f, y);
        path.lineTo(cx, y + r);
        path.lineTo(cx - r * 1.6f, y);
        path.close();
        canvas.drawPath(path, paint);
        paintAditivo.setShader(new RadialGradient(cx, y, r * 4f,
                new int[]{Color.argb((int) (120 * presenca), Color.red(corBrilho), Color.green(corBrilho), Color.blue(corBrilho)), Color.TRANSPARENT},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, y, r * 4f, paintAditivo);
        paintAditivo.setShader(null);
    }

    private static int withAlpha(int cor, int a) {
        return Color.argb(Math.max(0, Math.min(255, a)), Color.red(cor), Color.green(cor), Color.blue(cor));
    }

    /** Encerra já (turno mudou de novo antes do fim). */
    public void terminar() {
        if (terminou) return;
        terminou = true;
        post(() -> {
            if (getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) getParent()).removeView(this);
            }
            if (aoTerminar != null) aoTerminar.run();
        });
    }
}
