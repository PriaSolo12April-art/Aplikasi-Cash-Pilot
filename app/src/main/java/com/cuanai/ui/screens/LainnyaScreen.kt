package com.cuanai.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuanai.data.local.model.Dompet
import com.cuanai.data.local.model.Kategori
import com.cuanai.ui.theme.CategoryIcons
import com.cuanai.ui.theme.ClayColors
import com.cuanai.ui.theme.clayCard
import com.cuanai.ui.viewmodel.FinanceViewModel
import kotlinx.coroutines.launch
import java.io.OutputStream

@Composable
fun LainnyaScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val categories by viewModel.categories.collectAsState()

    val prefs = remember { context.getSharedPreferences("cuan_prefs", android.content.Context.MODE_PRIVATE) }
    var currentUserName by remember { mutableStateOf(prefs.getString("user_name", "Pengguna") ?: "Pengguna") }

    // Dialog trigger states
    var showSuccessRestoreDialog by remember { mutableStateOf(false) }
    var showFailedRestoreDialog by remember { mutableStateOf(false) }

    // Wallet settings dialog states
    var showWalletDialog by remember { mutableStateOf(false) }
    var showEditWalletDialog by remember { mutableStateOf(false) }
    var selectedWalletToEdit by remember { mutableStateOf<Dompet?>(null) }
    var editWalletAmountStr by remember { mutableStateOf("") }
    var showAddWalletDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }

    // Profil & Akun states
    var showProfileDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editProfileName by remember { mutableStateOf("") }

    // Kelola Kategori states
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showEditCategoryBudgetDialog by remember { mutableStateOf(false) }
    var selectedCategoryForBudget by remember { mutableStateOf<Kategori?>(null) }
    var editCategoryBudgetStr by remember { mutableStateOf("") }
    var showCategoryEditorDialog by remember { mutableStateOf(false) }
    var categoryBeingEdited by remember { mutableStateOf<Kategori?>(null) }

    // Tampilan states
    var showThemeDialog by remember { mutableStateOf(false) }
    var selectedTheme by remember { mutableStateOf(prefs.getString("app_theme", "Mode Sistem") ?: "Mode Sistem") }

    // Notifikasi & Pengingat states
    var showNotificationDialog by remember { mutableStateOf(false) }
    var dailyReminderEnabled by remember { mutableStateOf(prefs.getBoolean("daily_reminder", true)) }

    // Mata uang states
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var selectedCurrency by remember { mutableStateOf(prefs.getString("app_currency", "IDR (Rp)") ?: "IDR (Rp)") }

    // Launcher for Export Backup file creation
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val encryptedBytes = viewModel.exportDatabaseEncrypted()
                if (encryptedBytes.isNotEmpty()) {
                    val outputStream: OutputStream? = context.contentResolver.openOutputStream(uri)
                    outputStream?.use { out ->
                        out.write(encryptedBytes)
                    }
                    Toast.makeText(context, "Backup berhasil diekspor & dienkripsi!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "Gagal mengekspor backup: Database kosong", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Gagal mengekspor backup", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Launcher for Import Backup file selection
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val encryptedBytes = inputStream?.readBytes()
                if (encryptedBytes != null) {
                    val success = viewModel.importDatabaseEncrypted(encryptedBytes)
                    if (success) {
                        showSuccessRestoreDialog = true
                    } else {
                        showFailedRestoreDialog = true
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showFailedRestoreDialog = true
            }
        }
    }

    // Launcher untuk ekspor CSV transaksi (bisa dibuka di Excel / Google Sheets)
    val scope = rememberCoroutineScope()
    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val csv = viewModel.exportTransactionsCsv()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(context, "CSV transaksi berhasil diekspor!", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(context, "Gagal mengekspor CSV", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showSuccessRestoreDialog) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Restorasi Berhasil") },
            text = { Text("Data transaksi dan obrolan berhasil dipulihkan secara aman. Aplikasi perlu dimuat ulang sekarang.") },
            confirmButton = {
                Button(
                    onClick = {
                        android.os.Process.killProcess(android.os.Process.myPid())
                    }
                ) {
                    Text("Muat Ulang Aplikasi")
                }
            }
        )
    }

    if (showFailedRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showFailedRestoreDialog = false },
            title = { Text("Restorasi Gagal") },
            text = { Text("File backup tidak valid, kunci dekripsi tidak cocok, atau data terkorupsi.") },
            confirmButton = {
                Button(onClick = { showFailedRestoreDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    // Dompet & Saldo list dialog details
    if (showWalletDialog) {
        AlertDialog(
            onDismissRequest = { showWalletDialog = false },
            title = { Text("Dompet & Saldo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    wallets.forEach { wallet ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryIcons.resolve(wallet.ikonEmoji),
                                        contentDescription = wallet.nama,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(wallet.nama, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "Rp ${formatNum(wallet.saldo)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    selectedWalletToEdit = wallet
                                    editWalletAmountStr = wallet.saldo.toString()
                                    showEditWalletDialog = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Saldo",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            // Hanya boleh hapus jika dompet lebih dari satu
                            if (wallets.size > 1) {
                                IconButton(onClick = { viewModel.deleteWallet(wallet.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Hapus Dompet",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showAddWalletDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { showTransferDialog = true },
                            enabled = wallets.size >= 2,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Transfer", fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showWalletDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    // Tambah dompet baru (bank / e-wallet / tunai lain)
    if (showAddWalletDialog) {
        var newWalletName by remember { mutableStateOf("") }
        var newWalletBalanceStr by remember { mutableStateOf("") }
        var newWalletIconKey by remember { mutableStateOf("bank") }

        AlertDialog(
            onDismissRequest = { showAddWalletDialog = false },
            title = { Text("Tambah Dompet Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Tambahkan bank, e-wallet, atau tempat uang lainnya. Ini hanya catatan tampilan — tidak terhubung ke bank asli.")
                    OutlinedTextField(
                        value = newWalletName,
                        onValueChange = { newWalletName = it },
                        label = { Text("Nama (mis. Mandiri, DANA, OVO)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newWalletBalanceStr,
                        onValueChange = { if (it.all { c -> c.isDigit() }) newWalletBalanceStr = it },
                        label = { Text("Saldo Saat Ini (Rp)") },
                        visualTransformation = ThousandSeparatorTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Pilih ikon:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CategoryIcons.walletChoices.size) { i ->
                            val choice = CategoryIcons.walletChoices[i]
                            val isSelected = newWalletIconKey == choice.key
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { newWalletIconKey = choice.key },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = choice.icon,
                                    contentDescription = choice.label,
                                    tint = if (isSelected) androidx.compose.ui.graphics.Color.White
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addWallet(
                            newWalletName.trim(),
                            newWalletBalanceStr.toLongOrNull() ?: 0L,
                            newWalletIconKey
                        )
                        showAddWalletDialog = false
                    },
                    enabled = newWalletName.isNotBlank()
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                Button(
                    onClick = { showAddWalletDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text("Batal")
                }
            }
        )
    }

    // Transfer antar dompet (mis. tarik tunai BCA -> Tunai)
    if (showTransferDialog) {
        var fromWallet by remember { mutableStateOf<Dompet?>(null) }
        var toWallet by remember { mutableStateOf<Dompet?>(null) }
        var transferAmountStr by remember { mutableStateOf("") }
        val transferAmount = transferAmountStr.toLongOrNull() ?: 0L

        AlertDialog(
            onDismissRequest = { showTransferDialog = false },
            title = { Text("Transfer Antar Dompet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Pindahkan saldo antar dompet, mis. tarik tunai dari bank. Tidak dihitung sebagai pengeluaran.")
                    Text("Dari:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        wallets.forEach { w ->
                            FilterChip(
                                selected = fromWallet?.id == w.id,
                                onClick = { fromWallet = w },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryIcons.resolve(w.ikonEmoji),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("${w.nama} — Rp ${formatNum(w.saldo)}") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Text("Ke:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        wallets.filter { it.id != fromWallet?.id }.forEach { w ->
                            FilterChip(
                                selected = toWallet?.id == w.id,
                                onClick = { toWallet = w },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryIcons.resolve(w.ikonEmoji),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(w.nama) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    OutlinedTextField(
                        value = transferAmountStr,
                        onValueChange = { if (it.all { c -> c.isDigit() }) transferAmountStr = it },
                        label = { Text("Nominal Transfer (Rp)") },
                        visualTransformation = ThousandSeparatorTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (fromWallet != null && transferAmount > fromWallet!!.saldo) {
                        Text(
                            text = "Saldo ${fromWallet!!.nama} tidak cukup!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.transferBetweenWallets(fromWallet!!.id, toWallet!!.id, transferAmount)
                        showTransferDialog = false
                    },
                    enabled = fromWallet != null && toWallet != null &&
                        transferAmount > 0 && transferAmount <= (fromWallet?.saldo ?: 0L)
                ) {
                    Text("Transfer")
                }
            },
            dismissButton = {
                Button(
                    onClick = { showTransferDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text("Batal")
                }
            }
        )
    }

    // Edit wallet sub-dialog
    if (showEditWalletDialog && selectedWalletToEdit != null) {
        AlertDialog(
            onDismissRequest = { showEditWalletDialog = false },
            title = { Text("Edit Saldo: ${selectedWalletToEdit!!.nama}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ubah nominal saldo saat ini untuk akun ${selectedWalletToEdit!!.nama}.")
                    OutlinedTextField(
                        value = editWalletAmountStr,
                        onValueChange = { if (it.all { char -> char.isDigit() }) editWalletAmountStr = it },
                        label = { Text("Saldo Baru (Rp)") },
                        visualTransformation = ThousandSeparatorTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = editWalletAmountStr.toLongOrNull() ?: 0L
                        viewModel.updateWalletBalance(selectedWalletToEdit!!.id, amount)
                        showEditWalletDialog = false
                        selectedWalletToEdit = null
                        editWalletAmountStr = ""
                    },
                    enabled = editWalletAmountStr.isNotEmpty()
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        showEditWalletDialog = false
                        selectedWalletToEdit = null
                        editWalletAmountStr = ""
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text("Batal")
                }
            }
        )
    }

    // 1. Profil & Akun Dialogs
    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Profil Pengguna") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Nama Pengguna: $currentUserName", fontWeight = FontWeight.Bold)
                    Text("Aplikasi: Cash Pilot v1.1.0 (State-of-the-Art)")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            editProfileName = currentUserName
                            showEditProfileDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ubah Nama")
                    }
                    Button(
                        onClick = {
                            prefs.edit().clear().apply()
                            android.os.Process.killProcess(android.os.Process.myPid())
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset Total Data Aplikasi")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showProfileDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Ubah Nama Profil") },
            text = {
                OutlinedTextField(
                    value = editProfileName,
                    onValueChange = { editProfileName = it },
                    label = { Text("Nama Baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editProfileName.isNotBlank()) {
                            prefs.edit().putString("user_name", editProfileName.trim()).apply()
                            currentUserName = editProfileName.trim()
                            showEditProfileDialog = false
                            showProfileDialog = false
                        }
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                Button(onClick = { showEditProfileDialog = false }) { Text("Batal") }
            }
        )
    }

    // 2. Kelola Kategori Dialogs
    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("Kelola Kategori") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(320.dp).fillMaxWidth()) {
                    item {
                        Button(
                            onClick = {
                                categoryBeingEdited = null
                                showCategoryEditorDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Kategori Baru")
                        }
                    }
                    items(categories) { cat ->
                        val budget = budgets.find { it.kategoriId == cat.id }?.batasBulanan ?: 0L
                        val accent = CategoryIcons.accentColor(cat.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryIcons.resolve(cat.ikon),
                                        contentDescription = cat.nama,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(cat.nama, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "Batas: Rp ${formatNum(budget)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    selectedCategoryForBudget = cat
                                    editCategoryBudgetStr = budget.toString()
                                    showEditCategoryBudgetDialog = true
                                }
                            ) {
                                Icon(Icons.Default.Star, contentDescription = "Set Anggaran", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(
                                onClick = {
                                    categoryBeingEdited = cat
                                    showCategoryEditorDialog = true
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Kategori", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.deleteCategory(cat.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus Kategori", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showCategoryDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (showCategoryEditorDialog) {
        CategoryEditorDialog(
            existing = categoryBeingEdited,
            onDismiss = {
                showCategoryEditorDialog = false
                categoryBeingEdited = null
            },
            onSave = { nama, ikon, jenis, kataKunci ->
                val editing = categoryBeingEdited
                if (editing == null) {
                    viewModel.addCategory(nama, ikon, jenis, kataKunci)
                } else {
                    viewModel.updateCategory(editing.copy(nama = nama, ikon = ikon, jenis = jenis, kataKunci = kataKunci))
                }
                showCategoryEditorDialog = false
                categoryBeingEdited = null
            }
        )
    }

    if (showEditCategoryBudgetDialog && selectedCategoryForBudget != null) {
        AlertDialog(
            onDismissRequest = { showEditCategoryBudgetDialog = false },
            title = { Text("Set Anggaran: ${selectedCategoryForBudget!!.nama}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ubah batas pengeluaran bulanan kategori ${selectedCategoryForBudget!!.nama}.")
                    OutlinedTextField(
                        value = editCategoryBudgetStr,
                        onValueChange = { if (it.all { char -> char.isDigit() }) editCategoryBudgetStr = it },
                        label = { Text("Batas Bulanan (Rp)") },
                        visualTransformation = ThousandSeparatorTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val limit = editCategoryBudgetStr.toLongOrNull() ?: 0L
                        viewModel.setBudgetForCategory(selectedCategoryForBudget!!.id, limit)
                        showEditCategoryBudgetDialog = false
                        selectedCategoryForBudget = null
                        editCategoryBudgetStr = ""
                    }
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        showEditCategoryBudgetDialog = false
                        selectedCategoryForBudget = null
                        editCategoryBudgetStr = ""
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text("Batal")
                }
            }
        )
    }

    // 3. Tampilan & Tema Dialog
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Tampilan & Warna") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Mode Terang", "Mode Gelap", "Mode Sistem").forEach { theme ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedTheme = theme
                                    viewModel.setThemeMode(theme) // langsung ngefek real-time
                                    Toast.makeText(context, "Tema diubah ke $theme", Toast.LENGTH_SHORT).show()
                                    showThemeDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.RadioButton(
                                selected = selectedTheme == theme,
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = theme,
                                fontWeight = if (selectedTheme == theme) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showThemeDialog = false }) { Text("Tutup") }
            }
        )
    }

    // 4. Notifikasi & Pengingat Settings
    if (showNotificationDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationDialog = false },
            title = { Text("Notifikasi & Pengingat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pengingat Harian (Jam 20:00)")
                        Switch(
                            checked = dailyReminderEnabled,
                            onCheckedChange = {
                                dailyReminderEnabled = it
                                prefs.edit().putBoolean("daily_reminder", it).apply()
                                Toast.makeText(context, if (it) "Pengingat aktif!" else "Pengingat nonaktif", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                    Text(
                        text = "Aplikasi akan membunyikan alarm pada jam 20:00 jika Anda belum mencatat transaksi apa pun di hari ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showNotificationDialog = false }) { Text("Tutup") }
            }
        )
    }

    // 5. Mata Uang Dialog
    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("Mata Uang Utama") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("IDR (Rp)", "USD ($)", "EUR (€)").forEach { currency ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCurrency = currency
                                    prefs.edit().putString("app_currency", currency).apply()
                                    Toast.makeText(context, "Mata uang diubah ke $currency", Toast.LENGTH_SHORT).show()
                                    showCurrencyDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.RadioButton(
                                selected = selectedCurrency == currency,
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = currency,
                                fontWeight = if (selectedCurrency == currency) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showCurrencyDialog = false }) { Text("Tutup") }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Lainnya",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Section: Akun & Keuangan
        item {
            CategoryHeader("Akun & Keuangan")
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        cornerRadius = 20.dp,
                        backgroundColor = MaterialTheme.colorScheme.surface,
                        highlight = ClayColors.highlight(),
                        shadowColor = ClayColors.shadow(),
                        elevation = 6.dp
                    )
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Column {
                    SettingsItem(Icons.Default.Person, "Profil & Akun", onClick = { showProfileDialog = true })
                    SettingsItem(Icons.Default.AccountBox, "Dompet & Saldo (Tunai, BCA, GoPay)", onClick = { showWalletDialog = true })
                    SettingsItem(Icons.Default.Star, "Kelola Kategori & Anggaran", onClick = { showCategoryDialog = true })
                }
            }
        }

        // Section: Keamanan & Sinkronisasi
        item {
            Spacer(modifier = Modifier.height(8.dp))
            CategoryHeader("Keamanan & Data")
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        cornerRadius = 20.dp,
                        backgroundColor = MaterialTheme.colorScheme.surface,
                        highlight = ClayColors.highlight(),
                        shadowColor = ClayColors.shadow(),
                        elevation = 6.dp
                    )
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Column {
                    SettingsItemWithSwitch(
                        icon = Icons.Default.Lock,
                        title = "Kunci Aplikasi (Biometrik)",
                        checked = isBiometricEnabled,
                        onCheckedChange = { viewModel.setBiometricEnabled(it) }
                    )
                    SettingsItem(
                        icon = Icons.Default.Share,
                        title = "Ekspor Backup Terenkripsi (AES)",
                        onClick = { exportLauncher.launch("cashpilot_backup.enc") }
                    )
                    SettingsItem(
                        icon = Icons.Default.Settings,
                        title = "Impor Backup Terenkripsi",
                        onClick = { importLauncher.launch(arrayOf("application/octet-stream", "*/*")) }
                    )
                    SettingsItem(
                        icon = Icons.Default.Share,
                        title = "Ekspor Transaksi ke CSV (Excel)",
                        onClick = { csvLauncher.launch("cashpilot_transaksi.csv") }
                    )
                    SettingsItem(
                        icon = Icons.Default.Add,
                        title = "Isi Data Contoh (Demo 30 Hari)",
                        onClick = { viewModel.seedDemoData() }
                    )
                }
            }
        }

        // Section: Preferensi
        item {
            Spacer(modifier = Modifier.height(8.dp))
            CategoryHeader("Preferensi & Aplikasi")
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        cornerRadius = 20.dp,
                        backgroundColor = MaterialTheme.colorScheme.surface,
                        highlight = ClayColors.highlight(),
                        shadowColor = ClayColors.shadow(),
                        elevation = 6.dp
                    )
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Column {
                    SettingsItem(Icons.Default.Settings, "Tampilan (Tema & Warna)", onClick = { showThemeDialog = true })
                    SettingsItem(Icons.Default.Notifications, "Notifikasi & Pengingat", onClick = { showNotificationDialog = true })
                    SettingsItem(Icons.Default.Build, "Mata Uang Utama (Default: IDR)", onClick = { showCurrencyDialog = true })
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Cash Pilot v1.1.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun CategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowRight,
            contentDescription = "Buka",
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun SettingsItemWithSwitch(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

private fun formatNum(amount: Long): String {
    return java.text.NumberFormat.getNumberInstance(java.util.Locale("in", "ID")).format(amount)
}

@Composable
fun CategoryEditorDialog(
    existing: Kategori?,
    onDismiss: () -> Unit,
    onSave: (String, String, com.cuanai.data.local.model.JenisTransaksi, List<String>) -> Unit
) {
    var nama by remember { mutableStateOf(existing?.nama ?: "") }
    var selectedIconKey by remember { mutableStateOf(existing?.ikon?.ifBlank { "payments" } ?: "restaurant") }
    var jenis by remember { mutableStateOf(existing?.jenis ?: com.cuanai.data.local.model.JenisTransaksi.PENGELUARAN) }
    var keywordsStr by remember { mutableStateOf(existing?.kataKunci?.joinToString(", ") ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Kategori" else "Edit Kategori") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Pilih Ikon", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CategoryIcons.categoryChoices.size) { i ->
                        val choice = CategoryIcons.categoryChoices[i]
                        // Terpilih jika key sama, ATAU (untuk data lama) emoji-nya resolve ke ikon yang sama
                        val isSelected = selectedIconKey == choice.key ||
                            CategoryIcons.resolve(selectedIconKey) == choice.icon
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { selectedIconKey = choice.key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = choice.icon,
                                contentDescription = choice.label,
                                tint = if (isSelected) androidx.compose.ui.graphics.Color.White
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = jenis == com.cuanai.data.local.model.JenisTransaksi.PENGELUARAN,
                        onClick = { jenis = com.cuanai.data.local.model.JenisTransaksi.PENGELUARAN },
                        label = { Text("Pengeluaran") }
                    )
                    FilterChip(
                        selected = jenis == com.cuanai.data.local.model.JenisTransaksi.PEMASUKAN,
                        onClick = { jenis = com.cuanai.data.local.model.JenisTransaksi.PEMASUKAN },
                        label = { Text("Pemasukan") }
                    )
                }
                OutlinedTextField(
                    value = keywordsStr,
                    onValueChange = { keywordsStr = it },
                    label = { Text("Kata Kunci AI (pisah koma)") },
                    placeholder = { Text("kopi, boba, cemilan") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val kataKunci = keywordsStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    if (nama.isNotBlank()) {
                        onSave(nama.trim(), selectedIconKey, jenis, kataKunci)
                    }
                },
                enabled = nama.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) { Text("Batal") }
        }
    )
}

