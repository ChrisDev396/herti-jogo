import Foundation

/// Nome e descrição das cartas (`TextosPtBr.cartas()` do Android). Os números seguem o nível
/// atual da carta (efeito base + bônus do nível), para o texto acompanhar a evolução.
enum TextosCartas {
    static func nome(_ carta: String) -> String {
        if let nome = nomes[carta] { return nome }
        if carta.hasPrefix("subminion") { return "Subminion" }
        return carta.prefix(1).uppercased() + carta.dropFirst()
    }

    /// - Parameters:
    ///   - nivel: nível da carta (efeito = base + (nível - 1) nas cartas com dano por nível).
    ///   - usosRestantes: na partida, quantos usos sobram (mana e reforço); nil fora dela.
    ///   - bonusBencao: bônus da Bênção na carta da mão, mostrado depois do valor.
    static func descricao(_ carta: String, nivel: Int = 1, usosRestantes: Int? = nil, bonusBencao: Int = 0) -> String {
        func efeito(_ n: String) -> Int {
            guard let dados = Baralho.buscar(n) else { return 0 }
            let bonus = Baralho.usosLimitados.contains(n) || dados.efeito <= 0 ? 0 : max(0, nivel - 1)
            return dados.efeito + bonus
        }
        func armadura(_ n: String) -> Int { Baralho.buscar(n)?.armadura ?? 0 }

        var texto: String
        switch carta {
        case "reforco": texto = "Compra 2 cartas"
        case "clava": texto = "Causa \(efeito("clava")) de dano a uma fileira aleatória. Ignora defesa."
        case "fantasma": texto = "\(efeito("fantasma")) de dano numa fileira aleatória. Bots: 25% de perder o ataque."
        case "machado": texto = "Causa \(efeito("machado")) de dano a todos por carta jogada no turno, contando esta."
        case "anel": texto = "Ganha \(armadura("anel")) de defesa neste turno."
        case "pocao": texto = "Recupera \(efeito("pocao")) de vida."
        case "veneno": texto = "Ganha \(armadura("veneno")) de defesa neste turno."
        case "mana": texto = "Recupera \(efeito("mana")) de mana."
        case "magia1", "magia2", "magia3": texto = "Causa \(efeito(carta)) de dano direto no minion."
        case "bola_fogo": texto = "Arraste a mira até uma unidade inimiga: causa \(efeito("bola_fogo")) de dano a ela."
        case "dalcur_a": texto = "Lança 5 morcegos em alvos aleatórios: \(efeito("dalcur_a")) de dano cada."
        case "dalcur_b": texto = "Causa \(efeito("dalcur_b")) de dano a uma unidade aleatória e cura \(efeito("dalcur_b"))."
        case "souzar_a": texto = "Dano a todos: sua mana atual × \(efeito("souzar_a"))."
        case "souzar_b": texto = "Causa \(efeito("souzar_b")) de dano a todas as unidades de uma fileira aleatória."
        case "veigar_a": texto = "Adiciona \(efeito("veigar_a")) ao efeito de todas as cartas da sua mão."
        case "veigar_b": texto = "Causa \(efeito("veigar_b")) de dano a todas as unidades da fileira ativa."
        case "baunica_a": texto = "Causa \(efeito("baunica_a")) de dano a todas as unidades ativas."
        case "baunica_b": texto = "Lança 5 espíritos em alvos aleatórios: \(efeito("baunica_b")) de dano cada."
        case "belia_a": texto = "Causa \(efeito("belia_a")) de dano a todas as unidades da fileira ativa."
        case "belia_b": texto = "Causa \(efeito("belia_b")) de dano a todas as unidades ativas."
        case "livro", "lufor_a": texto = "Ainda sem efeito."
        case "pocao_bot": texto = "Ao jogar, compre 1 carta."
        default: return ""
        }

        // Bênção: "(+N Bênção)" logo depois do primeiro número do efeito.
        if bonusBencao > 0, let dados = Baralho.buscar(carta) {
            let base = dados.efeito > 0 ? efeito(carta) : dados.armadura
            if base > 0, let r = texto.range(of: String(base)) {
                texto.insert(contentsOf: " (+\(bonusBencao) \(nome("veigar_a")))", at: r.upperBound)
            }
        }
        // Mana e reforço: usos por partida (fora) ou usos restantes (na partida).
        if Baralho.usosLimitados.contains(carta) {
            let total = 1 + max(0, nivel - 1)
            texto += usosRestantes.map { "\nUsos restantes: \($0) de \(total)" } ?? "\nUsos por partida: \(total)"
        }
        return texto
    }

    private static let nomes: [String: String] = [
        "reforco": "Reforço", "clava": "Clava", "fantasma": "Fantasma", "machado": "Machado",
        "anel": "Anel Rúnico", "pocao": "Poção", "veneno": "Veneno", "mana": "Mana Pura",
        "magia1": "Faísca", "magia2": "Raio Arcano", "magia3": "Cometa", "bola_fogo": "Bola de Fogo",
        "dalcur_a": "Morcegos", "dalcur_b": "Pacto Vital", "souzar_a": "Martelo", "souzar_b": "Trovão",
        "veigar_a": "Bênção", "veigar_b": "Pedra Rúnica", "baunica_a": "Baunica: Chamas",
        "baunica_b": "Espíritos", "belia_a": "Impacto", "belia_b": "Flores", "livro": "Livro",
        "lufor_a": "Lufor", "pocao_bot": "Poção do Bot", "baunica": "Baunica", "veigar": "Veigar",
        "souzar": "Souzar",
    ]
}
