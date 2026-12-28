package io.github.andrianleah.lanternfish.core.testing

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader

/** What a phone reads in a picture of [pixels], [width] to a row: the text of the code drawn there. It throws where there is none. */
fun scan(pixels: IntArray, width: Int): String =
    QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(width, pixels.size / width, pixels)))).text
