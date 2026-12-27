import SwiftUI

/// Aba Menu (HomeFragment do Android): Premium e Starter Pack no topo, carrossel das fases
/// (ou o banner da Sobrevivência), abas Campanha/Sobrevivência e o botão Jogar.
struct HomeView: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso
    let avisar: (String) -> Void

    /// O Starter Pack abre sozinho uma vez por abertura do app (enquanto não for comprado).
    private static var starterJaMostrado = false
    @Binding var janela: JanelaOferta?
    /// Toque em Jogar (o MenuView confere o deck e abre o portal da partida).
    var jogar: () -> Void = {}

    var body: some View {
        GeometryReader { geo in
            VStack(spacing: 0) {
                BotoesOferta(abrirPremium: { janela = .premium }, abrirStarter: { janela = .starter })
                    .padding(.horizontal, ui.dp(16))
                    .padding(.top, ui.dp(16))
                GeometryReader { area in
                    let cartaFase = tamanhoCartaFase(area: area.size)
                    Group {
                        if progresso.modoSobrevivencia {
                            // Mesma largura do Jogar (16dp de margem, no máximo 380dp).
                            BannerSobrevivencia(tamanho: CGSize(width: min(area.size.width, min(geo.size.width - 2 * ui.dp(16), ui.dp(380))),
                                                                height: cartaFase.height),
                                                cartaFase: cartaFase,
                                                recorde: UserDefaults.standard.integer(forKey: "sobrevivencia_recorde"))
                        } else {
                            CarrosselFases(tamanhoCarta: cartaFase, avisar: avisar)
                        }
                    }
                    .frame(width: area.size.width, height: area.size.height)
                }
                .padding(.top, ui.dp(8))
                .padding(.bottom, ui.dp(16))
                AbasModo()
                    .frame(height: ui.dp(46))
                    // layout_constraintWidth_max="380dp" do Android (tablets).
                    .frame(maxWidth: ui.dp(380))
                    .padding(.horizontal, ui.dp(16))
                    .padding(.bottom, ui.dp(18))
                Button(action: jogar) {
                    Text("Jogar")
                        .font(Fonte.berkshire.font(ui.sp(30)))
                        .foregroundStyle(Color(argb: 0xFFFFF4E6))
                        .sombraTextoAndroid(raioPx: 3, dyPx: 2, cor: Color(argb: 0xB3000000))
                        .padding(.bottom, ui.dp(4))
                }
                .buttonStyle(EstiloBotaoLaranja(formato: .jogar))
                .frame(height: ui.dp(68))
                .frame(maxWidth: ui.dp(380))
                .padding(.horizontal, ui.dp(16))
                .padding(.bottom, ui.dp(28))
            }
        }
        .task {
            if !Self.starterJaMostrado && !progresso.starterPackComprado && !progresso.modoDevAtivo {
                Self.starterJaMostrado = true
                try? await Task.sleep(for: .milliseconds(700))
                janela = .starter
            }
        }
    }

    /// Tamanho das cartas de fase (`getTamanhoCartaFase` do Android).
    private func tamanhoCartaFase(area: CGSize) -> CGSize {
        let folga = ui.dp(6)
        var altura = max(ui.dp(120), area.height - 2 * folga)
        var largura = (altura * 0.68).rounded()
        let maxima = min(ui.dp(230), (area.width * 0.42).rounded())
        largura = max(ui.dp(92), min(maxima, largura))
        altura = min(altura, (largura / 0.58).rounded())
        return CGSize(width: largura, height: altura)
    }
}

// MARK: - Premium e Starter Pack

/// Botões redondos: Premium à esquerda (só a coroa, sem animação)
/// e Starter Pack à direita (some depois de comprado).
struct BotoesOferta: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso
    let abrirPremium: () -> Void
    let abrirStarter: () -> Void
    var body: some View {
        HStack(alignment: .top) {
            botao(texto: "Premium", acao: abrirPremium) {
                Image("ic_premium_coroa").resizable().scaledToFit().padding(ui.dp(6))
            } fundo: {
                progresso.premium
                    ? AnyView(Circle().fill(RadialGradient(colors: [Color(hex: 0x3A3018), Color(hex: 0x1A2430), Cores.fundoCarta],
                                                            center: .center, startRadius: 0, endRadius: ui.dp(30)))
                        .overlay(Circle().stroke(Cores.menuOuro, lineWidth: ui.dp(2.5))))
                    : AnyView(Circle().fill(Cores.fundoCarta).overlay(Circle().stroke(Color(hex: 0xD9A441), lineWidth: ui.dp(2))))
            }
            Spacer()
            if !progresso.starterPackComprado {
                botao(texto: "Starter Pack", acao: abrirStarter) {
                    Image("ic_starter_pack").resizable().scaledToFit().padding(ui.dp(6))
                } fundo: {
                    AnyView(Circle().fill(Cores.fundoCarta).overlay(Circle().stroke(Color(hex: 0xD9A441), lineWidth: ui.dp(2))))
                }
            }
        }
    }

    private func botao<I: View>(texto: String, acao: @escaping () -> Void,
                                @ViewBuilder icone: () -> I, fundo: () -> AnyView) -> some View {
        Button(action: acao) {
            VStack(spacing: ui.dp(4)) {
                icone()
                    .frame(width: ui.dp(56), height: ui.dp(56))
                    .background(fundo())
                    .compositingGroup() // sombra só no contorno do conjunto, não em cada filho
                    .shadow(color: .black.opacity(0.5), radius: ui.dp(4), y: ui.dp(2))
                Text(texto).font(Fonte.averia.font(ui.sp(12)).bold())
                    .foregroundStyle(Cores.menuOuro)
                    .shadow(color: Color(argb: 0xCC000000), radius: 2, y: 1)
            }
        }
        .buttonStyle(.plain)
    }
}

enum JanelaOferta { case premium, starter }

/// Janela no estilo dos painéis do menu (`criarDialogPainel`): Premium ou Starter Pack.
struct JanelaOfertaView: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso
    let tipo: JanelaOferta
    let fechar: () -> Void
    let avisar: (String) -> Void

    var body: some View {
        ZStack {
            Color.black.opacity(0.75).ignoresSafeArea().onTapGesture(perform: fechar)
            PainelMenu(titulo: tipo == .premium ? "Seja Premium" : "Starter Pack", losango: false) {
                VStack(spacing: ui.dp(8)) {
                    Image(tipo == .premium ? "ic_premium_coroa" : "ic_starter_pack").resizable().scaledToFit()
                        .frame(width: ui.dp(84), height: ui.dp(84))
                    if tipo == .premium { conteudoPremium } else { conteudoStarter }
                    Button("Fechar", action: fechar)
                        .font(Fonte.averia.font(ui.sp(15)).bold())
                        .foregroundStyle(Cores.textoApagado)
                        .padding(.vertical, ui.dp(10))
                }
            }
            .frame(width: min(ui.tela.width - 2 * ui.dp(20), ui.dp(400)))
        }
        .transition(.opacity)
    }

    @ViewBuilder private var conteudoPremium: some View {
        linha("ic_anuncio_premiado", "Sem anúncios", "Jogue sem interrupções")
        linha("ic_nav_presente", "Recompensa diária em dobro",
              "\(Progresso.ouroRecompensaDiaria * Progresso.premiumMultiplicadorDiaria) moedas por dia")
        linha("ic_nav_moeda", "+\(Progresso.premiumBonusPartidaPorcento)% de moedas nas partidas", "Em toda vitória e derrota")
        if progresso.premium {
            Text("✦ Premium ativo ✦").font(Fonte.berkshire.font(ui.sp(22))).foregroundStyle(Cores.menuOuro)
                .frame(height: ui.dp(52))
        } else {
            botaoCompra("Ativar · \(Progresso.formatarPreco(Progresso.premiumPrecoCentavos))") {
                progresso.ativarPremium()
                avisar("Premium ativado!")
                fechar()
            }
        }
    }

    @ViewBuilder private var conteudoStarter: some View {
        Text("Oferta única para começar forte")
            .font(Fonte.averia.font(ui.sp(14))).foregroundStyle(Cores.textoApagado)
        linha("ic_nav_moeda", "\(Progresso.formatarMilhar(Progresso.starterPackOuro)) moedas", "Para evoluir suas cartas")
        linha("ic_pilha_compra", "\(Progresso.pacotesCartas[Progresso.starterPackIndicePacote].quantidade) cartas",
              "Pacote médio de cartas")
        botaoCompra("Comprar · \(Progresso.formatarPreco(Progresso.starterPackPrecoCentavos))") {
            if progresso.comprarStarterPack() { avisar("Starter Pack recebido!") }
            fechar()
        }
    }

    private func linha(_ icone: String, _ titulo: String, _ descricao: String) -> some View {
        HStack(spacing: ui.dp(12)) {
            Image(icone).resizable().scaledToFit().frame(width: ui.dp(36), height: ui.dp(36))
            VStack(alignment: .leading, spacing: 0) {
                Text(titulo).font(Fonte.averia.font(ui.sp(16)).bold()).foregroundStyle(Cores.destaqueClaro)
                Text(descricao).font(Fonte.averia.font(ui.sp(13))).foregroundStyle(Cores.textoApagado)
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, ui.dp(12)).padding(.vertical, ui.dp(8))
        .background(FundoOpcao())
    }

    private func botaoCompra(_ texto: String, acao: @escaping () -> Void) -> some View {
        Button(action: acao) {
            Text(texto).font(Fonte.berkshire.font(ui.sp(22))).foregroundStyle(Color(argb: 0xFFFFF4E6))
                .sombraTextoAndroid(raioPx: 2, dyPx: 1, cor: Color(argb: 0xAA000000))
                .padding(.horizontal, ui.dp(12)).padding(.bottom, ui.dp(4))
        }
        .buttonStyle(EstiloBotaoLaranja(formato: .compacto))
        .frame(height: ui.dp(52))
        .padding(.top, ui.dp(14))
    }
}

// MARK: - Fases

/// Carrossel das fases da campanha (`criarCartaFase`): arte do guardião, selo com o número,
/// check nas concluídas, cadeado nas bloqueadas e o título "Fase N".
struct CarrosselFases: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso
    let tamanhoCarta: CGSize
    let avisar: (String) -> Void
    @State private var focada: Int?

    var body: some View {
        GeometryReader { geo in
            ScrollViewReader { leitor in
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: ui.dp(4)) {
                        ForEach(1...Baralho.nivelMaximoFase, id: \.self) { fase in
                            cartaFase(fase)
                                .id(fase)
                                .onTapGesture { tocar(fase, leitor: leitor) }
                        }
                    }
                    .scrollTargetLayout()
                    .frame(height: geo.size.height)
                }
                .contentMargins(.horizontal, (geo.size.width - tamanhoCarta.width) / 2, for: .scrollContent)
                .scrollTargetBehavior(.viewAligned)
                .scrollPosition(id: $focada, anchor: .center)
                .onAppear { focada = progresso.faseSelecionada }
            }
        }
    }

    private func tocar(_ fase: Int, leitor: ScrollViewProxy) {
        withAnimation(.easeInOut(duration: 0.3)) { focada = fase }
        if fase > progresso.faseLiberada {
            avisar("Fase bloqueada")
            return
        }
        withAnimation(.spring(response: 0.3)) { progresso.faseSelecionada = fase }
    }

    private func cartaFase(_ fase: Int) -> some View {
        let selecionada = fase == progresso.faseSelecionada
        let bloqueada = fase > progresso.faseLiberada
        let concluida = fase < progresso.faseLiberada
        let largura = tamanhoCarta.width
        let raio = ui.dp(14)
        let borda = selecionada ? ui.dp(3) : max(1, ui.dp(1))
        let corBorda: Color = selecionada ? Cores.menuOuro
            : bloqueada ? Color(hex: 0x2C3E4C) : concluida ? Color(argb: 0x99FFD36B) : Color(hex: 0x4D6B7F)
        let selo = max(ui.dp(22), (largura * 0.2).rounded())
        return ZStack {
            // Arte: corta a faixa decorativa do topo/base (2,2% da altura) e preenche a carta.
            Image(Baralho.minions[fase - 1]).resizable().scaledToFill()
                .frame(width: largura, height: tamanhoCarta.height * 1.044)
                .frame(width: largura, height: tamanhoCarta.height)
                .clipped()
                // Mesmo filtro do Android (ColorMatrix): bloqueada = cinza × (0,45; 0,45; 0,5),
                // não selecionada = cores × 0,8. Multiplica as cores em vez de subtrair brilho.
                .saturation(bloqueada ? 0 : 1)
                .colorMultiply(bloqueada ? Color(red: 0.45, green: 0.45, blue: 0.5)
                               : selecionada ? .white : Color(white: 0.8))
            LinearGradient(colors: [Color(argb: 0x000A1520), Color(argb: 0x990A1520), Color(argb: 0xF20A1520)],
                           startPoint: .top, endPoint: .bottom)
                .frame(height: tamanhoCarta.height * 0.5)
                .frame(maxHeight: .infinity, alignment: .bottom)
            if bloqueada {
                Image("cadeado").resizable().renderingMode(.template).scaledToFit()
                    .foregroundStyle(Color(hex: 0xDCE3E8))
                    .frame(width: largura * 0.3, height: largura * 0.3)
            }
            Text("Fase \(fase)")
                .font(Fonte.berkshire.font(largura * 0.15))
                .foregroundStyle(bloqueada ? Color(hex: 0x9DAAB4) : selecionada ? Cores.menuOuro : Cores.menuCreme)
                .shadow(color: Color(argb: 0xCC000000), radius: ui.dp(3), y: ui.dp(1))
                .lineLimit(1)
                .padding(.bottom, tamanhoCarta.height * 0.06)
                .frame(maxHeight: .infinity, alignment: .bottom)
            Text("\(fase)")
                .font(Fonte.lugate.font(selo * 0.55).bold())
                .foregroundStyle(bloqueada ? Color(hex: 0xB7C3CC) : Color(hex: 0x3A1E06))
                .frame(width: selo, height: selo)
                .background(Circle().fill(LinearGradient(colors: bloqueada ? [Color(hex: 0x4A5966), Color(hex: 0x2A3640)]
                                                         : [Color(hex: 0xFFE7A3), Color(hex: 0xD99A2B)], startPoint: .top, endPoint: .bottom)))
                .overlay(Circle().stroke(bloqueada ? Color(hex: 0x6D7C88) : Color(hex: 0x8A5A1C), lineWidth: max(1, ui.dp(1))))
                .padding(ui.dp(8))
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            if concluida && !bloqueada {
                Image("check_on").resizable().renderingMode(.template).scaledToFit()
                    .foregroundStyle(Color(hex: 0x3A1E06))
                    .padding(selo * 0.2)
                    .frame(width: selo, height: selo)
                    .background(Circle().fill(LinearGradient(colors: [Color(hex: 0xFFE7A3), Color(hex: 0xD99A2B)], startPoint: .top, endPoint: .bottom)))
                    .overlay(Circle().stroke(Color(hex: 0x8A5A1C), lineWidth: max(1, ui.dp(1))))
                    .padding(ui.dp(8))
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)
            }
        }
        .frame(width: largura, height: tamanhoCarta.height)
        .background(Cores.fundoCarta)
        .clipShape(RoundedRectangle(cornerRadius: max(0, raio - borda)))
        .padding(borda)
        .background(RoundedRectangle(cornerRadius: raio).fill(Cores.fundoCarta))
        .overlay(RoundedRectangle(cornerRadius: raio).strokeBorder(corBorda, lineWidth: borda))
        .compositingGroup() // sombra só no contorno do conjunto, não em cada filho
        .shadow(color: .black.opacity(0.55), radius: selecionada ? ui.dp(10) : ui.dp(3), y: ui.dp(2))
        .scaleEffect(selecionada ? 1 : 0.94)
    }
}

/// Banner único da Sobrevivência (`criarBannerSobrevivencia`): uma fita de cada minion lado a lado,
/// selo "∞" no topo, título e o recorde (só quando já existe um).
struct BannerSobrevivencia: View {
    @Environment(\.tamanhoUI) private var ui
    let tamanho: CGSize
    /// Carta de fase: o selo e os textos usam a largura dela, como no Android.
    let cartaFase: CGSize
    let recorde: Int
    private let focos: [String: CGFloat] = ["minion1": 0.45, "minion2": 0.6, "minion5": 0.63]

    var body: some View {
        let raio = ui.dp(14)
        let borda = ui.dp(3)
        let selo = max(ui.dp(22), (cartaFase.width * 0.2).rounded())
        ZStack {
            FitasMinions(minions: Baralho.minions, focos: focos)
            // Degradês para leitura do selo (topo) e do título (base).
            VStack(spacing: 0) {
                LinearGradient(colors: [Color(argb: 0x990A1520), Color(argb: 0x000A1520)], startPoint: .top, endPoint: .bottom)
                    .frame(height: tamanho.height * 0.22)
                Spacer(minLength: 0)
                LinearGradient(colors: [Color(argb: 0x000A1520), Color(argb: 0xB30A1520), Color(argb: 0xF20A1520)],
                               startPoint: .top, endPoint: .bottom)
                    .frame(height: tamanho.height * 0.46)
            }
            VStack(spacing: 0) {
                // Selo "∞" no lugar do número da fase.
                Text("∞").font(.system(size: selo * 0.62, weight: .bold)).foregroundStyle(Color(hex: 0x3A1E06))
                    .frame(width: selo, height: selo)
                    .background(Circle().fill(LinearGradient(colors: [Color(hex: 0xFFE7A3), Color(hex: 0xD99A2B)],
                                                             startPoint: .top, endPoint: .bottom)))
                    .overlay(Circle().strokeBorder(Color(hex: 0x8A5A1C), lineWidth: max(1, ui.dp(1))))
                    .padding(.top, ui.dp(10))
                Spacer(minLength: 0)
                Text("Sobrevivência").font(Fonte.berkshire.font(cartaFase.width * 0.15)).foregroundStyle(Cores.menuOuro)
                    .lineLimit(1).minimumScaleFactor(0.3)
                    .shadow(color: Color(argb: 0xCC000000), radius: ui.dp(3) / 2, y: ui.dp(1))
                    .frame(height: cartaFase.width * 0.19)
                if recorde > 0 {
                    Text("Recorde · Nível \(recorde)").font(Fonte.averia.font(cartaFase.width * 0.075).bold())
                        .foregroundStyle(Cores.menuCreme).lineLimit(1)
                        .shadow(color: Color(argb: 0xCC000000), radius: ui.dp(2) / 2, y: ui.dp(1))
                }
            }
            .padding(.horizontal, ui.dp(8))
            .padding(.bottom, tamanho.height * 0.06)
        }
        .frame(width: tamanho.width - 2 * borda, height: tamanho.height - 2 * borda)
        .clipShape(RoundedRectangle(cornerRadius: raio - borda))
        .padding(borda)
        .background(RoundedRectangle(cornerRadius: raio).fill(Color(hex: 0x0E1E2B)))
        .overlay(RoundedRectangle(cornerRadius: raio).strokeBorder(Cores.menuOuro, lineWidth: borda))
        .compositingGroup()
        .shadow(color: .black.opacity(0.55), radius: ui.dp(10), y: ui.dp(2))
    }
}

/// Fitas inclinadas dos minions (`FitasMinionsView` do Android): cada fita recorta a arte
/// centrada no rosto, com fio dourado fino e sombra entre elas.
struct FitasMinions: View {
    let minions: [String]
    let focos: [String: CGFloat]

    var body: some View {
        Canvas { ctx, tam in
            let artes = minions.compactMap { m in UIImage(named: m).map { (m, $0) } }
            let total = artes.count
            guard total > 0, tam.width > 0, tam.height > 0 else { return }
            let w = tam.width, h = tam.height
            let faixa = w / CGFloat(total)
            let inclinacao = faixa * 0.35
            for (i, (nome, arte)) in artes.enumerated() {
                let eTopo = i == 0 ? -inclinacao : CGFloat(i) * faixa + inclinacao / 2
                let eBase = i == 0 ? -inclinacao : CGFloat(i) * faixa - inclinacao / 2
                let dTopo = i == total - 1 ? w + inclinacao : CGFloat(i + 1) * faixa + inclinacao / 2
                let dBase = i == total - 1 ? w + inclinacao : CGFloat(i + 1) * faixa - inclinacao / 2
                var caminho = Path()
                caminho.move(to: CGPoint(x: eTopo, y: 0))
                caminho.addLine(to: CGPoint(x: dTopo, y: 0))
                caminho.addLine(to: CGPoint(x: dBase, y: h))
                caminho.addLine(to: CGPoint(x: eBase, y: h))
                caminho.closeSubpath()
                let destino = CGRect(x: min(eTopo, eBase), y: 0, width: max(dTopo, dBase) - min(eTopo, eBase), height: h)
                // Recorte central da arte (sem as faixas decorativas de topo/base da carta).
                let aw = arte.size.width, ah = arte.size.height
                let margem = (ah * 0.022).rounded()
                let alturaUtil = ah - 2 * margem
                let proporcao = destino.width / destino.height
                let larguraOrigem = min(aw, (alturaUtil * proporcao).rounded())
                let alturaOrigem = (larguraOrigem / proporcao).rounded()
                var x = (aw * (focos[nome] ?? 0.5) - larguraOrigem / 2).rounded()
                x = max(0, min(aw - larguraOrigem, x))
                let y = margem + max(0, ((alturaUtil - alturaOrigem) / 3).rounded(.down))
                let k = destino.height / alturaOrigem
                ctx.drawLayer { camada in
                    camada.clip(to: caminho)
                    camada.draw(Image(uiImage: arte),
                                in: CGRect(x: destino.minX - x * k, y: -y * k, width: aw * k, height: ah * k))
                }
            }
            for i in 1..<total {
                var linha = Path()
                linha.move(to: CGPoint(x: CGFloat(i) * faixa + inclinacao / 2, y: 0))
                linha.addLine(to: CGPoint(x: CGFloat(i) * faixa - inclinacao / 2, y: h))
                ctx.stroke(linha, with: .color(Color(argb: 0x55000000)), lineWidth: 3)
                ctx.stroke(linha, with: .color(Color(argb: 0xB3F2C766)), lineWidth: 1)
            }
        }
    }
}

/// Abas Campanha / Sobrevivência (losango à esquerda, texto ao lado).
struct AbasModo: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso

    var body: some View {
        HStack(spacing: ui.dp(4)) {
            aba("Campanha", ativa: !progresso.modoSobrevivencia) { progresso.modoSobrevivencia = false }
            aba("Sobrevivência", ativa: progresso.modoSobrevivencia) { progresso.modoSobrevivencia = true }
        }
        .padding(ui.dp(4))
        .background(RoundedRectangle(cornerRadius: ui.dp(8))
            .fill(LinearGradient(colors: [Color(argb: 0xF224384C), Color(argb: 0xF212202E)], startPoint: .top, endPoint: .bottom)))
        .overlay(RoundedRectangle(cornerRadius: ui.dp(8)).stroke(Cores.borda, lineWidth: 1))
    }

    private func aba(_ texto: String, ativa: Bool, acao: @escaping () -> Void) -> some View {
        Button { withAnimation(.easeInOut(duration: 0.2), acao) } label: {
            HStack(spacing: ui.dp(10)) {
                Image(ativa ? "ic_losango_ativo" : "ic_losango").resizable().frame(width: ui.dp(16), height: ui.dp(16))
                Text(texto).font(Fonte.averia.font(ui.sp(15)).bold())
                    .foregroundStyle(ativa ? Cores.texto : Cores.textoApagado)
                    .lineLimit(1).minimumScaleFactor(0.7) // maxLines="1" do Android
                Spacer(minLength: 0)
            }
            .padding(.leading, ui.dp(14))
            .padding(.trailing, ui.dp(8))
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background {
                if ativa {
                    ZStack(alignment: .bottom) {
                        RoundedRectangle(cornerRadius: ui.dp(6))
                            .fill(LinearGradient(colors: [Color(hex: 0x3D5B78), Color(hex: 0x29405A)], startPoint: .top, endPoint: .bottom))
                        FileteDestaque().frame(height: ui.dp(3)).clipShape(Capsule()).padding(.horizontal, ui.dp(10))
                    }
                }
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
