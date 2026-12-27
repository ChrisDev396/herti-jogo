# Herti — regras para agentes

Jogo de cartas Android (Java) em `Herti/`, com port iOS (SwiftUI) em `../HertiIOS`.

## Geral
- Responda em pt-BR.
- Não há git. Antes de editar, copie os arquivos para `backups/<nome>_<data>/`.
- Nunca use imagem gerada por IA. Arte, ícones e animações são feitos por código (Canvas / vector XML).
- Não use visual de pergaminho nem os assets legados (`pepel`, `carta_info` etc.).

## Valores das cartas: `planilhas/status_cartas.txt` (obrigatório)
- `planilhas/status_cartas.txt` é a fonte dos valores das cartas: mana, vida, dano, defesa, valor efeito e o crescimento por nível. Nos minions e subminions, "por nível" vale por fase. O usuário edita só esse arquivo.
- Antes de TODO play (instalar e abrir o jogo), leia o .txt e compare cada carta com o `Baralho.java`. Se algum valor estiver diferente, ajuste o `Baralho.java` para ficar igual ao .txt (faça backup antes) e rode os testes. Depois avise o usuário o que mudou e só então instale e abra.
- No `Baralho.java`, os campos equivalem às colunas assim:
  - Cartas do jogador: `vida`, `efeito` (Dano), `mana`, `armadura` (Defesa), `.porNivelCarta` (Dano/nível; sem ele é 10 se efeito > 0, senão 0) e `.defesaPorNivelCarta` (Defesa/nível).
  - Bots: `.porNivel(dano, vida, defesa)`.
  - Valor efeito e Valor efeito/nível: `.valorEfeito(valor, porNivel)` (minion2: dano que a Armadura de fogo devolve a cada golpe; carta_fantasma: quanto o dano sobe a cada uso na partida).
- O .txt é uma tabela de texto (bordas `+---+`, colunas separadas por `|`), só com valores. Não coloque notas nem textos extras nele. Ao ativar ou desativar uma carta, atualize o .txt.

## Build e testes
- Build Android: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_SERIAL=<emulador> ./gradlew installDebug -q`
- Emuladores AVD: `emulator-5554` (tablet) ou `emulator-5556` (celular). O aparelho Samsung `RQCXB05WDJM` também pode ser usado.
- Não pressione BACK na tela de detalhe da carta.

## Estado do app: sempre deixe como estava (obrigatório)
Os testes podem mexer em configurações, decks, moedas, progresso, partida salva etc. Ao fim de TODA tarefa, o app tem que voltar exatamente ao estado em que estava antes do agente mexer.

**Android** (vale para cada emulador usado):
1. No início de CADA prompt do usuário, antes de abrir ou testar o app, salve de novo todo o estado exatamente como está (nunca reaproveite o .tar de um prompt anterior: entre um prompt e outro o usuário muda decks e configurações):
   ```bash
   adb -s <emulador> shell am force-stop com.games.herti
   adb -s <emulador> exec-out run-as com.games.herti tar cf - shared_prefs databases files no_backup > <scratchpad>/estado_original_<emulador>.tar
   ```
2. No fim desse mesmo prompt (mesmo se a tarefa falhar), restaure esse .tar e confira:
   ```bash
   adb -s <emulador> shell am force-stop com.games.herti
   adb -s <emulador> push <scratchpad>/estado_original_<emulador>.tar /data/local/tmp/estado.tar
   adb -s <emulador> shell run-as com.games.herti sh -c 'rm -rf shared_prefs databases files no_backup; tar xf /data/local/tmp/estado.tar'
   adb -s <emulador> shell rm /data/local/tmp/estado.tar
   ```
- Se reinstalar ou limpar os dados do app, restaure o estado depois do mesmo jeito.

**iOS (simulador):**
- No início de CADA prompt, antes de testar, salve os UserDefaults de novo: `xcrun simctl spawn <udid> defaults export com.games.herti <scratchpad>/ios_defaults_original.plist`
- Ao terminar, restaure: `xcrun simctl spawn <udid> defaults import com.games.herti <scratchpad>/ios_defaults_original.plist`

Ao relatar a tarefa, diga que o estado foi restaurado (ou o que não deu para restaurar).
