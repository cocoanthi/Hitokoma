import SwiftUI
import shared

/// 共有の Compose UI（Kotlin の MainViewController）を SwiftUI に載せる
struct ComposeView: UIViewControllerRepresentable {
	func makeUIViewController(context: Context) -> UIViewController {
		MainViewControllerKt.MainViewController()
	}

	func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
	var body: some View {
		ComposeView()
			.ignoresSafeArea(.keyboard) // キーボードの回避は Compose 側で行う
	}
}
