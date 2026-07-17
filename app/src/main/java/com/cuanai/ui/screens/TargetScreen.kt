package com.cuanai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuanai.data.local.model.JenisTransaksi
import com.cuanai.data.local.model.TargetNabung
import com.cuanai.ui.theme.ClayColors
import com.cuanai.ui.theme.clayCard
import com.cuanai.ui.viewmodel.FinanceViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun TargetScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val targets by viewModel.savingsTargets.collectAsState()
    val recurringList by viewModel.recurringTransactions.collectAsState()
    val debtList by viewModel.debts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val wallets by viewModel.wallets.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var showTabungDialog by remember { mutableStateOf(false) }
    var selectedTargetForTabung by remember { mutableStateOf<TargetNabung?>(null) }
    var showRecurringDialog by remember { mutableStateOf(false) }
    var showDebtDialog by remember { mutableStateOf(false) }

    var newTargetName by remember { mutableStateOf("") }
    var newTargetAmountStr by remember { mutableStateOf("") }
    var tabungAmountStr by remember { mutableStateOf("") }

    if (showRecurringDialog) {
        RecurringDialog(
            categories = categories,
            wallets = wallets,
            onDismiss = { showRecurringDialog = false },
            onSave = { nama, jumlah, jenis, katId, akunId, interval, tanggal ->
                viewModel.addRecurring(nama, jumlah, jenis, katId, akunId, interval, tanggal)
                showRecurringDialog = false
            }
        )
    }

    if (showDebtDialog) {
        DebtDialog(
            onDismiss = { showDebtDialog = false },
            onSave = { nama, jumlah, tipe, catatan, tempo ->
                viewModel.addDebt(nama, jumlah, tipe, catatan, tempo)
                showDebtDialog = false
            }
        )
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Target Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newTargetName,
                        onValueChange = { newTargetName = it },
                        label = { Text("Nama Target (misal: Beli Sepatu)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newTargetAmountStr,
                        onValueChange = { if (it.all { char -> char.isDigit() }) newTargetAmountStr = it },
                        label = { Text("Jumlah Target (Rp)") },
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
                        val amount = newTargetAmountStr.toLongOrNull() ?: 0L
                        if (newTargetName.isNotBlank() && amount > 0L) {
                            viewModel.addSavingsTarget(newTargetName.trim(), amount)
                            newTargetName = ""
                            newTargetAmountStr = ""
                            showAddDialog = false
                        }
                    },
                    enabled = newTargetName.isNotBlank() && newTargetAmountStr.isNotEmpty()
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                Button(
                    onClick = { showAddDialog = false },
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

    if (showTabungDialog && selectedTargetForTabung != null) {
        // null = uang baru dari luar aplikasi; non-null = dompet sumber dana
        var sourceWallet by remember { mutableStateOf<com.cuanai.data.local.model.Dompet?>(null) }
        var useNewMoney by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showTabungDialog = false },
            title = { Text("Simpan Tabungan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Masukkan nominal untuk target \"${selectedTargetForTabung!!.nama}\".")
                    OutlinedTextField(
                        value = tabungAmountStr,
                        onValueChange = { if (it.all { char -> char.isDigit() }) tabungAmountStr = it },
                        label = { Text("Nominal Simpanan (Rp)") },
                        visualTransformation = ThousandSeparatorTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Sumber dana:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    // Pilihan: dari salah satu dompet, atau uang baru dari luar
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        wallets.forEach { wallet ->
                            FilterChip(
                                selected = !useNewMoney && sourceWallet?.id == wallet.id,
                                onClick = {
                                    useNewMoney = false
                                    sourceWallet = wallet
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = com.cuanai.ui.theme.CategoryIcons.resolve(wallet.ikonEmoji),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text("${wallet.nama} — Rp ${formatNum(wallet.saldo)}")
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        FilterChip(
                            selected = useNewMoney,
                            onClick = {
                                useNewMoney = true
                                sourceWallet = null
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Uang Baru (dari luar, tidak potong dompet)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (!useNewMoney && sourceWallet != null) {
                        Text(
                            text = "Saldo ${sourceWallet!!.nama} akan dipotong & tercatat sebagai pengeluaran.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    if (useNewMoney) {
                        Text(
                            text = "Uang dari luar aplikasi — progres target bertambah tanpa memotong saldo dompet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = tabungAmountStr.toLongOrNull() ?: 0L
                        if (amount > 0L) {
                            viewModel.addMoneyToTarget(
                                selectedTargetForTabung!!,
                                amount,
                                if (useNewMoney) null else sourceWallet?.id
                            )
                            tabungAmountStr = ""
                            showTabungDialog = false
                            selectedTargetForTabung = null
                        }
                    },
                    // Wajib pilih sumber dana dulu (dompet atau uang baru)
                    enabled = tabungAmountStr.isNotEmpty() && (useNewMoney || sourceWallet != null)
                ) {
                    Text("Tabung")
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        showTabungDialog = false
                        selectedTargetForTabung = null
                        tabungAmountStr = ""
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Target & Rencana",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Tambah")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah")
                }
            }
        }

        // Section: Target Nabung
        item {
            Text(
                text = "Target Nabung",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (targets.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada target nabung. Tap Tambah di atas!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                }
            }
        } else {
            items(targets, key = { it.id }) { target ->
                val progress = if (target.targetJumlah > 0) target.terkumpul.toFloat() / target.targetJumlah else 0f
                val remaining = target.targetJumlah - target.terkumpul
                val estimateText = if (remaining <= 0) "Target Tercapai!" else "Kurang Rp ${formatNum(remaining)} lagi"

                SavingsTargetCard(
                    target = target,
                    progress = progress.coerceIn(0f, 1f),
                    estimate = estimateText,
                    onTabungClick = {
                        selectedTargetForTabung = target
                        showTabungDialog = true
                    },
                    onDeleteClick = {
                        viewModel.deleteSavingsTarget(target.id)
                    }
                )
            }
        }

        // Section: Transaksi Berulang
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transaksi Berulang",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = { showRecurringDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah Transaksi Berulang", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (recurringList.isEmpty()) {
            item {
                EmptyHint("Belum ada transaksi berulang. Tambahkan tagihan langganan seperti Netflix atau kos.")
            }
        } else {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayCard(
                            cornerRadius = 22.dp,
                            backgroundColor = MaterialTheme.colorScheme.surface,
                            highlight = ClayColors.highlight(),
                            shadowColor = ClayColors.shadow(),
                            elevation = 8.dp
                        )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        recurringList.forEachIndexed { index, item ->
                            RecurringBillItem(
                                item = item,
                                categoryName = categories.find { it.id == item.kategoriId }?.nama,
                                onTogglePause = { viewModel.toggleRecurringActive(item) },
                                onPayNow = { viewModel.payRecurringNow(item) },
                                onDelete = { viewModel.deleteRecurring(item.id) }
                            )
                            if (index < recurringList.lastIndex) Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }

        // Section: Utang Piutang
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Utang Piutang",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = { showDebtDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah Utang Piutang", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (debtList.isEmpty()) {
            item {
                EmptyHint("Belum ada catatan utang/piutang. Catat siapa yang berhutang padamu atau sebaliknya.")
            }
        } else {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayCard(
                            cornerRadius = 22.dp,
                            backgroundColor = MaterialTheme.colorScheme.surface,
                            highlight = ClayColors.highlight(),
                            shadowColor = ClayColors.shadow(),
                            elevation = 8.dp
                        )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        debtList.forEachIndexed { index, item ->
                            DebtItem(
                                item = item,
                                onTogglePaid = { viewModel.toggleDebtPaid(item) },
                                onDelete = { viewModel.deleteDebt(item.id) }
                            )
                            if (index < debtList.lastIndex) Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SavingsTargetCard(
    target: TargetNabung,
    progress: Float,
    estimate: String,
    onTabungClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clayCard(
                cornerRadius = 22.dp,
                backgroundColor = MaterialTheme.colorScheme.surface,
                highlight = ClayColors.highlight(),
                shadowColor = ClayColors.shadow(),
                elevation = 8.dp
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = target.nama,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            // Progress bar animasi pegas — memantul halus saat nilai berubah
            val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                targetValue = progress,
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
                    stiffness = androidx.compose.animation.core.Spring.StiffnessLow
                ),
                label = "TargetProgress"
            )
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rp ${formatNum(target.terkumpul)} / Rp ${formatNum(target.targetJumlah)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
                Text(
                    text = estimate,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTabungClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Tabung", fontSize = 12.sp)
                }
                Button(
                    onClick = onDeleteClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Hapus",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
        )
    }
}

@Composable
fun RecurringBillItem(
    item: com.cuanai.data.local.model.TransaksiBerulang,
    categoryName: String?,
    onTogglePause: () -> Unit,
    onPayNow: () -> Unit,
    onDelete: () -> Unit
) {
    val intervalLabel = when (item.interval) {
        com.cuanai.data.local.model.IntervalBerulang.HARIAN -> "hari"
        com.cuanai.data.local.model.IntervalBerulang.MINGGUAN -> "minggu"
        com.cuanai.data.local.model.IntervalBerulang.BULANAN -> "bulan"
        com.cuanai.data.local.model.IntervalBerulang.TAHUNAN -> "tahun"
    }
    val isIncome = item.jenis == JenisTransaksi.PEMASUKAN

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.nama + if (!item.aktif) " (Dijeda)" else "",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${if (isIncome) "+" else "-"}Rp ${formatNum(item.jumlah)} / $intervalLabel" +
                    (categoryName?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Text(
                text = "Jatuh tempo: ${formatDate(item.tanggalJatuhTempoBerikutnya)}",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onPayNow,
                enabled = item.aktif,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Catat sekarang",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = onTogglePause,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = if (item.aktif) Icons.Default.Clear else Icons.Default.PlayArrow,
                    contentDescription = if (item.aktif) "Jeda" else "Lanjutkan",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Hapus",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun DebtItem(
    item: com.cuanai.data.local.model.Utang,
    onTogglePaid: () -> Unit,
    onDelete: () -> Unit
) {
    val isLunas = item.lunas
    val tipeLabel = if (item.tipe == com.cuanai.data.local.model.TipeUtang.SAYA_BERHUTANG) "Saya berhutang" else "Memberi pinjaman"
    val dateText = if (isLunas) {
        "Lunas: ${item.tanggalLunas?.let { formatDate(it) } ?: "-"}"
    } else {
        item.tanggalJatuhTempo?.let { "Jatuh tempo: ${formatDate(it)}" } ?: "Tanpa tenggat"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.namaKontak,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Rp ${formatNum(item.jumlah)} · $tipeLabel",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Text(
                text = dateText + (item.catatan?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isLunas) Color(0xFFD1FAE5) else Color(0xFFFEE2E2))
                    .clickable { onTogglePaid() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isLunas) "LUNAS" else "BELUM",
                    color = if (isLunas) Color(0xFF065F46) else Color(0xFF991B1B),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Hapus",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun formatNum(amount: Long): String {
    return java.text.NumberFormat.getNumberInstance(java.util.Locale("in", "ID")).format(amount)
}

private fun formatDate(millis: Long): String {
    return java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("in", "ID")).format(java.util.Date(millis))
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun RecurringDialog(
    categories: List<com.cuanai.data.local.model.Kategori>,
    wallets: List<com.cuanai.data.local.model.Dompet>,
    onDismiss: () -> Unit,
    onSave: (String, Long, JenisTransaksi, String?, String?, com.cuanai.data.local.model.IntervalBerulang, Long) -> Unit
) {
    var nama by remember { mutableStateOf("") }
    var jumlahStr by remember { mutableStateOf("") }
    var jenis by remember { mutableStateOf(JenisTransaksi.PENGELUARAN) }
    var interval by remember { mutableStateOf(com.cuanai.data.local.model.IntervalBerulang.BULANAN) }
    var selectedCategory by remember { mutableStateOf<com.cuanai.data.local.model.Kategori?>(null) }
    var selectedWallet by remember(wallets) { mutableStateOf(wallets.firstOrNull()) }

    val filteredCats = categories.filter { it.jenis == jenis }
    if (selectedCategory?.jenis != jenis) selectedCategory = null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Transaksi Berulang") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama (misal: Netflix, Kos)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = jumlahStr,
                    onValueChange = { if (it.all { c -> c.isDigit() }) jumlahStr = it },
                    label = { Text("Jumlah (Rp)") },
                    visualTransformation = ThousandSeparatorTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = jenis == JenisTransaksi.PENGELUARAN,
                        onClick = { jenis = JenisTransaksi.PENGELUARAN },
                        label = { Text("Pengeluaran") }
                    )
                    FilterChip(
                        selected = jenis == JenisTransaksi.PEMASUKAN,
                        onClick = { jenis = JenisTransaksi.PEMASUKAN },
                        label = { Text("Pemasukan") }
                    )
                }
                Text("Interval", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.cuanai.data.local.model.IntervalBerulang.values().forEach { opt ->
                        FilterChip(
                            selected = interval == opt,
                            onClick = { interval = opt },
                            label = { Text(opt.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                        )
                    }
                }
                Text("Kategori", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    filteredCats.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory?.id == cat.id,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.nama, fontSize = 11.sp) }
                        )
                    }
                }
                Text("Dompet", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    wallets.forEach { w ->
                        FilterChip(
                            selected = selectedWallet?.id == w.id,
                            onClick = { selectedWallet = w },
                            leadingIcon = {
                                Icon(
                                    imageVector = com.cuanai.ui.theme.CategoryIcons.resolve(w.ikonEmoji),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = { Text(w.nama, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val jumlah = jumlahStr.toLongOrNull() ?: 0L
                    if (nama.isNotBlank() && jumlah > 0L) {
                        onSave(
                            nama.trim(), jumlah, jenis,
                            selectedCategory?.id, selectedWallet?.id,
                            interval, System.currentTimeMillis()
                        )
                    }
                },
                enabled = nama.isNotBlank() && jumlahStr.isNotEmpty()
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

@Composable
private fun DebtDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, com.cuanai.data.local.model.TipeUtang, String?, Long?) -> Unit
) {
    var nama by remember { mutableStateOf("") }
    var jumlahStr by remember { mutableStateOf("") }
    var catatan by remember { mutableStateOf("") }
    var tipe by remember { mutableStateOf(com.cuanai.data.local.model.TipeUtang.MEMBERI_PINJAMAN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Utang / Piutang") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Kontak (misal: Andi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = jumlahStr,
                    onValueChange = { if (it.all { c -> c.isDigit() }) jumlahStr = it },
                    label = { Text("Jumlah (Rp)") },
                    visualTransformation = ThousandSeparatorTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = tipe == com.cuanai.data.local.model.TipeUtang.MEMBERI_PINJAMAN,
                        onClick = { tipe = com.cuanai.data.local.model.TipeUtang.MEMBERI_PINJAMAN },
                        label = { Text("Orang berhutang ke saya (Piutang)") }
                    )
                    FilterChip(
                        selected = tipe == com.cuanai.data.local.model.TipeUtang.SAYA_BERHUTANG,
                        onClick = { tipe = com.cuanai.data.local.model.TipeUtang.SAYA_BERHUTANG },
                        label = { Text("Saya berhutang ke orang (Utang)") }
                    )
                }
                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val jumlah = jumlahStr.toLongOrNull() ?: 0L
                    if (nama.isNotBlank() && jumlah > 0L) {
                        onSave(nama.trim(), jumlah, tipe, catatan.trim().ifEmpty { null }, null)
                    }
                },
                enabled = nama.isNotBlank() && jumlahStr.isNotEmpty()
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Suppress("unused")
@Composable
private fun SimpleDropdown(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { idx, opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onSelect(idx)
                        expanded = false
                    }
                )
            }
        }
    }
}
