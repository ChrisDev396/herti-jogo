package com.games.herti.GameController.Efeitos;

import android.content.Context;
import android.graphics.ColorMatrixColorFilter;
import android.view.View;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.games.herti.Baralho;
import com.games.herti.Ferramentas.Animacao;
import com.games.herti.Ferramentas.Suporte;
import com.games.herti.Ferramentas.TamanhoUI;
import com.games.herti.GameController.CartaBase;
import com.games.herti.GameController.EstadoCombateNovo;
import com.games.herti.GameController.HabilidadeUnidade;
import com.games.herti.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PassivaNova {
    /** Espíritos (carta_baunica_b): 5 projéteis. */
    private static final int QTD_ESPIRITOS_BAUNICA_B = 5;
    /** Morcegos (dalcur_a, Sanguessuga): 4 mordidas que drenam vida. */
    private static final int QTD_MORCEGOS_DALCUR_A = 4;
    private static final int TEMPO_FRAME_DALCUR_B_MS = 70;

    private final Map<String, HabilidadeCarta> habilidades = new HashMap<>();
    private final List<HabilidadeCarta> habilidadesFimTurnoJogador = new ArrayList<>();
    private final Animacao animacao;
    private final EstadoCombateNovo estadoCombate;
    private final java.util.Random random = new java.util.Random();
    private MorteCartaListener morteCartaListener;
    private int destruicoesVisuaisPendentes;

    // Colmeia (belia_a): até o fim do turno, cada dano numa unidade inimiga solta uma abelha.
    private boolean colmeiaAtiva;
    private int danoAbelha = Baralho.ESCALA;
    private ContextoHabilidade contextoEmJogo;
    private boolean aplicandoPicada;
    private int abelhasEmVoo;
    private long proximaSaidaAbelhaMs;
    private final List<Runnable> esperandoAbelhas = new ArrayList<>();
    // Flor Vital (belia_b): até o fim do turno, toda cura no jogador ganha este bônus.
    private boolean campoFlorAtivo;
    /** Reforço jogado neste turno: a aura dourada fica no campo até o fim do turno. */
    private boolean campoReforcoAtivo;
    private int bonusCuraFlor;

    public interface MorteCartaListener {
        void aoCartaMorreu(CartaBase carta);
    }

    public PassivaNova(Animacao animacao) {
        this(animacao, new EstadoCombateNovo());
    }

    public PassivaNova(Animacao animacao, EstadoCombateNovo estadoCombate) {
        this.animacao = animacao;
        this.estadoCombate = estadoCombate != null ? estadoCombate : new EstadoCombateNovo();
        registrarHabilidades();
    }

    public void setMorteCartaListener(MorteCartaListener morteCartaListener) {
        this.morteCartaListener = morteCartaListener;
    }

    /** Efeitos das ações próprias dos minions que dependem do jogador (vida, inimigos ativos). */
    public interface EfeitosMinionListener {
        /** Minion 4 ativo: a cura vira dano no jogador. Devolve true se virou (e o dano já foi aplicado). */
        boolean curaViraDano(int cura);

        /**
         * Minion 2 ativo (armadura de fogo) levou um golpe na vida: devolve {@code dano} ao jogador
         * (o controller só aplica quando a carta termina o efeito, uma vez por carta).
         */
        void aoDanoRefletido(CartaBase origem, int dano);

        /** Minion 3 ativo (polui o deck) perdeu vida: põe uma Poção do Bot no deck, uma vez por carta. */
        void aoPoluidorFerido(CartaBase origem);
    }

    private EfeitosMinionListener efeitosMinionListener;

    public void setEfeitosMinionListener(EfeitosMinionListener listener) {
        this.efeitosMinionListener = listener;
    }

    public boolean temDestruicoesVisuaisPendentes() {
        return destruicoesVisuaisPendentes > 0;
    }

    public void limparDestruicoesVisuaisPendentes() {
        destruicoesVisuaisPendentes = 0;
    }

    private void registrarHabilidades() {
        habilidades.put("carta_sedenta", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                causarDanoMenorVidaInimigosComToxic(contexto, getDanoCarta(contexto, "carta_sedenta"));
            }

            @Override
            public void aoFimTurnoJogador(ContextoHabilidade contexto) {
                causarDanoMenorVidaInimigos(contexto, getDanoCarta(contexto, "carta_sedenta"));
            }
        });

        habilidades.put("baunica_a", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarCaveirasBaunicaA(contexto);
            }
        });

        habilidades.put("belia_a", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                ativarColmeia(contexto);
            }
        });

        habilidades.put("dalcur_a", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarMorcegosDalcurA(contexto);
            }
        });

        habilidades.put("dalcur_b", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarDalcurB(contexto);
            }
        });

        habilidades.put("carta_souzar_a", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarSouzarA(contexto);
            }
        });

        habilidades.put(Baralho.CARTA_CETRO_VAMPIRICO, new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarCetroVampirico(contexto);
            }
        });

        habilidades.put("carta_machado", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarMachado(contexto);
            }
        });

        habilidades.put("carta_fantasma", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarFantasma(contexto);
            }
        });

        habilidades.put("carta_clava", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarClava(contexto);
            }
        });

        habilidades.put("carta_mana", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarMana(contexto);
            }
        });

        habilidades.put("sentinela", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarMana(contexto);
            }
        });

        habilidades.put("carta_pocao", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarPocao(contexto);
            }
        });

        habilidades.put("injecao", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarInjecao(contexto);
            }
        });

        habilidades.put("souzar_b", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarSouzarB(contexto);
            }
        });

        habilidades.put("carta_reforco", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                // Compra e bônus das próximas cartas ficam no controller; aqui a aura dourada
                // sobe do campo e fica até o fim do turno (a antiga era animFuriaReforco).
                campoReforcoAtivo = true;
                if (animacao == null) {
                    finalizarHabilidade(contexto);
                    return;
                }
                animacao.ativarCampoReforco(() -> finalizarHabilidade(contexto));
            }
        });

        habilidades.put("carta_baunica_b", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarEspiritosBaunicaB(contexto);
            }
        });

        habilidades.put("veigar_a", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarVeigarA(contexto);
            }
        });

        habilidades.put("veigar_b", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarVeigarB(contexto);
            }
        });

        habilidades.put(Baralho.CARTA_FOICE, new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarFoiceSombria(contexto);
            }
        });

        habilidades.put(Baralho.CARTA_GARRA_LUFOR, new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarGarraLufor(contexto);
            }
        });

        habilidades.put(Baralho.CARTA_GUME_DO_TROVAO, new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarGumeDoTrovao(contexto);
            }
        });

        habilidades.put(Baralho.CARTA_LUA, new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarLua(contexto);
            }
        });

        habilidades.put(Baralho.CARTA_SOLAR, new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarSolar(contexto);
            }
        });

        habilidades.put(Baralho.CARTA_TOXICO, new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarMarteloToxico(contexto);
            }
        });

        habilidades.put(Baralho.CARTA_LUZ, new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarMarteloLuz(contexto);
            }
        });

        habilidades.put(Baralho.CARTA_LIVRO, new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarLivroArcano(contexto);
            }
        });

        habilidades.put(Baralho.CARTA_BOLA_FOGO, new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                animarBolaDeFogo(contexto);
            }
        });

        for (String magia : new String[]{"magia1", "magia2", "carta_magia3"}) {
            habilidades.put(magia, new HabilidadeCarta() {
                @Override
                public void aoJogar(ContextoHabilidade contexto) {
                    animarMagiaDireta(contexto);
                }
            });
        }

        habilidades.put("belia_b", new HabilidadeCarta() {
            @Override
            public void aoJogar(ContextoHabilidade contexto) {
                ativarCampoFlor(contexto);
            }
        });
    }

    public boolean temHabilidade(CartaBase carta) {
        return getHabilidade(carta) != null;
    }

    public boolean aoJogarCarta(CartaBase cartaJogada, CartaBase heroiJogador,
                             List<CartaBase> inimigos, Context context, Runnable onDanoAplicado) {
        return aoJogarCarta(cartaJogada, heroiJogador, inimigos, context, onDanoAplicado, Float.NaN, Float.NaN);
    }

    public boolean aoJogarCarta(CartaBase cartaJogada, CartaBase heroiJogador,
                             List<CartaBase> inimigos, Context context, Runnable onDanoAplicado,
                             float origemHitX, float origemHitY) {
        return aoJogarCarta(
                cartaJogada,
                heroiJogador,
                inimigos,
                context,
                onDanoAplicado,
                null,
                origemHitX,
                origemHitY
        );
    }

    public boolean aoJogarCarta(CartaBase cartaJogada, CartaBase heroiJogador,
                                List<CartaBase> inimigos, Context context, Runnable onDanoAplicado,
                                Runnable onHabilidadeFinalizada, float origemHitX, float origemHitY) {
        return aoJogarCarta(
                cartaJogada,
                heroiJogador,
                inimigos,
                context,
                onDanoAplicado,
                onHabilidadeFinalizada,
                null,
                origemHitX,
                origemHitY
        );
    }

    public boolean aoJogarCarta(CartaBase cartaJogada, CartaBase heroiJogador,
                                List<CartaBase> inimigos, Context context, Runnable onDanoAplicado,
                                Runnable onHabilidadeFinalizada, MorteCartaListener onMorteCausada,
                                float origemHitX, float origemHitY) {
        return aoJogarCarta(
                cartaJogada,
                heroiJogador,
                inimigos,
                null,
                context,
                onDanoAplicado,
                onHabilidadeFinalizada,
                onMorteCausada,
                0,
                origemHitX,
                origemHitY
        );
    }

    public boolean aoJogarCarta(CartaBase cartaJogada, CartaBase heroiJogador,
                                List<CartaBase> inimigos, List<CartaBase> maoJogador,
                                Context context, Runnable onDanoAplicado,
                                Runnable onHabilidadeFinalizada, MorteCartaListener onMorteCausada,
                                int cartasJogadasAntesNoTurno, float origemHitX, float origemHitY) {
        HabilidadeCarta habilidade = getHabilidade(cartaJogada);
        if (habilidade == null) {
            return false;
        }

        boolean[] finalizada = {false};
        Runnable[] finalizarRef = new Runnable[1];
        finalizarRef[0] = () -> {
            if (finalizada[0]) {
                return;
            }
            // A carta só termina depois que as abelhas da Colmeia que ela provocou picarem.
            if (abelhasEmVoo > 0) {
                if (!esperandoAbelhas.contains(finalizarRef[0])) {
                    esperandoAbelhas.add(finalizarRef[0]);
                }
                return;
            }

            finalizada[0] = true;
            if (onHabilidadeFinalizada != null) {
                onHabilidadeFinalizada.run();
            }
        };
        Runnable finalizarHabilidade = finalizarRef[0];

        com.games.herti.Ferramentas.Sons.tocarEfeitoCarta(cartaJogada.nome);
        try {
            ContextoHabilidade contexto = new ContextoHabilidade(
                    cartaJogada,
                    heroiJogador,
                    inimigos,
                    maoJogador,
                    context,
                    onDanoAplicado,
                    finalizarHabilidade,
                    onMorteCausada,
                    cartasJogadasAntesNoTurno,
                    origemHitX,
                    origemHitY
            );
            contextoEmJogo = contexto;
            habilidade.aoJogar(contexto);
        } catch (Exception e) {
            finalizarHabilidade.run();
        }
        return true;
    }

    public void aoFimTurnoJogador(CartaBase heroiJogador, List<CartaBase> inimigos, Context context) {
        if (colmeiaAtiva) {
            colmeiaAtiva = false;
            if (animacao != null) {
                animacao.desativarColmeia();
            }
        }
        if (campoReforcoAtivo) {
            campoReforcoAtivo = false;
            if (animacao != null) {
                animacao.desativarCampoReforco();
            }
        }
        if (campoFlorAtivo) {
            campoFlorAtivo = false;
            bonusCuraFlor = 0;
            if (animacao != null) {
                animacao.desativarCampoFlor();
            }
        }

        if (habilidadesFimTurnoJogador.isEmpty()) {
            return;
        }

        List<HabilidadeCarta> habilidadesPendentes = new ArrayList<>(habilidadesFimTurnoJogador);
        habilidadesFimTurnoJogador.clear();

        ContextoHabilidade contexto = new ContextoHabilidade(null, heroiJogador, inimigos, context, null);
        for (HabilidadeCarta habilidade : habilidadesPendentes) {
            habilidade.aoFimTurnoJogador(contexto);
        }
    }

    public void aoAtaqueBot(CartaBase atacante, CartaBase heroiJogador, Context context) {
        aoAtaqueBot(atacante, heroiJogador, context, null);
    }

    public void aoAtaqueBot(CartaBase atacante, CartaBase heroiJogador,
                            Context context, Runnable onDanoAplicado) {
        aoAtaqueBot(atacante, heroiJogador, context, onDanoAplicado, null);
    }

    public void aoAtaqueBot(CartaBase atacante, CartaBase heroiJogador,
                            Context context, Runnable onDanoAplicado, Runnable onAtaqueFinalizado) {
        if (atacante == null || heroiJogador == null || atacante.cemiterio || atacante.vida <= 0) {
            if (onAtaqueFinalizado != null) {
                onAtaqueFinalizado.run();
            }
            return;
        }

        if (atacante.botAtaqueVerdadeiro) {
            aoAtaqueVerdadeiroBot(atacante, heroiJogador, onDanoAplicado, onAtaqueFinalizado);
            return;
        }

        int dano = Math.max(1, atacante.dano);
        Runnable aplicarDanoETexto = () -> {
            aplicarDano(heroiJogador, dano, null);
            if (animacao != null) {
                animacao.animText(heroiJogador, dano, "vermelho", null, false);
            }
            if (onDanoAplicado != null) {
                onDanoAplicado.run();
            }
        };

        if (animacao == null) {
            aplicarDanoETexto.run();
            if (onAtaqueFinalizado != null) {
                onAtaqueFinalizado.run();
            }
            return;
        }

        animacao.animAtaqueBot(atacante, heroiJogador, aplicarDanoETexto, onAtaqueFinalizado);
    }

    private void aoAtaqueVerdadeiroBot(CartaBase atacante, CartaBase heroiJogador,
                                       Runnable onDanoAplicado, Runnable onAtaqueFinalizado) {
        int dano = Math.max(1, atacante.dano);
        Runnable aplicarDanoETexto = () -> {
            aplicarDanoDiretoVida(heroiJogador, dano);
            if (animacao != null) {
                animacao.animText(heroiJogador, dano, "vermelho", null, false);
            }
            if (onDanoAplicado != null) {
                onDanoAplicado.run();
            }
            if (onAtaqueFinalizado != null) {
                onAtaqueFinalizado.run();
            }
        };

        if (animacao == null || animacao.viewPrincipal == null) {
            aplicarDanoETexto.run();
            return;
        }

        View viewAtacante = atacante.view(CartaBase.VIEW_CARTA);
        if (viewAtacante == null) {
            aplicarDanoETexto.run();
            return;
        }

        List<ConstraintLayout> viewsHit = criarViewsHit(1, R.drawable.anim_hit);
        if (viewsHit.isEmpty()) {
            aplicarDanoETexto.run();
            return;
        }

        float origemX = viewAtacante.getX() + (viewAtacante.getWidth() / 2f);
        float origemY = viewAtacante.getY() + (viewAtacante.getHeight() / 2f);
        animacao.animHit(origemX, origemY, heroiJogador, 0, viewsHit, () -> {
            removerViewsHit(viewsHit);
            aplicarDanoETexto.run();
        });
    }

    private HabilidadeCarta getHabilidade(CartaBase carta) {
        if (carta == null || carta.nome == null) {
            return null;
        }

        return habilidades.get(carta.nome.trim().toLowerCase(Locale.ROOT));
    }

    private void causarDanoInimigosComHit(ContextoHabilidade contexto, int dano) {
        causarDanoInimigosComHit(contexto, dano, R.drawable.anim_hit);
    }

    private void causarDanoInimigosComHit(ContextoHabilidade contexto, int dano, int drawableHit) {
        causarDanoInimigosComHit(contexto, dano, drawableHit, false);
    }

    private void causarDanoInimigosComHit(ContextoHabilidade contexto, int dano,
                                          int drawableHit, boolean usarTopoDireita) {
        List<PlanoDano> planos = reservarDanos(contexto, getCartasInimigas(contexto), dano);
        if (planos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }

        List<ConstraintLayout> viewsHitAnim = criarViewsHit(planos.size(), drawableHit);
        int[] hitsPendentes = {planos.size()};
        Runnable finalizarHit = () -> {
            hitsPendentes[0] -= 1;
            if (hitsPendentes[0] <= 0) {
                removerViewsHit(viewsHitAnim);
                finalizarHabilidade(contexto);
            }
        };

        for (int i = 0; i < planos.size(); i++) {
            PlanoDano plano = planos.get(i);
            CartaBase alvo = plano.carta;
            int index = i;

            if (animacao == null || contexto.cartaJogada == null || viewsHitAnim.size() <= index) {
                aplicarDano(plano, () -> {
                    if (contexto.onDanoAplicado != null) {
                        contexto.onDanoAplicado.run();
                    }
                    finalizarHit.run();
                });
                continue;
            }

            Runnable aplicarDanoDepoisDoHit = () -> aplicarDanoComTexto(plano, () -> {
                if (contexto.onDanoAplicado != null) {
                    contexto.onDanoAplicado.run();
                }
                finalizarHit.run();
            });

            if (usarTopoDireita) {
                animacao.animHitTopoDireita(alvo, index, viewsHitAnim, aplicarDanoDepoisDoHit);
            } else if (Float.isNaN(contexto.origemHitX) || Float.isNaN(contexto.origemHitY)) {
                animacao.animHit(contexto.cartaJogada, alvo, index, viewsHitAnim, aplicarDanoDepoisDoHit);
            } else {
                animacao.animHit(contexto.origemHitX, contexto.origemHitY, alvo, index, viewsHitAnim, aplicarDanoDepoisDoHit);
            }
        }
    }

    /** Bola de fogo: dano de alvo único na unidade escolhida com a flecha de mira. */
    private void animarBolaDeFogo(ContextoHabilidade contexto) {
        CartaBase alvo = contexto.cartaJogada != null ? contexto.cartaJogada.alvoSelecionado : null;
        PlanoDano plano = reservarDano(contexto, alvo, getDanoCarta(contexto, Baralho.CARTA_BOLA_FOGO));
        if (plano == null) {
            finalizarHabilidade(contexto);
            return;
        }

        boolean[] impactoAplicado = {false};
        Runnable aplicarImpacto = () -> {
            if (impactoAplicado[0]) {
                return;
            }
            impactoAplicado[0] = true;
            com.games.herti.Ferramentas.Sons.tocar(com.games.herti.Ferramentas.Sons.BOLA_FOGO_EXPLOSAO);
            aplicarDanoComTexto(plano, () -> {
                if (contexto.onDanoAplicado != null) {
                    contexto.onDanoAplicado.run();
                }
                finalizarHabilidade(contexto);
            });
        };

        if (animacao == null) {
            aplicarImpacto.run();
            return;
        }

        animacao.animBolaDeFogo(contexto.origemHitX, contexto.origemHitY, plano.carta, aplicarImpacto);
    }

    /** Foice Sombria (kit): dano de alvo único na unidade escolhida, ignorando a defesa. */
    private void animarFoiceSombria(ContextoHabilidade contexto) {
        CartaBase alvo = contexto.cartaJogada != null ? contexto.cartaJogada.alvoSelecionado : null;
        PlanoDano plano = reservarDano(contexto, alvo, getDanoCarta(contexto, Baralho.CARTA_FOICE));
        if (plano == null) {
            finalizarHabilidade(contexto);
            return;
        }
        List<PlanoDano> planos = new ArrayList<>();
        planos.add(plano);
        boolean[] animacaoConcluida = {animacao == null};
        boolean[] danoConcluido = {false};
        Runnable tentarFinalizar = () -> {
            if (animacaoConcluida[0] && danoConcluido[0]) {
                finalizarHabilidade(contexto);
            }
        };
        Runnable aplicarImpacto = () -> aplicarDanoClavaIgnorandoDefesa(contexto, planos, () -> {
            danoConcluido[0] = true;
            tentarFinalizar.run();
        });
        if (animacao == null) {
            aplicarImpacto.run();
            return;
        }
        animacao.animGolpeNoAlvo(com.games.herti.Ferramentas.CartaEfeitoAnim.Tipo.FOICE, plano.carta,
                aplicarImpacto, () -> {
                    animacaoConcluida[0] = true;
                    tentarFinalizar.run();
                });
    }

    /** Lua (carta_lua): dano na unidade escolhida; já chega multiplicado pela mana (Baralho.danoPorMana). */
    private void animarLua(ContextoHabilidade contexto) {
        CartaBase alvo = contexto.cartaJogada != null ? contexto.cartaJogada.alvoSelecionado : null;
        PlanoDano plano = reservarDano(contexto, alvo, getDanoCarta(contexto, Baralho.CARTA_LUA));
        if (plano == null) {
            finalizarHabilidade(contexto);
            return;
        }
        int[] etapas = {2};
        Runnable etapa = () -> {
            etapas[0] -= 1;
            if (etapas[0] == 0) {
                finalizarHabilidade(contexto);
            }
        };
        Runnable aplicarImpacto = () -> aplicarDanoComTexto(plano, () -> {
            if (contexto.onDanoAplicado != null) {
                contexto.onDanoAplicado.run();
            }
            etapa.run();
        });
        if (animacao == null) {
            aplicarImpacto.run();
            etapa.run();
            return;
        }
        animacao.animLua(plano.carta, contexto.cartaJogada.manaHeroiAntesDeAtivar, aplicarImpacto, etapa);
    }

    /**
     * Solar (carta_solar): zera a defesa ativa de todas as unidades inimigas e, no mesmo impacto,
     * causa o dano em todas (já sem defesa, entra inteiro na vida). As outras ações continuam.
     */
    private void animarSolar(ContextoHabilidade contexto) {
        List<PlanoDano> planos = reservarDanos(contexto, getCartasInimigas(contexto),
                getDanoCarta(contexto, Baralho.CARTA_SOLAR));
        if (planos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }
        Runnable etapa = contadorFinal(contexto, 2);
        Runnable aplicarImpacto = () -> {
            for (PlanoDano plano : planos) {
                derreterDefesa(plano.carta);
            }
            aplicarDanoSouzarA(contexto, planos, etapa);
        };
        if (animacao == null) {
            aplicarImpacto.run();
            etapa.run();
            return;
        }
        animacao.animSolar(getCartasDosPlanos(planos), aplicarImpacto, etapa);
    }

    /** Tira só a defesa que está ativa, como se um golpe a tivesse gastado. */
    private void derreterDefesa(CartaBase carta) {
        if (!cartaVivaReal(carta) || carta.defesaBotAtual <= 0) {
            return;
        }
        carta.defesaBotAtual = 0;
        if (com.games.herti.GameController.AcoesBot.tem(carta, HabilidadeUnidade.DEFESA)) {
            Suporte.ocultarAcaoBot(carta, HabilidadeUnidade.DEFESA);
        }
    }

    /** Garra de Lufor (lufor_a): dano na unidade escolhida e cancela o próximo ataque dela. */
    private void animarGarraLufor(ContextoHabilidade contexto) {
        CartaBase alvo = contexto.cartaJogada != null ? contexto.cartaJogada.alvoSelecionado : null;
        PlanoDano plano = reservarDano(contexto, alvo, getDanoCarta(contexto, Baralho.CARTA_GARRA_LUFOR));
        if (plano == null) {
            finalizarHabilidade(contexto);
            return;
        }
        boolean[] animacaoConcluida = {animacao == null};
        boolean[] danoConcluido = {false};
        Runnable tentarFinalizar = () -> {
            if (animacaoConcluida[0] && danoConcluido[0]) {
                finalizarHabilidade(contexto);
            }
        };
        Runnable aplicarImpacto = () -> aplicarDanoComTexto(plano, () -> {
            CartaBase atingido = plano.carta;
            if (cartaVivaReal(atingido)) {
                atingido.ataqueDesarmado = true;
                if (com.games.herti.GameController.AcoesBot.tem(atingido, HabilidadeUnidade.ATAQUE)) {
                    Suporte.ocultarAcaoBot(atingido, HabilidadeUnidade.ATAQUE);
                }
            }
            if (contexto.onDanoAplicado != null) {
                contexto.onDanoAplicado.run();
            }
            danoConcluido[0] = true;
            tentarFinalizar.run();
        });
        if (animacao == null) {
            aplicarImpacto.run();
            return;
        }
        animacao.animGolpeNoAlvo(com.games.herti.Ferramentas.CartaEfeitoAnim.Tipo.GARRA, plano.carta,
                aplicarImpacto, () -> {
                    animacaoConcluida[0] = true;
                    tentarFinalizar.run();
                });
    }

    /**
     * Gume do Trovão: uma bola elétrica em cada carta inimiga em campo, todas ligadas por raios. Cada
     * uma leva o dano da carta multiplicado por quantas elas são na hora em que o efeito começa.
     */
    private void animarGumeDoTrovao(ContextoHabilidade contexto) {
        List<CartaBase> emCampo = getCartasInimigas(contexto);
        List<PlanoDano> planos = reservarDanos(contexto, emCampo, Baralho.danoPorCartasEmCampo(
                getDanoCarta(contexto, Baralho.CARTA_GUME_DO_TROVAO), emCampo.size()));
        if (planos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }
        Runnable etapa = contadorFinal(contexto, 2);
        Runnable aplicarImpacto = () -> aplicarDanoSouzarA(contexto, planos, etapa);
        if (animacao == null) {
            aplicarImpacto.run();
            etapa.run();
            return;
        }
        animacao.animRaiosConectados(getCartasDosPlanos(planos), aplicarImpacto, etapa);
    }

    /** Martelo Tóxico (mira num inimigo): X no alvo e respingos de X/2 em todas as outras unidades. */
    private void animarMarteloToxico(ContextoHabilidade contexto) {
        CartaBase alvo = contexto.cartaJogada != null ? contexto.cartaJogada.alvoSelecionado : null;
        int dano = getDanoCarta(contexto, Baralho.CARTA_TOXICO);
        PlanoDano principal = reservarDano(contexto, alvo, dano);
        if (principal == null) {
            finalizarHabilidade(contexto);
            return;
        }
        List<CartaBase> outros = new ArrayList<>();
        for (CartaBase c : getCartasInimigas(contexto)) {
            if (c != principal.carta) outros.add(c);
        }
        List<PlanoDano> secundarios = reservarDanos(contexto, outros, Math.max(1, dano / 2));

        int[] pendentes = {1 + secundarios.size() + (animacao != null ? 1 : 0)};
        Runnable concluir = () -> {
            pendentes[0] -= 1;
            if (pendentes[0] == 0) {
                finalizarHabilidade(contexto);
            }
        };
        Runnable aplicarPrincipal = () -> aplicarDanoComTexto(principal, () -> {
            if (contexto.onDanoAplicado != null) {
                contexto.onDanoAplicado.run();
            }
            concluir.run();
        });
        Runnable aplicarSecundarios = () -> {
            for (PlanoDano plano : secundarios) {
                aplicarDanoComTexto(plano, concluir, false);
            }
        };
        if (animacao == null) {
            aplicarPrincipal.run();
            aplicarSecundarios.run();
            return;
        }
        List<CartaBase> alvosAnim = new ArrayList<>();
        alvosAnim.add(principal.carta);
        alvosAnim.addAll(getCartasDosPlanos(secundarios));
        animacao.animMarteloToxico(contexto.origemHitX, contexto.origemHitY, alvosAnim,
                aplicarPrincipal, aplicarSecundarios, concluir);
    }

    /** View visível que mostra a mana do jogador no HUD (destino das runas do Livro Arcano). */
    private View getViewManaJogador(CartaBase heroi) {
        if (heroi == null) return null;
        for (String chave : new String[]{CartaBase.TXT_MANA, CartaBase.TXT_COOLDOWN}) {
            View v = heroi.txt(chave);
            if (v != null && v.isShown() && v.getWidth() > 0) return v;
        }
        return heroi.view(CartaBase.VIEW_ANIM);
    }

    /**
     * Livro Arcano: um selo arcano se fecha na unidade escolhida, remove a ação atual dela (ataque,
     * defesa, magia, invocação ou drop: ela pula a vez e segue para a próxima ação) e causa X de dano.
     * A defesa ativa some antes do dano, então o golpe não é bloqueado.
     */
    private void animarLivroArcano(ContextoHabilidade contexto) {
        CartaBase alvo = contexto.cartaJogada != null ? contexto.cartaJogada.alvoSelecionado : null;
        PlanoDano plano = reservarDano(contexto, alvo, getDanoCarta(contexto, Baralho.CARTA_LIVRO));
        if (plano == null) {
            finalizarHabilidade(contexto);
            return;
        }
        boolean[] animacaoConcluida = {animacao == null};
        boolean[] danoConcluido = {false};
        Runnable tentarFinalizar = () -> {
            if (animacaoConcluida[0] && danoConcluido[0]) {
                finalizarHabilidade(contexto);
            }
        };
        Runnable aplicarImpacto = () -> {
            removerAcaoAtual(plano.carta);
            aplicarDanoComTexto(plano, () -> {
                if (contexto.onDanoAplicado != null) {
                    contexto.onDanoAplicado.run();
                }
                danoConcluido[0] = true;
                tentarFinalizar.run();
            });
        };
        if (animacao == null) {
            aplicarImpacto.run();
            return;
        }
        List<CartaBase> alvos = new ArrayList<>();
        alvos.add(plano.carta);
        animacao.animSeloArcano(alvos, aplicarImpacto, () -> {
            animacaoConcluida[0] = true;
            tentarFinalizar.run();
        });
    }

    /**
     * Martelo da Luz: um raio de luz cai numa unidade inimiga aleatória e remove todas as ações
     * ativas dela neste turno (ataque, defesa, invocação, armadura de fogo, congelar...). O sorteio
     * prefere unidades que ainda têm ação; se nenhuma tiver, vale qualquer unidade viva.
     */
    private void animarMarteloLuz(ContextoHabilidade contexto) {
        List<CartaBase> vivas = new ArrayList<>();
        List<CartaBase> comAcao = new ArrayList<>();
        if (contexto.inimigos != null) {
            for (CartaBase inimigo : contexto.inimigos) {
                if (!cartaVivaReal(inimigo) || inimigo.nome == null || inimigo.nome.trim().isEmpty()) {
                    continue;
                }
                vivas.add(inimigo);
                if (!inimigo.acaoCancelada
                        && !com.games.herti.GameController.AcoesBot.acoes(inimigo).isEmpty()) {
                    comAcao.add(inimigo);
                }
            }
        }
        List<CartaBase> candidatos = comAcao.isEmpty() ? vivas : comAcao;
        if (candidatos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }
        CartaBase alvo = candidatos.get(random.nextInt(candidatos.size()));
        if (animacao == null) {
            removerAcaoAtual(alvo);
            finalizarHabilidade(contexto);
            return;
        }
        animacao.animRaioLuz(alvo, () -> removerAcaoAtual(alvo), () -> finalizarHabilidade(contexto));
    }

    /**
     * Remove as ações do turno da unidade (todas: os minions têm até 2): somem os ícones, a defesa
     * ativa e as magias carregando, e os efeitos passivos (armadura de fogo etc.) param.
     */
    private void removerAcaoAtual(CartaBase carta) {
        if (!cartaVivaReal(carta)) {
            return;
        }
        carta.acaoCancelada = true;
        carta.ataqueDesarmado = false;
        carta.defesaBotAtual = 0;
        carta.defesaBotPlanejada = 0;
        Suporte.ocultarAcaoBot(carta);
    }

    private void causarDanoMenorVidaInimigos(ContextoHabilidade contexto, int dano) {
        List<CartaBase> cartasMenorVida = getCartasMenorVidaInimigas(contexto);
        if (cartasMenorVida.isEmpty()) {
            return;
        }

        for (CartaBase carta : cartasMenorVida) {
            aplicarDano(carta, dano);
        }
    }

    private void causarDanoMenorVidaInimigosComToxic(ContextoHabilidade contexto, int dano) {
        List<PlanoDano> planos = reservarDanos(contexto, getCartasMenorVidaInimigas(contexto), dano);
        if (planos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }

        int[] animacoesPendentes = {planos.size()};
        Runnable finalizarAlvo = () -> {
            animacoesPendentes[0] -= 1;
            if (animacoesPendentes[0] <= 0) {
                finalizarHabilidade(contexto);
            }
        };

        for (PlanoDano plano : planos) {
            CartaBase alvo = plano.carta;
            Runnable aplicarDanoDepoisDoToxic = () -> aplicarDanoComTexto(plano, () -> {
                if (contexto.onDanoAplicado != null) {
                    contexto.onDanoAplicado.run();
                }
                finalizarAlvo.run();
            });

            if (animacao == null) {
                aplicarDanoDepoisDoToxic.run();
            } else {
                animacao.animToxic(alvo, aplicarDanoDepoisDoToxic);
            }
        }
    }

    private void animarCaveirasBaunicaA(ContextoHabilidade contexto) {
        int dano = getDanoCarta(contexto);
        List<PlanoDano> planos = reservarDanos(contexto, getCartasInimigas(contexto), dano);
        if (planos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }

        if (animacao == null) {
            causarDanoInimigosBaunicaA(contexto, planos);
            return;
        }

        animacao.animCaveirasBaunicaA(
                getCartasDosPlanos(planos),
                () -> causarDanoInimigosBaunicaA(contexto, planos),
                null
        );
    }

    private void causarDanoInimigosBaunicaA(ContextoHabilidade contexto, List<PlanoDano> planos) {
        if (planos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }

        int[] danosPendentes = {planos.size()};
        Runnable finalizarAlvo = () -> {
            danosPendentes[0] -= 1;
            if (danosPendentes[0] <= 0) {
                finalizarHabilidade(contexto);
            }
        };

        for (PlanoDano plano : planos) {
            Runnable aplicarDanoEscalonado = () -> aplicarDanoComTexto(plano, () -> {
                if (contexto.onDanoAplicado != null) {
                    contexto.onDanoAplicado.run();
                }
                finalizarAlvo.run();
            }, false);

            aplicarDanoEscalonado.run();
        }
    }

    private void animarMorcegosDalcurA(ContextoHabilidade contexto) {
        animarProjetisDalcurA(contexto, false);
    }

    /** Magias: o dano vai direto no minion principal (no Vórtice, no alvo escolhido). */
    private void animarMagiaDireta(ContextoHabilidade contexto) {
        String nome = contexto.cartaJogada != null && contexto.cartaJogada.nome != null
                ? contexto.cartaJogada.nome.trim().toLowerCase(java.util.Locale.ROOT) : "";
        switch (nome) {
            case "magia1":
                lancarEspiritoDoBosque(contexto);
                break;
            case "magia2":
                lancarSombraDaMata(contexto);
                break;
            default:
                lancarVortice(contexto);
                break;
        }
    }

    /** Conta etapas pendentes (golpes, textos, fim da animação); a carta finaliza quando todas acabam. */
    private Runnable contadorFinal(ContextoHabilidade contexto, int etapas) {
        int[] pendentes = {etapas};
        boolean[] avisouDano = {false};
        return () -> {
            pendentes[0] -= 1;
            if (pendentes[0] > 0) {
                return;
            }
            if (!avisouDano[0] && contexto.onDanoAplicado != null) {
                avisouDano[0] = true;
                contexto.onDanoAplicado.run();
            }
            finalizarHabilidade(contexto);
        };
    }

    /** Espírito do Bosque (magia1): X de dano no minion e cura X da vida do herói. */
    private void lancarEspiritoDoBosque(ContextoHabilidade contexto) {
        int valor = getDanoCarta(contexto);
        CartaBase alvo = getMinionPrincipal(contexto);
        PlanoDano plano = alvo != null ? reservarDano(contexto, alvo, valor) : null;
        CartaBase heroi = contexto.heroiJogador;
        if (plano == null) {
            finalizarHabilidade(contexto);
            return;
        }
        // Etapas: dano aplicado, cura aplicada, fim da animação.
        Runnable etapa = contadorFinal(contexto, 3);
        boolean[] curou = {false};
        Runnable curar = () -> {
            if (curou[0]) return;
            curou[0] = true;
            aplicarCuraComTexto(heroi, valor, etapa);
        };
        if (animacao == null) {
            aplicarDanoComTexto(plano, etapa);
            curar.run();
            etapa.run();
            return;
        }
        List<CartaBase> alvos = new ArrayList<>();
        alvos.add(plano.carta);
        animacao.animMagiaCarta(com.games.herti.Ferramentas.MagiaCartaView.ESPIRITO, heroi, alvos,
                new com.games.herti.Ferramentas.MagiaCartaView.Eventos() {
                    @Override
                    public void aoGolpe(int indice) {
                        if (indice == 0) aplicarDanoComTexto(plano, etapa);
                    }

                    @Override
                    public void aoRetorno() {
                        curar.run();
                    }

                    @Override
                    public void aoFim() {
                        curar.run();   // garante a cura se a animação não chegou ao retorno
                        etapa.run();
                    }
                });
    }

    /**
     * Sombra da Mata (magia2): a sombra ataca 2 vezes, X de dano cada: primeiro no minion, depois na
     * unidade inimiga com menos vida (pode ser o próprio minion de novo).
     */
    private void lancarSombraDaMata(ContextoHabilidade contexto) {
        int valor = getDanoCarta(contexto);
        CartaBase primeiro = getMinionPrincipal(contexto);
        PlanoDano plano1 = primeiro != null ? reservarDano(contexto, primeiro, valor) : null;
        CartaBase segundo = null;
        int menor = Integer.MAX_VALUE;
        for (CartaBase c : getCartasInimigas(contexto)) {
            int v = estadoCombate.vidaLogica(c);
            if (v < menor) {
                menor = v;
                segundo = c;
            }
        }
        PlanoDano plano2 = segundo != null ? reservarDano(contexto, segundo, valor) : null;
        if (plano1 == null && plano2 == null) {
            finalizarHabilidade(contexto);
            return;
        }
        Runnable etapa = contadorFinal(contexto, 3);
        boolean[] feito = {false, false};
        Runnable golpe1 = () -> {
            if (feito[0]) return;
            feito[0] = true;
            aplicarDanoComTexto(plano1, etapa);
        };
        Runnable golpe2 = () -> {
            if (feito[1]) return;
            feito[1] = true;
            aplicarDanoComTexto(plano2, etapa);
        };
        if (animacao == null) {
            golpe1.run();
            golpe2.run();
            etapa.run();
            return;
        }
        List<CartaBase> alvos = new ArrayList<>();
        alvos.add(plano1 != null ? plano1.carta : plano2.carta);
        if (plano2 != null && plano2.carta != alvos.get(0)) {
            alvos.add(plano2.carta);
        }
        animacao.animMagiaCarta(com.games.herti.Ferramentas.MagiaCartaView.SOMBRA, contexto.heroiJogador, alvos,
                new com.games.herti.Ferramentas.MagiaCartaView.Eventos() {
                    @Override
                    public void aoGolpe(int indice) {
                        if (indice == 0) golpe1.run(); else golpe2.run();
                    }

                    @Override
                    public void aoFim() {
                        golpe1.run();
                        golpe2.run();
                        etapa.run();
                    }
                });
    }

    /**
     * Vórtice (carta_magia3): X de dano só na unidade escolhida com a flecha de mira e remove todas as
     * ações dela neste turno. As ações saem antes do dano: a defesa não bloqueia este golpe e a
     * armadura de fogo não devolve dano.
     */
    private void lancarVortice(ContextoHabilidade contexto) {
        CartaBase alvo = contexto.cartaJogada != null ? contexto.cartaJogada.alvoSelecionado : null;
        PlanoDano plano = reservarDano(contexto, alvo, getDanoCarta(contexto));
        if (plano == null) {
            finalizarHabilidade(contexto);
            return;
        }
        Runnable etapa = contadorFinal(contexto, 2);
        boolean[] feito = {false};
        Runnable golpe = () -> {
            if (feito[0]) return;
            feito[0] = true;
            removerAcaoAtual(plano.carta);
            aplicarDanoComTexto(plano, etapa);
        };
        if (animacao == null) {
            golpe.run();
            etapa.run();
            return;
        }
        animacao.animMagiaCarta(com.games.herti.Ferramentas.MagiaCartaView.VORTICE, contexto.heroiJogador,
                java.util.Collections.singletonList(plano.carta),
                new com.games.herti.Ferramentas.MagiaCartaView.Eventos() {
                    @Override
                    public void aoGolpe(int indice) {
                        golpe.run();
                    }

                    @Override
                    public void aoFim() {
                        golpe.run();
                        etapa.run();
                    }
                });
    }

    /** O minion da fase (minion1..6); sem ele vivo, o primeiro inimigo vivo. */
    private CartaBase getMinionPrincipal(ContextoHabilidade contexto) {
        List<CartaBase> vivos = getCartasInimigas(contexto);
        for (CartaBase inimigo : vivos) {
            String nome = inimigo.nome != null ? inimigo.nome.toLowerCase(java.util.Locale.ROOT) : "";
            if (nome.startsWith("minion") || "chefe".equals(inimigo.tipo)) {
                return inimigo;
            }
        }
        return vivos.isEmpty() ? null : vivos.get(0);
    }

    private void animarEspiritosBaunicaB(ContextoHabilidade contexto) {
        animarProjetisDalcurA(contexto, true);
    }

    private void animarProjetisDalcurA(ContextoHabilidade contexto, boolean usarEspirito) {
        int dano = getDanoCarta(contexto);
        if (getCartasInimigas(contexto).isEmpty() || dano <= 0) {
            finalizarHabilidade(contexto);
            return;
        }

        List<PlanoDano> planos = escolherAlvosMorcegosDalcurA(contexto, dano,
                usarEspirito ? QTD_ESPIRITOS_BAUNICA_B : QTD_MORCEGOS_DALCUR_A);
        if (planos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }

        int[] morcegosPendentes = {planos.size()};
        Runnable finalizarMorcego = () -> {
            morcegosPendentes[0] -= 1;
            if (morcegosPendentes[0] <= 0) {
                finalizarHabilidade(contexto);
            }
        };

        for (int i = 0; i < planos.size(); i++) {
            PlanoDano plano = planos.get(i);
            CartaBase alvo = plano.carta;
            int ordem = i;
            Runnable aplicarDanoDepoisDoMorcego = usarEspirito
                    ? () -> aplicarDanoComTexto(plano, () -> {
                        if (contexto.onDanoAplicado != null) {
                            contexto.onDanoAplicado.run();
                        }
                        finalizarMorcego.run();
                    })
                    : () -> morderComSanguessuga(contexto, plano, finalizarMorcego);

            if (animacao == null) {
                aplicarDanoDepoisDoMorcego.run();
            } else {
                if (usarEspirito) {
                    animacao.animEspiritoBaunicaB(alvo, ordem, aplicarDanoDepoisDoMorcego);
                } else {
                    animacao.animMorcegoDalcurA(alvo, ordem, aplicarDanoDepoisDoMorcego);
                }
            }
        }
    }

    private void animarDalcurB(ContextoHabilidade contexto) {
        int valor = Math.max(1, getDanoCarta(contexto));
        List<CartaBase> inimigosVivos = getCartasInimigas(contexto);
        CartaBase alvo = inimigosVivos.isEmpty() ? null : inimigosVivos.get(random.nextInt(inimigosVivos.size()));
        PlanoDano planoDano = alvo != null ? reservarDano(contexto, alvo, valor) : null;

        int animacoes = (planoDano != null ? 1 : 0) + (contexto.heroiJogador != null ? 1 : 0);
        if (animacoes == 0) {
            finalizarHabilidade(contexto);
            return;
        }

        int[] pendentes = {animacoes};
        Runnable finalizarAnimacao = () -> {
            pendentes[0] -= 1;
            if (pendentes[0] <= 0) {
                finalizarHabilidade(contexto);
            }
        };

        if (planoDano != null) {
            Runnable aplicarDano = () -> aplicarDanoComTexto(planoDano, () -> {
                if (contexto.onDanoAplicado != null) {
                    contexto.onDanoAplicado.run();
                }
                finalizarAnimacao.run();
            });
            animarBl03OuExecutar(planoDano.carta, aplicarDano);
        }

        if (contexto.heroiJogador != null) {
            Runnable aplicarCura = () -> aplicarCuraComTexto(contexto.heroiJogador, valor, finalizarAnimacao);
            animarBl03OuExecutar(contexto.heroiJogador, aplicarCura);
        }
    }

    private void animarMachado(ContextoHabilidade contexto) {
        int dano = getDanoCarta(contexto);
        List<CartaBase> alvosAnimacao = getCartasInimigasDaFileiraReal(contexto, false);
        int impactos = Math.max(1, contexto.cartasJogadasAntesNoTurno + 1);
        List<List<PlanoDano>> planosPorImpacto = new ArrayList<>();
        boolean temDanoReservado = false;
        for (int i = 0; i < impactos; i++) {
            List<PlanoDano> planos = reservarDanos(contexto, getCartasInimigas(contexto), dano);
            planosPorImpacto.add(planos);
            if (!planos.isEmpty()) {
                temDanoReservado = true;
            }
        }

        if (!temDanoReservado) {
            finalizarHabilidade(contexto);
            return;
        }

        if (animacao == null) {
            aplicarImpactosMachado(contexto, planosPorImpacto, () -> finalizarHabilidade(contexto));
            return;
        }

        if (alvosAnimacao.isEmpty()) {
            for (List<PlanoDano> planos : planosPorImpacto) {
                alvosAnimacao = getCartasDosPlanos(planos);
                if (!alvosAnimacao.isEmpty()) {
                    break;
                }
            }
        }

        int[] indiceImpacto = {0};
        int[] impactosPendentes = {planosPorImpacto.size()};
        boolean[] animacaoFinalizada = {false};
        Runnable tentarFinalizar = () -> {
            if (animacaoFinalizada[0] && impactosPendentes[0] <= 0) {
                finalizarHabilidade(contexto);
            }
        };
        Runnable aplicarImpacto = () -> {
            int indice = indiceImpacto[0]++;
            if (indice < 0 || indice >= planosPorImpacto.size()) {
                return;
            }

            List<PlanoDano> planos = planosPorImpacto.get(indice);
            if (planos.isEmpty()) {
                impactosPendentes[0] -= 1;
                tentarFinalizar.run();
                return;
            }

            aplicarDanoSouzarB(contexto, planos, () -> {
                impactosPendentes[0] -= 1;
                tentarFinalizar.run();
            });
        };
        Runnable finalizarAnimacao = () -> {
            animacaoFinalizada[0] = true;
            tentarFinalizar.run();
        };
        animacao.animMachadoEspadaCeu(alvosAnimacao, contexto.cartasJogadasAntesNoTurno, aplicarImpacto, finalizarAnimacao);
    }

    private void aplicarImpactosMachado(ContextoHabilidade contexto, List<List<PlanoDano>> planosPorImpacto,
                                        Runnable onComplete) {
        if (planosPorImpacto == null || planosPorImpacto.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int[] indice = {0};
        Runnable[] aplicarProximo = new Runnable[1];
        aplicarProximo[0] = () -> {
            if (indice[0] >= planosPorImpacto.size()) {
                if (onComplete != null) {
                    onComplete.run();
                }
                return;
            }

            List<PlanoDano> planos = planosPorImpacto.get(indice[0]++);
            if (planos.isEmpty()) {
                aplicarProximo[0].run();
                return;
            }

            aplicarDanoSouzarB(contexto, planos, aplicarProximo[0]);
        };
        aplicarProximo[0].run();
    }

    /** Fantasma: dano em cada unidade de uma fileira inimiga sorteada entre as que têm alguém. */
    private void animarFantasma(ContextoHabilidade contexto) {
        int dano = getDanoCarta(contexto);
        boolean fileiraDeCima = escolherFileiraSouzarB(contexto);
        List<PlanoDano> planos = reservarDanos(contexto, getCartasInimigasDaFileira(contexto, fileiraDeCima), dano);
        if (planos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }

        boolean[] animacaoConcluida = {animacao == null};
        boolean[] danoConcluido = {false};
        Runnable tentarFinalizar = () -> {
            if (animacaoConcluida[0] && danoConcluido[0]) {
                finalizarHabilidade(contexto);
            }
        };
        Runnable aplicarDano = () -> aplicarDanoSouzarB(contexto, planos, () -> {
            danoConcluido[0] = true;
            tentarFinalizar.run();
        });
        if (animacao == null) {
            aplicarDano.run();
            return;
        }

        animacao.animFantasma(getCartasDosPlanos(planos), aplicarDano, () -> {
            animacaoConcluida[0] = true;
            tentarFinalizar.run();
        });
    }

    /**
     * Clava: alvo único escolhido com a flecha de mira. O golpe é normal: a defesa do alvo absorve
     * primeiro e o resto sai da vida. A animação acerta só esse alvo.
     */
    /** Clava: remove a defesa da unidade escolhida e, no mesmo impacto, causa o dano (entra inteiro na vida). */
    private void animarClava(ContextoHabilidade contexto) {
        CartaBase alvo = contexto.cartaJogada != null ? contexto.cartaJogada.alvoSelecionado : null;
        PlanoDano plano = reservarDano(contexto, alvo, getDanoCarta(contexto));
        if (plano == null) {
            finalizarHabilidade(contexto);
            return;
        }

        boolean[] animacaoConcluida = {animacao == null};
        boolean[] efeitoConcluido = {false};
        Runnable tentarFinalizar = () -> {
            if (animacaoConcluida[0] && efeitoConcluido[0]) {
                finalizarHabilidade(contexto);
            }
        };
        boolean[] impactoAplicado = {false};
        Runnable aplicarImpacto = () -> {
            if (impactoAplicado[0]) {
                return;
            }
            impactoAplicado[0] = true;
            derreterDefesa(plano.carta);
            aplicarDanoComTexto(plano, () -> {
                if (contexto.onDanoAplicado != null) {
                    contexto.onDanoAplicado.run();
                }
                efeitoConcluido[0] = true;
                tentarFinalizar.run();
            });
        };

        if (animacao == null) {
            aplicarImpacto.run();
            return;
        }

        boolean fileiraDeCima = getCartasInimigasDaFileira(contexto, true).contains(plano.carta);
        animacao.animClava(fileiraDeCima, java.util.Collections.singletonList(plano.carta), aplicarImpacto, () -> {
            animacaoConcluida[0] = true;
            tentarFinalizar.run();
        });
    }

    private void aplicarDanoClavaIgnorandoDefesa(ContextoHabilidade contexto, List<PlanoDano> planos,
                                                 Runnable onComplete) {
        if (planos.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int[] pendentes = {planos.size()};
        Runnable finalizarAlvo = () -> {
            pendentes[0] -= 1;
            if (pendentes[0] <= 0 && onComplete != null) {
                onComplete.run();
            }
        };

        for (PlanoDano plano : planos) {
            int defesaOriginal = Math.max(0, plano.carta.defesaBotAtual);
            plano.carta.defesaBotAtual = 0;
            aplicarDanoComTexto(plano, () -> {
                if (!plano.carta.cemiterio) {
                    plano.carta.defesaBotAtual = defesaOriginal;
                }
                if (contexto.onDanoAplicado != null) {
                    contexto.onDanoAplicado.run();
                }
                finalizarAlvo.run();
            });
        }
    }

    /**
     * Sanguessuga (Morcegos): a mordida causa o dano e cura o herói na metade do que realmente
     * entrou na vida da unidade. O que a defesa absorver não conta (defesa cheia = nenhuma cura).
     */
    private void morderComSanguessuga(ContextoHabilidade contexto, PlanoDano plano, Runnable onFim) {
        CartaBase alvo = plano.carta;
        CartaBase heroi = contexto.heroiJogador;
        int[] etapas = {2};
        Runnable etapa = () -> {
            etapas[0] -= 1;
            if (etapas[0] == 0 && onFim != null) {
                onFim.run();
            }
        };
        int vidaAntes = cartaVivaReal(alvo) ? Math.max(0, alvo.vida) : 0;
        aplicarDanoComTexto(plano, () -> {
            if (contexto.onDanoAplicado != null) {
                contexto.onDanoAplicado.run();
            }
            etapa.run();
        });
        int danoNaVida = Math.max(0, vidaAntes - Math.max(0, alvo.vida));
        int cura = danoNaVida / 2;
        if (cura <= 0 || heroi == null || heroi.cemiterio) {
            etapa.run();
            return;
        }
        if (animacao == null) {
            aplicarCuraComTexto(heroi, cura, etapa);
            return;
        }
        animacao.animDrenoVida(alvo, heroi, () -> aplicarCuraComTexto(heroi, cura, etapa));
    }

    private List<PlanoDano> escolherAlvosMorcegosDalcurA(ContextoHabilidade contexto, int dano, int quantidade) {
        List<PlanoDano> planos = new ArrayList<>();
        for (int i = 0; i < quantidade; i++) {
            List<CartaBase> candidatos = getCartasInimigas(contexto);

            if (candidatos.isEmpty()) {
                break;
            }

            CartaBase alvo = candidatos.get(random.nextInt(candidatos.size()));
            PlanoDano plano = reservarDano(contexto, alvo, dano);
            if (plano != null) {
                planos.add(plano);
            }
        }

        return planos;
    }

    private void animarSouzarB(ContextoHabilidade contexto) {
        int dano = getDanoCarta(contexto);
        boolean fileiraDeCima = escolherFileiraSouzarB(contexto);
        List<PlanoDano> planos = reservarDanos(contexto, getCartasInimigasDaFileira(contexto, fileiraDeCima), dano);
        boolean[] animacaoConcluida = {animacao == null};
        boolean[] danoConcluido = {false};

        Runnable tentarFinalizar = () -> {
            if (animacaoConcluida[0] && danoConcluido[0]) {
                finalizarHabilidade(contexto);
            }
        };

        Runnable aplicarDanoNaMetade = () -> aplicarDanoSouzarB(contexto, planos, () -> {
            danoConcluido[0] = true;
            tentarFinalizar.run();
        });

        if (animacao == null) {
            aplicarDanoNaMetade.run();
            return;
        }

        animacao.animSouzarB(fileiraDeCima, getCartasDosPlanos(planos), aplicarDanoNaMetade, () -> {
            animacaoConcluida[0] = true;
            tentarFinalizar.run();
        });
    }

    /** Martelo: dano só na unidade escolhida e remove o ataque que ela faria neste turno. */
    private void animarSouzarA(ContextoHabilidade contexto) {
        CartaBase alvo = contexto.cartaJogada != null ? contexto.cartaJogada.alvoSelecionado : null;
        PlanoDano plano = reservarDano(contexto, alvo, getDanoCarta(contexto));
        if (plano == null) {
            finalizarHabilidade(contexto);
            return;
        }
        Runnable etapa = contadorFinal(contexto, 1);
        Runnable aplicarImpacto = () -> {
            aplicarDanoComTexto(plano, etapa);
            removerAtaque(plano.carta);
        };
        if (animacao == null) {
            aplicarImpacto.run();
            return;
        }
        animacao.animMartelo(plano.carta, aplicarImpacto);
    }

    /** Tira só o ataque deste turno, se a unidade tiver um; as outras ações dela continuam. */
    private void removerAtaque(CartaBase carta) {
        if (!cartaVivaReal(carta)
                || !com.games.herti.GameController.AcoesBot.tem(carta, HabilidadeUnidade.ATAQUE)) {
            return;
        }
        carta.ataqueDesarmado = true;
        Suporte.ocultarAcaoBot(carta, HabilidadeUnidade.ATAQUE);
    }

    /**
     * Cetro Vampírico: dano em todas as unidades inimigas e cura o herói no total causado, tanto na
     * vida quanto na defesa delas.
     */
    private void animarCetroVampirico(ContextoHabilidade contexto) {
        List<PlanoDano> planos = reservarDanos(contexto, getCartasInimigas(contexto), getDanoCarta(contexto));
        if (planos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }

        CartaBase heroi = contexto.heroiJogador;
        List<CartaBase> sugadas = new ArrayList<>();
        int[] cura = {0};
        int[] etapas = {2};
        Runnable etapa = () -> {
            etapas[0] -= 1;
            if (etapas[0] == 0) {
                finalizarHabilidade(contexto);
            }
        };
        Animacao.OrbesVampiricos orbes = new Animacao.OrbesVampiricos() {
            @Override
            public void aoImpacto() {
                int[] antes = new int[planos.size()];
                for (int i = 0; i < antes.length; i++) {
                    antes[i] = vidaMaisDefesa(planos.get(i).carta);
                }
                aplicarDanoSouzarA(contexto, planos, etapa);
                for (int i = 0; i < antes.length; i++) {
                    CartaBase alvo = planos.get(i).carta;
                    int causado = antes[i] - vidaMaisDefesa(alvo);
                    if (causado > 0) {
                        cura[0] += causado;
                        sugadas.add(alvo);
                    }
                }
            }

            @Override
            public boolean levaVida(CartaBase carta) {
                return sugadas.contains(carta);
            }

            @Override
            public void aoCurar() {
                aplicarCuraComTexto(heroi, cura[0], etapa);
            }
        };
        if (animacao == null) {
            orbes.aoImpacto();
            orbes.aoCurar();
            return;
        }

        animacao.animCetroVampirico(getCartasDosPlanos(planos), heroi, orbes);
    }

    private static int vidaMaisDefesa(CartaBase carta) {
        return carta == null ? 0 : Math.max(0, carta.vida) + Math.max(0, carta.defesaBotAtual);
    }

    private void animarVeigarB(ContextoHabilidade contexto) {
        int dano = getDanoCarta(contexto);
        List<PlanoDano> planos = reservarDanos(contexto, getCartasInimigasDaFileira(contexto, false), dano);
        if (planos.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }

        if (animacao == null) {
            aplicarDanoSouzarB(contexto, planos, () -> finalizarHabilidade(contexto));
            return;
        }

        boolean[] animacaoConcluida = {false};
        boolean[] danoConcluido = {false};

        Runnable tentarFinalizar = () -> {
            if (animacaoConcluida[0] && danoConcluido[0]) {
                finalizarHabilidade(contexto);
            }
        };

        Runnable aplicarDanoNoImpacto = () -> aplicarDanoSouzarB(contexto, planos, () -> {
            danoConcluido[0] = true;
            tentarFinalizar.run();
        });

        animacao.animPedrasVeigarA(getCartasDosPlanos(planos), aplicarDanoNoImpacto, () -> {
            animacaoConcluida[0] = true;
            tentarFinalizar.run();
        });
    }

    private void animarVeigarA(ContextoHabilidade contexto) {
        if (contexto.maoJogador == null || contexto.maoJogador.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }

        int multiplicador = Math.max(1, getDanoCarta(contexto));
        List<CartaBase> cartasBuffadas = new ArrayList<>();
        for (CartaBase cartaMao : contexto.maoJogador) {
            if (cartaMao != null && !cartaMao.cemiterio) {
                cartaMao.bonusEfeitoVeigarA += multiplicador;
                cartasBuffadas.add(cartaMao);
            }
        }

        if (animacao == null || cartasBuffadas.isEmpty()) {
            finalizarHabilidade(contexto);
            return;
        }

        animacao.animBuffMaoVeigarA(cartasBuffadas, () -> finalizarHabilidade(contexto));
    }

    private void animarInjecao(ContextoHabilidade contexto) {
        if (animacao != null) {
            animacao.animRunaInjecao();
        }

        finalizarHabilidade(contexto);
    }

    private void aplicarDanoSouzarA(ContextoHabilidade contexto, List<PlanoDano> planos,
                                    Runnable onComplete) {
        if (planos.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int[] danosPendentes = {planos.size()};
        Runnable finalizarAlvo = () -> {
            danosPendentes[0] -= 1;
            if (danosPendentes[0] <= 0 && onComplete != null) {
                onComplete.run();
            }
        };

        for (PlanoDano plano : planos) {
            aplicarDanoComTexto(plano, () -> {
                if (contexto.onDanoAplicado != null) {
                    contexto.onDanoAplicado.run();
                }
                finalizarAlvo.run();
            });
        }
    }

    private void aplicarDanoSouzarB(ContextoHabilidade contexto, List<PlanoDano> planos,
                                    Runnable onComplete) {
        if (planos.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int[] danosPendentes = {planos.size()};
        Runnable finalizarAlvo = () -> {
            danosPendentes[0] -= 1;
            if (danosPendentes[0] <= 0 && onComplete != null) {
                onComplete.run();
            }
        };

        for (PlanoDano plano : planos) {
            aplicarDanoComTexto(plano, () -> {
                if (contexto.onDanoAplicado != null) {
                    contexto.onDanoAplicado.run();
                }
                finalizarAlvo.run();
            });
        }
    }

    // ===================== Colmeia (belia_a) =====================

    private void ativarColmeia(ContextoHabilidade contexto) {
        danoAbelha = colmeiaAtiva ? Math.max(danoAbelha, getDanoCarta(contexto)) : Math.max(1, getDanoCarta(contexto));
        colmeiaAtiva = true;
        if (animacao == null) {
            finalizarHabilidade(contexto);
            return;
        }
        animacao.ativarColmeia(contexto.heroiJogador, () -> finalizarHabilidade(contexto));
    }

    /** Chamado a cada dano numa carta: com a Colmeia ativa, uma abelha vai picar a unidade inimiga. */
    private void aoUnidadeSofrerDano(CartaBase carta) {
        ContextoHabilidade ctx = contextoEmJogo;
        if (!colmeiaAtiva || aplicandoPicada || ctx == null || carta == null
                || carta == ctx.heroiJogador || ctx.inimigos == null || !ctx.inimigos.contains(carta)) {
            return;
        }
        // A abelha só pica a própria unidade que sofreu o dano. Se ela já caiu (ou vai cair com o
        // dano que já está a caminho), não sai abelha: nunca troca de alvo.
        CartaBase alvo = carta;
        PlanoDano plano = cartaViva(alvo) ? reservarDano(ctx, alvo, danoAbelha) : null;
        if (plano == null) {
            return;
        }
        abelhasEmVoo += 1;
        long agora = com.games.herti.Ferramentas.RelogioAnim.agora();
        long saida = Math.max(agora, proximaSaidaAbelhaMs);
        proximaSaidaAbelhaMs = saida + 110L;   // várias de uma vez saem em fila
        Runnable picar = () -> {
            aplicandoPicada = true;
            try {
                aplicarDanoComTexto(plano, this::abelhaPicou, true);
            } finally {
                aplicandoPicada = false;
            }
        };
        if (animacao == null) {
            picar.run();
        } else {
            animacao.enviarAbelha(alvo, saida - agora, picar);
        }
    }

    private void abelhaPicou() {
        abelhasEmVoo = Math.max(0, abelhasEmVoo - 1);
        if (abelhasEmVoo > 0 || esperandoAbelhas.isEmpty()) {
            return;
        }
        List<Runnable> pendentes = new ArrayList<>(esperandoAbelhas);
        esperandoAbelhas.clear();
        for (Runnable r : pendentes) {
            r.run();
        }
    }

    // ===================== Flor Vital (belia_b) =====================

    /** Um campo de mato cresce sobre a barra do jogador; até o fim do turno toda cura nele ganha bônus. */
    private void ativarCampoFlor(ContextoHabilidade contexto) {
        int bonus = Math.max(1, getDanoCarta(contexto));
        bonusCuraFlor = campoFlorAtivo ? Math.max(bonusCuraFlor, bonus) : bonus;
        campoFlorAtivo = true;
        if (animacao == null) {
            finalizarHabilidade(contexto);
            return;
        }
        animacao.ativarCampoFlor(() -> finalizarHabilidade(contexto));
    }

    /** Cura que o jogador recebe, já com o bônus do campo da Flor Vital (com animação do bônus). */
    private int curaComBonusFlor(CartaBase carta, int cura) {
        if (!campoFlorAtivo || carta == null || cura <= 0 || !"heroi".equals(carta.tipo)) {
            return cura;
        }
        if (animacao != null) {
            animacao.bencaoCampoFlor(carta);
        }
        return cura + bonusCuraFlor;
    }

    private boolean escolherFileiraSouzarB(ContextoHabilidade contexto) {
        boolean temCima = !getCartasInimigasDaFileira(contexto, true).isEmpty();
        boolean temBaixo = !getCartasInimigasDaFileira(contexto, false).isEmpty();

        if (temCima && temBaixo) {
            return random.nextBoolean();
        }

        return temCima;
    }

    private List<CartaBase> getCartasInimigasDaFileira(ContextoHabilidade contexto, boolean fileiraDeCima) {
        List<CartaBase> cartas = new ArrayList<>();
        if (contexto.inimigos == null) {
            return cartas;
        }

        int inicio = fileiraDeCima ? 3 : 0;
        int fim = fileiraDeCima ? 5 : 2;

        for (int i = inicio; i <= fim && i < contexto.inimigos.size(); i++) {
            CartaBase inimigo = contexto.inimigos.get(i);
            if (cartaViva(inimigo)) {
                cartas.add(inimigo);
            }
        }

        return cartas;
    }

    private List<CartaBase> getCartasInimigasDaFileiraReal(ContextoHabilidade contexto, boolean fileiraDeCima) {
        List<CartaBase> cartas = new ArrayList<>();
        if (contexto.inimigos == null) {
            return cartas;
        }

        int inicio = fileiraDeCima ? 3 : 0;
        int fim = fileiraDeCima ? 5 : 2;
        for (int i = inicio; i <= fim && i < contexto.inimigos.size(); i++) {
            CartaBase inimigo = contexto.inimigos.get(i);
            if (cartaVivaReal(inimigo)) {
                cartas.add(inimigo);
            }
        }

        return cartas;
    }

    private List<CartaBase> getCartasMenorVidaInimigas(ContextoHabilidade contexto) {
        List<CartaBase> cartasVivas = getCartasInimigas(contexto);
        List<CartaBase> cartasMenorVida = new ArrayList<>();
        if (cartasVivas.isEmpty()) {
            return cartasMenorVida;
        }

        int menorVida = Integer.MAX_VALUE;
        for (CartaBase carta : cartasVivas) {
            menorVida = Math.min(menorVida, estadoCombate.vidaLogica(carta));
        }

        for (CartaBase carta : cartasVivas) {
            if (estadoCombate.vidaLogica(carta) == menorVida) {
                cartasMenorVida.add(carta);
            }
        }

        return cartasMenorVida;
    }

    private List<CartaBase> getCartasInimigas(ContextoHabilidade contexto) {
        List<CartaBase> cartas = new ArrayList<>();

        if (contexto.inimigos != null) {
            for (CartaBase inimigo : contexto.inimigos) {
                if (cartaViva(inimigo)) {
                    cartas.add(inimigo);
                }
            }
        }

        return cartas;
    }

    private boolean cartaViva(CartaBase carta) {
        return estadoCombate.cartaVivaLogica(carta);
    }

    private boolean cartaVivaReal(CartaBase carta) {
        return carta != null && !carta.ehApoioInimigo() && !carta.cemiterio && !carta.aguardandoEntradaHorda && carta.vida > 0;
    }

    /** Aplica a cura e devolve quanto curou de fato (a vida do jogador nunca passa da vida máxima da fase). */
    private int aplicarCura(CartaBase carta, int cura) {
        if (carta == null || carta.cemiterio || cura <= 0) {
            return 0;
        }

        int antes = carta.vida;
        carta.vida += cura;
        if ("heroi".equals(carta.tipo)) {
            int maxima = carta.vidaMaxima > 0 ? carta.vidaMaxima : Baralho.VIDA_JOGADOR;
            carta.vida = Math.min(carta.vida, Math.max(antes, maxima));
        }
        cura = carta.vida - antes;
        Tipo.getTxt(
                carta.tipo,
                carta.recarga,
                carta.vida,
                carta.txt(CartaBase.TXT_COOLDOWN),
                carta.txt(CartaBase.TXT_PODER),
                carta.view(CartaBase.VIEW_COOLDOWN)
        );
        Tipo.atualizarMana(carta);
        return cura;
    }

    private void aplicarDanoDiretoVida(CartaBase carta, int dano) {
        if (!cartaVivaReal(carta) || dano <= 0) {
            return;
        }

        carta.vida = Math.max(0, carta.vida - dano);
        if (carta.vida <= 0) {
            carta.cemiterio = true;
            Suporte.ocultarAcaoBot(carta);
        }

        Tipo.getTxt(
                carta.tipo,
                carta.recarga,
                carta.vida,
                carta.txt(CartaBase.TXT_COOLDOWN),
                carta.txt(CartaBase.TXT_PODER),
                carta.view(CartaBase.VIEW_COOLDOWN)
        );
        Tipo.atualizarMana(carta);
    }

    private void aplicarCuraComTexto(CartaBase carta, int cura, Runnable onCuraAplicada) {
        if (carta == null || carta.cemiterio || cura <= 0) {
            if (onCuraAplicada != null) {
                onCuraAplicada.run();
            }
            return;
        }

        cura = curaComBonusFlor(carta, cura);
        if ("heroi".equals(carta.tipo) && efeitosMinionListener != null
                && efeitosMinionListener.curaViraDano(cura)) {
            if (onCuraAplicada != null) {
                onCuraAplicada.run();
            }
            return;
        }
        cura = aplicarCura(carta, cura);

        // Vida já cheia: nada curou, então não mostra "+0".
        if (animacao == null || cura <= 0) {
            if (onCuraAplicada != null) {
                onCuraAplicada.run();
            }
            return;
        }

        animacao.animText(carta, cura, "verde", onCuraAplicada, true);
    }

    private void animarMana(ContextoHabilidade contexto) {
        if (contexto.heroiJogador == null) {
            finalizarHabilidade(contexto);
            return;
        }

        // A mana entra na hora; o brilho toca junto e a ação termina quando ele acaba.
        contexto.heroiJogador.mana += getDanoCarta(contexto);
        Tipo.atualizarMana(contexto.heroiJogador);
        Runnable aplicarMana = () -> finalizarHabilidade(contexto);

        View viewAnim = contexto.heroiJogador.view(CartaBase.VIEW_ANIM);
        if (animacao == null || viewAnim == null) {
            aplicarMana.run();
            return;
        }

        animacao.animPassiva(viewAnim, Sprites.manaUpFrames, TEMPO_FRAME_DALCUR_B_MS, aplicarMana);
    }

    private void animarPocao(ContextoHabilidade contexto) {
        if (contexto.heroiJogador == null) {
            finalizarHabilidade(contexto);
            return;
        }

        // A cura entra na hora em que a carta é jogada; o brilho toca junto e a ação termina
        // quando os dois acabam (antes a vida só subia depois do brilho inteiro).
        View viewAnim = contexto.heroiJogador.view(CartaBase.VIEW_ANIM);
        boolean comBrilho = animacao != null && viewAnim != null;
        final int[] pendentes = {comBrilho ? 2 : 1};
        Runnable etapa = () -> {
            pendentes[0]--;
            if (pendentes[0] == 0) finalizarHabilidade(contexto);
        };
        aplicarCuraComTexto(contexto.heroiJogador, getDanoCarta(contexto), etapa);
        if (comBrilho) {
            animacao.animPassiva(viewAnim, Sprites.healthUpFrames, TEMPO_FRAME_DALCUR_B_MS, etapa);
        }
    }

    private void animarBl03OuExecutar(CartaBase carta, Runnable onEnd) {
        View viewAnim = carta != null ? carta.view(CartaBase.VIEW_ANIM) : null;
        if (animacao == null || viewAnim == null) {
            if (onEnd != null) {
                onEnd.run();
            }
            return;
        }

        animacao.animPassiva(viewAnim, Sprites.bl03Frames, TEMPO_FRAME_DALCUR_B_MS, onEnd, criarFiltroRoxoDalcurB());
    }

    private ColorMatrixColorFilter criarFiltroRoxoDalcurB() {
        return new ColorMatrixColorFilter(new float[]{
                0.75f, 0f, 0.25f, 0f, 35f,
                0f, 0.25f, 0f, 0f, 0f,
                0.35f, 0f, 1.05f, 0f, 45f,
                0f, 0f, 0f, 1f, 0f
        });
    }

    private PlanoDano reservarDano(CartaBase carta, int dano) {
        return reservarDano(carta, dano, null);
    }

    private PlanoDano reservarDano(ContextoHabilidade contexto, CartaBase carta, int dano) {
        return reservarDano(carta, dano, contexto != null ? contexto.onMorteCausada : null);
    }

    private PlanoDano reservarDano(CartaBase carta, int dano, MorteCartaListener onMorteCausada) {
        if (!cartaViva(carta) || dano <= 0) {
            return null;
        }

        EstadoCombateNovo.ReservaDano reserva = estadoCombate.reservarDano(carta, dano);
        return reserva.vazia() ? null : new PlanoDano(carta, dano, reserva, onMorteCausada);
    }

    private PlanoDano reservarDanoParaZerar(ContextoHabilidade contexto, CartaBase carta) {
        if (!cartaViva(carta)) {
            return null;
        }

        EstadoCombateNovo.ReservaDano reserva = estadoCombate.reservarDanoParaZerar(carta);
        if (reserva.vazia()) {
            return null;
        }

        return new PlanoDano(
                carta,
                Math.max(0, carta.vida),
                reserva,
                contexto != null ? contexto.onMorteCausada : null
        );
    }

    private List<PlanoDano> reservarDanos(List<CartaBase> cartas, int dano) {
        return reservarDanos(cartas, dano, null);
    }

    private List<PlanoDano> reservarDanos(ContextoHabilidade contexto, List<CartaBase> cartas, int dano) {
        return reservarDanos(cartas, dano, contexto != null ? contexto.onMorteCausada : null);
    }

    private List<PlanoDano> reservarDanos(List<CartaBase> cartas, int dano, MorteCartaListener onMorteCausada) {
        List<PlanoDano> planos = new ArrayList<>();
        if (cartas == null || dano <= 0) {
            return planos;
        }

        for (CartaBase carta : cartas) {
            PlanoDano plano = reservarDano(carta, dano, onMorteCausada);
            if (plano != null) {
                planos.add(plano);
            }
        }

        return planos;
    }

    private List<CartaBase> getCartasDosPlanos(List<PlanoDano> planos) {
        List<CartaBase> cartas = new ArrayList<>();
        if (planos == null) {
            return cartas;
        }

        for (PlanoDano plano : planos) {
            if (plano != null && plano.carta != null) {
                cartas.add(plano.carta);
            }
        }

        return cartas;
    }

    private void confirmarReservaDano(PlanoDano plano) {
        if (plano != null) {
            estadoCombate.confirmarDano(plano.reserva);
        }
    }

    private void aplicarDano(CartaBase carta, int dano) {
        aplicarDano(carta, dano, null);
    }

    private void aplicarDano(CartaBase carta, int dano, Runnable onDanoAplicado) {
        aplicarDano(reservarDano(carta, dano), onDanoAplicado);
    }

    private void aplicarDano(PlanoDano plano, Runnable onDanoAplicado) {
        if (plano == null) {
            if (onDanoAplicado != null) {
                onDanoAplicado.run();
            }
            return;
        }

        boolean morreu = aplicarDanoBase(plano.carta, plano.danoVisual);
        confirmarReservaDano(plano);
        finalizarDanoAposMorte(plano, morreu, onDanoAplicado);
    }

    private boolean aplicarDanoBase(CartaBase carta, int dano) {
        boolean atingiu = cartaVivaReal(carta) && dano > 0;
        boolean morreu = aplicarDanoBaseInterno(carta, dano);
        if (atingiu) {
            aoUnidadeSofrerDano(carta);
        }
        return morreu;
    }

    private boolean aplicarDanoBaseInterno(CartaBase carta, int dano) {
        if (!cartaVivaReal(carta) || dano <= 0) {
            return false;
        }

        int danoVida = consumirDefesaBot(carta, dano);
        if (danoVida <= 0) {
            return false;
        }

        int vidaAntes = carta.vida;
        carta.vida = Math.max(0, carta.vida - danoVida);
        boolean morreu = carta.vida <= 0;
        // Minion de fogo com a armadura de fogo ativa: a carta que tira vida dele devolve ao
        // jogador o "Valor efeito" do minion (status_cartas.txt), não o dano da carta jogada.
        if (efeitosMinionListener != null && !carta.acaoCancelada && vidaAntes > carta.vida
                && com.games.herti.GameController.AcoesBot.tem(carta,
                        HabilidadeUnidade.ARMADURA_FOGO)) {
            efeitosMinionListener.aoDanoRefletido(carta, carta.valorEfeito);
        }
        if (efeitosMinionListener != null && !carta.acaoCancelada && vidaAntes > carta.vida
                && com.games.herti.GameController.AcoesBot.tem(carta, HabilidadeUnidade.POLUIR_DECK)) {
            efeitosMinionListener.aoPoluidorFerido(carta);
        }
        if (morreu) {
            carta.cemiterio = true;
            Suporte.ocultarAcaoBot(carta);
            if (animacao != null) {
                animacao.pararMovimentoBotParado(carta);
            }
        }

        Tipo.getTxt(
                carta.tipo,
                carta.recarga,
                carta.vida,
                carta.txt(CartaBase.TXT_COOLDOWN),
                carta.txt(CartaBase.TXT_PODER),
                carta.view(CartaBase.VIEW_COOLDOWN)
        );
        Tipo.atualizarMana(carta);

        return morreu;
    }

    private void finalizarDanoAposMorte(PlanoDano plano, boolean morreu, Runnable onDanoAplicado) {
        CartaBase carta = plano != null ? plano.carta : null;
        if (!morreu) {
            if (onDanoAplicado != null) {
                onDanoAplicado.run();
            }
            return;
        }

        if (plano != null && plano.onMorteCausada != null) {
            plano.onMorteCausada.aoCartaMorreu(carta);
        }
        if (morteCartaListener != null) {
            morteCartaListener.aoCartaMorreu(carta);
        }
        if (animacao == null) {
            if (onDanoAplicado != null) {
                onDanoAplicado.run();
            }
            return;
        }
        destruicoesVisuaisPendentes += 1;
        animacao.animFragmentarCarta(carta, () -> {
            destruicoesVisuaisPendentes = Math.max(0, destruicoesVisuaisPendentes - 1);
            if (onDanoAplicado != null) {
                onDanoAplicado.run();
            }
        });
    }

    private int consumirDefesaBot(CartaBase carta, int dano) {
        if (carta == null || carta.defesaBotAtual <= 0 || dano <= 0) {
            return dano;
        }

        int danoBloqueado = Math.min(carta.defesaBotAtual, dano);
        carta.defesaBotAtual = Math.max(0, carta.defesaBotAtual - danoBloqueado);
        if (com.games.herti.GameController.AcoesBot.tem(carta, HabilidadeUnidade.DEFESA)) {
            if (carta.defesaBotAtual <= 0) {
                Suporte.ocultarAcaoBot(carta, HabilidadeUnidade.DEFESA);
            } else {
                Suporte.mostrarAcaoBot(
                        carta,
                        HabilidadeUnidade.DEFESA,
                        carta.defesaBotAtual,
                        carta.orbesMagiaRestantes
                );
            }
        }

        return dano - danoBloqueado;
    }

    private void aplicarDanoComTexto(CartaBase carta, int dano, Runnable onDanoAplicado) {
        aplicarDanoComTexto(carta, dano, onDanoAplicado, true);
    }

    private void aplicarDanoComTexto(CartaBase carta, int dano, Runnable onDanoAplicado, boolean tocarSom) {
        aplicarDanoComTexto(reservarDano(carta, dano), onDanoAplicado, tocarSom);
    }

    private void aplicarDanoComTexto(PlanoDano plano, Runnable onDanoAplicado) {
        aplicarDanoComTexto(plano, onDanoAplicado, true);
    }

    private void aplicarDanoComTexto(PlanoDano plano, Runnable onDanoAplicado, boolean tocarSom) {
        if (plano == null) {
            if (onDanoAplicado != null) {
                onDanoAplicado.run();
            }
            return;
        }

        if (!cartaVivaReal(plano.carta) || plano.danoVisual <= 0) {
            confirmarReservaDano(plano);
            if (onDanoAplicado != null) {
                onDanoAplicado.run();
            }
            return;
        }

        boolean morreu = aplicarDanoBase(plano.carta, plano.danoVisual);
        confirmarReservaDano(plano);

        if (animacao == null) {
            finalizarDanoAposMorte(plano, morreu, onDanoAplicado);
            return;
        }

        animacao.animText(
                plano.carta,
                plano.danoVisual,
                "vermelho",
                () -> finalizarDanoAposMorte(plano, morreu, onDanoAplicado),
                false,
                tocarSom
        );
    }

    private void finalizarHabilidade(ContextoHabilidade contexto) {
        if (contexto.onHabilidadeFinalizada != null) {
            contexto.onHabilidadeFinalizada.run();
        }
    }

    private int getDanoCarta(ContextoHabilidade contexto) {
        return getDanoCarta(contexto, null);
    }

    private int getDanoCarta(ContextoHabilidade contexto, String nomeCartaFallback) {
        if (contexto != null && contexto.cartaJogada != null) {
            return Math.max(0, contexto.cartaJogada.dano);
        }

        if (nomeCartaFallback == null || nomeCartaFallback.trim().isEmpty()) {
            return 0;
        }

        return Math.max(0, Baralho.buscarPorNome(nomeCartaFallback).efeito);
    }

    private List<ConstraintLayout> criarViewsHit(int quantidade, int drawableHit) {
        List<ConstraintLayout> views = new ArrayList<>();
        if (animacao == null || animacao.viewPrincipal == null) {
            return views;
        }

        for (int i = 0; i < quantidade; i++) {
            ConstraintLayout viewHitAnim = new ConstraintLayout(animacao.viewPrincipal.getContext());
            viewHitAnim.setVisibility(View.INVISIBLE);
            viewHitAnim.setBackgroundResource(drawableHit);
            viewHitAnim.setLayoutParams(TamanhoUI.getParamsBaralho(1, false, true));

            views.add(viewHitAnim);
            animacao.viewPrincipal.addView(viewHitAnim);
        }

        return views;
    }

    private void removerViewsHit(List<ConstraintLayout> viewsHitAnim) {
        if (animacao == null || animacao.viewPrincipal == null || viewsHitAnim == null) {
            return;
        }

        for (ConstraintLayout viewHitAnim : viewsHitAnim) {
            animacao.viewPrincipal.removeView(viewHitAnim);
        }
    }

    private interface HabilidadeCarta {
        default void aoJogar(ContextoHabilidade contexto) {
        }

        default void aoFimTurnoJogador(ContextoHabilidade contexto) {
        }
    }

    private static class PlanoDano {
        final CartaBase carta;
        final int danoVisual;
        final EstadoCombateNovo.ReservaDano reserva;
        final MorteCartaListener onMorteCausada;

        PlanoDano(CartaBase carta, int danoVisual, EstadoCombateNovo.ReservaDano reserva,
                  MorteCartaListener onMorteCausada) {
            this.carta = carta;
            this.danoVisual = Math.max(0, danoVisual);
            this.reserva = reserva;
            this.onMorteCausada = onMorteCausada;
        }
    }

    private static class ContextoHabilidade {
        final CartaBase cartaJogada;
        final CartaBase heroiJogador;
        final List<CartaBase> inimigos;
        final List<CartaBase> maoJogador;
        final Context context;
        final Runnable onDanoAplicado;
        final Runnable onHabilidadeFinalizada;
        final MorteCartaListener onMorteCausada;
        final int cartasJogadasAntesNoTurno;
        final float origemHitX;
        final float origemHitY;

        ContextoHabilidade(CartaBase cartaJogada, CartaBase heroiJogador,
                           List<CartaBase> inimigos, Context context, Runnable onDanoAplicado) {
            this(cartaJogada, heroiJogador, inimigos, context, onDanoAplicado, null, null, 0, Float.NaN, Float.NaN);
        }

        ContextoHabilidade(CartaBase cartaJogada, CartaBase heroiJogador,
                           List<CartaBase> inimigos, Context context, Runnable onDanoAplicado,
                           Runnable onHabilidadeFinalizada, float origemHitX, float origemHitY) {
            this(cartaJogada, heroiJogador, inimigos, context, onDanoAplicado, onHabilidadeFinalizada, null, 0, origemHitX, origemHitY);
        }

        ContextoHabilidade(CartaBase cartaJogada, CartaBase heroiJogador,
                           List<CartaBase> inimigos, Context context, Runnable onDanoAplicado,
                           Runnable onHabilidadeFinalizada, MorteCartaListener onMorteCausada,
                           float origemHitX, float origemHitY) {
            this(cartaJogada, heroiJogador, inimigos, context, onDanoAplicado, onHabilidadeFinalizada, onMorteCausada, 0, origemHitX, origemHitY);
        }

        ContextoHabilidade(CartaBase cartaJogada, CartaBase heroiJogador,
                           List<CartaBase> inimigos, Context context, Runnable onDanoAplicado,
                           Runnable onHabilidadeFinalizada, MorteCartaListener onMorteCausada,
                           int cartasJogadasAntesNoTurno, float origemHitX, float origemHitY) {
            this(cartaJogada, heroiJogador, inimigos, null, context, onDanoAplicado, onHabilidadeFinalizada, onMorteCausada, cartasJogadasAntesNoTurno, origemHitX, origemHitY);
        }

        ContextoHabilidade(CartaBase cartaJogada, CartaBase heroiJogador,
                           List<CartaBase> inimigos, List<CartaBase> maoJogador,
                           Context context, Runnable onDanoAplicado,
                           Runnable onHabilidadeFinalizada, MorteCartaListener onMorteCausada,
                           int cartasJogadasAntesNoTurno, float origemHitX, float origemHitY) {
            this.cartaJogada = cartaJogada;
            this.heroiJogador = heroiJogador;
            this.inimigos = inimigos;
            this.maoJogador = maoJogador;
            this.context = context;
            this.onDanoAplicado = onDanoAplicado;
            this.onHabilidadeFinalizada = onHabilidadeFinalizada;
            this.onMorteCausada = onMorteCausada;
            this.cartasJogadasAntesNoTurno = Math.max(0, cartasJogadasAntesNoTurno);
            this.origemHitX = origemHitX;
            this.origemHitY = origemHitY;
        }

    }
}
