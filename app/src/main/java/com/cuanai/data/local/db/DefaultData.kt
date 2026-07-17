package com.cuanai.data.local.db

import com.cuanai.data.local.model.Dompet
import com.cuanai.data.local.model.JenisTransaksi
import com.cuanai.data.local.model.Kategori

/**
 * Data bawaan aplikasi. Dipakai oleh:
 * 1. AppDatabase callback saat DB pertama kali dibuat
 * 2. FinanceViewModel sebagai self-healing — jika kategori/dompet kosong
 *    (mis. seed awal gagal), data diisi ulang otomatis saat app dibuka.
 */
object DefaultData {

    val categories = listOf(
        Kategori(
            id = "cat_makanan",
            nama = "Makanan",
            ikon = "restaurant",
            jenis = JenisTransaksi.PENGELUARAN,
            kataKunci = listOf("makan", "warteg", "resto", "cafe", "beli makanan", "lapar", "dinner", "lunch")
        ),
        Kategori(
            id = "cat_transport",
            nama = "Transportasi",
            ikon = "car",
            jenis = JenisTransaksi.PENGELUARAN,
            kataKunci = listOf("gojek", "gocar", "grab", "bensin", "krl", "busway", "taksi", "parkir", "ojek")
        ),
        Kategori(
            id = "cat_jajan",
            nama = "Jajan",
            ikon = "cafe",
            jenis = JenisTransaksi.PENGELUARAN,
            kataKunci = listOf("kopi", "boba", "cemilan", "roti", "es krim", "snack", "starbucks")
        ),
        Kategori(
            id = "cat_hiburan",
            nama = "Hiburan",
            ikon = "game",
            jenis = JenisTransaksi.PENGELUARAN,
            kataKunci = listOf("netflix", "bioskop", "game", "steam", "spotify", "nonton", "liburan")
        ),
        Kategori(
            id = "cat_tagihan",
            nama = "Tagihan",
            ikon = "receipt",
            jenis = JenisTransaksi.PENGELUARAN,
            kataKunci = listOf("listrik", "air", "wifi", "kos", "kontrakan", "pulsa", "kuota", "langganan")
        ),
        Kategori(
            id = "cat_belanja",
            nama = "Belanja",
            ikon = "shopping",
            jenis = JenisTransaksi.PENGELUARAN,
            kataKunci = listOf("belanja", "baju", "sepatu", "shopee", "tokopedia", "lazada", "skincare")
        ),
        Kategori(
            id = "cat_kesehatan",
            nama = "Kesehatan",
            ikon = "health",
            jenis = JenisTransaksi.PENGELUARAN,
            kataKunci = listOf("obat", "dokter", "vitamin", "apotek", "rumah sakit", "bpjs")
        ),
        Kategori(
            id = "cat_pemasukan",
            nama = "Pemasukan",
            ikon = "payments",
            jenis = JenisTransaksi.PEMASUKAN,
            kataKunci = listOf("gaji", "gajian", "bonus", "cashback", "transfer", "kiriman", "cuan", "investasi")
        )
    )

    val wallets = listOf(
        Dompet("wallet_tunai", "Tunai", 0L, "cash"),
        Dompet("wallet_bca", "BCA", 0L, "card"),
        Dompet("wallet_gopay", "GoPay", 0L, "ewallet")
    )
}
