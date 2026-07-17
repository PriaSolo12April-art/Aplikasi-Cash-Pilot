package com.cuanai.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cuanai.data.local.model.Anggaran
import com.cuanai.data.local.model.JenisTransaksi
import com.cuanai.data.local.model.Kategori
import com.cuanai.data.local.model.PengirimChat
import com.cuanai.data.local.model.PesanChat
import com.cuanai.data.local.model.StatusKonfirmasi
import com.cuanai.data.local.model.SumberInput
import com.cuanai.data.local.model.Transaksi
import com.cuanai.data.remote.GeminiApiService
import com.cuanai.data.remote.GeminiContent
import com.cuanai.data.remote.GeminiGenerationConfig
import com.cuanai.data.remote.GeminiPart
import com.cuanai.data.remote.GeminiRequest
import com.cuanai.domain.repository.FinanceRepository
import com.cuanai.util.NotificationHelper
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class DailyAllowanceState(
    val limit: Long = 120000,
    val spentToday: Long = 0,
    val remaining: Long = 120000,
    val percentSpent: Float = 0f,
    val status: StatusAnggaran = StatusAnggaran.AMAN
)

enum class StatusAnggaran {
    AMAN,       // < 80%
    WASPADA,    // 80% - 99%
    LEWAT_BATAS // >= 100%
}

data class BudgetProjectionState(
    val isProjectedToOverrun: Boolean = false,
    val depletionDateEstimate: String? = null,
    val warningMessage: String? = null
)

data class ParsedChatResponse(
    val intent: String, // "CATAT_TRANSAKSI", "TANYA_DATA", "LAINNYA"
    val jenis: String?, // "PEMASUKAN", "PENGELUARAN"
    val jumlah: Long?,
    val kategoriId: String?,
    val catatan: String?,
    val akunId: String?, // dompet yang disebut user (mis. "pakai gopay") — null jika tidak disebut
    val replyText: String
)

@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val repository: FinanceRepository,
    private val aiService: GeminiApiService,
    @ApplicationContext private val context: Context
) : ViewModel() {

    companion object {
        // Model Gemini resmi Google — sudah diverifikasi jalan dengan key ini (curl 200 OK).
        // Dicoba berurutan sebagai fallback.
        private val AI_MODELS = listOf(
            "gemini-3.5-flash",
            "gemini-3.1-flash-lite",
            "gemini-flash-latest"
        )
    }

    /**
     * Panggil Gemini dengan fallback: coba tiap model berurutan sampai ada yang menjawab.
     * Melempar exception terakhir jika SEMUA model gagal.
     */
    private suspend fun callAi(systemPrompt: String, userText: String): String {
        var lastError: Exception? = null
        for (model in AI_MODELS) {
            try {
                val response = aiService.generateContent(
                    model = model,
                    request = GeminiRequest(
                        systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
                        contents = listOf(
                            GeminiContent(role = "user", parts = listOf(GeminiPart(text = userText)))
                        ),
                        generationConfig = GeminiGenerationConfig(temperature = 0.3)
                    )
                )
                // Gabung semua part teks (part lain bisa berupa thought signature)
                val content = response.candidates
                    ?.firstOrNull()
                    ?.content
                    ?.parts
                    ?.mapNotNull { it.text }
                    ?.joinToString("")
                if (!content.isNullOrBlank()) return content
            } catch (e: Exception) {
                lastError = e // model ini gagal (kuota / jaringan) → coba model berikutnya
            }
        }
        throw lastError ?: IllegalStateException("Semua model AI gagal merespons")
    }

    private val prefs = context.getSharedPreferences("cuan_prefs", Context.MODE_PRIVATE)

    init {
        // SELF-HEALING: kalau kategori/dompet kosong (seed awal gagal atau data terhapus),
        // isi ulang otomatis — biar form manual & AI selalu punya pilihan kategori.
        viewModelScope.launch {
            try {
                if (repository.getAllCategoriesList().isEmpty()) {
                    repository.insertCategories(com.cuanai.data.local.db.DefaultData.categories)
                }
                if (repository.getAllWallets().first().isEmpty()) {
                    com.cuanai.data.local.db.DefaultData.wallets.forEach { repository.insertWallet(it) }
                }
            } catch (e: Exception) {
                e.printStackTrace() // jangan sampai crash saat startup
            }
        }
    }

    init {
        // SELF-HEALING: pastikan kategori & dompet default SELALU ada.
        // Kalau seed awal DB gagal / data terhapus, diisi ulang otomatis di sini —
        // jadi form manual & AI tidak pernah kehabisan pilihan kategori.
        viewModelScope.launch {
            try {
                if (repository.getAllCategoriesList().isEmpty()) {
                    repository.insertCategories(com.cuanai.data.local.db.DefaultData.categories)
                }
                if (repository.getAllWallets().first().isEmpty()) {
                    com.cuanai.data.local.db.DefaultData.wallets.forEach { repository.insertWallet(it) }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private val _isBiometricEnabled = kotlinx.coroutines.flow.MutableStateFlow(
        prefs.getBoolean("biometric_enabled", false)
    )
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("biometric_enabled", enabled).apply()
        _isBiometricEnabled.value = enabled
    }

    // ---- Tema aplikasi: "Mode Terang" | "Mode Gelap" | "Mode Sistem" ----
    private val _themeMode = kotlinx.coroutines.flow.MutableStateFlow(
        prefs.getString("app_theme", "Mode Sistem") ?: "Mode Sistem"
    )
    val themeMode: StateFlow<String> = _themeMode

    fun setThemeMode(mode: String) {
        prefs.edit().putString("app_theme", mode).apply()
        _themeMode.value = mode
    }

    fun exportDatabaseEncrypted(): ByteArray {
        val rawBytes = com.cuanai.util.BackupEncryptHelper.getDatabaseBytes(context)
        return if (rawBytes.isNotEmpty()) {
            com.cuanai.util.BackupEncryptHelper.encrypt(rawBytes)
        } else {
            byteArrayOf()
        }
    }

    fun importDatabaseEncrypted(encryptedBytes: ByteArray): Boolean {
        return try {
            val decryptedBytes = com.cuanai.util.BackupEncryptHelper.decrypt(encryptedBytes)
            com.cuanai.util.BackupEncryptHelper.restoreDatabaseBytes(context, decryptedBytes)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // Ekspor seluruh transaksi ke format CSV (untuk dibuka di Excel/Sheets)
    suspend fun exportTransactionsCsv(): String {
        val txList = repository.getAllTransactions().first()
        val catList = repository.getAllCategoriesList()
        val walletList = repository.getAllWallets().first()
        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale("in", "ID"))

        val sb = StringBuilder()
        sb.appendLine("Tanggal,Jenis,Jumlah,Kategori,Dompet,Catatan")
        txList.sortedByDescending { it.tanggal }.forEach { tx ->
            val catName = catList.find { it.id == tx.kategoriId }?.nama ?: "Lainnya"
            val walletName = walletList.find { it.id == tx.akunId }?.nama ?: "-"
            val note = (tx.catatan ?: "").replace(",", ";").replace("\n", " ")
            sb.appendLine(
                "${dateFormat.format(java.util.Date(tx.tanggal))}," +
                    "${if (tx.jenis == JenisTransaksi.PEMASUKAN) "Pemasukan" else "Pengeluaran"}," +
                    "${tx.jumlah},$catName,$walletName,$note"
            )
        }
        return sb.toString()
    }

    val transactions: StateFlow<List<Transaksi>> = repository.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Kategori>> = repository.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<Anggaran>> = repository.getAllBudgets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<PesanChat>> = repository.getAllChatMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Target Nabung & Dompet flows
    val savingsTargets: StateFlow<List<com.cuanai.data.local.model.TargetNabung>> = repository.getAllTargets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wallets: StateFlow<List<com.cuanai.data.local.model.Dompet>> = repository.getAllWallets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var isTyping by mutableStateOf(false)
        private set

    // Live balance calculation derived from wallets sum
    val totalBalance: StateFlow<Long> = wallets.map { list ->
        list.sumOf { it.saldo }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    // Dynamic daily allowance calculations
    val dailyAllowanceState: StateFlow<DailyAllowanceState> = combine(transactions, budgets) { txList, budgetList ->
        val calendar = Calendar.getInstance()
        val todayYear = calendar.get(Calendar.YEAR)
        val todayMonth = calendar.get(Calendar.MONTH) // 0-indexed
        val todayDay = calendar.get(Calendar.DAY_OF_MONTH)

        // Find spent today
        var spentToday = 0L
        // Find spent this month
        var spentThisMonth = 0L
        for (tx in txList) {
            if (tx.jenis == JenisTransaksi.PENGELUARAN) {
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.tanggal }
                val txYear = txCal.get(Calendar.YEAR)
                val txMonth = txCal.get(Calendar.MONTH)
                val txDay = txCal.get(Calendar.DAY_OF_MONTH)

                if (txYear == todayYear && txMonth == todayMonth) {
                    spentThisMonth += tx.jumlah
                    if (txDay == todayDay) {
                        spentToday += tx.jumlah
                    }
                }
            }
        }

        // Determine monthly budget (sum of budgets or default 3.6m IDR)
        val totalMonthlyBudget = if (budgetList.isNotEmpty()) {
            budgetList.sumOf { it.batasBulanan }
        } else {
            3600000L
        }

        val totalDaysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val remainingDays = totalDaysInMonth - todayDay + 1

        // Dynamic daily allowance = (Monthly budget - Spent so far before today) / remaining days
        val spentBeforeToday = spentThisMonth - spentToday
        val remainingMonthlyBudget = totalMonthlyBudget - spentBeforeToday
        
        val dynamicDailyLimit = if (remainingDays > 0) {
            (remainingMonthlyBudget / remainingDays).coerceAtLeast(30000L) // Min 30k fallback limit
        } else {
            120000L
        }

        val remainingAllowance = dynamicDailyLimit - spentToday
        val percentSpent = if (dynamicDailyLimit > 0) spentToday.toFloat() / dynamicDailyLimit else 0f

        val status = when {
            percentSpent >= 1.0f -> StatusAnggaran.LEWAT_BATAS
            percentSpent >= 0.8f -> StatusAnggaran.WASPADA
            else -> StatusAnggaran.AMAN
        }

        DailyAllowanceState(
            limit = dynamicDailyLimit,
            spentToday = spentToday,
            remaining = remainingAllowance,
            percentSpent = percentSpent.coerceIn(0f, 1f),
            status = status
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyAllowanceState())

    // Weekly anomaly detection based on > 1.4x of averages
    val spendingAnomalies: StateFlow<List<String>> = combine(transactions, categories) { txList, catList ->
        val calendar = Calendar.getInstance()
        val now = System.currentTimeMillis()
        val oneWeekAgo = now - (7 * 24 * 60 * 60 * 1000L)

        val currentWeekExpenses = txList.filter { it.jenis == JenisTransaksi.PENGELUARAN && it.tanggal >= oneWeekAgo }
        val olderExpenses = txList.filter { it.jenis == JenisTransaksi.PENGELUARAN && it.tanggal < oneWeekAgo }

        val anomalies = mutableListOf<String>()

        catList.forEach { category ->
            val spentThisWeek = currentWeekExpenses.filter { it.kategoriId == category.id }.sumOf { it.jumlah }
            val olderSpent = olderExpenses.filter { it.kategoriId == category.id }.sumOf { it.jumlah }

            val oldestTx = txList.filter { it.kategoriId == category.id }.minByOrNull { it.tanggal }
            val weeksActive = if (oldestTx != null) {
                val diff = now - oldestTx.tanggal
                val weeks = diff.toDouble() / (7 * 24 * 60 * 60 * 1000L)
                weeks.coerceAtLeast(1.0)
            } else {
                1.0
            }

            val avgWeeklySpent = (olderSpent / weeksActive).toLong()

            if (spentThisWeek > 200000L && avgWeeklySpent > 0L && spentThisWeek > avgWeeklySpent * 1.4) {
                val percentIncrease = ((spentThisWeek - avgWeeklySpent).toDouble() / avgWeeklySpent) * 100
                anomalies.add("Pengeluaran kategori \"${category.nama}\" melonjak ${percentIncrease.toInt()}% minggu ini dibanding rata-rata biasanya.")
            }
        }
        anomalies
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Monthly budget projections
    val budgetProjections: StateFlow<BudgetProjectionState> = combine(transactions, budgets) { txList, budgetList ->
        val calendar = Calendar.getInstance()
        val todayYear = calendar.get(Calendar.YEAR)
        val todayMonth = calendar.get(Calendar.MONTH)
        val todayDay = calendar.get(Calendar.DAY_OF_MONTH)

        val totalMonthlyBudget = if (budgetList.isNotEmpty()) {
            budgetList.sumOf { it.batasBulanan }
        } else {
            3600000L
        }

        var spentThisMonth = 0L
        for (tx in txList) {
            if (tx.jenis == JenisTransaksi.PENGELUARAN) {
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.tanggal }
                if (txCal.get(Calendar.YEAR) == todayYear && txCal.get(Calendar.MONTH) == todayMonth) {
                    spentThisMonth += tx.jumlah
                }
            }
        }

        val totalDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val elapsedDays = todayDay.coerceAtLeast(1)
        val remainingDays = totalDays - elapsedDays

        val dailyAverageSpent = spentThisMonth.toDouble() / elapsedDays
        val projectedMonthlySpent = spentThisMonth + (dailyAverageSpent * remainingDays)

        if (projectedMonthlySpent > totalMonthlyBudget && dailyAverageSpent > 0.0) {
            val remainingBudget = totalMonthlyBudget - spentThisMonth
            val daysUntilDepletion = (remainingBudget.toDouble() / dailyAverageSpent).toInt().coerceAtLeast(0)
            val depletionDay = todayDay + daysUntilDepletion
            val estimatedDate = if (depletionDay <= totalDays) {
                "$depletionDay ${getMonthName(todayMonth)}"
            } else {
                "akhir bulan"
            }

            BudgetProjectionState(
                isProjectedToOverrun = true,
                depletionDateEstimate = estimatedDate,
                warningMessage = "Pengeluaran harian Anda diproyeksikan menghabiskan anggaran bulanan pada tanggal $estimatedDate."
            )
        } else {
            BudgetProjectionState()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BudgetProjectionState())

    // Financial health score (0-100) combining metrics, anomalies, and overrun projection
    val financialHealthScore: StateFlow<Int> = combine(transactions, budgets, spendingAnomalies, budgetProjections) { txList, budgetList, anomalies, projection ->
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        var monthlyIncome = 0L
        var monthlyExpense = 0L
        for (tx in txList) {
            val txCal = Calendar.getInstance().apply { timeInMillis = tx.tanggal }
            if (txCal.get(Calendar.YEAR) == currentYear && txCal.get(Calendar.MONTH) == currentMonth) {
                if (tx.jenis == JenisTransaksi.PEMASUKAN) {
                    monthlyIncome += tx.jumlah
                } else {
                    monthlyExpense += tx.jumlah
                }
            }
        }

        // Savings Ratio Score (40% weight)
        val savingsRatioScore = if (monthlyIncome > 0) {
            val ratio = (monthlyIncome - monthlyExpense).toDouble() / monthlyIncome
            ((ratio / 0.3) * 40).coerceIn(0.0, 40.0).toInt()
        } else {
            25
        }

        // Budget Adherence Score (60% weight)
        val totalMonthlyBudget = if (budgetList.isNotEmpty()) {
            budgetList.sumOf { it.batasBulanan }
        } else {
            3600000L
        }

        val budgetAdherenceScore = if (totalMonthlyBudget > 0) {
            val spentRatio = monthlyExpense.toDouble() / totalMonthlyBudget
            if (spentRatio <= 1.0) {
                (60 - (spentRatio * 30)).toInt()
            } else {
                val overRatio = spentRatio - 1.0
                (30 - (overRatio * 60)).coerceAtLeast(0.0).toInt()
            }
        } else {
            50
        }

        var score = savingsRatioScore + budgetAdherenceScore

        // Deductions
        score -= (anomalies.size * 5).coerceAtMost(15)
        if (projection.isProjectedToOverrun) {
            score -= 15
        }

        score.coerceIn(0, 100)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 80)

    // Helper to adjust wallet balances automatically upon transaction edits/additions.
    // Honors the selected akunId; falls back to the first available wallet.
    private suspend fun adjustWalletOnTransaction(amount: Long, jenis: JenisTransaksi, akunId: String? = null) {
        val walletList = repository.getAllWallets().first()
        val wallet = walletList.find { it.id == akunId }
            ?: walletList.firstOrNull()
            ?: return
        val newSaldo = if (jenis == JenisTransaksi.PEMASUKAN) wallet.saldo + amount else wallet.saldo - amount
        repository.updateWallet(wallet.copy(saldo = newSaldo.coerceAtLeast(0L)))
    }

    fun addManualTransaction(
        jumlah: Long,
        jenis: JenisTransaksi,
        kategoriId: String?,
        catatan: String?,
        tanggal: Long,
        akunId: String? = null
    ) {
        viewModelScope.launch {
            // Guard: saldo dompet harus cukup untuk pengeluaran — jaga data tetap sinkron
            val walletList = repository.getAllWallets().first()
            val wallet = walletList.find { it.id == akunId } ?: walletList.firstOrNull()
            if (jenis == JenisTransaksi.PENGELUARAN && wallet != null && wallet.saldo < jumlah) {
                android.widget.Toast.makeText(
                    context,
                    "Saldo ${wallet.nama} tidak cukup (Rp ${formatCurrency(wallet.saldo)})",
                    android.widget.Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            val transaction = Transaksi(
                id = UUID.randomUUID().toString(),
                jenis = jenis,
                jumlah = jumlah,
                kategoriId = kategoriId,
                akunId = wallet?.id,
                tanggal = tanggal,
                catatan = catatan,
                sumberInput = SumberInput.MANUAL,
                dibuatPada = System.currentTimeMillis()
            )
            repository.insertTransaction(transaction)
            adjustWalletOnTransaction(jumlah, jenis, wallet?.id)
            checkBudgetAlerts()
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            val txList = repository.getAllTransactions().first()
            val target = txList.find { it.id == id } ?: return@launch
            // Reverse wallet adjustment
            val reversedJenis = if (target.jenis == JenisTransaksi.PEMASUKAN) JenisTransaksi.PENGELUARAN else JenisTransaksi.PEMASUKAN
            adjustWalletOnTransaction(target.jumlah, reversedJenis, target.akunId)
            repository.deleteTransaction(id)
        }
    }

    fun setBudgetForCategory(kategoriId: String, limit: Long) {
        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            val month = calendar.get(Calendar.MONTH)
            val year = calendar.get(Calendar.YEAR)
            val existing = repository.getBudgetForCategory(kategoriId, month, year)
            val budget = Anggaran(
                id = existing?.id ?: UUID.randomUUID().toString(),
                kategoriId = kategoriId,
                bulan = month,
                tahun = year,
                batasBulanan = limit
            )
            repository.insertBudget(budget)
        }
    }

    // ---- Manajemen Kategori ----
    fun addCategory(nama: String, ikonEmoji: String, jenis: JenisTransaksi, kataKunci: List<String>) {
        viewModelScope.launch {
            repository.insertCategory(
                Kategori(
                    id = "cat_${UUID.randomUUID().toString().take(8)}",
                    nama = nama,
                    ikon = ikonEmoji,
                    jenis = jenis,
                    kataKunci = kataKunci
                )
            )
        }
    }

    fun updateCategory(kategori: Kategori) {
        viewModelScope.launch {
            repository.updateCategory(kategori)
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            repository.deleteCategory(id)
        }
    }

    // Target Nabung Actions
    fun addSavingsTarget(name: String, targetAmount: Long) {
        viewModelScope.launch {
            val goal = com.cuanai.data.local.model.TargetNabung(
                id = UUID.randomUUID().toString(),
                nama = name,
                targetJumlah = targetAmount,
                terkumpul = 0L,
                dibuatPada = System.currentTimeMillis()
            )
            repository.insertTarget(goal)
        }
    }

    /**
     * Menabung ke target.
     * @param sourceWalletId dompet sumber dana. Jika null = "uang baru" dari luar aplikasi
     *        (tidak memotong saldo dompet manapun & tidak dicatat sebagai pengeluaran).
     *        Jika diisi = saldo dompet tsb dipotong dan dicatat sebagai transaksi pengeluaran.
     */
    fun addMoneyToTarget(
        target: com.cuanai.data.local.model.TargetNabung,
        amount: Long,
        sourceWalletId: String? = null
    ) {
        viewModelScope.launch {
            // Jangan melebihi kebutuhan target — sisa kebutuhan saja yang dipakai,
            // supaya potongan dompet & progres target selalu sama persis (sinkron)
            val effective = amount.coerceAtMost(target.targetJumlah - target.terkumpul)
            if (effective <= 0L) return@launch

            if (sourceWalletId != null) {
                // Guard: saldo dompet sumber harus cukup
                val wallet = repository.getAllWallets().first().find { it.id == sourceWalletId }
                if (wallet == null || wallet.saldo < effective) {
                    android.widget.Toast.makeText(
                        context,
                        "Saldo ${wallet?.nama ?: "dompet"} tidak cukup untuk nabung ${formatCurrency(effective)}",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }
            }

            val updated = target.copy(terkumpul = target.terkumpul + effective)
            repository.updateTarget(updated)

            if (sourceWalletId != null) {
                // Dana diambil dari dompet dalam aplikasi → potong saldo & catat pengeluaran
                adjustWalletOnTransaction(effective, JenisTransaksi.PENGELUARAN, sourceWalletId)
                val transaction = Transaksi(
                    id = UUID.randomUUID().toString(),
                    jenis = JenisTransaksi.PENGELUARAN,
                    jumlah = effective,
                    kategoriId = null,
                    akunId = sourceWalletId,
                    tanggal = System.currentTimeMillis(),
                    catatan = "Nabung: ${target.nama}",
                    sumberInput = SumberInput.MANUAL,
                    dibuatPada = System.currentTimeMillis()
                )
                repository.insertTransaction(transaction)
                checkBudgetAlerts()
            }
            // sourceWalletId == null → uang baru dari luar, cukup nambah progres target saja
        }
    }

    fun deleteSavingsTarget(id: String) {
        viewModelScope.launch {
            repository.deleteTarget(id)
        }
    }

    fun updateWalletBalance(walletId: String, newBalance: Long) {
        viewModelScope.launch {
            val walletList = repository.getAllWallets().first()
            val target = walletList.find { it.id == walletId } ?: return@launch
            repository.updateWallet(target.copy(saldo = newBalance))
        }
    }

    // ---- Manajemen Dompet (Multi-Bank / E-Wallet) ----
    fun addWallet(nama: String, saldoAwal: Long, ikonEmoji: String) {
        viewModelScope.launch {
            repository.insertWallet(
                com.cuanai.data.local.model.Dompet(
                    id = "wallet_${UUID.randomUUID().toString().take(8)}",
                    nama = nama,
                    saldo = saldoAwal,
                    ikonEmoji = ikonEmoji
                )
            )
        }
    }

    fun deleteWallet(id: String) {
        viewModelScope.launch {
            repository.deleteWallet(id)
        }
    }

    // Transfer saldo antar dompet (mis. tarik tunai dari BCA ke Tunai).
    // Tidak dihitung sebagai pengeluaran — hanya perpindahan saldo, tapi tercatat di riwayat.
    fun transferBetweenWallets(fromId: String, toId: String, amount: Long) {
        viewModelScope.launch {
            if (fromId == toId || amount <= 0) return@launch
            val walletList = repository.getAllWallets().first()
            val from = walletList.find { it.id == fromId } ?: return@launch
            val to = walletList.find { it.id == toId } ?: return@launch
            if (from.saldo < amount) {
                // Kasih tahu user, jangan gagal diam-diam
                android.widget.Toast.makeText(
                    context,
                    "Saldo ${from.nama} tidak cukup untuk transfer ${formatCurrency(amount)}",
                    android.widget.Toast.LENGTH_LONG
                ).show()
                return@launch
            }

            repository.updateWallet(from.copy(saldo = from.saldo - amount))
            repository.updateWallet(to.copy(saldo = to.saldo + amount))

            // Catat jejak transfer sebagai catatan riwayat (jumlah 0 agar tidak mengubah statistik pengeluaran)
            repository.insertChatMessage(
                PesanChat(
                    id = UUID.randomUUID().toString(),
                    pengirim = PengirimChat.ASISTEN,
                    isiTeks = "Transfer ${formatCurrency(amount)} dari ${from.nama} ke ${to.nama} berhasil.",
                    waktu = System.currentTimeMillis()
                )
            )
        }
    }

    // ---- Transaksi Berulang ----
    val recurringTransactions: StateFlow<List<com.cuanai.data.local.model.TransaksiBerulang>> =
        repository.getAllRecurring()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addRecurring(
        nama: String,
        jumlah: Long,
        jenis: JenisTransaksi,
        kategoriId: String?,
        akunId: String?,
        interval: com.cuanai.data.local.model.IntervalBerulang,
        tanggalJatuhTempo: Long
    ) {
        viewModelScope.launch {
            repository.insertRecurring(
                com.cuanai.data.local.model.TransaksiBerulang(
                    id = UUID.randomUUID().toString(),
                    nama = nama,
                    jumlah = jumlah,
                    jenis = jenis,
                    kategoriId = kategoriId,
                    akunId = akunId,
                    interval = interval,
                    tanggalJatuhTempoBerikutnya = tanggalJatuhTempo,
                    aktif = true,
                    dibuatPada = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleRecurringActive(item: com.cuanai.data.local.model.TransaksiBerulang) {
        viewModelScope.launch {
            repository.updateRecurring(item.copy(aktif = !item.aktif))
        }
    }

    fun deleteRecurring(id: String) {
        viewModelScope.launch {
            repository.deleteRecurring(id)
        }
    }

    // Compute the next due date based on interval
    private fun nextDueDate(from: Long, interval: com.cuanai.data.local.model.IntervalBerulang): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = from }
        when (interval) {
            com.cuanai.data.local.model.IntervalBerulang.HARIAN -> cal.add(Calendar.DAY_OF_YEAR, 1)
            com.cuanai.data.local.model.IntervalBerulang.MINGGUAN -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            com.cuanai.data.local.model.IntervalBerulang.BULANAN -> cal.add(Calendar.MONTH, 1)
            com.cuanai.data.local.model.IntervalBerulang.TAHUNAN -> cal.add(Calendar.YEAR, 1)
        }
        return cal.timeInMillis
    }

    // Post a recurring transaction now: records a real transaction, adjusts wallet, advances the due date
    fun payRecurringNow(item: com.cuanai.data.local.model.TransaksiBerulang) {
        viewModelScope.launch {
            // Guard: pengeluaran berulang tidak boleh melebihi saldo dompetnya
            if (item.jenis == JenisTransaksi.PENGELUARAN) {
                val walletList = repository.getAllWallets().first()
                val wallet = walletList.find { it.id == item.akunId } ?: walletList.firstOrNull()
                if (wallet != null && wallet.saldo < item.jumlah) {
                    android.widget.Toast.makeText(
                        context,
                        "Saldo ${wallet.nama} tidak cukup untuk bayar ${item.nama}",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }
            }
            val transaction = Transaksi(
                id = UUID.randomUUID().toString(),
                jenis = item.jenis,
                jumlah = item.jumlah,
                kategoriId = item.kategoriId,
                akunId = item.akunId,
                tanggal = System.currentTimeMillis(),
                catatan = "Berulang: ${item.nama}",
                sumberInput = SumberInput.MANUAL,
                dibuatPada = System.currentTimeMillis(),
                transaksiBerulangId = item.id
            )
            repository.insertTransaction(transaction)
            adjustWalletOnTransaction(item.jumlah, item.jenis, item.akunId)
            repository.updateRecurring(
                item.copy(tanggalJatuhTempoBerikutnya = nextDueDate(item.tanggalJatuhTempoBerikutnya, item.interval))
            )
            checkBudgetAlerts()
        }
    }

    // ---- Utang Piutang ----
    val debts: StateFlow<List<com.cuanai.data.local.model.Utang>> =
        repository.getAllDebts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addDebt(
        namaKontak: String,
        jumlah: Long,
        tipe: com.cuanai.data.local.model.TipeUtang,
        catatan: String?,
        tanggalJatuhTempo: Long?
    ) {
        viewModelScope.launch {
            repository.insertDebt(
                com.cuanai.data.local.model.Utang(
                    id = UUID.randomUUID().toString(),
                    namaKontak = namaKontak,
                    jumlah = jumlah,
                    tipe = tipe,
                    catatan = catatan,
                    tanggalJatuhTempo = tanggalJatuhTempo,
                    lunas = false,
                    tanggalLunas = null,
                    dibuatPada = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleDebtPaid(item: com.cuanai.data.local.model.Utang) {
        viewModelScope.launch {
            val nowPaid = !item.lunas
            repository.updateDebt(
                item.copy(
                    lunas = nowPaid,
                    tanggalLunas = if (nowPaid) System.currentTimeMillis() else null
                )
            )
        }
    }

    fun deleteDebt(id: String) {
        viewModelScope.launch {
            repository.deleteDebt(id)
        }
    }

    /**
     * Isi data contoh: ±45 transaksi realistis 30 hari terakhir.
     * Saldo dompet dihitung dari transaksi yang sama — dijamin sinkron
     * (total saldo = saldo awal + semua pemasukan - semua pengeluaran).
     */
    fun seedDemoData() {
        viewModelScope.launch {
            val wallets = repository.getAllWallets().first()
            if (wallets.isEmpty()) return@launch
            val tunai = wallets.firstOrNull { it.id == "wallet_tunai" } ?: wallets[0]
            val bca = wallets.firstOrNull { it.id == "wallet_bca" } ?: tunai
            val gopay = wallets.firstOrNull { it.id == "wallet_gopay" } ?: tunai

            val day = 24 * 60 * 60 * 1000L
            val now = System.currentTimeMillis()

            // (hariLalu, jenis, jumlah, kategoriId, dompet, catatan)
            data class Demo(val d: Int, val j: JenisTransaksi, val amt: Long, val cat: String?, val w: String, val note: String)
            val incomes = listOf(
                Demo(28, JenisTransaksi.PEMASUKAN, 5_000_000L, "cat_pemasukan", bca.id, "Gaji bulanan"),
                Demo(20, JenisTransaksi.PEMASUKAN, 750_000L, "cat_pemasukan", bca.id, "Proyek freelance"),
                Demo(12, JenisTransaksi.PEMASUKAN, 300_000L, "cat_pemasukan", gopay.id, "Cashback & refund"),
                Demo(5, JenisTransaksi.PEMASUKAN, 450_000L, "cat_pemasukan", tunai.id, "Jual barang bekas")
            )
            val expenses = listOf(
                Demo(27, JenisTransaksi.PENGELUARAN, 45_000L, "cat_makanan", gopay.id, "Ayam geprek"),
                Demo(26, JenisTransaksi.PENGELUARAN, 22_000L, "cat_transport", gopay.id, "Gojek ke kantor"),
                Demo(25, JenisTransaksi.PENGELUARAN, 350_000L, "cat_tagihan", bca.id, "Listrik & air"),
                Demo(24, JenisTransaksi.PENGELUARAN, 28_000L, "cat_jajan", tunai.id, "Kopi susu"),
                Demo(23, JenisTransaksi.PENGELUARAN, 65_000L, "cat_makanan", tunai.id, "Makan keluarga"),
                Demo(22, JenisTransaksi.PENGELUARAN, 189_000L, "cat_belanja", bca.id, "Belanja Shopee"),
                Demo(21, JenisTransaksi.PENGELUARAN, 54_000L, "cat_hiburan", bca.id, "Netflix"),
                Demo(20, JenisTransaksi.PENGELUARAN, 35_000L, "cat_makanan", gopay.id, "GoFood siang"),
                Demo(19, JenisTransaksi.PENGELUARAN, 100_000L, "cat_transport", tunai.id, "Bensin motor"),
                Demo(18, JenisTransaksi.PENGELUARAN, 15_000L, "cat_jajan", tunai.id, "Cilok & es teh"),
                Demo(17, JenisTransaksi.PENGELUARAN, 250_000L, "cat_tagihan", bca.id, "WiFi bulanan"),
                Demo(16, JenisTransaksi.PENGELUARAN, 42_000L, "cat_makanan", gopay.id, "Nasi padang"),
                Demo(15, JenisTransaksi.PENGELUARAN, 120_000L, "cat_kesehatan", bca.id, "Vitamin & obat"),
                Demo(14, JenisTransaksi.PENGELUARAN, 30_000L, "cat_jajan", gopay.id, "Boba"),
                Demo(13, JenisTransaksi.PENGELUARAN, 85_000L, "cat_hiburan", bca.id, "Nonton bioskop"),
                Demo(12, JenisTransaksi.PENGELUARAN, 48_000L, "cat_makanan", tunai.id, "Sate malam"),
                Demo(11, JenisTransaksi.PENGELUARAN, 25_000L, "cat_transport", gopay.id, "Grab pulang"),
                Demo(10, JenisTransaksi.PENGELUARAN, 275_000L, "cat_belanja", bca.id, "Sepatu diskon"),
                Demo(9, JenisTransaksi.PENGELUARAN, 18_000L, "cat_jajan", tunai.id, "Roti bakar"),
                Demo(8, JenisTransaksi.PENGELUARAN, 95_000L, "cat_tagihan", gopay.id, "Pulsa & kuota"),
                Demo(7, JenisTransaksi.PENGELUARAN, 52_000L, "cat_makanan", gopay.id, "Mie ayam + es"),
                Demo(6, JenisTransaksi.PENGELUARAN, 200_000L, "cat_kesehatan", bca.id, "Periksa gigi"),
                Demo(5, JenisTransaksi.PENGELUARAN, 38_000L, "cat_transport", tunai.id, "Parkir & tol"),
                Demo(4, JenisTransaksi.PENGELUARAN, 66_000L, "cat_hiburan", bca.id, "Top up game"),
                Demo(3, JenisTransaksi.PENGELUARAN, 29_000L, "cat_jajan", gopay.id, "Kopi kenangan"),
                Demo(2, JenisTransaksi.PENGELUARAN, 74_000L, "cat_makanan", bca.id, "Pizza berdua"),
                Demo(1, JenisTransaksi.PENGELUARAN, 21_000L, "cat_transport", gopay.id, "Ojek online"),
                Demo(0, JenisTransaksi.PENGELUARAN, 33_000L, "cat_makanan", tunai.id, "Sarapan bubur")
            )

            val all = incomes + expenses
            // Hitung delta saldo per dompet dari transaksi yang persis sama → dijamin sinkron
            val delta = mutableMapOf<String, Long>()
            all.forEach { d ->
                val sign = if (d.j == JenisTransaksi.PEMASUKAN) 1 else -1
                delta[d.w] = (delta[d.w] ?: 0L) + sign * d.amt
            }
            // Pastikan tidak ada dompet minus: kalau minus, naikkan saldo awal dompetnya dulu
            wallets.forEach { w ->
                val newSaldo = (w.saldo + (delta[w.id] ?: 0L))
                if (newSaldo < 0) {
                    // beri "modal awal" agar hasil akhirnya positif wajar
                    repository.updateWallet(w.copy(saldo = w.saldo - newSaldo + 150_000L))
                }
            }
            val refreshed = repository.getAllWallets().first()

            all.forEach { d ->
                repository.insertTransaction(
                    Transaksi(
                        id = UUID.randomUUID().toString(),
                        jenis = d.j,
                        jumlah = d.amt,
                        kategoriId = d.cat,
                        akunId = d.w,
                        tanggal = now - d.d * day - (d.amt % 7) * 60 * 60 * 1000L,
                        catatan = d.note,
                        sumberInput = SumberInput.MANUAL,
                        dibuatPada = now
                    )
                )
            }
            refreshed.forEach { w ->
                val dw = delta[w.id] ?: 0L
                if (dw != 0L) repository.updateWallet(w.copy(saldo = w.saldo + dw))
            }

            android.widget.Toast.makeText(
                context,
                "${all.size} transaksi contoh ditambahkan — saldo dompet ikut tersinkron",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    // Model gratis kadang membungkus JSON dengan teks/markdown — ekstrak objek JSON-nya saja
    private fun extractJson(raw: String): String {
        val cleaned = raw.replace("```json", "").replace("```", "").trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        return if (start in 0 until end) cleaned.substring(start, end + 1) else cleaned
    }

    // AI Chatbot Functions
    fun sendChatMessage(text: String) {
        if (text.isBlank()) return

        viewModelScope.launch {
            // 1. Insert user message
            val userMsg = PesanChat(
                id = UUID.randomUUID().toString(),
                pengirim = PengirimChat.PENGGUNA,
                isiTeks = text,
                waktu = System.currentTimeMillis()
            )
            repository.insertChatMessage(userMsg)

            // 2. Show typing indicator
            isTyping = true

            try {
                // 3. Compile local financial stats for Claude prompt context (strictly preserved offline)
                val balance = totalBalance.value
                val daily = dailyAllowanceState.value
                val monthlyBudget = budgets.value.sumOf { it.batasBulanan }.let { if (it > 0) it else 3600000L }
                val monthlySpent = transactions.value
                    .filter { it.jenis == JenisTransaksi.PENGELUARAN }
                    .sumOf { it.jumlah }
                val savingsRatio = if (balance > 0) ((balance.toDouble() / (balance + monthlySpent)) * 100).toInt() else 0

                val expenseGroup = transactions.value
                    .filter { it.jenis == JenisTransaksi.PENGELUARAN }
                    .groupBy { it.kategoriId }
                val topCategoryId = expenseGroup.maxByOrNull { group -> group.value.sumOf { it.jumlah } }?.key
                val topCategoryName = categories.value.find { it.id == topCategoryId }?.nama ?: "Tidak ada"
                val anomaliesText = spendingAnomalies.value.joinToString("; ").ifEmpty { "Tidak ada" }

                // Daftar dompet real-time — dipakai AI untuk menebak dompet yang disebut user
                val walletListNow = repository.getAllWallets().first()
                val walletContext = walletListNow.joinToString("\n") {
                    "                    - id \"${it.id}\" = ${it.nama} (saldo Rp ${it.saldo})"
                }

                val financialStatsContext = """
                    [Konteks Keuangan Pengguna Real-time (Hanya untuk referensi analisis Anda):
                    - Saldo Total: Rp $balance
                    - Sisa Jatah Hari Ini: Rp ${daily.remaining} (Batas harian: Rp ${daily.limit})
                    - Anggaran Bulanan: Rp $monthlyBudget (Sudah terpakai: Rp $monthlySpent)
                    - Rasio Menabung: $savingsRatio%
                    - Kategori Pengeluaran Terbesar: $topCategoryName
                    - Deteksi Anomali Pengeluaran: $anomaliesText
                    Daftar Dompet Pengguna:
$walletContext]
                """.trimIndent()

                // 4. System prompt for AI
                val systemPrompt = """
                    Kamu adalah asisten keuangan pribadi cerdas bernama Cuan.AI. Tugasmu adalah menganalisis kalimat aktif terbaru dari pengguna tentang keuangan mereka (baik mencatat transaksi, bertanya anggaran, atau meminta saran) dan merespons dengan JSON terstruktur.

                    PENTING: Hanya satu kalimat aktif terbaru yang dikirimkan kepadamu. Kamu tidak menerima seluruh riwayat transaksi untuk menjaga privasi.

                    Format respons harus berupa JSON murni tanpa format markdown blocks (```json) dengan struktur berikut:
                    {
                      "intent": "CATAT_TRANSAKSI" | "TANYA_DATA" | "LAINNYA",
                      "jenis": "PEMASUKAN" | "PENGELUARAN" | null,
                      "jumlah": angka | null,
                      "kategoriId": "cat_makanan" | "cat_transport" | "cat_jajan" | "cat_hiburan" | "cat_tagihan" | "cat_belanja" | "cat_kesehatan" | "cat_pemasukan" | null,
                      "catatan": string | null,
                      "akunId": string | null,
                      "replyText": string
                    }

                    Aturan Kategori:
                    - Makanan -> gunakan id "cat_makanan" (makan siang, warteg, cafe, resto, beli makan, lapar, dll)
                    - Transportasi -> gunakan id "cat_transport" (gojek, grab, bensin, krl, busway, taksi, ojek, parkir, dll)
                    - Jajan -> gunakan id "cat_jajan" (kopi, boba, cemilan, roti, es krim, snack, starbucks, dll)
                    - Hiburan -> gunakan id "cat_hiburan" (netflix, bioskop, game, steam, spotify, nonton, liburan, dll)
                    - Tagihan -> gunakan id "cat_tagihan" (listrik, air, wifi, kos, kontrakan, pulsa, kuota, langganan, dll)
                    - Belanja -> gunakan id "cat_belanja" (baju, sepatu, shopee, tokopedia, skincare, dll)
                    - Kesehatan -> gunakan id "cat_kesehatan" (obat, dokter, vitamin, apotek, dll)
                    - Pemasukan -> gunakan id "cat_pemasukan" (gaji, gajian, bonus, cashback, transfer, kiriman, cuan, investasi, dll)

                    Aturan Dompet (akunId):
                    - Daftar dompet pengguna beserta id-nya ada di bagian konteks keuangan.
                    - Jika pengguna MENYEBUT dompet/metode bayar (misal "pakai gopay", "bayar tunai", "dari bca"), set "akunId" ke id dompet yang cocok dari daftar.
                    - Jika tidak disebut, set "akunId": null — pengguna akan memilih sendiri di kartu konfirmasi.

                    Aturan Parsing:
                    1. Jika pengguna mencatat pengeluaran/pemasukan (misal: "abis makan siang 25rb di warteg pakai gopay"), set:
                       - "intent": "CATAT_TRANSAKSI"
                       - "jenis": "PENGELUARAN"
                       - "jumlah": 25000
                       - "kategoriId": "cat_makanan"
                       - "catatan": "Warteg"
                       - "akunId": "wallet_gopay"
                       - "replyText": "Saya mendeteksi transaksi Makanan sebesar Rp 25.000."
                    2. Jika pengguna mengajukan pertanyaan data lokal (misal: "sisa jatah hari ini berapa?", "bensin habis berapa bulan ini?"), set:
                       - "intent": "TANYA_DATA"
                       - "replyText": "Mengambil data..."
                    3. Jika berupa obrolan umum atau saran:
                       - "intent": "LAINNYA"
                       - "replyText": <jawaban naturalmu langsung untuk membalas pengguna>
                """.trimIndent()

                val systemPromptWithContext = "$systemPrompt\n\n$financialStatsContext"

                val jsonResponse = callAi(systemPromptWithContext, text)

                val cleanedJson = extractJson(jsonResponse)

                val gson = Gson()
                val parsed = gson.fromJson(cleanedJson, ParsedChatResponse::class.java)

                when (parsed.intent) {
                    "CATAT_TRANSAKSI" -> {
                        // Validasi akunId dari AI — hanya terima id dompet yang beneran ada
                        val validAkunId = parsed.akunId?.takeIf { id -> walletListNow.any { it.id == id } }
                        val assistantMsg = PesanChat(
                            id = UUID.randomUUID().toString(),
                            pengirim = PengirimChat.ASISTEN,
                            isiTeks = parsed.replyText,
                            waktu = System.currentTimeMillis(),
                            statusKonfirmasi = StatusKonfirmasi.PENDING,
                            pendingJumlah = parsed.jumlah,
                            pendingJenis = if (parsed.jenis == "PEMASUKAN") JenisTransaksi.PEMASUKAN else JenisTransaksi.PENGELUARAN,
                            pendingKategoriId = parsed.kategoriId,
                            pendingCatatan = parsed.catatan,
                            pendingAkunId = validAkunId
                        )
                        repository.insertChatMessage(assistantMsg)
                    }
                    "TANYA_DATA" -> {
                        val reply = queryLocalData(text)
                        val assistantMsg = PesanChat(
                            id = UUID.randomUUID().toString(),
                            pengirim = PengirimChat.ASISTEN,
                            isiTeks = reply,
                            waktu = System.currentTimeMillis(),
                            statusKonfirmasi = StatusKonfirmasi.NONE
                        )
                        repository.insertChatMessage(assistantMsg)
                    }
                    else -> {
                        val assistantMsg = PesanChat(
                            id = UUID.randomUUID().toString(),
                            pengirim = PengirimChat.ASISTEN,
                            isiTeks = parsed.replyText,
                            waktu = System.currentTimeMillis(),
                            statusKonfirmasi = StatusKonfirmasi.NONE
                        )
                        repository.insertChatMessage(assistantMsg)
                    }
                }
            } catch (e: Exception) {
                val detail = e.message?.take(120) ?: "tidak diketahui"
                val fallbackText = "Asisten AI sedang tidak bisa dihubungi (semua model sibuk atau koneksi bermasalah). " +
                    "Detail: $detail. Kamu tetap bisa mencatat lewat tombol Catat di halaman Beranda."
                val assistantMsg = PesanChat(
                    id = UUID.randomUUID().toString(),
                    pengirim = PengirimChat.ASISTEN,
                    isiTeks = fallbackText,
                    waktu = System.currentTimeMillis(),
                    statusKonfirmasi = StatusKonfirmasi.NONE
                )
                repository.insertChatMessage(assistantMsg)
            } finally {
                isTyping = false
            }
        }
    }

    fun parseReceiptText(ocrText: String) {
        if (ocrText.isBlank()) return

        viewModelScope.launch {
            // 1. Insert user message showing image scan
            val userMsg = PesanChat(
                id = UUID.randomUUID().toString(),
                pengirim = PengirimChat.PENGGUNA,
                isiTeks = "[Foto Struk Berhasil Dipindai. Menganalisis...]",
                waktu = System.currentTimeMillis()
            )
            repository.insertChatMessage(userMsg)

            // 2. Show typing indicator
            isTyping = true

            try {
                // 3. System prompt for Claude to parse OCR receipt
                val systemPrompt = """
                    Kamu adalah asisten keuangan pribadi cerdas bernama Cuan.AI. Tugasmu adalah menganalisis teks hasil OCR dari struk belanja yang dikirimkan oleh pengguna, mengekstrak total jumlah transaksi, menebak kategori belanja, dan mengembalikan respons JSON terstruktur.

                    Format respons harus berupa JSON murni tanpa format markdown blocks (```json) dengan struktur berikut:
                    {
                      "intent": "CATAT_TRANSAKSI",
                      "jenis": "PENGELUARAN",
                      "jumlah": angka_total_belanja,
                      "kategoriId": "cat_makanan" | "cat_transport" | "cat_jajan" | "cat_hiburan" | "cat_tagihan" | null,
                      "catatan": string_nama_toko_atau_keterangan,
                      "replyText": string
                    }

                    Aturan Kategori:
                    - Jika berisi belanja makanan/makan siang/restoran/supermarket bahan makanan -> gunakan "cat_makanan"
                    - Jika berisi bensin/tol/gojek/grab -> gunakan "cat_transport"
                    - Jika berisi kopi/snack/cemilan/boba -> gunakan "cat_jajan"
                    - Jika berisi bioskop/game/rekreasi -> gunakan "cat_hiburan"
                    - Jika berisi listrik/air/langganan -> gunakan "cat_tagihan"
                    - Jika tidak yakin -> gunakan "cat_makanan"
                """.trimIndent()

                val jsonResponse = callAi(systemPrompt, ocrText)

                val cleanedJson = extractJson(jsonResponse)

                val gson = Gson()
                val parsed = gson.fromJson(cleanedJson, ParsedChatResponse::class.java)

                val assistantMsg = PesanChat(
                    id = UUID.randomUUID().toString(),
                    pengirim = PengirimChat.ASISTEN,
                    isiTeks = parsed.replyText.ifEmpty { "Saya mendeteksi transaksi dari struk sebesar Rp ${formatCurrency(parsed.jumlah ?: 0L)}." },
                    waktu = System.currentTimeMillis(),
                    statusKonfirmasi = StatusKonfirmasi.PENDING,
                    pendingJumlah = parsed.jumlah,
                    pendingJenis = JenisTransaksi.PENGELUARAN,
                    pendingKategoriId = parsed.kategoriId ?: "cat_makanan",
                    pendingCatatan = parsed.catatan ?: "Struk Belanja"
                )
                repository.insertChatMessage(assistantMsg)
            } catch (e: Exception) {
                val fallbackText = "Gagal memproses struk belanja secara otomatis. Kamu bisa mencatatnya lewat tombol Catat di halaman Beranda."
                val assistantMsg = PesanChat(
                    id = UUID.randomUUID().toString(),
                    pengirim = PengirimChat.ASISTEN,
                    isiTeks = fallbackText,
                    waktu = System.currentTimeMillis(),
                    statusKonfirmasi = StatusKonfirmasi.NONE
                )
                repository.insertChatMessage(assistantMsg)
            } finally {
                isTyping = false
            }
        }
    }

    fun confirmPendingTransaction(msg: PesanChat, akunId: String?) {
        viewModelScope.launch {
            val amount = msg.pendingJumlah ?: 0L
            val jenis = msg.pendingJenis ?: JenisTransaksi.PENGELUARAN
            val kategoriId = msg.pendingKategoriId
            val catatan = msg.pendingCatatan

            // Validasi dompet & saldo SEBELUM menyimpan — data harus selalu sinkron
            val walletList = repository.getAllWallets().first()
            val wallet = walletList.find { it.id == akunId } ?: walletList.firstOrNull()
            if (wallet == null) {
                repository.insertChatMessage(
                    PesanChat(
                        id = UUID.randomUUID().toString(),
                        pengirim = PengirimChat.ASISTEN,
                        isiTeks = "Tidak ada dompet yang tersedia. Tambahkan dompet dulu di menu Lainnya.",
                        waktu = System.currentTimeMillis()
                    )
                )
                return@launch
            }
            if (jenis == JenisTransaksi.PENGELUARAN && wallet.saldo < amount) {
                repository.insertChatMessage(
                    PesanChat(
                        id = UUID.randomUUID().toString(),
                        pengirim = PengirimChat.ASISTEN,
                        isiTeks = "Saldo ${wallet.nama} tidak cukup (Rp ${formatCurrency(wallet.saldo)}) untuk pengeluaran ${formatCurrency(amount)}. Pilih dompet lain di kartu konfirmasi.",
                        waktu = System.currentTimeMillis()
                    )
                )
                return@launch
            }

            // 1. Insert to real transactions — WAJIB bawa akunId biar nyambung ke dompet
            val transactionId = UUID.randomUUID().toString()
            val transaction = Transaksi(
                id = transactionId,
                jenis = jenis,
                jumlah = amount,
                kategoriId = kategoriId,
                akunId = wallet.id,
                tanggal = System.currentTimeMillis(),
                catatan = catatan,
                sumberInput = SumberInput.CHAT_TEKS,
                dibuatPada = System.currentTimeMillis()
            )
            repository.insertTransaction(transaction)
            adjustWalletOnTransaction(amount, jenis, wallet.id)

            // 2. Update chat bubble status to CONFIRMED
            val updatedMsg = msg.copy(
                statusKonfirmasi = StatusKonfirmasi.CONFIRMED,
                pendingAkunId = wallet.id,
                transaksiTerkaitId = transactionId
            )
            repository.updateChatMessage(updatedMsg)

            // 3. Balasan menyebut dompet + sisa saldonya — bukti data sinkron
            val saldoBaru = if (jenis == JenisTransaksi.PEMASUKAN) wallet.saldo + amount else wallet.saldo - amount
            val replyText = if (jenis == JenisTransaksi.PEMASUKAN) {
                "Pemasukan ${formatCurrency(amount)} masuk ke ${wallet.nama}. Saldo ${wallet.nama} sekarang ${formatCurrency(saldoBaru)}."
            } else {
                "Tercatat! ${formatCurrency(amount)} dipotong dari ${wallet.nama}. Saldo ${wallet.nama} sekarang ${formatCurrency(saldoBaru)}. Sisa jatah harian: ${formatCurrency(dailyAllowanceState.value.remaining)}."
            }
            repository.insertChatMessage(
                PesanChat(
                    id = UUID.randomUUID().toString(),
                    pengirim = PengirimChat.ASISTEN,
                    isiTeks = replyText,
                    waktu = System.currentTimeMillis()
                )
            )
            checkBudgetAlerts()
        }
    }

    fun rejectPendingTransaction(msg: PesanChat) {
        viewModelScope.launch {
            val updatedMsg = msg.copy(statusKonfirmasi = StatusKonfirmasi.REJECTED)
            repository.updateChatMessage(updatedMsg)

            val replyText = "Transaksi dibatalkan."
            repository.insertChatMessage(
                PesanChat(
                    id = UUID.randomUUID().toString(),
                    pengirim = PengirimChat.ASISTEN,
                    isiTeks = replyText,
                    waktu = System.currentTimeMillis()
                )
            )
        }
    }

    fun editPendingTransaction(msg: PesanChat, newAmount: Long, newKategoriId: String?, newCatatan: String?, akunId: String?) {
        viewModelScope.launch {
            val jenis = msg.pendingJenis ?: JenisTransaksi.PENGELUARAN

            // Validasi dompet & saldo — sama ketatnya dengan konfirmasi biasa
            val walletList = repository.getAllWallets().first()
            val wallet = walletList.find { it.id == akunId } ?: walletList.firstOrNull() ?: return@launch
            if (jenis == JenisTransaksi.PENGELUARAN && wallet.saldo < newAmount) {
                repository.insertChatMessage(
                    PesanChat(
                        id = UUID.randomUUID().toString(),
                        pengirim = PengirimChat.ASISTEN,
                        isiTeks = "Saldo ${wallet.nama} tidak cukup (Rp ${formatCurrency(wallet.saldo)}) untuk pengeluaran ${formatCurrency(newAmount)}. Pilih dompet lain.",
                        waktu = System.currentTimeMillis()
                    )
                )
                return@launch
            }

            // 1. Insert to real transactions
            val transactionId = UUID.randomUUID().toString()
            val transaction = Transaksi(
                id = transactionId,
                jenis = jenis,
                jumlah = newAmount,
                kategoriId = newKategoriId,
                akunId = wallet.id,
                tanggal = System.currentTimeMillis(),
                catatan = newCatatan,
                sumberInput = SumberInput.CHAT_TEKS,
                dibuatPada = System.currentTimeMillis()
            )
            repository.insertTransaction(transaction)
            adjustWalletOnTransaction(newAmount, jenis, wallet.id)

            // 2. Update chat bubble status to CONFIRMED
            val updatedMsg = msg.copy(
                statusKonfirmasi = StatusKonfirmasi.CONFIRMED,
                pendingJumlah = newAmount,
                pendingKategoriId = newKategoriId,
                pendingCatatan = newCatatan,
                pendingAkunId = wallet.id,
                transaksiTerkaitId = transactionId
            )
            repository.updateChatMessage(updatedMsg)

            // 3. Balasan menyebut dompet + sisa saldo
            val saldoBaru = if (jenis == JenisTransaksi.PEMASUKAN) wallet.saldo + newAmount else wallet.saldo - newAmount
            val replyText = "Transaksi diperbarui & disimpan! ${formatCurrency(newAmount)} ${if (jenis == JenisTransaksi.PEMASUKAN) "masuk ke" else "dipotong dari"} ${wallet.nama}. Saldo ${wallet.nama} sekarang ${formatCurrency(saldoBaru)}."
            repository.insertChatMessage(
                PesanChat(
                    id = UUID.randomUUID().toString(),
                    pengirim = PengirimChat.ASISTEN,
                    isiTeks = replyText,
                    waktu = System.currentTimeMillis()
                )
            )
            checkBudgetAlerts()
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
        }
    }

    private suspend fun checkBudgetAlerts() {
        val txList = repository.getAllTransactions().first()
        val budgetList = repository.getAllBudgets().first()

        val calendar = Calendar.getInstance()
        val todayYear = calendar.get(Calendar.YEAR)
        val todayMonth = calendar.get(Calendar.MONTH)
        val todayDay = calendar.get(Calendar.DAY_OF_MONTH)

        var spentToday = 0L
        var spentThisMonth = 0L
        for (tx in txList) {
            if (tx.jenis == JenisTransaksi.PENGELUARAN) {
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.tanggal }
                if (txCal.get(Calendar.YEAR) == todayYear && txCal.get(Calendar.MONTH) == todayMonth) {
                    spentThisMonth += tx.jumlah
                    if (txCal.get(Calendar.DAY_OF_MONTH) == todayDay) {
                        spentToday += tx.jumlah
                    }
                }
            }
        }

        val totalMonthlyBudget = if (budgetList.isNotEmpty()) {
            budgetList.sumOf { it.batasBulanan }
        } else {
            3600000L
        }

        val totalDaysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val remainingDays = totalDaysInMonth - todayDay + 1

        val spentBeforeToday = spentThisMonth - spentToday
        val remainingMonthlyBudget = totalMonthlyBudget - spentBeforeToday
        val dynamicDailyLimit = if (remainingDays > 0) {
            (remainingMonthlyBudget / remainingDays).coerceAtLeast(30000L)
        } else {
            120000L
        }

        // Daily alert check
        val dailyPercent = if (dynamicDailyLimit > 0) spentToday.toFloat() / dynamicDailyLimit else 0f
        if (dailyPercent >= 1.0f) {
            NotificationHelper.showBudgetNotification(
                context,
                "Jatah Harian Habis!",
                "Pengeluaran hari ini (${formatCurrency(spentToday)}) melampaui batas harian (${formatCurrency(dynamicDailyLimit)})."
            )
        } else if (dailyPercent >= 0.8f) {
            NotificationHelper.showBudgetNotification(
                context,
                "Peringatan Jatah Harian!",
                "Pengeluaran hari ini telah terpakai ${(dailyPercent * 100).toInt()}%. Batasi belanjamu ya!"
            )
        }

        // Monthly alert check
        val monthlyPercent = if (totalMonthlyBudget > 0) spentThisMonth.toFloat() / totalMonthlyBudget else 0f
        if (monthlyPercent >= 1.0f) {
            NotificationHelper.showBudgetNotification(
                context,
                "Anggaran Bulanan Habis!",
                "Pengeluaran bulan ini (${formatCurrency(spentThisMonth)}) melewati batas anggaran (${formatCurrency(totalMonthlyBudget)})."
            )
        } else if (monthlyPercent >= 0.8f) {
            NotificationHelper.showBudgetNotification(
                context,
                "Peringatan Anggaran Bulanan!",
                "Pengeluaran bulan ini sudah terpakai ${(monthlyPercent * 100).toInt()}% dari total anggaran."
            )
        }
    }

    private fun queryLocalData(text: String): String {
        val lowercase = text.lowercase()
        return when {
            lowercase.contains("jatah") || lowercase.contains("sisa") -> {
                val daily = dailyAllowanceState.value
                "Sisa jatah harian Anda hari ini adalah ${formatCurrency(daily.remaining)} dari total jatah ${formatCurrency(daily.limit)}."
            }
            lowercase.contains("saldo") || lowercase.contains("uang") -> {
                "Saldo total Anda saat ini adalah ${formatCurrency(totalBalance.value)}."
            }
            lowercase.contains("sehat") || lowercase.contains("skor") -> {
                "Skor kesehatan finansial Anda saat ini adalah ${financialHealthScore.value}/100. Kategori kepatuhan anggaran Anda sangat baik!"
            }
            else -> {
                val totalSpentThisMonth = transactions.value
                    .filter { it.jenis == JenisTransaksi.PENGELUARAN }
                    .sumOf { it.jumlah }
                "Total pengeluaran Anda bulan ini adalah ${formatCurrency(totalSpentThisMonth)}."
            }
        }
    }

    private fun getMonthName(month: Int): String {
        return when (month) {
            0 -> "Jan"
            1 -> "Feb"
            2 -> "Mar"
            3 -> "Apr"
            4 -> "Mei"
            5 -> "Jun"
            6 -> "Jul"
            7 -> "Ags"
            8 -> "Sep"
            9 -> "Okt"
            10 -> "Nov"
            11 -> "Des"
            else -> ""
        }
    }

    private fun formatCurrency(amount: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale("in", "ID"))
        return formatter.format(amount).replace("Rp", "Rp ").replace(",00", "")
    }
}
