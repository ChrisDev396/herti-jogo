package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosZhCn {
    private static final Map<String, String> TEXTOS = criar();

    private TextosZhCn() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "暗影镰刀", new TextoImagem[]{TextoImagem.texto("将瞄准拖到一个敌方单位：无视防御，对其造成" + com.games.herti.Baralho.buscarPorNome("kit").efeito + "点伤害。")}},
                {"lufor_a", "卢弗之爪", new TextoImagem[]{TextoImagem.texto("将瞄准拖到一个敌方单位：造成" + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + "点伤害并取消其下一次攻击。")}},
                {"carta_luz", "光明之锤", new TextoImagem[]{TextoImagem.texto("一道光柱击中一个随机敌方单位，移除其本回合所有生效的行动。")}},
                {"carta_gume_do_trovao", "雷霆之刃", new TextoImagem[]{TextoImagem.texto("对每个敌人造成" + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + "点伤害，并乘以场上敌方卡牌的数量。")}},
                {"carta_lua", "月亮", new TextoImagem[]{TextoImagem.texto("将准星拖到一个敌方单位上：你每有1点法力（按支付卡牌费用前计算），造成" + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + "点伤害。")}},
                {"carta_solar", "太阳", new TextoImagem[]{TextoImagem.texto("熔化所有敌人的防御，并对其全体造成" + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + "点伤害。")}},
                {"toxico", "剧毒之锤", new TextoImagem[]{TextoImagem.texto("将准星拖到一个敌方单位上：对其造成" + com.games.herti.Baralho.buscarPorNome("toxico").efeito + "点伤害，飞溅的毒液对其他所有敌方单位造成" + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + "点伤害。")}},
                {"belia_a", "蜂巢", new TextoImagem[]{TextoImagem.texto("直到回合结束，每当敌方单位受到伤害时，一只蜜蜂会叮咬它，造成" + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + "点伤害。")}},
                {"belia_b", "生命之花", new TextoImagem[]{TextoImagem.texto("直到回合结束，你受到的每次治疗额外+" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito + "。")}},
                {"magia1", "林地之灵", new TextoImagem[]{TextoImagem.texto("对小兵造成" + com.games.herti.Baralho.buscarPorNome("magia1").efeito + "点伤害，并为你恢复" + com.games.herti.Baralho.buscarPorNome("magia1").efeito + "点生命。")}},
                {"magia2", "林间暗影", new TextoImagem[]{TextoImagem.texto("暗影攻击2次，每次造成" + com.games.herti.Baralho.buscarPorNome("magia2").efeito + "点伤害：先攻击小兵，再攻击生命最低的敌方单位。")}},
                {"carta_magia3", "漩涡", new TextoImagem[]{TextoImagem.texto("对目标造成" + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + "点伤害并移除其行动。")}},
                {"carta_souzar_a", "战锤", new TextoImagem[]{TextoImagem.texto("对目标造成" + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + "点伤害并移除其攻击。")}},
                {"carta_fantasma", "幽灵", new TextoImagem[]{TextoImagem.texto("对目标造成" + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + "点伤害。每次使用后，伤害提高" + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + "点，持续到本局结束。")}},
                {"carta_cetro_vampirico", "吸血权杖", new TextoImagem[]{TextoImagem.texto("对每个敌人造成" + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + "点伤害，并为你恢复等同于对其生命造成的总伤害的生命值。")}},
                {"livro", "奥术之书", new TextoImagem[]{TextoImagem.texto("将准星拖到一个敌方单位上：移除其当前行动并造成" + com.games.herti.Baralho.buscarPorNome("livro").efeito + "点伤害。")}},
                {"centauro", "Belia", new TextoImagem[]{TextoImagem.texto("对一个目标造成3点伤害")}},
                {"centauro_a", "Belia", new TextoImagem[]{TextoImagem.texto("使下一个技能效果额外触发1次。如果是最后一层充能，Belia恢复3点生命")}},
                {"souzar_b", "Thor Skill", new TextoImagem[]{
                        TextoImagem.texto("如果Thor受到伤害 "),
                        TextoImagem.imagem(R.drawable.talento1),
                        TextoImagem.texto(" 对敌方英雄造成5点伤害")
                }}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>(TextosEn.get());
        t.put(Textos.DECK_LIMPAR, "清空");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "确认？");
        t.put(Textos.DECK_LIMPO, "卡组已清空");
        t.put(Textos.GERAL_CONTINUAR, "继续");
        t.put(Textos.TUTORIAL_MANA_TITULO, "法力");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "卡牌上的数字是它的法力消耗。你每回合有 %1$d 点法力，下回合会全部恢复。");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "敌人的行动");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "图标显示敌人将要做什么。剑表示造成 %1$d 点伤害的攻击。盾表示敌人正在防御，损失的生命会减少。");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "护盾");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "这张卡牌提供防御。把它拖到战场上松开，可以挡住敌人本回合的攻击。");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "结束回合");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "你的法力用完了。点击沙漏，把回合交给敌人。");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "指定目标的卡牌");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "拖动高亮的卡牌，会出现一支箭头。在你想攻击的敌人身上松开。");
        t.put(Textos.TUTORIAL_AREA_TITULO, "范围伤害");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "这张卡牌没有箭头，会同时攻击所有敌人。把它拖到战场上松开即可。");
        t.put(Textos.TUTORIAL_FIM_TITULO, "准备就绪！");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "出现箭头时，选择目标；没有箭头时，把卡牌放到战场上。使用法力前，一定要先看敌人的行动。");
        t.put(Textos.TUTORIAL_PULAR, "跳过");
        t.put(Textos.GERAL_NOME, "名称");
        t.put(Textos.GERAL_PRECO, "价格");
        t.put(Textos.GERAL_DESCRICAO, "描述");
        t.put(Textos.CONFIG_TUTORIAL, "教程");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "葡萄牙语");
        t.put(Textos.CONFIG_IDIOMA_DE, "德语");
        t.put(Textos.CONFIG_IDIOMA_EN, "英语");
        t.put(Textos.CONFIG_IDIOMA_ES, "西班牙语");
        t.put(Textos.CONFIG_IDIOMA_JA, "日语");
        t.put(Textos.CONFIG_IDIOMA_KO, "韩语");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "简体中文");
        t.put(Textos.CONFIG_IDIOMA_RU, "俄语");
        t.put(Textos.CONFIG_IDIOMA_TR, "土耳其语");
        t.put(Textos.CONFIG_IDIOMA_ID, "印尼语");
        t.put(Textos.CONFIG_IDIOMA_TH, "泰语");
        t.put(Textos.CONFIG_IDIOMA_HI, "印地语");
        t.put(Textos.CONFIG_SAIR, "退出账号");
        t.put(Textos.CONFIG_AUDIO_ON, "音频：开");
        t.put(Textos.CONFIG_AUDIO_OFF, "音频：关");
        t.put(Textos.CONFIG_COMO_JOGAR, "玩法");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "在Draft中，你需要组建一套牌组。\n\n长按卡牌可放大并查看详情。\n\n点击想要的卡牌即可加入牌组。");
        t.put(Textos.CONFIG_SEM_LOGIN, "未登录");
        t.put(Textos.MENU_INICIO, "菜单");
        t.put(Textos.MENU_COLECAO, "收藏");
        t.put(Textos.MENU_CONFIG, "设置");
        t.put(Textos.HOME_JOGAR, "开始");
        t.put(Textos.HOME_FASE, "关卡");
        t.put(Textos.HOME_SOBREVIVENCIA, "生存");
        t.put(Textos.HOME_GUARDIOES, "森林守护者");
        t.put(Textos.HOME_CAOS, "混沌森林");
        t.put(Textos.HOME_ONDA, "波次 ");
        t.put(Textos.HOME_NIVEL, "等级 ");
        t.put(Textos.HOME_CAIXA_CONTEM, "此包可能包含");
        t.put(Textos.HOME_ABRIR, "打开");
        t.put(Textos.HOME_FECHAR, "关闭");
        t.put(Textos.HOME_XP_MAXIMO, "最高");
        t.put(Textos.COMPRA_JA_COMPRADO, "广告已移除。");
        t.put(Textos.COMPRA_REMOVE_OK, "广告移除成功。");
        t.put(Textos.COMPRA_HERO_OK, "Hero card购买成功。");
        t.put(Textos.COMPRA_CANCELADA, "购买已取消。");
        t.put(Textos.COMPRA_PENDENTE, "购买待处理。");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "商品暂时不可用。");
        t.put(Textos.ERRO_INESPERADO, "发生意外错误。");
        t.put(Textos.LOJA_TITULO, "商店");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "CP不足");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "确定要购买此物品吗？");
        t.put(Textos.LOJA_COMPRAR, "购买");
        t.put(Textos.LOJA_CANCELAR, "取消");
        t.put(Textos.DECK_BARALHO, "牌组");
        t.put(Textos.DECK_COLECAO, "收藏");
        t.put(Textos.DECK_BLOQUEADAS, "已锁定");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "不能交换不同类型的卡牌");
        t.put(Textos.MAPA_BLOQUEADO, "已锁定");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "关卡已锁定");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "选择强化");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "选择卡牌");
        t.put(Textos.PARTIDA_LOJA, "商店");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "金币不足");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "没有可用卡牌");
        t.put(Textos.TURNO_SEU, "你的回合");
        t.put(Textos.TURNO_OPONENTE, "对手回合");
        t.put(Textos.RESULTADO_VITORIA, "胜利");
        t.put(Textos.RESULTADO_DERROTA, "失败");
        t.put(Textos.RESULTADO_EMPATE, "平局");
        return t;
    }
}
