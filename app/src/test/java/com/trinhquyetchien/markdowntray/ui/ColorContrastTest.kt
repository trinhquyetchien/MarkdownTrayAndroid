package com.trinhquyetchien.markdowntray.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.trinhquyetchien.markdowntray.ui.theme.*
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ColorContrastTest {
    private fun luminance(c: Color): Double {
        fun linear(value: Float): Double = if (value <= 0.04045f) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        return 0.2126 * linear(c.red) + 0.7152 * linear(c.green) + 0.0722 * linear(c.blue)
    }

    private fun readable(text: Color, background: Color) {
        val a = luminance(text)
        val b = luminance(background)
        val ratio = (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
        assertTrue("Text contrast $ratio is below 4.5:1", ratio >= 4.5)
    }

    @Test fun lightTextAndActionsHaveNormalTextContrast() {
        for (surface in listOf(PureSurfaceLight, PureBackgroundLight, PureCardLight)) {
            readable(TextPrimaryLight, surface)
            readable(TextSecondaryLight, surface)
            readable(EmeraldPrimaryLight, surface)
        }
        readable(EmeraldOnPrimaryLight, EmeraldPrimaryLight)
        readable(EmeraldOnContainerLight, EmeraldContainerLight)
    }

    @Test fun darkTextAndActionsHaveNormalTextContrast() {
        for (surface in listOf(PureSurfaceDark, PureBackgroundDark, PureCardDark)) {
            readable(TextPrimaryDark, surface)
            readable(TextSecondaryDark, surface)
            readable(EmeraldPrimaryDark, surface)
        }
        readable(EmeraldOnPrimaryDark, EmeraldPrimaryDark)
        readable(EmeraldOnContainerDark, EmeraldContainerDark)
    }

    @Test fun eventTintsRemainReadableForExtremeUserColors() {
        for (color in listOf(Color.White, Color.Black, Color.Red, Color.Green, Color.Blue, Color.Yellow)) {
            for (opacity in listOf(0.10f, 0.16f)) {
                readable(TextSecondaryLight, color.copy(alpha = opacity).compositeOver(PureSurfaceLight))
                readable(TextSecondaryDark, color.copy(alpha = opacity).compositeOver(PureSurfaceDark))
            }
        }
    }
}
