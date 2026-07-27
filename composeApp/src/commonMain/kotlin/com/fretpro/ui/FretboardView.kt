package com.fretpro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fretpro.music.AccidentalStyle
import com.fretpro.music.Fretboard
import com.fretpro.music.PitchClass
import com.fretpro.music.VoicingPosition

private val BoardWood = Color(0xFF25241E)
private val BoardEdge = Color(0xFF3B3C34)
private val FretWire = Color(0xFF777A72)
private val StringColor = Color(0xFFD0D0C5)
private val InlayColor = Color(0xFF55584F)
private val ContextRing = Color(0xFF8A8E82)
private val SingleInlays = setOf(3, 5, 7, 9, 15, 17)

@Composable
fun FretboardView(
    fretboard: Fretboard,
    root: PitchClass,
    highlightedNotes: Set<PitchClass>,
    highlightedPositions: Set<VoicingPosition>? = null,
    showNoteNames: Boolean,
    accidentalStyle: AccidentalStyle = AccidentalStyle.SHARPS,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(Ink),
    ) {
        val leftPadding = 18.dp
        val rightPadding = 18.dp
        val numberHeight = 38.dp
        val bottomPadding = 16.dp
        val openWidth = 58.dp
        val usableWidth = maxWidth - leftPadding - rightPadding
        val boardWidth = usableWidth - openWidth
        val fretWidth = boardWidth / fretboard.fretCount
        val boardHeight = maxHeight - numberHeight - bottomPadding
        val stringSpacing = boardHeight / fretboard.stringsHighToLow.size
        val markerSize = minOf(32.dp, stringSpacing * 0.72f, fretWidth * 0.72f)
        val contextSize = minOf(14.dp, markerSize * 0.42f)

        Canvas(modifier.matchParentSize()) {
            val left = leftPadding.toPx()
            val boardLeft = (leftPadding + openWidth).toPx()
            val top = numberHeight.toPx()
            val right = (maxWidth - rightPadding).toPx()
            val bottom = (numberHeight + boardHeight).toPx()
            val fretPx = fretWidth.toPx()
            val stringPx = stringSpacing.toPx()

            drawRect(
                color = BoardWood,
                topLeft = Offset(boardLeft, top),
                size = androidx.compose.ui.geometry.Size(right - boardLeft, bottom - top),
            )
            drawRect(
                color = BoardEdge,
                topLeft = Offset(boardLeft, top),
                size = androidx.compose.ui.geometry.Size(right - boardLeft, bottom - top),
                style = Stroke(width = 1.dp.toPx()),
            )

            for (fret in 1..fretboard.fretCount) {
                val x = boardLeft + fret * fretPx
                drawLine(
                    color = FretWire,
                    start = Offset(x, top),
                    end = Offset(x, bottom),
                    strokeWidth = if (fret == 1) 1.5.dp.toPx() else 1.dp.toPx(),
                )
            }

            drawLine(
                color = Cream,
                start = Offset(boardLeft, top),
                end = Offset(boardLeft, bottom),
                strokeWidth = 6.dp.toPx(),
            )

            val centerY = (top + bottom) / 2f
            for (fret in SingleInlays) {
                if (fret <= fretboard.fretCount) {
                    val x = boardLeft + (fret - 0.5f) * fretPx
                    drawCircle(InlayColor, radius = 4.dp.toPx(), center = Offset(x, centerY))
                }
            }
            if (fretboard.fretCount >= 12) {
                val x = boardLeft + 11.5f * fretPx
                drawCircle(InlayColor, 4.dp.toPx(), Offset(x, centerY - stringPx))
                drawCircle(InlayColor, 4.dp.toPx(), Offset(x, centerY + stringPx))
            }

            fretboard.stringsHighToLow.indices.forEach { index ->
                val y = top + (index + 0.5f) * stringPx
                drawLine(
                    color = StringColor,
                    start = Offset(left, y),
                    end = Offset(right, y),
                    strokeWidth = (0.8f + index * 0.32f).dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        for (fret in 1..fretboard.fretCount) {
            val centerX = leftPadding + openWidth + fretWidth * (fret - 0.5f)
            Text(
                text = fret.toString(),
                modifier = Modifier.offset(
                    x = centerX - 12.dp,
                    y = 10.dp,
                ).size(24.dp),
                color = Muted,
                fontSize = 11.sp,
            )
        }

        // Scale context first (rings), then voicing markers on top.
        fretboard.stringsHighToLow.forEachIndexed { stringIndex, positions ->
            positions.forEach { position ->
                val voicingKey = VoicingPosition(stringIndex, position.fret)
                val inVoicing = highlightedPositions?.contains(voicingKey) == true
                val inContext = position.note in highlightedNotes
                if (!inContext || inVoicing || highlightedPositions == null) return@forEach

                val centerX = if (position.fret == 0) {
                    leftPadding + openWidth / 2
                } else {
                    leftPadding + openWidth + fretWidth * (position.fret - 0.5f)
                }
                val centerY = numberHeight + stringSpacing * (stringIndex + 0.5f)
                ScaleContextDot(
                    isRoot = position.note == root,
                    size = contextSize,
                    modifier = Modifier.offset(
                        x = centerX - contextSize / 2,
                        y = centerY - contextSize / 2,
                    ),
                )
            }
        }

        fretboard.stringsHighToLow.forEachIndexed { stringIndex, positions ->
            positions.forEach { position ->
                val voicingKey = VoicingPosition(stringIndex, position.fret)
                val inVoicing = highlightedPositions?.contains(voicingKey) == true
                val inContext = position.note in highlightedNotes
                val showAsPrimary = when {
                    inVoicing -> true
                    highlightedPositions == null && inContext -> true
                    else -> false
                }
                if (!showAsPrimary) return@forEach

                val centerX = if (position.fret == 0) {
                    leftPadding + openWidth / 2
                } else {
                    leftPadding + openWidth + fretWidth * (position.fret - 0.5f)
                }
                val centerY = numberHeight + stringSpacing * (stringIndex + 0.5f)
                NoteMarker(
                    label = position.note.displayName(accidentalStyle),
                    isRoot = position.note == root,
                    showLabel = showNoteNames,
                    size = markerSize,
                    modifier = Modifier.offset(
                        x = centerX - markerSize / 2,
                        y = centerY - markerSize / 2,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ScaleContextDot(
    isRoot: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .border(1.5.dp, if (isRoot) Lime else ContextRing, CircleShape),
    )
}

@Composable
private fun NoteMarker(
    label: String,
    isRoot: Boolean,
    showLabel: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val fill = if (isRoot) Lime else Color(0xFF3F4940)
    val edge = if (isRoot) Lime else Steel
    val text = if (isRoot) Ink else Cream

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .border(if (isRoot) 2.dp else 1.dp, edge, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (showLabel) {
            Text(
                text = label,
                color = text,
                fontSize = if (label.length > 1) 10.sp else 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
