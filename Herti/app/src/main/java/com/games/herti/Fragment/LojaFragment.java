package com.games.herti.Fragment;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import com.games.herti.Baralho;
import com.games.herti.MenuActivity;
import com.games.herti.Ferramentas.EstiloUI;
import com.games.herti.Ferramentas.FonteIdioma;
import com.games.herti.Ferramentas.PainelMenu;
import com.games.herti.Ferramentas.Progresso;
import com.games.herti.Ferramentas.Sons;
import com.games.herti.Ferramentas.Suporte;
import com.games.herti.Ferramentas.TamanhoUI;
import com.games.herti.Ferramentas.Textos;
import com.games.herti.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Loja (aba da direita): 3 pacotes de cartas de cristal — quanto maior, mais barata sai cada uma —
 * e as ofertas de moedas. A carta de cristal é um coringa: serve para evoluir qualquer carta.
 */
public class LojaFragment extends Fragment {
    private static final int COLUNAS_RESULTADO = 4;
    private static final String[] NOMES_PACOTES = {Textos.LOJA_PEQUENO, Textos.LOJA_MEDIO, Textos.LOJA_GRANDE};

    private LinearLayout viewPrincipal;
    private FrameLayout overlayAbertura;
    private boolean abrindo;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_deck, container, false);
        TamanhoUI.aplicarLayout(view);
        viewPrincipal = view.findViewById(R.id.viewPrincipal);
        montarTela();
        return view;
    }

    @Override
    public void onDestroyView() {
        fecharOverlay();
        super.onDestroyView();
    }

    // ===== Tela =====

    private void montarTela() {
        if (viewPrincipal == null || !isAdded()) return;
        viewPrincipal.removeAllViews();
        int margem = getDp(16);
        viewPrincipal.setPadding(margem, getDp(20), margem, getDp(24));
        int larguraPainel = Math.min(getResources().getDisplayMetrics().widthPixels - 2 * margem, getDp(460));

        // --- Pacotes de cartas de cristal, com o saldo na faixa do título ---
        LinearLayout painelCartas = criarPainel(Textos.t(Textos.LOJA_CRISTAIS_TITULO));
        mostrarSaldoCristais(painelCartas);
        LinearLayout conteudoCartas = PainelMenu.conteudo(painelCartas);
        LinearLayout linha = new LinearLayout(requireContext());
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setClipChildren(false);
        linha.setClipToPadding(false);
        int espaco = getDp(8);
        int larguraConteudo = larguraPainel - 2 * getDp(1) - 2 * getDp(14);
        int larguraItem = (larguraConteudo - 2 * espaco) / 3;
        for (int i = 0; i < Progresso.PACOTES_CRISTAIS.length; i++) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(larguraItem, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) params.setMarginStart(espaco);
            linha.addView(criarPacoteCristais(i, larguraItem), params);
        }
        LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsLinha.topMargin = getDp(10);
        conteudoCartas.addView(linha, paramsLinha);
        viewPrincipal.addView(painelCartas, new LinearLayout.LayoutParams(larguraPainel, LinearLayout.LayoutParams.WRAP_CONTENT));

        // --- Pacote de talentos (desligado: talentos só durante a partida) ---
        if (Progresso.TALENTOS_NO_MENU) {
            LinearLayout painelTalentos = criarPainel(Textos.t(Textos.LOJA_PACOTE_TALENTOS));
            PainelMenu.conteudo(painelTalentos).addView(criarPacoteTalentos());
            LinearLayout.LayoutParams paramsTalentos = new LinearLayout.LayoutParams(larguraPainel, LinearLayout.LayoutParams.WRAP_CONTENT);
            paramsTalentos.topMargin = getDp(22);
            viewPrincipal.addView(painelTalentos, paramsTalentos);
        }

        // --- Moedas: 3 ofertas, cada uma rende mais ouro por real que a anterior ---
        LinearLayout painelMoedas = criarPainel(Textos.t(Textos.LOJA_MOEDAS));
        LinearLayout conteudoMoedas = PainelMenu.conteudo(painelMoedas);
        LinearLayout linhaMoedas = new LinearLayout(requireContext());
        linhaMoedas.setOrientation(LinearLayout.HORIZONTAL);
        linhaMoedas.setClipChildren(false);
        linhaMoedas.setClipToPadding(false);
        for (int i = 0; i < Progresso.OFERTAS_OURO.length; i++) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(larguraItem, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) params.setMarginStart(espaco);
            linhaMoedas.addView(criarOfertaOuro(i, larguraItem), params);
        }
        LinearLayout.LayoutParams paramsLinhaMoedas = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsLinhaMoedas.topMargin = getDp(10);
        conteudoMoedas.addView(linhaMoedas, paramsLinhaMoedas);
        LinearLayout.LayoutParams paramsMoedas = new LinearLayout.LayoutParams(larguraPainel, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsMoedas.topMargin = getDp(22);
        viewPrincipal.addView(painelMoedas, paramsMoedas);

        FonteIdioma.aplicarFonteSistemaQuandoNecessario(viewPrincipal);
    }

    /** Coluna de um pacote: arte (1, 2 ou 3 cartas de cristal em leque), nome, quantidade e o botão de preço. */
    private View criarPacoteCristais(int indice, int largura) {
        Progresso.Pacote pacote = Progresso.PACOTES_CRISTAIS[indice];
        FrameLayout moldura = new FrameLayout(requireContext());
        moldura.setClipChildren(false);
        moldura.setClipToPadding(false);

        LinearLayout item = new LinearLayout(requireContext());
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(getDp(4), getDp(10), getDp(4), getDp(8));
        item.setBackground(criarFundoItem(indice == Progresso.PACOTES_CRISTAIS.length - 1));
        item.setClipChildren(false);

        int alturaArte = Math.round(largura * 0.95f);
        // Largura útil = coluna menos o padding do item: o leque inteiro cabe dentro do fundo.
        item.addView(criarArtePacote(R.drawable.carta_de_cristal, indice + 1, largura - getDp(8), alturaArte),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, alturaArte));

        TextView nome = criarTexto(Textos.t(NOMES_PACOTES[indice]), 14, R.color.ui_texto, true);
        item.addView(nome, paramsCentro(getDp(6)));
        TextView qtd = criarTexto(Textos.t(Textos.LOJA_CRISTAIS, pacote.quantidade), 12, R.color.ui_destaque_claro, true);
        item.addView(qtd, paramsCentro(getDp(1)));

        View botao = criarBotaoPreco(pacote.custo);
        LinearLayout.LayoutParams paramsBotao = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, getDp(38));
        paramsBotao.topMargin = getDp(8);
        item.addView(botao, paramsBotao);
        botao.setOnClickListener(v -> comprarPacoteCristais(indice, moldura));

        moldura.addView(item, new FrameLayout.LayoutParams(largura, FrameLayout.LayoutParams.WRAP_CONTENT));

        // Vantagem dos maiores: desconto por carta em relação ao pacote pequeno.
        int desconto = pacote.descontoSobre(Progresso.PACOTES_CRISTAIS[0]);
        if (desconto > 0) {
            TextView selo = criarTexto("-" + desconto + "%", 13, R.color.white, false);
            selo.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lugate_regular));
            selo.setIncludeFontPadding(false);
            selo.setPadding(getDp(7), getDp(3), getDp(7), getDp(3));
            GradientDrawable fundo = new GradientDrawable();
            fundo.setCornerRadius(getDp(9));
            fundo.setColor(0xFF2E9E4F);
            fundo.setStroke(getDp(1.5f), 0xFF0F3A1C);
            selo.setBackground(fundo);
            selo.setRotation(8f);
            Suporte.marcarViewCarta(selo);
            FrameLayout.LayoutParams paramsSelo = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
            paramsSelo.setMargins(0, -getDp(8), -getDp(6), 0);
            moldura.addView(selo, paramsSelo);
        }
        return moldura;
    }

    /** Coluna de uma oferta de moedas: monte de moedas, quantidade e o preço em reais. */
    private View criarOfertaOuro(int indice, int largura) {
        Progresso.OfertaOuro oferta = Progresso.OFERTAS_OURO[indice];
        FrameLayout moldura = new FrameLayout(requireContext());
        moldura.setClipChildren(false);
        moldura.setClipToPadding(false);

        LinearLayout item = new LinearLayout(requireContext());
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(getDp(4), getDp(10), getDp(4), getDp(8));
        item.setBackground(criarFundoItem(indice == Progresso.OFERTAS_OURO.length - 1));
        item.setClipChildren(false);

        int alturaArte = Math.round(largura * 0.8f);
        int[] moedasPorOferta = {3, 6, 10};
        item.addView(criarArteMoedas(moedasPorOferta[Math.min(indice, 2)], largura - getDp(8), alturaArte),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, alturaArte));

        TextView qtd = criarTexto(java.text.NumberFormat.getIntegerInstance(new java.util.Locale("pt", "BR"))
                .format(oferta.ouro), 20, R.color.ui_destaque_claro, false);
        qtd.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lugate_regular));
        qtd.setShadowLayer(2f, 0f, 1f, 0xAA000000);
        Suporte.marcarViewCarta(qtd);
        item.addView(qtd, paramsCentro(getDp(6)));

        // Preço em reais no botão laranja (sem a moeda do jogo).
        LinearLayout botao = new LinearLayout(requireContext());
        botao.setGravity(Gravity.CENTER);
        botao.setBackgroundResource(R.drawable.btn_jogar_compacto);
        botao.setClickable(true);
        botao.setPadding(getDp(4), 0, getDp(4), 0);
        TextView preco = new TextView(requireContext());
        preco.setText(java.text.NumberFormat.getCurrencyInstance(new java.util.Locale("pt", "BR"))
                .format(oferta.precoCentavos / 100.0).replace('\u00A0', ' '));
        preco.setTextColor(ContextCompat.getColor(requireContext(), R.color.ui_botao_texto));
        preco.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lugate_regular));
        preco.setIncludeFontPadding(false);
        preco.setMaxLines(1);
        preco.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        preco.setShadowLayer(2f, 0f, 1f, 0xAA000000);
        Suporte.marcarViewCarta(preco);
        botao.addView(preco);
        LinearLayout.LayoutParams paramsBotao = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, getDp(38));
        paramsBotao.topMargin = getDp(8);
        item.addView(botao, paramsBotao);
        botao.setOnClickListener(v -> comprarOfertaOuro(indice));

        moldura.addView(item, new FrameLayout.LayoutParams(largura, FrameLayout.LayoutParams.WRAP_CONTENT));

        // Vantagem das maiores: ouro a mais por real em relação à primeira.
        int bonus = oferta.bonusSobre(Progresso.OFERTAS_OURO[0]);
        if (bonus > 0) {
            TextView selo = criarTexto("+" + bonus + "%", 13, R.color.white, false);
            selo.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lugate_regular));
            selo.setIncludeFontPadding(false);
            selo.setPadding(getDp(7), getDp(3), getDp(7), getDp(3));
            GradientDrawable fundo = new GradientDrawable();
            fundo.setCornerRadius(getDp(9));
            fundo.setColor(0xFF2E9E4F);
            fundo.setStroke(getDp(1.5f), 0xFF0F3A1C);
            selo.setBackground(fundo);
            selo.setRotation(8f);
            Suporte.marcarViewCarta(selo);
            FrameLayout.LayoutParams paramsSelo = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
            paramsSelo.setMargins(0, -getDp(8), -getDp(6), 0);
            moldura.addView(selo, paramsSelo);
        }
        return moldura;
    }

    /** Monte de moedas em pirâmide (base mais larga), feito com o ícone da moeda do jogo. */
    private View criarArteMoedas(int quantidade, int largura, int altura) {
        FrameLayout box = new FrameLayout(requireContext());
        box.setClipChildren(false);
        int[] fileiras = quantidade <= 3 ? new int[]{2, 1} : quantidade <= 6 ? new int[]{3, 2, 1} : new int[]{4, 3, 2, 1};
        int base = fileiras[0];
        int tam = Math.min(Math.round(largura / (base * 0.78f + 0.3f)), Math.round(altura / (fileiras.length * 0.62f + 0.5f)));
        int passoX = Math.round(tam * 0.78f);
        int passoY = Math.round(tam * 0.62f);
        int alturaMonte = tam + passoY * (fileiras.length - 1);
        int topoMonte = (altura - alturaMonte) / 2;
        for (int f = 0; f < fileiras.length; f++) {
            int n = fileiras[f];
            int larguraFileira = tam + passoX * (n - 1);
            int esquerda = (largura - larguraFileira) / 2;
            int topo = topoMonte + alturaMonte - tam - f * passoY;
            for (int i = 0; i < n; i++) {
                ImageView moeda = new ImageView(requireContext());
                moeda.setImageResource(R.drawable.ic_nav_moeda);
                moeda.setScaleType(ImageView.ScaleType.FIT_CENTER);
                FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(tam, tam, Gravity.TOP | Gravity.START);
                p.leftMargin = esquerda + i * passoX;
                p.topMargin = topo;
                box.addView(moeda, p);
            }
        }
        return box;
    }

    private void comprarOfertaOuro(int indice) {
        if (abrindo) return;
        // TODO cobrança: abrir o Google Play Billing e só creditar depois da compra confirmada.
        Progresso.comprarOfertaOuro(indice);
        Sons.tocar(Sons.MOEDA);
        Suporte.mensagem(requireContext(), Textos.t(Textos.PROGRESSO_OURO_GANHO, Progresso.OFERTAS_OURO[indice].ouro));
        montarTela();
    }

    /** Linha do pacote de talentos: arte à esquerda, texto no meio e o preço à direita. */
    private View criarPacoteTalentos() {
        Progresso.Pacote pacote = Progresso.PACOTE_TALENTOS;
        LinearLayout item = new LinearLayout(requireContext());
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(getDp(8), getDp(8), getDp(10), getDp(8));
        item.setBackground(criarFundoItem(false));

        int tamArte = getDp(84);
        item.addView(criarArteTalentos(tamArte), new LinearLayout.LayoutParams(tamArte, tamArte));

        LinearLayout textos = new LinearLayout(requireContext());
        textos.setOrientation(LinearLayout.VERTICAL);
        TextView titulo = criarTexto(Textos.t(Textos.LOJA_TALENTOS, pacote.quantidade), 16, R.color.ui_texto, true);
        titulo.setGravity(Gravity.START);
        textos.addView(titulo);
        TextView desc = criarTexto(Textos.t(Textos.LOJA_DICA_TALENTOS), 12, R.color.ui_texto_apagado, false);
        desc.setGravity(Gravity.START);
        textos.addView(desc);
        LinearLayout.LayoutParams paramsTextos = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        paramsTextos.setMarginStart(getDp(10));
        paramsTextos.setMarginEnd(getDp(10));
        item.addView(textos, paramsTextos);

        View botao = criarBotaoPreco(pacote.custo);
        item.addView(botao, new LinearLayout.LayoutParams(getDp(96), getDp(40)));
        botao.setOnClickListener(v -> comprarPacoteTalentos(item));
        return item;
    }

    // Talentos espalhados sem simetria e sem se encostar: {x, y, tamanho, rotação}.
    // x/y e tamanho são frações do quadrado; cada um cabe no quadrado (|x| + tamanho/2 <= 0,5)
    // e há folga entre todos os pares (distância > soma dos raios).
    private static final String[] TALENTOS_ARTE = {"talento5", "talento2", "talento3", "talento6", "talento4", "talento1"};
    private static final float[][] TALENTOS_POS = {
            {-0.12f, -0.10f, 0.44f, 0f},
            {0.30f, -0.32f, 0.30f, 10f},
            {0.33f, 0.02f, 0.26f, -8f},
            {0.22f, 0.33f, 0.32f, 6f},
            {-0.16f, 0.34f, 0.26f, -12f},
            {-0.39f, 0.14f, 0.20f, 14f},
    };

    /** Arte do pacote de talentos: todos os ícones espalhados, cada um de um tamanho, sem moldura. */
    private View criarArteTalentos(int tam) {
        FrameLayout box = new FrameLayout(requireContext());
        box.setClipChildren(false);
        box.setClipToPadding(false);
        for (int i = 0; i < TALENTOS_ARTE.length; i++) {
            float[] p = TALENTOS_POS[i];
            int lado = Math.round(tam * p[2]);
            ImageView icone = criarIconeTalento(TALENTOS_ARTE[i], lado, getDp(3));
            icone.setTranslationX(p[0] * tam);
            icone.setTranslationY(p[1] * tam);
            icone.setRotation(p[3]);
            box.addView(icone, new FrameLayout.LayoutParams(lado, lado, Gravity.CENTER));
        }
        return box;
    }

    /** Ícone redondo de talento com sombra circular (sem borda). */
    private ImageView criarIconeTalento(String asset, int lado, int elevacao) {
        ImageView icone = new ImageView(requireContext());
        icone.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int resId = getResources().getIdentifier(asset, "drawable", requireContext().getPackageName());
        icone.setImageResource(resId != 0 ? resId : R.drawable.talento1);
        icone.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        icone.setElevation(elevacao);
        return icone;
    }

    /** Pacotes em leque: 1, 2 ou 3 cópias da arte, levemente giradas. */
    private View criarArtePacote(int arte, int copias, int largura, int altura) {
        FrameLayout box = new FrameLayout(requireContext());
        box.setClipChildren(false);
        // Tamanho escolhido para que o leque (cópias deslocadas e giradas) não passe da largura.
        int tam = Math.round(Math.min(largura, altura) * (copias == 1 ? 0.92f : copias == 2 ? 0.76f : 0.66f));
        float[] rot = copias == 1 ? new float[]{0f} : copias == 2 ? new float[]{-10f, 8f} : new float[]{-14f, 12f, 0f};
        float[] desloc = copias == 1 ? new float[]{0f} : copias == 2 ? new float[]{-0.11f, 0.11f} : new float[]{-0.19f, 0.19f, 0f};
        for (int i = 0; i < copias; i++) {
            ImageView img = new ImageView(requireContext());
            img.setImageResource(arte);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setRotation(rot[i]);
            img.setTranslationX(desloc[i] * tam);
            box.addView(img, new FrameLayout.LayoutParams(tam, tam, Gravity.CENTER));
        }
        return box;
    }

    private static final int OURO_BOTAO = 1000;

    /** "+1000 (moeda)": adiciona ouro na hora. Não usado: foi para a janela de desenvolvedor. */
    @SuppressWarnings("unused")
    private View criarBotaoGanharOuro() {
        LinearLayout botao = new LinearLayout(requireContext());
        botao.setOrientation(LinearLayout.HORIZONTAL);
        botao.setGravity(Gravity.CENTER);
        botao.setBackgroundResource(R.drawable.btn_jogar_compacto);
        botao.setClickable(true);
        botao.setPadding(getDp(8), 0, getDp(8), 0);
        TextView valor = new TextView(requireContext());
        valor.setText("+" + OURO_BOTAO);
        valor.setTextColor(ContextCompat.getColor(requireContext(), R.color.ui_botao_texto));
        valor.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lugate_regular));
        valor.setIncludeFontPadding(false);
        valor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        valor.setShadowLayer(2f, 0f, 1f, 0xAA000000);
        Suporte.marcarViewCarta(valor);
        botao.addView(valor);
        ImageView moeda = new ImageView(requireContext());
        moeda.setImageResource(R.drawable.ic_nav_moeda);
        LinearLayout.LayoutParams paramsMoeda = new LinearLayout.LayoutParams(getDp(26), getDp(26));
        paramsMoeda.setMarginStart(getDp(6));
        botao.addView(moeda, paramsMoeda);
        botao.setOnClickListener(v -> {
            Progresso.adicionarOuro(OURO_BOTAO);
            Sons.tocar(Sons.MOEDA);
            montarTela();
        });
        return botao;
    }

    /** Botão de compra no estilo do "Evoluir": valor e moeda. */
    private View criarBotaoPreco(int custo) {
        LinearLayout botao = new LinearLayout(requireContext());
        botao.setOrientation(LinearLayout.HORIZONTAL);
        botao.setGravity(Gravity.CENTER);
        botao.setBackgroundResource(R.drawable.btn_jogar_compacto);
        botao.setClickable(true);
        botao.setPadding(getDp(6), 0, getDp(6), 0);
        TextView valor = new TextView(requireContext());
        valor.setText(String.valueOf(custo));
        valor.setTextColor(ContextCompat.getColor(requireContext(), R.color.ui_botao_texto));
        valor.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lugate_regular));
        valor.setIncludeFontPadding(false);
        valor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        valor.setShadowLayer(2f, 0f, 1f, 0xAA000000);
        Suporte.marcarViewCarta(valor);
        botao.addView(valor);
        ImageView moeda = new ImageView(requireContext());
        moeda.setImageResource(R.drawable.ic_nav_moeda);
        LinearLayout.LayoutParams paramsMoeda = new LinearLayout.LayoutParams(getDp(22), getDp(22));
        paramsMoeda.setMarginStart(getDp(5));
        botao.addView(moeda, paramsMoeda);
        botao.setAlpha(Progresso.getOuro() >= custo ? 1f : 0.6f);
        return botao;
    }

    // ===== Compra e abertura =====

    private void comprarPacoteCristais(int indice, View origem) {
        if (abrindo) return;
        if (Progresso.getOuro() < Progresso.PACOTES_CRISTAIS[indice].custo) {
            Suporte.mensagem(requireContext(), Textos.t(Textos.PROGRESSO_OURO_INSUFICIENTE));
            return;
        }
        int quantidade = Progresso.comprarPacoteCristais(indice);
        if (quantidade == 0) return;
        Sons.tocar(Sons.MOEDA);
        montarTela();
        abrirPacote(R.drawable.carta_de_cristal, () -> criarResultadoCristais(quantidade));
    }

    private void comprarPacoteTalentos(View origem) {
        if (abrindo) return;
        if (Progresso.getOuro() < Progresso.PACOTE_TALENTOS.custo) {
            Suporte.mensagem(requireContext(), Textos.t(Textos.PROGRESSO_OURO_INSUFICIENTE));
            return;
        }
        Map<String, Integer> saiu = Progresso.abrirPacoteTalentos();
        if (saiu == null) return;
        Sons.tocar(Sons.MOEDA);
        montarTela();
        List<String> sorteados = new ArrayList<>();
        for (Map.Entry<String, Integer> entrada : saiu.entrySet()) {
            for (int i = 0; i < entrada.getValue(); i++) sorteados.add(entrada.getKey());
        }
        java.util.Collections.shuffle(sorteados);
        revelarTalentos(sorteados);
    }

    /**
     * Abertura do pacote de talentos: os orbes fechados sobem e se alinham no centro; um por vez,
     * cada orbe vira e revela o talento com um brilho dourado atrás e o nome embaixo. No fim aparece
     * o "Continuar". Sem tremor.
     */
    private void revelarTalentos(List<String> talentos) {
        ViewGroup raiz = requireActivity().findViewById(R.id.viewMenu);
        if (raiz == null || talentos.isEmpty()) return;
        abrindo = true;
        overlayAbertura = new FrameLayout(requireContext());
        overlayAbertura.setBackgroundColor(0xE0000000);
        overlayAbertura.setElevation(getDp(30));
        overlayAbertura.setClickable(true);
        overlayAbertura.setAlpha(0f);
        raiz.addView(overlayAbertura, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlayAbertura.animate().alpha(1f).setDuration(200).start();

        int larguraTela = getResources().getDisplayMetrics().widthPixels;
        int alturaTela = getResources().getDisplayMetrics().heightPixels;
        int margem = getDp(16);
        int n = talentos.size();
        int espaco = getDp(10);
        int coluna = Math.min(getDp(110), (Math.min(larguraTela - 2 * margem, getDp(460)) - (n - 1) * espaco) / n);
        int orbe = Math.round(coluna * 0.86f);

        LinearLayout conteudo = new LinearLayout(requireContext());
        conteudo.setOrientation(LinearLayout.VERTICAL);
        conteudo.setGravity(Gravity.CENTER_HORIZONTAL);
        conteudo.setClipChildren(false);
        conteudo.setClipToPadding(false);

        TextView titulo = criarTexto(Textos.t(Textos.LOJA_PACOTE_ABERTO), 22, R.color.ui_texto, true);
        titulo.setAlpha(0f);
        conteudo.addView(titulo, paramsCentro(0));

        LinearLayout linha = new LinearLayout(requireContext());
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        linha.setClipChildren(false);
        linha.setClipToPadding(false);
        LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsLinha.topMargin = getDp(26);
        conteudo.addView(linha, paramsLinha);

        List<FrameLayout> orbes = new ArrayList<>();
        List<ImageView> icones = new ArrayList<>();
        List<View> brilhos = new ArrayList<>();
        List<TextView> nomes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Baralho.TalentoDados talento = Progresso.buscarTalento(talentos.get(i));
            LinearLayout item = new LinearLayout(requireContext());
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setClipChildren(false);

            FrameLayout palco = new FrameLayout(requireContext());
            palco.setClipChildren(false);
            int tamBrilho = Math.round(orbe * 1.7f);
            View brilho = new View(requireContext());
            GradientDrawable halo = new GradientDrawable();
            halo.setShape(GradientDrawable.OVAL);
            halo.setGradientType(GradientDrawable.RADIAL_GRADIENT);
            halo.setGradientRadius(tamBrilho / 2f);
            halo.setColors(new int[]{EstiloUI.alfa(ContextCompat.getColor(requireContext(), R.color.ui_destaque_claro), 0xCC),
                    EstiloUI.alfa(ContextCompat.getColor(requireContext(), R.color.ui_destaque), 0x55), 0x00000000});
            brilho.setBackground(halo);
            brilho.setAlpha(0f);
            brilho.setScaleX(0.4f);
            brilho.setScaleY(0.4f);
            palco.addView(brilho, new FrameLayout.LayoutParams(tamBrilho, tamBrilho, Gravity.CENTER));

            // Orbe fechado: círculo escuro com borda dourada e um "?" no meio.
            FrameLayout circulo = new FrameLayout(requireContext());
            GradientDrawable fundo = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{ContextCompat.getColor(requireContext(), R.color.ui_cabecalho), ContextCompat.getColor(requireContext(), R.color.ui_painel_base)});
            fundo.setShape(GradientDrawable.OVAL);
            fundo.setStroke(getDp(2), ContextCompat.getColor(requireContext(), R.color.ui_destaque));
            circulo.setBackground(fundo);
            circulo.setCameraDistance(orbe * 40f);
            TextView interrogacao = criarTexto("?", 30, R.color.ui_destaque_claro, false);
            interrogacao.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lugate_regular));
            interrogacao.setGravity(Gravity.CENTER);
            Suporte.marcarViewCarta(interrogacao);
            circulo.addView(interrogacao, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            ImageView icone = new ImageView(requireContext());
            icone.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int resId = talento != null ? getResources().getIdentifier(talento.asset, "drawable",
                    requireContext().getPackageName()) : 0;
            icone.setImageResource(resId != 0 ? resId : R.drawable.talento1);
            icone.setVisibility(View.INVISIBLE);
            circulo.addView(icone, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            palco.addView(circulo, new FrameLayout.LayoutParams(orbe, orbe, Gravity.CENTER));
            item.addView(palco, new LinearLayout.LayoutParams(coluna, orbe));

            TextView nome = criarTexto(talento != null ? talento.nome : "", 12, R.color.ui_texto, true);
            nome.setMaxLines(2);
            nome.setAlpha(0f);
            item.addView(nome, paramsCentro(getDp(8)));

            LinearLayout.LayoutParams paramsItem = new LinearLayout.LayoutParams(coluna, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) paramsItem.setMarginStart(espaco);
            linha.addView(item, paramsItem);

            // Entrada: sobe de baixo, um depois do outro.
            circulo.setAlpha(0f);
            circulo.setTranslationY(alturaTela * 0.35f);
            circulo.setScaleX(0.6f);
            circulo.setScaleY(0.6f);
            circulo.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                    .setStartDelay(180 + i * 90L).setDuration(420)
                    .setInterpolator(new DecelerateInterpolator(1.8f)).start();
            orbes.add(circulo);
            icones.add(icone);
            brilhos.add(brilho);
            nomes.add(nome);
        }

        TextView continuar = new TextView(requireContext());
        continuar.setText(Textos.t(Textos.LOJA_CONTINUAR));
        continuar.setGravity(Gravity.CENTER);
        continuar.setTextColor(ContextCompat.getColor(requireContext(), R.color.ui_botao_texto));
        continuar.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.berkshireswash_regular));
        continuar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        continuar.setShadowLayer(2f, 0f, 1f, 0xAA000000);
        continuar.setBackgroundResource(R.drawable.btn_jogar_compacto);
        Suporte.marcarViewCarta(continuar);
        continuar.setAlpha(0f);
        continuar.setEnabled(false);
        LinearLayout.LayoutParams paramsContinuar = new LinearLayout.LayoutParams(getDp(180), getDp(44));
        paramsContinuar.topMargin = getDp(30);
        conteudo.addView(continuar, paramsContinuar);
        continuar.setOnClickListener(v -> fecharOverlayAnimado());

        overlayAbertura.addView(conteudo, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(conteudo);
        titulo.animate().alpha(1f).setStartDelay(150).setDuration(300).start();

        // Revelação em sequência: o orbe gira de lado, troca o "?" pelo talento e volta de frente.
        long inicio = 180 + n * 90L + 520;
        long passo = 380;
        for (int i = 0; i < n; i++) {
            FrameLayout circulo = orbes.get(i);
            ImageView icone = icones.get(i);
            View brilho = brilhos.get(i);
            TextView nome = nomes.get(i);
            View interrogacao = circulo.getChildAt(0);
            circulo.postDelayed(() -> {
                if (overlayAbertura == null || !isAdded()) return;
                circulo.animate().rotationY(90f).setStartDelay(0).setDuration(150)
                        .setInterpolator(new android.view.animation.AccelerateInterpolator())
                        .withEndAction(() -> {
                            interrogacao.setVisibility(View.INVISIBLE);
                            icone.setVisibility(View.VISIBLE);
                            GradientDrawable aberto = new GradientDrawable();
                            aberto.setShape(GradientDrawable.OVAL);
                            aberto.setColor(0x00000000);
                            circulo.setBackground(aberto);
                            circulo.setRotationY(-90f);
                            Sons.tocar(Sons.CLIQUE);
                            circulo.animate().rotationY(0f).scaleX(1.12f).scaleY(1.12f).setDuration(200)
                                    .setInterpolator(new DecelerateInterpolator())
                                    .withEndAction(() -> circulo.animate().scaleX(1f).scaleY(1f)
                                            .setDuration(180).start()).start();
                            brilho.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260)
                                    .withEndAction(() -> brilho.animate().alpha(0.45f).setDuration(500).start())
                                    .start();
                            nome.animate().alpha(1f).setDuration(260).start();
                        }).start();
            }, inicio + i * passo);
        }
        overlayAbertura.postDelayed(() -> {
            if (overlayAbertura == null || !isAdded()) return;
            Sons.tocar(Sons.CURA);
            continuar.setEnabled(true);
            continuar.animate().alpha(1f).setDuration(240).start();
            overlayAbertura.setOnClickListener(v -> fecharOverlayAnimado());
            abrindo = false;
        }, inicio + n * passo + 250);
    }

    private interface FabricaResultado {
        View criar();
    }

    /** Abertura: o pacote cresce no centro e treme, some num clarão e o resultado aparece. */
    private void abrirPacote(int arte, FabricaResultado resultado) {
        ImageView img = new ImageView(requireContext());
        img.setImageResource(arte);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        abrirPacote(img, resultado);
    }

    private void abrirPacote(View pacote, FabricaResultado resultado) {
        ViewGroup raiz = requireActivity().findViewById(R.id.viewMenu);
        if (raiz == null) return;
        abrindo = true;
        overlayAbertura = new FrameLayout(requireContext());
        overlayAbertura.setBackgroundColor(0xD9000000);
        overlayAbertura.setElevation(getDp(30));
        overlayAbertura.setClickable(true);
        overlayAbertura.setAlpha(0f);
        raiz.addView(overlayAbertura, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlayAbertura.animate().alpha(1f).setDuration(180).start();

        int tam = Math.round(getResources().getDisplayMetrics().widthPixels * 0.55f);
        pacote.setScaleX(0.5f);
        pacote.setScaleY(0.5f);
        overlayAbertura.addView(pacote, new FrameLayout.LayoutParams(tam, tam, Gravity.CENTER));

        pacote.animate().scaleX(1f).scaleY(1f).setDuration(320)
                .setInterpolator(new OvershootInterpolator(1.4f))
                .withEndAction(() -> {
                    android.animation.ObjectAnimator tremor = android.animation.ObjectAnimator.ofFloat(
                            pacote, View.ROTATION, 0f, -7f, 7f, -6f, 6f, -4f, 4f, 0f);
                    tremor.setDuration(520);
                    tremor.addListener(new android.animation.AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(android.animation.Animator animation) {
                            if (overlayAbertura == null || !isAdded()) return;
                            pacote.animate().scaleX(1.5f).scaleY(1.5f).alpha(0f).setDuration(220)
                                    .withEndAction(() -> mostrarResultado(resultado.criar())).start();
                        }
                    });
                    tremor.start();
                }).start();
    }

    private void mostrarResultado(View conteudo) {
        if (overlayAbertura == null || !isAdded()) return;
        overlayAbertura.removeAllViews();
        int margem = getDp(16);
        int largura = Math.min(getResources().getDisplayMetrics().widthPixels - 2 * margem, getDp(460));

        LinearLayout painel = criarPainel(Textos.t(Textos.LOJA_CRISTAIS_TITULO));
        mostrarSaldoCristais(painel);
        LinearLayout corpo = PainelMenu.conteudo(painel);
        corpo.addView(conteudo);

        TextView continuar = new TextView(requireContext());
        continuar.setText(Textos.t(Textos.LOJA_CONTINUAR));
        continuar.setGravity(Gravity.CENTER);
        continuar.setTextColor(ContextCompat.getColor(requireContext(), R.color.ui_botao_texto));
        continuar.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.berkshireswash_regular));
        continuar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        continuar.setShadowLayer(2f, 0f, 1f, 0xAA000000);
        continuar.setBackgroundResource(R.drawable.btn_jogar_compacto);
        Suporte.marcarViewCarta(continuar);
        LinearLayout.LayoutParams paramsContinuar = new LinearLayout.LayoutParams(getDp(180), getDp(44));
        paramsContinuar.gravity = Gravity.CENTER_HORIZONTAL;
        paramsContinuar.topMargin = getDp(16);
        corpo.addView(continuar, paramsContinuar);
        continuar.setOnClickListener(v -> fecharOverlayAnimado());

        FrameLayout.LayoutParams paramsPainel = new FrameLayout.LayoutParams(largura,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        overlayAbertura.addView(painel, paramsPainel);
        overlayAbertura.setOnClickListener(v -> fecharOverlayAnimado());
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(painel);

        painel.setScaleX(0.85f);
        painel.setScaleY(0.85f);
        painel.setAlpha(0f);
        painel.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(260)
                .setInterpolator(new OvershootInterpolator(1.2f)).start();
        Sons.tocar(Sons.CURA);
        abrindo = false;
    }

    private void fecharOverlayAnimado() {
        if (overlayAbertura == null) return;
        FrameLayout overlay = overlayAbertura;
        overlayAbertura = null;
        overlay.setOnClickListener(null);
        overlay.animate().alpha(0f).setDuration(160).setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    if (overlay.getParent() instanceof ViewGroup) ((ViewGroup) overlay.getParent()).removeView(overlay);
                }).start();
    }

    private void fecharOverlay() {
        abrindo = false;
        if (overlayAbertura != null && overlayAbertura.getParent() instanceof ViewGroup) {
            ((ViewGroup) overlayAbertura.getParent()).removeView(overlayAbertura);
        }
        overlayAbertura = null;
    }

    /** O que veio na compra: a carta de cristal com "xN" e para que ela serve. */
    private View criarResultadoCristais(int quantidade) {
        LinearLayout coluna = new LinearLayout(requireContext());
        coluna.setOrientation(LinearLayout.VERTICAL);
        coluna.setGravity(Gravity.CENTER_HORIZONTAL);
        coluna.setClipChildren(false);
        int larguraCarta = getDp(104);
        int alturaCarta = Math.round(larguraCarta * 1.456f);
        FrameLayout moldura = new FrameLayout(requireContext());
        moldura.setClipChildren(false);
        ImageView carta = new ImageView(requireContext());
        carta.setImageResource(R.drawable.carta_de_cristal);
        moldura.addView(carta, new FrameLayout.LayoutParams(larguraCarta, alturaCarta));
        FrameLayout.LayoutParams paramsSelo = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        paramsSelo.setMargins(0, -getDp(8), -getDp(10), 0);
        moldura.addView(criarSeloQuantidade(quantidade), paramsSelo);
        LinearLayout.LayoutParams paramsMoldura = new LinearLayout.LayoutParams(larguraCarta, alturaCarta);
        paramsMoldura.topMargin = getDp(8);
        coluna.addView(moldura, paramsMoldura);
        coluna.addView(criarTexto(Textos.t(Textos.CRISTAIS_PARA_QUE), 14, R.color.ui_texto, false), paramsCentro(getDp(12)));
        return coluna;
    }

    /** Põe o saldo de cartas de cristal à direita na faixa do título do painel. */
    private void mostrarSaldoCristais(LinearLayout painel) {
        TextView titulo = (TextView) painel.getChildAt(0);
        painel.removeView(titulo);
        LinearLayout faixa = new LinearLayout(requireContext());
        faixa.setGravity(Gravity.CENTER_VERTICAL);
        faixa.setBackground(titulo.getBackground());
        faixa.setPadding(titulo.getPaddingStart(), titulo.getPaddingTop(), getDp(16), titulo.getPaddingBottom());
        titulo.setBackground(null);
        titulo.setPadding(0, 0, 0, 0);
        faixa.addView(titulo, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView saldo = criarTexto(java.text.NumberFormat.getIntegerInstance().format(Progresso.getCristais()),
                19, R.color.ui_destaque_claro, false);
        saldo.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lugate_regular));
        saldo.setIncludeFontPadding(false);
        Suporte.marcarViewCarta(saldo);
        faixa.addView(saldo);
        ImageView icone = new ImageView(requireContext());
        icone.setImageResource(R.drawable.ic_cristal);
        LinearLayout.LayoutParams paramsIcone = new LinearLayout.LayoutParams(getDp(26), getDp(26));
        paramsIcone.setMarginStart(getDp(5));
        faixa.addView(icone, paramsIcone);
        painel.addView(faixa, 0, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    /** Grade dos talentos que saíram: ícone, nome e "xN". */
    private View criarResultadoTalentos(Map<String, Integer> saiu) {
        int largura = Math.min(getResources().getDisplayMetrics().widthPixels - 2 * getDp(16), getDp(460))
                - 2 * getDp(1) - 2 * getDp(14);
        int espaco = getDp(8);
        int larguraItem = (largura - (COLUNAS_RESULTADO - 1) * espaco) / COLUNAS_RESULTADO;
        List<View> itens = new ArrayList<>();
        for (Map.Entry<String, Integer> entrada : saiu.entrySet()) {
            Baralho.TalentoDados talento = Progresso.buscarTalento(entrada.getKey());
            if (talento == null) continue;
            LinearLayout item = new LinearLayout(requireContext());
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setClipChildren(false);
            FrameLayout moldura = new FrameLayout(requireContext());
            moldura.setClipChildren(false);
            int tamIcone = Math.round(larguraItem * 0.86f);
            FrameLayout circulo = new FrameLayout(requireContext());
            circulo.setBackgroundResource(R.drawable.bg_circulo_menu);
            ImageView icone = new ImageView(requireContext());
            icone.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int resId = getResources().getIdentifier(talento.asset, "drawable", requireContext().getPackageName());
            icone.setImageResource(resId != 0 ? resId : R.drawable.talento1);
            int respiro = Math.round(tamIcone * 0.1f);
            FrameLayout.LayoutParams paramsIcone = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
            paramsIcone.setMargins(respiro, respiro, respiro, respiro);
            circulo.addView(icone, paramsIcone);
            moldura.addView(circulo, new FrameLayout.LayoutParams(tamIcone, tamIcone));
            FrameLayout.LayoutParams paramsSelo = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
            paramsSelo.setMargins(0, -getDp(4), -getDp(8), 0);
            moldura.addView(criarSeloQuantidade(entrada.getValue()), paramsSelo);
            moldura.setClipToPadding(false);
            item.addView(moldura, new LinearLayout.LayoutParams(tamIcone, tamIcone));
            TextView nome = criarTexto(talento.nome, 12, R.color.ui_texto, true);
            nome.setMaxLines(2);
            item.addView(nome, paramsCentro(getDp(6)));
            itens.add(item);
        }
        return criarGrade(itens, larguraItem, espaco);
    }

    private View criarGrade(List<View> itens, int larguraCelula, int espaco) {
        LinearLayout coluna = new LinearLayout(requireContext());
        coluna.setOrientation(LinearLayout.VERTICAL);
        coluna.setClipChildren(false);
        coluna.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout linha = null;
        for (int i = 0; i < itens.size(); i++) {
            int col = i % COLUNAS_RESULTADO;
            if (col == 0) {
                linha = new LinearLayout(requireContext());
                linha.setOrientation(LinearLayout.HORIZONTAL);
                linha.setClipChildren(false);
                LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                paramsLinha.topMargin = getDp(i == 0 ? 6 : 12);
                coluna.addView(linha, paramsLinha);
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(larguraCelula, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (col > 0) params.setMarginStart(espaco);
            View item = itens.get(i);
            linha.addView(item, params);
            item.setAlpha(0f);
            item.setScaleX(0.6f);
            item.setScaleY(0.6f);
            item.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(120L + i * 60L).setDuration(220)
                    .setInterpolator(new OvershootInterpolator(1.6f)).start();
        }
        return coluna;
    }

    private TextView criarSeloQuantidade(int quantidade) {
        TextView selo = new TextView(requireContext());
        selo.setText("x" + quantidade);
        selo.setTextColor(0xFF2A1404);
        selo.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lugate_regular));
        selo.setIncludeFontPadding(false);
        selo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        selo.setPadding(getDp(7), getDp(3), getDp(7), getDp(3));
        GradientDrawable fundo = new GradientDrawable();
        fundo.setCornerRadius(getDp(10));
        fundo.setColor(ContextCompat.getColor(requireContext(), R.color.ui_destaque));
        fundo.setStroke(getDp(1.5f), 0xFF2A1404);
        selo.setBackground(fundo);
        Suporte.marcarViewCarta(selo);
        return selo;
    }

    // ===== Utilitários =====

    private LinearLayout criarPainel(String titulo) {
        LinearLayout painel = PainelMenu.criar(requireContext(), titulo);
        painel.setClipChildren(false);
        painel.setClipToPadding(false);
        painel.setElevation(getDp(8));
        PainelMenu.aplicarLosango((TextView) painel.getChildAt(0), true);
        LinearLayout conteudo = PainelMenu.conteudo(painel);
        conteudo.setClipChildren(false);
        conteudo.setClipToPadding(false);
        conteudo.setPadding(getDp(14), getDp(14), getDp(14), getDp(14));
        return painel;
    }

    private GradientDrawable criarFundoItem(boolean destaque) {
        GradientDrawable fundo = new GradientDrawable();
        fundo.setCornerRadius(getDp(10));
        fundo.setColor(destaque ? EstiloUI.alfa(ContextCompat.getColor(requireContext(), R.color.ui_destaque), 0x40) : ContextCompat.getColor(requireContext(), R.color.ui_fundo_item));
        fundo.setStroke(getDp(destaque ? 1.5f : 1f), destaque ? EstiloUI.alfa(ContextCompat.getColor(requireContext(), R.color.ui_destaque), 0xCC) : EstiloUI.alfa(ContextCompat.getColor(requireContext(), R.color.ui_destaque), 0x40));
        return fundo;
    }

    private TextView criarTexto(String texto, int sp, int cor, boolean negrito) {
        TextView view = new TextView(requireContext());
        view.setText(texto);
        view.setGravity(Gravity.CENTER);
        view.setTextColor(ContextCompat.getColor(requireContext(), cor));
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTypeface(FonteIdioma.getTypefaceComFallback(requireContext(),
                R.font.averiaseriflibre_regular, negrito ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private LinearLayout.LayoutParams paramsCentro(int topo) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = topo;
        return params;
    }

    private int getDp(float dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                getResources().getDisplayMetrics()));
    }
}
