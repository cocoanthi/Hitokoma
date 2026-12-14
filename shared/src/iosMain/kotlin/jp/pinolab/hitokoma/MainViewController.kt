package jp.pinolab.hitokoma

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.ComposeUIViewController
import jp.pinolab.hitokoma.di.initKoin
import jp.pinolab.hitokoma.feature.monthlyvideo.MonthlyVideoNotifier
import jp.pinolab.hitokoma.feature.monthlyvideo.MonthlyVideoScheduler
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

private var started = false

/**
 * アプリ起動時に一度だけ呼ぶ（Swift の iOSApp.init から）。
 * Koin の起動と、月初のストーリー動画の自動生成（バックグラウンド実行・通知）の準備を行う
 */
fun startApp() {
    if (started) return
    started = true
    initKoin()
    MonthlyVideoNotifier.setup()
    MonthlyVideoScheduler.register()
}

/**
 * アプリがフォアグラウンドになったとき（Swift の scenePhase が active になったとき）に呼ぶ
 */
fun onAppForeground() {
    MonthlyVideoScheduler.onForeground()
}

@OptIn(ExperimentalNativeApi::class)
fun MainViewController(): UIViewController = ComposeUIViewController {
    val openVideoMonth by MonthlyVideoNotifier.openVideoMonth.collectAsState()
    App(
        openVideoMonth = openVideoMonth,
        onVideoMonthOpened = MonthlyVideoNotifier::consumeOpenVideoMonth,
        debugMode = Platform.isDebugBinary
    )
}
