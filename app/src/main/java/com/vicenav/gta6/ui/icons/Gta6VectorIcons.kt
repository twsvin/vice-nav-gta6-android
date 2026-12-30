package com.vicenav.gta6.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vicenav.gta6.data.Gta6BlipType
import com.vicenav.gta6.data.Gta6IndexTab
import com.vicenav.gta6.data.ManeuverType
import com.vicenav.gta6.ui.theme.Gta6Colors
import kotlin.math.cos
import kotlin.math.sin

/**
 * 100% Custom Jetpack Compose GTA 6 Style Vector Icons
 * Matches the exact geometry of Gta6BlipBitmapFactory across the 9-Tab Index,
 * Search Bar, Inspector Card, Turn-by-Turn Maneuvers, and Lane Guidance HUD.
 */

@Composable
fun Gta6OrangeDiamond(
    modifier: Modifier = Modifier,
    size: Dp = 8.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension / 2f
        val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(p, color = Gta6Colors.DiscoveryOrange)
    }
}

@Composable
fun Gta6HourglassIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = Gta6Colors.SpecialGold
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.16f
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(pad, pad), Offset(w - pad, pad), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(pad, h - pad), Offset(w - pad, h - pad), strokeWidth = stroke.width, cap = StrokeCap.Round)
        val p = Path().apply {
            moveTo(pad * 1.2f, pad)
            lineTo(w - pad * 1.2f, pad)
            lineTo(w / 2f, h / 2f)
            lineTo(w - pad * 1.2f, h - pad)
            lineTo(pad * 1.2f, h - pad)
            lineTo(w / 2f, h / 2f)
            close()
        }
        drawPath(p, color = tint.copy(alpha = 0.25f))
        drawPath(p, color = tint, style = stroke)
    }
}

@Composable
fun Gta6TabIcon(
    tab: Gta6IndexTab,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    val blipEquivalent = when (tab) {
        Gta6IndexTab.MISSIONS -> Gta6BlipType.MAIN_STORY
        Gta6IndexTab.ERRANDS -> Gta6BlipType.SIDE_ERRAND
        Gta6IndexTab.SERVICES -> Gta6BlipType.TRANSIT_CAB
        Gta6IndexTab.VEHICLES -> Gta6BlipType.MOD_SHOP
        Gta6IndexTab.RETAIL -> Gta6BlipType.CLOTHING_RETAIL
        Gta6IndexTab.TACTICAL -> Gta6BlipType.AMMU_NATION
        Gta6IndexTab.SAFEHOUSES -> Gta6BlipType.SAFEHOUSE
        Gta6IndexTab.COLLECTIBLES -> Gta6BlipType.COLLECTIBLE
        Gta6IndexTab.WAYPOINTS -> Gta6BlipType.CUSTOM_WAYPOINT
        Gta6IndexTab.SINOPEC -> Gta6BlipType.SINOPEC_STATION
    }
    Gta6BlipGlyphIcon(type = blipEquivalent, tint = tint, modifier = modifier, size = size)
}

@Composable
fun Gta6BlipGlyphIcon(
    type: Gta6BlipType,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Image(
        painter = painterResource(id = Gta6BlipBitmapFactory.blipDrawableRes(type)),
        contentDescription = type.name,
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit
    )
}

/**
 * Crisp GTA 6 / iFruit Turn-by-Turn Maneuver Arrow
 */
@Composable
fun Gta6ManeuverIcon(
    maneuver: ManeuverType,
    tint: Color = Gta6Colors.VicePink,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val sw = w * 0.13f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (maneuver) {
            ManeuverType.STRAIGHT, ManeuverType.MERGE -> {
                drawLine(tint, Offset(cx, h * 0.84f), Offset(cx, h * 0.20f), sw, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(cx - w * 0.24f, h * 0.42f)
                    lineTo(cx, h * 0.16f)
                    lineTo(cx + w * 0.24f, h * 0.42f)
                }
                drawPath(head, tint, style = stroke)
            }

            ManeuverType.LEFT -> {
                val stem = Path().apply {
                    moveTo(w * 0.68f, h * 0.84f)
                    lineTo(w * 0.68f, h * 0.36f)
                    lineTo(w * 0.22f, h * 0.36f)
                }
                drawPath(stem, tint, style = stroke)
                val head = Path().apply {
                    moveTo(w * 0.40f, h * 0.18f)
                    lineTo(w * 0.18f, h * 0.36f)
                    lineTo(w * 0.40f, h * 0.54f)
                }
                drawPath(head, tint, style = stroke)
            }

            ManeuverType.RIGHT -> {
                val stem = Path().apply {
                    moveTo(w * 0.32f, h * 0.84f)
                    lineTo(w * 0.32f, h * 0.36f)
                    lineTo(w * 0.78f, h * 0.36f)
                }
                drawPath(stem, tint, style = stroke)
                val head = Path().apply {
                    moveTo(w * 0.60f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.36f)
                    lineTo(w * 0.60f, h * 0.54f)
                }
                drawPath(head, tint, style = stroke)
            }

            ManeuverType.SLIGHT_LEFT, ManeuverType.SHARP_LEFT -> {
                val stem = Path().apply {
                    moveTo(w * 0.64f, h * 0.84f)
                    lineTo(w * 0.64f, h * 0.52f)
                    lineTo(w * 0.26f, h * 0.22f)
                }
                drawPath(stem, tint, style = stroke)
                val head = Path().apply {
                    moveTo(w * 0.24f, h * 0.46f)
                    lineTo(w * 0.22f, h * 0.19f)
                    lineTo(w * 0.49f, h * 0.20f)
                }
                drawPath(head, tint, style = stroke)
            }

            ManeuverType.SLIGHT_RIGHT, ManeuverType.SHARP_RIGHT -> {
                val stem = Path().apply {
                    moveTo(w * 0.36f, h * 0.84f)
                    lineTo(w * 0.36f, h * 0.52f)
                    lineTo(w * 0.74f, h * 0.22f)
                }
                drawPath(stem, tint, style = stroke)
                val head = Path().apply {
                    moveTo(w * 0.76f, h * 0.46f)
                    lineTo(w * 0.78f, h * 0.19f)
                    lineTo(w * 0.51f, h * 0.20f)
                }
                drawPath(head, tint, style = stroke)
            }

            ManeuverType.UTURN_LEFT, ManeuverType.UTURN_RIGHT -> {
                val isLeft = maneuver == ManeuverType.UTURN_LEFT
                val startX = if (isLeft) w * 0.70f else w * 0.30f
                val endX = if (isLeft) w * 0.28f else w * 0.72f
                val stem = Path().apply {
                    moveTo(startX, h * 0.84f)
                    lineTo(startX, h * 0.32f)
                    cubicTo(startX, h * 0.12f, endX, h * 0.12f, endX, h * 0.32f)
                    lineTo(endX, h * 0.64f)
                }
                drawPath(stem, tint, style = stroke)
                val head = Path().apply {
                    moveTo(endX - w * 0.16f, h * 0.50f)
                    lineTo(endX, h * 0.68f)
                    lineTo(endX + w * 0.16f, h * 0.50f)
                }
                drawPath(head, tint, style = stroke)
            }

            ManeuverType.ROUNDABOUT -> {
                drawCircle(tint, radius = w * 0.22f, center = Offset(cx, cy), style = stroke)
                drawLine(tint, Offset(cx, h * 0.86f), Offset(cx, cy + w * 0.22f), sw, StrokeCap.Round)
                drawLine(tint, Offset(cx + w * 0.22f, cy), Offset(w * 0.84f, cy), sw, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * 0.70f, cy - h * 0.14f)
                    lineTo(w * 0.86f, cy)
                    lineTo(w * 0.70f, cy + h * 0.14f)
                }
                drawPath(head, tint, style = stroke)
            }

            ManeuverType.ARRIVE -> {
                // GTA 6 Neon Pink Target Crosshair
                drawCircle(tint, radius = w * 0.28f, center = Offset(cx, cy), style = stroke)
                drawCircle(tint, radius = w * 0.10f, center = Offset(cx, cy))
                drawLine(tint, Offset(cx, h * 0.10f), Offset(cx, h * 0.26f), sw, StrokeCap.Round)
                drawLine(tint, Offset(cx, h * 0.74f), Offset(cx, h * 0.90f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.10f, cy), Offset(w * 0.26f, cy), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, cy), Offset(w * 0.90f, cy), sw, StrokeCap.Round)
            }
        }
    }
}

/**
 * GTA 6 UI Action Icons (Search, Index Rail, Recenter, Drive, Layers, Voice, Close)
 */
@Composable
fun Gta6SearchGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val sw = this.size.minDimension * 0.12f
        val r = this.size.minDimension * 0.30f
        val c = Offset(this.size.width * 0.43f, this.size.height * 0.43f)
        drawCircle(tint, r, c, style = Stroke(sw))
        drawLine(
            tint,
            Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            Offset(this.size.width * 0.86f, this.size.height * 0.86f),
            sw,
            StrokeCap.Round
        )
    }
}

@Composable
fun Gta6IndexListGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val sw = this.size.height * 0.12f
        val ys = listOf(0.24f, 0.50f, 0.76f)
        ys.forEach { y ->
            drawCircle(tint, sw * 0.75f, Offset(this.size.width * 0.18f, this.size.height * y))
            drawLine(
                tint,
                Offset(this.size.width * 0.36f, this.size.height * y),
                Offset(this.size.width * 0.88f, this.size.height * y),
                sw,
                StrokeCap.Round
            )
        }
    }
}

@Composable
fun Gta6RecenterGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.32f
        val sw = this.size.minDimension * 0.10f
        drawCircle(tint, r, Offset(cx, cy), style = Stroke(sw))
        drawCircle(tint, r * 0.35f, Offset(cx, cy))
        drawLine(tint, Offset(cx, this.size.height * 0.08f), Offset(cx, cy - r), sw, StrokeCap.Round)
        drawLine(tint, Offset(cx, cy + r), Offset(cx, this.size.height * 0.92f), sw, StrokeCap.Round)
        drawLine(tint, Offset(this.size.width * 0.08f, cy), Offset(cx - r, cy), sw, StrokeCap.Round)
        drawLine(tint, Offset(cx + r, cy), Offset(this.size.width * 0.92f, cy), sw, StrokeCap.Round)
    }
}

@Composable
fun Gta6LayersGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val h = this.size.height
        val w = this.size.width * 0.42f
        val sw = this.size.minDimension * 0.09f
        val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val top = Path().apply {
            moveTo(cx, h * 0.16f)
            lineTo(cx + w, h * 0.38f)
            lineTo(cx, h * 0.60f)
            lineTo(cx - w, h * 0.38f)
            close()
        }
        drawPath(top, tint, style = stroke)
        val bot = Path().apply {
            moveTo(cx - w, h * 0.62f)
            lineTo(cx, h * 0.84f)
            lineTo(cx + w, h * 0.62f)
        }
        drawPath(bot, tint, style = stroke)
    }
}

@Composable
fun Gta6CloseGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val p = this.size.minDimension * 0.22f
        val sw = this.size.minDimension * 0.13f
        drawLine(tint, Offset(p, p), Offset(this.size.width - p, this.size.height - p), sw, StrokeCap.Round)
        drawLine(tint, Offset(this.size.width - p, p), Offset(p, this.size.height - p), sw, StrokeCap.Round)
    }
}

@Composable
fun Gta6PlayerChevronGlyph(tint: Color = Color.White, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.44f
        val arrow = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.82f, cy + r * 0.86f)
            lineTo(cx, cy + r * 0.40f)
            lineTo(cx - r * 0.82f, cy + r * 0.86f)
            close()
        }
        drawPath(arrow, color = tint)
    }
}

@Composable
fun Gta6StreetViewGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.10f
        // Pegman head + torso + 360 ground ring
        drawCircle(tint, radius = w * 0.14f, center = Offset(cx, h * 0.24f))
        val body = Path().apply {
            moveTo(cx - w * 0.18f, h * 0.46f)
            lineTo(cx + w * 0.18f, h * 0.46f)
            lineTo(cx + w * 0.12f, h * 0.72f)
            lineTo(cx - w * 0.12f, h * 0.72f)
            close()
        }
        drawPath(body, color = tint)
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.66f),
            size = Size(w * 0.76f, h * 0.24f),
            style = Stroke(width = sw)
        )
    }
}

@Composable
fun Gta6SettingsGearGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.28f
        val sw = this.size.minDimension * 0.11f
        drawCircle(tint, radius = r, center = Offset(cx, cy), style = Stroke(sw))
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            drawLine(
                color = tint,
                start = Offset(cx + (r * 1.05f * cos(a)).toFloat(), cy + (r * 1.05f * sin(a)).toFloat()),
                end = Offset(cx + (r * 1.55f * cos(a)).toFloat(), cy + (r * 1.55f * sin(a)).toFloat()),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun Gta6PhoneGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.12f
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.18f)
            lineTo(w * 0.40f, h * 0.18f)
            lineTo(w * 0.46f, h * 0.36f)
            lineTo(w * 0.34f, h * 0.46f)
            cubicTo(w * 0.40f, h * 0.56f, w * 0.46f, h * 0.62f, w * 0.56f, h * 0.68f)
            lineTo(w * 0.66f, h * 0.56f)
            lineTo(w * 0.84f, h * 0.62f)
            lineTo(w * 0.84f, h * 0.80f)
            cubicTo(w * 0.44f, h * 0.86f, w * 0.16f, h * 0.58f, w * 0.24f, h * 0.18f)
            close()
        }
        drawPath(path, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun Gta6GlobeGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.38f
        val sw = this.size.minDimension * 0.10f
        drawCircle(tint, r, Offset(cx, cy), style = Stroke(sw))
        drawOval(
            tint,
            topLeft = Offset(cx - r * 0.48f, cy - r),
            size = Size(r * 0.96f, r * 2f),
            style = Stroke(sw * 0.85f)
        )
        drawLine(tint, Offset(cx - r, cy), Offset(cx + r, cy), sw * 0.85f)
    }
}

@Composable
fun Gta6ShareGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.11f
        val left = Offset(w * 0.24f, h * 0.50f)
        val top = Offset(w * 0.74f, h * 0.22f)
        val bot = Offset(w * 0.74f, h * 0.78f)
        drawLine(tint, left, top, sw, StrokeCap.Round)
        drawLine(tint, left, bot, sw, StrokeCap.Round)
        drawCircle(tint, w * 0.11f, left)
        drawCircle(tint, w * 0.11f, top)
        drawCircle(tint, w * 0.11f, bot)
    }
}

@Composable
fun Gta6TrafficLightGlyph(modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val w = this.size.width * 0.44f
        val h = this.size.height * 0.84f
        val sw = this.size.minDimension * 0.08f
        drawRoundRect(
            color = Color(0xFF121620),
            topLeft = Offset(cx - w / 2f, cy - h / 2f),
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
        )
        drawRoundRect(
            color = Color(0xFFD8E0EC),
            topLeft = Offset(cx - w / 2f, cy - h / 2f),
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.28f, w * 0.28f),
            style = Stroke(sw)
        )
        val r = w * 0.20f
        drawCircle(Color(0xFFFF3B4F), r, Offset(cx, cy - h * 0.26f))
        drawCircle(Color(0xFFFBBF24), r, Offset(cx, cy))
        drawCircle(Color(0xFF34D399), r, Offset(cx, cy + h * 0.26f))
    }
}

@Composable
fun Gta6CctvGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.10f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.28f),
            size = Size(w * 0.50f, h * 0.44f),
            cornerRadius = CornerRadius(sw, sw)
        )
        val cone = Path().apply {
            moveTo(w * 0.62f, h * 0.40f)
            lineTo(w * 0.88f, h * 0.26f)
            lineTo(w * 0.88f, h * 0.74f)
            lineTo(w * 0.62f, h * 0.60f)
            close()
        }
        drawPath(cone, color = tint)
    }
}

@Composable
fun Gta6TunnelGlyph(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.11f
        val arch = Path().apply {
            moveTo(w * 0.16f, h * 0.82f)
            lineTo(w * 0.16f, h * 0.46f)
            cubicTo(w * 0.16f, h * 0.14f, w * 0.84f, h * 0.14f, w * 0.84f, h * 0.46f)
            lineTo(w * 0.84f, h * 0.82f)
        }
        drawPath(arch, tint, style = Stroke(sw, cap = StrokeCap.Round))
        drawLine(tint, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.50f, h * 0.82f), sw * 0.85f, StrokeCap.Round)
    }
}

/**
 * Live Rotating Compass Needle Icon (Red North tip + White South tail)
 */
@Composable
fun Gta6CompassNeedleGlyph(
    bearingDegrees: Float,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.44f
        val rad = Math.toRadians(-bearingDegrees.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()

        fun rot(x: Float, y: Float) = Offset(cx + x * cosA - y * sinA, cy + x * sinA + y * cosA)

        // Subtle outer compass dial ring
        drawCircle(
            color = Color(0x66FFFFFF),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = this.size.minDimension * 0.07f)
        )

        // Red North triangle
        val north = Path().apply {
            val tip = rot(0f, -r * 0.82f)
            val left = rot(-r * 0.28f, 0f)
            val right = rot(r * 0.28f, 0f)
            moveTo(tip.x, tip.y)
            lineTo(right.x, right.y)
            lineTo(left.x, left.y)
            close()
        }
        drawPath(north, color = Color(0xFFFF3B4F))

        // White South triangle
        val south = Path().apply {
            val tip = rot(0f, r * 0.82f)
            val left = rot(-r * 0.28f, 0f)
            val right = rot(r * 0.28f, 0f)
            moveTo(tip.x, tip.y)
            lineTo(right.x, right.y)
            lineTo(left.x, left.y)
            close()
        }
        drawPath(south, color = Color(0xFFD8E0EC))
    }
}
