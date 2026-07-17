package com.cuanai.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuanai.data.local.model.JenisTransaksi
import com.cuanai.ui.theme.ClayColors
import com.cuanai.ui.theme.clayCard
import com.cuanai.ui.viewmodel.FinanceViewModel
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AnalitikScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val healthScore by viewModel.financialHealthScore.collectAsState()
    val anomalies by viewModel.spendingAnomalies.collectAsState()
    val projection by viewModel.budgetProjections.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()

    // Compute category expenses dynamic list
    val calendar = Calendar.getInstance()
    val currentMonth = calendar.get(Calendar.MONTH)
    val currentYear = calendar.get(Calendar.YEAR)

    val currentMonthExpenses = transactions.filter {
        it.jenis == JenisTransaksi.PENGELUARAN &&
        Calendar.getInstance().apply { timeInMillis = it.tanggal }.let { cal ->
            cal.get(Calendar.YEAR) == currentYear && cal.get(Calendar.MONTH) == currentMonth
        }
    }

    val totalMonthExpense = currentMonthExpenses.sumOf { it.jumlah }

    // Pemasukan bulan ini (untuk kartu ringkasan cash flow)
    val currentMonthIncome = transactions.filter {
        it.jenis == JenisTransaksi.PEMASUKAN &&
        Calendar.getInstance().apply { timeInMillis = it.tanggal }.let { cal ->
            cal.get(Calendar.YEAR) == currentYear && cal.get(Calendar.MONTH) == currentMonth
        }
    }.sumOf { it.jumlah }
    val netCashflow = currentMonthIncome - totalMonthExpense

    // Map Category IDs to spent totals
    val categoryTotals = currentMonthExpenses
        .groupBy { it.kategoriId }
        .mapValues { entry -> entry.value.sumOf { it.jumlah } }

    val categoryProgressList = categories.map { category ->
        val spent = categoryTotals[category.id] ?: 0L
        val percent = if (totalMonthExpense > 0L) spent.toFloat() / totalMonthExpense else 0f
        val color = when (category.id) {
            "cat_makanan" -> Color(0xFFEF4444)
            "cat_transport" -> Color(0xFF3B82F6)
            "cat_jajan" -> Color(0xFFF59E0B)
            "cat_hiburan" -> Color(0xFF8B5CF6)
            "cat_tagihan" -> Color(0xFFEC4899)
            else -> Color(0xFF6B7280)
        }
        Triple(category.nama, spent, percent to color)
    }.sortedByDescending { it.second }

    // Dynamic calendar heatmap calculation
    val totalDaysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    
    val dailyExpenseSums = LongArray(totalDaysInMonth + 1)
    currentMonthExpenses.forEach { tx ->
        val cal = Calendar.getInstance().apply { timeInMillis = tx.tanggal }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        if (day in 1..totalDaysInMonth) {
            dailyExpenseSums[day] += tx.jumlah
        }
    }
    
    val maxDailySpent = dailyExpenseSums.maxOrNull()?.coerceAtLeast(1L) ?: 1L

    // Data NYATA pengeluaran 30 hari terakhir (indeks 0 = 30 hari lalu, 29 = hari ini)
    val last30Days = LongArray(30)
    val nowMillis = System.currentTimeMillis()
    transactions.filter { it.jenis == JenisTransaksi.PENGELUARAN }.forEach { tx ->
        val daysAgo = ((nowMillis - tx.tanggal) / (24 * 60 * 60 * 1000L)).toInt()
        if (daysAgo in 0..29) last30Days[29 - daysAgo] += tx.jumlah
    }
    val maxDaily30 = (last30Days.maxOrNull() ?: 0L).coerceAtLeast(1L)
    
    // Monday-start weekday offset
    val firstDayCal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val offset = when (firstDayCal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        Calendar.SUNDAY -> 6
        else -> 0
    }
    
    val totalGridCells = ((totalDaysInMonth + offset + 6) / 7) * 7
    val cellIntensities = FloatArray(totalGridCells)
    for (i in 0 until totalGridCells) {
        val dayNumber = i - offset + 1
        if (dayNumber in 1..totalDaysInMonth) {
            val spentOnDay = dailyExpenseSums[dayNumber]
            cellIntensities[i] = if (spentOnDay > 0) {
                0.15f + (0.8f * (spentOnDay.toFloat() / maxDailySpent))
            } else {
                0f
            }
        } else {
            cellIntensities[i] = 0f
        }
    }
    
    val daysGrid = cellIntensities.toList().chunked(7)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Analitik Keuangan",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Ringkasan Cash Flow bulan ini: Pemasukan vs Pengeluaran vs Selisih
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
                    Text(
                        text = "Arus Kas Bulan Ini",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Pemasukan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                text = "Rp ${formatShort(currentMonthIncome)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF059669)
                            )
                        }
                        Column {
                            Text(
                                text = "Pengeluaran",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                text = "Rp ${formatShort(totalMonthExpense)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEF4444)
                            )
                        }
                        Column {
                            Text(
                                text = if (netCashflow >= 0) "Surplus" else "Defisit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                text = "Rp ${formatShort(netCashflow)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = if (netCashflow >= 0) Color(0xFF059669) else Color(0xFFEF4444)
                            )
                        }
                    }
                }
            }
        }

        // Skor Kesehatan Finansial Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        cornerRadius = 24.dp,
                        backgroundColor = MaterialTheme.colorScheme.surface,
                        highlight = ClayColors.highlight(),
                        shadowColor = ClayColors.shadow(),
                        elevation = 10.dp
                    )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Skor Kesehatan Finansial",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
                    val arcColor = when {
                        healthScore >= 80 -> Color(0xFF059669)
                        healthScore >= 50 -> Color(0xFFD97706)
                        else -> Color(0xFFEF4444)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(100.dp)
                    ) {
                        Canvas(modifier = Modifier.size(90.dp)) {
                            drawArc(
                                color = surfaceVariant,
                                startAngle = 140f,
                                sweepAngle = 260f,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = arcColor,
                                startAngle = 140f,
                                sweepAngle = 260f * (healthScore / 100f),
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = healthScore.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    healthScore >= 80 -> Color(0xFF059669)
                                    healthScore >= 50 -> Color(0xFFD97706)
                                    else -> Color(0xFFEF4444)
                                }
                            )
                            Text(
                                text = "/ 100",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when {
                            healthScore >= 80 -> "\"Kondisi keuangan kamu sangat sehat! Pertahankan!\""
                            healthScore >= 50 -> "\"Kondisi keuangan cukup stabil. Batasi pengeluaran non-primer.\""
                            else -> "\"Waspada! Pengeluaran melebihi batas aman. Segera lakukan penghematan!\""
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Budget projection alert card
        if (projection.isProjectedToOverrun && projection.warningMessage != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayCard(
                            cornerRadius = 20.dp,
                            backgroundColor = MaterialTheme.colorScheme.errorContainer,
                            highlight = ClayColors.highlight(),
                            shadowColor = ClayColors.shadow(),
                            elevation = 6.dp
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Projected Overrun",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Proyeksi Anggaran Jebol!",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = projection.warningMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // Pengeluaran per Kategori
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
                    Text(
                        text = "Pengeluaran Per Kategori",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (categoryProgressList.all { it.second == 0L }) {
                        Text(
                            text = "Belum ada catatan pengeluaran di bulan ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    } else {
                        // Donut chart animasi — sweep berurutan per kategori
                        var donutAnimated by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { donutAnimated = true }
                        val donutProgress by animateFloatAsState(
                            targetValue = if (donutAnimated) 1f else 0f,
                            animationSpec = tween(1100),
                            label = "DonutSweep"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(132.dp)) {
                                    val strokeW = 22.dp.toPx()
                                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                                    val arcOffset = Offset(strokeW / 2, strokeW / 2)
                                    var startAngle = -90f
                                    categoryProgressList.forEach { (_, spent, pc) ->
                                        if (spent > 0L) {
                                            val sweep = pc.first * 360f * donutProgress
                                            drawArc(
                                                color = pc.second,
                                                startAngle = startAngle,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                style = Stroke(width = strokeW, cap = StrokeCap.Butt),
                                                topLeft = arcOffset,
                                                size = arcSize
                                            )
                                            startAngle += sweep
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                    )
                                    Text(
                                        text = "Rp ${formatShort(totalMonthExpense)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            // Legend: warna + nama + persentase
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                categoryProgressList.take(5).forEach { (name, spent, pc) ->
                                    if (spent > 0L) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(pc.second)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${(pc.first * 100).toInt()}%",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                fontWeight = FontWeight.Bold,
                                                color = pc.second
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        categoryProgressList.take(4).forEach { (name, spent, progress) ->
                            if (spent > 0L) {
                                CategoryBar(name, spent, progress.first, progress.second)
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }
        }

        // Custom drawn 30-day Line Chart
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
                    Text(
                        text = "Tren Harian (30 Hari)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Animasi: chart "tergambar" dari kiri ke kanan
                    var lineAnimated by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { lineAnimated = true }
                    val lineProgress by animateFloatAsState(
                        targetValue = if (lineAnimated) 1f else 0f,
                        animationSpec = tween(1200),
                        label = "LineSweep"
                    )

                    if (last30Days.all { it == 0L }) {
                        Text(
                            text = "Belum ada data pengeluaran 30 hari terakhir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    } else {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        ) {
                            val width = size.width
                            val height = size.height
                            val chartHeight = height * 0.9f

                            // Garis grid horizontal halus
                            val gridLines = 4
                            for (i in 0..gridLines) {
                                val y = chartHeight * (i.toFloat() / gridLines)
                                drawLine(
                                    color = Color.Gray.copy(alpha = 0.15f),
                                    start = Offset(0f, y),
                                    end = Offset(width, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            // Titik dari DATA NYATA 30 hari terakhir
                            val stepX = width / 29f
                            val points = last30Days.mapIndexed { i, v ->
                                Offset(
                                    x = i * stepX,
                                    y = chartHeight - (v.toFloat() / maxDaily30) * chartHeight * 0.92f
                                )
                            }

                            val linePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) {
                                    val current = points[i]
                                    val prev = points[i - 1]
                                    val controlX = (current.x + prev.x) / 2
                                    cubicTo(controlX, prev.y, controlX, current.y, current.x, current.y)
                                }
                            }

                            // Area gradient di bawah garis
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(points.last().x, height)
                                lineTo(points.first().x, height)
                                close()
                            }

                            // Clip kiri→kanan sesuai progres animasi
                            clipRect(right = width * lineProgress) {
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF059669).copy(alpha = 0.35f),
                                            Color(0xFF059669).copy(alpha = 0.02f)
                                        )
                                    )
                                )
                                drawPath(
                                    path = linePath,
                                    color = Color(0xFF059669),
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                                // Titik penanda hanya di puncak tertinggi & hari ini
                                val maxIndex = last30Days.indices.maxByOrNull { last30Days[it] } ?: 29
                                listOf(maxIndex, 29).distinct().forEach { idx ->
                                    drawCircle(
                                        color = Color(0xFF059669),
                                        radius = 5.dp.toPx(),
                                        center = points[idx]
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 2.5.dp.toPx(),
                                        center = points[idx]
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "30 hari lalu",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                text = "Tertinggi: Rp ${formatShort(maxDaily30)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF059669)
                            )
                            Text(
                                text = "Hari ini",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }

        // Heatmap Kalender (Dynamic)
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
                    Text(
                        text = "Heatmap Kalender Pengeluaran",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("S", "S", "R", "K", "J", "S", "M").forEach { day ->
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    val emerald = Color(0xFF059669)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        daysGrid.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                row.forEach { intensity ->
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (intensity == 0f) MaterialTheme.colorScheme.surfaceVariant
                                                else emerald.copy(alpha = intensity)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Anomaly / Alert Insight Card
        item {
            if (anomalies.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayCard(
                            cornerRadius = 20.dp,
                            backgroundColor = Color(0xFFD1FAE5),
                            highlight = ClayColors.highlight(),
                            shadowColor = ClayColors.shadow(),
                            elevation = 6.dp
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Stabil",
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Pengeluaran Stabil",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF065F46)
                            )
                            Text(
                                text = "Rata-rata pengeluaran Anda minggu ini stabil. Tidak ada anomali pengeluaran terdeteksi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF065F46).copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    anomalies.forEach { anomalyText ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clayCard(
                                    cornerRadius = 20.dp,
                                    backgroundColor = MaterialTheme.colorScheme.errorContainer,
                                    highlight = ClayColors.highlight(),
                                    shadowColor = ClayColors.shadow(),
                                    elevation = 6.dp
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Anomali",
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Deteksi Pengeluaran Melonjak",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = anomalyText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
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
fun CategoryBar(
    name: String,
    spent: Long,
    percent: Float,
    color: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Rp ${formatNum(spent)} (${(percent * 100).toInt()}%)",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { percent },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

private fun formatNum(amount: Long): String {
    return java.text.NumberFormat.getNumberInstance(java.util.Locale("in", "ID")).format(amount)
}

// Format ringkas: 1,2jt / 350rb / 900
private fun formatShort(amount: Long): String {
    val abs = kotlin.math.abs(amount)
    val prefix = if (amount < 0) "-" else ""
    return when {
        abs >= 1_000_000_000 -> "$prefix${"%.1f".format(abs / 1_000_000_000.0)}M"
        abs >= 1_000_000 -> "$prefix${"%.1f".format(abs / 1_000_000.0)}jt"
        abs >= 1_000 -> "$prefix${abs / 1_000}rb"
        else -> "$prefix$abs"
    }
}

