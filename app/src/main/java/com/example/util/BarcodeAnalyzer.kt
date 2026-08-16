package com.example.util

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.nio.ByteBuffer
import java.util.EnumMap

class BarcodeAnalyzer(
    private val onBarcodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val reader = MultiFormatReader().apply {
        val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
            put(DecodeHintType.TRY_HARDER, true)
            put(DecodeHintType.CHARACTER_SET, "UTF-8")
        }
        setHints(hints)
    }

    private var lastScannedCode = ""
    private var lastScannedTimestamp = 0L

    override fun analyze(image: ImageProxy) {
        val currentTimestamp = System.currentTimeMillis()

        // Extract Y luminance plane from camera frame
        val plane = image.planes.firstOrNull()
        if (plane == null) {
            image.close()
            return
        }

        try {
            val buffer: ByteBuffer = plane.buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)

            val width = image.width
            val height = image.height

            val source = PlanarYUVLuminanceSource(
                bytes,
                width,
                height,
                0,
                0,
                width,
                height,
                false
            )
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))

            val result = reader.decodeWithState(binaryBitmap)
            val rawText = result.text?.trim().orEmpty()

            if (rawText.isNotBlank()) {
                // Debounce duplicate scans within 1.5 seconds
                if (rawText != lastScannedCode || (currentTimestamp - lastScannedTimestamp) > 1500L) {
                    lastScannedCode = rawText
                    lastScannedTimestamp = currentTimestamp
                    onBarcodeDetected(rawText)
                }
            }
        } catch (e: Exception) {
            // Decoding failed for current frame (common when no barcode in view), continue to next frame
        } finally {
            reader.reset()
            image.close()
        }
    }
}
