package com.example.lupa.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.lupa.domain.model.DownloadState
import com.example.lupa.domain.model.TranslationMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки и языки") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Translation Mode Card
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Режим перевода",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Online Mode Button
                        val isOnline = state.translationMode == TranslationMode.ONLINE
                        if (isOnline) {
                            Button(
                                onClick = { viewModel.setTranslationMode(TranslationMode.ONLINE) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.Cloud, contentDescription = null)
                                Spacer(modifier = Modifier.padding(start = 8.dp))
                                Text("Онлайн (Максимальное качество)")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { viewModel.setTranslationMode(TranslationMode.ONLINE) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.Cloud, contentDescription = null)
                                Spacer(modifier = Modifier.padding(start = 8.dp))
                                Text("Онлайн (Максимальное качество)")
                            }
                        }

                        // Offline Medium Opus-MT Button
                        val isMedium = state.translationMode == TranslationMode.OFFLINE_MEDIUM
                        if (isMedium) {
                            Button(
                                onClick = { viewModel.setTranslationMode(TranslationMode.OFFLINE_MEDIUM) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.Storage, contentDescription = null)
                                Spacer(modifier = Modifier.padding(start = 8.dp))
                                Text("Офлайн: Opus-MT (~180 МБ)")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { viewModel.setTranslationMode(TranslationMode.OFFLINE_MEDIUM) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.Storage, contentDescription = null)
                                Spacer(modifier = Modifier.padding(start = 8.dp))
                                Text("Офлайн: Opus-MT (~180 МБ)")
                            }
                        }

                        // Offline Light ML Kit Button
                        val isLight = state.translationMode == TranslationMode.OFFLINE_LIGHT
                        if (isLight) {
                            Button(
                                onClick = { viewModel.setTranslationMode(TranslationMode.OFFLINE_LIGHT) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.OfflineBolt, contentDescription = null)
                                Spacer(modifier = Modifier.padding(start = 8.dp))
                                Text("Офлайн: ML Kit (~30 МБ)")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { viewModel.setTranslationMode(TranslationMode.OFFLINE_LIGHT) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.OfflineBolt, contentDescription = null)
                                Spacer(modifier = Modifier.padding(start = 8.dp))
                                Text("Офлайн: ML Kit (~30 МБ)")
                            }
                        }
                    }

                    Text(
                        text = when (state.translationMode) {
                            TranslationMode.ONLINE -> "Идеальный литературный перевод + словарные значения слов."
                            TranslationMode.OFFLINE_MEDIUM -> "Средняя офлайн-нейросеть (~180 МБ) с отличным качеством художественного текста."
                            TranslationMode.OFFLINE_LIGHT -> "Базовая офлайн-модель Google ML Kit (~30 МБ)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Opus-MT Model Download Card (~180MB)
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Офлайн-модель Opus-MT (~180 МБ)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Рекомендуемая офлайн-нейросеть для качественного чтения литературы.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Статус:",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = if (state.isOpusDownloaded) "Загружена (Готова)" else "Не загружена",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.isOpusDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }

                    when (val ds = state.opusDownloadState) {
                        is DownloadState.Downloading -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(
                                    progress = { ds.progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Скачивание Opus-MT (${(ds.progress * 100).toInt()}%)...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        is DownloadState.Failed -> {
                            Text(
                                text = ds.reason,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        else -> {}
                    }

                    Button(
                        onClick = { viewModel.downloadOpusModel() },
                        enabled = !state.isOpusDownloaded,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (state.isOpusDownloaded) Icons.Default.Check else Icons.Default.Download,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.padding(start = 8.dp))
                        Text(if (state.isOpusDownloaded) "Opus-MT уже загружена" else "Скачать Opus-MT (~180 МБ)")
                    }
                }
            }

            // ML Kit Model Download Card (~30MB)
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Офлайн-модель ML Kit (~30 МБ)",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Button(
                        onClick = { viewModel.downloadModel() },
                        enabled = !state.isModelDownloaded,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (state.isModelDownloaded) Icons.Default.Check else Icons.Default.Download,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.padding(start = 8.dp))
                        Text(if (state.isModelDownloaded) "ML Kit уже загружена" else "Скачать ML Kit (~30 МБ)")
                    }
                }
            }
        }
    }
}
