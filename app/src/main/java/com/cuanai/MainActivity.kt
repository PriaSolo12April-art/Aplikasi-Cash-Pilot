package com.cuanai

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cuanai.ui.navigation.Screen
import com.cuanai.ui.screens.AnalitikScreen
import com.cuanai.ui.screens.ChatScreen
import com.cuanai.ui.screens.HomeScreen
import com.cuanai.ui.screens.LainnyaScreen
import com.cuanai.ui.screens.TargetScreen
import com.cuanai.ui.theme.CuanTheme
import com.cuanai.ui.viewmodel.FinanceViewModel
import com.cuanai.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint

enum class AppState {
    SPLASH,
    ONBOARDING,
    BIOMETRIC_LOCK,
    MAIN_APP
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val viewModel: FinanceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize notification channel for budget warnings
        NotificationHelper.createNotificationChannel(this)

        // Request runtime notification permission on Android 13+ (API 33)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        val prefs = getSharedPreferences("cuan_prefs", MODE_PRIVATE)
        val biometricEnabled = prefs.getBoolean("biometric_enabled", false)

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val darkTheme = when (themeMode) {
                "Mode Terang" -> false
                "Mode Gelap" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            CuanTheme(darkTheme = darkTheme) {
                var appState by remember { mutableStateOf(AppState.SPLASH) }

                LaunchedEffect(Unit) {
                    // 1. Splash delay (2.5 seconds)
                    kotlinx.coroutines.delay(2500)
                    
                    val hasRegistered = prefs.getBoolean("user_registered", false)
                    if (!hasRegistered) {
                        appState = AppState.ONBOARDING
                    } else if (biometricEnabled) {
                        appState = AppState.BIOMETRIC_LOCK
                        showBiometricPrompt {
                            appState = AppState.MAIN_APP
                        }
                    } else {
                        appState = AppState.MAIN_APP
                    }
                }

                when (appState) {
                    AppState.SPLASH -> {
                        // Animasi logo: muncul membesar dengan efek pegas (spring)
                        var splashVisible by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { splashVisible = true }
                        val logoScale by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (splashVisible) 1f else 0.4f,
                            animationSpec = androidx.compose.animation.core.spring(
                                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                stiffness = androidx.compose.animation.core.Spring.StiffnessLow
                            ),
                            label = "SplashLogoScale"
                        )
                        val contentAlpha by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (splashVisible) 1f else 0f,
                            animationSpec = androidx.compose.animation.core.tween(900),
                            label = "SplashAlpha"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(id = R.drawable.logoapp),
                                    contentDescription = "Logo Cash Pilot",
                                    modifier = Modifier
                                        .size(140.dp)
                                        .scale(logoScale)
                                        .clip(RoundedCornerShape(36.dp))
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    text = "Cash Pilot",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = contentAlpha)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Kelola keuanganmu dengan cerdas",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f * contentAlpha)
                                )
                                Spacer(modifier = Modifier.height(32.dp))
                                androidx.compose.material3.CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 3.dp
                                )
                            }
                        }
                    }
                    
                    AppState.ONBOARDING -> {
                        var userName by remember { mutableStateOf("") }
                        var monthlyBudgetStr by remember { mutableStateOf("3000000") }
                        var cashBalanceStr by remember { mutableStateOf("500000") }
                        var bcaBalanceStr by remember { mutableStateOf("2500000") }
                        var gopayBalanceStr by remember { mutableStateOf("200000") }

                        val scrollState = rememberScrollState()

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(24.dp)
                                .verticalScroll(scrollState),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Spacer(modifier = Modifier.height(24.dp))
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = R.drawable.logoapp),
                                contentDescription = "Logo",
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = "Selamat Datang di Cash Pilot",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Yuk, setup profil keuangan pertama Anda untuk mulai mengelola keuangan secara cerdas!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = userName,
                                onValueChange = { userName = it },
                                label = { Text("Nama Anda") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = monthlyBudgetStr,
                                onValueChange = { if (it.all { char -> char.isDigit() }) monthlyBudgetStr = it },
                                label = { Text("Anggaran Bulanan (Rp)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Saldo Dompet Awal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.Start)
                            )

                            OutlinedTextField(
                                value = cashBalanceStr,
                                onValueChange = { if (it.all { char -> char.isDigit() }) cashBalanceStr = it },
                                label = { Text("Saldo Tunai (Rp)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = bcaBalanceStr,
                                onValueChange = { if (it.all { char -> char.isDigit() }) bcaBalanceStr = it },
                                label = { Text("Saldo Rekening BCA (Rp)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = gopayBalanceStr,
                                onValueChange = { if (it.all { char -> char.isDigit() }) gopayBalanceStr = it },
                                label = { Text("Saldo E-Wallet GoPay (Rp)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = {
                                    val budget = monthlyBudgetStr.toLongOrNull() ?: 3000000L
                                    val cash = cashBalanceStr.toLongOrNull() ?: 500000L
                                    val bca = bcaBalanceStr.toLongOrNull() ?: 2500000L
                                    val gopay = gopayBalanceStr.toLongOrNull() ?: 200000L

                                    // Save user settings
                                    prefs.edit()
                                        .putString("user_name", userName.trim())
                                        .putBoolean("user_registered", true)
                                        .apply()

                                    // Update room database balances
                                    viewModel.updateWalletBalance("wallet_tunai", cash)
                                    viewModel.updateWalletBalance("wallet_bca", bca)
                                    viewModel.updateWalletBalance("wallet_gopay", gopay)

                                    // Distribute category budgets
                                    viewModel.setBudgetForCategory("cat_makanan", budget / 4)
                                    viewModel.setBudgetForCategory("cat_transport", budget / 6)
                                    viewModel.setBudgetForCategory("cat_jajan", budget / 8)
                                    viewModel.setBudgetForCategory("cat_hiburan", budget / 10)
                                    viewModel.setBudgetForCategory("cat_tagihan", budget / 5)

                                    appState = AppState.MAIN_APP
                                },
                                enabled = userName.isNotBlank() && monthlyBudgetStr.isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Mulai Kelola Keuangan")
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }

                    AppState.BIOMETRIC_LOCK -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Terkunci",
                                    modifier = Modifier.size(72.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    text = "Aplikasi Terkunci",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Gunakan autentikasi biometrik untuk mengakses data Cash Pilot",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(32.dp))
                                Button(
                                    onClick = {
                                        showBiometricPrompt {
                                            appState = AppState.MAIN_APP
                                        }
                                    }
                                ) {
                                    Text("Buka Kunci")
                                }
                            }
                        }
                    }

                    AppState.MAIN_APP -> {
                        val navController = rememberNavController()
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = navBackStackEntry?.destination?.route

                        val items = listOf(
                            Triple(Screen.Home, Icons.Default.Home, "Home"),
                            Triple(Screen.Analitik, Icons.Default.Info, "Analitik"),
                            Triple(Screen.Target, Icons.Default.Star, "Target"),
                            Triple(Screen.Lainnya, Icons.Default.Menu, "Lainnya")
                        )
                        val showBottomBar = currentRoute in items.map { it.first.route }

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            bottomBar = {
                                if (showBottomBar) {
                                    NavigationBar {
                                        items.forEach { (screen, icon, label) ->
                                            NavigationBarItem(
                                                selected = currentRoute == screen.route,
                                                onClick = {
                                                    if (currentRoute != screen.route) {
                                                        navController.navigate(screen.route) {
                                                            popUpTo(navController.graph.startDestinationId) {
                                                                saveState = true
                                                            }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    }
                                                },
                                                icon = { Icon(imageVector = icon, contentDescription = label) },
                                                label = { Text(text = label) }
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            NavHost(
                                navController = navController,
                                startDestination = Screen.Home.route,
                                modifier = Modifier.padding(innerPadding),
                                enterTransition = {
                                    androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(300)) +
                                        androidx.compose.animation.slideInHorizontally(
                                            initialOffsetX = { it / 4 },
                                            animationSpec = androidx.compose.animation.core.tween(300)
                                        )
                                },
                                exitTransition = {
                                    androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(200))
                                },
                                popEnterTransition = {
                                    androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(300)) +
                                        androidx.compose.animation.slideInHorizontally(
                                            initialOffsetX = { -it / 4 },
                                            animationSpec = androidx.compose.animation.core.tween(300)
                                        )
                                },
                                popExitTransition = {
                                    androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(200)) +
                                        androidx.compose.animation.slideOutHorizontally(
                                            targetOffsetX = { it / 4 },
                                            animationSpec = androidx.compose.animation.core.tween(300)
                                        )
                                }
                            ) {
                                composable(Screen.Home.route) {
                                    HomeScreen(
                                        viewModel = viewModel,
                                        onChatClick = { navController.navigate(Screen.Chat.route) }
                                    )
                                }
                                composable(Screen.Analitik.route) {
                                    AnalitikScreen(viewModel = viewModel)
                                }
                                composable(Screen.Target.route) {
                                    TargetScreen(viewModel = viewModel)
                                }
                                composable(Screen.Lainnya.route) {
                                    LainnyaScreen(viewModel = viewModel)
                                }
                                composable(Screen.Chat.route) {
                                    ChatScreen(
                                        viewModel = viewModel,
                                        onBackClick = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun showBiometricPrompt(onSuccess: () -> Unit) {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    Toast.makeText(applicationContext, "Error Kunci: $errString", Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(applicationContext, "Sidik jari tidak cocok", Toast.LENGTH_SHORT).show()
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Kunci Aplikasi Cash Pilot")
            .setSubtitle("Gunakan sidik jari atau wajah Anda untuk masuk")
            .setNegativeButtonText("Batal")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }
}
