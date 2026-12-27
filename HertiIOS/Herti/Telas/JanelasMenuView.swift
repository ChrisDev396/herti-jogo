import SwiftUI

/// Janelas abertas pelos botões da barra do topo (MenuActivity do Android):
/// Configurações (idioma, áudio e, no build de teste, Desenvolvedor) e Recompensa diária.
enum JanelaMenu: Hashable { case configuracoes, idioma, desenvolvedor, musicaPartida, recompensa }

struct JanelasMenuView: View {
    @Environment(\.tamanhoUI) private var ui
    @EnvironmentObject private var progresso: Progresso
    let janela: JanelaMenu
    let abrir: (JanelaMenu?) -> Void
    let avisar: (String) -> Void

    var body: some View {
        JanelaPainel(titulo: titulo, fechar: { abrir(nil) }) {
            switch janela {
            case .configuracoes: configuracoes
            case .idioma: idiomas
            case .desenvolvedor: desenvolvedor
            case .musicaPartida: musicasPartida
            case .recompensa: recompensas
            }
        }
    }

    private var titulo: String {
        switch janela {
        case .configuracoes: "Configurações"
        case .idioma: "Idioma"
        case .desenvolvedor: "Desenvolvedor"
        case .musicaPartida: "Música da partida"
        case .recompensa: "Recompensa diária"
        }
    }

    // MARK: Configurações

    @ViewBuilder private var configuracoes: some View {
        let idioma = Idioma.todos.first { $0.codigo == progresso.idioma } ?? Idioma.todos[7]
        LinhaOpcao(emoji: idioma.bandeira, texto: "Idioma", valor: idioma.nome) { abrir(.idioma) }
        LinhaOpcao(icone: progresso.somDesligado ? "som_nao" : "som_sim",
                   texto: progresso.somDesligado ? "Áudio: Desligado" : "Áudio: Ligado") {
            progresso.somDesligado.toggle()
        }
        #if DEBUG
        LinhaOpcao(emoji: "🛠", texto: "Desenvolvedor") { abrir(.desenvolvedor) }
        #endif
    }

    @ViewBuilder private var idiomas: some View {
        ScrollView(showsIndicators: false) {
            VStack(spacing: 0) {
                ForEach(Idioma.todos, id: \.codigo) { idioma in
                    LinhaOpcao(emoji: idioma.bandeira, texto: idioma.nome, selecionada: idioma.codigo == progresso.idioma) {
                        progresso.idioma = idioma.codigo
                        abrir(nil)
                    }
                }
            }
        }
        .frame(maxHeight: ui.tela.height * 0.55)
        .fixedSize(horizontal: false, vertical: true)
    }

    // MARK: Desenvolvedor (só no build de teste, como no Android)

    @ViewBuilder private var desenvolvedor: some View {
        LinhaOpcao(emoji: "🧪", texto: "Modo dev", valor: progresso.modoDev ? "Ligado" : "Desligado",
                   selecionada: progresso.modoDev) { progresso.modoDev.toggle() }
        LinhaOpcao(emoji: "🪙", texto: "+1000 moedas") { progresso.ouro += 1000 }
        LinhaOpcao(emoji: "🎵", texto: "Música da partida",
                   valor: progresso.musicaPartida == "taverna" ? "Taverna" : "Clássica") { abrir(.musicaPartida) }
        LinhaOpcao(emoji: "👑", texto: "Resetar Premium e Starter") {
            progresso.resetarOfertas()
            abrir(nil)
        }
        LinhaOpcao(emoji: "♻", texto: "Resetar progresso") {
            progresso.resetarProgresso()
            abrir(nil)
        }
    }

    @ViewBuilder private var musicasPartida: some View {
        ForEach([("classica", "Clássica"), ("taverna", "Taverna")], id: \.0) { opcao, nome in
            LinhaOpcao(emoji: "🎵", texto: nome, selecionada: progresso.musicaPartida == opcao) {
                progresso.musicaPartida = opcao
                abrir(.desenvolvedor)
            }
        }
    }

    // MARK: Recompensa diária

    @ViewBuilder private var recompensas: some View {
        let diaria = progresso.recompensaDiariaDisponivel
        LinhaRecompensa(icone: "ic_nav_moeda", valor: "+\(progresso.ouroRecompensaDiariaAtual) moedas",
                        descricao: "Volta todo dia", botao: diaria ? "Pegar" : "Amanhã", ativo: diaria) {
            if let valor = progresso.pegarRecompensaDiaria() { avisar("Recompensa diária: +\(valor) moedas!") }
        }
        let restantes = progresso.anunciosRestantesHoje
        LinhaRecompensa(icone: "ic_anuncio_premiado", valor: "+\(Progresso.ouroAnuncio) moedas",
                        descricao: "Assistir anúncio · \(restantes) de \(Progresso.anunciosPorDia) hoje",
                        botao: restantes > 0 ? "Assistir" : "Amanhã", ativo: restantes > 0) {
            // O iOS ainda não tem SDK de anúncios: cai no mesmo aviso do Android quando não há anúncio.
            avisar("Nenhum anúncio disponível agora. Tente de novo mais tarde.")
        }
    }
}

/// Idiomas do Android (enum Idioma), na mesma ordem, com bandeira e nome nativo.
struct Idioma {
    let codigo: String, bandeira: String, nome: String
    static let todos: [Idioma] = [
        Idioma(codigo: "ID", bandeira: "🇮🇩", nome: "Bahasa Indonesia"),
        Idioma(codigo: "DE", bandeira: "🇩🇪", nome: "Deutsch"),
        Idioma(codigo: "EN", bandeira: "🇺🇸", nome: "English"),
        Idioma(codigo: "ES", bandeira: "🇪🇸", nome: "Español"),
        Idioma(codigo: "HI", bandeira: "🇮🇳", nome: "हिन्दी"),
        Idioma(codigo: "JA", bandeira: "🇯🇵", nome: "日本語"),
        Idioma(codigo: "KO", bandeira: "🇰🇷", nome: "한국어"),
        Idioma(codigo: "PT_BR", bandeira: "🇧🇷", nome: "Português"),
        Idioma(codigo: "RU", bandeira: "🇷🇺", nome: "Русский"),
        Idioma(codigo: "TH", bandeira: "🇹🇭", nome: "ไทย"),
        Idioma(codigo: "TR", bandeira: "🇹🇷", nome: "Türkçe"),
        Idioma(codigo: "ZH_CN", bandeira: "🇨🇳", nome: "简体中文"),
    ]
}

// MARK: - Peças das janelas

/// `criarDialogPainel`: fundo escurecido 75%, painel do menu sem losango no título e "Fechar" no rodapé.
struct JanelaPainel<Conteudo: View>: View {
    @Environment(\.tamanhoUI) private var ui
    let titulo: String
    let fechar: () -> Void
    @ViewBuilder var conteudo: () -> Conteudo

    var body: some View {
        ZStack {
            Color.black.opacity(0.75).ignoresSafeArea().onTapGesture(perform: fechar)
            PainelMenu(titulo: titulo, losango: false) {
                VStack(spacing: 0) {
                    conteudo()
                    Button(action: fechar) {
                        Text("Fechar").font(Fonte.averia.font(ui.sp(15)).bold())
                            .foregroundStyle(Cores.textoApagado)
                            .padding(.horizontal, ui.dp(20)).padding(.vertical, ui.dp(10))
                    }
                    .buttonStyle(.plain)
                    .padding(.top, ui.dp(6))
                }
            }
            .frame(width: min(ui.tela.width - 2 * ui.dp(20), ui.dp(400)))
        }
        .transition(.opacity)
    }
}

/// `criarLinhaOpcao`: losango (laranja se selecionada), ícone ou bandeira, texto, valor e seta.
struct LinhaOpcao: View {
    @Environment(\.tamanhoUI) private var ui
    var emoji: String? = nil
    var icone: String? = nil
    let texto: String
    var valor: String? = nil
    var selecionada = false
    let acao: () -> Void

    var body: some View {
        Button(action: acao) {
            HStack(spacing: 0) {
                Image(selecionada ? "ic_losango_ativo" : "ic_losango").resizable()
                    .frame(width: ui.dp(16), height: ui.dp(16))
                Group {
                    if let icone {
                        Image(icone).renderingMode(.template).resizable().scaledToFit()
                            .foregroundStyle(Cores.texto).padding(ui.dp(3))
                    } else if let emoji {
                        Text(emoji).font(.system(size: ui.sp(18)))
                    }
                }
                .frame(width: ui.dp(26), height: ui.dp(26))
                .padding(.leading, ui.dp(12))
                Text(texto).font(Fonte.averia.font(ui.sp(17)).bold())
                    .foregroundStyle(selecionada ? Cores.destaqueClaro : Cores.texto)
                    .lineLimit(1).truncationMode(.tail)
                    .padding(.leading, ui.dp(12))
                    .frame(maxWidth: .infinity, alignment: .leading)
                if let valor {
                    Text(valor).font(Fonte.averia.font(ui.sp(15))).foregroundStyle(Cores.textoApagado).lineLimit(1)
                    Text("›").font(.system(size: ui.sp(22))).foregroundStyle(Cores.textoApagado)
                        .padding(.leading, ui.dp(8))
                }
            }
            .padding(.leading, ui.dp(12)).padding(.trailing, ui.dp(14)).padding(.vertical, ui.dp(6))
            .frame(minHeight: ui.dp(52))
            .background(FundoOpcao(selecionado: selecionada))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .padding(.vertical, ui.dp(4))
    }
}

/// `criarLinhaRecompensa`: ícone, valor em moedas, descrição e o botão laranja compacto.
struct LinhaRecompensa: View {
    @Environment(\.tamanhoUI) private var ui
    let icone: String
    let valor: String
    let descricao: String
    let botao: String
    let ativo: Bool
    let acao: () -> Void

    var body: some View {
        HStack(spacing: 0) {
            Image(icone).resizable().scaledToFit()
                .frame(width: ui.dp(44), height: ui.dp(44))
                .opacity(ativo ? 1 : 0.5)
            VStack(alignment: .leading, spacing: 0) {
                Text(valor).font(Fonte.averia.font(ui.sp(18)).bold())
                    .foregroundStyle(ativo ? Cores.destaqueClaro : Cores.textoApagado).lineLimit(1)
                Text(descricao).font(Fonte.averia.font(ui.sp(13)))
                    .foregroundStyle(Cores.textoApagado).lineLimit(2)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.leading, ui.dp(12)).padding(.trailing, ui.dp(8))
            Button(action: acao) {
                Text(botao).font(Fonte.berkshire.font(ui.sp(17))).foregroundStyle(Color(argb: 0xFFFFF4E6))
                    .lineLimit(1)
                    .sombraTextoAndroid(raioPx: 2, dyPx: 1, cor: Color(argb: 0xAA000000))
                    .padding(.horizontal, ui.dp(14)).padding(.bottom, ui.dp(2))
                    .frame(minWidth: ui.dp(96))
            }
            .buttonStyle(EstiloBotaoLaranja(formato: .compacto))
            .fixedSize(horizontal: true, vertical: false)
            .frame(height: ui.dp(38))
            .disabled(!ativo)
            .opacity(ativo ? 1 : 0.45)
        }
        .padding(.horizontal, ui.dp(12)).padding(.vertical, ui.dp(10))
        .background(FundoOpcao())
        .padding(.vertical, ui.dp(4))
    }
}
