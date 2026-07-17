package com.cuanai.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.cuanai.MainActivity
import com.cuanai.data.local.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

data class WidgetData(
    val totalBalance: Long,
    val dailyRemaining: Long
)

class CuanWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: androidx.glance.GlanceId) {
        val data = loadData(context)
        provideContent {
            WidgetContent(data)
        }
    }

    private suspend fun loadData(context: Context): WidgetData {
        return try {
            val db = AppDatabase.getDatabase(context, CoroutineScope(SupervisorJob()))
            val dao = db.financeDao()
            val wallets = dao.getAllWalletsFlow().first()
            val transactions = dao.getAllTransactionsFlow().first()
            val budgets = dao.getAllBudgetsFlow().first()

            val totalBalance = wallets.sumOf { it.saldo }

            val calendar = Calendar.getInstance()
            val todayYear = calendar.get(Calendar.YEAR)
            val todayMonth = calendar.get(Calendar.MONTH)
            val todayDay = calendar.get(Calendar.DAY_OF_MONTH)

            var spentToday = 0L
            var spentThisMonth = 0L
            for (tx in transactions) {
                if (tx.jenis == com.cuanai.data.local.model.JenisTransaksi.PENGELUARAN) {
                    val txCal = Calendar.getInstance().apply { timeInMillis = tx.tanggal }
                    if (txCal.get(Calendar.YEAR) == todayYear && txCal.get(Calendar.MONTH) == todayMonth) {
                        spentThisMonth += tx.jumlah
                        if (txCal.get(Calendar.DAY_OF_MONTH) == todayDay) spentToday += tx.jumlah
                    }
                }
            }

            val totalMonthlyBudget = if (budgets.isNotEmpty()) budgets.sumOf { it.batasBulanan } else 3600000L
            val totalDaysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            val remainingDays = totalDaysInMonth - todayDay + 1
            val spentBeforeToday = spentThisMonth - spentToday
            val remainingMonthlyBudget = totalMonthlyBudget - spentBeforeToday
            val dailyLimit = if (remainingDays > 0) (remainingMonthlyBudget / remainingDays).coerceAtLeast(30000L) else 120000L
            val dailyRemaining = dailyLimit - spentToday

            WidgetData(totalBalance, dailyRemaining)
        } catch (e: Exception) {
            WidgetData(0L, 0L)
        }
    }
}

@Composable
private fun WidgetContent(data: WidgetData) {
    val bg = Color(0xFF059669)
    val onBg = Color(0xFFFFFFFF)
    val subtle = Color(0xCCFFFFFF)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(bg))
            .padding(16.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Top,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "Cuan.AI",
            style = TextStyle(color = ColorProvider(subtle), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        )
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = "Saldo Total",
            style = TextStyle(color = ColorProvider(subtle), fontSize = 11.sp)
        )
        Text(
            text = "Rp ${formatNum(data.totalBalance)}",
            style = TextStyle(color = ColorProvider(onBg), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        )
        Spacer(GlanceModifier.height(10.dp))
        Text(
            text = "Sisa Jatah Hari Ini",
            style = TextStyle(color = ColorProvider(subtle), fontSize = 11.sp)
        )
        Text(
            text = "Rp ${formatNum(data.dailyRemaining)}",
            style = TextStyle(
                color = ColorProvider(if (data.dailyRemaining < 0) Color(0xFFFCA5A5) else onBg),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

private fun formatNum(amount: Long): String =
    NumberFormat.getNumberInstance(Locale("in", "ID")).format(amount)

class CuanWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CuanWidget()
}
