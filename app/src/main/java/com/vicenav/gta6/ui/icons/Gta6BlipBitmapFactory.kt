package com.vicenav.gta6.ui.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.vicenav.gta6.R
import com.vicenav.gta6.data.Gta6Blip
import com.vicenav.gta6.data.Gta6BlipType
import com.vicenav.gta6.data.HazardType

/**
 * Generates high-DPI authentic GTA 6 Map Blip Bitmaps for Google Maps markers.
 * Supports:
 * - Color-coded Mission & Errand pins (Neon Pink/Black, Black/Pink, Electric Purple)
 * - Pictographic Venue Pins (Pistol for Ammu-Nation, Car-in-Gear for Mod Shop, Scissors for Barber, etc.)
 * - Orange Diamond (Newly discovered) & Hourglass (Time-sensitive) overlay badges
 * - Zoom-out Micro-Blips for GTA 6 clutter reduction
 * - Crisp White Directional Player Chevron with black stroke & subtle radar FOV cone
 */
object Gta6BlipBitmapFactory {

    private val cache = HashMap<String, BitmapDescriptor>()
    private val spriteCache = HashMap<Int, Bitmap>()

    fun clearCache() {
        cache.clear()
        spriteCache.clear()
    }

    fun blipDrawableRes(type: Gta6BlipType): Int = when (type) {
        Gta6BlipType.MAIN_STORY -> R.drawable.gta6_blip_main_story
        Gta6BlipType.OPTIONAL_STORY -> R.drawable.gta6_blip_optional_story
        Gta6BlipType.SIDE_ERRAND -> R.drawable.gta6_blip_side_errand
        Gta6BlipType.TRANSIT_CAB -> R.drawable.gta6_blip_transit_cab
        Gta6BlipType.HOSPITAL -> R.drawable.gta6_blip_hospital
        Gta6BlipType.MOD_SHOP -> R.drawable.gta6_blip_mod_shop
        Gta6BlipType.GAS_STATION -> R.drawable.gta6_blip_gas_station
        Gta6BlipType.SINOPEC_STATION -> R.drawable.gta6_blip_sinopec_station
        Gta6BlipType.BARBERSHOP -> R.drawable.gta6_blip_barbershop
        Gta6BlipType.CLOTHING_RETAIL -> R.drawable.gta6_blip_clothing_retail
        Gta6BlipType.FOOD_DINER -> R.drawable.gta6_blip_food_diner
        Gta6BlipType.NIGHTLIFE_CLUB -> R.drawable.gta6_blip_nightlife_club
        Gta6BlipType.AMMU_NATION -> R.drawable.gta6_blip_ammu_nation
        Gta6BlipType.POLICE_VCPD -> R.drawable.gta6_blip_police_vcpd
        Gta6BlipType.SAFEHOUSE -> R.drawable.gta6_blip_safehouse
        Gta6BlipType.COLLECTIBLE -> R.drawable.gta6_blip_collectible
        Gta6BlipType.CUSTOM_WAYPOINT -> R.drawable.gta6_blip_custom_waypoint
    }

    fun hazardDrawableRes(type: HazardType): Int = when (type) {
        HazardType.POLICE -> R.drawable.gta6_blip_haz_police
        HazardType.TRAFFIC_JAM -> R.drawable.gta6_blip_haz_jam
        HazardType.ROADWORKS -> R.drawable.gta6_blip_haz_roadworks
        HazardType.ACCIDENT -> R.drawable.gta6_blip_haz_accident
    }

    private fun loadSprite(context: Context, resId: Int): Bitmap? {
        spriteCache[resId]?.let { return it }
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val bmp = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
        spriteCache[resId] = bmp
        return bmp
    }

    fun getBlipIcon(
        context: Context,
        blip: Gta6Blip,
        isSelected: Boolean,
        isMicro: Boolean
    ): BitmapDescriptor {
        val effectiveMicro = isMicro && !isSelected &&
            blip.type != Gta6BlipType.MAIN_STORY &&
            blip.type != Gta6BlipType.CUSTOM_WAYPOINT &&
            blip.type != Gta6BlipType.SINOPEC_STATION

        val key = "${blip.type.name}_${blip.isNew}_${blip.isTimeSensitive}_${isSelected}_${effectiveMicro}"
        cache[key]?.let { return it }

        val density = context.resources.displayMetrics.density
        val bitmap = if (effectiveMicro) {
            renderMicroBlip(blip, density)
        } else {
            renderFullBlip(context, blip, isSelected, density)
        }

        val descriptor = BitmapDescriptorFactory.fromBitmap(bitmap)
        cache[key] = descriptor
        return descriptor
    }

    fun getPlayerChevronIcon(context: Context): BitmapDescriptor {
        cache["PLAYER_CHEVRON"]?.let { return it }
        val density = context.resources.displayMetrics.density
        val size = (72f * density).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        // Forward radar field-of-view cone (subtle GTA 6 translucent white/pink wedge)
        val fovPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(52, 255, 255, 255)
            style = Paint.Style.FILL
        }
        val coneRect = RectF(cx - 30f * density, cy - 32f * density, cx + 30f * density, cy + 28f * density)
        c.drawArc(coneRect, -128f, 76f, true, fovPaint)

        // Outer soft neon-pink halo pulse ring around player center
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 255, 59, 154)
            style = Paint.Style.FILL
        }
        c.drawCircle(cx, cy, 16.5f * density, haloPaint)

        // Classic GTA 6 Crisp White Directional Chevron Arrow with thick matte-black border
        val arrowPath = Path().apply {
            moveTo(cx, cy - 17.5f * density)
            lineTo(cx + 13.5f * density, cy + 13.5f * density)
            lineTo(cx, cy + 6.8f * density)
            lineTo(cx - 13.5f * density, cy + 13.5f * density)
            close()
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A0C10")
            style = Paint.Style.STROKE
            strokeWidth = 3.8f * density
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        c.drawPath(arrowPath, strokePaint)
        c.drawPath(arrowPath, fillPaint)

        val descriptor = BitmapDescriptorFactory.fromBitmap(bmp)
        cache["PLAYER_CHEVRON"] = descriptor
        return descriptor
    }

    /**
     * Crisp GTA 6 Traffic Signal Junction Blip for real OSM traffic lights along route
     */
    fun getTrafficLightIcon(context: Context): BitmapDescriptor {
        cache["TRAFFIC_LIGHT_BLIP"]?.let { return it }
        val d = context.resources.displayMetrics.density
        val size = (24f * d).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#11151D")
            style = Paint.Style.FILL
        }
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * d
        }
        val box = RectF(cx - 5.5f * d, cy - 9.2f * d, cx + 5.5f * d, cy + 9.2f * d)
        c.drawRoundRect(box, 3f * d, 3f * d, bg)
        c.drawRoundRect(box, 3f * d, 3f * d, rim)

        val dotR = 2.0f * d
        c.drawCircle(cx, cy - 5.0f * d, dotR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF3B4F") })
        c.drawCircle(cx, cy, dotR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBBF24") })
        c.drawCircle(cx, cy + 5.0f * d, dotR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#34D399") })

        val desc = BitmapDescriptorFactory.fromBitmap(bmp)
        cache["TRAFFIC_LIGHT_BLIP"] = desc
        return desc
    }

    /**
     * Crisp GTA 6 HK Transport Dept Live CCTV Camera Marker (authentic GTA 6 Camera sprite)
     */
    fun getCctvCameraIcon(context: Context): BitmapDescriptor {
        cache["HK_CCTV_BLIP"]?.let { return it }
        val d = context.resources.displayMetrics.density
        val size = (34f * d).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(90, 56, 189, 248)
            style = Paint.Style.FILL
        }
        c.drawCircle(cx, cy, 14.5f * d, glow)

        val sprite = loadSprite(context, R.drawable.gta6_blip_cctv)
        if (sprite != null) {
            val pad = (4f * d).toInt()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            c.drawBitmap(sprite, null, Rect(pad, pad, size - pad, size - pad), paint)
        }

        val desc = BitmapDescriptorFactory.fromBitmap(bmp)
        cache["HK_CCTV_BLIP"] = desc
        return desc
    }

    /**
     * Prominent GTA 6 Neon-Pink Teardrop Push-Pin (大頭針) for searched / tapped destinations (e.g. IFC).
     * Anchored at bottom tip (0.5f, 1.0f) so the pin point lands accurately on the building!
     */
    fun getSelectedPinIcon(context: Context): BitmapDescriptor {
        cache["SELECTED_BIG_PIN"]?.let { return it }
        val d = context.resources.displayMetrics.density
        val w = (46f * d).toInt()
        val h = (58f * d).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = w / 2f
        val headY = 20f * d
        val headR = 15.5f * d
        val tipY = h - 5f * d

        // Ground shadow ellipse right under the pin tip
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 0, 0, 0)
            style = Paint.Style.FILL
        }
        c.drawOval(RectF(cx - 10f * d, tipY - 2.6f * d, cx + 10f * d, tipY + 3.0f * d), shadow)

        // Neon pink soft aura behind pin head
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(85, 255, 59, 154)
            style = Paint.Style.FILL
        }
        c.drawCircle(cx, headY, headR + 4.5f * d, glow)

        // Classic teardrop push-pin path
        val pinPath = Path().apply {
            moveTo(cx, tipY)
            cubicTo(cx - headR * 0.42f, tipY - 12f * d, cx - headR, headY + headR * 0.65f, cx - headR, headY)
            arcTo(RectF(cx - headR, headY - headR, cx + headR, headY + headR), 180f, 180f, false)
            cubicTo(cx + headR, headY + headR * 0.65f, cx + headR * 0.42f, tipY - 12f * d, cx, tipY)
            close()
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A0C10")
            style = Paint.Style.STROKE
            strokeWidth = 3.0f * d
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF3B9A")
            style = Paint.Style.FILL
        }
        c.drawPath(pinPath, strokePaint)
        c.drawPath(pinPath, fillPaint)

        // Crisp dark inner circle + white pinpoint center
        val innerDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#11141B")
            style = Paint.Style.FILL
        }
        c.drawCircle(cx, headY, 6.8f * d, innerDark)

        val innerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        c.drawCircle(cx, headY, 3.0f * d, innerDot)

        val desc = BitmapDescriptorFactory.fromBitmap(bmp)
        cache["SELECTED_BIG_PIN"] = desc
        return desc
    }

    /**
     * Crisp GTA 6 Road Hazard Map Icons (Official GTA 6 Sprites with Proximity Glow Halo)
     */
    fun getHazardIcon(context: Context, type: HazardType): BitmapDescriptor {
        val key = "HAZARD_${type.name}"
        cache[key]?.let { return it }
        val d = context.resources.displayMetrics.density
        val size = (44f * d).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        val rimHex = when (type) {
            HazardType.POLICE -> "#3B82F6"
            HazardType.TRAFFIC_JAM -> "#FFB800"
            HazardType.ROADWORKS -> "#FF7A1A"
            HazardType.ACCIDENT -> "#EF4444"
        }

        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.parseColor(rimHex)
            alpha = 105
            style = Paint.Style.FILL
        }
        c.drawCircle(cx, cy, 18.5f * d, glow)

        val sprite = loadSprite(context, hazardDrawableRes(type))
        if (sprite != null) {
            val pad = (4.5f * d).toInt()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            c.drawBitmap(sprite, null, Rect(pad, pad, size - pad, size - pad), paint)
        }

        if (type == HazardType.POLICE) {
            c.drawCircle(cx - 5f * d, 6f * d, 3.2f * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.parseColor("#FF2A42") })
            c.drawCircle(cx + 5f * d, 6f * d, 3.2f * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.parseColor("#3B82F6") })
        }

        val desc = BitmapDescriptorFactory.fromBitmap(bmp)
        cache[key] = desc
        return desc
    }

    private fun renderMicroBlip(blip: Gta6Blip, density: Float): Bitmap {
        val size = (16f * density).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        val dotColor = when (blip.type) {
            Gta6BlipType.CUSTOM_WAYPOINT ->
                Color.parseColor("#3AE0D6")
            Gta6BlipType.MAIN_STORY, Gta6BlipType.OPTIONAL_STORY ->
                Color.parseColor("#FF3B9A")
            Gta6BlipType.SIDE_ERRAND, Gta6BlipType.NIGHTLIFE_CLUB ->
                Color.parseColor("#A855F7")
            Gta6BlipType.SAFEHOUSE ->
                Color.parseColor("#34D399")
            Gta6BlipType.POLICE_VCPD ->
                Color.parseColor("#3B82F6")
            Gta6BlipType.HOSPITAL ->
                Color.parseColor("#F87171")
            Gta6BlipType.SINOPEC_STATION, Gta6BlipType.GAS_STATION ->
                Color.parseColor("#F5F8FC")
            else -> Color.parseColor("#E5E9F0")
        }

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A0D12")
            style = Paint.Style.FILL
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dotColor
            style = Paint.Style.FILL
        }
        c.drawCircle(cx, cy, 5.5f * density, rimPaint)
        c.drawCircle(cx, cy, 3.8f * density, fillPaint)
        return bmp
    }

    private fun renderFullBlip(context: Context, blip: Gta6Blip, isSelected: Boolean, density: Float): Bitmap {
        val baseDp = if (isSelected) 48f else 40f
        val size = (baseDp * density).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val r = (if (isSelected) 16.5f else 14f) * density

        // Selection or Waypoint outer glow halo (Tiffany Blue for Waypoints, Vice Pink for selected POIs)
        if (blip.type == Gta6BlipType.CUSTOM_WAYPOINT) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.argb(115, 58, 224, 214)
                style = Paint.Style.FILL
            }
            c.drawCircle(cx, cy, r + 5.5f * density, glowPaint)
        } else if (isSelected) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.argb(115, 255, 59, 154)
                style = Paint.Style.FILL
            }
            c.drawCircle(cx, cy, r + 5.5f * density, glowPaint)
        } else {
            // Subtle drop shadow under the authentic GTA 6 sprite
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.argb(120, 0, 0, 0)
                style = Paint.Style.FILL
            }
            c.drawCircle(cx, cy + 1.6f * density, r * 0.96f, shadowPaint)
        }

        // Draw the authentic high-res GTA 6 Map Icon sprite!
        val sprite = loadSprite(context, blipDrawableRes(blip.type))
        if (sprite != null) {
            val pad = (if (isSelected) 5.5f else 4.5f) * density
            val dst = Rect(pad.toInt(), pad.toInt(), (size - pad).toInt(), (size - pad).toInt())
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            c.drawBitmap(sprite, null, dst, paint)
        }

        // GTA 6 Orange Discovery Diamond (Top-Right)
        if (blip.isNew) {
            drawOrangeDiamondBadge(c, cx + r * 0.82f, cy - r * 0.82f, 4.4f * density, density)
        }

        // GTA 6 Time-Sensitive Hourglass Badge (Bottom-Right)
        if (blip.isTimeSensitive) {
            drawHourglassBadge(c, cx + r * 0.80f, cy + r * 0.80f, 5.2f * density, density)
        }

        return bmp
    }

    private fun drawOrangeDiamondBadge(c: Canvas, cx: Float, cy: Float, r: Float, d: Float) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A0C10")
            style = Paint.Style.STROKE
            strokeWidth = 2.0f * d
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF7A1A")
            style = Paint.Style.FILL
        }
        c.drawPath(path, outline)
        c.drawPath(path, fill)
    }

    private fun drawHourglassBadge(c: Canvas, cx: Float, cy: Float, r: Float, d: Float) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E1117")
            style = Paint.Style.FILL
        }
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FACC15")
            style = Paint.Style.STROKE
            strokeWidth = 1.1f * d
        }
        c.drawCircle(cx, cy, r, bg)
        c.drawCircle(cx, cy, r, rim)

        val sand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FACC15")
            style = Paint.Style.FILL
        }
        val hs = r * 0.52f
        val glass = Path().apply {
            moveTo(cx - hs, cy - hs)
            lineTo(cx + hs, cy - hs)
            lineTo(cx, cy)
            lineTo(cx + hs, cy + hs)
            lineTo(cx - hs, cy + hs)
            lineTo(cx, cy)
            close()
        }
        c.drawPath(glass, sand)
    }
}
