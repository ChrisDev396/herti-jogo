import Foundation

/// Dados de uma carta (mesmos campos do `Baralho.CartaDados` do Android).
struct CartaDados: Identifiable, Equatable {
    let nome: String
    let vida: Int
    let tipo: String
    let efeito: Int
    let mana: Int
    var armadura: Int = 0

    var id: String { nome }
    func isTipo(_ t: String) -> Bool { tipo == t }
}

/// Coleção de cartas e regras do deck, portadas do `Baralho.java`.
enum Baralho {
    static let jogador = "jogador"
    /// Deck: posição 0 = jogador interno + 8 cartas (grade 2x4).
    static let tamanhoDeck = 9
    static let maxCartasDeck = tamanhoDeck - 1

    static let colecao: [CartaDados] = [
        CartaDados(nome: jogador, vida: 17, tipo: "heroi", efeito: 3, mana: 3),
        CartaDados(nome: "minion1", vida: 18, tipo: "unidade", efeito: 2, mana: 0),
        CartaDados(nome: "minion2", vida: 17, tipo: "unidade", efeito: 3, mana: 0),
        CartaDados(nome: "minion3", vida: 20, tipo: "unidade", efeito: 3, mana: 0, armadura: 6),
        CartaDados(nome: "minion4", vida: 25, tipo: "unidade", efeito: 3, mana: 0, armadura: 3),
        CartaDados(nome: "minion5", vida: 31, tipo: "unidade", efeito: 3, mana: 0, armadura: 4),
        CartaDados(nome: "minion6", vida: 35, tipo: "unidade", efeito: 4, mana: 0, armadura: 2),
        CartaDados(nome: "reforco", vida: 6, tipo: "arma", efeito: 2, mana: 1),
        CartaDados(nome: "clava", vida: 7, tipo: "arma", efeito: 3, mana: 1),
        // Foice Sombria (kit) desativada: fora da coleção e dos decks.
        // CartaDados(nome: "kit", vida: 7, tipo: "arma", efeito: 3, mana: 1),
        CartaDados(nome: "fantasma", vida: 6, tipo: "arma", efeito: 3, mana: 1),
        CartaDados(nome: "machado", vida: 9, tipo: "arma", efeito: 2, mana: 2),
        CartaDados(nome: "anel", vida: 7, tipo: "arma", efeito: 0, mana: 2, armadura: 5),
        CartaDados(nome: "pocao", vida: 7, tipo: "arma", efeito: 2, mana: 1),
        CartaDados(nome: "veneno", vida: 4, tipo: "arma", efeito: 0, mana: 1, armadura: 2),
        CartaDados(nome: "mana", vida: 7, tipo: "arma", efeito: 2, mana: 1),
        CartaDados(nome: "bola_fogo", vida: 7, tipo: "arma", efeito: 6, mana: 2),
        CartaDados(nome: "baunica_b", vida: 8, tipo: "arma", efeito: 1, mana: 1),
        CartaDados(nome: "veigar_a", vida: 8, tipo: "arma", efeito: 2, mana: 1),
        CartaDados(nome: "dalcur_a", vida: 8, tipo: "arma", efeito: 1, mana: 1),
        CartaDados(nome: "belia_a", vida: 7, tipo: "arma", efeito: 3, mana: 1),
        CartaDados(nome: "belia_b", vida: 8, tipo: "arma", efeito: 2, mana: 2),
        CartaDados(nome: "magia1", vida: 0, tipo: "arma", efeito: 3, mana: 1),
        CartaDados(nome: "magia2", vida: 0, tipo: "arma", efeito: 5, mana: 2),
        CartaDados(nome: "magia3", vida: 0, tipo: "arma", efeito: 7, mana: 3),
        CartaDados(nome: "souzar_a", vida: 8, tipo: "arma", efeito: 3, mana: 1),
        CartaDados(nome: "souzar_b", vida: 6, tipo: "arma", efeito: 15, mana: 3),
        CartaDados(nome: "livro", vida: 0, tipo: "arma", efeito: 0, mana: 1),
        CartaDados(nome: "lufor_a", vida: 0, tipo: "arma", efeito: 0, mana: 1),
    ]

    /// Cartas que só existem na partida: subminions (gerados pelo minion) e a poção do bot.
    static let especiaisPartida: [CartaDados] = [
        CartaDados(nome: "subminion1", vida: 5, tipo: "unidade", efeito: 1, mana: 0),
        CartaDados(nome: "subminion2", vida: 7, tipo: "unidade", efeito: 1, mana: 0),
        CartaDados(nome: "subminion3", vida: 7, tipo: "unidade", efeito: 1, mana: 0, armadura: 3),
        CartaDados(nome: "subminion4", vida: 7, tipo: "unidade", efeito: 2, mana: 0, armadura: 2),
        CartaDados(nome: "subminion5", vida: 6, tipo: "unidade", efeito: 2, mana: 0, armadura: 3),
        CartaDados(nome: "subminion6", vida: 8, tipo: "unidade", efeito: 2, mana: 0, armadura: 3),
        CartaDados(nome: "pocao_bot", vida: 1, tipo: "consumivel", efeito: 0, mana: 1),
    ]

    /// Genéricas usadas para completar o deck padrão, em ordem de prioridade.
    static let genericasPadrao = ["bola_fogo", "pocao", "clava", "machado", "veneno", "fantasma", "livro", "lufor_a"]

    /// Minion guardião de cada fase da campanha (fase 1 = minion1...).
    static let minions = ["minion1", "minion2", "minion3", "minion4", "minion5", "minion6"]
    static let nivelMaximoFase = 6
    /// Cartas com usos por partida (o nível aumenta os usos, não o efeito).
    static let usosLimitados: Set<String> = ["mana", "reforco"]

    static let nomes: [String: String] = [
        "reforco": "Reforço", "clava": "Clava", "fantasma": "Fantasma", "machado": "Machado",
        "anel": "Anel Rúnico", "pocao": "Poção", "veneno": "Veneno", "mana": "Mana Pura",
        "magia1": "Faísca", "magia2": "Raio Arcano", "magia3": "Cometa", "bola_fogo": "Bola de Fogo",
        "dalcur_a": "Morcegos", "souzar_a": "Martelo", "souzar_b": "Trovão", "veigar_a": "Bênção",
        "baunica_b": "Espíritos", "belia_a": "Impacto", "belia_b": "Flores", "livro": "Livro",
        "lufor_a": "Lufor", "kit": "Kit",
    ]

    static func buscar(_ nome: String) -> CartaDados? {
        let chave = nome.lowercased()
        return colecao.first { $0.nome == chave } ?? especiaisPartida.first { $0.nome == chave }
    }

    static func nomeExibicao(_ nome: String) -> String {
        nomes[nome] ?? nome.capitalized
    }

    /// Cartas fora da coleção e do deck: só aparecem como drop do modo Sobrevivência.
    static let soDropSobrevivencia: Set<String> = ["mana", "reforco"]

    /// Cartas que o jogador pode pôr no deck (armas e armaduras da coleção).
    static var cartasPermitidas: [String] {
        colecao.filter { ($0.isTipo("arma") || $0.isTipo("armadura")) && !soDropSobrevivencia.contains($0.nome) }.map(\.nome)
    }

    static var deckPadrao: [String] {
        var deck = [jogador] + genericasPadrao.prefix(maxCartasDeck)
        while deck.count < tamanhoDeck { deck.append("") }
        return deck
    }
}
