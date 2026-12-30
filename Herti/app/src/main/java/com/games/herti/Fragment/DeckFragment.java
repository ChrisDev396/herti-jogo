package com.games.herti.Fragment;

import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.games.herti.Baralho;
import com.games.herti.Ferramentas.EstiloUI;
import com.games.herti.Ferramentas.FonteIdioma;
import com.games.herti.Ferramentas.LuzEvoluirView;
import com.games.herti.Ferramentas.PainelMenu;
import com.games.herti.Ferramentas.Progresso;
import com.games.herti.Ferramentas.SharedPrefUtil;
import com.games.herti.Ferramentas.Suporte;
import com.games.herti.Ferramentas.TamanhoUI;
import com.games.herti.Ferramentas.Textos;
import com.games.herti.GameController.CartaBase;
import com.games.herti.MenuActivity;
import com.games.herti.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Gerenciador de deck (tab Deck): no mesmo estilo do painel de deck do menu, um painel com o
 * deck atual (grid 2x4: herói + 7 cartas) e outro com as cartas disponíveis fora do deck
 * (exclusivas do herói e genéricas). Toque numa carta disponível adiciona; toque numa carta do
 * deck remove; os outros heróis ficam numa seção das disponíveis e tocar troca o herói;
 * segurar mostra os detalhes.
 */
public class DeckFragment extends Fragment {
    private static final int COLUNAS = 4;

    private View view;
    private LinearLayout viewPrincipal;
    private String[] deck;
    private int slotDestaque = -1;
    private static final String ARG_ALERTA_SLOTS_VAZIOS = "alerta_slots_vazios";
    /** Aberta pelo "Jogar" com o deck incompleto: os slots vazios piscam em vermelho uma vez. */
    private boolean alertaSlotsVaziosPendente;

    public static DeckFragment comAlertaSlotsVazios() {
        DeckFragment fragment = new DeckFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_ALERTA_SLOTS_VAZIOS, true);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        view = inflater.inflate(R.layout.fragment_deck, container, false);
        TamanhoUI.aplicarLayout(view);
        viewPrincipal = view.findViewById(R.id.viewPrincipal);
        alertaSlotsVaziosPendente = getArguments() != null
                && getArguments().getBoolean(ARG_ALERTA_SLOTS_VAZIOS, false);
        carregarDeck();
        LuzEvoluirView.recomecar();
        montarTela();
        if (alertaSlotsVaziosPendente) {
            alertaSlotsVaziosPendente = false;
            getArguments().putBoolean(ARG_ALERTA_SLOTS_VAZIOS, false);
            Suporte.mensagem(requireContext(), Textos.t(Textos.DECK_INCOMPLETO, Baralho.MAX_CARTAS_DECK));
            int ordem = 0;
            for (TextView vazio : slotsVaziosNaTela) {
                animarAlertaSlotVazio(vazio, ordem++);
            }
        }
        return view;
    }

    // ===== Dados =====

    private void carregarDeck() {
        String[] salvo = SharedPrefUtil.loadStringArray(requireContext(), SharedPrefUtil.PREF_BARALHO, null);
        deck = Baralho.normalizarDeck(salvo);
        if (!Baralho.heroiLiberado(requireContext(), deck[0])) {
            deck = Baralho.trocarHeroi(deck, Baralho.DECK_PADRAO[0]);
        }
        if (salvo == null || !Arrays.equals(salvo, deck)) {
            salvarDeck();
        } else {
            Baralho.deck = Arrays.copyOf(deck, deck.length);
        }
    }

    private void salvarDeck() {
        Baralho.deck = Arrays.copyOf(deck, deck.length);
        SharedPrefUtil.saveStringArray(requireContext(), deck, SharedPrefUtil.PREF_BARALHO);
    }

    private void adicionarCarta(String carta) {
        if (!Progresso.modoDev() && Baralho.contemCarta(deck, carta)) return;
        for (int i = 1; i < deck.length; i++) {
            if (deck[i] == null || deck[i].trim().isEmpty()) {
                deck[i] = carta;
                slotDestaque = i;
                salvarDeck();
                montarTela();
                return;
            }
        }
        Suporte.mensagem(requireContext(), Textos.t(Textos.DECK_CHEIO));
        montarTela();
    }

    private void removerCarta(int slot) {
        if (slot <= 0 || slot >= deck.length) return;
        deck[slot] = "";
        slotDestaque = -1;
        salvarDeck();
        montarTela();
    }

    /** Tira todas as cartas do deck (o jogador interno, posição 0, fica). */
    private void limparDeck() {
        for (int i = 1; i < deck.length; i++) {
            deck[i] = "";
        }
        slotDestaque = -1;
        salvarDeck();
        montarTela();
        Suporte.mensagem(requireContext(), Textos.t(Textos.DECK_LIMPO));
    }

    /**
     * Lixeira: o primeiro toque pede confirmação (fica vermelha, com o texto, por 3 s), o segundo
     * limpa. Assim um toque sem querer não apaga o deck.
     */
    private TextView criarBotaoLimpar() {
        TextView botao = new TextView(requireContext());
        botao.setContentDescription(Textos.t(Textos.DECK_LIMPAR));
        android.graphics.drawable.Drawable lixeira = androidx.core.content.ContextCompat.getDrawable(
                requireContext(), R.drawable.ic_lixeira);
        lixeira.setBounds(0, 0, getDp(20), getDp(20));
        botao.setCompoundDrawablesRelative(lixeira, null, null, null);
        botao.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        botao.setTypeface(FonteIdioma.getTypefaceComFallback(requireContext(),
                R.font.averiaseriflibre_regular, Typeface.BOLD));
        botao.setGravity(Gravity.CENTER);
        botao.setPadding(getDp(9), getDp(5), getDp(9), getDp(5));
        aplicarEstiloLimpar(botao, false);
        final boolean[] confirmando = {false};
        final Runnable cancelar = () -> {
            confirmando[0] = false;
            botao.setText("");
            botao.setCompoundDrawablePadding(0);
            botao.setContentDescription(Textos.t(Textos.DECK_LIMPAR));
            aplicarEstiloLimpar(botao, false);
        };
        botao.setOnClickListener(v -> {
            if (confirmando[0]) {
                botao.removeCallbacks(cancelar);
                limparDeck();
                return;
            }
            confirmando[0] = true;
            botao.setText(Textos.t(Textos.DECK_LIMPAR_CONFIRMAR));
            botao.setCompoundDrawablePadding(getDp(6));
            botao.setContentDescription(Textos.t(Textos.DECK_LIMPAR_CONFIRMAR));
            aplicarEstiloLimpar(botao, true);
            botao.postDelayed(cancelar, 3000L);
        });
        return botao;
    }

    private void aplicarEstiloLimpar(TextView botao, boolean confirmando) {
        android.graphics.drawable.GradientDrawable fundo = new android.graphics.drawable.GradientDrawable();
        fundo.setCornerRadius(getDp(3));
        if (confirmando) {
            fundo.setColor(0xFF8E2B2B);
            fundo.setStroke(getDp(1), 0xFFE07A6A);
            botao.setTextColor(0xFFFFFFFF);
        } else {
            fundo.setColor(0x33000000);
            fundo.setStroke(getDp(1), cor(R.color.ui_borda));
            botao.setTextColor(cor(R.color.ui_texto));
        }
        botao.setBackground(fundo);
    }

    private void trocarHeroi(String heroi) {
        deck = Baralho.trocarHeroi(deck, heroi);
        slotDestaque = 0;
        salvarDeck();
        montarTela();
    }

    // ===== Tela =====

    /** Recarrega a grade para refletir atributos de nível recém-comprados. */
    public void atualizarNiveisCartas() {
        if (viewPrincipal != null && isAdded()) {
            montarTela();
        }
    }

    private final List<TextView> slotsVaziosNaTela = new ArrayList<>();

    private void montarTela() {
        pararPulsosEquipar();
        viewPrincipal.removeAllViews();
        slotsVaziosNaTela.clear();
        int margem = getDp(16);
        viewPrincipal.setPadding(margem, getDp(20), margem, getDp(24));

        int larguraPainel = Math.min(getResources().getDisplayMetrics().widthPixels - 2 * margem, getDp(460));
        int espaco = getDp(10);
        int larguraCarta = (larguraPainel - 2 * getDp(1) - 2 * getDp(14) - (COLUNAS - 1) * espaco) / COLUNAS;
        int alturaCarta = Math.round(larguraCarta * 1.456f);

        // --- Painel do deck atual ---
        LinearLayout painelDeck = criarPainel(Textos.t(Textos.DECK_BARALHO),
                Baralho.contarCartas(deck) + "/" + Baralho.MAX_CARTAS_DECK);
        if (Baralho.contarCartas(deck) > 0) {
            // Lixeira na faixa do título, do lado oposto ao contador.
            FrameLayout faixa = (FrameLayout) painelDeck.getChildAt(0);
            faixa.addView(criarBotaoLimpar(), new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL | Gravity.START));
        }
        LinearLayout conteudoDeck = PainelMenu.conteudo(painelDeck);
        for (int linha = 0; linha < 2; linha++) {
            LinearLayout grid = criarLinha(linha > 0 ? espaco + getDp(4) : getDp(4));
            for (int col = 0; col < COLUNAS; col++) {
                // Posição 0 do deck é o jogador interno: o grid mostra só as cartas (1..8).
                int slot = linha * COLUNAS + col + 1;
                grid.addView(criarSlotDeck(slot, larguraCarta, alturaCarta), paramsCelula(col, espaco, larguraCarta, alturaCarta));
            }
            conteudoDeck.addView(grid);
        }
        Baralho.TalentoDados talentoEscolhido = Progresso.buscarTalento(talentoSelecionado);
        if (talentoEscolhido != null) {
            TextView dica = criarLegenda(Textos.t(Textos.TALENTO_TOQUE_CARTA, talentoEscolhido.nome), getDp(12));
            dica.setTextColor(cor(R.color.ui_destaque_claro));
            conteudoDeck.addView(dica);
        } else {
            conteudoDeck.addView(criarLegenda(Textos.t(Textos.DECK_DICA), getDp(12)));
        }
        viewPrincipal.addView(painelDeck, new LinearLayout.LayoutParams(larguraPainel, LinearLayout.LayoutParams.WRAP_CONTENT));

        // --- Painel das cartas disponíveis (fora do deck) ---
        LinearLayout painelDisp = criarPainel(Textos.t(Textos.DECK_DISPONIVEIS), null);
        LinearLayout conteudoDisp = PainelMenu.conteudo(painelDisp);
        // Um único grid de 4 colunas: heróis, exclusivas do herói e genéricas, sem subtítulos.
        List<View> disponiveis = new ArrayList<>();
        List<String> cartas = Baralho.getCartasPermitidas(deck[0]);
        boolean copias = Progresso.modoDev();   // modo dev: a carta continua disponível mesmo já no deck
        for (String carta : cartas) {
            if (copias || !Baralho.contemCarta(deck, carta)) {
                disponiveis.add(criarCartaDisponivel(carta, larguraCarta, alturaCarta));
            }
        }
        LinearLayout grid = null;
        for (int i = 0; i < disponiveis.size(); i++) {
            int col = i % COLUNAS;
            if (col == 0) {
                grid = criarLinha(i == 0 ? getDp(4) : espaco + getDp(4));
                conteudoDisp.addView(grid);
            }
            grid.addView(disponiveis.get(i), paramsCelula(col, espaco, larguraCarta, alturaCarta));
        }
        if (disponiveis.isEmpty()) {
            conteudoDisp.addView(criarLegenda(Textos.t(Textos.DECK_TODAS_NO_DECK), getDp(4)));
        }
        LinearLayout.LayoutParams paramsDisp = new LinearLayout.LayoutParams(larguraPainel, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsDisp.topMargin = getDp(22);
        viewPrincipal.addView(painelDisp, paramsDisp);

        // --- Painel dos talentos do jogador (desligado: talentos só durante a partida) ---
        if (Progresso.TALENTOS_NO_MENU) {
            LinearLayout.LayoutParams paramsTalentos = new LinearLayout.LayoutParams(larguraPainel, LinearLayout.LayoutParams.WRAP_CONTENT);
            paramsTalentos.topMargin = getDp(22);
            viewPrincipal.addView(criarPainelTalentos(larguraCarta, espaco), paramsTalentos);
        }

        FonteIdioma.aplicarFonteSistemaQuandoNecessario(viewPrincipal);
    }

    private View criarHeroiDisponivel(String heroi, int largura, int altura) {
        boolean liberado = Baralho.heroiLiberado(requireContext(), heroi);
        FrameLayout moldura = new FrameLayout(requireContext());
        moldura.setClipChildren(false);
        moldura.setClipToPadding(false);
        View carta = criarCarta(heroi, largura, altura);
        moldura.addView(carta, new FrameLayout.LayoutParams(largura, altura));
        if (!liberado) {
            ColorMatrix cinza = new ColorMatrix();
            cinza.setSaturation(0f);
            carta.setAlpha(0.6f);
            aplicarFiltroImagens((ViewGroup) carta, new ColorMatrixColorFilter(cinza));
            ImageView cadeado = new ImageView(requireContext());
            cadeado.setImageResource(R.drawable.cadeado);
            cadeado.setColorFilter(0xFFDCE3E8, android.graphics.PorterDuff.Mode.SRC_IN);
            int tamanho = Math.round(largura * 0.36f);
            moldura.addView(cadeado, new FrameLayout.LayoutParams(tamanho, tamanho, Gravity.CENTER));
        }
        moldura.setContentDescription(getNomeCarta(heroi));
        moldura.setOnClickListener(v -> {
            if (!liberado) {
                Suporte.mensagem(requireContext(), Textos.t(Textos.MAPA_NIVEL_BLOQUEADO));
                return;
            }
            animarSaida(moldura, () -> trocarHeroi(heroi));
        });
        moldura.setOnLongClickListener(v -> {
            exibirDetalhe(heroi);
            return true;
        });
        return moldura;
    }

    private View criarSlotDeck(int slot, int largura, int altura) {
        String carta = deck[slot];
        FrameLayout moldura = new FrameLayout(requireContext());
        moldura.setClipChildren(false);
        moldura.setClipToPadding(false);

        if (carta == null || carta.trim().isEmpty()) {
            TextView vazio = criarSlotVazio();
            slotsVaziosNaTela.add(vazio);
            moldura.addView(vazio, new FrameLayout.LayoutParams(largura, altura));
            return moldura;
        }

        moldura.addView(criarCarta(carta, largura, altura), new FrameLayout.LayoutParams(largura, altura));
        acenderSeEvolui(moldura, carta, largura, altura);
        moldura.setContentDescription(getNomeCarta(carta));
        if (slot > 0) {
            moldura.setOnClickListener(v -> {
                if (talentoSelecionado != null) {
                    equiparTalentoSelecionado(carta, slot);
                } else {
                    animarSaida(moldura, () -> removerCarta(slot));
                }
            });
            if (talentoSelecionado != null && Progresso.podeReceberTalento(carta)) {
                pulsarParaEquipar(moldura);
            }
        }
        moldura.setOnLongClickListener(v -> {
            exibirDetalhe(carta);
            return true;
        });

        if (slot == slotDestaque) {
            slotDestaque = -1;
            moldura.setScaleX(0.7f);
            moldura.setScaleY(0.7f);
            moldura.setAlpha(0f);
            moldura.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
        }
        return moldura;
    }

    private View criarCartaDisponivel(String carta, int largura, int altura) {
        FrameLayout moldura = new FrameLayout(requireContext());
        moldura.setClipChildren(false);
        moldura.setClipToPadding(false);
        View viewCarta = criarCarta(carta, largura, altura);
        moldura.addView(viewCarta, new FrameLayout.LayoutParams(largura, altura));
        acenderSeEvolui(moldura, carta, largura, altura);
        moldura.setContentDescription(getNomeCarta(carta));
        moldura.setOnClickListener(v -> animarSaida(moldura, () -> adicionarCarta(carta)));
        moldura.setOnLongClickListener(v -> {
            exibirDetalhe(carta);
            return true;
        });
        return moldura;
    }

    /** Luz verde piscando atrás da carta que já pode evoluir (moedas suficientes). */
    private void acenderSeEvolui(FrameLayout moldura, String carta, int largura, int altura) {
        // A sobra é o espaço entre as cartas: a luz não passa por cima da vizinha.
        if (Progresso.prontaParaEvoluir(carta)) LuzEvoluirView.acender(moldura, largura, altura, getDp(10));
    }

    /** Encaixe vazio: contorno tracejado amarelo apagado com "+". */
    private TextView criarSlotVazio() {
        TextView vazio = new TextView(requireContext());
        vazio.setText("+");
        vazio.setGravity(Gravity.CENTER);
        vazio.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        vazio.setTextColor(EstiloUI.alfa(cor(R.color.ui_destaque), 0x66));
        GradientDrawable fundo = new GradientDrawable();
        fundo.setColor(cor(R.color.ui_fundo_item));
        fundo.setCornerRadius(getDp(3));
        fundo.setStroke(Math.max(1, getDp(1.5f)), EstiloUI.alfa(cor(R.color.ui_destaque), 0x66), getDp(6), getDp(4));
        vazio.setBackground(fundo);
        vazio.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return vazio;
    }

    /**
     * Alerta de slot faltando: o contorno e o "+" ficam vermelhos e o slot pulsa 3 vezes
     * (todos ao mesmo tempo), e depois volta ao visual normal.
     */
    private void animarAlertaSlotVazio(TextView vazio, int ordem) {
        GradientDrawable fundo = (GradientDrawable) vazio.getBackground();
        int corNormal = EstiloUI.alfa(cor(R.color.ui_destaque), 0x66);
        int corAlerta = 0xFFFF3B30;
        int fundoNormal = cor(R.color.ui_fundo_item);
        int fundoAlerta = 0x55FF3B30;
        android.animation.ValueAnimator pulso = android.animation.ValueAnimator.ofFloat(0f, 1f, 0f);
        pulso.setDuration(520);
        pulso.setRepeatCount(2);
        // Todos os slots vazios piscam juntos.
        pulso.setStartDelay(260L);
        android.animation.ArgbEvaluator cores = new android.animation.ArgbEvaluator();
        pulso.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            int contorno = (int) cores.evaluate(t, corNormal, corAlerta);
            fundo.setColor((int) cores.evaluate(t, fundoNormal, fundoAlerta));
            fundo.setStroke(Math.max(1, getDp(1.5f + t)), contorno, getDp(6), getDp(4));
            vazio.setTextColor(contorno);
            float escala = 1f + 0.06f * t;
            vazio.setScaleX(escala);
            vazio.setScaleY(escala);
        });
        pulso.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                fundo.setColor(fundoNormal);
                fundo.setStroke(Math.max(1, getDp(1.5f)), corNormal, getDp(6), getDp(4));
                vazio.setTextColor(corNormal);
                vazio.setScaleX(1f);
                vazio.setScaleY(1f);
            }
        });
        pulso.start();
    }

    /** Carta só de exibição: o invólucro intercepta o toque para o clique ir para a moldura. */
    private View criarCarta(String nome, int largura, int altura) {
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(largura, altura);
        CartaBase carta = Suporte.criarCarta(nome, requireContext(), params, params, Suporte.ModoCarta.DECK);
        Baralho.TalentoDados talento = Progresso.getTalentoEquipado(nome);
        if (talento != null) {
            Suporte.mostrarTalento(carta, talento);
        }
        FrameLayout envolucro = new FrameLayout(requireContext()) {
            @Override
            public boolean onInterceptTouchEvent(MotionEvent ev) {
                return true;
            }
        };
        envolucro.addView(carta.view(CartaBase.VIEW_CARTA), new FrameLayout.LayoutParams(largura, altura));
        return envolucro;
    }

    /** Painel no estilo do menu: faixa com o título no centro e o contador à direita. */
    private LinearLayout criarPainel(String titulo, @Nullable String contador) {
        LinearLayout painel = PainelMenu.criar(requireContext(), titulo);
        painel.setClipChildren(false);
        painel.setClipToPadding(false);
        painel.setElevation(getDp(8));
        TextView txtTitulo = (TextView) painel.getChildAt(0);
        if (contador != null) {
            painel.removeView(txtTitulo);
            FrameLayout faixa = new FrameLayout(requireContext());
            faixa.setBackground(txtTitulo.getBackground());
            faixa.setPadding(txtTitulo.getPaddingStart(), txtTitulo.getPaddingTop(),
                    getDp(16), txtTitulo.getPaddingBottom());
            txtTitulo.setBackground(null);
            txtTitulo.setPadding(0, 0, 0, 0);
            faixa.addView(txtTitulo, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

            TextView txtContador = new TextView(requireContext());
            txtContador.setText(contador);
            txtContador.setTextColor(cor(R.color.ui_destaque_claro));
            txtContador.setTypeface(FonteIdioma.getTypefaceComFallback(requireContext(),
                    R.font.averiaseriflibre_regular, Typeface.BOLD));
            txtContador.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            faixa.addView(txtContador, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL | Gravity.END));
            painel.addView(faixa, 0, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout conteudo = PainelMenu.conteudo(painel);
        conteudo.setClipChildren(false);
        conteudo.setClipToPadding(false);
        conteudo.setPadding(getDp(14), getDp(14), getDp(14), getDp(14));
        return painel;
    }

    private LinearLayout criarLinha(int topo) {
        LinearLayout linha = new LinearLayout(requireContext());
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setClipChildren(false);
        linha.setClipToPadding(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = topo;
        linha.setLayoutParams(params);
        return linha;
    }

    private LinearLayout.LayoutParams paramsCelula(int coluna, int espaco, int largura, int altura) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(largura, altura);
        if (coluna > 0) params.setMarginStart(espaco);
        return params;
    }

    private TextView criarLegenda(String texto, int topo) {
        TextView legenda = new TextView(requireContext());
        legenda.setText(texto);
        legenda.setGravity(Gravity.CENTER);
        legenda.setTextColor(cor(R.color.ui_texto_apagado));
        legenda.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = topo;
        legenda.setLayoutParams(params);
        return legenda;
    }

    private void animarSaida(View alvo, Runnable depois) {
        alvo.setEnabled(false);
        alvo.animate().scaleX(0.85f).scaleY(0.85f).alpha(0.4f).setDuration(110)
                .withEndAction(() -> {
                    if (isAdded()) depois.run();
                }).start();
    }

    private void aplicarFiltroImagens(ViewGroup grupo, ColorMatrixColorFilter filtro) {
        for (int i = 0; i < grupo.getChildCount(); i++) {
            View filho = grupo.getChildAt(i);
            if (filho instanceof ImageView) {
                ((ImageView) filho).setColorFilter(filtro);
            } else if (filho instanceof ViewGroup) {
                aplicarFiltroImagens((ViewGroup) filho, filtro);
            }
        }
    }

    // ===== Talentos =====

    /** Asset do talento escolhido para equipar (null = nenhum): o próximo toque numa carta do baralho equipa. */
    @Nullable
    private String talentoSelecionado;
    private final List<android.animation.Animator> pulsosEquipar = new ArrayList<>();

    /** Painel "Talentos": os talentos que o jogador tem, com a quantidade de cada. */
    private LinearLayout criarPainelTalentos(int larguraCelula, int espaco) {
        int total = 0;
        List<Baralho.TalentoDados> possuidos = new ArrayList<>();
        for (Baralho.TalentoDados talento : Baralho.talentos) {
            int qtd = Progresso.getQtdTalento(talento.asset);
            if (qtd > 0) {
                possuidos.add(talento);
                total += qtd;
            }
        }
        if (talentoSelecionado != null && Progresso.getQtdTalento(talentoSelecionado) <= 0) {
            talentoSelecionado = null;
        }
        LinearLayout painel = criarPainel(Textos.t(Textos.TALENTO_TITULO), String.valueOf(total));
        LinearLayout conteudo = PainelMenu.conteudo(painel);
        int alturaCelula = Math.round(larguraCelula * 1.22f);
        LinearLayout grid = null;
        for (int i = 0; i < possuidos.size(); i++) {
            int col = i % COLUNAS;
            if (col == 0) {
                grid = criarLinha(i == 0 ? getDp(4) : espaco + getDp(4));
                conteudo.addView(grid);
            }
            grid.addView(criarItemTalento(possuidos.get(i), larguraCelula, alturaCelula),
                    paramsCelula(col, espaco, larguraCelula, alturaCelula));
        }
        String legenda = possuidos.isEmpty() ? Textos.t(Textos.TALENTO_NENHUM)
                : talentoSelecionado != null ? Textos.t(Textos.TALENTO_CANCELAR) : Textos.t(Textos.TALENTO_DICA);
        conteudo.addView(criarLegenda(legenda, possuidos.isEmpty() ? getDp(4) : getDp(12)));
        return painel;
    }

    private View criarItemTalento(Baralho.TalentoDados talento, int largura, int altura) {
        boolean selecionado = talento.asset.equals(talentoSelecionado);
        FrameLayout moldura = new FrameLayout(requireContext());
        moldura.setClipChildren(false);
        moldura.setClipToPadding(false);

        LinearLayout item = new LinearLayout(requireContext());
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = getDp(6);
        item.setPadding(pad, getDp(8), pad, pad);
        GradientDrawable fundo = new GradientDrawable();
        fundo.setCornerRadius(getDp(10));
        fundo.setColor(selecionado ? EstiloUI.alfa(cor(R.color.ui_destaque), 0x55) : cor(R.color.ui_fundo_item));
        fundo.setStroke(getDp(selecionado ? 2f : 1f), selecionado ? cor(R.color.ui_destaque) : EstiloUI.alfa(cor(R.color.ui_destaque), 0x40));
        item.setBackground(fundo);

        int tamIcone = Math.round(largura * 0.68f);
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
        item.addView(circulo, new LinearLayout.LayoutParams(tamIcone, tamIcone));

        TextView nome = new TextView(requireContext());
        nome.setText(talento.nome);
        nome.setGravity(Gravity.CENTER);
        nome.setMaxLines(2);
        nome.setTextColor(cor(R.color.ui_texto));
        nome.setTypeface(FonteIdioma.getTypefaceComFallback(requireContext(),
                R.font.averiaseriflibre_regular, Typeface.BOLD));
        nome.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams paramsNome = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsNome.topMargin = getDp(6);
        item.addView(nome, paramsNome);
        moldura.addView(item, new FrameLayout.LayoutParams(largura, altura));

        // Quantidade: "x3" num selo no canto (sem limite por tipo).
        TextView qtd = new TextView(requireContext());
        qtd.setText("x" + Progresso.getQtdTalento(talento.asset));
        qtd.setTextColor(0xFF2A1404);
        qtd.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(requireContext(), R.font.lugate_regular));
        qtd.setIncludeFontPadding(false);
        qtd.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        qtd.setGravity(Gravity.CENTER);
        qtd.setPadding(getDp(7), getDp(3), getDp(7), getDp(3));
        GradientDrawable selo = new GradientDrawable();
        selo.setCornerRadius(getDp(10));
        selo.setColor(cor(R.color.ui_destaque));
        selo.setStroke(getDp(1.5f), 0xFF2A1404);
        qtd.setBackground(selo);
        Suporte.marcarViewCarta(qtd);
        FrameLayout.LayoutParams paramsQtd = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        paramsQtd.setMargins(0, -getDp(6), -getDp(6), 0);
        moldura.addView(qtd, paramsQtd);

        moldura.setContentDescription(talento.nome);
        moldura.setOnClickListener(v -> {
            talentoSelecionado = selecionado ? null : talento.asset;
            if (!selecionado) {
                Suporte.mensagem(requireContext(), talento.nome + ": " + talento.descricao);
            }
            montarTela();
        });
        return moldura;
    }

    private void equiparTalentoSelecionado(String carta, int slot) {
        String asset = talentoSelecionado;
        talentoSelecionado = null;
        if (!Progresso.podeReceberTalento(carta)) {
            Suporte.mensagem(requireContext(), Textos.t(Textos.TALENTO_CARTA_INVALIDA));
        } else if (Progresso.equiparTalento(carta, asset)) {
            com.games.herti.Ferramentas.Sons.tocar(com.games.herti.Ferramentas.Sons.CLIQUE);
            slotDestaque = slot;
        }
        montarTela();
    }

    /** Com um talento escolhido, as cartas do baralho pulsam de leve chamando o toque. */
    private void pulsarParaEquipar(View alvo) {
        android.animation.ObjectAnimator pulso = android.animation.ObjectAnimator.ofPropertyValuesHolder(alvo,
                android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.05f),
                android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.05f));
        pulso.setDuration(520);
        pulso.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        pulso.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        pulso.start();
        pulsosEquipar.add(pulso);
    }

    private void pararPulsosEquipar() {
        for (android.animation.Animator pulso : pulsosEquipar) pulso.cancel();
        pulsosEquipar.clear();
    }

    @Override
    public void onDestroyView() {
        pararPulsosEquipar();
        super.onDestroyView();
    }

    // ===== Utilitários =====

    private void exibirDetalhe(String carta) {
        if (getActivity() instanceof MenuActivity) {
            ((MenuActivity) getActivity()).exibirCartaDetalhe(carta);
        }
    }

    /** Nome da carta no idioma atual (ex.: "Souzar"). */
    private String getNomeCarta(String nome) {
        Object[][] cartas = Textos.cartas();
        if (cartas != null) {
            for (Object[] item : cartas) {
                if (item != null && item.length >= 2 && nome.equals(item[0]) && item[1] instanceof String
                        && !((String) item[1]).trim().isEmpty()) {
                    return (String) item[1];
                }
            }
        }
        // Sem nome traduzido: mostra o id sem o prefixo "carta_".
        String id = nome.startsWith("carta_") ? nome.substring("carta_".length()) : nome;
        return id.isEmpty() ? "" : id.substring(0, 1).toUpperCase(Locale.ROOT) + id.substring(1);
    }

    private int cor(int res) {
        return ContextCompat.getColor(requireContext(), res);
    }

    private int getDp(float dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                getResources().getDisplayMetrics()));
    }
}
