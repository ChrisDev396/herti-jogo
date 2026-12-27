package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosTr {
    private static final Map<String, String> TEXTOS = criar();

    private TextosTr() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "Gölge Tırpanı", new TextoImagem[]{TextoImagem.texto("Nişangahı bir düşman birime sürükle: savunmayı yok sayarak " + com.games.herti.Baralho.buscarPorNome("kit").efeito + " hasar verir.")}},
                {"lufor_a", "Lufor'un Pençesi", new TextoImagem[]{TextoImagem.texto("Nişangahı bir düşman birime sürükle: " + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + " hasar verir ve sonraki saldırısını iptal eder.")}},
                {"carta_luz", "Işık Çekici", new TextoImagem[]{TextoImagem.texto("Bir ışık huzmesi rastgele bir düşman birime çarpar ve bu turdaki tüm aktif eylemlerini kaldırır.")}},
                {"carta_gume_do_trovao", "Gök Gürültüsü Kılıcı", new TextoImagem[]{TextoImagem.texto("Her düşmana " + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + " hasar verir; bu hasar sahadaki düşman kartlarının sayısıyla çarpılır.")}},
                {"carta_lua", "Ay", new TextoImagem[]{TextoImagem.texto("Nişangahı bir düşman birime sürükle: kartın bedeli ödenmeden önce sahip olduğun her mana için " + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + " hasar verir.")}},
                {"carta_solar", "Güneş", new TextoImagem[]{TextoImagem.texto("Tüm düşmanların savunmasını eritir ve hepsine " + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + " hasar verir.")}},
                {"toxico", "Zehirli Çekiç", new TextoImagem[]{TextoImagem.texto("Nişangahı bir düşman birime sürükle: ona " + com.games.herti.Baralho.buscarPorNome("toxico").efeito + " hasar verir; sıçrayan zehir diğer tüm düşman birimlere " + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + " hasar verir.")}},
                {"belia_a", "Arı Kovanı", new TextoImagem[]{TextoImagem.texto("Tur sonuna kadar, bir düşman birimi hasar aldığında bir arı onu sokarak " + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + " hasar verir.")}},
                {"belia_b", "Yaşam Çiçeği", new TextoImagem[]{TextoImagem.texto("Tur sonuna kadar aldığın her iyileştirme +" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito + " artar.")}},
                {"magia1", "Koru Ruhu", new TextoImagem[]{TextoImagem.texto("Miniona " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " hasar verir ve " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " canını iyileştirir.")}},
                {"magia2", "Orman Gölgesi", new TextoImagem[]{TextoImagem.texto("Gölge 2 kez saldırır, her biri " + com.games.herti.Baralho.buscarPorNome("magia2").efeito + " hasar: önce miniona, sonra canı en az olan düşman birime.")}},
                {"carta_magia3", "Girdap", new TextoImagem[]{TextoImagem.texto("Hedefe " + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + " hasar verir ve eylemlerini kaldırır.")}},
                {"carta_souzar_a", "Çekiç", new TextoImagem[]{TextoImagem.texto("Hedefe " + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + " hasar verir ve saldırısını kaldırır.")}},
                {"carta_fantasma", "Hayalet", new TextoImagem[]{TextoImagem.texto("Hedefe " + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + " hasar verir. Her kullanımda hasarı maç sonuna kadar " + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + " artar.")}},
                {"carta_cetro_vampirico", "Vampir Asası", new TextoImagem[]{TextoImagem.texto("Her düşmana " + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + " hasar verir ve canlarına verilen toplam hasar kadar seni iyileştirir.")}},
                {"livro", "Gizemli Kitap", new TextoImagem[]{TextoImagem.texto("Nişangahı bir düşman birime sürükle: mevcut eylemini kaldırır ve " + com.games.herti.Baralho.buscarPorNome("livro").efeito + " hasar verir.")}},
                {"centauro", "Belia", new TextoImagem[]{TextoImagem.texto("Bir hedefe 3 hasar verir")}},
                {"centauro_a", "Belia", new TextoImagem[]{TextoImagem.texto("Sonraki yetenek 2 kez çalışır. Son şarjda Belia 3 iyileşir")}},
                {"souzar_b", "Thor Skill", new TextoImagem[]{
                        TextoImagem.texto("Thor hasar alırsa "),
                        TextoImagem.imagem(R.drawable.talento1),
                        TextoImagem.texto(" düşman kahramana 5 hasar verir")
                }}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>(TextosEn.get());
        t.put(Textos.DECK_LIMPAR, "Temizle");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "Onayla?");
        t.put(Textos.DECK_LIMPO, "Deste temizlendi");
        t.put(Textos.GERAL_CONTINUAR, "Devam");
        t.put(Textos.TUTORIAL_MANA_TITULO, "Mana");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "Karttaki sayı, kartın mana bedelidir. Her tur %1$d manan olur ve sonraki tur tamamen yenilenir.");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "Düşmanın eylemleri");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "Simgeler düşmanın ne yapacağını gösterir. Kılıç, %1$d hasarlık bir saldırıdır. Kalkan, düşmanın savunduğu ve daha az can kaybedeceği anlamına gelir.");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "Kalkan");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "Bu kart sana savunma verir. Sahaya sürükle ve bırak: bu tur düşmanın saldırısını durdurur.");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "Turu bitir");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "Manan bitti. Sırayı düşmana vermek için kum saatine dokun.");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "Hedefli kart");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "Vurgulanan kartı sürükle: içinden bir ok çıkar. Oku vurmak istediğin düşmanın üzerinde bırak.");
        t.put(Textos.TUTORIAL_AREA_TITULO, "Alan hasarı");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "Bu kartın oku yok: tüm düşmanlara aynı anda vurur. Kartı sahaya sürükle ve bırak.");
        t.put(Textos.TUTORIAL_FIM_TITULO, "Her şey hazır!");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "Ok çıkarsa hedefi seç. Çıkmazsa kartı sahaya bırak. Mananı harcamadan önce düşmanın eylemlerine mutlaka bak.");
        t.put(Textos.TUTORIAL_PULAR, "Atla");
        t.put(Textos.GERAL_NOME, "Ad");
        t.put(Textos.GERAL_PRECO, "Fiyat");
        t.put(Textos.GERAL_DESCRICAO, "Açıklama");
        t.put(Textos.CONFIG_TUTORIAL, "Öğretici");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "Portekizce");
        t.put(Textos.CONFIG_IDIOMA_DE, "Almanca");
        t.put(Textos.CONFIG_IDIOMA_EN, "İngilizce");
        t.put(Textos.CONFIG_IDIOMA_ES, "İspanyolca");
        t.put(Textos.CONFIG_IDIOMA_JA, "Japonca");
        t.put(Textos.CONFIG_IDIOMA_KO, "Korece");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "Basitleştirilmiş Çince");
        t.put(Textos.CONFIG_IDIOMA_RU, "Rusça");
        t.put(Textos.CONFIG_IDIOMA_TR, "Türkçe");
        t.put(Textos.CONFIG_IDIOMA_ID, "Endonezce");
        t.put(Textos.CONFIG_IDIOMA_TH, "Tayca");
        t.put(Textos.CONFIG_IDIOMA_HI, "Hintçe");
        t.put(Textos.CONFIG_SAIR, "Çıkış yap");
        t.put(Textos.CONFIG_AUDIO_ON, "Ses: Açık");
        t.put(Textos.CONFIG_AUDIO_OFF, "Ses: Kapalı");
        t.put(Textos.CONFIG_COMO_JOGAR, "Nasıl oynanır");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "Draft modunda bir deste oluşturman gerekir.\n\nKartı büyütüp ayrıntılarını görmek için basılı tut.\n\nDesteye eklemek için istediğin karta dokun.");
        t.put(Textos.CONFIG_SEM_LOGIN, "Giriş yok");
        t.put(Textos.MENU_INICIO, "Menü");
        t.put(Textos.MENU_COLECAO, "Koleksiyon");
        t.put(Textos.MENU_CONFIG, "Ayarlar");
        t.put(Textos.HOME_JOGAR, "Oyna");
        t.put(Textos.HOME_FASE, "Bölüm");
        t.put(Textos.HOME_SOBREVIVENCIA, "Hayatta Kalma");
        t.put(Textos.HOME_GUARDIOES, "Orman Muhafızları");
        t.put(Textos.HOME_CAOS, "Kaos Ormanı");
        t.put(Textos.HOME_ONDA, "Dalga ");
        t.put(Textos.HOME_NIVEL, "Seviye ");
        t.put(Textos.HOME_CAIXA_CONTEM, "Bu paket şunları içerebilir");
        t.put(Textos.HOME_ABRIR, "Aç");
        t.put(Textos.HOME_FECHAR, "Kapat");
        t.put(Textos.HOME_XP_MAXIMO, "MAKSİMUM");
        t.put(Textos.COMPRA_JA_COMPRADO, "Reklamlar zaten kaldırılmış.");
        t.put(Textos.COMPRA_REMOVE_OK, "Reklamlar başarıyla kaldırıldı.");
        t.put(Textos.COMPRA_HERO_OK, "Hero card başarıyla satın alındı.");
        t.put(Textos.COMPRA_CANCELADA, "Satın alma iptal edildi.");
        t.put(Textos.COMPRA_PENDENTE, "Satın alma beklemede.");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "Ürün şu anda kullanılamıyor.");
        t.put(Textos.ERRO_INESPERADO, "Beklenmeyen bir hata oluştu.");
        t.put(Textos.LOJA_TITULO, "Mağaza");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "Yetersiz CP");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "Bu öğeyi satın almak istediğinden emin misin?");
        t.put(Textos.LOJA_COMPRAR, "SATIN AL");
        t.put(Textos.LOJA_CANCELAR, "İptal");
        t.put(Textos.DECK_BARALHO, "Deste");
        t.put(Textos.DECK_COLECAO, "Koleksiyon");
        t.put(Textos.DECK_BLOQUEADAS, "Kilitli");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "Farklı türdeki kartları değiştiremezsin");
        t.put(Textos.MAPA_BLOQUEADO, "Kilitli");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "Seviye kilitli");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "bir geliştirme seç");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "bir kart seç");
        t.put(Textos.PARTIDA_LOJA, "Mağaza");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "Yetersiz para");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "Kart yok");
        t.put(Textos.TURNO_SEU, "SENİN TURUN");
        t.put(Textos.TURNO_OPONENTE, "RAKİBİN TURU");
        t.put(Textos.RESULTADO_VITORIA, "Zafer");
        t.put(Textos.RESULTADO_DERROTA, "Yenilgi");
        t.put(Textos.RESULTADO_EMPATE, "Berabere");
        return t;
    }
}
