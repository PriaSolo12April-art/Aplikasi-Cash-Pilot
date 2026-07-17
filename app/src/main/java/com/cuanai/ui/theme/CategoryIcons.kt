package com.cuanai.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Pemetaan terpusat ikon premium.
 * Kolom `ikon` di DB tetap menyimpan string (emoji legacy atau key baru) —
 * UI merender lewat mapper ini sehingga tidak perlu migrasi database.
 */
object CategoryIcons {

    data class IconChoice(val key: String, val icon: ImageVector, val label: String)

    // Pilihan ikon untuk editor kategori
    val categoryChoices = listOf(
        IconChoice("restaurant", Icons.Filled.Restaurant, "Makanan"),
        IconChoice("cafe", Icons.Filled.LocalCafe, "Kafe & Jajan"),
        IconChoice("car", Icons.Filled.DirectionsCar, "Transportasi"),
        IconChoice("game", Icons.Filled.SportsEsports, "Hiburan"),
        IconChoice("receipt", Icons.Filled.ReceiptLong, "Tagihan"),
        IconChoice("payments", Icons.Filled.Payments, "Pemasukan"),
        IconChoice("shopping", Icons.Filled.ShoppingBag, "Belanja"),
        IconChoice("health", Icons.Filled.LocalHospital, "Kesehatan"),
        IconChoice("education", Icons.Filled.School, "Pendidikan"),
        IconChoice("home", Icons.Filled.Home, "Rumah"),
        IconChoice("fitness", Icons.Filled.FitnessCenter, "Olahraga"),
        IconChoice("travel", Icons.Filled.Flight, "Liburan"),
        IconChoice("fashion", Icons.Filled.Checkroom, "Fashion"),
        IconChoice("pets", Icons.Filled.Pets, "Peliharaan"),
        IconChoice("book", Icons.Filled.MenuBook, "Buku"),
        IconChoice("gift", Icons.Filled.CardGiftcard, "Hadiah"),
        IconChoice("invest", Icons.Filled.TrendingUp, "Investasi"),
        IconChoice("insurance", Icons.Filled.HealthAndSafety, "Asuransi")
    )

    // Pilihan ikon untuk dompet
    val walletChoices = listOf(
        IconChoice("bank", Icons.Filled.AccountBalance, "Bank"),
        IconChoice("cash", Icons.Filled.Payments, "Tunai"),
        IconChoice("card", Icons.Filled.CreditCard, "Kartu"),
        IconChoice("ewallet", Icons.Filled.PhoneAndroid, "E-Wallet"),
        IconChoice("savings", Icons.Filled.Savings, "Tabungan"),
        IconChoice("wallet", Icons.Filled.Wallet, "Dompet"),
        IconChoice("premium", Icons.Filled.WorkspacePremium, "Premium"),
        IconChoice("invest", Icons.Filled.TrendingUp, "Investasi")
    )

    /** Resolve string DB (emoji legacy ATAU key baru) menjadi ikon premium. */
    fun resolve(raw: String?): ImageVector = when (raw?.trim()) {
        // Key baru
        "restaurant" -> Icons.Filled.Restaurant
        "cafe" -> Icons.Filled.LocalCafe
        "car" -> Icons.Filled.DirectionsCar
        "game" -> Icons.Filled.SportsEsports
        "receipt" -> Icons.Filled.ReceiptLong
        "payments" -> Icons.Filled.Payments
        "shopping" -> Icons.Filled.ShoppingBag
        "health" -> Icons.Filled.LocalHospital
        "education" -> Icons.Filled.School
        "home" -> Icons.Filled.Home
        "fitness" -> Icons.Filled.FitnessCenter
        "travel" -> Icons.Filled.Flight
        "fashion" -> Icons.Filled.Checkroom
        "pets" -> Icons.Filled.Pets
        "book" -> Icons.Filled.MenuBook
        "gift" -> Icons.Filled.CardGiftcard
        "invest" -> Icons.Filled.TrendingUp
        "insurance" -> Icons.Filled.HealthAndSafety
        "bank" -> Icons.Filled.AccountBalance
        "cash" -> Icons.Filled.Payments
        "card" -> Icons.Filled.CreditCard
        "ewallet" -> Icons.Filled.PhoneAndroid
        "savings" -> Icons.Filled.Savings
        "wallet" -> Icons.Filled.Wallet
        "premium" -> Icons.Filled.WorkspacePremium
        // Emoji legacy (data lama tetap tampil benar)
        "🍔" -> Icons.Filled.Restaurant
        "☕" -> Icons.Filled.LocalCafe
        "🚗" -> Icons.Filled.DirectionsCar
        "🎮" -> Icons.Filled.SportsEsports
        "🧾" -> Icons.Filled.ReceiptLong
        "💰" -> Icons.Filled.Payments
        "🛍️" -> Icons.Filled.ShoppingBag
        "💊" -> Icons.Filled.LocalHospital
        "📚" -> Icons.Filled.School
        "🏠" -> Icons.Filled.Home
        "💪" -> Icons.Filled.FitnessCenter
        "✈️" -> Icons.Filled.Flight
        "👗" -> Icons.Filled.Checkroom
        "🐱" -> Icons.Filled.Pets
        "🎁" -> Icons.Filled.CardGiftcard
        "📈" -> Icons.Filled.TrendingUp
        "🏦" -> Icons.Filled.AccountBalance
        "💵" -> Icons.Filled.Payments
        "💳" -> Icons.Filled.CreditCard
        "📱" -> Icons.Filled.PhoneAndroid
        "🪙" -> Icons.Filled.Savings
        "🐷" -> Icons.Filled.Savings
        "🧧" -> Icons.Filled.CardGiftcard
        else -> Icons.Filled.Category
    }

    /** Warna aksen premium per kategori (untuk latar ikon & grafik). */
    fun accentColor(kategoriId: String?): Color = when (kategoriId) {
        "cat_makanan" -> Color(0xFFF97316)   // Amber-orange
        "cat_transport" -> Color(0xFF3B82F6) // Royal blue
        "cat_jajan" -> Color(0xFFA855F7)     // Violet
        "cat_hiburan" -> Color(0xFFEC4899)   // Rose
        "cat_tagihan" -> Color(0xFF14B8A6)   // Teal
        "cat_pemasukan" -> Color(0xFF10B981) // Emerald
        else -> Color(0xFF64748B)            // Slate
    }
}
