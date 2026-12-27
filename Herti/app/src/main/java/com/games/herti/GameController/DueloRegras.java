package com.games.herti.GameController;

import com.games.herti.Baralho;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Regras do modo Duelo (estilo Yu-Gi-Oh), sem nada de UI.
 *
 * - Cada lado tem {@link #VIDA_INICIAL} pontos de vida e {@link #SLOTS_CAMPO} espaços no campo.
 * - O campo começa vazio: herói e minion ficam no deck e são invocados como as outras cartas.
 * - O jogador sempre começa e não pode atacar no primeiro turno (nem compra nele).
 * - Combate: se a vida da carta atacante for maior ou igual à da defensora, a defensora é destruída
 *   e o dono dela perde a diferença; senão a atacante é destruída e o dono dela perde a diferença.
 *   Sem cartas no campo rival, o ataque vai direto na vida (dano = vida da carta).
 * - Herói e minion principal destruídos voltam para a mão do dono; o resto vai para o descarte.
 * - Magias (tipo "magia") não ocupam campo: causam o efeito como dano direto na vida do rival.
 */
public final class DueloRegras {

    public static final int VIDA_INICIAL = 200;
    /** 6 zonas por lado (a orbe de vida fica entre os campos). */
    public static final int SLOTS_CAMPO = 6;
    public static final int MANA_POR_TURNO = 3;
    public static final int MAO_INICIAL = 4;
    /** Deck fixo do bot por enquanto. */
    public static final List<String> DECK_BOT = Collections.unmodifiableList(
            java.util.Arrays.asList("minion1", "magia1", "magia2", "carta_magia3"));

    public static final class Lado {
        public final boolean jogador;
        public int vida = VIDA_INICIAL;
        public int mana;
        public final List<String> deck = new ArrayList<>();
        public final List<String> mao = new ArrayList<>();
        public final List<String> descarte = new ArrayList<>();
        public final String[] campo = new String[SLOTS_CAMPO];
        public final boolean[] atacou = new boolean[SLOTS_CAMPO];

        Lado(boolean jogador) {
            this.jogador = jogador;
            for (int i = 0; i < SLOTS_CAMPO; i++) campo[i] = "";
        }

        public boolean temCartaNoCampo() {
            for (String carta : campo) if (!carta.isEmpty()) return true;
            return false;
        }

        public int slotLivre() {
            for (int i = 0; i < SLOTS_CAMPO; i++) if (campo[i].isEmpty()) return i;
            return -1;
        }
    }

    /** Resultado de um ataque, para a tela animar. */
    public static final class Combate {
        public boolean direto;
        public boolean defensoraDestruida;
        public boolean atacanteDestruida;
        public int danoDonoDefensora;
        public int danoDonoAtacante;
        public boolean defensoraVoltouMao;
        public boolean atacanteVoltouMao;
    }

    public final Lado jogador = new Lado(true);
    public final Lado bot = new Lado(false);
    private final Random random = new Random();
    private boolean turnoJogador;
    private int turnoNumero;

    public DueloRegras(List<String> deckJogador) {
        for (String carta : deckJogador) {
            if (carta != null && !carta.trim().isEmpty()) jogador.deck.add(carta.trim());
        }
        bot.deck.addAll(DECK_BOT);
        Collections.shuffle(jogador.deck, random);
        Collections.shuffle(bot.deck, random);
        for (int i = 0; i < MAO_INICIAL; i++) {
            comprar(jogador);
            comprar(bot);
        }
    }

    public boolean isTurnoJogador() { return turnoJogador; }
    public int getTurnoNumero() { return turnoNumero; }

    /** O jogador só ataca a partir do segundo turno dele. */
    public boolean jogadorPodeAtacarNesteTurno() {
        return turnoJogador && turnoNumero > 1;
    }

    public Lado ladoAtual() { return turnoJogador ? jogador : bot; }
    public Lado rival(Lado lado) { return lado == jogador ? bot : jogador; }

    /** Começa o próximo turno: recarrega a mana, libera ataques e compra (exceto no 1º turno). */
    public String iniciarTurno(boolean doJogador) {
        turnoJogador = doJogador;
        turnoNumero++;
        Lado lado = ladoAtual();
        lado.mana = MANA_POR_TURNO;
        for (int i = 0; i < SLOTS_CAMPO; i++) lado.atacou[i] = false;
        return turnoNumero == 1 ? null : comprar(lado);
    }

    /** Compra uma carta; com o deck vazio, o descarte é embaralhado de volta. */
    public String comprar(Lado lado) {
        if (lado.deck.isEmpty() && !lado.descarte.isEmpty()) {
            lado.deck.addAll(lado.descarte);
            lado.descarte.clear();
            Collections.shuffle(lado.deck, random);
        }
        if (lado.deck.isEmpty()) return null;
        String carta = lado.deck.remove(0);
        lado.mao.add(carta);
        return carta;
    }

    public static int custo(String carta) {
        return Math.max(0, Baralho.buscarPorNome(carta).mana);
    }

    public static int forca(String carta) {
        // Inclui o bônus de nível da carta do jogador (cartas do bot não têm nível).
        return Math.max(0, Baralho.buscarPorNome(carta).vida + com.games.herti.Ferramentas.Progresso.bonusVida(carta));
    }

    public static boolean isMagia(String carta) {
        return Baralho.buscarPorNome(carta).isTipo("magia") || ehCartaMagia(carta);
    }

    /** magia1, magia2, magia3: cartas de dano direto (no Duelo, na vida do rival). */
    public static boolean ehCartaMagia(String carta) {
        return carta != null && carta.trim().toLowerCase(java.util.Locale.ROOT).matches("(carta_)?magia\\d+");
    }

    /** Herói e minion principal voltam para a mão ao serem destruídos. */
    public static boolean voltaParaMao(String carta) {
        Baralho.CartaDados dados = Baralho.buscarPorNome(carta);
        return dados.isTipo("heroi") || dados.isTipo("unidade");
    }

    public boolean podeInvocar(Lado lado, int indiceMao, int slot) {
        if (lado != ladoAtual() || indiceMao < 0 || indiceMao >= lado.mao.size()) return false;
        if (slot < 0 || slot >= SLOTS_CAMPO || !lado.campo[slot].isEmpty()) return false;
        String carta = lado.mao.get(indiceMao);
        return !isMagia(carta) && custo(carta) <= lado.mana;
    }

    public String invocar(Lado lado, int indiceMao, int slot) {
        if (!podeInvocar(lado, indiceMao, slot)) return null;
        String carta = lado.mao.remove(indiceMao);
        pagarMana(lado, carta);
        lado.campo[slot] = carta;
        lado.atacou[slot] = false;
        return carta;
    }

    /** Desconta o custo da carta; no modo desenvolvedor o jogador não gasta mana (o bot gasta normal). */
    private void pagarMana(Lado lado, String carta) {
        if (lado.jogador && com.games.herti.Ferramentas.Progresso.modoDev()) return;
        lado.mana -= custo(carta);
    }

    public boolean podeUsarMagia(Lado lado, int indiceMao) {
        if (lado != ladoAtual() || indiceMao < 0 || indiceMao >= lado.mao.size()) return false;
        String carta = lado.mao.get(indiceMao);
        return isMagia(carta) && custo(carta) <= lado.mana;
    }

    /** Magia: dano direto na vida do rival. Retorna o dano causado (-1 se não pôde usar). */
    public int usarMagia(Lado lado, int indiceMao) {
        if (!podeUsarMagia(lado, indiceMao)) return -1;
        String carta = lado.mao.remove(indiceMao);
        pagarMana(lado, carta);
        lado.descarte.add(carta);
        int dano = Math.max(0, Baralho.buscarPorNome(carta).efeito);
        Lado alvo = rival(lado);
        alvo.vida = Math.max(0, alvo.vida - dano);
        return dano;
    }

    public boolean podeAtacar(Lado lado, int slot) {
        if (lado != ladoAtual() || slot < 0 || slot >= SLOTS_CAMPO) return false;
        if (lado.campo[slot].isEmpty() || lado.atacou[slot]) return false;
        return !lado.jogador || jogadorPodeAtacarNesteTurno();
    }

    /** Alvo -1 = ataque direto (só quando o rival não tem cartas no campo). */
    public boolean alvoValido(Lado lado, int alvo) {
        Lado inimigo = rival(lado);
        if (alvo < 0) return !inimigo.temCartaNoCampo();
        return alvo < SLOTS_CAMPO && !inimigo.campo[alvo].isEmpty();
    }

    public Combate atacar(Lado lado, int slot, int alvo) {
        if (!podeAtacar(lado, slot) || !alvoValido(lado, alvo)) return null;
        Lado inimigo = rival(lado);
        Combate combate = new Combate();
        lado.atacou[slot] = true;
        int ataque = forca(lado.campo[slot]);

        if (alvo < 0) {
            combate.direto = true;
            combate.danoDonoDefensora = ataque;
            inimigo.vida = Math.max(0, inimigo.vida - ataque);
            return combate;
        }

        int defesa = forca(inimigo.campo[alvo]);
        if (ataque >= defesa) {
            combate.defensoraDestruida = true;
            combate.danoDonoDefensora = ataque - defesa;
            inimigo.vida = Math.max(0, inimigo.vida - combate.danoDonoDefensora);
            combate.defensoraVoltouMao = destruir(inimigo, alvo);
        } else {
            combate.atacanteDestruida = true;
            combate.danoDonoAtacante = defesa - ataque;
            lado.vida = Math.max(0, lado.vida - combate.danoDonoAtacante);
            combate.atacanteVoltouMao = destruir(lado, slot);
        }
        return combate;
    }

    /** Tira a carta do campo; retorna true se ela voltou para a mão do dono. */
    private boolean destruir(Lado lado, int slot) {
        String carta = lado.campo[slot];
        lado.campo[slot] = "";
        lado.atacou[slot] = false;
        if (voltaParaMao(carta)) {
            lado.mao.add(carta);
            return true;
        }
        lado.descarte.add(carta);
        return false;
    }

    /** null enquanto ninguém zerou a vida; true = jogador venceu. */
    public Boolean vencedorJogador() {
        if (bot.vida <= 0) return true;
        if (jogador.vida <= 0) return false;
        return null;
    }
}
