package com.example.lupa.ui.reader

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    onBackClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.errorMessage, state.successMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        state.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = state.book?.title ?: "Читалка", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (!state.isLoading && state.totalPages > 0) {
                Surface(
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.previousPage() },
                            enabled = state.currentPage > 1
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Предыдущая страница")
                        }
                        Text(
                            text = "Страница ${state.currentPage} из ${state.totalPages}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = { viewModel.nextPage() },
                            enabled = state.currentPage < state.totalPages
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Следующая страница")
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                val currentPageHtml = state.pages.getOrNull(state.currentPage - 1) ?: "<p></p>"

                AndroidView(
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = true
                            settings.allowContentAccess = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            isVerticalScrollBarEnabled = false
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            webViewClient = WebViewClient()

                            addJavascriptInterface(
                                LupaJsBridge { word, sentence ->
                                    viewModel.onWordTapped(word, sentence)
                                },
                                "LupaBridge"
                            )
                        }
                    },
                    update = { webView ->
                        val pageKey = "${state.book?.id}_${state.currentPage}"
                        val currentTag = webView.tag as? String

                        if (currentTag != pageKey) {
                            webView.tag = pageKey

                            val baseUrl = if (state.bookBaseUrl.isNotBlank()) {
                                state.bookBaseUrl
                            } else {
                                "file:///android_asset/"
                            }

                            val htmlContent = """
                                <!DOCTYPE html>
                                <html>
                                <head>
                                <meta charset="utf-8">
                                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                                <style>
                                    body {
                                        font-family: Georgia, serif;
                                        font-size: 20px;
                                        line-height: 1.8;
                                        color: #2b2b2b;
                                        padding: 24px;
                                        margin: 0;
                                        background-color: #fbf9f6;
                                        word-wrap: break-word;
                                        overflow-wrap: break-word;
                                    }
                                    img, svg, figure {
                                        max-width: 100% !important;
                                        height: auto !important;
                                        display: block;
                                        margin: 16px auto;
                                    }
                                    h1, h2, h3 {
                                        font-family: sans-serif;
                                        color: #1a5276;
                                        text-align: center;
                                        margin-top: 32px;
                                        margin-bottom: 20px;
                                    }
                                    p {
                                        margin-bottom: 20px;
                                        text-align: justify;
                                        text-indent: 28px;
                                    }
                                    a {
                                        color: #1a5276;
                                        text-decoration: underline;
                                    }
                                </style>
                                <script>
                                    document.addEventListener('click', function(e) {
                                        if (e.target.closest('a')) {
                                            return;
                                        }
                                        let range = document.caretRangeFromPoint ? document.caretRangeFromPoint(e.clientX, e.clientY) : null;
                                        if (range && range.startContainer.nodeType === Node.TEXT_NODE) {
                                            let text = range.startContainer.textContent;
                                            let offset = range.startOffset;
                                            let words = text.split(/\s+/);
                                            let currentLen = 0;
                                            let clickedWord = "";
                                            for (let w of words) {
                                                currentLen += w.length + 1;
                                                if (offset <= currentLen) {
                                                    clickedWord = w.replace(/[^a-zA-Z]/g, '');
                                                    break;
                                                }
                                            }
                                            if (!clickedWord && words.length > 0) {
                                                clickedWord = words[0].replace(/[^a-zA-Z]/g, '');
                                            }
                                            let sentence = range.startContainer.parentElement ? range.startContainer.parentElement.innerText : text;
                                            if (clickedWord && window.LupaBridge) {
                                                window.LupaBridge.onWordSelected(clickedWord, sentence);
                                            }
                                        }
                                    });
                                </script>
                                </head>
                                <body>
                                $currentPageHtml
                                </body>
                                </html>
                            """.trimIndent()

                            webView.loadDataWithBaseURL(baseUrl, htmlContent, "text/html; charset=utf-8", "UTF-8", null)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            state.activeTranslation?.let { (wordDto, sentenceDto) ->
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Слово: ${wordDto.text} — ${wordDto.translatedText}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (wordDto.alternativeTranslations.isNotEmpty()) {
                            Text(
                                text = "Другие значения в словаре:",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            wordDto.alternativeTranslations.forEach { alt ->
                                Text(
                                    text = "• $alt",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Предложение: ${sentenceDto.text}",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Перевод: ${sentenceDto.translatedText}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { viewModel.dismissTranslation() },
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Text("Закрыть")
                            }
                            Button(onClick = {
                                viewModel.saveCurrentTranslation()
                            }) {
                                Text("Сохранить")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Surface(
    tonalElevation: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        tonalElevation = tonalElevation,
        content = content
    )
}
