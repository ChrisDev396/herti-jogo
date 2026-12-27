import SwiftUI

/// Responsividade específica da carta, nas mesmas porcentagens do `Suporte.criarCarta` do Android:
/// marcadores com 15% da altura da carta, afastados 5% da largura das bordas; o texto do marcador
/// ocupa a área interna (margem de 0,5% da altura dos lados e 2,5x isso em cima/embaixo) e o contorno
/// preto tem 5% do tamanho da fonte (StrokeTextView). Assim a carta fica igual em qualquer tamanho.
struct MedidasCarta {
    static let tamanhoMarcadorPorcento: CGFloat = 15
    static let margemMarcadorPorcento: CGFloat = 5
    static let tamanhoAcaoBotPorcento: CGFloat = 35

    let tamanho: CGSize
    /// Base dos marcadores (`paramsStatus` do Android). Na partida é a carta padrão
    /// (área/3 x área/4,7), maior que a carta do campo/mão, então os marcadores ficam maiores.
    var status: CGSize

    init(tamanho: CGSize, status: CGSize? = nil) {
        self.tamanho = tamanho
        self.status = status ?? tamanho
    }

    var marcador: CGFloat { max(1, status.height * Self.tamanhoMarcadorPorcento / 100) }
    var margem: CGFloat { status.width * Self.margemMarcadorPorcento / 100 }
    var margemTextoLado: CGFloat { status.height * 0.5 / 100 }
    var margemTextoVertical: CGFloat { (margemTextoLado * 2.5).rounded() }

    /// Fonte do número dentro do marcador (auto-size uniforme do Android: o maior que cabe na área).
    /// Medido nas capturas do Android: os números ocupam ~61% do marcador, o que dá uma fonte
    /// de ~1,04x a área útil (o auto-size do Android mede a Lugate com altura de linha menor).
    var fonteMarcador: CGFloat { max(4, (marcador - 2 * margemTextoVertical) * 1.04) }

    /// Cantos da carta (a arte já tem a moldura, então o recorte é pequeno).
    var raio: CGFloat { tamanho.width * 0.04 }

    /// Posição do centro de um marcador em cada canto.
    func centro(_ posicao: PosicaoMarcador) -> CGPoint {
        let meio = marcador / 2
        switch posicao {
        case .topoEsquerda: return CGPoint(x: margem + meio, y: margem + meio)
        case .topoDireita: return CGPoint(x: tamanho.width - margem - meio, y: margem + meio)
        case .baixoEsquerda: return CGPoint(x: margem + meio, y: tamanho.height - margem - meio)
        case .baixoDireita: return CGPoint(x: tamanho.width - margem - meio, y: tamanho.height - margem - meio)
        case .baixoCentro: return CGPoint(x: tamanho.width / 2, y: tamanho.height - margem - meio)
        case .centro: return CGPoint(x: tamanho.width / 2, y: tamanho.height / 2)
        }
    }
}

enum PosicaoMarcador {
    case topoEsquerda, topoDireita, baixoEsquerda, baixoDireita, baixoCentro, centro
}
