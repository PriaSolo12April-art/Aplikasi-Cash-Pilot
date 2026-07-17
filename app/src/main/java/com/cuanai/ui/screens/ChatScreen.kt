package com.cuanai.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuanai.data.local.model.JenisTransaksi
import com.cuanai.data.local.model.Kategori
import com.cuanai.data.local.model.PengirimChat
import com.cuanai.data.local.model.PesanChat
import com.cuanai.data.local.model.StatusKonfirmasi
import com.cuanai.ui.theme.CategoryIcons
import com.cuanai.ui.theme.ClayColors
import com.cuanai.ui.theme.clayCard
import com.cuanai.ui.viewmodel.FinanceViewModel
import com.cuanai.util.ReceiptOcrHelper
import com.cuanai.util.SpeechRecognizerHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: FinanceViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val messages by viewModel.chatMessages.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    var inputText by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }

    // Dialog state
    var showEditDialog by remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<PesanChat?>(null) }
    var showOcrOptions by remember { mutableStateOf(false) }

    // Speech-to-Text State
    var isRecording by remember { mutableStateOf(false) }
    var recognizedTextPreview by remember { mutableStateOf("") }
    var speechHelper by remember { mutableStateOf<SpeechRecognizerHelper?>(null) }
    var isTypingLocal by remember { mutableStateOf(false) }

    // Clean up Speech recognizer when leaving screen
    DisposableEffect(Unit) {
        onDispose {
            speechHelper?.destroy()
        }
    }

    // Audio permission request
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            isRecording = true
            recognizedTextPreview = "Mendengarkan..."
            speechHelper = SpeechRecognizerHelper(
                context = context,
                onReady = { recognizedTextPreview = "Silakan bicara..." },
                onPartialResult = { partial -> recognizedTextPreview = partial },
                onResult = { result ->
                    if (result.isNotBlank()) {
                        viewModel.sendChatMessage(result)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    isRecording = false
                },
                onError = { err ->
                    recognizedTextPreview = "Gagal memproses suara. Coba lagi."
                    isRecording = false
                }
            ).apply { startListening() }
        }
    }

    // Camera image capture launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            coroutineScope.launch {
                isTypingLocal = true
                try {
                    val recognizer = com.google.mlkit.vision.text.TextRecognition.getClient(
                        com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS
                    )
                    val image = com.google.mlkit.vision.common.InputImage.fromBitmap(bitmap, 0)
                    recognizer.process(image)
                        .addOnSuccessListener { visionText ->
                            val rawText = visionText.text
                            if (rawText.isNotBlank()) {
                                viewModel.parseReceiptText(rawText)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else {
                                viewModel.sendChatMessage("Gagal mendeteksi teks dari struk belanja.")
                            }
                            isTypingLocal = false
                        }
                        .addOnFailureListener {
                            viewModel.sendChatMessage("Gagal memproses gambar struk.")
                            isTypingLocal = false
                        }
                } catch (e: Exception) {
                    viewModel.sendChatMessage("Gagal membaca gambar.")
                    isTypingLocal = false
                }
            }
        }
    }

    // Gallery selection launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                isTypingLocal = true
                val rawText = ReceiptOcrHelper.recognizeTextFromUri(context, uri)
                if (rawText.isNotBlank()) {
                    viewModel.parseReceiptText(rawText)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                } else {
                    viewModel.sendChatMessage("Gagal mendeteksi teks dari gambar di galeri.")
                }
                isTypingLocal = false
            }
        }
    }

    // Scroll to bottom when new messages arrive
    LaunchedEffect(messages.size, viewModel.isTyping, isTypingLocal) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    if (showEditDialog && editingMessage != null) {
        EditTransactionDialog(
            message = editingMessage!!,
            categories = categories,
            wallets = wallets,
            onDismiss = {
                showEditDialog = false
                editingMessage = null
            },
            onSave = { amount, categoryId, note, akunId ->
                viewModel.editPendingTransaction(editingMessage!!, amount, categoryId, note, akunId)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showEditDialog = false
                editingMessage = null
            }
        )
    }

    if (showOcrOptions) {
        AlertDialog(
            onDismissRequest = { showOcrOptions = false },
            title = { Text("Pindai Struk Belanja (OCR)") },
            text = { Text("Pilih metode pemindaian foto struk belanja secara lokal (on-device).") },
            confirmButton = {
                Button(
                    onClick = {
                        cameraLauncher.launch()
                        showOcrOptions = false
                    }
                ) {
                    Text("Ambil Foto (Kamera)")
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        galleryLauncher.launch("image/*")
                        showOcrOptions = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text("Pilih dari Galeri")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SmartToy,
                                contentDescription = "Asisten AI",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "Asisten Cuan.AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Online · Siap mencatat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Hapus Riwayat Chat") },
                            onClick = {
                                viewModel.clearChatHistory()
                                menuExpanded = false
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Chat history stream
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(8.dp)) }

                    if (messages.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clayCard(
                                            cornerRadius = 20.dp,
                                            backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            highlight = ClayColors.highlight(),
                                            shadowColor = ClayColors.shadow(),
                                            elevation = 6.dp
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.SmartToy,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            "Mulai Mengobrol dengan AI",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            "Cobalah mengetik atau bicara:\n\"beli kopi 25rb hari ini\"\n\"makan siang 35rb di warteg\"\n\"gajian 5 juta barusan\"\n\nAtau ketuk ikon kamera untuk memindai struk belanja secara otomatis!",
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            categories = categories,
                            wallets = wallets,
                            onConfirm = { akunId ->
                                viewModel.confirmPendingTransaction(msg, akunId)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onReject = {
                                viewModel.rejectPendingTransaction(msg)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onEdit = {
                                editingMessage = msg
                                showEditDialog = true
                            }
                        )
                    }

                    // Typing indicator: tiga titik berdenyut bergantian
                    if (viewModel.isTyping || isTypingLocal) {
                        item {
                            val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "TypingDots")
                            val phase by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 3f,
                                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                    animation = androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearEasing)
                                ),
                                label = "TypingPhase"
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    repeat(3) { i ->
                                        val isActive = phase.toInt() % 3 == i
                                        Box(
                                            modifier = Modifier
                                                .size(if (isActive) 8.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    MaterialTheme.colorScheme.primary.copy(
                                                        alpha = if (isActive) 1f else 0.35f
                                                    )
                                                )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isTypingLocal) "Mengekstrak teks struk..." else "Menganalisis...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }

                // Chip saran cepat — sekali ketuk langsung terkirim
                if (messages.isEmpty() && !viewModel.isTyping) {
                    androidx.compose.foundation.lazy.LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val suggestions = listOf(
                            "beli kopi 25rb",
                            "makan siang 35rb",
                            "gajian 5 juta",
                            "isi bensin 50rb",
                            "bayar wifi 300rb"
                        )
                        items(suggestions.size) { i ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                    .clickable { viewModel.sendChatMessage(suggestions[i]) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = suggestions[i],
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Bottom Type Input bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Camera OCR trigger button using custom Canvas camera drawing
                        IconButton(
                            onClick = { showOcrOptions = true },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            CameraIconPainter(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Tanya / catat apa aja...") },
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Send
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (inputText.isNotBlank() && !viewModel.isTyping) {
                                        viewModel.sendChatMessage(inputText)
                                        inputText = ""
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp)),
                            trailingIcon = {
                                IconButton(
                                    onClick = { recordAudioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO) }
                                ) {
                                    MicIconPainter(color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (inputText.isNotBlank() && !viewModel.isTyping) {
                                    viewModel.sendChatMessage(inputText)
                                    inputText = ""
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (inputText.isNotBlank() && !viewModel.isTyping) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Kirim",
                                tint = if (inputText.isNotBlank() && !viewModel.isTyping) Color.White
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            // Speech overlay UI
            AnimatedVisibility(
                visible = isRecording,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable(enabled = false) {}, // block interactions below
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .padding(24.dp)
                            .clayCard(
                                cornerRadius = 28.dp,
                                backgroundColor = MaterialTheme.colorScheme.surface,
                                highlight = ClayColors.highlight(),
                                shadowColor = ClayColors.shadow(),
                                elevation = 16.dp
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Pulsing microphone bubble
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MicIconPainter(color = Color.White)
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = recognizedTextPreview,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = {
                                    speechHelper?.stopListening()
                                    isRecording = false
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Text("Batal")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatBubble(
    message: PesanChat,
    categories: List<Kategori>,
    wallets: List<com.cuanai.data.local.model.Dompet>,
    onConfirm: (String?) -> Unit,
    onReject: () -> Unit,
    onEdit: () -> Unit
) {
    val isUser = message.pengirim == PengirimChat.PENGGUNA
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val bgShape = if (isUser) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    }
    val bgColor = if (isUser) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = if (isUser) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val timeFormat = SimpleDateFormat("HH:mm", Locale("in", "ID"))

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(0.88f),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom
        ) {
            // Avatar asisten di sisi kiri bubble AI
            if (!isUser) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SmartToy,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Column(
                modifier = Modifier
                    .clip(bgShape)
                    .background(bgColor)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Text content
                Text(
                    text = message.isiTeks,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Timestamp
                Text(
                    text = timeFormat.format(Date(message.waktu)),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = textColor.copy(alpha = 0.5f),
                    modifier = Modifier.align(Alignment.End)
                )

                // Render structured confirmation card inline if status is PENDING
                if (message.statusKonfirmasi == StatusKonfirmasi.PENDING) {
                    val catName = categories.find { it.id == message.pendingKategoriId }?.nama ?: "Lainnya"
                    val pendingAmount = message.pendingJumlah ?: 0L
                    val isExpense = message.pendingJenis != JenisTransaksi.PEMASUKAN

                    // Dompet default: yang disebut user (via AI) → kalau tidak, dompet pertama yang saldonya cukup
                    var selectedAkunId by remember(message.id) {
                        mutableStateOf(
                            message.pendingAkunId
                                ?: wallets.firstOrNull { !isExpense || it.saldo >= pendingAmount }?.id
                        )
                    }
                    val selectedWallet = wallets.find { it.id == selectedAkunId }
                    val canConfirm = selectedWallet != null &&
                        (!isExpense || selectedWallet.saldo >= pendingAmount)

                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clayCard(
                                cornerRadius = 18.dp,
                                backgroundColor = MaterialTheme.colorScheme.surface,
                                highlight = ClayColors.highlight(),
                                shadowColor = ClayColors.shadow(),
                                elevation = 6.dp
                            )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Konfirmasi Transaksi",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Rp ${formatNum(pendingAmount)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Kategori: $catName (${if (isExpense) "Pengeluaran" else "Pemasukan"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            message.pendingCatatan?.let { note ->
                                Text(
                                    text = "Catatan: $note",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            // Pilih dompet — saldo tampil, yang tidak cukup otomatis mati
                            Text(
                                text = if (isExpense) "Potong dari dompet:" else "Masuk ke dompet:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                wallets.forEach { wallet ->
                                    val cukup = !isExpense || wallet.saldo >= pendingAmount
                                    FilterChip(
                                        selected = selectedAkunId == wallet.id,
                                        onClick = { if (cukup) selectedAkunId = wallet.id },
                                        enabled = cukup,
                                        leadingIcon = {
                                            Icon(
                                                imageVector = CategoryIcons.resolve(wallet.ikonEmoji),
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = "${wallet.nama} — Rp ${formatNum(wallet.saldo)}" +
                                                    if (!cukup) " (tidak cukup)" else "",
                                                fontSize = 11.sp
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onReject,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Batal", fontSize = 12.sp)
                                }
                                Button(
                                    onClick = onEdit,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit", fontSize = 12.sp)
                                }
                                Button(
                                    onClick = { onConfirm(selectedAkunId) },
                                    enabled = canConfirm,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1.2f)
                                ) {
                                    Text(if (canConfirm) "Konfirmasi" else "Saldo Kurang", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionDialog(
    message: PesanChat,
    categories: List<Kategori>,
    wallets: List<com.cuanai.data.local.model.Dompet>,
    onDismiss: () -> Unit,
    onSave: (Long, String?, String?, String?) -> Unit
) {
    var amountStr by remember { mutableStateOf(message.pendingJumlah?.toString() ?: "") }
    var selectedCategory by remember { mutableStateOf(categories.find { it.id == message.pendingKategoriId }) }
    var note by remember { mutableStateOf(message.pendingCatatan ?: "") }
    val isExpense = message.pendingJenis != JenisTransaksi.PEMASUKAN
    var selectedAkunId by remember {
        mutableStateOf(message.pendingAkunId ?: wallets.firstOrNull()?.id)
    }

    val filteredCategories = categories.filter { it.jenis == message.pendingJenis }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Transaksi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { newValue ->
                        if (newValue.all { it.isDigit() }) {
                            amountStr = newValue
                        }
                    },
                    label = { Text("Jumlah (Rp)") },
                    visualTransformation = ThousandSeparatorTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )

                // Kategori — chip inline (lebih andal daripada dropdown)
                Text("Kategori", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filteredCategories.size) { i ->
                        val category = filteredCategories[i]
                        FilterChip(
                            selected = selectedCategory?.id == category.id,
                            onClick = { selectedCategory = category },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryIcons.resolve(category.ikon),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = { Text(category.nama, fontSize = 11.sp) }
                        )
                    }
                }

                // Dompet — saldo tampil, yang tidak cukup dinonaktifkan
                Text(
                    text = if (isExpense) "Potong dari dompet" else "Masuk ke dompet",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val editAmount = amountStr.toLongOrNull() ?: 0L
                    wallets.forEach { wallet ->
                        val cukup = !isExpense || wallet.saldo >= editAmount
                        FilterChip(
                            selected = selectedAkunId == wallet.id,
                            onClick = { if (cukup) selectedAkunId = wallet.id },
                            enabled = cukup,
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryIcons.resolve(wallet.ikonEmoji),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "${wallet.nama} — Rp ${formatNum(wallet.saldo)}" +
                                        if (!cukup) " (tidak cukup)" else "",
                                    fontSize = 11.sp
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val editAmount = amountStr.toLongOrNull() ?: 0L
            val selectedWalletOk = wallets.find { it.id == selectedAkunId }
                ?.let { !isExpense || it.saldo >= editAmount } ?: false
            Button(
                onClick = {
                    if (editAmount > 0L) {
                        onSave(editAmount, selectedCategory?.id, note.trim().ifEmpty { null }, selectedAkunId)
                    }
                },
                enabled = editAmount > 0L && selectedCategory != null && selectedWalletOk
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text("Batal")
            }
        }
    )
}

// Custom Camera Icon drawing
@Composable
fun CameraIconPainter(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.15f, h * 0.3f),
            size = Size(w * 0.7f, h * 0.5f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f, w * 0.05f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.35f, h * 0.18f),
            size = Size(w * 0.3f, h * 0.12f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.02f, w * 0.02f)
        )
        drawCircle(
            color = color,
            radius = w * 0.13f,
            center = Offset(w * 0.5f, h * 0.55f),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

private fun formatNum(amount: Long): String {
    return java.text.NumberFormat.getNumberInstance(java.util.Locale("in", "ID")).format(amount)
}
