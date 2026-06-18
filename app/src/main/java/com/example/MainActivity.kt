package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.Equipment
import com.example.data.InventoryLog
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SoftGreen
import com.example.ui.theme.SoftRed
import com.example.ui.theme.SoftYellow
import com.example.ui.viewmodel.InventoryViewModel
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    InventoryAppScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryAppScreen(
    modifier: Modifier = Modifier,
    viewModel: InventoryViewModel = viewModel()
) {
    val context = LocalContext.current
    
    // States from ViewModel
    val equipmentList by viewModel.filteredEquipment.collectAsStateWithLifecycle()
    val allLogs by viewModel.allLogs.collectAsStateWithLifecycle()
    val rawEquipmentList by viewModel.allEquipment.collectAsStateWithLifecycle()
    
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryFilter by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedConditionFilter by viewModel.selectedCondition.collectAsStateWithLifecycle()

    // Screen navigation Tab state
    var selectedTab by remember { mutableStateOf(0) } // 0 = Alat (Equipment), 1 = Riwayat (Logs)

    // Form Dialog States
    var showAddEditDialog by remember { mutableStateOf(false) }
    var activeEquipmentForEdit by remember { mutableStateOf<Equipment?>(null) }

    var showLoanDialog by remember { mutableStateOf(false) }
    var activeEquipmentForLoan by remember { mutableStateOf<Equipment?>(null) }

    var showReturnDialog by remember { mutableStateOf(false) }
    var activeEquipmentForReturn by remember { mutableStateOf<Equipment?>(null) }

    var showConditionDialog by remember { mutableStateOf(false) }
    var activeEquipmentForCondition by remember { mutableStateOf<Equipment?>(null) }

    // Statistics calculations from total list
    val totalDevicesCount = rawEquipmentList.size
    val totalStockSum = rawEquipmentList.sumOf { it.totalQty }
    val currentlyLoanedCount = rawEquipmentList.sumOf { it.loanedQty }
    val currentlyAvailableCount = rawEquipmentList.sumOf { it.availableQty }

    // Predefined lists
    val categories = listOf("Semua", "Oksigenasi", "Diagnostik", "Perawatan Pasien", "Mobilitas", "Lain-lain")
    val conditions = listOf("Baik", "Rusak Ringan", "Perlu Servis")

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // 1. HEADER & GLOBAL ANALYTICS PANEL
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MedicalServices,
                                    contentDescription = "Medical Icon",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Home Care Inventaris",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Manajemen Alat Medis & Pemantauan Pasien",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Simple Statistics Counter Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatCard(
                            title = "Total Alat",
                            value = totalDevicesCount.toString(),
                            subtitle = "$totalStockSum unit stok",
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StatCard(
                            title = "Dipinjam",
                            value = currentlyLoanedCount.toString(),
                            subtitle = "Dipakai pasien",
                            tintColor = SoftYellow,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StatCard(
                            title = "Tersedia",
                            value = currentlyAvailableCount.toString(),
                            subtitle = "Siap kirim",
                            tintColor = SoftGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. TABS BAR
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.List, contentDescription = "Daftar Alat", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Daftar Alat", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal)
                        }
                    },
                    modifier = Modifier.testTag("tab_alat")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, contentDescription = "Riwayat Log", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Riwayat Log", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal)
                        }
                    },
                    modifier = Modifier.testTag("tab_riwayat")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3. MAIN TAB CONTENT COVERS
            if (selectedTab == 0) {
                // PANEL 1: EQUIPMENTS SEARCH, FILTERS, AND LIST
                Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    
                    // Search bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("search_field"),
                        placeholder = { Text("Telusuri nama, merk, nomor seri...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Bersihkan")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                    )

                    // Categories chip scrollable row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { category ->
                            val isSelected = category == selectedCategoryFilter
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.updateCategoryFilter(category) },
                                label = { Text(category, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    // Condition filter subtitle row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Kondisi:", 
                            style = MaterialTheme.typography.bodySmall, 
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                        listOf("Semua", "Baik", "Rusak Ringan", "Perlu Servis").forEach { cond ->
                            val isSelected = cond == selectedConditionFilter
                            InputChip(
                                selected = isSelected,
                                onClick = { viewModel.updateConditionFilter(cond) },
                                label = { Text(cond, fontSize = 11.sp) },
                                modifier = Modifier.height(32.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Equipment List
                    if (equipmentList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Inventory,
                                    contentDescription = "Empty",
                                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Tidak Ada Alat Kesehatan",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Silakan tambah alat atau sesuaikan filter pencarian Anda.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(horizontal = 32.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 88.dp, start = 16.dp, end = 16.dp, top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(equipmentList, key = { it.id }) { item ->
                                EquipmentItemCard(
                                    equipment = item,
                                    onEdit = {
                                        activeEquipmentForEdit = item
                                        showAddEditDialog = true
                                    },
                                    onLoan = {
                                        activeEquipmentForLoan = item
                                        showLoanDialog = true
                                    },
                                    onReturn = {
                                        activeEquipmentForReturn = item
                                        showReturnDialog = true
                                    },
                                    onUpdateCondition = {
                                        activeEquipmentForCondition = item
                                        showConditionDialog = true
                                        
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                // PANEL 2: LOG HISTORY
                Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Text(
                        text = "Riwayat Pemakaian & Perubahan Stok",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )

                    if (allLogs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.HistoryToggleOff,
                                    contentDescription = "Empty Log",
                                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Log Masih Kosong",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Semua aktivitas peminjaman, pengembalian, dan restock akan terekam otomatis di sini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(horizontal = 32.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentPadding = PaddingValues(bottom = 24.dp, start = 16.dp, end = 16.dp, top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(allLogs) { log ->
                                LogItemCard(log = log)
                            }
                        }
                    }
                }
            }
        }

        // 4. FLOATING ACTION BUTTON (Add Equipment)
        if (selectedTab == 0) {
            ExtendedFloatingActionButton(
                onClick = {
                    activeEquipmentForEdit = null
                    showAddEditDialog = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
                    .navigationBarsPadding()
                    .testTag("add_equipment_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Alat Baru")
            }
        }
    }

    // 5. MODAL DIALOGS CONTROL

    // A. ADD/EDIT EQUIPMENT DIALOG
    if (showAddEditDialog) {
        AddEditEquipmentDialog(
            equipment = activeEquipmentForEdit,
            onDismiss = { showAddEditDialog = false },
            onSave = { updatedItem ->
                viewModel.saveEquipment(updatedItem)
                showAddEditDialog = false
                Toast.makeText(
                    context, 
                    if (activeEquipmentForEdit == null) "Alat berhasil didaftarkan!" else "Data alat diperbarui!", 
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDelete = { itemToDelete ->
                viewModel.deleteEquipment(itemToDelete)
                showAddEditDialog = false
                Toast.makeText(context, "Alat dihapus dari inventaris!", Toast.LENGTH_SHORT).show()
            },
            categories = categories.filter { it != "Semua" },
            conditions = conditions
        )
    }

    // B. LOAN EQUIPMENT DIALOG (PINJAM)
    if (showLoanDialog && activeEquipmentForLoan != null) {
        val device = activeEquipmentForLoan!!
        LoanEquipmentDialog(
            equipment = device,
            onDismiss = { showLoanDialog = false },
            onConfirm = { borrower, qty, notes ->
                viewModel.loanEquipment(
                    id = device.id,
                    personName = borrower,
                    qty = qty,
                    notes = notes,
                    onSuccess = {
                        showLoanDialog = false
                        Toast.makeText(context, "Peminjaman berhasil diproses!", Toast.LENGTH_SHORT).show()
                    },
                    onError = { errorText ->
                        Toast.makeText(context, errorText, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }

    // C. RETURN EQUIPMENT DIALOG (KEMBALI)
    if (showReturnDialog && activeEquipmentForReturn != null) {
        val device = activeEquipmentForReturn!!
        ReturnEquipmentDialog(
            equipment = device,
            onDismiss = { showReturnDialog = false },
            conditions = conditions,
            onConfirm = { borrower, qty, endCondition, notes ->
                viewModel.returnEquipment(
                    id = device.id,
                    personName = borrower,
                    qty = qty,
                    condition = endCondition,
                    notes = notes,
                    onSuccess = {
                        showReturnDialog = false
                        Toast.makeText(context, "Pengembalian berhasil terdaftar!", Toast.LENGTH_SHORT).show()
                    },
                    onError = { errorText ->
                        Toast.makeText(context, errorText, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }

    // D. DEDICATED CONDITION UPDATE DIALOG (MANUAL)
    if (showConditionDialog && activeEquipmentForCondition != null) {
        val device = activeEquipmentForCondition!!
        ConditionUpdateDialog(
            equipment = device,
            onDismiss = { showConditionDialog = false },
            conditions = conditions,
            onConfirm = { newCond, notes ->
                viewModel.updateCondition(device.id, newCond, notes)
                showConditionDialog = false
                Toast.makeText(context, "Kondisi alat diperbarui!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

// ==========================================
// COMPOSABLE SUB-COMPONENTS
// ==========================================

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    tintColor: Color? = null
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                title, 
                fontSize = 11.sp, 
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = tintColor ?: MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                subtitle, 
                fontSize = 10.sp, 
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EquipmentItemCard(
    equipment: Equipment,
    onEdit: () -> Unit,
    onLoan: () -> Unit,
    onReturn: () -> Unit,
    onUpdateCondition: () -> Unit
) {
    // Condition color helpers
    val condColor = when (equipment.condition) {
        "Baik" -> SoftGreen
        "Rusak Ringan" -> SoftYellow
        else -> SoftRed
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("equipment_card_${equipment.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Row 1: Header Category badge & Edit Pen Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Chip Badge
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = equipment.category,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Update direct condition text tap indicator
                    Surface(
                        color = condColor.copy(alpha = 0.15f),
                        contentColor = condColor,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clickable { onUpdateCondition() }
                            .padding(end = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(condColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = equipment.condition,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Ubah Kondisi", modifier = Modifier.size(12.dp))
                        }
                    }

                    // Edit Pen Button
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("edit_button_${equipment.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Row 2: Equipment Name, Brand & Serial
            Text(
                text = equipment.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            if (equipment.brand.isNotEmpty() || equipment.serialNumber.isNotEmpty()) {
                val detailsMark = buildString {
                    if (equipment.brand.isNotEmpty()) append(equipment.brand)
                    if (equipment.serialNumber.isNotEmpty()) {
                        if (isNotEmpty()) append(" — ")
                        append("SN: ${equipment.serialNumber}")
                    }
                }
                Text(
                    text = detailsMark,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            // Description / notes
            if (equipment.notes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = equipment.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Row 3: Stock state indicators & Actions buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stock Info Text Labels
                Column {
                    Text(
                        text = "Total Stok: ${equipment.totalQty} unit",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Tersedia: ${equipment.availableQty}",
                            fontSize = 11.sp,
                            color = if (equipment.availableQty > 0) SoftGreen else SoftRed,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Dipinjam: ${equipment.loanedQty}",
                            fontSize = 11.sp,
                            color = if (equipment.loanedQty > 0) SoftYellow else MaterialTheme.colorScheme.outline
                        )
                    }
                }

                // Call for actions (Pinjam/Kembali buttons)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Kembali
                    FilledTonalButton(
                        onClick = onReturn,
                        enabled = equipment.loanedQty > 0,
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("return_button_${equipment.id}"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Input, contentDescription = "Kembali", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kembali", fontSize = 11.sp)
                    }

                    // Pinjam
                    Button(
                        onClick = onLoan,
                        enabled = equipment.availableQty > 0,
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("loan_button_${equipment.id}"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        /* Active medical hand out style */
                        Icon(Icons.Default.Output, contentDescription = "Pinjam", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pinjam", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun LogItemCard(log: InventoryLog) {
    val (color, label, icon) = when (log.actionType) {
        "TAMBAH" -> Triple(SoftGreen, "Stok Baru", Icons.Default.AddCircle)
        "PINJAM" -> Triple(SoftYellow, "Dipinjam", Icons.Default.Output)
        "KEMBALI" -> Triple(MaterialTheme.colorScheme.primary, "Dikembalikan", Icons.Default.Input)
        "KONDISI" -> Triple(MaterialTheme.colorScheme.tertiary, "Status Kondisi", Icons.Default.Info)
        else -> Triple(MaterialTheme.colorScheme.outline, "Update", Icons.Default.EditNote)
    }

    val stamp = remember(log.timestamp) {
        val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID"))
        sdf.format(Date(log.timestamp))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = color.copy(alpha = 0.15f),
                contentColor = color,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = log.equipmentName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stamp,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Detail message
                Text(
                    text = log.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Label tag footer
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = color.copy(alpha = 0.1f),
                        contentColor = color,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (log.personName.isNotEmpty()) {
                        Text(
                            text = "Oleh: ${log.personName}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// FORM DIALOGS CODES
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEquipmentDialog(
    equipment: Equipment?,
    onDismiss: () -> Unit,
    onSave: (Equipment) -> Unit,
    onDelete: (Equipment) -> Unit,
    categories: List<String>,
    conditions: List<String>
) {
    var name by remember { mutableStateOf(equipment?.name ?: "") }
    var selectedCategory by remember { mutableStateOf(equipment?.category ?: "Oksigenasi") }
    var brand by remember { mutableStateOf(equipment?.brand ?: "") }
    var serialNumber by remember { mutableStateOf(equipment?.serialNumber ?: "") }
    var totalQty by remember { mutableStateOf(equipment?.totalQty?.toString() ?: "1") }
    var selectedCondition by remember { mutableStateOf(equipment?.condition ?: "Baik") }
    var notes by remember { mutableStateOf(equipment?.notes ?: "") }

    var isCategoryDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (equipment == null) "Registrasi Alat Baru" else "Edit Spesifikasi Alat",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Name Field
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Alat Kesehatan*") },
                    placeholder = { Text("misal: Oxygen Concentrator / Kursi Roda") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("form_name_field")
                )

                // Category selection dropdown
                ExposedDropdownMenuBox(
                    expanded = isCategoryDropdownExpanded,
                    onExpandedChange = { isCategoryDropdownExpanded = !isCategoryDropdownExpanded }
                ) {
                    OutlinedTextField(
                        readOnly = true,
                        value = selectedCategory,
                        onValueChange = {},
                        label = { Text("Kategori Alat*") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCategoryDropdownExpanded) },
                        colors = OutlinedTextFieldDefaults.colors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = isCategoryDropdownExpanded,
                        onDismissRequest = { isCategoryDropdownExpanded = false }
                    ) {
                        categories.forEach { selection ->
                            DropdownMenuItem(
                                text = { Text(selection) },
                                onClick = {
                                    selectedCategory = selection
                                    isCategoryDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Brand
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Merk / Produsen") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    // Serial Number
                    OutlinedTextField(
                        value = serialNumber,
                        onValueChange = { serialNumber = it },
                        label = { Text("No. Seri") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Total Quantity Text Field
                OutlinedTextField(
                    value = totalQty,
                    onValueChange = { input ->
                        // Only positive integer allow
                        if (input.trim().all { it.isDigit() }) {
                            totalQty = input
                        }
                    },
                    label = { Text("Total Stok Alat*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("form_qty_field")
                )

                // Condition Choice Chips
                Column {
                    Text(
                        text = "Kondisi Alat saat ini:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        conditions.forEach { cond ->
                            val active = cond == selectedCondition
                            InputChip(
                                selected = active,
                                onClick = { selectedCondition = cond },
                                label = { Text(cond) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Notes Description
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan / Keterangan Lokasi") },
                    placeholder = { Text("misal: Lemari A, dipinjamkan dg selang cadangan") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || totalQty.isBlank() || totalQty.toIntOrNull() ?: 0 <= 0) {
                        return@Button
                    }
                    val qtyVal = totalQty.toInt()
                    val result = equipment?.copy(
                        name = name.trim(),
                        category = selectedCategory,
                        brand = brand.trim(),
                        serialNumber = serialNumber.trim(),
                        totalQty = qtyVal,
                        condition = selectedCondition,
                        notes = notes.trim()
                    ) ?: Equipment(
                        name = name.trim(),
                        category = selectedCategory,
                        brand = brand.trim(),
                        serialNumber = serialNumber.trim(),
                        totalQty = qtyVal,
                        loanedQty = 0,
                        condition = selectedCondition,
                        notes = notes.trim()
                    )
                    onSave(result)
                },
                enabled = name.isNotBlank() && totalQty.isNotBlank() && (totalQty.toIntOrNull() ?: 0) > 0,
                modifier = Modifier.testTag("form_submit_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            Row {
                if (equipment != null) {
                    TextButton(
                        onClick = { onDelete(equipment) },
                        colors = ButtonDefaults.textButtonColors(contentColor = SoftRed)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hapus")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        }
    )
}

@Composable
fun LoanEquipmentDialog(
    equipment: Equipment,
    onDismiss: () -> Unit,
    onConfirm: (borrower: String, quantity: Int, notes: String) -> Unit
) {
    var borrowerName by remember { mutableStateOf("") }
    var qtyToLoan by remember { mutableStateOf(1) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Formulir Pinjam Alat", fontWeight = FontWeight.Bold)
                Text(
                    text = equipment.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Stok Tersedia:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${equipment.availableQty} unit", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                // Borrower field
                OutlinedTextField(
                    value = borrowerName,
                    onValueChange = { borrowerName = it },
                    label = { Text("Nama Lengkap Peminjam / Pasien*") },
                    placeholder = { Text("misal: Ibu Sri Rahayu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("loan_person_input")
                )

                // Quantity selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jumlah Pinjam:", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (qtyToLoan > 1) qtyToLoan-- },
                            enabled = qtyToLoan > 1
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Kurang")
                        }
                        Text(
                            text = qtyToLoan.toString(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        IconButton(
                            onClick = { if (qtyToLoan < equipment.availableQty) qtyToLoan++ },
                            enabled = qtyToLoan < equipment.availableQty
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah")
                        }
                    }
                }

                // Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Keperluan / Keterangan Lain") },
                    placeholder = { Text("misal: Saturasi turun <90, alamat Jl. Merpati No 8") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (borrowerName.isNotBlank() && qtyToLoan <= equipment.availableQty) {
                        onConfirm(borrowerName.trim(), qtyToLoan, notes.trim())
                    }
                },
                enabled = borrowerName.isNotBlank() && qtyToLoan <= equipment.availableQty,
                modifier = Modifier.testTag("loan_submit_btn")
            ) {
                Text("Proses Pinjam")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun ReturnEquipmentDialog(
    equipment: Equipment,
    conditions: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (returner: String, quantity: Int, endCondition: String, notes: String) -> Unit
) {
    var returnerName by remember { mutableStateOf("") }
    var qtyToReturn by remember { mutableStateOf(1) }
    var selectedCondition by remember { mutableStateOf(equipment.condition) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Formulir Pengembalian Alat", fontWeight = FontWeight.Bold)
                Text(
                    text = equipment.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sedang Dipinjam:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${equipment.loanedQty} unit", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.secondary)
                    }
                }

                // Returner field
                OutlinedTextField(
                    value = returnerName,
                    onValueChange = { returnerName = it },
                    label = { Text("Nama Pengembali / Pasien*") },
                    placeholder = { Text("misal: Keluarga Ibu Sri Rahayu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("return_person_input")
                )

                // Quantity returning
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jumlah Kembali:", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (qtyToReturn > 1) qtyToReturn-- },
                            enabled = qtyToReturn > 1
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Kurang")
                        }
                        Text(
                            text = qtyToReturn.toString(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        IconButton(
                            onClick = { if (qtyToReturn < equipment.loanedQty) qtyToReturn++ },
                            enabled = qtyToReturn < equipment.loanedQty
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah")
                        }
                    }
                }

                // Final returned condition selection
                Column {
                    Text(
                        text = "Kondisi Alat saat Kembali:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        conditions.forEach { cond ->
                            val isSel = cond == selectedCondition
                            InputChip(
                                selected = isSel,
                                onClick = { selectedCondition = cond },
                                label = { Text(cond) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Return notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Kondisi / Kelengkapan") },
                    placeholder = { Text("misal: Selang sudah steril, tabung habis isi") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (returnerName.isNotBlank() && qtyToReturn <= equipment.loanedQty) {
                        onConfirm(returnerName.trim(), qtyToReturn, selectedCondition, notes.trim())
                    }
                },
                enabled = returnerName.isNotBlank() && qtyToReturn <= equipment.loanedQty,
                modifier = Modifier.testTag("return_submit_btn")
            ) {
                Text("Proses Kembali")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun ConditionUpdateDialog(
    equipment: Equipment,
    conditions: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (condition: String, notes: String) -> Unit
) {
    var selectedCondition by remember { mutableStateOf(equipment.condition) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Perbarui Kondisi Alat", fontWeight = FontWeight.Bold)
                Text(
                    text = equipment.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Pilih kondisi fisik terbaru alat medis ini:", fontSize = 13.sp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    conditions.forEach { cond ->
                        val isSel = cond == selectedCondition
                        InputChip(
                            selected = isSel,
                            onClick = { selectedCondition = cond },
                            label = { Text(cond) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Detail Perawatan / Kerusakan (Wajib)") },
                    placeholder = { Text("misal: Selesai kalibrasi/pembersihan berkala") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedCondition, notes.trim()) },
                enabled = notes.isNotBlank()
            ) {
                Text("Perbarui")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
