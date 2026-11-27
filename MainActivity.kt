package com.montana.vpn

import android.content.Intent
import android.net.VpnService
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStreamReader

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MontanaVpnScreen() }
    }
}

private class MontanaTunnel : Tunnel {
    override fun getName(): String = "MontanaVPN"
    override fun onStateChange(newState: Tunnel.State) = Unit
}

@Composable
fun MontanaVpnScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backend = remember { GoBackend(context.applicationContext) }
    val tunnel = remember { MontanaTunnel() }

    var config by remember { mutableStateOf<Config?>(null) }
    var configName by remember { mutableStateOf("Сервер не выбран") }
    var status by remember { mutableStateOf("Отключено") }
    var details by remember {
        mutableStateOf("Импортируйте WireGuard-конфигурацию от доверенного VPN-провайдера.")
    }
    var busy by remember { mutableStateOf(false) }

    fun connectNow() {
        val selected = config ?: return
        busy = true
        details = "Запускаем защищённый туннель…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { backend.setState(tunnel, Tunnel.State.UP, selected) }
            }
            busy = false
            result.onSuccess {
                status = "Подключено"
                details = "WireGuard-туннель запущен. Фактическая доступность интернета зависит от сервера."
            }.onFailure { error ->
                status = "Ошибка подключения"
                details = error.localizedMessage ?: "Не удалось запустить VPN. Проверьте конфигурацию и сеть."
            }
        }
    }

    val vpnPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == ComponentActivity.RESULT_OK) connectNow()
        else {
            status = "Отключено"
            details = "Разрешение Android на создание VPN не предоставлено."
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Не удалось открыть файл")
                val parsed = Config.parse(ByteArrayInputStream(raw))
                require(parsed.peers.isNotEmpty()) { "В конфигурации нет секции [Peer]." }
                config = parsed
                configName = uri.lastPathSegment?.substringAfterLast('/') ?: "WireGuard-конфигурация"
                status = "Готово к подключению"
                details = "Конфигурация проверена. Нажмите «Подключиться» и подтвердите системный запрос Android."
            } catch (e: Exception) {
                config = null
                configName = "Ошибка конфигурации"
                status = "Отключено"
                details = e.localizedMessage ?: "Файл не является корректной конфигурацией WireGuard."
            }
        }
    }

    val navy = Color(0xFF07152B)
    val blue = Color(0xFF168BFF)
    val connected = status == "Подключено"

    Surface(modifier = Modifier.fillMaxSize(), color = navy) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF102C50), navy)))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier.size(66.dp).background(
                    Brush.linearGradient(listOf(Color(0xFF35C8FF), blue)), RoundedCornerShape(20.dp)
                ),
                contentAlignment = Alignment.Center
            ) { Text("M", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black) }
            Spacer(Modifier.height(12.dp))
            Text("MONTANA VPN", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("БЕЗОПАСНОЕ ПОДКЛЮЧЕНИЕ", color = Color(0xFF9BB8D8), fontSize = 11.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(42.dp))

            Box(
                modifier = Modifier.size(190.dp).background(Color(0xFF10294A), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(150.dp).background(
                        if (connected) Color(0xFF12634F) else Color(0xFF173B66), CircleShape
                    ),
                    contentAlignment = Alignment.Center
                ) { Text("VPN", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(20.dp))
            Text(status, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(if (connected) "WireGuard активен" else "Выберите конфигурацию сервера",
                color = Color(0xFF9BB8D8), fontSize = 13.sp)
            Spacer(Modifier.height(28.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF122B4B)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text("ТЕКУЩИЙ СЕРВЕР", color = Color(0xFF83A9D2), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(configName, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(details, color = Color(0xFFB7CBE0), fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { filePicker.launch(arrayOf("text/*", "application/octet-stream", "*/*")) },
                enabled = !busy && !connected,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = blue),
                shape = RoundedCornerShape(15.dp)
            ) { Text("ИМПОРТИРОВАТЬ КОНФИГ .CONF", fontWeight = FontWeight.Bold) }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    if (connected) {
                        busy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching { backend.setState(tunnel, Tunnel.State.DOWN, null) }
                            }
                            busy = false
                            result.onSuccess {
                                status = "Отключено"
                                details = "VPN-туннель остановлен."
                            }.onFailure {
                                status = "Ошибка отключения"
                                details = it.localizedMessage ?: "Не удалось остановить VPN."
                            }
                        }
                    } else {
                        val intent: Intent? = VpnService.prepare(context)
                        if (intent != null) vpnPermission.launch(intent) else connectNow()
                    }
                },
                enabled = !busy && (config != null || connected),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (connected) Color(0xFFB83B4B) else Color(0xFF147B65),
                    disabledContainerColor = Color(0xFF33465D)
                )
            ) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                else Text(if (connected) "ОТКЛЮЧИТЬСЯ" else "ПОДКЛЮЧИТЬСЯ", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.weight(1f))
            Text("Бесплатный сервер нужно добавить через файл .conf",
                color = Color(0xFF8DA8C5), fontSize = 11.sp)
            Text("Montana VPN • Версия 0.2.0 • Android",
                color = Color(0xFF6F8EAF), fontSize = 11.sp)
        }
    }
}
