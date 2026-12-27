import SwiftUI

/// Tela da partida (`SalaNovoModoActivity`, modo Normal, HUD estilo 3 "brasão central" no tema azul
/// do menu). Medidas em "u" = 1% da largura, como no Android. Sem as animações das cartas por
/// enquanto: as cartas jogadas aplicam o efeito na hora e os inimigos só mostram números flutuantes.
struct PartidaView: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso
    @StateObject private var motor: MotorPartida
    let sair: () -> Void

    @State private var arrastando: CartaMao.ID?
    @State private var deslocamento: CGSize = .zero
    @State private var selecionada: CartaMao.ID?
    @State private var faixaTurno: String?
    @State private var uiVisivel = false
    @State private var confirmarDesistir = false
    @State private var pilhaAberta: Bool?
    @State private var ouroGanho: Int?
    @State private var pulsoAnel = false
    /// Carta da mão aberta no detalhe (segurar a carta).
    @State private var detalhe: CartaMao?
    /// Toque que está segurando uma carta (para abrir o detalhe sem selecionar ao soltar).
    @State private var segurando: CartaMao.ID?
    @State private var detalheAbertoNoToque = false

    init(deck: [String], fase: Int, niveis: [String: Int], sair: @escaping () -> Void) {
        _motor = StateObject(wrappedValue: MotorPartida(deck: deck, fase: fase, niveis: niveis))
        self.sair = sair
    }

    var body: some View {
        let l = Layout(ui: ui)
        ZStack(alignment: .topLeading) {
            Color.black
            Image("lotr5").resizable().scaledToFill()
                .frame(width: l.largura, height: l.altura).clipped()
                .offset(y: l.topo)

            campo(l)
            hud(l).opacity(uiVisivel ? 1 : 0).offset(y: uiVisivel ? 0 : ui.dp(18))
            maoJogador(l)
            botaoDesistir(l).opacity(uiVisivel ? 1 : 0)
            textosFlutuantes(l)
            if let faixaTurno { faixa(faixaTurno, l) }
            // Faixas pretas da ilha e da curva de baixo, como no Android (app só na área reta).
            Color.black.frame(width: l.largura, height: ui.seguro.top).allowsHitTesting(false)
            Color.black.frame(width: l.largura, height: ui.seguro.bottom)
                .offset(y: l.base).allowsHitTesting(false)

            if let detalhe {
                CartaDetalheView(nome: detalhe.nome, usosRestantes: motor.usos(detalhe.nome),
                                 bonusBencao: detalhe.bonusBencao) {
                    withAnimation(.easeOut(duration: 0.15)) { self.detalhe = nil }
                }
                .padding(.top, ui.seguro.top)
                .padding(.bottom, ui.seguro.bottom)
            }
            if confirmarDesistir { janelaDesistir }
            if let pilhaAberta { janelaPilha(compra: pilhaAberta) }
            if let resultado = motor.resultado, let ouroGanho { telaResultado(resultado, ouroGanho) }
        }
        .frame(width: ui.tela.width, height: ui.tela.height)
        .clipped()
        .task {
            // A mesa abre depois das portas do portal (ATRASO_DISTRIBUICAO_PORTAL_MS).
            try? await Task.sleep(for: .milliseconds(480))
            motor.iniciar()
            withAnimation(.easeOut(duration: 0.32)) { uiVisivel = true }
        }
        .onChange(of: motor.turnoJogador) { _, seu in
            guard motor.resultado == nil else { return }
            mostrarFaixa(seu ? "SEU TURNO" : "TURNO DO OPONENTE")
            if !seu { selecionada = nil }
        }
        .onChange(of: motor.resultado) { _, resultado in
            guard let resultado, ouroGanho == nil else { return }
            confirmarDesistir = false
            pilhaAberta = nil
            let ganho = motor.desistiuNoPrimeiroTurno ? -1 : progresso.recompensarPartida(vitoria: resultado)
            if resultado { progresso.registrarVitoria(fase: motor.fase) }
            withAnimation(.easeIn(duration: 0.45)) { ouroGanho = ganho }
        }
    }

    // MARK: medidas

    /// Posições da tela nas mesmas contas do Android (`calcularTopoHud`, `montarHudCentral`...).
    struct Layout {
        let ui: TamanhoUI
        var topo: CGFloat { ui.seguro.top }
        var largura: CGFloat { ui.tela.width }
        var altura: CGFloat { ui.tela.height - ui.seguro.top - ui.seguro.bottom }
        var base: CGFloat { topo + altura }
        /// `unidadeHud` do Android: em telas largas (tablet) a HUD não cresce além do que cabe na altura.
        func u(_ v: CGFloat) -> CGFloat { min(largura, altura * 0.5) * v / 100 }

        /// A carta da mão tem o tamanho da carta normal do campo (`SalaNovoModoMao.getTamanhoCarta`).
        var cartaMao: CGSize { cartaBase }
        /// Base dos marcadores de uma carta da partida: a carta padrão (área/3 x área/4,7),
        /// ampliada junto com o chefe (`getParamsStatusCartaTabuleiro`).
        func status(_ carta: CGSize) -> CGSize {
            let k = carta.width / max(1, cartaBase.width)
            return CGSize(width: (ui.carta.width * k).rounded(), height: (ui.carta.height * k).rounded())
        }
        var topoMao: CGFloat { base - cartaMao.height * 0.9 }
        var hudTopo: CGFloat { topoMao - u(3.5) - u(24) }
        var hudBase: CGFloat { hudTopo + u(24) }
        var barra: CGFloat { u(16) }
        var barraTopo: CGFloat { hudBase - barra }
        var centroVida: CGPoint { CGPoint(x: largura / 2, y: hudBase - u(2) - u(19) / 2) }

        /// Carta normal do campo (`TamanhoUI.getTamanhoCarta(true)`): área / 3,7 x área / 5,8.
        var cartaBase: CGSize { CGSize(width: floor(ui.area.width / 3.7), height: floor(ui.area.height / 5.8)) }
        private var topoArea: CGFloat { topo + u(5) }
        private var alturaArea: CGFloat { max(cartaBase.height, hudTopo - topoArea) }
        /// O chefe (minion principal) é a carta normal ampliada até 1,45x (`getParamsCampoChefe`).
        var escalaChefe: CGFloat {
            let b = cartaBase
            let porLargura = (largura - 2 * u(2) - 2 * (b.width + u(2))) / b.width
            let porAltura = alturaArea * 0.95 / b.height
            return max(1, min(1.45, min(porLargura, porAltura)))
        }
        /// Quadro de cada slot: 1 = chefe no centro, 0 = subminion à direita, 2 = à esquerda,
        /// centrados na altura do chefe, com a fileira a 58% da sobra vertical.
        func quadroInimigo(_ slot: Int) -> CGRect {
            let b = cartaBase
            let chefe = CGSize(width: (b.width * escalaChefe).rounded(), height: (b.height * escalaChefe).rounded())
            let topoChefe = topoArea + max(0, ((alturaArea - chefe.height) * 0.58).rounded())
            let esquerdaChefe = (largura - chefe.width) / 2
            if slot == 1 { return CGRect(origin: CGPoint(x: esquerdaChefe, y: topoChefe), size: chefe) }
            let x = slot == 0 ? esquerdaChefe + chefe.width + u(2) : esquerdaChefe - u(2) - b.width
            return CGRect(origin: CGPoint(x: x, y: topoChefe + (chefe.height - b.height) / 2), size: b)
        }
        func centroInimigo(_ slot: Int) -> CGPoint {
            let q = quadroInimigo(slot)
            return CGPoint(x: q.midX, y: q.midY)
        }

        /// Leque da mão (`SalaNovoModoMao`): espaçamento ideal de 62% da carta, reduzido só o
        /// necessário para caber na tela (6dp de margem); cada carta gira até 6° (abertura máxima
        /// de 36°) em volta da base, e as bases seguem uma parábola com a mesma inclinação.
        func posicaoMao(_ i: Int, _ total: Int) -> (CGPoint, Double) {
            let c = cartaMao
            guard total > 1 else { return (CGPoint(x: largura / 2, y: topoMao + c.height / 2), 0) }
            let passo = min(6, 36 / Double(total - 1))
            let esp = espacamentoLeque(total, passo)
            let d = CGFloat(i) - CGFloat(total - 1) / 2
            let curvatura = esp * CGFloat(tan(passo * .pi / 180)) / 2
            let x = largura / 2 + (d * esp).rounded()
            let y = topoMao + (curvatura * d * d).rounded() + c.height / 2
            return (CGPoint(x: x, y: y), Double(d) * passo)
        }

        private func espacamentoLeque(_ total: Int, _ passo: Double) -> CGFloat {
            let c = cartaMao
            let ideal = (c.width * 0.62).rounded()
            let margem = ui.dp(6)
            func cabe(_ esp: CGFloat) -> Bool {
                for i in 0..<total {
                    let d = CGFloat(i) - CGFloat(total - 1) / 2
                    let a = Double(d) * passo * .pi / 180
                    let cx = largura / 2 + (d * esp).rounded()
                    // Cantos girados em volta do meio da base da carta.
                    for (px, py) in [(-c.width / 2, -c.height), (c.width / 2, -c.height), (-c.width / 2, 0), (c.width / 2, 0)] {
                        let x = cx + px * CGFloat(cos(a)) - py * CGFloat(sin(a))
                        if x < margem || x > largura - margem { return false }
                    }
                }
                return true
            }
            if cabe(ideal) { return ideal }
            var menor: CGFloat = 1, maior = ideal
            while maior - menor > 1 {
                let meio = ((menor + maior) / 2).rounded(.down)
                if cabe(meio) { menor = meio } else { maior = meio }
            }
            return menor
        }
    }

    // MARK: campo

    private func campo(_ l: Layout) -> some View {
        ZStack(alignment: .topLeading) {
            ForEach(0..<3, id: \.self) { slot in
                if let inimigo = motor.inimigos[slot] {
                    let c = l.centroInimigo(slot)
                    CartaCampoView(inimigo: inimigo, tamanho: l.quadroInimigo(slot).size,
                                   status: l.status(l.quadroInimigo(slot).size),
                                   agindo: motor.inimigoAgindo == slot,
                                   alvoPossivel: modoAlvo && inimigo.vivo)
                        .position(c)
                        .onTapGesture { tocarInimigo(slot) }
                        .transition(.opacity.combined(with: .scale(scale: 0.85)))
                }
            }
        }
        .animation(.easeOut(duration: 0.25), value: motor.inimigos.map { $0?.id })
    }

    private var modoAlvo: Bool {
        guard let selecionada, let carta = motor.mao.first(where: { $0.id == selecionada }) else { return false }
        return MotorPartida.exigeAlvo(carta.nome)
    }

    private func tocarInimigo(_ slot: Int) {
        guard let selecionada, modoAlvo else { return }
        if motor.jogar(selecionada, alvo: slot) { self.selecionada = nil }
    }

    // MARK: HUD

    private func hud(_ l: Layout) -> some View {
        ZStack(alignment: .topLeading) {
            // Bandeja atrás da mão (opaca no tema azul).
            LinearGradient(colors: [Color(argb: 0xE012202E), Color(argb: 0xF5080F18)], startPoint: .top, endPoint: .bottom)
                .frame(width: l.largura, height: ui.tela.height - (l.hudBase - l.u(8)))
                .offset(y: l.hudBase - l.u(8))
            // Faixa no formato dos painéis do menu, com filete dourado no topo.
            ZStack(alignment: .top) {
                LinearGradient(colors: [Cores.painelTopo, Cores.painelBase], startPoint: .top, endPoint: .bottom)
                Rectangle().fill(Cores.borda).frame(height: 1).frame(maxHeight: .infinity, alignment: .bottom)
                FileteDestaque().frame(height: max(1.5, ui.dp(1.5)))
            }
            .frame(width: l.largura, height: l.barra)
            .offset(y: l.barraTopo)

            pilha(l, compra: false)
            pilha(l, compra: true)

            // Armadura e mana nas laterais do brasão.
            // Centradas em volta do brasão (no Android ficam a 50u da esquerda, que só é o meio
            // da tela no celular).
            orbe("defesa2", motor.defesaVisual, l)
                .position(x: l.largura / 2 - l.u(23.5 / 2 + 1 + 6), y: l.hudBase - l.u(2) - l.u(6))
            orbe("icone_mana", motor.mana, l)
                .position(x: l.largura / 2 + l.u(23.5 / 2 + 1 + 6), y: l.hudBase - l.u(2) - l.u(6))

            // Brasão (medalhão) e a orbe de vida.
            Circle()
                .fill(LinearGradient(colors: [Color(hex: 0x2D4560), Color(hex: 0x0E1A26)], startPoint: .top, endPoint: .bottom))
                .overlay(Circle().stroke(Cores.destaque, lineWidth: max(2, l.u(0.7))))
                .frame(width: l.u(23.5), height: l.u(23.5))
                .position(l.centroVida)
            ZStack {
                Image("icone_vida").resizable()
                numeroHud("\(motor.vida)", tamanho: l.u(19) * 0.6)
            }
            .frame(width: l.u(19), height: l.u(19))
            .position(l.centroVida)

            botaoTurno(l)
        }
    }

    private func orbe(_ icone: String, _ valor: Int, _ l: Layout) -> some View {
        ZStack {
            Image(icone).resizable().scaledToFit()
            numeroHud("\(valor)", tamanho: l.u(12) * 0.6)
        }
        .frame(width: l.u(12), height: l.u(12))
    }

    private func numeroHud(_ texto: String, tamanho: CGFloat) -> some View {
        TextoContorno(texto: texto, fonte: .lugate, tamanho: tamanho)
            .minimumScaleFactor(0.4)
    }

    /// Pilhas de descarte (esquerda) e compra (direita), centradas na faixa.
    private func pilha(_ l: Layout, compra: Bool) -> some View {
        let largura = l.u(8.4), altura = largura * 1.25, badge = l.u(5.5)
        let quantidade = compra ? motor.compra.count : motor.descarte.count
        return ZStack(alignment: .top) {
            Image(compra ? "ic_pilha_compra" : "ic_pilha_descarte").resizable().scaledToFit()
                .frame(width: largura, height: altura)
            Text("\(quantidade)")
                .font(Fonte.lugate.font(badge * 0.62)).foregroundStyle(.white)
                .frame(width: badge, height: badge)
                .background(Circle().fill(Cores.painelBase))
                .overlay(Circle().stroke(Cores.destaque, lineWidth: max(1, l.u(0.5))))
                .offset(y: altura - badge / 2)
        }
        .frame(width: largura, height: altura + badge / 2, alignment: .top)
        .contentShape(Rectangle())
        .onTapGesture { withAnimation(.easeOut(duration: 0.16)) { pilhaAberta = compra } }
        .position(x: compra ? l.largura - l.u(2.5) - largura / 2 : l.u(2.5) + largura / 2,
                  y: l.barraTopo + l.barra / 2)
    }

    /// Passar turno acima da barra, na direita, com o anel dourado que pulsa na sua vez.
    private func botaoTurno(_ l: Layout) -> some View {
        let tamanho = l.u(15.5), lado = l.u(18.5)
        let ativo = motor.podeAgir
        return ZStack {
            Circle()
                .fill(Cores.destaque.opacity(50 / 255))
                .overlay(Circle().stroke(Cores.destaque, lineWidth: max(2, l.u(0.7))))
                .frame(width: lado, height: lado)
                .opacity(ativo ? (pulsoAnel ? 0.9 : 0.2) : 0)
                .animation(ativo ? .easeInOut(duration: 0.9).repeatForever(autoreverses: true) : .default, value: pulsoAnel)
            Image("turno_sala").resizable().scaledToFit()
                .frame(width: tamanho, height: tamanho)
                .shadow(color: .black.opacity(0.4), radius: l.u(1), y: l.u(0.6))
                .opacity(ativo ? 1 : 0.4)
        }
        .contentShape(Circle())
        .onTapGesture {
            selecionada = nil
            motor.passarTurno()
        }
        .position(x: l.largura - l.u(1) - lado / 2, y: l.barraTopo - l.u(1.2) - lado / 2)
        .onAppear { pulsoAnel = true }
        .animation(.easeOut(duration: 0.18), value: ativo)
    }

    private func botaoDesistir(_ l: Layout) -> some View {
        let lado: CGFloat = l.u(12)
        let x: CGFloat = l.largura - l.u(3) - lado / 2
        let y: CGFloat = l.topo + l.u(4) + lado / 2
        // O asset já traz o círculo escuro com o aro claro.
        return Image("surrender").resizable().scaledToFit()
            .frame(width: lado, height: lado)
            .contentShape(Circle())
            .onTapGesture(perform: abrirDesistir)
            .position(x: x, y: y)
    }

    private func abrirDesistir() {
        guard motor.resultado == nil else { return }
        withAnimation(.easeOut(duration: 0.16)) { confirmarDesistir = true }
    }

    // MARK: mão

    private func maoJogador(_ l: Layout) -> some View {
        let total = motor.mao.count
        return ZStack(alignment: .topLeading) {
            ForEach(Array(motor.mao.enumerated()), id: \.element.id) { i, carta in
                cartaNaMao(carta, i, total, l)
            }
        }
        .animation(.spring(response: 0.3, dampingFraction: 0.82), value: motor.mao.map(\.id))
        .animation(.spring(response: 0.25, dampingFraction: 0.8), value: selecionada)
    }

    private func cartaNaMao(_ carta: CartaMao, _ i: Int, _ total: Int, _ l: Layout) -> some View {
        let (ponto, giro) = l.posicaoMao(i, total)
        let ativa = arrastando == carta.id
        let escolhida = selecionada == carta.id
        let destaque = ativa || escolhida
        let apagada = motor.turnoJogador && !motor.podeJogar(carta)
        let subida: CGFloat = escolhida ? l.cartaMao.height * 0.22 : 0
        let borda: CGFloat = escolhida ? l.u(0.8) : 0
        return CartaMaoView(carta: carta, motor: motor, tamanho: l.cartaMao, status: l.status(l.cartaMao))
            .saturation(apagada ? 0 : 1)
            .overlay(Rectangle().stroke(Cores.destaqueClaro, lineWidth: borda))
            .scaleEffect(destaque ? 1.12 : 1)
            .rotationEffect(.degrees(destaque ? 0 : giro), anchor: .bottom)
            .position(x: ponto.x, y: ponto.y - subida)
            .offset(ativa ? deslocamento : .zero)
            .zIndex(destaque ? 10 : Double(i))
            .gesture(gestoCarta(carta, l))
            .transition(.move(edge: .bottom).combined(with: .opacity))
    }

    /// Arrastar para cima joga a carta (a Bola de Fogo é solta sobre um inimigo); tocar seleciona,
    /// e tocar de novo joga (com a Bola de Fogo selecionada, toque no inimigo).
    private func gestoCarta(_ carta: CartaMao, _ l: Layout) -> some Gesture {
        DragGesture(minimumDistance: 0, coordinateSpace: .global)
            .onChanged { valor in
                // Segurar parado abre o detalhe (também fora do seu turno).
                if segurando != carta.id {
                    segurando = carta.id
                    detalheAbertoNoToque = false
                    Task {
                        try? await Task.sleep(for: .milliseconds(450))
                        guard segurando == carta.id, arrastando == nil, motor.resultado == nil else { return }
                        detalheAbertoNoToque = true
                        withAnimation(.easeOut(duration: 0.15)) { detalhe = carta }
                    }
                }
                guard motor.podeAgir, !detalheAbertoNoToque else { return }
                if hypot(valor.translation.width, valor.translation.height) > 8 {
                    arrastando = carta.id
                    deslocamento = valor.translation
                }
            }
            .onEnded { valor in
                segurando = nil
                let arrastou = arrastando == carta.id
                defer {
                    withAnimation(.spring(response: 0.3, dampingFraction: 0.8)) {
                        arrastando = nil
                        deslocamento = .zero
                    }
                }
                guard motor.podeAgir, !detalheAbertoNoToque else { return }
                if arrastou {
                    let soltou = valor.location
                    if MotorPartida.exigeAlvo(carta.nome) {
                        if let slot = motor.inimigosVivos.first(where: { l.quadroInimigo($0).insetBy(dx: -l.u(3), dy: -l.u(3)).contains(soltou) }) {
                            if motor.jogar(carta.id, alvo: slot) { selecionada = nil }
                        }
                    } else if soltou.y < l.hudTopo {
                        if motor.jogar(carta.id) { selecionada = nil }
                    }
                    return
                }
                if selecionada == carta.id {
                    if !MotorPartida.exigeAlvo(carta.nome), motor.jogar(carta.id) { selecionada = nil }
                } else {
                    selecionada = carta.id
                }
            }
    }

    // MARK: textos e faixas

    /// Dano/cura no centro do alvo (`Animacao.animText`): fonte 12% da altura da carta em sp.
    private func textosFlutuantes(_ l: Layout) -> some View {
        ZStack(alignment: .topLeading) {
            ForEach(motor.textos) { texto in
                textoFlutuante(texto, l)
            }
        }
        .allowsHitTesting(false)
    }

    private func textoFlutuante(_ texto: TextoFlutuante, _ l: Layout) -> some View {
        let ponto: CGPoint
        let altura: CGFloat
        switch texto.alvo {
        case .jogador:
            ponto = l.centroVida
            altura = l.cartaBase.height
        case .inimigo(let slot):
            ponto = l.centroInimigo(slot)
            altura = l.quadroInimigo(slot).height
        }
        // setTextSize(altura x 12%) é em sp sobre pixels: ~31,5% da altura da carta.
        return TextoDano(texto: texto.texto, cor: texto.cor, tamanho: altura * 0.315)
            .position(ponto)
    }

    private func mostrarFaixa(_ texto: String) {
        withAnimation(.easeOut(duration: 0.25)) { faixaTurno = texto }
        Task {
            try? await Task.sleep(for: .milliseconds(1100))
            if faixaTurno == texto { withAnimation(.easeIn(duration: 0.3)) { faixaTurno = nil } }
        }
    }

    private func faixa(_ texto: String, _ l: Layout) -> some View {
        TextoContorno(texto: texto, fonte: .lugate, tamanho: l.u(9), cor: Cores.menuOuro)
            .padding(.vertical, l.u(2.5))
            .frame(width: l.largura)
            .background(LinearGradient(colors: [.clear, Color(argb: 0xD9100804), Color(argb: 0xD9100804), .clear],
                                       startPoint: .leading, endPoint: .trailing))
            .position(x: l.largura / 2, y: l.quadroInimigo(1).maxY + l.u(9))
            .allowsHitTesting(false)
            .transition(.opacity.combined(with: .scale(scale: 0.9)))
    }

    // MARK: janelas

    /// Confirmação de desistir (`exibirConfirmacaoDesistir`): painel sem losango, mensagem,
    /// botão laranja largo "Desistir" e o rodapé "Cancelar"; tocar fora fecha.
    private var janelaDesistir: some View {
        let fechar = { withAnimation(.easeOut(duration: 0.14)) { confirmarDesistir = false } }
        return ZStack {
            Color(argb: 0xAA000000).ignoresSafeArea().onTapGesture(perform: fechar)
            PainelMenu(titulo: "Desistir da partida?", losango: false) {
                VStack(spacing: 0) {
                    Text("Você perde esta partida e volta ao menu.")
                        .font(Fonte.averia.font(ui.sp(15))).foregroundStyle(.white)
                        .multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity)
                        .padding(.top, ui.dp(6)).padding(.bottom, ui.dp(16))
                    Button {
                        confirmarDesistir = false
                        motor.desistir()
                    } label: {
                        Text("Desistir").font(Fonte.berkshire.font(ui.sp(22))).foregroundStyle(.white)
                            .sombraTextoAndroid(raioPx: 3, dyPx: 2, cor: Color(argb: 0xB3000000))
                    }
                    .buttonStyle(EstiloBotaoLaranja(formato: .jogar))
                    .frame(height: ui.dp(52))
                    Text("Cancelar")
                        .font(Fonte.averia.font(ui.sp(15)).bold()).foregroundStyle(Cores.textoApagado)
                        .padding(.horizontal, ui.dp(20)).padding(.vertical, ui.dp(10))
                        .contentShape(Rectangle())
                        .onTapGesture(perform: fechar)
                        .padding(.top, ui.dp(6))
                }
            }
            .fixedSize(horizontal: false, vertical: true)
            .contentShape(Rectangle())
            .onTapGesture {}
            // Margem de 16dp; em tablet, no máximo a largura dos outros popups (400dp).
            .frame(width: min(ui.tela.width - 2 * ui.dp(16), ui.dp(400)))
        }
        .transition(.opacity)
    }

    private func janelaPilha(compra: Bool) -> some View {
        let cartas = (compra ? motor.compra : motor.descarte).sorted()
        let fechar = { withAnimation(.easeOut(duration: 0.14)) { pilhaAberta = nil } }
        let largura = min(ui.tela.width - 2 * ui.dp(16), ui.dp(460))
        let carta = ui.cartaEmGrade(larguraDisponivel: largura - ui.dp(30), colunas: 4, espaco: ui.dp(8))
        return ZStack {
            Color.black.opacity(0.85).ignoresSafeArea().onTapGesture(perform: fechar)
            ScrollView {
                PainelMenu(titulo: "\(compra ? "Pilha de compra" : "Descarte") (\(cartas.count))") {
                    if cartas.isEmpty {
                        Text("Nenhuma carta aqui").font(.system(size: ui.sp(15)))
                            .foregroundStyle(Cores.textoApagado).padding(.vertical, ui.dp(18))
                    } else {
                        LazyVGrid(columns: Array(repeating: GridItem(.fixed(carta.width), spacing: ui.dp(8)), count: 4),
                                  spacing: ui.dp(8)) {
                            ForEach(Array(cartas.enumerated()), id: \.offset) { _, nome in
                                CartaView(nome: nome, tamanho: carta, cantoArredondado: false)
                            }
                        }
                    }
                    Text("Toque para fechar").font(.system(size: ui.sp(13)))
                        .foregroundStyle(Cores.textoApagado).padding(.top, ui.dp(10)).padding(.bottom, ui.dp(4))
                }
                .frame(width: largura)
                .frame(minHeight: ui.tela.height - ui.dp(80))
                .padding(.vertical, ui.dp(40))
                .frame(maxWidth: .infinity)
            }
            .onTapGesture(perform: fechar)
        }
        .transition(.opacity)
    }

    /// Resultado: título, "+N" com a moeda e o Continuar (`exibirResultado` + `mostrarRecompensaOuro`).
    private func telaResultado(_ vitoria: Bool, _ ganho: Int) -> some View {
        ZStack {
            Color.black.opacity(0.78).ignoresSafeArea()
            VStack(spacing: ui.dp(10)) {
                Text(vitoria ? "Vitória" : "Derrota").font(Fonte.averia.font(ui.sp(82)))
                    .foregroundStyle(.white).lineLimit(1).minimumScaleFactor(0.5)
                if ganho >= 0 { RecompensaOuroView(ganho: ganho) }
                Button(action: sair) {
                    Text("Continuar").font(Fonte.berkshire.font(ui.sp(26))).foregroundStyle(Color(argb: 0xFFFFF4E6))
                        .sombraTextoAndroid(raioPx: 3, dyPx: 2, cor: Color(argb: 0xB3000000))
                        .padding(.bottom, ui.dp(4))
                }
                .buttonStyle(EstiloBotaoLaranja(formato: .jogar))
                .frame(width: ui.dp(240), height: ui.dp(60))
                    .padding(.top, ui.dp(18))
            }
        }
        .transition(.opacity)
    }
}

// MARK: - peças

/// Carta de inimigo no campo: arte, moldura, marcador de tipo, vida atual e o ícone da próxima ação.
struct CartaCampoView: View {
    let inimigo: Inimigo
    let tamanho: CGSize
    let status: CGSize
    var agindo = false
    var alvoPossivel = false

    var body: some View {
        let m = MedidasCarta(tamanho: tamanho, status: status)
        ZStack(alignment: .topLeading) {
            Image(inimigo.imagem).resizable()
            Image("sombra").resizable()
            Image("borda_padrao").resizable()
            marcador(m, .baixoCentro) {
                ZStack {
                    Image("circulo_padrao").resizable()
                    Image(CartaView.iconeTipo("unidade")).resizable().scaledToFit()
                }
            }
            marcador(m, .baixoDireita) {
                ZStack { Image("bola").resizable(); numero(m, inimigo.vida, m.fonteMarcador) }
            }
            if inimigo.vivo, let icone = inimigo.habilidadeAtual.icone, !inimigo.ataqueDesarmado {
                // Marcador CENTRO de 35% da altura do status; texto a 50% do marcador.
                let lado = status.height * MedidasCarta.tamanhoAcaoBotPorcento / 100
                ZStack {
                    Image(icone).resizable().scaledToFit()
                    numero(m, inimigo.valorAcao, lado * 0.5)
                }
                .frame(width: lado, height: lado)
                .position(x: tamanho.width / 2, y: tamanho.height / 2)
            }
        }
        .frame(width: tamanho.width, height: tamanho.height)
        .clipped() // cantos retos, como no Android
        .overlay(Rectangle()
            .stroke(Color(hex: 0xFF5A4A), lineWidth: alvoPossivel ? max(2, tamanho.width * 0.025) : 0))
        .opacity(inimigo.vivo ? 1 : 0.35)
        .scaleEffect(agindo ? 1.08 : 1)
        .shadow(color: .black.opacity(0.5), radius: tamanho.width * 0.04, y: tamanho.width * 0.03)
        .animation(.easeOut(duration: 0.2), value: agindo)
    }

    private func marcador<C: View>(_ m: MedidasCarta, _ posicao: PosicaoMarcador,
                                   @ViewBuilder conteudo: () -> C) -> some View {
        let c = m.centro(posicao)
        return conteudo().frame(width: m.marcador, height: m.marcador).position(x: c.x, y: c.y)
    }

    private func numero(_ m: MedidasCarta, _ valor: Int, _ fonte: CGFloat) -> some View {
        TextoContorno(texto: "\(valor)", fonte: .lugate, tamanho: fonte)
            .minimumScaleFactor(0.3)
    }
}

/// Carta da mão: a `CartaView` com o custo e o efeito atual (nível + Bênção) e os usos restantes.
struct CartaMaoView: View {
    let carta: CartaMao
    @ObservedObject var motor: MotorPartida
    let tamanho: CGSize
    var status: CGSize? = nil

    var body: some View {
        let m = MedidasCarta(tamanho: tamanho, status: status)
        CartaView(nome: carta.nome, tamanho: tamanho, cantoArredondado: false, status: status)
            .overlay(alignment: .topTrailing) {
                if carta.bonusBencao > 0 {
                    selo("+\(carta.bonusBencao)", cor: Color(hex: 0x7CE07A), m)
                } else if let usos = motor.usos(carta.nome) {
                    selo("x\(usos)", cor: Cores.menuCreme, m)
                }
            }
            .shadow(color: .black.opacity(0.45), radius: tamanho.width * 0.04, y: tamanho.width * 0.02)
    }

    private func selo(_ texto: String, cor: Color, _ m: MedidasCarta) -> some View {
        TextoContorno(texto: texto, fonte: .lugate, tamanho: m.fonteMarcador * 0.8, cor: cor)
            .padding(m.margem)
    }
}

/// Número de dano/cura (`Animacao.animText`).
struct TextoDano: View {
    let texto: String
    let cor: Color
    let tamanho: CGFloat
    @State private var sumindo = false

    /// Parado no centro: opacidade 1 -> 0,1 e escala 1 -> 1,25 em 600 ms.
    var body: some View {
        TextoContorno(texto: texto, fonte: .lugate, tamanho: tamanho, cor: cor)
            .fixedSize()
            .opacity(sumindo ? 0.1 : 1)
            .scaleEffect(sumindo ? 1.25 : 1)
            .onAppear { withAnimation(.easeInOut(duration: 0.6)) { sumindo = true } }
    }
}

/// "+N" dourado com a moeda e o brilho pulsando, na faixa com filetes e losangos.
struct RecompensaOuroView: View {
    @Environment(\.tamanhoUI) private var ui
    let ganho: Int
    @State private var contagem = 0
    @State private var moedaVisivel = false
    @State private var brilho = false

    var body: some View {
        HStack(spacing: ui.dp(10)) {
            linhaLosango(direita: false)
            HStack(spacing: 0) {
                TextoContorno(texto: "+\(contagem)", fonte: .lugate, tamanho: ui.sp(46),
                              cor: Cores.menuOuro)
                    .contentTransition(.numericText())
                ZStack {
                    Circle()
                        .fill(RadialGradient(colors: [Color(argb: 0x99FFD36B), Color(argb: 0x00FFD36B)],
                                             center: .center, startRadius: 0, endRadius: ui.dp(36)))
                        .frame(width: ui.dp(76), height: ui.dp(76))
                        .opacity(brilho ? 1 : 0.35)
                    Image("ic_nav_moeda").resizable().scaledToFit()
                        .frame(width: ui.dp(54), height: ui.dp(54))
                        .scaleEffect(moedaVisivel ? 1 : 0)
                        .rotationEffect(.degrees(moedaVisivel ? 0 : -25))
                }
                .frame(width: ui.dp(76), height: ui.dp(76))
            }
            linhaLosango(direita: true)
        }
        .padding(.vertical, ui.dp(6))
        .frame(maxWidth: .infinity)
        .background(LinearGradient(colors: [.clear, Color(argb: 0xD9100804), Color(argb: 0xD9100804), .clear],
                                   startPoint: .leading, endPoint: .trailing))
        .overlay(alignment: .top) { fileteOuro }
        .overlay(alignment: .bottom) { fileteOuro }
        .task {
            withAnimation(.spring(response: 0.42, dampingFraction: 0.5).delay(0.5)) { moedaVisivel = true }
            withAnimation(.easeInOut(duration: 0.9).repeatForever(autoreverses: true)) { brilho = true }
            try? await Task.sleep(for: .milliseconds(700))
            let passos = max(1, min(ganho, 30))
            let duracao = min(0.9, 0.3 + Double(ganho) * 0.03)
            for i in 1...passos {
                try? await Task.sleep(for: .seconds(duracao / Double(passos)))
                withAnimation(.linear(duration: 0.05)) { contagem = ganho * i / passos }
            }
        }
    }

    private var fileteOuro: some View {
        LinearGradient(colors: [Color(argb: 0x00FFD36B), Cores.menuOuro, Color(argb: 0x00FFD36B)],
                       startPoint: .leading, endPoint: .trailing)
            .frame(height: max(1, ui.dp(1.2)))
    }

    private func linhaLosango(direita: Bool) -> some View {
        ZStack(alignment: direita ? .leading : .trailing) {
            LinearGradient(colors: direita ? [Cores.menuOuro, .clear] : [.clear, Cores.menuOuro],
                           startPoint: .leading, endPoint: .trailing)
                .frame(height: max(1, ui.dp(1.5)))
                .padding(direita ? .leading : .trailing, ui.dp(6))
            Rectangle().fill(Cores.menuOuro).frame(width: ui.dp(8), height: ui.dp(8)).rotationEffect(.degrees(45))
        }
        .frame(width: ui.dp(64), height: ui.dp(12))
    }
}
