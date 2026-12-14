package jp.pinolab.hitokoma.core.video

import platform.AVFoundation.*
import platform.AVKit.*
import platform.CoreGraphics.*
import platform.CoreMedia.*
import platform.Foundation.*
import platform.UIKit.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.UIKitViewController
import jp.pinolab.hitokoma.core.file.IosPaths
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents

@Composable
actual fun VideoPlayer(path: String, modifier: Modifier) {
    val player = remember(path) { AVPlayer.playerWithURL(NSURL.fileURLWithPath(IosPaths.resolve(path))) }

    // 再生が終わったら先頭に戻してループ再生する
    DisposableEffect(player) {
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = player.currentItem,
            queue = NSOperationQueue.mainQueue
        ) {
            player.seekToTime(CMTimeMake(0, 1))
            player.play()
        }
        player.play()
        onDispose {
            NSNotificationCenter.defaultCenter.removeObserver(observer)
            player.pause()
        }
    }

    UIKitViewController(
        factory = {
            AVPlayerViewController().apply {
                this.player = player
                showsPlaybackControls = false
                videoGravity = AVLayerVideoGravityResizeAspect
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberVideoSharer(): (path: String) -> Unit = remember {
    { path ->
        val presenter = topViewController()
        if (presenter != null) {
            val url = NSURL.fileURLWithPath(IosPaths.resolve(path))
            val controller = UIActivityViewController(activityItems = listOf(url), applicationActivities = null)
            // iPad ではポップオーバーとして表示する必要がある（指定しないとクラッシュする）
            controller.popoverPresentationController?.apply {
                sourceView = presenter.view
                val (width, height) = presenter.view.bounds.useContents { size.width to size.height }
                sourceRect = CGRectMake(width / 2.0, height / 2.0, 0.0, 0.0)
            }
            presenter.presentViewController(controller, animated = true, completion = null)
        }
    }
}

@Composable
actual fun FullScreenDialogEffect() {
    // iOS の Dialog は最初から画面全体に配置されるため、Android のようなウィンドウ調整は不要
}

/**
 * 現在最前面に表示されている ViewController
 */
private fun topViewController(): UIViewController? {
    val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    var top = (scene?.windows?.firstOrNull() as? UIWindow)?.rootViewController ?: return null
    while (true) {
        top = top.presentedViewController ?: break
    }
    return top
}
