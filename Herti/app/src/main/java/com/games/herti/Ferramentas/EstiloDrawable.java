package com.games.herti.Ferramentas;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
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

import com.games.herti.R;

import org.xmlpull.v1.XmlPullParser;


/**
 * Peças da interface (painéis, botões, abas, barras e fundos), todas desenhadas em código: placas
 * azul-ardósia de cantos arredondados com fio fino, bandeira do talento, medalhões de aro dourado
 * e botões laranja arredondados. A peça vem do XML
 * ({@code <drawable class="...EstiloDrawable" peca="..." />}).
 */
public class EstiloDrawable extends Drawable {
    private static final int NORMAL = 0;
    private static final int OURO = 1;
    private static final int CINZA = 2;
    private static final int AZUL = 3;

    // Opções em avaliação para o menu (0 = visual atual, 1 a 3 = novas).
    public static int fundoMenu = 0;
    public static int jogarMenu = 0;
    public static int navMenu = 0;

    private static final int BORDA = 0xFF3F5A75;
    private static final int FUNDO = 0xFF0E1E2B;
    private static final int OURO_FIO = 0xFFD9A441;
    private static final int OURO_VIVO = 0xFFFFD36B;
    /** Cantos dos cards das fases, em dp. */
    static final float RAIO_FASE = 14;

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
            case "medalha_nav":
            case "medalha_talento":
            case "medalha_roxa":
            case "selo":
            case "selo_apagado":
            case "circulo":
            case "turno":
            case "desistir":
            case "brasao":
                outline.setOval(b);
                break;
            case "bandeira":
                return; // o contorno não é convexo: a sombra é desenhada
            case "moldura":
            case "moldura_ativa":
            case "moldura_apagada":
                outline.setRoundRect(b, RAIO_FASE * d);
                break;
            case "nav_topo":
                if (navMenu == 3) return; // borda recortada: a sombra é desenhada
                outline.setRect(b);
                break;
            case "botao":
            case "botao_ouro":
            case "botao_cinza":
            case "botao_azul":
            case "jogar":
                outline.setRoundRect(b, raioBotao(b.height()));
                break;
            case "moedas":
                int folga = Math.round(b.height() * 0.13f);
                outline.setRoundRect(b.left, b.top + folga, b.right, b.bottom - folga, b.height() / 2f - folga);
                break;
            default:
                outline.setRoundRect(b, 8 * d);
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
            case "bandeira": bandeira(c); break;
            case "moldura": moldura(c, 1.2f, 0x99FFD36B); break;
            case "moldura_ativa": moldura(c, 3, OURO_VIVO); break;
            case "moldura_apagada": moldura(c, 1.2f, 0xFF2C3E4C); break;
            case "oferta": oferta(c, false); break;
            case "oferta_ativa": oferta(c, true); break;
            case "cabecalho": cabecalho(c); break;
            case "filete": filete(c); break;
            case "opcao": opcao(c); break;
            case "abas": abas(c); break;
            case "aba_ativa": abaAtiva(c); break;
            case "circulo": disco(c, FUNDO, FUNDO, 1.5f * d, OURO_FIO); break;
            case "medalha": disco(c, FUNDO, FUNDO, 2 * d, OURO_FIO); break;
            case "medalha_nav": discoNav(c); break;
            case "medalha_talento": aro(c, 0.09f); break;
            case "medalha_ativa": disco(c, 0xFF1E3346, FUNDO, 2.5f * d, OURO_VIVO); break;
            case "medalha_roxa": disco(c, 0xFFC04BFF, 0xFF4A0F9E, 2.5f * d, OURO_VIVO); break;
            case "selo": disco(c, 0xFFFFE7A3, 0xFFD99A2B, d, 0xFF8A5A1C); break;
            case "selo_apagado": disco(c, 0xFF4A5966, 0xFF2A3640, d, 0xFF6D7C88); break;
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
            case "brasao": aro(c, 0.085f); break;
            case "desistir": desistir(c); break;
            case "hud_barra": faixa(c); break;
            case "hud_bandeja": bandeja(c); break;
            default: painel(c); break;
        }
        c.restoreToCount(salvo);
    }

    // ---------- Painel ----------

    private void painel(Canvas c) {
        caixa(c, 8 * d, 0xFF24384C, 0xFF12202E, d, BORDA, BORDA);
        if (pressionado) escurecer(c, 0x1AFFFFFF);
    }

    /** Placa de cantos arredondados com um fio fino na borda. */
    private void caixa(Canvas c, float raio, int topo, int base, float e, int fioTopo, int fioBase) {
        redondo(forma, r.left, r.top, r.right, r.bottom, raio);
        cheio(c, forma, topo, base, r.top, r.bottom);
        redondo(aux, r.left + e / 2, r.top + e / 2, r.right - e / 2, r.bottom - e / 2, raio - e / 2);
        traco(c, aux, e, fioTopo, fioBase, r.top, r.bottom);
    }

    // ---------- Oferta da loja ----------

    private void oferta(Canvas c, boolean destaque) {
        if (destaque) caixa(c, 8 * d, 0x33F2C14E, 0x0DF2C14E, d, 0xB3F2C14E, 0xB3F2C14E);
        else caixa(c, 8 * d, 0x14FFFFFF, 0x14FFFFFF, d, 0x2EFFFFFF, 0x2EFFFFFF);
    }

    // ---------- Talento e fases ----------

    /** Bandeira do talento com os cantos e a ponta arredondados e o fio fino dos painéis. */
    private void bandeira(Canvas c) {
        float m = 1.5f * d, l = r.left + m, t = r.top + m, rr = r.right - m, b = r.bottom - 3 * m;
        float cx = r.centerX(), ponta = Math.min((b - t) * 0.15f, (rr - l) * 0.2f), ombro = b - ponta, k = 8 * d;
        for (int i = 0; i < 2; i++) {
            float g = i * 4.5f * d;
            float esq = l + g, topo = t + g, dir = rr - g, lado = ombro - g * 0.55f, base = b - g * 1.1f;
            float q = k - g * 0.5f, cintura = 11 * d, meio = (topo + lado) / 2;
            float subida = 12 * d * (base - lado) / (dir - cx);
            Path f = i == 0 ? forma : aux;
            f.reset();
            f.moveTo(esq + q, topo + d);
            f.cubicTo(esq + (dir - esq) * 0.25f, topo + 9 * d, dir - (dir - esq) * 0.25f, topo + 9 * d, dir - q, topo + d);
            f.quadTo(dir - d, topo - d, dir - d, topo + q);
            f.quadTo(dir - cintura, meio, dir, lado - q);
            f.quadTo(dir, lado, dir - q, lado + q * 0.4f);
            f.lineTo(cx + 12 * d, base - subida);
            f.quadTo(cx, base, cx - 12 * d, base - subida);
            f.lineTo(esq + q, lado + q * 0.4f);
            f.quadTo(esq, lado, esq, lado - q);
            f.quadTo(esq + cintura, meio, esq + d, topo + q);
            f.quadTo(esq + d, topo - d, esq + q, topo + d);
            f.close();
        }
        int s = c.save();
        c.translate(0, 3 * d);
        cor(c, forma, 0x59000000);
        c.restoreToCount(s);
        cheio(c, forma, 0xFF3D5B78, 0xFF1A2C3E, t, b);
        traco(c, forma, 2 * d, 0xFFFFD86B, 0xFFC08C32, t, b);
        traco(c, aux, 0.8f * d, 0x40FFD86B, 0x66FFD86B, t, b);
        float y = b - ponta * 0.12f;
        losango(c, cx, y - d, 5.5f * d, 0xFF12202E);
        losango(c, cx, y - d, 3.8f * d, 0xFFFFD86B);
    }

    /** Faixa de título, arredondada só em cima, dentro da borda do painel. */
    private void cabecalho(Canvas c) {
        float k = 7 * d;
        forma.reset();
        forma.addRoundRect(r, new float[]{k, k, k, k, 0, 0, 0, 0}, Path.Direction.CW);
        cheio(c, forma, 0xFF34506B, 0xFF2D4560, r.top, r.bottom);
    }

    /** Moldura da arte da fase; a arte é recortada nos mesmos cantos por {@link FaseView}. */
    private void moldura(Canvas c, float espessura, int tom) {
        float e = espessura * d;
        redondo(aux, r.left + e / 2, r.top + e / 2, r.right - e / 2, r.bottom - e / 2, RAIO_FASE * d - e / 2);
        tracoCor(c, aux, e, tom);
    }

    private void filete(Canvas c) {
        fioDourado(c, r.left, r.top, r.right, r.bottom, 0);
    }

    /** Fio dourado que some nas duas pontas. */
    private void fioDourado(Canvas c, float l, float t, float rr, float b, float raio) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(l, 0, rr, 0, new int[]{0x33F2C14E, 0xFFFFD45E, 0x33F2C14E}, null,
                Shader.TileMode.CLAMP));
        c.drawRoundRect(l, t, rr, b, raio, raio, p);
        p.setShader(null);
    }

    // ---------- Botões ----------

    /** Botão arredondado com contorno claro e brilho no topo; o Jogar é uma pílula com o brilho maior. */
    private void botao(Canvas c, int variante) {
        if (desativado && variante == NORMAL) variante = CINZA;
        boolean jogar = peca.equals("jogar");
        float raio = raioBotao(altura()), e = 1.5f * d;
        // Contorno de cima e de baixo, miolo de cima e de baixo.
        int[] k = variante == CINZA ? new int[]{0xFF93A8AB, 0xFF2A383B, 0xFF5D7276, 0xFF36474B}
                : variante == OURO ? new int[]{0xFFFBE7AE, 0xFF80591C, 0xFFD9B45A, 0xFF9A7029}
                : variante == AZUL ? new int[]{0xFF8FBCE6, 0xFF20395A, 0xFF4A759F, 0xFF29476A}
                : new int[]{0xFFFFC78A, 0xFFA4501C, 0xFFF3954A, 0xFFB4561F};
        redondo(aux, r.left + e, r.top + e, r.right - e, r.bottom - e, raio - e);
        redondo(forma, r.left, r.top, r.right, r.bottom, raio);
        cheio(c, forma, k[0], k[1], r.top, r.bottom);
        cheio(c, aux, k[2], k[3], r.top, r.bottom);
        if (pressionado) {
            escurecer(c, 0x33000000);
            return;
        }
        float x = (jogar ? 18 : 12) * d, y = r.top + (jogar ? 5 : 4) * d, h = jogar ? altura() * 0.42f : 9 * d;
        redondo(aux, r.left + x, y, r.right - x, y + h, Math.min(h / 2, (jogar ? 20 : 6) * d));
        cheio(c, aux, 0x4DFFFFFF, 0, y, y + h);
    }

    private float raioBotao(float altura) {
        return peca.equals("jogar") ? altura / 2 : Math.min(altura / 2, 15 * d);
    }

    /** Reflexos inclinados. */
    private void reflexos(Canvas c, float x, float t, float b, float h) {
        poligono(c, 0x1FFFFFFF, x, t, x + h * 0.45f, t, x + h * 0.1f, b, x - h * 0.35f, b);
        poligono(c, 0x14FFFFFF, x + h * 0.6f, t, x + h * 0.75f, t, x + h * 0.4f, b, x + h * 0.25f, b);
    }

    // ---------- Linhas, abas e cápsulas ----------

    private void opcao(Canvas c) {
        if (selecionado || pressionado) caixa(c, 6 * d, 0x40F2C14E, 0x1AF2C14E, d, 0xB3F2C14E, 0xB3F2C14E);
        else caixa(c, 6 * d, 0x0FFFFFFF, 0x0FFFFFFF, d, 0x2EFFFFFF, 0x2EFFFFFF);
    }

    private void abas(Canvas c) {
        caixa(c, 8 * d, 0xF224384C, 0xF212202E, d, BORDA, BORDA);
    }

    private void abaAtiva(Canvas c) {
        redondo(forma, r.left, r.top, r.right, r.bottom, 6 * d);
        cheio(c, forma, 0xFF3D5B78, 0xFF29405A, r.top, r.bottom);
        fioDourado(c, r.left + 10 * d, r.bottom - 3 * d, r.right - 10 * d, r.bottom, 1.5f * d);
    }

    /** Saldo na barra do topo: cápsula escura que termina atrás da moeda, que é maior que ela. */
    private void moedas(Canvas c) {
        float h = altura();
        r.set(r.left, r.top + h * 0.13f, r.right - h * 0.4f, r.bottom - h * 0.13f);
        caixa(c, r.height() / 2, 0xF20B1620, 0xF21B3044, 1.5f * d, 0x73FFF1D6, 0xA6F2C14E);
        r.set(getBounds());
    }

    /** Disco de ícone com um aro liso. */
    private void disco(Canvas c, int topo, int base, float aro, int tom) {
        float cx = r.centerX(), cy = r.centerY(), raio = Math.min(largura(), altura()) / 2;
        circulo(c, cx, cy, raio, tom, tom);
        circulo(c, cx, cy, raio - aro, topo, base);
        if (peca.equals("medalha_roxa")) raios(c, cx, cy, raio - aro);
        tocado(c, raio - aro);
    }

    /** Botões da barra do topo: disco translúcido com fio creme. */
    private void discoNav(Canvas c) {
        float raio = Math.min(largura(), altura()) / 2;
        circulo(c, r.centerX(), r.centerY(), raio, 0x66180A03, 0x66180A03);
        aux.reset();
        aux.addCircle(r.centerX(), r.centerY(), raio - 0.75f * d, Path.Direction.CW);
        tracoCor(c, aux, 1.5f * d, 0x59FFF1D6);
        tocado(c, raio);
    }

    private void tocado(Canvas c, float raio) {
        if (!pressionado) return;
        p.setColor(0x33FFFFFF);
        c.drawCircle(r.centerX(), r.centerY(), raio, p);
    }

    /** Medalhão da vida, do talento e dos botões da partida: aro dourado com quatro pontas arredondadas. */
    private void aro(Canvas c, float espessura) {
        float cx = r.centerX(), cy = r.centerY(), raio = Math.min(largura(), altura()) / 2, disco = raio * 0.92f;
        float m = raio * espessura;
        p.setPathEffect(new android.graphics.CornerPathEffect(raio * 0.07f));
        for (int i = 0; i < 4; i++) {
            int s = c.save();
            c.rotate(90 * i, cx, cy);
            float k = raio * 0.2f;
            poligono(c, i == 2 ? 0xFFC08C32 : 0xFFFFDF8C, cx, cy - raio, cx + k, cy - disco + m * 0.8f, cx,
                    cy - disco + m * 1.6f, cx - k, cy - disco + m * 0.8f);
            c.restoreToCount(s);
        }
        p.setPathEffect(null);
        circulo(c, cx, cy, disco, 0xFFFFE39A, 0xFFB57F2A);
        circulo(c, cx, cy, disco - m, 0xFF7A5418, 0xFFF2C14E);
        circulo(c, cx, cy, disco - m - 0.8f * d, 0xFF34506B, 0xFF0E1A26);
        tocado(c, disco - m);
    }

    /** Raios de luz saindo do centro do medalhão. */
    private void raios(Canvas c, float cx, float cy, float raio) {
        aux.reset();
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * i / 5, k = Math.PI / 20;
            aux.moveTo(cx, cy);
            aux.lineTo(cx + raio * (float) Math.cos(a - k), cy + raio * (float) Math.sin(a - k));
            aux.lineTo(cx + raio * (float) Math.cos(a + k), cy + raio * (float) Math.sin(a + k));
            aux.close();
        }
        cor(c, aux, 0x40FFD9FF);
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
            cheio(c, forma, 0xFFA9D4F5, 0xFF3F8FD0, r.top, r.bottom);
        } else {
            cor(c, forma, 0xE6080504);
            traco(c, forma, 1.4f * d, 0xFFE9BE5C, 0xFF8A6424, r.top, r.bottom);
        }
    }

    // ---------- Barras de ponta a ponta ----------

    /** Barra da partida, com o fio dourado em cima. */
    private void faixa(Canvas c) {
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        cheio(c, forma, 0xFF24384C, 0xFF12202E, r.top, r.bottom);
        fioDourado(c, r.left, r.top, r.right, r.top + 2 * d, 0);
    }

    /** Fundo da mão, embaixo da barra da partida. */
    private void bandeja(Canvas c) {
        forma.reset();
        forma.addRect(r, Path.Direction.CW);
        cheio(c, forma, 0xFF1B2F44, 0xFF080F18, r.top, r.bottom);
    }

    // ---------- Fundo do menu ----------

    /**
     * Fundo das telas do menu: a névoa azul original, com um brilho desfocado. No menu o
     * clarão da névoa fica embaixo (imagem sem giro); só a tela de carregamento gira o fundo 180 graus.
     */
    private void fundo(Canvas c) {
        if (fundoMenu == 0) nevoaAzul(c);
        c.rotate(180, r.centerX(), r.centerY());
        if (fundoMenu > 0) {
            fundoCena(c);
            return;
        }
        brilhoDesfocado(c);
    }

    /** Véu azul translúcido com dois brilhos desfocados: suaviza a névoa sem escondê-la. */
    private void brilhoDesfocado(Canvas c) {
        float l = r.left, t = r.top, w = largura(), h = altura();
        linhaFade(c, l, t, r.right, r.bottom, 0x6606223C, 0x66020A14);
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
            botao(c, NORMAL); // o mesmo laranja dos outros botões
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
        botao(c, NORMAL);
        r.set(tudo);
    }

    // ---------- Passar turno ----------

    private void turno(Canvas c) {
        aro(c, 0.085f);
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
        aro(c, 0.085f);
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
