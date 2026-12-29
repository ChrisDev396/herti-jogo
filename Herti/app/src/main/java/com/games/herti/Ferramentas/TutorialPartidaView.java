package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.games.herti.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Camada do tutorial sobre a mesa: escurece tudo menos a carta da vez e os inimigos, mostra o
 * gesto e o painel com a explicação. Só deixa passar o toque que começa na carta (ou botão) da vez.
 */
public final class TutorialPartidaView extends FrameLayout {

    /** O que destacar no passo atual (coordenadas desta view; lido a cada quadro). */
    public interface Cena {
        /** Onde o gesto começa (carta da mão ou botão); null nos passos só de leitura. */
        RectF origem();

        List<RectF> alvos();

        /** A carta está no dedo: o véu e o painel saem da frente. */
        boolean arrastando();
    }

    /** Gesto de exemplo do passo. */
    public enum Gesto { NENHUM, MIRAR, SOLTAR_NO_CAMPO, TOCAR }

    private static final int COR_VEU = 0xFF050A10;
    private static final int ALPHA_VEU = 185;
    private static final long CICLO_DEDO_MS = 2200L;
    private static final float PASSO_FADE = 0.12f;

    private final Paint veu = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint recorte = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint traco = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cheio = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path caminho = new Path();
    private final PathMeasure medida = new PathMeasure();
    private final RectF aux = new RectF();
    private final float[] ponto = new float[2];
    private final float dp;

    private final TextView btnPular;
    private LinearLayout painel;
    private Cena cena;
    private Gesto gesto = Gesto.NENHUM;
    private boolean fim;
    private float visivel;
    private long inicioPasso;

    public TutorialPartidaView(Context context, String textoPular, Runnable aoPular) {
        super(context);
        setWillNotDraw(false);
        dp = TamanhoUI.px(context, 100) / 100f;
        recorte.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        traco.setStyle(Paint.Style.STROKE);
        traco.setStrokeCap(Paint.Cap.ROUND);

        btnPular = PainelMenu.criarRodape(context, textoPular);
        btnPular.setTextColor(PainelMenu.cor(context, R.color.ui_texto));
        btnPular.setBackgroundResource(R.drawable.bg_opcao_menu);
        btnPular.setOnClickListener(v -> aoPular.run());
        LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.RIGHT);
        params.topMargin = Math.round(14 * dp);
        params.rightMargin = Math.round(12 * dp);
        addView(btnPular, params);
    }

    /** Passo em que o jogador faz o gesto na mesa. */
    public void mostrarPasso(String titulo, String texto, Cena novaCena, Gesto novoGesto) {
        cena = novaCena;
        gesto = novoGesto;
        trocarPainel(titulo, texto);
        inicioPasso = SystemClock.uptimeMillis();
        invalidate();
    }

    /** Passo só de leitura: destaca partes da mesa e segue pelo botão. */
    public void mostrarExplicacao(String titulo, String texto, Cena novaCena, String textoBotao, Runnable aoContinuar) {
        mostrarPasso(titulo, texto, novaCena, Gesto.NENHUM);
        adicionarBotao(textoBotao, aoContinuar);
    }

    /** Some com o véu e o painel enquanto o efeito da carta acontece (o "Pular" continua). */
    public void esconder() {
        cena = null;
        invalidate();
    }

    /** Painel final, com botão. */
    public void mostrarFim(String titulo, String texto, String textoBotao, Runnable aoContinuar) {
        cena = null;
        fim = true;
        btnPular.setVisibility(GONE);
        trocarPainel(titulo, texto);
        adicionarBotao(textoBotao, aoContinuar);
        invalidate();
    }

    private void adicionarBotao(String textoBotao, Runnable aoContinuar) {
        TextView botao = new TextView(getContext());
        botao.setText(textoBotao);
        botao.setGravity(Gravity.CENTER);
        botao.setBackgroundResource(R.drawable.btn_jogar_compacto);
        botao.setTextColor(PainelMenu.cor(getContext(), R.color.ui_botao_texto));
        botao.setTypeface(FonteIdioma.getTypefaceComFallback(getContext(),
                R.font.averiaseriflibre_regular, Typeface.BOLD));
        TamanhoUI.aplicarTexto(botao, 18);
        botao.setOnClickListener(v -> {
            v.setEnabled(false);
            aoContinuar.run();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.round(48 * dp));
        params.topMargin = Math.round(14 * dp);
        params.bottomMargin = Math.round(6 * dp);
        PainelMenu.conteudo(painel).addView(botao, params);
    }

    private void trocarPainel(String titulo, String texto) {
        if (painel != null) removeView(painel);
        painel = PainelMenu.criar(getContext(), titulo);
        TextView txt = new TextView(getContext());
        txt.setText(texto);
        txt.setTextColor(PainelMenu.cor(getContext(), R.color.ui_texto));
        txt.setTypeface(FonteIdioma.getTypefaceComFallback(getContext(),
                R.font.averiaseriflibre_regular, Typeface.NORMAL));
        TamanhoUI.aplicarTexto(txt, 16);
        txt.setLineSpacing(0f, 1.1f);
        txt.setPadding(0, 0, 0, Math.round(6 * dp));
        PainelMenu.conteudo(painel).addView(txt);
        painel.setAlpha(0f);
        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP);
        params.leftMargin = params.rightMargin = Math.round(20 * dp);
        addView(painel, params);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (cena == null || event.getActionMasked() != MotionEvent.ACTION_DOWN) return true;
        RectF origem = cena.origem();
        // Fora do lugar certo o toque morre aqui; em cima dele, segue para a mesa.
        return origem == null || !origem.contains(event.getX(), event.getY());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        boolean mostrar = fim || (cena != null && !cena.arrastando());
        visivel = Math.max(0f, Math.min(1f, visivel + (mostrar ? PASSO_FADE : -PASSO_FADE)));

        RectF carta = cena != null ? cena.origem() : null;
        List<RectF> alvos = cena != null ? cena.alvos() : Collections.emptyList();
        posicionarPainel(carta, alvos);

        if (visivel > 0f) {
            int camada = canvas.saveLayer(0, 0, getWidth(), getHeight(), null);
            veu.setColor(COR_VEU);
            veu.setAlpha(Math.round(ALPHA_VEU * visivel));
            canvas.drawRect(0, 0, getWidth(), getHeight(), veu);
            if (carta != null) recortar(canvas, carta);
            for (RectF alvo : alvos) recortar(canvas, alvo);
            canvas.restoreToCount(camada);
        }

        if (cena != null) {
            long tempo = SystemClock.uptimeMillis() - inicioPasso;
            float pulso = 0.5f + 0.5f * (float) Math.sin(tempo / 260.0);
            // Os inimigos seguem marcados com a carta no dedo: mostra onde soltar.
            for (RectF alvo : alvos) contornar(canvas, alvo, 0.55f + 0.45f * pulso);
            if (carta != null && visivel > 0f) {
                contornar(canvas, carta, visivel * (0.55f + 0.45f * pulso));
                desenharDedo(canvas, carta, alvos, tempo);
            }
        }
        if (cena != null || visivel > 0f || fim) postInvalidateOnAnimation();
    }

    /** No maior espaço livre entre os destaques, para não cobrir nenhum (no fim, no centro da tela). */
    private void posicionarPainel(RectF carta, List<RectF> alvos) {
        if (painel == null) return;
        painel.setAlpha(visivel);
        painel.setVisibility(visivel > 0f ? VISIBLE : INVISIBLE);
        // Sumindo entre dois passos: fica onde estava.
        if (painel.getHeight() == 0 || (cena == null && !fim)) return;
        List<RectF> ocupados = new ArrayList<>(alvos);
        if (carta != null) ocupados.add(carta);
        Collections.sort(ocupados, (a, b) -> Float.compare(a.top, b.top));
        float topo = btnPular.getVisibility() == VISIBLE ? btnPular.getBottom() : 0f;
        float melhorTopo = topo;
        float melhorBase = topo;
        for (RectF r : ocupados) {
            if (r.top - topo > melhorBase - melhorTopo) {
                melhorTopo = topo;
                melhorBase = r.top;
            }
            topo = Math.max(topo, r.bottom);
        }
        if (getHeight() - topo > melhorBase - melhorTopo) {
            melhorTopo = topo;
            melhorBase = getHeight();
        }
        float y = melhorTopo + (melhorBase - melhorTopo - painel.getHeight()) / 2f;
        painel.setTranslationY(Math.max(0f, Math.min(y, getHeight() - painel.getHeight())));
    }

    private void recortar(Canvas canvas, RectF r) {
        aux.set(r);
        aux.inset(-6 * dp, -6 * dp);
        canvas.drawRoundRect(aux, 12 * dp, 12 * dp, recorte);
    }

    private void contornar(Canvas canvas, RectF r, float alpha) {
        aux.set(r);
        aux.inset(-6 * dp, -6 * dp);
        traco.setPathEffect(null);
        traco.setColor(PainelMenu.cor(getContext(), R.color.ui_destaque));
        traco.setAlpha(Math.round(255 * alpha));
        traco.setStrokeWidth(2.5f * dp);
        canvas.drawRoundRect(aux, 12 * dp, 12 * dp, traco);
    }

    /** Caminho pontilhado da carta ao destino, com um "dedo" percorrendo em laço. */
    private void desenharDedo(Canvas canvas, RectF carta, List<RectF> alvos, long tempo) {
        if (gesto == Gesto.NENHUM) return;
        if (gesto == Gesto.TOCAR) {
            desenharToque(canvas, carta, tempo);
            return;
        }
        boolean mirar = gesto == Gesto.MIRAR;
        if (mirar && alvos.isEmpty()) return;
        RectF principal = alvos.isEmpty() ? null : alvos.get(0);
        float x0 = carta.centerX();
        float y0 = carta.top + carta.height() * 0.35f;
        // Carta sem mira: basta soltar no meio do campo.
        float x1 = mirar ? principal.centerX() : getWidth() / 2f;
        float y1 = mirar ? principal.centerY() : getHeight() * 0.45f;
        caminho.reset();
        caminho.moveTo(x0, y0);
        caminho.quadTo(x0, (y0 + y1) / 2f, x1, y1);

        traco.setColor(PainelMenu.cor(getContext(), R.color.ui_destaque));
        traco.setAlpha(Math.round(150 * visivel));
        traco.setStrokeWidth(3 * dp);
        traco.setPathEffect(new DashPathEffect(new float[]{1f, 10 * dp}, 0f));
        canvas.drawPath(caminho, traco);
        traco.setPathEffect(null);

        float ciclo = (tempo % CICLO_DEDO_MS) / (float) CICLO_DEDO_MS;
        float ida = Math.min(1f, ciclo / 0.6f);
        ida = ida * ida * (3f - 2f * ida);
        medida.setPath(caminho, false);
        medida.getPosTan(medida.getLength() * ida, ponto, null);
        float some = ciclo > 0.85f ? (1f - ciclo) / 0.15f : 1f;

        float onda = (ciclo - 0.6f) / 0.35f;
        if (onda > 0f && onda < 1f) {
            traco.setStrokeWidth(3 * dp);
            traco.setAlpha(Math.round(230 * (1f - onda) * visivel));
            if (mirar || alvos.isEmpty()) {
                canvas.drawCircle(x1, y1, carta.width() * (0.2f + 0.5f * onda), traco);
            } else {
                // Dano em área: a onda sai em todos os inimigos ao mesmo tempo.
                for (RectF alvo : alvos) {
                    canvas.drawCircle(alvo.centerX(), alvo.centerY(), alvo.width() * (0.2f + 0.5f * onda), traco);
                }
            }
        }

        cheio.setColor(0xFFFFFFFF);
        cheio.setAlpha(Math.round(70 * some * visivel));
        canvas.drawCircle(ponto[0], ponto[1], 19 * dp, cheio);
        cheio.setAlpha(Math.round(235 * some * visivel));
        canvas.drawCircle(ponto[0], ponto[1], 11 * dp, cheio);
    }

    /** Ondas saindo do botão que deve ser tocado. */
    private void desenharToque(Canvas canvas, RectF botao, long tempo) {
        for (int i = 0; i < 2; i++) {
            float onda = ((tempo + i * 600L) % 1200L) / 1200f;
            traco.setColor(PainelMenu.cor(getContext(), R.color.ui_destaque));
            traco.setStrokeWidth(3 * dp);
            traco.setAlpha(Math.round(220 * (1f - onda) * visivel));
            canvas.drawCircle(botao.centerX(), botao.centerY(), botao.width() * (0.5f + 0.55f * onda), traco);
        }
    }
}
