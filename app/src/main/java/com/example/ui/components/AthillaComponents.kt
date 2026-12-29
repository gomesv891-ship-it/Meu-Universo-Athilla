package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightRoyal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class PearlCardTone {
    WARM_PEARL,
    COOL_TRAY
}

/**
 * Exact celestial starry night universe background sampled directly from the Athilla reference:
 * midnight navy zenith (#00103D) transitioning through luminous royal sapphire (#133D89 -> #1B4999)
 * into a soft atmospheric blue horizon (#2656AC) cushioned by billowing volumetric blue-white clouds
 * along the bottom and lower edges, scattered delicate stars, and a warm golden central dock glow.
 */
private val SkyGradientBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.00f to Color(0xFF00103D),
        0.18f to Color(0xFF061E55),
        0.32f to Color(0xFF123B86),
        0.55f to Color(0xFF1A4797),
        0.78f to Color(0xFF1C4B9D),
        0.89f to Color(0xFF2858B0),
        1.00f to Color(0xFF1E4B9E)
    )
)

private val WarmPearlFillBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.00f to Color(0xFFF9FAFE),
        0.16f to Color(0xFFE6EBFA),
        0.46f to Color(0xFFE9E7F1),
        0.78f to Color(0xFFF7EAE2),
        0.94f to Color(0xFFFEF0E3),
        1.00f to Color(0xFFFDF6EE)
    )
)

private val CoolTrayFillBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.00f to Color(0xFFF8FAFE),
        0.14f to Color(0xFFDCE4FA),
        0.55f to Color(0xFFDCE1F5),
        0.88f to Color(0xFFCCD3EB),
        1.00f to Color(0xFFF2F5FC)
    )
)

private val WarmPearlBorderBrush = Brush.verticalGradient(
    listOf(Color.White, Color(0xFFDDE5FA), Color(0xFFFFF8F0))
)

private val CoolTrayBorderBrush = Brush.verticalGradient(
    listOf(Color.White, Color(0xFFD2DDF8), Color(0xFFF6F8FE))
)

private data class CachedCloudPuff(val center: Offset, val radius: Float, val brush: Brush)
private data class CachedGoldenStar(val center: Offset, val haloRadius: Float, val haloBrush: Brush, val path: Path)
private data class CachedTinyStar(val center: Offset, val radiusPx: Float)

private fun buildGoldenStarPath(center: Offset, outerRadius: Float): Path {
    val inner = outerRadius * 0.46f
    return Path().apply {
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerRadius else inner
            val angle = -PI / 2.0 + i * PI / 5.0
            val x = center.x + (cos(angle) * r).toFloat()
            val y = center.y + (sin(angle) * r).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

@Composable
fun StarryNightBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF00103D))
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height

                    val centerGlowBrush = Brush.radialGradient(
                        colors = listOf(Color(0x383A72D4), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.58f),
                        radius = (w * 0.72f).coerceAtLeast(1f)
                    )

                    val tinyStars = listOf(
                        Triple(0.03f, 0.28f, 1.3f),
                        Triple(0.96f, 0.25f, 1.5f),
                        Triple(0.04f, 0.42f, 1.2f),
                        Triple(0.95f, 0.46f, 1.4f),
                        Triple(0.03f, 0.62f, 1.6f),
                        Triple(0.97f, 0.64f, 1.3f),
                        Triple(0.05f, 0.78f, 1.5f),
                        Triple(0.95f, 0.79f, 1.4f),
                        Triple(0.18f, 0.86f, 1.5f),
                        Triple(0.83f, 0.86f, 1.5f)
                    ).map { (fx, fy, rad) ->
                        CachedTinyStar(Offset(w * fx, h * fy), rad.dp.toPx())
                    }

                    val goldenStars = listOf(
                        Triple(0.03f, 0.36f, 4.2f),
                        Triple(0.965f, 0.34f, 4.8f),
                        Triple(0.965f, 0.56f, 4.5f),
                        Triple(0.035f, 0.72f, 5.0f),
                        Triple(0.96f, 0.82f, 4.2f)
                    ).map { (fx, fy, radDp) ->
                        val c = Offset(w * fx, h * fy)
                        val r = radDp.dp.toPx()
                        val haloR = (r * 2.2f).coerceAtLeast(1f)
                        CachedGoldenStar(
                            center = c,
                            haloRadius = haloR,
                            haloBrush = Brush.radialGradient(
                                listOf(GoldBright.copy(alpha = 0.55f), Color.Transparent),
                                center = c,
                                radius = haloR
                            ),
                            path = buildGoldenStarPath(c, r)
                        )
                    }

                    val clouds = listOf(
                        Triple(Offset(w * 0.02f, h * 0.945f), w * 0.24f, 0.92f),
                        Triple(Offset(w * 0.14f, h * 0.975f), w * 0.22f, 0.95f),
                        Triple(Offset(w * 0.07f, h * 1.005f), w * 0.25f, 0.98f),
                        Triple(Offset(w * 0.98f, h * 0.945f), w * 0.24f, 0.92f),
                        Triple(Offset(w * 0.85f, h * 0.975f), w * 0.23f, 0.95f),
                        Triple(Offset(w * 0.93f, h * 1.005f), w * 0.26f, 0.98f),
                        Triple(Offset(w * 0.32f, h * 1.015f), w * 0.22f, 0.78f),
                        Triple(Offset(w * 0.68f, h * 1.015f), w * 0.22f, 0.78f),
                        Triple(Offset(w * 0.50f, h * 1.035f), w * 0.26f, 0.70f)
                    ).map { (center, rawRadius, alpha) ->
                        val radius = rawRadius.coerceAtLeast(1f)
                        CachedCloudPuff(
                            center = center,
                            radius = radius,
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0xFFF2F4FF).copy(alpha = alpha),
                                    0.42f to Color(0xFFD5DEF8).copy(alpha = alpha * 0.88f),
                                    0.74f to Color(0xFF7D9AD9).copy(alpha = alpha * 0.55f),
                                    1.0f to Color.Transparent
                                ),
                                center = Offset(center.x, center.y - radius * 0.14f),
                                radius = radius
                            )
                        )
                    }

                    val sunburstBrush = Brush.radialGradient(
                        colors = listOf(
                            GoldBright.copy(alpha = 0.42f),
                            GoldRich.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.885f),
                        radius = (w * 0.28f).coerceAtLeast(1f)
                    )

                    val starDotColor = Color.White.copy(alpha = 0.75f)

                    onDrawBehind {
                        drawRect(brush = SkyGradientBrush)
                        drawCircle(brush = centerGlowBrush)
                        tinyStars.forEach { star ->
                            drawCircle(color = starDotColor, radius = star.radiusPx, center = star.center)
                        }
                        goldenStars.forEach { star ->
                            drawCircle(brush = star.haloBrush, radius = star.haloRadius, center = star.center)
                            drawPath(star.path, color = GoldLight)
                        }
                        clouds.forEach { puff ->
                            drawCircle(brush = puff.brush, radius = puff.radius, center = puff.center)
                        }
                        drawCircle(brush = sunburstBrush)
                    }
                }
        )

        content()
    }
}

/**
 * Sculpted 3D pearlescent card matching exact pixel-sampled gradients of the Athilla reference:
 * - WARM_PEARL: cool periwinkle-white upper pillow (#F9FAFE -> #E6EBFA) warming to champagne-peach
 *   (#F8EAE2 -> #FEF0E3) at the lower bevel (Info Card, 6 Menu Cards, Rotina de Hoje).
 * - COOL_TRAY: cool icy-lavender pearl (#F7F9FC -> #D9E2F9 -> #CED5EB -> #F2F5FC) for the outer
 *   "Registrar agora" container so the 5 warm-pearl inner buttons pop in crisp 3D relief.
 */
@Composable
fun AthillaPearlCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 14.dp,
    tone: PearlCardTone = PearlCardTone.WARM_PEARL,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val fillBrush = if (tone == PearlCardTone.WARM_PEARL) WarmPearlFillBrush else CoolTrayFillBrush
    val borderBrush = if (tone == PearlCardTone.WARM_PEARL) WarmPearlBorderBrush else CoolTrayBorderBrush

    val cardModifier = modifier
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color(0xBB030C2B),
            spotColor = Color(0xDD030C2B)
        )
        .clip(shape)
        .background(fillBrush)
        .drawWithCache {
            val cr = cornerRadius.toPx()
            val inset = 1.dp.toPx()
            val sheenHeight = (size.height * 0.30f).coerceAtLeast(1f)
            val sheenBrush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.82f), Color.Transparent),
                startY = 0f,
                endY = sheenHeight
            )
            val bounceBrush = if (tone == PearlCardTone.WARM_PEARL) {
                Brush.radialGradient(
                    listOf(Color(0x48FFE1B8), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 1.08f),
                    radius = (size.width * 0.60f).coerceAtLeast(1f)
                )
            } else {
                null
            }
            val sheenTopLeft = Offset(inset, inset)
            val sheenSize = Size((size.width - inset * 2f).coerceAtLeast(0f), sheenHeight)
            val sheenCorner = CornerRadius(cr, cr)

            onDrawBehind {
                drawRoundRect(
                    brush = sheenBrush,
                    topLeft = sheenTopLeft,
                    size = sheenSize,
                    cornerRadius = sheenCorner
                )
                if (bounceBrush != null) {
                    drawCircle(brush = bounceBrush)
                }
            }
        }
        .border(
            width = 1.5.dp,
            brush = borderBrush,
            shape = shape
        )
        .let { base ->
            if (onClick != null) base.clickable(onClick = onClick) else base
        }

    Column(
        modifier = cardModifier,
        content = content
    )
}

@Composable
fun SubScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onAddClick: (() -> Unit)? = null,
    addContentDescription: String = "Adicionar",
    addTestTag: String = "subscreen_add_button"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(NightNavy.copy(alpha = 0.85f))
                        .border(1.2.dp, GoldBright.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
        } else {
            Spacer(Modifier.width(8.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldLight.copy(alpha = 0.92f)
                )
            }
        }

        if (onAddClick != null) {
            IconButton(
                onClick = onAddClick,
                modifier = Modifier.testTag(addTestTag)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(GoldBright, GoldRich)))
                        .border(1.5.dp, GoldLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = addContentDescription,
                        tint = InkNavyDark,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AthillaEmptyStateCard(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: @Composable () -> Unit
) {
    AthillaPearlCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        cornerRadius = 24.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = InkNavyDark,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = InkNavyMuted,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    onClick = onAction,
                    shape = RoundedCornerShape(20.dp),
                    color = NightRoyal,
                    border = BorderStroke(1.2.dp, GoldBright),
                    modifier = Modifier.testTag("empty_state_action")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
