package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ComposeShader;
import android.graphics.Matrix;
import android.graphics.PorterDuff;
import android.os.SystemClock;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.view.View;

/**
 * Fundo da batalha com a cara do guardião da fase: chão de pedra visto de cima, no mesmo jeito
 * do fundo padrão (lajes irregulares, terra, musgo nas laterais e luz colorida nas pontas),
 * com algumas juntas acesas na cor do guardião. Cada guardião (minion1..minion6) tem a sua
 * paleta: madeira e roxo, lava, jade, ouro, gelo e pedra arcana.
 * <p>
 * Gerada por código, pixel a pixel (ruído + Voronoi), numa resolução menor e ampliada com
 * filtro, o que deixa o aspecto pintado e suave. A geração roda numa thread separada; a view
 * aparece com fade quando a textura fica pronta e então chama {@code aoFicarPronto}.
 * Semente fixa: o desenho é sempre igual.
 */
public class FundoGuardiaoView extends View {

    private static final float CENTRO_X = 0.5f;
    private static final float CENTRO_Y = 0.42f;
    private static final long DURACAO_FADE_MS = 450L;

    /** Paleta de uma textura (RGB 0..255). */
    private static final class Paleta {
        float[] terraEscura, terraClara, pedraEscura, pedraClara, fenda, musgo, tom, brilho;
        float alongamento = 1f;   // > 1 estica as lajes na vertical
        float densidade = 0.55f;  // fração de células que viram pedra
        float forcaTom = 0.6f;    // quanto do tom colorido entra nas pontas
        float forcaBrilho = 0.9f; // brilho nas fendas
        float forcaMusgo = 0.6f;  // quanto o musgo (ou cinza, areia, geada) cobre
        float luz = 0.62f;        // brilho geral (o padrão é escuro e apagado, como o lotr5)
    }

    private final String guardiao;
    private final Runnable aoFicarPronto;
    private Bitmap bitmap;
    private int geracao;
    private final Paint paintBitmap = new Paint(Paint.FILTER_BITMAP_FLAG);

    // ---- Lava viva (minion2 / bg_lava): brilho suave correndo pelas fendas laranja ----
    /** Redução do mapa de brilho da lava em relação à tela (fica macio ao ampliar). */
    private static final int REDUCAO_LAVA = 4;
    /** Intensidade máxima do brilho por cima da lava (0..1): bem discreta. */
    private static final float FORCA_LAVA = 0.8f;
    /** Mapa de brilho: só os pixels de lava, num tom mais quente e claro; null fora da lava. */
    private Bitmap brilhoLava;
    private BitmapShader shaderLava;
    private final Paint paintLava = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrizOnda = new Matrix();
    private Shader ondaA, ondaB;
    private long ultimoLavaMs = -1L;
    /** Tempo da animação da lava em segundos (para de contar quando pausada). */
    private float segLava;
    private boolean lavaPausada;

    /** Este fundo tem a lava animada (minion2)? */
    public boolean temLava() {
        return "minion2".equals(guardiao);
    }

    public boolean isLavaPausada() {
        return lavaPausada;
    }

    /**
     * Modo desenvolvedor: desliga (true) o brilho da lava, mostrando o asset puro, ou religa (false),
     * retomando a animação de onde parou.
     */
    public void setLavaPausada(boolean pausada) {
        lavaPausada = pausada;
        ultimoLavaMs = -1L;
        invalidate();
    }

    /**
     * @param guardiao      nome da carta do guardião ("minion1".."minion6"); outro valor usa o minion1.
     * @param aoFicarPronto chamado (na thread principal) quando o fade termina; pode ser null.
     */
    public FundoGuardiaoView(Context context, String guardiao, Runnable aoFicarPronto) {
        super(context);
        this.guardiao = guardiao;
        this.aoFicarPronto = aoFicarPronto;
        setAlpha(0f);
    }

    public String getGuardiao() {
        return guardiao;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        final int minhaGeracao = ++geracao;
        final Paleta pal = paleta(guardiao);
        final int resImagem = imagemDoGuardiao(guardiao);
        final android.content.res.Resources res = getResources();
        new Thread(() -> {
            Bitmap pronto = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(pronto);
            BitmapFactory.Options opcoes = new BitmapFactory.Options();
            opcoes.inScaled = false; // em drawable/ (mdpi) seria ampliada ~2,6x à toa
            Bitmap imagem = resImagem != 0 ? BitmapFactory.decodeResource(res, resImagem, opcoes) : null;
            if (imagem != null) {
                // Fundo pintado (asset): preenche a tela cortando as sobras, sem distorcer.
                c.drawBitmap(imagem, recorteCentral(imagem.getWidth(), imagem.getHeight(), w, h),
                        new Rect(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
                imagem.recycle();
                if ("minion2".equals(guardiao)) {
                    Bitmap mapa = mapaBrilhoLava(pronto);
                    post(() -> {
                        if (minhaGeracao != geracao || !isAttachedToWindow()) {
                            mapa.recycle();
                            return;
                        }
                        ligarLava(mapa);
                    });
                }
            } else {
                Bitmap textura = gerarTextura(Math.max(1, w / 3), Math.max(1, h / 3), pal);
                c.drawBitmap(textura, null, new Rect(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
                textura.recycle();
                escurecerBordas(c, w, h);
            }
            post(() -> {
                if (minhaGeracao != geracao || !isAttachedToWindow()) {
                    pronto.recycle();
                    return;
                }
                boolean primeiraVez = bitmap == null;
                if (bitmap != null) bitmap.recycle();
                bitmap = pronto;
                invalidate();
                if (primeiraVez) {
                    animate().alpha(1f).setDuration(DURACAO_FADE_MS).withEndAction(() -> {
                        if (aoFicarPronto != null) aoFicarPronto.run();
                    }).start();
                }
            });
        }, "FundoGuardiao").start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (bitmap != null) canvas.drawBitmap(bitmap, 0, 0, paintBitmap);
        // Pausada: só o asset original, sem nenhum brilho por cima.
        if (bitmap != null && shaderLava != null && !lavaPausada) {
            desenharLava(canvas);
            postInvalidateOnAnimation();
        }
    }

    /**
     * Separa a lava da imagem já recortada para a tela: pixels laranja/amarelos claros (muito
     * vermelho, pouco azul) viram um mapa de brilho com transparência proporcional a quão "lava"
     * o pixel é, puxado para um tom mais quente e claro. Roda na thread da geração.
     */
    private static Bitmap mapaBrilhoLava(Bitmap tela) {
        int w = Math.max(1, tela.getWidth() / REDUCAO_LAVA);
        int h = Math.max(1, tela.getHeight() / REDUCAO_LAVA);
        Bitmap pequeno = Bitmap.createScaledBitmap(tela, w, h, true);
        int[] px = new int[w * h];
        pequeno.getPixels(px, 0, w, 0, 0, w, h);
        pequeno.recycle();
        for (int i = 0; i < px.length; i++) {
            int cor = px[i];
            int r = (cor >> 16) & 0xff, g = (cor >> 8) & 0xff, b = cor & 0xff;
            float quente = clamp01((r - 150f) / 80f) * clamp01((r - b - 90f) / 90f)
                    * clamp01((g - 30f) / 60f);
            if (quente <= 0.02f) {
                px[i] = 0;
                continue;
            }
            int a = Math.round(255f * quente);
            int nr = 255, ng = Math.min(255, g + 100), nb = Math.min(255, b + 60);
            px[i] = (a << 24) | (nr << 16) | (ng << 8) | nb;
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private void ligarLava(Bitmap mapa) {
        if (brilhoLava != null) brilhoLava.recycle();
        brilhoLava = mapa;
        shaderLava = new BitmapShader(mapa, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix m = new Matrix();
        m.setScale(getWidth() / (float) mapa.getWidth(), getHeight() / (float) mapa.getHeight());
        shaderLava.setLocalMatrix(m);
        float dp = getResources().getDisplayMetrics().density;
        // Duas ondas de luz largas e macias, em ângulos diferentes, que se repetem (espelhadas).
        int claro = 0xFFFFFFFF, nada = 0x00FFFFFF;
        ondaA = new LinearGradient(0, 0, 220f * dp, 140f * dp,
                new int[]{nada, nada, claro, nada}, new float[]{0f, 0.35f, 0.7f, 1f}, Shader.TileMode.MIRROR);
        ondaB = new LinearGradient(0, 0, -170f * dp, 230f * dp,
                new int[]{nada, claro, nada, nada}, new float[]{0f, 0.3f, 0.65f, 1f}, Shader.TileMode.MIRROR);
        ultimoLavaMs = -1L;
        invalidate();
    }

    /**
     * Lava viva: o mapa de brilho aparece só onde passa uma das ondas de luz (DST_IN), que andam
     * devagar em direções diferentes; somado a uma respiração lenta. Bem discreto.
     */
    private void desenharLava(Canvas canvas) {
        long agora = SystemClock.uptimeMillis();
        if (!lavaPausada && ultimoLavaMs >= 0) segLava += Math.min(0.1f, (agora - ultimoLavaMs) / 1000f);
        ultimoLavaMs = agora;
        float seg = segLava;
        float dp = getResources().getDisplayMetrics().density;
        float respira = 0.75f + 0.25f * (float) Math.sin(seg * 0.9f);
        int w = getWidth(), h = getHeight();

        matrizOnda.setTranslate(seg * 26f * dp, seg * 17f * dp);
        ondaA.setLocalMatrix(matrizOnda);
        paintLava.setShader(new ComposeShader(shaderLava, ondaA, PorterDuff.Mode.DST_IN));
        paintLava.setAlpha(Math.round(255f * FORCA_LAVA * respira));
        canvas.drawRect(0, 0, w, h, paintLava);

        matrizOnda.setTranslate(-seg * 15f * dp, seg * 21f * dp);
        ondaB.setLocalMatrix(matrizOnda);
        paintLava.setShader(new ComposeShader(shaderLava, ondaB, PorterDuff.Mode.DST_IN));
        paintLava.setAlpha(Math.round(255f * FORCA_LAVA * 0.7f * (1.75f - respira)));
        canvas.drawRect(0, 0, w, h, paintLava);
        paintLava.setShader(null);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        geracao++;
        animate().cancel();
        if (bitmap != null) {
            bitmap.recycle();
            bitmap = null;
        }
        shaderLava = null;
        if (brilhoLava != null) {
            brilhoLava.recycle();
            brilhoLava = null;
        }
    }

    /** Guardiões com fundo em imagem (asset) em vez da textura gerada; 0 = usa a textura. */
    private static int imagemDoGuardiao(String guardiao) {
        if ("minion2".equals(guardiao)) return com.games.herti.R.drawable.bg_lava;
        if ("minion5".equals(guardiao)) return com.games.herti.R.drawable.bg_gelo;
        if ("minion6".equals(guardiao)) return com.games.herti.R.drawable.bg_mistico;
        return 0;
    }

    /** Parte central da imagem com a proporção da tela (como centerCrop). */
    private static Rect recorteCentral(int iw, int ih, int w, int h) {
        float escala = Math.max(w / (float) iw, h / (float) ih);
        int rw = Math.min(iw, Math.round(w / escala));
        int rh = Math.min(ih, Math.round(h / escala));
        int x = (iw - rw) / 2;
        int y = (ih - rh) / 2;
        return new Rect(x, y, x + rw, y + rh);
    }

    private static Paleta paleta(String guardiao) {
        Paleta p = new Paleta();
        String nome = guardiao == null ? "" : guardiao;
        switch (nome) {
            case "minion2": // lava: basalto com fendas em brasa
                p.terraEscura = rgb(38, 24, 22);
                p.terraClara = rgb(66, 42, 34);
                p.pedraEscura = rgb(62, 52, 50);
                p.pedraClara = rgb(110, 96, 90);
                p.fenda = rgb(14, 6, 4);
                p.musgo = rgb(96, 40, 22);
                p.tom = rgb(200, 64, 30);
                p.brilho = rgb(255, 122, 30);
                p.forcaBrilho = 1f;
                p.forcaMusgo = 0.4f;
                break;
            case "minion3": // jade
                p.terraEscura = rgb(24, 38, 34);
                p.terraClara = rgb(44, 64, 56);
                p.pedraEscura = rgb(48, 82, 70);
                p.pedraClara = rgb(96, 140, 118);
                p.fenda = rgb(6, 16, 12);
                p.musgo = rgb(62, 112, 50);
                p.tom = rgb(40, 160, 140);
                p.brilho = rgb(90, 255, 170);
                break;
            case "minion4": // sol: arenito dourado
                p.terraEscura = rgb(60, 44, 22);
                p.terraClara = rgb(100, 76, 40);
                p.pedraEscura = rgb(118, 94, 54);
                p.pedraClara = rgb(186, 152, 90);
                p.fenda = rgb(30, 18, 6);
                p.musgo = rgb(150, 118, 56);
                p.tom = rgb(230, 160, 50);
                p.brilho = rgb(255, 222, 110);
                p.forcaMusgo = 0.45f;
                break;
            case "minion5": // gelo: a escala de azul-royal da arte do guardião, saturada
                p.terraEscura = rgb(14, 40, 104);
                p.terraClara = rgb(26, 68, 152);
                p.pedraEscura = rgb(40, 96, 192);
                p.pedraClara = rgb(104, 162, 238);
                p.fenda = rgb(8, 20, 66);
                p.musgo = rgb(176, 218, 250);
                p.tom = rgb(70, 130, 235);
                p.brilho = rgb(200, 238, 255);
                p.forcaMusgo = 0.3f;
                p.forcaTom = 0.3f;
                p.forcaBrilho = 1f;
                p.luz = 0.85f;
                break;
            case "minion6": // pedra arcana
                p.terraEscura = rgb(38, 38, 46);
                p.terraClara = rgb(62, 62, 74);
                p.pedraEscura = rgb(78, 78, 90);
                p.pedraClara = rgb(132, 132, 148);
                p.fenda = rgb(10, 10, 18);
                p.musgo = rgb(64, 54, 116);
                p.tom = rgb(90, 80, 220);
                p.brilho = rgb(110, 146, 255);
                break;
            case "minion1": // madeira: terra marrom e pontas azuis como o lotr5, juntas verde-água
            default:
                p.terraEscura = rgb(56, 42, 30);
                p.terraClara = rgb(96, 74, 52);
                p.pedraEscura = rgb(80, 66, 54);
                p.pedraClara = rgb(138, 116, 94);
                p.fenda = rgb(20, 16, 14);
                p.musgo = rgb(60, 96, 44);
                p.tom = rgb(62, 128, 186);
                p.brilho = rgb(60, 240, 192);
                p.forcaTom = 0.9f;
                break;
        }
        return p;
    }

    /** Gera a textura pixel a pixel. */
    private static Bitmap gerarTextura(int w, int h, Paleta pal) {
        int[] px = new int[w * h];
        float celula = w / 12f;                  // tamanho médio de uma laje
        float celulaY = celula * pal.alongamento;
        float[] cor = new float[3];
        for (int y = 0; y < h; y++) {
            float yN = y / (float) h;
            for (int x = 0; x < w; x++) {
                float xN = x / (float) w;
                // Distorce o espaço para as lajes ficarem orgânicas, não poligonais.
                float u = x + (fbm(x * 0.018f, y * 0.018f, 1) - 0.5f) * celula * 0.9f;
                float v = y + (fbm(x * 0.018f, y * 0.018f, 2) - 0.5f) * celula * 0.9f;
                float gx = u / celula, gy = v / celulaY;
                int cx0 = (int) Math.floor(gx), cy0 = (int) Math.floor(gy);
                float f1 = 9f, f2 = 9f;
                int idX = 0, idY = 0;
                for (int j = -1; j <= 1; j++) {
                    for (int i = -1; i <= 1; i++) {
                        int ix = cx0 + i, iy = cy0 + j;
                        float sx = ix + 0.15f + 0.7f * hash(ix, iy, 3);
                        float sy = iy + 0.15f + 0.7f * hash(ix, iy, 4);
                        float dx = gx - sx, dy = gy - sy;
                        float d = (float) Math.sqrt(dx * dx + dy * dy);
                        if (d < f1) {
                            f2 = f1;
                            f1 = d;
                            idX = ix;
                            idY = iy;
                        } else if (d < f2) {
                            f2 = d;
                        }
                    }
                }
                float borda = suave(0.01f, 0.08f, f2 - f1);   // 0 na junta, 1 no meio da laje
                float grao = fbm(x * 0.11f, y * 0.11f, 6);
                float manchas = fbm(x * 0.03f, y * 0.03f, 7);

                // Mais lajes nas pontas de cima e de baixo, mais terra no meio (como o padrão).
                float densidade = pal.densidade + 0.35f * Math.abs(yN - 0.5f) * 2f - 0.15f;
                boolean pedra = hash(idX, idY, 5) < densidade;

                // Terra.
                mistura(pal.terraEscura, pal.terraClara, 0.25f + 0.6f * manchas + 0.15f * grao, cor);
                if (pedra) {
                    float[] corPedra = new float[3];
                    float claro = 0.2f + 0.35f * hash(idX, idY, 9) + 0.2f * (1f - Math.min(1f, f1));
                    mistura(pal.pedraEscura, pal.pedraClara, claro * (0.85f + 0.3f * grao), corPedra);
                    // A laje assenta sobre a terra: junta escura em volta.
                    float[] junta = new float[3];
                    mistura(pal.fenda, cor, 0.55f, junta);
                    mistura(junta, corPedra, borda, cor);
                } else {
                    // Terra com rachaduras leves.
                    float[] rachada = new float[3];
                    mistura(pal.fenda, cor, 0.55f, rachada);
                    mistura(rachada, cor, 0.7f + 0.3f * borda, cor);
                }

                // Musgo: manchas, mais fortes nas laterais.
                float lateral = Math.abs(xN - 0.5f) * 2f;
                float m = fbm(x * 0.035f, y * 0.035f, 11) + lateral * lateral * 0.45f - 0.12f;
                float musgo = suave(0.56f, 0.8f, m) * pal.forcaMusgo;
                if (musgo > 0f) {
                    float[] corMusgo = new float[3];
                    mistura(new float[]{pal.musgo[0] * 0.55f, pal.musgo[1] * 0.55f, pal.musgo[2] * 0.55f},
                            pal.musgo, grao, corMusgo);
                    mistura(cor, corMusgo, musgo, cor);
                }

                // Brilho nas fendas (só na textura com fendas acesas), em trechos.
                if (pal.forcaBrilho > 0f && pedra) {
                    float aceso = (1f - borda) * (1f - borda) * suave(0.45f, 0.7f, fbm(x * 0.02f, y * 0.02f, 13)) * pal.forcaBrilho;
                    if (aceso > 0f) mistura(cor, pal.brilho, aceso, cor);
                }

                // Luz colorida do guardião nas pontas de cima e de baixo (o azul do padrão vira roxo).
                float dist = Math.abs(yN - 0.45f);
                float tom = suave(0.12f, 0.45f, dist) * (0.55f + 0.6f * manchas) * pal.forcaTom;
                if (tom > 0f) {
                    float lum = (cor[0] * 0.3f + cor[1] * 0.59f + cor[2] * 0.11f) / 255f;
                    float k = 0.35f + lum * 1.1f;
                    float[] tingido = {pal.tom[0] * k, pal.tom[1] * k, pal.tom[2] * k};
                    mistura(cor, tingido, Math.min(1f, tom), cor);
                }

                // Tudo mais escuro e apagado, como o fundo padrão.
                float escuro = pal.luz;
                px[y * w + x] = 0xFF000000 | (lim(cor[0] * escuro) << 16) | (lim(cor[1] * escuro) << 8) | lim(cor[2] * escuro);
            }
        }
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        b.setPixels(px, 0, w, 0, 0, w, h);
        return b;
    }

    /** Vinheta leve e a parte de baixo um pouco mais escura (HUD e mão). */
    private static void escurecerBordas(Canvas c, int w, int h) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(w * CENTRO_X, h * CENTRO_Y, Math.max(w, h) * 0.75f,
                new int[]{0x00000000, 0x00000000, 0x99000000}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(new LinearGradient(0, h * 0.65f, 0, h, 0x00000000, 0x77000000, Shader.TileMode.CLAMP));
        c.drawRect(0, h * 0.65f, w, h, p);
    }

    // ------------------------------------------------------------------ ruído

    private static float hash(int x, int y, int s) {
        int h = x * 374761393 + y * 668265263 + s * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0x7fffffff) / (float) 0x7fffffff;
    }

    private static float ruido(float x, float y, int s) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        float fx = x - x0, fy = y - y0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        float a = hash(x0, y0, s), b = hash(x0 + 1, y0, s);
        float c = hash(x0, y0 + 1, s), d = hash(x0 + 1, y0 + 1, s);
        return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
    }

    private static float fbm(float x, float y, int s) {
        return ruido(x, y, s) * 0.55f + ruido(x * 2.1f, y * 2.1f, s + 31) * 0.3f
                + ruido(x * 4.3f, y * 4.3f, s + 57) * 0.15f;
    }

    private static float suave(float a, float b, float x) {
        float t = Math.max(0f, Math.min(1f, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    private static void mistura(float[] a, float[] b, float t, float[] saida) {
        t = Math.max(0f, Math.min(1f, t));
        for (int i = 0; i < 3; i++) saida[i] = a[i] + (b[i] - a[i]) * t;
    }

    private static float[] rgb(int r, int g, int b) {
        return new float[]{r, g, b};
    }

    private static int lim(float v) {
        return Math.max(0, Math.min(255, (int) v));
    }
}
