import SwiftUI

/// Aba Coleção (DeckFragment do Android): painel do Baralho (2x4, toque remove) e as cartas
/// disponíveis (toque adiciona). As cartas usam `CartaView` no tamanho da grade de 4 colunas.
struct DeckView: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso
    let avisar: (String) -> Void
    /// Segurar a carta abre o detalhe (fica no MenuView, por cima de tudo, como no Android).
    var detalhar: (String) -> Void = { _ in }
    static let colunas = 4

    var body: some View {
        let espaco = ui.dp(10)
        let larguraConteudo = ui.larguraPainel - 2 * max(1, ui.dp(1)) - 2 * ui.dp(14)
        let carta = ui.cartaEmGrade(larguraDisponivel: larguraConteudo, colunas: Self.colunas, espaco: espaco)
        let grade = Array(repeating: GridItem(.fixed(carta.width), spacing: espaco), count: Self.colunas)
        // Modo dev: a carta continua disponível mesmo já no deck (cópias à vontade).
        let disponiveis = Baralho.cartasPermitidas.filter { progresso.modoDevAtivo || !progresso.deck.contains($0) }

        ScrollView(showsIndicators: false) {
            VStack(spacing: ui.dp(22)) {
                PainelMenu(titulo: "Baralho", detalhe: "\(progresso.cartasNoDeck.count)/\(Baralho.maxCartasDeck)") {
                    LazyVGrid(columns: grade, spacing: espaco) {
                        ForEach(1..<Baralho.tamanhoDeck, id: \.self) { slot in
                            slotDeck(slot, tamanho: carta)
                        }
                    }
                    legenda("Toque numa carta para remover · segure para ver detalhes")
                }
                PainelMenu(titulo: "Cartas disponíveis") {
                    if disponiveis.isEmpty {
                        legenda("Todas as cartas já estão no deck")
                    } else {
                        LazyVGrid(columns: grade, spacing: espaco) {
                            ForEach(disponiveis, id: \.self) { nome in
                                CartaView(nome: nome, tamanho: carta, cantoArredondado: false)
                                    .compositingGroup() // sombra só no contorno do conjunto, não em cada filho
                                    .shadow(color: .black.opacity(0.4), radius: ui.dp(3), y: ui.dp(2))
                                    .onTapGesture { adicionar(nome) }
                                    .onLongPressGesture(minimumDuration: 0.45) { detalhar(nome) }
                                    .transition(.scale.combined(with: .opacity))
                            }
                        }
                        .padding(.bottom, ui.dp(6))
                    }
                }
            }
            .frame(width: ui.larguraPainel)
            .padding(.top, ui.dp(20))
            .padding(.bottom, ui.dp(24))
            .frame(maxWidth: .infinity)
        }
    }

    @ViewBuilder
    private func slotDeck(_ slot: Int, tamanho: CGSize) -> some View {
        let nome = progresso.deck[slot]
        if nome.isEmpty {
            RoundedRectangle(cornerRadius: ui.dp(6))
                .strokeBorder(Color(argb: 0x4DFFFFFF), style: StrokeStyle(lineWidth: max(1, ui.dp(1.5)), dash: [ui.dp(5), ui.dp(4)]))
                .background(RoundedRectangle(cornerRadius: ui.dp(6)).fill(Color(argb: 0x14FFFFFF)))
                .overlay(Text("+").font(Fonte.averia.font(ui.sp(26))).foregroundStyle(Cores.textoApagado))
                .frame(width: tamanho.width, height: tamanho.height)
        } else {
            CartaView(nome: nome, tamanho: tamanho, cantoArredondado: false)
                .compositingGroup() // sombra só no contorno do conjunto, não em cada filho
                .shadow(color: .black.opacity(0.4), radius: ui.dp(3), y: ui.dp(2))
                .onTapGesture {
                    withAnimation(.spring(response: 0.3, dampingFraction: 0.75)) { progresso.removerDoDeck(slot: slot) }
                }
                .onLongPressGesture(minimumDuration: 0.45) { detalhar(nome) }
                .transition(.scale.combined(with: .opacity))
        }
    }

    private func adicionar(_ nome: String) {
        withAnimation(.spring(response: 0.3, dampingFraction: 0.75)) {
            if !progresso.adicionarAoDeck(nome) {
                avisar("Deck cheio: toque numa carta do deck para removê-la")
            }
        }
    }

    private func legenda(_ texto: String) -> some View {
        Text(texto).font(Fonte.averia.font(ui.sp(12))).foregroundStyle(Cores.textoApagado)
            .multilineTextAlignment(.center)
            .padding(.top, ui.dp(12)).padding(.bottom, ui.dp(4))
    }
}
