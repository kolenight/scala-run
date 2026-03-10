package com.runsocial.app.data.repository

import com.runsocial.app.data.remote.api.FriendsApi
import com.runsocial.app.data.remote.dto.FriendDto
import com.runsocial.app.data.remote.dto.FriendRequestBody
import com.runsocial.app.data.remote.dto.FriendRequestDto
import com.runsocial.app.data.remote.dto.UserSearchDto
import com.runsocial.app.data.remote.dto.FriendProfileDto
import com.runsocial.app.domain.repository.FriendsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Singleton
class FriendsRepositoryImpl @Inject constructor(
    private val friendsApi: FriendsApi
) : FriendsRepository {

    private val _pendingRequestsCount = MutableStateFlow(0)
    override val pendingRequestsCount: Flow<Int> = _pendingRequestsCount.asStateFlow()

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    init {
        startPolling()
    }

    private fun startPolling() {
        repositoryScope.launch {
            while (true) {
                try {
                    refreshPendingCount()
                } catch (e: Exception) {
                    // Ignore polling errors
                }
                delay(30_000) // Poll every 30 seconds
            }
        }
    }

    private suspend fun refreshPendingCount() {
        val response = friendsApi.getPendingRequests()
        if (response.isSuccessful) {
            val count = response.body()?.size ?: 0
            _pendingRequestsCount.emit(count)
        }
    }

    override suspend fun getFriends(): Result<List<FriendDto>> {
        return try {
            val response = friendsApi.getFriends()
            if (response.isSuccessful) {
                Result.success(response.body() ?: emptyList())
            } else {
                Result.failure(Exception("Failed to fetch friends: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPendingRequests(): Result<List<FriendRequestDto>> {
        return try {
            val response = friendsApi.getPendingRequests()
            if (response.isSuccessful) {
                val requests = response.body() ?: emptyList()
                _pendingRequestsCount.tryEmit(requests.size)
                Result.success(requests)
            } else {
                Result.failure(Exception("Failed to fetch requests: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun searchUsers(query: String): Result<List<UserSearchDto>> {
        return try {
            val response = friendsApi.searchUsers(query)
            if (response.isSuccessful) {
                Result.success(response.body() ?: emptyList())
            } else {
                Result.failure(Exception("Search failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendFriendRequest(targetUserId: String): Result<Unit> {
        return try {
            val response = friendsApi.sendFriendRequest(FriendRequestBody(targetUserId))
            if (response.isSuccessful) {
                repositoryScope.launch { refreshPendingCount() }
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to send request: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun acceptRequest(requesterId: String): Result<Unit> {
        return try {
            val response = friendsApi.acceptRequest(requesterId)
            if (response.isSuccessful) {
                repositoryScope.launch { refreshPendingCount() }
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to accept: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun declineRequest(requesterId: String): Result<Unit> {
        return try {
            val response = friendsApi.declineRequest(requesterId)
            if (response.isSuccessful) {
                repositoryScope.launch { refreshPendingCount() }
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to decline: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun removeFriend(friendId: String): Result<Unit> {
        return try {
            val response = friendsApi.removeFriend(friendId)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to remove: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getFriendProfile(friendId: String): Result<FriendProfileDto> {
        return try {
            val response = friendsApi.getFriendProfile(friendId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to fetch profile: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
