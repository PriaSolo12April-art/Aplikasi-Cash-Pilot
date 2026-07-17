package com.cuanai.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.cuanai.data.local.model.Anggaran
import com.cuanai.data.local.model.Kategori
import com.cuanai.data.local.model.Transaksi
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    // Transaksi
    @Query("SELECT * FROM transaksi ORDER BY tanggal DESC")
    fun getAllTransactionsFlow(): Flow<List<Transaksi>>

    @Query("SELECT * FROM transaksi WHERE id = :id")
    suspend fun getTransactionById(id: String): Transaksi?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaksi: Transaksi)

    @Update
    suspend fun updateTransaction(transaksi: Transaksi)

    @Query("DELETE FROM transaksi WHERE id = :id")
    suspend fun deleteTransaction(id: String)

    // Kategori
    @Query("SELECT * FROM kategori")
    fun getAllCategoriesFlow(): Flow<List<Kategori>>

    @Query("SELECT * FROM kategori")
    suspend fun getAllCategories(): List<Kategori>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<Kategori>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Kategori)

    @Update
    suspend fun updateCategory(category: Kategori)

    @Query("DELETE FROM kategori WHERE id = :id")
    suspend fun deleteCategory(id: String)

    // Anggaran
    @Query("SELECT * FROM anggaran")
    fun getAllBudgetsFlow(): Flow<List<Anggaran>>

    @Query("SELECT * FROM anggaran WHERE kategoriId = :kategoriId AND bulan = :bulan AND tahun = :tahun LIMIT 1")
    suspend fun getBudgetForCategory(kategoriId: String, bulan: Int, tahun: Int): Anggaran?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(anggaran: Anggaran)

    @Query("DELETE FROM anggaran WHERE id = :id")
    suspend fun deleteBudget(id: String)

    // Pesan Chat
    @Query("SELECT * FROM pesan_chat ORDER BY waktu ASC")
    fun getAllChatMessagesFlow(): Flow<List<com.cuanai.data.local.model.PesanChat>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(pesanChat: com.cuanai.data.local.model.PesanChat)

    @Update
    suspend fun updateChatMessage(pesanChat: com.cuanai.data.local.model.PesanChat)

    @Query("DELETE FROM pesan_chat WHERE id = :id")
    suspend fun deleteChatMessage(id: String)

    @Query("DELETE FROM pesan_chat")
    suspend fun clearChatHistory()

    // Target Nabung
    @Query("SELECT * FROM target_nabung ORDER BY dibuatPada DESC")
    fun getAllTargetsFlow(): Flow<com.cuanai.data.local.model.TargetNabung>

    @Query("SELECT * FROM target_nabung ORDER BY dibuatPada DESC")
    fun getAllTargetsListFlow(): Flow<List<com.cuanai.data.local.model.TargetNabung>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTarget(target: com.cuanai.data.local.model.TargetNabung)

    @Update
    suspend fun updateTarget(target: com.cuanai.data.local.model.TargetNabung)

    @Query("DELETE FROM target_nabung WHERE id = :id")
    suspend fun deleteTarget(id: String)

    // Dompet
    @Query("SELECT * FROM dompet ORDER BY nama ASC")
    fun getAllWalletsFlow(): Flow<List<com.cuanai.data.local.model.Dompet>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallet(wallet: com.cuanai.data.local.model.Dompet)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallets(wallets: List<com.cuanai.data.local.model.Dompet>)

    @Update
    suspend fun updateWallet(wallet: com.cuanai.data.local.model.Dompet)

    @Query("DELETE FROM dompet WHERE id = :id")
    suspend fun deleteWallet(id: String)

    // Transaksi Berulang
    @Query("SELECT * FROM transaksi_berulang ORDER BY tanggalJatuhTempoBerikutnya ASC")
    fun getAllRecurringFlow(): Flow<List<com.cuanai.data.local.model.TransaksiBerulang>>

    @Query("SELECT * FROM transaksi_berulang WHERE aktif = 1")
    suspend fun getActiveRecurring(): List<com.cuanai.data.local.model.TransaksiBerulang>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurring(item: com.cuanai.data.local.model.TransaksiBerulang)

    @Update
    suspend fun updateRecurring(item: com.cuanai.data.local.model.TransaksiBerulang)

    @Query("DELETE FROM transaksi_berulang WHERE id = :id")
    suspend fun deleteRecurring(id: String)

    // Utang Piutang
    @Query("SELECT * FROM utang ORDER BY lunas ASC, tanggalJatuhTempo ASC")
    fun getAllDebtsFlow(): Flow<List<com.cuanai.data.local.model.Utang>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(item: com.cuanai.data.local.model.Utang)

    @Update
    suspend fun updateDebt(item: com.cuanai.data.local.model.Utang)

    @Query("DELETE FROM utang WHERE id = :id")
    suspend fun deleteDebt(id: String)
}


