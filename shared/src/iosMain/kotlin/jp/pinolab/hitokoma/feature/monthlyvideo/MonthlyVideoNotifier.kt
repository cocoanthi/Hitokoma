package jp.pinolab.hitokoma.feature.monthlyvideo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate
import platform.Foundation.NSObject
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol

/**
 * 「9月のストーリーができました」のローカル通知。通知をタップして起動したときは、再生する動画の月を [openVideoMonth] に流す
 */
object MonthlyVideoNotifier {

    // 通知の userInfo に入れる、再生する動画の月（"2026-09-01"）
    private const val KEY_VIDEO_MONTH = "videoMonth"

    private val _openVideoMonth = MutableStateFlow<LocalDate?>(null)

    /**
     * 通知から起動したときに再生する動画の月。処理したら [consumeOpenVideoMonth] で消す
     */
    val openVideoMonth: StateFlow<LocalDate?> = _openVideoMonth.asStateFlow()

    fun consumeOpenVideoMonth() {
        _openVideoMonth.value = null
    }

    // UNUserNotificationCenter は delegate を弱参照で持つため、ここで保持し続ける
    private val delegate = NotificationDelegate()

    /**
     * アプリ起動時に一度だけ呼ぶ。通知の受け取り先を設定し、通知の許可を求める
     */
    fun setup() {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.delegate = delegate
        // 許可されなくても動画の生成・再生はできるため、結果は使わない
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { _, _ -> }
    }

    /**
     * 通知する（許可されていなければ OS 側で表示されない）
     */
    fun notify(month: LocalDate) {
        val content = UNMutableNotificationContent().apply {
            title = "${month.monthNumber}月のストーリーができました"
            body = "先月の「今日の一枚」を動画でふりかえりましょう"
            sound = UNNotificationSound.defaultSound
            userInfo = mapOf<Any?, Any?>(KEY_VIDEO_MONTH to month.toString())
        }
        // 月ごとに別の通知にする。trigger = null は即時表示
        val request = UNNotificationRequest.requestWithIdentifier(
            "monthly_video_${month.year * 100 + month.monthNumber}",
            content,
            null
        )
        UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(request, null)
    }

    private class NotificationDelegate : NSObject(), UNUserNotificationCenterDelegateProtocol {

        // アプリを開いている間も通知を表示する
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            willPresentNotification: UNNotification,
            withCompletionHandler: (UNNotificationPresentationOptions) -> Unit
        ) {
            withCompletionHandler(UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionSound)
        }

        // 通知をタップしたとき
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            didReceiveNotificationResponse: UNNotificationResponse,
            withCompletionHandler: () -> Unit
        ) {
            val month = didReceiveNotificationResponse.notification.request.content.userInfo[KEY_VIDEO_MONTH] as? String
            if (month != null) _openVideoMonth.value = LocalDate.parse(month)
            withCompletionHandler()
        }
    }
}
