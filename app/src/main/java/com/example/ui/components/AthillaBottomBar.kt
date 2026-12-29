package com.example.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.NightDeep
import com.example.ui.theme.NightNavy

enum class BottomNavTab {
    HOME,
    VACCINES,
    SHOPPING,
    SAVINGS
}

/**
 * Exact sculpted floating full-capsule bottom navigation dock matching the Athilla reference:
 * Full semicircular rounded ends (cornerRadius = height/2), deep curved top-center cradle wrapping
 * the giant golden-rimmed circular '+' button, glossy 3D sapphire-navy active pill, and crisp icons
 * for Início, Vacinas, Compras (shopping bag with golden heart), and Poupança.
 */
@Composable
fun AthillaBottomNavigationBar(
    selectedTab: BottomNavTab?,
    onSelectTab: (BottomNavTab) -> Unit,
    onCenterPlusClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 6.dp, end = 6.dp, bottom = 6.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Sculpted floating pearlescent full-capsule dock with smooth curved center cradle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Spacer(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithCache {
                            val w = size.width
                            val h = size.height
                            val corner = (h / 2f).coerceAtMost(42.dp.toPx())
                            val cradleHalfW = 46.dp.toPx()
                            val cradleDip = 12.dp.toPx()
                            val cx = w / 2f

                            val pillPath = Path().apply {
                                moveTo(0f, corner)
                                quadraticTo(0f, 0f, corner, 0f)
                                lineTo(cx - cradleHalfW - 14.dp.toPx(), 0f)
                                cubicTo(
                                    cx - cradleHalfW, 0f,
                                    cx - cradleHalfW * 0.68f, cradleDip,
                                    cx, cradleDip
                                )
                                cubicTo(
                                    cx + cradleHalfW * 0.68f, cradleDip,
                                    cx + cradleHalfW, 0f,
                                    cx + cradleHalfW + 14.dp.toPx(), 0f
                                )
                                lineTo(w - corner, 0f)
                                quadraticTo(w, 0f, w, corner)
                                lineTo(w, h - corner)
                                quadraticTo(w, h, w - corner, h)
                                lineTo(corner, h)
                                quadraticTo(0f, h, 0f, h - corner)
                                close()
                            }

                            val shadowStroke = Stroke(width = 9.dp.toPx())
                            val dockFillBrush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color(0xFFFAFBFD),
                                    0.20f to Color(0xFFECEDFA),
                                    0.56f to Color(0xFFDCDFF2),
                                    0.85f to Color(0xFFD1DBF3),
                                    1.00f to Color(0xFFEDF3FA)
                                )
                            )
                            val centerGlowBrush = Brush.radialGradient(
                                listOf(Color(0x50FFD97D), Color.Transparent),
                                center = Offset(cx, h * 0.45f),
                                radius = 52.dp.toPx().coerceAtLeast(1f)
                            )
                            val bevelBrush = Brush.verticalGradient(
                                listOf(Color.White, Color(0xFFD7E2FA))
                            )
                            val bevelStroke = Stroke(width = 1.6.dp.toPx())

                            onDrawBehind {
                                drawPath(pillPath, color = Color(0x52041033), style = shadowStroke)
                                drawPath(pillPath, brush = dockFillBrush)
                                drawCircle(brush = centerGlowBrush)
                                drawPath(pillPath, brush = bevelBrush, style = bevelStroke)
                            }
                        }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 7.dp)
                        .height(64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BottomNavItem(
                        label = "Início",
                        selected = selectedTab == BottomNavTab.HOME,
                        testTag = "nav_home_button",
                        onClick = { onSelectTab(BottomNavTab.HOME) },
                        modifier = Modifier.weight(0.96f),
                        icon = { isSelected ->
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = "Início",
                                tint = if (isSelected) Color(0xFFFFEBB8) else InkNavyDark,
                                modifier = Modifier.size(27.dp)
                            )
                        }
                    )

                    BottomNavItem(
                        label = "Vacinas",
                        selected = selectedTab == BottomNavTab.VACCINES,
                        testTag = "nav_vaccines_button",
                        onClick = { onSelectTab(BottomNavTab.VACCINES) },
                        modifier = Modifier.weight(1.00f),
                        icon = { isSelected ->
                            VaccineSyringeIcon(
                                size = 30.dp,
                                tint = if (isSelected) Color.White else null
                            )
                        }
                    )

                    // Space reserved for central raised circular golden '+' button
                    Spacer(modifier = Modifier.width(74.dp))

                    BottomNavItem(
                        label = "Compras",
                        selected = selectedTab == BottomNavTab.SHOPPING,
                        testTag = "nav_shopping_button",
                        onClick = { onSelectTab(BottomNavTab.SHOPPING) },
                        modifier = Modifier.weight(1.04f),
                        icon = { isSelected ->
                            ShoppingBagHeartIcon(
                                size = 30.dp,
                                goldOutline = isSelected
                            )
                        }
                    )

                    BottomNavItem(
                        label = "Poupança",
                        selected = selectedTab == BottomNavTab.SAVINGS,
                        testTag = "nav_savings_button",
                        onClick = { onSelectTab(BottomNavTab.SAVINGS) },
                        modifier = Modifier.weight(1.08f),
                        icon = { isSelected ->
                            PiggyBankIcon(
                                size = 30.dp,
                                tint = if (isSelected) Color.White else null
                            )
                        }
                    )
                }
            }

            // Raised Giant Circular Deep-Blue '+' Button with Radiant Illuminated Golden Ring & Halo
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-4).dp),
                contentAlignment = Alignment.Center
            ) {
                // Radiant warm golden sunburst halo around the center '+' button
                Spacer(
                    modifier = Modifier
                        .size(96.dp)
                        .drawWithCache {
                            val haloBrush = Brush.radialGradient(
                                listOf(
                                    GoldBright.copy(alpha = 0.78f),
                                    GoldRich.copy(alpha = 0.34f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = (size.minDimension / 2f).coerceAtLeast(1f)
                            )
                            onDrawBehind { drawCircle(brush = haloBrush) }
                        }
                )

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = CircleShape,
                            ambientColor = GoldRich,
                            spotColor = GoldBright
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color(0xFF1D58BF),
                                    0.45f to Color(0xFF0D327E),
                                    1.00f to Color(0xFF051847)
                                )
                            )
                        )
                        .border(
                            width = 4.2.dp,
                            brush = Brush.linearGradient(
                                listOf(GoldLight, GoldBright, GoldRich, GoldDeep, GoldBright, GoldLight)
                            ),
                            shape = CircleShape
                        )
                        .clickable(onClick = onCenterPlusClick)
                        .testTag("nav_center_plus_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Abrir painel Registrar agora",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Boolean) -> Unit
) {
    val pillShape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .height(60.dp)
            .padding(horizontal = 2.dp)
            .then(
                if (selected) {
                    Modifier
                        .shadow(10.dp, pillShape, ambientColor = NightDeep, spotColor = NightDeep)
                        .clip(pillShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1B54B6), NightNavy, NightDeep)
                            )
                        )
                        .border(
                            width = 1.4.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFF72A3F8), Color(0xFF0B255E))
                            ),
                            shape = pillShape
                        )
                } else {
                    Modifier.clip(pillShape)
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            icon(selected)
            Spacer(Modifier.height(1.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = (-0.25).sp
                ),
                color = if (selected) Color.White else InkNavyDark,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
