package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.CafeProfileEntity
import com.example.data.db.MenuItemEntity
import com.example.data.model.MenuCategory
import com.example.ui.components.BlissTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SageProfit
import com.example.util.FormatUtils

@Composable
fun MenuScreen(
    profile: CafeProfileEntity,
    menuItems: List<MenuItemEntity>,
    onSave: (MenuItemEntity, Uri?) -> Unit,
    onDelete: (MenuItemEntity) -> Unit,
    onAddStarterMenu: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val sym = profile.currencySymbol
    var search by remember { mutableStateOf("") }
    var catFilter by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<MenuItemEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<MenuItemEntity?>(null) }

    val filtered = remember(menuItems, search, catFilter) {
        menuItems.filter {
            (catFilter == "All" || it.category == catFilter) &&
                (search.isBlank() || it.name.contains(search, true) || it.barcode.contains(search, true))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Default.Add, "Add Product") }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            BlissTopBar("Menu Catalog", "${menuItems.size} items • product info manager", onBack = onBack)
            OutlinedTextField(search, { search = it }, leadingIcon = { Icon(Icons.Default.Search, "Search") }, placeholder = { Text("Search product or barcode...") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All") + MenuCategory.entries.map { it.label }) { c ->
                    FilterChip(selected = catFilter == c, onClick = { catFilter = c }, label = { Text(c) })
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Cake,
                            title = if (menuItems.isEmpty()) "Your menu catalog is empty" else "No matching products",
                            subtitle = "Manage Cakes, Pastries, Coffee, Cold Coffee, Milkshakes, Desserts & Snacks.",
                            actionLabel = "Add Product",
                            onAction = { editing = null; showEditor = true },
                            secondaryLabel = if (menuItems.isEmpty()) "Insert Cafe Bliss Menu Template" else null,
                            onSecondary = onAddStarterMenu
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        val fallback = if (item.category in listOf(MenuCategory.COFFEE.label, MenuCategory.TEA.label, MenuCategory.COLD_COFFEE.label, MenuCategory.MILKSHAKES.label)) R.drawable.img_bliss_coffee else R.drawable.img_bliss_cakes
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!item.imageUri.isNullOrBlank()) {
                                    AsyncImage(model = Uri.parse(item.imageUri), contentDescription = item.name, contentScale = ContentScale.Crop, modifier = Modifier.size(66.dp).clip(RoundedCornerShape(14.dp)))
                                } else {
                                    Image(painter = painterResource(fallback), contentDescription = item.name, contentScale = ContentScale.Crop, modifier = Modifier.size(66.dp).clip(RoundedCornerShape(14.dp)))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.category + if (item.barcode.isNotBlank()) " • ${item.barcode}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(FormatUtils.formatCurrency(item.price, sym), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                        StatusPill(if (item.isAvailable) "Available" else "Unavailable", if (item.isAvailable) SageProfit else RoseExpense)
                                    }
                                }
                                Column {
                                    IconButton(onClick = { editing = item; showEditor = true }) { Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = { deleteTarget = item }) { Icon(Icons.Default.DeleteOutline, "Delete", tint = RoseExpense, modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showEditor) {
        var name by remember { mutableStateOf(editing?.name.orEmpty()) }
        var category by remember { mutableStateOf(editing?.category ?: MenuCategory.CAKES.label) }
        var price by remember { mutableStateOf(editing?.price?.let { FormatUtils.formatNumber(it) }.orEmpty()) }
        var desc by remember { mutableStateOf(editing?.description.orEmpty()) }
        var barcode by remember { mutableStateOf(editing?.barcode.orEmpty()) }
        var avail by remember { mutableStateOf(editing?.isAvailable ?: true) }
        var picked by remember { mutableStateOf<Uri?>(null) }
        var err by remember { mutableStateOf<String?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) picked = it }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editing == null) "Add Product" else "Edit Product", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (picked != null || editing?.imageUri != null) "Change Photo" else "Upload Product Photo")
                    }
                    OutlinedTextField(name, { name = it }, label = { Text("Product Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(price, { price = it }, label = { Text("Price ($sym)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MenuCategory.entries) { c -> FilterChip(selected = category == c.label, onClick = { category = c.label }, label = { Text(c.label) }) }
                    }
                    OutlinedTextField(barcode, { barcode = it }, label = { Text("Barcode (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Available")
                        Switch(checked = avail, onCheckedChange = { avail = it })
                    }
                    err?.let { Text(it, color = RoseExpense, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = price.toDoubleOrNull()
                    if (name.isBlank() || p == null || p <= 0.0) err = "Enter valid name and price."
                    else { onSave(MenuItemEntity(editing?.id ?: 0L, name.trim(), category, p, desc.trim(), avail, barcode.trim(), editing?.imageUri, editing?.createdAt ?: System.currentTimeMillis()), picked); showEditor = false }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { t ->
        ConfirmDeleteDialog("Delete Product?", "Remove ${t.name} from catalog?", { onDelete(t); deleteTarget = null }, { deleteTarget = null })
    }
}
