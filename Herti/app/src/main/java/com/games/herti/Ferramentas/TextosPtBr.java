package com.games.herti.Ferramentas;

import com.games.herti.Baralho;

import java.util.HashMap;
import java.util.Map;

public class TextosPtBr {
    private static final Map<String, String> TEXTOS = criar();

    private TextosPtBr() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "Foice Sombria", new TextoImagem[]{TextoImagem.texto("Arraste a mira até uma unidade inimiga: causa " + com.games.herti.Baralho.buscarPorNome("kit").efeito + " de dano a ela, ignorando a defesa.")}},
                {"lufor_a", "Garra de Lufor", new TextoImagem[]{TextoImagem.texto("Arraste a mira até uma unidade inimiga: causa " + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + " de dano e cancela o próximo ataque dela.")}},
                {"carta_luz", "Martelo da Luz", new TextoImagem[]{TextoImagem.texto("Um raio de luz atinge uma unidade inimiga aleatória e remove todas as ações ativas dela neste turno.")}},
                {"carta_gume_do_trovao", "Gume do Trovão", new TextoImagem[]{TextoImagem.texto("Causa " + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + " de dano a cada inimigo, multiplicado pela quantidade de cartas inimigas em campo.")}},
                {"carta_lua", "Lua", new TextoImagem[]{TextoImagem.texto("Arraste a mira até uma unidade inimiga: causa " + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + " de dano para cada mana que você tiver, contando antes de pagar a carta.")}},
                {"carta_solar", "Solar", new TextoImagem[]{TextoImagem.texto("Derrete a defesa de todos os inimigos e causa " + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + " de dano a todos eles.")}},
                {"toxico", "Martelo Tóxico", new TextoImagem[]{TextoImagem.texto("Arraste a mira até uma unidade inimiga: causa " + com.games.herti.Baralho.buscarPorNome("toxico").efeito + " de dano a ela e os respingos causam " + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + " a todas as outras unidades inimigas.")}},
                {"livro", "Livro Arcano", new TextoImagem[]{TextoImagem.texto("Arraste a mira até uma unidade inimiga: remove a ação atual dela e causa " + com.games.herti.Baralho.buscarPorNome("livro").efeito + " de dano.")}},
                {"baunica", "Baunica"},
                {"veigar", "Veigar"},
                {"souzar", "Souzar"},
                {"minion1_especial", "Investida feroz", texto("Habilidade exclusiva do minion 1. Causa 3 de dano ao herói.")},
                {"minion2_especial", "Emboscada", texto("Habilidade exclusiva do minion 2. Causa 4 de dano ao herói.")},
                {"minion3_especial", "Impacto blindado", texto("Habilidade exclusiva do minion 3. Causa 2 de dano ao herói.")},
                {"minion4_especial", "Fúria selvagem", texto("Habilidade exclusiva do minion 4. Causa 5 de dano ao herói.")},
                {"minion5_especial", "Avalanche gélida", texto("Habilidade exclusiva do minion 5. Causa 5 de dano ao herói.")},
                {"minion6_especial", "Golpe esmagador", texto("Habilidade exclusiva do minion 6. Causa 6 de dano ao herói.")},

                {"carta_reforco", "Reforço", texto("Compra 1 carta. Até o fim do turno, cada carta jogada ganha +" + efeito("carta_reforco") + " de dano, cura ou defesa.")},
                {"carta_clava", "Clava", texto("Causa " + efeito("carta_clava") + " de dano a uma unidade inimiga escolhida.")},
                {"carta_fantasma", "Fantasma", new TextoImagem[]{TextoImagem.texto("Causa " + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + " de dano no alvo. A cada uso, o dano sobe " + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + " até o fim da partida.")}},
                {"carta_machado", "Machado", texto("Causa " + efeito("carta_machado") + " de dano a todos por carta jogada no turno, contando esta.")},
                {"carta_anel", "Anel Rúnico", texto("Ganha " + armadura("carta_anel") + " de defesa neste turno.")},
                {"carta_pocao", "Poção", texto("Recupera " + efeito("carta_pocao") + " de vida.")},
                {"carta_veneno", "Veneno", texto("Ganha " + armadura("carta_veneno") + " de defesa neste turno.")},
                {"carta_mana", "Mana Pura", texto("Recupera " + efeito("carta_mana") + " de mana.")},
                {"magia1", "Espírito do Bosque", texto("Causa " + efeito("magia1") + " de dano no minion e cura " + efeito("magia1") + " da sua vida.")},
                {"magia2", "Sombra da Mata", texto("A sombra ataca 2 vezes, " + efeito("magia2") + " de dano cada: primeiro no minion, depois na unidade inimiga com menos vida.")},
                {"carta_magia3", "Vórtice", new TextoImagem[]{TextoImagem.texto("Causa " + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + " de dano no alvo e remove as ações dele.")}},
                {"carta_bola_fogo", "Bola de Fogo", texto("Arraste a mira até uma unidade inimiga: causa " + efeito("carta_bola_fogo") + " de dano a ela.")},

                {"dalcur_a", "Morcegos", texto("Lança 4 morcegos sanguessugas em alvos aleatórios: " + efeito("dalcur_a") + " de dano cada. Cada mordida cura você na metade do dano que atingir a vida (o que a defesa bloquear não cura).")},
                {"dalcur_b", "Pacto Vital", texto("Causa " + efeito("dalcur_b") + " de dano a uma unidade aleatória e cura " + efeito("dalcur_b") + ".")},
                {"carta_souzar_a", "Martelo", new TextoImagem[]{TextoImagem.texto("Causa " + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + " de dano no alvo e remove o ataque dele.")}},
                {"carta_cetro_vampirico", "Cetro Vampírico", texto("Causa " + efeito("carta_cetro_vampirico") + " de dano a cada inimigo e cura você no total de dano que atingir a vida deles.")},
                {"souzar_b", "Trovão", texto("Causa " + efeito("souzar_b") + " de dano a todas as unidades de uma fileira aleatória.")},
                {"veigar_a", "Bênção", texto("Adiciona " + efeito("veigar_a") + " ao efeito de todas as cartas da sua mão.")},
                {"veigar_b", "Pedra Rúnica", texto("Causa " + efeito("veigar_b") + " de dano a todas as unidades da fileira ativa.")},
                {"baunica_a", "Baunica: Chamas", texto("Causa " + efeito("baunica_a") + " de dano a todas as unidades ativas.")},
                {"carta_baunica_b", "Espíritos", texto("Lança 5 espíritos em alvos aleatórios: " + efeito("carta_baunica_b") + " de dano cada.")},
                {"belia_a", "Colmeia", texto("Até o fim do turno, sempre que uma unidade inimiga sofrer dano, uma abelha a pica causando " + efeito("belia_a") + " de dano.")},
                {"belia_b", "Flor Vital", texto("Até o fim do turno, toda cura que você receber ganha +" + efeito("belia_b") + ".")},

                {"pocao_bot", "Poção do Bot", texto("Ao jogar, compre 1 carta.")}
        };
    }

    private static TextoImagem[] texto(String descricao) {
        return new TextoImagem[]{TextoImagem.texto(descricao)};
    }

    private static int vida(String nome) {
        return Baralho.buscarPorNome(nome).vida;
    }

    private static int mana(String nome) {
        return Baralho.buscarPorNome(nome).mana;
    }

    /** Efeito no nível atual da carta (base + bônus do nível), para o texto acompanhar a evolução. */
    private static int efeito(String nome) {
        return Baralho.buscarPorNome(nome).efeito + Progresso.bonusEfeito(nome);
    }

    /** Defesa no nível atual da carta (base + bônus do nível). */
    private static int armadura(String nome) {
        return Baralho.buscarPorNome(nome).armadura + Progresso.bonusDefesa(nome);
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>();
        t.put(Textos.DECK_LIMPAR, "Limpar");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "Confirmar?");
        t.put(Textos.DECK_LIMPO, "Deck limpo");
        t.put(Textos.GERAL_CONTINUAR, "Continuar");
        t.put(Textos.TUTORIAL_MANA_TITULO, "Mana");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "O número na carta é o custo dela em mana. Você tem %1$d de mana por turno, e ela volta toda no turno seguinte.");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "Ações do inimigo");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "Os ícones mostram o que o inimigo vai fazer. A espada é um ataque de %1$d de dano. Um escudo quer dizer que ele se defende e perde menos vida.");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "Escudo");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "Esta carta dá defesa. Arraste-a para o campo e solte: ela segura o ataque do inimigo neste turno.");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "Passar o turno");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "Sua mana acabou. Toque na ampulheta para passar a vez ao inimigo.");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "Carta de alvo");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "Arraste a carta destacada: uma seta sai dela. Solte a seta em cima do inimigo que você quer acertar.");
        t.put(Textos.TUTORIAL_AREA_TITULO, "Dano em área");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "Esta carta não usa seta: ela atinge todos os inimigos de uma vez. Arraste-a para o campo e solte.");
        t.put(Textos.TUTORIAL_FIM_TITULO, "Tudo pronto!");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "Se aparecer a seta, escolha o alvo. Se não, solte a carta no campo. E olhe sempre as ações do inimigo antes de gastar a mana.");
        t.put(Textos.TUTORIAL_PULAR, "Pular");
        t.put(Textos.GERAL_NOME, "Nome");
        t.put(Textos.GERAL_PRECO, "Preço");
        t.put(Textos.GERAL_DESCRICAO, "Descrição");
        t.put(Textos.CONFIG_TUTORIAL, "Tutorial");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "Português");
        t.put(Textos.CONFIG_IDIOMA_DE, "Alemão");
        t.put(Textos.CONFIG_IDIOMA_EN, "Inglês");
        t.put(Textos.CONFIG_IDIOMA_ES, "Espanhol");
        t.put(Textos.CONFIG_IDIOMA_JA, "Japonês");
        t.put(Textos.CONFIG_IDIOMA_KO, "Coreano");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "Chinês simplificado");
        t.put(Textos.CONFIG_IDIOMA_RU, "Russo");
        t.put(Textos.CONFIG_IDIOMA_TR, "Turco");
        t.put(Textos.CONFIG_IDIOMA_ID, "Indonésio");
        t.put(Textos.CONFIG_IDIOMA_TH, "Tailandês");
        t.put(Textos.CONFIG_IDIOMA_HI, "Hindi");
        t.put(Textos.CONFIG_SAIR, "Sair da conta");
        t.put(Textos.CONFIG_AUDIO_ON, "Áudio: Ligado");
        t.put(Textos.CONFIG_AUDIO_OFF, "Áudio: Desligado");
        t.put(Textos.CONFIG_MUSICA_PARTIDA, "Música da partida");
        t.put(Textos.OFERTA_PREMIUM, "Premium");
        t.put(Textos.OFERTA_PREMIUM_TITULO, "Seja Premium");
        t.put(Textos.OFERTA_PREMIUM_SEM_ANUNCIOS, "Sem anúncios");
        t.put(Textos.OFERTA_PREMIUM_SEM_ANUNCIOS_DESC, "Jogue sem interrupções");
        t.put(Textos.OFERTA_PREMIUM_DIARIA, "Recompensa diária em dobro");
        t.put(Textos.OFERTA_PREMIUM_DIARIA_DESC, "%d moedas por dia");
        t.put(Textos.OFERTA_PREMIUM_PARTIDA, "+%d%% de moedas nas partidas");
        t.put(Textos.OFERTA_PREMIUM_PARTIDA_DESC, "Em toda vitória e derrota");
        t.put(Textos.OFERTA_PREMIUM_COMPRAR, "Ativar · %s");
        t.put(Textos.OFERTA_PREMIUM_ATIVO, "Premium ativo");
        t.put(Textos.OFERTA_PREMIUM_ATIVADO, "Premium ativado!");
        t.put(Textos.OFERTA_STARTER, "Starter Pack");
        t.put(Textos.RANKING, "Ranking");
        t.put(Textos.RANKING_SUB, "Sobrevivência · maior nível alcançado");
        t.put(Textos.RANKING_VOCE, "Você");
        t.put(Textos.RANKING_NIVEL, "Nível %1$d");
        t.put(Textos.RANKING_TESTE, "Dados de teste");
        t.put(Textos.RANKING_POSICAO_CURTA, "%1$dº");
        t.put(Textos.RANKING_ABA_GERAL, "Geral");
        t.put(Textos.RANKING_ABA_SEMANA, "Semana");
        t.put(Textos.RANKING_ABA_DIARIO, "Diário");
        t.put(Textos.RANKING_SUB_SEMANA, "Sobrevivência · maior nível da semana");
        t.put(Textos.RANKING_SUB_DIARIO, "Sobrevivência · maior nível de hoje");
        t.put(Textos.OFERTA_STARTER_TITULO, "Starter Pack");
        t.put(Textos.OFERTA_STARTER_SUB, "Oferta única para começar forte");
        t.put(Textos.OFERTA_STARTER_OURO, "%s moedas");
        t.put(Textos.OFERTA_STARTER_OURO_DESC, "Para evoluir suas cartas");
        t.put(Textos.OFERTA_STARTER_CARTAS, "%d cartas");
        t.put(Textos.OFERTA_STARTER_CARTAS_DESC, "Pacote médio de cartas");
        t.put(Textos.OFERTA_STARTER_COMPRAR, "Comprar · %s");
        t.put(Textos.OFERTA_STARTER_COMPRADO, "Starter Pack recebido!");
        t.put(Textos.CONFIG_DEV_RESETAR_OFERTAS, "Resetar Premium e Starter");
        t.put(Textos.CONFIG_DEV, "Desenvolvedor");
        t.put(Textos.CONFIG_DEV_OURO, "+1000 moedas");
        t.put(Textos.CONFIG_DEV_MODO_ON, "Ligado");
        t.put(Textos.CONFIG_DEV_MODO, "Modo dev");
        t.put(Textos.CONFIG_DEV_MODO_OFF, "Desligado");
        t.put(Textos.CONFIG_MUSICA_CLASSICA, "Clássica");
        t.put(Textos.CONFIG_MUSICA_TAVERNA, "Taverna");
        t.put(Textos.CONFIG_COMO_JOGAR, "Como jogar");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "No Draft, você precisa montar um baralho.\n\nSegure uma carta para expandir e ver os detalhes.\n\nToque na carta desejada para adicionar ao baralho.");
        t.put(Textos.CONFIG_SEM_LOGIN, "Não conectado");
        t.put(Textos.MENU_INICIO, "Menu");
        t.put(Textos.MENU_COLECAO, "Coleção");
        t.put(Textos.MENU_CONFIG, "Configurações");
        t.put(Textos.MENU_RECOMPENSA_DIARIA, "Recompensa diária");
        t.put(Textos.MENU_RECOMPENSA_RECEBIDA, "Recompensa diária: +%d moedas!");
        t.put(Textos.MENU_RECOMPENSA_VOLTE, "Você já pegou a recompensa de hoje. Volte amanhã!");
        t.put(Textos.MENU_RECOMPENSA_OFFLINE, "Conecte-se à internet com sua conta para pegar a recompensa diária.");
        t.put(Textos.RECOMPENSA_DIARIA_DESC, "Volta todo dia");
        t.put(Textos.RECOMPENSA_PEGAR, "Pegar");
        t.put(Textos.RECOMPENSA_AMANHA, "Amanhã");
        t.put(Textos.RECOMPENSA_ANUNCIO, "Assistir anúncio");
        t.put(Textos.RECOMPENSA_ANUNCIO_RESTANTES, "%1$d de %2$d hoje");
        t.put(Textos.RECOMPENSA_ASSISTIR, "Assistir");
        t.put(Textos.RECOMPENSA_ANUNCIO_FALHOU, "Nenhum anúncio disponível agora. Tente de novo mais tarde.");
        t.put(Textos.RECOMPENSA_MOEDAS, "+%d moedas");
        t.put(Textos.HOME_ESCOLHA_DECK, "Escolha seu deck");
        t.put(Textos.HOME_CAMPANHA, "Campanha");
        t.put(Textos.HOME_RECORDE, "Recorde");
        t.put(Textos.CONFIG_IDIOMA, "Idioma");
        t.put(Textos.HOME_JOGAR, "Jogar");
        t.put(Textos.HOME_FASE, "Fase");
        t.put(Textos.HOME_SOBREVIVENCIA, "Sobrevivência");
        t.put(Textos.SOBREVIVENCIA_DROP_TITULO, "O minion deixou cartas!");
        t.put(Textos.SOBREVIVENCIA_DROP_SUB, "Elas entram no seu deck até o fim da partida.");
        t.put(Textos.SOBREVIVENCIA_DROP_PEGAR, "Adicionar ao deck");
        t.put(Textos.SOBREVIVENCIA_TALENTO_TITULO, "O minion deixou um talento!");
        t.put(Textos.SOBREVIVENCIA_TALENTO_SUB, "Escolha uma carta sem talento para equipá-lo até o fim da partida.");
        t.put(Textos.CAMPANHA_TALENTO_TITULO, "Talento encontrado! (%1$d/%2$d)");
        t.put(Textos.CAMPANHA_TALENTO_SUB, "Escolha 1 talento e equipe numa carta até o fim da partida.");
        t.put(Textos.ACAO_BOT_ATAQUE, "Ataque");
        t.put(Textos.ACAO_BOT_DEFESA, "Defesa");
        t.put(Textos.ACAO_BOT_MAGIA, "Magia");
        t.put(Textos.ACAO_BOT_INVOCAR, "Invoca minion");
        t.put(Textos.ACAO_BOT_DROP_CARTA, "Solta carta");
        t.put(Textos.ACAO_BOT_INFO_ATAQUE, "No turno dele, ataca você e causa %1$d de dano. A sua defesa absorve primeiro; o que sobrar sai da sua vida.");
        t.put(Textos.ACAO_BOT_INFO_DEFESA, "Está protegido com %1$d de defesa. O dano que você causar gasta essa defesa antes de tirar vida dele.");
        t.put(Textos.ACAO_BOT_INFO_MAGIA, "Está carregando um feitiço de %1$d de dano. Cada carta que você joga e cada turno dele apagam uma bolinha (faltam %2$d). Quando acabarem, o feitiço acerta você.");
        t.put(Textos.ACAO_BOT_INFO_INVOCAR, "No turno dele, invoca um subminion num espaço livre do campo.");
        t.put(Textos.ACAO_BOT_INFO_INVOCAR_SEM_ESPACO, "Quer invocar um subminion, mas o campo está cheio: enquanto não abrir espaço, nada acontece.");
        t.put(Textos.ACAO_BOT_INFO_DROP_CARTA, "No turno dele, coloca %1$d carta Poção do Bot na sua pilha de compra.");
        t.put(Textos.ACAO_BOT_INFO_SEM_ACAO, "Não vai agir neste turno.");
        t.put(Textos.ACAO_BOT_INFO_SEM_ACAO_TITULO, "Sem ação");
        t.put(Textos.ACAO_BOT_INFO_GENERICA, "Próxima ação: %1$s.");
        t.put(Textos.ACAO_BOT_ARMADURA_FOGO, "Armadura de fogo");
        t.put(Textos.ACAO_BOT_POLUIR_DECK, "Polui o deck");
        t.put(Textos.ACAO_BOT_INVERTER_CURA, "Cura vira dano");
        t.put(Textos.ACAO_BOT_CONGELAR_MAO, "Congela a mão");
        t.put(Textos.ACAO_BOT_TAXA_MANA, "Encarece cartas");
        t.put(Textos.ACAO_BOT_INFO_ARMADURA_FOGO, "Neste turno, cada golpe que tirar vida dele devolve %1$d de dano para você.");
        t.put(Textos.ACAO_BOT_INFO_POLUIR_DECK, "Neste turno, cada carta que você usar coloca 1 carta Poção do Bot na sua pilha de compra.");
        t.put(Textos.ACAO_BOT_INFO_INVERTER_CURA, "Neste turno, cura e escudo não funcionam: o valor deles vira dano em você.");
        t.put(Textos.ACAO_BOT_INFO_CONGELAR_MAO, "Neste turno, cada carta que você usar congela outra carta aleatória da sua mão. Carta congelada não pode ser jogada neste turno.");
        t.put(Textos.ACAO_BOT_INFO_TAXA_MANA, "Neste turno, cada carta que você usar deixa outra carta aleatória da sua mão custando 1 de mana a mais.");
        t.put(Textos.SOBREVIVENCIA_NIVEL, "Nível %d");
        t.put(Textos.SOBREVIVENCIA_NIVEL_ALCANCADO, "Nível alcançado: %d");
        t.put(Textos.HOME_TIPO_NORMAL, "Normal");
        t.put(Textos.HOME_TIPO_DUELO, "Duelo");
        t.put(Textos.DUELO_PASSAR, "Passar turno");
        t.put(Textos.DUELO_SEM_MANA, "Mana insuficiente");
        t.put(Textos.DUELO_PRIMEIRO_TURNO, "Você não pode atacar no primeiro turno");
        t.put(Textos.DUELO_JA_ATACOU, "Essa carta já atacou neste turno");
        t.put(Textos.DUELO_MAO_RIVAL, "Mão do rival: %d");
        t.put(Textos.PROGRESSO_XP, "%1$d/%2$d");
        t.put(Textos.PROGRESSO_NIVEL_MAX, "Nível máximo");
        t.put(Textos.PROGRESSO_COMPRAR_XP, "+%d");
        t.put(Textos.PROGRESSO_OURO_INSUFICIENTE, "Ouro insuficiente");
        t.put(Textos.PROGRESSO_SUBIU_NIVEL, "Nível %d!");
        t.put(Textos.PROGRESSO_EVOLUIR, "Evoluir");
        t.put(Textos.PROGRESSO_OURO_GANHO, "+%d de ouro");
        t.put(Textos.RESULTADO_RECOMPENSA, "Recompensa");
        t.put(Textos.RESULTADO_OURO, "ouro");
        t.put(Textos.RESULTADO_TOTAL, "Total");
        t.put(Textos.HOME_GUARDIOES, "Guardiões da Floresta");
        t.put(Textos.HOME_CAOS, "Floresta do Caos");
        t.put(Textos.HOME_ONDA, "Onda ");
        t.put(Textos.HOME_NIVEL, "Nível ");
        t.put(Textos.HOME_CAIXA_CONTEM, "Este pacote pode conter");
        t.put(Textos.HOME_ABRIR, "Abrir");
        t.put(Textos.HOME_FECHAR, "Fechar");
        t.put(Textos.HOME_XP_MAXIMO, "MÁXIMO");
        t.put(Textos.COMPRA_JA_COMPRADO, "Anúncios já removidos.");
        t.put(Textos.COMPRA_REMOVE_OK, "Anúncios removidos com sucesso.");
        t.put(Textos.COMPRA_HERO_OK, "Hero card comprado com sucesso.");
        t.put(Textos.COMPRA_CANCELADA, "Compra cancelada.");
        t.put(Textos.COMPRA_PENDENTE, "Compra pendente.");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "Produto indisponível no momento.");
        t.put(Textos.ERRO_INESPERADO, "Ocorreu um erro inesperado.");
        t.put(Textos.LOJA_TITULO, "Loja");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "CP Insuficiente");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "Você tem certeza que quer comprar este item?");
        t.put(Textos.LOJA_COMPRAR, "COMPRAR");
        t.put(Textos.LOJA_CANCELAR, "Cancelar");
        t.put(Textos.DECK_BARALHO, "Baralho");
        t.put(Textos.DECK_COLECAO, "Coleção");
        t.put(Textos.DECK_USAR_HEROI, "Usar herói");
        t.put(Textos.DECK_BLOQUEADAS, "Bloqueadas");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "Não é possível trocar cartas de tipos diferentes");
        t.put(Textos.DECK_DISPONIVEIS, "Cartas disponíveis");
        t.put(Textos.DECK_EXCLUSIVAS, "Exclusivas de %s");
        t.put(Textos.DECK_GENERICAS, "Genéricas");
        t.put(Textos.DECK_CHEIO, "Deck cheio: toque numa carta do deck para removê-la");
        t.put(Textos.DECK_DICA, "Toque numa carta para remover · segure para ver detalhes");
        t.put(Textos.DECK_TODAS_NO_DECK, "Todas as cartas já estão no deck");
        t.put(Textos.DECK_TROCAR_HEROI, "Trocar herói");
        t.put(Textos.DECK_HEROIS, "Heróis");
        t.put(Textos.DECK_VAZIO, "Adicione cartas ao deck na aba Coleção para jogar");
        t.put(Textos.DECK_INCOMPLETO, "Complete o deck com %d cartas para jogar");
        t.put(Textos.MENU_LOJA, "Loja");
        t.put(Textos.TALENTO_TITULO, "Talentos");
        t.put(Textos.TALENTO_NENHUM, "Você ainda não tem talentos. Compre pacotes na Loja.");
        t.put(Textos.TALENTO_DICA, "Toque num talento e depois numa carta do baralho para equipar");
        t.put(Textos.TALENTO_CANCELAR, "Toque no talento de novo para cancelar");
        t.put(Textos.TALENTO_TOQUE_CARTA, "Toque numa carta do baralho para equipar %s");
        t.put(Textos.TALENTO_CARTA_INVALIDA, "Essa carta não pode receber talento");
        t.put(Textos.TALENTO_DESEQUIPAR, "Desequipar");
        t.put(Textos.LOJA_PACOTES_CARTAS, "Pacotes de cartas");
        t.put(Textos.LOJA_PACOTE_TALENTOS, "Pacote de talentos");
        t.put(Textos.LOJA_CARTAS, "%d cartas");
        t.put(Textos.LOJA_TALENTOS, "%d talentos");
        t.put(Textos.LOJA_DICA_CARTAS, "Pacotes maiores saem mais baratos por carta");
        t.put(Textos.LOJA_MOEDAS, "Moedas");
        t.put(Textos.LOJA_DICA_MOEDAS, "Ofertas maiores rendem mais moedas por real");
        t.put(Textos.LOJA_DICA_TALENTOS, "Talentos aleatórios para equipar nas cartas do baralho");
        t.put(Textos.LOJA_PEQUENO, "Pequeno");
        t.put(Textos.LOJA_MEDIO, "Médio");
        t.put(Textos.LOJA_GRANDE, "Grande");
        t.put(Textos.LOJA_PACOTE_ABERTO, "Pacote aberto!");
        t.put(Textos.LOJA_CONTINUAR, "Continuar");
        t.put(Textos.HOME_RESETAR, "Resetar progresso");
        t.put(Textos.PARTIDA_PILHA_COMPRA, "Pilha de compra");
        t.put(Textos.PARTIDA_PILHA_DESCARTE, "Descarte");
        t.put(Textos.PARTIDA_PILHA_VAZIA, "Nenhuma carta aqui");
        t.put(Textos.PARTIDA_TOQUE_FECHAR, "Toque para fechar");
        t.put(Textos.CARTA_USOS_PARTIDA, "Usos por partida: %d");
        t.put(Textos.CARTA_USOS_RESTANTES, "Usos restantes: %1$d de %2$d");
        t.put(Textos.HOME_RESETAR_CONFIRMAR, "Zerar as vitórias das fases e os níveis de todas as cartas? As moedas também são zeradas; os talentos ficam.");
        t.put(Textos.HOME_RESETAR_SIM, "Resetar");
        t.put(Textos.HOME_RESETAR_NAO, "Cancelar");
        t.put(Textos.MAPA_BLOQUEADO, "Bloqueado");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "Nível bloqueado");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "escolha uma melhoria");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "escolha uma carta");
        t.put(Textos.PARTIDA_LOJA, "Loja");
        t.put(Textos.PARTIDA_ESCOLHA_TALENTO, "Escolha um talento");
        t.put(Textos.PARTIDA_ESCOLHA_TALENTO_SUB, "Ele será adicionado a uma carta do seu deck.");
        t.put(Textos.PARTIDA_TALENTO_VOLTAR, "Voltar");
        t.put(Textos.PARTIDA_TALENTO_ROTULO, "Talento");
        t.put(Textos.PARTIDA_DESISTIR_TITULO, "Desistir da partida?");
        t.put(Textos.PARTIDA_DESISTIR_MENSAGEM, "Você perde esta partida e volta ao menu.");
        t.put(Textos.PARTIDA_DESISTIR_CONFIRMAR, "Desistir");
        t.put(Textos.PARTIDA_DESISTIR_CANCELAR, "Cancelar");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "Moedas insuficientes");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "Nenhuma carta disponível");
        t.put(Textos.TURNO_SEU, "SEU TURNO");
        t.put(Textos.TURNO_OPONENTE, "TURNO DO OPONENTE");
        t.put(Textos.RESULTADO_VITORIA, "Vitória");
        t.put(Textos.RESULTADO_DERROTA, "Derrota");
        t.put(Textos.RESULTADO_EMPATE, "Empate");
        return t;
    }
}
