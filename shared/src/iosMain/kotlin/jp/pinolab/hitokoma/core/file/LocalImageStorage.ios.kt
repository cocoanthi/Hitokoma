package jp.pinolab.hitokoma.core.file

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual class LocalImageStorage {
    actual suspend fun saveImage(bytes: ByteArray, fileName: String): String = withContext(Dispatchers.IO) {
        val path = "${IosPaths.subdirectory(IosPaths.PHOTOS)}/$fileName"
        check(bytes.toNSData().writeToFile(path, true)) { "画像を保存できませんでした: $path" }
        path // 例: .../Library/Application Support/photos/2026-08-01.jpg
    }

    actual suspend fun deleteImage(path: String) {
        withContext(Dispatchers.IO) {
            // 存在しない場合は失敗が返るだけで例外にはならない
            NSFileManager.defaultManager.removeItemAtPath(IosPaths.resolve(path), null)
        }
    }
}
