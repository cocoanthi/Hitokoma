package jp.pinolab.hitokoma.core.image

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import jp.pinolab.hitokoma.core.file.IosPaths
import jp.pinolab.hitokoma.core.file.toByteArray
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation

@OptIn(ExperimentalForeignApi::class)
actual suspend fun loadThumbnail(path: String, maxSize: Int): ImageBitmap? = withContext(Dispatchers.Default) {
    val image = UIImage.imageWithContentsOfFile(IosPaths.resolve(path)) ?: return@withContext null
    val (width, height) = image.size.useContents { width to height }
    if (width <= 0.0 || height <= 0.0) return@withContext null

    // 長辺が maxSize になるよう縮小する（拡大はしない）。向き（EXIF）は drawInRect が反映する
    val scale = minOf(1.0, maxSize / maxOf(width, height))
    val targetWidth = width * scale
    val targetHeight = height * scale

    val format = UIGraphicsImageRendererFormat.preferredFormat().apply { this.scale = 1.0 }
    val renderer = UIGraphicsImageRenderer(size = CGSizeMake(targetWidth, targetHeight), format = format)
    val resized = renderer.imageWithActions {
        image.drawInRect(CGRectMake(0.0, 0.0, targetWidth, targetHeight))
    }

    val data = UIImageJPEGRepresentation(resized, 0.9) ?: return@withContext null
    Image.makeFromEncoded(data.toByteArray()).toComposeImageBitmap()
}
