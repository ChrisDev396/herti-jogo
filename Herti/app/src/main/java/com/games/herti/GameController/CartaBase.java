package com.games.herti.GameController;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.games.herti.Ferramentas.ControleValores;

import java.util.ArrayList;
import java.util.List;

public class CartaBase {
    public static final String VIEW_CARTA = "carta";
    public static final String VIEW_BORDA = "borda";
    public static final String VIEW_TIPO = "tipo";
    public static final String VIEW_COOLDOWN = "cooldown";
    public static final String VIEW_PODER = "poder";
    public static final String VIEW_ANIM = "anim";
    public static final String VIEW_BORDA_ACAO = "bordaAcao";
    public static final String VIEW_MANA = "mana";
    public static final String VIEW_TALENTO = VIEW_COOLDOWN;
    public static final String VIEW_NIVEL = "nivel";
    public static final String VIEW_ANIM_USO = "animUso";
    public static final String VIEW_ACAO_BOT = "acaoBot";

    public static final String TXT_COOLDOWN = "cooldown";
    public static final String TXT_PODER = "poder";
    public static final String TXT_ANIM = "anim";
    public static final String TXT_MANA = "mana";
    public static final String TXT_TALENTO = TXT_COOLDOWN;
    public static final String TXT_NIVEL = "nivel";
    public static final String TXT_ACAO_BOT = "acaoBot";

    public CartaBase(String nome,ImageView imgView, ImageView imgAnim,
                     ControleValores viewMarcadores,
                     ControleValores txtMarcadores, Context context){
        this.nome = nome;
        this.imgView = imgView;
        this.imgAnim = imgAnim;
        this.viewMarcadores = viewMarcadores;
        this.txtMarcadores = txtMarcadores;
    }

    public CartaBase(String nome, ImageView imgView, ImageView imgAnim,
                     List<View> viewMarcadores,
                     List<TextView> txtMarcadores, Context context){
        this(
                nome,
                imgView,
                imgAnim,
                criarControleViewsLegado(viewMarcadores),
                criarControleTxtLegado(txtMarcadores),
                context
        );
    }
    public boolean ehApoioInimigo() {
        return "sentinela".equals(tipo) || "magia".equals(tipo);
    }

    public String nome;
    public List<String> marcador = new ArrayList<>();
    public int vida;
    public int dano;
    public int mana;
    public int armadura;
    /** Valor do efeito próprio já com o bônus da fase (ex.: dano da Armadura de fogo). */
    public int valorEfeito;
    /** Vida máxima (jogador: muda com a fase); 0 = sem limite definido. */
    public int vidaMaxima;
    public int nivel;
    public int defesaBotAtual;
    public int defesaBotPlanejada;
    public int recarga;
    public boolean ataque = false;
    public boolean botAcaoAtaque = false;
    public boolean botAtaqueVerdadeiro = false;
    public boolean ataqueDesarmado = false;
    /** Livro Arcano: a ação atual desta unidade foi removida (pula a vez dela e passa para a próxima). */
    public boolean acaoCancelada = false;
    public String botAcaoAtual = "";
    public String habilidadeUnidade = HabilidadeUnidade.SEM_ACAO.getId();
    public List<String> habilidadesUnidade = new ArrayList<>();
    public int indiceHabilidadeUnidade = 0;
    /**
     * Ações desta unidade no turno (ids, sem "sem_acao"). Minions sorteiam 2 ações diferentes por
     * turno (uma pode ser "nada", e aí fica só 1); as outras unidades usam a ação do ciclo.
     * Ver {@link AcoesBot}.
     */
    public List<String> acoesTurno = new ArrayList<>();
    /** Carta da mão congelada (minion 5): não pode ser jogada neste turno. */
    public boolean congelada = false;
    public int orbesMagiaRestantes = -1;
    public int manaHeroiAntesDeAtivar = -1;
    public int bonusEfeitoVeigarA = 0;
    public String tipo;
    public boolean cemiterio = false;
    public boolean aguardandoEntradaHorda = false;
    public boolean noBaralho = false;
    public ImageView imgView;
    public ImageView imgAnim;
    public ControleValores viewMarcadores;
    public ControleValores txtMarcadores;
    public String passiva;
    public String talento = "";
    public String idCopiaDeck = "";
    /** Usos que ainda restam na partida (cartas com limite de usos); -1 = sem limite. */
    public int usosRestantes = -1;
    /** Quanto o dano desta carta já subiu na partida (Fantasma); só para mostrar no detalhe. */
    public int danoExtraPartida = 0;
    /** Alvo escolhido com a flecha de mira (cartas de alvo único, ex.: bola de fogo). */
    public CartaBase alvoSelecionado;

    public View view(String nome) {
        return viewMarcadores != null ? viewMarcadores.obterView(nome) : null;
    }

    public ImageView image(String nome) {
        return viewMarcadores != null ? viewMarcadores.obterImageView(nome) : null;
    }

    public TextView txt(String nome) {
        return txtMarcadores != null ? txtMarcadores.obterTextView(nome) : null;
    }

    private static ControleValores criarControleViewsLegado(List<View> views) {
        ControleValores controle = new ControleValores("viewMarcadores");
        String[] nomes = {
                VIEW_CARTA,
                VIEW_BORDA,
                VIEW_TIPO,
                VIEW_COOLDOWN,
                VIEW_PODER,
                VIEW_ANIM,
                VIEW_BORDA_ACAO,
                VIEW_MANA,
                VIEW_NIVEL,
                VIEW_ANIM_USO,
                VIEW_ACAO_BOT
        };

        if (views != null) {
            for (int i = 0; i < views.size() && i < nomes.length; i++) {
                controle.adicionarView(nomes[i], views.get(i));
            }
        }

        return controle;
    }

    private static ControleValores criarControleTxtLegado(List<TextView> textos) {
        ControleValores controle = new ControleValores("txtMarcadores");
        String[] nomes = {
                TXT_COOLDOWN,
                TXT_PODER,
                TXT_ANIM,
                TXT_MANA,
                TXT_NIVEL,
                TXT_ACAO_BOT
        };

        if (textos != null) {
            for (int i = 0; i < textos.size() && i < nomes.length; i++) {
                controle.adicionarTextView(nomes[i], textos.get(i));
            }
        }

        return controle;
    }
}
