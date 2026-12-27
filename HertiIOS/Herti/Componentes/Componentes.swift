import SwiftUI

/// Painel escuro do menu (`PainelMenu` do Android): faixa de título, filete dourado e conteúdo.
struct PainelMenu<Conteudo: View>: View {
    @Environment(\.tamanhoUI) private var ui
    let titulo: String
    var detalhe: String? = nil
    /// Os painéis da tela têm losango no título; as janelas (criarDialogPainel) não.
    var losango = true
    @ViewBuilder var conteudo: () -> Conteudo

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: ui.dp(10)) {
                if losango {
                    Image("ic_losango_ativo").resizable().frame(width: ui.dp(16), height: ui.dp(16))
                }
                Text(titulo).font(Fonte.averia.font(ui.sp(19)).bold()).foregroundStyle(Cores.texto)
                Spacer()
                if let detalhe {
                    Text(detalhe).font(Fonte.averia.font(ui.sp(16)).bold()).foregroundStyle(Cores.destaqueClaro)
                }
            }
            .padding(.horizontal, ui.dp(16))
            .padding(.vertical, ui.dp(11))
            .background(
                LinearGradient(colors: [Color(hex: 0x34506B), Cores.cabecalho], startPoint: .top, endPoint: .bottom)
                    .clipShape(UnevenRoundedRectangle(topLeadingRadius: ui.dp(7), topTrailingRadius: ui.dp(7))))
            FileteDestaque().frame(height: ui.dp(2))
            VStack(spacing: 0) { conteudo() }
                .padding(.horizontal, ui.dp(14))
                .padding(.top, ui.dp(14))
                .padding(.bottom, ui.dp(8))
        }
        .background(
            RoundedRectangle(cornerRadius: ui.dp(8))
                .fill(LinearGradient(colors: [Cores.painelTopo, Cores.painelBase], startPoint: .top, endPoint: .bottom)))
        .overlay(RoundedRectangle(cornerRadius: ui.dp(8)).stroke(Cores.borda, lineWidth: max(1, ui.dp(1))))
        .compositingGroup() // sombra só no contorno do conjunto, não em cada filho
        .shadow(color: .black.opacity(0.45), radius: ui.dp(8), y: ui.dp(4))
    }
}

/// Filete dourado sob os títulos (`bg_filete_destaque`).
struct FileteDestaque: View {
    var body: some View {
        LinearGradient(colors: [Color(argb: 0x33F2C14E), Color(argb: 0xFFFFD45E), Color(argb: 0x33F2C14E)],
                       startPoint: .leading, endPoint: .trailing)
    }
}

/// Formato do botão laranja: `btn_jogar` (pílula alta) ou `btn_jogar_compacto` (preços, comprar, evoluir).
enum FormatoBotaoLaranja { case jogar, compacto }

/// Botão laranja do Android, camada por camada: contorno claro em degradê, miolo laranja 2dp para
/// dentro e o brilho do topo nas medidas exatas de cada drawable. Sem sombra embaixo (como no Android).
struct FundoBotaoLaranja: View {
    @Environment(\.tamanhoUI) private var ui
    let formato: FormatoBotaoLaranja
    var pressionado = false

    var body: some View {
        let raio = ui.dp(formato == .jogar ? 34 : 15)
        let borda: CGFloat = 2
        GeometryReader { geo in
            ZStack(alignment: .top) {
                RoundedRectangle(cornerRadius: raio)
                    .fill(LinearGradient(colors: pressionado ? [Color(argb: 0xFFE8A060), Color(argb: 0xFF8A3E12)]
                                         : [Color(argb: 0xFFFFC78A), Color(argb: 0xFFA4501C)], startPoint: .top, endPoint: .bottom))
                RoundedRectangle(cornerRadius: max(0, raio - borda))
                    .fill(LinearGradient(colors: pressionado
                                         ? [Color(argb: 0xFFC8692A), Color(argb: 0xFFAE5420), Color(argb: 0xFF8C3E14)]
                                         : [Color(argb: 0xFFF3954A), Color(argb: 0xFFDA7432), Color(argb: 0xFFB4561F)],
                                         startPoint: .top, endPoint: .bottom))
                    .padding(borda)
                if !pressionado { brilho(altura: geo.size.height) }
            }
        }
    }

    /// btn_jogar: inset 18/5/18/34 e raio 20. btn_jogar_compacto: 9 de altura, inset 12/4/12 e raio 6.
    @ViewBuilder private func brilho(altura: CGFloat) -> some View {
        let jogar = formato == .jogar
        RoundedRectangle(cornerRadius: ui.dp(jogar ? 20 : 6))
            .fill(LinearGradient(colors: [Color(argb: 0x4DFFFFFF), Color(argb: 0x00FFFFFF)], startPoint: .top, endPoint: .bottom))
            .frame(height: max(0, jogar ? altura - ui.dp(5) - ui.dp(34) : ui.dp(9)))
            .padding(.horizontal, ui.dp(jogar ? 18 : 12))
            .padding(.top, ui.dp(jogar ? 5 : 4))
    }
}

/// Botão laranja com texto. Como no Android, pressionar só escurece (não encolhe).
struct EstiloBotaoLaranja: ButtonStyle {
    let formato: FormatoBotaoLaranja
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(FundoBotaoLaranja(formato: formato, pressionado: configuration.isPressed))
    }
}

extension View {
    /// Sombra de texto do Android (`setShadowLayer`/`android:shadow*`), que é em pixels:
    /// converte para pontos pela densidade de referência (~2,625) para ter a mesma intensidade.
    func sombraTextoAndroid(raioPx: CGFloat, dyPx: CGFloat, cor: Color) -> some View {
        shadow(color: cor, radius: raioPx / 2.625, x: 0, y: dyPx / 2.625)
    }
}

/// Fundo de opção/item do menu (`bg_opcao_menu`).
struct FundoOpcao: View {
    var selecionado = false
    var raio: CGFloat = 6
    var body: some View {
        RoundedRectangle(cornerRadius: raio)
            .fill(selecionado
                  ? AnyShapeStyle(LinearGradient(colors: [Color(argb: 0x40F2C14E), Color(argb: 0x0DF2C14E)], startPoint: .leading, endPoint: .trailing))
                  : AnyShapeStyle(Color(argb: 0x0FFFFFFF)))
            .overlay(RoundedRectangle(cornerRadius: raio)
                .stroke(selecionado ? Color(argb: 0xB3F2C14E) : Color(argb: 0x2EFFFFFF), lineWidth: 1))
    }
}

/// Aviso curto no rodapé (equivale ao `Suporte.mensagem`/Toast).
struct Aviso: Equatable { let texto: String; let id = UUID() }

struct AvisoView: View {
    @Environment(\.tamanhoUI) private var ui
    let aviso: Aviso
    var body: some View {
        Text(aviso.texto)
            .font(.system(size: ui.sp(14)))
            .foregroundStyle(.black.opacity(0.85))
            .padding(.horizontal, ui.dp(18)).padding(.vertical, ui.dp(10))
            .background(Capsule().fill(Color(white: 0.95)))
            .shadow(radius: 4)
    }
}
