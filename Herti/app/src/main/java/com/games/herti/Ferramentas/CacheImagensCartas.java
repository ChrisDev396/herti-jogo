package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Artes das cartas decodificadas no tamanho original e guardadas em memória.
 *
 * As artes ficam em res/drawable (densidade base). Carregadas pelo caminho padrão, o Android
 * as amplia ~2,6x num celular xxhdpi (465x677 vira ~1220x1777), o que deixava cada carta lenta
 * para abrir e chegou a travar o menu na abertura. Aqui elas são lidas sem essa ampliação
 * (o ImageView já estica para o tamanho da carta) e reaproveitadas entre telas.
 */
public final class CacheImagensCartas {

    private static final LruCache<Integer, Bitmap> CACHE = new LruCache<Integer, Bitmap>(tamanhoCacheKb()) {
        @Override
        protected int sizeOf(Integer chave, Bitmap bitmap) {
            return Math.max(1, bitmap.getAllocationByteCount() / 1024);
        }
    };

    /** Uma thread só para decodificar fora da thread principal (menu). */
    private static final ExecutorService DECODIFICADOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "cache-imagens-cartas");
        thread.setDaemon(true);
        thread.setPriority(Thread.NORM_PRIORITY - 1);
        return thread;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private CacheImagensCartas() {
    }

    /** Mesmo recurso que Tipo.imagemCarta usa para a arte da carta. */
    public static int resIdCarta(Context context, String nomeCarta) {
        if (context == null || nomeCarta == null || nomeCarta.trim().isEmpty()) {
            return 0;
        }
        String nome = nomeCarta.trim().toLowerCase() + ConfiguracoesUsuario.setImageString();
        // Arte própria das cartas: drawable "carta_<nome>"; sem ela, usa o drawable com o nome da
        // carta (unidades, minions e cartas cujo nome já começa com "carta_").
        int resId = nome.startsWith("carta_") ? 0
                : context.getResources().getIdentifier("carta_" + nome, "drawable", context.getPackageName());
        if (resId == 0) {
            resId = context.getResources().getIdentifier(nome, "drawable", context.getPackageName());
        }
        return resId;
    }

    public static boolean emCache(int resId) {
        if (resId == 0) {
            return true;
        }
        Bitmap bitmap = CACHE.get(resId);
        return bitmap != null && !bitmap.isRecycled();
    }

    /** Decodifica as artes que faltam numa thread separada e depois chama aoTerminar na principal. */
    public static void preCarregar(Context context, List<Integer> resIds, Runnable aoTerminar) {
        Context app = context.getApplicationContext();
        List<Integer> faltando = new ArrayList<>();
        for (Integer id : resIds) {
            if (id != null && !emCache(id)) faltando.add(id);
        }
        if (faltando.isEmpty()) {
            if (aoTerminar != null) aoTerminar.run();
            return;
        }
        DECODIFICADOR.execute(() -> {
            for (Integer id : faltando) {
                get(app, id);
            }
            if (aoTerminar != null) MAIN.post(aoTerminar);
        });
    }

    /** Como aplicar(), mas sem decodificar na thread principal: a arte entra quando estiver pronta. */
    public static void aplicarAsync(ImageView imageView, int resId) {
        if (imageView == null) {
            return;
        }
        if (emCache(resId)) {
            aplicar(imageView, resId);
            return;
        }
        imageView.setTag(com.games.herti.R.id.tag_arte_pendente, resId);
        List<Integer> ids = new ArrayList<>();
        ids.add(resId);
        preCarregar(imageView.getContext(), ids, () -> {
            Object pendente = imageView.getTag(com.games.herti.R.id.tag_arte_pendente);
            if (pendente instanceof Integer && (Integer) pendente == resId) {
                aplicar(imageView, resId);
            }
        });
    }

    private static int tamanhoCacheKb() {
        // Até 1/6 da memória do app (~25 artes por 100 MB).
        return (int) Math.max(8 * 1024, (Runtime.getRuntime().maxMemory() / 1024) / 6);
    }

    public static Bitmap get(Context context, int resId) {
        if (context == null || resId == 0) {
            return null;
        }
        Bitmap bitmap = CACHE.get(resId);
        if (bitmap != null && !bitmap.isRecycled()) {
            return bitmap;
        }
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inScaled = false;
        try {
            bitmap = BitmapFactory.decodeResource(context.getResources(), resId, opcoes);
        } catch (RuntimeException | OutOfMemoryError e) {
            bitmap = null;
        }
        if (bitmap != null) {
            CACHE.put(resId, bitmap);
        }
        return bitmap;
    }

    /** Coloca a arte na ImageView; se não der para decodificar, cai no caminho padrão. */
    public static void aplicar(ImageView imageView, int resId) {
        if (imageView == null) {
            return;
        }
        if (resId == 0) {
            imageView.setImageDrawable(null);
            return;
        }
        Bitmap bitmap = get(imageView.getContext(), resId);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        } else {
            imageView.setImageResource(resId);
        }
    }
}
