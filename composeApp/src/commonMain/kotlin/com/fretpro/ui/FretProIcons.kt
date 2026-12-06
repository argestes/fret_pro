package com.fretpro.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Small line icons on a 24 x 24 grid, drawn with a 2-unit stroke like Material Symbols (outlined).
 * The project has no icon library, so the app draws the few icons it needs. Icon() tints them.
 */
internal object FretProIcons {
    /** A short fretboard: two strings and three frets. */
    val Explore: ImageVector by lazy {
        lineIcon("Explore") {
            // Neck outline.
            moveTo(3f, 7f); lineTo(21f, 7f); lineTo(21f, 17f); lineTo(3f, 17f); close()
            // Frets.
            moveTo(8f, 7f); lineTo(8f, 17f)
            moveTo(13f, 7f); lineTo(13f, 17f)
            moveTo(18f, 7f); lineTo(18f, 17f)
            // Strings.
            moveTo(3f, 10.5f); lineTo(21f, 10.5f)
            moveTo(3f, 13.5f); lineTo(21f, 13.5f)
        }
    }

    /** A list of song sections. */
    val Song: ImageVector by lazy {
        lineIcon("Song") {
            moveTo(9f, 6f); lineTo(20f, 6f)
            moveTo(9f, 12f); lineTo(20f, 12f)
            moveTo(9f, 18f); lineTo(20f, 18f)
            moveTo(4f, 6f); lineTo(5f, 6f)
            moveTo(4f, 12f); lineTo(5f, 12f)
            moveTo(4f, 18f); lineTo(5f, 18f)
        }
    }

    /** A gear: a ring with eight teeth and a hole. */
    val Settings: ImageVector by lazy {
        lineIcon("Settings") {
            circle(12f, 12f, 3f)
            val teeth = 8
            for (index in 0 until teeth) {
                val angle = 2 * PI * index / teeth
                val inner = 6.5f
                val outer = 9.5f
                moveTo(12f + inner * cos(angle).toFloat(), 12f + inner * sin(angle).toFloat())
                lineTo(12f + outer * cos(angle).toFloat(), 12f + outer * sin(angle).toFloat())
            }
            circle(12f, 12f, 6.5f)
        }
    }

    /** A plus sign. */
    val Add: ImageVector by lazy {
        lineIcon("Add") {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    /** A chevron that points left. */
    val ChevronLeft: ImageVector by lazy {
        lineIcon("ChevronLeft") { moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f) }
    }

    /** A chevron that points right. */
    val ChevronRight: ImageVector by lazy {
        lineIcon("ChevronRight") { moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f) }
    }

    /** A chevron that points up. */
    val ChevronUp: ImageVector by lazy {
        lineIcon("ChevronUp") { moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f) }
    }

    /** A chevron that points down. */
    val ChevronDown: ImageVector by lazy {
        lineIcon("ChevronDown") { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
    }

    /** A printer: the paper tray, the body and the paper that comes out. */
    val Print: ImageVector by lazy {
        lineIcon("Print") {
            moveTo(7f, 8f); lineTo(7f, 3f); lineTo(17f, 3f); lineTo(17f, 8f)
            moveTo(7f, 17f); lineTo(4f, 17f); lineTo(4f, 9f); lineTo(20f, 9f); lineTo(20f, 17f); lineTo(17f, 17f)
            moveTo(7f, 14f); lineTo(17f, 14f); lineTo(17f, 21f); lineTo(7f, 21f); close()
        }
    }

    /** A cross. */
    val Close: ImageVector by lazy {
        lineIcon("Close") {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }
}

private fun lineIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
    ).build()

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = cx + r, y1 = cy)
    arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = cx - r, y1 = cy)
    close()
}
