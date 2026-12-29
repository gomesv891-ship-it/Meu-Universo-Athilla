package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ShoppingCategory
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark

private fun DrawScope.drawShoppingHeart(center: Offset, size: Float): Path {
    val w = size
    val h = size * 0.90f
    val x = center.x
    val y = center.y
    return Path().apply {
        moveTo(x, y + h * 0.45f)
        cubicTo(x - w * 0.58f, y + h * 0.05f, x - w * 0.56f, y - h * 0.46f, x, y - h * 0.14f)
        cubicTo(x + w * 0.56f, y - h * 0.46f, x + w * 0.58f, y + h * 0.05f, x, y + h * 0.45f)
        close()
    }
}

/**
 * Shopping bag with golden heart icon matching the Athilla Compras reference
 * (used in the bottom navigation dock and Compras hero header).
 */
@Composable
fun ShoppingBagHeartIcon(
    size: Dp = 32.dp,
    goldOutline: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.075f
        val outlineBrush = if (goldOutline) {
            Brush.linearGradient(listOf(GoldLight, GoldBright, GoldRich))
        } else {
            Brush.linearGradient(listOf(InkNavyDark, Color(0xFF1A3A7E)))
        }

        // Bag body (slight rounded trapezoid)
        val bagPath = Path().apply {
            moveTo(w * 0.18f, h * 0.34f)
            lineTo(w * 0.82f, h * 0.34f)
            lineTo(w * 0.88f, h * 0.83f)
            quadraticTo(w * 0.88f, h * 0.92f, w * 0.78f, h * 0.92f)
            lineTo(w * 0.22f, h * 0.92f)
            quadraticTo(w * 0.12f, h * 0.92f, w * 0.12f, h * 0.83f)
            close()
        }

        // Subtle inner fill for depth
        drawPath(
            path = bagPath,
            color = if (goldOutline) Color(0xFF0A2460) else Color(0xFFF6F8FE)
        )

        // Curved bag handle
        val handlePath = Path().apply {
            moveTo(w * 0.33f, h * 0.34f)
            cubicTo(
                w * 0.33f, h * 0.09f,
                w * 0.67f, h * 0.09f,
                w * 0.67f, h * 0.34f
            )
        }
        drawPath(
            path = handlePath,
            brush = outlineBrush,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Bag border
        drawPath(
            path = bagPath,
            brush = outlineBrush,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Warm puffy golden heart centered on the bag
        val heartPath = drawShoppingHeart(Offset(w * 0.50f, h * 0.64f), w * 0.34f)
        drawPath(
            path = heartPath,
            brush = Brush.verticalGradient(listOf(GoldLight, GoldBright, GoldRich))
        )
        drawPath(
            path = heartPath,
            color = GoldDeep.copy(alpha = 0.45f),
            style = Stroke(width = w * 0.025f, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun TabClipboardIcon(size: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.075f
        // Board
        drawRoundRect(
            color = InkNavyDark,
            topLeft = Offset(w * 0.18f, h * 0.18f),
            size = Size(w * 0.64f, h * 0.74f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = stroke)
        )
        // Top clip
        drawRoundRect(
            color = Color(0xFFFFF4D2),
            topLeft = Offset(w * 0.34f, h * 0.10f),
            size = Size(w * 0.32f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawRoundRect(
            color = InkNavyDark,
            topLeft = Offset(w * 0.34f, h * 0.10f),
            size = Size(w * 0.32f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = stroke * 0.9f)
        )
        // Golden check 1 + line
        val c1 = Path().apply {
            moveTo(w * 0.29f, h * 0.46f)
            lineTo(w * 0.36f, h * 0.53f)
            lineTo(w * 0.47f, h * 0.40f)
        }
        drawPath(c1, color = GoldRich, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(InkNavyDark, Offset(w * 0.54f, h * 0.46f), Offset(w * 0.71f, h * 0.46f), strokeWidth = stroke, cap = StrokeCap.Round)

        // Check 2 + line
        val c2 = Path().apply {
            moveTo(w * 0.29f, h * 0.68f)
            lineTo(w * 0.36f, h * 0.75f)
            lineTo(w * 0.47f, h * 0.62f)
        }
        drawPath(c2, color = InkNavyDark, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(InkNavyDark, Offset(w * 0.54f, h * 0.68f), Offset(w * 0.71f, h * 0.68f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun TabInventoryCubeIcon(size: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.075f
        val cx = w * 0.50f
        val top = Offset(cx, h * 0.12f)
        val topLeft = Offset(w * 0.16f, h * 0.31f)
        val topRight = Offset(w * 0.84f, h * 0.31f)
        val center = Offset(cx, h * 0.50f)
        val botLeft = Offset(w * 0.16f, h * 0.69f)
        val botRight = Offset(w * 0.84f, h * 0.69f)
        val bottom = Offset(cx, h * 0.88f)

        val outer = Path().apply {
            moveTo(top.x, top.y)
            lineTo(topRight.x, topRight.y)
            lineTo(botRight.x, botRight.y)
            lineTo(bottom.x, bottom.y)
            lineTo(botLeft.x, botLeft.y)
            lineTo(topLeft.x, topLeft.y)
            close()
        }
        drawPath(outer, color = Color(0xFFE7EEFC))
        drawPath(outer, color = InkNavyDark, style = Stroke(width = stroke, join = StrokeJoin.Round))
        drawLine(InkNavyDark, topLeft, center, strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(InkNavyDark, topRight, center, strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(InkNavyDark, center, bottom, strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun TabHistoryClockIcon(size: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.08f
        drawArc(
            color = InkNavyDark,
            startAngle = -140f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Arrow head on left-top
        val arrow = Path().apply {
            moveTo(w * 0.14f, h * 0.25f)
            lineTo(w * 0.14f, h * 0.44f)
            lineTo(w * 0.33f, h * 0.42f)
        }
        drawPath(arrow, color = InkNavyDark, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Clock hands
        drawLine(InkNavyDark, Offset(w * 0.50f, h * 0.32f), Offset(w * 0.50f, h * 0.52f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(InkNavyDark, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.66f, h * 0.60f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun TabRestockBellIcon(size: Dp = 26.dp, showDot: Boolean = true) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.075f
        val bell = Path().apply {
            moveTo(w * 0.50f, h * 0.16f)
            cubicTo(w * 0.28f, h * 0.16f, w * 0.24f, h * 0.38f, w * 0.24f, h * 0.58f)
            lineTo(w * 0.15f, h * 0.72f)
            lineTo(w * 0.85f, h * 0.72f)
            lineTo(w * 0.76f, h * 0.58f)
            cubicTo(w * 0.76f, h * 0.38f, w * 0.72f, h * 0.16f, w * 0.50f, h * 0.16f)
            close()
        }
        drawPath(bell, color = Color(0xFFEAF0FD))
        drawPath(bell, color = InkNavyDark, style = Stroke(width = stroke, join = StrokeJoin.Round))
        drawArc(
            color = InkNavyDark,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.39f, h * 0.68f),
            size = Size(w * 0.22f, h * 0.18f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        if (showDot) {
            drawCircle(
                brush = Brush.radialGradient(listOf(GoldLight, GoldBright, GoldRich)),
                radius = w * 0.13f,
                center = Offset(w * 0.78f, h * 0.24f)
            )
        }
    }
}

@Composable
fun ShoppingCategoryIcon(
    category: String,
    size: Dp = 36.dp
) {
    when (category) {
        ShoppingCategory.FRALDAS -> DiaperIcon(size = size)
        ShoppingCategory.FARMACIA -> MedicineBottleIcon(size = size)
        ShoppingCategory.HIGIENE -> LotionPumpIcon(size = size)
        ShoppingCategory.ROUPINHAS -> BabyOnesieIcon(size = size)
        ShoppingCategory.ALIMENTACAO -> BabyFoodJarIcon(size = size)
        ShoppingCategory.ENXOVAL -> FoldedBlanketsIcon(size = size)
        ShoppingCategory.BRINQUEDOS -> GoldenTeddyIcon(size = size)
        else -> ThreeDotsCategoryIcon(size = size)
    }
}

@Composable
fun LotionPumpIcon(size: Dp = 36.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.065f
        // Pump neck & spout
        drawLine(InkNavyDark, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.32f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(InkNavyDark, Offset(w * 0.38f, h * 0.14f), Offset(w * 0.66f, h * 0.14f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(InkNavyDark, Offset(w * 0.66f, h * 0.14f), Offset(w * 0.72f, h * 0.20f), strokeWidth = stroke, cap = StrokeCap.Round)
        // Bottle body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFF8D6), Color(0xFFFFE598))),
            topLeft = Offset(w * 0.26f, h * 0.32f),
            size = Size(w * 0.48f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        drawRoundRect(
            color = InkNavyDark,
            topLeft = Offset(w * 0.26f, h * 0.32f),
            size = Size(w * 0.48f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = stroke)
        )
        // Subtle glossy oval
        drawOval(
            color = Color.White.copy(alpha = 0.65f),
            topLeft = Offset(w * 0.34f, h * 0.40f),
            size = Size(w * 0.11f, h * 0.24f)
        )
    }
}

@Composable
fun WipesPackIcon(size: Dp = 36.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.055f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF9DD5FF), Color(0xFF58A6EE))),
            topLeft = Offset(w * 0.10f, h * 0.28f),
            size = Size(w * 0.80f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        drawRoundRect(
            color = Color(0xFF235FA8),
            topLeft = Offset(w * 0.10f, h * 0.28f),
            size = Size(w * 0.80f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = stroke)
        )
        // White top flap
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.28f, h * 0.35f),
            size = Size(w * 0.44f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        val heart = drawShoppingHeart(Offset(w * 0.50f, h * 0.52f), w * 0.22f)
        drawPath(heart, brush = Brush.verticalGradient(listOf(GoldLight, GoldBright, GoldRich)))
    }
}

@Composable
fun BabyShampooIcon(size: Dp = 36.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.055f
        // Golden cap
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(GoldLight, GoldRich)),
            topLeft = Offset(w * 0.38f, h * 0.10f),
            size = Size(w * 0.24f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        // Pearl cream body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFFBF0), Color(0xFFF6E7CE))),
            topLeft = Offset(w * 0.26f, h * 0.27f),
            size = Size(w * 0.48f, h * 0.63f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        drawRoundRect(
            color = Color(0xFFD2B790),
            topLeft = Offset(w * 0.26f, h * 0.27f),
            size = Size(w * 0.48f, h * 0.63f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = Stroke(width = stroke)
        )
        val heart = drawShoppingHeart(Offset(w * 0.50f, h * 0.58f), w * 0.24f)
        drawPath(heart, color = Color(0xFF7CB9F0))
    }
}

@Composable
fun BabyOnesieIcon(size: Dp = 36.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.065f
        val body = Path().apply {
            moveTo(w * 0.34f, h * 0.16f)
            quadraticTo(w * 0.50f, h * 0.28f, w * 0.66f, h * 0.16f)
            lineTo(w * 0.88f, h * 0.30f)
            lineTo(w * 0.78f, h * 0.46f)
            lineTo(w * 0.70f, h * 0.42f)
            lineTo(w * 0.70f, h * 0.70f)
            quadraticTo(w * 0.68f, h * 0.86f, w * 0.50f, h * 0.88f)
            quadraticTo(w * 0.32f, h * 0.86f, w * 0.30f, h * 0.70f)
            lineTo(w * 0.30f, h * 0.42f)
            lineTo(w * 0.22f, h * 0.46f)
            lineTo(w * 0.12f, h * 0.30f)
            close()
        }
        drawPath(body, color = Color(0xFFEEF4FF))
        drawPath(body, color = InkNavyDark, style = Stroke(width = stroke, join = StrokeJoin.Round))
        val heart = drawShoppingHeart(Offset(w * 0.50f, h * 0.52f), w * 0.23f)
        drawPath(heart, brush = Brush.verticalGradient(listOf(GoldLight, GoldBright, GoldRich)))
    }
}

@Composable
fun BabyFoodJarIcon(size: Dp = 36.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.065f
        // Jar body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFF0A6), Color(0xFFF6C647))),
            topLeft = Offset(w * 0.22f, h * 0.32f),
            size = Size(w * 0.56f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        drawRoundRect(
            color = InkNavyDark,
            topLeft = Offset(w * 0.22f, h * 0.32f),
            size = Size(w * 0.56f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = Stroke(width = stroke)
        )
        // Lid
        drawRoundRect(
            color = Color(0xFFD6E4FA),
            topLeft = Offset(w * 0.26f, h * 0.18f),
            size = Size(w * 0.48f, h * 0.15f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawRoundRect(
            color = InkNavyDark,
            topLeft = Offset(w * 0.26f, h * 0.18f),
            size = Size(w * 0.48f, h * 0.15f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = stroke)
        )
        // Spoon sticking out diagonally
        drawLine(
            color = GoldDeep,
            start = Offset(w * 0.58f, h * 0.52f),
            end = Offset(w * 0.88f, h * 0.18f),
            strokeWidth = stroke * 1.1f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun FoldedBlanketsIcon(size: Dp = 36.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.065f
        val layers = listOf(
            Triple(h * 0.64f, Color(0xFFBFD7FA), w * 0.72f),
            Triple(h * 0.44f, Color(0xFFE6F0FF), w * 0.72f),
            Triple(h * 0.24f, Color(0xFFD3E4FC), w * 0.66f)
        )
        layers.forEach { (topY, fill, width) ->
            val left = (w - width) / 2f
            drawRoundRect(
                color = fill,
                topLeft = Offset(left, topY),
                size = Size(width, h * 0.21f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )
            drawRoundRect(
                color = InkNavyDark,
                topLeft = Offset(left, topY),
                size = Size(width, h * 0.21f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                style = Stroke(width = stroke)
            )
        }
    }
}

@Composable
fun GoldenTeddyIcon(size: Dp = 36.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.06f
        val bearFill = Brush.verticalGradient(listOf(Color(0xFFFFE598), Color(0xFFE8B03C)))
        // Ears
        drawCircle(brush = bearFill, radius = w * 0.12f, center = Offset(w * 0.28f, h * 0.24f))
        drawCircle(color = InkNavyDark, radius = w * 0.12f, center = Offset(w * 0.28f, h * 0.24f), style = Stroke(stroke))
        drawCircle(brush = bearFill, radius = w * 0.12f, center = Offset(w * 0.72f, h * 0.24f))
        drawCircle(color = InkNavyDark, radius = w * 0.12f, center = Offset(w * 0.72f, h * 0.24f), style = Stroke(stroke))
        // Body
        drawOval(brush = bearFill, topLeft = Offset(w * 0.24f, h * 0.54f), size = Size(w * 0.52f, h * 0.36f))
        drawOval(color = InkNavyDark, topLeft = Offset(w * 0.24f, h * 0.54f), size = Size(w * 0.52f, h * 0.36f), style = Stroke(stroke))
        // Head
        drawCircle(brush = bearFill, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.40f))
        drawCircle(color = InkNavyDark, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.40f), style = Stroke(stroke))
        // Snout & eyes
        drawOval(color = Color(0xFFFFF5D4), topLeft = Offset(w * 0.39f, h * 0.41f), size = Size(w * 0.22f, h * 0.14f))
        drawCircle(color = InkNavyDark, radius = w * 0.035f, center = Offset(w * 0.41f, h * 0.36f))
        drawCircle(color = InkNavyDark, radius = w * 0.035f, center = Offset(w * 0.59f, h * 0.36f))
        drawCircle(color = InkNavyDark, radius = w * 0.04f, center = Offset(w * 0.50f, h * 0.45f))
    }
}

@Composable
fun ThreeDotsCategoryIcon(size: Dp = 36.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = w * 0.085f
        drawCircle(InkNavyDark, radius = r, center = Offset(w * 0.24f, h * 0.50f))
        drawCircle(InkNavyDark, radius = r, center = Offset(w * 0.50f, h * 0.50f))
        drawCircle(InkNavyDark, radius = r, center = Offset(w * 0.76f, h * 0.50f))
    }
}

/**
 * Shows either the user's real product photo or a charming illustrative baby-product icon
 * matched to the product name and category.
 */
@Composable
fun ProductVisualThumbnail(
    name: String,
    category: String,
    photoUri: String?,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    if (!photoUri.isNullOrBlank()) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFEEF3FF))
                .border(1.dp, GoldRich.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = photoUri,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        }
        return
    }

    val lower = name.lowercase()
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        when {
            lower.contains("lenço") || lower.contains("lenco") || lower.contains("toalha umedecida") ->
                WipesPackIcon(size = size)
            lower.contains("shampoo") || lower.contains("xampu") || lower.contains("sabonete") ->
                BabyShampooIcon(size = size)
            lower.contains("hidratante") || lower.contains("loção") || lower.contains("locao") || lower.contains("pomada") ->
                LotionPumpIcon(size = size)
            lower.contains("fralda") ->
                DiaperIcon(size = size)
            else ->
                ShoppingCategoryIcon(category = category, size = size)
        }
    }
}
