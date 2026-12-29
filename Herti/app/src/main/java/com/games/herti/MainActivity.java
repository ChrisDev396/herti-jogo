package com.games.herti;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.ProgressBar;

import com.games.herti.Ferramentas.ConfiguracoesUsuario;
import com.games.herti.Ferramentas.GerenciadorRemoveAds;
import com.games.herti.Ferramentas.IdiomaManager;
import com.games.herti.Ferramentas.TamanhoUI;
import com.games.herti.Ferramentas.Textos;
import com.google.android.gms.tasks.Task;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.UpdateAvailability;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public class MainActivity extends AppCompatActivity {

    public ProgressBar loadingLogin;
    private AppUpdateManager appUpdateManager;
    private boolean menuAberto;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.games.herti.Ferramentas.EstiloUI.aplicar(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        TamanhoUI.displayMetrics = getResources().getDisplayMetrics();
        TamanhoUI.calcularCartas(TamanhoUI.displayMetrics.widthPixels, TamanhoUI.displayMetrics.heightPixels);
        TamanhoUI.inicializar(this);
        TamanhoUI.aplicarLayout(findViewById(android.R.id.content));
        verificarAtualizacao();
    }

    private void liberarApp() {
        IdiomaManager.inicializar(getApplicationContext());

        getUI();
        mostrarLoadingLogin();
        carregarComprasEAbrirMenu();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    private void carregarComprasEAbrirMenu() {
        AtomicInteger carregamentosPendentes = new AtomicInteger(1);

        // Só restaura compras já feitas (Remove Ads continua desligando os anúncios).
        GerenciadorRemoveAds.verificarCompraAtiva(
                getApplicationContext(),
                (sucesso, mensagem) -> finalizarCarregamentoInicial(carregamentosPendentes)
        );
    }

    private void finalizarCarregamentoInicial(AtomicInteger carregamentosPendentes) {
        if (carregamentosPendentes.decrementAndGet() != 0) {
            return;
        }

        runOnUiThread(this::abrirMenu);
    }

    private void abrirMenu() {
        if (menuAberto) {
            return;
        }

        menuAberto = true;
        ConfiguracoesUsuario.semLogin = true;
        ConfiguracoesUsuario.email = Textos.t(Textos.CONFIG_SEM_LOGIN);
        ConfiguracoesUsuario.caixaPrimaria = 0L;
        ConfiguracoesUsuario.caixaDoHeroi = 0L;
        ConfiguracoesUsuario.borda = new ArrayList<>();
        ConfiguracoesUsuario.cp = 0L;

        Intent intent = new Intent(getApplicationContext(), MenuActivity.class);
        startActivity(intent);
        finish();
    }

    private void getUI() {
        loadingLogin = findViewById(R.id.loadingLogin);
    }

    private void mostrarLoadingLogin() {
        if (loadingLogin != null) {
            loadingLogin.setVisibility(View.VISIBLE);
        }
    }

    private void verificarAtualizacao() {
        appUpdateManager = AppUpdateManagerFactory.create(this);

        Task<AppUpdateInfo> appUpdateInfoTask = appUpdateManager.getAppUpdateInfo();

        appUpdateInfoTask.addOnSuccessListener(appUpdateInfo -> {
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                    && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                Log.d("UpdateCheck", "Atualizacao disponivel.");
                try {
                    appUpdateManager.startUpdateFlowForResult(
                            appUpdateInfo,
                            AppUpdateType.IMMEDIATE,
                            this,
                            556
                    );
                } catch (Exception e) {
                    Log.e("UpdateCheck", "Erro ao iniciar atualizacao", e);
                    liberarApp();
                }
            } else {
                liberarApp();
            }
        });

        appUpdateInfoTask.addOnFailureListener(e -> liberarApp());
    }
}
