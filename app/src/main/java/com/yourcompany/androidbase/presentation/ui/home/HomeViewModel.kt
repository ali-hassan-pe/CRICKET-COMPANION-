package com.yourcompany.androidbase.presentation.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourcompany.androidbase.domain.usecase.sample.GetSampleDataUseCase
import com.yourcompany.androidbase.models.baseresponse.APIResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getSampleDataUseCase: GetSampleDataUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    init {
        loadSampleData()
    }

    fun loadSampleData() {
        viewModelScope.launch {
            getSampleDataUseCase(Unit).collect { result ->
                _state.update { it.copy(result = result) }
            }
        }
    }
}
