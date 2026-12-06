package com.example.lupa.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.lupa.domain.model.DownloadState

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onModelReady: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.isReady) {
        if (state.isReady) {
            onModelReady()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Добро пожаловать в «Лупу»",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Для работы офлайн-перевода по касанию необходимо загрузить языковую модель (англ -> рус). Это потребуется сделать только один раз.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))

        when (val ds = state.downloadState) {
            is DownloadState.Idle -> {
                Button(onClick = { viewModel.downloadModels() }) {
                    Text(text = "Загрузить языковую модель")
                }
            }
            is DownloadState.Downloading -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Загрузка языковой модели...")
                }
            }
            is DownloadState.Ready -> {
                Text(text = "Языковая модель загружена!", color = MaterialTheme.colorScheme.primary)
            }
            is DownloadState.Failed -> {
                Text(text = "Ошибка: ${ds.reason}", color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { viewModel.downloadModels() }) {
                    Text(text = "Повторить попытку")
                }
            }
        }
    }
}
