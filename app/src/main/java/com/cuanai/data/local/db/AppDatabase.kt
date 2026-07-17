package com.cuanai.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.cuanai.data.local.dao.FinanceDao
import com.cuanai.data.local.model.Anggaran
import com.cuanai.data.local.model.Converters
import com.cuanai.data.local.model.JenisTransaksi
import com.cuanai.data.local.model.Kategori
import com.cuanai.data.local.model.Transaksi
import com.cuanai.data.local.model.PesanChat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Transaksi::class, Kategori::class, Angg'aran::class, PesanChat::class, com.cuanai.data.local.model.TargetNabung::class, com.cuanai.data.local.model.Dompet::class, com.cuanai.data.local.model.TransaksiBerulang::class, com.cuanai.data.local.model.Utang::class], version = 5, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cuan_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    prepopulateDatabase(database.financeDao())
                }
            }
        }

        private suspend fun prepopulateDatabase(dao: FinanceDao) {
            dao.insertCategories(DefaultData.categories)
            dao.insertWallets(DefaultData.wallets)
        }
    }
}
