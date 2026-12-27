package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.res.ResourcesCompat;

import com.games.herti.GameController.CartaBase;
import com.games.herti.GameController.HabilidadeUnidade;
import com.games.herti.R;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Próxima ação de um inimigo, desenhada por código logo abaixo da carta. Substitui os ícones acao_*.
 *
 * Ação nova não precisa de ícone: basta uma linha em {@link #ESTILOS} (rótulo, cor e glifo). Sem
 * glifo próprio ({@link Glifo#LETRA}), o círculo mostra a inicial do rótulo; sem linha nenhuma,
 * o rótulo sai do id da habilidade e a cor é neutra.
 *
 * O visual é escolhido em {@link #VARIANTE} (com ou sem texto, pílula, selo, medalhão...).
 * A view é filha do container da carta: acompanha escala, movimento e transparência dela.
 */
public class AcaoBotChip extends View {

    /** Formas desenhadas no círculo. {@link #LETRA} usa a inicial do rótulo. */
    public enum Glifo { ESPADA, ESCUDO, MAGIA, INVOCAR, CARTA, FOGO, CORACAO_PARTIDO, FLOCO, MANA_MAIS, LETRA }

    /** Visuais disponíveis. {@code temTexto} diz se o nome da ação aparece. */
    public enum Variante {
        /** A: pílula escura, glifo no círculo colorido, nome e valor. */
        PILULA_TEXTO("A", "Pílula com texto", true),
        /** B: a mesma pílula, só glifo e valor. */
        PILULA_NUMERO("B", "Pílula sem texto", false),
        /** C: pílula em dois tons: glifo no lado colorido, valor no lado escuro. */
        SEGMENTADA("C", "Pílula em dois tons", false),
        /** D: pílula cheia na cor da ação, glifo, nome e valor em branco. */
        SOLIDA("D", "Pílula colorida com texto", true),
        /** E: círculo grande com o glifo e o valor num selo no canto. */
        INTENCAO("E", "Ícone com selo do valor", false),
        /** F: medalhão redondo, glifo em cima e valor embaixo. */
        MEDALHAO("F", "Medalhão", false),
        /** G: sem fundo: glifo colorido, nome e valor flutuando com sombra. */
        FLUTUANTE("G", "Flutuante com texto", true),
        /** H: glifo no círculo, valor grande com o nome pequeno embaixo. */
        EMPILHADA("H", "Valor com nome embaixo", true);

        public final String letra;
        public final String nome;
        public final boolean temTexto;

        Variante(String letra, String nome, boolean temTexto) {
            this.letra = letra;
            this.nome = nome;
            this.temTexto = temTexto;
        }
    }

    /** Visual usado na partida (B, escolhido em 19/12/2026). */
    public static Variante VARIANTE = Variante.PILULA_NUMERO;

    /**
     * Como uma ação aparece. {@code mostraValor} false esconde o número (ex.: invocar).
     * {@code passiva}: ação que vale enquanto está à mostra (ações próprias dos minions): nunca
     * mostra número nem fica apagada.
     */
    public static final class Estilo {
        final String chaveRotulo;
        final int cor;
        final Glifo glifo;
        final boolean mostraValor;
        final boolean passiva;

        Estilo(String chaveRotulo, int cor, Glifo glifo, boolean mostraValor) {
            this(chaveRotulo, cor, glifo, mostraValor, false);
        }

        Estilo(String chaveRotulo, int cor, Glifo glifo, boolean mostraValor, boolean passiva) {
            this.chaveRotulo = chaveRotulo;
            this.cor = cor;
            this.glifo = glifo;
            this.mostraValor = mostraValor;
            this.passiva = passiva;
        }
    }

    // ===================== Tabela de ações (uma linha por ação) =====================

    private static final Map<HabilidadeUnidade, Estilo> ESTILOS = new EnumMap<>(HabilidadeUnidade.class);

    static {
        registrar(HabilidadeUnidade.ATAQUE, Textos.ACAO_BOT_ATAQUE, 0xFFE5544B, Glifo.ESPADA, true);
        registrar(HabilidadeUnidade.DEFESA, Textos.ACAO_BOT_DEFESA, 0xFF4C9BE8, Glifo.ESCUDO, true);
        registrar(HabilidadeUnidade.MAGIA, Textos.ACAO_BOT_MAGIA, 0xFFA066F0, Glifo.MAGIA, true);
        registrar(HabilidadeUnidade.GERAR_BOT, Textos.ACAO_BOT_INVOCAR, 0xFFF0A23C, Glifo.INVOCAR, false);
        registrar(HabilidadeUnidade.DROP_CARTA, Textos.ACAO_BOT_DROP_CARTA, 0xFF52C27A, Glifo.CARTA, false);
        // Ações próprias dos minions (20/12/2026).
        registrarPassiva(HabilidadeUnidade.ARMADURA_FOGO, Textos.ACAO_BOT_ARMADURA_FOGO, 0xFFFF7A2E, Glifo.FOGO);
        registrarPassiva(HabilidadeUnidade.POLUIR_DECK, Textos.ACAO_BOT_POLUIR_DECK, 0xFF8BC34A, Glifo.CARTA);
        registrarPassiva(HabilidadeUnidade.INVERTER_CURA, Textos.ACAO_BOT_INVERTER_CURA, 0xFFD6457A, Glifo.CORACAO_PARTIDO);
        registrarPassiva(HabilidadeUnidade.CONGELAR_MAO, Textos.ACAO_BOT_CONGELAR_MAO, 0xFF7FD4F5, Glifo.FLOCO);
        registrarPassiva(HabilidadeUnidade.TAXA_MANA, Textos.ACAO_BOT_TAXA_MANA, 0xFF5B7CFF, Glifo.MANA_MAIS);
    }

    private static void registrarPassiva(HabilidadeUnidade habilidade, String chaveRotulo, int cor, Glifo glifo) {
        ESTILOS.put(habilidade, new Estilo(chaveRotulo, cor, glifo, false, true));
    }

    public static void registrar(HabilidadeUnidade habilidade, String chaveRotulo, int cor, Glifo glifo,
                                 boolean mostraValor) {
        ESTILOS.put(habilidade, new Estilo(chaveRotulo, cor, glifo, mostraValor));
    }

    private static final int COR_PADRAO = 0xFF9AA3AD;
    private static final int COR_FUNDO = 0xE6141A24;
    private static final int MAX_PIPS = 4;

    /** Quantas ações aparecem por carta (minions: 2, uma embaixo da outra). */
    public static final int MAX_ACOES = 2;

    /** Medidas em relação à largura da carta. */
    private static final float ALTURA_REL = 0.2f;
    private static final float LARGURA_MAX_REL = 1.4f;
    private static final float ESPACO_REL = 0.03f;

    // ===================== API =====================

    /** Cartas que usam a pílula: tudo menos o herói do jogador. */
    public static boolean usaChip(CartaBase carta) {
        return carta != null && !"heroi".equals(carta.tipo)
                && carta.view(CartaBase.VIEW_CARTA) instanceof ConstraintLayout;
    }

    /**
     * Mostra/atualiza uma ação; {@code pips} < 0 sem contagem (só a magia usa, com os orbes
     * restantes). Se a segunda pílula já mostra esta ação, atualiza ela; senão usa a primeira.
     */
    public static void mostrar(CartaBase carta, HabilidadeUnidade habilidade, int valor, int pips) {
        AcaoBotChip segunda = obter(carta, 1, false);
        int slot = segunda != null && segunda.getVisibility() == VISIBLE
                && segunda.arte.habilidade == habilidade ? 1 : 0;
        mostrar(carta, slot, habilidade, valor, pips);
    }

    /** Mostra a ação na pílula {@code slot} (0 = logo abaixo da carta, 1 = embaixo da primeira). */
    public static void mostrar(CartaBase carta, int slot, HabilidadeUnidade habilidade, int valor, int pips) {
        if (!usaChip(carta) || habilidade == null) return;
        AcaoBotChip chip = obter(carta, slot, true);
        // Subminions usam a medida do minion: a ação fica do mesmo tamanho nos dois.
        chip.subminion = carta.nome != null && carta.nome.startsWith("subminion");
        if (!chip.subminion) cartaMinion = new java.lang.ref.WeakReference<>(chip.carta);
        Arte arte = chip.arte;
        boolean mudou = arte.habilidade != habilidade || arte.valor != valor || chip.getVisibility() != VISIBLE;
        arte.definir(VARIANTE, habilidade, valor, pips);
        chip.recalcular();
        chip.setVisibility(VISIBLE);
        chip.bringToFront();
        // A ação fica fora da carta: a carta e quem a contém não podem cortá-la.
        chip.carta.setClipChildren(false);
        chip.carta.setClipToPadding(false);
        if (chip.carta.getParent() instanceof ViewGroup) {
            ((ViewGroup) chip.carta.getParent()).setClipChildren(false);
        }
        if (mudou) {
            chip.animate().cancel();
            chip.setScaleX(0.8f);
            chip.setScaleY(0.8f);
            chip.setAlpha(0f);
            chip.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(180L).start();
        }
    }

    /** Esconde todas as ações da carta. */
    public static void ocultar(CartaBase carta) {
        for (int slot = 0; slot < MAX_ACOES; slot++) ocultarSlot(carta, slot);
    }

    public static void ocultarSlot(CartaBase carta, int slot) {
        AcaoBotChip chip = obter(carta, slot, false);
        if (chip == null) return;
        chip.animate().cancel();
        chip.arte.habilidade = null;
        chip.setVisibility(GONE);
    }

    /** Esconde só esta ação; se era a primeira, a segunda sobe para o lugar dela. */
    public static void ocultarHabilidade(CartaBase carta, HabilidadeUnidade habilidade) {
        AcaoBotChip primeira = obter(carta, 0, false);
        AcaoBotChip segunda = obter(carta, 1, false);
        boolean segundaVisivel = segunda != null && segunda.getVisibility() == VISIBLE
                && segunda.arte.habilidade != null;
        if (segundaVisivel && segunda.arte.habilidade == habilidade) {
            ocultarSlot(carta, 1);
            return;
        }
        if (primeira == null || primeira.arte.habilidade != habilidade) return;
        if (segundaVisivel) {
            HabilidadeUnidade h = segunda.arte.habilidade;
            int v = segunda.arte.valor;
            int p = segunda.arte.pips;
            ocultarSlot(carta, 1);
            mostrar(carta, 0, h, v, p);
        } else {
            ocultarSlot(carta, 0);
        }
    }

    /** Tira uma bolinha da contagem com animação. Devolve false se a ação não está visível. */
    public static boolean removerPip(CartaBase carta, Runnable onComplete) {
        AcaoBotChip chip = obter(carta, false);
        if (chip == null || chip.arte.habilidade == null || chip.getVisibility() != VISIBLE) return false;
        if (chip.arte.pips <= 0) {
            if (onComplete != null) onComplete.run();
            return true;
        }
        android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofFloat(1f, 0f);
        anim.setDuration(180L);
        anim.addUpdateListener(a -> {
            chip.arte.fracaoPipSaindo = (float) a.getAnimatedValue();
            chip.invalidate();
        });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                chip.arte.pips = Math.max(0, chip.arte.pips - 1);
                chip.arte.fracaoPipSaindo = 1f;
                chip.recalcular();
                if (onComplete != null) onComplete.run();
            }
        });
        anim.start();
        return true;
    }

    /** Ação que a carta está mostrando agora (null se nenhuma): usada pelo detalhe da carta. */
    public static final class Atual {
        public final HabilidadeUnidade habilidade;
        public final int valor;
        public final int pips;

        Atual(HabilidadeUnidade habilidade, int valor, int pips) {
            this.habilidade = habilidade;
            this.valor = valor;
            this.pips = pips;
        }
    }

    public static Atual acaoAtual(CartaBase carta) {
        AcaoBotChip chip = obter(carta, false);
        if (chip == null || chip.arte.habilidade == null || chip.getVisibility() != VISIBLE) return null;
        return new Atual(chip.arte.habilidade, chip.arte.valor, chip.arte.pips);
    }

    /** Todas as ações à mostra na carta, de cima para baixo. */
    public static java.util.List<Atual> acoesAtuais(CartaBase carta) {
        java.util.List<Atual> lista = new java.util.ArrayList<>();
        for (int slot = 0; slot < MAX_ACOES; slot++) {
            AcaoBotChip chip = obter(carta, slot, false);
            if (chip != null && chip.arte.habilidade != null && chip.getVisibility() == VISIBLE) {
                lista.add(new Atual(chip.arte.habilidade, chip.arte.valor, chip.arte.pips));
            }
        }
        return lista;
    }

    /** Cor da ação (neutra se não estiver na tabela ou se não tiver efeito agora). */
    public static int corDe(HabilidadeUnidade habilidade, int valor) {
        Estilo e = habilidade != null ? ESTILOS.get(habilidade) : null;
        if (e == null) return COR_PADRAO;
        return !e.passiva && !e.mostraValor && valor <= 0 ? COR_PADRAO : e.cor;
    }

    /** Nome da ação no idioma atual ("Ataque", "Invoca minion"...). */
    public static String rotuloDe(Context context, HabilidadeUnidade habilidade) {
        Arte arte = new Arte(context);
        arte.habilidade = habilidade;
        return arte.rotuloDe(arte.estilo());
    }

    /** Texto que explica a ação que {@code carta} está mostrando ({@code atual} null = sem ação). */
    public static String explicacaoDe(Context context, CartaBase carta, Atual atual) {
        if (atual == null) return explicacao(context, null, 0, -1);
        // Armadura de fogo não mostra número na pílula: o dano devolvido vem do "valor efeito".
        int valor = atual.habilidade == HabilidadeUnidade.ARMADURA_FOGO ? carta.valorEfeito : atual.valor;
        return explicacao(context, atual.habilidade, valor, atual.pips);
    }

    /** Texto que explica a ação com os números atuais. */
    private static String explicacao(Context c, HabilidadeUnidade habilidade, int valor, int pips) {
        if (habilidade == null) return Textos.t(Textos.ACAO_BOT_INFO_SEM_ACAO);
        switch (habilidade) {
            case ATAQUE:
                return Textos.t(Textos.ACAO_BOT_INFO_ATAQUE, valor);
            case DEFESA:
                return Textos.t(Textos.ACAO_BOT_INFO_DEFESA, valor);
            case MAGIA:
                return Textos.t(Textos.ACAO_BOT_INFO_MAGIA, valor, Math.max(0, pips));
            case GERAR_BOT:
                return Textos.t(valor > 0 ? Textos.ACAO_BOT_INFO_INVOCAR : Textos.ACAO_BOT_INFO_INVOCAR_SEM_ESPACO);
            case DROP_CARTA:
                return Textos.t(Textos.ACAO_BOT_INFO_DROP_CARTA, Math.max(1, valor));
            case ARMADURA_FOGO:
                return Textos.t(Textos.ACAO_BOT_INFO_ARMADURA_FOGO, valor);
            case POLUIR_DECK:
                return Textos.t(Textos.ACAO_BOT_INFO_POLUIR_DECK);
            case INVERTER_CURA:
                return Textos.t(Textos.ACAO_BOT_INFO_INVERTER_CURA);
            case CONGELAR_MAO:
                return Textos.t(Textos.ACAO_BOT_INFO_CONGELAR_MAO);
            case TAXA_MANA:
                return Textos.t(Textos.ACAO_BOT_INFO_TAXA_MANA);
            default:
                // Ação nova sem texto próprio: ao menos diz qual é.
                return Textos.t(Textos.ACAO_BOT_INFO_GENERICA, rotuloDe(c, habilidade));
        }
    }

    /** A pílula da ação solta, para usar fora da carta (detalhe): altura {@code unidade}, em px. */
    public static View criarPilula(Context context, Atual atual, float unidade, float larguraMaxima) {
        return new PilulaView(context, atual, unidade, larguraMaxima);
    }

    private static final class PilulaView extends View {
        private final Arte arte;

        PilulaView(Context context, Atual atual, float unidade, float larguraMaxima) {
            super(context);
            arte = new Arte(context);
            arte.definir(VARIANTE, atual.habilidade, atual.valor, atual.pips);
            arte.medir(unidade, larguraMaxima);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            setContentDescription(arte.descricao());
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(arte.largura, arte.altura);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            arte.desenhar(canvas);
        }
    }

    /** Pílula da primeira ação da unidade, ou null se ela não mostra nenhuma. */
    public static View pilulaVisivel(CartaBase carta) {
        AcaoBotChip chip = obter(carta, false);
        return chip != null && chip.isShown() ? chip : null;
    }

    private static AcaoBotChip obter(CartaBase carta, boolean criar) {
        return obter(carta, 0, criar);
    }

    private static AcaoBotChip obter(CartaBase carta, int slot, boolean criar) {
        View viewCarta = carta != null ? carta.view(CartaBase.VIEW_CARTA) : null;
        if (!(viewCarta instanceof ConstraintLayout)) return null;
        int idTag = slot == 0 ? R.id.tag_acao_bot_chip : R.id.tag_acao_bot_chip_2;
        Object tag = viewCarta.getTag(idTag);
        if (tag instanceof AcaoBotChip) return (AcaoBotChip) tag;
        if (!criar) return null;
        ConstraintLayout pai = (ConstraintLayout) viewCarta;
        AcaoBotChip chip = new AcaoBotChip(pai.getContext(), pai, slot);
        ConstraintLayout.LayoutParams lp = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.WRAP_CONTENT, ConstraintLayout.LayoutParams.WRAP_CONTENT);
        lp.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        pai.addView(chip, lp);
        pai.setTag(idTag, chip);
        return chip;
    }

    // ===================== View na carta =====================

    private final ConstraintLayout carta;
    private final Arte arte;
    /** 0 = primeira ação (logo abaixo da carta); 1 = segunda, embaixo da primeira. */
    private final int slot;
    private boolean subminion;
    /** Última carta de minion (não subminion) com ação: referência de tamanho para os subminions. */
    private static java.lang.ref.WeakReference<ConstraintLayout> cartaMinion;

    private AcaoBotChip(Context context, ConstraintLayout carta, int slot) {
        super(context);
        this.carta = carta;
        this.slot = slot;
        this.arte = new Arte(context);
        setVisibility(GONE);
        setClickable(false);
        setLayerType(LAYER_TYPE_SOFTWARE, null);   // sombras do texto e das formas
        carta.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) post(this::recalcular);
        });
    }

    private int larguraCarta() {
        int w = carta.getWidth();
        if (w <= 0 && carta.getLayoutParams() != null) w = carta.getLayoutParams().width;
        return Math.max(1, w);
    }

    /** Largura que dá o tamanho da ação: a do minion para subminions, a da própria carta nos demais. */
    private int larguraReferencia() {
        int w = larguraCarta();
        ConstraintLayout minion = subminion && cartaMinion != null ? cartaMinion.get() : null;
        if (minion != null && minion.isAttachedToWindow() && minion.getWidth() > 0) {
            w = Math.max(w, minion.getWidth());
        }
        return w;
    }

    private int alturaCarta() {
        int h = carta.getHeight();
        if (h <= 0 && carta.getLayoutParams() != null) h = carta.getLayoutParams().height;
        return Math.max(1, h);
    }

    private void recalcular() {
        if (arte.habilidade == null) return;
        float minimo = getResources().getDisplayMetrics().density * 18f;
        float unidade = Math.max(minimo, larguraReferencia() * ALTURA_REL);
        arte.medir(unidade, larguraReferencia() * LARGURA_MAX_REL);
        setContentDescription(arte.descricao());
        // Logo abaixo da carta, com uma folga; a segunda ação fica embaixo da primeira.
        float folga = alturaCarta() * ESPACO_REL;
        setTranslationY(alturaCarta() / 2f + arte.altura / 2f + folga + slot * (arte.altura + folga * 0.6f));
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(arte.largura, arte.altura);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        arte.desenhar(canvas);
    }

    // ===================== Desenho (serve à carta e à vitrine) =====================

    /** Desenha uma ação numa variante. Usada pela view da carta e pela vitrine de variantes. */
    public static final class Arte {
        Variante variante = Variante.PILULA_TEXTO;
        HabilidadeUnidade habilidade;
        int valor;
        int pips = -1;
        float fracaoPipSaindo = 1f;

        /** Tamanho final em px (já com a escala de encaixe). */
        public int largura = 1, altura = 1;
        private float escala = 1f;
        private float u = 1f;
        private String textoRotulo = "";
        private String textoNumero = "";

        private final Paint fundo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borda = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cheio = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glifo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint detalhe = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rotulo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint numero = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pip = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();

        public Arte(Context context) {
            fundo.setColor(COR_FUNDO);
            borda.setStyle(Paint.Style.STROKE);
            detalhe.setStyle(Paint.Style.STROKE);
            detalhe.setStrokeCap(Paint.Cap.ROUND);
            Typeface fonteRotulo = null, fonteNumero = null;
            try {
                fonteRotulo = ResourcesCompat.getFont(context, R.font.averiaseriflibre_regular);
                fonteNumero = ResourcesCompat.getFont(context, R.font.lugate_regular);
            } catch (Exception ignored) {
            }
            rotulo.setTypeface(Typeface.create(fonteRotulo != null ? fonteRotulo : Typeface.SERIF, Typeface.BOLD));
            numero.setTypeface(fonteNumero != null ? fonteNumero : Typeface.DEFAULT_BOLD);
        }

        public void definir(Variante variante, HabilidadeUnidade habilidade, int valor, int pips) {
            this.variante = variante != null ? variante : Variante.PILULA_TEXTO;
            this.habilidade = habilidade;
            this.valor = Math.max(0, valor);
            this.pips = Math.min(MAX_PIPS, pips);
            this.fracaoPipSaindo = 1f;
        }

        Estilo estilo() {
            Estilo e = habilidade != null ? ESTILOS.get(habilidade) : null;
            return e != null ? e : new Estilo(null, COR_PADRAO, Glifo.LETRA, true);
        }

        private String rotuloDe(Estilo e) {
            if (e.chaveRotulo != null) return Textos.t(e.chaveRotulo);
            // Ação sem linha na tabela: "gerar_bot" -> "Gerar bot".
            String id = habilidade != null ? habilidade.getId().replace('_', ' ') : "";
            return id.isEmpty() ? id : id.substring(0, 1).toUpperCase(Locale.ROOT) + id.substring(1);
        }

        String descricao() {
            return textoNumero.isEmpty() ? textoRotulo : textoRotulo + " " + textoNumero;
        }

        private boolean apagado(Estilo e) {
            return !e.passiva && !e.mostraValor && valor <= 0;
        }

        /** Calcula o tamanho para a unidade {@code unidade} (altura de referência), cabendo em {@code maximo}. */
        public void medir(float unidade, float maximo) {
            if (habilidade == null) return;
            Estilo e = estilo();
            textoRotulo = rotuloDe(e);
            if (e.passiva) {
                textoNumero = "";
            } else if (e.mostraValor) {
                textoNumero = String.valueOf(valor);
            } else {
                // Sem nome visível, a ação sem valor mostra a quantidade ("+1" minion).
                textoNumero = !variante.temTexto && valor > 0 ? "+" + valor : "";
            }
            u = unidade;
            float[] wh = tamanho();
            escala = maximo > 0 && wh[0] > maximo ? maximo / wh[0] : 1f;
            largura = Math.max(1, Math.round(wh[0] * escala));
            altura = Math.max(1, Math.round(wh[1] * escala));
        }

        private float larguraPips(float h) {
            return pips > 0 ? h * 0.16f + pips * h * 0.24f : 0f;
        }

        /** Largura e altura (sem a escala de encaixe) da variante atual. */
        private float[] tamanho() {
            float h;
            float w;
            switch (variante) {
                case PILULA_NUMERO: {
                    h = u;
                    tamanhosTexto(h);
                    w = h * 0.11f + h * 0.78f;
                    if (!textoNumero.isEmpty()) w += h * 0.16f + numero.measureText(textoNumero);
                    w += larguraPips(h);
                    w += textoNumero.isEmpty() && pips <= 0 ? h * 0.11f : h * 0.3f;
                    return new float[]{w, h};
                }
                case SEGMENTADA: {
                    h = u * 0.9f;
                    tamanhosTexto(h);
                    w = h * 1.1f;
                    float direita = 0f;
                    if (!textoNumero.isEmpty()) direita += h * 0.16f + numero.measureText(textoNumero);
                    if (pips > 0) direita += h * 0.16f + pips * h * 0.24f;
                    if (direita > 0) w += h * 0.1f + direita + h * 0.3f;
                    return new float[]{w, h};
                }
                case SOLIDA: {
                    h = u * 0.9f;
                    tamanhosTexto(h);
                    w = h * 0.3f + h * 0.62f + h * 0.14f + rotulo.measureText(textoRotulo);
                    if (!textoNumero.isEmpty()) w += h * 0.16f + numero.measureText(textoNumero);
                    w += larguraPips(h) + h * 0.36f;
                    return new float[]{w, h};
                }
                case INTENCAO: {
                    float d = u * 1.25f;
                    float selo = d * 0.56f;
                    tamanhosTextoSelo(selo);
                    float larguraSelo = textoNumero.isEmpty() ? 0f
                            : Math.max(selo, numero.measureText(textoNumero) + selo * 0.5f);
                    w = d + (larguraSelo > 0 ? larguraSelo * 0.62f : 0f);
                    w = Math.max(w, pips > 0 ? pips * d * 0.2f + d * 0.1f : 0f);
                    h = d + (pips > 0 ? d * 0.26f : 0f);
                    return new float[]{w, h};
                }
                case MEDALHAO: {
                    float d = u * 1.4f;
                    w = d;
                    h = d + (pips > 0 ? d * 0.22f : 0f);
                    return new float[]{w, h};
                }
                case FLUTUANTE: {
                    h = u;
                    tamanhosTexto(h);
                    rotulo.setTextSize(h * 0.42f);
                    w = h * 0.8f + h * 0.12f + rotulo.measureText(textoRotulo);
                    tamanhosTexto(h);
                    if (!textoNumero.isEmpty()) w += h * 0.16f + numero.measureText(textoNumero);
                    w += larguraPips(h) + h * 0.1f;
                    return new float[]{w, h};
                }
                case EMPILHADA: {
                    h = u * 1.2f;
                    numero.setTextSize(h * 0.55f);
                    rotulo.setTextSize(textoNumero.isEmpty() ? h * 0.34f : h * 0.26f);
                    float larguraRotulo = rotulo.measureText(textoNumero.isEmpty()
                            ? textoRotulo : textoRotulo.toUpperCase(Locale.getDefault()));
                    float larguraNumero = textoNumero.isEmpty() ? 0f : numero.measureText(textoNumero)
                            + (pips > 0 ? h * 0.12f + pips * h * 0.2f : 0f);
                    w = h * 0.1f + h * 0.8f + h * 0.14f + Math.max(larguraNumero, larguraRotulo) + h * 0.3f;
                    return new float[]{w, h};
                }
                case PILULA_TEXTO:
                default: {
                    h = u;
                    tamanhosTexto(h);
                    w = h * 0.11f + h * 0.78f + h * 0.18f + rotulo.measureText(textoRotulo);
                    if (!textoNumero.isEmpty()) w += h * 0.16f + numero.measureText(textoNumero);
                    w += larguraPips(h) + h * 0.34f;
                    return new float[]{w, h};
                }
            }
        }

        private void tamanhosTexto(float h) {
            rotulo.setTextSize(h * 0.38f);
            numero.setTextSize(h * 0.6f);
        }

        private void tamanhosTextoSelo(float selo) {
            numero.setTextSize(selo * 0.68f);
        }

        public void desenhar(Canvas canvas) {
            if (habilidade == null) return;
            Estilo e = estilo();
            int cor = apagado(e) ? COR_PADRAO : e.cor;
            canvas.save();
            canvas.scale(escala, escala);
            float w = largura / escala;
            float h = altura / escala;
            switch (variante) {
                case PILULA_NUMERO: desenharPilula(canvas, e, cor, w, h, false); break;
                case SEGMENTADA: desenharSegmentada(canvas, e, cor, w, h); break;
                case SOLIDA: desenharSolida(canvas, e, cor, w, h); break;
                case INTENCAO: desenharIntencao(canvas, e, cor); break;
                case MEDALHAO: desenharMedalhao(canvas, e, cor); break;
                case FLUTUANTE: desenharFlutuante(canvas, e, cor, h); break;
                case EMPILHADA: desenharEmpilhada(canvas, e, cor, w, h); break;
                case PILULA_TEXTO:
                default: desenharPilula(canvas, e, cor, w, h, true); break;
            }
            canvas.restore();
        }

        // ----- Variantes -----

        private void pilulaFundo(Canvas canvas, int cor, float w, float h) {
            float traco = Math.max(1.5f, h * 0.05f);
            borda.setStrokeWidth(traco);
            borda.setColor(cor);
            rect.set(traco / 2f, traco / 2f, w - traco / 2f, h - traco / 2f);
            fundo.setColor(COR_FUNDO);
            fundo.setShadowLayer(h * 0.12f, 0f, h * 0.05f, 0x99000000);
            canvas.drawRoundRect(rect, h / 2f, h / 2f, fundo);
            canvas.drawRoundRect(rect, h / 2f, h / 2f, borda);
        }

        private void desenharPilula(Canvas canvas, Estilo e, int cor, float w, float h, boolean comTexto) {
            tamanhosTexto(h);
            pilulaFundo(canvas, cor, w, h);
            float d = h * 0.78f;
            float cx = h * 0.11f + d / 2f;
            float cy = h / 2f;
            cheio.setColor(cor);
            canvas.drawCircle(cx, cy, d / 2f, cheio);
            desenharGlifo(canvas, e, cx, cy, d / 2f, Color.WHITE, cor);
            float x = cx + d / 2f;
            if (comTexto) {
                x += h * 0.18f;
                textoRotulo(canvas, x, cy, h, apagado(e) ? 150 : 255, 0xFFE9E4D8);
                x += rotulo.measureText(textoRotulo);
            }
            x = textoNumero(canvas, x, cy, h);
            desenharPips(canvas, x, cy, h, cor);
        }

        private void desenharSegmentada(Canvas canvas, Estilo e, int cor, float w, float h) {
            tamanhosTexto(h);
            float traco = Math.max(1.5f, h * 0.05f);
            float esquerda = h * 1.1f;
            float raio = h * 0.28f;
            rect.set(0, 0, w, h);
            fundo.setColor(COR_FUNDO);
            fundo.setShadowLayer(h * 0.12f, 0f, h * 0.05f, 0x99000000);
            canvas.drawRoundRect(rect, raio, raio, fundo);
            // Lado colorido (arredondado só à esquerda quando há valor à direita).
            cheio.setColor(cor);
            canvas.save();
            canvas.clipRect(0, 0, Math.min(esquerda, w), h);
            rect.set(0, 0, w <= esquerda + 1 ? w : esquerda + h, h);
            canvas.drawRoundRect(rect, raio, raio, cheio);
            canvas.restore();
            borda.setStrokeWidth(traco);
            borda.setColor(cor);
            rect.set(traco / 2f, traco / 2f, w - traco / 2f, h - traco / 2f);
            canvas.drawRoundRect(rect, raio, raio, borda);
            desenharGlifo(canvas, e, esquerda / 2f, h / 2f, h * 0.4f, Color.WHITE, cor);
            float x = esquerda + h * 0.1f;
            x = textoNumero(canvas, x, h / 2f, h);
            desenharPips(canvas, x, h / 2f, h, cor);
        }

        private void desenharSolida(Canvas canvas, Estilo e, int cor, float w, float h) {
            tamanhosTexto(h);
            rect.set(0, 0, w, h);
            cheio.setColor(cor);
            cheio.setShadowLayer(h * 0.14f, 0f, h * 0.06f, 0x99000000);
            canvas.drawRoundRect(rect, h / 2f, h / 2f, cheio);
            cheio.clearShadowLayer();
            // Brilho em cima e sombra embaixo, para dar volume.
            Paint brilho = new Paint(Paint.ANTI_ALIAS_FLAG);
            brilho.setShader(new android.graphics.LinearGradient(0, 0, 0, h,
                    new int[]{0x55FFFFFF, 0x00FFFFFF, 0x33000000}, new float[]{0f, 0.5f, 1f},
                    android.graphics.Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, h / 2f, h / 2f, brilho);
            borda.setStrokeWidth(Math.max(1.5f, h * 0.05f));
            borda.setColor(0x66000000);
            canvas.drawRoundRect(rect, h / 2f, h / 2f, borda);
            float cx = h * 0.3f + h * 0.31f;
            float cy = h / 2f;
            desenharGlifo(canvas, e, cx, cy, h * 0.4f, Color.WHITE, cor);
            float x = cx + h * 0.31f + h * 0.14f;
            textoRotulo(canvas, x, cy, h, 255, Color.WHITE);
            x += rotulo.measureText(textoRotulo);
            x = textoNumero(canvas, x, cy, h);
            desenharPips(canvas, x, cy, h, Color.WHITE);
        }

        private void desenharIntencao(Canvas canvas, Estilo e, int cor) {
            float d = u * 1.25f;
            float r = d / 2f;
            cheio.setColor(cor);
            cheio.setShadowLayer(d * 0.1f, 0f, d * 0.04f, 0x99000000);
            canvas.drawCircle(r, r, r * 0.94f, cheio);
            cheio.clearShadowLayer();
            borda.setStrokeWidth(d * 0.06f);
            borda.setColor(0xFF141A24);
            canvas.drawCircle(r, r, r * 0.94f, borda);
            desenharGlifo(canvas, e, r, r, r * 0.8f, Color.WHITE, cor);
            if (!textoNumero.isEmpty()) {
                float selo = d * 0.56f;
                tamanhosTextoSelo(selo);
                float larguraSelo = Math.max(selo, numero.measureText(textoNumero) + selo * 0.5f);
                float sx = d - larguraSelo * 0.38f + larguraSelo * 0.24f;
                float sy = d - selo * 0.55f;
                rect.set(sx - larguraSelo / 2f, sy - selo / 2f, sx + larguraSelo / 2f, sy + selo / 2f);
                fundo.setColor(0xFF141A24);
                fundo.setShadowLayer(selo * 0.15f, 0f, selo * 0.06f, 0x99000000);
                canvas.drawRoundRect(rect, selo / 2f, selo / 2f, fundo);
                borda.setStrokeWidth(selo * 0.09f);
                borda.setColor(cor);
                canvas.drawRoundRect(rect, selo / 2f, selo / 2f, borda);
                numero.setColor(Color.WHITE);
                numero.clearShadowLayer();
                numero.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(textoNumero, sx, linhaBase(numero, sy), numero);
                numero.setTextAlign(Paint.Align.LEFT);
            }
            if (pips > 0) {
                float raio = d * 0.065f;
                float passo = d * 0.2f;
                float x0 = r - (pips - 1) * passo / 2f;
                for (int i = 0; i < pips; i++) {
                    pipCirculo(canvas, x0 + i * passo, d + d * 0.13f, raio, cor, i == pips - 1);
                }
            }
        }

        private void desenharMedalhao(Canvas canvas, Estilo e, int cor) {
            float d = u * 1.4f;
            float r = d / 2f;
            fundo.setColor(0xF0141A24);
            fundo.setShadowLayer(d * 0.1f, 0f, d * 0.04f, 0x99000000);
            canvas.drawCircle(r, r, r * 0.94f, fundo);
            borda.setStrokeWidth(d * 0.07f);
            borda.setColor(cor);
            canvas.drawCircle(r, r, r * 0.94f - d * 0.035f, borda);
            if (textoNumero.isEmpty()) {
                desenharGlifo(canvas, e, r, r, r * 0.62f, cor, Color.WHITE);
            } else {
                desenharGlifo(canvas, e, r, r - r * 0.3f, r * 0.36f, cor, Color.WHITE);
                numero.setTextSize(d * 0.36f);
                numero.setColor(Color.WHITE);
                numero.setShadowLayer(d * 0.04f, 0f, d * 0.02f, 0xE6000000);
                numero.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(textoNumero, r, linhaBase(numero, r + r * 0.3f), numero);
                numero.setTextAlign(Paint.Align.LEFT);
            }
            if (pips > 0) {
                float raio = d * 0.055f;
                float passo = d * 0.17f;
                float x0 = r - (pips - 1) * passo / 2f;
                for (int i = 0; i < pips; i++) {
                    pipCirculo(canvas, x0 + i * passo, d + d * 0.11f, raio, cor, i == pips - 1);
                }
            }
        }

        private void desenharFlutuante(Canvas canvas, Estilo e, int cor, float h) {
            float cy = h / 2f;
            // Glifo na cor da ação, com sombra escura para ler sobre qualquer fundo.
            glifo.setShadowLayer(h * 0.08f, 0f, h * 0.03f, 0xFF000000);
            desenharGlifo(canvas, e, h * 0.4f, cy, h * 0.48f, cor, 0xFF141A24);
            glifo.clearShadowLayer();
            float x = h * 0.8f + h * 0.12f;
            rotulo.setTextSize(h * 0.42f);
            rotulo.setColor(Color.WHITE);
            rotulo.setAlpha(255);
            rotulo.setShadowLayer(h * 0.1f, 0f, h * 0.04f, 0xFF000000);
            canvas.drawText(textoRotulo, x, linhaBase(rotulo, cy), rotulo);
            x += rotulo.measureText(textoRotulo);
            tamanhosTexto(h);
            x = textoNumero(canvas, x, cy, h);
            desenharPips(canvas, x, cy, h, cor);
        }

        private void desenharEmpilhada(Canvas canvas, Estilo e, int cor, float w, float h) {
            rect.set(0, 0, w, h);
            fundo.setColor(COR_FUNDO);
            fundo.setShadowLayer(h * 0.12f, 0f, h * 0.05f, 0x99000000);
            canvas.drawRoundRect(rect, h * 0.3f, h * 0.3f, fundo);
            borda.setStrokeWidth(Math.max(1.5f, h * 0.04f));
            borda.setColor(cor);
            rect.inset(borda.getStrokeWidth() / 2f, borda.getStrokeWidth() / 2f);
            canvas.drawRoundRect(rect, h * 0.3f, h * 0.3f, borda);
            float d = h * 0.8f;
            float cx = h * 0.1f + d / 2f;
            float cy = h / 2f;
            cheio.setColor(cor);
            canvas.drawCircle(cx, cy, d / 2f, cheio);
            desenharGlifo(canvas, e, cx, cy, d / 2f, Color.WHITE, cor);
            float x = cx + d / 2f + h * 0.14f;
            numero.setTextSize(h * 0.55f);
            if (textoNumero.isEmpty()) {
                rotulo.setTextSize(h * 0.34f);
                textoRotulo(canvas, x, cy, h, 255, 0xFFE9E4D8);
            } else {
                rotulo.setTextSize(h * 0.26f);
                float yNumero = h * 0.38f;
                numero.setColor(Color.WHITE);
                numero.setShadowLayer(h * 0.06f, 0f, h * 0.03f, 0xE6000000);
                canvas.drawText(textoNumero, x, linhaBase(numero, yNumero), numero);
                float xp = x + numero.measureText(textoNumero) + h * 0.12f;
                if (pips > 0) {
                    float raio = h * 0.07f;
                    for (int i = 0; i < pips; i++) {
                        pipCirculo(canvas, xp + raio + i * h * 0.2f, yNumero, raio, cor, i == pips - 1);
                    }
                }
                rotulo.setColor(0xFFBFC6CF);
                rotulo.setAlpha(255);
                rotulo.clearShadowLayer();
                canvas.drawText(textoRotulo.toUpperCase(Locale.getDefault()), x,
                        linhaBase(rotulo, h * 0.76f), rotulo);
            }
        }

        // ----- Partes -----

        private void textoRotulo(Canvas canvas, float x, float cy, float h, int alpha, int cor) {
            rotulo.setColor(cor);
            rotulo.setAlpha(alpha);
            rotulo.setShadowLayer(h * 0.06f, 0f, h * 0.03f, 0xCC000000);
            canvas.drawText(textoRotulo, x, linhaBase(rotulo, cy), rotulo);
        }

        /** Desenha o número (se houver) e devolve o x seguinte. */
        private float textoNumero(Canvas canvas, float x, float cy, float h) {
            if (textoNumero.isEmpty()) return x;
            x += h * 0.16f;
            numero.setColor(Color.WHITE);
            numero.setShadowLayer(h * 0.07f, 0f, h * 0.04f, 0xE6000000);
            canvas.drawText(textoNumero, x, linhaBase(numero, cy), numero);
            return x + numero.measureText(textoNumero);
        }

        private void desenharPips(Canvas canvas, float x, float cy, float h, int cor) {
            if (pips <= 0) return;
            x += h * 0.16f;
            float raio = h * 0.085f;
            for (int i = 0; i < pips; i++) {
                pipCirculo(canvas, x + h * 0.12f, cy, raio, cor, i == pips - 1);
                x += h * 0.24f;
            }
        }

        private void pipCirculo(Canvas canvas, float x, float y, float raio, int cor, boolean ultimo) {
            float fator = ultimo ? fracaoPipSaindo : 1f;
            pip.setColor(cor);
            pip.setAlpha(Math.round(255 * fator));
            pip.setShadowLayer(raio * 0.6f, 0f, raio * 0.2f, 0x99000000);
            canvas.drawCircle(x, y, raio * (0.4f + 0.6f * fator), pip);
        }

        /** Glifo da ação no círculo de raio {@code r}, na cor {@code corGlifo}. */
        private void desenharGlifo(Canvas canvas, Estilo e, float cx, float cy, float r, int corGlifo, int corDetalhe) {
            path.reset();
            glifo.setColor(corGlifo);
            detalhe.setColor(corDetalhe);
            detalhe.setStrokeWidth(r * 0.12f);
            switch (e.glifo) {
                case ESPADA: {
                    canvas.save();
                    canvas.rotate(45f, cx, cy);
                    path.moveTo(cx, cy - r * 0.68f);
                    path.lineTo(cx + r * 0.13f, cy - r * 0.44f);
                    path.lineTo(cx + r * 0.13f, cy + r * 0.2f);
                    path.lineTo(cx - r * 0.13f, cy + r * 0.2f);
                    path.lineTo(cx - r * 0.13f, cy - r * 0.44f);
                    path.close();
                    rect.set(cx - r * 0.38f, cy + r * 0.2f, cx + r * 0.38f, cy + r * 0.32f);
                    path.addRoundRect(rect, r * 0.05f, r * 0.05f, Path.Direction.CW);
                    rect.set(cx - r * 0.08f, cy + r * 0.32f, cx + r * 0.08f, cy + r * 0.56f);
                    path.addRect(rect, Path.Direction.CW);
                    path.addCircle(cx, cy + r * 0.62f, r * 0.1f, Path.Direction.CW);
                    canvas.drawPath(path, glifo);
                    canvas.restore();
                    break;
                }
                case ESCUDO: {
                    path.moveTo(cx - r * 0.48f, cy - r * 0.5f);
                    path.quadTo(cx, cy - r * 0.66f, cx + r * 0.48f, cy - r * 0.5f);
                    path.lineTo(cx + r * 0.48f, cy - r * 0.04f);
                    path.quadTo(cx + r * 0.42f, cy + r * 0.46f, cx, cy + r * 0.66f);
                    path.quadTo(cx - r * 0.42f, cy + r * 0.46f, cx - r * 0.48f, cy - r * 0.04f);
                    path.close();
                    canvas.drawPath(path, glifo);
                    canvas.drawLine(cx, cy - r * 0.42f, cx, cy + r * 0.42f, detalhe);
                    break;
                }
                case MAGIA: {
                    estrela(cx - r * 0.08f, cy + r * 0.06f, r * 0.6f, r * 0.17f);
                    estrela(cx + r * 0.4f, cy - r * 0.38f, r * 0.24f, r * 0.07f);
                    canvas.drawPath(path, glifo);
                    break;
                }
                case INVOCAR: {
                    path.addCircle(cx - r * 0.1f, cy - r * 0.2f, r * 0.2f, Path.Direction.CW);
                    Path corpo = new Path();
                    rect.set(cx - r * 0.46f, cy + r * 0.06f, cx + r * 0.26f, cy + r * 0.66f);
                    corpo.addRoundRect(rect, new float[]{r * 0.36f, r * 0.36f, r * 0.36f, r * 0.36f, 0, 0, 0, 0},
                            Path.Direction.CW);
                    Path corte = new Path();
                    corte.addRect(cx - r, cy - r, cx + r, cy + r * 0.56f, Path.Direction.CW);
                    corpo.op(corte, Path.Op.INTERSECT);
                    path.addPath(corpo);
                    float px = cx + r * 0.38f, py = cy - r * 0.34f, t = r * 0.2f, m = r * 0.065f;
                    path.addRect(px - t, py - m, px + t, py + m, Path.Direction.CW);
                    path.addRect(px - m, py - t, px + m, py + t, Path.Direction.CW);
                    canvas.drawPath(path, glifo);
                    break;
                }
                case CARTA: {
                    canvas.save();
                    canvas.rotate(-12f, cx, cy);
                    rect.set(cx - r * 0.32f, cy - r * 0.46f, cx + r * 0.32f, cy + r * 0.46f);
                    canvas.drawRoundRect(rect, r * 0.08f, r * 0.08f, glifo);
                    estrela(cx, cy, r * 0.2f, r * 0.07f);
                    Paint miolo = new Paint(Paint.ANTI_ALIAS_FLAG);
                    miolo.setColor(corDetalhe);
                    canvas.drawPath(path, miolo);
                    canvas.restore();
                    break;
                }
                case FOGO: {
                    // Chama: gota invertida com uma língua menor por dentro.
                    path.moveTo(cx, cy - r * 0.7f);
                    path.cubicTo(cx + r * 0.2f, cy - r * 0.38f, cx + r * 0.56f, cy - r * 0.16f, cx + r * 0.48f, cy + r * 0.2f);
                    path.cubicTo(cx + r * 0.42f, cy + r * 0.52f, cx + r * 0.2f, cy + r * 0.66f, cx, cy + r * 0.66f);
                    path.cubicTo(cx - r * 0.2f, cy + r * 0.66f, cx - r * 0.46f, cy + r * 0.52f, cx - r * 0.48f, cy + r * 0.2f);
                    path.cubicTo(cx - r * 0.5f, cy - r * 0.08f, cx - r * 0.3f, cy - r * 0.2f, cx - r * 0.22f, cy - r * 0.36f);
                    path.cubicTo(cx - r * 0.14f, cy - r * 0.16f, cx - r * 0.06f, cy - r * 0.12f, cx - r * 0.02f, cy - r * 0.2f);
                    path.cubicTo(cx + r * 0.06f, cy - r * 0.36f, cx - r * 0.04f, cy - r * 0.56f, cx, cy - r * 0.7f);
                    path.close();
                    canvas.drawPath(path, glifo);
                    Path miolo = new Path();
                    miolo.moveTo(cx, cy - r * 0.04f);
                    miolo.cubicTo(cx + r * 0.22f, cy + r * 0.16f, cx + r * 0.24f, cy + r * 0.5f, cx, cy + r * 0.52f);
                    miolo.cubicTo(cx - r * 0.24f, cy + r * 0.5f, cx - r * 0.22f, cy + r * 0.2f, cx, cy - r * 0.04f);
                    miolo.close();
                    Paint pMiolo = new Paint(Paint.ANTI_ALIAS_FLAG);
                    pMiolo.setColor(corDetalhe);
                    canvas.drawPath(miolo, pMiolo);
                    break;
                }
                case CORACAO_PARTIDO: {
                    // Coração com uma rachadura em zigue-zague no meio.
                    path.moveTo(cx, cy + r * 0.6f);
                    path.cubicTo(cx - r * 0.9f, cy, cx - r * 0.5f, cy - r * 0.78f, cx, cy - r * 0.32f);
                    path.cubicTo(cx + r * 0.5f, cy - r * 0.78f, cx + r * 0.9f, cy, cx, cy + r * 0.6f);
                    path.close();
                    canvas.drawPath(path, glifo);
                    Paint racha = new Paint(Paint.ANTI_ALIAS_FLAG);
                    racha.setStyle(Paint.Style.STROKE);
                    racha.setStrokeWidth(r * 0.13f);
                    racha.setStrokeJoin(Paint.Join.ROUND);
                    racha.setColor(corDetalhe);
                    Path linha = new Path();
                    linha.moveTo(cx, cy - r * 0.3f);
                    linha.lineTo(cx - r * 0.12f, cy - r * 0.06f);
                    linha.lineTo(cx + r * 0.1f, cy + r * 0.12f);
                    linha.lineTo(cx - r * 0.04f, cy + r * 0.38f);
                    canvas.drawPath(linha, racha);
                    break;
                }
                case FLOCO: {
                    // Floco de neve: 3 traços cruzados, cada ponta com um "v".
                    Paint traco = new Paint(Paint.ANTI_ALIAS_FLAG);
                    traco.setStyle(Paint.Style.STROKE);
                    traco.setStrokeCap(Paint.Cap.ROUND);
                    traco.setStrokeWidth(r * 0.13f);
                    traco.setColor(corGlifo);
                    for (int i = 0; i < 6; i++) {
                        canvas.save();
                        canvas.rotate(i * 60f, cx, cy);
                        canvas.drawLine(cx, cy, cx, cy - r * 0.64f, traco);
                        canvas.drawLine(cx, cy - r * 0.4f, cx - r * 0.16f, cy - r * 0.54f, traco);
                        canvas.drawLine(cx, cy - r * 0.4f, cx + r * 0.16f, cy - r * 0.54f, traco);
                        canvas.restore();
                    }
                    break;
                }
                case MANA_MAIS: {
                    // Gota de mana com um "+".
                    path.moveTo(cx - r * 0.08f, cy - r * 0.66f);
                    path.cubicTo(cx + r * 0.2f, cy - r * 0.3f, cx + r * 0.42f, cy - r * 0.04f, cx + r * 0.42f, cy + r * 0.2f);
                    path.cubicTo(cx + r * 0.42f, cy + r * 0.5f, cx + r * 0.16f, cy + r * 0.66f, cx - r * 0.08f, cy + r * 0.66f);
                    path.cubicTo(cx - r * 0.32f, cy + r * 0.66f, cx - r * 0.58f, cy + r * 0.5f, cx - r * 0.58f, cy + r * 0.2f);
                    path.cubicTo(cx - r * 0.58f, cy - r * 0.04f, cx - r * 0.36f, cy - r * 0.3f, cx - r * 0.08f, cy - r * 0.66f);
                    path.close();
                    canvas.drawPath(path, glifo);
                    Paint mais = new Paint(Paint.ANTI_ALIAS_FLAG);
                    mais.setStyle(Paint.Style.STROKE);
                    mais.setStrokeCap(Paint.Cap.ROUND);
                    mais.setStrokeWidth(r * 0.12f);
                    mais.setColor(corDetalhe);
                    float px = cx - r * 0.08f, py = cy + r * 0.22f, t = r * 0.2f;
                    canvas.drawLine(px - t, py, px + t, py, mais);
                    canvas.drawLine(px, py - t, px, py + t, mais);
                    Paint mais2 = new Paint(mais);
                    mais2.setColor(corGlifo);
                    float qx = cx + r * 0.52f, qy = cy - r * 0.46f, q = r * 0.16f;
                    canvas.drawLine(qx - q, qy, qx + q, qy, mais2);
                    canvas.drawLine(qx, qy - q, qx, qy + q, mais2);
                    break;
                }
                case LETRA:
                default: {
                    String inicial = textoRotulo.isEmpty() ? "?" : textoRotulo.substring(0, 1).toUpperCase(Locale.ROOT);
                    Paint letra = new Paint(Paint.ANTI_ALIAS_FLAG);
                    letra.setTypeface(rotulo.getTypeface());
                    letra.setColor(corGlifo);
                    letra.setTextSize(r * 1.1f);
                    letra.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText(inicial, cx, linhaBase(letra, cy), letra);
                    break;
                }
            }
        }

        /** Estrela de 4 pontas no {@link #path}. */
        private void estrela(float cx, float cy, float externo, float interno) {
            path.moveTo(cx, cy - externo);
            path.lineTo(cx + interno, cy - interno);
            path.lineTo(cx + externo, cy);
            path.lineTo(cx + interno, cy + interno);
            path.lineTo(cx, cy + externo);
            path.lineTo(cx - interno, cy + interno);
            path.lineTo(cx - externo, cy);
            path.lineTo(cx - interno, cy - interno);
            path.close();
        }

        private static float linhaBase(Paint paint, float centro) {
            Paint.FontMetrics fm = paint.getFontMetrics();
            return centro - (fm.ascent + fm.descent) / 2f;
        }
    }
}
