package com.games.herti.Ferramentas;

import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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

import com.games.herti.R;

import org.xmlpull.v1.XmlPullParser;

import java.util.Random;

/**
 * Peças da interface (painéis, botões, abas, barras e fundos), todas desenhadas em código: painéis
 * azuis de cantos côncavos com fio amarelo por dentro, e botões laranja lisos. A peça vem do XML
 * ({@code <drawable class="...EstiloDrawable" peca="..." />}).
 */
public class EstiloDrawable extends Drawable {
    private static final int NORMAL = 0;
    private static final int OURO = 1;
    private static final int CINZA = 2;
    private static final int AZUL = 3;
    /** Laranja com a textura da barra do topo: só o botão Jogar do menu. */
    private static final int TEXTURA = 4;
    /** Intervalo entre os quadros dos pontinhos (cerca de 30 por segundo, para poupar bateria). */
    private static final long QUADRO_MS = 33;
    /** Reflexo do botão Jogar: tempo sem ele e tempo da passada. */
    private static final long REFLEXO_PAUSA_MS = 7500;
    private static final long REFLEXO_MS = 1800;

    // Opções em avaliação para o menu (0 = visual atual, 1 a 3 = novas).
    public static int fundoMenu = 0;
    public static int jogarMenu = 0;
    public static int navMenu = 0;

    private static Bitmap textura;
    private static Bitmap nevoa;

    private String peca = "painel";
    private float d = 1f;
    private Resources res;
    /** Parte parada do fundo do menu, desenhada uma vez só por tamanho de tela. */
    private Bitmap cena;
    private float abaAtivaX = -1;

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
        this.res = res;
        this.d = res.getDisplayMetrics().density;
    }

    @Override
    public void inflate(@NonNull Resources res, @NonNull XmlPullParser parser, @NonNull AttributeSet attrs,
                        @Nullable Resources.Theme theme) {
        String valor = attrs.getAttributeValue(null, "peca");
        if (valor != null) peca = valor;
        d = res.getDisplayMetrics().density;
        this.res = res;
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

    /** Posição da aba escolhida na barra de baixo, para o destaque ficar centrado nela. */
    public void setAbaAtiva(float centroX) {
        if (abaAtivaX == centroX) return;
        abaAtivaX = centroX;
        invalidateSelf();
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
                if (navMenu == 3) return; // borda curva: a sombra é desenhada
                outline.setRect(b);
                break;
            case "botao":
            case "botao_ouro":
            case "botao_cinza":
            case "botao_azul":
                outline.setRoundRect(b, b.height() / 2f);
                break;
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
            case "botao_azul": botao(c, AZUL); break;
            case "cabecalho": cabecalho(c); break;
            case "filete": filete(c); break;
            case "opcao": opcao(c); break;
            case "abas": abas(c); break;
            case "aba_ativa": abaAtiva(c); break;
            case "circulo": medalha(c, false, false); break;
            case "medalha": medalha(c, true, false); break;
            case "medalha_ativa": medalha(c, true, true); break;
            case "moedas": moedas(c); break;
            case "nav_topo": navTopo(c); break;
            case "nav_base": navBase(c); break;
            case "fundo": fundo(c); break;
            case "jogar": jogar(c); break;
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
        if (desativado && (variante == NORMAL || variante == TEXTURA)) variante = CINZA;
        desenharBotao(c, variante);
        if (pressionado) escurecer(c, 0x33000000);
    }

    /** Botão em pílula (pontas em semicírculo), sem moldura e sem base escura, com brilho em cima e faixas na diagonal. */
    private void desenharBotao(Canvas c, int variante) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, h = altura();
        int[] corpo = variante == CINZA ? new int[]{0xFF97A0AD, 0xFF6B7482}
                : variante == OURO ? new int[]{0xFFF0C95C, 0xFFC48A26}
                : variante == AZUL ? new int[]{0xFF5B8ABB, 0xFF33587F} : new int[]{0xFFF9A655, 0xFFDD6A25};
        int luz = variante == CINZA ? 0x33C9D3E0 : variante == OURO ? 0x40FFE08A
                : variante == AZUL ? 0x4D8CC4F5 : 0x59FFC586;
        redondo(forma, l, t, rr, b, h / 2);
        cheio(c, forma, corpo[0], corpo[1], t, b);
        int s = c.save();
        c.clipPath(forma);
        if (variante == TEXTURA) texturaBotao(c, l, t, rr, b);
        // Luz que vem de baixo, no meio: dá volume sem escurecer a borda.
        c.scale(1, Math.min(1, h * 1.5f / largura()), r.centerX(), b);
        radial(c, r.centerX(), b, largura() * 0.45f, luz, 0);
        c.restoreToCount(s);
        // Brilho: uma pílula menor na metade de cima, sumindo para baixo.
        float m = Math.max(1.5f * d, h * 0.07f), fim = t + h * 0.52f;
        redondo(aux, l + m * 2, t + m, rr - m * 2, fim, (fim - t - m) / 2);
        cheio(c, aux, 0x4DFFFFFF, 0x05FFFFFF, t + m, fim);
        s = c.save();
        c.clipPath(forma);
        if (variante == TEXTURA) reflexoPassando(c, l, t, rr, b);
        else reflexos(c, l + (rr - l) * 0.2f, t, b, h);
        c.restoreToCount(s);
    }

    /** Uma faixa de luz inclinada, de bordas suaves, atravessa o botão de tempos em tempos e some. */
    private void reflexoPassando(Canvas c, float l, float t, float rr, float b) {
        if (!animacoesLigadas()) return;
        long agora = SystemClock.uptimeMillis();
        long noCiclo = agora % (REFLEXO_PAUSA_MS + REFLEXO_MS);
        unscheduleSelf(proximoQuadro);
        boolean passando = noCiclo >= REFLEXO_PAUSA_MS;
        if (isVisible()) scheduleSelf(proximoQuadro, agora + (passando ? 16 : REFLEXO_PAUSA_MS - noCiclo));
        if (!passando) return;
        float k = (noCiclo - REFLEXO_PAUSA_MS) / (float) REFLEXO_MS;
        float h = b - t, meia = h * 0.85f, sobra = meia + h * 0.4f;
        float x = l - sobra + (rr - l + 2 * sobra) * k;
        int s = c.save();
        c.skew(-0.35f, 0);
        x += 0.35f * (t + b) / 2; // compensa a inclinação no meio do botão
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(x - meia, 0, x + meia, 0,
                new int[]{0x00FFF0DC, 0x12FFF0DC, 0x40FFF0DC, 0x12FFF0DC, 0x00FFF0DC},
                new float[]{0, 0.25f, 0.5f, 0.75f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(x - meia, t, x + meia, b, p);
        p.setShader(null);
        c.restoreToCount(s);
    }

    /** Nuvens laranja da textura, acesas embaixo. */
    private void texturaBotao(Canvas c, float l, float t, float rr, float b) {
        Bitmap tx = textura();
        if (tx == null) return;
        p.setColor(0xFF000000);
        c.drawBitmap(tx, new Rect(0, 60, 1500, tx.getHeight() - 2), new RectF(l, t, rr, b), p);
        linhaFade(c, l, t, rr, b, 0x59FF9A45, 0x33FFB066);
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

    /** Saldo na barra do topo: encaixe escuro que termina atrás da moeda, que é maior que ele. */
    private void moedas(Canvas c) {
        float h = altura();
        float l = r.left, t = r.top + h * 0.16f, rr = r.right - h * 0.4f, b = r.bottom - h * 0.16f;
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

    /**
     * Fundo das telas do menu: a névoa azul original, um brilho desfocado e os pontinhos levitando. O layout gira
     * a imagem 180 graus: a névoa segue o giro, como sempre foi, e o resto é desenhado invertido.
     */
    private void fundo(Canvas c) {
        if (fundoMenu == 0) nevoaAzul(c);
        c.rotate(180, r.centerX(), r.centerY());
        if (fundoMenu > 0) {
            fundoCena(c);
            return;
        }
        brilhoDesfocado(c);
        estrelas(c, 110, 9);
    }

    /** Véu azul translúcido com dois brilhos desfocados: suaviza a névoa sem escondê-la. */
    private void brilhoDesfocado(Canvas c) {
        float l = r.left, t = r.top, w = largura(), h = altura();
        linhaFade(c, l, t, r.right, r.bottom, 0x1F06223C, 0x1F020A14);
        radial(c, l + w * 0.15f, t + h * 0.25f, w * 0.85f, 0x2E0F5C9C, 0);
        radial(c, l + w * 0.95f, t + h * 0.7f, w * 0.8f, 0x261B4F86, 0);
    }

    /** Imagem original do fundo, preenchendo a tela sem esticar (como o centerCrop). */
    private void nevoaAzul(Canvas c) {
        if (nevoa == null && res != null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            nevoa = BitmapFactory.decodeResource(res, R.drawable.bg_icone4, o);
        }
        if (nevoa == null) return;
        float escala = Math.max(largura() / nevoa.getWidth(), altura() / nevoa.getHeight());
        int w = Math.round(largura() / escala), h = Math.round(altura() / escala);
        int x = (nevoa.getWidth() - w) / 2, y = (nevoa.getHeight() - h) / 2;
        p.setColor(0xFF000000); // a transparência da tinta vale para a imagem
        c.drawBitmap(nevoa, new Rect(x, y, x + w, y + h), r, p);
    }

    private void fundoCena(Canvas c) {
        int w = Math.round(largura()), h = Math.round(altura());
        if (cena == null || cena.getWidth() != w || cena.getHeight() != h) {
            cena = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            CenaMenu.desenhar(new Canvas(cena), w, h, d, fundoMenu, fundoMenu == CenaMenu.BRASA ? textura() : null);
        }
        p.setColor(0xFF000000); // a transparência da tinta vale para a imagem
        c.drawBitmap(cena, r.left, r.top, p);
        if (fundoMenu == CenaMenu.BRASA) pontinhos(c, 90, 9, 0xFFB066, 1.5f);
        else estrelas(c, fundoMenu == CenaMenu.CASTELO ? 80 : 60, 9);
    }

    /** Textura laranja do projeto, sem ampliar pela densidade (ficaria enorme na memória). */
    private Bitmap textura() {
        if (textura == null && res != null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            textura = BitmapFactory.decodeResource(res, R.drawable.textura5, o);
        }
        return textura;
    }

    // ---------- Botão Jogar do menu ----------

    private void jogar(Canvas c) {
        if (jogarMenu == 0 || desativado) {
            botao(c, TEXTURA);
            return;
        }
        float afunda = pressionado ? 2 * d : 0;
        r.top += afunda;
        float base = 5 * d;
        if (jogarMenu == 1) jogarConcavo(c, base);
        else if (jogarMenu == 2) jogarLapidado(c, base);
        else jogarBrasa(c, base);
        if (pressionado) escurecer(c, 0x40000000);
        r.top -= afunda;
    }

    /** Mesmo recorte de canto dos painéis azuis, em laranja, com um vinco fino por dentro. */
    private void jogarConcavo(Canvas c, float base) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, canto = 15 * d;
        concavo(forma, l, t + base, rr, b, canto);
        cor(c, forma, 0xFF75300D);
        b -= base;
        concavo(forma, l, t, rr, b, canto);
        cheio(c, forma, 0xFFF8A456, 0xFFBC561D, t, b);
        int s = c.save();
        c.clipPath(forma);
        linhaFade(c, l, t, rr, t + (b - t) * 0.5f, 0x40FFFFFF, 0x0AFFFFFF);
        radial(c, r.centerX(), b, largura() * 0.4f, 0x59FFC078, 0);
        c.restoreToCount(s);
        concavo(aux, l + 5 * d, t + 5 * d, rr - 5 * d, b - 5 * d, canto);
        traco(c, aux, 1.2f * d, 0x80FFE3C2, 0x4D7A3210, t, b);
        concavo(aux, l + 6.2f * d, t + 6.2f * d, rr - 6.2f * d, b - 3.8f * d, canto);
        traco(c, aux, 0.8f * d, 0x337A3210, 0x1AFFE3C2, t, b);
    }

    /** Pedra lapidada: pontas dos lados e facetas claras em cima e escuras embaixo. */
    private void jogarLapidado(Canvas c, float base) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, h = b - base - t;
        float ponta = h * 0.42f, m = h * 0.2f;
        bico(forma, l, t + base, rr, b, ponta);
        cor(c, forma, 0xFF6B2A0A);
        b -= base;
        float cy = (t + b) / 2;
        bico(forma, l, t, rr, b, ponta);
        cheio(c, forma, 0xFFF08C3E, 0xFFC25C20, t, b);
        float il = l + m * 1.25f, ir = rr - m * 1.25f, pi = ponta + m * 0.55f;
        poligono(c, 0xFFFFC07E, l + ponta, t, rr - ponta, t, rr - pi, t + m, l + pi, t + m);
        poligono(c, 0xFF93400F, l + ponta, b, rr - ponta, b, rr - pi, b - m, l + pi, b - m);
        poligono(c, 0xFFFFAF63, l + ponta, t, l + pi, t + m, il, cy, l, cy);
        poligono(c, 0xFFB25318, l + ponta, b, l + pi, b - m, il, cy, l, cy);
        poligono(c, 0xFFE07A30, rr - ponta, t, rr - pi, t + m, ir, cy, rr, cy);
        poligono(c, 0xFF7F350B, rr - ponta, b, rr - pi, b - m, ir, cy, rr, cy);
        // Mesa da pedra: metade de cima um pouco mais clara.
        poligono(c, 0x24FFFFFF, l + pi, t + m, rr - pi, t + m, ir, cy, il, cy);
        reflexos(c, l + largura() * 0.24f, t + m, b - m, h - 2 * m);
        bico(aux, l, t, rr, r.bottom, ponta);
        forma.op(aux, Path.Op.UNION);
    }

    /** O botão arredondado preenchido com a textura laranja, aceso embaixo e com um triângulo de cada lado. */
    private void jogarBrasa(Canvas c, float base) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, raio = 20 * d;
        redondo(forma, l, t + base, rr, b, raio);
        cor(c, forma, 0xFF5E2407);
        b -= base;
        redondo(forma, l, t, rr, b, raio);
        cheio(c, forma, 0xFFD9671F, 0xFFF29A4A, t, b);
        int s = c.save();
        c.clipPath(forma);
        Bitmap tx = textura();
        p.setColor(0xFF000000);
        if (tx != null) c.drawBitmap(tx, new Rect(0, 60, 1500, tx.getHeight() - 2), new RectF(l, t, rr, b), p);
        linhaFade(c, l, t, rr, b, 0x59FF9A45, 0x33FFB066);
        radial(c, r.centerX(), b + 10 * d, largura() * 0.42f, 0x80FFC476, 0);
        linhaFade(c, l, t, rr, t + 16 * d, 0x4DFFFFFF, 0);
        c.restoreToCount(s);
        redondo(aux, l + 0.8f * d, t + 0.8f * d, rr - 0.8f * d, b - 0.8f * d, raio - 0.8f * d);
        traco(c, aux, 1.6f * d, 0xB3FFD2A0, 0x33FFB066, t, b);
        float cy = (t + b) / 2;
        for (int lado = -1; lado <= 1; lado += 2) {
            for (int i = 0; i < 3; i++) {
                float x = r.centerX() + lado * (72 + i * 13) * d, k = (6 - i) * d;
                poligono(c, 0xCCFFF1DC - (i * 0x33 << 24), x - lado * k * 0.6f, cy - k, x + lado * k * 0.8f, cy, x - lado * k * 0.6f, cy + k, x, cy);
            }
        }
        redondo(aux, l, t, rr, r.bottom, raio);
        forma.op(aux, Path.Op.UNION);
    }

    // ---------- Barras do menu ----------

    private void navTopo(Canvas c) {
        if (navMenu == 1) faixaLaranja(c);
        else if (navMenu == 3) navCurva(c);
        else faixaTextura(c, false);
    }

    private void navBase(Canvas c) {
        if (navMenu == 0) {
            abasCinza(c);
            return;
        }
        if (abaAtivaX < 0) return; // o layout ainda não foi medido
        float cx = r.left + abaAtivaX;
        if (navMenu == 1) {
            // Textura com a aba ativa numa placa azul, igual às dos painéis.
            faixaTextura(c, true);
            float t = r.top + 7 * d, b = r.bottom - 4 * d;
            concavo(forma, cx - 54 * d, t, cx + 54 * d, b, 9 * d);
            cheio(c, forma, 0xFF3F6890, 0xFF172C43, t, b);
            traco(c, forma, 1.5f * d, 0xFFFFE08A, 0xFFB98B2C, t, b);
        } else if (navMenu == 2) {
            // Textura com um facho de luz e uma gema em cima da aba ativa.
            faixaTextura(c, true);
            float t = r.top + 3 * d, b = r.bottom;
            aux.reset();
            aux.moveTo(cx - 26 * d, t);
            aux.lineTo(cx + 26 * d, t);
            aux.lineTo(cx + 56 * d, b);
            aux.lineTo(cx - 56 * d, b);
            aux.close();
            cheio(c, aux, 0x8CFFE2A8, 0x00FFE2A8, t, b);
            p.setColor(0xFFFFF0C0);
            c.drawRect(cx - 40 * d, r.top, cx + 40 * d, r.top + 3 * d, p);
            gema(c, cx, r.top + 6 * d, 5 * d);
        } else {
            abasFlutuantes(c, cx);
        }
    }

    /** Barra de abas original: degradê cinza-escuro, um pouco transparente e sem filete. */
    private void abasCinza(Canvas c) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, new int[]{0xEE646464, 0xEE232222, 0xEE232222}, null,
                Shader.TileMode.CLAMP));
        c.drawRect(r, p);
        p.setShader(null);
    }

    /** Barra laranja lisa, com brilho no centro e o filete dourado embaixo. */
    private void faixaLaranja(Canvas c) {
        c.clipRect(r);
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        cheio(c, forma, 0xFFE27A30, 0xFF94400F, r.top, r.bottom);
        radial(c, r.centerX(), r.top, largura() * 0.55f, 0x73FFC27C, 0);
        pontinhos(c, 26, 3, 0xFFE6C0, 1f);
        fileteBarra(c, r.bottom - 3 * d, false);
    }

    private void faixaTextura(Canvas c, boolean linhaEmCima) {
        c.clipRect(r);
        Bitmap tx = textura();
        p.setColor(0xFF000000);
        if (tx != null) {
            // Recorte na proporção da barra, para as nuvens não ficarem esticadas.
            int alto = tx.getHeight() - 8;
            int largo = Math.min(tx.getWidth(), Math.round(alto * largura() / altura()));
            int x = linhaEmCima ? 0 : tx.getWidth() - largo;
            c.drawBitmap(tx, new Rect(x, 6, x + largo, 6 + alto), r, p);
        }
        if (linhaEmCima) linhaFade(c, r.left, r.top, r.right, r.bottom, 0x26FFA050, 0x33200A00);
        else linhaFade(c, r.left, r.top, r.right, r.bottom, 0x40FF8A35, 0x0DFF8A35);
        pontinhos(c, 26, 3, 0xFFE6C0, 1f);
        if (linhaEmCima) fileteBarra(c, r.top, true); // a barra do topo não tem filete
    }

    private void fileteBarra(Canvas c, float y, boolean emCima) {
        float e = 3 * d;
        if (emCima) linhaFade(c, r.left, y + e, r.right, y + e + 5 * d, 0x4D000000, 0);
        else linhaFade(c, r.left, y - 5 * d, r.right, y, 0, 0x59000000);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(r.left, 0, r.right, 0, new int[]{0xFF8A6424, 0xFFFFD86B, 0xFF8A6424}, null,
                Shader.TileMode.CLAMP));
        c.drawRect(r.left, y + d * 0.5f, r.right, y + e - d * 0.5f, p);
        p.setShader(null);
    }

    /** Barra azul de borda recortada: mais baixa nas pontas, atrás dos botões, e mais fina no meio. */
    private void navCurva(Canvas c) {
        c.clipRect(r);
        float l = r.left, t = r.top, rr = r.right, b = r.bottom - 5 * d, sobe = 9 * d;
        float x1 = l + 74 * d, x2 = rr - 74 * d;
        for (int i = 0; i < 2; i++) {
            float y = b + (i == 0 ? 4 * d : 0);
            forma.reset();
            forma.moveTo(l, t);
            forma.lineTo(rr, t);
            forma.lineTo(rr, y);
            forma.lineTo(x2, y);
            forma.quadTo(x2 - 9 * d, y, x2 - 12 * d, y - sobe * 0.5f);
            forma.quadTo(x2 - 15 * d, y - sobe, x2 - 24 * d, y - sobe);
            forma.lineTo(x1 + 24 * d, y - sobe);
            forma.quadTo(x1 + 15 * d, y - sobe, x1 + 12 * d, y - sobe * 0.5f);
            forma.quadTo(x1 + 9 * d, y, x1, y);
            forma.lineTo(l, y);
            forma.close();
            if (i == 0) cor(c, forma, 0x66000000);
        }
        cheio(c, forma, 0xFF31557B, 0xFF122335, t, b);
        int s = c.save();
        c.clipPath(forma);
        radial(c, r.centerX(), t, largura() * 0.55f, 0x4D4E9AD8, 0);
        estrelas(c, 26, 3);
        c.restoreToCount(s);
        // Fio laranja só na borda de baixo: a forma alargada deixa os lados fora da tela.
        s = c.save();
        c.scale((largura() + 12 * d) / largura(), 1, r.centerX(), 0);
        c.clipRect(l, t + 4 * d, rr, r.bottom);
        traco(c, forma, 2.4f * d, 0xFFF08A3C, 0xFFFFB066, t, b);
        c.restoreToCount(s);
    }

    /** Abas numa placa azul solta das bordas, com a ativa num botão laranja que passa da placa. */
    private void abasFlutuantes(Canvas c, float cx) {
        c.clipRect(r);
        float meia = Math.min(largura() / 2 - 8 * d, 190 * d), x = r.centerX();
        float t = r.top + 8 * d, b = r.bottom - 5 * d;
        concavo(forma, x - meia, t + 4 * d, x + meia, b + 4 * d, 13 * d);
        cor(c, forma, 0x66000000);
        concavo(forma, x - meia, t, x + meia, b, 13 * d);
        cheio(c, forma, 0xFF2C4B6C, 0xFF101E2D, t, b);
        int s = c.save();
        c.clipPath(forma);
        radial(c, x, t, meia, 0x404E9AD8, 0);
        estrelas(c, 22, 3);
        c.restoreToCount(s);
        traco(c, forma, 1.8f * d, 0xFF8FBCE6, 0xFF3A6592, t, b);
        RectF tudo = new RectF(r);
        r.set(cx - 52 * d, r.top + 1 * d, cx + 52 * d, r.bottom - 2 * d);
        desenharBotao(c, NORMAL);
        r.set(tudo);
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
        pontinhos(c, quantas, semente, 0xD6CEFF, 1f);
    }

    private void pontinhos(Canvas c, int quantas, long semente, int tom, float escala) {
        boolean anima = animacoesLigadas();
        double s = anima ? SystemClock.uptimeMillis() / 1000.0 : 0;
        float w = largura(), h = altura();
        float borda = Math.min(24 * d, h * 0.2f);
        Random sorte = new Random(semente);
        for (int i = 0; i < quantas; i++) {
            int opacidade = 50 + sorte.nextInt(130);
            float x = sorte.nextFloat() * w;
            float y = sorte.nextFloat() * h;
            float raio = (0.4f + sorte.nextFloat() * 0.9f) * d * escala;
            float velocidade = (5 + sorte.nextFloat() * 11) * d;
            double fase = sorte.nextFloat() * 2 * Math.PI;
            double ritmo = 0.5 + sorte.nextFloat() * 0.9;
            if (anima) {
                y = (float) ((((y - velocidade * s) % h) + h) % h);
                x += (float) Math.sin(s * ritmo + fase) * 5 * d;
                float perto = Math.min(1f, Math.min(y, h - y) / borda);
                opacidade = Math.round(opacidade * perto * (float) (0.8 + 0.4 * Math.sin(s * ritmo * 2.3 + fase)));
            }
            p.setColor(Color.argb(opacidade, Color.red(tom), Color.green(tom), Color.blue(tom)));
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
