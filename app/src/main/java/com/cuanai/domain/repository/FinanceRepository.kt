package com.cuanai.domain.repository

import com.cuanai.data.local.model.Anggaran
import com.cuanai.data.local.model.Kategori
import com.cuanai.data.local.model.Transaksi
import kotlinx.coroutines.flow.Flow

interface FinanceRepository {
    fun getAllTransactions(): Flow<List<Transaksi>>
    suspend fun getTransactionById(id: String): Transaksi?
    suspend fun insertTransaction(transaksi: Transaksi)
    suspend fun updateTransaction(transaksi: Transaksi)
    suspend fun deleteTransaction(id: String)

    fun getAllCategories(): Flow<List<Kategori>>
    suspend fun getAllCategoriesList(): List<Kategori>
    suspend fun insertCategories(categories: List<Kategori>)
    suspend fun insertCategory(category: Kategori)
    suspend fun updateCategory(category: Kategori)
    suspend fun deleteCategory(id: String)

    fun getAllBudgets(): Flow<List<Anggaran>>
    suspend fun getBudgetForCategory(kategoriId: String, bulan: Int, tahun: Int): Anggaran?
    suspend fun insertBudget(anggaran: Anggaran)
    suspend fun deleteBudget(id: String)

    // Chat History
    fun getAllChatMessages(): Flow<List<com.cuanai.data.local.model.PesanChat>>
    suspend fun insertChatMessage(pesanChat: com.cuanai.data.local.model.PesanChat)
    suspend fun updateChatMessage(pesanChat: com.cuanai.data.local.model.PesanChat)
    suspend fun deleteChatMessage(id: String)
    suspend fun clearChatHistory()

    // Target Nabung
    fun getAllTargets(): Flow<List<com.cuanai.data.local.model.TargetNabung>>
    suspend fun insertTarget(target: com.cuanai.data.local.model.TargetNabung)
    suspend fun updateTarget(target: com.cuanai.data.local.model.TargetNabung)
    suspend fun deleteTarget(id: String)

    // Dompet
    fun getAllWallets(): Flow<List<com.cuanai.data.local.model.Dompet>>
    suspend fun insertWallet(wallet: com.cuanai.data.local.model.Dompet)
    suspend fun updateWallet(wallet: com.cuanai.data.local.model.Dompet)
    suspend fun deleteWallet(id: String)

    // Transaksi Berulang
    fun getAllRecurring(): Flow<List<com.cuanai.data.local.model.TransaksiBerulang>>
    suspend fun getActiveRecurring(): List<com.cuanai.data.local.model.TransaksiBerulang>
    suspend fun insertRecurring(item: com.cuanai.data.local.model.TransaksiBerulang)
    suspend fun updateRecurring(item: com.cuanai.data.local.model.TransaksiBerulang)
    suspend fun deleteRecurring(id: String)

    // Utang Piutang
    fun getAllDebts(): Flow<List<com.cuanai.data.local.model.Utang>>
    suspend fun insertDebt(item: com.cuanai.data.local.model.Utang)
    suspend fun updateDebt(item: com.cuanai.data.local.model.Utang)
    suspend fun deleteDebt(id: String)
}


