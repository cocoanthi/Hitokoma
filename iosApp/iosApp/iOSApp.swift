import SwiftUI
import shared

@main
struct iOSApp: App {
	@Environment(\.scenePhase) private var scenePhase

	init() {
		// Koin の起動と、月のストーリー動画の自動生成の準備（起動処理が終わる前に行う必要がある）
		MainViewControllerKt.startApp()
	}

	var body: some Scene {
		WindowGroup {
			ContentView()
				.ignoresSafeArea(.all)
		}
		.onChange(of: scenePhase) { phase in
			if phase == .active {
				MainViewControllerKt.onAppForeground()
			}
		}
	}
}
