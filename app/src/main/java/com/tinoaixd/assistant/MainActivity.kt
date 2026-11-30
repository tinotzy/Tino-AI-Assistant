package com.tinoaixd.assistant

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    MaterialTheme(colorScheme = darkColorScheme(primary = Purple, background = Ink, surface = Panel)) {
        Column(Modifier.fillMaxSize().background(Ink).padding(18.dp)) {
            Text("TINO AI", color = Purple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Assistant", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
            Text("Intelligence Beyond Limits", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(16.dp))
            if (tool.isNotEmpty()) {
                Text("‹ KEMBALI", color = Purple, modifier = Modifier.clickable { tool = "" }.padding(vertical = 10.dp))
                ToolPage(tool)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("TINO", "FITUR", "STATUS", "LOG", "DEV").forEach { item ->
                        Text(item, color = if (tab == item) Purple else Muted, fontSize = 11.sp,
                            fontWeight = FontWeight.Bold, modifier = Modifier.clickable { tab = item }.padding(vertical = 12.dp))
                    }
                }
                when (tab) {
                    "TINO" -> {
                        Text("Halo, TinoXD.", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        FloatingControlPanel()
                        CardPanel("TINO-ASTRA", "Status: BETA FOUNDATION\nBackend AI belum dihubungkan.")
                        CardPanel("BROWSER LATIHAN", "Buka halaman latihan di dalam Tino dan pilih teks soal untuk dianalisis.") { context.startActivity(Intent(context, StudyBrowserActivity::class.java)) }
                        CardPanel("AI WEB", "Buka ChatGPT melalui browser.") { tool = "AI WEB" }
                        CardPanel("FITUR UTAMA", "Translate • Ringkas • Area • Petunjuk") { tab = "FITUR" }
                    }
                    "FITUR" -> LazyColumn {
                        item { Text("FITUR TINO", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                        listOf("AI WEB", "TRANSLATE", "RINGKAS", "AREA", "PETUNJUK").forEach { name ->
                            item { CardPanel(name, when(name) {
                                "AI WEB" -> "Buka layanan AI melalui browser."
                                "TRANSLATE" -> "Terjemahkan teks; backend belum tersedia."
                                "RINGKAS" -> "Ringkas teks; backend belum tersedia."
                                "AREA" -> "Analisis layar dengan izin pengguna; belum aktif."
                                else -> "Panduan penggunaan aplikasi."
                            }) { tool = name } }
                        }
                    }
                    "STATUS" -> CardPanel("STATUS", "Statistik penggunaan akan diaktifkan pada tahap berikutnya.")
                    "LOG" -> CardPanel("LOG AKTIVITAS", "Riwayat lokal akan diaktifkan pada tahap berikutnya.")
                    else -> DeveloperPage()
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
                    val permissionIntent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    context.startActivity(permissionIntent)
                } else {
                    val serviceIntent = Intent(context, FloatingMenuService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(serviceIntent)
                    else context.startService(serviceIntent)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("AKTIFKAN FLOATING MENU") }
        Text(
            "Izinkan Tampil di atas aplikasi lain jika diminta. Setelah kembali, tekan tombol ini sekali lagi.",
            color = Muted, fontSize = 12.sp
        )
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
private fun ToolPage(name: String) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    Text(name, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    when (name) {
        "AI WEB" -> Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com/"))) }) {
            Text("BUKA CHATGPT")
        }
        "TRANSLATE", "RINGKAS" -> {
            OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Masukkan teks") },
                modifier = Modifier.fillMaxWidth(), minLines = 4)
            Text("Modul ini belum terhubung ke backend AI, jadi belum memproses teks.", color = Muted, fontSize = 13.sp)
        }
        "AREA" -> Text("Analisis area layar memerlukan izin screen capture Android. Fitur belum aktif di beta ini.", color = Muted)
        "PETUNJUK" -> Text("AI WEB membuka ChatGPT. Translate, Ringkas, dan Area masih dalam pengembangan.", color = Muted)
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
        CardPanel(label, "Buka $label") {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }
}
