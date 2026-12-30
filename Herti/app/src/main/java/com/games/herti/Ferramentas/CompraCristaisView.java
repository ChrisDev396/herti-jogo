package com.games.herti.Ferramentas;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.games.herti.R;

import java.util.Random;

/**
 * Compra de cristais: o pacote sai da loja até o centro, junta luz e estoura em cristais, aparece o
 * "+N" e os cristais voam em fila até o saldo. Tudo é função do tempo; um toque adianta para o voo.
 */
@SuppressLint("ViewConstructor")
public class CompraCristaisView extends View {
    public interface Ouvinte {
        /** Um cristal chegou ao saldo: total já somado até aqui. */
        void aoChegar(int somados);

        void aoTerminar();
    }

    // Tempos em ms.
    private static final int ESTOURO = 1000;
    private static final int VOO = 1950;
    private static final int DURACAO_VOO = 520;
    private static final int FILA = 620;
    private static final int FIM = VOO + FILA + DURACAO_VOO + 120;
    /** Quantos cristais aparecem em cada tamanho de pacote. */
    private static final int[] CRISTAIS = {10, 16, 24};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path raio = new Path();
    private final RectF r = new RectF();
    private final RectF origem;
    private final Bitmap imgArte;
    private final int[] janela = new int[2];
    private final View alvo;
    private final Ouvinte ouvinte;
    private final int quantidade;
    private final int n;
    // Por cristal: ângulo e distância do estouro, giro e tamanho.
    private final float[] angulo;
    private final float[] distancia;
    private final float[] giro;
    private final float[] tamanho;
    private Bitmap imgCristal;
    /** Bolinha de luz pronta, para não criar degradês a cada quadro. */
    private Bitmap imgLuz;
    private ValueAnimator relogio;
    private float t;
    private int chegaram;
    private boolean estourou;
    private boolean acabou;

    public CompraCristaisView(Context context, Bitmap arte, RectF origem, View alvo, int quantidade, int indice,
                              Ouvinte ouvinte) {
        super(context);
        imgArte = arte;
        this.origem = origem;
        this.alvo = alvo;
        this.quantidade = quantidade;
        this.ouvinte = ouvinte;
        n = CRISTAIS[Math.max(0, Math.min(CRISTAIS.length - 1, indice))];
        angulo = new float[n];
        distancia = new float[n];
        giro = new float[n];
        tamanho = new float[n];
        Random sorte = new Random();
        for (int i = 0; i < n; i++) {
            // Espalha em volta por igual, com um pouco de sorte, em dois anéis para não cobrir o "+N".
            angulo[i] = (float) (Math.PI * 2 * (i + sorte.nextFloat() * 0.5f) / n);
            distancia[i] = (i % 2 == 0 ? 0.3f : 0.4f) + sorte.nextFloat() * 0.05f;
            giro[i] = sorte.nextFloat() * 70 - 35;
            tamanho[i] = 0.085f + sorte.nextFloat() * 0.035f;
        }
        tinta.setTypeface(ResourcesCompat.getFont(context, R.font.lugate_regular));
        tinta.setTextAlign(Paint.Align.CENTER);
        setClickable(true);
        setOnClickListener(v -> adiantar());
    }

    /** Retângulo de uma view nas coordenadas da janela. */
    public static RectF lugar(View view) {
        int[] a = new int[2];
        view.getLocationInWindow(a);
        return new RectF(a[0], a[1], a[0] + view.getWidth(), a[1] + view.getHeight());
    }

    /** Da janela para as coordenadas desta view (a raiz tem recuo da barra de status). */
    private RectF aqui(RectF naJanela) {
        RectF q = new RectF(naJanela);
        q.offset(-janela[0], -janela[1]);
        return q;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w == 0 || h == 0 || imgCristal != null) return;
        int c = Math.round(ladoCena() * 0.12f);
        imgCristal = imagem(ContextCompat.getDrawable(getContext(), EstiloUI.iconeCristal()), c, c);
        imgLuz = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888);
        p.setShader(new RadialGradient(64, 64, 64, new int[]{0xFFFFFFFF, 0x99C9DCFF, 0x008FB4FF},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        new Canvas(imgLuz).drawCircle(64, 64, 64, p);
        p.setShader(null);
        relogio = ValueAnimator.ofFloat(0, FIM);
        relogio.setDuration(FIM);
        relogio.setInterpolator(new LinearInterpolator());
        relogio.addUpdateListener(a -> avancar((float) a.getAnimatedValue()));
        relogio.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                terminar();
            }
        });
        relogio.start();
    }

    private static Bitmap imagem(Drawable d, int w, int h) {
        Bitmap b = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, b.getWidth(), b.getHeight());
        d.draw(new Canvas(b));
        return b;
    }

    /** Em telas largas (tablet) a cena não cresce sem limite. */
    private float ladoCena() {
        return ladoCena(this);
    }

    private static float ladoCena(View tela) {
        return Math.min(Math.min(tela.getWidth(), tela.getHeight() * 0.6f), 520 * tela.getResources().getDisplayMetrics().density);
    }

    /** Largura do pacote no centro da tela. */
    public static int ladoPacote(View tela) {
        return Math.max(1, Math.round(ladoCena(tela) * 0.5f));
    }

    private void adiantar() {
        if (relogio != null && t < VOO) relogio.setCurrentPlayTime(VOO);
    }

    private void avancar(float agora) {
        t = agora;
        if (!estourou && t >= ESTOURO) {
            estourou = true;
            Sons.tocar(Sons.CURA);
        }
        int novos = 0;
        for (int i = 0; i < n; i++) if (t >= saida(i) + DURACAO_VOO) novos++;
        if (novos > chegaram) {
            chegaram = novos;
            if (novos % 3 == 1) Sons.tocar(Sons.CLIQUE);
            ouvinte.aoChegar(Math.round(quantidade * novos / (float) n));
        }
        invalidate();
    }

    private void terminar() {
        if (acabou) return;
        acabou = true;
        if (chegaram < n) ouvinte.aoChegar(quantidade);
        // Fora do quadro atual: quem ouve tira esta view da tela.
        post(ouvinte::aoTerminar);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        acabou = true;
        if (relogio != null) relogio.cancel();
    }

    private float saida(int i) {
        return VOO + FILA * i / (float) Math.max(1, n - 1);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (imgCristal == null) return;
        getLocationInWindow(janela);
        float cena = ladoCena(), cx = getWidth() / 2f, cy = getHeight() * 0.46f;
        // O fundo escurece na cena e clareia no voo, para o saldo aparecer.
        c.drawColor(Color.argb(Math.round(205 * faixa(t, 0, 250) * (1 - faixa(t, VOO - 150, VOO + 250))), 3, 6, 20));

        float luz = faixa(t, 250, 900) * (1 - faixa(t, VOO - 250, VOO + 150));
        if (luz > 0) raios(c, cx, cy, cena * 0.5f, luz);
        if (t < ESTOURO + 160) pacote(c, cx, cy, cena);
        if (t >= ESTOURO) {
            float onda = faixa(t, ESTOURO, ESTOURO + 450);
            if (onda < 1) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(cena * 0.03f * (1 - onda));
                p.setColor(cor(0xE8F4FF, 0.9f * (1 - onda)));
                c.drawCircle(cx, cy, cena * (0.12f + 0.4f * suave(onda)), p);
                p.setStyle(Paint.Style.FILL);
                brilho(c, cx, cy, cena * 0.34f, 0.9f * (1 - onda));
            }
            for (int i = 0; i < n; i++) cristal(c, i, cx, cy, cena);
            numero(c, cx, cy, cena);
        }
    }

    /** O pacote vai do lugar dele na loja ao centro, treme cada vez mais e estoura. */
    private void pacote(Canvas c, float cx, float cy, float cena) {
        float ida = faixa(t, 0, 380);
        float k = suave(ida);
        float carga = faixa(t, 420, ESTOURO);
        float some = faixa(t, ESTOURO, ESTOURO + 160);
        // Faíscas de luz sugadas para dentro do pacote.
        if (carga > 0 && carga < 1) {
            for (int i = 0; i < 18; i++) {
                float vez = carga * 2.4f - (i % 6) * 0.22f;
                if (vez <= 0 || vez >= 1) continue;
                double a = i * 2.4;
                float d = cena * 0.46f * (1 - vez * vez);
                brilho(c, cx + (float) Math.cos(a) * d, cy + (float) Math.sin(a) * d, cena * 0.022f, vez);
            }
            brilho(c, cx, cy, cena * (0.2f + 0.16f * carga), 0.75f * carga);
        }
        RectF saiu = aqui(origem);
        float escalaInicial = Math.min(origem.width() / imgArte.getWidth(), origem.height() / imgArte.getHeight());
        float escala = (escalaInicial + (1 - escalaInicial) * k) * (1 + 0.1f * (float) Math.sin(Math.PI * ida))
                * (1 - 0.1f * carga) * (1 + 0.55f * some);
        float treme = (float) Math.sin(t * 0.075f) * 7f * carga * carga * (1 - some);
        c.save();
        c.translate(saiu.centerX() + (cx - saiu.centerX()) * k, saiu.centerY() + (cy - saiu.centerY()) * k);
        c.rotate(treme);
        c.scale(escala, escala);
        p.setColor(Color.argb(Math.round(255 * (1 - some)), 0, 0, 0));
        c.drawBitmap(imgArte, -imgArte.getWidth() / 2f, -imgArte.getHeight() / 2f, p);
        c.restore();
    }

    private void cristal(Canvas c, int i, float cx, float cy, float cena) {
        float voo = faixa(t, saida(i), saida(i) + DURACAO_VOO);
        if (voo >= 1) return;
        // Estouro: sai rápido do centro, freia e flutua no lugar.
        float abre = suave(faixa(t, ESTOURO, ESTOURO + 520));
        float flutua = (float) Math.sin(t * 0.005f + i * 1.7f) * cena * 0.008f * abre;
        float x = cx + (float) Math.cos(angulo[i]) * cena * distancia[i] * abre;
        float y = cy + (float) Math.sin(angulo[i]) * cena * distancia[i] * abre + flutua;
        float lado = cena * tamanho[i] * Math.min(1f, 0.3f + abre);
        float rot = giro[i] + (1 - abre) * 260;
        if (voo > 0) {
            // Voo em curva até o ícone do saldo, acelerando, com um rastro de luz.
            RectF fim = aqui(lugar(alvo));
            float dx = x + (x - cx) * 0.4f, dy = (y + fim.centerY()) / 2f;
            for (int k = 4; k >= 1; k--) {
                float v = voo - k * 0.035f;
                if (v <= 0) continue;
                v *= v;
                brilho(c, curva(x, dx, fim.centerX(), v), curva(y, dy, fim.centerY(), v), lado * (0.42f - k * 0.05f), 0.5f - k * 0.09f);
            }
            float v = voo * voo;
            lado += (fim.width() - lado) * v;
            rot *= 1 - v;
            x = curva(x, dx, fim.centerX(), v);
            y = curva(y, dy, fim.centerY(), v);
        } else {
            brilho(c, x, y, lado * 0.8f, 0.3f * abre);
        }
        c.save();
        c.translate(x, y);
        c.rotate(rot);
        r.set(-lado / 2, -lado / 2, lado / 2, lado / 2);
        p.setColor(0xFF000000);
        c.drawBitmap(imgCristal, null, r, p);
        c.restore();
    }

    /** "+N" no centro: salta depois do estouro e some subindo quando os cristais partem. */
    private void numero(Canvas c, float cx, float cy, float cena) {
        float entra = faixa(t, ESTOURO + 120, ESTOURO + 420);
        float sai = faixa(t, VOO - 50, VOO + 250);
        if (entra <= 0 || sai >= 1) return;
        float salto = 1 + 0.25f * (float) Math.sin(Math.PI * entra);
        String texto = "+" + quantidade;
        tinta.setTextSize(cena * 0.19f * entra * salto);
        float y = cy + tinta.getTextSize() * 0.35f - cena * 0.12f * sai;
        int alfa = Math.round(255 * Math.min(1f, entra * 2) * (1 - sai));
        tinta.setStyle(Paint.Style.STROKE);
        tinta.setStrokeJoin(Paint.Join.ROUND);
        tinta.setStrokeWidth(tinta.getTextSize() * 0.13f);
        tinta.setColor(0xFF0B1236);
        tinta.setAlpha(alfa);
        c.drawText(texto, cx, y, tinta);
        tinta.setStyle(Paint.Style.FILL);
        tinta.setColor(0xFFFFFFFF);
        tinta.setShader(new LinearGradient(0, y - tinta.getTextSize() * 0.75f, 0, y, 0xFFFFFFFF, 0xFFFFD35A, Shader.TileMode.CLAMP));
        tinta.setAlpha(alfa);
        c.drawText(texto, cx, y, tinta);
        tinta.setShader(null);
    }

    /** Raios girando devagar atrás do pacote, só em volta dele. */
    private void raios(Canvas c, float x, float y, float alcance, float forca) {
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(x, y, alcance, cor(0x8FBCFF, 0.5f * forca), 0x008FBCFF, Shader.TileMode.CLAMP));
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12 + t * 0.0005, meio = i % 2 == 0 ? 0.13 : 0.07;
            raio.reset();
            raio.moveTo(x, y);
            raio.lineTo(x + (float) Math.cos(a - meio) * alcance, y + (float) Math.sin(a - meio) * alcance);
            raio.lineTo(x + (float) Math.cos(a + meio) * alcance, y + (float) Math.sin(a + meio) * alcance);
            raio.close();
            c.drawPath(raio, p);
        }
        p.setShader(null);
    }

    private void brilho(Canvas c, float x, float y, float tam, float forca) {
        if (forca <= 0 || tam <= 0) return;
        p.setColor(cor(0, forca));
        r.set(x - tam, y - tam, x + tam, y + tam);
        c.drawBitmap(imgLuz, null, r, p);
    }

    private static int cor(int rgb, float forca) {
        return (Math.round(255 * Math.max(0f, Math.min(1f, forca))) << 24) | (rgb & 0x00FFFFFF);
    }

    /** 0 antes de {@code de}, 1 depois de {@code ate}. */
    private static float faixa(float v, float de, float ate) {
        return Math.max(0f, Math.min(1f, (v - de) / (ate - de)));
    }

    private static float suave(float v) {
        float q = 1 - v;
        return 1 - q * q * q;
    }

    private static float curva(float a, float meio, float b, float v) {
        float q = 1 - v;
        return q * q * a + 2 * q * v * meio + v * v * b;
    }
}
