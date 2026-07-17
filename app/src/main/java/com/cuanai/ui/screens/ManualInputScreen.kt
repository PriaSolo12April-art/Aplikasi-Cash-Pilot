package com.cuanai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuanai.data.local.model.Dompet
import com.cuanai.data.local.model.JenisTransaksi
import com.cuanai.data.local.model.Kategori
import com.cuanai.ui.theme.CategoryIcons
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pemisah ribuan (titik) yang tampil saat mengetik: 25000 -> 25.000.
 * Nilai asli tetap digit murni, hanya tampilannya yang diberi titik.
 */
class ThousandSeparatorTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val formatted = digits.reversed().chunked(3).joinToString(".").reversed()

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (digits.isEmpty()) return 0
                val totalDots = (digits.length - 1) / 3
                val dotsRight = ((digits.length - offset - 1) / 3).coerceAtLeast(0)
                return offset + (totalDots - dotsRight)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                return clamped - formatted.take(clamped).count { it == '.' }
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualInputSheet(
    sheetState: SheetState,
    categories: List<Kategori>,
    wallets: List<Dompet>,
    onDismissRequest: () -> Unit,
    onSaveTransaction: (Long, JenisTransaksi, String?, String?, Long, String?) -> Unit
) {
    var amountStr by remember { mutableStateOf("") }
    var transactionType by remember { mutableStateOf(JenisTransaksi.PENGELUARAN) }
    var selectedCategory by remember { mutableStateOf<Kategori?>(null) }
    var selectedWallet by remember(wallets) { mutableStateOf(wallets.firstOrNull()) }
    var note by remember { mutableStateOf("") }
    var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val filteredCategories = categories.filter { it.jenis == transactionType }

    // Auto-pilih kategori pertama saat jenis berubah / saat pertama dibuka —
    // user langsung bisa Simpan tanpa langkah ekstra
    LaunchedEffect(transactionType, categories) {
        if (selectedCategory == null || selectedCategory?.jenis != transactionType) {
            selectedCategory = categories.firstOrNull { it.jenis == transactionType }
        }
    }

    val amount = amountStr.toLongOrNull() ?: 0L

    // Deteksi tanggal terpilih = hari ini / kemarin (untuk highlight chip)
    val todayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val isToday = selectedDateMillis >= todayStart
    val isYesterday = selectedDateMillis in (todayStart - 24 * 60 * 60 * 1000L) until todayStart
    val dateLabel = SimpleDateFormat("d MMM yyyy", Locale("in", "ID")).format(Date(selectedDateMillis))

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { picked ->
                        // Pakai jam sekarang di tanggal yang dipilih
                        val pickedCal = Calendar.getInstance().apply { timeInMillis = picked }
                        val now = Calendar.getInstance()
                        pickedCal.set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
                        pickedCal.set(Calendar.MINUTE, now.get(Calendar.MINUTE))
                        selectedDateMillis = pickedCal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Catat Transaksi",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Jenis: Pengeluaran / Pemasukan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = transactionType == JenisTransaksi.PENGELUARAN,
                    onClick = { transactionType = JenisTransaksi.PENGELUARAN },
                    label = { Text("Pengeluaran") },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                )
                FilterChip(
                    selected = transactionType == JenisTransaksi.PEMASUKAN,
                    onClick = { transactionType = JenisTransaksi.PEMASUKAN },
                    label = { Text("Pemasukan") },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Jumlah — otomatis tampil dengan titik ribuan (25.000)
            OutlinedTextField(
                value = amountStr,
                onValueChange = { newValue ->
                    val digitsOnly = newValue.filter { it.isDigit() }
                    if (digitsOnly.length <= 13) amountStr = digitsOnly
                },
                label = { Text("Jumlah (Rp)") },
                placeholder = { Text("0") },
                prefix = { Text("Rp ", fontFamily = FontFamily.Monospace) },
                visualTransformation = ThousandSeparatorTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Nominal cepat
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10_000L to "+10rb", 50_000L to "+50rb", 100_000L to "+100rb").forEach { (add, label) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .clickable {
                                amountStr = ((amountStr.toLongOrNull() ?: 0L) + add).toString()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Kategori — chip inline (dropdown tidak dipakai karena bermasalah di bottom sheet)
            Text(
                text = "Kategori",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (filteredCategories.isEmpty()) {
                // Tidak akan terjadi normalnya — self-healing di ViewModel mengisi ulang
                // kategori default. Teks ini hanya jaga-jaga saat proses isi ulang berjalan.
                Text(
                    text = "Kategori sedang disiapkan... tutup dan buka lagi form ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredCategories.size) { i ->
                        val category = filteredCategories[i]
                        FilterChip(
                            selected = selectedCategory?.id == category.id,
                            onClick = { selectedCategory = category },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryIcons.resolve(category.ikon),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(category.nama, fontSize = 12.sp) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Tanggal transaksi
            Text(
                text = "Tanggal",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = isToday,
                    onClick = { selectedDateMillis = System.currentTimeMillis() },
                    label = { Text("Hari Ini", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = isYesterday,
                    onClick = {
                        selectedDateMillis = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
                    },
                    label = { Text("Kemarin", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = !isToday && !isYesterday,
                    onClick = { showDatePicker = true },
                    label = {
                        Text(
                            text = if (!isToday && !isYesterday) dateLabel else "Pilih Tanggal",
                            fontSize = 12.sp
                        )
                    }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Dompet — chip inline dengan ikon
            Text(
                text = "Dompet / Akun",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(wallets.size) { i ->
                    val wallet = wallets[i]
                    // Dompet dengan saldo tidak cukup otomatis dinonaktifkan (pengeluaran)
                    val cukup = transactionType != JenisTransaksi.PENGELUARAN || wallet.saldo >= amount
                    FilterChip(
                        selected = selectedWallet?.id == wallet.id,
                        onClick = { if (cukup) selectedWallet = wallet },
                        enabled = cukup,
                        leadingIcon = {
                            Icon(
                                imageVector = CategoryIcons.resolve(wallet.ikonEmoji),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "${wallet.nama} — Rp ${formatSaldo(wallet.saldo)}",
                                fontSize = 12.sp
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Catatan
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan / Deskripsi") },
                placeholder = { Text("Beli makan siang, dll") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Tombol Simpan besar full-width — dicek juga kecukupan saldo dompet terpilih
            val walletOk = selectedWallet?.let {
                transactionType != JenisTransaksi.PENGELUARAN || it.saldo >= amount
            } ?: false
            Button(
                onClick = {
                    if (amount > 0L) {
                        onSaveTransaction(
                            amount,
                            transactionType,
                            selectedCategory?.id,
                            note.trim().ifEmpty { null },
                            selectedDateMillis,
                            selectedWallet?.id
                        )
                        onDismissRequest()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                enabled = amount > 0L && selectedCategory != null && walletOk,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = when {
                        amount <= 0L -> "Masukkan Jumlah Dulu"
                        !walletOk -> "Saldo Dompet Tidak Cukup"
                        else -> "Simpan Transaksi"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDismissRequest() }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Batal",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

private fun formatSaldo(amount: Long): String {
    return java.text.NumberFormat.getNumberInstance(Locale("in", "ID")).format(amount)
}
