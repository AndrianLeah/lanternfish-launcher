package io.github.andrianleah.lanternfish.designsystem.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * [text] for a phone to scan, on a white panel: dark on light, since not every phone reads the opposite, each module of
 * whole pixels. Until there is a text the panel is empty. [onShown] is said once, when the code is on the screen.
 */
@Composable
fun QrCode(text: String?, modifier: Modifier = Modifier, onShown: () -> Unit = {}) {
    val ink = LauncherTheme.neutral.inverseOnSurface
    val code by produceState<ImageBitmap?>(null, text) {
        value = text?.let { withContext(Dispatchers.Default) { encode(it, ink) } }
    }
    val shown by rememberUpdatedState(onShown)
    LaunchedEffect(code != null) {
        if (code == null) return@LaunchedEffect
        withFrameNanos { } // The next frame: the one with the code has been drawn.
        shown()
    }
    Spacer(
        modifier.size(QrCodeTokens.Size).background(QrCodeTokens.Panel, RoundedCornerShape(QrCodeTokens.Corner)).drawBehind {
            code?.let {
                val module = (size.width / (it.width + 2 * QrCodeTokens.QUIET)).toInt()
                val side = module * it.width
                val start = ((size.width - side) / 2).toInt()
                drawImage(it, dstOffset = IntOffset(start, start), dstSize = IntSize(side, side), filterQuality = FilterQuality.None)
            }
        },
    )
}

/**
 * The code, a pixel for each module. Nothing covers or wears a screen, so it corrects little and its modules are large;
 * compact, it mixes the ways a code has of writing, which makes one with many digits smaller by a third.
 */
private fun encode(text: String, ink: Color): ImageBitmap {
    val modules = Encoder.encode(text, ErrorCorrectionLevel.L, mapOf(EncodeHintType.QR_COMPACT to true)).matrix
    val pixels = IntArray(modules.width * modules.height) {
        (if (modules.get(it % modules.width, it / modules.width) == 1.toByte()) ink else Color.Transparent).toArgb()
    }
    return Bitmap.createBitmap(pixels, modules.width, modules.height, Bitmap.Config.ARGB_8888).asImageBitmap()
}
