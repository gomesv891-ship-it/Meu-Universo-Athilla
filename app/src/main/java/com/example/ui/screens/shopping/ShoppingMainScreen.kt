package com.example.ui.screens.shopping

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.HomeInventoryEntity
import com.example.data.local.PurchaseHistoryEntity
import com.example.data.local.ShoppingCategory
import com.example.data.local.ShoppingItemEntity
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.GlowingStarAccent
import com.example.ui.components.PearlCardTone
import com.example.ui.components.ProductVisualThumbnail
import com.example.ui.components.ShoppingBagHeartIcon
import com.example.ui.components.ShoppingCategoryIcon
import com.example.ui.components.TabClipboardIcon
import com.example.ui.components.TabHistoryClockIcon
import com.example.ui.components.TabInventoryCubeIcon
import com.example.ui.components.TabRestockBellIcon
import com.example.ui.theme.CardDividerBlue
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GreatVibesFontFamily
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightDeep
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftWarning
import com.example.ui.theme.SoftWarningContainer
import com.example.util.DateUtils

enum class ShoppingSubTab(val label: String) {
    LISTA("Lista de Compras"),
    ESTOQUE("Estoque em Casa"),
    HISTORICO("Histórico"),
    REPOSICAO("Reposição")
}

@Composable
fun ShoppingModuleScreen(
    shoppingItems: List<ShoppingItemEntity>,
    homeInventory: List<HomeInventoryEntity>,
    purchaseHistory: List<PurchaseHistoryEntity>,
    settings: AppSettings,
    onBackToHome: () -> Unit,
    onSaveShoppingItem: (ShoppingItemEntity) -> Unit,
    onDeleteShoppingItem: (ShoppingItemEntity) -> Unit,
    onUncheckShoppingItem: (ShoppingItemEntity) -> Unit,
    onCompleteShoppingPurchase: (ShoppingItemEntity, Long, Boolean, Long?, Boolean) -> Unit,
    onSaveInventoryItem: (HomeInventoryEntity) -> Unit,
    onDeleteInventoryItem: (HomeInventoryEntity) -> Unit,
    onAdjustInventoryQuantity: (HomeInventoryEntity, Double) -> Unit,
    onAddInventoryToShoppingList: (HomeInventoryEntity, Double, (Boolean) -> Unit) -> Unit,
    onSavePurchaseHistory: (PurchaseHistoryEntity) -> Unit,
    onDeletePurchaseHistory: (PurchaseHistoryEntity) -> Unit,
    onUpdateRestockSettings: (Boolean, Int, Int) -> Unit,
    onSendRestockTestNotification: () -> Result<Unit>,
    bottomPadding: PaddingValues
) {
    BackHandler(onBack = onBackToHome)

    var activeTab by remember { mutableStateOf(ShoppingSubTab.LISTA) }
    var activeCategoryFilter by remember { mutableStateOf<String?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Dialog states
    var showShoppingForm by remember { mutableStateOf(false) }
    var editingShoppingItem by remember { mutableStateOf<ShoppingItemEntity?>(null) }
    var confirmingPurchaseItem by remember { mutableStateOf<ShoppingItemEntity?>(null) }

    var showInventoryForm by remember { mutableStateOf(false) }
    var editingInventoryItem by remember { mutableStateOf<HomeInventoryEntity?>(null) }
    var editingMinQtyItem by remember { mutableStateOf<HomeInventoryEntity?>(null) }

    var showHistoryForm by remember { mutableStateOf(false) }
    var editingHistoryEntry by remember { mutableStateOf<PurchaseHistoryEntity?>(null) }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            kotlinx.coroutines.delay(2600)
            statusBanner = null
        }
    }

    val lowStockCount = remember(homeInventory) { homeInventory.count { it.isLowStock } }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomPadding.calculateBottomPadding() + 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Exact Athilla Compras Hero Header
                ShoppingHeroHeader(onBack = onBackToHome)

                Spacer(Modifier.height(4.dp))

                // 2. Four Module Navigation Cards (exact reference proportions)
                ShoppingFourTabRow(
                    activeTab = activeTab,
                    hasRestockAlert = lowStockCount > 0,
                    onSelectTab = { activeTab = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                )

                Spacer(Modifier.height(12.dp))

                // 3. Active Module Area Content
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    when (activeTab) {
                        ShoppingSubTab.LISTA -> ShoppingListMainContent(
                            shoppingItems = shoppingItems,
                            homeInventory = homeInventory,
                            selectedCategory = activeCategoryFilter,
                            onSelectCategory = { cat ->
                                activeCategoryFilter = if (activeCategoryFilter == cat) null else cat
                            },
                            onAddClick = {
                                editingShoppingItem = null
                                showShoppingForm = true
                            },
                            onCheckToggle = { item ->
                                if (item.isPurchased) {
                                    onUncheckShoppingItem(item)
                                } else {
                                    confirmingPurchaseItem = item
                                }
                            },
                            onEdit = { item ->
                                editingShoppingItem = item
                                showShoppingForm = true
                            },
                            onDelete = { item ->
                                onDeleteShoppingItem(item)
                                statusBanner = "Produto removido da lista."
                            },
                            onViewAllInventory = { activeTab = ShoppingSubTab.ESTOQUE },
                            onQuickAddInventory = {
                                editingInventoryItem = null
                                showInventoryForm = true
                            }
                        )

                        ShoppingSubTab.ESTOQUE -> EstoqueEmCasaTabContent(
                            inventory = homeInventory,
                            onAddClick = {
                                editingInventoryItem = null
                                showInventoryForm = true
                            },
                            onEdit = { item ->
                                editingInventoryItem = item
                                showInventoryForm = true
                            },
                            onDelete = { item ->
                                onDeleteInventoryItem(item)
                                statusBanner = "Produto removido do estoque."
                            },
                            onAdjustQuantity = { item, delta ->
                                onAdjustInventoryQuantity(item, delta)
                            },
                            onSendToShoppingList = { item ->
                                val needed = (item.minQuantity - item.quantity).coerceAtLeast(1.0)
                                onAddInventoryToShoppingList(item, needed) { added ->
                                    statusBanner = if (added) {
                                        "\"${item.name}\" adicionado à Lista de Compras ♡"
                                    } else {
                                        "\"${item.name}\" já está na Lista de Compras."
                                    }
                                }
                            }
                        )

                        ShoppingSubTab.HISTORICO -> HistoricoTabContent(
                            history = purchaseHistory,
                            onAddClick = {
                                editingHistoryEntry = null
                                showHistoryForm = true
                            },
                            onEdit = { entry ->
                                editingHistoryEntry = entry
                                showHistoryForm = true
                            },
                            onDelete = { entry ->
                                onDeletePurchaseHistory(entry)
                                statusBanner = "Registro excluído do histórico."
                            }
                        )

                        ShoppingSubTab.REPOSICAO -> ReposicaoTabContent(
                            inventory = homeInventory,
                            shoppingItems = shoppingItems,
                            settings = settings,
                            onUpdateRestockSettings = { enabled, hour, minute ->
                                onUpdateRestockSettings(enabled, hour, minute)
                                statusBanner = if (enabled) "Lembretes de reposição atualizados!" else "Lembretes de reposição desativados."
                            },
                            onSendTestReminder = onSendRestockTestNotification,
                            onEditMinQuantity = { editingMinQtyItem = it },
                            onSuggestAddToShoppingList = { item ->
                                val needed = (item.minQuantity - item.quantity).coerceAtLeast(1.0)
                                onAddInventoryToShoppingList(item, needed) { added ->
                                    statusBanner = if (added) {
                                        "\"${item.name}\" incluído na Lista de Compras ♡"
                                    } else {
                                        "\"${item.name}\" já está na Lista de Compras."
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Floating Golden Status Toast
        statusBanner?.let { message ->
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 10.dp, start = 18.dp, end = 18.dp),
                shape = RoundedCornerShape(22.dp),
                color = NightDeep.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, GoldBright),
                shadowElevation = 10.dp
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }
    }

    // Dialogs
    if (showShoppingForm) {
        ShoppingItemFormDialog(
            existing = editingShoppingItem,
            initialCategory = activeCategoryFilter ?: ShoppingCategory.FRALDAS,
            onDismiss = {
                showShoppingForm = false
                editingShoppingItem = null
            },
            onSave = { item ->
                onSaveShoppingItem(item)
                showShoppingForm = false
                editingShoppingItem = null
                statusBanner = "Lista de compras atualizada ♡"
            }
        )
    }

    confirmingPurchaseItem?.let { item ->
        ConfirmPurchaseDialog(
            item = item,
            onDismiss = { confirmingPurchaseItem = null },
            onConfirm = { paidCents, addToStock, expMillis, removeFromList ->
                onCompleteShoppingPurchase(item, paidCents, addToStock, expMillis, removeFromList)
                confirmingPurchaseItem = null
                statusBanner = if (addToStock) {
                    "Compra registrada e somada ao Estoque em Casa ♡"
                } else {
                    "Compra registrada no Histórico ♡"
                }
            }
        )
    }

    if (showInventoryForm) {
        InventoryItemFormDialog(
            existing = editingInventoryItem,
            onDismiss = {
                showInventoryForm = false
                editingInventoryItem = null
            },
            onSave = { item ->
                onSaveInventoryItem(item)
                showInventoryForm = false
                editingInventoryItem = null
                statusBanner = "Estoque em Casa salvo ♡"
            }
        )
    }

    editingMinQtyItem?.let { item ->
        MinQuantityDialog(
            item = item,
            onDismiss = { editingMinQtyItem = null },
            onSave = { newMin ->
                onSaveInventoryItem(item.copy(minQuantity = newMin))
                editingMinQtyItem = null
                statusBanner = "Quantidade mínima atualizada!"
            }
        )
    }

    if (showHistoryForm) {
        PurchaseHistoryFormDialog(
            existing = editingHistoryEntry,
            onDismiss = {
                showHistoryForm = false
                editingHistoryEntry = null
            },
            onSave = { entry ->
                onSavePurchaseHistory(entry)
                showHistoryForm = false
                editingHistoryEntry = null
                statusBanner = "Compra salva no Histórico ♡"
            }
        )
    }
}

/**
 * Exact Compras Hero Header matching the reference:
 * Circular back button on top-left, golden-outlined shopping bag with heart,
 * calligraphic golden "Compras ♡", subtitle "Tudo o que o Athilla precisa, sempre em dia.",
 * and the sleeping baby Athilla + 2-ear knit beanie + teddy bear + golden crescent moon on the right.
 */
@Composable
private fun ShoppingHeroHeader(onBack: () -> Unit) {
    val babyArtBitmap = ImageBitmap.imageResource(id = R.drawable.img_diary_header_clean)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(126.dp)
    ) {
        // Right-side sleeping baby Athilla + golden moon + clouds seamlessly cropped from existing artwork
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val srcStartX = (babyArtBitmap.width * 0.565f).toInt()
            val srcWidth = babyArtBitmap.width - srcStartX
            val dstStartX = (w * 0.54f).toInt()
            val dstWidth = w.toInt() - dstStartX

            drawImage(
                image = babyArtBitmap,
                srcOffset = IntOffset(srcStartX, 0),
                srcSize = IntSize(srcWidth, babyArtBitmap.height),
                dstOffset = IntOffset(dstStartX, 0),
                dstSize = IntSize(dstWidth.coerceAtLeast(1), h.toInt().coerceAtLeast(1))
            )

            // Smooth horizontal blend so the cropped artwork melts naturally into the starry navy sky
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF021343),
                        0.50f to Color(0xFF04194E),
                        0.63f to Color.Transparent
                    ),
                    startX = 0f,
                    endX = w
                )
            )

            // Delicate bottom volumetric cloud haze uniting left and right
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x99C4D6FA), Color(0x33769AE0), Color.Transparent),
                    center = Offset(w * 0.14f, h * 1.05f),
                    radius = w * 0.25f
                ),
                radius = w * 0.25f,
                center = Offset(w * 0.14f, h * 1.05f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x80BBD0FA), Color.Transparent),
                    center = Offset(w * 0.42f, h * 1.08f),
                    radius = w * 0.22f
                ),
                radius = w * 0.22f,
                center = Offset(w * 0.42f, h * 1.08f)
            )
        }

        // Top glowing accent star near title
        GlowingStarAccent(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp, start = 44.dp)
                .size(16.dp)
        )

        // Top-left circular sapphire back button (48.dp touch target)
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 8.dp, start = 4.dp)
                .testTag("shopping_back_button")
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shadow(8.dp, CircleShape, ambientColor = Color(0xFF5D92FF), spotColor = Color(0xFF5D92FF))
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF1D4CA8), Color(0xFF061B4D))))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(Color(0xFF8CB9FF), Color(0xFF2855A8))),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar para Início",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Shopping Bag with Golden Heart + Calligraphic "Compras ♡" + Subtitle
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 52.dp, end = 128.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShoppingBagHeartIcon(
                size = 40.dp,
                goldOutline = true
            )
            Spacer(Modifier.width(6.dp))
            Column {
                Text(
                    text = "Compras ♡",
                    style = TextStyle(
                        fontFamily = GreatVibesFontFamily,
                        fontSize = 36.sp,
                        lineHeight = 38.sp,
                        brush = Brush.verticalGradient(listOf(GoldLight, GoldBright, GoldRich))
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "Tudo o que o Athilla precisa,\nsempre em dia.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFF2F6FF)
                )
            }
        }
    }
}

@Composable
private fun ShoppingFourTabRow(
    activeTab: ShoppingSubTab,
    hasRestockAlert: Boolean,
    onSelectTab: (ShoppingSubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ShoppingSubTab.entries.forEach { tab ->
            val isSelected = tab == activeTab
            val shape = RoundedCornerShape(18.dp)
            val bgBrush = if (isSelected) {
                Brush.verticalGradient(listOf(Color(0xFFFFFBE6), Color(0xFFFEEAB4), Color(0xFFF8DB8E)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFFF9FAFE), Color(0xFFE7EEFC), Color(0xFFDBE4F8)))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(68.dp)
                    .shadow(8.dp, shape, ambientColor = NightDeep, spotColor = NightDeep)
                    .clip(shape)
                    .background(bgBrush)
                    .border(
                        width = if (isSelected) 1.6.dp else 1.1.dp,
                        color = if (isSelected) GoldBright else Color.White.copy(alpha = 0.92f),
                        shape = shape
                    )
                    .clickable { onSelectTab(tab) }
                    .testTag("shopping_tab_${tab.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp)
                ) {
                    when (tab) {
                        ShoppingSubTab.LISTA -> TabClipboardIcon(size = 25.dp)
                        ShoppingSubTab.ESTOQUE -> TabInventoryCubeIcon(size = 25.dp)
                        ShoppingSubTab.HISTORICO -> TabHistoryClockIcon(size = 25.dp)
                        ShoppingSubTab.REPOSICAO -> TabRestockBellIcon(size = 25.dp, showDot = hasRestockAlert)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 12.sp
                        ),
                        color = InkNavyDark,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ShoppingListMainContent(
    shoppingItems: List<ShoppingItemEntity>,
    homeInventory: List<HomeInventoryEntity>,
    selectedCategory: String?,
    onSelectCategory: (String) -> Unit,
    onAddClick: () -> Unit,
    onCheckToggle: (ShoppingItemEntity) -> Unit,
    onEdit: (ShoppingItemEntity) -> Unit,
    onDelete: (ShoppingItemEntity) -> Unit,
    onViewAllInventory: () -> Unit,
    onQuickAddInventory: () -> Unit
) {
    val visibleItems = remember(shoppingItems, selectedCategory) {
        if (selectedCategory == null) shoppingItems
        else shoppingItems.filter { it.category == selectedCategory }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Royal-Blue Translucent Panel: "Minha Lista de Compras ♡" + "+ Adicionar"
        val outerShape = RoundedCornerShape(24.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, outerShape, ambientColor = NightDeep, spotColor = NightDeep)
                .clip(outerShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xDF3366CF), Color(0xE8214EB3), Color(0xEC163E95))
                    )
                )
                .border(1.3.dp, Color(0x80A8C8FF), outerShape)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatListBulleted,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Minha Lista de Compras ♡",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    GoldBorderedAddButton(
                        text = "Adicionar",
                        testTag = "shopping_add_button",
                        onClick = onAddClick
                    )
                }

                // Active category filter indicator
                if (selectedCategory != null) {
                    Surface(
                        onClick = { onSelectCategory(selectedCategory) },
                        shape = RoundedCornerShape(14.dp),
                        color = GoldBright.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Filtrando: ${ShoppingCategory.label(selectedCategory)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldLight
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpar filtro",
                                tint = GoldLight,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Inner crisp pearlescent white card listing products
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFF7F9FE),
                    border = BorderStroke(1.dp, Color.White),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (visibleItems.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShoppingBagHeartIcon(size = 38.dp, goldOutline = false)
                            Text(
                                text = if (selectedCategory == null) "Sua lista de compras está vazia"
                                else "Nenhum produto em ${ShoppingCategory.label(selectedCategory)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkNavyDark,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Toque em + Adicionar para cadastrar os itens do Athilla com quantidade, categoria e preço estimado.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            visibleItems.forEachIndexed { idx, item ->
                                ShoppingListRowItem(
                                    item = item,
                                    onCheckToggle = { onCheckToggle(item) },
                                    onEdit = { onEdit(item) },
                                    onDelete = { onDelete(item) }
                                )
                                if (idx < visibleItems.lastIndex) {
                                    HorizontalDivider(
                                        color = CardDividerBlue.copy(alpha = 0.35f),
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. "Categorias" 4x2 Grid (exact reference layout)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShoppingCategoryIcon(ShoppingCategory.ALIMENTACAO, size = 22.dp)
                    Text(
                        text = "Categorias",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White
                    )
                }
                GlowingStarAccent(modifier = Modifier.size(18.dp))
            }

            val row1 = ShoppingCategory.all.take(4)
            val row2 = ShoppingCategory.all.drop(4)
            val countsByCategory = remember(shoppingItems) {
                shoppingItems.filter { !it.isPurchased }.groupingBy { it.category }.eachCount()
            }

            CategoryGridRow(
                categories = row1,
                selectedCategory = selectedCategory,
                counts = countsByCategory,
                onSelect = onSelectCategory
            )
            CategoryGridRow(
                categories = row2,
                selectedCategory = selectedCategory,
                counts = countsByCategory,
                onSelect = onSelectCategory
            )
        }

        // 3. "Estoque em Casa" Preview Card with "Ver tudo >" (exact reference composition)
        AthillaPearlCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            elevation = 12.dp,
            tone = PearlCardTone.COOL_TRAY
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TabInventoryCubeIcon(size = 24.dp)
                        Text(
                            text = "Estoque em Casa",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = InkNavyDark
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onViewAllInventory)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("shopping_view_all_inventory"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ver tudo",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = NightRoyal
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = NightRoyal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (homeInventory.isEmpty()) {
                    Surface(
                        onClick = onQuickAddInventory,
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Nenhum item cadastrado no estoque em casa ainda",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkNavyDark,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Toque aqui para cadastrar ou marque itens da lista como comprados.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        homeInventory.take(4).forEach { stock ->
                            val isLow = stock.isLowStock
                            Surface(
                                onClick = onViewAllInventory,
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.92f),
                                border = BorderStroke(
                                    width = if (isLow) 1.3.dp else 1.dp,
                                    color = if (isLow) SoftWarning else Color.White
                                ),
                                shadowElevation = 3.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ProductVisualThumbnail(
                                        name = stock.name,
                                        category = stock.category,
                                        photoUri = stock.photoUri,
                                        size = 34.dp
                                    )
                                    Text(
                                        text = stock.name,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp
                                        ),
                                        color = InkNavyDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isLow) SoftWarningContainer else Color(0xFFC8F1BA)
                                    ) {
                                        Text(
                                            text = ShoppingCategory.formatQuantity(stock.quantity, stock.unit),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = if (isLow) SoftWarning else Color(0xFF1D5E2A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShoppingListRowItem(
    item: ShoppingItemEntity,
    onCheckToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("shopping_row_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Accessible 48.dp touch target wrapping rounded square checkbox
        IconButton(
            onClick = onCheckToggle,
            modifier = Modifier.testTag("shopping_check_${item.id}")
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (item.isPurchased) NightRoyal else Color.White)
                    .border(
                        width = 1.7.dp,
                        color = if (item.isPurchased) NightRoyal else Color(0xFF425E96),
                        shape = RoundedCornerShape(6.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (item.isPurchased) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Desmarcar ${item.name}",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        ProductVisualThumbnail(
            name = item.name,
            category = item.category,
            photoUri = item.photoUri,
            size = 36.dp
        )

        Spacer(Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (item.isPurchased) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (item.isPurchased) InkNavyMuted else InkNavyDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subParts = buildList {
                if (item.estimatedPriceCents > 0L) add("Est. ${DateUtils.formatCurrencyBrl(item.estimatedPriceCents)}")
                if (item.notes.isNotBlank()) add(item.notes)
            }
            if (subParts.isNotEmpty()) {
                Text(
                    text = subParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkNavyMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.width(6.dp))

        Text(
            text = ShoppingCategory.formatQuantity(item.quantity, item.unit),
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            color = InkNavyDark,
            maxLines = 1
        )

        IconButton(
            onClick = onEdit,
            modifier = Modifier.testTag("shopping_edit_${item.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Editar ${item.name}",
                tint = NightRoyal,
                modifier = Modifier.size(19.dp)
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("shopping_delete_${item.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Excluir ${item.name}",
                tint = SoftDanger,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun CategoryGridRow(
    categories: List<String>,
    selectedCategory: String?,
    counts: Map<String, Int>,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        categories.forEach { cat ->
            val isSelected = selectedCategory == cat
            val count = counts[cat] ?: 0
            val shape = RoundedCornerShape(18.dp)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(82.dp)
                    .shadow(8.dp, shape, ambientColor = NightDeep, spotColor = NightDeep)
                    .clip(shape)
                    .background(
                        if (isSelected) {
                            Brush.verticalGradient(listOf(Color(0xFFFFFAE0), Color(0xFFFDE6A2)))
                        } else {
                            Brush.verticalGradient(
                                listOf(Color(0xFFF9FAFE), Color(0xFFECEFF9), Color(0xFFFAF1E5))
                            )
                        }
                    )
                    .border(
                        width = if (isSelected) 1.8.dp else 1.1.dp,
                        color = if (isSelected) GoldBright else Color.White,
                        shape = shape
                    )
                    .clickable { onSelect(cat) }
                    .testTag("shopping_category_${cat.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    ShoppingCategoryIcon(category = cat, size = 34.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = ShoppingCategory.label(cat),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 12.sp
                        ),
                        color = InkNavyDark,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (count > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(NightRoyal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = GoldLight,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
