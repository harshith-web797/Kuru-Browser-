package com.kuru.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.activity.ComponentActivity

private data class BrowserTab(
    val id: Int,
    val webView: WebView,
    var title: String = "New tab",
    var url: String = "",
    var preview: Bitmap? = null
)

class MainActivity : ComponentActivity() {
    private val tabs = mutableListOf<BrowserTab>()
    private var activeTab: BrowserTab? = null
    private var nextId = 1
    private lateinit var webHost: FrameLayout
    private lateinit var address: EditText
    private lateinit var tabCount: TextView
    private lateinit var homePanel: LinearLayout
    private lateinit var tabPanel: LinearLayout
    private lateinit var tabCards: LinearLayout
    private lateinit var progress: ProgressBar
    private var showingTabs = false

    private val black = Color.rgb(0, 0, 0)
    private val surface = Color.rgb(18, 18, 22)
    private val purple = Color.rgb(167, 139, 250)
    private val white = Color.WHITE
    private val muted = Color.rgb(170, 170, 180)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = black
        window.navigationBarColor = black
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        setContentView(R.layout.activity_main)

        webHost = findViewById(R.id.webHost)
        address = findViewById(R.id.addressBar)
        tabCount = findViewById(R.id.tabCount)
        homePanel = findViewById(R.id.homePanel)
        tabPanel = findViewById(R.id.tabPanel)
        tabCards = findViewById(R.id.tabCards)
        progress = findViewById(R.id.progressBar)

        findViewById<View>(R.id.goButton).setOnClickListener { loadAddress() }
        findViewById<View>(R.id.backButton).setOnClickListener { activeTab?.webView?.let { if (it.canGoBack()) it.goBack() } }
        findViewById<View>(R.id.forwardButton).setOnClickListener { activeTab?.webView?.let { if (it.canGoForward()) it.goForward() } }
        findViewById<View>(R.id.refreshButton).setOnClickListener { activeTab?.webView?.reload() }
        findViewById<View>(R.id.homeButton).setOnClickListener { showHome() }
        findViewById<View>(R.id.tabsButton).setOnClickListener { showTabSwitcher() }
        findViewById<View>(R.id.newTabButton).setOnClickListener { createTab() }
        findViewById<View>(R.id.closeTabsButton).setOnClickListener { showBrowser() }

        address.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_SEARCH) {
                loadAddress(); true
            } else false
        }

        listOf(R.id.googleShortcut, R.id.youtubeShortcut, R.id.githubShortcut).forEach { id ->
            findViewById<View>(id).setOnClickListener {
                val url = when (id) {
                    R.id.youtubeShortcut -> "https://www.youtube.com"
                    R.id.githubShortcut -> "https://github.com"
                    else -> "https://www.google.com"
                }
                if (activeTab == null) createTab()
                loadUrl(url)
            }
        }

        createTab()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    showingTabs -> showBrowser()
                    activeTab?.webView?.canGoBack() == true -> activeTab?.webView?.goBack()
                    activeTab?.url?.isNotBlank() == true -> showHome()
                    tabs.size > 1 -> closeActiveTab()
                    else -> finish()
                }
            }
        })
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createTab() {
        val web = WebView(this).apply {
            setBackgroundColor(black)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    this@MainActivity.progress.visibility = View.VISIBLE
                    if (url != null) address.setText(url)
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    this@MainActivity.progress.visibility = View.GONE
                    url?.let { activeTab?.takeIf { t -> t.webView === view }?.url = it }
                    if (activeTab?.webView === view) address.setText(url ?: "")
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onReceivedTitle(view: WebView?, title: String?) {
                    activeTab?.takeIf { it.webView === view }?.title = title ?: "New tab"
                }
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    this@MainActivity.progress.progress = newProgress
                    this@MainActivity.progress.visibility =
                        if (newProgress in 1..99) View.VISIBLE else View.GONE
                }
            }
        }
        val tab = BrowserTab(nextId++, web)
        tabs.add(tab)
        switchTab(tab)
    }

    private fun switchTab(tab: BrowserTab) {
        activeTab = tab
        webHost.removeAllViews()
        (tab.webView.parent as? ViewGroup)?.removeView(tab.webView)
        webHost.addView(tab.webView, FrameLayout.LayoutParams(-1, -1))
        address.setText(tab.url)
        updateTabCount()
        showBrowser()
        if (tab.url.isBlank()) showHome()
    }

    private fun loadAddress() {
        val raw = address.text.toString().trim()
        if (raw.isNotEmpty()) {
            val url = if (raw.contains("://")) raw else if (raw.contains(".") && !raw.contains(" ")) "https://$raw"
                else "https://www.google.com/search?q=" + java.net.URLEncoder.encode(raw, "UTF-8")
            loadUrl(url)
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(address.windowToken, 0)
            address.clearFocus()
        }
    }

    private fun loadUrl(url: String) {
        if (activeTab == null) createTab()
        activeTab?.url = url
        showBrowser()
        activeTab?.webView?.loadUrl(url)
    }

    private fun showHome() {
        showingTabs = false
        tabPanel.visibility = View.GONE
        homePanel.visibility = View.VISIBLE
        webHost.visibility = View.GONE
        address.setText("")
    }

    private fun showBrowser() {
        showingTabs = false
        tabPanel.visibility = View.GONE
        homePanel.visibility = View.GONE
        webHost.visibility = View.VISIBLE
    }

    private fun showTabSwitcher() {
        showingTabs = true
        homePanel.visibility = View.GONE
        webHost.visibility = View.GONE
        tabPanel.visibility = View.VISIBLE
        tabCards.removeAllViews()
        tabs.forEach { tab ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(18, 16, 18, 16)
                setBackgroundColor(surface)
                val params = LinearLayout.LayoutParams(-1, 150)
                params.setMargins(12, 8, 12, 8)
                layoutParams = params
            }
            val title = TextView(this).apply {
                text = tab.title
                textSize = 17f
                setTextColor(white)
                maxLines = 1
            }
            val url = TextView(this).apply {
                text = tab.url.ifBlank { "New tab" }
                textSize = 12f
                setTextColor(muted)
                maxLines = 2
            }
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val open = TextView(this).apply {
                text = "OPEN"
                setTextColor(purple)
                setPadding(0, 12, 24, 0)
                setOnClickListener { switchTab(tab) }
            }
            val close = TextView(this).apply {
                text = "CLOSE"
                setTextColor(Color.rgb(255, 110, 110))
                setPadding(24, 12, 0, 0)
                setOnClickListener { closeTab(tab) }
            }
            actions.addView(open); actions.addView(close)
            card.addView(title); card.addView(url); card.addView(actions)
            card.setOnClickListener { switchTab(tab) }
            tabCards.addView(card)
        }
    }

    private fun closeTab(tab: BrowserTab) {
        val index = tabs.indexOf(tab)
        if (index < 0) return
        tab.webView.stopLoading()
        tab.webView.destroy()
        tabs.remove(tab)
        if (tabs.isEmpty()) { createTab(); return }
        if (activeTab == tab) switchTab(tabs[(index - 1).coerceAtLeast(0)])
        else { updateTabCount(); showTabSwitcher() }
    }

    private fun closeActiveTab() { activeTab?.let { closeTab(it) } }

    private fun updateTabCount() {
        tabCount.text = tabs.size.toString()
        tabCount.visibility = View.VISIBLE
    }

    override fun onDestroy() {
        tabs.forEach { it.webView.destroy() }
        tabs.clear()
        super.onDestroy()
    }
}
