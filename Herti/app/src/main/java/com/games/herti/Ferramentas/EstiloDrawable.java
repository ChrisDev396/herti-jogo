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


/**
 * Peças da interface (painéis, botões, abas, barras e fundos), todas desenhadas em código: placas
 * azul-petróleo de cantos chanfrados com fio dourado fino, estandartes de ponta em V (fases e
 * talentos) e botões laranja retos. A peça vem do XML
 * ({@code <drawable class="...EstiloDrawable" peca="..." />}).
 */
public class EstiloDrawable extends Drawable {
    private static final int NORMAL = 0;
    private static final int OURO = 1;
    private static final int CINZA = 2;
    private static final int AZUL = 3;
    /** Intervalo entre os quadros dos rastros de luz (cerca de 30 por segundo, para poupar bateria). */
    private static final long QUADRO_MS = 33;

    // Opções em avaliação para o menu (0 = visual atual, 1 a 3 = novas).
    public static int fundoMenu = 0;
    public static int jogarMenu = 0;
    public static int navMenu = 0;

    private static final int OURO_CLARO = 0xFFE3C67E;
    private static final int OURO_ESCURO = 0xFF7A5C2A;
    /** Cores dos três rastros de luz do fundo. */
    private static final int[] TONS_RASTRO = {0x7FE3E0, 0xE3C67E, 0x5FB9D6};
    private static final int[] TONS_BRASA = {0xFFB066, 0xFFD9A0, 0xFF8A45};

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
    private final Path onda = new Path();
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
            case "medalha_apagada":
            case "circulo":
            case "turno":
            case "desistir":
            case "brasao":
                outline.setOval(b);
                break;
            case "estandarte":
            case "estandarte_ativo":
            case "estandarte_apagado":
            case "moldura":
            case "moldura_ativa":
            case "moldura_apagada":
                return; // o contorno não é convexo: a sombra é desenhada
            case "nav_topo":
                if (navMenu == 0 || navMenu == 3) return; // borda recortada: a sombra é desenhada
                outline.setRect(b);
                break;
            case "botao":
            case "botao_ouro":
            case "botao_cinza":
            case "botao_azul":
            case "jogar":
                outline.setRoundRect(b, 3 * d);
                break;
            case "moedas":
                outline.setRoundRect(b, 4 * d);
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
            case "estandarte": estandarte(c, true, 1); break;
            case "estandarte_ativo": estandarte(c, true, 2); break;
            case "estandarte_apagado": estandarte(c, true, 0); break;
            case "moldura": estandarte(c, false, 1); break;
            case "moldura_ativa": estandarte(c, false, 2); break;
            case "moldura_apagada": estandarte(c, false, 0); break;
            case "oferta": oferta(c, false); break;
            case "oferta_ativa": oferta(c, true); break;
            case "cabecalho": cabecalho(c); break;
            case "filete": filete(c); break;
            case "opcao": opcao(c); break;
            case "abas": abas(c); break;
            case "aba_ativa": abaAtiva(c); break;
            case "circulo": medalha(c, false, false); break;
            case "medalha": medalha(c, true, false); break;
            case "medalha_ativa": medalha(c, true, true); break;
            case "medalha_apagada": medalha(c, true, false); break;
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
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, m = d, k = 11 * d;
        chanfrado(forma, l + m, t + m, rr - m, b - m, k);
        cheio(c, forma, 0xFA10343E, 0xFA05141A, t, b);
        int s = c.save();
        c.clipPath(forma);
        radial(c, r.centerX(), t, largura() * 0.75f, 0x332E8C96, 0);
        c.restoreToCount(s);
        traco(c, forma, 1.4f * d, OURO_CLARO, OURO_ESCURO, t, b);
        // Fio interno em degrau nos cantos, com um losango no meio da base.
        float i = 5 * d, q = 9 * d;
        aux.reset();
        aux.moveTo(l + i + q, t + i);
        aux.lineTo(rr - i - q, t + i);
        aux.lineTo(rr - i - q, t + i + q);
        aux.lineTo(rr - i, t + i + q);
        aux.lineTo(rr - i, b - i - q);
        aux.lineTo(rr - i - q, b - i - q);
        aux.lineTo(rr - i - q, b - i);
        aux.lineTo(l + i + q, b - i);
        aux.lineTo(l + i + q, b - i - q);
        aux.lineTo(l + i, b - i - q);
        aux.lineTo(l + i, t + i + q);
        aux.lineTo(l + i + q, t + i + q);
        aux.close();
        traco(c, aux, 0.8f * d, 0x59E3C67E, 0x59A8874A, t, b);
        losango(c, r.centerX(), b - i, 5.5f * d, 0xFF05141A);
        losango(c, r.centerX(), b - i, 3.6f * d, OURO_CLARO);
        if (pressionado) escurecer(c, 0x1AFFFFFF);
    }

    // ---------- Oferta da loja ----------

    /** Quadro simples de cantos cortados, com um fio dourado só; o destaque é mais aceso. */
    private void oferta(Canvas c, boolean destaque) {
        float m = d;
        chanfrado(forma, r.left + m, r.top + m, r.right - m, r.bottom - m, 7 * d);
        cheio(c, forma, destaque ? 0xFF1B5560 : 0xFF113A45, destaque ? 0xFF0C2B34 : 0xFF081F27, r.top, r.bottom);
        if (destaque) traco(c, forma, 1.8f * d, 0xFFF7E2A6, 0xFFC79A4B, r.top, r.bottom);
        else traco(c, forma, 1.1f * d, 0xA6E3C67E, 0xA67A5C2A, r.top, r.bottom);
    }

    // ---------- Estandarte ----------

    /**
     * Contorno do estandarte: ombros altos, topo que desce até o medalhão, cintura fina e ponta em V.
     * A altura do V e o recuo do topo saem do tamanho, para servir numa carta estreita ou numa faixa larga.
     */
    static void contornoEstandarte(Path f, float l, float t, float rr, float b, float d) {
        float w = rr - l, h = b - t, cx = (l + rr) / 2;
        float ponta = pontaEstandarte(w, h), cintura = Math.min(w * 0.05f, 9 * d), recuo = Math.min(h * 0.07f, 15 * d);
        float meio = t + h * 0.42f, ombro = b - ponta;
        f.reset();
        f.moveTo(l + cintura * 0.4f, t);
        f.quadTo(l + w * 0.2f, t + recuo, cx, t + recuo);
        f.quadTo(rr - w * 0.2f, t + recuo, rr - cintura * 0.4f, t);
        f.quadTo(rr - cintura * 1.3f, meio, rr - cintura * 0.75f, ombro - ponta * 0.5f);
        f.lineTo(rr, ombro);
        f.lineTo(cx, b);
        f.lineTo(l, ombro);
        f.lineTo(l + cintura * 0.75f, ombro - ponta * 0.5f);
        f.quadTo(l + cintura * 1.3f, meio, l + cintura * 0.4f, t);
        f.close();
    }

    /** Altura da ponta em V do estandarte. */
    public static float pontaEstandarte(float w, float h) {
        return Math.min(h * 0.15f, w * 0.2f);
    }

    /** {@code forca}: 0 apagado (bloqueado), 1 normal, 2 aceso (selecionado ou em destaque). */
    private void estandarte(Canvas c, boolean fundo, int forca) {
        float m = 1.5f * d, l = r.left + m, t = r.top + m, rr = r.right - m, b = r.bottom - m * 1.6f;
        float ponta = pontaEstandarte(rr - l, b - t), ombro = b - ponta, cx = r.centerX();
        contornoEstandarte(forma, l, t, rr, b, d);
        if (fundo) {
            int s = c.save();
            c.translate(0, 3 * d);
            cor(c, forma, 0x66000000);
            c.restoreToCount(s);
            cheio(c, forma, forca == 2 ? 0xFF1B5560 : 0xFF13404B, 0xFF071B22, t, b);
            s = c.save();
            c.clipPath(forma);
            radial(c, cx, t, largura() * 0.6f, forca == 2 ? 0x594FC3C8 : 0x2E3FA0A8, 0);
            c.restoreToCount(s);
        }
        int claro = forca == 0 ? 0xFF4C6468 : forca == 1 ? 0xFFB99A5B : 0xFFF3D98F;
        int escuro = forca == 0 ? 0xFF2C4045 : forca == 1 ? 0xFF7A5C2A : 0xFFB98A35;
        traco(c, forma, (forca == 2 ? 2.4f : 1.5f) * d, claro, escuro, t, b);
        contornoEstandarte(aux, l + 5 * d, t + 5 * d, rr - 5 * d, b - 6 * d, d);
        traco(c, aux, 0.8f * d, claro & 0x66FFFFFF, escuro & 0x80FFFFFF, t, b);
        // Garras douradas nos ombros de baixo, acompanhando a ponta.
        float g = Math.min(ponta * 0.8f, 14 * d);
        for (int lado = -1; lado <= 1; lado += 2) {
            float x = lado < 0 ? l : rr;
            aux.reset();
            aux.moveTo(x, ombro);
            aux.quadTo(x - lado * g * 0.25f, ombro - g * 0.9f, x - lado * g * 0.4f, ombro - g * 1.3f);
            aux.quadTo(x - lado * g * 0.95f, ombro - g * 0.5f, x - lado * g * 0.75f, ombro + g * 0.75f * 2 * ponta / (rr - l));
            aux.quadTo(x - lado * g * 0.55f, ombro - g * 0.2f, x, ombro);
            aux.close();
            cheio(c, aux, claro, escuro, ombro - g * 1.3f, ombro + g * 0.4f);
        }
        losango(c, cx, b - 3 * d, 5.5f * d, 0xFF05141A);
        losango(c, cx, b - 3 * d, 3.8f * d, claro);
        if (pressionado) escurecer(c, 0x1AFFFFFF);
    }

    /** Faixa de título: encaixada por dentro da moldura (a view fica a 1dp da borda do painel). */
    private void cabecalho(Canvas c) {
        float l = r.left + d * 0.8f, t = r.top + d * 0.8f, rr = r.right - d * 0.8f, b = r.bottom, k = 11 * d;
        aux.reset();
        aux.moveTo(l, b);
        aux.lineTo(l, t + k);
        aux.lineTo(l + k, t);
        aux.lineTo(rr - k, t);
        aux.lineTo(rr, t + k);
        aux.lineTo(rr, b);
        aux.close();
        cheio(c, aux, 0xFF1D5661, 0xFF0D2E37, t, b);
        // Placa central em degrau, atrás do título.
        float x = largura() * 0.25f, y = 7 * d;
        aux.reset();
        aux.moveTo(l + x, t);
        aux.lineTo(l + x, b - y - 5 * d);
        aux.lineTo(l + x + 5 * d, b - y);
        aux.lineTo(rr - x - 5 * d, b - y);
        aux.lineTo(rr - x, b - y - 5 * d);
        aux.lineTo(rr - x, t);
        cheio(c, aux, 0x263FA7AE, 0x0D3FA7AE, t, b);
        traco(c, aux, 0.8f * d, 0x1AE3C67E, 0x80E3C67E, t, b);
        chanfrado(aux, r.left + d, r.top + d, r.right - d, r.bottom + 40 * d, k);
        int s = c.save();
        c.clipRect(r);
        traco(c, aux, 1.4f * d, OURO_CLARO, OURO_CLARO, t, b);
        c.restoreToCount(s);
    }

    private void filete(Canvas c) {
        float m = 1.6f * d;
        int forte = OURO_CLARO;
        int fraca = 0x337A5C2A;
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(r.left, 0, r.right, 0, new int[]{fraca, forte, fraca}, null, Shader.TileMode.CLAMP));
        c.drawRect(r.left + m, r.top, r.right - m, r.bottom, p);
        p.setShader(null);
    }

    // ---------- Botões ----------

    private void botao(Canvas c, int variante) {
        if (desativado && variante == NORMAL) variante = CINZA;
        desenharBotao(c, variante);
        if (pressionado) escurecer(c, 0x33000000);
    }

    /** Botão reto e liso, de cantos quase vivos, com um fio claro na borda. */
    private void desenharBotao(Canvas c, int variante) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, m = 0.7f * d;
        int[] tons = variante == CINZA ? new int[]{0xFF5D7276, 0xFF36474B, 0xFF93A8AB}
                : variante == OURO ? new int[]{0xFFD9B45A, 0xFF9A7029, 0xFFFBE7AE}
                : variante == AZUL ? new int[]{0xFF22707C, 0xFF123F49, 0xFF6FC4CC}
                : new int[]{0xFFFF7A29, 0xFFCB3F07, 0xFFFFB27A};
        redondo(forma, l, t, rr, b, 3 * d);
        cheio(c, forma, tons[0], tons[1], t, b);
        int s = c.save();
        c.clipPath(forma);
        // Metade de cima um pouco mais clara e luz baixa no meio.
        linhaFade(c, l, t, rr, r.centerY(), 0x2EFFFFFF, 0x0AFFFFFF);
        c.scale(1, Math.min(1, altura() * 1.4f / largura()), r.centerX(), b);
        radial(c, r.centerX(), b, largura() * 0.45f, tons[2] & 0x4DFFFFFF, 0);
        c.restoreToCount(s);
        redondo(aux, l + m, t + m, rr - m, b - m, 2.4f * d);
        traco(c, aux, 1.4f * d, tons[2], tons[0], t, b);
    }

    /** Reflexos inclinados. */
    private void reflexos(Canvas c, float x, float t, float b, float h) {
        poligono(c, 0x1FFFFFFF, x, t, x + h * 0.45f, t, x + h * 0.1f, b, x - h * 0.35f, b);
        poligono(c, 0x14FFFFFF, x + h * 0.6f, t, x + h * 0.75f, t, x + h * 0.4f, b, x + h * 0.25f, b);
    }

    // ---------- Linhas, abas e cápsulas ----------

    private void contorno(float m, float canto) {
        chanfrado(forma, r.left + m, r.top + m, r.right - m, r.bottom - m, canto * 0.6f);
    }

    private void opcao(Canvas c) {
        contorno(0.7f * d, 8 * d);
        if (pressionado) cor(c, forma, 0x66E3C67E);
        else if (selecionado) cheio(c, forma, 0xCC1F6672, 0xCC10363F, r.top, r.bottom);
        else cheio(c, forma, 0x66103A44, 0x8005141A, r.top, r.bottom);
        boolean aceso = selecionado || pressionado;
        traco(c, forma, (aceso ? 1.6f : 1f) * d, aceso ? 0xFFF3D98F : 0x80B99A5B, aceso ? 0xFFB98A35 : 0x807A5C2A, r.top, r.bottom);
    }

    private void abas(Canvas c) {
        contorno(d, 12 * d);
        cheio(c, forma, 0xF20A252D, 0xF204121A, r.top, r.bottom);
        traco(c, forma, 1.2f * d, 0xFFB99A5B, OURO_ESCURO, r.top, r.bottom);
    }

    private void abaAtiva(Canvas c) {
        contorno(d, 9 * d);
        float t = r.top, b = r.bottom;
        cheio(c, forma, 0xFF2A7480, 0xFF13434D, t, b);
        int s = c.save();
        c.clipPath(forma);
        radial(c, r.centerX(), b, largura() * 0.45f, 0x4D6FD3D8, 0);
        c.restoreToCount(s);
        traco(c, forma, 1.2f * d, 0xFF63B4BC, OURO_CLARO, t, b);
    }

    /** Saldo na barra do topo: encaixe escuro que termina atrás da moeda, que é maior que ele. */
    private void moedas(Canvas c) {
        float h = altura();
        float l = r.left + d, t = r.top + h * 0.18f, rr = r.right - h * 0.4f, b = r.bottom - h * 0.18f;
        chanfrado(forma, l, t, rr, b, 5 * d);
        cheio(c, forma, 0xFF04121A, 0xFF0E313A, t, b);
        traco(c, forma, 1.2f * d, 0xFFB99A5B, OURO_ESCURO, t, b);
    }

    private void bordaDourada(Canvas c, float espessura) {
        traco(c, forma, espessura, 0xFFE9BE5C, 0xFF8A6424, r.top, r.bottom);
    }

    /** Medalhão de ícone: disco azul-petróleo com aro dourado e, na moldura, presilhas nos quatro lados. */
    private void medalha(Canvas c, boolean moldura, boolean forte) {
        float cx = r.centerX(), cy = r.centerY();
        float raio = Math.min(largura(), altura()) / 2;
        float m = moldura ? Math.max(1.8f * d, raio * (forte ? 0.11f : 0.085f)) : 1.2f * d;
        float disco = moldura ? raio * 0.9f : raio;
        int claro = forte ? 0xFFF7E2A6 : OURO_CLARO, escuro = forte ? 0xFFA87C30 : OURO_ESCURO;
        if (peca.equals("medalha_apagada")) {
            claro = 0xFF5F787C;
            escuro = 0xFF2C4045;
        }
        if (moldura) {
            // Presilhas atrás do aro.
            for (int i = 0; i < 4; i++) {
                int s = c.save();
                c.rotate(90 * i, cx, cy);
                float k = raio * 0.17f;
                poligono(c, i == 2 ? escuro : claro, cx, cy - raio, cx + k, cy - disco + m * 0.4f, cx, cy - disco + m * 1.5f, cx - k, cy - disco + m * 0.4f);
                c.restoreToCount(s);
            }
        }
        circulo(c, cx, cy, disco, claro, escuro);
        circulo(c, cx, cy, disco - m, 0xFF05141A, 0xFF05141A);
        circulo(c, cx, cy, disco - m - d, forte ? 0xFF22707C : 0xFF1A5661, 0xFF08212A);
        if (pressionado) {
            p.setColor(0x33FFFFFF);
            c.drawCircle(cx, cy, disco - m, p);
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
            cheio(c, forma, 0xFF9FF0EC, 0xFF2BA3AE, r.top, r.bottom);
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
        cheio(c, forma, 0xFF123B46, 0xFF05141A, t, b);
        radial(c, r.centerX(), t, largura() * 0.55f, 0x4D2E8C96, 0);
        int sombra = linhaEmCima ? 0x4D000000 : 0x59000000;
        if (linhaEmCima) linhaFade(c, l, t + e, rr, t + e + 5 * d, sombra, 0);
        else linhaFade(c, l, y - 5 * d, rr, y, 0, sombra);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(l, 0, rr, 0, new int[]{OURO_ESCURO, OURO_CLARO, OURO_ESCURO}, null,
                Shader.TileMode.CLAMP));
        c.drawRect(l, y + d * 0.5f, rr, y + e - d * 0.5f, p);
        p.setShader(null);
    }

    /** Fundo da mão, embaixo da barra da partida. */
    private void bandeja(Canvas c) {
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        cheio(c, forma, 0xFF0B2730, 0xFF030C11, r.top, r.bottom);
        rastros(c, TONS_RASTRO);
    }

    // ---------- Fundo do menu ----------

    /**
     * Fundo das telas do menu: a névoa azul original, um brilho desfocado e os rastros de luz. O layout gira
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
        rastros(c, TONS_RASTRO);
    }

    /** Véu azul-petróleo translúcido, com brilho no meio: a névoa aparece por baixo. */
    private void brilhoDesfocado(Canvas c) {
        float l = r.left, t = r.top, w = largura(), h = altura();
        linhaFade(c, l, t, r.right, r.bottom, 0x99062A33, 0xB3020E13);
        radial(c, r.centerX(), t + h * 0.4f, w * 0.95f, 0x4D1F7F8A, 0);
        radial(c, l + w * 0.95f, t + h * 0.75f, w * 0.7f, 0x26236B60, 0);
        // Bordas mais escuras, para o meio da tela sobressair.
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(l, 0, r.right, 0, new int[]{0x99010A0E, 0x00010A0E, 0x00010A0E, 0x99010A0E},
                new float[]{0, 0.28f, 0.72f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(r, p);
        p.setShader(null);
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
        rastros(c, fundoMenu == CenaMenu.BRASA ? TONS_BRASA : TONS_RASTRO);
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
            jogarReto(c);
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

    /** Botão laranja reto dentro de uma moldura de fio dourado, que fecha em ponta dos dois lados. */
    private void jogarReto(Canvas c) {
        float l = r.left + d, t = r.top + d, rr = r.right - d, b = r.bottom - d, cy = r.centerY();
        float folga = 5 * d, bico = 13 * d, h = b - t;
        aux.reset();
        aux.moveTo(l + bico, t);
        aux.lineTo(rr - bico, t);
        aux.lineTo(rr - bico, t + h * 0.22f);
        aux.lineTo(rr, cy);
        aux.lineTo(rr - bico, b - h * 0.22f);
        aux.lineTo(rr - bico, b);
        aux.lineTo(l + bico, b);
        aux.lineTo(l + bico, b - h * 0.22f);
        aux.lineTo(l, cy);
        aux.lineTo(l + bico, t + h * 0.22f);
        aux.close();
        cheio(c, aux, 0xFF103540, 0xFF05141A, t, b);
        traco(c, aux, 1.4f * d, OURO_CLARO, OURO_ESCURO, t, b);
        for (int lado = -1; lado <= 1; lado += 2) {
            losango(c, r.centerX() + lado * (largura() / 2 - 8.5f * d), cy, 3.6f * d, OURO_CLARO);
        }
        RectF tudo = new RectF(r);
        r.set(l + bico + folga, t + folga, rr - bico - folga, b - folga);
        botao(c, NORMAL);
        r.set(tudo);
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
        else if (navMenu == 2) faixaTextura(c, false);
        else faixaPetroleo(c, false);
    }

    private void navBase(Canvas c) {
        if (navMenu == 0) {
            faixaPetroleo(c, true);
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

    /**
     * Barra azul-petróleo com fio dourado do lado da tela. Na de cima o fio desce em degrau no meio;
     * na de baixo a aba ativa ganha uma luz e um losango.
     */
    private void faixaPetroleo(Canvas c, boolean abas) {
        c.clipRect(r);
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, cx = r.centerX();
        if (!abas) {
            float y = b - 3 * d, passo = 6 * d, x = Math.min(largura() * 0.2f, 110 * d);
            aux.reset();
            aux.moveTo(l - d, y - passo);
            aux.lineTo(l + 74 * d, y - passo);
            aux.lineTo(l + 74 * d + passo, y);
            aux.lineTo(rr - 74 * d - passo, y);
            aux.lineTo(rr - 74 * d, y - passo);
            aux.lineTo(rr + d, y - passo);
            forma.set(aux);
            forma.lineTo(rr + d, t);
            forma.lineTo(l - d, t);
            forma.close();
            int s = c.save();
            c.translate(0, 2.5f * d);
            cor(c, forma, 0x66000000);
            c.restoreToCount(s);
            cheio(c, forma, 0xFF061A21, 0xFF103842, t, b);
            s = c.save();
            c.clipPath(forma);
            c.restoreToCount(s);
            traco(c, aux, 1.3f * d, OURO_CLARO, OURO_CLARO, t, b);
            linhaFade(c, cx - x, y - 2 * d, cx + x, y, 0x00E3C67E, 0x66E3C67E);
            return;
        }
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        cheio(c, forma, 0xFF0F343E, 0xFF040F14, t, b);
        if (abaAtivaX >= 0) {
            float a = l + abaAtivaX;
            int s = c.save();
            c.clipRect(a - 60 * d, t, a + 60 * d, b);
            radial(c, a, t, 62 * d, 0x804FC3C8, 0);
            c.restoreToCount(s);
        }
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(l, 0, rr, 0, new int[]{OURO_ESCURO, OURO_CLARO, OURO_ESCURO}, null, Shader.TileMode.CLAMP));
        c.drawRect(l, t, rr, t + 1.5f * d, p);
        p.setShader(null);
        if (abaAtivaX >= 0) {
            p.setColor(0xFFF7E2A6);
            c.drawRect(l + abaAtivaX - 34 * d, t, l + abaAtivaX + 34 * d, t + 2.5f * d, p);
            poligono(c, 0xFFF7E2A6, l + abaAtivaX - 6 * d, t + 2 * d, l + abaAtivaX + 6 * d, t + 2 * d, l + abaAtivaX, t + 8 * d);
        }
    }

    /** Barra laranja lisa, com brilho no centro e o filete dourado embaixo. */
    private void faixaLaranja(Canvas c) {
        c.clipRect(r);
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        cheio(c, forma, 0xFFE27A30, 0xFF94400F, r.top, r.bottom);
        radial(c, r.centerX(), r.top, largura() * 0.55f, 0x73FFC27C, 0);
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
     * Três rastros de luz que atravessam a tela na horizontal, em curvas longas e lentas. Eles se
     * afastam e se entrelaçam conforme a posição e o tempo, e de vez em quando um faz uma curva maior.
     * Um clarão corre por cada linha e deixa a cauda para trás.
     */
    private void rastros(Canvas c, int[] tons) {
        boolean anima = animacoesLigadas();
        double s = anima ? SystemClock.uptimeMillis() / 1000.0 : 8;
        float w = largura(), h = altura(), passo = 10 * d;
        // Medidas para a tela cheia; numa área mais baixa, tudo encolhe junto.
        float e = Math.min(1f, h / (800 * d)) * d;
        float centro = r.top + h * (0.58f + 0.05f * (float) Math.sin(s * 0.11));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < tons.length; i++) {
            double fase = i * 2 * Math.PI / 3;
            double pulso = Math.max(0, Math.sin(s * 0.17 + fase));
            double curva = 16 + 62 * pulso * pulso * pulso;   // a curva maior vem e vai devagar
            onda.reset();
            float antX = 0, antY = 0;
            for (float x = -passo; x <= w + passo; x += passo) {
                double k = x / d;
                // Trança: quando este ângulo gira, as linhas trocam de lugar e se cruzam.
                double giro = 1.9 * Math.sin(k * 0.006 - s * 0.19) + 0.14 * s;
                float px = r.left + x;
                float py = centro + e * (float) (58 * Math.sin(giro + fase)
                        + curva * Math.sin(k * 0.0105 - s * 0.32 + fase * 0.6));
                if (x < 0) onda.moveTo(px, py);
                else onda.quadTo(antX, antY, (antX + px) / 2, (antY + py) / 2);
                antX = px;
                antY = py;
            }
            // Clarão: cauda longa atrás e ponta curta na frente; no resto a linha fica fraca.
            float cauda = w * 0.9f, ponta = w * 0.12f;
            double volta = (s * (0.085 + i * 0.012) + i * 0.37) % 1;
            float frente = r.left - ponta + (float) volta * (w + cauda + ponta);
            int cor = tons[i] & 0xFFFFFF;
            p.setShader(new LinearGradient(frente - cauda, 0, frente + ponta, 0,
                    new int[]{0x4D000000 | cor, 0xB3000000 | cor, 0xFF000000 | cor, 0x4D000000 | cor},
                    new float[]{0, 0.55f, 0.88f, 1}, Shader.TileMode.CLAMP));
            // Halo largo e fraco, halo curto e o miolo.
            fioRastro(c, 9 * d, 22);
            fioRastro(c, 4.5f * d, 40);
            fioRastro(c, 2 * d, 165);
        }
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        // Só o próprio desenho pede o próximo quadro: fora da tela, a animação para sozinha.
        unscheduleSelf(proximoQuadro);
        if (anima && isVisible()) scheduleSelf(proximoQuadro, SystemClock.uptimeMillis() + QUADRO_MS);
    }

    private void fioRastro(Canvas c, float grossura, int opacidade) {
        p.setStrokeWidth(grossura);
        p.setAlpha(opacidade);
        c.drawPath(onda, p);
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

    /** Retângulo de cantos cortados em diagonal. */
    private static void chanfrado(Path f, float l, float t, float rr, float b, float canto) {
        float k = Math.max(0, Math.min(canto, Math.min(rr - l, b - t) / 2));
        f.reset();
        f.moveTo(l + k, t);
        f.lineTo(rr - k, t);
        f.lineTo(rr, t + k);
        f.lineTo(rr, b - k);
        f.lineTo(rr - k, b);
        f.lineTo(l + k, b);
        f.lineTo(l, b - k);
        f.lineTo(l, t + k);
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
