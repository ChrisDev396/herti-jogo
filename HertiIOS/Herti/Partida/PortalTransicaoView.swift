import SwiftUI

/// Entrada na partida, portada do `PortalTransicao` do Android:
/// abertura (2,9 s) com a cobertura azul, luz central, espiral arcana e as cartas do deck
/// (distribuídas, embaralhadas, abertas em leque, viradas e seladas num losango) e, com a partida
/// já montada por baixo, a revelação (0,78 s) que abre a cobertura como duas portas.
struct PortalTransicaoView: View {
    static let duracaoAbrir = 2.9
    static let duracaoRevelar = 0.78

    let cartas: [String]
    /// Abertura terminou e a tela está coberta: hora de montar a partida por baixo.
    let aoCobrir: () -> Void
    /// Revelação terminou: o portal pode sair.
    let aoTerminar: () -> Void

    @Environment(\.tamanhoUI) private var ui
    @State private var inicio = Date()
    @State private var inicioRevelar: Date?
    @State private var frentes: [Image]

    @MainActor
    init(cartas: [String], aoCobrir: @escaping () -> Void, aoTerminar: @escaping () -> Void) {
        self.cartas = cartas
        self.aoCobrir = aoCobrir
        self.aoTerminar = aoTerminar
        _frentes = State(initialValue: Self.renderizarFrentes(cartas))
    }

    private static let corFundo = Color(hex: 0x1A2B40)
    private static let ouro = Color(hex: 0xF2C14E)
    private static let ouroClaro = Color(hex: 0xFFE08A)

    var body: some View {
        TimelineView(.animation) { linha in
            Canvas { ctx, tamanho in
                let agora = linha.date
                let pulso = CGFloat(agora.timeIntervalSince(inicio).truncatingRemainder(dividingBy: 0.9) / 0.9)
                if let inicioRevelar {
                    let p = CGFloat(min(1, agora.timeIntervalSince(inicioRevelar) / Self.duracaoRevelar))
                    desenharRevelacao(&ctx, tamanho, p, pulso)
                } else {
                    let p = CGFloat(min(1, agora.timeIntervalSince(inicio) / Self.duracaoAbrir))
                    if p >= 1 {
                        cobertura(&ctx, tamanho, 0, tamanho.height, 1)
                        emblema(&ctx, tamanho, 1, pulso)
                    } else {
                        desenharAbertura(&ctx, tamanho, p, pulso)
                    }
                }
            }
        }
        .ignoresSafeArea()
        .contentShape(Rectangle())
        .onTapGesture {} // bloqueia toques no menu/partida por baixo
        .task {
            inicio = Date()
            try? await Task.sleep(for: .seconds(Self.duracaoAbrir))
            aoCobrir()
            // Um quadro para a partida montar por baixo antes de abrir as portas.
            try? await Task.sleep(for: .milliseconds(180))
            inicioRevelar = Date()
            try? await Task.sleep(for: .seconds(Self.duracaoRevelar))
            aoTerminar()
        }
    }

    /// Frente das cartas: a `CartaView` renderizada uma vez (como o bitmap do Android).
    @MainActor private static func renderizarFrentes(_ cartas: [String]) -> [Image] {
        let tela = UIScreen.main.bounds.size
        let largura = min(tela.width * 0.24, tela.height * 0.17 / 1.456 * 1.4)
        let tamanho = CGSize(width: largura, height: largura * 1.456)
        return cartas.map { nome in
            let renderer = ImageRenderer(content: CartaView(nome: nome, tamanho: tamanho, cantoArredondado: false))
            renderer.scale = 3
            if let img = renderer.uiImage { return Image(uiImage: img) }
            return Image(nome)
        }
    }

    // MARK: abertura

    private func desenharAbertura(_ ctx: inout GraphicsContext, _ s: CGSize, _ p: CGFloat, _ pulso: CGFloat) {
        let cx = s.width / 2, cy = s.height / 2
        cobertura(&ctx, s, 0, s.height, suave(intervalo(p, 0, 0.12)))
        luzCentral(&ctx, s, cx, cy, p)
        espiral(&ctx, s, cx, cy, p)
        let total = frentes.count
        if total > 0 {
            let proporcao: CGFloat = 1.456
            let larguraCarta = min(s.width * 0.24, s.height * 0.17 / proporcao * 1.4)
            let alturaCarta = larguraCarta * proporcao
            let yPilha = cy + alturaCarta * 0.10
            let abertura = min(11, 78 / CGFloat(max(1, total - 1)))
            let raioLeque = alturaCarta * 2.4
            let yPivo = yPilha + raioLeque - alturaCarta * 0.05
            let recolher = suave(intervalo(p, 0.70, 0.82))
            var selar = intervalo(p, 0.82, 0.94)
            selar = selar * selar * (3 - 2 * selar)
            for i in stride(from: total - 1, through: 0, by: -1) {
                carta(&ctx, s, p, i, total, abertura, raioLeque, yPivo, cx, yPilha,
                      larguraCarta, alturaCarta, recolher, selar)
            }
        }
        claraoSelo(&ctx, s, cx, cy, p)
        cobertura(&ctx, s, 0, s.height, suave(intervalo(p, 0.86, 1)))
        emblema(&ctx, s, suave(intervalo(p, 0.88, 0.98)), pulso)
    }

    private func carta(_ ctx: inout GraphicsContext, _ s: CGSize, _ p: CGFloat, _ i: Int, _ total: Int,
                       _ abertura: CGFloat, _ raioLeque: CGFloat, _ yPivo: CGFloat, _ cx: CGFloat,
                       _ yPilha: CGFloat, _ larguraCarta: CGFloat, _ alturaCarta: CGFloat,
                       _ recolher: CGFloat, _ selar: CGFloat) {
        let jitter = CGFloat((i * 37 + 11) % 9 - 4) * 0.8
        let inicioCarta = 0.04 + CGFloat(i) * 0.022
        let chegada = suave(intervalo(p, inicioCarta, inicioCarta + 0.15))
        let lado: CGFloat = i % 2 == 0 ? -1 : 1
        let yMonte = yPilha - CGFloat(i) * 1.6
        var x = lerp(cx + lado * s.width * 0.22, cx, chegada)
        var y = lerp(s.height + alturaCarta, yMonte, chegada)
        var rot = lerp(lado * 28, jitter, chegada)

        // Embaralhar: as cartas saem para os lados e voltam.
        let tRiffle = intervalo(p, 0.31 + CGFloat(i % 4) * 0.012, 0.49 + CGFloat(i % 4) * 0.012)
        let fora = sin(.pi * tRiffle)
        x += lado * larguraCarta * 0.66 * fora
        y -= alturaCarta * 0.07 * fora
        rot += lado * 13 * fora

        // Leque.
        let leque = suave(intervalo(p, 0.52, 0.68))
        let angulo = (CGFloat(i) - CGFloat(total - 1) / 2) * abertura
        let rad = angulo * .pi / 180
        x = lerp(x, cx + sin(rad) * raioLeque, leque)
        y = lerp(y, yPivo - cos(rad) * raioLeque, leque)
        rot = lerp(rot, angulo, leque)
        let inicioVirar = 0.55 + CGFloat(i) * 0.012
        var virar = intervalo(p, inicioVirar, inicioVirar + 0.09)

        // Recolher e desvirar.
        x = lerp(x, cx, recolher)
        y = lerp(y, yMonte, recolher)
        rot = lerp(rot, jitter * 0.5, recolher)
        let inicioDesvirar = 0.70 + CGFloat(total - 1 - i) * 0.006
        virar += intervalo(p, inicioDesvirar, inicioDesvirar + 0.08)
        let face = virar >= 0.5 && virar < 1.5
        let escalaX = abs(cos(.pi * virar))

        // Selar: encolhe girando até o losango do centro.
        let escala = lerp(1, 0.18, selar)
        y = lerp(y, s.height / 2, selar)
        rot = lerp(rot, 45, selar)
        let alpha = intervalo(p, inicioCarta, inicioCarta + 0.05) * (1 - suave(intervalo(p, 0.86, 0.94)))
        guard alpha > 0 else { return }

        let w = larguraCarta * escala, h = alturaCarta * escala
        var c = ctx
        c.translateBy(x: x, y: y)
        c.rotate(by: .degrees(rot))
        c.scaleBy(x: max(0.02, escalaX), y: 1)
        let r = CGRect(x: -w / 2, y: -h / 2, width: w, height: h)
        c.fill(Path(r.offsetBy(dx: 3, dy: 6)), with: .color(.black.opacity(90 / 255 * alpha)))
        if face {
            c.opacity = alpha
            c.draw(frentes[i], in: r)
        } else {
            verso(&c, r, alpha)
        }
    }

    private func verso(_ c: inout GraphicsContext, _ r: CGRect, _ alpha: CGFloat) {
        c.fill(Path(r), with: .linearGradient(
            Gradient(colors: [Color(hex: 0x34506B, alfa: alpha), Color(hex: 0x1A2B40, alfa: alpha)]),
            startPoint: CGPoint(x: 0, y: r.minY), endPoint: CGPoint(x: 0, y: r.maxY)))
        c.stroke(Path(r), with: .color(Self.ouro.opacity(alpha)), style: StrokeStyle(lineWidth: 2, lineJoin: .miter))
        let m = min(r.width, r.height) * 0.08
        c.stroke(Path(r.insetBy(dx: m, dy: m)), with: .color(Self.ouro.opacity(alpha * 0.55)), lineWidth: 1)
        let l = r.width * 0.22
        c.stroke(losango(l), with: .color(Self.ouro.opacity(alpha)), lineWidth: 2)
        c.fill(losango(l * 0.45), with: .color(Self.ouroClaro.opacity(alpha)))
    }

    private func claraoSelo(_ ctx: inout GraphicsContext, _ s: CGSize, _ cx: CGFloat, _ cy: CGFloat, _ p: CGFloat) {
        let t = intervalo(p, 0.84, 0.96)
        guard t > 0, t < 1 else { return }
        let forca = sin(.pi * t)
        let raio = min(s.width, s.height) * (0.10 + 0.22 * t)
        circuloRadial(&ctx, CGPoint(x: cx, y: cy), raio, [
            .init(color: Color(red: 1, green: 230 / 255, blue: 150 / 255, opacity: 200 / 255 * forca), location: 0),
            .init(color: Color(red: 242 / 255, green: 193 / 255, blue: 78 / 255, opacity: 90 / 255 * forca), location: 0.4),
            .init(color: .clear, location: 1),
        ])
    }

    private func luzCentral(_ ctx: inout GraphicsContext, _ s: CGSize, _ cx: CGFloat, _ cy: CGFloat, _ p: CGFloat) {
        let forca = suave(intervalo(p, 0.05, 0.30)) * (1 - suave(intervalo(p, 0.84, 0.95)))
        guard forca > 0 else { return }
        let raio = min(s.width, s.height) * (0.55 + 0.15 * suave(intervalo(p, 0.52, 0.70)))
        circuloRadial(&ctx, CGPoint(x: cx, y: cy), raio, [
            .init(color: Color(red: 1, green: 205 / 255, blue: 100 / 255, opacity: 140 / 255 * forca), location: 0),
            .init(color: Color(red: 90 / 255, green: 140 / 255, blue: 190 / 255, opacity: 70 / 255 * forca), location: 0.45),
            .init(color: .clear, location: 1),
        ])
    }

    private func espiral(_ ctx: inout GraphicsContext, _ s: CGSize, _ cx: CGFloat, _ cy: CGFloat, _ p: CGFloat) {
        let forca = suave(intervalo(p, 0, 0.15)) * (1 - suave(intervalo(p, 0.90, 0.98)))
        guard forca > 0 else { return }
        let base = min(s.width, s.height) * 0.28
        let impulso = min(1, p * p * 0.6 + intervalo(p, 0.78, 1) * 0.7)
        let alcance = hypot(s.width, s.height) * 0.65
        for i in 0..<110 {
            let par = i / 2
            let angulo = CGFloat(par) * 2.39996 + CGFloat(i % 2) * .pi + p * 0.8 + impulso * 0.65
            let fase = CGFloat((par * par * 19 + par * 67 + 23) % 173) / 173
            let ciclo = (fase + p * 0.45 + p * impulso * 1.2).truncatingRemainder(dividingBy: 1)
            let distancia = base * 0.12 + ciclo * ciclo * alcance
            let cauda = max(base * 0.08, distancia - base * (0.025 + impulso * 0.6) * ciclo)
            let alpha = max(0, forca * 220 / 255 * sin(ciclo * .pi))
            let cor = Color(red: 115 / 255, green: 213 / 255, blue: 1, opacity: alpha)
            let ponto = CGPoint(x: cx + cos(angulo) * distancia, y: cy + sin(angulo) * distancia)
            let r = (1.5 + CGFloat(par % 3)) * 0.5
            ctx.fill(Path(ellipseIn: CGRect(x: ponto.x - r, y: ponto.y - r, width: 2 * r, height: 2 * r)),
                     with: .color(cor))
            var rastro = Path()
            rastro.move(to: ponto)
            rastro.addLine(to: CGPoint(x: cx + cos(angulo - 0.035) * cauda, y: cy + sin(angulo - 0.035) * cauda))
            ctx.stroke(rastro, with: .color(cor), lineWidth: (1.5 + impulso * ciclo * 2) * 0.5)
        }
    }

    // MARK: revelação

    private func desenharRevelacao(_ ctx: inout GraphicsContext, _ s: CGSize, _ p: CGFloat, _ pulso: CGFloat) {
        let meio = s.height / 2
        let corte = suave(intervalo(p, 0, 0.22))
        var t = intervalo(p, 0.14, 1)
        t = t < 0.5 ? 4 * t * t * t : 1 - pow(-2 * t + 2, 3) / 2
        let afastar = t * (meio + 24)
        cobertura(&ctx, s, 0, meio - afastar, 1)
        cobertura(&ctx, s, meio + afastar, s.height, 1)
        emblema(&ctx, s, 1 - suave(intervalo(p, 0, 0.18)), pulso)
        let brilho = 1 - suave(intervalo(p, 0.55, 1))
        let meiaLargura = s.width / 2 * corte
        guard brilho > 0, meiaLargura > 0 else { return }
        let esquerda = s.width / 2 - meiaLargura
        let halo: CGFloat = 10
        for y in [meio - afastar, meio + afastar] {
            let corHalo = Color(red: 1, green: 224 / 255, blue: 138 / 255, opacity: brilho * 110 / 255)
            ctx.fill(Path(CGRect(x: esquerda, y: y - halo, width: 2 * meiaLargura, height: 2 * halo)),
                     with: .linearGradient(Gradient(colors: [.clear, corHalo, .clear]),
                                           startPoint: CGPoint(x: 0, y: y - halo), endPoint: CGPoint(x: 0, y: y + halo)))
            ctx.fill(Path(CGRect(x: esquerda, y: y - 1.2, width: 2 * meiaLargura, height: 2.4)),
                     with: .color(Self.ouroClaro.opacity(brilho)))
        }
    }

    // MARK: peças comuns

    private func cobertura(_ ctx: inout GraphicsContext, _ s: CGSize, _ topo: CGFloat, _ base: CGFloat, _ opacidade: CGFloat) {
        guard opacidade > 0, base > topo else { return }
        let a = min(1, opacidade)
        let r = Path(CGRect(x: 0, y: topo, width: s.width, height: base - topo))
        ctx.fill(r, with: .color(Self.corFundo.opacity(a)))
        let centro = CGPoint(x: s.width / 2, y: s.height / 2)
        ctx.fill(r, with: .radialGradient(Gradient(stops: [
            .init(color: Color(red: 52 / 255, green: 84 / 255, blue: 118 / 255, opacity: a * 0.75), location: 0),
            .init(color: .clear, location: 0.55),
            .init(color: .black.opacity(a * 0.35), location: 1),
        ]), center: centro, startRadius: 0, endRadius: hypot(centro.x, centro.y)))
    }

    private func emblema(_ ctx: inout GraphicsContext, _ s: CGSize, _ opacidade: CGFloat, _ pulso: CGFloat) {
        guard opacidade > 0 else { return }
        let onda = sin(pulso * .pi * 2)
        let l = 16 + 2 * onda
        var c = ctx
        c.translateBy(x: s.width / 2, y: s.height / 2)
        circuloRadial(&c, .zero, l * 3.2, [
            .init(color: Color(red: 242 / 255, green: 193 / 255, blue: 78 / 255,
                               opacity: opacidade * (70 + 30 * onda) / 255), location: 0),
            .init(color: .clear, location: 1),
        ])
        c.stroke(losango(l), with: .color(Self.ouro.opacity(opacidade)), lineWidth: 2.5)
        c.fill(losango(l * 0.45), with: .color(Self.ouroClaro.opacity(opacidade)))
    }

    private func circuloRadial(_ ctx: inout GraphicsContext, _ centro: CGPoint, _ raio: CGFloat,
                               _ paradas: [Gradient.Stop]) {
        ctx.fill(Path(ellipseIn: CGRect(x: centro.x - raio, y: centro.y - raio, width: 2 * raio, height: 2 * raio)),
                 with: .radialGradient(Gradient(stops: paradas), center: centro, startRadius: 0, endRadius: raio))
    }

    private func losango(_ l: CGFloat) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: 0, y: -l * 1.3))
        p.addLine(to: CGPoint(x: l, y: 0))
        p.addLine(to: CGPoint(x: 0, y: l * 1.3))
        p.addLine(to: CGPoint(x: -l, y: 0))
        p.closeSubpath()
        return p
    }

    private func lerp(_ a: CGFloat, _ b: CGFloat, _ t: CGFloat) -> CGFloat { a + (b - a) * t }
    private func intervalo(_ v: CGFloat, _ a: CGFloat, _ b: CGFloat) -> CGFloat { max(0, min(1, (v - a) / (b - a))) }
    private func suave(_ t: CGFloat) -> CGFloat { t * t * (3 - 2 * t) }
}
