import ComposeApp
import SwiftUI
import UIKit

/// Hosts the shared Compose Multiplatform UI from composeApp.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea() // Compose draws edge to edge and handles the safe areas itself.
            .preferredColorScheme(.dark)
    }
}
