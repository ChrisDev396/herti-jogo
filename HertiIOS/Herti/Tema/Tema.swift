import SwiftUI
import CoreText

/// Cores do menu, as mesmas do `values/colors.xml` do Android.
enum Cores {
    static let menuOuro = Color(hex: 0xFFD36B)
    static let menuCreme = Color(hex: 0xFFF1D6)
    static let painelTopo = Color(hex: 0x24384C)
    static let painelBase = Color(hex: 0x12202E)
    static let cabecalho = Color(hex: 0x2D4560)
    static let borda = Color(hex: 0x3F5A75)
    static let texto = Color(hex: 0xE9E4DA)
    static let textoApagado = Color(hex: 0x8FA6BB)
    static let destaque = Color(hex: 0xF2C14E)
    static let destaqueClaro = Color(hex: 0xFFD86B)
    static let fundoCarta = Color(hex: 0x0E1E2B)
    static let azul = Color(hex: 0x3FA9F5)
}

extension Color {
    /// Cor a partir de 0xRRGGBB (alfa opcional de 0 a 1).
    init(hex: UInt32, alfa: Double = 1) {
        self.init(.sRGB,
                  red: Double((hex >> 16) & 0xFF) / 255,
                  green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255,
                  opacity: alfa)
    }

    /// Cor a partir de 0xAARRGGBB, como no Android.
    init(argb: UInt32) {
        self.init(hex: argb & 0xFFFFFF, alfa: Double((argb >> 24) & 0xFF) / 255)
    }
}

/// Fontes do Android (res/font), registradas na abertura do app.
enum Fonte: String, CaseIterable {
    case averia = "averiaseriflibre_regular"
    case berkshire = "berkshireswash_regular"
    case lugate = "lugate_regular"
    case russo = "russo_one"

    private static var nomesPostScript: [Fonte: String] = [:]

    /// Registra os .ttf da pasta Fontes e guarda o nome PostScript de cada um.
    static func registrar() {
        for fonte in allCases {
            guard let url = Bundle.main.url(forResource: fonte.rawValue, withExtension: "ttf"),
                  let provedor = CGDataProvider(url: url as CFURL),
                  let cgFonte = CGFont(provedor) else { continue }
            CTFontManagerRegisterFontsForURL(url as CFURL, .process, nil)
            if let nome = cgFonte.postScriptName as String? {
                nomesPostScript[fonte] = nome
            }
        }
    }

    func font(_ tamanho: CGFloat) -> Font {
        .custom(Fonte.nomesPostScript[self] ?? rawValue, fixedSize: tamanho)
    }

    func uiFont(_ tamanho: CGFloat) -> UIFont {
        UIFont(name: Fonte.nomesPostScript[self] ?? rawValue, size: tamanho) ?? .systemFont(ofSize: tamanho)
    }
}
