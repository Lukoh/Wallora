package com.goforer.wallora.feature.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goforer.wallora.core.domain.ManageWallpaperHistoryUseCase
import com.goforer.wallora.core.model.WallpaperHistoryLog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val manageWallpaperHistoryUseCase: ManageWallpaperHistoryUseCase,
) : ViewModel() {

    val logs: StateFlow<List<WallpaperHistoryLog>> =
        manageWallpaperHistoryUseCase.observeLogs().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun onClearHistory() {
        viewModelScope.launch {
            manageWallpaperHistoryUseCase.clearAll()
        }
    }
}
