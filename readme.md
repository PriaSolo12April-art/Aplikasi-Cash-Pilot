# Aplikasi Android Manajemen Keuangan Pribadi Berbasis AI
### Dokumen Blueprint & Proposal Produk — Edisi Lengkap (v5.0)

Asisten keuangan pribadi berbasis **chatbot AI** — cukup ngobrol pakai suara atau teks, semua transaksi otomatis tercatat, dianalisis, dan diberi wawasan cerdas secara real-time. Dibangun native Android dengan bahasa desain **Material Design 3 (Material You)**.

| | |
|---|---|
| **Jenis Dokumen** | Product Blueprint, Proposal, & Spesifikasi Desain |
| **Target Platform** | Android Native (Kotlin, minimum Android 8.0 / API 26, dioptimalkan untuk Android 14+) |
| **Versi Dokumen** | 5.0 (Migrasi dari iOS ke Android + AI Chatbot Assistant sebagai inti produk) |
| **Tanggal** | 15 Juli 2026 |
| **Status** | Draf untuk Ditinjau |

---

## Daftar Isi

1. [Ringkasan Eksekutif](#1-ringkasan-eksekutif)
2. [Latar Belakang & Tujuan Produk](#2-latar-belakang--tujuan-produk)
3. [Ruang Lingkup Proyek](#3-ruang-lingkup-proyek)
4. [Target Pengguna](#4-target-pengguna)
5. [Konsep Inti: Asisten AI Chatbot](#5-konsep-inti-asisten-ai-chatbot)
6. [Filosofi & Sistem Desain: Material You](#6-filosofi--sistem-desain-material-you)
7. [Identitas Visual & Logo Aplikasi](#7-identitas-visual--logo-aplikasi)
8. [Tata Letak Halaman Utama (Home)](#8-tata-letak-halaman-utama-home)
9. [Platform & Tumpukan Teknologi](#9-platform--tumpukan-teknologi-tech-stack)
10. [Arsitektur Sistem](#10-arsitektur-sistem)
11. [Integrasi AI (Gemini API)](#11-integrasi-ai-gemini-api)
12. [Rincian Modul & Fitur Lengkap](#12-rincian-modul--fitur-lengkap)
13. [Model Data & Skema Room Database](#13-model-data--skema-room-database)
14. [Alur Pengguna (User Flow)](#14-alur-pengguna-user-flow)
15. [Spesifikasi Desain per Layar](#15-spesifikasi-desain-per-layar)
16. [Kebutuhan Non-Fungsional](#16-kebutuhan-non-fungsional)
17. [Perizinan Android (Permissions)](#17-perizinan-android-permissions)
18. [Roadmap & Rencana Rilis](#18-roadmap--rencana-rilis)
19. [Analisis Risiko](#19-analisis-risiko)
20. [Indikator Keberhasilan (KPI)](#20-indikator-keberhasilan-kpi)
21. [Lampiran: Matriks Fitur Lengkap](#21-lampiran-matriks-fitur-lengkap)

---

## 1. Ringkasan Eksekutif

Dokumen ini adalah hasil migrasi total dari blueprint iOS sebelumnya menjadi **aplikasi Android native**, dengan perubahan fundamental pada inti produk: bukan lagi form input konvensional, melainkan **asisten AI berbentuk chatbot** yang bisa diajak bicara atau diketik bebas dalam bahasa natural (termasuk Bahasa Indonesia sehari-hari) untuk mencatat transaksi, menjawab pertanyaan keuangan, dan memberi wawasan otomatis. Parsing bahasa alami ditenagai oleh **Gemini API (tier gratis)**, sehingga tidak perlu menanam model AI besar di perangkat. Dokumen ini memuat spesifikasi lengkap: identitas visual, tata letak halaman utama, arsitektur sistem, integrasi AI, hingga matriks fitur yang diperluas agar aplikasi terasa selengkap dan sekaya mungkin.

| Modul Fitur | Jalur Input | Tahap Rilis | Inti Diferensiasi |
|---|---|---|---|
| 14 | 4 (Chat teks · Suara · Manual · Foto struk) | 7 | Asisten AI Chatbot Percakapan |

---

## 2. Latar Belakang & Tujuan Produk

### 2.1 Masalah yang Dijawab

- Pencatatan keuangan manual lewat form terasa merepotkan, sehingga pengguna berhenti mencatat di tengah jalan.
- Aplikasi pencatatan konvensional itu pasif — cuma melaporkan kondisi keuangan setelah masalah terjadi, bukan mencegah sebelum anggaran habis.
- Interaksi lewat form/menu berjenjang terasa kaku dibanding sekadar "ngobrol" seperti ke asisten manusia.
- Minimnya kontrol harian membuat anggaran bulanan sering habis jauh sebelum akhir bulan.
- Pengguna sulit mendapat jawaban cepat atas pertanyaan spontan seperti "berapa sisa jatah belanja saya hari ini?" tanpa buka banyak menu.

### 2.2 Tujuan Produk

- Menjadikan **percakapan** (teks maupun suara) sebagai cara utama mencatat dan bertanya soal keuangan — menghilangkan friksi form.
- Memberi kendali anggaran aktif lewat perhitungan jatah harian dan peringatan bertingkat waktu-nyata.
- Menyajikan wawasan otomatis (anomali, proyeksi, skor kesehatan finansial) lewat jawaban natural dari asisten AI, bukan cuma grafik yang harus ditafsirkan sendiri.
- Menjadikan aplikasi terasa seperti "teman diskusi keuangan pribadi" — bukan sekadar buku catatan digital.
- Menyediakan fitur selengkap mungkin (perencanaan, kolaborasi, analitik, personalisasi) agar aplikasi setara atau melebihi aplikasi finance kelas atas di Play Store.

---

## 3. Ruang Lingkup Proyek

| Termasuk (In-Scope) | Tidak Termasuk (Out-of-Scope) — Fase Ini |
|---|---|
| Aplikasi Android native (ponsel, mode potret) | Versi tablet yang dioptimalkan khusus (multi-window/foldable) |
| Input manual, chat teks AI, suara AI, foto struk (OCR) | Versi iOS/Web (bisa jadi fase lanjutan terpisah) |
| Anggaran per kategori + peringatan harian, widget Home Screen | Integrasi langsung ke rekening bank/e-wallet (Open Banking API) |
| Wawasan: anomali, proyeksi, skor kesehatan finansial, laporan bulanan | Fitur investasi & pelacakan portofolio saham/kripto |
| Target nabung, utang piutang, multi-dompet, multi-mata uang | Marketplace/komunitas sosial di dalam aplikasi |
| Sinkronisasi cloud opsional (Firebase/Google Drive backup) | Versi web dashboard terpisah |
| Asisten AI chatbot berbasis Gemini API | Model AI kustom yang dilatih dari nol |

---

## 4. Target Pengguna

| Persona | Karakteristik | Kebutuhan Utama |
|---|---|---|
| Pekerja/Mahasiswa Aktif | Mobilitas tinggi, waktu terbatas | Catat transaksi secepat ngetik/ngomong ke chatbot |
| Pengatur Anggaran Ketat | Ingin disiplin keuangan, sering kebablasan belanja | Peringatan tegas, jatah harian selalu terlihat di widget |
| Penabung Bertujuan | Menabung untuk tujuan tertentu | Pelacakan target nabung yang jelas dan memotivasi |
| Pengguna yang Malas Mencatat Manual | Sering nyerah pakai app finance karena ribet | Cukup ngobrol natural, AI yang urus kategorisasi & perhitungan |
| Pasangan/Keluarga Pengatur Keuangan Bersama | Mengatur anggaran rumah tangga berdua | Anggaran bersama dengan akses berbagi |

---

## 5. Konsep Inti: Asisten AI Chatbot

Ini adalah **jantung diferensiasi produk**. Alih-alih halaman "Tambah Transaksi" berupa form dengan banyak dropdown, pengguna berinteraksi lewat satu jendela chat yang selalu tersedia (bisa diakses dari halaman Home, tombol mengambang, atau shortcut widget).

### 5.1 Kemampuan Chatbot

| Kemampuan | Contoh Input Pengguna | Respons Asisten |
|---|---|---|
| Catat pengeluaran | "abis makan siang 25rb di warteg" | Mengekstrak nominal, kategori, dan mencatat otomatis, lalu memberi konfirmasi beserta sisa jatah harian |
| Catat pemasukan | "gajian 5 juta hari ini" | Mencatat sebagai pemasukan, memperbarui saldo |
| Tanya saldo/anggaran | "sisa jatah belanja hari ini berapa?" | Menjawab langsung berdasarkan data lokal |
| Tanya analitik | "bulan ini abis berapa buat jajan?" | Merangkum total pengeluaran kategori terkait |
| Koreksi transaksi | "eh yang tadi salah, harusnya 35rb" | Mengoreksi entri transaksi terakhir |
| Rencana & saran | "gimana caranya biar bisa nabung 1 juta bulan ini?" | Memberi saran berbasis pola pengeluaran historis pengguna |
| Ringkasan berkala | "kasih ringkasan minggu ini" | Merangkum pemasukan, pengeluaran, dan status anggaran |

### 5.2 Alur Kerja Teknis Singkat

```
Input Suara (Speech-to-Text Android)  ──┐
Input Teks (keyboard di chat)          ──┼──> Teks mentah
                                          │
                                          v
                        Dikirim ke Gemini API dengan
                        system prompt terstruktur (konteks:
                        kategori yang ada, saldo, tanggal hari ini)
                                          │
                                          v
                     AI mengembalikan JSON terstruktur:
                     { intent, jumlah, kategori, jenis, catatan }
                                          │
                                          v
              Aplikasi memvalidasi & menyimpan ke Room Database
                     (lokal, tidak pernah kirim seluruh histori
                      transaksi ke server — hanya kalimat aktif)
                                          │
                                          v
                Bot membalas dalam bahasa natural + kartu ringkasan
                    transaksi yang bisa diedit manual jika salah
```

### 5.3 Prinsip Privasi & Keandalan

- Hanya **kalimat yang sedang diproses** yang dikirim ke API — bukan seluruh riwayat transaksi pengguna.
- Setiap hasil parsing AI ditampilkan dulu sebagai **kartu konfirmasi yang dapat diedit** sebelum disimpan permanen — mencegah kesalahan AI langsung tersimpan tanpa sepengetahuan pengguna.
- Jika API gagal/tidak ada koneksi internet, aplikasi otomatis menawarkan **mode input manual** sebagai fallback, sehingga pencatatan tidak pernah terblokir total.

---

## 6. Filosofi & Sistem Desain: Material You

### 6.1 Mengapa Material You

**Material You (Material Design 3)** adalah bahasa desain resmi Google sejak Android 12, menekankan personalisasi warna dinamis (mengikuti wallpaper pengguna), bentuk yang lebih organik, dan komponen adaptif di berbagai ukuran layar. Ini pilihan paling native dan "wajar" untuk aplikasi Android, setara peran Liquid Glass di iOS.

### 6.2 Prinsip Penerapan

- **Dynamic Color** — palet warna aplikasi bisa menyesuaikan wallpaper perangkat pengguna (opsional, dengan palet default brand sebagai fallback).
- **Komponen Material 3** — menggunakan `Card`, `NavigationBar`, `FloatingActionButton`, `BottomSheet`, dan `ExtendedFAB` dari Jetpack Compose Material 3.
- **Elevation & Surface Tint** alih-alih efek kaca — kedalaman visual dicapai lewat lapisan warna & bayangan halus, bukan transparansi/refraksi.
- **Kontras & aksesibilitas diutamakan** — mendukung mode gelap penuh, ukuran font dinamis, dan kontras tinggi sesuai pedoman aksesibilitas Android.
- **Target sentuh minimum 48×48dp**, sesuai Material Design Accessibility Guidelines.

### 6.3 Tipografi

| Peran | Font | Alasan |
|---|---|---|
| Judul & label UI | Roboto Flex / Google Sans | Standar sistem Android, mendukung variable font untuk aksesibilitas |
| Angka nominal keuangan | Roboto Mono (tabular figures) | Digit berlebar sama agar kolom angka rapi sejajar, mudah dibaca sekilas |
| Isi chat | Roboto (regular) | Nyaman dibaca untuk teks percakapan panjang |

### 6.4 Palet Warna

| Peran | Warna | Penggunaan |
|---|---|---|
| Aksen utama (brand) | Hijau zamrud (emerald) | Saldo positif, status "Aman", tombol utama, bubble chat AI |
| Peringatan menengah | Amber hangat | Status "Waspada" (80–99% jatah harian) |
| Peringatan keras | Merah karang | Status "Lewat Batas", banner tegas |
| Netral latar | Abu gelap kebiruan (mode gelap) / putih kehangatan (mode terang) | Latar dasar halaman & bubble chat pengguna |
| Emas aksen sekunder | Elemen target nabung & pencapaian | Nuansa "berharga", dipakai tipis, tidak dominan |

### 6.5 Gerakan (Motion) & Umpan Balik Haptik

- Transisi antar layar memakai animasi *shared element* & *fade-through* khas Material Motion.
- **Haptic feedback** dipicu di titik penting: getaran ringan saat transaksi berhasil disimpan lewat chat, getaran tegas saat status anggaran berubah ke "Lewat Batas".
- Bubble chat AI muncul dengan animasi mengetik (*typing indicator*) sebelum jawaban tampil, memperkuat kesan "ngobrol" bukan cuma form otomatis.

---

## 7. Identitas Visual & Logo Aplikasi

### 7.1 Konsep Logo

Logo dirancang untuk merepresentasikan dua elemen inti: **keuangan** dan **percakapan AI**.

- **Bentuk utama**: siluet dompet atau koin yang digabung dengan bentuk *speech bubble* (gelembung chat) — melambangkan "uang yang diajak bicara".
- **Alternatif konsep**: huruf inisial nama aplikasi dibentuk menyerupai gelombang suara (waveform) yang menyatu dengan simbol mata uang (Rp), melambangkan input suara.
- **Gaya**: flat/minimalis dengan sedikit gradasi warna brand (hijau zamrud ke hijau muda), sesuai gaya ikon adaptif Android (*Adaptive Icon* — terdiri dari foreground + background layer terpisah agar mendukung bentuk ikon bulat/kotak/tetesan air mengikuti launcher masing-masing perangkat).
- **Mode ikon**: mendukung ikon adaptif standar Android (foreground layer bentuk logo, background layer warna solid brand), serta versi *monochrome themed icon* untuk Android 13+ yang otomatis menyesuaikan warna tema sistem pengguna.

### 7.2 Nama Aplikasi (Working Title)

Beberapa opsi nama yang sejalan dengan konsep "asisten keuangan yang bisa diajak bicara" (untuk didiskusikan lebih lanjut, bukan keputusan final):

| Opsi Nama | Kesan yang Dibawa |
|---|---|
| **Cuan.AI** | Kasual, catchy, langsung mengasosiasikan uang & AI |
| **DompetKu AI** | Personal, jelas fungsinya, mudah diingat |
| **TanyaUang** | Menekankan sisi tanya-jawab/percakapan |
| **Jatah.ai** | Menonjolkan fitur unggulan "jatah harian" |

### 7.3 Splash Screen

Menggunakan `SplashScreen API` bawaan Android 12+: logo muncul di tengah dengan latar warna brand, transisi *fade* halus ke halaman Home tanpa jeda kosong/putih.

---

## 8. Tata Letak Halaman Utama (Home)

Halaman Home dirancang dengan **chatbot sebagai elemen sentral**, dikelilingi ringkasan finansial cepat.

### 8.1 Struktur Layout (dari atas ke bawah)

```
┌─────────────────────────────────────────┐
│  [Logo Kecil]   Halo, Bro 👋   [Avatar]  │  ← App bar: sapaan + akses profil
├─────────────────────────────────────────┤
│  ┌───────────────────────────────────┐  │
│  │   KARTU JATAH HARIAN               │  │  ← Kartu utama: lingkaran progres besar
│  │   Rp 120.000 tersisa hari ini       │  │     warna sesuai status (aman/waspada/lewat)
│  │   ▓▓▓▓▓▓▓▓░░░░  65% terpakai        │  │
│  └───────────────────────────────────┘  │
├─────────────────────────────────────────┤
│  Saldo Total      Skor Kesehatan          │  ← Dua kartu ringkas berdampingan
│  Rp 3.240.000       82 / 100              │
├─────────────────────────────────────────┤
│  ⚠ Wawasan Hari Ini                       │  ← Kartu insight kondisional (anomali/
│  "Pengeluaran kategori Jajan naik 40%     │     proyeksi), muncul hanya bila relevan
│   dibanding rata-rata minggu lalu"        │
├─────────────────────────────────────────┤
│  Transaksi Terbaru              [Semua>] │  ← List ringkas 3-5 transaksi terakhir
│  🍔 Makan siang        -Rp25.000          │
│  💰 Gajian          +Rp5.000.000          │
│  🚗 Bensin            -Rp50.000           │
├─────────────────────────────────────────┤
│                                            │
│         [ 💬 Tanya / catat apa aja... ]   │  ← Kotak chat AI persisten, selalu
│                                  🎙️  ➤    │     terlihat di bagian bawah layar
└─────────────────────────────────────────┘
│  🏠 Home   📊 Analitik   🎯 Target  ☰ Lainnya│  ← Bottom navigation bar
└─────────────────────────────────────────┘
```

### 8.2 Penjelasan Elemen Kunci

| Elemen | Fungsi |
|---|---|
| Kartu Jatah Harian | Elemen paling menonjol di layar — jawaban atas pertanyaan "sisa uang belanja saya berapa" tanpa perlu tanya AI sekalipun |
| Kartu Saldo & Skor Kesehatan | Info sekilas kondisi keuangan menyeluruh, bukan cuma harian |
| Kartu Wawasan | Insight otomatis dari AI, tampil kondisional agar tidak mengotori layar saat tidak ada hal penting |
| Kotak Chat Persisten | Selalu bisa diakses dari Home tanpa berpindah halaman — mencerminkan bahwa chat adalah cara utama berinteraksi, bukan fitur tersembunyi |
| Tombol Mikrofon (🎙️) | Tekan-tahan untuk input suara langsung, alternatif dari mengetik |
| Bottom Navigation | 4 tab utama: Home, Analitik (grafik & laporan), Target (nabung/utang), Lainnya (pengaturan, dompet, kategori, ekspor) |

### 8.3 Interaksi Membuka Chat Penuh

Menekan kotak chat di Home akan memperluas menjadi **halaman chat penuh** (mirip aplikasi pesan instan), menampilkan riwayat percakapan dengan asisten, di mana setiap transaksi yang dicatat muncul sebagai *rich card* di dalam alur chat (bukan cuma teks polos) — menampilkan nominal, kategori, ikon, dan tombol edit/hapus langsung di dalam bubble tersebut.

---

## 9. Platform & Tumpukan Teknologi (Tech Stack)

| Lapisan | Teknologi | Keterangan |
|---|---|---|
| Bahasa & UI | Kotlin + Jetpack Compose (Material 3) | UI deklaratif native Android, mendukung Dynamic Color |
| Arsitektur | MVVM + Clean Architecture | Pemisahan UI / domain / data agar mudah diuji & dirawat |
| Basis Data Lokal | Room (SQLite) | Penyimpanan transaksi, kategori, anggaran secara offline |
| AI Percakapan | Gemini API (Flash / Flash-Lite, tier gratis) | Parsing bahasa natural jadi data transaksi terstruktur (JSON) |
| Input Suara | Android `SpeechRecognizer` (on-device) | Ucapan Bahasa Indonesia diubah jadi teks sebelum dikirim ke AI |
| Text-to-Speech (opsional) | Android `TextToSpeech` API | Asisten bisa membacakan jawaban, bukan cuma teks |
| Pemindaian Struk | ML Kit Text Recognition (on-device OCR) | Ekstraksi teks dari foto struk tanpa kirim gambar ke server luar |
| Widget | Jetpack Glance (WidgetKit versi Android) | Widget Home Screen menampilkan jatah harian & saldo |
| Notifikasi | `WorkManager` + Notification API | Reminder harian & peringatan anggaran terjadwal |
| Keamanan Akses | `BiometricPrompt` (sidik jari/wajah) + Android Keystore | Kunci aplikasi & penyimpanan kunci enkripsi |
| Grafik & Visual | Vico atau MPAndroidChart | Grafik kategori, tren, dan heatmap kalender |
| Sinkronisasi Cloud (opsional) | Firebase Firestore / Google Drive Backup API | Sinkronisasi multi-perangkat & cadangan data |
| Ekspor & Berbagi | Android `Intent.ACTION_SEND` + PdfDocument API | Ekspor laporan ke PDF/CSV lewat share sheet native |
| Dependency Injection | Hilt | Standar DI resmi untuk proyek Android modern |
| Jaringan (API call) | Retrofit + OkHttp | Komunikasi dengan Gemini API |

> Seluruh pemrosesan OCR & suara berjalan on-device (ML Kit, SpeechRecognizer) — hanya teks hasil parsing yang dikirim ke Gemini API, sehingga jejak data ke server luar diminimalkan.

---

## 10. Arsitektur Sistem

### 10.1 Lapisan Arsitektur (Clean Architecture)

```
Presentation            Domain                   Data                    Room DB / Gemini API
(Compose UI       -->   (Use Case /        -->    (Repository)     -->   (lokal + panggilan AI
 + ViewModel)             Business Logic)                                 terbatas & terkontrol)
```

### 10.2 Modul Aplikasi

```
App Utama (Android)  ──┬── Modul Chat & AI (percakapan, parsing, konteks)
                        ├── Modul Transaksi & Anggaran (core logic keuangan)
                        ├── Modul Wawasan (anomali, proyeksi, skor kesehatan)
                        ├── Widget Extension (Jetpack Glance)
                        └── Modul Sinkronisasi (opsional, Firebase/Drive)
```

### 10.3 Alur Empat Jalur Input Menuju Satu Model Data

```
Chat Teks / Suara / Manual / Foto Struk  -->  Parser & Normalizer (AI atau OCR)
   -->  Kartu Konfirmasi (dapat diedit)  -->  Repository (Room)
   -->  Budget Engine & Insight Engine   -->  UI: Home, Analitik, Widget, Notifikasi
```

---

## 11. Integrasi AI (Gemini API)

### 11.1 Desain System Prompt

Setiap panggilan ke Gemini API disertai *system prompt* yang berisi konteks minimal namun cukup, contoh kerangkanya:

```
Kamu adalah asisten keuangan. Ekstrak informasi transaksi dari kalimat pengguna
dalam Bahasa Indonesia (termasuk bahasa gaul/singkatan umum). Kategori yang
tersedia: [daftar kategori milik pengguna]. Tanggal hari ini: [tanggal].
Balas HANYA dalam format JSON: 
{ "intent": "catat_transaksi" | "tanya_data" | "lainnya",
  "jenis": "pemasukan" | "pengeluaran",
  "jumlah": angka,
  "kategori": string,
  "catatan": string }
```

### 11.2 Model yang Digunakan

- **Model utama**: Gemini Flash-Lite — cukup untuk tugas ekstraksi/klasifikasi teks pendek, kuota harian gratis paling longgar.
- **Model cadangan**: Gemini Flash — dipakai untuk permintaan yang lebih kompleks (misal ringkasan naratif, saran keuangan personal) yang butuh sedikit lebih banyak "penalaran".
- Semua panggilan API memakai **exponential backoff** untuk menangani limit rate (429) secara halus tanpa gagal total di sisi pengguna.

### 11.3 Penanganan Offline & Kegagalan API

| Situasi | Penanganan |
|---|---|
| Tidak ada koneksi internet | Tampilkan mode input manual sebagai fallback, transaksi tetap tersimpan lokal |
| API melebihi kuota harian gratis | Notifikasi halus ke pengguna + fallback ke parser sederhana berbasis kata kunci lokal untuk pola transaksi umum |
| Respons AI tidak valid/ambigu | Bot bertanya balik untuk klarifikasi, bukan menebak & menyimpan data yang salah |

---

## 12. Rincian Modul & Fitur Lengkap

### 12.1 Modul Inti

| Modul | Fitur |
|---|---|
| Percakapan AI | Chat teks · Input suara · Konfirmasi/edit sebelum simpan · Riwayat chat tersimpan |
| Input Alternatif | Input manual (form) · Foto/OCR struk |
| Anggaran | Target per kategori · Jatah harian otomatis · Peringatan bertingkat waktu-nyata |
| Dashboard | Saldo, grafik kategori, ringkasan harian/mingguan/bulanan |
| Wawasan | Deteksi anomali · Proyeksi jebol anggaran · Laporan bulanan · Heatmap kalender pengeluaran |
| Perencanaan | Target nabung · Transaksi berulang (langganan, tagihan) · Multi-dompet · Utang piutang |

### 12.2 Modul Lanjutan

| Modul | Fitur | Deskripsi Singkat |
|---|---|---|
| **Widget Home Screen** | Widget kecil/sedang/besar | Menampilkan sisa jatah harian & saldo tanpa membuka aplikasi |
| **Skor Kesehatan Finansial** | Skor 0–100 | Komposit dari rasio tabungan, kepatuhan anggaran, dan tren pengeluaran |
| **Asisten Saran Keuangan** | Rekomendasi personal | AI memberi saran berdasarkan pola historis, misal cara mencapai target nabung |
| **Notifikasi & Reminder** | Peringatan anggaran, tagihan jatuh tempo | Terjadwal via WorkManager, bisa dijawab langsung dari notifikasi |
| **Multi-Mata Uang** | Dukungan mata uang asing | Berguna untuk pencatatan saat bepergian ke luar negeri |
| **Ekspor Laporan** | Ekspor ke PDF/CSV | Laporan bulanan siap dibagikan atau disimpan |
| **Sinkronisasi Cloud (opsional)** | Backup ke Google Drive/Firebase | Data tersinkron aman ke perangkat lain, tetap opsional & terenkripsi |
| **Anggaran Bersama** | Berbagi anggaran dengan pasangan/keluarga | Undang anggota untuk melihat/mencatat ke anggaran bersama |
| **Kategori Kustom** | Buat kategori & ikon sendiri | Personalisasi penuh, AI otomatis belajar kategori baru dari koreksi pengguna |
| **Mode Gelap Penuh** | Dark theme Material You | Nyaman dipakai malam hari, hemat baterai di layar AMOLED |
| **Pencarian Transaksi** | Cari transaksi lewat chat atau kolom pencarian | "cari semua transaksi bensin bulan lalu" |
| **Kunci Aplikasi** | Biometrik (sidik jari/wajah) | Keamanan data finansial sensitif |
| **Analitik Perbandingan** | Bandingkan bulan ini vs bulan lalu | Grafik tren per kategori |
| **Mode Hemat/Tantangan** | Tantangan hemat mingguan | Gamifikasi ringan agar pengguna termotivasi menabung |

### 12.3 Prioritas Fitur (MoSCoW)

| Fitur | Prioritas |
|---|---|
| Chat AI (teks) + parsing transaksi + konfirmasi | Wajib (Must) |
| Input manual sebagai fallback | Wajib (Must) |
| Anggaran per kategori + jatah harian + peringatan bertingkat | Wajib (Must) |
| Dashboard Home + grafik kategori | Wajib (Must) |
| Widget Home Screen | Wajib (Must) |
| Input suara ke chat | Penting (Should) |
| Foto/OCR struk | Penting (Should) |
| Deteksi anomali · Proyeksi jebol anggaran | Penting (Should) |
| Skor Kesehatan Finansial | Penting (Should) |
| Asisten saran keuangan personal | Penting (Should) |
| Target nabung · Transaksi berulang · Multi-dompet · Utang piutang | Diinginkan (Could) |
| Sinkronisasi cloud & anggaran bersama | Diinginkan (Could) |
| Multi-mata uang · Ekspor PDF | Diinginkan (Could) |
| Mode Tantangan/Gamifikasi | Fase Berikutnya (Won't, fase ini) |

### 12.4 Contoh User Story

| Fitur | User Story |
|---|---|
| Chat AI | Sebagai pengguna, saya ingin mencatat pengeluaran cukup dengan mengetik kalimat singkat, tanpa buka form dan pilih dropdown satu-satu. |
| Input Suara | Sebagai pengguna yang sedang menyetir, saya ingin mencatat pengeluaran hanya dengan bicara ke asisten, tanpa menyentuh layar. |
| Widget | Sebagai pengguna, saya ingin melihat sisa jatah belanja hari ini langsung dari Home Screen HP. |
| Skor Kesehatan Finansial | Sebagai pengguna, saya ingin tahu dalam satu angka sederhana seberapa sehat kondisi keuangan saya bulan ini. |
| Asisten Saran | Sebagai pengguna, saya ingin bertanya "gimana caranya biar bisa nabung lebih banyak" dan dapat saran konkret berdasarkan kebiasaan belanja saya sendiri. |
| Anggaran Bersama | Sebagai pasangan yang mengatur keuangan rumah tangga berdua, saya ingin pasangan saya bisa melihat dan mencatat ke anggaran yang sama. |

---

## 13. Model Data & Skema Room Database

```kotlin
@Entity(tableName = "transaksi")
data class Transaksi(
    @PrimaryKey val id: String,
    val jenis: JenisTransaksi,        // PEMASUKAN, PENGELUARAN
    val jumlah: Long,
    val mataUang: String,             // kode ISO, default "IDR"
    val kategoriId: String?,
    val akunId: String?,
    val tanggal: Long,                // epoch millis
    val catatan: String?,
    val sumberInput: SumberInput,     // MANUAL, CHAT_TEKS, CHAT_SUARA, FOTO
    val lampiranFotoUri: String?,
    val dibuatPada: Long,
    val transaksiBerulangId: String?
)

@Entity(tableName = "kategori")
data class Kategori(
    @PrimaryKey val id: String,
    val nama: String,
    val ikon: String,                 // nama resource ikon
    val jenis: JenisTransaksi,
    val kataKunci: List<String>       // membantu AI mengenali kategori dari teks
)

@Entity(tableName = "akun")
data class Akun(
    @PrimaryKey val id: String,
    val nama: String,                 // "Tunai", "BCA", "GoPay", dst.
    val jenis: JenisAkun,
    val saldoAwal: Long
)

@Entity(tableName = "anggaran")
data class Anggaran(
    @PrimaryKey val id: String,
    val kategoriId: String,
    val bulan: Int,
    val tahun: Int,
    val batasBulanan: Long
)

@Entity(tableName = "target_nabung")
data class TargetNabung(
    @PrimaryKey val id: String,
    val nama: String,
    val targetJumlah: Long,
    val terkumpul: Long,
    val tenggat: Long
)

@Entity(tableName = "utang_piutang")
data class UtangPiutang(
    @PrimaryKey val id: String,
    val jenis: JenisUtang,
    val pihak: String,
    val jumlah: Long,
    val status: StatusUtang,
    val jatuhTempo: Long
)

@Entity(tableName = "pesan_chat")
data class PesanChat(
    @PrimaryKey val id: String,
    val pengirim: PengirimChat,       // PENGGUNA, ASISTEN
    val isiTeks: String,
    val transaksiTerkaitId: String?,  // jika pesan ini menghasilkan sebuah transaksi
    val waktu: Long
)

@Entity(tableName = "skor_kesehatan_finansial")
data class SkorKesehatanFinansial(
    @PrimaryKey val id: String,
    val bulan: Int,
    val tahun: Int,
    val skor: Int,                    // 0–100
    val rasioTabungan: Double,
    val kepatuhanAnggaran: Double
)
```

### 13.1 Relasi Antar Model

| Model | Relasi |
|---|---|
| Transaksi → Kategori | Banyak-ke-satu |
| Transaksi → Akun | Banyak-ke-satu (opsional) |
| Anggaran → Kategori | Satu-ke-satu per periode bulan/tahun |
| PesanChat → Transaksi | Satu-ke-satu (opsional), menghubungkan bubble chat ke data transaksi nyata |

### 13.2 Sinkronisasi Cloud (Opsional)

Saat pengguna mengaktifkan backup, data disinkronkan ke **Firebase Firestore** (per akun Google) atau diekspor terenkripsi ke **Google Drive App Folder**. Konflik antar-perangkat diselesaikan dengan strategi *last-writer-wins* berbasis timestamp `dibuatPada`.

---

## 14. Alur Pengguna (User Flow)

### 14.1 Tambah Transaksi — Chat Teks

```
Ketik di kotak chat "beli kopi 20rb" → Kirim ke Gemini API dengan konteks kategori
   → AI balas JSON terstruktur → Kartu konfirmasi muncul di chat (dapat diedit)
   → Pengguna konfirmasi/edit → Simpan ke Room → Bot balas ringkasan + sisa jatah harian
```

### 14.2 Tambah Transaksi — Suara

```
Tekan-tahan tombol mikrofon → SpeechRecognizer menangkap ucapan → Teks muncul di kotak chat
   → Proses sama seperti chat teks (parsing AI → konfirmasi → simpan)
```

### 14.3 Tambah Transaksi — Foto Struk

```
Buka kamera dari chat (ikon kamera) → Ambil foto struk → ML Kit ekstrak teks
   → Teks hasil OCR dikirim ke AI untuk diparsing → Kartu konfirmasi (dapat diedit) → Simpan
```

### 14.4 Bertanya soal Keuangan

```
Ketik "sisa jatah hari ini berapa?" → AI mendeteksi intent "tanya_data"
   → Aplikasi mengambil data lokal (bukan mengirim seluruh histori ke API)
   → AI menyusun jawaban natural dari ringkasan data tersebut → Ditampilkan di chat
```

### 14.5 Anggaran & Peringatan Waktu-Nyata

```
Setiap transaksi baru tersimpan → Budget Engine hitung ulang jatah harian
   → Jika melewati ambang (80%/100%) → Notifikasi terjadwal + update widget
   → Status warna berubah di Kartu Jatah Harian pada Home
```

---

## 15. Spesifikasi Desain per Layar

Setiap halaman dijabarkan lengkap: tata letak visual, penjelasan tiap elemen, dan **apa yang terjadi ketika elemen tersebut diklik/ditekan** — supaya blueprint ini bisa langsung jadi acuan wireframe tanpa ambigu.

### 15.1 Halaman Home
Lihat detail lengkap di [Bagian 8](#8-tata-letak-halaman-utama-home).

---

### 15.2 Halaman Chat Penuh (Asisten AI)

```
┌─────────────────────────────────────────┐
│  ←   🤖 Asisten Keuangan        ⋮        │  ← Back, judul, menu (hapus riwayat, dll)
├─────────────────────────────────────────┤
│                                            │
│         ┌───────────────────────┐         │
│         │ "abis makan siang     │         │  ← Bubble kanan: pesan pengguna
│         │  25rb di warteg"      │         │
│         └───────────────────────┘         │
│                                            │
│  ┌─────────────────────────────┐          │
│  │ 🍔  Makan Siang               │          │  ← Bubble kiri: KARTU transaksi
│  │     -Rp 25.000                │          │     (bukan teks biasa) dari AI
│  │     Warteg · Hari ini 12:03   │          │
│  │     [ ✏️ Edit ]  [ 🗑️ Hapus ] │          │
│  └─────────────────────────────┘          │
│  💬 "Oke, tercatat! Sisa jatah hari ini    │  ← Bubble kiri: balasan teks AI
│      Rp 95.000. Masih aman kok 👍"         │
│                                            │
│         ⋯ asisten sedang mengetik          │  ← Typing indicator (saat proses)
├─────────────────────────────────────────┤
│  📷   [ Ketik pesan... ]         🎙️  ➤   │  ← Kolom input: kamera, teks, mic, kirim
└─────────────────────────────────────────┘
```

**Interaksi saat diklik:**

| Elemen | Aksi Saat Diklik |
|---|---|
| Tombol ← (Back) | Kembali ke halaman Home, riwayat chat tetap tersimpan |
| Menu ⋮ | Buka opsi: "Hapus Riwayat Chat", "Ekspor Percakapan", "Laporkan Respons Salah" |
| Kartu transaksi di bubble | Tap sekali → buka detail transaksi (tanggal, kategori, akun) dalam bottom sheet; tap **✏️ Edit** → form edit muncul sebagai overlay; tap **🗑️ Hapus** → dialog konfirmasi, lalu transaksi dihapus dari Room dan kartu di chat berubah jadi status "Dihapus" |
| Ikon 📷 kamera | Membuka kamera langsung untuk foto struk → hasil OCR otomatis dikirim ke AI sebagai pesan |
| Ikon 🎙️ mic | Tekan-tahan → merekam suara; lepas → otomatis dikonversi ke teks & terkirim; geser ke atas → batalkan rekaman |
| Tombol ➤ Kirim | Mengirim teks yang diketik ke Gemini API, muncul bubble kanan + typing indicator |
| Tap-tahan bubble manapun | Muncul menu cepat: "Salin Teks", "Hapus Pesan Ini" |

---

### 15.3 Halaman Analitik

```
┌─────────────────────────────────────────┐
│  Analitik              [Bulan Ini ▾]      │  ← Judul + dropdown filter periode
├─────────────────────────────────────────┤
│  ┌───────────────────────────────────┐  │
│  │      Skor Kesehatan Finansial       │  │  ← Kartu skor, lingkaran progres besar
│  │            ◔ 82 / 100               │  │
│  │   "Kepatuhan anggaran kamu bagus!"  │  │
│  └───────────────────────────────────┘  │
├─────────────────────────────────────────┤
│  Pengeluaran per Kategori                 │
│   ▇▇▇▇▇▇▇  Makanan      Rp850.000         │  ← Grafik batang horizontal per kategori
│   ▇▇▇▇     Transport    Rp420.000         │
│   ▇▇       Hiburan      Rp180.000         │
├─────────────────────────────────────────┤
│  Tren Harian                              │
│   [ 📈 grafik garis 30 hari terakhir ]    │  ← Line chart tren pengeluaran
├─────────────────────────────────────────┤
│  Heatmap Kalender                         │
│   S  S  R  K  J  S  M                     │
│   ░  ▓  █  ░  ▓  █  ░   ← intensitas       │  ← Kalender warna, tiap kotak = 1 hari
│   ░  ░  ▓  █  ░  ░  ▓                     │
├─────────────────────────────────────────┤
│  ⚠ Pengeluaran "Hiburan" naik 40% dari    │  ← Kartu insight/anomali otomatis
│    rata-rata biasanya                     │
└─────────────────────────────────────────┘
```

**Interaksi saat diklik:**

| Elemen | Aksi Saat Diklik |
|---|---|
| Dropdown [Bulan Ini ▾] | Buka pilihan periode: Harian, Mingguan, Bulanan, Kustom (buka date-range picker) |
| Kartu Skor Kesehatan | Tap → buka halaman detail skor: rincian 3 komponen (rasio tabungan, kepatuhan anggaran, tren) + saran perbaikan dari AI |
| Baris grafik batang kategori | Tap salah satu kategori → filter otomatis ke daftar transaksi kategori tersebut saja |
| Grafik tren harian | Tap-geser sepanjang garis → tooltip menampilkan nominal tanggal tersebut |
| Kotak di heatmap kalender | Tap satu kotak (hari) → buka daftar transaksi hari itu dalam bottom sheet |
| Kartu insight/anomali | Tap → buka penjelasan lebih detail + tombol "Tanya AI soal ini" yang langsung membuka Chat dengan konteks sudah terisi |

---

### 15.4 Halaman Target & Perencanaan

```
┌─────────────────────────────────────────┐
│  Target & Rencana        [ + Tambah ]     │  ← Judul + tombol tambah baru
├─────────────────────────────────────────┤
│  🎯 Target Nabung                         │
│  ┌───────────────────────────────────┐  │
│  │ 📱 Beli HP Baru                     │  │  ← Kartu target, progress bar
│  │ ▓▓▓▓▓▓░░░░  60% · Rp3.000.000/5jt   │  │
│  │ Estimasi tercapai: 2 bulan lagi     │  │
│  └───────────────────────────────────┘  │
├─────────────────────────────────────────┤
│  🔁 Transaksi Berulang                    │
│  Netflix          Rp54.000  /bulan  [⏸]  │  ← List dengan tombol jeda cepat
│  Kos              Rp800.000 /bulan  [⏸]  │
├─────────────────────────────────────────┤
│  🤝 Utang Piutang                         │
│  Pinjam ke Andi   Rp200.000  [Belum Lunas]│  ← Status berwarna (merah/hijau)
│  Jatuh tempo: 20 Juli 2026                │
└─────────────────────────────────────────┘
```

**Interaksi saat diklik:**

| Elemen | Aksi Saat Diklik |
|---|---|
| Tombol [+ Tambah] | Buka bottom sheet pilihan: "Target Nabung Baru", "Transaksi Berulang Baru", "Catat Utang/Piutang Baru" |
| Kartu Target Nabung | Tap → buka halaman detail target: riwayat setoran, tombol "Tambah Setoran", grafik progres dari waktu ke waktu |
| Tombol [⏸] Jeda (transaksi berulang) | Menjeda transaksi otomatis bulan berikutnya, ikon berubah jadi [▶] untuk aktifkan lagi |
| Baris transaksi berulang | Tap → buka form edit (nominal, tanggal, kategori, interval) |
| Kartu Utang Piutang | Tap → buka detail: riwayat cicilan/pembayaran sebagian, tombol "Tandai Lunas" |
| Tombol "Tandai Lunas" | Dialog konfirmasi → status berubah hijau "Lunas", otomatis tercatat sebagai transaksi jika relevan |

---

### 15.5 Halaman Lainnya (Pengaturan & Manajemen)

```
┌─────────────────────────────────────────┐
│  Lainnya                                  │
├─────────────────────────────────────────┤
│  👤  Profil & Akun                    >  │
│  💳  Dompet & Akun (Tunai, BCA, GoPay) >  │
│  🏷️  Kelola Kategori                  >  │
├─────────────────────────────────────────┤
│  🔒  Keamanan (Biometrik & Kunci App)  >  │
│  ☁️  Sinkronisasi Cloud (Nonaktif)     >  │
│  📤  Ekspor Laporan (PDF/CSV)          >  │
├─────────────────────────────────────────┤
│  🎨  Tampilan (Tema & Warna)           >  │
│  🔔  Notifikasi & Pengingat            >  │
│  🌐  Mata Uang Utama                   >  │
├─────────────────────────────────────────┤
│  ℹ️  Tentang Aplikasi & Bantuan         >  │
└─────────────────────────────────────────┘
```

**Interaksi saat diklik:**

| Elemen | Aksi Saat Diklik |
|---|---|
| Profil & Akun | Buka halaman info akun Google (jika login), foto profil, nama tampilan |
| Dompet & Akun | Buka daftar semua dompet/rekening, tombol [+] tambah dompet baru, tap salah satu untuk edit saldo awal/nama |
| Kelola Kategori | Buka daftar kategori dengan ikon; tombol [+] buat kategori baru (pilih ikon, warna, kata kunci bantu AI) |
| Keamanan | Toggle aktifkan kunci biometrik; submenu "Ubah PIN Cadangan" |
| Sinkronisasi Cloud | Tap → dialog penjelasan (apa yang disinkron, ke mana) sebelum toggle diaktifkan — bukan langsung ON |
| Ekspor Laporan | Buka pilihan rentang tanggal → pilih format PDF/CSV → tombol "Bagikan" via share sheet Android |
| Tampilan | Pilih Terang/Gelap/Ikuti Sistem; toggle Dynamic Color on/off |
| Notifikasi & Pengingat | Atur jam reminder harian, toggle peringatan anggaran bertingkat |
| Mata Uang Utama | Pilih dari daftar kode ISO mata uang, mempengaruhi tampilan seluruh nominal |
| Tentang & Bantuan | Versi aplikasi, kebijakan privasi, FAQ, tombol kirim masukan |

---

### 15.6 Widget Home Screen

```
Kecil (2x2)          Sedang (4x2)                 Besar (4x4)
┌───────────┐   ┌─────────────────────┐   ┌─────────────────────┐
│  Jatah     │   │  Jatah Hari Ini      │   │  Jatah Hari Ini      │
│  Hari Ini  │   │  Rp 95.000 tersisa   │   │  Rp 95.000 tersisa   │
│ Rp95.000   │   │  ──────────────      │   │  ▓▓▓▓▓░░░ 60%        │
│  tersisa   │   │  Saldo: Rp3.240.000  │   │  Top kategori:       │
└───────────┘   └─────────────────────┘   │  🍔 Makanan 45%      │
                                            │  [ 💬 Catat cepat ]  │
                                            └─────────────────────┘
```

**Interaksi saat diketuk:**

| Elemen Widget | Aksi Saat Diketuk |
|---|---|
| Widget Kecil/Sedang (area manapun) | Membuka aplikasi langsung ke halaman Home |
| Tombol [💬 Catat cepat] (Widget Besar) | Membuka halaman Chat langsung dengan keyboard aktif, siap ketik tanpa harus lewat Home dulu |
| Nama kategori teratas | Membuka halaman Analitik terfilter kategori tersebut |

---

## 16. Kebutuhan Non-Fungsional

| Aspek | Kebutuhan |
|---|---|
| Performa | Waktu buka aplikasi < 2 detik pada perangkat kelas menengah; respons AI tampil < 3 detik; widget refresh < 1 detik |
| Ketersediaan Offline | Input manual & data lokal berfungsi tanpa internet; fitur chat AI butuh koneksi, dengan fallback manual |
| Keamanan | Kunci biometrik wajib sebelum data ditampilkan; kunci enkripsi di Android Keystore; komunikasi API selalu HTTPS |
| Privasi | Hanya kalimat aktif yang dikirim ke API, bukan seluruh riwayat; kebijakan privasi diinformasikan jelas ke pengguna |
| Kompatibilitas | Minimum Android 8.0 (API 26); Dynamic Color & fitur penuh dioptimalkan untuk Android 12+ |
| Aksesibilitas | Dukungan TalkBack, ukuran font dinamis, kontras warna sesuai Material Accessibility Guidelines |
| Efisiensi Baterai | Panggilan API dibatasi & di-debounce; WorkManager dipakai untuk tugas latar belakang secara efisien |

---

## 17. Perizinan Android (Permissions)

| Izin | Alasan Penggunaan |
|---|---|
| `RECORD_AUDIO` | Menangkap ucapan pengguna untuk input suara ke chat |
| `CAMERA` | Memotret struk belanja untuk fitur pemindaian OCR |
| `READ_MEDIA_IMAGES` | Memilih foto struk yang sudah ada dari galeri |
| `USE_BIOMETRIC` | Mengunci aplikasi dengan sidik jari/wajah |
| `POST_NOTIFICATIONS` | Mengirim peringatan anggaran & reminder harian |
| `INTERNET` | Komunikasi dengan Gemini API |
| Akses Google Drive/Firebase (opsional, atas aktivasi pengguna) | Sinkronisasi/backup data antar-perangkat |

> Semua izin diminta secara kontekstual saat fitur terkait pertama kali dipakai, mengikuti praktik terbaik Android runtime permissions.

---

## 18. Roadmap & Rencana Rilis

| Fase | Estimasi Durasi | Cakupan |
|---|---|---|
| Fase 1 — MVP | 4–5 minggu | Setup proyek, Home dasar, input manual, kategori, anggaran + jatah harian, riwayat |
| Fase 2 — Chat AI Dasar | 3–4 minggu | Integrasi Gemini API, chat teks, parsing transaksi, kartu konfirmasi |
| Fase 3 — Input Cerdas Lanjutan | 3–4 minggu | Input suara, pindai struk OCR, peringatan waktu-nyata |
| Fase 4 — Wawasan & Asisten Saran | 2–3 minggu | Deteksi anomali, proyeksi jebol anggaran, skor kesehatan finansial, saran personal |
| Fase 5 — Kehadiran di Sistem | 2–3 minggu | Widget Home Screen, notifikasi terjadwal |
| Fase 6 — Perencanaan & Personalisasi | 3–4 minggu | Target nabung, utang piutang, multi-dompet, multi-mata uang, kategori kustom |
| Fase 7 — Cloud & Kolaborasi + Rilis | 3–4 minggu | Sinkronisasi cloud, anggaran bersama, ekspor PDF, rilis internal/Play Store |

---

## 19. Analisis Risiko

| Risiko | Dampak | Mitigasi |
|---|---|---|
| Akurasi parsing AI rendah untuk bahasa gaul/singkatan tidak umum | Sedang | Kartu konfirmasi wajib diperiksa sebelum simpan; sistem belajar dari koreksi pengguna via kata kunci kategori |
| Kuota gratis Gemini API berubah/mengetat sewaktu-waktu | Sedang | Pantau kebijakan resmi provider; siapkan fallback ke parser kata kunci lokal atau provider alternatif |
| OCR gagal membaca struk buram/kusut | Sedang | Fallback otomatis ke form manual dengan foto tetap terlampir |
| Ketergantungan koneksi internet untuk fitur chat AI | Sedang | Mode input manual selalu tersedia sebagai fallback penuh |
| Kekhawatiran privasi data keuangan dikirim ke API pihak ketiga | Tinggi | Hanya kirim kalimat aktif (bukan histori penuh); jelaskan kebijakan data secara transparan; sinkronisasi cloud bersifat opt-in eksplisit |
| Fragmentasi perangkat Android (banyak vendor/versi) | Sedang | Uji di beberapa rentang API level & ukuran layar; gunakan komponen Material 3 standar |

---

## 20. Indikator Keberhasilan (KPI)

| Indikator | Target |
|---|---|
| Rasio transaksi tercatat via chat (teks/suara/foto) vs manual | ≥ 60% dalam 2 bulan pemakaian |
| Rata-rata waktu mencatat satu transaksi via chat | ≤ 8 detik |
| Retensi pengguna aktif harian setelah 30 hari | ≥ 45% |
| Persentase pengguna yang memasang widget Home Screen | ≥ 35% |
| Pengguna yang mengaktifkan anggaran per kategori | ≥ 60% dari total pengguna aktif |
| Pengguna yang menggunakan fitur tanya-jawab AI (bukan cuma catat) | ≥ 40% |

---

## 21. Lampiran: Matriks Fitur Lengkap

| Kategori | Daftar Fitur |
|---|---|
| Percakapan AI | Chat teks · Input suara · Text-to-speech (opsional) · Riwayat chat · Kartu konfirmasi dapat diedit |
| Input | Manual · Chat AI · Foto/OCR struk |
| Anggaran | Target per kategori · Jatah harian otomatis · Peringatan bertingkat waktu-nyata |
| Wawasan | Deteksi anomali · Proyeksi jebol anggaran · Skor Kesehatan Finansial · Laporan bulanan · Heatmap kalender · Asisten saran personal |
| Perencanaan | Target nabung · Transaksi berulang · Multi-dompet · Multi-mata uang · Utang piutang |
| Kehadiran Sistem | Widget Home Screen · Notifikasi & reminder terjadwal |
| Kolaborasi & Cloud | Sinkronisasi Firebase/Google Drive (opsional) · Anggaran bersama keluarga |
| Personalisasi | Kategori kustom · AI belajar dari koreksi pengguna · Dynamic Color (Material You) |
| Keamanan | Kunci biometrik · Enkripsi Android Keystore · Ekspor PDF/CSV atas permintaan |
| Desain | Material Design 3 penuh · Logo & ikon adaptif · Splash screen native · Mode gelap |
| Gamifikasi (opsional lanjutan) | Tantangan hemat mingguan/bulanan |

---

*Dokumen v5.0 ini adalah hasil migrasi penuh dari blueprint iOS ke Android, dengan perubahan inti produk dari form konvensional menjadi asisten AI chatbot percakapan (Gemini API), lengkap dengan identitas visual, tata letak halaman Home, dan matriks fitur yang diperluas. Dokumen ini menjadi acuan bersama sebelum masuk tahap wireframe detail dan implementasi teknis.*
