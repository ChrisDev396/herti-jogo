package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosTh {
    private static final Map<String, String> TEXTOS = criar();

    private TextosTh() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "เคียวเงา", new TextoImagem[]{TextoImagem.texto("ลากเป้าเล็งไปที่ยูนิตศัตรู: สร้างความเสียหาย " + com.games.herti.Baralho.buscarPorNome("kit").efeito + " โดยไม่สนการป้องกัน")}},
                {"lufor_a", "กรงเล็บลูฟอร์", new TextoImagem[]{TextoImagem.texto("ลากเป้าเล็งไปที่ยูนิตศัตรู: สร้างความเสียหาย " + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + " และยกเลิกการโจมตีครั้งถัดไป")}},
                {"carta_luz", "ค้อนแห่งแสง", new TextoImagem[]{TextoImagem.texto("ลำแสงพุ่งใส่ยูนิตศัตรูแบบสุ่มและลบการกระทำที่ทำงานอยู่ทั้งหมดของมันในเทิร์นนี้")}},
                {"carta_gume_do_trovao", "คมดาบสายฟ้า", new TextoImagem[]{TextoImagem.texto("สร้างความเสียหาย " + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + " ให้ศัตรูแต่ละตัว คูณด้วยจำนวนการ์ดศัตรูในสนาม")}},
                {"carta_lua", "จันทรา", new TextoImagem[]{TextoImagem.texto("ลากเป้าไปยังยูนิตศัตรู: สร้างความเสียหาย " + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + " ต่อมานาแต่ละหน่วยที่คุณมี โดยนับก่อนจ่ายค่าการ์ด")}},
                {"carta_solar", "สุริยะ", new TextoImagem[]{TextoImagem.texto("หลอมละลายการป้องกันของศัตรูทั้งหมด และสร้างความเสียหาย " + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + " ให้ศัตรูทุกตัว")}},
                {"toxico", "ค้อนพิษ", new TextoImagem[]{TextoImagem.texto("ลากเป้าไปยังยูนิตศัตรู: สร้างความเสียหาย " + com.games.herti.Baralho.buscarPorNome("toxico").efeito + " และพิษที่กระเซ็นสร้างความเสียหาย " + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + " แก่ยูนิตศัตรูอื่นทั้งหมด")}},
                {"belia_a", "รังผึ้ง", new TextoImagem[]{TextoImagem.texto("จนจบเทิร์น ทุกครั้งที่ยูนิตศัตรูได้รับความเสียหาย ผึ้งจะต่อยมันสร้างความเสียหาย " + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + "")}},
                {"belia_b", "ดอกไม้แห่งชีวิต", new TextoImagem[]{TextoImagem.texto("จนจบเทิร์น การฟื้นฟูทุกครั้งที่คุณได้รับจะเพิ่มขึ้น +" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito)}},
                {"magia1", "วิญญาณพงไพร", new TextoImagem[]{TextoImagem.texto("สร้างความเสียหาย " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " แก่มินเนียน และฟื้นฟูพลังชีวิตของคุณ " + com.games.herti.Baralho.buscarPorNome("magia1").efeito)}},
                {"magia2", "เงาแห่งป่า", new TextoImagem[]{TextoImagem.texto("เงาโจมตี 2 ครั้ง ครั้งละ " + com.games.herti.Baralho.buscarPorNome("magia2").efeito + ": ครั้งแรกที่มินเนียน จากนั้นที่ยูนิตศัตรูที่มีพลังชีวิตน้อยที่สุด")}},
                {"carta_magia3", "วังวน", new TextoImagem[]{TextoImagem.texto("สร้างความเสียหาย " + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + " แก่เป้าหมายและลบการกระทำทั้งหมด")}},
                {"carta_souzar_a", "ค้อน", new TextoImagem[]{TextoImagem.texto("สร้างความเสียหาย " + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + " แก่เป้าหมายและลบการโจมตีของมัน")}},
                {"carta_fantasma", "ภูตผี", new TextoImagem[]{TextoImagem.texto("สร้างความเสียหาย " + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + " แก่เป้าหมาย ทุกครั้งที่ใช้ ความเสียหายเพิ่มขึ้น " + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + " จนจบการแข่งขัน")}},
                {"carta_cetro_vampirico", "คทาแวมไพร์", new TextoImagem[]{TextoImagem.texto("สร้างความเสียหาย " + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + " ให้ศัตรูแต่ละตัว และฟื้นฟูคุณเท่ากับความเสียหายรวมที่โดนพลังชีวิตของพวกมัน")}},
                {"livro", "ตำราเวท", new TextoImagem[]{TextoImagem.texto("ลากเป้าไปยังยูนิตศัตรู: ลบการกระทำปัจจุบันของมันและสร้างความเสียหาย " + com.games.herti.Baralho.buscarPorNome("livro").efeito + "")}},
                {"centauro", "Belia", new TextoImagem[]{TextoImagem.texto("สร้างความเสียหาย 3 แก่เป้าหมายหนึ่งตัว")}},
                {"centauro_a", "Belia", new TextoImagem[]{TextoImagem.texto("ทำให้เอฟเฟกต์สกิลถัดไปทำงานเพิ่ม 1 ครั้ง หากเป็นชาร์จสุดท้าย Belia ฟื้นฟู 3")}},
                {"souzar_b", "Thor Skill", new TextoImagem[]{
                        TextoImagem.texto("ถ้า Thor ได้รับความเสียหาย "),
                        TextoImagem.imagem(R.drawable.talento1),
                        TextoImagem.texto(" สร้างความเสียหาย 5 แก่ฮีโร่ศัตรู")
                }}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>(TextosEn.get());
        t.put(Textos.DECK_LIMPAR, "ล้าง");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "ยืนยัน?");
        t.put(Textos.DECK_LIMPO, "ล้างเด็คแล้ว");
        t.put(Textos.GERAL_CONTINUAR, "ดำเนินต่อ");
        t.put(Textos.TUTORIAL_MANA_TITULO, "มานา");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "ตัวเลขบนการ์ดคือค่ามานาที่ใช้ คุณมีมานา %1$d ต่อตา และมานาจะเต็มอีกครั้งในตาถัดไป");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "การกระทำของศัตรู");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "ไอคอนบอกว่าศัตรูจะทำอะไร ดาบคือการโจมตี %1$d ความเสียหาย โล่หมายถึงศัตรูกำลังป้องกันและเสียพลังชีวิตน้อยลง");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "โล่");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "การ์ดนี้ให้พลังป้องกัน ลากไปที่สนามแล้วปล่อย การ์ดจะกันการโจมตีของศัตรูในตานี้");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "จบตา");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "มานาของคุณหมดแล้ว แตะนาฬิกาทรายเพื่อส่งตาให้ศัตรู");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "การ์ดเลือกเป้าหมาย");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "ลากการ์ดที่ไฮไลต์ แล้วลูกศรจะปรากฏ ปล่อยลูกศรบนศัตรูที่คุณต้องการโจมตี");
        t.put(Textos.TUTORIAL_AREA_TITULO, "ความเสียหายหมู่");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "การ์ดนี้ไม่มีลูกศร แต่โจมตีศัตรูทุกตัวพร้อมกัน ลากไปที่สนามแล้วปล่อย");
        t.put(Textos.TUTORIAL_FIM_TITULO, "พร้อมแล้ว!");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "ถ้าลูกศรปรากฏ ให้เลือกเป้าหมาย ถ้าไม่ปรากฏ ให้ปล่อยการ์ดลงบนสนาม ดูการกระทำของศัตรูก่อนใช้มานาเสมอ");
        t.put(Textos.TUTORIAL_PULAR, "ข้าม");
        t.put(Textos.GERAL_NOME, "ชื่อ");
        t.put(Textos.GERAL_PRECO, "ราคา");
        t.put(Textos.GERAL_DESCRICAO, "คำอธิบาย");
        t.put(Textos.CONFIG_TUTORIAL, "บทสอน");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "โปรตุเกส");
        t.put(Textos.CONFIG_IDIOMA_DE, "เยอรมัน");
        t.put(Textos.CONFIG_IDIOMA_EN, "อังกฤษ");
        t.put(Textos.CONFIG_IDIOMA_ES, "สเปน");
        t.put(Textos.CONFIG_IDIOMA_JA, "ญี่ปุ่น");
        t.put(Textos.CONFIG_IDIOMA_KO, "เกาหลี");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "จีนตัวย่อ");
        t.put(Textos.CONFIG_IDIOMA_RU, "รัสเซีย");
        t.put(Textos.CONFIG_IDIOMA_TR, "ตุรกี");
        t.put(Textos.CONFIG_IDIOMA_ID, "อินโดนีเซีย");
        t.put(Textos.CONFIG_IDIOMA_TH, "ไทย");
        t.put(Textos.CONFIG_IDIOMA_HI, "ฮินดี");
        t.put(Textos.CONFIG_SAIR, "ออกจากระบบ");
        t.put(Textos.CONFIG_AUDIO_ON, "เสียง: เปิด");
        t.put(Textos.CONFIG_AUDIO_OFF, "เสียง: ปิด");
        t.put(Textos.CONFIG_COMO_JOGAR, "วิธีเล่น");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "ใน Draft คุณต้องสร้างเด็ค\n\nกดการ์ดค้างเพื่อขยายและดูรายละเอียด\n\nแตะการ์ดที่ต้องการเพื่อเพิ่มลงเด็ค");
        t.put(Textos.CONFIG_SEM_LOGIN, "ยังไม่เข้าสู่ระบบ");
        t.put(Textos.MENU_INICIO, "เมนู");
        t.put(Textos.MENU_COLECAO, "คอลเลกชัน");
        t.put(Textos.MENU_CONFIG, "ตั้งค่า");
        t.put(Textos.HOME_JOGAR, "เล่น");
        t.put(Textos.HOME_FASE, "ด่าน");
        t.put(Textos.HOME_SOBREVIVENCIA, "เอาชีวิตรอด");
        t.put(Textos.HOME_GUARDIOES, "ผู้พิทักษ์ป่า");
        t.put(Textos.HOME_CAOS, "ป่าแห่งความโกลาหล");
        t.put(Textos.HOME_ONDA, "เวฟ ");
        t.put(Textos.HOME_NIVEL, "เลเวล ");
        t.put(Textos.HOME_CAIXA_CONTEM, "แพ็กนี้อาจมี");
        t.put(Textos.HOME_ABRIR, "เปิด");
        t.put(Textos.HOME_FECHAR, "ปิด");
        t.put(Textos.HOME_XP_MAXIMO, "สูงสุด");
        t.put(Textos.COMPRA_JA_COMPRADO, "ลบโฆษณาแล้ว");
        t.put(Textos.COMPRA_REMOVE_OK, "ลบโฆษณาสำเร็จ");
        t.put(Textos.COMPRA_HERO_OK, "ซื้อ Hero card สำเร็จ");
        t.put(Textos.COMPRA_CANCELADA, "ยกเลิกการซื้อแล้ว");
        t.put(Textos.COMPRA_PENDENTE, "การซื้อกำลังรอดำเนินการ");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "สินค้านี้ยังไม่พร้อมใช้งาน");
        t.put(Textos.ERRO_INESPERADO, "เกิดข้อผิดพลาดที่ไม่คาดคิด");
        t.put(Textos.LOJA_TITULO, "ร้านค้า");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "CP ไม่พอ");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "คุณแน่ใจหรือไม่ว่าต้องการซื้อไอเทมนี้?");
        t.put(Textos.LOJA_COMPRAR, "ซื้อ");
        t.put(Textos.LOJA_CANCELAR, "ยกเลิก");
        t.put(Textos.DECK_BARALHO, "เด็ค");
        t.put(Textos.DECK_COLECAO, "คอลเลกชัน");
        t.put(Textos.DECK_BLOQUEADAS, "ล็อก");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "ไม่สามารถสลับการ์ดคนละประเภทได้");
        t.put(Textos.MAPA_BLOQUEADO, "ล็อก");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "ด่านถูกล็อก");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "เลือกอัปเกรด");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "เลือกการ์ด");
        t.put(Textos.PARTIDA_LOJA, "ร้านค้า");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "เหรียญไม่พอ");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "ไม่มีการ์ดให้ใช้");
        t.put(Textos.TURNO_SEU, "ตาคุณ");
        t.put(Textos.TURNO_OPONENTE, "ตาของศัตรู");
        t.put(Textos.RESULTADO_VITORIA, "ชนะ");
        t.put(Textos.RESULTADO_DERROTA, "แพ้");
        t.put(Textos.RESULTADO_EMPATE, "เสมอ");
        return t;
    }
}
