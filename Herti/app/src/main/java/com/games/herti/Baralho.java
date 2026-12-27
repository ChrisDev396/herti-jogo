package com.games.herti;

import com.games.herti.GameController.BalanceamentoJogo;
import com.games.herti.GameController.HabilidadeUnidade;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Baralho {
    public static class CartaDados {
        public final String nome;
        public final int vida;
        public final String tipo;
        public final int efeito;
        public final int mana;
        public final int armadura;
        public final List<HabilidadeUnidade> habilidadesUnidade;

        public CartaDados(String nome, int vida, String tipo, int efeito, int mana) {
            this(nome, vida, tipo, efeito, mana, 0);
        }

        public CartaDados(String nome, int vida, String tipo, int efeito, int mana, int armadura) {
            this(nome, vida, tipo, efeito, mana, armadura, new HabilidadeUnidade[]{HabilidadeUnidade.SEM_ACAO});
        }

        public CartaDados(String nome, int vida, String tipo, int efeito, int mana,
                          int armadura, HabilidadeUnidade... habilidadesUnidade) {
            this.nome = nome;
            this.vida = vida;
            this.tipo = tipo;
            this.efeito = efeito;
            this.mana = mana;
            this.armadura = armadura;
            // Regras do BalanceamentoJogo: só herói tem MAGIA; só minion tem DROP_CARTA/GERAR_BOT
            this.habilidadesUnidade = Collections.unmodifiableList(BalanceamentoJogo.filtrarHabilidades(
                    BalanceamentoJogo.getPapel(nome, tipo), criarListaHabilidades(habilidadesUnidade)));
        }

        /**
         * Crescimento do bot pela fase em que ele aparece: na fase 1 valem os status base; em cada
         * fase seguinte soma (fase x estes valores) - estes valores, ou seja, (fase - 1) x valor
         * (fase 2 = base + 1x, fase 3 = base + 2x...). 0 = não cresce.
         */
        private int danoPorNivel;
        private int vidaPorNivel;
        private int defesaPorNivel;

        /** Ex.: {@code new CartaDados(...).porNivel(1, 4)}: na fase 3, +2 de dano e +8 de vida. */
        public CartaDados porNivel(int danoPorNivel, int vidaPorNivel) {
            return porNivel(danoPorNivel, vidaPorNivel, 0);
        }

        /** Ex.: {@code .porNivel(4, 60, 6)}: na fase 3, +8 de dano, +120 de vida e +12 de defesa. */
        public CartaDados porNivel(int danoPorNivel, int vidaPorNivel, int defesaPorNivel) {
            this.danoPorNivel = Math.max(0, danoPorNivel);
            this.vidaPorNivel = Math.max(0, vidaPorNivel);
            this.defesaPorNivel = Math.max(0, defesaPorNivel);
            return this;
        }

        /**
         * Valor do efeito próprio da carta (coluna "Valor efeito" do status_cartas.txt). No minion de
         * fogo é o dano que a Armadura de fogo devolve a cada golpe; no Fantasma é quanto o dano dele
         * sobe a cada uso na partida. Cresce por fase (ou nível da carta) pela regra dos outros status.
         */
        private int valorEfeito;
        private int valorEfeitoPorNivel;

        /** Ex.: {@code .valorEfeito(15, 5)}: 15 na fase 1, 20 na fase 2, 25 na fase 3... */
        public CartaDados valorEfeito(int valor, int porNivel) {
            this.valorEfeito = Math.max(0, valor);
            this.valorEfeitoPorNivel = Math.max(0, porNivel);
            return this;
        }

        public int getValorEfeito() {
            return valorEfeito;
        }

        public int getValorEfeitoPorNivel() {
            return valorEfeitoPorNivel;
        }

        /** Valor do efeito na fase dada: base na fase 1; depois (valor por nível x fase) - valor por nível. */
        public int valorEfeitoNaFase(int fase) {
            return valorEfeito + (fase <= 1 ? 0 : (valorEfeitoPorNivel * fase) - valorEfeitoPorNivel);
        }

        public int getDanoPorNivel() {
            return danoPorNivel;
        }

        public int getVidaPorNivel() {
            return vidaPorNivel;
        }

        public int getDefesaPorNivel() {
            return defesaPorNivel;
        }

        /** True se a carta cresce com a fase (algum valor por nível maior que 0). */
        public boolean cresceComFase() {
            return danoPorNivel > 0 || vidaPorNivel > 0 || defesaPorNivel > 0;
        }

        /** Defesa extra na fase dada: 0 na fase 1; depois (defesa por nível x fase) - defesa por nível. */
        public int bonusDefesaFase(int fase) {
            return fase <= 1 ? 0 : (defesaPorNivel * fase) - defesaPorNivel;
        }

        /** Status {vida, dano, defesa} do bot na fase dada: base + bônus da fase. */
        public int[] statusNaFase(int fase) {
            return new int[]{vida + bonusVidaFase(fase), efeito + bonusDanoFase(fase), armadura + bonusDefesaFase(fase)};
        }

        /** Dano extra na fase dada: 0 na fase 1; depois (dano por nível x fase) - dano por nível. */
        public int bonusDanoFase(int fase) {
            return fase <= 1 ? 0 : (danoPorNivel * fase) - danoPorNivel;
        }

        /** Vida extra na fase dada: 0 na fase 1; depois (vida por nível x fase) - vida por nível. */
        public int bonusVidaFase(int fase) {
            return fase <= 1 ? 0 : (vidaPorNivel * fase) - vidaPorNivel;
        }

        /**
         * Evolução das cartas do jogador (só dano): nível 1 = efeito base; cada nível acima soma
         * este valor (nível 2 = base + 1x, nível 3 = base + 2x...). Sem definir: ESCALA (10) se a carta tem
         * efeito, 0 se não tem (anel, veneno, livro...).
         */
        private int danoPorNivelCarta = -1;

        /** Ex.: {@code new CartaDados(...).porNivelCarta(20)}: no nível 3, +40 de dano. */
        public CartaDados porNivelCarta(int danoPorNivel) {
            this.danoPorNivelCarta = Math.max(0, danoPorNivel);
            return this;
        }

        public int getDanoPorNivelCarta() {
            return danoPorNivelCarta >= 0 ? danoPorNivelCarta : (efeito > 0 ? ESCALA : 0);
        }

        /** Dano extra da carta do jogador no nível dado: 0 no nível 1, (nível - 1) x dano por nível. */
        public int bonusDanoNivel(int nivel) {
            return Math.max(0, nivel - 1) * getDanoPorNivelCarta();
        }

        /**
         * Evolução da defesa das cartas do jogador (anel, veneno...): mesma regra do dano, nível 1 =
         * defesa base e cada nível acima soma este valor. 0 = não cresce.
         */
        private int defesaPorNivelCarta = 0;

        /** Ex.: {@code new CartaDados(...).defesaPorNivelCarta(5)}: no nível 3, +10 de defesa. */
        public CartaDados defesaPorNivelCarta(int defesaPorNivel) {
            this.defesaPorNivelCarta = Math.max(0, defesaPorNivel);
            return this;
        }

        public int getDefesaPorNivelCarta() {
            return defesaPorNivelCarta;
        }

        /** Defesa extra da carta do jogador no nível dado: (defesa por nível x nível) - defesa por nível. */
        public int bonusDefesaNivel(int nivel) {
            return Math.max(0, nivel - 1) * defesaPorNivelCarta;
        }

        /**
         * Cartas com usos limitados por partida (mana, reforço): o nível não aumenta o efeito,
         * aumenta os usos. Nível 1 = 1 uso; cada nível acima soma este valor. 0 = sem limite.
         */
        private int usosPorNivel = 0;

        /** Ex.: {@code .usosPorNivel(1)}: nível 1 = 1 uso, nível 3 = 3 usos. O efeito fica fixo. */
        public CartaDados usosPorNivel(int usos) {
            this.usosPorNivel = Math.max(0, usos);
            this.danoPorNivelCarta = 0;
            return this;
        }

        public boolean temLimiteUsos() {
            return usosPorNivel > 0;
        }

        /** Usos por partida no nível dado (só vale se {@link #temLimiteUsos()}). */
        public int usosNoNivel(int nivel) {
            return 1 + Math.max(0, nivel - 1) * usosPorNivel;
        }

        public boolean isTipo(String tipo) {
            return this.tipo != null && this.tipo.equalsIgnoreCase(tipo);
        }

        private static List<HabilidadeUnidade> criarListaHabilidades(HabilidadeUnidade[] habilidadesUnidade) {
            List<HabilidadeUnidade> habilidades = new ArrayList<>();
            if (habilidadesUnidade != null) {
                for (HabilidadeUnidade habilidade : habilidadesUnidade) {
                    if (habilidade != null) {
                        habilidades.add(habilidade);
                    }
                }
            }

            if (habilidades.isEmpty()) {
                habilidades.add(HabilidadeUnidade.SEM_ACAO);
            }

            return Collections.unmodifiableList(habilidades);
        }
    }

    public static class TalentoDados {
        public final String asset;
        public final String nome;
        public final String descricao;

        public TalentoDados(String asset, String nome, String descricao) {
            this.asset = asset;
            this.nome = nome;
            this.descricao = descricao;
        }
    }

    /** Carta de alvo único: jogada mirando uma unidade inimiga com a flecha. */
    public static final String CARTA_BOLA_FOGO = "carta_bola_fogo";

    /** Foice Sombria: alvo único, dano que ignora a defesa. */
    public static final String CARTA_FOICE = "kit";
    /** Garra de Lufor: alvo único, dano e cancela o próximo ataque do alvo. */
    public static final String CARTA_GARRA_LUFOR = "lufor_a";
    /** Fantasma: alvo único; a cada uso, o dano dele sobe (Valor efeito) até o fim da partida. */
    public static final String CARTA_FANTASMA = "carta_fantasma";
    /** Martelo: alvo único; dano e remove o ataque que o alvo faria no turno. */
    public static final String CARTA_MARTELO = "carta_souzar_a";

    /** Quanto o dano da carta sobe a cada vez que ela é usada na partida (0 = não sobe). */
    public static int danoExtraPorUso(String nome, int nivel) {
        return nome != null && CARTA_FANTASMA.equalsIgnoreCase(nome.trim())
                ? buscarPorNome(nome).valorEfeitoNaFase(nivel) : 0;
    }

    /** Gume do Trovão: X de dano em cada carta inimiga em campo, multiplicado por quantas elas são. */
    public static final String CARTA_GUME_DO_TROVAO = "carta_gume_do_trovao";
    /** Dano do Gume do Trovão em cada carta: dano da carta × cartas inimigas em campo. */
    public static int danoPorCartasEmCampo(int dano, int cartasEmCampo) {
        return dano * Math.max(1, cartasEmCampo);
    }
    /** Martelo Tóxico: alvo único; os respingos causam metade do dano nas outras unidades inimigas. */
    public static final String CARTA_TOXICO = "toxico";
    /** Martelo da Luz: raio de luz numa unidade inimiga aleatória; remove todas as ações ativas dela. */
    public static final String CARTA_LUZ = "carta_luz";
    /** Cetro Vampírico: dano em todos os inimigos e cura o jogador no dano que entrou na vida deles. */
    public static final String CARTA_CETRO_VAMPIRICO = "carta_cetro_vampirico";
    /** Lua: alvo único; o dano da carta vale para cada mana que o jogador tem ao jogá-la. */
    public static final String CARTA_LUA = "carta_lua";

    /**
     * Dano da Lua: dano da carta × mana, contando a mana de antes de pagar o custo. Nunca zera: jogada
     * de graça (talento Impulso) sem nenhuma mana, vale como 1. As outras cartas ficam como estão.
     */
    public static int danoPorMana(String nome, int dano, int manaAntesDePagar) {
        return CARTA_LUA.equalsIgnoreCase(nome) ? dano * Math.max(1, manaAntesDePagar) : dano;
    }
    /** Solar: derrete a defesa ativa de todas as unidades inimigas e depois causa o dano em todas. */
    public static final String CARTA_SOLAR = "carta_solar";
    /** Livro Arcano: compra cartas e recupera mana. */
    public static final String CARTA_LIVRO = "livro";
    public static final int COMPRA_LIVRO = 1;
    public static final int MANA_LIVRO = 1;

    /** Cartas que exigem escolher um alvo (flecha de mira) em vez de arrastar a carta. */
    public static boolean exigeAlvo(String nomeCarta) {
        if (nomeCarta == null) return false;
        String nome = nomeCarta.trim();
        return CARTA_BOLA_FOGO.equalsIgnoreCase(nome)
                || "carta_clava".equalsIgnoreCase(nome)
                || "carta_magia3".equalsIgnoreCase(nome)
                || CARTA_FANTASMA.equalsIgnoreCase(nome)
                || CARTA_MARTELO.equalsIgnoreCase(nome)
                || CARTA_FOICE.equalsIgnoreCase(nome)
                || CARTA_GARRA_LUFOR.equalsIgnoreCase(nome)
                || CARTA_LIVRO.equalsIgnoreCase(nome)
                || CARTA_LUA.equalsIgnoreCase(nome)
                || CARTA_TOXICO.equalsIgnoreCase(nome);
    }

    public static final CartaDados CARTA_VAZIA = new CartaDados("", 0, "", 0, 0);

    /** Jogador interno (sem carta visível); ocupa a posição 0 do deck salvo. */
    public static final String JOGADOR = "jogador";
    /**
     * Escala dos números do jogo: vida, dano, cura e defesa usam 10× os valores originais
     * (ex.: vida do jogador 20 → 200). Mana, custos, compras e quantidades não mudam.
     */
    public static final int ESCALA = 10;
    /**
     * Vida inicial e máxima do jogador na fase 1 (nenhuma cura passa da vida máxima da fase).
     * Regra (20/12/2026): 50 na fase 1 e +10 por fase, como os bots:
     * (vida por fase × fase) − vida por fase. Fase 6 = 100.
     */
    public static final int VIDA_JOGADOR = 50;
    public static final int VIDA_JOGADOR_POR_FASE = 10;
    /** Modo sobrevivência: o jogador sempre começa com 100 de vida, em qualquer nível. */
    public static final int VIDA_JOGADOR_SOBREVIVENCIA = 100;

    /** Vida inicial e máxima do jogador na fase (ou nível da sobrevivência) dada. */
    public static int vidaJogadorNaFase(int fase) {
        int f = Math.max(1, fase);
        return VIDA_JOGADOR + (VIDA_JOGADOR_POR_FASE * f) - VIDA_JOGADOR_POR_FASE;
    }
    public static final int MANA_JOGADOR = 3;

    /**
     * Ações de um minion (20/12/2026): todos têm nada, ataque, defesa e invocar minion; o minion 1
     * só essas, os outros somam a ação própria. A cada turno o minion sorteia 2 diferentes
     * (ver GameController.AcoesBot).
     */
    private static HabilidadeUnidade[] acoesMinion(HabilidadeUnidade... proprias) {
        HabilidadeUnidade[] padrao = {HabilidadeUnidade.SEM_ACAO, HabilidadeUnidade.ATAQUE,
                HabilidadeUnidade.DEFESA, HabilidadeUnidade.GERAR_BOT};
        HabilidadeUnidade[] todas = java.util.Arrays.copyOf(padrao, padrao.length + proprias.length);
        System.arraycopy(proprias, 0, todas, padrao.length, proprias.length);
        return todas;
    }

    public static CartaDados[] colecao = {
//            new CartaDados("baunica", 15, "heroi", 3, 4),
//            new CartaDados("shitonia", 15, "heroi", 3, 4),
//            new CartaDados("veigar", 20, "heroi", 3, 4),
            // Heróis antigos desativados por enquanto (os guardiões abaixo os substituem).
//            new CartaDados("souzar", 17, "heroi", 3, 3),
//            new CartaDados("ariedam", 17, "heroi", 3, 3),
//            new CartaDados("zuza", 17, "heroi", 3, 3),
            // Sem herói jogável: o jogador joga só cartas contra o minion chefe.
            // "jogador" é interno (nunca aparece): guarda a vida, a mana e a defesa do jogador na partida.
            new CartaDados(JOGADOR, VIDA_JOGADOR, "heroi", 30, MANA_JOGADOR),
//            new CartaDados("dalcur", 15, "heroi", 3, 3),
            // Minions: cada um tem atributos próprios. Os status escritos aqui são a BASE (nível da
            // fase 1); na fase N o minion soma (valor por nível × N) − valor por nível em dano, vida e
            // defesa (.porNivel(dano, vida, defesa)). Rebalanceado em 20/12/2026 com simulação.
            // Status na própria fase (vida / dano / defesa): 270/45/20, 445/56/35, 570/62/80,
            // 700/73/55, 860/79/75, 1000/90/75. Minions 1 e 2 ganharam defesa em 20/12/2026
            // (antes 0: a ação de defesa sorteada não fazia nada).
            // Ações (20/12/2026): 2 por turno, sorteadas sem repetir de acoesMinion(...).
            new CartaDados("minion1", 270, "unidade", 45, 0, 20, acoesMinion())
                    .porNivel(11, 120, 10),
            new CartaDados("minion2", 325, "unidade", 45, 0, 25, acoesMinion(HabilidadeUnidade.ARMADURA_FOGO))
                    .porNivel(11, 120, 10).valorEfeito(15, 5),
            new CartaDados("minion3", 330, "unidade", 40, 0, 60, acoesMinion(HabilidadeUnidade.POLUIR_DECK))
                    .porNivel(11, 120, 10),
            new CartaDados("minion4", 340, "unidade", 40, 0, 25, acoesMinion(HabilidadeUnidade.INVERTER_CURA))
                    .porNivel(11, 120, 10),
            new CartaDados("minion5", 380, "unidade", 35, 0, 35, acoesMinion(HabilidadeUnidade.CONGELAR_MAO))
                    .porNivel(11, 120, 10),
            new CartaDados("minion6", 400, "unidade", 35, 0, 25, acoesMinion(HabilidadeUnidade.TAXA_MANA))
                    .porNivel(11, 120, 10),

//            new CartaDados("rangbane", 30, "chefe", 5, 0, 0, HabilidadeUnidade.MAGIA),
//            new CartaDados("sentinela2", 30, "sentinela", 5, 0, 0, HabilidadeUnidade.MAGIA),
//            new CartaDados("sentinela3", 30, "sentinela", 5, 0, 0, HabilidadeUnidade.MAGIA),
//            new CartaDados("sentinela4", 30, "sentinela", 5, 0, 0, HabilidadeUnidade.MAGIA),
//            new CartaDados("sentinela5", 30, "sentinela", 5, 0, 0, HabilidadeUnidade.MAGIA),
//            new CartaDados("magia1", 30, "magia", 1, 0, 0, HabilidadeUnidade.MAGIA),
//            new CartaDados("magia2", 30, "magia", 2, 0, 0, HabilidadeUnidade.MAGIA),
//            new CartaDados("carta_magia3", 30, "magia", 2, 0, 0, HabilidadeUnidade.MAGIA),

//            new CartaDados("minionevo4", 30, "chefe", 5, 0, 0, HabilidadeUnidade.MAGIA),

//            new CartaDados("gargula", 160, "chefe", 6, 2, 0, HabilidadeUnidade.MAGIA),
//            new CartaDados("armadura", 6, "arma", 3, 2, 4),
            // Reforço (18/12/2026): compra 1 carta e dá 20 de armadura (+10 por nível; só a armadura sobe).
            // Desativada (27/12/2026): fora da coleção e dos decks.
//            new CartaDados("carta_reforco", 60, "arma", 10, 1).porNivelCarta(5),

//            new CartaDados("carta_sedenta", 8, "arma", 3, 1),
            // Balanceamento (20/12/2026): o crescimento por nível das cartas caiu (+10 → +5 nas de
            // 1 de mana, +3 nas de vários golpes) e a defesa do Anel e do Veneno passou a crescer.
            new CartaDados("carta_clava", 70, "arma", 30, 1).porNivelCarta(5),
            // Foice Sombria: mira com flecha num inimigo; dano ignora a defesa.
            // Foice Sombria (kit) desativada: fora da coleção e dos decks.
//            new CartaDados(CARTA_FOICE, 7, "arma", 3, 1).porNivelCarta(1),
            // Fantasma (27/12/2026): X no alvo; a cada uso o dano sobe o Valor efeito até o fim da partida.
            new CartaDados(CARTA_FANTASMA, 60, "arma", 30, 1).porNivelCarta(5).valorEfeito(10, 0),
            new CartaDados("carta_machado", 90, "arma", 20, 2).porNivelCarta(5),
            new CartaDados("carta_anel", 70, "arma", 0, 2, 50).defesaPorNivelCarta(10),
            new CartaDados("carta_pocao", 70, "arma", 20, 1).porNivelCarta(5),
//            new CartaDados("sentinela", 8, "arma", 4, 2),
            new CartaDados("carta_veneno", 40, "arma", 0, 1, 20).defesaPorNivelCarta(5),
            new CartaDados("carta_mana", 70, "arma", 2, 1).usosPorNivel(1),
            // Bola de fogo: mira com flecha num inimigo e causa dano só nele.
            new CartaDados(CARTA_BOLA_FOGO, 70, "arma", 60, 2).porNivelCarta(10),
            // Espíritos (antiga habilidade da Baunica): 5 espíritos em alvos aleatórios.
            new CartaDados("carta_baunica_b", 80, "arma", 10, 1).porNivelCarta(3),
            // Antigas habilidades de heróis, agora cartas comuns da coleção.
            // Desativada (14/12/2026): fora da coleção e dos decks.
//            new CartaDados("veigar_a", 80, "arma", 20, 1).porNivelCarta(10),   // +20 no efeito das cartas da mão
            // Desativada (24/12/2026): fora da coleção e dos decks.
//            new CartaDados("dalcur_a", 80, "arma", 10, 1).porNivelCarta(3),   // Sanguessuga: 4 morcegos de 10; cada mordida cura metade do dano que entrou na vida
            // Desativada (24/12/2026): fora da coleção e dos decks.
//            new CartaDados("belia_a", 70, "arma", 10, 1).porNivelCarta(3),    // Colmeia: até o fim do turno, cada dano numa unidade inimiga solta uma abelha (10 de dano)
            // Desativada (14/12/2026): fora da coleção e dos decks.
//            new CartaDados("belia_b", 80, "arma", 30, 2).porNivelCarta(10),    // Flor Vital: até o fim do turno, toda cura no jogador ganha +30 (+10 por nível)
            // Magias: dano direto no minion principal (ignora subminions). No Duelo continuam
            // sendo as magias do bot (dano direto na vida do rival), reconhecidas pelo nome.
            // Desativadas da coleção (14/12/2026); os dados seguem em especiaisPartida para o bot do Duelo.
//            new CartaDados("magia1", 0, "arma", 20, 1),      // Espírito do Bosque: X de dano no minion e cura X
//            new CartaDados("magia2", 0, "arma", 30, 2),      // Sombra da Mata: 2 golpes de X (minion, depois o inimigo mais fraco)
            new CartaDados("carta_magia3", 0, "arma", 60, 3),      // Vórtice (alvo): X só no alvo e remove as ações dele
            // Antigas habilidades do Souzar, agora cartas comuns da coleção.
            // Martelo (27/12/2026): X só no alvo e remove o ataque dele no turno.
            new CartaDados(CARTA_MARTELO, 80, "arma", 15, 1).porNivelCarta(5),
            // Cetro Vampírico (23/12/2026): 5 de dano em cada inimigo e cura o que entrou na vida deles.
            new CartaDados(CARTA_CETRO_VAMPIRICO, 80, "arma", 5, 1).porNivelCarta(5),
            // Desativada (14/12/2026): fora da coleção e dos decks.
//            new CartaDados("souzar_b", 60, "arma", 150, 3).porNivelCarta(10),  // 150 de dano numa fileira aleatória
            // Livro Arcano: mira num inimigo; remove a ação atual dele e causa X de dano.
            // Desativada (18/12/2026): fora da coleção e dos decks.
//            new CartaDados(CARTA_LIVRO, 70, "arma", 20, 1).porNivelCarta(10),
            // Garra de Lufor: mira com flecha num inimigo; dano e cancela o próximo ataque dele.
            // Desativada (24/12/2026): fora da coleção e dos decks.
//            new CartaDados(CARTA_GARRA_LUFOR, 70, "arma", 20, 1).porNivelCarta(5),
            // Martelo da Luz: raio de luz numa unidade inimiga aleatória (de preferência uma com
            // ação no turno) e remove todas as ações ativas dela neste turno. Não causa dano.
            // Desativada (20/12/2026): fora da coleção e dos decks.
//            new CartaDados(CARTA_LUZ, 70, "arma", 0, 1),
            // Gume do Trovão (27/12/2026): X × cartas inimigas em campo, em cada uma delas.
            // Reativada em 23/12/2026.
            new CartaDados(CARTA_GUME_DO_TROVAO, 70, "arma", 40, 2).porNivelCarta(10),
            // Lua (24/12/2026): mira; X de dano para cada mana que o jogador tem (antes de pagar a carta).
            // Desativada (27/12/2026): fora da coleção e dos decks.
//            new CartaDados(CARTA_LUA, 70, "arma", 15, 1).porNivelCarta(3),
            // Solar (24/12/2026): derrete a defesa ativa de todos os inimigos e causa X em todos.
            // Desativada (24/12/2026): fora da coleção e dos decks.
//            new CartaDados(CARTA_SOLAR, 70, "arma", 20, 2).porNivelCarta(5)
            // Martelo Tóxico: mira; X no alvo e respingos de X/2 em todas as outras unidades inimigas.
            // Desativada (15/12/2026): fora da coleção e dos decks.
//            new CartaDados(CARTA_TOXICO, 60, "arma", 20, 1).porNivelCarta(10)
    };

    public static CartaDados[] horda = {
            new CartaDados("veigar_b", 80, "habilidade", 90, 2).porNivelCarta(10),
            new CartaDados("baunica_a", 80, "habilidade", 40, 1).porNivelCarta(10)
    };

    public static CartaDados[] especiaisPartida = {
            // Subminions: só habilidades genéricas. Como nos minions, os status são a BASE (fase 1,
            // orçamento 205) e cada fase soma (valor por nível × fase) − valor por nível.
            // Status na própria fase (vida / dano / defesa): 70/15/0, 115/16/0, 140/19/33,
            // 150/30/27, 170/32/36, 200/35/38.
            new CartaDados("subminion1", 70, "unidade", 15, 0, 0,        // 205: 70 + 3×45
                    HabilidadeUnidade.ATAQUE).porNivel(4, 20, 0),
            new CartaDados("subminion2", 95, "unidade", 12, 0, 0,        // 203: 95 + 3×36
                    HabilidadeUnidade.ATAQUE).porNivel(4, 20, 0),
            new CartaDados("subminion3", 100, "unidade", 11, 0, 25,      // 205,8: 100 + 3×(33+37,5)/2
                    HabilidadeUnidade.ATAQUE, HabilidadeUnidade.DEFESA).porNivel(4, 20, 4),
            new CartaDados("subminion4", 90, "unidade", 18, 0, 15,       // 204,8: 90 + 3×(54+22,5)/2
                    HabilidadeUnidade.ATAQUE, HabilidadeUnidade.DEFESA).porNivel(4, 20, 4),
            new CartaDados("subminion5", 90, "unidade", 16, 0, 20,       // 207: 90 + 3×(48+30)/2
                    HabilidadeUnidade.ATAQUE, HabilidadeUnidade.DEFESA).porNivel(4, 20, 4),
            new CartaDados("subminion6", 100, "unidade", 15, 0, 18,      // 208: 100 + 3×(45+27)/2
                    HabilidadeUnidade.ATAQUE, HabilidadeUnidade.DEFESA).porNivel(4, 20, 4),
            new CartaDados("pocao_bot", 10, "consumivel", 0, 1),
            // Espírito do Bosque e Sombra da Mata: fora da coleção do jogador (desativadas em
            // 14/12/2026), mas continuam como magias do bot no Duelo.
            new CartaDados("magia1", 0, "arma", 20, 1),
            new CartaDados("magia2", 0, "arma", 30, 2)
            // Duelo: magias do bot (dano direto na vida do jogador = efeito).
            // magia1..3 agora são cartas da coleção (ver colecao); o Duelo as reconhece pelo nome.
    };

    public static TalentoDados[] talentos = {
            // Desativados (20/12/2026): fora do sorteio, da loja e da coleção.
//            new TalentoDados("talento1", "Golpe firme", "Melhoria preparada para efeitos de ataque."),
//            new TalentoDados("talento2", "Foco arcano", "Melhoria preparada para efeitos de habilidade."),
//            new TalentoDados("talento3", "Vigor", "Ganha o dobro de ouro se a carta destruir um inimigo ao ser jogada."),
            new TalentoDados("talento4", "Precisao", "Recupera a mana da carta se ela destruir um inimigo ao ser jogada."),
            new TalentoDados("talento5", "Impulso", "Reduz o custo de mana da carta em 1."),
            new TalentoDados("talento6", "Saque rápido", "Ao usar a carta, compra 1 carta extra.")
    };

    private static Map<String, CartaDados> cartasPorNome;

//    public static String[] deck = new String[6];
    public static CartaDados[] colecaoBloqueadas;

//    public static String[] deck = {"carta_souzar_a", "souzar", "souzar_b", "carta_fantasma","minion1","armadura"};

    /** Deck do jogador: posição 0 = jogador interno + {@link #MAX_CARTAS_DECK} cartas (grid 2x4). */
    public static final int TAMANHO_DECK = 9;
    public static final int MAX_CARTAS_DECK = TAMANHO_DECK - 1;
    /** Formato antigo: herói + 7 cartas. */
    private static final int TAMANHO_DECK_COM_HEROI = 8;
    /** Genéricas usadas para completar o deck padrão, em ordem de prioridade. */
    private static final String[] GENERICAS_PADRAO = {
            CARTA_BOLA_FOGO, "carta_pocao", "carta_clava", "carta_machado", "carta_veneno", "carta_fantasma", "carta_anel", "carta_baunica_b"
    };
//    public static final String[] HEROIS = {"souzar", "baunica", "veigar", "zuza", "ariedam"};
    public static final String[] HEROIS = {JOGADOR};
    public static final String[][] DECKS_DISPONIVEIS = criarDecksPadrao();
    public static final String[] DECK_PADRAO = DECKS_DISPONIVEIS[0];
    public static String[] deck = Arrays.copyOf(DECK_PADRAO, DECK_PADRAO.length);
    public static int[] pontuacao = {1000, 2200, 3800, 5800, 8300, 11300, 14900, 19100, 23900, 29400, 35600, 42600, 50000};
    public static String[] bloqueadas = {"carta_clava", "carta_fantasma", "baunica", "carta_anel", "carta_pocao"};//

    public static String[][] pack1 = {
//            {"pack2_c1", "lufor"},
//            {"pack2_c2", "minion3"},
//            {"pack2_c3", "carta_clava"}
    };

    public static String[][] pack2 = {
//            {"pack1_c1", "dalcur"},
//            {"pack1_c2", "minion2"},
//            {"pack1_c3", "carta_pocao"}
    };

    public static CartaDados[] colecaoComFiltro;

    private static String[][] criarDecksPadrao() {
        String[][] decks = new String[HEROIS.length][];
        for (int i = 0; i < HEROIS.length; i++) {
            decks[i] = criarDeckPadrao(HEROIS[i]);
        }
        return decks;
    }

    /**
     * Deck padrão: o herói, as cartas exclusivas _a e _b e o resto completado com genéricas até {@link #MAX_CARTAS_DECK}.
     */
    public static String[] criarDeckPadrao(String heroi) {
        List<String> cartas = new ArrayList<>();
        for (String sufixo : new String[]{"_a", "_b"}) {
            String exclusiva = heroi + sufixo;
            if (getCartasExclusivas(heroi).contains(exclusiva)) {
                cartas.add(exclusiva);
            }
        }
        for (String generica : GENERICAS_PADRAO) {
            if (cartas.size() >= MAX_CARTAS_DECK) break;
            if (buscarPorNome(generica) != CARTA_VAZIA) {
                cartas.add(generica);
            }
        }
        return montarDeck(heroi, cartas);
    }

    /** Cartas exclusivas do herói: habilidades registradas como heroi_a, heroi_b, heroi_c... */
    public static List<String> getCartasExclusivas(String heroi) {
        List<String> exclusivas = new ArrayList<>();
        if (!nomeValido(heroi)) return exclusivas;
        String prefixo = heroi.trim().toLowerCase(Locale.ROOT) + "_";
        for (CartaDados carta : horda) {
            if (carta.isTipo("habilidade") && carta.nome.toLowerCase(Locale.ROOT).startsWith(prefixo)) {
                exclusivas.add(carta.nome.toLowerCase(Locale.ROOT));
            }
        }
        return exclusivas;
    }

    /** Cartas genéricas que qualquer herói pode colocar no deck (armas da coleção). */
    public static List<String> getCartasGenericas() {
        List<String> genericas = new ArrayList<>();
        for (CartaDados carta : colecao) {
            if (isSoDropSobrevivencia(carta.nome)) continue;
            if (carta.isTipo("arma") || carta.isTipo("armadura")) {
                genericas.add(carta.nome.toLowerCase(Locale.ROOT));
            }
        }
        return genericas;
    }

    /**
     * Cartas que não ficam na coleção nem no deck: só aparecem como drop do modo Sobrevivência.
     */
    public static final List<String> SO_DROP_SOBREVIVENCIA = Arrays.asList("carta_mana");

    public static boolean isSoDropSobrevivencia(String nome) {
        return nome != null && SO_DROP_SOBREVIVENCIA.contains(nome.trim().toLowerCase(Locale.ROOT));
    }

    /** Tudo que o herói pode levar: exclusivas dele primeiro, depois as genéricas. */
    public static List<String> getCartasPermitidas(String heroi) {
        List<String> permitidas = getCartasExclusivas(heroi);
        permitidas.addAll(getCartasGenericas());
        return permitidas;
    }

    public static boolean isHeroi(String nome) {
        return nomeValido(nome) && buscarPorNome(nome).isTipo("heroi");
    }

    /** True para o jogador interno, que nunca deve aparecer como carta. */
    public static boolean isJogador(String nome) {
        return nomeValido(nome) && JOGADOR.equalsIgnoreCase(nome.trim());
    }

    /** Herói na posição 0 e as cartas em seguida, completando com "" até {@link #TAMANHO_DECK}. */
    private static String[] montarDeck(String heroi, List<String> cartas) {
        String[] novo = new String[TAMANHO_DECK];
        Arrays.fill(novo, "");
        novo[0] = heroi;
        for (int i = 0; i < cartas.size() && i < MAX_CARTAS_DECK; i++) {
            novo[i + 1] = cartas.get(i);
        }
        return novo;
    }

    /** Cada carta existe uma única vez no deck. */
    public static boolean contemCarta(String[] deckAtual, String carta) {
        for (int i = 1; i < deckAtual.length; i++) {
            if (carta.equalsIgnoreCase(deckAtual[i])) return true;
        }
        return false;
    }

    public static int contarCartas(String[] deckAtual) {
        int total = 0;
        for (int i = 1; i < deckAtual.length; i++) {
            if (nomeValido(deckAtual[i])) total++;
        }
        return total;
    }

    /**
     * Troca o herói sem mexer no resto do deck: só as cartas exclusivas do herói antigo
     * saem (o espaço delas fica vazio); as genéricas continuam nos mesmos lugares.
     */
    public static String[] trocarHeroi(String[] deckAtual, String novoHeroi) {
        String[] novo = normalizarDeck(deckAtual);
        List<String> exclusivasAntigo = getCartasExclusivas(novo[0]);
        novo[0] = novoHeroi.trim().toLowerCase(Locale.ROOT);
        for (int i = 1; i < novo.length; i++) {
            if (exclusivasAntigo.contains(novo[i])) {
                novo[i] = "";
            }
        }
        return normalizarDeck(novo);
    }

    /** Decks que o jogador pode escolher no menu: só os de heróis ativos na coleção. */
    public static List<String[]> getDecksSelecionaveis() {
        List<String[]> decks = new ArrayList<>();
        for (String[] deckDisponivel : DECKS_DISPONIVEIS) {
            if (buscarPorNome(deckDisponivel[0]).isTipo("heroi")) {
                decks.add(Arrays.copyOf(deckDisponivel, deckDisponivel.length));
            }
        }
        return decks;
    }

    /** Sem heróis para escolher: o único "deck" é o do jogador. */
    public static boolean heroiLiberado(android.content.Context context, String carta) {
        return true;
    }

    public static CartaDados buscarPorNome(String nome) {
        if (nome == null || nome.trim().isEmpty()) {
            return CARTA_VAZIA;
        }

        if (cartasPorNome == null) {
            cartasPorNome = new LinkedHashMap<>();

            for (CartaDados carta : colecao) {
                cartasPorNome.put(carta.nome.toLowerCase(Locale.ROOT), carta);
            }

            for (CartaDados carta : horda) {
                cartasPorNome.put(carta.nome.toLowerCase(Locale.ROOT), carta);
            }

            for (CartaDados carta : especiaisPartida) {
                cartasPorNome.put(carta.nome.toLowerCase(Locale.ROOT), carta);
            }
        }

        CartaDados carta = cartasPorNome.get(nome.trim().toLowerCase(Locale.ROOT));
        return carta != null ? carta : CARTA_VAZIA;
    }

    /**
     * Valida o deck salvo: herói existente, só cartas permitidas para ele, no máximo
     * uma cópia de cada e {@link #MAX_CARTAS_DECK} cartas. Deck no formato
     * antigo (tamanho diferente de 8) vira o deck padrão do herói.
     */
    public static String[] normalizarDeck(String[] deckAtual) {
        String heroi = JOGADOR;

        // Deck antigo (herói + 7 cartas): o herói sai e as cartas continuam, com um espaço a mais.
        if (deckAtual != null && deckAtual.length == TAMANHO_DECK_COM_HEROI) {
            String[] migrado = new String[TAMANHO_DECK];
            Arrays.fill(migrado, "");
            System.arraycopy(deckAtual, 1, migrado, 1, deckAtual.length - 1);
            deckAtual = migrado;
        }
        if (deckAtual == null || deckAtual.length != TAMANHO_DECK) {
            return criarDeckPadrao(heroi);
        }

        List<String> permitidas = getCartasPermitidas(heroi);
        boolean copias = com.games.herti.Ferramentas.Progresso.modoDev();
        List<String> cartas = new ArrayList<>();
        for (int i = 1; i < deckAtual.length && cartas.size() < MAX_CARTAS_DECK; i++) {
            if (!nomeValido(deckAtual[i])) continue;
            String carta = deckAtual[i].trim().toLowerCase(Locale.ROOT);
            if (permitidas.contains(carta) && (copias || !cartas.contains(carta))) {
                cartas.add(carta);
            }
        }
        // Mantém os espaços vazios onde o jogador deixou (o grid não "pula" ao remover).
        String[] novo = new String[TAMANHO_DECK];
        Arrays.fill(novo, "");
        novo[0] = heroi;
        int proxima = 0;
        for (int i = 1; i < deckAtual.length && proxima < cartas.size(); i++) {
            if (!nomeValido(deckAtual[i])) continue;
            String carta = deckAtual[i].trim().toLowerCase(Locale.ROOT);
            if (carta.equals(cartas.get(proxima))) {
                novo[i] = carta;
                proxima++;
            }
        }
        return novo;
    }

    /** Deck padrão do herói (aceita também o nome de uma carta exclusiva, ex.: carta_souzar_a). */
    public static String[] getDeckDisponivel(String heroi) {
        String nomeHeroi = heroi;
        if (nomeValido(nomeHeroi)) {
            nomeHeroi = nomeHeroi.trim().toLowerCase(Locale.ROOT)
                    .replaceFirst("_[a-z]+$", "");
        }
        return criarDeckPadrao(isHeroi(nomeHeroi) ? nomeHeroi : DECK_PADRAO[0]);
    }

    private static boolean nomeValido(String nome) {
        return nome != null && !nome.trim().isEmpty() && !"null".equalsIgnoreCase(nome.trim());
    }

}
