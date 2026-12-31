package com.trinhquyetchien.markdowntray.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.pow

class ColorContrastTest {
    private val xmlColors: Map<String, Color> by lazy {
        val file = listOf(
            File("src/main/res/values/colors.xml"),
            File("app/src/main/res/values/colors.xml")
        ).firstOrNull { it.exists() } ?: error("colors.xml not found")
        val regex = Regex("""<color\s+name="([^"]+)">#([0-9A-Fa-f]{6,8})</color>""")
        regex.findAll(file.readText(Charsets.UTF_8)).associate { match ->
            val name = match.groupValues[1]
            val hex = match.groupValues[2]
            val argb = if (hex.length == 6) ("FF$hex").toLong(16) else hex.toLong(16)
            name to Color(argb)
        }
    }

    private fun c(name: String): Color = xmlColors[name] ?: error("Missing color: $name")

    private fun luminance(c: Color): Double {
        fun linear(value: Float): Double = if (value <= 0.04045f) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        return 0.2126 * linear(c.red) + 0.7152 * linear(c.green) + 0.0722 * linear(c.blue)
    }

    private fun readable(text: Color, background: Color, label: String = "") {
        val a = luminance(text)
        val b = luminance(background)
        val ratio = (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
        assertTrue("Text contrast $ratio is below 4.5:1 $label", ratio >= 4.5)
    }

    @Test fun lightTextAndActionsHaveNormalTextContrast() {
        for (surfaceName in listOf("tray_surface_light", "tray_background_light", "tray_card_light")) {
            val surface = c(surfaceName)
            readable(c("tray_ink_light"), surface, "tray_ink_light on $surfaceName")
            readable(c("tray_primary_light"), surface, "tray_primary_light on $surfaceName")
        }
        readable(c("tray_on_primary_light"), c("tray_primary_light"), "on_primary_light")
        readable(c("tray_on_primary_container_light"), c("tray_primary_container_light"), "on_primary_container_light")
    }

    @Test fun darkTextAndActionsHaveNormalTextContrast() {
        for (surfaceName in listOf("tray_surface_dark", "tray_surface_low_dark", "tray_surface_container_dark")) {
            val surface = c(surfaceName)
            readable(c("tray_primary_dark"), surface, "tray_primary_dark on $surfaceName")
        }
        readable(c("tray_on_primary_dark"), c("tray_primary_dark"), "on_primary_dark")
        readable(c("tray_on_primary_container_dark"), c("tray_primary_container_dark"), "on_primary_container_dark")
    }

    @Test fun eventTintsRemainReadableForExtremeUserColors() {
        val lightSurface = c("tray_surface_light")
        val darkSurface = c("tray_surface_dark")
        for (color in listOf(Color.White, Color.Black, Color.Red, Color.Green, Color.Blue, Color.Yellow)) {
            for (opacity in listOf(0.10f, 0.16f)) {
                readable(c("tray_ink_light"), color.copy(alpha = opacity).compositeOver(lightSurface), "light tint")
                readable(Color.White, color.copy(alpha = opacity).compositeOver(darkSurface), "dark tint")
            }
        }
    }
}
