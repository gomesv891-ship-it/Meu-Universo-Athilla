package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
private fun Ref3DIcon(
    @DrawableRes resId: Int,
    contentDescription: String?,
    size: Dp,
    colorFilter: ColorFilter? = null
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        colorFilter = colorFilter,
        modifier = Modifier.size(size)
    )
}

@Composable
fun CalendarHeartIcon(size: Dp = 36.dp) =
    Ref3DIcon(R.drawable.ic_ref_calendar_heart, null, size)

@Composable
fun BirthdayCakeIcon(size: Dp = 36.dp) =
    Ref3DIcon(R.drawable.ic_ref_cake, null, size)

@Composable
fun DiaryCameraIcon(size: Dp = 48.dp) =
    Ref3DIcon(R.drawable.ic_ref_diary_camera, null, size)

@Composable
fun GrowthChartIcon(size: Dp = 48.dp) =
    Ref3DIcon(R.drawable.ic_ref_growth_chart, null, size)

@Composable
fun HealthHeartIcon(size: Dp = 48.dp) =
    Ref3DIcon(R.drawable.ic_ref_health_heart, null, size)

@Composable
fun BabyBottleIcon(size: Dp = 46.dp) =
    Ref3DIcon(R.drawable.ic_ref_bottle, null, size)

/**
 * Delicate 3D-styled plate with fork & baby spoon in Athilla's navy, pearl-white, and gold palette
 * for the Refeições module.
 */
@Composable
fun MealsPlateIcon(size: Dp = 38.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = this.size.minDimension
        val cx = w * 0.50f
        val cy = h * 0.53f
        val plateR = s * 0.31f

        val navyOutline = Color(0xFF0E2B6C)
        val navyLight = Color(0xFF1F54B8)
        val strokeThin = s * 0.055f

        // Soft ambient shadow under plate
        drawCircle(
            color = Color(0x2A0B2058),
            radius = plateR * 1.06f,
            center = Offset(cx, cy + s * 0.045f)
        )

        // Left fork (navy handle + delicate prongs)
        val forkX = w * 0.145f
        val topY = h * 0.21f
        val botY = h * 0.82f
        val prongMidY = h * 0.40f
        drawLine(
            brush = Brush.verticalGradient(listOf(navyLight, navyOutline)),
            start = Offset(forkX, prongMidY),
            end = Offset(forkX, botY),
            strokeWidth = strokeThin * 1.05f,
            cap = StrokeCap.Round
        )
        // Left & right fork tines
        val tineSpread = s * 0.052f
        listOf(-tineSpread, 0f, tineSpread).forEach { dx ->
            drawLine(
                color = navyOutline,
                start = Offset(forkX + dx, topY),
                end = Offset(forkX + dx, prongMidY - s * 0.02f),
                strokeWidth = strokeThin * 0.62f,
                cap = StrokeCap.Round
            )
        }
        // Fork bridge curve
        drawLine(
            color = navyOutline,
            start = Offset(forkX - tineSpread, prongMidY - s * 0.02f),
            end = Offset(forkX + tineSpread, prongMidY - s * 0.02f),
            strokeWidth = strokeThin * 0.72f,
            cap = StrokeCap.Round
        )

        // Right baby spoon (golden bowl with navy outline + navy handle)
        val spoonX = w * 0.855f
        drawLine(
            brush = Brush.verticalGradient(listOf(navyLight, navyOutline)),
            start = Offset(spoonX, h * 0.45f),
            end = Offset(spoonX, botY),
            strokeWidth = strokeThin * 1.05f,
            cap = StrokeCap.Round
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFCE6), GoldBright, GoldRich),
                center = Offset(spoonX - s * 0.02f, h * 0.28f),
                radius = s * 0.14f
            ),
            topLeft = Offset(spoonX - s * 0.072f, h * 0.19f),
            size = androidx.compose.ui.geometry.Size(s * 0.144f, s * 0.24f)
        )
        drawOval(
            color = navyOutline,
            topLeft = Offset(spoonX - s * 0.072f, h * 0.19f),
            size = androidx.compose.ui.geometry.Size(s * 0.144f, s * 0.24f),
            style = Stroke(width = strokeThin * 0.68f)
        )

        // Pearl-white 3D plate
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFF3F6FD), Color(0xFFDDE7FA)),
                center = Offset(cx - plateR * 0.25f, cy - plateR * 0.25f),
                radius = plateR * 1.35f
            ),
            radius = plateR,
            center = Offset(cx, cy)
        )
        // Navy outer rim of plate
        drawCircle(
            brush = Brush.verticalGradient(listOf(navyLight, navyOutline)),
            radius = plateR,
            center = Offset(cx, cy),
            style = Stroke(width = strokeThin * 1.05f)
        )
        // Delicate golden inner trim ring
        drawCircle(
            brush = Brush.linearGradient(listOf(GoldLight, GoldBright, GoldRich)),
            radius = plateR * 0.70f,
            center = Offset(cx, cy),
            style = Stroke(width = strokeThin * 0.62f)
        )
        // Little golden heart centered on the plate
        val heart = drawHeartPath(Offset(cx, cy + s * 0.01f), plateR * 0.64f)
        drawPath(
            path = heart,
            brush = Brush.radialGradient(
                colors = listOf(GoldLight, GoldBright, GoldRich),
                center = Offset(cx - plateR * 0.08f, cy - plateR * 0.08f),
                radius = plateR * 0.45f
            )
        )
    }
}

@Composable
fun BabyFootprintsIcon(size: Dp = 48.dp) =
    Ref3DIcon(R.drawable.ic_ref_footprints, null, size)

@Composable
fun AgendaCalendarIcon(size: Dp = 46.dp) =
    Ref3DIcon(R.drawable.ic_ref_agenda_cal, null, size)

@Composable
fun GoldenSunIcon(size: Dp = 30.dp) =
    Ref3DIcon(R.drawable.ic_ref_sun, null, size)

@Composable
fun SleepMoonIcon(size: Dp = 38.dp) =
    Ref3DIcon(R.drawable.ic_ref_sleep_moon, null, size)

@Composable
fun DiaperIcon(size: Dp = 38.dp) =
    Ref3DIcon(R.drawable.ic_ref_diaper, null, size)

@Composable
fun BathtubIcon(size: Dp = 38.dp) =
    Ref3DIcon(R.drawable.ic_ref_bathtub, null, size)

@Composable
fun MedicineBottleIcon(size: Dp = 38.dp) =
    Ref3DIcon(R.drawable.ic_ref_medicine, null, size)

@Composable
fun VaccineSyringeIcon(size: Dp = 32.dp, tint: Color? = null) =
    Ref3DIcon(
        resId = R.drawable.ic_ref_vaccines,
        contentDescription = null,
        size = size,
        colorFilter = tint?.let { ColorFilter.tint(it) }
    )

@Composable
fun PiggyBankIcon(size: Dp = 34.dp, tint: Color? = null) =
    Ref3DIcon(
        resId = R.drawable.ic_ref_savings,
        contentDescription = null,
        size = size,
        colorFilter = tint?.let { ColorFilter.tint(it) }
    )

@Composable
fun ProfilePersonIcon(size: Dp = 30.dp, tint: Color? = null) =
    Ref3DIcon(
        resId = R.drawable.ic_ref_profile,
        contentDescription = null,
        size = size,
        colorFilter = tint?.let { ColorFilter.tint(it) }
    )

private fun DrawScope.drawHeartPath(center: Offset, size: Float): Path {
    val w = size
    val h = size * 0.90f
    val x = center.x
    val y = center.y
    return Path().apply {
        moveTo(x, y + h * 0.45f)
        cubicTo(
            x - w * 0.58f, y + h * 0.05f,
            x - w * 0.56f, y - h * 0.46f,
            x, y - h * 0.14f
        )
        cubicTo(
            x + w * 0.56f, y - h * 0.46f,
            x + w * 0.58f, y + h * 0.05f,
            x, y + h * 0.45f
        )
        close()
    }
}

private fun DrawScope.drawPuffyStarPath(center: Offset, outerRadius: Float, innerRadius: Float): Path {
    val pts = Array(10) { i ->
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = -PI / 2.0 + i * PI / 5.0
        Offset(
            center.x + (cos(angle) * r).toFloat(),
            center.y + (sin(angle) * r).toFloat()
        )
    }
    return Path().apply {
        val mid0 = Offset((pts[9].x + pts[0].x) / 2f, (pts[9].y + pts[0].y) / 2f)
        moveTo(mid0.x, mid0.y)
        for (i in 0 until 10) {
            val curr = pts[i]
            val next = pts[(i + 1) % 10]
            val mid = Offset((curr.x + next.x) / 2f, (curr.y + next.y) / 2f)
            quadraticTo(curr.x, curr.y, mid.x, mid.y)
        }
        close()
    }
}

/**
 * Luminous glowing golden outlined heart with soft radiant bloom perched on top-right of Info Card.
 */
@Composable
fun GlowingHeartAccent(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width * 0.5f, size.height * 0.52f)
        val heart = drawHeartPath(center, size.minDimension * 0.70f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(GoldBright.copy(alpha = 0.50f), GoldRich.copy(alpha = 0.18f), Color.Transparent),
                center = center,
                radius = size.minDimension * 0.58f
            )
        )
        rotate(degrees = 14f, pivot = center) {
            drawPath(
                heart,
                color = GoldBright.copy(alpha = 0.48f),
                style = Stroke(width = size.minDimension * 0.24f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
            drawPath(
                heart,
                brush = Brush.linearGradient(listOf(GoldLight, GoldBright, GoldRich)),
                style = Stroke(width = size.minDimension * 0.11f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
            drawPath(
                heart,
                color = Color(0xFFFFFCEB),
                style = Stroke(width = size.minDimension * 0.042f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Sculpted puffy 3D golden star with soft shadow, metallic bevel, top-left specular gleam, and warm halo.
 */
@Composable
fun GlowingStarAccent(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width * 0.5f, size.height * 0.52f)
        val outer = size.minDimension * 0.46f
        val inner = outer * 0.52f
        val shadowStar = drawPuffyStarPath(Offset(c.x, c.y + size.minDimension * 0.06f), outer, inner)
        val star = drawPuffyStarPath(c, outer, inner)

        // Warm golden halo bloom
        drawCircle(
            brush = Brush.radialGradient(
                listOf(GoldBright.copy(alpha = 0.55f), GoldRich.copy(alpha = 0.20f), Color.Transparent),
                center = c,
                radius = size.minDimension * 0.56f
            )
        )
        // Soft grounded drop shadow
        drawPath(shadowStar, color = Color(0x458A5200))
        // Puffy 3D golden gradient fill
        drawPath(
            star,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFCE0), GoldBright, GoldRich, GoldDeep),
                center = Offset(c.x - outer * 0.22f, c.y - outer * 0.22f),
                radius = outer * 1.35f
            )
        )
        // Glossy rim highlight
        drawPath(
            star,
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color.Transparent)),
            style = Stroke(width = size.minDimension * 0.055f, join = StrokeJoin.Round)
        )
    }
}
