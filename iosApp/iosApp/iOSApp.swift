import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // Koin com o simulador de maquininha (módulo :di, exportado no framework Shared).
        KoinIosKt.startPosKoinIos()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
