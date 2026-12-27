package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosHi {
    private static final Map<String, String> TEXTOS = criar();

    private TextosHi() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "छाया हंसिया", new TextoImagem[]{TextoImagem.texto("निशाना किसी दुश्मन यूनिट पर खींचें: रक्षा को अनदेखा करते हुए " + com.games.herti.Baralho.buscarPorNome("kit").efeito + " क्षति देता है।")}},
                {"lufor_a", "लुफोर का पंजा", new TextoImagem[]{TextoImagem.texto("निशाना किसी दुश्मन यूनिट पर खींचें: " + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + " क्षति देता है और उसका अगला हमला रद्द करता है।")}},
                {"carta_luz", "प्रकाश का हथौड़ा", new TextoImagem[]{TextoImagem.texto("प्रकाश की किरण एक यादृच्छिक दुश्मन इकाई पर गिरती है और इस बारी उसकी सभी सक्रिय क्रियाएँ हटा देती है।")}},
                {"carta_gume_do_trovao", "वज्र धार", new TextoImagem[]{TextoImagem.texto("हर दुश्मन को " + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + " नुकसान देता है, जो मैदान में मौजूद दुश्मन कार्डों की संख्या से गुणा होता है।")}},
                {"carta_lua", "चंद्रमा", new TextoImagem[]{TextoImagem.texto("निशाना किसी दुश्मन इकाई पर खींचें: कार्ड की कीमत चुकाने से पहले आपके पास मौजूद हर माना के लिए " + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + " क्षति देता है।")}},
                {"carta_solar", "सूर्य", new TextoImagem[]{TextoImagem.texto("सभी दुश्मनों की रक्षा पिघला देता है और उन सभी को " + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + " क्षति देता है।")}},
                {"toxico", "ज़हरीला हथौड़ा", new TextoImagem[]{TextoImagem.texto("निशाना किसी दुश्मन इकाई पर खींचें: उसे " + com.games.herti.Baralho.buscarPorNome("toxico").efeito + " नुकसान देता है; छींटे बाकी सभी दुश्मन इकाइयों को " + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + " नुकसान देते हैं।")}},
                {"belia_a", "मधुमक्खी का छत्ता", new TextoImagem[]{TextoImagem.texto("टर्न के अंत तक, जब भी किसी दुश्मन यूनिट को नुकसान होता है, एक मधुमक्खी उसे डंक मारकर " + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + " नुकसान करती है।")}},
                {"belia_b", "जीवन पुष्प", new TextoImagem[]{TextoImagem.texto("टर्न के अंत तक, आपको मिलने वाले हर उपचार में +" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito + " जुड़ता है।")}},
                {"magia1", "उपवन आत्मा", new TextoImagem[]{TextoImagem.texto("मिनियन को " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " क्षति देता है और आपका " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " जीवन ठीक करता है।")}},
                {"magia2", "वन छाया", new TextoImagem[]{TextoImagem.texto("छाया 2 बार हमला करती है, हर बार " + com.games.herti.Baralho.buscarPorNome("magia2").efeito + " क्षति: पहले मिनियन पर, फिर सबसे कम जीवन वाली दुश्मन इकाई पर।")}},
                {"carta_magia3", "भंवर", new TextoImagem[]{TextoImagem.texto("लक्ष्य को " + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + " क्षति देता है और उसकी सभी क्रियाएँ हटाता है।")}},
                {"carta_souzar_a", "हथौड़ा", new TextoImagem[]{TextoImagem.texto("लक्ष्य को " + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + " क्षति देता है और उसका हमला हटाता है।")}},
                {"carta_fantasma", "प्रेत", new TextoImagem[]{TextoImagem.texto("लक्ष्य को " + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + " क्षति देता है। हर इस्तेमाल पर मैच के अंत तक क्षति " + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + " बढ़ती है।")}},
                {"carta_cetro_vampirico", "पिशाची राजदंड", new TextoImagem[]{TextoImagem.texto("हर दुश्मन को " + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + " क्षति देता है और उनके जीवन को हुई कुल क्षति जितना आपको ठीक करता है।")}},
                {"livro", "रहस्यमय पुस्तक", new TextoImagem[]{TextoImagem.texto("निशाना किसी दुश्मन इकाई पर खींचें: उसकी मौजूदा क्रिया हटाता है और " + com.games.herti.Baralho.buscarPorNome("livro").efeito + " नुकसान देता है।")}},
                {"centauro", "Belia", new TextoImagem[]{TextoImagem.texto("एक लक्ष्य को 3 क्षति देता है")}},
                {"centauro_a", "Belia", new TextoImagem[]{TextoImagem.texto("अगली क्षमता दो बार चलती है। आखिरी चार्ज पर Belia 3 ठीक करती है")}},
                {"souzar_b", "Thor Skill", new TextoImagem[]{
                        TextoImagem.texto("अगर Thor क्षति लेता है "),
                        TextoImagem.imagem(R.drawable.talento1),
                        TextoImagem.texto(" दुश्मन हीरो को 5 क्षति देता है")
                }}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>(TextosEn.get());
        t.put(Textos.DECK_LIMPAR, "खाली करें");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "पुष्टि करें?");
        t.put(Textos.DECK_LIMPO, "डेक खाली किया गया");
        t.put(Textos.GERAL_CONTINUAR, "जारी रखें");
        t.put(Textos.TUTORIAL_MANA_TITULO, "माना");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "कार्ड पर लिखी संख्या उसका माना खर्च है। हर बारी में आपके पास %1$d माना होता है, और अगली बारी में यह पूरा भर जाता है।");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "दुश्मन की चालें");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "आइकन बताते हैं कि दुश्मन क्या करेगा। तलवार का मतलब %1$d क्षति वाला हमला है। ढाल का मतलब है कि वह बचाव कर रहा है और उसकी सेहत कम घटेगी।");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "ढाल");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "यह कार्ड आपको रक्षा देता है। इसे मैदान पर खींचकर छोड़ें: यह इस बारी में दुश्मन का हमला रोकता है।");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "बारी खत्म करें");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "आपका माना खत्म हो गया। दुश्मन को बारी देने के लिए रेतघड़ी पर टैप करें।");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "लक्ष्य कार्ड");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "चमकते कार्ड को खींचें: उसमें से एक तीर निकलेगा। जिस दुश्मन पर वार करना है, तीर को उसी पर छोड़ें।");
        t.put(Textos.TUTORIAL_AREA_TITULO, "क्षेत्र क्षति");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "इस कार्ड में तीर नहीं है: यह सभी दुश्मनों पर एक साथ वार करता है। इसे मैदान पर खींचकर छोड़ दें।");
        t.put(Textos.TUTORIAL_FIM_TITULO, "सब तैयार!");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "तीर दिखे तो लक्ष्य चुनें। न दिखे तो कार्ड को मैदान पर छोड़ दें। माना खर्च करने से पहले हमेशा दुश्मन की चालें देखें।");
        t.put(Textos.TUTORIAL_PULAR, "छोड़ें");
        t.put(Textos.GERAL_NOME, "नाम");
        t.put(Textos.GERAL_PRECO, "कीमत");
        t.put(Textos.GERAL_DESCRICAO, "विवरण");
        t.put(Textos.CONFIG_TUTORIAL, "ट्यूटोरियल");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "पुर्तगाली");
        t.put(Textos.CONFIG_IDIOMA_DE, "जर्मन");
        t.put(Textos.CONFIG_IDIOMA_EN, "अंग्रेजी");
        t.put(Textos.CONFIG_IDIOMA_ES, "स्पेनिश");
        t.put(Textos.CONFIG_IDIOMA_JA, "जापानी");
        t.put(Textos.CONFIG_IDIOMA_KO, "कोरियाई");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "सरलीकृत चीनी");
        t.put(Textos.CONFIG_IDIOMA_RU, "रूसी");
        t.put(Textos.CONFIG_IDIOMA_TR, "तुर्की");
        t.put(Textos.CONFIG_IDIOMA_ID, "इंडोनेशियाई");
        t.put(Textos.CONFIG_IDIOMA_TH, "थाई");
        t.put(Textos.CONFIG_IDIOMA_HI, "हिन्दी");
        t.put(Textos.CONFIG_SAIR, "साइन आउट");
        t.put(Textos.CONFIG_AUDIO_ON, "ऑडियो: चालू");
        t.put(Textos.CONFIG_AUDIO_OFF, "ऑडियो: बंद");
        t.put(Textos.CONFIG_COMO_JOGAR, "कैसे खेलें");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "Draft में आपको एक डेक बनाना होता है।\n\nकार्ड को बड़ा करने और विवरण देखने के लिए उसे दबाकर रखें।\n\nडेक में जोड़ने के लिए इच्छित कार्ड पर टैप करें।");
        t.put(Textos.CONFIG_SEM_LOGIN, "लॉग इन नहीं");
        t.put(Textos.MENU_INICIO, "मेनू");
        t.put(Textos.MENU_COLECAO, "संग्रह");
        t.put(Textos.MENU_CONFIG, "सेटिंग");
        t.put(Textos.HOME_JOGAR, "खेलें");
        t.put(Textos.HOME_FASE, "चरण");
        t.put(Textos.HOME_SOBREVIVENCIA, "सर्वाइवल");
        t.put(Textos.HOME_GUARDIOES, "वन संरक्षक");
        t.put(Textos.HOME_CAOS, "अराजक वन");
        t.put(Textos.HOME_ONDA, "लहर ");
        t.put(Textos.HOME_NIVEL, "स्तर ");
        t.put(Textos.HOME_CAIXA_CONTEM, "इस पैक में हो सकता है");
        t.put(Textos.HOME_ABRIR, "खोलें");
        t.put(Textos.HOME_FECHAR, "बंद करें");
        t.put(Textos.HOME_XP_MAXIMO, "अधिकतम");
        t.put(Textos.COMPRA_JA_COMPRADO, "विज्ञापन पहले ही हटे हैं।");
        t.put(Textos.COMPRA_REMOVE_OK, "विज्ञापन सफलतापूर्वक हटे।");
        t.put(Textos.COMPRA_HERO_OK, "Hero card सफलतापूर्वक खरीदा गया।");
        t.put(Textos.COMPRA_CANCELADA, "खरीद रद्द हुई।");
        t.put(Textos.COMPRA_PENDENTE, "खरीद लंबित है।");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "उत्पाद अभी उपलब्ध नहीं है।");
        t.put(Textos.ERRO_INESPERADO, "एक अनपेक्षित त्रुटि हुई।");
        t.put(Textos.LOJA_TITULO, "दुकान");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "CP पर्याप्त नहीं");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "क्या आप यह आइटम खरीदना चाहते हैं?");
        t.put(Textos.LOJA_COMPRAR, "खरीदें");
        t.put(Textos.LOJA_CANCELAR, "रद्द करें");
        t.put(Textos.DECK_BARALHO, "डेक");
        t.put(Textos.DECK_COLECAO, "संग्रह");
        t.put(Textos.DECK_BLOQUEADAS, "लॉक");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "अलग प्रकार के कार्ड बदले नहीं जा सकते");
        t.put(Textos.MAPA_BLOQUEADO, "लॉक");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "स्तर लॉक है");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "अपग्रेड चुनें");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "कार्ड चुनें");
        t.put(Textos.PARTIDA_LOJA, "दुकान");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "सिक्के पर्याप्त नहीं");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "कोई कार्ड उपलब्ध नहीं");
        t.put(Textos.TURNO_SEU, "आपकी बारी");
        t.put(Textos.TURNO_OPONENTE, "प्रतिद्वंद्वी की बारी");
        t.put(Textos.RESULTADO_VITORIA, "जीत");
        t.put(Textos.RESULTADO_DERROTA, "हार");
        t.put(Textos.RESULTADO_EMPATE, "ड्रॉ");
        return t;
    }
}
