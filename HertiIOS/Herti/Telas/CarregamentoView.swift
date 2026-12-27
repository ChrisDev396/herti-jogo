import SwiftUI

/// Tela de carregamento (activity_main do Android): fundo bg_icone4 girado, logo no centro
/// (300 de lado) e o indicador de progresso azul logo abaixo.
struct CarregamentoView: View {
    @Environment(\.tamanhoUI) private var ui

    var body: some View {
        ZStack {
            Image("bg_icone4").resizable().scaledToFill()
                .rotationEffect(.degrees(180))
                .frame(width: ui.tela.width, height: ui.tela.height).clipped()
            VStack(spacing: ui.dp(18)) {
                Image("icone_herti").resizable().scaledToFit()
                    .frame(width: ui.dp(300), height: ui.dp(300))
                ProgressView()
                    .progressViewStyle(.circular)
                    .tint(Cores.azul)
                    .scaleEffect(ui.escala * 1.4)
            }
        }
        .frame(width: ui.tela.width, height: ui.tela.height)
    }
}
