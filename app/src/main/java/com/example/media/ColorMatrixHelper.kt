package com.example.media

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.example.model.ColorGrade

object ColorMatrixHelper {

    fun toComposeColorFilter(grade: ColorGrade): ColorFilter? {
        if (grade.isNeutral) return null

        val preset = grade.preset
        val sat = grade.effectiveSaturation
        val contrast = 1f + grade.effectiveContrast
        val brightness = grade.effectiveBrightness * 140f

        // Start with saturation matrix
        val satMatrix = ColorMatrix().apply { setToSaturation(sat) }
        val satVals = satMatrix.values

        // Apply per-channel tint gains + contrast + brightness
        val rScale = preset.redGain * contrast
        val gScale = preset.greenGain * contrast
        val bScale = preset.blueGain * contrast
        val offset = (128f * (1f - contrast)) + brightness

        val out = FloatArray(20)
        // Row 0 (R)
        out[0] = satVals[0] * rScale
        out[1] = satVals[1] * rScale
        out[2] = satVals[2] * rScale
        out[3] = 0f
        out[4] = offset
        // Row 1 (G)
        out[5] = satVals[5] * gScale
        out[6] = satVals[6] * gScale
        out[7] = satVals[7] * gScale
        out[8] = 0f
        out[9] = offset
        // Row 2 (B)
        out[10] = satVals[10] * bScale
        out[11] = satVals[11] * bScale
        out[12] = satVals[12] * bScale
        out[13] = 0f
        out[14] = offset
        // Row 3 (A)
        out[15] = 0f
        out[16] = 0f
        out[17] = 0f
        out[18] = 1f
        out[19] = 0f

        return ColorFilter.colorMatrix(ColorMatrix(out))
    }

    /**
     * Converts ColorGrade into a 4x4 column-major matrix suitable for Media3 RgbMatrix.
     */
    fun toGlMatrix4x4(grade: ColorGrade): FloatArray {
        val preset = grade.preset
        val sat = grade.effectiveSaturation
        val contrast = 1f + grade.effectiveContrast
        val lumR = 0.2126f
        val lumG = 0.7152f
        val lumB = 0.0722f
        val invSat = 1f - sat

        val r00 = (invSat * lumR + sat) * preset.redGain * contrast
        val r01 = (invSat * lumG) * preset.redGain * contrast
        val r02 = (invSat * lumB) * preset.redGain * contrast

        val g10 = (invSat * lumR) * preset.greenGain * contrast
        val g11 = (invSat * lumG + sat) * preset.greenGain * contrast
        val g12 = (invSat * lumB) * preset.greenGain * contrast

        val b20 = (invSat * lumR) * preset.blueGain * contrast
        val b21 = (invSat * lumG) * preset.blueGain * contrast
        val b22 = (invSat * lumB + sat) * preset.blueGain * contrast

        // OpenGL column-major 4x4 matrix
        return floatArrayOf(
            r00, g10, b20, 0f,
            r01, g11, b21, 0f,
            r02, g12, b22, 0f,
            0f, 0f, 0f, 1f,
        )
    }
}
