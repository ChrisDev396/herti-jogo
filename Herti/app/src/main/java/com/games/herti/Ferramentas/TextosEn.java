package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosEn {
    private static final Map<String, String> TEXTOS = criar();

    private TextosEn() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "Shadow Scythe", new TextoImagem[]{TextoImagem.texto("Drag the aim onto an enemy unit: deal " + com.games.herti.Baralho.buscarPorNome("kit").efeito + " damage to it, ignoring defense.")}},
                {"lufor_a", "Lufor's Claw", new TextoImagem[]{TextoImagem.texto("Drag the aim onto an enemy unit: deal " + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + " damage and cancel its next attack.")}},
                {"carta_luz", "Hammer of Light", new TextoImagem[]{TextoImagem.texto("A ray of light strikes a random enemy unit and removes all of its active actions this turn.")}},
                {"carta_gume_do_trovao", "Thunder Edge", new TextoImagem[]{TextoImagem.texto("Deal " + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + " damage to each enemy, multiplied by the number of enemy cards on the field.")}},
                {"carta_lua", "Moon", new TextoImagem[]{TextoImagem.texto("Drag the aim onto an enemy unit: deals " + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + " damage for each mana you have, counted before paying for the card.")}},
                {"carta_solar", "Solar", new TextoImagem[]{TextoImagem.texto("Melts the defense of all enemies and deals " + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + " damage to all of them.")}},
                {"toxico", "Toxic Hammer", new TextoImagem[]{TextoImagem.texto("Drag the aim onto an enemy unit: deal " + com.games.herti.Baralho.buscarPorNome("toxico").efeito + " damage to it; the splash deals " + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + " to every other enemy unit.")}},
                {"belia_a", "Beehive", new TextoImagem[]{TextoImagem.texto("Until the end of the turn, whenever an enemy unit takes damage, a bee stings it for " + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + " damage.")}},
                {"belia_b", "Vital Flower", new TextoImagem[]{TextoImagem.texto("Until the end of the turn, every heal you receive gets +" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito + ".")}},
                {"magia1", "Grove Spirit", new TextoImagem[]{TextoImagem.texto("Deal " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " damage to the minion and heal " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " of your health.")}},
                {"magia2", "Forest Shade", new TextoImagem[]{TextoImagem.texto("The shade strikes twice for " + com.games.herti.Baralho.buscarPorNome("magia2").efeito + " damage each: first the minion, then the enemy unit with the least health.")}},
                {"carta_magia3", "Vortex", new TextoImagem[]{TextoImagem.texto("Deal " + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + " damage to the target and remove its actions.")}},
                {"livro", "Arcane Book", new TextoImagem[]{TextoImagem.texto("Drag the aim onto an enemy unit: remove its current action and deal " + com.games.herti.Baralho.buscarPorNome("livro").efeito + " damage.")}},
                {"carta_bola_fogo", "Fireball",
                        new TextoImagem[]{
                                TextoImagem.texto("Drag the aim onto an enemy unit: deal " + com.games.herti.Baralho.buscarPorNome("carta_bola_fogo").efeito + " damage to it.")
                        }
                },

                {"centauro", "Belia",
                        new TextoImagem[]{
                                TextoImagem.texto("Deal 3 damage to one target")
                        }
                },

                {"centauro_a", "Belia",
                        new TextoImagem[]{
                                TextoImagem.texto("Duplicate the next ability effect. If it is the last charge, Belia heals 3")
                        }
                },

                {"carta_souzar_a", "Hammer", new TextoImagem[]{TextoImagem.texto("Deal " + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + " damage to the target and remove its attack.")}},
                {"carta_fantasma", "Phantom", new TextoImagem[]{TextoImagem.texto("Deal " + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + " damage to the target. Each use raises this damage by " + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + " until the end of the match.")}},
                {"carta_cetro_vampirico", "Vampiric Scepter", new TextoImagem[]{TextoImagem.texto("Deal " + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + " damage to each enemy and heal yourself for the total damage dealt to their health.")}},
                {"souzar_b", "Thunder", new TextoImagem[]{TextoImagem.texto("Deal " + com.games.herti.Baralho.buscarPorNome("souzar_b").efeito + " damage to all units in a random row.")}}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>();
        t.put(Textos.DECK_LIMPAR, "Clear");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "Confirm?");
        t.put(Textos.DECK_LIMPO, "Deck cleared");
        t.put(Textos.GERAL_CONTINUAR, "Continue");
        t.put(Textos.TUTORIAL_MANA_TITULO, "Mana");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "The number on a card is its mana cost. You have %1$d mana per turn, and it fully refills next turn.");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "Enemy actions");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "The icons show what the enemy will do. The sword is an attack for %1$d damage. A shield means it is defending and loses less health.");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "Shield");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "This card gives you defense. Drag it onto the field and release: it blocks the enemy's attack this turn.");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "End your turn");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "You are out of mana. Tap the hourglass to pass the turn to the enemy.");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "Target card");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "Drag the highlighted card: an arrow comes out of it. Release the arrow over the enemy you want to hit.");
        t.put(Textos.TUTORIAL_AREA_TITULO, "Area damage");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "This card has no arrow: it hits every enemy at once. Drag it onto the field and release.");
        t.put(Textos.TUTORIAL_FIM_TITULO, "All set!");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "If the arrow appears, pick a target. If not, drop the card on the field. Always check the enemy's actions before spending your mana.");
        t.put(Textos.TUTORIAL_PULAR, "Skip");
        t.put(Textos.GERAL_NOME, "Name");
        t.put(Textos.GERAL_PRECO, "Price");
        t.put(Textos.GERAL_DESCRICAO, "Description");
        t.put(Textos.CONFIG_TUTORIAL, "Tutorial");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "Portuguese");
        t.put(Textos.CONFIG_IDIOMA_DE, "German");
        t.put(Textos.CONFIG_IDIOMA_EN, "English");
        t.put(Textos.CONFIG_IDIOMA_ES, "Spanish");
        t.put(Textos.CONFIG_IDIOMA_JA, "Japanese");
        t.put(Textos.CONFIG_IDIOMA_KO, "Korean");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "Simplified Chinese");
        t.put(Textos.CONFIG_IDIOMA_RU, "Russian");
        t.put(Textos.CONFIG_IDIOMA_TR, "Turkish");
        t.put(Textos.CONFIG_IDIOMA_ID, "Indonesian");
        t.put(Textos.CONFIG_IDIOMA_TH, "Thai");
        t.put(Textos.CONFIG_IDIOMA_HI, "Hindi");
        t.put(Textos.CONFIG_SAIR, "Sign out");
        t.put(Textos.CONFIG_AUDIO_ON, "Audio: On");
        t.put(Textos.CONFIG_AUDIO_OFF, "Audio: Off");
        t.put(Textos.CONFIG_MUSICA_PARTIDA, "Match music");
        t.put(Textos.OFERTA_PREMIUM, "Premium");
        t.put(Textos.OFERTA_PREMIUM_TITULO, "Go Premium");
        t.put(Textos.OFERTA_PREMIUM_SEM_ANUNCIOS, "No ads");
        t.put(Textos.OFERTA_PREMIUM_SEM_ANUNCIOS_DESC, "Play without interruptions");
        t.put(Textos.OFERTA_PREMIUM_DIARIA, "Double daily reward");
        t.put(Textos.OFERTA_PREMIUM_DIARIA_DESC, "%d coins a day");
        t.put(Textos.OFERTA_PREMIUM_PARTIDA, "+%d%% coins from matches");
        t.put(Textos.OFERTA_PREMIUM_PARTIDA_DESC, "On every win and loss");
        t.put(Textos.OFERTA_PREMIUM_COMPRAR, "Activate · %s");
        t.put(Textos.OFERTA_PREMIUM_ATIVO, "Premium active");
        t.put(Textos.OFERTA_PREMIUM_ATIVADO, "Premium activated!");
        t.put(Textos.OFERTA_STARTER, "Starter Pack");
        t.put(Textos.RANKING, "Ranking");
        t.put(Textos.RANKING_SUB, "Survival · highest level reached");
        t.put(Textos.RANKING_VOCE, "You");
        t.put(Textos.RANKING_NIVEL, "Level %1$d");
        t.put(Textos.RANKING_TESTE, "Test data");
        t.put(Textos.RANKING_POSICAO_CURTA, "#%1$d");
        t.put(Textos.RANKING_ABA_GERAL, "Overall");
        t.put(Textos.RANKING_ABA_SEMANA, "Week");
        t.put(Textos.RANKING_ABA_DIARIO, "Daily");
        t.put(Textos.RANKING_SUB_SEMANA, "Survival · highest level this week");
        t.put(Textos.RANKING_SUB_DIARIO, "Survival · highest level today");
        t.put(Textos.OFERTA_STARTER_TITULO, "Starter Pack");
        t.put(Textos.OFERTA_STARTER_SUB, "One-time offer to start strong");
        t.put(Textos.OFERTA_STARTER_OURO, "%s coins");
        t.put(Textos.OFERTA_STARTER_OURO_DESC, "To level up your cards");
        t.put(Textos.OFERTA_STARTER_CARTAS, "%d cards");
        t.put(Textos.OFERTA_STARTER_CARTAS_DESC, "Medium card pack");
        t.put(Textos.OFERTA_STARTER_COMPRAR, "Buy · %s");
        t.put(Textos.OFERTA_STARTER_COMPRADO, "Starter Pack received!");
        t.put(Textos.CONFIG_DEV_RESETAR_OFERTAS, "Reset Premium and Starter");
        t.put(Textos.CONFIG_DEV, "Developer");
        t.put(Textos.CONFIG_DEV_OURO, "+1000 coins");
        t.put(Textos.CONFIG_DEV_MODO_ON, "On");
        t.put(Textos.CONFIG_DEV_MODO, "Dev mode");
        t.put(Textos.CONFIG_DEV_MODO_OFF, "Off");
        t.put(Textos.CONFIG_MUSICA_CLASSICA, "Classic");
        t.put(Textos.CONFIG_MUSICA_TAVERNA, "Tavern");
        t.put(Textos.CONFIG_COMO_JOGAR, "How to play");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "In the Draft, you need to build a deck.\n\nPress and hold a card to expand it and view its details.\n\nTap the desired card to add it to the deck.");
        t.put(Textos.CONFIG_SEM_LOGIN, "Not logged in");
        t.put(Textos.MENU_INICIO, "Menu");
        t.put(Textos.MENU_COLECAO, "Collection");
        t.put(Textos.MENU_CONFIG, "Settings");
        t.put(Textos.MENU_RECOMPENSA_DIARIA, "Daily reward");
        t.put(Textos.MENU_RECOMPENSA_RECEBIDA, "Daily reward: +%d coins!");
        t.put(Textos.MENU_RECOMPENSA_VOLTE, "You already claimed today's reward. Come back tomorrow!");
        t.put(Textos.MENU_RECOMPENSA_OFFLINE, "Connect to the internet with your account to claim the daily reward.");
        t.put(Textos.RECOMPENSA_DIARIA_DESC, "Comes back every day");
        t.put(Textos.RECOMPENSA_PEGAR, "Claim");
        t.put(Textos.RECOMPENSA_AMANHA, "Tomorrow");
        t.put(Textos.RECOMPENSA_ANUNCIO, "Watch an ad");
        t.put(Textos.RECOMPENSA_ANUNCIO_RESTANTES, "%1$d of %2$d today");
        t.put(Textos.RECOMPENSA_ASSISTIR, "Watch");
        t.put(Textos.RECOMPENSA_ANUNCIO_FALHOU, "No ad available right now. Try again later.");
        t.put(Textos.RECOMPENSA_MOEDAS, "+%d coins");
        t.put(Textos.HOME_ESCOLHA_DECK, "Choose your deck");
        t.put(Textos.HOME_CAMPANHA, "Campaign");
        t.put(Textos.HOME_RECORDE, "Best");
        t.put(Textos.CONFIG_IDIOMA, "Language");
        t.put(Textos.HOME_JOGAR, "Play");
        t.put(Textos.HOME_FASE, "Stage");
        t.put(Textos.HOME_SOBREVIVENCIA, "Survival");
        t.put(Textos.SOBREVIVENCIA_DROP_TITULO, "The minion dropped cards!");
        t.put(Textos.SOBREVIVENCIA_DROP_SUB, "They join your deck until the end of the match.");
        t.put(Textos.SOBREVIVENCIA_DROP_PEGAR, "Add to deck");
        t.put(Textos.SOBREVIVENCIA_TALENTO_TITULO, "The minion dropped a talent!");
        t.put(Textos.SOBREVIVENCIA_TALENTO_SUB, "Choose a card without a talent to equip it until the end of the match.");
        t.put(Textos.CAMPANHA_TALENTO_TITULO, "Talent found! (%1$d/%2$d)");
        t.put(Textos.CAMPANHA_TALENTO_SUB, "Pick 1 talent and equip it on a card until the end of the match.");
        t.put(Textos.ACAO_BOT_ATAQUE, "Attack");
        t.put(Textos.ACAO_BOT_DEFESA, "Block");
        t.put(Textos.ACAO_BOT_MAGIA, "Spell");
        t.put(Textos.ACAO_BOT_INVOCAR, "Summons minion");
        t.put(Textos.ACAO_BOT_DROP_CARTA, "Drops card");
        t.put(Textos.ACAO_BOT_INFO_ATAQUE, "On its turn, it attacks you for %1$d damage. Your block absorbs it first; the rest comes off your health.");
        t.put(Textos.ACAO_BOT_INFO_DEFESA, "It has %1$d block. Damage you deal uses up this block before it loses health.");
        t.put(Textos.ACAO_BOT_INFO_MAGIA, "It is charging a %1$d-damage spell. Each card you play and each of its turns removes one orb (%2$d left). When they run out, the spell hits you.");
        t.put(Textos.ACAO_BOT_INFO_INVOCAR, "On its turn, it summons a subminion into a free space on the field.");
        t.put(Textos.ACAO_BOT_INFO_INVOCAR_SEM_ESPACO, "It wants to summon a subminion, but the field is full: nothing happens until a space opens.");
        t.put(Textos.ACAO_BOT_INFO_DROP_CARTA, "On its turn, it puts %1$d Bot Potion card into your draw pile.");
        t.put(Textos.ACAO_BOT_INFO_SEM_ACAO, "It will not act this turn.");
        t.put(Textos.ACAO_BOT_INFO_SEM_ACAO_TITULO, "No action");
        t.put(Textos.ACAO_BOT_INFO_GENERICA, "Next action: %1$s.");
        t.put(Textos.ACAO_BOT_ARMADURA_FOGO, "Fire armor");
        t.put(Textos.ACAO_BOT_POLUIR_DECK, "Pollutes deck");
        t.put(Textos.ACAO_BOT_INVERTER_CURA, "Healing hurts");
        t.put(Textos.ACAO_BOT_CONGELAR_MAO, "Freezes hand");
        t.put(Textos.ACAO_BOT_TAXA_MANA, "Raises costs");
        t.put(Textos.ACAO_BOT_INFO_ARMADURA_FOGO, "This turn, every hit that takes its health deals %1$d damage back to you.");
        t.put(Textos.ACAO_BOT_INFO_POLUIR_DECK, "This turn, each card you use puts 1 Bot Potion card into your draw pile.");
        t.put(Textos.ACAO_BOT_INFO_INVERTER_CURA, "This turn, healing and shields do not work: their value is dealt to you as damage.");
        t.put(Textos.ACAO_BOT_INFO_CONGELAR_MAO, "This turn, each card you use freezes another random card in your hand. A frozen card cannot be played this turn.");
        t.put(Textos.ACAO_BOT_INFO_TAXA_MANA, "This turn, each card you use makes another random card in your hand cost 1 more mana.");
        t.put(Textos.SOBREVIVENCIA_NIVEL, "Level %d");
        t.put(Textos.SOBREVIVENCIA_NIVEL_ALCANCADO, "Level reached: %d");
        t.put(Textos.HOME_TIPO_NORMAL, "Normal");
        t.put(Textos.HOME_TIPO_DUELO, "Duel");
        t.put(Textos.DUELO_PASSAR, "End turn");
        t.put(Textos.DUELO_SEM_MANA, "Not enough mana");
        t.put(Textos.DUELO_PRIMEIRO_TURNO, "You can't attack on the first turn");
        t.put(Textos.DUELO_JA_ATACOU, "This card already attacked this turn");
        t.put(Textos.DUELO_MAO_RIVAL, "Rival hand: %d");
        t.put(Textos.PROGRESSO_XP, "%1$d/%2$d");
        t.put(Textos.PROGRESSO_NIVEL_MAX, "Max level");
        t.put(Textos.PROGRESSO_COMPRAR_XP, "+%d");
        t.put(Textos.PROGRESSO_OURO_INSUFICIENTE, "Not enough gold");
        t.put(Textos.PROGRESSO_SUBIU_NIVEL, "Level %d!");
        t.put(Textos.PROGRESSO_EVOLUIR, "Evolve");
        t.put(Textos.PROGRESSO_OURO_GANHO, "+%d gold");
        t.put(Textos.RESULTADO_RECOMPENSA, "Reward");
        t.put(Textos.RESULTADO_OURO, "gold");
        t.put(Textos.RESULTADO_TOTAL, "Total");
        t.put(Textos.HOME_GUARDIOES, "Forest Guardians");
        t.put(Textos.HOME_CAOS, "Chaos Forest");
        t.put(Textos.HOME_ONDA, "Wave ");
        t.put(Textos.HOME_NIVEL, "Level ");
        t.put(Textos.HOME_CAIXA_CONTEM, "This pack may contain");
        t.put(Textos.HOME_ABRIR, "Open");
        t.put(Textos.HOME_FECHAR, "Close");
        t.put(Textos.HOME_XP_MAXIMO, "MAXIMUM");
        t.put(Textos.COMPRA_JA_COMPRADO, "Ads already removed.");
        t.put(Textos.COMPRA_REMOVE_OK, "Ads removed successfully.");
        t.put(Textos.COMPRA_HERO_OK, "Hero card purchased successfully.");
        t.put(Textos.COMPRA_CANCELADA, "Purchase canceled.");
        t.put(Textos.COMPRA_PENDENTE, "Purchase pending.");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "Product unavailable right now.");
        t.put(Textos.ERRO_INESPERADO, "An unexpected error occurred.");
        t.put(Textos.LOJA_TITULO, "Shop");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "Insufficient CP");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "Are you sure you want to purchase this item?");
        t.put(Textos.LOJA_COMPRAR, "BUY");
        t.put(Textos.LOJA_CANCELAR, "Cancel");
        t.put(Textos.DECK_BARALHO, "Deck");
        t.put(Textos.DECK_COLECAO, "Collection");
        t.put(Textos.DECK_USAR_HEROI, "Use hero");
        t.put(Textos.DECK_BLOQUEADAS, "Locked");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "You cannot swap cards of different types");
        t.put(Textos.DECK_DISPONIVEIS, "Available cards");
        t.put(Textos.DECK_EXCLUSIVAS, "%s exclusives");
        t.put(Textos.DECK_GENERICAS, "Generic");
        t.put(Textos.DECK_CHEIO, "Deck full: tap a card in your deck to remove it");
        t.put(Textos.DECK_DICA, "Tap to remove · hold for details");
        t.put(Textos.DECK_TODAS_NO_DECK, "All cards are already in your deck");
        t.put(Textos.DECK_TROCAR_HEROI, "Change hero");
        t.put(Textos.DECK_HEROIS, "Heroes");
        t.put(Textos.DECK_VAZIO, "Add cards to your deck in the Collection tab to play");
        t.put(Textos.DECK_INCOMPLETO, "Complete your deck with %d cards to play");
        t.put(Textos.MENU_LOJA, "Shop");
        t.put(Textos.TALENTO_TITULO, "Talents");
        t.put(Textos.TALENTO_NENHUM, "You have no talents yet. Buy packs in the Shop.");
        t.put(Textos.TALENTO_DICA, "Tap a talent, then a deck card to equip it");
        t.put(Textos.TALENTO_CANCELAR, "Tap the talent again to cancel");
        t.put(Textos.TALENTO_TOQUE_CARTA, "Tap a deck card to equip %s");
        t.put(Textos.TALENTO_CARTA_INVALIDA, "This card can't take a talent");
        t.put(Textos.TALENTO_DESEQUIPAR, "Unequip");
        t.put(Textos.LOJA_PACOTES_CARTAS, "Card packs");
        t.put(Textos.LOJA_PACOTE_TALENTOS, "Talent pack");
        t.put(Textos.LOJA_CARTAS, "%d cards");
        t.put(Textos.LOJA_TALENTOS, "%d talents");
        t.put(Textos.LOJA_DICA_CARTAS, "Bigger packs cost less per card");
        t.put(Textos.LOJA_MOEDAS, "Coins");
        t.put(Textos.LOJA_DICA_MOEDAS, "Bigger offers give more coins for the money");
        t.put(Textos.LOJA_DICA_TALENTOS, "Random talents to equip on your deck cards");
        t.put(Textos.LOJA_PEQUENO, "Small");
        t.put(Textos.LOJA_MEDIO, "Medium");
        t.put(Textos.LOJA_GRANDE, "Large");
        t.put(Textos.LOJA_PACOTE_ABERTO, "Pack opened!");
        t.put(Textos.LOJA_CONTINUAR, "Continue");
        t.put(Textos.HOME_RESETAR, "Reset progress");
        t.put(Textos.PARTIDA_PILHA_COMPRA, "Draw pile");
        t.put(Textos.PARTIDA_PILHA_DESCARTE, "Discard pile");
        t.put(Textos.PARTIDA_PILHA_VAZIA, "No cards here");
        t.put(Textos.PARTIDA_TOQUE_FECHAR, "Tap to close");
        t.put(Textos.CARTA_USOS_PARTIDA, "Uses per match: %d");
        t.put(Textos.CARTA_USOS_RESTANTES, "Uses left: %1$d of %2$d");
        t.put(Textos.HOME_RESETAR_CONFIRMAR, "Clear stage wins and reset every card level? Gold is also cleared; talents are kept.");
        t.put(Textos.HOME_RESETAR_SIM, "Reset");
        t.put(Textos.HOME_RESETAR_NAO, "Cancel");
        t.put(Textos.MAPA_BLOQUEADO, "Locked");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "Level locked");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "choose an upgrade");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "choose a card");
        t.put(Textos.PARTIDA_LOJA, "Shop");
        t.put(Textos.PARTIDA_ESCOLHA_TALENTO, "Choose a talent");
        t.put(Textos.PARTIDA_ESCOLHA_TALENTO_SUB, "It will be added to a card in your deck.");
        t.put(Textos.PARTIDA_TALENTO_VOLTAR, "Back");
        t.put(Textos.PARTIDA_TALENTO_ROTULO, "Talent");
        t.put(Textos.PARTIDA_DESISTIR_TITULO, "Surrender this match?");
        t.put(Textos.PARTIDA_DESISTIR_MENSAGEM, "You lose this match and return to the menu.");
        t.put(Textos.PARTIDA_DESISTIR_CONFIRMAR, "Surrender");
        t.put(Textos.PARTIDA_DESISTIR_CANCELAR, "Cancel");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "Insufficient coins");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "No card available");
        t.put(Textos.TURNO_SEU, "YOUR TURN");
        t.put(Textos.TURNO_OPONENTE, "OPPONENT TURN");
        t.put(Textos.RESULTADO_VITORIA, "Victory");
        t.put(Textos.RESULTADO_DERROTA, "Defeat");
        t.put(Textos.RESULTADO_EMPATE, "Draw");
        return t;
    }
}
