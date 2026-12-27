package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosEs {
    private static final Map<String, String> TEXTOS = criar();

    private TextosEs() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "Guadaña Sombría", new TextoImagem[]{TextoImagem.texto("Arrastra la mira hasta una unidad enemiga: causa " + com.games.herti.Baralho.buscarPorNome("kit").efeito + " de daño, ignorando la defensa.")}},
                {"lufor_a", "Garra de Lufor", new TextoImagem[]{TextoImagem.texto("Arrastra la mira hasta una unidad enemiga: causa " + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + " de daño y cancela su próximo ataque.")}},
                {"carta_luz", "Martillo de Luz", new TextoImagem[]{TextoImagem.texto("Un rayo de luz golpea a una unidad enemiga aleatoria y elimina todas sus acciones activas este turno.")}},
                {"carta_gume_do_trovao", "Filo del Trueno", new TextoImagem[]{TextoImagem.texto("Inflige " + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + " de daño a cada enemigo, multiplicado por la cantidad de cartas enemigas en el campo.")}},
                {"carta_lua", "Luna", new TextoImagem[]{TextoImagem.texto("Arrastra la mira hasta una unidad enemiga: inflige " + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + " de daño por cada maná que tengas, contado antes de pagar la carta.")}},
                {"carta_solar", "Solar", new TextoImagem[]{TextoImagem.texto("Derrite la defensa de todos los enemigos y les inflige " + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + " de daño a todos.")}},
                {"toxico", "Martillo Tóxico", new TextoImagem[]{TextoImagem.texto("Arrastra la mira hasta una unidad enemiga: le inflige " + com.games.herti.Baralho.buscarPorNome("toxico").efeito + " de daño y las salpicaduras infligen " + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + " a todas las demás unidades enemigas.")}},
                {"belia_a", "Colmena", new TextoImagem[]{TextoImagem.texto("Hasta el final del turno, cada vez que una unidad enemiga recibe daño, una abeja la pica causando " + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + " de daño.")}},
                {"belia_b", "Flor Vital", new TextoImagem[]{TextoImagem.texto("Hasta el final del turno, cada curación que recibas gana +" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito + ".")}},
                {"magia1", "Espíritu del Bosque", new TextoImagem[]{TextoImagem.texto("Causa " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " de daño al minion y te cura " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " de vida.")}},
                {"magia2", "Sombra del Bosque", new TextoImagem[]{TextoImagem.texto("La sombra ataca 2 veces, " + com.games.herti.Baralho.buscarPorNome("magia2").efeito + " de daño cada una: primero al minion y luego a la unidad enemiga con menos vida.")}},
                {"carta_magia3", "Vórtice", new TextoImagem[]{TextoImagem.texto("Causa " + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + " de daño al objetivo y quita sus acciones.")}},
                {"livro", "Libro Arcano", new TextoImagem[]{TextoImagem.texto("Arrastra la mira hasta una unidad enemiga: elimina su acción actual e inflige " + com.games.herti.Baralho.buscarPorNome("livro").efeito + " de daño.")}},
                {"carta_bola_fogo", "Bola de Fuego",
                        new TextoImagem[]{
                                TextoImagem.texto("Arrastra la mira hasta una unidad enemiga: causa " + com.games.herti.Baralho.buscarPorNome("carta_bola_fogo").efeito + " de daño.")
                        }
                },

                {"centauro", "Belia",
                        new TextoImagem[]{
                                TextoImagem.texto("Causa 3 de daño a un objetivo")
                        }
                },

                {"centauro_a", "Belia",
                        new TextoImagem[]{
                                TextoImagem.texto("Duplica la próxima habilidad. Última carga: Belia cura 3")
                        }
                },

                {"carta_souzar_a", "Martillo", new TextoImagem[]{TextoImagem.texto("Causa " + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + " de daño al objetivo y quita su ataque.")}},
                {"carta_fantasma", "Fantasma", new TextoImagem[]{TextoImagem.texto("Causa " + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + " de daño al objetivo. Con cada uso, el daño sube " + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + " hasta el final de la partida.")}},
                {"carta_cetro_vampirico", "Cetro Vampírico", new TextoImagem[]{TextoImagem.texto("Inflige " + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + " de daño a cada enemigo y te cura el total de daño que llegue a su vida.")}},
                {"souzar_b", "Trueno", new TextoImagem[]{TextoImagem.texto("Causa " + com.games.herti.Baralho.buscarPorNome("souzar_b").efeito + " de daño a todas las unidades de una fila aleatoria.")}}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>();
        t.put(Textos.DECK_LIMPAR, "Vaciar");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "¿Confirmar?");
        t.put(Textos.DECK_LIMPO, "Mazo vaciado");
        t.put(Textos.GERAL_CONTINUAR, "Continuar");
        t.put(Textos.TUTORIAL_MANA_TITULO, "Maná");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "El número de la carta es su coste de maná. Tienes %1$d de maná por turno y se recarga por completo en el siguiente.");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "Acciones del enemigo");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "Los iconos muestran lo que hará el enemigo. La espada es un ataque de %1$d de daño. Un escudo significa que se defiende y pierde menos vida.");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "Escudo");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "Esta carta te da defensa. Arrástrala al campo y suéltala: detiene el ataque del enemigo en este turno.");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "Pasar el turno");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "Te quedaste sin maná. Toca el reloj de arena para pasar el turno al enemigo.");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "Carta de objetivo");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "Arrastra la carta resaltada: sale una flecha. Suelta la flecha sobre el enemigo que quieras golpear.");
        t.put(Textos.TUTORIAL_AREA_TITULO, "Daño en área");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "Esta carta no usa flecha: golpea a todos los enemigos a la vez. Arrástrala al campo y suéltala.");
        t.put(Textos.TUTORIAL_FIM_TITULO, "¡Todo listo!");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "Si aparece la flecha, elige el objetivo. Si no, suelta la carta en el campo. Mira siempre las acciones del enemigo antes de gastar el maná.");
        t.put(Textos.TUTORIAL_PULAR, "Saltar");
        t.put(Textos.GERAL_NOME, "Nombre");
        t.put(Textos.GERAL_PRECO, "Precio");
        t.put(Textos.GERAL_DESCRICAO, "Descripción");
        t.put(Textos.CONFIG_TUTORIAL, "Tutorial");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "Portugués");
        t.put(Textos.CONFIG_IDIOMA_DE, "Alemán");
        t.put(Textos.CONFIG_IDIOMA_EN, "Inglés");
        t.put(Textos.CONFIG_IDIOMA_ES, "Español");
        t.put(Textos.CONFIG_IDIOMA_JA, "Japonés");
        t.put(Textos.CONFIG_IDIOMA_KO, "Coreano");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "Chino simplificado");
        t.put(Textos.CONFIG_IDIOMA_RU, "Ruso");
        t.put(Textos.CONFIG_IDIOMA_TR, "Turco");
        t.put(Textos.CONFIG_IDIOMA_ID, "Indonesio");
        t.put(Textos.CONFIG_IDIOMA_TH, "Tailandés");
        t.put(Textos.CONFIG_IDIOMA_HI, "Hindi");
        t.put(Textos.CONFIG_SAIR, "Cerrar sesión");
        t.put(Textos.CONFIG_AUDIO_ON, "Audio: Activado");
        t.put(Textos.CONFIG_AUDIO_OFF, "Audio: Desactivado");
        t.put(Textos.CONFIG_MUSICA_PARTIDA, "Música de la partida");
        t.put(Textos.OFERTA_PREMIUM, "Premium");
        t.put(Textos.OFERTA_PREMIUM_TITULO, "Hazte Premium");
        t.put(Textos.OFERTA_PREMIUM_SEM_ANUNCIOS, "Sin anuncios");
        t.put(Textos.OFERTA_PREMIUM_SEM_ANUNCIOS_DESC, "Juega sin interrupciones");
        t.put(Textos.OFERTA_PREMIUM_DIARIA, "Recompensa diaria doble");
        t.put(Textos.OFERTA_PREMIUM_DIARIA_DESC, "%d monedas al día");
        t.put(Textos.OFERTA_PREMIUM_PARTIDA, "+%d%% monedas en las partidas");
        t.put(Textos.OFERTA_PREMIUM_PARTIDA_DESC, "En cada victoria y derrota");
        t.put(Textos.OFERTA_PREMIUM_COMPRAR, "Activar · %s");
        t.put(Textos.OFERTA_PREMIUM_ATIVO, "Premium activo");
        t.put(Textos.OFERTA_PREMIUM_ATIVADO, "¡Premium activado!");
        t.put(Textos.OFERTA_STARTER, "Starter Pack");
        t.put(Textos.RANKING, "Ranking");
        t.put(Textos.RANKING_SUB, "Supervivencia · nivel más alto alcanzado");
        t.put(Textos.RANKING_VOCE, "Tú");
        t.put(Textos.RANKING_NIVEL, "Nivel %1$d");
        t.put(Textos.RANKING_TESTE, "Datos de prueba");
        t.put(Textos.RANKING_POSICAO_CURTA, "%1$dº");
        t.put(Textos.RANKING_ABA_GERAL, "General");
        t.put(Textos.RANKING_ABA_SEMANA, "Semana");
        t.put(Textos.RANKING_ABA_DIARIO, "Diario");
        t.put(Textos.RANKING_SUB_SEMANA, "Supervivencia · nivel más alto de la semana");
        t.put(Textos.RANKING_SUB_DIARIO, "Supervivencia · nivel más alto de hoy");
        t.put(Textos.OFERTA_STARTER_TITULO, "Starter Pack");
        t.put(Textos.OFERTA_STARTER_SUB, "Oferta única para empezar fuerte");
        t.put(Textos.OFERTA_STARTER_OURO, "%s monedas");
        t.put(Textos.OFERTA_STARTER_OURO_DESC, "Para mejorar tus cartas");
        t.put(Textos.OFERTA_STARTER_CARTAS, "%d cartas");
        t.put(Textos.OFERTA_STARTER_CARTAS_DESC, "Paquete mediano de cartas");
        t.put(Textos.OFERTA_STARTER_COMPRAR, "Comprar · %s");
        t.put(Textos.OFERTA_STARTER_COMPRADO, "¡Starter Pack recibido!");
        t.put(Textos.CONFIG_DEV_RESETAR_OFERTAS, "Reiniciar Premium y Starter");
        t.put(Textos.CONFIG_DEV, "Desarrollador");
        t.put(Textos.CONFIG_DEV_OURO, "+1000 monedas");
        t.put(Textos.CONFIG_DEV_MODO_ON, "Activado");
        t.put(Textos.CONFIG_DEV_MODO, "Modo dev");
        t.put(Textos.CONFIG_DEV_MODO_OFF, "Desactivado");
        t.put(Textos.CONFIG_MUSICA_CLASSICA, "Clásica");
        t.put(Textos.CONFIG_MUSICA_TAVERNA, "Taberna");
        t.put(Textos.CONFIG_COMO_JOGAR, "Cómo jugar");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "En Draft, debes armar un mazo.\n\nMantén presionada una carta para expandirla y ver sus detalles.\n\nToca la carta deseada para agregarla al mazo.");
        t.put(Textos.CONFIG_SEM_LOGIN, "Sin sesión");
        t.put(Textos.MENU_INICIO, "Menú");
        t.put(Textos.MENU_COLECAO, "Colección");
        t.put(Textos.MENU_CONFIG, "Ajustes");
        t.put(Textos.MENU_RECOMPENSA_DIARIA, "Recompensa diaria");
        t.put(Textos.MENU_RECOMPENSA_RECEBIDA, "Recompensa diaria: ¡+%d monedas!");
        t.put(Textos.MENU_RECOMPENSA_VOLTE, "Ya recogiste la recompensa de hoy. ¡Vuelve mañana!");
        t.put(Textos.MENU_RECOMPENSA_OFFLINE, "Conéctate a internet con tu cuenta para recoger la recompensa diaria.");
        t.put(Textos.RECOMPENSA_DIARIA_DESC, "Vuelve cada día");
        t.put(Textos.RECOMPENSA_PEGAR, "Recoger");
        t.put(Textos.RECOMPENSA_AMANHA, "Mañana");
        t.put(Textos.RECOMPENSA_ANUNCIO, "Ver un anuncio");
        t.put(Textos.RECOMPENSA_ANUNCIO_RESTANTES, "%1$d de %2$d hoy");
        t.put(Textos.RECOMPENSA_ASSISTIR, "Ver");
        t.put(Textos.RECOMPENSA_ANUNCIO_FALHOU, "No hay anuncios disponibles ahora. Inténtalo más tarde.");
        t.put(Textos.RECOMPENSA_MOEDAS, "+%d monedas");
        t.put(Textos.HOME_ESCOLHA_DECK, "Elige tu mazo");
        t.put(Textos.HOME_CAMPANHA, "Campaña");
        t.put(Textos.HOME_RECORDE, "Récord");
        t.put(Textos.CONFIG_IDIOMA, "Idioma");
        t.put(Textos.HOME_JOGAR, "Jugar");
        t.put(Textos.HOME_FASE, "Etapa");
        t.put(Textos.HOME_SOBREVIVENCIA, "Supervivencia");
        t.put(Textos.SOBREVIVENCIA_DROP_TITULO, "¡El minion dejó cartas!");
        t.put(Textos.SOBREVIVENCIA_DROP_SUB, "Entran en tu mazo hasta el final de la partida.");
        t.put(Textos.SOBREVIVENCIA_DROP_PEGAR, "Añadir al mazo");
        t.put(Textos.SOBREVIVENCIA_TALENTO_TITULO, "¡El minion dejó un talento!");
        t.put(Textos.SOBREVIVENCIA_TALENTO_SUB, "Elige una carta sin talento para equiparlo hasta el final de la partida.");
        t.put(Textos.CAMPANHA_TALENTO_TITULO, "¡Talento encontrado! (%1$d/%2$d)");
        t.put(Textos.CAMPANHA_TALENTO_SUB, "Elige 1 talento y equípalo en una carta hasta el final de la partida.");
        t.put(Textos.ACAO_BOT_ATAQUE, "Ataque");
        t.put(Textos.ACAO_BOT_DEFESA, "Defensa");
        t.put(Textos.ACAO_BOT_MAGIA, "Magia");
        t.put(Textos.ACAO_BOT_INVOCAR, "Invoca minion");
        t.put(Textos.ACAO_BOT_DROP_CARTA, "Suelta carta");
        t.put(Textos.ACAO_BOT_INFO_ATAQUE, "En su turno, te ataca y causa %1$d de daño. Tu defensa lo absorbe primero; lo que sobre sale de tu vida.");
        t.put(Textos.ACAO_BOT_INFO_DEFESA, "Está protegido con %1$d de defensa. El daño que le hagas gasta esa defensa antes de quitarle vida.");
        t.put(Textos.ACAO_BOT_INFO_MAGIA, "Está cargando un hechizo de %1$d de daño. Cada carta que juegas y cada turno suyo apagan una bolita (quedan %2$d). Cuando se acaben, el hechizo te golpea.");
        t.put(Textos.ACAO_BOT_INFO_INVOCAR, "En su turno, invoca un subminion en un espacio libre del campo.");
        t.put(Textos.ACAO_BOT_INFO_INVOCAR_SEM_ESPACO, "Quiere invocar un subminion, pero el campo está lleno: no pasa nada hasta que haya espacio.");
        t.put(Textos.ACAO_BOT_INFO_DROP_CARTA, "En su turno, pone %1$d carta Poción del Bot en tu mazo de robo.");
        t.put(Textos.ACAO_BOT_INFO_SEM_ACAO, "No actuará este turno.");
        t.put(Textos.ACAO_BOT_INFO_SEM_ACAO_TITULO, "Sin acción");
        t.put(Textos.ACAO_BOT_INFO_GENERICA, "Próxima acción: %1$s.");
        t.put(Textos.ACAO_BOT_ARMADURA_FOGO, "Armadura de fuego");
        t.put(Textos.ACAO_BOT_POLUIR_DECK, "Contamina el mazo");
        t.put(Textos.ACAO_BOT_INVERTER_CURA, "Curar daña");
        t.put(Textos.ACAO_BOT_CONGELAR_MAO, "Congela la mano");
        t.put(Textos.ACAO_BOT_TAXA_MANA, "Encarece cartas");
        t.put(Textos.ACAO_BOT_INFO_ARMADURA_FOGO, "Este turno, cada golpe que le quite vida te devuelve %1$d de daño.");
        t.put(Textos.ACAO_BOT_INFO_POLUIR_DECK, "Este turno, cada carta que uses pone 1 carta Poción del Bot en tu mazo de robo.");
        t.put(Textos.ACAO_BOT_INFO_INVERTER_CURA, "Este turno, la curación y el escudo no funcionan: su valor se convierte en daño para ti.");
        t.put(Textos.ACAO_BOT_INFO_CONGELAR_MAO, "Este turno, cada carta que uses congela otra carta aleatoria de tu mano. Una carta congelada no se puede jugar este turno.");
        t.put(Textos.ACAO_BOT_INFO_TAXA_MANA, "Este turno, cada carta que uses hace que otra carta aleatoria de tu mano cueste 1 de maná más.");
        t.put(Textos.SOBREVIVENCIA_NIVEL, "Nivel %d");
        t.put(Textos.SOBREVIVENCIA_NIVEL_ALCANCADO, "Nivel alcanzado: %d");
        t.put(Textos.HOME_TIPO_NORMAL, "Normal");
        t.put(Textos.HOME_TIPO_DUELO, "Duelo");
        t.put(Textos.DUELO_PASSAR, "Pasar turno");
        t.put(Textos.DUELO_SEM_MANA, "Maná insuficiente");
        t.put(Textos.DUELO_PRIMEIRO_TURNO, "No puedes atacar en el primer turno");
        t.put(Textos.DUELO_JA_ATACOU, "Esta carta ya atacó en este turno");
        t.put(Textos.DUELO_MAO_RIVAL, "Mano del rival: %d");
        t.put(Textos.PROGRESSO_XP, "%1$d/%2$d");
        t.put(Textos.PROGRESSO_NIVEL_MAX, "Nivel máximo");
        t.put(Textos.PROGRESSO_COMPRAR_XP, "+%d");
        t.put(Textos.PROGRESSO_OURO_INSUFICIENTE, "Oro insuficiente");
        t.put(Textos.PROGRESSO_SUBIU_NIVEL, "¡Nivel %d!");
        t.put(Textos.PROGRESSO_EVOLUIR, "Evolucionar");
        t.put(Textos.PROGRESSO_OURO_GANHO, "+%d de oro");
        t.put(Textos.RESULTADO_RECOMPENSA, "Recompensa");
        t.put(Textos.RESULTADO_OURO, "oro");
        t.put(Textos.RESULTADO_TOTAL, "Total");
        t.put(Textos.HOME_GUARDIOES, "Guardianes del Bosque");
        t.put(Textos.HOME_CAOS, "Bosque del Caos");
        t.put(Textos.HOME_ONDA, "Oleada ");
        t.put(Textos.HOME_NIVEL, "Nivel ");
        t.put(Textos.HOME_CAIXA_CONTEM, "Este paquete puede contener");
        t.put(Textos.HOME_ABRIR, "Abrir");
        t.put(Textos.HOME_FECHAR, "Cerrar");
        t.put(Textos.HOME_XP_MAXIMO, "MÁXIMO");
        t.put(Textos.COMPRA_JA_COMPRADO, "Anuncios ya quitados.");
        t.put(Textos.COMPRA_REMOVE_OK, "Anuncios quitados correctamente.");
        t.put(Textos.COMPRA_HERO_OK, "Hero card comprado correctamente.");
        t.put(Textos.COMPRA_CANCELADA, "Compra cancelada.");
        t.put(Textos.COMPRA_PENDENTE, "Compra pendiente.");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "Producto no disponible en este momento.");
        t.put(Textos.ERRO_INESPERADO, "Ocurrió un error inesperado.");
        t.put(Textos.LOJA_TITULO, "Tienda");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "CP insuficiente");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "¿Seguro que quieres comprar este objeto?");
        t.put(Textos.LOJA_COMPRAR, "COMPRAR");
        t.put(Textos.LOJA_CANCELAR, "Cancelar");
        t.put(Textos.DECK_BARALHO, "Mazo");
        t.put(Textos.DECK_COLECAO, "Colección");
        t.put(Textos.DECK_BLOQUEADAS, "Bloqueadas");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "No puedes intercambiar cartas de tipos diferentes");
        t.put(Textos.DECK_DISPONIVEIS, "Cartas disponibles");
        t.put(Textos.DECK_EXCLUSIVAS, "Exclusivas de %s");
        t.put(Textos.DECK_GENERICAS, "Genéricas");
        t.put(Textos.DECK_CHEIO, "Mazo lleno: toca una carta del mazo para quitarla");
        t.put(Textos.DECK_DICA, "Toca para quitar · mantén para ver detalles");
        t.put(Textos.DECK_TODAS_NO_DECK, "Todas las cartas ya están en el mazo");
        t.put(Textos.DECK_TROCAR_HEROI, "Cambiar héroe");
        t.put(Textos.DECK_HEROIS, "Héroes");
        t.put(Textos.DECK_VAZIO, "Añade cartas al mazo en la pestaña Colección para jugar");
        t.put(Textos.DECK_INCOMPLETO, "Completa el mazo con %d cartas para jugar");
        t.put(Textos.MENU_LOJA, "Tienda");
        t.put(Textos.TALENTO_TITULO, "Talentos");
        t.put(Textos.TALENTO_NENHUM, "Aún no tienes talentos. Compra paquetes en la Tienda.");
        t.put(Textos.TALENTO_DICA, "Toca un talento y luego una carta del mazo para equiparlo");
        t.put(Textos.TALENTO_CANCELAR, "Toca el talento de nuevo para cancelar");
        t.put(Textos.TALENTO_TOQUE_CARTA, "Toca una carta del mazo para equipar %s");
        t.put(Textos.TALENTO_CARTA_INVALIDA, "Esta carta no puede recibir talento");
        t.put(Textos.TALENTO_DESEQUIPAR, "Desequipar");
        t.put(Textos.LOJA_PACOTES_CARTAS, "Paquetes de cartas");
        t.put(Textos.LOJA_PACOTE_TALENTOS, "Paquete de talentos");
        t.put(Textos.LOJA_CARTAS, "%d cartas");
        t.put(Textos.LOJA_TALENTOS, "%d talentos");
        t.put(Textos.LOJA_DICA_CARTAS, "Los paquetes grandes salen más baratos por carta");
        t.put(Textos.LOJA_MOEDAS, "Monedas");
        t.put(Textos.LOJA_DICA_MOEDAS, "Las ofertas mayores dan más monedas por real");
        t.put(Textos.LOJA_DICA_TALENTOS, "Talentos aleatorios para equipar en las cartas del mazo");
        t.put(Textos.LOJA_PEQUENO, "Pequeño");
        t.put(Textos.LOJA_MEDIO, "Mediano");
        t.put(Textos.LOJA_GRANDE, "Grande");
        t.put(Textos.LOJA_PACOTE_ABERTO, "¡Paquete abierto!");
        t.put(Textos.LOJA_CONTINUAR, "Continuar");
        t.put(Textos.HOME_RESETAR, "Reiniciar progreso");
        t.put(Textos.PARTIDA_PILHA_COMPRA, "Mazo de robo");
        t.put(Textos.PARTIDA_PILHA_DESCARTE, "Descarte");
        t.put(Textos.PARTIDA_PILHA_VAZIA, "No hay cartas aquí");
        t.put(Textos.PARTIDA_TOQUE_FECHAR, "Toca para cerrar");
        t.put(Textos.CARTA_USOS_PARTIDA, "Usos por partida: %d");
        t.put(Textos.CARTA_USOS_RESTANTES, "Usos restantes: %1$d de %2$d");
        t.put(Textos.HOME_RESETAR_CONFIRMAR, "¿Borrar las victorias de las etapas y los niveles de todas las cartas? El oro también se borra; los talentos se mantienen.");
        t.put(Textos.HOME_RESETAR_SIM, "Reiniciar");
        t.put(Textos.HOME_RESETAR_NAO, "Cancelar");
        t.put(Textos.MAPA_BLOQUEADO, "Bloqueado");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "Nivel bloqueado");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "elige una mejora");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "elige una carta");
        t.put(Textos.PARTIDA_LOJA, "Tienda");
        t.put(Textos.PARTIDA_ESCOLHA_TALENTO, "Elige un talento");
        t.put(Textos.PARTIDA_ESCOLHA_TALENTO_SUB, "Se añadirá a una carta de tu mazo.");
        t.put(Textos.PARTIDA_TALENTO_VOLTAR, "Volver");
        t.put(Textos.PARTIDA_TALENTO_ROTULO, "Talento");
        t.put(Textos.PARTIDA_DESISTIR_TITULO, "¿Rendirse en la partida?");
        t.put(Textos.PARTIDA_DESISTIR_MENSAGEM, "Pierdes esta partida y vuelves al menú.");
        t.put(Textos.PARTIDA_DESISTIR_CONFIRMAR, "Rendirse");
        t.put(Textos.PARTIDA_DESISTIR_CANCELAR, "Cancelar");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "Monedas insuficientes");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "Ninguna carta disponible");
        t.put(Textos.TURNO_SEU, "TU TURNO");
        t.put(Textos.TURNO_OPONENTE, "TURNO DEL OPONENTE");
        t.put(Textos.RESULTADO_VITORIA, "Victoria");
        t.put(Textos.RESULTADO_DERROTA, "Derrota");
        t.put(Textos.RESULTADO_EMPATE, "Empate");
        return t;
    }
}
