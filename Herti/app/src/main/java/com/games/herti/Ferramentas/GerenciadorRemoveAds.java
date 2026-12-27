package com.games.herti.Ferramentas;

import android.app.Activity;
import android.content.Context;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GerenciadorRemoveAds {
    public static final String PRODUTO_REMOVE_ADS = "remove_ads";
    public static final String PRODUTO_HERO_CARD = "hero_card";

    private static BillingClient billingClient;
    private static ProductDetails produtoRemoveAds;
    private static final Map<String, ProductDetails> produtos = new HashMap<>();
    private static boolean conectando;
    private static final List<Runnable> acoesAoConectar = new ArrayList<>();
    private static final List<Runnable> acoesFalhaConexao = new ArrayList<>();
    private static Callback callbackCompra;

    public interface Callback {
        void aoFinalizar(boolean sucesso, String mensagem);
    }

    public interface PrecoCallback {
        void aoCarregar(String precoFormatado);
    }

    public static void inicializar(Context context) {
        if (context == null) {
            return;
        }

        ConfiguracoesUsuario.possuiAnuncio = temRemoveAds(context);
        conectar(context.getApplicationContext(), null, null);
    }

    public static boolean temRemoveAds(Context context) {
        if (context == null) {
            return ConfiguracoesUsuario.possuiAnuncio;
        }

        boolean removeAdsLocal = SharedPrefUtil.loadBoolean(context, SharedPrefUtil.PREF_REMOVE_ADS, false);
        return removeAdsLocal || ConfiguracoesUsuario.possuiAnuncio;
    }

    public static String getPrecoFormatado(Context context) {
        return SharedPrefUtil.loadString(context, SharedPrefUtil.PREF_REMOVE_ADS_PRECO, "");
    }

    public static String getPrecoFormatado(Context context, String produtoId) {
        if (PRODUTO_REMOVE_ADS.equals(produtoId)) {
            return getPrecoFormatado(context);
        }

        ProductDetails produto = produtos.get(produtoId);
        if (produto == null || produto.getOneTimePurchaseOfferDetails() == null) {
            return "";
        }

        return produto.getOneTimePurchaseOfferDetails().getFormattedPrice();
    }

    public static void consultarPreco(Context context, PrecoCallback callback) {
        consultarPreco(context, PRODUTO_REMOVE_ADS, callback);
    }

    public static void consultarPreco(Context context, String produtoId, PrecoCallback callback) {
        if (context == null) {
            notificarPreco(callback, "");
            return;
        }

        conectar(
                context.getApplicationContext(),
                () -> {
                    QueryProductDetailsParams.Product produto = QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(produtoId)
                            .setProductType(BillingClient.ProductType.INAPP)
                            .build();

                    QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                            .setProductList(Collections.singletonList(produto))
                            .build();

                    billingClient.queryProductDetailsAsync(params, (billingResult, productDetailsList) -> {
                        if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK
                                && productDetailsList != null
                                && !productDetailsList.isEmpty()) {
                            ProductDetails produtoCarregado = productDetailsList.get(0);
                            if (PRODUTO_REMOVE_ADS.equals(produtoId)) {
                                produtoRemoveAds = produtoCarregado;
                            }
                            produtos.put(produtoId, produtoCarregado);
                            String preco = "";

                            ProductDetails.OneTimePurchaseOfferDetails oferta = produtoCarregado.getOneTimePurchaseOfferDetails();
                            if (oferta != null) {
                                preco = oferta.getFormattedPrice();
                                if (PRODUTO_REMOVE_ADS.equals(produtoId)) {
                                    SharedPrefUtil.saveString(context, SharedPrefUtil.PREF_REMOVE_ADS_PRECO, preco);
                                }
                            }

                            notificarPreco(callback, preco);
                            return;
                        }

                        notificarPreco(callback, getPrecoFormatado(context, produtoId));
                    });
                },
                () -> notificarPreco(callback, getPrecoFormatado(context, produtoId))
        );
    }

    public static void verificarCompraAtiva(Context context, Callback callback) {
        if (context == null) {
            notificar(callback, false, "Contexto indisponível");
            return;
        }

        conectar(
                context.getApplicationContext(),
                () -> {
                    QueryPurchasesParams params = QueryPurchasesParams.newBuilder()
                            .setProductType(BillingClient.ProductType.INAPP)
                            .build();

                    billingClient.queryPurchasesAsync(params, (billingResult, purchases) -> {
                        if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK) {
                            notificar(callback, false, mensagemErro());
                            return;
                        }

                        boolean encontrouRemoveAds = false;
                        boolean encontrouHeroCard = false;

                        if (purchases != null) {
                            for (Purchase purchase : purchases) {
                                if (purchase.getPurchaseState() != Purchase.PurchaseState.PURCHASED) {
                                    continue;
                                }

                                boolean compraRemoveAds = purchase.getProducts().contains(PRODUTO_REMOVE_ADS);
                                boolean compraHeroCard = purchase.getProducts().contains(PRODUTO_HERO_CARD);
                                if (!compraRemoveAds && !compraHeroCard) {
                                    continue;
                                }

                                encontrouRemoveAds = encontrouRemoveAds || compraRemoveAds;
                                encontrouHeroCard = encontrouHeroCard || compraHeroCard;
                                aplicarCompraConcluida(context, purchase);
                                confirmarCompraSeNecessario(context, purchase, null);
                            }
                        }

                        salvarRemoveAds(context, encontrouRemoveAds, false);
                        salvarHeroCard(context, encontrouHeroCard);
                        notificar(callback, encontrouRemoveAds || encontrouHeroCard, "");
                    });
                },
                () -> notificar(callback, false, mensagemErro())
        );
    }

    private static void confirmarCompraSeNecessario(Context context, Purchase purchase, Callback callback) {
        if (purchase == null || purchase.isAcknowledged()) {
            if (callback != null) {
                notificar(callback, true, mensagemCompraOk(purchase));
            }
            return;
        }

        AcknowledgePurchaseParams params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.getPurchaseToken())
                .build();

        billingClient.acknowledgePurchase(params, billingResult -> {
            if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                aplicarCompraConcluida(context, purchase);
                notificar(callback, true, mensagemCompraOk(purchase));
                return;
            }

            notificar(callback, false, mensagemErro());
        });
    }

    private static void consultarProdutoParaCompra(Activity activity, Callback callback) {
        if (produtoRemoveAds != null) {
            abrirFluxoCompra(activity, callback);
            return;
        }

        consultarPreco(activity, preco -> {
            if (produtoRemoveAds == null) {
                notificar(callback, false, mensagemProdutoIndisponivel());
                return;
            }

            abrirFluxoCompra(activity, callback);
        });
    }

    private static void consultarProdutoParaCompra(Activity activity, String produtoId, Callback callback) {
        ProductDetails produto = produtos.get(produtoId);
        if (produto != null) {
            abrirFluxoCompra(activity, produto, callback);
            return;
        }

        QueryProductDetailsParams.Product produtoConsulta = QueryProductDetailsParams.Product.newBuilder()
                .setProductId(produtoId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build();

        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(Collections.singletonList(produtoConsulta))
                .build();

        billingClient.queryProductDetailsAsync(params, (billingResult, productDetailsList) -> {
            if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK
                    || productDetailsList == null
                    || productDetailsList.isEmpty()) {
                notificar(callback, false, mensagemProdutoIndisponivel());
                return;
            }

            ProductDetails produtoCarregado = productDetailsList.get(0);
            produtos.put(produtoId, produtoCarregado);
            abrirFluxoCompra(activity, produtoCarregado, callback);
        });
    }

    private static void abrirFluxoCompra(Activity activity, Callback callback) {
        abrirFluxoCompra(activity, produtoRemoveAds, callback);
    }

    private static void abrirFluxoCompra(Activity activity, ProductDetails produto, Callback callback) {
        if (produto == null) {
            notificar(callback, false, mensagemProdutoIndisponivel());
            return;
        }

        BillingFlowParams.ProductDetailsParams detalhesCompra =
                BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(produto)
                        .build();

        BillingFlowParams flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(detalhesCompra))
                .build();

        BillingResult billingResult = billingClient.launchBillingFlow(activity, flowParams);
        if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK) {
            notificar(callback, false, mensagemErro());
        }
    }

    private static void conectar(Context context, Runnable aoConectar) {
        conectar(context, aoConectar, null);
    }

    private static void conectar(Context context, Runnable aoConectar, Runnable aoFalhar) {
        if (billingClient != null && billingClient.isReady()) {
            if (aoConectar != null) {
                aoConectar.run();
            }
            return;
        }

        if (aoConectar != null) {
            acoesAoConectar.add(aoConectar);
        }
        if (aoFalhar != null) {
            acoesFalhaConexao.add(aoFalhar);
        }

        if (conectando) {
            return;
        }

        conectando = true;
        billingClient = BillingClient.newBuilder(context.getApplicationContext())
                .enablePendingPurchases()
                .setListener((billingResult, purchases) -> {
                    int responseCode = billingResult.getResponseCode();
                    if (responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
                        for (Purchase purchase : purchases) {
                            if (purchase.getProducts().contains(PRODUTO_REMOVE_ADS)
                                    || purchase.getProducts().contains(PRODUTO_HERO_CARD)) {
                                processarCompra(context.getApplicationContext(), purchase, callbackCompra);
                                return;
                            }
                        }
                        return;
                    }

                    if (responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
                        notificar(callbackCompra, false, mensagemCompraCancelada());
                    } else if (responseCode != BillingClient.BillingResponseCode.OK) {
                        notificar(callbackCompra, false, mensagemErro());
                    }
                })
                .build();

        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult billingResult) {
                conectando = false;
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                    executarAcoesConectadas();
                    return;
                }

                acoesAoConectar.clear();
                executarAcoesFalhaConexao();
            }

            @Override
            public void onBillingServiceDisconnected() {
                conectando = false;
            }
        });
    }

    private static void executarAcoesConectadas() {
        List<Runnable> acoes = new ArrayList<>(acoesAoConectar);
        acoesAoConectar.clear();
        acoesFalhaConexao.clear();
        for (Runnable acao : acoes) {
            if (acao != null) {
                acao.run();
            }
        }
    }

    private static void executarAcoesFalhaConexao() {
        List<Runnable> acoes = new ArrayList<>(acoesFalhaConexao);
        acoesFalhaConexao.clear();
        for (Runnable acao : acoes) {
            if (acao != null) {
                acao.run();
            }
        }
    }

    private static void processarCompra(Context context, Purchase purchase, Callback callback) {
        if (purchase.getPurchaseState() == Purchase.PurchaseState.PENDING) {
            notificar(callback, false, mensagemCompraPendente());
            return;
        }

        if (purchase.getPurchaseState() != Purchase.PurchaseState.PURCHASED) {
            notificar(callback, false, mensagemErro());
            return;
        }

        aplicarCompraConcluida(context, purchase);
        confirmarCompraSeNecessario(context, purchase, callback);
    }

    private static void aplicarCompraConcluida(Context context, Purchase purchase) {
        if (purchase.getProducts().contains(PRODUTO_REMOVE_ADS)) {
            salvarRemoveAds(context, true, true);
        }

        if (purchase.getProducts().contains(PRODUTO_HERO_CARD)) {
            salvarHeroCard(context, true);
        }
    }

    private static void salvarRemoveAds(Context context, boolean ativo, boolean atualizarServidor) {
        SharedPrefUtil.saveBoolean(context, SharedPrefUtil.PREF_REMOVE_ADS, ativo);
        ConfiguracoesUsuario.possuiAnuncio = ativo;

        if (ativo && atualizarServidor) {
            salvarPremiumServidor();
        }
    }

    private static void salvarHeroCard(Context context, boolean ativo) {
        SharedPrefUtil.saveBoolean(context, SharedPrefUtil.PREF_HERO_CARD, ativo);
    }

    private static void salvarPremiumServidor() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .update("premium", true);
    }

    private static void notificar(Callback callback, boolean sucesso, String mensagem) {
        if (callback != null) {
            callback.aoFinalizar(sucesso, mensagem);
        }
    }

    private static void notificarPreco(PrecoCallback callback, String preco) {
        if (callback != null) {
            callback.aoCarregar(preco);
        }
    }

    private static String mensagemCompraOk() {
        return Textos.t(Textos.COMPRA_REMOVE_OK);
    }

    private static String mensagemCompraOk(Purchase purchase) {
        if (purchase != null && purchase.getProducts().contains(PRODUTO_HERO_CARD)) {
            return Textos.t(Textos.COMPRA_HERO_OK);
        }

        return mensagemCompraOk();
    }

    private static String mensagemCompraCancelada() {
        return Textos.t(Textos.COMPRA_CANCELADA);
    }

    private static String mensagemCompraPendente() {
        return Textos.t(Textos.COMPRA_PENDENTE);
    }

    private static String mensagemProdutoIndisponivel() {
        return Textos.t(Textos.COMPRA_PRODUTO_INDISPONIVEL);
    }

    private static String mensagemErro() {
        return Textos.t(Textos.ERRO_INESPERADO);
    }
}
