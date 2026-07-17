package com.cuanai.data.repository

import com.cuanai.data.local.dao.FinanceDao
import com.cuanai.data.local.model.Anggaran
import com.cuanai.data.local.model.Kategori
import com.cuanai.data.local.model.Transaksi
import com.cuanai.domain.repository.FinanceRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FinanceRepositoryImpl @Inject constructor(
    private val financeDao: FinanceDao
) : FinanceRepository {
    override fun getAllTransactions(): Flow<List<Transaksi>> = financeDao.getAllTransactionsFlow()

    override suspend fun getTransactionById(id: String): Transaksi? = financeDao.getTransactionById(id)

    override suspend fun insertTransaction(transaksi: Transaksi) = financeDao.insertTransaction(transaksi)

    override suspend fun updateTransaction(transaksi: Transaksi) = financeDao.updateTransaction(transaksi)

    override suspend fun deleteTransaction(id: String) = financeDao.deleteTransaction(id)

    override fun getAllCategories(): Flow<List<Kategori>> = financeDao.getAllCategoriesFlow()

    override suspend fun getAllCategoriesList(): List<Kategori> = financeDao.getAllCategories()

    override suspend fun insertCategories(categories: List<Kategori>) = financeDao.insertCategories(categories)

    override suspend fun insertCategory(category: Kategori) = financeDao.insertCategory(category)

    override suspend fun updateCategory(category: Kategori) = financeDao.updateCategory(category)

    override suspend fun deleteCategory(id: String) = financeDao.deleteCategory(id)

    override fun getAllBudgets(): Flow<List<Anggaran>> = financeDao.getAllBudgetsFlow()

    override suspend fun getBudgetForCategory(kategoriId: String, bulan: Int, tahun: Int): Anggaran? =
        financeDao.getBudgetForCategory(kategoriId, bulan, tahun)

    override suspend fun insertBudget(anggaran: Anggaran) = financeDao.insertBudget(anggaran)

    override suspend fun deleteBudget(id: String) = financeDao.deleteBudget(id)

    override fun getAllChatMessages(): Flow<List<com.cuanai.data.local.model.PesanChat>> = financeDao.getAllChatMessagesFlow()

    override suspend fun insertChatMessage(pesanChat: com.cuanai.data.local.model.PesanChat) = financeDao.insertChatMessage(pesanChat)

    override suspend fun updateChatMessage(pesanChat: com.cuanai.data.local.model.PesanChat) = financeDao.updateChatMessage(pesanChat)

    override suspend fun deleteChatMessage(id: String) = financeDao.deleteChatMessage(id)

    override suspend fun clearChatHistory() = financeDao.clearChatHistory()

    override fun getAllTargets(): Flow<List<com.cuanai.data.local.model.TargetNabung>> = financeDao.getAllTargetsListFlow()

    override suspend fun insertTarget(target: com.cuanai.data.local.model.TargetNabung) = financeDao.insertTarget(target)

    override suspend fun updateTarget(target: com.cuanai.data.local.model.TargetNabung) = financeDao.updateTarget(target)

    override suspend fun deleteTarget(id: String) = financeDao.deleteTarget(id)

    override fun getAllWallets(): Flow<List<com.cuanai.data.local.model.Dompet>> = financeDao.getAllWalletsFlow()

    override suspend fun insertWallet(wallet: com.cuanai.data.local.model.Dompet) = financeDao.insertWallet(wallet)

    override suspend fun updateWallet(wallet: com.cuanai.data.local.model.Dompet) = financeDao.updateWallet(wallet)

    override suspend fun deleteWallet(id: String) = financeDao.deleteWallet(id)

    override fun getAllRecurring(): Flow<List<com.cuanai.data.local.model.TransaksiBerulang>> = financeDao.getAllRecurringFlow()

    override suspend fun getActiveRecurring(): List<com.cuanai.data.local.model.TransaksiBerulang> = financeDao.getActiveRecurring()

    override suspend fun insertRecurring(item: com.cuanai.data.local.model.TransaksiBerulang) = financeDao.insertRecurring(item)

    override suspend fun updateRecurring(item: com.cuanai.data.local.model.TransaksiBerulang) = financeDao.updateRecurring(item)

    override suspend fun deleteRecurring(id: String) = financeDao.deleteRecurring(id)

    override fun getAllDebts(): Flow<List<com.cuanai.data.local.model.Utang>> = financeDao.getAllDebtsFlow()

    override suspend fun insertDebt(item: com.cuanai.data.local.model.Utang) = financeDao.insertDebt(item)

    override suspend fun updateDebt(item: com.cuanai.data.local.model.Utang) = financeDao.updateDebt(item)

    override suspend fun deleteDebt(id: String) = financeDao.deleteDebt(id)
}


