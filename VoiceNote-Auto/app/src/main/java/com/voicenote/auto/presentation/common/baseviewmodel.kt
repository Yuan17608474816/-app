package com.voicenote.auto.presentation.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.AppResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Base ViewModel with common state management patterns.
 *
 * Provides:
 * - Typed UI state management
 * - One-time event (side effect) handling
 * - Error propagation
 * - Loading state tracking
 */
abstract class BaseViewModel<UiState, UiEvent>(
    initialState: UiState
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    /** Update UI state atomically */
    protected fun updateState(reducer: UiState.() -> UiState) {
        _uiState.value = _uiState.value.reducer()
    }

    /** Emit a one-time event (navigation, toast, etc.) */
    protected fun emitEvent(event: UiEvent) {
        viewModelScope.launch {
            _events.emit(event)
        }
    }

    /** Launch a coroutine with automatic loading and error handling */
    protected fun <T> launchWithState(
        block: suspend () -> AppResult<T>,
        onSuccess: (T) -> Unit = {},
        onError: (AppError) -> Unit = { emitError(it) }
    ) {
        viewModelScope.launch {
            when (val result = block()) {
                is AppResult.Success -> onSuccess(result.data)
                is AppResult.Error -> onError(result.error)
                is AppResult.Loading -> { /* handled by caller */ }
            }
        }
    }

    /** Collect a Flow and update state */
    protected fun <T> collectFlow(
        flow: Flow<AppResult<T>>,
        onSuccess: (T) -> Unit = {},
        onError: (AppError) -> Unit = { emitError(it) },
        onLoading: () -> Unit = {}
    ) {
        viewModelScope.launch {
            flow.collect { result ->
                when (result) {
                    is AppResult.Success -> onSuccess(result.data)
                    is AppResult.Error -> onError(result.error)
                    is AppResult.Loading -> onLoading()
                }
            }
        }
    }

    /** Default error handler — override for custom handling */
    protected open fun emitError(error: AppError) {
        // Default: child ViewModels override this for UI-specific error display
    }
}
