import SwiftUI

/// Responsividade do projeto inteiro, no mesmo cálculo do `TamanhoUI` do Android:
/// a tela é encaixada numa área 100:228, a carta padrão ocupa 1/3 da largura e 1/4,7 da altura
/// dessa área, e a escala geral é a largura da carta dividida pela carta de referência (116,67).
/// Todo tamanho de interface passa por `dp(_:)`, então o layout cresce e encolhe junto com a carta.
struct TamanhoUI: Equatable {
    static let larguraCartaReferencia: CGFloat = 116.67
    static let larguraDesejada: CGFloat = 100
    static let alturaDesejada: CGFloat = 228

    /// Tela inteira (em pontos).
    let tela: CGSize
    /// Área útil 100:228 encaixada na tela (`width`/`height` do Android).
    let area: CGSize
    /// Carta padrão (`largura`/`altura` do Android).
    let carta: CGSize
    /// Fator aplicado a todos os tamanhos de interface.
    let escala: CGFloat
    /// Área segura do aparelho (Dynamic Island, indicador de início).
    let seguro: EdgeInsets

    init(tela: CGSize, seguro: EdgeInsets = EdgeInsets()) {
        self.tela = tela
        self.seguro = seguro
        // Como no Android, a área de referência é a tela sem as faixas do sistema (ilha/curvas e indicador).
        let util = CGSize(width: tela.width - seguro.leading - seguro.trailing,
                          height: tela.height - seguro.top - seguro.bottom)
        let fator = min(util.width / Self.larguraDesejada, util.height / Self.alturaDesejada)
        area = CGSize(width: Self.larguraDesejada * fator, height: Self.alturaDesejada * fator)
        carta = CGSize(width: area.width / 3, height: area.height / 4.7)
        escala = max(0.1, carta.width / Self.larguraCartaReferencia)
    }

    static let padrao = TamanhoUI(tela: CGSize(width: 402, height: 874))

    /// Medida de layout (equivale ao `TamanhoUI.px` do Android).
    func dp(_ valor: CGFloat) -> CGFloat { (valor * escala).rounded() }

    /// Tamanho de texto (equivale ao `TamanhoUI.aplicarTexto`).
    func sp(_ valor: CGFloat) -> CGFloat { valor * escala }

    /// Proporção altura/largura da carta padrão (≈ 1,456).
    var proporcaoCarta: CGFloat { carta.height / carta.width }

    /// Carta de uma grade de N colunas ocupando a largura disponível (`getTamanhoCartaBaralho`).
    func cartaEmGrade(larguraDisponivel: CGFloat, colunas: Int, espaco: CGFloat) -> CGSize {
        let largura = floor((larguraDisponivel - CGFloat(colunas - 1) * espaco) / CGFloat(colunas))
        return CGSize(width: largura, height: (largura * 1.456).rounded())
    }

    /// Largura dos painéis do menu: a tela menos as margens, no máximo 460.
    var larguraPainel: CGFloat { min(tela.width - seguro.leading - seguro.trailing - 2 * dp(16), dp(460)) }
}

extension RaizResponsiva {
    /// Recortes do aparelho lidos da janela. Com a barra de status escondida (como no Android) o iOS
    /// informa topo zero, então em aparelhos com Dynamic Island/notch (que têm indicador embaixo)
    /// reservamos a altura da ilha para nada ficar por baixo dela.
    static func recortesDaTela() -> EdgeInsets {
        let janela = UIApplication.shared.connectedScenes
            .compactMap { ($0 as? UIWindowScene)?.keyWindow }.first
        let i = janela?.safeAreaInsets ?? .zero
        let topo = i.top > 24 ? i.top : (i.bottom > 0 ? 50 : 0)
        return EdgeInsets(top: topo, leading: i.left, bottom: i.bottom, trailing: i.right)
    }
}

private struct ChaveTamanhoUI: EnvironmentKey {
    static let defaultValue = TamanhoUI.padrao
}

extension EnvironmentValues {
    var tamanhoUI: TamanhoUI {
        get { self[ChaveTamanhoUI.self] }
        set { self[ChaveTamanhoUI.self] = newValue }
    }
}

/// Mede a tela e entrega o `TamanhoUI` para toda a hierarquia.
struct RaizResponsiva<Conteudo: View>: View {
    @ViewBuilder var conteudo: () -> Conteudo
    @State private var recortes = EdgeInsets()

    var body: some View {
        GeometryReader { geo in
            conteudo()
                .environment(\.tamanhoUI, TamanhoUI(tela: geo.size, seguro: recortes))
        }
        .ignoresSafeArea()
        .onAppear { recortes = Self.recortesDaTela() }
    }
}
