package com.example.idmminipro

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import java.net.URLDecoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class MainActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var urlBox: EditText
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private lateinit var detections: LinearLayout
    private lateinit var count: TextView

    private val seen = ConcurrentHashMap.newKeySet<String>()
    private val downloadable = setOf(".mp4", ".webm", ".m4v", ".mov", ".3gp", ".mkv")
    private val streaming = setOf(".m3u8", ".mpd")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        configureBrowser()
        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState)
        } else {
            web.loadUrl("https://www.google.com")
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(8))
            setBackgroundColor(0xFFF4F7FB.toInt())
        }

        val header = TextView(this).apply {
            text = "⬇  IDM MINI PRO"
            textSize = 21f
            setTextColor(0xFF075985.toInt())
            setPadding(2, 4, 2, 8)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        urlBox = EditText(this).apply {
            hint = "Masukkan alamat situs atau halaman video"
            setSingleLine(true)
            textSize = 14f
            setPadding(dp(12), 0, dp(12), 0)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val go = makeButton("BUKA", 0xFF0284C7.toInt()) {
            val address = normalizeUrl(urlBox.text.toString())
            if (address == null) toast("Masukkan URL yang valid.")
            else {
                urlBox.setText(address)
                web.loadUrl(address)
            }
        }
        val back = makeButton("‹", 0xFF475569.toInt()) {
            if (web.canGoBack()) web.goBack()
        }
        val forward = makeButton("›", 0xFF475569.toInt()) {
            if (web.canGoForward()) web.goForward()
        }
        val reload = makeButton("↻", 0xFF475569.toInt()) { web.reload() }
        nav.addView(back, weightParams(0.65f))
        nav.addView(forward, weightParams(0.65f))
        nav.addView(reload, weightParams(0.65f))
        nav.addView(go, weightParams(1.2f))

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        status = TextView(this).apply {
            text = "Siap. Buka situs video, lalu putar video untuk memeriksa file yang diminta."
            textSize = 12f
            setTextColor(0xFF334155.toInt())
            setPadding(2, dp(6), 2, dp(6))
        }

        val detectionHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        count = TextView(this).apply {
            text = "Tautan video terdeteksi (0)"
            textSize = 15f
            setTextColor(0xFF0F172A.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val clear = TextView(this).apply {
            text = "Hapus"
            textSize = 13f
            setTextColor(0xFF0369A1.toInt())
            setPadding(dp(12), dp(6), dp(4), dp(6))
            setOnClickListener {
                seen.clear()
                detections.removeAllViews()
                refreshCount()
                status.text = "Daftar deteksi dibersihkan."
            }
        }
        detectionHeader.addView(count, LinearLayout.LayoutParams(0, -2, 1f))
        detectionHeader.addView(clear)

        detections = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val detectionScroll = ScrollView(this).apply {
            isFillViewport = false
            addView(detections)
        }
        val browserLabel = TextView(this).apply {
            text = "BROWSER"
            textSize = 11f
            setTextColor(0xFF64748B.toInt())
            setPadding(2, dp(6), 2, dp(4))
        }

        web = WebView(this)
        root.addView(header)
        root.addView(urlBox, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(nav)
        root.addView(progress, LinearLayout.LayoutParams(-1, dp(3)))
        root.addView(status)
        root.addView(detectionHeader)
        root.addView(detectionScroll, LinearLayout.LayoutParams(-1, dp(142)))
        root.addView(browserLabel)
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun configureBrowser() {
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = true
            loadsImagesAutomatically = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            allowFileAccess = false
            allowContentAccess = false
        }
        CookieManager.getInstance().setAcceptCookie(true)
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                return uri.scheme !in listOf("http", "https")
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): android.webkit.WebResourceResponse? {
                val raw = request?.url?.toString() ?: return null
                inspectRequest(raw)
                return null
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (url != null) runOnUiThread { urlBox.setText(url) }
                runOnUiThread { status.text = "Memuat halaman…" }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                runOnUiThread { status.text = "Halaman siap. Putar video untuk memicu deteksi." }
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
            }
        }
        web.setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            if (isDirectVideo(url) || (mimeType?.startsWith("video/") == true)) {
                addDetection(url, "Video dari aksi unduh browser")
            } else {
                toast("Browser menerima tautan unduhan, tetapi formatnya belum dikenali sebagai video.")
            }
        })
    }

    private fun inspectRequest(raw: String) {
        val clean = raw.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        when {
            downloadable.any { clean.endsWith(it) } -> addDetection(raw, "File video langsung")
            streaming.any { clean.endsWith(it) } -> addDetection(raw, "Streaming playlist — tidak diunduh oleh aplikasi ini")
        }
    }

    private fun isDirectVideo(raw: String): Boolean {
        val clean = raw.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        return downloadable.any { clean.endsWith(it) }
    }

    private fun addDetection(url: String, description: String) {
        if (!seen.add(url)) return
        runOnUiThread {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(7), dp(8), dp(7))
                setBackgroundColor(0xFFFFFFFF.toInt())
            }
            val title = TextView(this).apply {
                text = description
                textSize = 12f
                setTextColor(0xFF0F172A.toInt())
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            val link = TextView(this).apply {
                text = url.take(125) + if (url.length > 125) "…" else ""
                textSize = 10f
                setTextColor(0xFF475569.toInt())
            }
            card.addView(title)
            card.addView(link)
            if (isDirectVideo(url)) {
                card.addView(makeButton("DOWNLOAD", 0xFF16A34A.toInt()) {
                    startDownload(url)
                })
            } else {
                val note = TextView(this).apply {
                    text = "Playlist streaming tidak didukung sebagai file tunggal."
                    textSize = 10f
                    setTextColor(0xFFB45309.toInt())
                }
                card.addView(note)
            }
            val divider = View(this).apply { setBackgroundColor(0xFFE2E8F0.toInt()) }
            detections.addView(card, 0)
            detections.addView(divider, 1, LinearLayout.LayoutParams(-1, dp(1)))
            refreshCount()
        }
    }

    private fun startDownload(url: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            toast("URL tidak aman atau tidak didukung.")
            return
        }
        try {
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(fileName(url))
                .setDescription("IDM Mini Pro — folder Downloads")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName(url))
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)

            val ua = web.settings.userAgentString
            if (ua.isNotBlank()) request.addRequestHeader("User-Agent", ua)
            CookieManager.getInstance().getCookie(url)?.takeIf { it.isNotBlank() }?.let {
                request.addRequestHeader("Cookie", it)
            }
            request.setMimeType("video/*")
            val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            toast("Unduhan dikirim. Pantau notifikasi atau folder Downloads.")
        } catch (e: Exception) {
            toast("Tidak bisa memulai unduhan: ${e.localizedMessage ?: "kesalahan"}")
        }
    }

    private fun fileName(url: String): String {
        val path = Uri.parse(url).lastPathSegment ?: "video.mp4"
        val decoded = try { URLDecoder.decode(path, "UTF-8") } catch (e: Exception) { path }
        val safe = decoded.replace(Regex("[^A-Za-z0-9._-]"), "_").take(90)
        return safe.ifBlank { "video.mp4" }
    }

    private fun normalizeUrl(input: String): String? {
        var value = input.trim()
        if (value.isBlank()) return null
        if (!value.startsWith("https://", true) && !value.startsWith("http://", true)) {
            value = "https://$value"
        }
        return try {
            val uri = Uri.parse(value)
            if (uri.host.isNullOrBlank() || uri.scheme !in listOf("http", "https")) null
            else uri.toString()
        } catch (e: Exception) { null }
    }

    private fun refreshCount() { count.text = "Tautan video terdeteksi (${seen.size})" }

    private fun makeButton(label: String, color: Int, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = false
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(color)
            setOnClickListener { action() }
        }

    private fun weightParams(weight: Float) =
        LinearLayout.LayoutParams(0, dp(44), weight).apply {
            marginEnd = dp(4)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack()
        else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::web.isInitialized) {
            web.stopLoading()
            web.destroy()
        }
        super.onDestroy()
    }
}
