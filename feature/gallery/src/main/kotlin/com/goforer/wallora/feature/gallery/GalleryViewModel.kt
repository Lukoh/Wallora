package com.goforer.wallora.feature.gallery

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.goforer.wallora.core.domain.ManageBookmarksUseCase
import com.goforer.wallora.core.domain.ManageSearchHistoryUseCase
import com.goforer.wallora.core.domain.ObserveAuthSessionUseCase
import com.goforer.wallora.core.domain.SearchPhotosUseCase
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.model.Photo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GalleryUiState(
    val searchInput: String = DEFAULT_QUERY,
    val activeQuery: String = DEFAULT_QUERY,
    val portraitOnly: Boolean = true,
    val recentSearches: List<String> = emptyList(),
    val bookmarkedIds: Set<String> = emptySet(),
    val authSession: AuthSession = AuthSession(),
    val suggestedCategories: List<String> = listOf(
        "Minimal Wallpaper",
        "Aurora Sky",
        "Night City",
        "Ocean Wave",
        "Nature Forest",
        "Abstract Neon",
    ),
) {
    companion object {
        const val DEFAULT_QUERY = "Minimal Wallpaper"
    }
}

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val searchPhotosUseCase: SearchPhotosUseCase,
    private val manageSearchHistoryUseCase: ManageSearchHistoryUseCase,
    private val manageBookmarksUseCase: ManageBookmarksUseCase,
    observeAuthSessionUseCase: ObserveAuthSessionUseCase,
) : ViewModel() {

    private val activeQueryFlow = savedStateHandle.getStateFlow(
        key = KEY_ACTIVE_QUERY,
        initialValue = GalleryUiState.DEFAULT_QUERY,
    )
    private val searchInputFlow = MutableStateFlow(activeQueryFlow.value)
    private val portraitOnlyFlow = savedStateHandle.getStateFlow("gallery.portrait", true)

    private val searchHeaderFlow = combine(
        searchInputFlow,
        activeQueryFlow,
        portraitOnlyFlow,
    ) { input, activeQuery, portraitOnly ->
        Triple(input, activeQuery, portraitOnly)
    }

    val uiState: StateFlow<GalleryUiState> = combine(
        searchHeaderFlow,
        manageSearchHistoryUseCase.observe(),
        manageBookmarksUseCase.observeIds(),
        observeAuthSessionUseCase(),
    ) { (input, activeQuery, portraitOnly), history, bookmarkedIds, authSession ->
        GalleryUiState(
            searchInput = input,
            activeQuery = activeQuery,
            portraitOnly = portraitOnly,
            recentSearches = history,
            bookmarkedIds = bookmarkedIds,
            authSession = authSession,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GalleryUiState(),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val pagedPhotos: Flow<PagingData<Photo>> = combine(
        activeQueryFlow,
        portraitOnlyFlow,
    ) { query, portraitOnly ->
        query.trim() to portraitOnly
    }
        .filter { (query, _) -> query.isNotEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { (query, portraitOnly) ->
            searchPhotosUseCase(query = query, portraitOnly = portraitOnly)
        }
        .cachedIn(viewModelScope)

    fun onSearchInputChanged(newInput: String) {
        searchInputFlow.value = newInput
    }

    fun onSearchSubmitted(rawQuery: String) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return
        searchInputFlow.value = trimmed
        savedStateHandle[KEY_ACTIVE_QUERY] = trimmed
        viewModelScope.launch {
            manageSearchHistoryUseCase.save(trimmed)
        }
    }

    fun onTogglePortraitOnly() {
        savedStateHandle["gallery.portrait"] = !portraitOnlyFlow.value
    }

    fun onDeleteRecentSearch(query: String) {
        viewModelScope.launch {
            manageSearchHistoryUseCase.delete(query)
        }
    }

    fun onToggleBookmark(photo: Photo) {
        viewModelScope.launch {
            manageBookmarksUseCase.toggle(photo)
        }
    }

    companion object {
        private const val KEY_ACTIVE_QUERY = "gallery_active_query"
    }
}
