package jp.pinolab.hitokoma.core.file

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithBytes
import platform.posix.memcpy

/**
 * iOS のアプリ専用ストレージ（Application Support）の場所を扱う。
 * iOS はアプリの更新でコンテナの絶対パスが変わることがあるため、DB に保存された古い絶対パスは [resolve] で現在の場所へ読み替える
 */
@OptIn(ExperimentalForeignApi::class)
internal object IosPaths {
    const val PHOTOS = "photos"
    const val VIDEOS = "videos"

    val baseDirectory: String by lazy {
        val url = NSFileManager.defaultManager.URLForDirectory(
            NSApplicationSupportDirectory, NSUserDomainMask, null, true, null
        )
        requireNotNull(url?.path) { "アプリ専用ストレージの場所を取得できませんでした" }
    }

    /**
     * baseDirectory 配下のサブディレクトリを（なければ作成して）返す
     */
    fun subdirectory(name: String): String {
        val directory = "$baseDirectory/$name"
        NSFileManager.defaultManager.createDirectoryAtPath(directory, true, null, null)
        return directory
    }

    /**
     * 保存時のパスにファイルがなければ、"/photos/" や "/videos/" 以降を現在の baseDirectory に付け替える
     */
    fun resolve(path: String): String {
        if (NSFileManager.defaultManager.fileExistsAtPath(path)) return path
        for (name in listOf(PHOTOS, VIDEOS)) {
            val index = path.lastIndexOf("/$name/")
            if (index >= 0) return baseDirectory + path.substring(index)
        }
        return path
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun ByteArray.toNSData(): NSData {
    if (isEmpty()) return NSData()
    return usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }
}

@OptIn(ExperimentalForeignApi::class)
internal fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    if (size == 0) return ByteArray(0)
    val result = ByteArray(size)
    result.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return result
}
