package jp.pinolab.hitokoma.core.video

import jp.pinolab.hitokoma.core.file.IosPaths
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.datetime.LocalDate
import platform.Foundation.NSFileManager

/**
 * Application Support/videos/yyyy-MM.mp4 に月ごとの動画を保存する
 */
@OptIn(ExperimentalForeignApi::class)
class IosVideoStorage : VideoStorage {

    override fun videoPath(month: LocalDate): String =
        "${IosPaths.subdirectory(IosPaths.VIDEOS)}/${month.year}-${month.monthNumber.toString().padStart(2, '0')}.mp4"

    override fun existingMonths(): Set<LocalDate> {
        val names = NSFileManager.defaultManager
            .contentsOfDirectoryAtPath(IosPaths.subdirectory(IosPaths.VIDEOS), null)
            ?: return emptySet()
        return names
            .filterIsInstance<String>()
            .mapNotNull { name ->
                val match = FILE_NAME.matchEntire(name) ?: return@mapNotNull null
                val (year, month) = match.destructured
                LocalDate(year.toInt(), month.toInt(), 1)
            }
            .toSet()
    }

    private companion object {
        val FILE_NAME = Regex("""(\d{4})-(\d{2})\.mp4""")
    }
}
