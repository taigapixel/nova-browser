
package com.nova.browser

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.*
import android.content.Context

class MainActivity : Activity() {

    private data class BrowserTab(
        val web: WebView,
        val privateMode: Boolean
    )

    private val tabs = mutableListOf<BrowserTab>()
    private var currentTab = 0

    private lateinit var root: LinearLayout
    private lateinit var address: EditText
    private lateinit var browserArea: FrameLayout
    private lateinit var tabCounter: TextView
    private lateinit var modeLabel: TextView

    private val prefs by lazy {
        getSharedPreferences("nova_data", Context.MODE_PRIVATE)
    }

    private val blue = Color.rgb(45, 115, 220)
    private val dark = Color.rgb(25, 29, 38)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createInterface()
        newTab(false)
    }

    private fun createInterface() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(10, 10, 10, 10)
            setBackgroundColor(Color.WHITE)
        }

        val logo = TextView(this).apply {
            text = "N"
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(blue)
            gravity = Gravity.CENTER
            setPadding(8, 0, 8, 0)
        }

        address = EditText(this).apply {
            hint = "Поиск Google или адрес сайта"
            textSize = 15f
            singleLine = true
            setPadding(14, 8, 14, 8)
            setBackgroundColor(Color.rgb(242, 244, 248))
            imeOptions = EditorInfo.IME_ACTION_GO
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI
        }

        address.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_GO ||
                action == EditorInfo.IME_ACTION_DONE) {
                loadAddress()
                true
            } else false
        }

        header.addView(logo)
        header.addView(address, LinearLayout.LayoutParams(
            0, 48, 1f
        ))

        root.addView(header)

        modeLabel = TextView(this).apply {
            textSize = 12f
            setPadding(14, 4, 14, 4)
            setTextColor(Color.WHITE)
            setBackgroundColor(dark)
        }
        root.addView(modeLabel)

        browserArea = FrameLayout(this).apply {
            setBackgroundColor(Color.WHITE)
        }

        root.addView(browserArea, LinearLayout.LayoutParams(
            -1, 0, 1f
        ))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(3, 5, 3, 5)
            setBackgroundColor(Color.WHITE)
        }

        fun navButton(title: String, action: () -> Unit) {
            val button = Button(this).apply {
                text = title
                textSize = 11f
                isAllCaps = false
                setTextColor(dark)
                setPadding(3, 5, 3, 5)
                setOnClickListener { action() }
            }
            bottom.addView(button, LinearLayout.LayoutParams(
                0, 52, 1f
            ))
        }

        navButton("‹") {
            val web = activeWeb()
            if (web?.canGoBack() == true) web.goBack()
        }

        navButton("›") {
            val web = activeWeb()
            if (web?.canGoForward() == true) web.goForward()
        }

        navButton("↻") {
            activeWeb()?.reload()
        }

        navButton("＋") {
            newTab(false)
        }

        tabCounter = TextView(this).apply {
            text = "1"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(dark)
            setOnClickListener { showTabs() }
        }
        bottom.addView(tabCounter, LinearLayout.LayoutParams(
            0, 52, 0.8f
        ))

        navButton("Инкогнито") {
            newTab(true)
        }

        navButton("⋮") {
            showMenu()
        }

        root.addView(bottom)
        setContentView(root)
    }

    private fun newTab(privateMode: Boolean) {
        val web = WebView(this)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            javaScriptCanOpenWindowsAutomatically = false
        }

        web.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                return false
            }

            override fun onPageStarted(
                view: WebView,
                url: String,
                favicon: android.graphics.Bitmap?
            ) {
                if (tabs.getOrNull(currentTab)?.web == view) {
                    address.setText(url)
                }
            }

            override fun onPageFinished(
                view: WebView,
                url: String
            ) {
                if (tabs.getOrNull(currentTab)?.web == view) {
                    address.setText(url)
                    updateInfo()
                    if (!tabs[currentTab].privateMode) {
                        saveHistory(url)
                    }
                }
            }
        }

        web.webChromeClient = WebChromeClient()

        tabs.add(BrowserTab(web, privateMode))
        currentTab = tabs.lastIndex

        browserArea.removeAllViews()
        browserArea.addView(web, FrameLayout.LayoutParams(
            -1, -1
        ))

        updateInfo()
        web.loadUrl("https://www.google.com")
    }

    private fun activeWeb(): WebView? {
        return tabs.getOrNull(currentTab)?.web
    }

    private fun loadAddress() {
        var query = address.text.toString().trim()
        if (query.isEmpty()) return

        val url = if (
            query.startsWith("https://") ||
            query.startsWith("http://")
        ) {
            query
        } else if (
            query.contains(".") &&
            !query.contains(" ")
        ) {
            "https://$query"
        } else {
            "https://www.google.com/search?q=" +
                java.net.URLEncoder.encode(query, "UTF-8")
        }

        activeWeb()?.loadUrl(url)
    }

    private fun updateInfo() {
        tabCounter.text = tabs.size.toString()

        val isPrivate =
            tabs.getOrNull(currentTab)?.privateMode == true

        modeLabel.text = if (isPrivate) {
            "◉ NOVA INCOGNITO — Приватная вкладка"
        } else {
            "NOVA Browser"
        }

        modeLabel.setBackgroundColor(
            if (isPrivate) dark else blue
        )
    }

    private fun showTabs() {
        if (tabs.isEmpty()) return

        val names = tabs.mapIndexed { index, tab ->
            val title = tab.web.title ?: "Новая вкладка"
            "${index + 1}. ${if (tab.privateMode) "◉ " else ""}$title"
        }.toMutableList()

        AlertDialog.Builder(this)
            .setTitle("Вкладки NOVA")
            .setItems(names.toTypedArray()) { _, which ->
                currentTab = which
                browserArea.removeAllViews()
                browserArea.addView(tabs[which].web)
                address.setText(tabs[which].web.url ?: "")
                updateInfo()
            }
            .setPositiveButton("Новая вкладка") { _, _ ->
                newTab(false)
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun saveHistory(url: String) {
        val old = prefs.getString("history", "") ?: ""
        val updated = (listOf(url) + old.lines())
            .filter { it.isNotBlank() }
            .distinct()
            .take(100)

        prefs.edit()
            .putString("history", updated.joinToString("\n"))
            .apply()
    }

    private fun showHistory() {
        val history = prefs.getString("history", "") ?: ""

        val entries = history.lines()
            .filter { it.isNotBlank() }

        if (entries.isEmpty()) {
            AlertDialog.Builder(this)
                .setMessage("История пока пуста")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("История посещений")
            .setItems(entries.toTypedArray()) { _, which ->
                address.setText(entries[which])
                activeWeb()?.loadUrl(entries[which])
            }
            .setNeutralButton("Очистить") { _, _ ->
                prefs.edit().remove("history").apply()
                Toast.makeText(
                    this, "История очищена",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showBookmarks() {
        val saved = prefs.getString("bookmarks", "") ?: ""
        val items = saved.lines().filter { it.isNotBlank() }

        AlertDialog.Builder(this)
            .setTitle("Закладки")
            .setItems(items.toTypedArray()) { _, which ->
                address.setText(items[which])
                activeWeb()?.loadUrl(items[which])
            }
            .setNeutralButton("Добавить текущую") { _, _ ->
                val url = activeWeb()?.url ?: return@setNeutralButton
                val updated = (items + url).distinct()
                prefs.edit()
                    .putString("bookmarks", updated.joinToString("\n"))
                    .apply()
                Toast.makeText(
                    this, "Добавлено в закладки",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showMenu() {
        val options = arrayOf(
            "История",
            "Закладки",
            "Домашняя страница Google",
            "Очистить историю",
            "Информация о NOVA"
        )

        AlertDialog.Builder(this)
            .setTitle("NOVA Browser")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showHistory()
                    1 -> showBookmarks()
                    2 -> activeWeb()?.loadUrl(
                        "https://www.google.com"
                    )
                    3 -> {
                        prefs.edit().remove("history").apply()
                        Toast.makeText(
                            this, "История очищена",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    4 -> AlertDialog.Builder(this)
                        .setMessage(
                            "NOVA Browser 1.0\n" +
                            "Ваш браузер на базе Android WebView."
                        )
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
            .show()
    }

    override fun onBackPressed() {
        val web = activeWeb()
        if (web?.canGoBack() == true) {
            web.goBack()
        } else if (tabs.size > 1) {
            closeCurrentTab()
        } else {
            super.onBackPressed()
        }
    }

    private fun closeCurrentTab() {
        if (tabs.isEmpty()) return

        tabs[currentTab].web.destroy()
        tabs.removeAt(currentTab)

        if (tabs.isEmpty()) {
            newTab(false)
            return
        }

        currentTab = currentTab.coerceAtMost(tabs.lastIndex)
        browserArea.removeAllViews()
        browserArea.addView(tabs[currentTab].web)
        address.setText(tabs[currentTab].web.url ?: "")
        updateInfo()
    }

    override fun onDestroy() {
        tabs.forEach {
            it.web.stopLoading()
            it.web.destroy()
        }
        tabs.clear()
        super.onDestroy()
    }
}
