import RedBlocks
import SwiftUI

/** The iPhone app itself. It opens one window and hands it to the shared Kotlin game. */
@main
struct RedBlocksApp: App {
    var body: some Scene {
        WindowGroup {
            GameView().ignoresSafeArea()
        }
    }
}

/** The bridge between SwiftUI, Apple's way to build screens, and the screen that Kotlin provides. */
private struct GameView: UIViewControllerRepresentable {
    /** Called once: creates the shared screen. */
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    /** Nothing to do: the game redraws itself. */
    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
