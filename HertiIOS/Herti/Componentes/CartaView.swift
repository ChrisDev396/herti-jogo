import SwiftUI

/// Carta do jogo igual à do Android (`Suporte.criarCarta` + `Tipo.imagemCarta` + `configRuna`):
/// arte, sombra e borda esticadas na carta inteira e os marcadores nas posições/porcentagens de
/// `MedidasCarta`: mana (topo esquerdo), recarga (baixo esquerdo), tipo (baixo centro) e vida
/// (baixo direito), cada um aparecendo conforme o tipo da carta.
struct CartaView: View {
    let nome: String
    let tamanho: CGSize
    /// O detalhe do Android tem cantos retos; as grades usam o canto arredondado.
    var cantoArredondado = true
    /// Base dos marcadores (na partida, a carta padrão; ver `MedidasCarta.status`).
    var status: CGSize? = nil

    var body: some View {
        let m = MedidasCarta(tamanho: tamanho, status: status)
        let dados = Baralho.buscar(nome)
        let tipo = dados?.tipo ?? "arma"
        ZStack(alignment: .topLeading) {
            Image(nome).resizable()
            Image("sombra").resizable()
            Image("borda_padrao").resizable()

            // Tipo (sempre visível): círculo padrão com o ícone do tipo.
            marcador(m, .baixoCentro) {
                ZStack {
                    Image("circulo_padrao").resizable()
                    Image(Self.iconeTipo(tipo)).resizable().scaledToFit()
                }
            }
            // Recarga: círculo vazio (o herói mostra a mana aqui).
            if Self.mostraRecarga(tipo) {
                marcador(m, .baixoEsquerda) {
                    ZStack {
                        Image(tipo == "heroi" ? "icone_mana" : "circulo_padrao").resizable()
                        if tipo == "heroi", let dados { numero(m, dados.mana) }
                    }
                }
            }
            // Vida: bola com o valor.
            if Self.mostraVida(tipo), let dados {
                marcador(m, .baixoDireita) {
                    ZStack { Image("bola").resizable(); numero(m, dados.vida) }
                }
            }
            // Mana (custo) no topo esquerdo.
            if Self.mostraMana(tipo), let dados {
                marcador(m, .topoEsquerda) {
                    ZStack { Image("icone_mana").resizable(); numero(m, dados.mana) }
                }
            }
        }
        .frame(width: tamanho.width, height: tamanho.height)
        .clipShape(RoundedRectangle(cornerRadius: cantoArredondado ? m.raio : 0))
    }

    private func marcador<C: View>(_ m: MedidasCarta, _ posicao: PosicaoMarcador,
                                   @ViewBuilder conteudo: () -> C) -> some View {
        let c = m.centro(posicao)
        return conteudo()
            .frame(width: m.marcador, height: m.marcador)
            .position(x: c.x, y: c.y)
    }

    private func numero(_ m: MedidasCarta, _ valor: Int) -> some View {
        TextoContorno(texto: "\(valor)", fonte: .lugate, tamanho: m.fonteMarcador)
            .padding(.horizontal, m.margemTextoLado)
            .padding(.vertical, m.margemTextoVertical)
            .minimumScaleFactor(0.3)
    }

    static func iconeTipo(_ tipo: String) -> String {
        switch tipo {
        case "heroi": return "heroi"
        case "unidade": return "minion"
        case "chefe": return "chefe"
        case "sentinela", "magia": return "magia_icone"
        case "habilidade": return "habilidade"
        case "armadura": return "armadura"
        case "consumivel": return "fogo"
        default: return "item"
        }
    }

    static func mostraRecarga(_ t: String) -> Bool { !["unidade", "chefe", "sentinela", "magia", "consumivel"].contains(t) }
    static func mostraVida(_ t: String) -> Bool { !["arma", "armadura", "sentinela", "magia", "consumivel", "habilidade"].contains(t) }
    static func mostraMana(_ t: String) -> Bool { !["heroi", "unidade", "chefe", "sentinela", "magia"].contains(t) }
}
