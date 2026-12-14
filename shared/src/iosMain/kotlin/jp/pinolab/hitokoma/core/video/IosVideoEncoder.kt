package jp.pinolab.hitokoma.core.video

import platform.AVFoundation.*
import platform.CoreFoundation.*
import platform.CoreGraphics.*
import platform.CoreMedia.*
import platform.CoreVideo.*
import platform.Foundation.*
import platform.UIKit.*
import jp.pinolab.hitokoma.core.file.IosPaths
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.useContents
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * 各スライドを 1080x1920 の画像に描き出し、AVAssetWriter で MP4（H.264）に書き出す
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosVideoEncoder : VideoEncoder {

    override suspend fun encode(title: String, slides: List<VideoSlide>, outputPath: String) =
        withContext(Dispatchers.Default) {
            // 書き出し途中のファイルを「生成済み」と判定しないよう、完成してからリネームする
            val tempPath = "$outputPath.tmp"
            val fileManager = NSFileManager.defaultManager
            fileManager.removeItemAtPath(tempPath, null)

            val writer = createWriter(tempPath)
            try {
                val input = AVAssetWriterInput.assetWriterInputWithMediaType(
                    AVMediaTypeVideo!!,
                    mapOf<Any?, Any?>(
                        AVVideoCodecKey to AVVideoCodecTypeH264,
                        AVVideoWidthKey to WIDTH,
                        AVVideoHeightKey to HEIGHT
                    )
                )
                input.expectsMediaDataInRealTime = false
                val adaptor = AVAssetWriterInputPixelBufferAdaptor.assetWriterInputPixelBufferAdaptorWithAssetWriterInput(input, null)
                check(writer.canAddInput(input)) { "動画の書き出し設定を追加できませんでした" }
                writer.addInput(input)
                check(writer.startWriting()) { "動画の書き出しを開始できませんでした: ${writer.error?.localizedDescription}" }
                writer.startSessionAtSourceTime(CMTimeMake(0, FRAME_RATE))

                var frameIndex = 0L
                val frames = listOf<() -> UIImage>({ renderTitle(title) }) + slides.map { slide -> { renderSlide(slide) } }
                for (render in frames) {
                    autoreleasepool {
                        val buffer = createPixelBuffer()
                        try {
                            draw(render(), buffer)
                            // 同じ画像を SLIDE_DURATION 秒ぶん並べる
                            repeat(FRAMES_PER_SLIDE) {
                                appendFrame(input, adaptor, buffer, frameIndex++, writer)
                            }
                        } finally {
                            CFRelease(buffer)
                        }
                    }
                }

                input.markAsFinished()
                writer.endSessionAtSourceTime(CMTimeMake(frameIndex, FRAME_RATE))
                finish(writer)
                check(writer.status == AVAssetWriterStatusCompleted) {
                    "動画の書き出しに失敗しました: ${writer.error?.localizedDescription}"
                }

                fileManager.removeItemAtPath(outputPath, null)
                check(fileManager.moveItemAtPath(tempPath, outputPath, null)) {
                    "動画ファイルを保存できませんでした: $outputPath"
                }
            } catch (e: Throwable) {
                writer.cancelWriting()
                throw e
            } finally {
                fileManager.removeItemAtPath(tempPath, null)
            }
        }

    private fun createWriter(path: String): AVAssetWriter = memScoped {
        val errorRef = alloc<ObjCObjectVar<NSError?>>()
        AVAssetWriter.assetWriterWithURL(NSURL.fileURLWithPath(path), AVFileTypeMPEG4!!, errorRef.ptr)
            ?: error("動画の書き出しを準備できませんでした: ${errorRef.value?.localizedDescription}")
    }

    /**
     * エンコーダが受け取れる状態になるまで待ってから1フレーム追加する
     */
    private suspend fun appendFrame(
        input: AVAssetWriterInput,
        adaptor: AVAssetWriterInputPixelBufferAdaptor,
        buffer: CVPixelBufferRef,
        frameIndex: Long,
        writer: AVAssetWriter
    ) {
        while (!input.readyForMoreMediaData) delay(10)
        check(adaptor.appendPixelBuffer(buffer, CMTimeMake(frameIndex, FRAME_RATE))) {
            "動画のフレームを追加できませんでした: ${writer.error?.localizedDescription}"
        }
    }

    private suspend fun finish(writer: AVAssetWriter) = suspendCancellableCoroutine { continuation ->
        writer.finishWritingWithCompletionHandler { continuation.resume(Unit) }
    }

    private fun createPixelBuffer(): CVPixelBufferRef = memScoped {
        val out = alloc<CVPixelBufferRefVar>()
        val status = CVPixelBufferCreate(null, WIDTH.toULong(), HEIGHT.toULong(), kCVPixelFormatType_32BGRA, null, out.ptr)
        check(status == kCVReturnSuccess) { "動画のフレームを確保できませんでした" }
        checkNotNull(out.value)
    }

    /**
     * 画像をピクセルバッファへ描き込む
     */
    private fun draw(image: UIImage, buffer: CVPixelBufferRef) {
        CVPixelBufferLockBaseAddress(buffer, 0u)
        try {
            val colorSpace = CGColorSpaceCreateDeviceRGB()
            val context = CGBitmapContextCreate(
                CVPixelBufferGetBaseAddress(buffer),
                WIDTH.toULong(),
                HEIGHT.toULong(),
                8u,
                CVPixelBufferGetBytesPerRow(buffer),
                colorSpace,
                CGImageAlphaInfo.kCGImageAlphaNoneSkipFirst.value or kCGBitmapByteOrder32Little
            )
            CGContextDrawImage(context, CGRectMake(0.0, 0.0, WIDTH.toDouble(), HEIGHT.toDouble()), image.CGImage)
            CGContextRelease(context)
            CGColorSpaceRelease(colorSpace)
        } finally {
            CVPixelBufferUnlockBaseAddress(buffer, 0u)
        }
    }

    private fun newRenderer(): UIGraphicsImageRenderer {
        val format = UIGraphicsImageRendererFormat.preferredFormat().apply { scale = 1.0 }
        return UIGraphicsImageRenderer(size = CGSizeMake(WIDTH.toDouble(), HEIGHT.toDouble()), format = format)
    }

    /**
     * 冒頭のタイトル画面（例: 「2026年9月」）
     */
    private fun renderTitle(title: String): UIImage = newRenderer().imageWithActions {
        BACKGROUND_COLOR.setFill()
        UIRectFill(CGRectMake(0.0, 0.0, WIDTH.toDouble(), HEIGHT.toDouble()))

        val centered = NSMutableParagraphStyle().apply { alignment = NSTextAlignmentCenter }
        val titleFont = UIFont.boldSystemFontOfSize(120.0)
        val subtitleFont = UIFont.systemFontOfSize(52.0)
        val centerY = HEIGHT / 2.0

        NSString.create(string = title).drawInRect(
            CGRectMake(0.0, centerY - titleFont.lineHeight, WIDTH.toDouble(), titleFont.lineHeight),
            withAttributes = mapOf<Any?, Any?>(
                NSFontAttributeName to titleFont,
                NSForegroundColorAttributeName to UIColor.whiteColor,
                NSParagraphStyleAttributeName to centered
            )
        )
        NSString.create(string = "今日の一枚をふりかえり").drawInRect(
            CGRectMake(0.0, centerY + 30.0, WIDTH.toDouble(), subtitleFont.lineHeight),
            withAttributes = mapOf<Any?, Any?>(
                NSFontAttributeName to subtitleFont,
                NSForegroundColorAttributeName to UIColor.whiteColor.colorWithAlphaComponent(0.78),
                NSParagraphStyleAttributeName to centered
            )
        )
    }

    /**
     * 写真を画面いっぱいに敷き、下部に日付とコメントを重ねたスライド
     */
    private fun renderSlide(slide: VideoSlide): UIImage = newRenderer().imageWithActions {
        val canvasWidth = WIDTH.toDouble()
        val canvasHeight = HEIGHT.toDouble()

        BACKGROUND_COLOR.setFill()
        UIRectFill(CGRectMake(0.0, 0.0, canvasWidth, canvasHeight))

        // 写真（読み込めない場合は背景色のまま文字だけ表示する）。縦横比を保って画面いっぱいに拡大し、はみ出しは中央で切り落とす
        UIImage.imageWithContentsOfFile(IosPaths.resolve(slide.imagePath))?.let { photo ->
            val (photoWidth, photoHeight) = photo.size.useContents { this.width to this.height }
            if (photoWidth > 0.0 && photoHeight > 0.0) {
                val scale = maxOf(canvasWidth / photoWidth, canvasHeight / photoHeight)
                photo.drawInRect(
                    CGRectMake(
                        (canvasWidth - photoWidth * scale) / 2.0,
                        (canvasHeight - photoHeight * scale) / 2.0,
                        photoWidth * scale,
                        photoHeight * scale
                    )
                )
            }
        }

        // 文字を読みやすくするため、下半分に黒のグラデーションを敷く（細い帯を重ねて表現）
        val gradientTop = canvasHeight * 0.5
        val bands = GRADIENT_BANDS
        val bandHeight = (canvasHeight - gradientTop) / bands
        for (i in 0 until bands) {
            UIColor.colorWithRed(0.0, 0.0, 0.0, (200.0 / 255.0) * (i + 1) / bands).setFill()
            UIRectFill(CGRectMake(0.0, gradientTop + bandHeight * i, canvasWidth, bandHeight + 1.0))
        }

        // 下から順に積む: コメント → 日付
        val textWidth = canvasWidth - TEXT_HORIZONTAL_PADDING * 2
        var bottom = canvasHeight - TEXT_BOTTOM_PADDING

        if (slide.comment.isNotBlank()) {
            val font = UIFont.systemFontOfSize(48.0)
            val attributes = mapOf<Any?, Any?>(
                NSFontAttributeName to font,
                NSForegroundColorAttributeName to UIColor.whiteColor
            )
            val options = NSStringDrawingUsesLineFragmentOrigin or NSStringDrawingTruncatesLastVisibleLine
            val comment = NSString.create(string = slide.comment)
            val measured = comment.boundingRectWithSize(
                CGSizeMake(textWidth, font.lineHeight * COMMENT_MAX_LINES),
                options,
                attributes,
                null
            ).useContents { this.size.height }
            bottom -= measured
            comment.drawWithRect(
                CGRectMake(TEXT_HORIZONTAL_PADDING, bottom, textWidth, measured),
                options,
                attributes,
                null
            )
            bottom -= 24.0
        }

        val dateFont = UIFont.boldSystemFontOfSize(64.0)
        NSString.create(string = slide.dateLabel).drawInRect(
            CGRectMake(TEXT_HORIZONTAL_PADDING, bottom - dateFont.lineHeight, textWidth, dateFont.lineHeight),
            withAttributes = mapOf<Any?, Any?>(
                NSFontAttributeName to dateFont,
                NSForegroundColorAttributeName to UIColor.whiteColor
            )
        )
    }

    private companion object {
        // ストーリー向けの縦型 9:16
        const val WIDTH = 1080
        const val HEIGHT = 1920
        const val FRAME_RATE = 15
        const val SLIDE_DURATION_SECONDS = 2
        const val FRAMES_PER_SLIDE = FRAME_RATE * SLIDE_DURATION_SECONDS

        const val TEXT_HORIZONTAL_PADDING = 80.0
        const val TEXT_BOTTOM_PADDING = 220.0 // SNS のストーリー UI と重ならないよう下端から離す
        const val COMMENT_MAX_LINES = 6.0
        const val GRADIENT_BANDS = 120

        val BACKGROUND_COLOR = UIColor.colorWithRed(28.0 / 255.0, 27.0 / 255.0, 31.0 / 255.0, 1.0)
    }
}
