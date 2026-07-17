package com.cuanai.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Card
import com.cuanai.data.local.model.Kategori
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuanai.data.local.model.JenisTransaksi
import com.cuanai.data.local.model.Transaksi
import com.cuanai.ui.theme.CategoryIcons
import com.cuanai.ui.theme.ClayColors
import com.cuanai.ui.theme.clayCard
import com.cuanai.ui.theme.clayPill
import com.cuanai.ui.viewmodel.FinanceViewModel
import com.cuanai.ui.viewmodel.StatusAnggaran
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: FinanceViewModel,
    onChatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val dailyState by viewModel.dailyAllowanceState.collectAsState()
    val totalBalance by viewModel.totalBalance.collectAsState()
    val healthScore by viewModel.financialHealthScore.collectAsState()
    val anomalies by viewModel.spendingAnomalies.collectAsState()
    val projection by viewModel.budgetProjections.collectAsState()

    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    var showInputSheet by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<Kategori?>(null) }
    var filterDropdownExpanded by remember { mutableStateOf(false) }
    var showAllTransactions by remember { mutableStateOf(false) }

    val filteredTransactions = remember(transactions, searchQuery, selectedCategoryFilter, categories) {
        transactions.filter { tx ->
            val categoryName = categories.find { it.id == tx.kategoriId }?.nama ?: "Lainnya"
            val matchesSearch = searchQuery.isBlank() || 
                (tx.catatan?.contains(searchQuery, ignoreCase = true) == true) ||
                (categoryName.contains(searchQuery, ignoreCase = true)) ||
                (tx.jumlah.toString().contains(searchQuery))
            val matchesCategory = selectedCategoryFilter == null || tx.kategoriId == selectedCategoryFilter!!.id
            matchesSearch && matchesCategory
        }
    }

    if (showInputSheet) {
        ManualInputSheet(
            sheetState = sheetState,
            categories = categories,
            wallets = wallets,
            onDismissRequest = { showInputSheet = false },
            onSaveTransaction = { amount, type, categoryId, note, date, walletId ->
                viewModel.addManualTransaction(amount, type, categoryId, note, date, walletId)
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            // Tombol catat manual — selalu tersedia tanpa AI
            androidx.compose.material3.ExtendedFloatingActionButton(
                onClick = { showInputSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(20.dp),
                elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                    defaultElevation = 10.dp,
                    pressedElevation = 14.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Catat Transaksi Manual"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Catat", fontWeight = FontWeight.Bold)
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Small logo representation
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "C",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Halo, Bro",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Yuk pantau keuanganmu hari ini",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = "Profil",
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ===== HERO: Saldo Sekarang + Ringkasan Periode (pilihan user) =====
                item {
                    val heroContext = LocalContext.current
                    val heroPrefs = remember {
                        heroContext.getSharedPreferences("cuan_prefs", android.content.Context.MODE_PRIVATE)
                    }
                    var selectedPeriod by remember {
                        mutableStateOf(heroPrefs.getString("summary_period", "Bulan") ?: "Bulan")
                    }

                    // Awal periode sesuai pilihan: Minggu (Senin), Bulan (tgl 1), Tahun (1 Jan)
                    val periodStart = remember(selectedPeriod) {
                        val c = Calendar.getInstance()
                        c.set(Calendar.HOUR_OF_DAY, 0)
                        c.set(Calendar.MINUTE, 0)
                        c.set(Calendar.SECOND, 0)
                        c.set(Calendar.MILLISECOND, 0)
                        when (selectedPeriod) {
                            "Minggu" -> {
                                c.firstDayOfWeek = Calendar.MONDAY
                                c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                                if (c.timeInMillis > System.currentTimeMillis()) {
                                    c.add(Calendar.DAY_OF_YEAR, -7)
                                }
                            }
                            "Bulan" -> c.set(Calendar.DAY_OF_MONTH, 1)
                            else -> c.set(Calendar.DAY_OF_YEAR, 1)
                        }
                        c.timeInMillis
                    }
                    val periodExpense = transactions
                        .filter { it.jenis == JenisTransaksi.PENGELUARAN && it.tanggal >= periodStart }
                        .sumOf { it.jumlah }
                    val periodIncome = transactions
                        .filter { it.jenis == JenisTransaksi.PEMASUKAN && it.tanggal >= periodStart }
                        .sumOf { it.jumlah }
                    val periodLabel = when (selectedPeriod) {
                        "Minggu" -> "minggu ini"
                        "Bulan" -> "bulan ini"
                        else -> "tahun ini"
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clayCard(
                                cornerRadius = 28.dp,
                                backgroundColor = MaterialTheme.colorScheme.primary,
                                highlight = ClayColors.highlight(),
                                shadowColor = ClayColors.shadow(),
                                elevation = 12.dp
                            )
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Saldo Sekarang",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.75f)
                                )
                                // Badge skor kesehatan finansial
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Skor $healthScore/100",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            // Angka saldo besar dengan animasi count-up
                            val animatedBalance by animateFloatAsState(
                                targetValue = totalBalance.toFloat(),
                                animationSpec = tween(800),
                                label = "HeroBalanceCountUp"
                            )
                            Text(
                                text = formatCurrency(animatedBalance.toLong()),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            // Pemilih periode: Minggu / Bulan / Tahun
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("Minggu", "Bulan", "Tahun").forEach { period ->
                                    val isSelected = selectedPeriod == period
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) Color.White else Color.Transparent
                                            )
                                            .clickable {
                                                selectedPeriod = period
                                                heroPrefs.edit().putString("summary_period", period).apply()
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = period,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                            else Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))

                            // Pengeluaran vs Pemasukan pada periode terpilih
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TrendingDown,
                                        contentDescription = "Pengeluaran",
                                        tint = Color(0xFFFFB4AB),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Keluar $periodLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                        Text(
                                            text = formatCurrency(periodExpense),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TrendingUp,
                                        contentDescription = "Pemasukan",
                                        tint = Color(0xFF9CF2C8),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Masuk $periodLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                        Text(
                                            text = formatCurrency(periodIncome),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Kartu Jatah Harian
                item {
                    DailyAllowanceCard(
                        remaining = dailyState.remaining,
                        limit = dailyState.limit,
                        percent = dailyState.percentSpent,
                        status = dailyState.status
                    )
                }

                // Kartu saldo per dompet (Tunai, BCA, GoPay, dst) — scroll horizontal
                item {
                    Column {
                        Text(
                            text = "Dompet Saya",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(wallets, key = { it.id }) { wallet ->
                                Box(
                                    modifier = Modifier
                                        .clayCard(
                                            cornerRadius = 20.dp,
                                            backgroundColor = MaterialTheme.colorScheme.surface,
                                            highlight = ClayColors.highlight(),
                                            shadowColor = ClayColors.shadow(),
                                            elevation = 6.dp
                                        )
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = CategoryIcons.resolve(wallet.ikonEmoji),
                                                    contentDescription = wallet.nama,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = wallet.nama,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = formatCurrency(wallet.saldo),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Conditional Insight Card
                item {
                    val cardBgColor = when {
                        projection.isProjectedToOverrun || anomalies.isNotEmpty() -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val cardTextColor = when {
                        projection.isProjectedToOverrun || anomalies.isNotEmpty() -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    val iconTint = cardTextColor
                    val cardTitle = when {
                        projection.isProjectedToOverrun -> "Proyeksi Anggaran Jebol!"
                        anomalies.isNotEmpty() -> "Deteksi Pengeluaran Melonjak!"
                        else -> "Wawasan Cuan Hari Ini"
                    }
                    val cardDesc = when {
                        projection.isProjectedToOverrun -> projection.warningMessage ?: ""
                        anomalies.isNotEmpty() -> anomalies.first()
                        else -> "Semua pengeluaran terkendali! Skor kesehatan finansial Anda berada di tingkat $healthScore/100. Teruskan pola hemat Anda!"
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clayCard(
                                cornerRadius = 22.dp,
                                backgroundColor = cardBgColor,
                                highlight = ClayColors.highlight(),
                                shadowColor = ClayColors.shadow(),
                                elevation = 8.dp
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (projection.isProjectedToOverrun || anomalies.isNotEmpty()) Icons.Default.Warning else Icons.Default.Info,
                                contentDescription = "Wawasan",
                                tint = iconTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = cardTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = cardTextColor
                                )
                                Text(
                                    text = cardDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cardTextColor.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                // Recent Transactions Header & Search Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Transaksi Terbaru",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Cari catatan/kategori/jumlah...", fontSize = 12.sp) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Cari",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )

                            Box {
                                Button(
                                    onClick = { filterDropdownExpanded = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selectedCategoryFilter != null) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (selectedCategoryFilter != null) Color.White
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(
                                        text = selectedCategoryFilter?.nama ?: "Filter Kategori",
                                        fontSize = 12.sp
                                    )
                                }
                                DropdownMenu(
                                    expanded = filterDropdownExpanded,
                                    onDismissRequest = { filterDropdownExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Semua Kategori") },
                                        onClick = {
                                            selectedCategoryFilter = null
                                            filterDropdownExpanded = false
                                        }
                                    )
                                    categories.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat.nama) },
                                            onClick = {
                                                selectedCategoryFilter = cat
                                                filterDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Transactions List
                if (filteredTransactions.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tidak ada transaksi yang cocok.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                            )
                        }
                    }
                } else {
                    // Tampilkan 8 terbaru, atau semua jika "Lihat Semua" aktif
                    val displayList = if (showAllTransactions) filteredTransactions else filteredTransactions.take(8)
                    items(displayList, key = { it.id }) { tx ->
                        val cat = categories.find { it.id == tx.kategoriId }
                        TransactionItem(
                            transaction = tx,
                            categoryName = cat?.nama ?: "Lainnya",
                            categoryIcon = cat?.ikon?.ifBlank { "payments" } ?: "payments",
                            onDelete = { viewModel.deleteTransaction(tx.id) }
                        )
                    }
                    if (filteredTransactions.size > 8) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Button(
                                    onClick = { showAllTransactions = !showAllTransactions },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = if (showAllTransactions) "Tampilkan Lebih Sedikit"
                                        else "Lihat Semua (${filteredTransactions.size} transaksi)",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Spacer at bottom of scroll list
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Bottom Chat Field Bar (Persistent Mock Input)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onChatClick() }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tanya / catat apa aja...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    MicIconPainter(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Kirim",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DailyAllowanceCard(
    remaining: Long,
    limit: Long,
    percent: Float,
    status: StatusAnggaran
) {
    val progressColor by animateColorAsState(
        targetValue = when (status) {
            StatusAnggaran.AMAN -> Color(0xFF059669) // Emerald
            StatusAnggaran.WASPADA -> Color(0xFFD97706) // Amber
            StatusAnggaran.LEWAT_BATAS -> Color(0xFFEF4444) // Coral Red
        },
        animationSpec = tween(500),
        label = "ColorAnimation"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = percent,
        animationSpec = tween(500),
        label = "ProgressAnimation"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clayCard(
                cornerRadius = 28.dp,
                backgroundColor = MaterialTheme.colorScheme.surface,
                highlight = ClayColors.highlight(),
                shadowColor = ClayColors.shadow(),
                elevation = 12.dp
            )
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "KARTU JATAH HARIAN",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Large Circular Progress
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(160.dp)
            ) {
                Canvas(modifier = Modifier.size(150.dp)) {
                    // Track circle
                    drawArc(
                        color = progressColor.copy(alpha = 0.15f),
                        startAngle = -220f,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Active progress
                    drawArc(
                        color = progressColor,
                        startAngle = -220f,
                        sweepAngle = animatedProgress * 260f,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Text inside progress circle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatCurrency(remaining),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = progressColor
                    )
                    Text(
                        text = "tersisa hari ini",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "${(percent * 100).toInt()}% terpakai hari ini (Batas: ${formatCurrency(limit)})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun TransactionItem(
    transaction: Transaksi,
    categoryName: String,
    categoryIcon: String,
    onDelete: () -> Unit
) {
    val isExpense = transaction.jenis == JenisTransaksi.PENGELUARAN
    val amountText = if (isExpense) {
        "-${formatCurrency(transaction.jumlah)}"
    } else {
        "+${formatCurrency(transaction.jumlah)}"
    }
    val amountColor = if (isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val dateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale("in", "ID"))
    val accent = CategoryIcons.accentColor(transaction.kategoriId)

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
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Ikon kategori premium dalam clay pill dengan aksen warna kategori
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clayPill(
                            cornerRadius = 14.dp,
                            backgroundColor = accent.copy(alpha = 0.16f),
                            highlight = ClayColors.highlight(),
                            shadowColor = ClayColors.shadow()
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryIcons.resolve(categoryIcon),
                        contentDescription = categoryName,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = categoryName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = transaction.catatan ?: dateFormat.format(Date(transaction.tanggal)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Hapus",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// Custom Mic Icon drawing
@Composable
fun MicIconPainter(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height

        // Mic capsule
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.35f, h * 0.2f),
            size = Size(w * 0.3f, h * 0.45f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.15f, w * 0.15f)
        )
        // Stand arc
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.35f),
            size = Size(w * 0.56f, h * 0.35f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        // Stand post
        drawLine(
            color = color,
            start = Offset(w * 0.5f, h * 0.7f),
            end = Offset(w * 0.5f, h * 0.85f),
            strokeWidth = 2.dp.toPx()
        )
        // Stand base
        drawLine(
            color = color,
            start = Offset(w * 0.35f, h * 0.85f),
            end = Offset(w * 0.65f, h * 0.85f),
            strokeWidth = 2.dp.toPx()
        )
    }
}

fun formatCurrency(amount: Long): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("in", "ID"))
    return formatter.format(amount).replace("Rp", "Rp ").replace(",00", "")
}
