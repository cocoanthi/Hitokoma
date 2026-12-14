package jp.pinolab.hitokoma.feature.monthlyvideo

import jp.pinolab.hitokoma.feature.monthlyvideo.domain.GenerateMonthlyVideoUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.koin.mp.KoinPlatform
import platform.BackgroundTasks.BGProcessingTask
import platform.BackgroundTasks.BGProcessingTaskRequest
import platform.BackgroundTasks.BGTask
import platform.BackgroundTasks.BGTaskScheduler
import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSinceNow

/**
 * 先月のストーリー動画がなければ生成して通知する。
 * iOS のバックグラウンド実行は実行時刻が保証されないため、アプリがフォアグラウンドになるたびにも確認する（生成済みなら何もしない）
 */
object MonthlyVideoScheduler {

    // Info.plist の BGTaskSchedulerPermittedIdentifiers と一致させる
    private const val TASK_IDENTIFIER = "jp.pinolab.hitokoma.monthlyvideo"
    private const val ONE_DAY_SECONDS = 24 * 60 * 60.0

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // バックグラウンド実行とフォアグラウンド確認が重なっても、同じ月の動画を二重に作らない
    private val mutex = Mutex()

    /**
     * アプリの起動処理が終わる前に一度だけ呼ぶ（BGTaskScheduler の仕様）
     */
    fun register() {
        BGTaskScheduler.sharedScheduler.registerForTaskWithIdentifier(TASK_IDENTIFIER, null) { task ->
            if (task != null) handle(task)
        }
    }

    /**
     * 次回のバックグラウンド実行を予約する
     */
    fun schedule() {
        val request = BGProcessingTaskRequest(identifier = TASK_IDENTIFIER).apply {
            requiresNetworkConnectivity = false
            requiresExternalPower = false
            earliestBeginDate = NSDate.dateWithTimeIntervalSinceNow(ONE_DAY_SECONDS)
        }
        // シミュレータなど実行できない環境では失敗するが、アプリの動作には影響しないため無視する
        BGTaskScheduler.sharedScheduler.submitTaskRequest(request, null)
    }

    /**
     * アプリがフォアグラウンドになったとき
     */
    fun onForeground() {
        schedule()
        scope.launch { runCatching { generateIfNeeded() } }
    }

    private fun handle(task: BGTask) {
        schedule() // 次回分を予約しておく
        val job = scope.launch { generateIfNeeded() }
        job.invokeOnCompletion { cause -> task.setTaskCompletedWithSuccess(cause == null) }
        task.expirationHandler = { job.cancel() }
    }

    private suspend fun generateIfNeeded() = mutex.withLock {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val useCase = KoinPlatform.getKoin().get<GenerateMonthlyVideoUseCase>()
        useCase(today).getOrThrow()?.let { video -> MonthlyVideoNotifier.notify(video.month) }
    }
}
