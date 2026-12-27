package com.games.herti.Ferramentas;

import com.games.herti.R;

import java.util.HashMap;
import java.util.Map;

public class TextosId {
    private static final Map<String, String> TEXTOS = criar();

    private TextosId() {
    }

    public static Map<String, String> get() {
        return TEXTOS;
    }

    public static Object[][] cartas() {
        return new Object[][]{
                {"kit", "Sabit Bayangan", new TextoImagem[]{TextoImagem.texto("Seret bidikan ke unit musuh: memberi " + com.games.herti.Baralho.buscarPorNome("kit").efeito + " kerusakan, mengabaikan pertahanan.")}},
                {"lufor_a", "Cakar Lufor", new TextoImagem[]{TextoImagem.texto("Seret bidikan ke unit musuh: memberi " + com.games.herti.Baralho.buscarPorNome("lufor_a").efeito + " kerusakan dan membatalkan serangan berikutnya.")}},
                {"carta_luz", "Palu Cahaya", new TextoImagem[]{TextoImagem.texto("Sinar cahaya mengenai unit musuh acak dan menghapus semua aksi aktifnya pada giliran ini.")}},
                {"carta_gume_do_trovao", "Bilah Guntur", new TextoImagem[]{TextoImagem.texto("Memberi " + (com.games.herti.Baralho.buscarPorNome("carta_gume_do_trovao").efeito + Progresso.bonusEfeito("carta_gume_do_trovao")) + " kerusakan ke setiap musuh, dikalikan jumlah kartu musuh di arena.")}},
                {"carta_lua", "Bulan", new TextoImagem[]{TextoImagem.texto("Seret bidikan ke unit musuh: memberi " + (com.games.herti.Baralho.buscarPorNome("carta_lua").efeito + Progresso.bonusEfeito("carta_lua")) + " damage untuk setiap mana yang kamu miliki, dihitung sebelum membayar kartu.")}},
                {"carta_solar", "Surya", new TextoImagem[]{TextoImagem.texto("Melelehkan pertahanan semua musuh dan memberi " + (com.games.herti.Baralho.buscarPorNome("carta_solar").efeito + Progresso.bonusEfeito("carta_solar")) + " damage ke semuanya.")}},
                {"toxico", "Palu Beracun", new TextoImagem[]{TextoImagem.texto("Seret bidikan ke unit musuh: memberi " + com.games.herti.Baralho.buscarPorNome("toxico").efeito + " kerusakan; percikannya memberi " + (com.games.herti.Baralho.buscarPorNome("toxico").efeito / 2) + " kerusakan ke semua unit musuh lainnya.")}},
                {"belia_a", "Sarang Lebah", new TextoImagem[]{TextoImagem.texto("Hingga akhir giliran, setiap kali unit musuh menerima kerusakan, seekor lebah menyengatnya dan memberikan " + com.games.herti.Baralho.buscarPorNome("belia_a").efeito + " kerusakan.")}},
                {"belia_b", "Bunga Kehidupan", new TextoImagem[]{TextoImagem.texto("Hingga akhir giliran, setiap pemulihan yang kamu terima mendapat +" + com.games.herti.Baralho.buscarPorNome("belia_b").efeito + ".")}},
                {"magia1", "Roh Hutan", new TextoImagem[]{TextoImagem.texto("Memberi " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " damage ke minion dan memulihkan " + com.games.herti.Baralho.buscarPorNome("magia1").efeito + " nyawamu.")}},
                {"magia2", "Bayang Rimba", new TextoImagem[]{TextoImagem.texto("Bayangan menyerang 2 kali, masing-masing " + com.games.herti.Baralho.buscarPorNome("magia2").efeito + " damage: pertama minion, lalu unit musuh dengan nyawa paling sedikit.")}},
                {"carta_magia3", "Pusaran", new TextoImagem[]{TextoImagem.texto("Memberi " + (com.games.herti.Baralho.buscarPorNome("carta_magia3").efeito + Progresso.bonusEfeito("carta_magia3")) + " damage ke target dan hapus aksinya.")}},
                {"carta_souzar_a", "Palu", new TextoImagem[]{TextoImagem.texto("Memberi " + (com.games.herti.Baralho.buscarPorNome("carta_souzar_a").efeito + Progresso.bonusEfeito("carta_souzar_a")) + " damage ke target dan hapus serangannya.")}},
                {"carta_fantasma", "Hantu", new TextoImagem[]{TextoImagem.texto("Memberi " + (com.games.herti.Baralho.buscarPorNome("carta_fantasma").efeito + Progresso.bonusEfeito("carta_fantasma")) + " damage ke target. Setiap dipakai, damage naik " + com.games.herti.Baralho.danoExtraPorUso("carta_fantasma", Progresso.getNivel("carta_fantasma")) + " sampai akhir pertandingan.")}},
                {"carta_cetro_vampirico", "Tongkat Vampir", new TextoImagem[]{TextoImagem.texto("Memberi " + (com.games.herti.Baralho.buscarPorNome("carta_cetro_vampirico").efeito + Progresso.bonusEfeito("carta_cetro_vampirico")) + " damage ke setiap musuh dan memulihkanmu sebesar total damage yang mengenai nyawa mereka.")}},
                {"livro", "Buku Arkana", new TextoImagem[]{TextoImagem.texto("Seret bidikan ke unit musuh: hapus aksi saat ini dan beri " + com.games.herti.Baralho.buscarPorNome("livro").efeito + " kerusakan.")}},
                {"centauro", "Belia", new TextoImagem[]{TextoImagem.texto("Memberikan 3 damage ke satu target")}},
                {"centauro_a", "Belia", new TextoImagem[]{TextoImagem.texto("Gandakan skill berikutnya. Charge terakhir: Belia pulih 3")}},
                {"souzar_b", "Thor Skill", new TextoImagem[]{
                        TextoImagem.texto("Thor terkena damage: "),
                        TextoImagem.imagem(R.drawable.talento1),
                        TextoImagem.texto(" 5 damage ke hero musuh")
                }}
        };
    }

    private static Map<String, String> criar() {
        Map<String, String> t = new HashMap<>(TextosEn.get());
        t.put(Textos.DECK_LIMPAR, "Kosongkan");
        t.put(Textos.DECK_LIMPAR_CONFIRMAR, "Konfirmasi?");
        t.put(Textos.DECK_LIMPO, "Dek dikosongkan");
        t.put(Textos.GERAL_CONTINUAR, "Lanjut");
        t.put(Textos.TUTORIAL_MANA_TITULO, "Mana");
        t.put(Textos.TUTORIAL_MANA_TEXTO, "Angka pada kartu adalah biaya mananya. Kamu punya %1$d mana tiap giliran, dan mana terisi penuh lagi di giliran berikutnya.");
        t.put(Textos.TUTORIAL_ACOES_TITULO, "Aksi musuh");
        t.put(Textos.TUTORIAL_ACOES_TEXTO, "Ikon menunjukkan apa yang akan dilakukan musuh. Pedang berarti serangan sebesar %1$d kerusakan. Perisai berarti musuh bertahan dan kehilangan lebih sedikit nyawa.");
        t.put(Textos.TUTORIAL_ESCUDO_TITULO, "Perisai");
        t.put(Textos.TUTORIAL_ESCUDO_TEXTO, "Kartu ini memberimu pertahanan. Seret ke arena lalu lepaskan: kartu ini menahan serangan musuh di giliran ini.");
        t.put(Textos.TUTORIAL_TURNO_TITULO, "Akhiri giliran");
        t.put(Textos.TUTORIAL_TURNO_TEXTO, "Manamu habis. Ketuk jam pasir untuk memberi giliran kepada musuh.");
        t.put(Textos.TUTORIAL_ALVO_TITULO, "Kartu target");
        t.put(Textos.TUTORIAL_ALVO_TEXTO, "Seret kartu yang disorot: sebuah panah akan muncul. Lepaskan panah di atas musuh yang ingin kamu serang.");
        t.put(Textos.TUTORIAL_AREA_TITULO, "Kerusakan area");
        t.put(Textos.TUTORIAL_AREA_TEXTO, "Kartu ini tidak memakai panah: semua musuh terkena sekaligus. Seret ke arena lalu lepaskan.");
        t.put(Textos.TUTORIAL_FIM_TITULO, "Semua siap!");
        t.put(Textos.TUTORIAL_FIM_TEXTO, "Jika panah muncul, pilih targetnya. Jika tidak, lepaskan kartu di arena. Selalu lihat aksi musuh sebelum memakai mana.");
        t.put(Textos.TUTORIAL_PULAR, "Lewati");
        t.put(Textos.GERAL_NOME, "Nama");
        t.put(Textos.GERAL_PRECO, "Harga");
        t.put(Textos.GERAL_DESCRICAO, "Deskripsi");
        t.put(Textos.CONFIG_TUTORIAL, "Tutorial");
        t.put(Textos.CONFIG_IDIOMA_PT_BR, "Portugis");
        t.put(Textos.CONFIG_IDIOMA_DE, "Jerman");
        t.put(Textos.CONFIG_IDIOMA_EN, "Inggris");
        t.put(Textos.CONFIG_IDIOMA_ES, "Spanyol");
        t.put(Textos.CONFIG_IDIOMA_JA, "Jepang");
        t.put(Textos.CONFIG_IDIOMA_KO, "Korea");
        t.put(Textos.CONFIG_IDIOMA_ZH_CN, "Mandarin sederhana");
        t.put(Textos.CONFIG_IDIOMA_RU, "Rusia");
        t.put(Textos.CONFIG_IDIOMA_TR, "Turki");
        t.put(Textos.CONFIG_IDIOMA_ID, "Bahasa Indonesia");
        t.put(Textos.CONFIG_IDIOMA_TH, "Thailand");
        t.put(Textos.CONFIG_IDIOMA_HI, "Hindi");
        t.put(Textos.CONFIG_SAIR, "Keluar akun");
        t.put(Textos.CONFIG_AUDIO_ON, "Audio: Aktif");
        t.put(Textos.CONFIG_AUDIO_OFF, "Audio: Mati");
        t.put(Textos.CONFIG_COMO_JOGAR, "Cara bermain");
        t.put(Textos.CONFIG_TUTORIAL_DESC, "Di Draft, kamu perlu membuat deck.\n\nTekan dan tahan kartu untuk memperbesar dan melihat detailnya.\n\nKetuk kartu yang diinginkan untuk menambahkannya ke deck.");
        t.put(Textos.CONFIG_SEM_LOGIN, "Belum masuk");
        t.put(Textos.MENU_INICIO, "Menu");
        t.put(Textos.MENU_COLECAO, "Koleksi");
        t.put(Textos.MENU_CONFIG, "Setelan");
        t.put(Textos.HOME_JOGAR, "Main");
        t.put(Textos.HOME_FASE, "Level");
        t.put(Textos.HOME_SOBREVIVENCIA, "Bertahan");
        t.put(Textos.HOME_GUARDIOES, "Penjaga Hutan");
        t.put(Textos.HOME_CAOS, "Hutan Kekacauan");
        t.put(Textos.HOME_ONDA, "Gelombang ");
        t.put(Textos.HOME_NIVEL, "Level ");
        t.put(Textos.HOME_CAIXA_CONTEM, "Paket ini dapat berisi");
        t.put(Textos.HOME_ABRIR, "Buka");
        t.put(Textos.HOME_FECHAR, "Tutup");
        t.put(Textos.HOME_XP_MAXIMO, "MAKSIMUM");
        t.put(Textos.COMPRA_JA_COMPRADO, "Iklan sudah dihapus.");
        t.put(Textos.COMPRA_REMOVE_OK, "Iklan berhasil dihapus.");
        t.put(Textos.COMPRA_HERO_OK, "Hero card berhasil dibeli.");
        t.put(Textos.COMPRA_CANCELADA, "Pembelian dibatalkan.");
        t.put(Textos.COMPRA_PENDENTE, "Pembelian tertunda.");
        t.put(Textos.COMPRA_PRODUTO_INDISPONIVEL, "Produk tidak tersedia saat ini.");
        t.put(Textos.ERRO_INESPERADO, "Terjadi kesalahan tak terduga.");
        t.put(Textos.LOJA_TITULO, "Toko");
        t.put(Textos.LOJA_CP_INSUFICIENTE, "CP tidak cukup");
        t.put(Textos.LOJA_CONFIRMAR_COMPRA, "Yakin ingin membeli item ini?");
        t.put(Textos.LOJA_COMPRAR, "BELI");
        t.put(Textos.LOJA_CANCELAR, "Batal");
        t.put(Textos.DECK_BARALHO, "Deck");
        t.put(Textos.DECK_COLECAO, "Koleksi");
        t.put(Textos.DECK_BLOQUEADAS, "Terkunci");
        t.put(Textos.DECK_ERRO_TROCA_TIPO, "Kartu dengan tipe berbeda tidak bisa ditukar");
        t.put(Textos.MAPA_BLOQUEADO, "Terkunci");
        t.put(Textos.MAPA_NIVEL_BLOQUEADO, "Level terkunci");
        t.put(Textos.PARTIDA_ESCOLHA_MELHORIA, "pilih peningkatan");
        t.put(Textos.PARTIDA_ESCOLHA_CARTA, "pilih kartu");
        t.put(Textos.PARTIDA_LOJA, "Toko");
        t.put(Textos.PARTIDA_MOEDAS_INSUFICIENTES, "Koin tidak cukup");
        t.put(Textos.PARTIDA_NENHUMA_CARTA, "Tidak ada kartu tersedia");
        t.put(Textos.TURNO_SEU, "GILIRANMU");
        t.put(Textos.TURNO_OPONENTE, "GILIRAN LAWAN");
        t.put(Textos.RESULTADO_VITORIA, "Menang");
        t.put(Textos.RESULTADO_DERROTA, "Kalah");
        t.put(Textos.RESULTADO_EMPATE, "Seri");
        return t;
    }
}
