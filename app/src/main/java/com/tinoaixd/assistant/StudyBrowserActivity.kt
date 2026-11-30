package com.tinoaixd.assistant

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * User-controlled browser for learning/practice pages.
 * Page text is extracted only after the user taps "BACA TEKS HALAMAN".
 * No answers are submitted and no page controls are automated.
 */
class StudyBrowserActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var address: EditText
    private lateinit var pageText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(11, 9, 18)
        window.navigationBarColor = Color.rgb(11, 9, 18)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(8))
            setBackgroundColor(Color.rgb(11, 9, 18))
        }
        val heading = TextView(this).apply {
            text = "TINO • BROWSER LATIHAN"
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(dp(4), dp(6), dp(4), dp(10))
        }
        root.addView(heading)

        address = EditText(this).apply {
            hint = "Masukkan alamat website latihan"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(35, 27, 48))
            setPadding(dp(10), 0, dp(10), 0)
        }
        root.addView(address, LinearLayout.LayoutParams(-1, dp(48)))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val go = Button(this).apply {
            text = "BUKA"
            setOnClickListener { loadAddress() }
        }
        val read = Button(this).apply {
            text = "BACA TEKS HALAMAN"
            setOnClickListener { readVisibleText() }
        }
        controls.addView(go, LinearLayout.LayoutParams(0, dp(48), 1f))
        controls.addView(read, LinearLayout.LayoutParams(0, dp(48), 1f))
        root.addView(controls)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
        }
        root.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))

        pageText = TextView(this).apply {
            text = "Teks halaman yang dibaca atas tindakanmu akan muncul di sini."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            maxLines = 5
        }
        root.addView(pageText, LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)
    }

    private fun loadAddress() {
        var value = address.text.toString().trim()
        if (value.isBlank()) {
            Toast.makeText(this, "Masukkan alamat website terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }
        if (!value.startsWith("https://") && !value.startsWith("http://")) value = "https://$value"
        address.setText(value)
        webView.loadUrl(value)
    }

    private fun readVisibleText() {
        webView.evaluateJavascript(
            "(function(){return document.body ? document.body.innerText : '';})()"
        ) { raw ->
            val decoded = runCatching {
                org.json.JSONTokener(raw ?: "\"\"").nextValue() as? String
            }.getOrNull().orEmpty().trim()
            if (decoded.isBlank()) {
                pageText.text = "Tidak ada teks yang dapat dibaca dari halaman ini."
                return@evaluateJavascript
            }
            pageText.text = decoded.take(1800)
            AlertDialog.Builder(this)
                .setTitle("Teks halaman — periksa hasilnya")
                .setMessage(decoded.take(7000))
                .setPositiveButton("TUTUP", null)
                .show()
        }
    }

    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack()
        else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
