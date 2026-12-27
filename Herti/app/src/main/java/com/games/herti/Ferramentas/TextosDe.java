package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosDe {
    private static final Map<String, String> TEXTOS = criar();

    private TextosDe() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "Schattensense", new TextoImagem[]{TextoImagem.texto("Ziehe das Visier auf eine feindliche Einheit: verursacht " + com.games.herti.Baralho.buscarPorNome("kit").efeito + " Schaden und ignoriert die Verteidigung.")}},
                {"lufor_a", "Lufors Klaue", new TextoImagem[]{TextoImagem.texto("Ziehe das Visier auf eine feindliche Einheit: verursacht " + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + " Schaden und verhindert ihren nächsten Angriff.")}},
                {"carta_luz", "Hammer des Lichts", new TextoImagem[]{TextoImagem.texto("Ein Lichtstrahl trifft eine zufällige gegnerische Einheit und entfernt in diesem Zug alle ihre aktiven Aktionen.")}},
                {"carta_gume_do_trovao", "Donnerklinge", new TextoImagem[]{TextoImagem.texto("Fügt jedem Gegner " + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + " Schaden zu, multipliziert mit der Anzahl gegnerischer Karten auf dem Feld.")}},
                {"carta_lua", "Mond", new TextoImagem[]{TextoImagem.texto("Ziehe das Visier auf eine gegnerische Einheit: verursacht " + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + " Schaden für jedes Mana, das du hast, gezählt vor dem Bezahlen der Karte.")}},
                {"carta_solar", "Solar", new TextoImagem[]{TextoImagem.texto("Schmilzt die Verteidigung aller Gegner und fügt ihnen allen " + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + " Schaden zu.")}},
                {"toxico", "Gifthammer", new TextoImagem[]{TextoImagem.texto("Ziehe das Visier auf eine gegnerische Einheit: fügt ihr " + com.games.herti.Baralho.buscarPorNome("toxico").efeito + " Schaden zu; die Spritzer fügen allen anderen gegnerischen Einheiten " + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + " Schaden zu.")}},
                {"belia_a", "Bienenstock", new TextoImagem[]{TextoImagem.texto("Bis zum Ende des Zuges: Immer wenn eine feindliche Einheit Schaden erleidet, sticht eine Biene sie und verursacht " + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + " Schaden.")}},
                {"belia_b", "Lebensblume", new TextoImagem[]{TextoImagem.texto("Bis zum Ende des Zuges erhält jede Heilung, die du bekommst, +" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito + ".")}},
                {"magia1", "Waldgeist", new TextoImagem[]{TextoImagem.texto("Fügt dem Minion " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " Schaden zu und heilt dich um " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + ".")}},
                {"magia2", "Waldschatten", new TextoImagem[]{TextoImagem.texto("Der Schatten greift 2-mal an, je " + com.games.herti.Baralho.buscarPorNome("magia2").efeito + " Schaden: zuerst den Minion, dann die gegnerische Einheit mit dem wenigsten Leben.")}},
                {"carta_magia3", "Wirbel", new TextoImagem[]{TextoImagem.texto("Fügt dem Ziel " + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + " Schaden zu und entfernt seine Aktionen.")}},
                {"carta_souzar_a", "Hammer", new TextoImagem[]{TextoImagem.texto("Fügt dem Ziel " + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + " Schaden zu und entfernt seinen Angriff.")}},
                {"carta_fantasma", "Phantom", new TextoImagem[]{TextoImagem.texto("Fügt dem Ziel " + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + " Schaden zu. Mit jedem Einsatz steigt der Schaden bis zum Ende der Partie um " + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + ".")}},
                {"carta_cetro_vampirico", "Vampirzepter", new TextoImagem[]{TextoImagem.texto("Fügt jedem Gegner " + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + " Schaden zu und heilt dich um den gesamten Schaden, der ihr Leben trifft.")}},
                {"livro", "Arkanes Buch", new TextoImagem[]{TextoImagem.texto("Ziehe das Visier auf eine gegnerische Einheit: entfernt ihre aktuelle Aktion und fügt " + com.games.herti.Baralho.buscarPorNome("livro").efeito + " Schaden zu.")}},
                {"centauro", "Belia", new TextoImagem[]{TextoImagem.texto("Verursacht 3 Schaden an einem Ziel")}},
                {"centauro_a", "Belia", new TextoImagem[]{TextoImagem.texto("Verdoppelt die nächste Fähigkeit. Letzte Ladung: Belia heilt 3")}},
                {"souzar_b", "Thor Skill", new TextoImagem[]{
                        TextoImagem.texto("Nimmt Thor Schaden: "),
                        TextoImagem.imagem(R.drawable.talento1),
                        TextoImagem.texto(" 5 Schaden am Gegnerhelden")
                }}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>(TextosEn.get());
        t.put(Textos.DECK_LIMPAR, "Leeren");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "Bestätigen?");
        t.put(Textos.DECK_LIMPO, "Deck geleert");
        t.put(Textos.GERAL_CONTINUAR, "Weiter");
        t.put(Textos.TUTORIAL_MANA_TITULO, "Mana");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "Die Zahl auf der Karte zeigt ihre Manakosten. Du hast %1$d Mana pro Zug, und es füllt sich im nächsten Zug wieder ganz auf.");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "Aktionen des Gegners");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "Die Symbole zeigen, was der Gegner tun wird. Das Schwert ist ein Angriff mit %1$d Schaden. Ein Schild bedeutet, dass er sich verteidigt und weniger Leben verliert.");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "Schild");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "Diese Karte gibt dir Verteidigung. Ziehe sie aufs Feld und lass los: Sie hält den Angriff des Gegners in diesem Zug auf.");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "Zug beenden");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "Dein Mana ist aufgebraucht. Tippe auf die Sanduhr, dann ist der Gegner dran.");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "Zielkarte");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "Ziehe die hervorgehobene Karte: Ein Pfeil erscheint. Lass den Pfeil über dem Gegner los, den du treffen willst.");
        t.put(Textos.TUTORIAL_AREA_TITULO, "Flächenschaden");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "Diese Karte hat keinen Pfeil: Sie trifft alle Gegner auf einmal. Ziehe sie aufs Feld und lass los.");
        t.put(Textos.TUTORIAL_FIM_TITULO, "Alles bereit!");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "Erscheint der Pfeil, wähle ein Ziel. Wenn nicht, lege die Karte aufs Feld. Achte immer auf die Aktionen des Gegners, bevor du dein Mana ausgibst.");
        t.put(Textos.TUTORIAL_PULAR, "Überspringen");
        t.put(Textos.GERAL_NOME, "Name");
        t.put(Textos.GERAL_PRECO, "Preis");
        t.put(Textos.GERAL_DESCRICAO, "Beschreibung");
        t.put(Textos.CONFIG_TUTORIAL, "Tutorial");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "Portugiesisch");
        t.put(Textos.CONFIG_IDIOMA_DE, "Deutsch");
        t.put(Textos.CONFIG_IDIOMA_EN, "Englisch");
        t.put(Textos.CONFIG_IDIOMA_ES, "Spanisch");
        t.put(Textos.CONFIG_IDIOMA_JA, "Japanisch");
        t.put(Textos.CONFIG_IDIOMA_KO, "Koreanisch");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "Vereinfachtes Chinesisch");
        t.put(Textos.CONFIG_IDIOMA_RU, "Russisch");
        t.put(Textos.CONFIG_IDIOMA_TR, "Türkisch");
        t.put(Textos.CONFIG_IDIOMA_ID, "Indonesisch");
        t.put(Textos.CONFIG_IDIOMA_TH, "Thailändisch");
        t.put(Textos.CONFIG_IDIOMA_HI, "Hindi");
        t.put(Textos.CONFIG_SAIR, "Abmelden");
        t.put(Textos.CONFIG_AUDIO_ON, "Audio: An");
        t.put(Textos.CONFIG_AUDIO_OFF, "Audio: Aus");
        t.put(Textos.CONFIG_COMO_JOGAR, "Spielanleitung");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "Im Draft musst du ein Deck zusammenstellen.\n\nHalte eine Karte gedrückt, um sie zu vergrößern und Details anzusehen.\n\nTippe auf die gewünschte Karte, um sie dem Deck hinzuzufügen.");
        t.put(Textos.CONFIG_SEM_LOGIN, "Nicht angemeldet");
        t.put(Textos.MENU_INICIO, "Menü");
        t.put(Textos.MENU_COLECAO, "Sammlung");
        t.put(Textos.MENU_CONFIG, "Einst.");
        t.put(Textos.HOME_JOGAR, "Spielen");
        t.put(Textos.HOME_FASE, "Stufe");
        t.put(Textos.HOME_SOBREVIVENCIA, "Überleben");
        t.put(Textos.HOME_GUARDIOES, "Wächter des Waldes");
        t.put(Textos.HOME_CAOS, "Chaoswald");
        t.put(Textos.HOME_ONDA, "Welle ");
        t.put(Textos.HOME_NIVEL, "Level ");
        t.put(Textos.HOME_CAIXA_CONTEM, "Dieses Paket kann enthalten");
        t.put(Textos.HOME_ABRIR, "Öffnen");
        t.put(Textos.HOME_FECHAR, "Schließen");
        t.put(Textos.HOME_XP_MAXIMO, "MAXIMUM");
        t.put(Textos.COMPRA_JA_COMPRADO, "Werbung wurde bereits entfernt.");
        t.put(Textos.COMPRA_REMOVE_OK, "Werbung erfolgreich entfernt.");
        t.put(Textos.COMPRA_HERO_OK, "Hero Card erfolgreich gekauft.");
        t.put(Textos.COMPRA_CANCELADA, "Kauf abgebrochen.");
        t.put(Textos.COMPRA_PENDENTE, "Kauf ausstehend.");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "Produkt ist derzeit nicht verfügbar.");
        t.put(Textos.ERRO_INESPERADO, "Ein unerwarteter Fehler ist aufgetreten.");
        t.put(Textos.LOJA_TITULO, "Shop");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "Nicht genug CP");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "Möchtest du diesen Gegenstand kaufen?");
        t.put(Textos.LOJA_COMPRAR, "KAUFEN");
        t.put(Textos.LOJA_CANCELAR, "Abbrechen");
        t.put(Textos.DECK_BARALHO, "Deck");
        t.put(Textos.DECK_COLECAO, "Sammlung");
        t.put(Textos.DECK_BLOQUEADAS, "Gesperrt");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "Du kannst keine Karten unterschiedlicher Typen tauschen");
        t.put(Textos.MAPA_BLOQUEADO, "Gesperrt");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "Level gesperrt");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "wähle ein Upgrade");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "wähle eine Karte");
        t.put(Textos.PARTIDA_LOJA, "Shop");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "Nicht genug Münzen");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "Keine Karte verfügbar");
        t.put(Textos.TURNO_SEU, "DEIN ZUG");
        t.put(Textos.TURNO_OPONENTE, "GEGNERZUG");
        t.put(Textos.RESULTADO_VITORIA, "Sieg");
        t.put(Textos.RESULTADO_DERROTA, "Niederlage");
        t.put(Textos.RESULTADO_EMPATE, "Unentschieden");
        return t;
    }
}
