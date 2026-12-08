package com.aca.vega.ui.security

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.MessageDigest

object AppLockManager {
    private const val PREFS = "vega_security_prefs"
    private const val KEY_HASH = "pin_sha256"

    private fun hash(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(("vega_salt_" + pin).toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun isPinEnabled(ctx: Context): Boolean =
        !ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HASH, null).isNullOrBlank()

    fun verifyPin(ctx: Context, pin: String): Boolean {
        val saved = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HASH, null) ?: return true
        return saved == hash(pin)
    }

    fun setPin(ctx: Context, pin: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_HASH, hash(pin)).apply()
    }

    fun clearPin(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_HASH).apply()
    }
}

@Composable
fun PinLockScreen(onUnlocked: () -> Unit) {
    val ctx = LocalContext.current
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun pushDigit(d: String) {
        if (entered.length >= 4) return
        errorMsg = null
        val next = entered + d
        entered = next
        if (next.length == 4) {
            if (AppLockManager.verifyPin(ctx, next)) {
                onUnlocked()
            } else {
                errorMsg = "Hatalı PIN, tekrar deneyin"
                entered = ""
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF070A12)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFF7C8CFF), modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(14.dp))
            Text("Vega Kilitli", color = Color(0xFFF2F5FF), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(errorMsg ?: "4 haneli giriş PIN kodunuzu girin", color = if (errorMsg != null) Color(0xFFF87171) else Color(0xFFA6B2CC), fontSize = 13.sp)
            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) Color(0xFF7C8CFF) else Color(0xFF1E2647))
                    )
                }
            }
            Spacer(Modifier.height(34.dp))
            val rows = listOf(listOf("1","2","3"), listOf("4","5","6"), listOf("7","8","9"), listOf("C","0","<"))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        row.forEach { key ->
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF11172A),
                                border = BorderStroke(1.dp, Color(0xFF243054)),
                                modifier = Modifier.size(68.dp).clip(CircleShape).clickable {
                                    when (key) {
                                        "C" -> { entered = ""; errorMsg = null }
                                        "<" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        else -> pushDigit(key)
                                    }
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (key == "<") "⌫" else key,
                                        color = Color(0xFFF2F5FF),
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppPinSettingsCard() {
    val ctx = LocalContext.current
    var enabled by remember { mutableStateOf(AppLockManager.isPinEnabled(ctx)) }
    var showDialog by remember { mutableStateOf(false) }
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Uygulama Giriş Kilidi (PIN)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (enabled) "Aktif — Vega açılışta 4 haneli PIN sorar." else "Kapalı — İsterseniz 4 haneli PIN belirleyin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { pin1 = ""; pin2 = ""; err = null; showDialog = true }) {
                    Text(if (enabled) "PIN Değiştir" else "PIN Oluştur")
                }
                if (enabled) {
                    OutlinedButton(onClick = { AppLockManager.clearPin(ctx); enabled = false }) {
                        Text("Kilidi Kaldır")
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (enabled) "PIN Değiştir" else "4 Haneli PIN Oluştur") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pin1,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin1 = it },
                        label = { Text("Yeni PIN (4 rakam)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    OutlinedTextField(
                        value = pin2,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin2 = it },
                        label = { Text("PIN Tekrar") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    if (err != null) Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pin1.length != 4) err = "PIN tam 4 rakam olmalı."
                    else if (pin1 != pin2) err = "PIN kodları eşleşmiyor."
                    else { AppLockManager.setPin(ctx, pin1); enabled = true; showDialog = false }
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("İptal") } }
        )
    }
}
