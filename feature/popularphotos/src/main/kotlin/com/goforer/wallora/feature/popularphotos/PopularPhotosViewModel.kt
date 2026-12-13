package com.goforer.wallora.feature.popularphotos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.goforer.wallora.core.domain.GetPopularPhotosUseCase
import com.goforer.wallora.core.domain.ManageBookmarksUseCase
import com.goforer.wallora.core.domain.ObserveAuthSessionUseCase
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.model.Photo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PopularPhotosViewModel @Inject constructor(
    getPopularPhotosUseCase: GetPopularPhotosUseCase,
    private val manageBookmarksUseCase: ManageBookmarksUseCase,
    observeAuthSessionUseCase: ObserveAuthSessionUseCase,
) : ViewModel() {

    val popularPhotos: Flow<PagingData<Photo>> =
        getPopularPhotosUseCase().cachedIn(viewModelScope)

    val bookmarkedIds: StateFlow<Set<String>> = manageBookmarksUseCase.observeIds()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    val authSession: StateFlow<AuthSession> = observeAuthSessionUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AuthSession(),
        )

    fun onToggleBookmark(photo: Photo) {
        viewModelScope.launch {
            manageBookmarksUseCase.toggle(photo)
        }
    }
}
