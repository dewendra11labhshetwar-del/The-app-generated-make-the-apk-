package com.example.ui.components

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private fun buildSearchUrl(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return "https://www.google.com"
    if (trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true)
    ) {
        return trimmed
    }
    if (trimmed.contains('.') && !trimmed.contains(' ') && trimmed.length >= 4) {
        return "https://$trimmed"
    }
    val encoded = Uri.encode(trimmed)
    return "https://www.google.com/search?q=$encoded"
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppWebSearchView(
    initialQuery: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current

    var queryDraft by remember(initialQuery) {
        mutableStateOf(initialQuery.ifBlank { "" })
    }
    var targetUrl by remember(initialQuery) {
        mutableStateOf(
            if (initialQuery.isNotBlank()) buildSearchUrl(initialQuery)
            else "https://www.google.com"
        )
    }
    var currentPageTitle by remember { mutableStateOf("Internet Search") }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(targetUrl) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (wv.url != targetUrl) {
            wv.loadUrl(targetUrl)
        }
    }

    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = queryDraft,
                        onValueChange = { queryDraft = it },
                        placeholder = { Text("Search anything on internet (crops, fertilizer, weather, mandi)...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboard?.hide()
                                targetUrl = buildSearchUrl(queryDraft)
                                webViewRef?.loadUrl(targetUrl)
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("web_search_input")
                    )
                    Button(
                        onClick = {
                            keyboard?.hide()
                            targetUrl = buildSearchUrl(queryDraft)
                            webViewRef?.loadUrl(targetUrl)
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("web_search_go_button")
                    ) {
                        Text("Search")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = {
                            val q = queryDraft.ifBlank { "farming crop guide" }
                            targetUrl = "https://www.google.com/search?q=${Uri.encode(q)}"
                            webViewRef?.loadUrl(targetUrl)
                        },
                        leadingIcon = { Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Google") }
                    )
                    AssistChip(
                        onClick = {
                            val q = queryDraft.ifBlank { "plant nutrient deficiency foliar research" }
                            targetUrl = "https://scholar.google.com/scholar?q=${Uri.encode(q)}"
                            webViewRef?.loadUrl(targetUrl)
                        },
                        label = { Text("Google Scholar") }
                    )
                    AssistChip(
                        onClick = {
                            val q = queryDraft.ifBlank { "crop nutrient management ICAR" }
                            targetUrl = "https://www.google.com/search?q=${Uri.encode("site:icar.org.in $q")}"
                            webViewRef?.loadUrl(targetUrl)
                        },
                        label = { Text("ICAR Research") }
                    )
                    AssistChip(
                        onClick = {
                            val q = queryDraft.ifBlank { "crop nutrition deficiency" }
                            targetUrl = "https://www.google.com/search?q=${Uri.encode("site:fao.org $q")}"
                            webViewRef?.loadUrl(targetUrl)
                        },
                        label = { Text("FAO") }
                    )
                    AssistChip(
                        onClick = {
                            targetUrl = "https://agmarknet.gov.in"
                            webViewRef?.loadUrl(targetUrl)
                        },
                        label = { Text("Mandi Prices") }
                    )
                    AssistChip(
                        onClick = {
                            val q = queryDraft.ifBlank { "crop advisory" }
                            targetUrl = "https://en.wikipedia.org/w/index.php?search=${Uri.encode(q)}"
                            webViewRef?.loadUrl(targetUrl)
                        },
                        label = { Text("Wikipedia") }
                    )
                    AssistChip(
                        onClick = {
                            targetUrl = "https://www.google.com/search?q=${Uri.encode("weather forecast")}"
                            webViewRef?.loadUrl(targetUrl)
                        },
                        label = { Text("Weather") }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { webViewRef?.goBack() },
                            enabled = canGoBack
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back page"
                            )
                        }
                        IconButton(
                            onClick = { webViewRef?.goForward() },
                            enabled = canGoForward
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Forward page"
                            )
                        }
                        IconButton(
                            onClick = { webViewRef?.reload() }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reload page"
                            )
                        }
                    }

                    Text(
                        text = currentPageTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    )

                    IconButton(
                        onClick = {
                            val activeUrl = webViewRef?.url ?: targetUrl
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(activeUrl))
                                )
                            } catch (_: ActivityNotFoundException) {
                                // Ignore cleanly if no external browser is available
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open in external browser"
                        )
                    }
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            builtInZoomControls = true
                            displayZoomControls = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            allowFileAccess = false
                            allowContentAccess = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url?.toString().orEmpty()
                                return !(url.startsWith("https://") || url.startsWith("http://"))
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                currentPageTitle = view?.title?.takeIf { it.isNotBlank() } ?: "Internet Search"
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        loadUrl(targetUrl)
                        webViewRef = this
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("in_app_webview")
            )
        }
    }
}
