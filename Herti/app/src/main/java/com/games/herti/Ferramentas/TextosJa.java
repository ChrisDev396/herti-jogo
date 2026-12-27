package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosJa {
    private static final Map<String, String> TEXTOS = criar();

    private TextosJa() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "影の大鎌", new TextoImagem[]{TextoImagem.texto("敵ユニットに照準をドラッグ：防御を無視して" + com.games.herti.Baralho.buscarPorNome("kit").efeito + "ダメージを与える。")}},
                {"lufor_a", "ルフォーの爪", new TextoImagem[]{TextoImagem.texto("敵ユニットに照準をドラッグ：" + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + "ダメージを与え、次の攻撃を無効にする。")}},
                {"carta_luz", "光のハンマー", new TextoImagem[]{TextoImagem.texto("光の柱がランダムな敵ユニットに落ち、このターンのそのユニットの有効なアクションをすべて消す。")}},
                {"carta_gume_do_trovao", "雷鳴の刃", new TextoImagem[]{TextoImagem.texto("すべての敵に" + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + "ダメージ×場にいる敵カードの枚数分のダメージを与える。")}},
                {"carta_lua", "月", new TextoImagem[]{TextoImagem.texto("敵ユニットに照準をドラッグ：カードのコストを払う前に持っているマナ1つにつき" + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + "ダメージを与える。")}},
                {"carta_solar", "太陽", new TextoImagem[]{TextoImagem.texto("すべての敵の防御を溶かし、全員に" + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + "ダメージを与える。")}},
                {"toxico", "毒のハンマー", new TextoImagem[]{TextoImagem.texto("敵ユニットに照準をドラッグ：" + com.games.herti.Baralho.buscarPorNome("toxico").efeito + "ダメージを与え、飛び散った毒が他のすべての敵ユニットに" + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + "ダメージを与える。")}},
                {"belia_a", "蜂の巣", new TextoImagem[]{TextoImagem.texto("ターン終了まで、敵ユニットがダメージを受けるたびに、ハチが刺して" + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + "ダメージを与える。")}},
                {"belia_b", "命の花", new TextoImagem[]{TextoImagem.texto("ターン終了まで、受ける回復がすべて+" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito + "される。")}},
                {"magia1", "森の精霊", new TextoImagem[]{TextoImagem.texto("ミニオンに" + com.games.herti.Baralho.buscarPorNome("magia1").efeito + "ダメージを与え、自分の体力を" + com.games.herti.Baralho.buscarPorNome("magia1").efeito + "回復する。")}},
                {"magia2", "森の影", new TextoImagem[]{TextoImagem.texto("影が2回攻撃し、それぞれ" + com.games.herti.Baralho.buscarPorNome("magia2").efeito + "ダメージ：まずミニオン、次に体力が最も少ない敵ユニット。")}},
                {"carta_magia3", "渦", new TextoImagem[]{TextoImagem.texto("対象に" + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + "ダメージを与え、全行動を消す。")}},
                {"carta_souzar_a", "ハンマー", new TextoImagem[]{TextoImagem.texto("対象に" + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + "ダメージを与え、攻撃を消す。")}},
                {"carta_fantasma", "ファントム", new TextoImagem[]{TextoImagem.texto("対象に" + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + "ダメージ。使うたびに、試合終了までダメージが" + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + "上がる。")}},
                {"carta_cetro_vampirico", "吸血の王笏", new TextoImagem[]{TextoImagem.texto("すべての敵にそれぞれ" + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + "ダメージを与え、敵のライフに与えた合計ダメージ分あなたを回復する。")}},
                {"livro", "秘術の書", new TextoImagem[]{TextoImagem.texto("敵ユニットに照準をドラッグ：現在の行動を取り消し、" + com.games.herti.Baralho.buscarPorNome("livro").efeito + "ダメージを与える。")}},
                {"centauro", "Belia", new TextoImagem[]{TextoImagem.texto("対象1体に3ダメージを与える")}},
                {"centauro_a", "Belia", new TextoImagem[]{TextoImagem.texto("次のスキルを2回発動する。最後のチャージならBeliaが3回復する")}},
                {"souzar_b", "Thor Skill", new TextoImagem[]{
                        TextoImagem.texto("Thorがダメージを受けると -éíaéé-"),
                        TextoImagem.imagem(R.drawable.talento1),
                        TextoImagem.texto(" 敵ヒーローに5ダメージを与える")
                }}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>(TextosEn.get());
        t.put(Textos.DECK_LIMPAR, "クリア");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "確認？");
        t.put(Textos.DECK_LIMPO, "デッキをクリアしました");
        t.put(Textos.GERAL_CONTINUAR, "続ける");
        t.put(Textos.TUTORIAL_MANA_TITULO, "マナ");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "カードの数字は消費マナです。マナは毎ターン%1$dあり、次のターンに全回復します。");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "敵の行動");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "アイコンは敵の次の行動を示します。剣は%1$dダメージの攻撃です。盾は防御中で、受けるダメージが減ります。");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "盾");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "このカードは防御を得ます。フィールドへドラッグして離すと、このターンの敵の攻撃を防ぎます。");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "ターンを終える");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "マナがなくなりました。砂時計をタップして敵にターンを渡しましょう。");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "対象を選ぶカード");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "光っているカードをドラッグすると矢印が出ます。攻撃したい敵の上で指を離しましょう。");
        t.put(Textos.TUTORIAL_AREA_TITULO, "全体ダメージ");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "このカードに矢印はありません。すべての敵を一度に攻撃します。フィールドへドラッグして離しましょう。");
        t.put(Textos.TUTORIAL_FIM_TITULO, "準備完了！");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "矢印が出たら対象を選びます。出なければカードをフィールドで離します。マナを使う前に、必ず敵の行動を確認しましょう。");
        t.put(Textos.TUTORIAL_PULAR, "スキップ");
        t.put(Textos.GERAL_NOME, "名前");
        t.put(Textos.GERAL_PRECO, "価格");
        t.put(Textos.GERAL_DESCRICAO, "説明");
        t.put(Textos.CONFIG_TUTORIAL, "チュートリアル");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "ポルトガル語");
        t.put(Textos.CONFIG_IDIOMA_DE, "ドイツ語");
        t.put(Textos.CONFIG_IDIOMA_EN, "英語");
        t.put(Textos.CONFIG_IDIOMA_ES, "スペイン語");
        t.put(Textos.CONFIG_IDIOMA_JA, "日本語");
        t.put(Textos.CONFIG_IDIOMA_KO, "韓国語");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "簡体字中国語");
        t.put(Textos.CONFIG_IDIOMA_RU, "ロシア語");
        t.put(Textos.CONFIG_IDIOMA_TR, "トルコ語");
        t.put(Textos.CONFIG_IDIOMA_ID, "インドネシア語");
        t.put(Textos.CONFIG_IDIOMA_TH, "タイ語");
        t.put(Textos.CONFIG_IDIOMA_HI, "ヒンディー語");
        t.put(Textos.CONFIG_SAIR, "サインアウト");
        t.put(Textos.CONFIG_AUDIO_ON, "音声: オン");
        t.put(Textos.CONFIG_AUDIO_OFF, "音声: オフ");
        t.put(Textos.CONFIG_COMO_JOGAR, "遊び方");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "Draftではデッキを作る必要があります。\n\nカードを長押しすると拡大して詳細を確認できます。\n\n追加したいカードをタップしてデッキに入れます。");
        t.put(Textos.CONFIG_SEM_LOGIN, "未ログイン");
        t.put(Textos.MENU_INICIO, "メニュー");
        t.put(Textos.MENU_COLECAO, "コレクション");
        t.put(Textos.MENU_CONFIG, "設定");
        t.put(Textos.HOME_JOGAR, "プレイ");
        t.put(Textos.HOME_FASE, "ステージ");
        t.put(Textos.HOME_SOBREVIVENCIA, "サバイバル");
        t.put(Textos.HOME_GUARDIOES, "森の守護者");
        t.put(Textos.HOME_CAOS, "混沌の森");
        t.put(Textos.HOME_ONDA, "ウェーブ ");
        t.put(Textos.HOME_NIVEL, "レベル ");
        t.put(Textos.HOME_CAIXA_CONTEM, "このパックに含まれる可能性");
        t.put(Textos.HOME_ABRIR, "開く");
        t.put(Textos.HOME_FECHAR, "閉じる");
        t.put(Textos.HOME_XP_MAXIMO, "最大");
        t.put(Textos.COMPRA_JA_COMPRADO, "広告はすでに削除されています。");
        t.put(Textos.COMPRA_REMOVE_OK, "広告を削除しました。");
        t.put(Textos.COMPRA_HERO_OK, "Hero cardを購入しました。");
        t.put(Textos.COMPRA_CANCELADA, "購入がキャンセルされました。");
        t.put(Textos.COMPRA_PENDENTE, "購入は保留中です。");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "現在この商品は利用できません。");
        t.put(Textos.ERRO_INESPERADO, "予期しないエラーが発生しました。");
        t.put(Textos.LOJA_TITULO, "ショップ");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "CPが足りません");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "このアイテムを購入しますか?");
        t.put(Textos.LOJA_COMPRAR, "購入");
        t.put(Textos.LOJA_CANCELAR, "キャンセル");
        t.put(Textos.DECK_BARALHO, "デッキ");
        t.put(Textos.DECK_COLECAO, "コレクション");
        t.put(Textos.DECK_BLOQUEADAS, "ロック中");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "種類の違うカードは交換できません");
        t.put(Textos.MAPA_BLOQUEADO, "ロック中");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "レベルはロック中");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "強化を選択");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "カードを選択");
        t.put(Textos.PARTIDA_LOJA, "ショップ");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "コインが足りません");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "利用できるカードがありません");
        t.put(Textos.TURNO_SEU, "あなたのターン");
        t.put(Textos.TURNO_OPONENTE, "相手のターン");
        t.put(Textos.RESULTADO_VITORIA, "勝利");
        t.put(Textos.RESULTADO_DERROTA, "敗北");
        t.put(Textos.RESULTADO_EMPATE, "引き分け");
        return t;
    }
}
