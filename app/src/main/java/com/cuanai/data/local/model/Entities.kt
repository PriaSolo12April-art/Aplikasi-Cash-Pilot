package com.cuanai.data.local.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class JenisTransaksi {
    PEMASUKAN,
    PENGELUARAN
}

enum class SumberInput {
    MANUAL,
    CHAT_TEKS,
    CHAT_SUARA,
    FOTO
}

@Entity(tableName = "transaksi")
data class Transaksi(
    @PrimaryKey val id: String,
    val jenis: JenisTransaksi,
    val jumlah: Long,
    val mataUang: String = "IDR",
    val kategoriId: String?,
    val akunId: String? = null,
    val tanggal: Long, // epoch millis
    val catatan: String?,
    val sumberInput: SumberInput = SumberInput.MANUAL,
    val lampiranFotoUri: String? = null,
    val dibuatPada: Long,
    val transaksiBerulangId: String? = null
)

@Entity(tableName = "kategori")
data class Kategori(
    @PrimaryKey val id: String,
    val nama: String,
    val ikon: String, // name of resource or system icon name
    val jenis: JenisTransaksi,
    val kataKunci: List<String>
)

@Entity(tableName = "anggaran")
data class Anggaran(
    @PrimaryKey val id: String,
    val kategoriId: String,
    val bulan: Int,
    val tahun: Int,
    val batasBulanan: Long
)

class Converters {
    @TypeConverter
    fun fromString(value: String?): List<String> {
        return value?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    @TypeConverter
    fun fromList(list: List<String>?): String {
        return list?.joinToString(",") ?: ""
    }
}

enum class PengirimChat {
    PENGGUNA,
    ASISTEN
}

enum class StatusKonfirmasi {
    NONE,
    PENDING,
    CONFIRMED,
    REJECTED
}

@Entity(tableName = "pesan_chat")
data class PesanChat(
    @PrimaryKey val id: String,
    val pengirim: PengirimChat,
    val isiTeks: String,
    val waktu: Long,
    val statusKonfirmasi: StatusKonfirmasi = StatusKonfirmasi.NONE,
    val pendingJumlah: Long? = null,
    val pendingJenis: JenisTransaksi? = null,
    val pendingKategoriId: String? = null,
    val pendingCatatan: String? = null,
    val pendingAkunId: String? = null,
    val transaksiTerkaitId: String? = null
)

@Entity(tableName = "target_nabung")
data class TargetNabung(
    @PrimaryKey val id: String,
    val nama: String,
    val targetJumlah: Long,
    val terkumpul: Long,
    val dibuatPada: Long
)

@Entity(tableName = "dompet")
data class Dompet(
    @PrimaryKey val id: String,
    val nama: String,
    val saldo: Long,
    val ikonEmoji: String
)

enum class IntervalBerulang {
    HARIAN,
    MINGGUAN,
    BULANAN,
    TAHUNAN
}

@Entity(tableName = "transaksi_berulang")
data class TransaksiBerulang(
    @PrimaryKey val id: String,
    val nama: String,
    val jumlah: Long,
    val jenis: JenisTransaksi,
    val kategoriId: String? = null,
    val akunId: String? = null,
    val interval: IntervalBerulang = IntervalBerulang.BULANAN,
    val tanggalJatuhTempoBerikutnya: Long,
    val aktif: Boolean = true,
    val dibuatPada: Long
)

enum class TipeUtang {
    SAYA_BERHUTANG, // utang: aku pinjam ke orang
    MEMBERI_PINJAMAN // piutang: orang pinjam ke aku
}

@Entity(tableName = "utang")
data class Utang(
    @PrimaryKey val id: String,
    val namaKontak: String,
    val jumlah: Long,
    val tipe: TipeUtang,
    val catatan: String? = null,
    val tanggalJatuhTempo: Long? = null,
    val lunas: Boolean = false,
    val tanggalLunas: Long? = null,
    val dibuatPada: Long
)



