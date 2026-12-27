package com.games.herti.GameController.Efeitos;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.games.herti.Baralho;
import com.games.herti.Ferramentas.ConfiguracoesUsuario;
import com.games.herti.GameController.CartaBase;
import com.games.herti.GameController.HabilidadeUnidade;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Tipo {

    public static CartaBase imagemCarta(CartaBase carta, Context context, boolean recargaPadrao){

        Baralho.CartaDados cartaDados = Baralho.buscarPorNome(carta.nome);

        carta.recarga = 0;
        carta.vida = cartaDados.vida;
        carta.tipo = cartaDados.tipo;
        carta.dano = cartaDados.efeito;
        carta.mana = cartaDados.mana;
        carta.armadura = cartaDados.armadura;
        // Nível da carta (1–5): bônus de dano/defesa comprados com ouro. Cartas do bot ficam no nível 1.
        carta.nivel = com.games.herti.Ferramentas.Progresso.getNivel(carta.nome);
        carta.vida += com.games.herti.Ferramentas.Progresso.bonusVida(carta.nome);
        carta.dano += com.games.herti.Ferramentas.Progresso.bonusEfeito(carta.nome);
        carta.armadura += com.games.herti.Ferramentas.Progresso.bonusDefesa(carta.nome);
        // Bots crescem com a fase: base na fase 1; depois, base + (fase - 1) x dano/vida/defesa por nível.
        int[] statusSobrevivencia = com.games.herti.GameController.ModoSobrevivencia.isAtivo()
                ? com.games.herti.GameController.ModoSobrevivencia.statusNoNivel(
                        cartaDados, com.games.herti.GameController.ModoSobrevivencia.getNivel())
                : null;
        if (statusSobrevivencia != null) {
            // Sobrevivência: minion de qualquer fase ajustado ao nível atual da corrida.
            carta.vida = statusSobrevivencia[0];
            carta.dano = statusSobrevivencia[1];
            carta.armadura = statusSobrevivencia[2];
        } else if (context != null && cartaDados.cresceComFase()) {
            int fase = com.games.herti.GameController.GerenciadorNivelBot.getNivelSelecionado(context);
            carta.vida += cartaDados.bonusVidaFase(fase);
            carta.dano += cartaDados.bonusDanoFase(fase);
            carta.armadura += cartaDados.bonusDefesaFase(fase);
        }
        {
            int faseEfeito = com.games.herti.GameController.ModoSobrevivencia.isAtivo()
                    ? com.games.herti.GameController.ModoSobrevivencia.getNivel()
                    : (context != null ? com.games.herti.GameController.GerenciadorNivelBot.getNivelSelecionado(context) : 1);
            carta.valorEfeito = cartaDados.valorEfeitoNaFase(Math.max(1, faseEfeito));
        }
        if ("heroi".equals(carta.tipo)) {
            // Jogador: 50 de vida na fase 1 e +10 por fase.
            int fase = com.games.herti.GameController.ModoSobrevivencia.isAtivo()
                    ? com.games.herti.GameController.ModoSobrevivencia.getNivel()
                    : (context != null ? com.games.herti.GameController.GerenciadorNivelBot.getNivelSelecionado(context) : 1);
            carta.vida = com.games.herti.GameController.ModoSobrevivencia.isAtivo()
                    ? Baralho.VIDA_JOGADOR_SOBREVIVENCIA
                    : Baralho.vidaJogadorNaFase(fase);
            carta.vidaMaxima = carta.vida;
        }
        carta.habilidadesUnidade = criarListaIdsHabilidades(cartaDados.habilidadesUnidade);
        carta.habilidadeUnidade = carta.habilidadesUnidade.get(0);
        carta.indiceHabilidadeUnidade = 0;
        com.games.herti.GameController.AcoesBot.iniciar(carta);

        if(Objects.equals(carta.nome, "armadura") && !carta.marcador.contains(carta.nome)){
            carta.marcador.add(carta.nome);
        }

        if (carta.txt(CartaBase.TXT_MANA) != null) {
            carta.txt(CartaBase.TXT_MANA).setText(String.valueOf(carta.mana));
        }

        if(carta.imgView != null) {
            int drawableResourceId = com.games.herti.Ferramentas.CacheImagensCartas.resIdCarta(context, carta.nome);
            com.games.herti.Ferramentas.CacheImagensCartas.aplicar(carta.imgView, drawableResourceId);
            getTxt(
                    carta.tipo,
                    carta.recarga,
                    carta.vida,
                    carta.txt(CartaBase.TXT_COOLDOWN),
                    carta.txt(CartaBase.TXT_PODER),
                    carta.view(CartaBase.VIEW_COOLDOWN)
            );
            atualizarMana(carta);
        }
        return carta;
    }

    private static List<String> criarListaIdsHabilidades(List<HabilidadeUnidade> habilidadesUnidade) {
        List<String> ids = new ArrayList<>();
        if (habilidadesUnidade != null) {
            for (HabilidadeUnidade habilidade : habilidadesUnidade) {
                if (habilidade != null) {
                    ids.add(habilidade.getId());
                }
            }
        }

        if (ids.isEmpty()) {
            ids.add(HabilidadeUnidade.SEM_ACAO.getId());
        }

        return ids;
    }

    public static void atualizarMana(CartaBase carta) {
        if (carta == null) {
            return;
        }

        if (carta.txt(CartaBase.TXT_MANA) != null) {
            carta.txt(CartaBase.TXT_MANA).setText(String.valueOf(carta.mana));
        }

        if (Objects.equals(carta.tipo, "heroi") && carta.txt(CartaBase.TXT_COOLDOWN) != null) {
            carta.txt(CartaBase.TXT_COOLDOWN).setText(String.valueOf(carta.mana));
        }
    }

    public static void getTxt(String tipo, int forca, int vida, TextView txtForca, TextView txtPoder, View viewCooldown) {
        if (txtForca != null && !Objects.equals(tipo, "heroi")) {
            txtForca.setText("");
        }
        if (txtPoder != null) {
            txtPoder.setText(String.valueOf(vida));
            com.games.herti.Ferramentas.BarraVidaView.atualizar(txtPoder, vida);
        }
    }

}
