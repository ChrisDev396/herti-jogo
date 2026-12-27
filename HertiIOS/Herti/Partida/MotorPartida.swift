import SwiftUI

/// Ação de um inimigo no ciclo de habilidades (`HabilidadeUnidade` do Android).
enum HabilidadeBot {
    case ataque, defesa, gerarBot, dropCarta, semAcao

    /// Ícone mostrado sobre a carta (`Suporte.mostrarAcaoBot`).
    var icone: String? {
        switch self {
        case .ataque: return "espada_icone"
        case .defesa: return "defesa"
        case .gerarBot: return "minion"
        case .dropCarta: return "card_bot"
        case .semAcao: return nil
        }
    }
}

/// Unidade inimiga no campo (minion principal no slot 1, subminions nos slots 0 e 2).
struct Inimigo: Identifiable, Equatable {
    let id = UUID()
    let nome: String
    var vida: Int
    let dano: Int
    let armadura: Int
    let habilidades: [HabilidadeBot]
    var indiceHabilidade = 0
    var defesa = 0
    var ataqueDesarmado = false

    var vivo: Bool { vida > 0 }
    var habilidadeAtual: HabilidadeBot {
        habilidades.isEmpty ? .semAcao : habilidades[indiceHabilidade % habilidades.count]
    }
    /// Valor no ícone de ação: dano no ataque, armadura na defesa e 1 nas demais.
    var valorAcao: Int {
        switch habilidadeAtual {
        case .ataque: return dano
        case .defesa: return defesa > 0 ? defesa : armadura
        default: return 1
        }
    }
    var imagem: String { Baralho.imagem(nome) }
}

/// Carta na mão do jogador.
struct CartaMao: Identifiable, Equatable {
    let id = UUID()
    let nome: String
    /// Bônus de efeito recebido da Bênção (veigar_a); some ao jogar a carta.
    var bonusBencao = 0
}

/// Número que sobe de um alvo quando ele leva dano ou é curado.
struct TextoFlutuante: Identifiable, Equatable {
    enum Alvo: Equatable { case inimigo(Int), jogador }
    let id = UUID()
    let alvo: Alvo
    let texto: String
    let cor: Color
}

/// Regras da partida do modo Normal, portadas do `GameControllerNovo` + `PassivaNova`:
/// mão de 3 cartas, mana por turno, armadura reservada para o turno do bot, ciclo de habilidades
/// dos inimigos (ataque, defesa, gerar subminion, soltar poção) e vitória/derrota.
/// Sem as animações das cartas: cada efeito é aplicado na hora (só com números flutuantes).
@MainActor
final class MotorPartida: ObservableObject {
    static let cartasMao = 3
    static let vidaJogador = 17
    static let manaJogador = 3
    static let armaduraPadrao = 4
    static let qtdProjeteis = 5
    static let atrasoTurnoBot: Duration = .milliseconds(700)
    static let atrasoAcaoBot: Duration = .milliseconds(650)
    /// @color/vermelho e @color/verde do Android.
    static let corDano = Color(hex: 0xDF3C3C)
    static let corCura = Color(hex: 0x9EE131)

    let fase: Int
    private let niveis: [String: Int]

    @Published private(set) var inimigos: [Inimigo?] = [nil, nil, nil]
    @Published private(set) var mao: [CartaMao] = []
    @Published private(set) var compra: [String] = []
    @Published private(set) var descarte: [String] = []
    @Published private(set) var vida = vidaJogador
    @Published private(set) var mana = 0
    @Published private(set) var defesa = 0
    @Published private(set) var armaduraPendente = 0
    @Published private(set) var turnoJogador = false
    @Published private(set) var turno = 0
    @Published private(set) var resultado: Bool?
    @Published private(set) var textos: [TextoFlutuante] = []
    /// Inimigo agindo agora (para destacar a carta no turno do bot).
    @Published private(set) var inimigoAgindo: Int?
    /// Desistir ainda no primeiro turno: sem ouro e sem a linha "+N" no resultado.
    private(set) var desistiuNoPrimeiroTurno = false

    private var usosRestantes: [String: Int] = [:]
    private var cartasJogadasNoTurno = 0
    private var tarefaBot: Task<Void, Never>?

    /// Defesa do painel: a atual mais a que entra no turno do bot.
    var defesaVisual: Int { defesa + armaduraPendente }
    var podeAgir: Bool { turnoJogador && resultado == nil }

    init(deck: [String], fase: Int, niveis: [String: Int]) {
        self.fase = max(1, min(Baralho.nivelMaximoFase, fase))
        self.niveis = niveis
        compra = deck.filter { !$0.isEmpty && $0 != Baralho.jogador }.shuffled()
        let principal = Baralho.minions[self.fase - 1]
        inimigos[1] = Self.criarInimigo(principal)
    }

    deinit { tarefaBot?.cancel() }

    // MARK: início e turnos

    func iniciar() {
        guard turno == 0 else { return }
        iniciarTurnoJogador()
    }

    private func iniciarTurnoJogador() {
        guard resultado == nil else { return }
        turno += 1
        cartasJogadasNoTurno = 0
        // A armadura do jogador vale só até o fim do turno do bot.
        defesa = 0
        armaduraPendente = 0
        comprarAte(Self.cartasMao)
        let menorCusto = mao.map { custo($0.nome) }.min() ?? 0
        mana = max(Self.manaJogador, menorCusto)
        turnoJogador = true
        agendarPassagemAutomatica()
    }

    /// Passa o turno: descarta a mão e o bot age.
    func passarTurno() {
        guard podeAgir else { return }
        turnoJogador = false
        for carta in mao where !Self.efemera(carta.nome) { descarte.append(carta.nome) }
        mao.removeAll()
        tarefaBot?.cancel()
        tarefaBot = Task { [weak self] in
            try? await Task.sleep(for: Self.atrasoTurnoBot)
            await self?.executarTurnoBot()
        }
    }

    /// Desistir conta como derrota.
    func desistir() {
        guard resultado == nil else { return }
        desistiuNoPrimeiroTurno = turno <= 1
        tarefaBot?.cancel()
        turnoJogador = false
        resultado = false
    }

    /// Passa sozinho quando nenhuma carta da mão cabe na mana.
    private func agendarPassagemAutomatica() {
        guard podeAgir, !mao.contains(where: { podeJogar($0) }) else { return }
        let turnoAtual = turno
        Task { [weak self] in
            try? await Task.sleep(for: .milliseconds(900))
            guard let self, self.turno == turnoAtual, self.podeAgir,
                  !self.mao.contains(where: { self.podeJogar($0) }) else { return }
            self.passarTurno()
        }
    }

    // MARK: compra

    private func comprarAte(_ quantidade: Int) {
        while mao.count < quantidade, comprarUma() {}
    }

    @discardableResult
    private func comprarUma() -> Bool {
        if compra.isEmpty {
            guard !descarte.isEmpty else { return false }
            compra = descarte.shuffled()
            descarte.removeAll()
        }
        mao.append(CartaMao(nome: compra.removeFirst()))
        return true
    }

    private func comprar(_ quantidade: Int) {
        for _ in 0..<max(0, quantidade) where comprarUma() {}
    }

    // MARK: cartas

    func custo(_ nome: String) -> Int { max(0, Baralho.buscar(nome)?.mana ?? 0) }

    func podeJogar(_ carta: CartaMao) -> Bool {
        podeAgir && custo(carta.nome) <= mana && !inimigosVivos.isEmpty
    }

    /// Efeito da carta com o bônus de nível (`Progresso.bonusEfeito`) e o da Bênção.
    func efeito(_ carta: CartaMao) -> Int {
        guard let dados = Baralho.buscar(carta.nome) else { return 0 }
        return dados.efeito + bonusNivel(dados) + carta.bonusBencao
    }

    /// Usos que restam (mana e reforço têm usos por partida); nil se não tem limite.
    func usos(_ nome: String) -> Int? {
        guard Self.usosLimitados.contains(nome) else { return nil }
        return usosRestantes[nome] ?? (1 + max(0, nivel(nome) - 1))
    }

    static func exigeAlvo(_ nome: String) -> Bool { nome == "bola_fogo" }

    /// Joga a carta da mão. `alvo` é o slot do inimigo (só a Bola de Fogo usa).
    @discardableResult
    func jogar(_ id: CartaMao.ID, alvo: Int? = nil) -> Bool {
        guard let indice = mao.firstIndex(where: { $0.id == id }) else { return false }
        let carta = mao[indice]
        guard podeJogar(carta) else { return false }
        if Self.exigeAlvo(carta.nome) {
            guard let alvo, inimigos.indices.contains(alvo), inimigos[alvo]?.vivo == true else { return false }
        }
        let valor = efeito(carta)
        let manaAntes = mana
        mana -= custo(carta.nome)
        mao.remove(at: indice)

        // Armaduras (anel/veneno): reservam defesa para o turno do bot.
        if ["anel", "veneno", "armadura"].contains(carta.nome) {
            let armadura = Baralho.buscar(carta.nome)?.armadura ?? 0
            armaduraPendente += (armadura > 0 ? armadura : Self.armaduraPadrao) + carta.bonusBencao
        }
        // Mana/reforço gastam um uso; no último a carta sai da partida.
        var ultimoUso = false
        if let restantes = usos(carta.nome) {
            usosRestantes[carta.nome] = max(0, restantes - 1)
            ultimoUso = restantes - 1 <= 0
        }
        if !Self.efemera(carta.nome) && !ultimoUso { descarte.append(carta.nome) }

        aplicarEfeito(carta.nome, valor: valor, alvo: alvo, manaAntes: manaAntes)
        cartasJogadasNoTurno += 1
        verificarFim()
        agendarPassagemAutomatica()
        return true
    }

    private func aplicarEfeito(_ nome: String, valor: Int, alvo: Int?, manaAntes: Int) {
        switch nome {
        case "pocao":
            curar(valor)
        case "mana":
            mana += valor
        case "reforco":
            comprar(valor)
        case "pocao_bot":
            comprar(1)
        case "bola_fogo":
            if let alvo { danificar(alvo, valor) }
        case "magia1", "magia2", "magia3":
            // Dano direto na vida do minion principal (ignora a defesa).
            danificar(1, valor, ignorarDefesa: true)
        case "clava":
            for i in inimigosVivos { danificar(i, valor, ignorarDefesa: true) }
        case "fantasma":
            for i in inimigosVivos { danificar(i, valor) }
            for i in inimigosVivos where inimigos[i]?.habilidadeAtual == .ataque && Int.random(in: 0..<100) < 25 {
                inimigos[i]?.ataqueDesarmado = true
            }
        case "machado":
            // Repete uma vez a mais para cada carta já jogada neste turno.
            for _ in 0...cartasJogadasNoTurno {
                for i in inimigosVivos { danificar(i, valor) }
            }
        case "souzar_a":
            for i in inimigosVivos { danificar(i, manaAntes * valor) }
        case "dalcur_a", "baunica_b":
            for _ in 0..<Self.qtdProjeteis {
                guard let i = inimigosVivos.randomElement() else { break }
                danificar(i, valor)
            }
        case "dalcur_b":
            if let i = inimigosVivos.randomElement() {
                danificar(i, valor)
                curar(valor)
            }
        case "veigar_a":
            let bonus = max(1, valor)
            for i in mao.indices { mao[i].bonusBencao += bonus }
        case "belia_a", "belia_b", "souzar_b", "baunica_a", "veigar_b":
            for i in inimigosVivos { danificar(i, valor) }
        default:
            break // kit, livro, lufor_a e armaduras: sem efeito imediato.
        }
    }

    // MARK: dano e cura

    var inimigosVivos: [Int] { inimigos.indices.filter { inimigos[$0]?.vivo == true } }

    private func danificar(_ slot: Int, _ dano: Int, ignorarDefesa: Bool = false) {
        guard dano > 0, var alvo = inimigos[slot], alvo.vivo else { return }
        var restante = dano
        if !ignorarDefesa && alvo.defesa > 0 {
            let bloqueado = min(alvo.defesa, restante)
            alvo.defesa -= bloqueado
            restante -= bloqueado
        }
        alvo.vida = max(0, alvo.vida - restante)
        inimigos[slot] = alvo
        mostrar(.inimigo(slot), "-\(dano)", cor: Self.corDano)
        if !alvo.vivo {
            // Carta destruída: some do campo (a animação de fragmentar fica para depois).
            let id = alvo.id
            Task { [weak self] in
                try? await Task.sleep(for: .milliseconds(600))
                guard let self, self.inimigos[slot]?.id == id else { return }
                self.inimigos[slot] = nil
            }
        }
    }

    private func curar(_ valor: Int) {
        guard valor > 0 else { return }
        vida += valor
        mostrar(.jogador, "+\(valor)", cor: Self.corCura)
    }

    private func danificarJogador(_ dano: Int) {
        guard dano > 0 else { return }
        // A armadura reservada entra antes do primeiro golpe.
        aplicarArmaduraPendente()
        let bloqueado = min(defesa, dano)
        defesa -= bloqueado
        let restante = dano - bloqueado
        vida = max(0, vida - restante)
        mostrar(.jogador, "-\(dano)", cor: Self.corDano)
    }

    private func aplicarArmaduraPendente() {
        guard armaduraPendente > 0 else { return }
        defesa += armaduraPendente
        armaduraPendente = 0
    }

    private func mostrar(_ alvo: TextoFlutuante.Alvo, _ texto: String, cor: Color) {
        let item = TextoFlutuante(alvo: alvo, texto: texto, cor: cor)
        textos.append(item)
        Task { [weak self] in
            try? await Task.sleep(for: .milliseconds(600))
            self?.textos.removeAll { $0.id == item.id }
        }
    }

    // MARK: turno do bot

    private func executarTurnoBot() async {
        guard resultado == nil else { return }
        aplicarArmaduraPendente()
        // Quem age é fixado no início do turno: subminions gerados agora só agem no próximo.
        let ordem = [1, 0, 2].compactMap { slot in inimigos[slot].map { (slot, $0.id) } }
        for (slot, id) in ordem {
            guard !Task.isCancelled, resultado == nil else { return }
            guard let bot = inimigos[slot], bot.id == id, bot.vivo else { continue }
            inimigoAgindo = slot
            try? await Task.sleep(for: Self.atrasoAcaoBot)
            guard !Task.isCancelled else { return }
            executarAcao(slot)
            inimigoAgindo = nil
            verificarFim()
        }
        guard !Task.isCancelled, resultado == nil else { return }
        try? await Task.sleep(for: .milliseconds(350))
        iniciarTurnoJogador()
    }

    private func executarAcao(_ slot: Int) {
        guard var bot = inimigos[slot] else { return }
        switch bot.habilidadeAtual {
        case .gerarBot:
            let nome = bot.nome.hasPrefix("minion") ? "sub" + bot.nome : ""
            if let livre = [0, 2].first(where: { inimigos[$0] == nil }), Baralho.buscar(nome) != nil {
                inimigos[livre] = Self.criarInimigo(nome)
            }
        case .defesa:
            bot.defesa = bot.armadura
            inimigos[slot] = bot
        case .dropCarta:
            // Solta uma poção na pilha de compra do jogador.
            compra.insert("pocao_bot", at: Int.random(in: 0...compra.count))
        case .ataque:
            if bot.ataqueDesarmado {
                bot.ataqueDesarmado = false
                inimigos[slot] = bot
            } else {
                danificarJogador(bot.dano)
            }
        case .semAcao:
            break
        }
        avancarHabilidade(slot)
    }

    private func avancarHabilidade(_ slot: Int) {
        guard var bot = inimigos[slot], !bot.habilidades.isEmpty else { return }
        let anterior = bot.habilidadeAtual
        bot.indiceHabilidade = (bot.indiceHabilidade + 1) % bot.habilidades.count
        let nova = bot.habilidadeAtual
        if anterior == .defesa && nova != .defesa {
            bot.defesa = 0
        } else if anterior != .defesa && nova == .defesa {
            bot.defesa = bot.armadura
        }
        inimigos[slot] = bot
    }

    private func verificarFim() {
        guard resultado == nil else { return }
        if vida <= 0 {
            tarefaBot?.cancel()
            turnoJogador = false
            resultado = false
        } else if inimigosVivos.isEmpty {
            tarefaBot?.cancel()
            turnoJogador = false
            resultado = true
        }
    }

    // MARK: dados

    private func nivel(_ nome: String) -> Int { min(Progresso.nivelMaximo, max(1, niveis[nome] ?? 1)) }

    /// (nível - 1) x dano por nível; mana e reforço sobem em usos, não em efeito.
    private func bonusNivel(_ dados: CartaDados) -> Int {
        guard !Self.usosLimitados.contains(dados.nome), dados.efeito > 0,
              dados.tipo != "unidade", dados.nome != Baralho.jogador else { return 0 }
        return nivel(dados.nome) - 1
    }

    static var usosLimitados: Set<String> { Baralho.usosLimitados }

    /// Cartas destruídas ao jogar (não voltam ao descarte).
    static func efemera(_ nome: String) -> Bool { nome == "pocao_bot" }

    static let habilidadesBot: [String: [HabilidadeBot]] = [
        "minion1": [.gerarBot, .ataque, .ataque],
        "minion2": [.gerarBot, .dropCarta, .ataque],
        "minion3": [.gerarBot, .defesa, .ataque],
        "minion4": [.gerarBot, .ataque, .dropCarta],
        "minion5": [.gerarBot, .ataque, .defesa],
        "minion6": [.gerarBot, .ataque, .defesa],
        "subminion1": [.ataque],
        "subminion2": [.ataque],
        "subminion3": [.ataque, .defesa],
        "subminion4": [.ataque, .defesa],
        "subminion5": [.ataque, .defesa],
        "subminion6": [.ataque, .defesa],
    ]

    private static func criarInimigo(_ nome: String) -> Inimigo? {
        guard let dados = Baralho.buscar(nome) else { return nil }
        var bot = Inimigo(nome: nome, vida: dados.vida, dano: dados.efeito, armadura: dados.armadura,
                          habilidades: habilidadesBot[nome] ?? [.ataque])
        if bot.habilidadeAtual == .defesa { bot.defesa = bot.armadura }
        return bot
    }
}

extension Baralho {
    /// Imagem da carta (os subminions usam as artes `minionN1` do Android, `values/subminions.xml`).
    static func imagem(_ nome: String) -> String {
        let subs = ["subminion1": "minion11", "subminion2": "minion21", "subminion3": "minion31",
                    "subminion4": "minion41", "subminion5": "minion5_sub", "subminion6": "minion61"]
        return subs[nome] ?? nome
    }
}
