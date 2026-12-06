package eu.kanade.tachiyomi.data.coil

import android.graphics.Bitmap
import coil3.size.Size
import coil3.size.pxOrElse
import coil3.transform.Transformation
import kotlin.math.abs
import kotlin.math.roundToInt

private const val DEFAULT_TARGET_WIDTH_PX = 76
private const val DEFAULT_TARGET_HEIGHT_PX = 108
private const val DEFAULT_TARGET_ASPECT = DEFAULT_TARGET_WIDTH_PX.toFloat() / DEFAULT_TARGET_HEIGHT_PX.toFloat()
private const val MIN_TARGET_ASPECT = 0.4f
private const val MAX_TARGET_ASPECT = 1.5f
private const val TALL_STRIP_MIN_ASPECT = 1.85f
private const val SAMPLE_GRID_WIDTH = 24
private const val SAMPLE_GRID_HEIGHT = 96
private const val GRADIENT_NOISE_FLOOR = 10f
private const val GRADIENT_SAMPLE_CAP = 75f
private const val UPPER_THIRD_CENTER = 0.34f
private const val UPPER_THIRD_BIAS_WEIGHT = 0.14f

internal fun computeWindowHeight(srcWidth: Int, srcHeight: Int, targetAspect: Float): Int {
    if (srcWidth <= 0 || srcHeight <= 0 || !targetAspect.isFinite() || targetAspect <= 0f) {
        return srcHeight.coerceAtLeast(1)
    }
    return (srcWidth / targetAspect).roundToInt().coerceIn(1, srcHeight)
}

internal fun shouldApplyFocalCrop(srcWidth: Int, srcHeight: Int, targetAspect: Float): Boolean {
    return srcWidth > 0 &&
        srcHeight > 0 &&
        (srcHeight.toFloat() / srcWidth.toFloat()) >= TALL_STRIP_MIN_ASPECT &&
        srcHeight > computeWindowHeight(srcWidth, srcHeight, targetAspect)
}

internal fun selectFocalWindowTop(
    pixels: IntArray,
    gridW: Int,
    gridH: Int,
    srcHeight: Int,
    windowHeight: Int,
): Int {
    if (
        gridW < 2 ||
        gridH < 2 ||
        srcHeight <= 0 ||
        windowHeight <= 0 ||
        windowHeight >= srcHeight ||
        pixels.size.toLong() < gridW.toLong() * gridH.toLong()
    ) {
        return 0
    }

    val lumas = FloatArray(gridW * gridH) { i -> pixelLuma(pixels[i]) }
    val rowEnergy = FloatArray(gridH)

    for (y in 0 until gridH) {
        val row = y * gridW
        var energy = 0f
        for (x in 0 until gridW - 1) {
            val diff = abs(lumas[row + x + 1] - lumas[row + x])
            if (diff > GRADIENT_NOISE_FLOOR) {
                energy += diff.coerceAtMost(GRADIENT_SAMPLE_CAP)
            }
        }
        if (y + 1 < gridH) {
            val nextRow = (y + 1) * gridW
            for (x in 0 until gridW) {
                val diff = abs(lumas[nextRow + x] - lumas[row + x])
                if (diff > GRADIENT_NOISE_FLOOR) {
                    energy += diff.coerceAtMost(GRADIENT_SAMPLE_CAP)
                }
            }
        }
        rowEnergy[y] = energy
    }

    val prefix = FloatArray(gridH + 1)
    for (y in 0 until gridH) {
        prefix[y + 1] = prefix[y] + rowEnergy[y]
    }

    val bandRows = ((windowHeight.toFloat() / srcHeight) * gridH).roundToInt().coerceIn(1, gridH)
    var bestGridTop = 0
    var bestScore = -1f

    for (top in 0..(gridH - bandRows)) {
        val windowScore = prefix[top + bandRows] - prefix[top]
        val midNorm = (top + bandRows * 0.5f) / gridH
        val upperThirdBias = 1f + UPPER_THIRD_BIAS_WEIGHT * (1f - abs(midNorm - UPPER_THIRD_CENTER))
        val weightedScore = windowScore * upperThirdBias
        if (weightedScore > bestScore) {
            bestScore = weightedScore
            bestGridTop = top
        }
    }

    val maxCropTop = (srcHeight - windowHeight).coerceAtLeast(0)
    return (bestGridTop.toFloat() / gridH * srcHeight).roundToInt().coerceIn(0, maxCropTop)
}

private fun pixelLuma(argb: Int): Float {
    val r = (argb ushr 16) and 0xFF
    val g = (argb ushr 8) and 0xFF
    val b = argb and 0xFF
    return 0.299f * r + 0.587f * g + 0.114f * b
}

class VerticalFocalWindowTransformation : Transformation() {

    override val cacheKey: String = "eu.kanade.tachiyomi.data.coil.VerticalFocalWindowTransformation:v1"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val dstW = size.width.pxOrElse { DEFAULT_TARGET_WIDTH_PX }
        val dstH = size.height.pxOrElse { DEFAULT_TARGET_HEIGHT_PX }
        val targetAspect = if (dstW <= 0 || dstH <= 0) {
            DEFAULT_TARGET_ASPECT
        } else {
            (dstW.toFloat() / dstH.toFloat()).coerceIn(MIN_TARGET_ASPECT, MAX_TARGET_ASPECT)
        }

        if (!shouldApplyFocalCrop(input.width, input.height, targetAspect)) {
            return input
        }

        val scaled = Bitmap.createScaledBitmap(input, SAMPLE_GRID_WIDTH, SAMPLE_GRID_HEIGHT, true)
        val pixels = IntArray(SAMPLE_GRID_WIDTH * SAMPLE_GRID_HEIGHT)
        try {
            scaled.getPixels(pixels, 0, SAMPLE_GRID_WIDTH, 0, 0, SAMPLE_GRID_WIDTH, SAMPLE_GRID_HEIGHT)
        } finally {
            if (scaled !== input) {
                scaled.recycle()
            }
        }

        val windowHeight = computeWindowHeight(input.width, input.height, targetAspect)
        val cropTop = selectFocalWindowTop(
            pixels = pixels,
            gridW = SAMPLE_GRID_WIDTH,
            gridH = SAMPLE_GRID_HEIGHT,
            srcHeight = input.height,
            windowHeight = windowHeight,
        )
        return Bitmap.createBitmap(input, 0, cropTop, input.width, windowHeight)
    }

    override fun equals(other: Any?): Boolean = other is VerticalFocalWindowTransformation

    override fun hashCode(): Int = javaClass.hashCode()
}
