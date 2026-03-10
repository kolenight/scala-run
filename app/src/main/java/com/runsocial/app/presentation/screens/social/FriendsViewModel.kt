package com.runsocial.app.presentation.screens.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runsocial.app.data.remote.dto.FriendDto
import com.runsocial.app.data.remote.dto.FriendRequestDto
import com.runsocial.app.data.remote.dto.UserSearchDto
import com.runsocial.app.domain.repository.FriendsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FriendsUiState(
    val friends: List<FriendDto> = emptyList(),
    val pendingRequests: List<FriendRequestDto> = emptyList(),
    val searchResults: List<UserSearchDto> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val selectedTab: Int = 0,
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class FriendsViewModel @Inject constructor(
    private val friendsRepository: FriendsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FriendsUiState())
    val uiState: StateFlow<FriendsUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        loadFriends()
        loadPendingRequests()
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun loadFriends() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            friendsRepository.getFriends()
                .onSuccess { friends ->
                    _uiState.update { it.copy(friends = friends, isLoading = false) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message, isLoading = false) }
                }
        }
    }

    fun loadPendingRequests() {
        viewModelScope.launch {
            friendsRepository.getPendingRequests()
                .onSuccess { requests ->
                    _uiState.update { it.copy(pendingRequests = requests) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message) }
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }

        // Debounce search
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            if (query.isNotBlank() && query.length >= 2) {
                searchUsers(query)
            } else {
                _uiState.update { it.copy(searchResults = emptyList()) }
            }
        }
    }

    private fun searchUsers(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            friendsRepository.searchUsers(query)
                .onSuccess { results ->
                    _uiState.update { it.copy(searchResults = results, isLoading = false) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message, isLoading = false) }
                }
        }
    }

    fun sendFriendRequest(userId: String) {
        viewModelScope.launch {
            friendsRepository.sendFriendRequest(userId)
                .onSuccess {
                    // Update search results to show pending status
                    _uiState.update { state ->
                        state.copy(
                            searchResults = state.searchResults.map { user ->
                                if (user.id == userId) user.copy(friendshipStatus = "PENDING") else user
                            }
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message) }
                }
        }
    }

    fun acceptRequest(requesterId: String) {
        viewModelScope.launch {
            friendsRepository.acceptRequest(requesterId)
                .onSuccess {
                    loadFriends()
                    loadPendingRequests()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message) }
                }
        }
    }

    fun declineRequest(requesterId: String) {
        viewModelScope.launch {
            friendsRepository.declineRequest(requesterId)
                .onSuccess {
                    loadPendingRequests()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message) }
                }
        }
    }

    fun removeFriend(friendId: String) {
        viewModelScope.launch {
            friendsRepository.removeFriend(friendId)
                .onSuccess {
                    loadFriends()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message) }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }
}
