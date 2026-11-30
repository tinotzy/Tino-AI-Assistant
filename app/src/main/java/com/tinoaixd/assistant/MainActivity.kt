package com.tinoaixd.assistant

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF0B0912)
private val Panel = Color(0xFF191326)
private val Purple = Color(0xFF9B6CFF)
private val Muted = Color(0xFFB8ADC9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TinoApp(intent.getStringExtra("open_tool").orEmpty()) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        setContent { TinoApp(intent.getStringExtra("open_tool").orEmpty()) }
    }
}

@Composable
private fun TinoApp(initialTool: String = "") {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("TINO") }
    var tool by remember { mutableStateOf(initialTool) }
    var showApiSettings by remember { mutableStateOf(false) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Purple, background = Ink, surface = Panel)) {
        Column(Modifier.fillMaxSize().background(Ink).padding(18.dp)) {
            Text("TINO AI", color = Purple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Assistant", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
            Text("Intelligence Beyond Limits", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(16.dp))
            when {
                showApiSettings -> ApiSettingsScreen(onBack = { showApiSettings = false })
                tool.isNotEmpty() -> {
                    Text("‹ KEMBALI", color = Purple, modifier = Modifier.clickable { tool = "" }.padding(vertical = 10.dp))
                    ToolPage(tool, onOpenApiSettings = { showApiSettings = true })
                }
                else -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("TINO", "FITUR", "STATUS", "LOG", "DEV").forEach { item ->
                            Text(item, color = if (tab == item) Purple else Muted, fontSize = 11.sp,
                                fontWeight = FontWeight.Bold, modifier = Modifier.clickable { tab = item }.padding(vertical = 12.dp))
                        }
                    }
                    when (tab) {
                        "TINO" -> LazyColumn {
                            item { Text("Halo, TinoXD.", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold) }
                            item { FloatingControlPanel() }
                            item { CardPanel("PENGATURAN API", "Hubungkan API Key milik pengguna sendiri. Mendukung OpenAI, Gemini, dan OpenRouter.") { showApiSettings = true } }
                            item { CardPanel("AI ASSISTANT", "Tanya AI langsung dari dalam aplikasi, tanpa membuka ChatGPT.") { tool = "AI WEB" } }
                            item { CardPanel("BROWSER LATIHAN", "Buka halaman latihan di dalam Tino dan baca teks halaman secara manual.") { context.startActivity(Intent(context, StudyBrowserActivity::class.java)) } }
                            item { CardPanel("FITUR UTAMA", "Translate • Ringkas • Analisis soal • Petunjuk") { tab = "FITUR" } }
                        }
                        "FITUR" -> LazyColumn {
                            item { Text("FITUR TINO", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                            item { CardPanel("AI ASSISTANT", "Chat dan analisis pertanyaan dengan provider pilihanmu.") { tool = "AI WEB" } }
                            item { CardPanel("TRANSLATE", "Terjemahkan teks menggunakan API pilihanmu.") { tool = "TRANSLATE" } }
                            item { CardPanel("RINGKAS", "Buat ringkasan dari teks yang kamu masukkan.") { tool = "RINGKAS" } }
                            item { CardPanel("AREA", "Analisis layar dengan izin screen capture. Modul ini belum diaktifkan.") { tool = "AREA" } }
                            item { CardPanel("PENGATURAN API", "Tambah, tes, atau ganti API Key.") { showApiSettings = true } }
                            item { CardPanel("PETUNJUK", "Masukkan API Key terlebih dahulu, lalu buka AI Assistant.") { tool = "PETUNJUK" } }
                        }
                        "STATUS" -> CardPanel("STATUS", "API: " + if (ApiSettingsStore.apiKey(context).isNullOrBlank()) "Belum diatur" else "Tersimpan di perangkat")
                        "LOG" -> CardPanel("LOG AKTIVITAS", "Riwayat percakapan belum disimpan pada versi ini.")
                        else -> DeveloperPage()
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingControlPanel() {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                    context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                } else {
                    val serviceIntent = Intent(context, FloatingMenuService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(serviceIntent)
                    else context.startService(serviceIntent)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("AKTIFKAN FLOATING MENU") }
        Text("Izinkan Tampil di atas aplikasi lain jika diminta.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun CardPanel(title: String, body: String, action: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)
        .background(Panel, RoundedCornerShape(16.dp))
        .then(if (action != null) Modifier.clickable { action() } else Modifier).padding(16.dp)) {
        Text(title, color = Purple, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(5.dp))
        Text(body, color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun ApiSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var provider by remember { mutableStateOf(ApiSettingsStore.provider(context)) }
    var model by remember { mutableStateOf(ApiSettingsStore.model(context)) }
    var apiKey by remember { mutableStateOf(ApiSettingsStore.apiKey(context).orEmpty()) }
    var status by remember { mutableStateOf("API Key disimpan terenkripsi di perangkat ini.") }
    var busy by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text("PENGATURAN API", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Pilih provider AI milikmu.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("OpenAI", "Gemini", "OpenRouter").forEach { item ->
                FilterChip(selected = provider == item, onClick = {
                    provider = item
                    model = when (item) {
                        "Gemini" -> "gemini-2.5-flash"
                        "OpenRouter" -> "openai/gpt-4o-mini"
                        else -> "gpt-4o-mini"
                    }
                }, label = { Text(item) })
            }
        }
        OutlinedTextField(
            value = model, onValueChange = { model = it }, label = { Text("Nama model") },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        OutlinedTextField(
            value = apiKey, onValueChange = { apiKey = it },
            label = { Text("API Key pribadi") }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        Text("Key tidak dikirim ke server TinoXD. Koneksi dilakukan langsung dari perangkat ke provider.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            if (apiKey.isBlank() || model.isBlank()) {
                status = "Isi API Key dan nama model terlebih dahulu."
            } else {
                runCatching { ApiSettingsStore.save(context, provider, model.trim(), apiKey.trim()) }
                    .onSuccess { status = "API Key berhasil disimpan di perangkat." }
                    .onFailure { status = "Gagal menyimpan: ${it.message}" }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("SIMPAN API KEY") }
        OutlinedButton(
            enabled = !busy && apiKey.isNotBlank() && model.isNotBlank(),
            onClick = {
                busy = true
                status = "Menguji koneksi..."
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching { AiProviderClient.ask(provider, model.trim(), apiKey.trim(), "Balas hanya dengan kata: TINO OK") }
                    }
                    status = result.fold({ "Koneksi berhasil. Respons: ${it.take(100)}" }, { "Tes gagal: ${it.message}" })
                    busy = false
                }
            }, modifier = Modifier.fillMaxWidth()
        ) { Text(if (busy) "MENGUJI..." else "TES KONEKSI API") }
        TextButton(onClick = {
            ApiSettingsStore.remove(context)
            apiKey = ""
            status = "API Key lokal telah dihapus."
        }, modifier = Modifier.fillMaxWidth()) { Text("HAPUS API KEY") }
        Text(status, color = Muted, fontSize = 12.sp)
        TextButton(onClick = onBack) { Text("KEMBALI") }
    }
}

@Composable
private fun ToolPage(name: String, onOpenApiSettings: () -> Unit) {
    when (name) {
        "AI WEB" -> AiChatScreen("Tanya Tino AI apa saja.", onOpenApiSettings)
        "TRANSLATE" -> AiChatScreen("Masukkan teks yang ingin diterjemahkan. Sebutkan bahasa tujuan.", onOpenApiSettings,
            "Terjemahkan teks berikut ke bahasa Indonesia (atau bahasa tujuan yang diminta pengguna). Berikan hasil terjemahan saja bila tidak diminta penjelasan.\n\n")
        "RINGKAS" -> AiChatScreen("Masukkan teks yang ingin diringkas.", onOpenApiSettings,
            "Ringkas teks berikut menjadi poin-poin utama yang jelas dan akurat.\n\n")
        "AREA" -> Text("Analisis layar belum aktif. Fitur ini memerlukan izin screen capture Android dan akan dibuat pada tahap berikutnya.", color = Muted)
        "PETUNJUK" -> Text("1. Buka Pengaturan API.\n2. Pilih OpenAI, Gemini, atau OpenRouter.\n3. Masukkan API Key dan model.\n4. Tekan Simpan lalu Tes Koneksi.\n5. Buka AI Assistant dan mulai bertanya.", color = Muted)
        else -> Text("Fitur belum tersedia.", color = Muted)
    }
}

@Composable
private fun AiChatScreen(hint: String, onOpenApiSettings: () -> Unit, promptPrefix: String = "") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val provider = ApiSettingsStore.provider(context)
    val model = ApiSettingsStore.model(context)
    val key = ApiSettingsStore.apiKey(context)

    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text("TINO AI ASSISTANT", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("Provider: $provider • Model: $model", color = Muted, fontSize = 11.sp)
        if (key.isNullOrBlank()) {
            CardPanel("API BELUM DIATUR", "Masukkan API Key pribadi untuk mulai menggunakan AI.", onOpenApiSettings)
        }
        OutlinedTextField(
            value = question, onValueChange = { question = it }, label = { Text(hint) },
            modifier = Modifier.fillMaxWidth(), minLines = 4
        )
        Button(enabled = !busy && !key.isNullOrBlank() && question.isNotBlank(), onClick = {
            busy = true
            answer = ""
            error = ""
            val fullPrompt = promptPrefix + question.trim()
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { AiProviderClient.ask(provider, model, key.orEmpty(), fullPrompt) }
                }
                result.onSuccess { answer = it }.onFailure { error = it.message ?: "Terjadi kesalahan." }
                busy = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "SEDANG MEMPROSES..." else "KIRIM KE TINO AI") }
        if (key.isNullOrBlank()) {
            OutlinedButton(onClick = onOpenApiSettings, modifier = Modifier.fillMaxWidth()) { Text("ATUR API KEY") }
        }
        if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A8A), fontSize = 12.sp)
        if (answer.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text("JAWABAN TINO", color = Purple, fontWeight = FontWeight.Bold)
            CardPanel("HASIL", answer)
        }
    }
}

@Composable
private fun DeveloperPage() {
    val context = LocalContext.current
    Text("DEVELOPER", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    Text("TinoXD", color = Purple, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    listOf(
        "DONATE" to "https://saweria.co/tinotzyyyy",
        "WHATSAPP CHANNEL" to "https://whatsapp.com/channel/0029VbEMo338PgsCvPgMeJ25",
        "TIKTOK" to "https://www.tiktok.com/@tinooooooo_1"
    ).forEach { (label, url) ->
        CardPanel(label, "Buka $label") { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
}
