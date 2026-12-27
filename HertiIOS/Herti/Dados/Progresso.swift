import SwiftUI

/// Progresso do jogador (ouro, nível das cartas, deck, fases, Premium e Starter Pack),
/// portado do `Progresso.java`, salvo no UserDefaults.
@MainActor
final class Progresso: ObservableObject {
    static let ouroInicial = 100
    static let nivelMaximo = 5
    static let xpParaProximoNivel = [100, 200, 350, 500]
    /// Ouro para evoluir do nível N para o N+1.
    static let custoEvoluir = [50, 100, 150, 200]
    static let xpPorCartaPacote = 10
    static let maxCartasDiferentesPorPacote = 3

    struct Pacote { let quantidade: Int; let custo: Int }
    static let pacotesCartas = [Pacote(quantidade: 10, custo: 100), Pacote(quantidade: 40, custo: 300),
                                Pacote(quantidade: 120, custo: 600)]

    struct OfertaOuro {
        let ouro: Int
        let precoCentavos: Int
        func bonusSobre(_ base: OfertaOuro) -> Int {
            let porReal = Double(ouro) / Double(precoCentavos)
            let porRealBase = Double(base.ouro) / Double(base.precoCentavos)
            return Int(((porReal / porRealBase - 1) * 100).rounded())
        }
    }
    static let ofertasOuro = [OfertaOuro(ouro: 1000, precoCentavos: 490), OfertaOuro(ouro: 2500, precoCentavos: 990),
                              OfertaOuro(ouro: 6000, precoCentavos: 1990)]

    // Premium e Starter Pack (mesmos valores do Android).
    static let premiumPrecoCentavos = 1990
    static let premiumBonusPartidaPorcento = 50
    static let premiumMultiplicadorDiaria = 2
    static let ouroRecompensaDiaria = 100
    static let starterPackPrecoCentavos = 990
    static let starterPackOuro = 5000
    static let starterPackIndicePacote = 1

    private let d = UserDefaults.standard

    @Published var ouro: Int { didSet { d.set(ouro, forKey: "ouro") } }
    @Published var deck: [String] { didSet { d.set(deck, forKey: "baralho") } }
    @Published var faseSelecionada: Int { didSet { d.set(faseSelecionada, forKey: "fase_selecionada") } }
    @Published var faseLiberada: Int { didSet { d.set(faseLiberada, forKey: "fase_liberada") } }
    @Published var modoSobrevivencia: Bool { didSet { d.set(modoSobrevivencia, forKey: "modo_sobrevivencia") } }
    @Published var premium: Bool { didSet { d.set(premium, forKey: "premium") } }
    @Published var starterPackComprado: Bool { didSet { d.set(starterPackComprado, forKey: "starter_pack") } }
    @Published private(set) var niveis: [String: Int]
    @Published private(set) var xpNoNivel: [String: Int]

    init() {
        if d.object(forKey: "ouro") == nil { d.set(Self.ouroInicial, forKey: "ouro") }
        ouro = d.integer(forKey: "ouro")
        let salvo = d.stringArray(forKey: "baralho") ?? []
        // Cartas que saíram da coleção (desativadas) somem do deck salvo; o espaço fica vazio.
        let permitidas = Set(Baralho.cartasPermitidas)
        deck = salvo.count == Baralho.tamanhoDeck
            ? salvo.enumerated().map { i, c in i == 0 || c.isEmpty || permitidas.contains(c) ? c : "" }
            : Baralho.deckPadrao
        faseSelecionada = max(1, d.integer(forKey: "fase_selecionada"))
        faseLiberada = max(1, d.integer(forKey: "fase_liberada"))
        modoSobrevivencia = d.bool(forKey: "modo_sobrevivencia")
        premium = d.bool(forKey: "premium")
        starterPackComprado = d.bool(forKey: "starter_pack")
        niveis = d.dictionary(forKey: "niveis") as? [String: Int] ?? [:]
        xpNoNivel = d.dictionary(forKey: "xp_nivel") as? [String: Int] ?? [:]
        if !modoDevAtivo { removerCopiasDoDeck() }
    }

    // MARK: ouro

    func gastarOuro(_ valor: Int) -> Bool {
        guard valor >= 0, ouro >= valor else { return false }
        ouro -= valor
        return true
    }

    // MARK: níveis

    func nivel(_ carta: String) -> Int { min(Self.nivelMaximo, max(1, niveis[carta] ?? 1)) }

    /// Só as cartas do jogador (herói, arma, armadura, habilidade) têm nível (`Progresso.temNivel`).
    static func temNivel(_ carta: String) -> Bool {
        guard carta != Baralho.jogador, let dados = Baralho.buscar(carta) else { return false }
        return ["heroi", "arma", "armadura", "habilidade"].contains(dados.tipo)
    }

    func nivelMaximo(_ carta: String) -> Bool { nivel(carta) >= Self.nivelMaximo }

    /// Todo o XP guardado a partir do nível atual, inclusive o que passou da barra.
    func xpAcumulado(_ carta: String) -> Int {
        guard Self.temNivel(carta), !nivelMaximo(carta) else { return 0 }
        return max(0, xpNoNivel[carta] ?? 0)
    }

    /// XP necessário para evoluir do nível atual (0 no nível máximo).
    func xpDoNivel(_ carta: String) -> Int {
        let n = nivel(carta)
        return n >= Self.nivelMaximo ? 0 : Self.xpParaProximoNivel[n - 1]
    }

    /// XP dentro do nível atual, para a barra.
    func xp(_ carta: String) -> Int { min(xpDoNivel(carta), xpAcumulado(carta)) }

    func custoEvoluir(_ carta: String) -> Int {
        let n = nivel(carta)
        return n >= Self.nivelMaximo ? 0 : Self.custoEvoluir[n - 1]
    }

    /// Barra de XP cheia: a carta pode evoluir pagando ouro.
    func podeEvoluir(_ carta: String) -> Bool {
        Self.temNivel(carta) && !nivelMaximo(carta) && xpAcumulado(carta) >= xpDoNivel(carta)
    }

    /// Não sobe de nível sozinho: o que passa da barra fica guardado para os próximos níveis
    /// (até o necessário para o nível máximo), como no Android.
    func ganharXp(_ carta: String, _ quantidade: Int) {
        guard quantidade > 0, Self.temNivel(carta), !nivelMaximo(carta) else { return }
        let ateMaximo = (nivel(carta)..<Self.nivelMaximo).reduce(0) { $0 + Self.xpParaProximoNivel[$1 - 1] }
        xpNoNivel[carta] = min(ateMaximo, xpAcumulado(carta) + quantidade)
        d.set(xpNoNivel, forKey: "xp_nivel")
    }

    enum ResultadoEvolucao { case evoluiu, ouroInsuficiente, xpInsuficiente, nivelMaximo, semNivel }

    /// Paga o ouro e sobe a carta um nível; o XP que passou da barra segue para o novo nível.
    func evoluir(_ carta: String) -> ResultadoEvolucao {
        guard Self.temNivel(carta) else { return .semNivel }
        guard !nivelMaximo(carta) else { return .nivelMaximo }
        guard podeEvoluir(carta) else { return .xpInsuficiente }
        guard gastarOuro(custoEvoluir(carta)) else { return .ouroInsuficiente }
        let atual = nivel(carta)
        let novo = min(Self.nivelMaximo, atual + 1)
        let sobra = novo >= Self.nivelMaximo ? 0 : max(0, xpAcumulado(carta) - Self.xpParaProximoNivel[atual - 1])
        niveis[carta] = novo
        xpNoNivel[carta] = sobra
        d.set(niveis, forKey: "niveis")
        d.set(xpNoNivel, forKey: "xp_nivel")
        return .evoluiu
    }

    /// Dano extra pelo nível: (nível - 1) x 1; mana e reforço sobem em usos, não em efeito.
    func bonusEfeito(_ carta: String) -> Int {
        guard Self.temNivel(carta), !Baralho.usosLimitados.contains(carta),
              let dados = Baralho.buscar(carta), dados.efeito > 0 else { return 0 }
        return nivel(carta) - 1
    }

    /// Usos por partida de mana e reforço: 1 no nível 1, +1 por nível.
    func usosPorPartida(_ carta: String) -> Int { 1 + max(0, nivel(carta) - 1) }

    // MARK: deck

    var cartasNoDeck: [String] { Array(deck.dropFirst()).filter { !$0.isEmpty } }

    func removerDoDeck(slot: Int) {
        guard slot > 0, slot < deck.count else { return }
        var novo = deck
        novo.remove(at: slot)
        novo.append("")
        deck = novo
    }

    @discardableResult
    func adicionarAoDeck(_ carta: String) -> Bool {
        guard let vazio = deck.indices.dropFirst().first(where: { deck[$0].isEmpty }) else { return false }
        deck[vazio] = carta
        return true
    }

    // MARK: pacotes

    /// Paga e abre um pacote: sorteio carta a carta, no máximo 3 cartas diferentes.
    func abrirPacote(_ indice: Int) -> [(String, Int)]? {
        let pacote = Self.pacotesCartas[indice]
        guard gastarOuro(pacote.custo) else { return nil }
        return sortearECreditar(pacote.quantidade)
    }

    private func sortearECreditar(_ quantidade: Int) -> [(String, Int)] {
        let todas = Baralho.cartasPermitidas
        var ordem: [String] = []
        var contagem: [String: Int] = [:]
        for _ in 0..<quantidade {
            var carta = todas.randomElement()!
            if contagem[carta] == nil && ordem.count >= Self.maxCartasDiferentesPorPacote {
                carta = ordem.randomElement()!
            }
            if contagem[carta] == nil { ordem.append(carta) }
            contagem[carta, default: 0] += 1
        }
        for carta in ordem { ganharXp(carta, contagem[carta]! * Self.xpPorCartaPacote) }
        return ordem.map { ($0, contagem[$0]!) }
    }

    /// Compra de moedas: ainda sem cobrança real (como no Android).
    func comprarOfertaOuro(_ indice: Int) { ouro += Self.ofertasOuro[indice].ouro }

    // MARK: Premium e Starter Pack (sem cobrança real por enquanto, como no Android)

    func ativarPremium() { premium = true }

    // MARK: recompensa diária e anúncio premiado (MenuActivity do Android)

    /// Moedas por anúncio premiado assistido até o fim.
    static let ouroAnuncio = 50
    /// Quantos anúncios premiados valem moedas por dia.
    static let anunciosPorDia = 3

    private static var hoje: String {
        let f = DateFormatter(); f.locale = Locale(identifier: "en_US_POSIX"); f.dateFormat = "yyyy-MM-dd"
        return f.string(from: Date())
    }

    /// Dia (yyyy-MM-dd) em que a diária foi pega; disponível quando não é hoje.
    @Published private(set) var diaRecompensaDiaria: String = UserDefaults.standard.string(forKey: "recompensa_diaria") ?? ""
    var recompensaDiariaDisponivel: Bool { diaRecompensaDiaria != Self.hoje }
    /// Premium dobra a diária.
    var ouroRecompensaDiariaAtual: Int { Self.ouroRecompensaDiaria * (premium ? Self.premiumMultiplicadorDiaria : 1) }

    /// Pega a diária (uma vez por dia). Retorna as moedas creditadas ou nil.
    func pegarRecompensaDiaria() -> Int? {
        guard recompensaDiariaDisponivel else { return nil }
        diaRecompensaDiaria = Self.hoje
        d.set(diaRecompensaDiaria, forKey: "recompensa_diaria")
        let valor = ouroRecompensaDiariaAtual
        ouro += valor
        return valor
    }

    @Published private var anunciosVistos: Int = 0
    var anunciosRestantesHoje: Int {
        let vistos = d.string(forKey: "anuncio_moedas_dia") == Self.hoje ? d.integer(forKey: "anuncio_moedas_qtd") : 0
        _ = anunciosVistos // dependência para a tela atualizar
        return max(0, Self.anunciosPorDia - vistos)
    }

    func registrarAnuncioAssistido() {
        let vistos = Self.anunciosPorDia - anunciosRestantesHoje
        d.set(Self.hoje, forKey: "anuncio_moedas_dia")
        d.set(vistos + 1, forKey: "anuncio_moedas_qtd")
        anunciosVistos += 1
        ouro += Self.ouroAnuncio
    }

    // MARK: configurações

    /// Mesma semântica do PREF_SOM do Android: true = som desligado.
    @Published var somDesligado: Bool = UserDefaults.standard.bool(forKey: "som") {
        didSet { d.set(somDesligado, forKey: "som") }
    }
    @Published var idioma: String = UserDefaults.standard.string(forKey: "idioma") ?? "PT_BR" {
        didSet { d.set(idioma, forKey: "idioma") }
    }
    @Published var modoDev: Bool = UserDefaults.standard.bool(forKey: "modo_dev") {
        didSet {
            d.set(modoDev, forKey: "modo_dev")
            if !modoDevAtivo { removerCopiasDoDeck() }
        }
    }

    /// Modo dev só vale no build de teste (como no Android): libera cópias da mesma carta no deck
    /// e não abre o Starter Pack sozinho.
    var modoDevAtivo: Bool {
        #if DEBUG
        return modoDev
        #else
        return false
        #endif
    }

    /// Fora do modo dev cada carta entra uma vez só: as cópias viram espaço vazio.
    func removerCopiasDoDeck() {
        var vistas = Set<String>()
        let novo = deck.enumerated().map { i, c -> String in
            if i == 0 || c.isEmpty { return c }
            return vistas.insert(c).inserted ? c : ""
        }
        if novo != deck { deck = novo }
    }
    @Published var musicaPartida: String = UserDefaults.standard.string(forKey: "musica_partida") ?? "classica" {
        didSet { d.set(musicaPartida, forKey: "musica_partida") }
    }

    // MARK: desenvolvedor

    // MARK: partida (Progresso.recompensarPartida + GerenciadorNivelBot.registrarVitoria)

    static let ouroVitoria = 50
    static let ouroDerrota = 10

    /// Credita o ouro do fim da partida (+50% no Premium) e retorna quanto foi ganho.
    func recompensarPartida(vitoria: Bool) -> Int {
        var ganho = vitoria ? Self.ouroVitoria : Self.ouroDerrota
        if premium { ganho += ganho * Self.premiumBonusPartidaPorcento / 100 }
        ouro += ganho
        return ganho
    }

    /// Vencer a fase mais alta liberada libera e seleciona a próxima.
    func registrarVitoria(fase: Int) {
        let maxima = d.integer(forKey: "fase_maxima")
        d.set(max(maxima, min(Baralho.nivelMaximoFase + 1, fase + 1)), forKey: "fase_maxima")
        guard fase == faseLiberada, fase < Baralho.nivelMaximoFase else { return }
        faseLiberada = fase + 1
        faseSelecionada = fase + 1
    }

    func resetarOfertas() { premium = false; starterPackComprado = false }

    /// Como o "Resetar progresso" do Android: fases voltam à 1, ouro zera, níveis e XP das cartas somem.
    func resetarProgresso() {
        faseLiberada = 1
        faseSelecionada = 1
        ouro = 0
        niveis = [:]; xpNoNivel = [:]
        d.removeObject(forKey: "niveis"); d.removeObject(forKey: "xp_nivel")
        d.set(0, forKey: "sobrevivencia_recorde")
    }

    func comprarStarterPack() -> Bool {
        guard !starterPackComprado else { return false }
        starterPackComprado = true
        ouro += Self.starterPackOuro
        _ = sortearECreditar(Self.pacotesCartas[Self.starterPackIndicePacote].quantidade)
        return true
    }

    static func formatarPreco(_ centavos: Int) -> String {
        let f = NumberFormatter()
        f.numberStyle = .currency
        f.locale = Locale(identifier: "pt_BR")
        return (f.string(from: NSNumber(value: Double(centavos) / 100)) ?? "").replacingOccurrences(of: "\u{00A0}", with: " ")
    }

    static func formatarMilhar(_ valor: Int) -> String {
        let f = NumberFormatter()
        f.numberStyle = .decimal
        f.locale = Locale(identifier: "pt_BR")
        return f.string(from: NSNumber(value: valor)) ?? "\(valor)"
    }
}
