package com.example.ui.screens

import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.BabyProfileEntity
import com.example.data.local.RoutineType
import com.example.ui.components.AgendaCalendarIcon
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.BabyBottleIcon
import com.example.ui.components.BabyFootprintsIcon
import com.example.ui.components.BathtubIcon
import com.example.ui.components.BirthdayCakeIcon
import com.example.ui.components.CalendarHeartIcon
import com.example.ui.components.DiaperIcon
import com.example.ui.components.DiaryCameraIcon
import com.example.ui.components.GlowingHeartAccent
import com.example.ui.components.GlowingStarAccent
import com.example.ui.components.GoldenSunIcon
import com.example.ui.components.GrowthChartIcon
import com.example.ui.components.HealthHeartIcon
import com.example.ui.components.MealsPlateIcon
import com.example.ui.components.MedicineBottleIcon
import com.example.ui.components.PearlCardTone
import com.example.ui.components.SleepMoonIcon
import com.example.ui.theme.CardDividerBlue
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark
import com.example.ui.viewmodel.TodayRoutineSummary
import com.example.util.DateUtils
import com.example.util.rememberCurrentLocalDateMillis

enum class HomeDestination {
    DIARY,
    GROWTH,
    HEALTH,
    ROUTINE,
    DISCOVERIES,
    AGENDA
}

@Composable
fun HomeScreen(
    profile: BabyProfileEntity,
    todaySummary: TodayRoutineSummary,
    hasPendingReminders: Boolean,
    quickRegisterExpanded: Boolean,
    onCloseQuickRegister: () -> Unit,
    onQuickRegisterSelect: (String) -> Unit,
    onMenuClick: (HomeDestination) -> Unit,
    onProfileCardClick: () -> Unit,
    onRoutineSummaryClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    bottomContentPadding: PaddingValues
) {
    val scrollState = rememberScrollState()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        val bottomPad = bottomContentPadding.calculateBottomPadding()
        val usableHeight = (viewportHeight - bottomPad).coerceAtLeast(560.dp)

        // Pixel-calibrated vertical ratios directly matching the 1024x1536 Athilla reference:
        // Header ~26.2%, InfoCard ~8.0%, Row1 ~11.2%, Row2 ~11.2%, Rotina ~15.8%, QuickReg ~18.8%
        val headerHeight = (usableHeight * 0.262f).coerceIn(188.dp, 226.dp)
        val tileHeight = (usableHeight * 0.112f).coerceIn(82.dp, 98.dp)
        val routineCardHeight = (usableHeight * 0.158f).coerceIn(118.dp, 138.dp)
        val quickButtonHeight = (usableHeight * 0.108f).coerceIn(76.dp, 92.dp)

        // Proportional tight gutters matching exact pixel gaps (16px, 13px, 19px, 22px out of 1310px)
        val gapInfoToMenu = (usableHeight * 0.012f).coerceIn(7.dp, 12.dp)
        val gapMenuRows = (usableHeight * 0.010f).coerceIn(6.dp, 10.dp)
        val gapMenuToRoutine = (usableHeight * 0.014f).coerceIn(8.dp, 13.dp)
        val gapRoutineToQuick = (usableHeight * 0.016f).coerceIn(9.dp, 14.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .heightIn(min = usableHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                // 1. Hero Header + Info Card nestled cleanly into the bottom cloud rim (zero offset hole)
                Box(modifier = Modifier.fillMaxWidth()) {
                    AthillaHeroHeader(
                        babyName = profile.name,
                        caregiverName = profile.caregiverName,
                        photoUri = profile.photoUri,
                        headerHeight = headerHeight,
                        hasPendingReminders = hasPendingReminders,
                        onNotificationsClick = onNotificationsClick,
                        onProfileClick = onProfileCardClick
                    )

                    BabyInfoSummaryCard(
                        birthDateMillis = profile.birthDateMillis,
                        onClick = onProfileCardClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = (headerHeight - 8.dp).coerceAtLeast(164.dp),
                                start = 15.dp,
                                end = 15.dp
                            )
                    )
                }

                Spacer(Modifier.height(gapInfoToMenu))

                // 2. 6-Card Main Menu Grid (2 rows x 3 cols) with exact tight gutters
                MainMenuGrid(
                    tileHeight = tileHeight,
                    rowGap = gapMenuRows,
                    onMenuClick = onMenuClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp)
                )

                Spacer(Modifier.height(gapMenuToRoutine))

                // 3. Rotina de Hoje horizontal card (slightly wider than menu grid, matching reference)
                TodayRoutineCard(
                    summary = todaySummary,
                    minHeight = routineCardHeight,
                    onClick = onRoutineSummaryClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                )

                Spacer(Modifier.height(gapRoutineToQuick))

                // 4. Floating "Registrar agora" panel directly above the central golden '+' button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 9.dp, end = 9.dp, bottom = 0.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = quickRegisterExpanded,
                        enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
                    ) {
                        QuickRegisterFloatingPanel(
                            buttonHeight = quickButtonHeight,
                            onSelectType = onQuickRegisterSelect,
                            onClose = onCloseQuickRegister
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AthillaHeroHeader(
    babyName: String,
    caregiverName: String,
    photoUri: String?,
    headerHeight: Dp,
    hasPendingReminders: Boolean,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val context = LocalContext.current
    val headerImageRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_athilla_header_clean)
            .crossfade(false)
            .build()
    }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_athilla_header_clean)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(headerHeight)
    ) {
        // Exact midnight sky backdrop matching top pixels of img_athilla_header_clean (#00103D)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF00103D),
                            0.45f to Color(0xFF03174B),
                            0.85f to Color(0xCC0D2E73),
                            1.00f to Color.Transparent
                        )
                    )
                )
        )

        // Seamless vertical star string extension behind status bar + subtle twinkling stars
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val stringX = w * (434f / 880f)
                    val stringColor = Color(0xFFF5E6B8).copy(alpha = 0.72f)
                    val stringStroke = 1.2.dp.toPx()
                    val starColor = Color.White.copy(alpha = 0.70f)
                    val stars = listOf(
                        Offset(w * 0.14f, h * 0.08f) to 1.2.dp.toPx(),
                        Offset(w * 0.32f, h * 0.06f) to 1.4.dp.toPx(),
                        Offset(w * 0.62f, h * 0.07f) to 1.3.dp.toPx(),
                        Offset(w * 0.76f, h * 0.05f) to 1.5.dp.toPx()
                    )
                    onDrawBehind {
                        drawLine(
                            color = stringColor,
                            start = Offset(stringX, 0f),
                            end = Offset(stringX, h * 0.25f),
                            strokeWidth = stringStroke
                        )
                        stars.forEach { (center, radius) ->
                            drawCircle(color = starColor, radius = radius, center = center)
                        }
                    }
                }
        )

        // Pixel-exact Baby Athilla header artwork (880x382) anchored cleanly at bottom edge
        AsyncImage(
            model = headerImageRequest,
            contentDescription = "Ilustração do bebê $babyName dormindo sobre nuvens com touca azul de tricô com duas orelhinhas, ursinho de pelúcia, lua crescente dourada, estrela pendurada e caligrafia Athilla – Meu pequeno universo",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.FillWidth,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .aspectRatio(880f / 382f)
        )

        // Top-right Header Action Group: Notification Bell + Circular Profile Avatar (vertically aligned)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 4.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            IconButton(
                onClick = onNotificationsClick,
                modifier = Modifier.testTag("notifications_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                ambientColor = Color(0xFF6BA0FF),
                                spotColor = Color(0xFF6BA0FF)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF133F94), Color(0xFF061B4E))
                                )
                            )
                            .border(
                                width = 1.6.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFF8CBAFF), Color(0xFF2855A8))
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notificações e lembretes",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (hasPendingReminders) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-1).dp, y = 1.dp)
                                .size(10.dp)
                                .shadow(4.dp, CircleShape, spotColor = GoldBright)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(listOf(GoldLight, GoldBright))
                                )
                                .border(1.dp, Color.White, CircleShape)
                        )
                    }
                }
            }

            val initials = extractProfileInitials(caregiverName.ifBlank { babyName })
            IconButton(
                onClick = onProfileClick,
                modifier = Modifier.testTag("header_profile_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = CircleShape,
                            ambientColor = GoldRich,
                            spotColor = GoldBright
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1D4CA3), Color(0xFF081D52))
                            )
                        )
                        .border(
                            width = 1.8.dp,
                            brush = Brush.linearGradient(
                                listOf(GoldLight, GoldBright, GoldRich, GoldLight)
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Abrir perfil de $babyName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (initials.isNotEmpty()) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                letterSpacing = 0.4.sp
                            ),
                            color = GoldLight,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Abrir perfil de $babyName",
                            tint = GoldLight,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun extractProfileInitials(rawName: String): String {
    val parts = rawName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> ""
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

@Composable
private fun BabyInfoSummaryCard(
    birthDateMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayMillis = rememberCurrentLocalDateMillis()
    val ageText = remember(birthDateMillis, todayMillis) {
        DateUtils.calculateBabyAgeText(birthDateMillis, todayMillis)
    }
    val birthDateText = remember(birthDateMillis) {
        DateUtils.formatBirthDateShort(birthDateMillis)
    }
    val isLongAgeText = ageText.length > 18

    Box(modifier = modifier) {
        AthillaPearlCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("baby_info_card"),
            cornerRadius = 32.dp,
            elevation = 16.dp,
            tone = PearlCardTone.WARM_PEARL,
            onClick = onClick
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left block: Idade
                Row(
                    modifier = Modifier.weight(1.04f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalendarHeartIcon(size = 36.dp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Idade",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = InkNavyDark.copy(alpha = 0.88f)
                        )
                        Text(
                            text = ageText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isLongAgeText) 12.2.sp else 14.2.sp,
                                lineHeight = if (isLongAgeText) 14.5.sp else 18.sp,
                                letterSpacing = (-0.25).sp
                            ),
                            color = InkNavyDark,
                            maxLines = if (isLongAgeText) 2 else 1,
                            softWrap = isLongAgeText,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Vertical delicate divider
                Box(
                    modifier = Modifier
                        .padding(horizontal = 7.dp)
                        .width(1.2.dp)
                        .height(36.dp)
                        .background(CardDividerBlue.copy(alpha = 0.72f))
                )

                // Right block: Nascido em
                Row(
                    modifier = Modifier.weight(1.06f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BirthdayCakeIcon(size = 36.dp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Nascido em",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = InkNavyDark.copy(alpha = 0.88f)
                        )
                        Text(
                            text = birthDateText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.8.sp,
                                letterSpacing = (-0.25).sp
                            ),
                            color = InkNavyDark,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Signature luminous glowing golden heart perched on top-right rim of the Info Card
        GlowingHeartAccent(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-10).dp, y = (-20).dp)
                .size(44.dp)
        )
    }
}

@Composable
private fun MainMenuGrid(
    tileHeight: Dp,
    rowGap: Dp,
    onMenuClick: (HomeDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(rowGap)
    ) {
        // Row 1: Meu Diário | Crescimento | Saúde
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MenuTileCard(
                label = "Meu Diário",
                testTag = "menu_diary_card",
                tileHeight = tileHeight,
                modifier = Modifier.weight(1f),
                onClick = { onMenuClick(HomeDestination.DIARY) },
                icon = { DiaryCameraIcon(size = 46.dp) }
            )
            MenuTileCard(
                label = "Crescimento",
                testTag = "menu_growth_card",
                tileHeight = tileHeight,
                modifier = Modifier.weight(1f),
                onClick = { onMenuClick(HomeDestination.GROWTH) },
                icon = { GrowthChartIcon(size = 46.dp) }
            )
            MenuTileCard(
                label = "Saúde",
                testTag = "menu_health_card",
                tileHeight = tileHeight,
                modifier = Modifier.weight(1f),
                onClick = { onMenuClick(HomeDestination.HEALTH) },
                icon = { HealthHeartIcon(size = 46.dp) }
            )
        }

        // Row 2: Rotina | Descobertas | Agenda
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MenuTileCard(
                label = "Rotina",
                testTag = "menu_routine_card",
                tileHeight = tileHeight,
                modifier = Modifier.weight(1f),
                onClick = { onMenuClick(HomeDestination.ROUTINE) },
                icon = { BabyBottleIcon(size = 44.dp) }
            )
            MenuTileCard(
                label = "Descobertas",
                testTag = "menu_discoveries_card",
                tileHeight = tileHeight,
                modifier = Modifier.weight(1f),
                onClick = { onMenuClick(HomeDestination.DISCOVERIES) },
                icon = { BabyFootprintsIcon(size = 46.dp) }
            )
            MenuTileCard(
                label = "Agenda",
                testTag = "menu_agenda_card",
                tileHeight = tileHeight,
                modifier = Modifier.weight(1f),
                onClick = { onMenuClick(HomeDestination.AGENDA) },
                icon = { AgendaCalendarIcon(size = 44.dp) }
            )
        }
    }
}

@Composable
private fun MenuTileCard(
    label: String,
    testTag: String,
    tileHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    AthillaPearlCard(
        modifier = modifier
            .height(tileHeight)
            .testTag(testTag),
        cornerRadius = 24.dp,
        elevation = 14.dp,
        tone = PearlCardTone.WARM_PEARL,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.8.sp,
                    letterSpacing = (-0.2).sp
                ),
                color = InkNavyDark,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TodayRoutineCard(
    summary: TodayRoutineSummary,
    minHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedingSubtitle = if (summary.feedingsCount == 1) "1 registro" else "${summary.feedingsCount} registros"
    val sleepSubtitle = DateUtils.formatSleepDuration(summary.sleepMinutes)
    val diaperSubtitle = if (summary.diapersCount == 1) "1 troca" else "${summary.diapersCount} trocas"

    Box(modifier = modifier) {
        AthillaPearlCard(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .testTag("today_routine_card"),
            cornerRadius = 26.dp,
            elevation = 14.dp,
            tone = PearlCardTone.WARM_PEARL,
            onClick = onClick
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GoldenSunIcon(size = 28.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Rotina de Hoje",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        ),
                        color = InkNavyDark
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoutineIndicatorColumn(
                        title = "Refeições",
                        value = feedingSubtitle,
                        modifier = Modifier.weight(1f),
                        icon = { MealsPlateIcon(size = 38.dp) }
                    )
                    Box(
                        modifier = Modifier
                            .width(1.2.dp)
                            .height(58.dp)
                            .background(CardDividerBlue.copy(alpha = 0.70f))
                    )
                    RoutineIndicatorColumn(
                        title = "Sono",
                        value = sleepSubtitle,
                        modifier = Modifier.weight(1f),
                        icon = { SleepMoonIcon(size = 38.dp) }
                    )
                    Box(
                        modifier = Modifier
                            .width(1.2.dp)
                            .height(58.dp)
                            .background(CardDividerBlue.copy(alpha = 0.70f))
                    )
                    RoutineIndicatorColumn(
                        title = "Fraldas",
                        value = diaperSubtitle,
                        modifier = Modifier.weight(1f),
                        icon = { DiaperIcon(size = 38.dp) }
                    )
                }
            }
        }

        // Signature puffy 3D golden star perched on top-right rim of Rotina de Hoje
        GlowingStarAccent(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-12).dp, y = (-14).dp)
                .size(40.dp)
        )
    }
}

@Composable
private fun RoutineIndicatorColumn(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon()
        Spacer(Modifier.height(3.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            ),
            color = InkNavyDark,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            ),
            color = InkNavyDark.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun QuickRegisterFloatingPanel(
    onSelectType: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 80.dp
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_register_panel"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AthillaPearlCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp,
            elevation = 16.dp,
            tone = PearlCardTone.COOL_TRAY
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 12.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Registrar agora",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp
                        ),
                        color = InkNavyDark,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .testTag("quick_register_close_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .shadow(5.dp, CircleShape, ambientColor = Color(0x66040E2E))
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE3ECFB), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Fechar painel Registrar agora",
                                tint = InkNavyDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 5 Quick Action Mini-Buttons: Refeições, Sono, Fralda, Banho, Medicamento
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    QuickActionMiniButton(
                        label = "Refeições",
                        testTag = "quick_action_feeding",
                        height = buttonHeight,
                        modifier = Modifier.weight(1.04f),
                        onClick = { onSelectType(RoutineType.FEEDING) },
                        icon = { MealsPlateIcon(size = 38.dp) }
                    )
                    QuickActionMiniButton(
                        label = "Sono",
                        testTag = "quick_action_sleep",
                        height = buttonHeight,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectType(RoutineType.SLEEP) },
                        icon = { SleepMoonIcon(size = 38.dp) }
                    )
                    QuickActionMiniButton(
                        label = "Fralda",
                        testTag = "quick_action_diaper",
                        height = buttonHeight,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectType(RoutineType.DIAPER) },
                        icon = { DiaperIcon(size = 38.dp) }
                    )
                    QuickActionMiniButton(
                        label = "Banho",
                        testTag = "quick_action_bath",
                        height = buttonHeight,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectType(RoutineType.BATH) },
                        icon = { BathtubIcon(size = 38.dp) }
                    )
                    QuickActionMiniButton(
                        label = "Medicamento",
                        testTag = "quick_action_medication",
                        height = buttonHeight,
                        modifier = Modifier.weight(1.08f),
                        onClick = { onSelectType(RoutineType.MEDICATION) },
                        icon = { MedicineBottleIcon(size = 38.dp) }
                    )
                }
            }
        }

        // Sculpted speech-bubble pointer aimed directly into the central golden '+' glow
        Spacer(
            modifier = Modifier
                .size(width = 28.dp, height = 13.dp)
                .offset(y = (-1).dp)
                .drawWithCache {
                    val pointer = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width / 2f, size.height)
                        close()
                    }
                    val pointerBrush = Brush.verticalGradient(
                        listOf(Color(0xFFF2F5FC), Color(0xFFFFF1DC))
                    )
                    onDrawBehind {
                        drawPath(pointer, brush = pointerBrush)
                    }
                }
        )
    }
}

@Composable
private fun QuickActionMiniButton(
    label: String,
    testTag: String,
    height: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val fontSize = if (label.length >= 10) 9.8.sp else 11.2.sp
    val letterSpacing = if (label.length >= 10) (-0.35).sp else (-0.15).sp

    Column(
        modifier = modifier
            .height(height)
            .shadow(8.dp, shape, ambientColor = Color(0x66081740), spotColor = Color(0x88081740))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White,
                        0.45f to Color(0xFFF6F6FC),
                        1.00f to Color(0xFFFCECD9)
                    )
                )
            )
            .border(1.4.dp, Color.White, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 1.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon()
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                letterSpacing = letterSpacing
            ),
            color = InkNavyDark,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center
        )
    }
}
