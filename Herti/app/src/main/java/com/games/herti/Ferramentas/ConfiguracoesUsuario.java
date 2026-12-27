package com.games.herti.Ferramentas;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConfiguracoesUsuario {
    public static boolean desativarSom = false;
    public static Idioma idioma = Idioma.EN;
    public static String caixaDoHeroiDb = "caixaDoHeroi";
    public static String caixaPrimariaDb = "caixaPrimaria";
    public static int valorRecompensa = 100;
    public static boolean possuiAnuncio = false;
    public static long pontos = 0;
    public static long posicao = 0;

    public static long cp = 0;
    public static String nome = "";
    public static String email = "Offline";
    public static List<String> borda = new ArrayList<>();
    public static List<String> cartas = new ArrayList<>();
    public static boolean semLogin = false;

    public static long caixaPrimaria = 0;
    public static long caixaDoHeroi = 0;

    public static FirebaseAuth auth;
    public static boolean internetDisponivel(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
        return activeNetwork != null && activeNetwork.isConnectedOrConnecting();
    }

    public static void salvarCP(long valor, String caixaDb, Runnable onComplete) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) return;

        String userId = user.getUid();
        DocumentReference userDoc = db.collection("users").document(userId);

        long novoCP = ConfiguracoesUsuario.cp + valor;

        Map<String, Object> updates = new HashMap<>();
        updates.put("cp", novoCP);

        if(caixaDb != null){
            long caixaAtual = caixaDb.equals("caixaPrimaria")
                    ? ConfiguracoesUsuario.caixaPrimaria
                    : ConfiguracoesUsuario.caixaDoHeroi;

            long novaCaixa = caixaAtual - 1;

            updates.put(caixaDb, novaCaixa);
        }

        userDoc.update(updates)
                .addOnSuccessListener(aVoid -> {

                    ConfiguracoesUsuario.cp = novoCP;

                    if (caixaDb != null) {
                        if (caixaDb.equals("caixaPrimaria")) {
                            ConfiguracoesUsuario.caixaPrimaria -= 1;
                        } else {
                            ConfiguracoesUsuario.caixaDoHeroi -= 1;
                        }
                    }

                    if (onComplete != null) {
                        onComplete.run();
                    }
                });
    }
    public static void comprarCaixa(String item, Runnable onComplete) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String userId = FirebaseAuth.getInstance().getUid();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || userId == null) {
            return;
        }

        DocumentReference userDoc = db.collection("users").document(userId);

        userDoc.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {

                long caixaAtual = documentSnapshot.getLong(item) != null ? documentSnapshot.getLong(item) : 0;
                long novaCaixa = caixaAtual + 1;

                Map<String, Object> updates = new HashMap<>();
                updates.put(item, novaCaixa);

                userDoc.update(updates).addOnSuccessListener(snapshot -> {

                    if (item.equals("caixaPrimaria")) {
                        ConfiguracoesUsuario.caixaPrimaria = novaCaixa;
                    } else {
                        ConfiguracoesUsuario.caixaDoHeroi = novaCaixa;
                    }

                    if (onComplete != null) {
                        onComplete.run();
                    }
                });
            }
        });
    }

    public static void abrirCaixa(String carta, String caixaNomeDb, Runnable onComplete) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String userId = FirebaseAuth.getInstance().getUid();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }

        DocumentReference userDoc = db.collection("users").document(userId);

        long caixaAtual = caixaNomeDb.equals("caixaPrimaria")
                ? ConfiguracoesUsuario.caixaPrimaria
                : ConfiguracoesUsuario.caixaDoHeroi;

        long novaCaixa = caixaAtual - 1;

        userDoc.update(
                "cartas", FieldValue.arrayUnion(carta),
                caixaNomeDb, novaCaixa
        ).addOnSuccessListener(snapshot -> {

            // atualiza memória local
            if (caixaNomeDb.equals("caixaPrimaria")) {
                ConfiguracoesUsuario.caixaPrimaria = novaCaixa;
            } else {
                ConfiguracoesUsuario.caixaDoHeroi = novaCaixa;
            }

            ConfiguracoesUsuario.cartas.add(carta);

            if (onComplete != null) {
                onComplete.run();
            }
        });
    }

    public static String setImageString() {
        return "";
    }

}
