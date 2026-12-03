package com.uvld.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var addressBar: EditText
    private lateinit var linksContainer: LinearLayout
    private lateinit var countLabel: TextView
    private val detectedLinks = linkedSetOf<String>()
    private val bg = Color.rgb(10, 12, 18)
    private val surface = Color.rgb(22, 26, 36)
    private val accent = Color.rgb(112, 83, 220)
    private val white = Color.rgb(245, 246, 250)
    private val muted = Color.rgb(160, 168, 185)

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); setPadding(dp(14), dp(12), dp(14), dp(8)) }
        root.addView(TextView(this).apply { text = "UVLD  •  VIDEO LINK DETECTOR"; setTextColor(white); textSize = 17f; setTypeface(null, 1); gravity = Gravity.CENTER_VERTICAL; setPadding(2, 0, 2, dp(10)) }, LinearLayout.LayoutParams(-1, dp(34)))
        val addressRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        addressBar = EditText(this).apply {
            hint = "Enter website address"; setHintTextColor(muted); setTextColor(white); textSize = 14f; singleLine = true
            imeOptions = EditorInfo.IME_ACTION_GO; setPadding(dp(12), 0, dp(8), 0); setBackgroundColor(surface)
            setOnEditorActionListener { _, action, _ -> if (action == EditorInfo.IME_ACTION_GO) { openAddress(); true } else false }
        }
        addressRow.addView(addressBar, LinearLayout.LayoutParams(0, dp(48), 1f))
        addressRow.addView(makeButton("GO").apply { setOnClickListener { openAddress() } }, LinearLayout.LayoutParams(dp(64), dp(48)).apply { leftMargin = dp(8) })
        root.addView(addressRow)
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(8)) }
        controls.addView(makeButton("‹").apply { setOnClickListener { if (webView.canGoBack()) webView.goBack() } }, controlParams())
        controls.addView(makeButton("›").apply { setOnClickListener { if (webView.canGoForward()) webView.goForward() } }, controlParams())
        controls.addView(makeButton("↻").apply { setOnClickListener { webView.reload() } }, controlParams())
        countLabel = TextView(this).apply { text = "0 links found"; setTextColor(muted); textSize = 12f; gravity = Gravity.CENTER_VERTICAL or Gravity.END }
        controls.addView(countLabel, LinearLayout.LayoutParams(0, dp(40), 1f))
        root.addView(controls)
        webView = WebView(this).apply {
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = true
            webChromeClient = WebChromeClient()
            addJavascriptInterface(PageBridge(), "UVLD")
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) { super.onPageFinished(view, url); addressBar.setText(url ?: ""); scanPage() }
                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?) : android.webkit.WebResourceResponse? {
                    request?.url?.toString()?.let { candidate -> if (looksLikeVideo(candidate)) runOnUiThread { addDetectedLink(candidate) } }
                    return super.shouldInterceptRequest(view, request)
                }
            }
        }
        root.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply { text = "DETECTED VIDEO LINKS"; setTextColor(white); textSize = 12f; setTypeface(null, 1); setPadding(2, dp(12), 2, dp(8)) })
        val scroll = ScrollView(this).apply { setBackgroundColor(surface); isFillViewport = true }
        linksContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), dp(8), dp(10), dp(8)) }
        scroll.addView(linksContainer)
        root.addView(scroll, LinearLayout.LayoutParams(-1, dp(132)))
        setContentView(root)
        webView.loadUrl("https://www.google.com")
    }

    private inner class PageBridge {
        @JavascriptInterface fun addVideoUrl(url: String) {
            if (url.startsWith("http://") || url.startsWith("https://")) runOnUiThread { addDetectedLink(url) }
        }
    }

    private fun scanPage() {
        val js = "(function(){const f=new Set();document.querySelectorAll('video').forEach(v=>{if(v.currentSrc)f.add(v.currentSrc);if(v.src)f.add(v.src);v.querySelectorAll('source').forEach(s=>{if(s.src)f.add(s.src);});});document.querySelectorAll('source').forEach(s=>{if(s.src)f.add(s.src);});f.forEach(u=>{if(u.startsWith('http'))UVLD.addVideoUrl(u);});})();"
        webView.evaluateJavascript(js, null)
    }

    private fun looksLikeVideo(url: String): Boolean {
        val clean = url.lowercase(Locale.US).substringBefore("?").substringBefore("#")
        return listOf(".mp4", ".m3u8", ".mpd", ".webm", ".m4v", ".mov", ".ts", ".ogv").any { clean.endsWith(it) }
    }

    private fun addDetectedLink(url: String) {
        if (!looksLikeVideo(url) || !detectedLinks.add(url)) return
        countLabel.text = "${detectedLinks.size} links found"
        val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(6), 0, dp(8)) }
        row.addView(TextView(this).apply { text = url; setTextColor(white); textSize = 11f; maxLines = 2 })
        row.addView(makeButton("COPY LINK").apply {
            textSize = 10f
            setOnClickListener {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Video URL", url))
                Toast.makeText(this@MainActivity, "Video link copied", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(-2, dp(34)).apply { topMargin = dp(5) })
        linksContainer.addView(row)
        linksContainer.addView(View(this).apply { setBackgroundColor(Color.rgb(48, 54, 68)) }, LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun openAddress() {
        var url = addressBar.text.toString().trim()
        if (url.isEmpty()) return
        if (!url.contains("://")) url = if (url.contains(" ") || !url.contains(".")) "https://www.google.com/search?q=" + android.net.Uri.encode(url) else "https://$url"
        webView.loadUrl(url)
    }

    private fun makeButton(label: String) = Button(this).apply {
        text = label; isAllCaps = false; textSize = 12f; setTextColor(white); setBackgroundColor(accent); minHeight = 0; minimumHeight = 0; setPadding(dp(8), 0, dp(8), 0)
    }
    private fun controlParams() = LinearLayout.LayoutParams(dp(48), dp(40)).apply { rightMargin = dp(6) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
