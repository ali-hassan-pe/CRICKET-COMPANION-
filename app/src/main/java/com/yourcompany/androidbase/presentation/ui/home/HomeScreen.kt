package com.yourcompany.androidbase.presentation.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.yourcompany.androidbase.models.baseresponse.APIResult
import com.yourcompany.androidbase.presentation.utils.translations.rememberTranslationManager
import com.yourcompany.androidbase.presentation.utils.translations.string

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val translations = rememberTranslationManager()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        when (val result = state.result) {
            is APIResult.Loading -> {
                if (result.isLoading) {
                    CircularProgressIndicator()
                }
            }
            is APIResult.Success -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = translations.string("app_name"),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    result.data?.message?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
            is APIResult.Error -> {
                Text(
                    text = result.message ?: translations.string("error_unknown"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
            null -> {
                Text(
                    text = translations.string("home_title"),
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }
    }
}
