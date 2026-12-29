package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.res.ResourcesCompat;

import com.games.herti.Baralho;
import com.games.herti.GameController.CartaBase;
import com.games.herti.GameController.Efeitos.Tipo;
import com.games.herti.GameController.HabilidadeUnidade;
import com.games.herti.R;
import com.games.herti.StrokeTextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detalhe da carta, usado no menu (Coleção) e na partida: painel escuro do {@link PainelMenu} com a
 * carta saindo pelo topo à esquerda, o nome na faixa, o nível ao lado da carta e, embaixo, a
 * descrição e o talento equipado. Minions e subminions usam o mesmo painel: no lugar do nível ficam
 * a vida e as ações da vez, e a descrição explica o que cada ação faz.
 */
public final class DetalheCartaUI {

    /** O que só o menu faz no detalhe; na partida é {@code null} (o detalhe só mostra). */
    public interface AcoesMenu {
        boolean modoDev();

        void aoEvoluir();

        void desequiparTalento();
    }

    private static final Pattern NUMEROS = Pattern.compile("\\+?\\d+%?");

    private static final float LARGURA_PAINEL_DP = 352;
    private static final float ALTURA_FAIXA_DP = 50;
    /** Parte da largura do painel ocupada pela carta. */
    private static final float PROPORCAO_CARTA = 0.36f;
    /** Quanto a carta sai pelo topo do painel. */
    private static final float SALIENCIA_DP = 30;
    private static final float ESPACO_DP = 12;
    private static final float NOME_SP = 25;
    private static final float NOME_MINIMO_SP = 16;
    /** De quanto em quanto tempo o detalhe de um minion confere a vida e as ações dele. */
    private static final long INTERVALO_UNIDADE_MS = 200L;

    private final Context context;
    private final String nome;
    @Nullable
    private final CartaBase cartaPartida;
    @Nullable
    private final AcoesMenu menu;
    private final Runnable fechar;

    private View viewCarta;
    private TextView txtNome;
    private TextView txtDescricao;

    private DetalheCartaUI(Context context, String nome, @Nullable CartaBase cartaPartida,
                           @Nullable AcoesMenu menu, Runnable fechar) {
        this.context = context;
        this.nome = nome;
        this.cartaPartida = cartaPartida;
        this.menu = menu;
        this.fechar = fechar;
    }

    /** Detalhe no menu, com evoluir e desequipar. */
    public static void mostrarNoMenu(ConstraintLayout host, String nome, AcoesMenu menu, Runnable fechar) {
        new DetalheCartaUI(host.getContext(), nome, null, menu, fechar)
                .montar(host, Progresso.getTalentoEquipado(nome));
    }

    /** Detalhe na partida: usa os usos restantes e os bônus atuais da carta. */
    public static void mostrarNaPartida(ConstraintLayout host, CartaBase carta,
                                        @Nullable Baralho.TalentoDados talento, Runnable fechar) {
        new DetalheCartaUI(host.getContext(), carta.nome, carta, null, fechar).montar(host, talento);
    }

    // ===================== Montagem =====================

    private void montar(ConstraintLayout host, @Nullable Baralho.TalentoDados talento) {
        host.removeAllViews();

        int espaco = px(ESPACO_DP);
        int larguraPainel = Math.min(px(LARGURA_PAINEL_DP),
                context.getResources().getDisplayMetrics().widthPixels - 2 * espaco);
        int larguraCarta = Math.round(larguraPainel * PROPORCAO_CARTA);
        int alturaCarta = Math.round(larguraCarta * TamanhoUI.altura / (float) Math.max(1, TamanhoUI.largura));
        int saliencia = px(SALIENCIA_DP);
        int alturaFaixa = px(ALTURA_FAIXA_DP);
        int alturaFilete = px(2);
        int recuoAoLadoDaCarta = espaco + larguraCarta + espaco;

        FrameLayout raiz = new FrameLayout(context);
        raiz.setClipChildren(false);
        raiz.setClipToPadding(false);

        LinearLayout painel = new LinearLayout(context);
        painel.setOrientation(LinearLayout.VERTICAL);
        painel.setBackgroundResource(R.drawable.bg_painel_menu);
        int borda = Math.max(1, px(1));
        painel.setPadding(borda, borda, borda, borda);
        painel.setElevation(px(12));
        painel.setClickable(true);   // tocar no painel não fecha: só fora dele ou no X
        FrameLayout.LayoutParams paramsPainel = new FrameLayout.LayoutParams(
                larguraPainel, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsPainel.topMargin = saliencia;
        raiz.addView(painel, paramsPainel);

        painel.addView(criarFaixa(recuoAoLadoDaCarta),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, alturaFaixa));
        painel.addView(PainelMenu.criarFileteDestaque(context),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, alturaFilete));

        // Ao lado da carta: o nível. A linha acaba junto com a base da carta.
        FrameLayout aoLado = new FrameLayout(context);
        aoLado.setClipChildren(false);   // o selo cresce ao evoluir
        aoLado.setClipToPadding(false);
        aoLado.setPadding(recuoAoLadoDaCarta, 0, espaco, 0);
        View bloco = null;
        if (isUnidade()) {
            bloco = criarBlocoUnidade(larguraPainel - 2 * borda - recuoAoLadoDaCarta - espaco);
        } else if (Progresso.temNivel(nome)) {
            bloco = criarBlocoNivel();
        }
        if (bloco != null) {
            aoLado.addView(bloco, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        }
        painel.addView(aoLado, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Math.max(0, alturaCarta - saliencia - borda - alturaFaixa - alturaFilete)));

        // A caixa é separada do texto: ao evoluir, só o texto some e volta.
        FrameLayout caixaDescricao = new FrameLayout(context);
        caixaDescricao.setBackgroundResource(R.drawable.bg_opcao_menu);
        caixaDescricao.setMinimumHeight(px(92));
        caixaDescricao.setPadding(px(14), px(12), px(14), px(12));
        txtDescricao = criarDescricao();
        caixaDescricao.addView(txtDescricao, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        LinearLayout.LayoutParams paramsDescricao = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsDescricao.setMargins(espaco, espaco, espaco, 0);
        painel.addView(caixaDescricao, paramsDescricao);

        if (talento != null) {
            LinearLayout.LayoutParams paramsTalento = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            paramsTalento.setMargins(espaco, px(8), espaco, 0);
            painel.addView(criarLinhaTalento(talento), paramsTalento);
        }
        painel.addView(new View(context), new LinearLayout.LayoutParams(1, espaco));

        viewCarta = criarCarta(larguraCarta, alturaCarta, talento);
        viewCarta.setElevation(px(16));
        FrameLayout.LayoutParams paramsCarta = new FrameLayout.LayoutParams(larguraCarta, alturaCarta);
        paramsCarta.leftMargin = espaco;
        raiz.addView(viewCarta, paramsCarta);

        escreverTextos();
        caixaDescricao.setVisibility(txtDescricao.getVisibility());   // herói não tem descrição
        ajustarNome(larguraPainel - 2 * borda - recuoAoLadoDaCarta - larguraBotaoFechar());

        ConstraintLayout.LayoutParams paramsRaiz = new ConstraintLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsRaiz.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsRaiz.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsRaiz.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsRaiz.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsRaiz.verticalBias = 0.45f;
        host.addView(raiz, paramsRaiz);

        animarEntrada(raiz);
        if (isUnidade()) {
            acompanharUnidade(raiz, aoLado, larguraPainel - 2 * borda - recuoAoLadoDaCarta - espaco);
        }
    }

    private View criarCarta(int largura, int altura, @Nullable Baralho.TalentoDados talento) {
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(largura, altura);
        CartaBase carta = Suporte.criarCarta(nome, context, params, params, Suporte.ModoCarta.PADRAO);
        if (isUnidade()) {
            // A vida atual fica na barra ao lado; o círculo mostraria a vida base da carta.
            carta.view(CartaBase.VIEW_PODER).setVisibility(View.GONE);
            return carta.view(CartaBase.VIEW_CARTA);
        }
        carta.image(CartaBase.VIEW_BORDA).setImageResource(context.getResources().getIdentifier(
                SharedPrefUtil.loadString(context, SharedPrefUtil.PREF_CAPA, "borda_padrao"),
                "drawable", context.getPackageName()));

        TextView txtCooldown = carta.txt(CartaBase.TXT_COOLDOWN);
        Tipo.getTxt(carta.tipo, carta.recarga, carta.vida, txtCooldown, carta.txt(CartaBase.TXT_PODER), null);
        int mana = cartaPartida != null ? cartaPartida.mana : carta.mana;
        carta.txt(CartaBase.TXT_MANA).setText(String.valueOf(mana));
        if ("heroi".equals(carta.tipo)) {
            txtCooldown.setText(String.valueOf(mana));
        }
        Suporte.configRuna(carta.image(CartaBase.VIEW_TIPO), carta.view(CartaBase.VIEW_COOLDOWN),
                carta.view(CartaBase.VIEW_PODER), carta.tipo, false, carta.view(CartaBase.VIEW_MANA), nome);
        if (talento != null) {
            Suporte.mostrarTalento(carta, talento);
        }
        return carta.view(CartaBase.VIEW_CARTA);
    }

    // ===================== Faixa do nome =====================

    private int larguraBotaoFechar() {
        return px(34) + 2 * px(8);
    }

    private View criarFaixa(int recuo) {
        LinearLayout faixa = new LinearLayout(context);
        faixa.setOrientation(LinearLayout.HORIZONTAL);
        faixa.setGravity(Gravity.CENTER_VERTICAL);
        faixa.setBackgroundResource(R.drawable.bg_cabecalho_painel);
        faixa.setPadding(recuo, 0, 0, 0);

        txtNome = new TextView(context);
        txtNome.setTextColor(PainelMenu.cor(context, R.color.ui_texto));
        txtNome.setTypeface(FonteIdioma.getTypefaceComFallback(context,
                R.font.berkshireswash_regular, Typeface.NORMAL));
        txtNome.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        txtNome.setIncludeFontPadding(false);
        txtNome.setShadowLayer(3f, 0f, 2f, 0xAA000000);
        faixa.addView(txtNome, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView botaoFechar = new ImageView(context);
        botaoFechar.setImageResource(R.drawable.ic_fechar);
        botaoFechar.setBackgroundResource(R.drawable.bg_circulo_menu);
        botaoFechar.setPadding(px(6), px(6), px(6), px(6));
        botaoFechar.setContentDescription(Textos.t(Textos.HOME_FECHAR));
        LinearLayout.LayoutParams paramsFechar = new LinearLayout.LayoutParams(px(34), px(34));
        paramsFechar.setMargins(px(8), 0, px(8), 0);
        faixa.addView(botaoFechar, paramsFechar);
        botaoFechar.setOnClickListener(v -> {
            Sons.tocar(Sons.CLIQUE);
            fechar.run();
        });
        return faixa;
    }

    /** O nome fica numa linha, diminuindo a fonte se preciso; só os muito longos usam duas. */
    private void ajustarNome(int larguraDisponivel) {
        float sp = NOME_SP;
        TamanhoUI.aplicarTexto(txtNome, sp);
        while (sp > NOME_MINIMO_SP
                && txtNome.getPaint().measureText(txtNome.getText().toString()) > larguraDisponivel) {
            sp -= 1;
            TamanhoUI.aplicarTexto(txtNome, sp);
        }
        txtNome.setMaxLines(2);
    }

    // ===================== Descrição =====================

    private TextView criarDescricao() {
        TextView txt = new TextView(context);
        txt.setTextColor(PainelMenu.cor(context, R.color.ui_texto));
        txt.setTypeface(FonteIdioma.getTypefaceComFallback(context,
                R.font.averiaseriflibre_regular, Typeface.NORMAL));
        TamanhoUI.aplicarTexto(txt, 16);
        txt.setLineSpacing(0, 1.12f);
        txt.setGravity(Gravity.CENTER);
        return txt;
    }

    private void escreverTextos() {
        if (isUnidade()) {
            txtNome.setText(nomeUnidade());
            txtDescricao.setText(descreverAcoes());
        } else if (cartaPartida != null) {
            Suporte.escreverNomeDescricao(cartaPartida, txtNome, txtDescricao);
        } else {
            Suporte.escreverNomeDescricao(nome, txtNome, txtDescricao);
        }
        // Os números da carta (dano, cura, defesa, usos) ficam em amarelo.
        SpannableStringBuilder texto = new SpannableStringBuilder(txtDescricao.getText());
        Matcher numero = NUMEROS.matcher(texto);
        while (numero.find()) {
            texto.setSpan(new ForegroundColorSpan(PainelMenu.cor(context, R.color.ui_destaque_claro)),
                    numero.start(), numero.end(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        txtDescricao.setText(texto);
    }

    // ===================== Minion e subminion =====================

    /** Unidade inimiga na mesa: não tem nível nem texto próprio, o detalhe mostra vida e ações. */
    private boolean isUnidade() {
        return cartaPartida != null
                && ("unidade".equals(cartaPartida.tipo) || "chefe".equals(cartaPartida.tipo));
    }

    /** "minion4" -> "Minion 4" (igual em todos os idiomas). */
    private String nomeUnidade() {
        String texto = nome.replaceAll("(\\D)(\\d)", "$1 $2");
        return texto.isEmpty() ? texto : texto.substring(0, 1).toUpperCase(Locale.ROOT) + texto.substring(1);
    }

    /** As ações à mostra na carta agora (minion: até 2); vazia se ela não vai agir. */
    private List<AcaoBotChip.Atual> acoesDaUnidade() {
        List<AcaoBotChip.Atual> acoes = new ArrayList<>();
        for (AcaoBotChip.Atual acao : AcaoBotChip.acoesAtuais(cartaPartida)) {
            if (acao.habilidade != HabilidadeUnidade.SEM_ACAO) acoes.add(acao);
        }
        return acoes;
    }

    /**
     * O detalhe pode ficar aberto enquanto o jogo segue (turno do oponente, fim de uma animação):
     * a vida e as ações acompanham a carta, e ele fecha se a unidade sair da mesa.
     */
    private void acompanharUnidade(View raiz, FrameLayout aoLado, int larguraBloco) {
        raiz.postDelayed(new Runnable() {
            private String mostrado = estadoDaUnidade();

            @Override
            public void run() {
                if (!raiz.isAttachedToWindow() || !raiz.isShown()) return;   // já foi fechado
                if (cartaPartida.cemiterio || !nome.equals(cartaPartida.nome)) {
                    fechar.run();
                    return;
                }
                String estado = estadoDaUnidade();
                if (!estado.equals(mostrado)) {
                    mostrado = estado;
                    ViewGroup.LayoutParams params = aoLado.getChildAt(0).getLayoutParams();
                    aoLado.removeAllViews();
                    aoLado.addView(criarBlocoUnidade(larguraBloco), params);
                    escreverTextos();
                }
                raiz.postDelayed(this, INTERVALO_UNIDADE_MS);
            }
        }, INTERVALO_UNIDADE_MS);
    }

    /** Tudo o que o detalhe da unidade mostra, para saber quando redesenhar. */
    private String estadoDaUnidade() {
        StringBuilder estado = new StringBuilder();
        estado.append(cartaPartida.vida).append('/').append(BarraVidaView.vidaMaximaDe(cartaPartida));
        for (AcaoBotChip.Atual acao : acoesDaUnidade()) {
            estado.append('|').append(acao.habilidade).append(':').append(acao.valor).append(':').append(acao.pips);
        }
        return estado.toString();
    }

    /** Barra de vida "atual/máxima" e, embaixo, as pílulas das ações, iguais às da mesa. */
    private View criarBlocoUnidade(int largura) {
        LinearLayout bloco = new LinearLayout(context);
        bloco.setOrientation(LinearLayout.VERTICAL);

        int vida = Math.max(0, cartaPartida.vida);
        int maxima = BarraVidaView.vidaMaximaDe(cartaPartida);
        float fracao = Math.min(1f, vida / (float) maxima);

        FrameLayout caixaVida = new FrameLayout(context);
        caixaVida.setBackgroundResource(R.drawable.bg_barra_xp);
        LinearLayout barra = new LinearLayout(context);
        barra.setWeightSum(1f);
        View preenchimento = new View(context);
        GradientDrawable cor = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                BarraVidaView.corDaVida(fracao));
        // 1dp a menos que o canto de bg_barra_xp (8dp), para encostar na borda por dentro.
        cor.setCornerRadius(7 * context.getResources().getDisplayMetrics().density);
        preenchimento.setBackground(cor);
        barra.addView(preenchimento, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, fracao));
        FrameLayout.LayoutParams paramsBarra = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        int borda = Math.round(context.getResources().getDisplayMetrics().density);
        paramsBarra.setMargins(borda, borda, borda, borda);
        caixaVida.addView(barra, paramsBarra);
        StrokeTextView txtVida = criarNumero(17);
        txtVida.setText(vida + "/" + maxima);
        caixaVida.addView(txtVida, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        bloco.addView(caixaVida, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(28)));

        List<AcaoBotChip.Atual> acoes = acoesDaUnidade();
        if (!acoes.isEmpty()) {
            LinearLayout linha = new LinearLayout(context);
            linha.setGravity(Gravity.CENTER);
            int espaco = px(8);
            float larguraMaxima = (largura - espaco * (acoes.size() - 1)) / (float) acoes.size();
            for (int i = 0; i < acoes.size(); i++) {
                LinearLayout.LayoutParams paramsPilula = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                paramsPilula.setMarginStart(i > 0 ? espaco : 0);
                linha.addView(AcaoBotChip.criarPilula(context, acoes.get(i), px(36), larguraMaxima), paramsPilula);
            }
            LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            paramsLinha.topMargin = px(12);
            bloco.addView(linha, paramsLinha);
        }
        return bloco;
    }

    /** Cada ação: o nome na cor dela e, embaixo, o que ela faz com os números atuais. */
    private CharSequence descreverAcoes() {
        SpannableStringBuilder texto = new SpannableStringBuilder();
        List<AcaoBotChip.Atual> acoes = acoesDaUnidade();
        if (acoes.isEmpty()) {
            acrescentarAcao(texto, Textos.t(Textos.ACAO_BOT_INFO_SEM_ACAO_TITULO),
                    PainelMenu.cor(context, R.color.ui_destaque_claro), AcaoBotChip.explicacaoDe(context, cartaPartida, null));
        }
        for (AcaoBotChip.Atual acao : acoes) {
            acrescentarAcao(texto, AcaoBotChip.rotuloDe(context, acao.habilidade),
                    AcaoBotChip.corDe(acao.habilidade, acao.valor),
                    AcaoBotChip.explicacaoDe(context, cartaPartida, acao));
        }
        return texto;
    }

    private void acrescentarAcao(SpannableStringBuilder texto, String titulo, int cor, String explicacao) {
        if (texto.length() > 0) texto.append("\n\n");
        int inicio = texto.length();
        texto.append(titulo);
        texto.setSpan(new ForegroundColorSpan(cor), inicio, texto.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        texto.setSpan(new StyleSpan(Typeface.BOLD), inicio, texto.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        texto.setSpan(new RelativeSizeSpan(1.15f), inicio, texto.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        texto.append("\n").append(explicacao);
    }

    // ===================== Nível =====================

    /**
     * Selo do nível com a barra de XP ao lado. No menu, com a barra cheia, aparece embaixo o botão
     * "Evoluir (custo)"; no modo desenvolvedor, enquanto ela não enche, o botão que dá XP.
     */
    private View criarBlocoNivel() {
        LinearLayout bloco = new LinearLayout(context);
        bloco.setOrientation(LinearLayout.VERTICAL);
        bloco.setClipChildren(false);

        LinearLayout linha = new LinearLayout(context);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(Gravity.CENTER_VERTICAL);
        linha.setClipChildren(false);
        bloco.addView(linha, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        StrokeTextView selo = criarNumero(19);
        selo.setBackgroundResource(R.drawable.level);
        selo.setGravity(Gravity.CENTER);
        linha.addView(selo, new LinearLayout.LayoutParams(px(46), px(46)));

        LinearLayout textos = new LinearLayout(context);
        textos.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams paramsTextos = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        paramsTextos.setMarginStart(px(8));
        linha.addView(textos, paramsTextos);

        LinearLayout legenda = new LinearLayout(context);
        legenda.setOrientation(LinearLayout.HORIZONTAL);
        legenda.setGravity(Gravity.CENTER_VERTICAL);
        TextView txtRotulo = criarTexto(15, R.color.ui_destaque_claro, Typeface.BOLD);
        legenda.addView(txtRotulo, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        StrokeTextView txtXp = criarNumero(14);
        legenda.addView(txtXp);
        textos.addView(legenda);

        LinearLayout barra = new LinearLayout(context);
        barra.setBackgroundResource(R.drawable.bg_barra_xp);
        barra.setWeightSum(1f);
        View preenchimento = new View(context);
        preenchimento.setBackgroundResource(R.drawable.bg_barra_xp_preenchida);
        barra.addView(preenchimento, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0f));
        LinearLayout.LayoutParams paramsBarra = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, px(13));
        paramsBarra.topMargin = px(5);
        textos.addView(barra, paramsBarra);

        // Botão de evoluir: "Evoluir  100 (moeda)".
        LinearLayout botaoEvoluir = new LinearLayout(context);
        botaoEvoluir.setGravity(Gravity.CENTER);
        TextView txtEvoluir = new TextView(context);
        txtEvoluir.setText(Textos.t(Textos.PROGRESSO_EVOLUIR));
        txtEvoluir.setTextColor(PainelMenu.cor(context, R.color.ui_botao_texto));
        txtEvoluir.setTypeface(FonteIdioma.getTypefaceComFallback(context,
                R.font.berkshireswash_regular, Typeface.NORMAL));
        txtEvoluir.setIncludeFontPadding(false);
        txtEvoluir.setMaxLines(1);
        txtEvoluir.setShadowLayer(3f, 0f, 2f, 0xCC000000);
        TamanhoUI.aplicarTexto(txtEvoluir, 18);
        botaoEvoluir.addView(txtEvoluir);
        StrokeTextView txtCusto = criarNumero(16);
        LinearLayout.LayoutParams paramsCusto = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsCusto.setMarginStart(px(10));
        botaoEvoluir.addView(txtCusto, paramsCusto);
        ImageView moeda = new ImageView(context);
        moeda.setImageResource(R.drawable.ic_nav_moeda);
        LinearLayout.LayoutParams paramsMoeda = new LinearLayout.LayoutParams(px(22), px(22));
        paramsMoeda.setMarginStart(px(4));
        botaoEvoluir.addView(moeda, paramsMoeda);
        LinearLayout.LayoutParams paramsEvoluir = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, px(38));
        paramsEvoluir.topMargin = px(8);
        bloco.addView(botaoEvoluir, paramsEvoluir);

        TextView botaoXp = criarTexto(15, R.color.ui_texto, Typeface.BOLD);
        botaoXp.setText(Textos.t(Textos.PROGRESSO_COMPRAR_XP, Progresso.XP_POR_COMPRA));
        botaoXp.setGravity(Gravity.CENTER);
        botaoXp.setPadding(px(16), 0, px(16), 0);
        botaoXp.setBackgroundResource(R.drawable.bg_botao_xp);
        LinearLayout.LayoutParams paramsXp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, px(34));
        paramsXp.gravity = Gravity.END;
        paramsXp.topMargin = px(8);
        bloco.addView(botaoXp, paramsXp);

        Runnable atualizar = () -> {
            boolean maximo = Progresso.nivelMaximo(nome);
            boolean evoluir = menu != null && Progresso.podeEvoluir(nome);
            int xp = Progresso.getXpNoNivel(nome);
            int total = Progresso.getXpDoNivel(nome);
            selo.setText(String.valueOf(Progresso.getNivel(nome)));
            txtRotulo.setText(maximo ? Textos.t(Textos.PROGRESSO_NIVEL_MAX) : Textos.t(Textos.HOME_NIVEL).trim());
            txtXp.setText(maximo ? "" : Textos.t(Textos.PROGRESSO_XP, xp, total));
            LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) preenchimento.getLayoutParams();
            p.weight = maximo ? 1f : xp / (float) Math.max(1, total);
            preenchimento.setLayoutParams(p);

            botaoEvoluir.setVisibility(evoluir ? View.VISIBLE : View.GONE);
            if (evoluir) {
                // Amarelo com ouro suficiente, cinza quando falta ouro.
                int custo = Progresso.getCustoEvoluir(nome);
                botaoEvoluir.setBackgroundResource(Progresso.getOuro() >= custo
                        ? R.drawable.btn_evoluir_ativo : R.drawable.btn_evoluir_inativo);
                txtCusto.setText(String.valueOf(custo));
            }
            botaoXp.setVisibility(menu != null && menu.modoDev() && !maximo && !evoluir
                    ? View.VISIBLE : View.GONE);
        };
        atualizar.run();

        if (menu != null) {
            botaoXp.setOnClickListener(v -> {
                if (!menu.modoDev()) return;
                Progresso.ganharXp(nome, Progresso.XP_POR_COMPRA);
                Sons.tocar(Sons.CLIQUE);
                atualizar.run();
            });
            botaoEvoluir.setOnClickListener(v -> evoluir(selo, atualizar));
        }
        return bloco;
    }

    private void evoluir(View selo, Runnable atualizar) {
        Progresso.ResultadoEvolucao resultado = Progresso.evoluir(nome);
        if (resultado == Progresso.ResultadoEvolucao.OURO_INSUFICIENTE) {
            Suporte.mensagem(context, Textos.t(Textos.PROGRESSO_OURO_INSUFICIENTE));
            return;
        }
        if (resultado != Progresso.ResultadoEvolucao.EVOLUIU) {
            return;
        }
        Sons.tocar(Sons.CURA);
        Suporte.mensagem(context, Textos.t(Textos.PROGRESSO_SUBIU_NIVEL, Progresso.getNivel(nome)));
        selo.animate().scaleX(1.35f).scaleY(1.35f).setDuration(160).withEndAction(() ->
                selo.animate().scaleX(1f).scaleY(1f).setDuration(220).start()).start();
        atualizar.run();
        menu.aoEvoluir();
        animarEvolucao();
    }

    // ===================== Talento =====================

    /** Talento equipado: ícone, nome e efeito; no menu, também o botão "Desequipar". */
    private View criarLinhaTalento(Baralho.TalentoDados talento) {
        LinearLayout linha = new LinearLayout(context);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(Gravity.CENTER_VERTICAL);
        linha.setBackgroundResource(R.drawable.bg_opcao_menu);
        linha.setPadding(px(10), px(8), px(10), px(8));

        ImageView icone = new ImageView(context);
        icone.setBackgroundResource(R.drawable.bg_circulo_menu);
        icone.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icone.setPadding(px(4), px(4), px(4), px(4));
        int resId = context.getResources().getIdentifier(talento.asset, "drawable", context.getPackageName());
        icone.setImageResource(resId != 0 ? resId : R.drawable.talento1);
        linha.addView(icone, new LinearLayout.LayoutParams(px(42), px(42)));

        LinearLayout textos = new LinearLayout(context);
        textos.setOrientation(LinearLayout.VERTICAL);
        TextView titulo = criarTexto(15, R.color.ui_destaque_claro, Typeface.BOLD);
        titulo.setText(talento.nome);
        textos.addView(titulo);
        TextView efeito = criarTexto(12, R.color.ui_texto, Typeface.NORMAL);
        efeito.setText(talento.descricao);
        LinearLayout.LayoutParams paramsEfeito = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsEfeito.topMargin = px(2);
        textos.addView(efeito, paramsEfeito);
        LinearLayout.LayoutParams paramsTextos = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        paramsTextos.setMarginStart(px(10));
        linha.addView(textos, paramsTextos);

        if (menu != null) {
            TextView desequipar = new TextView(context);
            desequipar.setText(Textos.t(Textos.TALENTO_DESEQUIPAR));
            desequipar.setGravity(Gravity.CENTER);
            desequipar.setTextColor(PainelMenu.cor(context, R.color.ui_botao_texto));
            desequipar.setTypeface(FonteIdioma.getTypefaceComFallback(context,
                    R.font.berkshireswash_regular, Typeface.NORMAL));
            TamanhoUI.aplicarTexto(desequipar, 14);
            desequipar.setMaxLines(1);
            desequipar.setShadowLayer(2f, 0f, 1f, 0xAA000000);
            desequipar.setBackgroundResource(R.drawable.btn_jogar_compacto);
            desequipar.setPadding(px(10), 0, px(10), 0);
            LinearLayout.LayoutParams paramsBotao = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, px(36));
            paramsBotao.setMarginStart(px(8));
            linha.addView(desequipar, paramsBotao);
            desequipar.setOnClickListener(v -> {
                Sons.tocar(Sons.CLIQUE);
                menu.desequiparTalento();
            });
        }
        return linha;
    }

    // ===================== Animações =====================

    /** O painel abre com um leve zoom e a carta chega logo depois, por cima dele. */
    private void animarEntrada(View raiz) {
        raiz.setAlpha(0f);
        raiz.setScaleX(0.9f);
        raiz.setScaleY(0.9f);
        raiz.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200)
                .setInterpolator(new DecelerateInterpolator()).start();
        viewCarta.setTranslationY(px(16));
        viewCarta.setScaleX(0.9f);
        viewCarta.setScaleY(0.9f);
        viewCarta.animate().translationY(0f).scaleX(1f).scaleY(1f).setStartDelay(80).setDuration(280)
                .setInterpolator(new OvershootInterpolator(1.8f)).start();
    }

    /**
     * Subiu de nível: a carta dá um pulso com um brilho dourado por cima e o texto da descrição
     * troca para os valores do novo nível com um fade rápido.
     */
    private void animarEvolucao() {
        ViewGroup grupo = (ViewGroup) viewCarta;
        View brilho = new View(context);
        GradientDrawable halo = new GradientDrawable();
        halo.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        int claro = PainelMenu.cor(context, R.color.ui_destaque_claro);
        halo.setGradientRadius(Math.max(grupo.getWidth(), grupo.getHeight()) * 0.75f);
        halo.setColors(new int[]{EstiloUI.alfa(claro, 0), EstiloUI.alfa(claro, 0x55),
                EstiloUI.alfa(EstiloUI.de(context) == EstiloUI.ATUAL ? 0xFFFFC94A : claro, 0xCC)});
        halo.setStroke(px(3), claro);
        brilho.setBackground(halo);
        brilho.setAlpha(0f);
        brilho.setElevation(px(4));
        grupo.addView(brilho, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        brilho.animate().alpha(1f).setDuration(180).withEndAction(() ->
                brilho.animate().alpha(0f).setDuration(520).withEndAction(() ->
                        grupo.removeView(brilho)).start()).start();

        viewCarta.animate().cancel();
        viewCarta.setTranslationY(0f);
        viewCarta.animate().scaleX(1.06f).scaleY(1.06f).setStartDelay(0).setDuration(180)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> viewCarta.animate().scaleX(1f).scaleY(1f).setDuration(320)
                        .setInterpolator(new OvershootInterpolator(1.4f)).start())
                .start();

        txtDescricao.animate().cancel();
        txtDescricao.animate().alpha(0f).setDuration(140).withEndAction(() -> {
            escreverTextos();
            txtDescricao.animate().alpha(1f).setDuration(260).start();
        }).start();
    }

    // ===================== Utilitários =====================

    private TextView criarTexto(float sp, int cor, int estilo) {
        TextView texto = new TextView(context);
        texto.setTypeface(FonteIdioma.getTypefaceComFallback(context, R.font.averiaseriflibre_regular, estilo));
        texto.setTextColor(PainelMenu.cor(context, cor));
        texto.setIncludeFontPadding(false);
        TamanhoUI.aplicarTexto(texto, sp);
        return texto;
    }

    /** Número no estilo dos números da carta: fonte lugate com contorno. */
    private StrokeTextView criarNumero(float sp) {
        StrokeTextView numero = new StrokeTextView(context);
        numero.setTypeface(ResourcesCompat.getFont(context, R.font.lugate_regular));
        numero.setTextColor(PainelMenu.cor(context, R.color.white));
        numero.setIncludeFontPadding(false);
        numero.setMaxLines(1);
        numero.setTextSize(TypedValue.COMPLEX_UNIT_PX, TamanhoUI.textoPx(context, sp));
        return numero;
    }

    private int px(float dp) {
        return TamanhoUI.px(context, dp);
    }
}
