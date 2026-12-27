import SwiftUI

/// Detalhe da carta (segurar a carta), o mesmo no deck e na partida, como o `exibirCartaDetalhe`
/// do Android: a carta ampliada 2,25x com a faixa do nome e da descrição (`carta_info`) logo abaixo.
/// No deck, as cartas com nível ganham em cima o selo do nível e a barra de XP / "Evoluir"
/// (a carta encolhe para 1,85x para tudo caber). Tocar em qualquer lugar fecha.
struct CartaDetalheView: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso
    let nome: String
    /// Mostra nível/XP e permite evoluir (deck). Na partida fica desligado.
    var mostrarProgresso = false
    /// Na partida: usos que restam de mana e reforço.
    var usosRestantes: Int? = nil
    /// Na partida: bônus da Bênção na carta da mão.
    var bonusBencao = 0
    var avisar: (String) -> Void = { _ in }
    let fechar: () -> Void

    @State private var revelado = false
    @State private var pulsoCarta = false
    @State private var brilho = false
    @State private var pulsoSelo = false
    @State private var textoVisivel = true

    private var comProgresso: Bool { mostrarProgresso && Progresso.temNivel(nome) }

    var body: some View {
        let escala: CGFloat = comProgresso ? 1.85 : 2.25
        let carta = CGSize(width: (ui.carta.width * escala).rounded(), height: (ui.carta.height * escala).rounded())
        let painel = CGSize(width: carta.width, height: max(1, (carta.height / 2).rounded()))
        let alturaLinha = max(1, (carta.height * 0.15).rounded())

        ZStack {
            Color(argb: 0x99000000).ignoresSafeArea()
            VStack(spacing: 0) {
                if comProgresso {
                    blocoProgresso(carta: carta, alturaLinha: alturaLinha)
                        .padding(.bottom, ui.dp(10))
                }
                CartaView(nome: nome, tamanho: carta, cantoArredondado: false)
                    .overlay(brilhoEvolucao(carta))
                    .scaleEffect(pulsoCarta ? 1.06 : 1)
                faixaDescricao(painel)
            }
            // Viés vertical 0,45 da cadeia: sobra 45% em cima e 55% embaixo.
            .modifier(ViesVertical(vies: 0.45))
        }
        .contentShape(Rectangle())
        .onTapGesture(perform: fechar)
        .onAppear { withAnimation(.easeOut(duration: 0.6)) { revelado = true } }
        .transition(.opacity)
    }

    // MARK: faixa do nome e da descrição

    private func faixaDescricao(_ tamanho: CGSize) -> some View {
        // Fontes do Android: altura da carta / 18 e / 26 em sp (densidade de referência 2,625).
        let fonteNome = ui.carta.height * 2.625 / 18
        let fonteDescricao = ui.carta.height * 2.625 / 26
        let descricao = TextosCartas.descricao(nome, nivel: progresso.nivel(nome),
                                               usosRestantes: usosRestantes, bonusBencao: bonusBencao)
        return ZStack(alignment: .topLeading) {
            Image("carta_info").resizable()
            TextoContorno(texto: TextosCartas.nome(nome), fonte: .berkshire, tamanho: fonteNome,
                          proporcao: 0.08) // BANNER_CONTORNO
                .lineLimit(1).minimumScaleFactor(0.4)
                .frame(width: tamanho.width * (1 - 2 * 0.07), height: tamanho.height * (0.195 - 0.015))
                .offset(x: tamanho.width * 0.07, y: tamanho.height * (0.015 + 0.025))
            TextoContorno(texto: descricao, fonte: .averia, tamanho: fonteDescricao,
                          proporcao: 0.08) // BANNER_CONTORNO
                .multilineTextAlignment(.center)
                .lineLimit(4).minimumScaleFactor(0.6)
                .frame(width: tamanho.width * (1 - 2 * 0.13), height: tamanho.height * (0.875 - 0.28))
                .offset(x: tamanho.width * 0.13, y: tamanho.height * (0.28 + 0.025))
                .opacity(textoVisivel ? 1 : 0)
        }
        .frame(width: tamanho.width, height: tamanho.height)
        // Abre de cima para baixo como um pergaminho (de 1/3,5 da altura até inteira em 600 ms).
        .mask(alignment: .top) {
            Rectangle().frame(height: revelado ? tamanho.height : max(1, tamanho.height / 3.5))
        }
    }

    // MARK: nível e XP (só no deck)

    private func blocoProgresso(carta: CGSize, alturaLinha: CGFloat) -> some View {
        let espaco = ui.dp(6)
        let larguraBarra = max(alturaLinha, carta.width - alturaLinha - espaco)
        let fonte = alturaLinha * 0.42
        let nivel = progresso.nivel(nome)
        let maximo = progresso.nivelMaximo(nome)
        let evoluir = progresso.podeEvoluir(nome)
        let xp = progresso.xp(nome)
        let total = progresso.xpDoNivel(nome)
        let custo = progresso.custoEvoluir(nome)
        let raio = ui.dp(15)

        return VStack(alignment: .trailing, spacing: 0) {
            // Lugar do "+50 XP" (só no modo desenvolvedor do Android; invisível mas ocupa espaço).
            Color.clear.frame(height: ui.dp(38)).padding(.bottom, ui.dp(8))
            HStack(spacing: espaco) {
                ZStack {
                    Image("level").resizable()
                    TextoContorno(texto: "\(nivel)", fonte: .lugate, tamanho: fonte)
                }
                .frame(width: alturaLinha, height: alturaLinha)
                .scaleEffect(pulsoSelo ? 1.35 : 1)

                ZStack(alignment: .leading) {
                    if evoluir {
                        FundoBotaoEvoluir(ativo: progresso.ouro >= custo, raio: raio)
                        HStack(spacing: 0) {
                            TextoContorno(texto: "Evoluir", fonte: .berkshire, tamanho: fonte,
                                          cor: Color(argb: 0xFFFFF4E6))
                            TextoContorno(texto: "\(custo)", fonte: .lugate, tamanho: fonte)
                                .padding(.leading, alturaLinha * 0.3)
                            Image("ic_nav_moeda").resizable()
                                .frame(width: alturaLinha * 0.62, height: alturaLinha * 0.62)
                                .padding(.leading, alturaLinha * 0.12)
                        }
                        .frame(maxWidth: .infinity)
                    } else {
                        RoundedRectangle(cornerRadius: raio).fill(Color(argb: 0xE6000000))
                        RoundedRectangle(cornerRadius: raio)
                            .fill(LinearGradient(colors: [Color(hex: 0x4FA8FF), Color(hex: 0x9FE3FF)],
                                                 startPoint: .leading, endPoint: .trailing))
                            .frame(width: maximo ? larguraBarra : larguraBarra * CGFloat(xp) / CGFloat(max(1, total)))
                        RoundedRectangle(cornerRadius: raio).strokeBorder(Color(argb: 0xCCFFFFFF), lineWidth: max(1, ui.dp(1)))
                        TextoContorno(texto: maximo ? "Nível máximo" : "\(xp)/\(total)",
                                      fonte: .lugate, tamanho: fonte)
                            .frame(maxWidth: .infinity)
                    }
                }
                .frame(width: larguraBarra, height: alturaLinha)
                .clipShape(RoundedRectangle(cornerRadius: raio))
                .contentShape(Rectangle())
                .onTapGesture { if evoluir { evoluirCarta() } }
            }
        }
        .frame(width: carta.width, alignment: .trailing)
        // Toques no bloco não fecham o detalhe.
        .contentShape(Rectangle())
        .onTapGesture {}
    }

    private func evoluirCarta() {
        switch progresso.evoluir(nome) {
        case .ouroInsuficiente:
            avisar("Ouro insuficiente")
        case .evoluiu:
            avisar("Nível \(progresso.nivel(nome))!")
            withAnimation(.easeOut(duration: 0.16)) { pulsoSelo = true }
            withAnimation(.easeOut(duration: 0.22).delay(0.16)) { pulsoSelo = false }
            // A carta pulsa com um brilho dourado e a descrição troca para os valores do novo nível.
            withAnimation(.easeOut(duration: 0.18)) { pulsoCarta = true; brilho = true }
            withAnimation(.spring(response: 0.32, dampingFraction: 0.55).delay(0.18)) { pulsoCarta = false }
            withAnimation(.easeIn(duration: 0.52).delay(0.18)) { brilho = false }
            withAnimation(.easeOut(duration: 0.14)) { textoVisivel = false }
            withAnimation(.easeIn(duration: 0.26).delay(0.14)) { textoVisivel = true }
        default:
            break
        }
    }

    private func brilhoEvolucao(_ carta: CGSize) -> some View {
        Rectangle()
            .fill(RadialGradient(colors: [Color(argb: 0x00FFD86B), Color(argb: 0x55FFD86B), Color(argb: 0xCCFFC94A)],
                                 center: .center, startRadius: 0, endRadius: max(carta.width, carta.height) * 0.75))
            .overlay(Rectangle().strokeBorder(Color(argb: 0xFFFFD86B), lineWidth: ui.dp(3)))
            .opacity(brilho ? 1 : 0)
            .allowsHitTesting(false)
    }
}

/// Barra cheia vira o botão "Evoluir" (`btn_evoluir_ativo` amarelo / `btn_evoluir_inativo` cinza).
private struct FundoBotaoEvoluir: View {
    @Environment(\.tamanhoUI) private var ui
    let ativo: Bool
    let raio: CGFloat

    var body: some View {
        let contorno: [Color] = ativo ? [Color(hex: 0xF5DC88), Color(hex: 0xA07E26)] : [Color(hex: 0xDADADA), Color(hex: 0x8E8E8E)]
        let miolo: [Color] = ativo ? [Color(hex: 0xEDC85E), Color(hex: 0xE1B84D), Color(hex: 0xC49C34)]
                                   : [Color(hex: 0xC2C2C2), Color(hex: 0xB0B0B0), Color(hex: 0x9A9A9A)]
        ZStack(alignment: .top) {
            RoundedRectangle(cornerRadius: raio).fill(LinearGradient(colors: contorno, startPoint: .top, endPoint: .bottom))
            RoundedRectangle(cornerRadius: max(0, raio - ui.dp(2)))
                .fill(LinearGradient(colors: miolo, startPoint: .top, endPoint: .bottom))
                .padding(ui.dp(2))
            RoundedRectangle(cornerRadius: ui.dp(6))
                .fill(LinearGradient(colors: [Color(argb: ativo ? 0x59FFFFFF : 0x33FFFFFF), .clear], startPoint: .top, endPoint: .bottom))
                .frame(height: ui.dp(9))
                .padding(.horizontal, ui.dp(12)).padding(.top, ui.dp(4))
        }
    }
}

/// Posiciona o conteúdo na vertical com viés (como `verticalBias` de uma cadeia do ConstraintLayout).
private struct ViesVertical: ViewModifier {
    let vies: CGFloat
    func body(content: Content) -> some View {
        GeometryReader { geo in
            content
                .fixedSize()
                .frame(width: geo.size.width)
                .modifier(PosicaoVies(vies: vies, altura: geo.size.height))
        }
    }
}

private struct PosicaoVies: ViewModifier {
    let vies: CGFloat
    let altura: CGFloat
    @State private var alturaConteudo: CGFloat = 0
    func body(content: Content) -> some View {
        content
            .background(GeometryReader { g in Color.clear.onAppear { alturaConteudo = g.size.height }
                .onChange(of: g.size.height) { _, h in alturaConteudo = h } })
            .offset(y: max(0, (altura - alturaConteudo) * vies))
            .frame(height: altura, alignment: .top)
    }
}
