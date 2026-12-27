package com.games.herti.Ferramentas;
import android.app.Activity;
import android.content.Context;

import com.games.herti.MenuActivity;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.initialization.InitializationStatus;
import com.google.android.gms.ads.initialization.OnInitializationCompleteListener;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

public class AdMobHelper {
    private static InterstitialAd interstitialAd;
    private static final long TEMPO_LOADING_SEM_AD_MS = 2_000L;
    private static final String TEST_INTERSTITIAL_AD_UNIT = "ca-app-pub-6786791460039462/4489210580";//"ca-app-pub-3940256099942544/1033173712"; // ID de teste intersticial
    /**
     * A inicialização do AdMob é pesada (carrega o WebView dos anúncios). Fora da thread principal
     * ela não trava a abertura do menu, como o próprio Google recomenda.
     */
    public static void initializeAdMob(Context context) {
        Context appContext = context.getApplicationContext();
        Thread thread = new Thread(() -> MobileAds.initialize(appContext, new OnInitializationCompleteListener() {
            @Override
            public void onInitializationComplete(InitializationStatus initializationStatus) {
            }
        }), "admob-init");
        thread.setDaemon(true);
        thread.start();
    }

    public static void loadInterstitialAd(MenuActivity activity) {
        if (GerenciadorRemoveAds.temRemoveAds(activity)) {
            return;
        }

        AdRequest adRequest = new AdRequest.Builder().build();
        activity.processandoRequests(true);

        InterstitialAd.load(activity, TEST_INTERSTITIAL_AD_UNIT, adRequest, new InterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(InterstitialAd ad) {
                interstitialAd = ad;
                activity.processandoRequests(false);
                AdMobHelper.showInterstitialAd(activity);
            }

            @Override
            public void onAdFailedToLoad(LoadAdError error) {
                mostrarLoadingSemAd(activity);
            }
        });
    }

    public static void mostrarLoadingSemAd(MenuActivity activity) {
        if (activity == null) {
            return;
        }

        if (GerenciadorRemoveAds.temRemoveAds(activity)) {
            return;
        }

        activity.processandoRequests(true);
        activity.loadingMenu.postDelayed(() -> activity.processandoRequests(false), TEMPO_LOADING_SEM_AD_MS);
    }

    public static void showInterstitialAd(Activity activity) {
        if (GerenciadorRemoveAds.temRemoveAds(activity)) {
            return;
        }

        if (interstitialAd != null) {
            interstitialAd.show(activity);
        }
    }

    // TODO anúncio premiado: trocar pelo bloco "premiado" criado no AdMob antes de publicar.
    private static final String REWARDED_AD_UNIT = "ca-app-pub-3940256099942544/5224354917"; // ID de teste do Google

    /**
     * Carrega e mostra um anúncio premiado. aoGanhar só roda se o jogador assistiu até ganhar a
     * recompensa, depois que o anúncio fecha. aoFalhar roda se não houver anúncio para mostrar.
     * Vale mesmo com "remover anúncios": é o jogador quem escolhe assistir.
     */
    public static void mostrarAnuncioPremiado(MenuActivity activity, Runnable aoGanhar, Runnable aoFalhar) {
        activity.processandoRequests(true);
        RewardedAd.load(activity, REWARDED_AD_UNIT, new AdRequest.Builder().build(), new RewardedAdLoadCallback() {
            @Override
            public void onAdLoaded(RewardedAd ad) {
                activity.processandoRequests(false);
                if (activity.isFinishing() || activity.isDestroyed()) return;
                boolean[] ganhou = {false};
                ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        if (ganhou[0]) aoGanhar.run();
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(AdError erro) {
                        aoFalhar.run();
                    }
                });
                ad.show(activity, item -> ganhou[0] = true);
            }

            @Override
            public void onAdFailedToLoad(LoadAdError error) {
                activity.processandoRequests(false);
                aoFalhar.run();
            }
        });
    }

}
