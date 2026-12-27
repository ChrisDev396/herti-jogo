package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosRu {
    private static final Map<String, String> TEXTOS = criar();

    private TextosRu() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "Теневая коса", new TextoImagem[]{TextoImagem.texto("Наведите прицел на вражеского юнита: наносит " + com.games.herti.Baralho.buscarPorNome("kit").efeito + " урона, игнорируя защиту.")}},
                {"lufor_a", "Коготь Люфора", new TextoImagem[]{TextoImagem.texto("Наведите прицел на вражеского юнита: наносит " + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + " урона и отменяет его следующую атаку.")}},
                {"carta_luz", "Молот Света", new TextoImagem[]{TextoImagem.texto("Луч света поражает случайного вражеского юнита и снимает все его активные действия в этом ходу.")}},
                {"carta_gume_do_trovao", "Лезвие грома", new TextoImagem[]{TextoImagem.texto("Наносит каждому врагу " + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + " урона, умноженного на количество вражеских карт на поле.")}},
                {"carta_lua", "Луна", new TextoImagem[]{TextoImagem.texto("Наведите прицел на вражеского юнита: наносит " + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + " урона за каждую вашу единицу маны, считая до оплаты карты.")}},
                {"carta_solar", "Солнце", new TextoImagem[]{TextoImagem.texto("Плавит защиту всех врагов и наносит каждому из них " + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + " урона.")}},
                {"toxico", "Ядовитый молот", new TextoImagem[]{TextoImagem.texto("Наведите прицел на вражеского юнита: наносит ему " + com.games.herti.Baralho.buscarPorNome("toxico").efeito + " урона, а брызги наносят " + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + " урона всем остальным вражеским юнитам.")}},
                {"belia_a", "Улей", new TextoImagem[]{TextoImagem.texto("До конца хода: каждый раз, когда вражеский юнит получает урон, пчела жалит его и наносит " + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + " урона.")}},
                {"belia_b", "Цветок жизни", new TextoImagem[]{TextoImagem.texto("До конца хода каждое получаемое вами лечение усиливается на +" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito + ".")}},
                {"magia1", "Дух рощи", new TextoImagem[]{TextoImagem.texto("Наносит " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " урона миньону и восстанавливает вам " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " здоровья.")}},
                {"magia2", "Лесная тень", new TextoImagem[]{TextoImagem.texto("Тень атакует 2 раза по " + com.games.herti.Baralho.buscarPorNome("magia2").efeito + " урона: сначала миньона, затем вражеского бойца с наименьшим здоровьем.")}},
                {"carta_magia3", "Вихрь", new TextoImagem[]{TextoImagem.texto("Наносит цели " + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + " урона и снимает её действия.")}},
                {"carta_souzar_a", "Молот", new TextoImagem[]{TextoImagem.texto("Наносит цели " + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + " урона и снимает её атаку.")}},
                {"carta_fantasma", "Призрак", new TextoImagem[]{TextoImagem.texto("Наносит цели " + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + " урона. С каждым использованием урон растёт на " + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + " до конца матча.")}},
                {"carta_cetro_vampirico", "Вампирский скипетр", new TextoImagem[]{TextoImagem.texto("Наносит каждому врагу " + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + " урона и лечит вас на весь урон, нанесённый их здоровью.")}},
                {"livro", "Тайная книга", new TextoImagem[]{TextoImagem.texto("Наведите прицел на вражеского юнита: отменяет его текущее действие и наносит " + com.games.herti.Baralho.buscarPorNome("livro").efeito + " урона.")}},
                {"centauro", "Belia", new TextoImagem[]{TextoImagem.texto("Наносит 3 урона одной цели")}},
                {"centauro_a", "Belia", new TextoImagem[]{TextoImagem.texto("Удваивает след. способность. Последний заряд: Belia лечит 3")}},
                {"souzar_b", "Thor Skill", new TextoImagem[]{
                        TextoImagem.texto("Thor ранен: "),
                        TextoImagem.imagem(R.drawable.talento1),
                        TextoImagem.texto(" 5 урона герою врага")
                }}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>(TextosEn.get());
        t.put(Textos.DECK_LIMPAR, "Очистить");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "Подтвердить?");
        t.put(Textos.DECK_LIMPO, "Колода очищена");
        t.put(Textos.GERAL_CONTINUAR, "Продолжить");
        t.put(Textos.TUTORIAL_MANA_TITULO, "Мана");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "Число на карте — это её цена в мане. У вас %1$d маны на ход, и на следующем ходу она полностью восстанавливается.");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "Действия врага");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "Значки показывают, что сделает враг. Меч — это атака на %1$d урона. Щит значит, что враг защищается и теряет меньше здоровья.");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "Щит");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "Эта карта даёт защиту. Перетащите её на поле и отпустите: она сдержит атаку врага в этом ходу.");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "Завершить ход");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "Мана закончилась. Нажмите на песочные часы, чтобы передать ход врагу.");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "Карта с целью");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "Потяните выделенную карту: из неё выйдет стрелка. Отпустите стрелку над врагом, которого хотите ударить.");
        t.put(Textos.TUTORIAL_AREA_TITULO, "Урон по области");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "У этой карты нет стрелки: она бьёт всех врагов сразу. Перетащите её на поле и отпустите.");
        t.put(Textos.TUTORIAL_FIM_TITULO, "Всё готово!");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "Если появилась стрелка, выберите цель. Если нет, отпустите карту на поле. Всегда смотрите на действия врага, прежде чем тратить ману.");
        t.put(Textos.TUTORIAL_PULAR, "Пропустить");
        t.put(Textos.GERAL_NOME, "Имя");
        t.put(Textos.GERAL_PRECO, "Цена");
        t.put(Textos.GERAL_DESCRICAO, "Описание");
        t.put(Textos.CONFIG_TUTORIAL, "Обучение");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "Португальский");
        t.put(Textos.CONFIG_IDIOMA_DE, "Немецкий");
        t.put(Textos.CONFIG_IDIOMA_EN, "Английский");
        t.put(Textos.CONFIG_IDIOMA_ES, "Испанский");
        t.put(Textos.CONFIG_IDIOMA_JA, "Японский");
        t.put(Textos.CONFIG_IDIOMA_KO, "Корейский");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "Китайский упрощенный");
        t.put(Textos.CONFIG_IDIOMA_RU, "Русский");
        t.put(Textos.CONFIG_IDIOMA_TR, "Турецкий");
        t.put(Textos.CONFIG_IDIOMA_ID, "Индонезийский");
        t.put(Textos.CONFIG_IDIOMA_TH, "Тайский");
        t.put(Textos.CONFIG_IDIOMA_HI, "Хинди");
        t.put(Textos.CONFIG_SAIR, "Выйти");
        t.put(Textos.CONFIG_AUDIO_ON, "Звук: вкл");
        t.put(Textos.CONFIG_AUDIO_OFF, "Звук: выкл");
        t.put(Textos.CONFIG_COMO_JOGAR, "Как играть");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "В режиме Draft нужно собрать колоду.\n\nУдерживайте карту, чтобы увеличить ее и увидеть детали.\n\nНажмите нужную карту, чтобы добавить ее в колоду.");
        t.put(Textos.CONFIG_SEM_LOGIN, "Не вошли");
        t.put(Textos.MENU_INICIO, "Меню");
        t.put(Textos.MENU_COLECAO, "Коллекция");
        t.put(Textos.MENU_CONFIG, "Настр.");
        t.put(Textos.HOME_JOGAR, "Играть");
        t.put(Textos.HOME_FASE, "Этап");
        t.put(Textos.HOME_SOBREVIVENCIA, "Выживание");
        t.put(Textos.HOME_GUARDIOES, "Стражи леса");
        t.put(Textos.HOME_CAOS, "Лес хаоса");
        t.put(Textos.HOME_ONDA, "Волна ");
        t.put(Textos.HOME_NIVEL, "Уровень ");
        t.put(Textos.HOME_CAIXA_CONTEM, "Этот набор может содержать");
        t.put(Textos.HOME_ABRIR, "Открыть");
        t.put(Textos.HOME_FECHAR, "Закрыть");
        t.put(Textos.HOME_XP_MAXIMO, "МАКСИМУМ");
        t.put(Textos.COMPRA_JA_COMPRADO, "Реклама уже убрана.");
        t.put(Textos.COMPRA_REMOVE_OK, "Реклама успешно убрана.");
        t.put(Textos.COMPRA_HERO_OK, "Hero card успешно куплена.");
        t.put(Textos.COMPRA_CANCELADA, "Покупка отменена.");
        t.put(Textos.COMPRA_PENDENTE, "Покупка ожидает.");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "Товар сейчас недоступен.");
        t.put(Textos.ERRO_INESPERADO, "Произошла непредвиденная ошибка.");
        t.put(Textos.LOJA_TITULO, "Магазин");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "Недостаточно CP");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "Вы уверены, что хотите купить этот предмет?");
        t.put(Textos.LOJA_COMPRAR, "КУПИТЬ");
        t.put(Textos.LOJA_CANCELAR, "Отмена");
        t.put(Textos.DECK_BARALHO, "Колода");
        t.put(Textos.DECK_COLECAO, "Коллекция");
        t.put(Textos.DECK_BLOQUEADAS, "Закрыто");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "Нельзя менять карты разных типов");
        t.put(Textos.MAPA_BLOQUEADO, "Закрыто");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "Уровень закрыт");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "выберите улучшение");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "выберите карту");
        t.put(Textos.PARTIDA_LOJA, "Магазин");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "Недостаточно монет");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "Нет доступных карт");
        t.put(Textos.TURNO_SEU, "ВАШ ХОД");
        t.put(Textos.TURNO_OPONENTE, "ХОД ПРОТИВНИКА");
        t.put(Textos.RESULTADO_VITORIA, "Победа");
        t.put(Textos.RESULTADO_DERROTA, "Поражение");
        t.put(Textos.RESULTADO_EMPATE, "Ничья");
        return t;
    }
}
