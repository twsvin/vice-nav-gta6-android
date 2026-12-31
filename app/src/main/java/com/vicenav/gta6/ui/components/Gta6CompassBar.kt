package com.vicenav.gta6.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.vicenav.gta6.data.GoogleMapsApiClient
import com.vicenav.gta6.ui.theme.Gta6Colors
import kotlin.math.floor

/**
 * Authentic Sliding GTA 6 / RDR2 Top Compass Bar
 * Smooth pixel-accurate sliding compass tape with N/NE/E/SE/S/SW/W/NW labels
 * + neon-pink diamond aligned to active waypoint bearing.
 */
@Composable
fun Gta6CompassBar(
    headingDegrees: Float,
    waypointBearing: Float?,
    waypointDistanceMeters: Int?,
    districtName: String,
    onExitOnFoot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 26f
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Gta6Colors.HudBgGlass)
                .border(1.dp, Gta6Colors.HudBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "COMPASS // $districtName",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.TextSecondary
                    )
                    Text(
                        text = "SHOW HUD",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.VicePinkBright,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Gta6Colors.VicePink.copy(alpha = 0.16f))
                            .clickable { onExitOnFoot() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Spacer(Modifier.height(6.dp))

                // Smooth Sliding Compass Tape Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val pixelsPerDegree = w / 120f

                    // Iterate exact world 5° tick marks across [heading - 65°, heading + 65°]
                    val startTick = (floor((headingDegrees - 65f) / 5f).toInt()) * 5
                    val endTick = startTick + 135

                    for (tickDeg in startTick..endTick step 5) {
                        val deltaDeg = tickDeg - headingDegrees
                        val x = cx + deltaDeg * pixelsPerDegree
                        if (x < 4f || x > w - 4f) continue

                        val norm = ((tickDeg % 360) + 360) % 360
                        val isCardinal = norm % 90 == 0
                        val isIntercardinal = norm % 45 == 0 && !isCardinal
                        val tickH = when {
                            isCardinal -> 14f
                            isIntercardinal -> 10f
                            else -> 5f
                        }

                        drawLine(
                            color = when {
                                norm == 0 -> Gta6Colors.VicePink
                                isCardinal -> Gta6Colors.TextPrimary
                                isIntercardinal -> Gta6Colors.TextSecondary
                                else -> Gta6Colors.TextMuted
                            },
                            start = Offset(x, h - tickH),
                            end = Offset(x, h),
                            strokeWidth = if (isCardinal) 2.8f else 1.4f
                        )

                        val label = when (norm) {
                            0 -> "N"
                            45 -> "NE"
                            90 -> "E"
                            135 -> "SE"
                            180 -> "S"
                            225 -> "SW"
                            270 -> "W"
                            315 -> "NW"
                            else -> null
                        }
                        if (label != null) {
                            drawIntoCanvas { canvas ->
                                val isDay = Gta6Colors.isLightMode
                                labelPaint.color = when (norm) {
                                    0 -> android.graphics.Color.parseColor("#FF2E93")
                                    90, 180, 270 -> if (isDay) android.graphics.Color.parseColor("#0F172A") else android.graphics.Color.WHITE
                                    else -> if (isDay) android.graphics.Color.parseColor("#475569") else android.graphics.Color.parseColor("#9AA4B5")
                                }
                                labelPaint.textSize = if (isCardinal) 28f else 22f
                                canvas.nativeCanvas.drawText(label, x, h - 18f, labelPaint)
                            }
                        }
                    }

                    // Center heading caret at top
                    val caret = Path().apply {
                        moveTo(cx, 0f)
                        lineTo(cx + 6f, 8f)
                        lineTo(cx - 6f, 8f)
                        close()
                    }
                    drawPath(caret, color = Gta6Colors.TextPrimary)

                    // Active waypoint neon-pink diamond on sliding compass
                    if (waypointBearing != null) {
                        var delta = waypointBearing - headingDegrees
                        while (delta > 180f) delta -= 360f
                        while (delta < -180f) delta += 360f
                        val clamped = delta.coerceIn(-56f, 56f)
                        val wx = cx + clamped * pixelsPerDegree
                        val wy = h * 0.44f
                        val dia = Path().apply {
                            moveTo(wx, wy - 7f)
                            lineTo(wx + 7f, wy)
                            lineTo(wx, wy + 7f)
                            lineTo(wx - 7f, wy)
                            close()
                        }
                        drawPath(dia, color = Gta6Colors.VicePink)
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = cardinalFromBearing(headingDegrees),
                        style = MaterialTheme.typography.titleMedium,
                        color = Gta6Colors.TextPrimary
                    )
                    if (waypointDistanceMeters != null) {
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "WAYPOINT ${GoogleMapsApiClient.formatDistanceGta6(waypointDistanceMeters)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gta6Colors.VicePinkBright
                        )
                    }
                }
            }
        }
    }
}
