package app.querr.lumix.desktop.core

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.client.j2se.BufferedImageLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import java.awt.GraphicsEnvironment
import java.awt.Image
import java.awt.Rectangle
import java.awt.Robot
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

object DesktopQrCode {

    fun generateQrBitmap(content: String, sizePx: Int = 512): ImageBitmap? = runCatching {
        if (content.isBlank()) return@runCatching null
        val hints = mapOf(
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val image = BufferedImage(sizePx, sizePx, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                image.setRGB(x, y, if (matrix.get(x, y)) 0xFF110E1B.toInt() else 0xFFFFFFFF.toInt())
            }
        }
        image.toComposeImageBitmap()
    }.getOrNull()

    fun decodeFromBufferedImage(image: BufferedImage): String? = runCatching {
        val source = BufferedImageLuminanceSource(image)
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.CHARACTER_SET to "UTF-8",
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        )
        MultiFormatReader().decode(bitmap, hints).text?.trim()?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun decodeFromFile(file: File): String? = runCatching {
        val img = ImageIO.read(file) ?: return@runCatching null
        decodeFromBufferedImage(img)
    }.getOrNull()

    fun decodeFromClipboard(): String? = runCatching {
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        if (clipboard.isDataFlavorAvailable(DataFlavor.imageFlavor)) {
            val awtImage = clipboard.getData(DataFlavor.imageFlavor) as? Image ?: return@runCatching null
            val buffered = toBufferedImage(awtImage)
            return@runCatching decodeFromBufferedImage(buffered)
        }
        null
    }.getOrNull()

    fun decodeFromScreen(): String? = runCatching {
        val ge = GraphicsEnvironment.getLocalGraphicsEnvironment()
        val robot = Robot()
        for (device in ge.screenDevices) {
            val bounds: Rectangle = device.defaultConfiguration.bounds
            val capture = robot.createScreenCapture(bounds)
            val decoded = decodeFromBufferedImage(capture)
            if (decoded != null) return@runCatching decoded
        }
        null
    }.getOrNull()

    private fun toBufferedImage(img: Image): BufferedImage {
        if (img is BufferedImage) return img
        val w = img.getWidth(null).coerceAtLeast(1)
        val h = img.getHeight(null).coerceAtLeast(1)
        val b = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        val g = b.createGraphics()
        g.drawImage(img, 0, 0, null)
        g.dispose()
        return b
    }
}
