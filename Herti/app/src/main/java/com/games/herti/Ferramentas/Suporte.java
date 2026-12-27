package com.games.herti.Ferramentas;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ImageSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.widget.TextViewCompat;

import com.games.herti.Baralho;
import com.games.herti.GameController.CartaBase;
import com.games.herti.GameController.HabilidadeUnidade;
import com.games.herti.GameController.Efeitos.Tipo;
import com.games.herti.R;
import com.games.herti.StrokeTextView;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class Suporte {
    private static final int TAMANHO_MARCADOR_STATUS = 15;
    private static final int MARGEM_MARCADOR_STATUS = 5;
    private static final String TAG_ORBE_ACAO_MAGIA = "orbeAcaoMagia";
    private static final long DURACAO_ROTACAO_ORBE_MAGIA = 12000L;
    private static final Map<View, ObjectAnimator> animacoesOrbesMagia = new HashMap<>();

    private enum PosicaoMarcadorCarta {
        TOPO_ESQUERDA,
        TOPO_DIREITA,
        BAIXO_ESQUERDA,
        BAIXO_DIREITA,
        BAIXO_CENTRO,
        CENTRO
    }

    private enum ConteudoMarcadorCarta {
        NENHUM,
        TEXTO_CENTRAL,
        IMAGEM_FUNDO_TEXTO,
        TEXTO_IMAGEM
    }

    public static SpannableStringBuilder montarTextoImagem(
            Context context,
            int tamanhoSp,
            TextoImagem... partes
    ) {
        float tamanhoPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                tamanhoSp,
                context.getResources().getDisplayMetrics()
        );
        return montarTextoImagem(context, (int) tamanhoPx, 0, partes);
    }

    /**
     * Igual ao de cima, com o tamanho da imagem em pixels e um deslocamento vertical das imagens
     * (positivo desce), para alinhar o ícone ao centro dos algarismos em vez do centro da linha.
     */
    public static SpannableStringBuilder montarTextoImagem(
            Context context,
            int tamanhoPx,
            int deslocamentoYPx,
            TextoImagem... partes
    ) {
        SpannableStringBuilder builder = new SpannableStringBuilder();

        for (TextoImagem parte : partes) {

            if (parte.tipo == TextoImagem.Tipo.TEXTO) {
                builder.append(parte.texto);
            }

            if (parte.tipo == TextoImagem.Tipo.IMAGEM) {
                int start = builder.length();

                builder.append(" ");

                Drawable drawable = ContextCompat.getDrawable(context, parte.drawableId);
                if (drawable == null) continue;
                drawable = drawable.mutate();

                drawable.setBounds(0, deslocamentoYPx, tamanhoPx, tamanhoPx + deslocamentoYPx);

                ImageSpan imageSpan = new ImageSpan(drawable, ImageSpan.ALIGN_CENTER);

                builder.setSpan(
                        imageSpan,
                        start,
                        start + 1,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                );
            }
        }

        return builder;
    }

    public static void mensagem(Context context, String mensagem){
        Toast.makeText(context, mensagem, Toast.LENGTH_LONG).show();
    }

    public enum ModoCarta {
        PADRAO,
        DECK,
        SALA_BOT
    }

    public static CartaBase criarCarta(String cartaNome, Context context, ViewGroup.LayoutParams layoutParams,
                                       ViewGroup.LayoutParams paramsStatus, ModoCarta modo) {

        ConstraintLayout viewBaralho = new ConstraintLayout(context);
        marcarViewCarta(viewBaralho);

        ImageView imgBaralho = new ImageView(context);
        ImageView imgSombra = new ImageView(context);
        imgSombra.setImageResource(R.drawable.sombra);

        ConstraintLayout.LayoutParams params =
                new ConstraintLayout.LayoutParams(
                        ConstraintLayout.LayoutParams.MATCH_PARENT,
                        ConstraintLayout.LayoutParams.MATCH_PARENT
                );

        imgBaralho.setLayoutParams(params);
        imgBaralho.setScaleType(ImageView.ScaleType.FIT_XY);
        imgSombra.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));
        imgSombra.setScaleType(ImageView.ScaleType.FIT_XY);

        StrokeTextView txtStatusCooldown = new StrokeTextView(context);
        StrokeTextView txtStatusPoder = new StrokeTextView(context);
        StrokeTextView txtStatusAmuleto = new StrokeTextView(context);
        StrokeTextView txtNivel = new StrokeTextView(context);
        StrokeTextView txtAcaoBot = new StrokeTextView(context);
        txtNivel.setText(Suporte.getTextoXp());

        ConstraintLayout viewCooldown = new ConstraintLayout(context);
        ConstraintLayout viewPoder = new ConstraintLayout(context);
        ConstraintLayout viewAmuleto = new ConstraintLayout(context);

        ImageView imgBorda = new ImageView(context);
        ImageView imgTipo = new ImageView(context);
        ConstraintLayout viewNivel = criarMarcadorCarta(
                context,
                null,
                paramsStatus,
                PosicaoMarcadorCarta.TOPO_DIREITA,
                TAMANHO_MARCADOR_STATUS,
                MARGEM_MARCADOR_STATUS,
                0,
                new ImageView(context),
                R.drawable.level,
                txtNivel,
                ConteudoMarcadorCarta.IMAGEM_FUNDO_TEXTO,
                false
        );
        ConstraintLayout viewAcaoBot = criarMarcadorCarta(
                context,
                null,
                paramsStatus,
                PosicaoMarcadorCarta.CENTRO,
                TAMANHO_MARCADOR_STATUS, // mesmo tamanho do ícone de tipo (18/12/2026)
                0,
                0,
                null,
                0,
                txtAcaoBot,
                ConteudoMarcadorCarta.TEXTO_IMAGEM,
                false
        );
        ImageView imgAnimUso = new ImageView(context);
        imgAnimUso.setVisibility(View.GONE);
        imgAnimUso.setBackgroundColor(Color.TRANSPARENT);
        imgAnimUso.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));

        ImageView imgAnim = new ImageView(context);
        imgAnim.setVisibility(View.GONE);
        imgAnim.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));

        StrokeTextView txtAnim = new StrokeTextView(context);
        txtAnim.setVisibility(View.GONE);

        ImageView viewAnim = new ImageView(context);
        viewAnim.setVisibility(View.GONE);
        viewAnim.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));
        viewAnim.setBackgroundColor(Color.TRANSPARENT);
        viewAnim.setScaleType(ImageView.ScaleType.FIT_CENTER);

        ConstraintLayout viewBordaAcao = new ConstraintLayout(context);
        viewBordaAcao.setVisibility(View.GONE);
        viewBordaAcao.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));

        viewBaralho.setLayoutParams(copiarLayoutParams(layoutParams));

        imgBorda.setImageResource(R.drawable.borda_padrao);
        imgBorda.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));
        imgBorda.setScaleType(ImageView.ScaleType.FIT_XY);

        viewBaralho.addView(imgBaralho);
        viewBaralho.addView(imgSombra);
        viewBaralho.addView(imgBorda);
        viewBaralho.addView(imgAnim);
        viewBaralho.addView(txtAnim);

        Suporte.setTxtStatus(viewBaralho, viewCooldown, txtStatusCooldown, viewPoder, txtStatusPoder, txtAnim, paramsStatus, imgTipo, viewAmuleto, txtStatusAmuleto);

        viewBaralho.addView(viewAnim);
        viewBaralho.addView(viewBordaAcao);
        viewBaralho.addView(viewNivel);
        viewBaralho.addView(viewAcaoBot);
        viewBaralho.addView(imgAnimUso);

        ControleValores lstView = new ControleValores("viewMarcadores");
        ControleValores lstTxt = new ControleValores("txtMarcadores");

        lstView.adicionarView(CartaBase.VIEW_CARTA, viewBaralho);
        lstView.adicionarImageView(CartaBase.VIEW_BORDA, imgBorda);
        lstView.adicionarImageView(CartaBase.VIEW_TIPO, imgTipo);
        lstView.adicionarView(CartaBase.VIEW_COOLDOWN, viewCooldown);
        lstView.adicionarView(CartaBase.VIEW_PODER, viewPoder);
        lstView.adicionarImageView(CartaBase.VIEW_ANIM, viewAnim);
        lstView.adicionarView(CartaBase.VIEW_BORDA_ACAO, viewBordaAcao);
        lstView.adicionarView(CartaBase.VIEW_MANA, viewAmuleto);
        lstView.adicionarView(CartaBase.VIEW_NIVEL, viewNivel);
        lstView.adicionarImageView(CartaBase.VIEW_ANIM_USO, imgAnimUso);
        lstView.adicionarView(CartaBase.VIEW_ACAO_BOT, viewAcaoBot);

        lstTxt.adicionarTextView(CartaBase.TXT_COOLDOWN, txtStatusCooldown);
        lstTxt.adicionarTextView(CartaBase.TXT_PODER, txtStatusPoder);
        lstTxt.adicionarTextView(CartaBase.TXT_ANIM, txtAnim);
        lstTxt.adicionarTextView(CartaBase.TXT_MANA, txtStatusAmuleto);
        lstTxt.adicionarTextView(CartaBase.TXT_NIVEL, txtNivel);
        lstTxt.adicionarTextView(CartaBase.TXT_ACAO_BOT, txtAcaoBot);

        CartaBase cartaBase = new CartaBase(cartaNome, imgBaralho, imgAnim, lstView, lstTxt, context);

        if (cartaNome != null && !cartaNome.trim().isEmpty()) {
            cartaBase.nome = cartaNome.trim().toLowerCase();
            Tipo.imagemCarta(cartaBase, context, true);
            Suporte.configRuna(
                    cartaBase.view(CartaBase.VIEW_TIPO),
                    cartaBase.view(CartaBase.VIEW_COOLDOWN),
                    cartaBase.view(CartaBase.VIEW_PODER),
                    cartaBase.tipo,
                    false,
                    cartaBase.view(CartaBase.VIEW_MANA),
                    cartaBase.nome
            );
        }

        imgBaralho.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                return true;
            }
        });

        imgBaralho.setOnClickListener(v -> {
        });

        return cartaBase;
    }

    public static void marcarViewCarta(View view) {
        if (view != null) {
            view.setTag(R.id.tag_fonte_carta_idioma, true);
        }
    }

    public static ImageView getImgAnimUso(CartaBase cartaBase) {
        if (cartaBase == null || cartaBase.viewMarcadores == null || cartaBase.viewMarcadores.isEmpty()) {
            return null;
        }

        View view = cartaBase.view(CartaBase.VIEW_ANIM_USO);
        return view instanceof ImageView ? (ImageView) view : null;
    }

    public static void resetarAnimUso(CartaBase cartaBase) {
        ImageView imgAnimUso = getImgAnimUso(cartaBase);

        if (imgAnimUso == null) {
            return;
        }

        imgAnimUso.animate().cancel();
        imgAnimUso.clearColorFilter();
        imgAnimUso.setBackgroundColor(Color.TRANSPARENT);
        imgAnimUso.setScaleX(1f);
        imgAnimUso.setScaleY(1f);
        imgAnimUso.setVisibility(View.GONE);
    }

    private static ViewGroup.LayoutParams copiarLayoutParams(ViewGroup.LayoutParams params) {
        if (params instanceof ConstraintLayout.LayoutParams) {
            return new ConstraintLayout.LayoutParams((ConstraintLayout.LayoutParams) params);
        }

        if (params instanceof LinearLayout.LayoutParams) {
            return new LinearLayout.LayoutParams((LinearLayout.LayoutParams) params);
        }

        return new ViewGroup.LayoutParams(params);
    }

    @SuppressWarnings("unchecked")
    private static <T extends View> T criarMarcadorCarta(Context context, T marcador,
                                                         ViewGroup.LayoutParams distancia,
                                                         PosicaoMarcadorCarta posicao,
                                                         int tamanhoPercentualAltura,
                                                         int margemPercentualLargura,
                                                         int backgroundRes,
                                                         ImageView imagem,
                                                         int imagemRes,
                                                         TextView texto,
                                                         ConteudoMarcadorCarta conteudo,
                                                         boolean visivel) {
        View viewMarcador = marcador != null ? marcador : new ConstraintLayout(context);

        if (viewMarcador.getId() == View.NO_ID) {
            viewMarcador.setId(View.generateViewId());
        }

        viewMarcador.setVisibility(visivel ? View.VISIBLE : View.GONE);
        viewMarcador.setLayoutParams(criarParamsMarcadorCarta(distancia, posicao, tamanhoPercentualAltura, margemPercentualLargura));

        if (backgroundRes != 0) {
            viewMarcador.setBackgroundResource(backgroundRes);
        }

        if (viewMarcador instanceof ConstraintLayout) {
            ConstraintLayout container = (ConstraintLayout) viewMarcador;
            container.removeAllViews();
            montarConteudoMarcadorCarta(context, container, distancia, imagem, imagemRes, texto, conteudo);
        }

        return (T) viewMarcador;
    }

    private static ConstraintLayout.LayoutParams criarParamsMarcadorCarta(ViewGroup.LayoutParams distancia,
                                                                         PosicaoMarcadorCarta posicao,
                                                                         int tamanhoPercentualAltura,
                                                                         int margemPercentualLargura) {
        int tamanho = Math.max(1, (distancia.height * tamanhoPercentualAltura) / 100);
        int margem = distancia.width > 0 ? (distancia.width * margemPercentualLargura) / 100 : 0;

        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(tamanho, tamanho);

        switch (posicao) {
            case TOPO_ESQUERDA:
                params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
                params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
                params.topMargin = margem;
                params.leftMargin = margem;
                break;
            case TOPO_DIREITA:
                params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
                params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
                params.topMargin = margem;
                params.rightMargin = margem;
                break;
            case BAIXO_ESQUERDA:
                params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
                params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
                params.bottomMargin = margem;
                params.leftMargin = margem;
                break;
            case BAIXO_DIREITA:
                params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
                params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
                params.bottomMargin = margem;
                params.rightMargin = margem;
                break;
            case BAIXO_CENTRO:
                params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
                params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
                params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
                params.bottomMargin = margem;
                break;
            case CENTRO:
                params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
                params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
                params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
                params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
                break;
        }

        return params;
    }

    private static void montarConteudoMarcadorCarta(Context context, ConstraintLayout container,
                                                    ViewGroup.LayoutParams distancia,
                                                    ImageView imagem,
                                                    int imagemRes,
                                                    TextView texto,
                                                    ConteudoMarcadorCarta conteudo) {
        if (conteudo == ConteudoMarcadorCarta.NENHUM) {
            return;
        }

        if (imagem != null) {
            if (imagem.getId() == View.NO_ID) {
                imagem.setId(View.generateViewId());
            }
            imagem.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if (imagemRes != 0) {
                imagem.setImageResource(imagemRes);
            }
        }

        if (texto != null) {
            configurarTextoMarcador(context, texto);
        }

        if (conteudo == ConteudoMarcadorCarta.TEXTO_CENTRAL && texto != null) {
            container.addView(texto, criarParamsTextoMarcador(distancia));
            return;
        }

        if (conteudo == ConteudoMarcadorCarta.IMAGEM_FUNDO_TEXTO) {
            if (imagem != null) {
                container.addView(imagem, criarParamsImagemMarcador());
            }
            if (texto != null) {
                container.addView(texto, criarParamsTextoMarcador(distancia));
            }
            return;
        }

        if (conteudo == ConteudoMarcadorCarta.TEXTO_IMAGEM && texto != null) {
            texto.setGravity(Gravity.CENTER);
            texto.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            container.addView(texto, criarParamsTextoMarcador(distancia));
        }
    }

    private static void configurarTextoMarcador(Context context, TextView texto) {
        if (texto.getId() == View.NO_ID) {
            texto.setId(View.generateViewId());
        }

        texto.setTypeface(ResourcesCompat.getFont(context, R.font.lugate_regular));
        TextViewCompat.setAutoSizeTextTypeWithDefaults(texto, TextViewCompat.AUTO_SIZE_TEXT_TYPE_UNIFORM);
        texto.setTextColor(ContextCompat.getColor(context, R.color.white));
        texto.setGravity(Gravity.CENTER);
    }

    private static ConstraintLayout.LayoutParams criarParamsTextoMarcador(ViewGroup.LayoutParams distancia) {
        int margemTexto = (int) ((distancia.height * 0.5) / 100);

        ConstraintLayout.LayoutParams paramsTexto = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        );
        paramsTexto.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsTexto.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsTexto.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsTexto.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        // A fonte lugate já vem centrada nos números: as margens são iguais em cima e embaixo
        // (mesma área de antes, para o tamanho automático do texto não mudar).
        int margemVertical = Math.round(margemTexto * 2.5f);
        paramsTexto.setMargins(margemTexto, margemVertical, margemTexto, margemVertical);
        return paramsTexto;
    }

    private static ConstraintLayout.LayoutParams criarParamsImagemMarcador() {
        ConstraintLayout.LayoutParams paramsImagem = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        );
        paramsImagem.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsImagem.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsImagem.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsImagem.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        return paramsImagem;
    }

    public static void mostrarAcaoBot(CartaBase carta, boolean ataque, int valor) {
        mostrarAcaoBot(carta, ataque ? R.drawable.espada_icone : R.drawable.defesa, valor);
    }

    public static void mostrarAcaoBot(CartaBase carta, HabilidadeUnidade habilidade, int valor) {
        mostrarAcaoBot(carta, habilidade, valor, 4);
    }

    /**
     * Mostra as ações do turno da unidade (minions: até 2, uma embaixo da outra). Lista vazia
     * esconde tudo. Fora das pílulas (herói), mostra só a primeira.
     */
    public static void mostrarAcoesBot(CartaBase carta, java.util.List<HabilidadeUnidade> acoes,
                                       java.util.List<Integer> valores, int orbesMagia) {
        if (carta == null) return;
        if (acoes == null || acoes.isEmpty()) {
            ocultarAcaoBot(carta);
            return;
        }
        if (!AcaoBotChip.usaChip(carta)) {
            mostrarAcaoBot(carta, acoes.get(0), valores.get(0), orbesMagia);
            return;
        }
        esconderMarcadorAcaoAntigo(carta);
        for (int slot = 0; slot < AcaoBotChip.MAX_ACOES; slot++) {
            if (slot < acoes.size()) {
                HabilidadeUnidade h = acoes.get(slot);
                AcaoBotChip.mostrar(carta, slot, h, valores.get(slot),
                        h == HabilidadeUnidade.MAGIA ? Math.max(0, orbesMagia) : -1);
            } else {
                AcaoBotChip.ocultarSlot(carta, slot);
            }
        }
    }

    /** Esconde só uma ação da unidade (a outra, se houver, continua à mostra). */
    public static void ocultarAcaoBot(CartaBase carta, HabilidadeUnidade habilidade) {
        if (carta == null) return;
        if (AcaoBotChip.usaChip(carta)) {
            AcaoBotChip.ocultarHabilidade(carta, habilidade);
            return;
        }
        ocultarAcaoBot(carta);
    }

    public static void mostrarAcaoBot(CartaBase carta, HabilidadeUnidade habilidade, int valor,
                                      int orbesMagia) {
        if (habilidade == null || habilidade == HabilidadeUnidade.SEM_ACAO) {
            ocultarAcaoBot(carta);
            return;
        }

        // Inimigos: pílula desenhada por código (AcaoBotChip) no lugar dos ícones acao_*.
        if (AcaoBotChip.usaChip(carta)) {
            esconderMarcadorAcaoAntigo(carta);
            AcaoBotChip.mostrar(carta, habilidade, valor,
                    habilidade == HabilidadeUnidade.MAGIA ? Math.max(0, orbesMagia) : -1);
            return;
        }

        int drawableIndicador;
        if (habilidade == HabilidadeUnidade.ATAQUE) {
            drawableIndicador = R.drawable.espada_icone;
        } else if (habilidade == HabilidadeUnidade.DEFESA) {
            drawableIndicador = R.drawable.defesa;
        } else if (habilidade == HabilidadeUnidade.MAGIA) {
            drawableIndicador = R.drawable.acao_magia;
        } else if (habilidade == HabilidadeUnidade.GERAR_BOT) {
            drawableIndicador = R.drawable.acao_minion;   // ação de invocar (drop) minion
        } else {
            drawableIndicador = R.drawable.card_bot;
        }

        if (habilidade == HabilidadeUnidade.MAGIA && AcaoBotView.usaDisplayTopo(carta)) {
            AcaoBotView.mostrar(carta, drawableIndicador, valor, Math.min(4, Math.max(0, orbesMagia)));
            return;
        }

        if (habilidade == HabilidadeUnidade.MAGIA) {
            mostrarAcaoBotMagia(carta, drawableIndicador, valor);
            mostrarOrbesAcaoMagia(carta, orbesMagia);
            return;
        }

        mostrarAcaoBot(carta, drawableIndicador, valor);
    }

    public static void mostrarAcaoBot(CartaBase carta, int drawableIndicador, int valor) {
        if (carta == null) {
            return;
        }

        HabilidadeUnidade habilidadeChip = habilidadePorIndicador(drawableIndicador);
        if (habilidadeChip != null && AcaoBotChip.usaChip(carta)) {
            mostrarAcaoBot(carta, habilidadeChip, valor, -1);
            return;
        }

        // Unidades inimigas: a ação fica no topo, acima da barra de vida ("20 [ícone]").
        if (AcaoBotView.usaDisplayTopo(carta)) {
            View marcadorCentro = carta.view(CartaBase.VIEW_ACAO_BOT);
            if (marcadorCentro != null) {
                removerOrbesAcaoMagia(marcadorCentro);
                marcadorCentro.setVisibility(View.GONE);
            }
            AcaoBotView.mostrar(carta, drawableIndicador, valor, -1);
            return;
        }

        View viewAcaoBot = carta.view(CartaBase.VIEW_ACAO_BOT);
        TextView txtAcaoBot = carta.txt(CartaBase.TXT_ACAO_BOT);

        if (viewAcaoBot == null || txtAcaoBot == null) {
            return;
        }

        removerOrbesAcaoMagia(viewAcaoBot);
        viewAcaoBot.setBackgroundResource(drawableIndicador);
        definirTextoAcaoBot(
                txtAcaoBot,
                viewAcaoBot,
                String.valueOf(Math.max(0, valor))
        );
        posicionarAcaoBotAbaixoDaCarta(carta, viewAcaoBot);
        viewAcaoBot.setVisibility(View.VISIBLE);
        viewAcaoBot.bringToFront();
    }

    /** Ícone antigo -> ação, para quem ainda chama com o drawable (apoio inimigo). */
    private static HabilidadeUnidade habilidadePorIndicador(int drawableIndicador) {
        if (drawableIndicador == R.drawable.espada_icone) return HabilidadeUnidade.ATAQUE;
        if (drawableIndicador == R.drawable.defesa) return HabilidadeUnidade.DEFESA;
        if (drawableIndicador == R.drawable.acao_magia) return HabilidadeUnidade.MAGIA;
        if (drawableIndicador == R.drawable.acao_minion) return HabilidadeUnidade.GERAR_BOT;
        if (drawableIndicador == R.drawable.card_bot) return HabilidadeUnidade.DROP_CARTA;
        return null;
    }

    private static void esconderMarcadorAcaoAntigo(CartaBase carta) {
        AcaoBotView.ocultar(carta);
        View viewAcaoBot = carta.view(CartaBase.VIEW_ACAO_BOT);
        if (viewAcaoBot != null) {
            removerOrbesAcaoMagia(viewAcaoBot);
            viewAcaoBot.setVisibility(View.GONE);
        }
    }

    private static void mostrarAcaoBotMagia(CartaBase carta, int drawableIndicador, int valor) {
        if (carta == null) {
            return;
        }

        View viewAcaoBot = carta.view(CartaBase.VIEW_ACAO_BOT);
        TextView txtAcaoBot = carta.txt(CartaBase.TXT_ACAO_BOT);
        if (viewAcaoBot == null || txtAcaoBot == null) {
            return;
        }

        viewAcaoBot.setBackgroundResource(drawableIndicador);
        definirTextoAcaoBot(
                txtAcaoBot,
                viewAcaoBot,
                String.valueOf(Math.max(0, valor))
        );
        posicionarAcaoBotAbaixoDaCarta(carta, viewAcaoBot);
        viewAcaoBot.setVisibility(View.VISIBLE);
        viewAcaoBot.bringToFront();
    }

    /** Espaço entre a base da carta e o marcador da ação, em % da altura da carta. */
    private static final float ESPACO_ACAO_BOT_ABAIXO = 0.03f;
    /**
     * true: a ação fica em cima da barra de vida (acima da carta); false: logo abaixo da carta.
     */
    private static final int ACAO_BOT_ABAIXO = 0, ACAO_BOT_ACIMA_VIDA = 1, ACAO_BOT_BASE = 2;
    /**
     * Onde fica a ação do bot nas unidades inimigas: {@link #ACAO_BOT_BASE} = centrada na borda de
     * baixo da carta (atual); {@link #ACAO_BOT_ACIMA_VIDA} = acima da barra de vida;
     * {@link #ACAO_BOT_ABAIXO} = logo abaixo da carta.
     */
    private static final int POSICAO_ACAO_BOT = ACAO_BOT_BASE;
    /** Espaço entre o topo da barra de vida e o marcador, em % da largura da carta. */
    private static final float ESPACO_ACAO_BOT_ACIMA = 0.04f;

    /**
     * Unidades inimigas (minion, subminion, chefe): o marcador da ação, no mesmo tamanho, fica fora
     * da carta em vez de no centro dela: em cima da barra de vida ou logo abaixo da carta
     * ({@link #POSICAO_ACAO_BOT}). O marcador continua dentro da carta (segue escala,
     * movimento e transparência dela); só é deslocado para baixo, sem ser cortado.
     */
    private static void posicionarAcaoBotAbaixoDaCarta(CartaBase carta, View viewAcaoBot) {
        if (carta == null || viewAcaoBot == null || !BarraVidaView.ehUnidadeInimiga(carta)
                || !(viewAcaoBot.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup viewCarta = (ViewGroup) viewAcaoBot.getParent();
        int alturaCarta = viewCarta.getHeight() > 0 ? viewCarta.getHeight()
                : (viewCarta.getLayoutParams() != null ? viewCarta.getLayoutParams().height : 0);
        int alturaMarcador = viewAcaoBot.getHeight() > 0 ? viewAcaoBot.getHeight()
                : (viewAcaoBot.getLayoutParams() != null ? viewAcaoBot.getLayoutParams().height : 0);
        if (alturaCarta <= 0 || alturaMarcador <= 0) {
            // Ainda sem medida: posiciona assim que a carta for desenhada.
            viewAcaoBot.post(() -> {
                if (viewAcaoBot.getHeight() > 0 && viewCarta.getHeight() > 0) {
                    posicionarAcaoBotAbaixoDaCarta(carta, viewAcaoBot);
                }
            });
            return;
        }
        viewCarta.setClipChildren(false);
        viewCarta.setClipToPadding(false);
        if (viewCarta.getParent() instanceof ViewGroup) {
            ((ViewGroup) viewCarta.getParent()).setClipChildren(false);
        }
        colocarTextoAcaoBotAoLado(carta, viewAcaoBot, alturaMarcador);
        if (POSICAO_ACAO_BOT == ACAO_BOT_BASE) {
            // Logo abaixo da carta, com uma margem entre a borda de baixo dela e o topo da ação.
            viewAcaoBot.setTranslationY(alturaCarta / 2f + alturaMarcador / 2f + alturaCarta * ESPACO_ACAO_BOT_ABAIXO);
        } else if (POSICAO_ACAO_BOT == ACAO_BOT_ACIMA_VIDA) {
            // Acima da barra de vida (que fica acima da carta: folga + altura, proporcionais à largura).
            int larguraCarta = viewCarta.getWidth() > 0 ? viewCarta.getWidth()
                    : (viewCarta.getLayoutParams() != null ? viewCarta.getLayoutParams().width : 0);
            float alturaBarraEFolga = larguraCarta * (BarraVidaView.ESPACO_REL + BarraVidaView.ALTURA_REL);
            viewAcaoBot.setTranslationY(-(alturaCarta / 2f + alturaBarraEFolga
                    + larguraCarta * ESPACO_ACAO_BOT_ACIMA + alturaMarcador / 2f));
        } else {
            viewAcaoBot.setTranslationY(alturaCarta / 2f + alturaMarcador / 2f + alturaCarta * ESPACO_ACAO_BOT_ABAIXO);
        }
    }

    /** Altura do número da ação ao lado do ícone, em fração da altura do ícone. */
    private static final float TEXTO_ACAO_BOT_LADO_REL = 0.8f;

    /**
     * Unidades inimigas: o número da ação sai de cima do ícone e fica à esquerda dele, numa caixa
     * do mesmo tamanho do ícone; o par [número][ícone] fica centrado em relação à carta. O
     * marcador (fundo = ícone) é deslocado meia largura para a direita e o texto uma largura
     * inteira para a esquerda.
     */
    private static void colocarTextoAcaoBotAoLado(CartaBase carta, View viewAcaoBot, int tamanhoIcone) {
        TextView txt = carta.txt(CartaBase.TXT_ACAO_BOT);
        if (txt == null || !(viewAcaoBot instanceof ViewGroup)) return;
        ((ViewGroup) viewAcaoBot).setClipChildren(false);
        ((ViewGroup) viewAcaoBot).setClipToPadding(false);
        if (txt.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) txt.getLayoutParams();
            if (lp.leftMargin != 0 || lp.topMargin != 0 || lp.rightMargin != 0 || lp.bottomMargin != 0) {
                lp.setMargins(0, 0, 0, 0);
                txt.setLayoutParams(lp);
            }
        }
        float tamanhoPx = tamanhoIcone * TEXTO_ACAO_BOT_LADO_REL;
        txt.setTextSize(TypedValue.COMPLEX_UNIT_PX, tamanhoPx);
        // Encostado no ícone: alinhado à direita da caixa dele.
        txt.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        txt.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
        viewAcaoBot.setTranslationX(tamanhoIcone / 2f);
        txt.setTranslationX(-tamanhoIcone);
    }

    private static void mostrarOrbesAcaoMagia(CartaBase carta, int quantidade) {
        View viewAcaoBot = carta != null ? carta.view(CartaBase.VIEW_ACAO_BOT) : null;
        if (!(viewAcaoBot instanceof ConstraintLayout)) {
            return;
        }

        ConstraintLayout marcador = (ConstraintLayout) viewAcaoBot;
        int quantidadeNormalizada = Math.min(4, Math.max(0, quantidade));
        if (getQuantidadeOrbesAcaoMagia(marcador) == quantidadeNormalizada) {
            return;
        }

        removerOrbesAcaoMagia(marcador);
        marcador.setClipChildren(false);
        marcador.setClipToPadding(false);

        int primeiroCantoVisivel = 4 - quantidadeNormalizada;
        for (int canto = primeiroCantoVisivel; canto < 4; canto++) {
            ImageView orbe = new ImageView(marcador.getContext());
            orbe.setTag(TAG_ORBE_ACAO_MAGIA);
            orbe.setImageResource(R.drawable.orbe);
            orbe.setScaleType(ImageView.ScaleType.FIT_CENTER);

            ConstraintLayout.LayoutParams params = criarParamsOrbeAcaoMagia(canto);
            marcador.addView(orbe, 0, params);
            iniciarRotacaoOrbeMagia(orbe);
        }
    }

    private static int getQuantidadeOrbesAcaoMagia(ViewGroup marcador) {
        int quantidade = 0;
        for (int i = 0; i < marcador.getChildCount(); i++) {
            if (TAG_ORBE_ACAO_MAGIA.equals(marcador.getChildAt(i).getTag())) {
                quantidade += 1;
            }
        }
        return quantidade;
    }

    private static ConstraintLayout.LayoutParams criarParamsOrbeAcaoMagia(int canto) {
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(0, 0);
        params.width = ConstraintLayout.LayoutParams.MATCH_CONSTRAINT;
        params.height = ConstraintLayout.LayoutParams.MATCH_CONSTRAINT;
        params.matchConstraintPercentWidth = 0.42f;
        params.matchConstraintPercentHeight = 0.42f;

        boolean topo = canto < 2;
        boolean esquerda = canto == 0 || canto == 2;
        if (topo) {
            params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        } else {
            params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        }
        if (esquerda) {
            params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        } else {
            params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        }

        params.horizontalBias = esquerda ? 0f : 1f;
        params.verticalBias = topo ? 0f : 1f;
        return params;
    }

    private static void removerOrbesAcaoMagia(View viewAcaoBot) {
        if (!(viewAcaoBot instanceof ViewGroup)) {
            return;
        }

        ViewGroup marcador = (ViewGroup) viewAcaoBot;
        for (int i = marcador.getChildCount() - 1; i >= 0; i--) {
            if (TAG_ORBE_ACAO_MAGIA.equals(marcador.getChildAt(i).getTag())) {
                View orbe = marcador.getChildAt(i);
                pararRotacaoOrbeMagia(orbe);
                marcador.removeViewAt(i);
            }
        }
    }

    public static void removerOrbeAcaoMagia(CartaBase carta, Runnable onComplete) {
        if (AcaoBotChip.removerPip(carta, onComplete)) {
            return;
        }
        if (AcaoBotView.usaDisplayTopo(carta)) {
            AcaoBotView.removerOrbe(carta, onComplete);
            return;
        }
        View viewAcaoBot = carta != null ? carta.view(CartaBase.VIEW_ACAO_BOT) : null;
        if (!(viewAcaoBot instanceof ViewGroup)) {
            if (onComplete != null) onComplete.run();
            return;
        }

        ViewGroup marcador = (ViewGroup) viewAcaoBot;
        for (int i = marcador.getChildCount() - 1; i >= 0; i--) {
            View orbe = marcador.getChildAt(i);
            if (!TAG_ORBE_ACAO_MAGIA.equals(orbe.getTag())) continue;

            orbe.animate().alpha(0f).scaleX(0f).scaleY(0f).setDuration(120L)
                    .withEndAction(() -> {
                        pararRotacaoOrbeMagia(orbe);
                        marcador.removeView(orbe);
                        if (onComplete != null) onComplete.run();
                    }).start();
            return;
        }

        if (onComplete != null) onComplete.run();
    }

    private static void iniciarRotacaoOrbeMagia(View orbe) {
        ObjectAnimator rotacao = ObjectAnimator.ofFloat(orbe, View.ROTATION, 0f, 360f);
        rotacao.setDuration(DURACAO_ROTACAO_ORBE_MAGIA);
        rotacao.setRepeatCount(ObjectAnimator.INFINITE);
        rotacao.setInterpolator(new LinearInterpolator());
        animacoesOrbesMagia.put(orbe, rotacao);
        rotacao.start();
    }

    private static void pararRotacaoOrbeMagia(View orbe) {
        ObjectAnimator rotacao = animacoesOrbesMagia.remove(orbe);
        if (rotacao != null) {
            rotacao.cancel();
        }
    }

    private static void definirTextoAcaoBot(TextView texto, View viewMarcador, String valor) {
        int tamanhoSp = getTamanhoTextoImagemAcaoBot(viewMarcador);

        TextViewCompat.setAutoSizeTextTypeWithDefaults(texto, TextViewCompat.AUTO_SIZE_TEXT_TYPE_NONE);
        texto.setTypeface(ResourcesCompat.getFont(texto.getContext(), R.font.lugate_regular));
        texto.setTextSize(TypedValue.COMPLEX_UNIT_SP, tamanhoSp);
        texto.setIncludeFontPadding(false);
        texto.setGravity(Gravity.CENTER);
        texto.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        texto.setText(valor);
    }

    private static int getTamanhoTextoImagemAcaoBot(View viewAcaoBot) {
        int altura = viewAcaoBot.getHeight() > 0
                ? viewAcaoBot.getHeight()
                : viewAcaoBot.getLayoutParams().height;

        int tamanhoPx = Math.max(1, (altura * 50) / 100);
        return Math.max(1, (int) (tamanhoPx / viewAcaoBot.getResources().getDisplayMetrics().scaledDensity));
    }

    public static void ocultarAcaoBot(CartaBase carta) {
        if (carta == null) {
            return;
        }

        AcaoBotView.ocultar(carta);
        AcaoBotChip.ocultar(carta);

        View viewAcaoBot = carta.view(CartaBase.VIEW_ACAO_BOT);
        TextView txtAcaoBot = carta.txt(CartaBase.TXT_ACAO_BOT);

        if (viewAcaoBot != null) {
            removerOrbesAcaoMagia(viewAcaoBot);
            viewAcaoBot.setVisibility(View.GONE);
        }

        if (txtAcaoBot != null) {
            txtAcaoBot.setText("");
        }
    }

    public static void mostrarTalento(CartaBase carta, Baralho.TalentoDados talento) {
        if (carta == null || talento == null || Objects.equals(carta.tipo, "heroi")) {
            return;
        }

        View viewTalento = carta.view(CartaBase.VIEW_TALENTO);
        TextView txtTalento = carta.txt(CartaBase.TXT_TALENTO);
        if (viewTalento == null) {
            return;
        }

        int resId = viewTalento.getContext().getResources().getIdentifier(
                talento.asset,
                "drawable",
                viewTalento.getContext().getPackageName()
        );
        if (resId == 0) {
            return;
        }

        carta.talento = talento.nome;
        viewTalento.setTag(R.id.tag_talento_equipado, Boolean.TRUE);
        viewTalento.setVisibility(View.VISIBLE);
        viewTalento.setBackgroundResource(resId);
        if (txtTalento != null) {
            txtTalento.setText("");
        }
    }

    public static int getNivelPorXp(int pontos) {
        for (int i = 0; i < Baralho.pontuacao.length; i++) {
            if (pontos < Baralho.pontuacao[i]) {
                return i + 1;
            }
        }
        return Baralho.pontuacao.length + 1;
    }

    public static String getTextoXp() {
        int xpAnterior = 0;

        for (int i = 0; i < Baralho.pontuacao.length; i++) {
            if (ConfiguracoesUsuario.cp < Baralho.pontuacao[i]) {
                int xpProximo = Baralho.pontuacao[i];
                int xpNoNivel = (int) (ConfiguracoesUsuario.cp - xpAnterior);
                int xpTotalNivel = xpProximo - xpAnterior;

                return xpNoNivel + "/" + xpTotalNivel;
            }

            xpAnterior = Baralho.pontuacao[i];
        }

        return Textos.t(Textos.HOME_XP_MAXIMO);
    }

    public static void setTxtStatus(ConstraintLayout view, ConstraintLayout viewRecarga, StrokeTextView txtRecarga,
                                    ConstraintLayout viewPoder, StrokeTextView txtPoder, StrokeTextView txtAnim,
                                    ViewGroup.LayoutParams distancia, View viewTipo, ConstraintLayout viewAmuleto, StrokeTextView txtAmuleto){

        //viewEstilo
        if(txtAnim != null){
            ConstraintLayout.LayoutParams layoutParamsAnim = new ConstraintLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            layoutParamsAnim.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
            layoutParamsAnim.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
            layoutParamsAnim.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
            layoutParamsAnim.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;

            txtAnim.setLayoutParams(layoutParamsAnim);
            txtAnim.setTextSize((float) (distancia.height * 12)/100);
            Typeface fontForca = ResourcesCompat.getFont(txtAnim.getContext(), R.font.lugate_regular);

            txtAnim.setTypeface(fontForca);
            txtAnim.setTextColor(txtAnim.getContext().getResources().getColor(R.color.vermelho));
        }

        criarMarcadorCarta(
                view.getContext(),
                viewRecarga,
                distancia,
                PosicaoMarcadorCarta.BAIXO_ESQUERDA,
                TAMANHO_MARCADOR_STATUS,
                MARGEM_MARCADOR_STATUS,
                0,
                null,
                0,
                txtRecarga,
                ConteudoMarcadorCarta.TEXTO_CENTRAL,
                true
        );
        criarMarcadorCarta(
                view.getContext(),
                viewPoder,
                distancia,
                PosicaoMarcadorCarta.BAIXO_DIREITA,
                TAMANHO_MARCADOR_STATUS,
                MARGEM_MARCADOR_STATUS,
                0,
                null,
                0,
                txtPoder,
                ConteudoMarcadorCarta.TEXTO_CENTRAL,
                true
        );
        criarMarcadorCarta(
                view.getContext(),
                viewTipo,
                distancia,
                PosicaoMarcadorCarta.BAIXO_CENTRO,
                TAMANHO_MARCADOR_STATUS,
                MARGEM_MARCADOR_STATUS,
                0,
                null,
                0,
                null,
                ConteudoMarcadorCarta.NENHUM,
                true
        );
        criarMarcadorCarta(
                view.getContext(),
                viewAmuleto,
                distancia,
                PosicaoMarcadorCarta.TOPO_ESQUERDA,
                TAMANHO_MARCADOR_STATUS,
                MARGEM_MARCADOR_STATUS,
                0,
                null,
                0,
                txtAmuleto,
                ConteudoMarcadorCarta.TEXTO_CENTRAL,
                false
        );

        view.addView(viewTipo);
        view.addView(viewRecarga);
        view.addView(viewPoder);
        view.addView(viewAmuleto);
    }

    public static Baralho.CartaDados buscarPorNome(String nome) {
        return Baralho.buscarPorNome(nome);
    }

    public static void configRuna(View viewTipo, View viewCooldown, View viewPoder, String tipo, boolean temAmuleto, View viewMana){
        configRuna(viewTipo, viewCooldown, viewPoder, tipo, temAmuleto, viewMana, null);
    }

    /** nomeCarta separa o ícone de minion do de subminion (os dois são do tipo "unidade"). */
    public static void configRuna(View viewTipo, View viewCooldown, View viewPoder, String tipo, boolean temAmuleto, View viewMana, String nomeCarta){

        viewCooldown.setVisibility(View.VISIBLE);
        viewCooldown.setBackgroundResource(R.drawable.circulo_padrao);

        configurarIconeTipo(viewTipo, tipo, nomeCarta);

        viewPoder.setVisibility(View.VISIBLE);
        // Círculo de fundo atrás do valor de vida (herói, minion e chefe)
        viewPoder.setBackgroundResource(R.drawable.bola);

        if (Objects.equals(tipo, "heroi")){
            viewCooldown.setBackgroundResource(R.drawable.icone_mana);
        }
        else if (Objects.equals(tipo, "arma")){
            viewPoder.setVisibility(View.GONE);
        }
        else if (Objects.equals(tipo, "armadura")){
            viewPoder.setVisibility(View.GONE);
        }
        else if (Objects.equals(tipo, "unidade") || Objects.equals(tipo, "chefe")){
            viewCooldown.setVisibility(View.GONE);
        }
        else if (Objects.equals(tipo, "sentinela") || Objects.equals(tipo, "magia")) {
            viewCooldown.setVisibility(View.GONE);
            viewPoder.setVisibility(View.GONE);
        }
        else if (Objects.equals(tipo, "consumivel")){
            viewCooldown.setVisibility(View.GONE);
            viewPoder.setVisibility(View.GONE);
        }
        else if (Objects.equals(tipo, "habilidade")){
            viewPoder.setVisibility(View.GONE);
        }

        // Slot de talento (mesma view): sem talento equipado não mostra o círculo vazio.
        if (!Objects.equals(tipo, "heroi")
                && !Boolean.TRUE.equals(viewCooldown.getTag(R.id.tag_talento_equipado))) {
            viewCooldown.setVisibility(View.GONE);
        }

        if (viewMana != null) {
            if (Objects.equals(tipo, "heroi") || Objects.equals(tipo, "unidade") || Objects.equals(tipo, "chefe")
                    || Objects.equals(tipo, "sentinela") || Objects.equals(tipo, "magia")) {
                viewMana.setVisibility(View.GONE);
            } else {
                viewMana.setVisibility(View.VISIBLE);
                viewMana.setBackgroundResource(R.drawable.icone_mana);
            }
        }

    }

    private static void configurarIconeTipo(View viewTipo, String tipo, String nomeCarta) {
        if (viewTipo == null) {
            return;
        }

        viewTipo.setBackgroundResource(R.drawable.circulo_padrao);

        if (!(viewTipo instanceof ImageView)) {
            return;
        }

        ImageView imgTipo = (ImageView) viewTipo;
        imgTipo.setImageResource(getIconeTipo(tipo, nomeCarta));
        imgTipo.setScaleType(ImageView.ScaleType.FIT_CENTER);

        imgTipo.setPadding(0, 0, 0, 0);
    }

    private static int getIconeTipo(String tipo, String nomeCarta) {
        if (Objects.equals(tipo, "heroi")) {
            return R.drawable.heroi;
        }

        if (Objects.equals(tipo, "unidade")) {
            // Assets do usuário: ícone próprio para subminion e para minion.
            boolean subminion = nomeCarta != null
                    && nomeCarta.trim().toLowerCase().startsWith("subminion");
            return subminion ? R.drawable.tipo_subminion : R.drawable.tipo_minion;
        }

        if (Objects.equals(tipo, "chefe")) {
            return R.drawable.chefe;
        }

        if (Objects.equals(tipo, "sentinela") || Objects.equals(tipo, "magia")) {
            return R.drawable.acao_magia;
        }

        if (Objects.equals(tipo, "habilidade")) {
            return R.drawable.habilidade;
        }

        if (Objects.equals(tipo, "armadura")) {
            return R.drawable.armadura;
        }

        if (Objects.equals(tipo, "arma")) {
            return R.drawable.tipo_comum;   // manopla (asset do usuário)
        }

        if (Objects.equals(tipo, "consumivel")) {
            return R.drawable.fogo;
        }

        return R.drawable.item;
    }

    public static void escreverNomeDescricao(String nome, TextView txtNome, TextView txtDescricao){
        Object[][] array = Textos.cartas();

        if (array == null) {
            txtNome.setText("");
            txtDescricao.setText("");
            txtDescricao.setVisibility(View.GONE);
            return;
        }

        for (Object[] item : array) {
            if (item == null || item.length < 2 || !Objects.equals(item[0], nome)) {
                continue;
            }

            txtNome.setText(item[1] instanceof String ? (String) item[1] : "");
            if (item.length < 3 || !(item[2] instanceof TextoImagem[])) {
                txtDescricao.setText("");
                txtDescricao.setVisibility(View.GONE);
                return;
            }

            TextoImagem[] partes = (TextoImagem[]) item[2];
            if (partes == null || partes.length == 0) {
                txtDescricao.setText("");
                txtDescricao.setVisibility(View.GONE);
                return;
            }

            txtDescricao.setVisibility(View.VISIBLE);
            txtDescricao.setText(
                    Suporte.montarTextoImagem(
                            txtDescricao.getContext(),
                            16,
                            comUsos(nome, partes, -1)
                    )
            );
            return;
        }

        Baralho.CartaDados dados = Baralho.buscarPorNome(nome);
        txtNome.setText(dados.isTipo("heroi")
                ? dados.nome.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + dados.nome.substring(1)
                : "");
        txtDescricao.setText("");
        txtDescricao.setVisibility(View.GONE);
    }

    public static void escreverNomeDescricao(CartaBase carta, TextView txtNome, TextView txtDescricao) {
        if (carta == null) {
            escreverNomeDescricao("", txtNome, txtDescricao);
            return;
        }

        escreverNomeDescricao(carta.nome, txtNome, txtDescricao);
        if (carta.usosRestantes >= 0) {
            TextoImagem[] partesUsos = getDescricaoCarta(carta.nome);
            if (partesUsos != null && partesUsos.length > 0) {
                txtDescricao.setText(montarTextoImagem(txtDescricao.getContext(), 16,
                        comUsos(carta.nome, partesUsos, carta.usosRestantes)));
            }
        }
        if (carta.danoExtraPartida > 0) {
            TextoImagem[] partesDano = getDescricaoCarta(carta.nome);
            if (partesDano != null && partesDano.length > 0) {
                int dano = Baralho.buscarPorNome(carta.nome).efeito + Progresso.bonusEfeito(carta.nome);
                txtDescricao.setText(montarTextoImagem(txtDescricao.getContext(), 16,
                        comDanoAtual(partesDano, dano, dano + carta.danoExtraPartida)));
            }
        }
        if (carta.bonusEfeitoVeigarA <= 0) {
            return;
        }

        TextoImagem[] partes = getDescricaoCarta(carta.nome);
        if (partes == null || partes.length == 0) {
            return;
        }

        Baralho.CartaDados dados = Baralho.buscarPorNome(carta.nome);
        int valorBase = dados.efeito > 0 ? dados.efeito + Progresso.bonusEfeito(carta.nome)
                : dados.armadura + Progresso.bonusDefesa(carta.nome);
        if (valorBase <= 0) {
            return;
        }

        String valorTexto = String.valueOf(valorBase);
        String bonusTexto = " (+" + carta.bonusEfeitoVeigarA + " "
                + getNomeCartaTexto("veigar_a") + ")";
        TextoImagem[] partesComBonus = new TextoImagem[partes.length];
        boolean bonusInserido = false;
        for (int indice = 0; indice < partes.length; indice++) {
            TextoImagem parte = partes[indice];
            if (parte == null || parte.tipo != TextoImagem.Tipo.TEXTO || parte.texto == null) {
                partesComBonus[indice] = parte;
                continue;
            }

            String texto = parte.texto;
            int posicaoValor = bonusInserido ? -1 : texto.indexOf(valorTexto);
            if (posicaoValor >= 0) {
                int fimValor = posicaoValor + valorTexto.length();
                texto = texto.substring(0, fimValor) + bonusTexto + texto.substring(fimValor);
                bonusInserido = true;
            }
            partesComBonus[indice] = TextoImagem.texto(texto);
        }

        if (bonusInserido) {
            txtDescricao.setVisibility(View.VISIBLE);
            txtDescricao.setText(montarTextoImagem(txtDescricao.getContext(), 16, partesComBonus));
        }
    }

    /** Troca o dano escrito na descrição (o primeiro número igual a {@code dano}) pelo dano atual. */
    private static TextoImagem[] comDanoAtual(TextoImagem[] partes, int dano, int danoAtual) {
        TextoImagem[] novas = partes.clone();
        for (int i = 0; i < novas.length; i++) {
            TextoImagem parte = novas[i];
            if (parte == null || parte.tipo != TextoImagem.Tipo.TEXTO || parte.texto == null) continue;
            int pos = parte.texto.indexOf(String.valueOf(dano));
            if (pos < 0) continue;
            novas[i] = TextoImagem.texto(parte.texto.substring(0, pos) + danoAtual
                    + parte.texto.substring(pos + String.valueOf(dano).length()));
            break;
        }
        return novas;
    }

    /**
     * Acrescenta a linha de usos nas cartas com limite (mana, reforço): fora da partida mostra os
     * usos por partida do nível atual; na partida ({@code restantes >= 0}) mostra quantos sobram.
     */
    private static TextoImagem[] comUsos(String nome, TextoImagem[] partes, int restantes) {
        Baralho.CartaDados dados = Baralho.buscarPorNome(nome);
        if (!dados.temLimiteUsos()) return partes;
        int total = dados.usosNoNivel(Progresso.getNivel(nome));
        String linha = restantes >= 0
                ? Textos.t(Textos.CARTA_USOS_RESTANTES, restantes, total)
                : Textos.t(Textos.CARTA_USOS_PARTIDA, total);
        TextoImagem[] novas = java.util.Arrays.copyOf(partes, partes.length + 1);
        novas[partes.length] = TextoImagem.texto("\n" + linha);
        return novas;
    }

    private static TextoImagem[] getDescricaoCarta(String nome) {
        Object[][] array = Textos.cartas();
        if (array == null) {
            return null;
        }
        for (Object[] item : array) {
            if (item != null && item.length >= 3 && Objects.equals(item[0], nome)
                    && item[2] instanceof TextoImagem[]) {
                return (TextoImagem[]) item[2];
            }
        }
        return null;
    }

    public static String getNomeCartaTexto(String nome) {
        Object[][] array = Textos.cartas();
        if (array != null) {
            for (Object[] item : array) {
                if (item != null && item.length >= 2 && Objects.equals(item[0], nome)
                        && item[1] instanceof String) {
                    return (String) item[1];
                }
            }
        }
        return nome;
    }
}
