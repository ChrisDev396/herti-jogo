package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosKo {
    private static final Map<String, String> TEXTOS = criar();

    private TextosKo() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "그림자 낫", new TextoImagem[]{TextoImagem.texto("적 유닛에게 조준을 끌어다 놓으세요: 방어를 무시하고 " + com.games.herti.Baralho.buscarPorNome("kit").efeito + "의 피해를 줍니다.")}},
                {"lufor_a", "루포르의 발톱", new TextoImagem[]{TextoImagem.texto("적 유닛에게 조준을 끌어다 놓으세요: " + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + "의 피해를 주고 다음 공격을 취소합니다.")}},
                {"carta_luz", "빛의 망치", new TextoImagem[]{TextoImagem.texto("빛줄기가 무작위 적 유닛에 내리꽂혀 이번 턴 그 유닛의 모든 활성 행동을 제거합니다.")}},
                {"carta_gume_do_trovao", "천둥의 칼날", new TextoImagem[]{TextoImagem.texto("모든 적에게 각각 " + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + " 피해 × 전장에 있는 적 카드 수만큼 피해를 줍니다.")}},
                {"carta_lua", "달", new TextoImagem[]{TextoImagem.texto("적 유닛에 조준을 끌어다 놓으세요: 카드 비용을 내기 전 보유한 마나 1당 " + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + " 피해를 줍니다.")}},
                {"carta_solar", "태양", new TextoImagem[]{TextoImagem.texto("모든 적의 방어를 녹이고 모두에게 " + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + " 피해를 줍니다.")}},
                {"toxico", "맹독 망치", new TextoImagem[]{TextoImagem.texto("적 유닛에 조준을 끌어다 놓으세요: " + com.games.herti.Baralho.buscarPorNome("toxico").efeito + " 피해를 주고, 튄 독이 다른 모든 적 유닛에 " + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + " 피해를 줍니다.")}},
                {"belia_a", "벌집", new TextoImagem[]{TextoImagem.texto("턴이 끝날 때까지 적 유닛이 피해를 받을 때마다 벌이 쏘아 " + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + "의 피해를 줍니다.")}},
                {"belia_b", "생명의 꽃", new TextoImagem[]{TextoImagem.texto("턴이 끝날 때까지 받는 모든 회복량이 +" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito + " 증가합니다.")}},
                {"magia1", "숲의 정령", new TextoImagem[]{TextoImagem.texto("미니언에게 " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " 피해를 주고 체력을 " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " 회복합니다.")}},
                {"magia2", "숲의 그림자", new TextoImagem[]{TextoImagem.texto("그림자가 2번 공격해 각각 " + com.games.herti.Baralho.buscarPorNome("magia2").efeito + " 피해를 줍니다: 먼저 미니언, 그다음 체력이 가장 낮은 적 유닛.")}},
                {"carta_magia3", "소용돌이", new TextoImagem[]{TextoImagem.texto("대상에게 " + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + " 피해를 주고 모든 행동을 제거합니다.")}},
                {"carta_souzar_a", "망치", new TextoImagem[]{TextoImagem.texto("대상에게 " + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + " 피해를 주고 공격을 제거합니다.")}},
                {"carta_fantasma", "유령", new TextoImagem[]{TextoImagem.texto("대상에게 " + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + " 피해를 줍니다. 사용할 때마다 경기가 끝날 때까지 피해가 " + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + " 증가합니다.")}},
                {"carta_cetro_vampirico", "흡혈의 홀", new TextoImagem[]{TextoImagem.texto("모든 적에게 각각 " + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + " 피해를 주고, 적의 생명력에 준 총 피해만큼 나를 회복합니다.")}},
                {"livro", "비전의 책", new TextoImagem[]{TextoImagem.texto("적 유닛에 조준을 끌어다 놓으세요: 현재 행동을 제거하고 " + com.games.herti.Baralho.buscarPorNome("livro").efeito + " 피해를 줍니다.")}},
                {"centauro", "Belia", new TextoImagem[]{TextoImagem.texto("대상 하나에게 피해 3을 줍니다")}},
                {"centauro_a", "Belia", new TextoImagem[]{TextoImagem.texto("다음 능력 효과를 한 번 더 발동합니다. 마지막 충전이면 Belia가 3 회복합니다")}},
                {"souzar_b", "Thor Skill", new TextoImagem[]{
                        TextoImagem.texto("Thor가 피해를 받으면 "),
                        TextoImagem.imagem(R.drawable.talento1),
                        TextoImagem.texto(" 적 영웅에게 피해 5를 줍니다")
                }}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>(TextosEn.get());
        t.put(Textos.DECK_LIMPAR, "비우기");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "확인?");
        t.put(Textos.DECK_LIMPO, "덱을 비웠습니다");
        t.put(Textos.GERAL_CONTINUAR, "계속");
        t.put(Textos.TUTORIAL_MANA_TITULO, "마나");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "카드의 숫자는 마나 비용입니다. 턴마다 마나가 %1$d 있고, 다음 턴에 모두 회복됩니다.");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "적의 행동");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "아이콘은 적이 할 행동을 보여 줍니다. 검은 피해 %1$d의 공격입니다. 방패는 방어 중이라 체력이 덜 줄어든다는 뜻입니다.");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "방패");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "이 카드는 방어를 줍니다. 필드로 끌어다 놓으면 이번 턴 적의 공격을 막아 줍니다.");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "턴 넘기기");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "마나를 모두 썼습니다. 모래시계를 눌러 적에게 턴을 넘기세요.");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "대상 지정 카드");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "빛나는 카드를 끌면 화살표가 나옵니다. 공격할 적 위에서 손을 떼세요.");
        t.put(Textos.TUTORIAL_AREA_TITULO, "광역 피해");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "이 카드는 화살표가 없습니다. 모든 적을 한 번에 공격합니다. 필드로 끌어다 놓으세요.");
        t.put(Textos.TUTORIAL_FIM_TITULO, "준비 완료!");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "화살표가 나오면 대상을 고르세요. 나오지 않으면 카드를 필드에 놓으세요. 마나를 쓰기 전에 항상 적의 행동을 확인하세요.");
        t.put(Textos.TUTORIAL_PULAR, "건너뛰기");
        t.put(Textos.GERAL_NOME, "이름");
        t.put(Textos.GERAL_PRECO, "가격");
        t.put(Textos.GERAL_DESCRICAO, "설명");
        t.put(Textos.CONFIG_TUTORIAL, "튜토리얼");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "포르투갈어");
        t.put(Textos.CONFIG_IDIOMA_DE, "독일어");
        t.put(Textos.CONFIG_IDIOMA_EN, "영어");
        t.put(Textos.CONFIG_IDIOMA_ES, "스페인어");
        t.put(Textos.CONFIG_IDIOMA_JA, "일본어");
        t.put(Textos.CONFIG_IDIOMA_KO, "한국어");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "중국어 간체");
        t.put(Textos.CONFIG_IDIOMA_RU, "러시아어");
        t.put(Textos.CONFIG_IDIOMA_TR, "터키어");
        t.put(Textos.CONFIG_IDIOMA_ID, "인도네시아어");
        t.put(Textos.CONFIG_IDIOMA_TH, "태국어");
        t.put(Textos.CONFIG_IDIOMA_HI, "힌디어");
        t.put(Textos.CONFIG_SAIR, "로그아웃");
        t.put(Textos.CONFIG_AUDIO_ON, "오디오: 켬");
        t.put(Textos.CONFIG_AUDIO_OFF, "오디오: 끔");
        t.put(Textos.CONFIG_COMO_JOGAR, "게임 방법");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "Draft에서는 덱을 만들어야 합니다.\n\n카드를 길게 눌러 확대하고 세부 정보를 확인하세요.\n\n원하는 카드를 눌러 덱에 추가하세요.");
        t.put(Textos.CONFIG_SEM_LOGIN, "로그인 안 됨");
        t.put(Textos.MENU_INICIO, "메뉴");
        t.put(Textos.MENU_COLECAO, "컬렉션");
        t.put(Textos.MENU_CONFIG, "설정");
        t.put(Textos.HOME_JOGAR, "플레이");
        t.put(Textos.HOME_FASE, "스테이지");
        t.put(Textos.HOME_SOBREVIVENCIA, "생존");
        t.put(Textos.HOME_GUARDIOES, "숲의 수호자");
        t.put(Textos.HOME_CAOS, "혼돈의 숲");
        t.put(Textos.HOME_ONDA, "웨이브 ");
        t.put(Textos.HOME_NIVEL, "레벨 ");
        t.put(Textos.HOME_CAIXA_CONTEM, "이 팩에는 다음이 포함될 수 있습니다");
        t.put(Textos.HOME_ABRIR, "열기");
        t.put(Textos.HOME_FECHAR, "닫기");
        t.put(Textos.HOME_XP_MAXIMO, "최대");
        t.put(Textos.COMPRA_JA_COMPRADO, "광고가 이미 제거되었습니다.");
        t.put(Textos.COMPRA_REMOVE_OK, "광고가 성공적으로 제거되었습니다.");
        t.put(Textos.COMPRA_HERO_OK, "Hero card 구매 완료.");
        t.put(Textos.COMPRA_CANCELADA, "구매가 취소되었습니다.");
        t.put(Textos.COMPRA_PENDENTE, "구매 대기 중.");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "현재 상품을 사용할 수 없습니다.");
        t.put(Textos.ERRO_INESPERADO, "예기치 못한 오류가 발생했습니다.");
        t.put(Textos.LOJA_TITULO, "상점");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "CP 부족");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "이 아이템을 구매하시겠습니까?");
        t.put(Textos.LOJA_COMPRAR, "구매");
        t.put(Textos.LOJA_CANCELAR, "취소");
        t.put(Textos.DECK_BARALHO, "덱");
        t.put(Textos.DECK_COLECAO, "컬렉션");
        t.put(Textos.DECK_BLOQUEADAS, "잠김");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "서로 다른 타입의 카드는 교체할 수 없습니다");
        t.put(Textos.MAPA_BLOQUEADO, "잠김");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "레벨 잠김");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "강화 선택");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "카드 선택");
        t.put(Textos.PARTIDA_LOJA, "상점");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "코인 부족");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "사용 가능한 카드 없음");
        t.put(Textos.TURNO_SEU, "내 턴");
        t.put(Textos.TURNO_OPONENTE, "상대 턴");
        t.put(Textos.RESULTADO_VITORIA, "승리");
        t.put(Textos.RESULTADO_DERROTA, "패배");
        t.put(Textos.RESULTADO_EMPATE, "무승부");
        return t;
    }
}
