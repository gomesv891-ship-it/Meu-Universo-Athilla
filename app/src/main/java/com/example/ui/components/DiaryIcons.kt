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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.NightNavy

@Composable
private fun DiaryRefIcon(
    @DrawableRes resId: Int,
    size: Dp,
    contentDescription: String? = null
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(size)
    )
}

@Composable
fun DiaryMemoriesStackIcon(size: Dp = 28.dp) =
    DiaryRefIcon(R.drawable.ic_diary_memories_stack, size)

@Composable
fun DiaryBlueCameraIcon(size: Dp = 28.dp) =
    DiaryRefIcon(R.drawable.ic_diary_blue_camera, size)

@Composable
fun DiaryCalendarStarIcon(size: Dp = 28.dp) =
    DiaryRefIcon(R.drawable.ic_diary_cal_star, size)

@Composable
fun DiaryCategoryPhotosIcon(size: Dp = 32.dp) =
    DiaryRefIcon(R.drawable.ic_diary_cat_photos, size)

@Composable
fun DiaryCategoryMomentsIcon(size: Dp = 32.dp) =
    DiaryRefIcon(R.drawable.ic_diary_cat_moments, size)

@Composable
fun DiaryCategoryFirstsIcon(size: Dp = 32.dp) =
    DiaryRefIcon(R.drawable.ic_diary_cat_firsts, size)

@Composable
fun DiaryCategoryDatesIcon(size: Dp = 32.dp) =
    DiaryRefIcon(R.drawable.ic_diary_cat_dates, size)

@Composable
fun DiaryCategoryVideosIcon(size: Dp = 32.dp) =
    DiaryRefIcon(R.drawable.ic_diary_cat_videos, size)

@Composable
fun DiaryCategoryNotesIcon(size: Dp = 32.dp) =
    DiaryRefIcon(R.drawable.ic_diary_cat_notes, size)

/**
 * Small golden crown perched atop the round Nossa História profile frame.
 */
@Composable
fun GoldenCrownBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.86f)
            lineTo(w * 0.08f, h * 0.34f)
            lineTo(w * 0.32f, h * 0.56f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.56f)
            lineTo(w * 0.92f, h * 0.34f)
            lineTo(w * 0.86f, h * 0.86f)
            close()
        }
        // Soft golden glow
        drawCircle(
            brush = Brush.radialGradient(
                listOf(GoldBright.copy(alpha = 0.45f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.52f),
                radius = w * 0.56f
            )
        )
        drawPath(
            path,
            brush = Brush.verticalGradient(listOf(GoldLight, GoldBright, GoldRich))
        )
        drawPath(
            path,
            color = GoldDeep,
            style = Stroke(width = w * 0.04f, join = StrokeJoin.Round)
        )
        // Crown tip pearls
        listOf(
            Offset(w * 0.08f, h * 0.30f),
            Offset(w * 0.50f, h * 0.14f),
            Offset(w * 0.92f, h * 0.30f)
        ).forEach { pt ->
            drawCircle(GoldLight, radius = w * 0.068f, center = pt)
            drawCircle(GoldDeep, radius = w * 0.068f, center = pt, style = Stroke(w * 0.018f))
        }
    }
}

/**
 * Golden silk ribbon bow perched on the top-left corner of the tilted Polaroid monthly cover card.
 */
@Composable
fun GoldenRibbonBow(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left tail & right tail
        val leftTail = Path().apply {
            moveTo(w * 0.44f, h * 0.44f)
            quadraticTo(w * 0.24f, h * 0.64f, w * 0.14f, h * 0.92f)
            lineTo(w * 0.30f, h * 0.82f)
            quadraticTo(w * 0.40f, h * 0.64f, w * 0.50f, h * 0.48f)
            close()
        }
        val rightTail = Path().apply {
            moveTo(w * 0.52f, h * 0.44f)
            quadraticTo(w * 0.68f, h * 0.58f, w * 0.84f, h * 0.70f)
            lineTo(w * 0.72f, h * 0.78f)
            quadraticTo(w * 0.58f, h * 0.64f, w * 0.48f, h * 0.48f)
            close()
        }
        // Left loop & right loop
        val leftLoop = Path().apply {
            moveTo(w * 0.48f, h * 0.40f)
            cubicTo(w * 0.18f, h * 0.18f, w * 0.02f, h * 0.48f, w * 0.26f, h * 0.56f)
            cubicTo(w * 0.36f, h * 0.58f, w * 0.44f, h * 0.48f, w * 0.48f, h * 0.42f)
            close()
        }
        val rightLoop = Path().apply {
            moveTo(w * 0.50f, h * 0.38f)
            cubicTo(w * 0.58f, h * 0.06f, w * 0.96f, h * 0.14f, w * 0.84f, h * 0.40f)
            cubicTo(w * 0.78f, h * 0.50f, w * 0.62f, h * 0.46f, w * 0.50f, h * 0.42f)
            close()
        }

        val goldBrush = Brush.linearGradient(
            listOf(GoldLight, GoldBright, GoldRich, GoldDeep),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        listOf(leftTail, rightTail, leftLoop, rightLoop).forEach { p ->
            drawPath(p, brush = goldBrush)
            drawPath(p, color = GoldDeep.copy(alpha = 0.75f), style = Stroke(w * 0.026f, join = StrokeJoin.Round))
        }
        // Center silk knot
        drawCircle(
            brush = Brush.radialGradient(listOf(GoldLight, GoldBright, GoldDeep)),
            radius = w * 0.12f,
            center = Offset(w * 0.49f, h * 0.41f)
        )
    }
}

/**
 * Golden-rimmed clock icon next to the "Linha do Tempo" heading.
 */
@Composable
fun TimelineClockIcon(size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension * 0.42f
        drawCircle(color = NightNavy, radius = r, center = c)
        drawCircle(
            brush = Brush.linearGradient(listOf(GoldLight, GoldBright, GoldRich)),
            radius = r,
            center = c,
            style = Stroke(width = this.size.minDimension * 0.11f)
        )
        drawLine(
            color = GoldLight,
            start = c,
            end = Offset(c.x, c.y - r * 0.54f),
            strokeWidth = this.size.minDimension * 0.09f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldLight,
            start = c,
            end = Offset(c.x + r * 0.46f, c.y + r * 0.12f),
            strokeWidth = this.size.minDimension * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Puffy 3D golden heart accent used inside Nossa História & Polaroid stamp.
 */
@Composable
fun PuffyGoldHeartIcon(size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.88f)
            cubicTo(w * 0.10f, h * 0.58f, w * 0.04f, h * 0.22f, w * 0.30f, h * 0.14f)
            cubicTo(w * 0.42f, h * 0.10f, w * 0.50f, h * 0.24f, w * 0.50f, h * 0.30f)
            cubicTo(w * 0.50f, h * 0.24f, w * 0.58f, h * 0.10f, w * 0.70f, h * 0.14f)
            cubicTo(w * 0.96f, h * 0.22f, w * 0.90f, h * 0.58f, w * 0.5f, h * 0.88f)
            close()
        }
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFCE2), GoldBright, GoldRich, GoldDeep),
                center = Offset(w * 0.38f, h * 0.30f),
                radius = w * 0.65f
            )
        )
        drawPath(
            path,
            color = GoldDeep.copy(alpha = 0.6f),
            style = Stroke(width = w * 0.05f, join = StrokeJoin.Round)
        )
    }
}
