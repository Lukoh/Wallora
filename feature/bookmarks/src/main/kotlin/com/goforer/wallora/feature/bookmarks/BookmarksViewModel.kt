package com.goforer.wallora.feature.bookmarks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goforer.wallora.core.domain.ManageBookmarksUseCase
import com.goforer.wallora.core.domain.ObserveUserSettingsUseCase
import com.goforer.wallora.core.model.AutoWallpaperInterval
import com.goforer.wallora.core.model.AutoWallpaperSource
import com.goforer.wallora.core.model.Photo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookmarksUiState(
    val photos: List<Photo> = emptyList(),
    val portraitOnly: Boolean = false,
    val isBookmarkAutoWallpaperActive: Boolean = false,
    val autoIntervalLabel: String = "",
)

@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val manageBookmarksUseCase: ManageBookmarksUseCase,
    observeUserSettingsUseCase: ObserveUserSettingsUseCase,
) : ViewModel() {

    private val portraitOnlyFlow = MutableStateFlow(false)

    val uiState: StateFlow<BookmarksUiState> = combine(
        manageBookmarksUseCase.observePhotos(),
        portraitOnlyFlow,
        observeUserSettingsUseCase(),
    ) { photos, portraitOnly, settings ->
        val filtered = if (portraitOnly) {
            photos.filter { it.isPortraitWallpaperReady }
        } else {
            photos
        }
        val autoActive = settings.autoWallpaperInterval != AutoWallpaperInterval.OFF &&
            settings.autoWallpaperSource == AutoWallpaperSource.BOOKMARKS_FIRST

        BookmarksUiState(
            photos = filtered,
            portraitOnly = portraitOnly,
            isBookmarkAutoWallpaperActive = autoActive,
            autoIntervalLabel = settings.autoWallpaperInterval.label,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BookmarksUiState(),
    )

    fun onTogglePortraitFilter() {
        portraitOnlyFlow.value = !portraitOnlyFlow.value
    }

    fun onRemoveBookmark(photoId: String) {
        viewModelScope.launch {
            manageBookmarksUseCase.remove(photoId)
        }
    }

    fun onClearAllBookmarks() {
        viewModelScope.launch {
            manageBookmarksUseCase.clearAll()
        }
    }
}
