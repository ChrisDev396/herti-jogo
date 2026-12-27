import SwiftUI

/// Ponto de entrada da versão iOS do Herti.
@main
struct HertiApp: App {
    @StateObject private var progresso = Progresso()

    init() {
        Fonte.registrar()
    }

    var body: some Scene {
        WindowGroup {
            RaizView()
                .environmentObject(progresso)
                .preferredColorScheme(.dark)
                .statusBarHidden(true)
        }
    }
}

/// Tela de carregamento e, em seguida, o menu (como MainActivity → MenuActivity).
struct RaizView: View {
    @State private var carregado = false

    var body: some View {
        RaizResponsiva {
            ZStack {
                if carregado {
                    MenuView().transition(.opacity)
                } else {
                    CarregamentoView().transition(.opacity)
                }
            }
        }
        .task {
            try? await Task.sleep(for: .seconds(1.6))
            withAnimation(.easeInOut(duration: 0.35)) { carregado = true }
        }
    }
}
