package com.example.ui.screens.settings

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.StarryNightBackground
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightMedium
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger

@Composable
fun AppLockScreen(
    babyName: String,
    useBiometric: Boolean,
    hasPinConfigured: Boolean,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val biometricAvailable = remember(context) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            (context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true)
    }

    fun launchSystemBiometric() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            errorMessage = "Biometria indisponível nesta versão do Android. Use seu PIN."
            return
        }
        runCatching {
            val builder = BiometricPrompt.Builder(context)
                .setTitle("Desbloquear Athilla")
                .setSubtitle("Confirme sua identidade para acessar o universo do $babyName")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                builder.setNegativeButton(
                    "Usar PIN",
                    ContextCompat.getMainExecutor(context)
                ) { _, _ -> }
            }

            val prompt = builder.build()
            prompt.authenticate(
                CancellationSignal(),
                ContextCompat.getMainExecutor(context),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onUnlocked()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                            errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        ) {
                            errorMessage = errString?.toString()
                        }
                    }

                    override fun onAuthenticationFailed() {
                        errorMessage = "Biometria não reconhecida. Tente novamente ou digite o PIN."
                    }
                }
            )
        }.onFailure {
            errorMessage = "Não foi possível abrir a biometria do aparelho. Use o PIN."
        }
    }

    LaunchedEffect(useBiometric, biometricAvailable) {
        if (useBiometric && biometricAvailable) {
            launchSystemBiometric()
        }
    }

    StarryNightBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            AthillaPearlCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(NightRoyal, NightMedium)))
                            .border(2.dp, GoldBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Aplicativo protegido",
                            tint = GoldLight,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Text(
                        text = "$babyName • Protegido",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkNavyDark
                    )
                    Text(
                        text = if (hasPinConfigured) {
                            "Digite seu PIN de 4 dígitos ou use a biometria para entrar"
                        } else {
                            "Use a biometria ou senha do aparelho para desbloquear"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyMuted,
                        textAlign = TextAlign.Center
                    )

                    if (hasPinConfigured) {
                        // PIN Dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(4) { index ->
                                val filled = index < enteredPin.length
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(if (filled) NightRoyal else Color.Transparent)
                                        .border(
                                            width = 2.dp,
                                            color = if (filled) GoldRich else InkNavyMuted.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftDanger,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (hasPinConfigured) {
                        val rows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("BIO", "0", "DEL")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    row.forEach { key ->
                                        when (key) {
                                            "BIO" -> {
                                                if (useBiometric && biometricAvailable) {
                                                    PinKeyCircle(
                                                        testTag = "pin_biometric_button",
                                                        onClick = { launchSystemBiometric() }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Fingerprint,
                                                            contentDescription = "Usar biometria",
                                                            tint = NightRoyal,
                                                            modifier = Modifier.size(26.dp)
                                                        )
                                                    }
                                                } else {
                                                    Spacer(Modifier.size(62.dp))
                                                }
                                            }
                                            "DEL" -> {
                                                PinKeyCircle(
                                                    testTag = "pin_backspace_button",
                                                    onClick = {
                                                        if (enteredPin.isNotEmpty()) {
                                                            enteredPin = enteredPin.dropLast(1)
                                                            errorMessage = null
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                        contentDescription = "Apagar dígito",
                                                        tint = InkNavyDark,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            else -> {
                                                PinKeyCircle(
                                                    testTag = "pin_digit_$key",
                                                    onClick = {
                                                        if (enteredPin.length < 4) {
                                                            val next = enteredPin + key
                                                            enteredPin = next
                                                            errorMessage = null
                                                            if (next.length == 4) {
                                                                if (onVerifyPin(next)) {
                                                                    onUnlocked()
                                                                } else {
                                                                    errorMessage = "PIN incorreto. Tente novamente."
                                                                    enteredPin = ""
                                                                }
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Text(
                                                        text = key,
                                                        fontSize = 22.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = InkNavyDark
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (useBiometric && biometricAvailable) {
                        Button(
                            onClick = { launchSystemBiometric() },
                            colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("unlock_biometric_primary_button")
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Desbloquear com biometria", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // Safety fallback if lock enabled without PIN or device biometric
                        OutlinedButton(
                            onClick = onUnlocked,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Continuar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeyCircle(
    testTag: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.85f),
        shadowElevation = 2.dp,
        modifier = Modifier
            .size(62.dp)
            .clip(CircleShape)
            .border(1.dp, GoldBright.copy(alpha = 0.55f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
