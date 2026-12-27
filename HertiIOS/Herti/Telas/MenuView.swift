import SwiftUI

enum AbaMenu: CaseIterable { case menu, colecao, loja }

/// Menu principal (activity_menu do Android): barra do topo (configurações, ouro e recompensa),
/// conteúdo da aba e a barra de abas embaixo (Menu, Coleção, Loja).
struct MenuView: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso
    @State private var aba: AbaMenu = .menu
    @State private var aviso: Aviso?
    @State private var janela: JanelaOferta?
    @State private var janelaMenu: JanelaMenu?
    /// Cartas do deck no portal de entrada (nil = sem portal).
    @State private var portal: [String]?
    @State private var partida: SessaoPartida?
    /// Carta aberta no detalhe (segurar a carta na Coleção).
    @State private var detalhe: String?

    struct SessaoPartida: Identifiable {
        let id = UUID()
        let deck: [String]
        let fase: Int
    }

    var body: some View {
        let seguro = ui.seguro
        ZStack(alignment: .bottom) {
                // Como no Android (fundo da janela preto + app só na área sem as barras do sistema):
                // as faixas da ilha/curvas em cima e do indicador embaixo ficam pretas e a navbar e a
                // tabbar ficam inteiras dentro da área reta da tela.
                Color.black
                VStack(spacing: 0) {
                    barraTopo()
                    Group {
                        switch aba {
                        case .menu: HomeView(avisar: avisar, janela: $janela, jogar: jogar)
                        case .colecao: DeckView(avisar: avisar, detalhar: { nome in
                            withAnimation(.easeOut(duration: 0.15)) { detalhe = nome }
                        })
                        case .loja: LojaView(avisar: avisar)
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    barraAbas()
                }
                .background(Image("bg_icone4").resizable().scaledToFill().clipped())
                .clipped()
                .padding(.top, seguro.top)
                .padding(.bottom, seguro.bottom)
                if let janela {
                    JanelaOfertaView(tipo: janela, fechar: { self.janela = nil }, avisar: avisar)
                }
                if let janelaMenu {
                    JanelasMenuView(janela: janelaMenu, abrir: { self.janelaMenu = $0 }, avisar: avisar)
                        .id(janelaMenu)
                }
                if let detalhe {
                    CartaDetalheView(nome: detalhe, mostrarProgresso: true, avisar: avisar) {
                        withAnimation(.easeOut(duration: 0.15)) { self.detalhe = nil }
                    }
                    .padding(.top, seguro.top)
                    .padding(.bottom, seguro.bottom)
                    .id(detalhe)
                }
                if let partida {
                    PartidaView(deck: partida.deck, fase: partida.fase, niveis: progresso.niveis) {
                        withAnimation(.easeInOut(duration: 0.3)) { self.partida = nil }
                    }
                    .id(partida.id)
                    .transition(.opacity)
                }
                if let portal {
                    PortalTransicaoView(cartas: portal, aoCobrir: {
                        partida = SessaoPartida(deck: progresso.deck, fase: progresso.faseSelecionada)
                    }, aoTerminar: {
                        self.portal = nil
                    })
                }
                if let aviso {
                    AvisoView(aviso: aviso)
                        .padding(.bottom, ui.dp(110) + seguro.bottom)
                        .transition(.opacity)
                        .id(aviso.id)
                }
            }
            .frame(width: ui.tela.width, height: ui.tela.height)
    }

    /// Jogar: só com o deck completo (8 cartas); senão vai para a Coleção com o aviso.
    private func jogar() {
        guard portal == nil, partida == nil else { return }
        let cartas = progresso.cartasNoDeck
        guard cartas.count >= Baralho.maxCartasDeck else {
            aba = .colecao
            avisar("Complete o deck com \(Baralho.maxCartasDeck) cartas para jogar")
            return
        }
        portal = cartas
    }

    func avisar(_ texto: String) {
        let novo = Aviso(texto: texto)
        withAnimation { aviso = novo }
        Task {
            try? await Task.sleep(for: .seconds(2))
            if aviso == novo { withAnimation { aviso = nil } }
        }
    }

    // MARK: barra do topo

    private func barraTopo() -> some View {
        HStack(spacing: ui.dp(10)) {
            botaoRedondoNav(imagem: "ic_nav_engrenagem_v3") { janelaMenu = .configuracoes }
            Spacer()
            HStack(spacing: ui.dp(6)) {
                Image("ic_nav_moeda").resizable().frame(width: ui.dp(36), height: ui.dp(36))
                Text(Progresso.formatarMilhar(progresso.ouro).replacingOccurrences(of: ".", with: ","))
                    .font(Fonte.lugate.font(ui.sp(22)))
                    .foregroundStyle(Cores.menuCreme)
                    .shadow(color: .black.opacity(0.6), radius: 1, y: 1)
                    .frame(minWidth: ui.dp(70), alignment: .trailing)
                    .contentTransition(.numericText())
            }
            .padding(.leading, ui.dp(6)).padding(.trailing, ui.dp(16))
            .frame(height: ui.dp(48))
            .background(Capsule().fill(Color(argb: 0x66180A03)))
            .overlay(Capsule().stroke(Color(argb: 0x59FFF1D6), lineWidth: ui.dp(1.5)))
            // Sempre abre a janela; sem a diária de hoje fica a 60% e sem o badge (como no Android).
            botaoRedondoNav(imagem: "ic_nav_presente", badge: progresso.recompensaDiariaDisponivel) {
                janelaMenu = .recompensa
            }
            .opacity(progresso.recompensaDiariaDisponivel ? 1 : 0.6)
        }
        .padding(.horizontal, ui.dp(14))
        .frame(height: ui.dp(70))
        .background(
            ZStack {
                Image("textura5").resizable()
                LinearGradient(colors: [Color(argb: 0x55000000), .clear], startPoint: .top, endPoint: .bottom)
            })
        .compositingGroup() // sombra só no contorno do conjunto, não em cada filho
        .shadow(color: .black.opacity(0.5), radius: ui.dp(6), y: ui.dp(2))
    }

    private func botaoRedondoNav(imagem: String, badge: Bool = false, acao: @escaping () -> Void) -> some View {
        Button(action: acao) {
            ZStack(alignment: .topTrailing) {
                Image(imagem).resizable().scaledToFit().padding(ui.dp(8))
                    .frame(width: ui.dp(48), height: ui.dp(48))
                    .background(Circle().fill(Color(argb: 0x66180A03)))
                    .overlay(Circle().stroke(Color(argb: 0x59FFF1D6), lineWidth: ui.dp(1.5)))
                if badge {
                    // bg_badge_recompensa: #E5482F com aro creme de 1,5dp.
                    Circle().fill(Color(hex: 0xE5482F)).frame(width: ui.dp(12), height: ui.dp(12))
                        .overlay(Circle().strokeBorder(Cores.menuCreme, lineWidth: ui.dp(1.5)))
                        .offset(x: -ui.dp(2), y: ui.dp(2))
                }
            }
        }
        .buttonStyle(.plain)
    }

    // MARK: barra de abas

    private func barraAbas() -> some View {
        HStack(spacing: 0) {
            itemAba(.menu, imagem: "tab_menu", texto: "Menu")
            itemAba(.colecao, imagem: "tab_baralho", texto: "Coleção")
            itemAba(.loja, imagem: "tab_loja", texto: "Loja")
        }
        .frame(maxWidth: .infinity)   // ícones com largura fixa, agrupados no centro
        .padding(.horizontal, ui.dp(24))
        .padding(.bottom, ui.dp(6))
        .background(LinearGradient(colors: [Color(argb: 0xEE646464), Color(argb: 0xEE232222), Color(argb: 0xEE232222)],
                                   startPoint: .top, endPoint: .bottom))
    }

    private func itemAba(_ alvo: AbaMenu, imagem: String, texto: String) -> some View {
        let ativa = aba == alvo
        return Button {
            aba = alvo
        } label: {
            VStack(spacing: ui.dp(2)) {
                // Como no Android: a aba ativa troca para o asset "_selecionado" (sem tint/opacidade).
                Image(ativa ? imagem + "_selecionado" : imagem).resizable().scaledToFit()
                    .frame(width: ui.dp(30), height: ui.dp(30))
                    .frame(width: ui.dp(56), height: ui.dp(40))
                    .padding(.top, ui.dp(8))
                Text(texto).font(Fonte.averia.font(ui.sp(13)))
                    .foregroundStyle(ativa ? Color.white : Color(hex: 0x9A9A9A)) // @color/tab_inativa
            }
            .frame(width: ui.dp(120))   // fixa: não se espalham em tela larga
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
