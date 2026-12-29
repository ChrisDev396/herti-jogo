package com.games.herti.Ferramentas;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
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
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.xmlpull.v1.XmlPullParser;

import java.util.Random;

/**
 * Peças da interface (painéis, botões, abas, barras e fundos) dos estilos de teste do
 * {@link EstiloUI}, todas desenhadas em código. A peça vem do XML (drawable-mcc901) e o estilo,
 * da configuração dos recursos.
 *
 * Forja: placas de pedra com cantos cortados, moldura de bronze e rebites.
 * Arcano: cristal violeta com cantos côncavos, gemas e fio de luz ciano.
 * Arcano azul: o Arcano com painéis azuis, gemas amarelas e botões laranja.
 * Bosque: tábuas de madeira com moldura, folhas nos cantos e botões de esmeralda.
 */
public class EstiloDrawable extends Drawable {
    private static final int FORJA = EstiloUI.FORJA;
    private static final int ARCANO = EstiloUI.ARCANO;

    private static final int NORMAL = 0;
    private static final int OURO = 1;
    private static final int CINZA = 2;

    /** Grão de pedra (tile), criado uma vez só. */
    private static Bitmap grao;

    private String peca = "painel";
    private int estilo = EstiloUI.FORJA;
    /** Arcano nas cores do visual atual (azul, amarelo e laranja). */
    private boolean azul;
    /** Formato do botão (EstiloUI.BOTAO_*). */
    private int formato;
    /** Mostrador de moedas (EstiloUI.MOEDAS_*). */
    private int moedas;
    private float d = 1f;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path forma = new Path();
    private final Path aux = new Path();
    private final RectF r = new RectF();
    private int alfa = 255;
    private boolean pressionado;
    private boolean selecionado;
    private boolean desativado;

    /** Usado pelo XML. */
    public EstiloDrawable() {
    }

    public EstiloDrawable(Resources res, int estilo, String peca) {
        definirEstilo(estilo);
        this.peca = peca;
        this.d = res.getDisplayMetrics().density;
    }

    @Override
    public void inflate(@NonNull Resources res, @NonNull XmlPullParser parser, @NonNull AttributeSet attrs,
                        @Nullable Resources.Theme theme) {
        String valor = attrs.getAttributeValue(null, "peca");
        if (valor != null) peca = valor;
        definirEstilo(EstiloUI.de(res.getConfiguration()));
        formato = EstiloUI.formatoDe(res.getConfiguration());
        moedas = EstiloUI.moedasDe(res.getConfiguration());
        d = res.getDisplayMetrics().density;
    }

    private void definirEstilo(int novo) {
        azul = novo == EstiloUI.ARCANO_AZUL;
        estilo = azul ? ARCANO : novo;
    }

    /** Cor da peça no Arcano: a roxa ou a do Arcano azul. */
    private int tom(int roxo, int corAzul) {
        return azul ? corAzul : roxo;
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
        if (estilo == FORJA) {
            float corte = 12 * d;
            chanfro(forma, l, t, rr, b, corte);
            cheio(c, forma, 0xFF3B3532, 0xFF1D1A19, t, b);
            textura(c, forma, 255);
            // Moldura: sombra por fora, bronze com luz em cima e linha escura por dentro.
            chanfro(forma, l + d, t + d, rr - d, b - d, corte);
            traco(c, forma, 2.4f * d, 0xFFE2B07A, 0xFF69421F, t, b);
            chanfro(forma, l + 2.9f * d, t + 2.9f * d, rr - 2.9f * d, b - 2.9f * d, corte - d);
            traco(c, forma, 1.2f * d, 0xB3000000, 0x80000000, t, b);
            if (altura() > 60 * d) {
                chapaCanto(c, l, t, 1, 1);
                chapaCanto(c, rr, t, -1, 1);
                chapaCanto(c, l, b, 1, -1);
                chapaCanto(c, rr, b, -1, -1);
            }
        } else if (estilo == ARCANO) {
            float raio = 13 * d;
            concavo(forma, l + 1.5f * d, t + 1.5f * d, rr - 1.5f * d, b - 1.5f * d, raio);
            cheio(c, forma, tom(0xFF332059, 0xFF284766), tom(0xFF130927, 0xFF0F1C2B), t, b);
            int s = c.save();
            c.clipPath(forma);
            radial(c, r.centerX(), b, largura() * 0.7f, tom(0x38A04DFF, 0x2E3F8FD0), 0);
            c.restoreToCount(s);
            traco(c, forma, 2f * d, tom(0xFFB79BFF, 0xFF8FBCE6), tom(0xFF5A3BB0, 0xFF3A6592), t, b);
            concavo(forma, l + 5 * d, t + 5 * d, rr - 5 * d, b - 5 * d, raio);
            traco(c, forma, 0.8f * d, tom(0x59A9ECFF, 0x59FFD86B), tom(0x26A9ECFF, 0x26FFD86B), t, b);
            if (altura() > 60 * d) {
                float g = 5.2f * d;
                gema(c, l + g, t + g, 4.6f * d);
                gema(c, rr - g, t + g, 4.6f * d);
                gema(c, l + g, b - g, 4.6f * d);
                gema(c, rr - g, b - g, 4.6f * d);
            }
        } else {
            float raio = 14 * d;
            redondo(forma, l, t, rr, b, raio);
            cheio(c, forma, 0xFF4C3524, 0xFF2D1E13, t, b);
            int s = c.save();
            c.clipPath(forma);
            tabuas(c, l, t, rr, b, 46 * d, 0x40140A04, 0x14FFE3B0);
            c.restoreToCount(s);
            // Moldura de madeira mais clara, entalhada.
            redondo(forma, l + 2 * d, t + 2 * d, rr - 2 * d, b - 2 * d, raio - 2 * d);
            traco(c, forma, 4 * d, 0xFF9A7141, 0xFF5E4122, t, b);
            redondo(forma, l + 0.6f * d, t + 0.6f * d, rr - 0.6f * d, b - 0.6f * d, raio);
            traco(c, forma, 1.2f * d, 0xFF1D1209, 0xFF120A05, t, b);
            redondo(forma, l + 4.3f * d, t + 4.3f * d, rr - 4.3f * d, b - 4.3f * d, raio - 4 * d);
            traco(c, forma, d, 0x99120A04, 0x66E8C78A, t, b);
            if (altura() > 60 * d) {
                ramo(c, l + 5 * d, b - 5 * d, 1, -1);
                ramo(c, rr - 5 * d, b - 5 * d, -1, -1);
            }
        }
        if (pressionado) escurecer(c, 0x1AFFFFFF);
    }

    /** Faixa de título: encaixada por dentro da moldura (a view fica a 1dp da borda do painel). */
    private void cabecalho(Canvas c) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom;
        if (estilo == FORJA) {
            float m = 2.4f * d;
            float corte = 19 * d;
            aux.reset();
            aux.moveTo(l + m, b);
            aux.lineTo(l + m, t + corte);
            aux.lineTo(l + corte, t + m);
            aux.lineTo(rr - corte, t + m);
            aux.lineTo(rr - m, t + corte);
            aux.lineTo(rr - m, b);
            aux.close();
            cheio(c, aux, 0xFF5A4F47, 0xFF332C28, t, b);
            textura(c, aux, 200);
            p.setColor(0x40FFE0B8);
            c.drawRect(l + corte, t + m, rr - corte, t + m + d, p);
            linhaFade(c, l + m, b - 7 * d, rr - m, b, 0x00000000, 0x59000000, false);
        } else if (estilo == ARCANO) {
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
            cheio(c, aux, tom(0xFF56379A, 0xFF3F6288), tom(0xFF33205E, 0xFF28425D), t, b);
            int s = c.save();
            c.clipPath(aux);
            // Círculos de runa apagados, à direita do título.
            float cx = rr - 46 * d, cy = r.centerY();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d);
            p.setColor(tom(0x33C9B6FF, 0x33A9CCEE));
            for (int i = 1; i <= 3; i++) c.drawCircle(cx, cy, i * 13 * d, p);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * i / 4;
                losango(c, cx + (float) Math.cos(a) * 26 * d, cy + (float) Math.sin(a) * 26 * d, 2.2f * d, tom(0x4DD8CBFF, 0x59FFE9A8));
            }
            c.restoreToCount(s);
        } else {
            float m = 3.4f * d;
            float raio = 10 * d;
            aux.reset();
            aux.addRoundRect(new RectF(l + m, t + m, rr - m, b), new float[]{raio, raio, raio, raio, 0, 0, 0, 0},
                    Path.Direction.CW);
            cheio(c, aux, 0xFF3B6A43, 0xFF1D3B26, t, b);
            int s = c.save();
            c.clipPath(aux);
            // Folhagem escura no fundo da faixa.
            Random sorte = new Random(7);
            for (float x = l; x < rr; x += 13 * d) {
                folha(c, x, b - sorte.nextFloat() * altura(), (12 + sorte.nextInt(9)) * d,
                        sorte.nextInt(360), 0x1F0B2413, 0);
            }
            c.restoreToCount(s);
            p.setColor(0x33E6F5B0);
            c.drawRect(l + m + raio, t + m, rr - m - raio, t + m + d, p);
        }
    }

    private void filete(Canvas c) {
        float m = estilo == FORJA ? 2.4f * d : estilo == ARCANO ? 1.6f * d : 3.4f * d;
        int forte = estilo == FORJA ? 0xFFF0B873 : estilo == ARCANO ? tom(0xFFB4F4FF, 0xFFFFD86B) : 0xFFD9B565;
        int fraca = estilo == FORJA ? 0xFF7A4C22 : estilo == ARCANO ? tom(0x337F5CE0, 0x33F2C14E) : 0xFF6E5226;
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
        if (estilo == FORJA) botaoForja(c, variante);
        else if (estilo == ARCANO && formato != EstiloUI.BOTAO_CRISTAL) botaoFormato(c, variante);
        else if (estilo == ARCANO) botaoArcano(c, variante);
        else botaoBosque(c, variante);
        if (pressionado) escurecer(c, 0x40000000);
        r.top -= afunda;
    }

    /** Placa de metal carmesim numa moldura de bronze com cravos nas pontas. */
    private void botaoForja(Canvas c, int variante) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, h = altura();
        float corte = h * 0.26f;
        float m = Math.max(2.2f * d, h * 0.075f);
        int[] metal = variante == CINZA ? new int[]{0xFFC9C5C0, 0xFF5E5A56} : new int[]{0xFFF3C78D, 0xFF6E431C};
        int[] corpo = variante == CINZA ? new int[]{0xFF7B7672, 0xFF4B4744}
                : variante == OURO ? new int[]{0xFFDCA046, 0xFF94601C} : new int[]{0xFFBC3230, 0xFF6A1216};
        chanfro(forma, l, t, rr, b, corte);
        cheio(c, forma, metal[0], metal[1], t, b);
        chanfro(forma, l + m * 0.7f, t + m * 0.7f, rr - m * 0.7f, b - m * 0.7f, corte * 0.94f);
        cor(c, forma, 0xFF1B0D08);
        chanfro(forma, l + m * 1.25f, t + m * 1.25f, rr - m * 1.25f, b - m * 1.25f, corte * 0.88f);
        cheio(c, forma, corpo[0], corpo[1], t + m, b - m);
        textura(c, forma, 130);
        // Chanfro da placa: luz em cima, sombra embaixo.
        int s = c.save();
        c.clipPath(forma);
        linhaFade(c, l, t + m, rr, t + m + h * 0.16f, 0x59FFE2C4, 0x00FFE2C4, false);
        linhaFade(c, l, b - m - h * 0.2f, rr, b - m, 0x00000000, 0x59000000, false);
        c.restoreToCount(s);
        if (largura() > h * 2.2f) {
            float x = m * 1.25f + h * 0.2f;
            cravo(c, l + x, r.centerY(), h * 0.085f, metal);
            cravo(c, rr - x, r.centerY(), h * 0.085f, metal);
        }
    }

    private void cravo(Canvas c, float x, float y, float raio, int[] metal) {
        losango(c, x, y + raio * 0.25f, raio * 1.75f, 0x80000000);
        losango(c, x, y, raio * 1.6f, metal[1]);
        losango(c, x, y - raio * 0.15f, raio * 1.1f, metal[0]);
    }

    /** Cristal lapidado: pontas em bico e facetas com brilhos diferentes. */
    private void botaoArcano(Canvas c, int variante) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, h = altura();
        float ponta = Math.min(h * 0.42f, largura() * 0.14f);
        float m = Math.max(1.6f * d, h * 0.05f);
        int[] corpo = variante == CINZA ? new int[]{0xFF77718A, 0xFF454058}
                : variante == OURO ? new int[]{tom(0xFF2FA9C9, 0xFFF0CB5C), tom(0xFF14587F, 0xFFB98A24)} : new int[]{tom(0xFF9A45F0, 0xFFF3954A), tom(0xFF4C17A6, 0xFFB0501A)};
        int[] borda = variante == CINZA ? new int[]{0xFFC4BFD4, 0xFF6B6680}
                : variante == OURO ? new int[]{tom(0xFFD3FBFF, 0xFFFFF0BC), tom(0xFF3E93BE, 0xFFA37A22)} : new int[]{tom(0xFFEBD4FF, 0xFFFFD9AC), tom(0xFF7C4BE0, 0xFFB0571F)};
        bico(forma, l, t, rr, b, ponta);
        cheio(c, forma, borda[0], borda[1], t, b);
        l += m; rr -= m; t += m; b -= m;
        bico(forma, l, t, rr, b, ponta - m * 0.4f);
        cheio(c, forma, corpo[0], corpo[1], t, b);
        int s = c.save();
        c.clipPath(forma);
        float fy = (b - t) * 0.24f;
        float fx = ponta * 0.95f;
        float cy = (t + b) / 2;
        // Mesa do cristal ao centro; em volta, facetas claras em cima e escuras embaixo.
        poligono(c, 0x4DFFFFFF, l + ponta, t, rr - ponta, t, rr - ponta - fx * 0.6f, t + fy, l + ponta + fx * 0.6f, t + fy);
        poligono(c, 0x26FFFFFF, l, cy, l + ponta, t, l + ponta + fx * 0.6f, t + fy, l + fx * 0.95f, cy);
        poligono(c, 0x40000000, l, cy, l + ponta, b, l + ponta + fx * 0.6f, b - fy, l + fx * 0.95f, cy);
        poligono(c, 0x12FFFFFF, rr, cy, rr - ponta, t, rr - ponta - fx * 0.6f, t + fy, rr - fx * 0.95f, cy);
        poligono(c, 0x59000000, rr, cy, rr - ponta, b, rr - ponta - fx * 0.6f, b - fy, rr - fx * 0.95f, cy);
        poligono(c, 0x4D000000, l + ponta, b, rr - ponta, b, rr - ponta - fx * 0.6f, b - fy, l + ponta + fx * 0.6f, b - fy);
        // Reflexo inclinado.
        float x = l + (rr - l) * 0.2f;
        poligono(c, 0x1FFFFFFF, x, t, x + h * 0.45f, t, x + h * 0.1f, b, x - h * 0.35f, b);
        poligono(c, 0x14FFFFFF, x + h * 0.6f, t, x + h * 0.75f, t, x + h * 0.4f, b, x + h * 0.25f, b);
        c.restoreToCount(s);
    }

    private float raioBotao(float h) {
        switch (formato) {
            case EstiloUI.BOTAO_ARREDONDADO: return Math.min(16 * d, h * 0.27f);
            case EstiloUI.BOTAO_PILULA: return h / 2;
            case EstiloUI.BOTAO_QUADRADO: return Math.min(4 * d, h * 0.07f);
            default: return h * 0.35f;
        }
    }

    /**
     * Botões laranja do Arcano azul, lisos e sem moldura: arredondado (base escura embaixo e
     * reflexos), pílula (brilho de vidro em cima) e quadrado (corte esmeralda).
     */
    private void botaoFormato(Canvas c, int variante) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, h = altura();
        float raio = raioBotao(h);
        int[] corpo = variante == CINZA ? new int[]{0xFF8A93A0, 0xFF535C68}
                : variante == OURO ? new int[]{0xFFF3CF63, 0xFFBE8C26} : new int[]{0xFFF59A4E, 0xFFBC561D};
        int base = variante == CINZA ? 0xFF353C46 : variante == OURO ? 0xFF7A5512 : 0xFF75300D;

        if (formato == EstiloUI.BOTAO_QUADRADO) {
            redondo(forma, l, t, rr, b, raio);
            cheio(c, forma, corpo[0], corpo[1], t, b);
            int s = c.save();
            c.clipPath(forma);
            // Mesa no centro e quatro facetas retas em volta.
            float f = h * 0.15f;
            poligono(c, 0x59FFFFFF, l, t, rr, t, rr - f, t + f, l + f, t + f);
            poligono(c, 0x26FFFFFF, l, t, l + f, t + f, l + f, b - f, l, b);
            poligono(c, 0x33000000, rr, t, rr - f, t + f, rr - f, b - f, rr, b);
            poligono(c, 0x59000000, l, b, rr, b, rr - f, b - f, l + f, b - f);
            c.clipRect(l + f, t + f, rr - f, b - f);
            reflexos(c, l + (rr - l) * 0.2f, t, b, h);
            c.restoreToCount(s);
            return;
        }

        // Espessura do botão: a mesma forma, mais escura, aparecendo só embaixo.
        redondo(forma, l, t, rr, b, raio);
        cor(c, forma, base);
        b -= Math.max(2 * d, h * 0.07f);
        float hb = b - t;
        raio = Math.min(raio, hb / 2);
        redondo(forma, l, t, rr, b, raio);
        cheio(c, forma, corpo[0], corpo[1], t, b);
        int s = c.save();
        c.clipPath(forma);
        if (formato == EstiloUI.BOTAO_ARREDONDADO) {
            linhaFade(c, l, t, rr, t + hb * 0.5f, 0x40FFFFFF, 0x0AFFFFFF, false);
            reflexos(c, l + (rr - l) * 0.2f, t, b, hb);
        } else {
            radial(c, (l + rr) / 2, t, (rr - l) * 0.5f, 0x40FFE3B0, 0);
            float g = hb * 0.09f;
            redondo(aux, l + g * 1.6f, t + g, rr - g * 1.6f, t + hb * 0.48f, hb * 0.2f);
            p.setColor(0xFF000000);
            p.setShader(new LinearGradient(0, t + g, 0, t + hb * 0.48f, 0x59FFFFFF, 0x05FFFFFF, Shader.TileMode.CLAMP));
            c.drawPath(aux, p);
            p.setShader(null);
        }
        c.restoreToCount(s);
        // Ao apertar, escurece o botão inteiro, com a base.
        redondo(aux, l, t, rr, r.bottom, raioBotao(h));
        forma.op(aux, Path.Op.UNION);
    }

    /** Reflexos inclinados do cristal. */
    private void reflexos(Canvas c, float x, float t, float b, float h) {
        poligono(c, 0x1FFFFFFF, x, t, x + h * 0.45f, t, x + h * 0.1f, b, x - h * 0.35f, b);
        poligono(c, 0x14FFFFFF, x + h * 0.6f, t, x + h * 0.75f, t, x + h * 0.4f, b, x + h * 0.25f, b);
    }

    /** Pílula de esmeralda em moldura dourada, com folhas nas pontas. */
    private void botaoBosque(Canvas c, int variante) {
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, h = altura();
        float m = Math.max(2 * d, h * 0.06f);
        float raio = h * 0.42f;
        int[] ouro = variante == CINZA ? new int[]{0xFFC2BBAE, 0xFF68604F} : new int[]{0xFFF4DB98, 0xFF80591D};
        int[] corpo = variante == CINZA ? new int[]{0xFF80796B, 0xFF4F493D}
                : variante == OURO ? new int[]{0xFFD9AE3F, 0xFF8E6516} : new int[]{0xFF3FA863, 0xFF115030};
        redondo(forma, l, t, rr, b, raio);
        cheio(c, forma, ouro[0], ouro[1], t, b);
        redondo(forma, l + m * 0.8f, t + m * 0.8f, rr - m * 0.8f, b - m * 0.8f, raio - m * 0.8f);
        cor(c, forma, variante == NORMAL ? 0xFF072616 : 0xFF2B1D08);
        redondo(forma, l + m * 1.3f, t + m * 1.3f, rr - m * 1.3f, b - m * 1.3f, raio - m * 1.3f);
        cheio(c, forma, corpo[0], corpo[1], t, b);
        int s = c.save();
        c.clipPath(forma);
        linhaFade(c, l, t + m, rr, t + h * 0.3f, 0x40FFFFFF, 0x00FFFFFF, false);
        linhaFade(c, l, b - h * 0.3f, rr, b - m, 0x00000000, 0x4D000000, false);
        if (largura() > h * 2.2f) {
            int escura = variante == CINZA ? 0x4D26221A : variante == OURO ? 0x59593A08 : 0x80072F1A;
            int nervo = variante == NORMAL ? 0x407BE09A : 0x33FFFFFF;
            for (int lado = -1; lado <= 1; lado += 2) {
                float x = lado < 0 ? l + m * 1.3f : rr - m * 1.3f;
                float base = lado < 0 ? 0 : 180;
                folha(c, x, r.centerY(), h * 0.62f, base, escura, nervo);
                folha(c, x, r.centerY(), h * 0.52f, base - 42 * lado, escura, nervo);
                folha(c, x, r.centerY(), h * 0.52f, base + 42 * lado, escura, nervo);
            }
        }
        c.restoreToCount(s);
    }

    // ---------- Linhas, abas e cápsulas ----------

    private void contorno(Path destino, float m, float canto) {
        float l = r.left + m, t = r.top + m, rr = r.right - m, b = r.bottom - m;
        if (estilo == FORJA) chanfro(destino, l, t, rr, b, canto);
        else if (estilo == ARCANO) concavo(destino, l, t, rr, b, canto * 0.8f);
        else redondo(destino, l, t, rr, b, canto * 1.2f);
    }

    private void opcao(Canvas c) {
        contorno(forma, 0.7f * d, 7 * d);
        int realce = estilo == FORJA ? 0xE8A95C : estilo == ARCANO ? tom(0x8FE6FF, 0xF2C14E) : 0xB9D65C;
        int borda = estilo == FORJA ? 0xC08A55 : estilo == ARCANO ? tom(0x9C82F0, 0x6E9CC6) : 0xB98E55;
        if (pressionado) cor(c, forma, 0x59000000 | realce);
        else if (selecionado) cheio(c, forma, 0x4D000000 | realce, 0x1F000000 | realce, r.top, r.bottom);
        else cor(c, forma, estilo == ARCANO ? tom(0x47080218, 0x47060E18) : 0x4D0C0705);
        tracoCor(c, forma, 1.2f * d, (selecionado || pressionado ? 0xE6000000 : 0x73000000) | borda);
        if (selecionado) tracoCor(c, forma, 1.2f * d, 0xCC000000 | realce);
    }

    private void abas(Canvas c) {
        contorno(forma, 0, 11 * d);
        if (estilo == FORJA) {
            cheio(c, forma, 0xFF2B2624, 0xFF171413, r.top, r.bottom);
            textura(c, forma, 200);
            contorno(forma, d, 11 * d);
            traco(c, forma, 2 * d, 0xFFD39F67, 0xFF69421F, r.top, r.bottom);
        } else if (estilo == ARCANO) {
            cheio(c, forma, tom(0xF2221343, 0xF2223850), tom(0xF2100722, 0xF20E1A27), r.top, r.bottom);
            contorno(forma, d, 11 * d);
            traco(c, forma, 1.6f * d, tom(0xFFA98BFF, 0xFF7FADD8), tom(0xFF5637A8, 0xFF34587D), r.top, r.bottom);
        } else {
            cheio(c, forma, 0xFF3B2919, 0xFF22160D, r.top, r.bottom);
            int s = c.save();
            c.clipPath(forma);
            tabuas(c, r.left, r.top, r.right, r.bottom, altura(), 0x40140A04, 0x14FFE3B0);
            c.restoreToCount(s);
            contorno(forma, 1.4f * d, 11 * d);
            traco(c, forma, 2.8f * d, 0xFF9A7141, 0xFF5E4122, r.top, r.bottom);
        }
    }

    private void abaAtiva(Canvas c) {
        contorno(forma, d, 9 * d);
        float t = r.top, b = r.bottom;
        if (estilo == FORJA) {
            cheio(c, forma, 0xFF93292A, 0xFF501014, t, b);
            textura(c, forma, 130);
            traco(c, forma, 1.4f * d, 0xFFF0BE84, 0xFF7E4E24, t, b);
        } else if (estilo == ARCANO) {
            cheio(c, forma, tom(0xFF6E3BC8, 0xFF4A759F), tom(0xFF3A1A82, 0xFF29476A), t, b);
            traco(c, forma, 1.4f * d, tom(0xFFC9F6FF, 0xFFFFE08A), tom(0xFF6FA9E8, 0xFFB98B2C), t, b);
        } else {
            cheio(c, forma, 0xFF2F7F4C, 0xFF144329, t, b);
            traco(c, forma, 1.6f * d, 0xFFEBD08A, 0xFF7D5B22, t, b);
        }
    }

    /** Mostrador de moedas da barra do topo. No Arcano azul há opções lisas, com os cantos do botão. */
    private void moedas(Canvas c) {
        if (!azul || moedas == EstiloUI.MOEDAS_CRISTAL) {
            capsula(c);
            return;
        }
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, h = altura();
        if (moedas == EstiloUI.MOEDAS_PLACA) {
            // Placa em relevo, como o botão arredondado, em azul.
            float raio = h * 0.27f;
            redondo(forma, l, t, rr, b, raio);
            cor(c, forma, 0xFF12263B);
            b -= h * 0.07f;
            redondo(forma, l, t, rr, b, raio);
            cheio(c, forma, 0xFF5A90C4, 0xFF2B527C, t, b);
            int s = c.save();
            c.clipPath(forma);
            linhaFade(c, l, t, rr, t + h * 0.46f, 0x33FFFFFF, 0x0AFFFFFF, false);
            reflexos(c, l + (rr - l) * 0.45f, t, b, h);
            c.restoreToCount(s);
            return;
        }
        // Encaixe escuro afundado na barra; na moeda saltada ele é mais baixo e começa atrás dela.
        boolean saltado = moedas == EstiloUI.MOEDAS_SALTADO;
        float folga = h * (saltado ? 0.16f : 0.06f);
        t += folga;
        b -= folga;
        if (saltado) l += h * 0.4f;
        redondo(forma, l, t, rr, b, (b - t) * (saltado ? 0.32f : 0.29f));
        cheio(c, forma, 0xFF081019, 0xFF15273A, t, b);
        int s = c.save();
        c.clipPath(forma);
        linhaFade(c, l, t, rr, t + h * 0.22f, 0x80000000, 0, false);
        c.restoreToCount(s);
        traco(c, forma, d, 0x40000000, 0x4D9CC8EE, t, b);
    }

    /** Cápsula das moedas e do botão de XP. */
    private void capsula(Canvas c) {
        float h = altura();
        float t = r.top, b = r.bottom;
        if (estilo == FORJA) chanfro(forma, r.left + d, t + d, r.right - d, b - d, h * 0.28f);
        else if (estilo == ARCANO) bico(forma, r.left + d, t + d, r.right - d, b - d, h * 0.3f);
        else redondo(forma, r.left + d, t + d, r.right - d, b - d, h * 0.45f);
        int[] corpo = estilo == FORJA ? new int[]{0xE6191513, 0xE62C2522}
                : estilo == ARCANO ? new int[]{tom(0xE6120828, 0xE60A1420), tom(0xE62A1850, 0xE6213A54)} : new int[]{0xE6190F08, 0xE6332114};
        cheio(c, forma, corpo[0], corpo[1], t, b);
        bordaMetal(c, 2 * d);
        if (pressionado) cor(c, forma, 0x26FFFFFF);
    }

    /** Contorno padrão do estilo na forma atual. */
    private void bordaMetal(Canvas c, float espessura) {
        if (estilo == FORJA) traco(c, forma, espessura, 0xFFE9B983, 0xFF6E451F, r.top, r.bottom);
        else if (estilo == ARCANO) traco(c, forma, espessura, tom(0xFFC7B0FF, 0xFFE9BE5C), tom(0xFF5F3FBC, 0xFF8A6424), r.top, r.bottom);
        else traco(c, forma, espessura, 0xFFE9CD8B, 0xFF76531F, r.top, r.bottom);
    }

    /** Botão redondo de ícone: octógono de bronze, disco com gemas ou medalhão de madeira com folhas. */
    private void medalha(Canvas c, boolean moldura, boolean forte) {
        float cx = r.centerX(), cy = r.centerY();
        float raio = Math.min(largura(), altura()) / 2;
        float t = cy - raio, b = cy + raio;
        float m = moldura ? Math.max(1.6f * d, raio * (forte ? 0.1f : 0.075f)) : d;
        if (estilo == FORJA) {
            octogono(forma, cx, cy, raio);
            cheio(c, forma, forte ? 0xFFFFD9A3 : 0xFFE2B07A, 0xFF69421F, t, b);
            octogono(forma, cx, cy, raio - m);
            cor(c, forma, 0xFF120E0C);
            octogono(forma, cx, cy, raio - m * 1.6f);
            cheio(c, forma, forte ? 0xFF6E1B1D : 0xFF453D38, forte ? 0xFF2D0A0C : 0xFF211D1B, t, b);
            textura(c, forma, 200);
        } else if (estilo == ARCANO) {
            float disco = moldura ? raio * 0.93f : raio;
            circulo(c, cx, cy, disco, forte ? tom(0xFFD5F8FF, 0xFFFFE9A8) : tom(0xFFC7B0FF, 0xFFE9BE5C), forte ? tom(0xFF4C8FD0, 0xFFB98B2C) : tom(0xFF5F3FBC, 0xFF8A6424));
            circulo(c, cx, cy, disco - m, tom(0xFF4A2C86, 0xFF2C4A68), tom(0xFF170A30, 0xFF0D1926));
            if (moldura) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(0.8f * d);
                p.setColor(tom(0x59A9ECFF, 0x59FFD86B));
                c.drawCircle(cx, cy, disco - m * 2.1f, p);
                p.setStyle(Paint.Style.FILL);
                float g = raio * 0.13f;
                gema(c, cx, t + g, g);
                gema(c, cx, b - g, g);
                gema(c, cx - raio + g, cy, g);
                gema(c, cx + raio - g, cy, g);
            }
        } else {
            circulo(c, cx, cy, raio, forte ? 0xFFF6DD9A : 0xFFB98A50, forte ? 0xFF80591D : 0xFF5B3E20);
            circulo(c, cx, cy, raio - m, 0xFF1A0F07, 0xFF1A0F07);
            circulo(c, cx, cy, raio - m * 1.6f, forte ? 0xFF2F7F4C : 0xFF4B3422, forte ? 0xFF0F3520 : 0xFF241810);
            if (moldura) {
                float x = cx + raio * 0.62f, y = cy + raio * 0.72f;
                folha(c, x, y, raio * 0.62f, -160, 0xFF3E8A4A, 0xFF8FCF7E);
                folha(c, x, y, raio * 0.62f, -60, 0xFF57A652, 0xFFB3E39A);
            }
        }
        if (pressionado) {
            p.setColor(0x33FFFFFF);
            c.drawCircle(cx, cy, raio - m, p);
        }
    }

    private void marcador(Canvas c, boolean ativo) {
        float cx = r.centerX(), cy = r.centerY(), u = Math.min(largura(), altura()) / 16f;
        if (estilo == FORJA) {
            octogono(forma, cx, cy, 5.6f * u);
            cheio(c, forma, ativo ? 0xFFFFDDB0 : 0xFF6C6058, ativo ? 0xFFB06E2E : 0xFF3A322D, cy - 6 * u, cy + 6 * u);
            octogono(forma, cx, cy, 3.4f * u);
            cor(c, forma, ativo ? 0xFFB12C2C : 0xFF1B1716);
        } else if (estilo == ARCANO) {
            if (ativo) {
                losango(c, cx, cy, 8 * u, tom(0x408FE6FF, 0x40FFD45E));
                gema(c, cx, cy, 6 * u);
            } else {
                losango(c, cx, cy, 5.6f * u, tom(0xFF8D78CC, 0xFF8FA6BB));
                losango(c, cx, cy, 4 * u, tom(0xFF1A0E35, 0xFF142333));
            }
        } else {
            folha(c, cx - 5 * u, cy + 5 * u, 15 * u, -45, ativo ? 0xFFA9CE52 : 0xFF5F5136, ativo ? 0xFFEFF9BE : 0xFF8F7C55);
        }
    }

    private void trilho(Canvas c, boolean cheio) {
        float m = cheio ? 0 : 0.7f * d;
        redondo(forma, r.left + m, r.top + m, r.right - m, r.bottom - m, altura() / (estilo == FORJA ? 6 : 2));
        if (cheio) {
            int[] cores = estilo == FORJA ? new int[]{0xFFFFB45E, 0xFFC4521F}
                    : estilo == ARCANO ? new int[]{tom(0xFFA8F1FF, 0xFF9FE3FF), tom(0xFF5A8CF0, 0xFF4FA8FF)} : new int[]{0xFFC9E86B, 0xFF4F9A3F};
            cheio(c, forma, cores[0], cores[1], r.top, r.bottom);
        } else {
            cor(c, forma, 0xE6080504);
            bordaMetal(c, 1.4f * d);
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
        if (estilo == FORJA) {
            cheio(c, forma, 0xFF423A36, 0xFF1C1817, t, b);
            textura(c, forma, 255);
            blocos(c, l, t, rr, b, altura() / 2f, 0x4D000000, 0x14FFE8D0);
        } else if (estilo == ARCANO) {
            cheio(c, forma, tom(0xFF3A2268, 0xFF2A4663), tom(0xFF150A2C, 0xFF0F1C2B), t, b);
            radial(c, r.centerX(), t, largura() * 0.55f, tom(0x4D9B5CFF, 0x4D4E9AD8), 0);
            estrelas(c, 26, 3);
        } else {
            cheio(c, forma, 0xFF54392A, 0xFF2B1C12, t, b);
            tabuas(c, l, t, rr, b, altura() / 2f, 0x59140A04, 0x1AFFE3B0);
        }
        int sombra = linhaEmCima ? 0x4D000000 : 0x59000000;
        if (linhaEmCima) linhaFade(c, l, t + e, rr, t + e + 5 * d, sombra, 0, false);
        else linhaFade(c, l, y - 5 * d, rr, y, 0, sombra, false);
        forma.reset();
        forma.addRect(l, y, rr, y + e, Path.Direction.CW);
        if (estilo == FORJA) cheio(c, forma, 0xFFECBC85, 0xFF6E451F, y, y + e);
        else if (estilo == ARCANO) {
            p.setColor(0xFF000000);
            p.setShader(new LinearGradient(l, 0, rr, 0, new int[]{tom(0xFF5B3BB8, 0xFF8A6424), tom(0xFFB4F4FF, 0xFFFFD86B), tom(0xFF5B3BB8, 0xFF8A6424)}, null,
                    Shader.TileMode.CLAMP));
            c.drawRect(l, y + d * 0.5f, rr, y + e - d * 0.5f, p);
            p.setShader(null);
        } else cheio(c, forma, 0xFFB98A50, 0xFF4A3119, y, y + e);
        if (estilo == EstiloUI.BOSQUE && !linhaEmCima) {
            // Folhas pousadas na moldura.
            Random sorte = new Random(11);
            for (float x = l + 10 * d; x < rr; x += 44 * d) {
                float dx = x + sorte.nextInt(16) * d;
                folha(c, dx, b - e * 0.4f, 13 * d, -28, 0xFF3E8A4A, 0xFF86C878);
                folha(c, dx, b - e * 0.4f, 11 * d, -150, 0xFF57A652, 0xFFA6DB90);
            }
        }
    }

    /** Fundo da mão, embaixo da barra da partida. */
    private void bandeja(Canvas c) {
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        if (estilo == FORJA) {
            cheio(c, forma, 0xFF292422, 0xFF0F0D0C, r.top, r.bottom);
            textura(c, forma, 255);
        } else if (estilo == ARCANO) {
            cheio(c, forma, tom(0xFF22133F, 0xFF1B2F44), tom(0xFF090414, 0xFF080F18), r.top, r.bottom);
            estrelas(c, 40, 5);
        } else {
            cheio(c, forma, 0xFF35241A, 0xFF150D07, r.top, r.bottom);
            tabuas(c, r.left, r.top, r.right, r.bottom, 40 * d, 0x59100803, 0x12FFE3B0);
        }
    }

    // ---------- Fundo do menu ----------

    /** Fundo das telas do menu. A imagem fica de cabeça para baixo no layout, então desenha invertido. */
    private void fundo(Canvas c) {
        c.rotate(180, r.centerX(), r.centerY());
        float l = r.left, t = r.top, rr = r.right, b = r.bottom, w = largura(), h = altura();
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        if (estilo == FORJA) {
            cheio(c, forma, 0xFF2A2422, 0xFF120F0E, t, b);
            textura(c, forma, 255);
            blocos(c, l, t, rr, b, 74 * d, 0x66000000, 0x0DFFE8D0);
            radial(c, r.centerX(), b, w * 0.95f, 0x59C2451C, 0);
            radial(c, r.centerX(), t + h * 0.4f, w * 0.8f, 0x1FFFB066, 0);
        } else if (estilo == ARCANO) {
            cheio(c, forma, tom(0xFF150A30, 0xFF06223C), tom(0xFF07031A, 0xFF020A14), t, b);
            radial(c, l + w * 0.15f, t + h * 0.25f, w * 0.85f, tom(0x5C6A2BD9, 0x5C0F5C9C), 0);
            radial(c, l + w * 0.95f, t + h * 0.7f, w * 0.8f, tom(0x4D1F6FC4, 0x4D1B4F86), 0);
            estrelas(c, 110, 9);
            // Círculo mágico apagado atrás das cartas.
            float cx = r.centerX(), cy = t + h * 0.45f, raio = w * 0.62f;
            p.setStyle(Paint.Style.STROKE);
            p.setColor(tom(0x24B79BFF, 0x24FFD86B));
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
                losango(c, cx + (float) Math.cos(a) * raio * 0.93f, cy + (float) Math.sin(a) * raio * 0.93f, 4 * d, tom(0x33B4F0FF, 0x33FFE08A));
            }
        } else {
            cheio(c, forma, 0xFF1E3A29, 0xFF0A140D, t, b);
            radial(c, r.centerX(), t + h * 0.22f, w * 0.95f, 0x4DA9D36A, 0);
            Random sorte = new Random(21);
            // Troncos em três distâncias, do mais claro (longe) ao mais escuro (perto).
            int[] tons = {0x66294C36, 0xB3182F21, 0xFF0C1910};
            for (int camada = 0; camada < 3; camada++) {
                float larguraTronco = (14 + camada * 16) * d;
                int quantos = 6 - camada * 2;
                for (int i = 0; i < quantos; i++) {
                    float x = l + w * (i + 0.15f + sorte.nextFloat() * 0.7f) / quantos;
                    if (camada == 2) x = i == 0 ? l + 2 * d : rr - 2 * d;
                    tronco(c, x, t, b, larguraTronco, tons[camada]);
                }
            }
            // Copa em cima e mato embaixo.
            for (int i = 0; i < 46; i++) {
                folha(c, l + sorte.nextFloat() * w, t + sorte.nextFloat() * h * 0.1f, (34 + sorte.nextInt(30)) * d,
                        30 + sorte.nextInt(120), i % 3 == 0 ? 0xFF1D3D28 : 0xFF11271A, 0);
            }
            for (int i = 0; i < 46; i++) {
                folha(c, l + sorte.nextFloat() * w, b, (40 + sorte.nextInt(60)) * d,
                        -130 + sorte.nextInt(80), i % 3 == 0 ? 0xFF1A3624 : 0xFF0E2016, 0);
            }
            // Vaga-lumes.
            for (int i = 0; i < 18; i++) {
                float x = l + sorte.nextFloat() * w, y = t + h * (0.3f + sorte.nextFloat() * 0.6f);
                radial(c, x, y, 7 * d, 0x66E4F58A, 0);
                p.setColor(0xCCF4FFC0);
                c.drawCircle(x, y, 1.2f * d, p);
            }
        }
    }

    private void tronco(Canvas c, float x, float t, float b, float largura, int tom) {
        aux.reset();
        float m = largura / 2;
        aux.moveTo(x - m, t);
        aux.cubicTo(x - m * 0.7f, t + (b - t) * 0.4f, x - m * 0.9f, t + (b - t) * 0.7f, x - m * 1.8f, b);
        aux.lineTo(x + m * 1.8f, b);
        aux.cubicTo(x + m * 0.9f, t + (b - t) * 0.7f, x + m * 0.7f, t + (b - t) * 0.4f, x + m, t);
        aux.close();
        cor(c, aux, tom);
    }

    // ---------- Passar turno ----------

    private void turno(Canvas c) {
        medalha(c, true, true);
        float cx = r.centerX(), cy = r.centerY(), u = Math.min(largura(), altura()) / 100f;
        int claro = estilo == FORJA ? 0xFFFFE9CC : estilo == ARCANO ? tom(0xFFE6FBFF, 0xFFFFF6DA) : 0xFFF9F3D8;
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

    /** Chapa de bronze que acompanha o canto cortado do painel, com um rebite. */
    private void chapaCanto(Canvas c, float x, float y, int sx, int sy) {
        float a = 12 * d, e = 9 * d;
        aux.reset();
        aux.moveTo(x + sx * a, y);
        aux.lineTo(x + sx * (a + e), y);
        aux.lineTo(x, y + sy * (a + e));
        aux.lineTo(x, y + sy * a);
        aux.close();
        cheio(c, aux, 0xFFDDA668, 0xFF7A4C22, Math.min(y, y + sy * (a + e)), Math.max(y, y + sy * (a + e)));
        tracoCor(c, aux, 0.8f * d, 0x99000000);
        float rx = x + sx * (a + e / 2) / 2, ry = y + sy * (a + e / 2) / 2;
        p.setColor(0x80000000);
        c.drawCircle(rx, ry + 0.6f * d, 2.4f * d, p);
        circulo(c, rx, ry, 2f * d, 0xFFFFE2B8, 0xFF8D5A2A);
    }

    private void gema(Canvas c, float x, float y, float raio) {
        losango(c, x, y, raio * 1.25f, tom(0xFF1A0B36, 0xFF101C2A));
        poligono(c, tom(0xFFD9FBFF, 0xFFFFF6D0), x, y - raio, x, y, x - raio, y, x - raio, y);
        poligono(c, tom(0xFF8FE6FF, 0xFFFFDF7E), x, y - raio, x + raio, y, x, y, x, y);
        poligono(c, tom(0xFF5AB2E8, 0xFFE9AE3A), x, y + raio, x - raio, y, x, y, x, y);
        poligono(c, tom(0xFF2F78C4, 0xFFB0741A), x, y + raio, x + raio, y, x, y, x, y);
    }

    /** Três folhas saindo do canto do painel. */
    private void ramo(Canvas c, float x, float y, int sx, int sy) {
        float base = (float) Math.toDegrees(Math.atan2(sy, sx));
        folha(c, x, y, 20 * d, base - 38, 0xFF2F6E3B, 0xFF6FB165);
        folha(c, x, y, 20 * d, base + 38, 0xFF2F6E3B, 0xFF6FB165);
        folha(c, x, y, 24 * d, base, 0xFF4E9B4C, 0xFFA8DB8E);
    }

    /** Folha com a base em (x, y) apontando para o ângulo (graus). */
    private void folha(Canvas c, float x, float y, float tamanho, float angulo, int tom, int nervura) {
        int s = c.save();
        c.translate(x, y);
        c.rotate(angulo);
        aux.reset();
        aux.moveTo(0, 0);
        aux.cubicTo(tamanho * 0.25f, -tamanho * 0.34f, tamanho * 0.65f, -tamanho * 0.3f, tamanho, 0);
        aux.cubicTo(tamanho * 0.65f, tamanho * 0.3f, tamanho * 0.25f, tamanho * 0.34f, 0, 0);
        aux.close();
        cor(c, aux, tom);
        if (nervura != 0) {
            p.setColor(nervura);
            p.setStrokeWidth(Math.max(0.6f * d, tamanho * 0.035f));
            c.drawLine(tamanho * 0.08f, 0, tamanho * 0.86f, 0, p);
            for (float f = 0.3f; f < 0.7f; f += 0.18f) {
                c.drawLine(tamanho * f, 0, tamanho * (f + 0.13f), -tamanho * 0.14f, p);
                c.drawLine(tamanho * f, 0, tamanho * (f + 0.13f), tamanho * 0.14f, p);
            }
        }
        c.restoreToCount(s);
    }

    /** Tábuas deitadas com veios ondulados. */
    private void tabuas(Canvas c, float l, float t, float rr, float b, float alturaTabua, int escura, int clara) {
        Random sorte = new Random(3);
        p.setStyle(Paint.Style.STROKE);
        for (float y = t; y < b; y += alturaTabua) {
            for (int i = 1; i <= 4; i++) {
                float base = y + alturaTabua * (i / 5f + (sorte.nextFloat() - 0.5f) * 0.1f);
                float onda = alturaTabua * (0.02f + sorte.nextFloat() * 0.07f);
                float passo = (90 + sorte.nextInt(70)) * d;
                aux.reset();
                aux.moveTo(l, base);
                int sinal = sorte.nextBoolean() ? 1 : -1;
                for (float x = l; x < rr; x += passo, sinal = -sinal) {
                    aux.quadTo(x + passo / 2, base + sinal * onda * 2, x + passo, base);
                }
                p.setColor(i % 2 == 0 ? clara : escura);
                p.setStrokeWidth((0.8f + sorte.nextFloat()) * d);
                c.drawPath(aux, p);
            }
            if (y > t) {
                p.setStrokeWidth(1.6f * d);
                p.setColor(0x80100703);
                c.drawLine(l, y, rr, y, p);
                p.setStrokeWidth(0.8f * d);
                p.setColor(0x1FFFE3B0);
                c.drawLine(l, y + 1.3f * d, rr, y + 1.3f * d, p);
            }
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** Juntas de blocos de pedra. */
    private void blocos(Canvas c, float l, float t, float rr, float b, float lado, int escura, int clara) {
        int linha = 0;
        for (float y = t; y < b; y += lado, linha++) {
            p.setColor(escura);
            c.drawRect(l, y - 0.8f * d, rr, y + 0.8f * d, p);
            p.setColor(clara);
            c.drawRect(l, y + 0.8f * d, rr, y + 1.8f * d, p);
            float bloco = lado * 1.9f;
            for (float x = l + (linha % 2 == 0 ? bloco * 0.55f : bloco * 0.05f); x < rr; x += bloco) {
                p.setColor(escura);
                c.drawRect(x - 0.8f * d, y, x + 0.8f * d, Math.min(b, y + lado), p);
                p.setColor(clara);
                c.drawRect(x + 0.8f * d, y + d, x + 1.8f * d, Math.min(b, y + lado), p);
            }
        }
    }

    private void estrelas(Canvas c, int quantas, long semente) {
        Random sorte = new Random(semente);
        for (int i = 0; i < quantas; i++) {
            p.setColor(Color.argb(50 + sorte.nextInt(130), 214, 206, 255));
            c.drawCircle(r.left + sorte.nextFloat() * largura(), r.top + sorte.nextFloat() * altura(),
                    (0.4f + sorte.nextFloat() * 0.9f) * d, p);
        }
    }

    // ===================== Formas e tintas =====================

    private float largura() {
        return r.width();
    }

    private float altura() {
        return r.height();
    }

    private static void chanfro(Path f, float l, float t, float rr, float b, float corte) {
        float k = Math.max(0, Math.min(corte, Math.min(rr - l, b - t) / 2));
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

    private static void octogono(Path f, float cx, float cy, float raio) {
        chanfro(f, cx - raio, cy - raio, cx + raio, cy + raio, raio * 0.586f);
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

    private void linhaFade(Canvas c, float l, float t, float rr, float b, int de, int ate, boolean horizontal) {
        p.setColor(0xFF000000);
        p.setShader(horizontal ? new LinearGradient(l, 0, rr, 0, de, ate, Shader.TileMode.CLAMP)
                : new LinearGradient(0, t, 0, b, de, ate, Shader.TileMode.CLAMP));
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

    /** Grão de pedra por cima da forma. */
    private void textura(Canvas c, Path f, int forca) {
        p.setColor(Color.argb(forca, 0, 0, 0));
        p.setShader(new BitmapShader(grao(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        c.drawPath(f, p);
        p.setShader(null);
        p.setColor(0xFF000000);
    }

    private static synchronized Bitmap grao() {
        if (grao != null) return grao;
        int n = 192;
        int[] pixels = new int[n * n];
        Random sorte = new Random(42);
        // Manchas largas + pontinhos, repetindo sem emenda.
        float[] manchas = new float[n * n];
        for (int i = 0; i < 90; i++) {
            int cx = sorte.nextInt(n), cy = sorte.nextInt(n), raio = 6 + sorte.nextInt(20);
            float forca = (sorte.nextFloat() - 0.5f) * 0.9f;
            for (int y = -raio; y <= raio; y++) {
                for (int x = -raio; x <= raio; x++) {
                    float dist = (float) Math.sqrt(x * x + y * y) / raio;
                    if (dist >= 1) continue;
                    manchas[Math.floorMod(cy + y, n) * n + Math.floorMod(cx + x, n)] += forca * (1 - dist);
                }
            }
        }
        for (int i = 0; i < pixels.length; i++) {
            float v = manchas[i] * 26 + (sorte.nextFloat() - 0.5f) * 26;
            int a = Math.min(60, Math.round(Math.abs(v)));
            pixels[i] = v < 0 ? Color.argb(a, 0, 0, 0) : Color.argb(a / 2, 255, 236, 214);
        }
        grao = Bitmap.createBitmap(pixels, n, n, Bitmap.Config.ARGB_8888);
        return grao;
    }
}
