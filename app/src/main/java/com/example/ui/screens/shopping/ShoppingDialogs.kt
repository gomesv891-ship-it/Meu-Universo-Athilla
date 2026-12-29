package com.example.ui.screens.shopping

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.HomeInventoryEntity
import com.example.data.local.PurchaseHistoryEntity
import com.example.data.local.ShoppingCategory
import com.example.data.local.ShoppingItemEntity
import com.example.ui.components.ProductVisualThumbnail
import com.example.ui.theme.CardMidPearl
import com.example.ui.theme.CardTopIce
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.util.DateUtils
import com.example.util.DiaryMediaStore
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

private fun parseCurrencyToCents(raw: String): Long {
    val clean = raw.trim().replace("R$", "").replace(" ", "").replace(".", "").replace(",", ".")
    val value = clean.toDoubleOrNull() ?: return 0L
    return (value * 100.0).roundToLong().coerceAtLeast(0L)
}

private fun formatCentsInput(cents: Long): String {
    if (cents <= 0L) return ""
    return "%.2f".format(java.util.Locale("pt", "BR"), cents / 100.0)
}

private fun parseQtyInput(raw: String, fallback: Double = 1.0): Double {
    val normalized = raw.trim().replace(",", ".")
    return normalized.toDoubleOrNull()?.coerceAtLeast(0.0) ?: fallback
}

private fun formatQtyInput(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString()
    else "%.1f".format(java.util.Locale("pt", "BR"), value)
}

@Composable
fun ShoppingItemFormDialog(
    existing: ShoppingItemEntity?,
    initialCategory: String = ShoppingCategory.FRALDAS,
    onDismiss: () -> Unit,
    onSave: (ShoppingItemEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: initialCategory) }
    var quantityText by remember { mutableStateOf(formatQtyInput(existing?.quantity ?: 1.0)) }
    var unit by remember { mutableStateOf(existing?.unit ?: "unidade") }
    var priceText by remember { mutableStateOf(formatCentsInput(existing?.estimatedPriceCents ?: 0L)) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var photoUri by remember { mutableStateOf(existing?.photoUri) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                DiaryMediaStore.copyMediaToPermanentStorage(context, uri, isVideo = false)
                    .onSuccess { saved -> photoUri = saved }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "Adicionar à Lista" else "Editar Produto",
                style = MaterialTheme.typography.titleLarge,
                color = InkNavyDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProductVisualThumbnail(
                        name = name.ifBlank { ShoppingCategory.label(category) },
                        category = category,
                        photoUri = photoUri,
                        size = 48.dp
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri == null) "Foto (opcional)" else "Trocar foto")
                    }
                    if (photoUri != null) {
                        TextButton(onClick = { photoUri = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remover foto", tint = SoftDanger)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Nome do produto") },
                    placeholder = { Text("Ex.: Fralda M, Lenço umedecido") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shopping_item_name_input")
                )

                Text("Categoria", style = MaterialTheme.typography.labelLarge, color = InkNavyDark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShoppingCategory.all.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(ShoppingCategory.label(cat)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NightRoyal,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        label = { Text("Quantidade") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unidade") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShoppingCategory.commonUnits.forEach { u ->
                        FilterChip(
                            selected = unit.equals(u, ignoreCase = true),
                            onClick = { unit = u },
                            label = { Text(u) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldRich.copy(alpha = 0.25f),
                                selectedLabelColor = InkNavyDark
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Preço estimado (R$)") },
                    placeholder = { Text("Ex.: 59,90") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observação (opcional)") },
                    placeholder = { Text("Marca, tamanho ou preferência") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMsg?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = SoftDanger)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isBlank()) {
                        errorMsg = "Informe o nome do produto."
                        return@Button
                    }
                    val qty = parseQtyInput(quantityText, 1.0).coerceAtLeast(0.1)
                    onSave(
                        ShoppingItemEntity(
                            id = existing?.id ?: 0L,
                            name = trimmed,
                            category = category,
                            quantity = qty,
                            unit = unit.trim().ifBlank { "unidade" },
                            estimatedPriceCents = parseCurrencyToCents(priceText),
                            notes = notes.trim(),
                            photoUri = photoUri,
                            isPurchased = existing?.isPurchased ?: false,
                            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                modifier = Modifier.testTag("shopping_item_save_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun ConfirmPurchaseDialog(
    item: ShoppingItemEntity,
    onDismiss: () -> Unit,
    onConfirm: (amountPaidCents: Long, addToInventory: Boolean, expirationMillis: Long?, removeFromList: Boolean) -> Unit
) {
    var paidText by remember { mutableStateOf(formatCentsInput(item.estimatedPriceCents)) }
    var addToInventory by remember { mutableStateOf(true) }
    var expirationText by remember { mutableStateOf("") }
    var removeFromList by remember { mutableStateOf(false) }
    var dateError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Marcar como comprado",
                style = MaterialTheme.typography.titleLarge,
                color = InkNavyDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardTopIce,
                    border = BorderStroke(1.dp, GoldRich.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProductVisualThumbnail(item.name, item.category, item.photoUri, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                            Text(
                                text = "${ShoppingCategory.formatQuantity(item.quantity, item.unit)} • ${ShoppingCategory.label(item.category)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyMuted
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = paidText,
                    onValueChange = { paidText = it },
                    label = { Text("Valor pago (R$)") },
                    placeholder = { Text("Ex.: 48,90") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_purchase_price_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Adicionar ao Estoque em Casa", style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                        Text(
                            "Se já estiver no estoque, soma a quantidade sem duplicar",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkNavyMuted
                        )
                    }
                    Switch(
                        checked = addToInventory,
                        onCheckedChange = { addToInventory = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = NightRoyal)
                    )
                }

                if (addToInventory) {
                    OutlinedTextField(
                        value = expirationText,
                        onValueChange = {
                            expirationText = it
                            dateError = null
                        },
                        label = { Text("Validade (opcional • dd/mm/aaaa)") },
                        placeholder = { Text("Ex.: 15/12/2027") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Remover da lista após comprar", style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                        Text("Caso contrário, permanece marcada como comprada", style = MaterialTheme.typography.bodySmall, color = InkNavyMuted)
                    }
                    Switch(
                        checked = removeFromList,
                        onCheckedChange = { removeFromList = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = NightRoyal)
                    )
                }

                dateError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = SoftDanger)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val expMillis = if (addToInventory && expirationText.isNotBlank()) {
                        val parsed = DateUtils.parseDateInput(expirationText)
                        if (parsed == null) {
                            dateError = "Data inválida. Use o formato dd/mm/aaaa."
                            return@Button
                        }
                        parsed
                    } else null
                    onConfirm(
                        parseCurrencyToCents(paidText),
                        addToInventory,
                        expMillis,
                        removeFromList
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                modifier = Modifier.testTag("confirm_purchase_button")
            ) {
                Text("Confirmar compra")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun InventoryItemFormDialog(
    existing: HomeInventoryEntity?,
    onDismiss: () -> Unit,
    onSave: (HomeInventoryEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: ShoppingCategory.FRALDAS) }
    var quantityText by remember { mutableStateOf(formatQtyInput(existing?.quantity ?: 1.0)) }
    var minQtyText by remember { mutableStateOf(formatQtyInput(existing?.minQuantity ?: 1.0)) }
    var unit by remember { mutableStateOf(existing?.unit ?: "unidade") }
    var expirationText by remember {
        mutableStateOf(existing?.expirationDateMillis?.let { DateUtils.formatDayMonthYear(it) } ?: "")
    }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var photoUri by remember { mutableStateOf(existing?.photoUri) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                DiaryMediaStore.copyMediaToPermanentStorage(context, uri, isVideo = false)
                    .onSuccess { saved -> photoUri = saved }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "Novo item no Estoque" else "Editar Estoque",
                style = MaterialTheme.typography.titleLarge,
                color = InkNavyDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProductVisualThumbnail(
                        name = name.ifBlank { ShoppingCategory.label(category) },
                        category = category,
                        photoUri = photoUri,
                        size = 46.dp
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri == null) "Foto (opcional)" else "Trocar foto")
                    }
                    if (photoUri != null) {
                        TextButton(onClick = { photoUri = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remover foto", tint = SoftDanger)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Nome do produto") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_name_input")
                )

                Text("Categoria", style = MaterialTheme.typography.labelLarge, color = InkNavyDark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShoppingCategory.all.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(ShoppingCategory.label(cat)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NightRoyal,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        label = { Text("Em casa") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minQtyText,
                        onValueChange = { minQtyText = it },
                        label = { Text("Mínimo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unidade de medida") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShoppingCategory.commonUnits.forEach { u ->
                        FilterChip(
                            selected = unit.equals(u, ignoreCase = true),
                            onClick = { unit = u },
                            label = { Text(u) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldRich.copy(alpha = 0.25f),
                                selectedLabelColor = InkNavyDark
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = expirationText,
                    onValueChange = {
                        expirationText = it
                        errorMsg = null
                    },
                    label = { Text("Data de validade (opcional • dd/mm/aaaa)") },
                    placeholder = { Text("Ex.: 20/08/2027") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observação (opcional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SoftDanger) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isBlank()) {
                        errorMsg = "Informe o nome do produto."
                        return@Button
                    }
                    val expMillis = if (expirationText.isNotBlank()) {
                        val parsed = DateUtils.parseDateInput(expirationText)
                        if (parsed == null) {
                            errorMsg = "Data de validade inválida. Use dd/mm/aaaa."
                            return@Button
                        }
                        parsed
                    } else null

                    onSave(
                        HomeInventoryEntity(
                            id = existing?.id ?: 0L,
                            name = trimmed,
                            category = category,
                            quantity = parseQtyInput(quantityText, 1.0),
                            minQuantity = parseQtyInput(minQtyText, 1.0),
                            unit = unit.trim().ifBlank { "unidade" },
                            expirationDateMillis = expMillis,
                            notes = notes.trim(),
                            photoUri = photoUri,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                modifier = Modifier.testTag("inventory_save_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun PurchaseHistoryFormDialog(
    existing: PurchaseHistoryEntity?,
    onDismiss: () -> Unit,
    onSave: (PurchaseHistoryEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.productName ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: ShoppingCategory.FRALDAS) }
    var quantityText by remember { mutableStateOf(formatQtyInput(existing?.quantity ?: 1.0)) }
    var unit by remember { mutableStateOf(existing?.unit ?: "unidade") }
    var paidText by remember { mutableStateOf(formatCentsInput(existing?.amountPaidCents ?: 0L)) }
    var dateText by remember {
        mutableStateOf(DateUtils.formatDayMonthYear(existing?.purchaseDateMillis ?: System.currentTimeMillis()))
    }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "Registrar Compra" else "Editar Compra",
                style = MaterialTheme.typography.titleLarge,
                color = InkNavyDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Produto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShoppingCategory.all.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(ShoppingCategory.label(cat)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NightRoyal,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        label = { Text("Qtd.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unidade") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it },
                        label = { Text("Valor pago (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = {
                            dateText = it
                            errorMsg = null
                        },
                        label = { Text("Data") },
                        placeholder = { Text("dd/mm/aaaa") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observação (opcional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SoftDanger) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isBlank()) {
                        errorMsg = "Informe o nome do produto."
                        return@Button
                    }
                    val dateMillis = DateUtils.parseDateInput(dateText)
                    if (dateMillis == null) {
                        errorMsg = "Data inválida. Use dd/mm/aaaa."
                        return@Button
                    }
                    onSave(
                        PurchaseHistoryEntity(
                            id = existing?.id ?: 0L,
                            productName = trimmed,
                            category = category,
                            quantity = parseQtyInput(quantityText, 1.0).coerceAtLeast(0.1),
                            unit = unit.trim().ifBlank { "unidade" },
                            amountPaidCents = parseCurrencyToCents(paidText),
                            purchaseDateMillis = dateMillis,
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal)
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun MinQuantityDialog(
    item: HomeInventoryEntity,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var minText by remember { mutableStateOf(formatQtyInput(item.minQuantity)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Quantidade mínima", style = MaterialTheme.typography.titleLarge, color = InkNavyDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Defina quando \"${item.name}\" deve sinalizar estoque baixo (${item.unit}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkNavyMuted
                )
                OutlinedTextField(
                    value = minText,
                    onValueChange = { minText = it },
                    label = { Text("Quantidade mínima (${item.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(parseQtyInput(minText, item.minQuantity)) },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal)
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun RestockReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit
) {
    var hourText by remember { mutableStateOf("%02d".format(initialHour.coerceIn(0, 23))) }
    var minuteText by remember { mutableStateOf("%02d".format(initialMinute.coerceIn(0, 59))) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Horário do lembrete de reposição", color = InkNavyDark) },
        text = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                    label = { Text("Hora") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Text(":", style = MaterialTheme.typography.headlineMedium, color = InkNavyDark)
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                    label = { Text("Minuto") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = (hourText.toIntOrNull() ?: initialHour).coerceIn(0, 23)
                    val m = (minuteText.toIntOrNull() ?: initialMinute).coerceIn(0, 59)
                    onSave(h, m)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal)
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
