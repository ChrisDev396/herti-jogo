import SwiftUI

/// Texto com contorno igual ao `StrokeTextView` do Android: o traço tem `proporcao` do tamanho
/// da fonte (5% no padrão) e é centrado na borda da letra, então só metade aparece por fora.
/// A espessura sai sempre do tamanho da fonte, para ficar proporcional em qualquer tamanho.
struct TextoContorno: View {
    let texto: String
    let fonte: Fonte
    let tamanho: CGFloat
    var cor: Color = .white
    var corContorno: Color = .black
    /// Largura do traço em fração do tamanho da fonte (`setProporcaoContorno`; padrão 5%).
    var proporcao: CGFloat = 0.05

    var body: some View {
        let e = max(0.5, tamanho * proporcao / 2)
        let f = fonte.font(tamanho)
        ZStack {
            ForEach(0..<8, id: \.self) { i in
                let angulo = Double(i) * .pi / 4
                Text(texto).font(f).foregroundStyle(corContorno)
                    .offset(x: e * CGFloat(cos(angulo)), y: e * CGFloat(sin(angulo)))
            }
            Text(texto).font(f).foregroundStyle(cor)
        }
    }
}
