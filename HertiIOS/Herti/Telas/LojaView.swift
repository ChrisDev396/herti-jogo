import SwiftUI

/// Aba Loja (LojaFragment do Android): pacotes de cartas (pagos com ouro) e ofertas de moedas.
struct LojaView: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso
    let avisar: (String) -> Void
    @State private var resultado: [(String, Int)]?
    private let nomesPacotes = ["Pequeno", "Médio", "Grande"]

    var body: some View {
        let espaco = ui.dp(8)
        let larguraConteudo = ui.larguraPainel - 2 * max(1, ui.dp(1)) - 2 * ui.dp(14)
        let larguraItem = floor((larguraConteudo - 2 * espaco) / 3)
        ScrollView(showsIndicators: false) {
            VStack(spacing: ui.dp(22)) {
                PainelMenu(titulo: "Pacotes de cartas") {
                    HStack(alignment: .top, spacing: espaco) {
                        ForEach(0..<Progresso.pacotesCartas.count, id: \.self) { i in
                            itemPacote(i, largura: larguraItem)
                        }
                    }
                    .padding(.top, ui.dp(10))
                }
                PainelMenu(titulo: "Moedas") {
                    HStack(alignment: .top, spacing: espaco) {
                        ForEach(0..<Progresso.ofertasOuro.count, id: \.self) { i in
                            itemMoedas(i, largura: larguraItem)
                        }
                    }
                    .padding(.top, ui.dp(10))
                }
            }
            .frame(width: ui.larguraPainel)
            .padding(.top, ui.dp(20)).padding(.bottom, ui.dp(24))
            .frame(maxWidth: .infinity)
        }
        .overlay {
            if let resultado { ResultadoPacoteView(cartas: resultado) { self.resultado = nil } }
        }
    }

    // MARK: itens

    private func itemPacote(_ i: Int, largura: CGFloat) -> some View {
        let pacote = Progresso.pacotesCartas[i]
        let base = Progresso.pacotesCartas[0]
        let desconto = Int(((1 - (Double(pacote.custo) / Double(pacote.quantidade)) / (Double(base.custo) / Double(base.quantidade))) * 100).rounded())
        return item(destaque: i == 2, largura: largura, selo: desconto > 0 ? "-\(desconto)%" : nil) {
            artePacote(copias: i + 1, largura: largura - ui.dp(8), altura: (largura * 0.95).rounded())
            Text(nomesPacotes[i]).font(Fonte.averia.font(ui.sp(14)).bold()).foregroundStyle(Cores.texto).padding(.top, ui.dp(6))
            Text("\(pacote.quantidade) cartas").font(Fonte.averia.font(ui.sp(12)).bold()).foregroundStyle(Cores.destaqueClaro)
            Button { comprarPacote(i) } label: {
                HStack(spacing: ui.dp(5)) {
                    Text("\(pacote.custo)").font(Fonte.lugate.font(ui.sp(18))).foregroundStyle(Color(argb: 0xFFFFF4E6))
                        .sombraTextoAndroid(raioPx: 2, dyPx: 1, cor: Color(argb: 0xAA000000))
                    Image("ic_nav_moeda").resizable().frame(width: ui.dp(22), height: ui.dp(22))
                }
                .padding(.horizontal, ui.dp(6)).padding(.bottom, ui.dp(2))
                .opacity(progresso.ouro >= pacote.custo ? 1 : 0.6)
            }
            .buttonStyle(EstiloBotaoLaranja(formato: .compacto))
            .frame(height: ui.dp(38)).padding(.top, ui.dp(8))
        }
    }

    private func itemMoedas(_ i: Int, largura: CGFloat) -> some View {
        let oferta = Progresso.ofertasOuro[i]
        let bonus = oferta.bonusSobre(Progresso.ofertasOuro[0])
        return item(destaque: i == 2, largura: largura, selo: bonus > 0 ? "+\(bonus)%" : nil) {
            arteMoedas(quantidade: [3, 6, 10][i], largura: largura - ui.dp(8), altura: (largura * 0.8).rounded())
            Text(Progresso.formatarMilhar(oferta.ouro)).font(Fonte.lugate.font(ui.sp(20))).foregroundStyle(Cores.destaqueClaro)
                .sombraTextoAndroid(raioPx: 2, dyPx: 1, cor: Color(argb: 0xAA000000)).padding(.top, ui.dp(6))
            Button {
                progresso.comprarOfertaOuro(i)
                avisar("+\(Progresso.formatarMilhar(oferta.ouro)) moedas")
            } label: {
                Text(Progresso.formatarPreco(oferta.precoCentavos)).font(Fonte.lugate.font(ui.sp(16)))
                    .foregroundStyle(Color(argb: 0xFFFFF4E6)).lineLimit(1).minimumScaleFactor(0.6)
                    .sombraTextoAndroid(raioPx: 2, dyPx: 1, cor: Color(argb: 0xAA000000))
                    .padding(.horizontal, ui.dp(4)).padding(.bottom, ui.dp(2))
            }
            .buttonStyle(EstiloBotaoLaranja(formato: .compacto))
            .frame(height: ui.dp(38)).padding(.top, ui.dp(8))
        }
    }

    private func item<C: View>(destaque: Bool, largura: CGFloat, selo: String?, @ViewBuilder conteudo: () -> C) -> some View {
        VStack(spacing: ui.dp(1)) { conteudo() }
            .padding(.horizontal, ui.dp(4)).padding(.top, ui.dp(10)).padding(.bottom, ui.dp(8))
            .frame(width: largura)
            .background(
                RoundedRectangle(cornerRadius: ui.dp(8))
                    .fill(destaque ? AnyShapeStyle(LinearGradient(colors: [Color(argb: 0x33F2C14E), Color(argb: 0x0DF2C14E)], startPoint: .top, endPoint: .bottom))
                          : AnyShapeStyle(Color(argb: 0x14FFFFFF))))
            .overlay(RoundedRectangle(cornerRadius: ui.dp(8))
                .stroke(destaque ? Color(argb: 0xB3F2C14E) : Color(argb: 0x2EFFFFFF), lineWidth: max(1, ui.dp(1))))
            .overlay(alignment: .topTrailing) {
                if let selo {
                    Text(selo).font(Fonte.lugate.font(ui.sp(13))).foregroundStyle(.white)
                        .padding(.horizontal, ui.dp(7)).padding(.vertical, ui.dp(3))
                        .background(RoundedRectangle(cornerRadius: ui.dp(9)).fill(Color(hex: 0x2E9E4F)))
                        .overlay(RoundedRectangle(cornerRadius: ui.dp(9)).stroke(Color(hex: 0x0F3A1C), lineWidth: ui.dp(1.5)))
                        .rotationEffect(.degrees(8))
                        .offset(x: ui.dp(6), y: -ui.dp(8))
                }
            }
    }

    /// Pacotes em leque: 1, 2 ou 3 cópias da arte, levemente giradas (`criarArtePacote`).
    private func artePacote(copias: Int, largura: CGFloat, altura: CGFloat) -> some View {
        let tam = (min(largura, altura) * (copias == 1 ? 0.92 : copias == 2 ? 0.76 : 0.66)).rounded()
        let rot: [Double] = copias == 1 ? [0] : copias == 2 ? [-10, 8] : [-14, 12, 0]
        let desloc: [CGFloat] = copias == 1 ? [0] : copias == 2 ? [-0.11, 0.11] : [-0.19, 0.19, 0]
        return ZStack {
            ForEach(0..<copias, id: \.self) { i in
                Image("bau").resizable().scaledToFit().frame(width: tam, height: tam)
                    .rotationEffect(.degrees(rot[i])).offset(x: desloc[i] * tam)
            }
        }
        .frame(width: largura, height: altura)
    }

    /// Monte de moedas em pirâmide (`criarArteMoedas`).
    private func arteMoedas(quantidade: Int, largura: CGFloat, altura: CGFloat) -> some View {
        let fileiras = quantidade <= 3 ? [2, 1] : quantidade <= 6 ? [3, 2, 1] : [4, 3, 2, 1]
        let base = CGFloat(fileiras[0])
        let tam = min((largura / (base * 0.78 + 0.3)).rounded(), (altura / (CGFloat(fileiras.count) * 0.62 + 0.5)).rounded())
        let passoX = (tam * 0.78).rounded(), passoY = (tam * 0.62).rounded()
        let alturaMonte = tam + passoY * CGFloat(fileiras.count - 1)
        let topoMonte = (altura - alturaMonte) / 2
        return ZStack(alignment: .topLeading) {
            ForEach(0..<fileiras.count, id: \.self) { f in
                let n = fileiras[f]
                let esquerda = (largura - (tam + passoX * CGFloat(n - 1))) / 2
                let topo = topoMonte + alturaMonte - tam - CGFloat(f) * passoY
                ForEach(0..<n, id: \.self) { i in
                    Image("ic_nav_moeda").resizable().frame(width: tam, height: tam)
                        .offset(x: esquerda + CGFloat(i) * passoX, y: topo)
                }
            }
        }
        .frame(width: largura, height: altura, alignment: .topLeading)
    }

    private func comprarPacote(_ i: Int) {
        guard let saiu = progresso.abrirPacote(i) else {
            avisar("Ouro insuficiente")
            return
        }
        withAnimation(.spring(response: 0.35)) { resultado = saiu }
    }

}

/// Resultado de um pacote: as cartas que saíram, quantas cópias e o XP ganho.
struct ResultadoPacoteView: View {
    @Environment(\.tamanhoUI) private var ui
    let cartas: [(String, Int)]
    let fechar: () -> Void

    var body: some View {
        let carta = CGSize(width: ui.dp(92), height: (ui.dp(92) * 1.456).rounded())
        ZStack {
            Color.black.opacity(0.8).ignoresSafeArea()
            VStack(spacing: ui.dp(18)) {
                Text("Cartas recebidas").font(Fonte.berkshire.font(ui.sp(28))).foregroundStyle(Cores.menuOuro)
                HStack(spacing: ui.dp(12)) {
                    ForEach(cartas, id: \.0) { nome, qtd in
                        VStack(spacing: ui.dp(6)) {
                            CartaView(nome: nome, tamanho: carta)
                            Text("x\(qtd)").font(Fonte.lugate.font(ui.sp(20))).foregroundStyle(.white)
                            Text("+\(qtd * Progresso.xpPorCartaPacote) XP").font(Fonte.averia.font(ui.sp(12)).bold())
                                .foregroundStyle(Cores.destaqueClaro)
                        }
                    }
                }
                Button(action: fechar) {
                    Text("Continuar").font(Fonte.berkshire.font(ui.sp(22))).foregroundStyle(Color(argb: 0xFFFFF4E6))
                        .sombraTextoAndroid(raioPx: 2, dyPx: 1, cor: Color(argb: 0xAA000000)).padding(.bottom, ui.dp(4))
                }
                .buttonStyle(EstiloBotaoLaranja(formato: .compacto))
                .frame(width: ui.dp(200), height: ui.dp(50))
            }
        }
        .transition(.opacity)
    }
}
