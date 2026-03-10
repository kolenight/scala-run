package com.runsocial.app.domain.repository

import com.runsocial.app.data.remote.dto.FriendDto
import com.runsocial.app.data.remote.dto.FriendRequestDto
import com.runsocial.app.data.remote.dto.UserSearchDto
import com.runsocial.app.data.remote.dto.FriendProfileDto
import kotlinx.coroutines.flow.Flow

interface FriendsRepository {

    val pendingRequestsCount: Flow<Int>
    
    suspend fun getFriends(): Result<List<FriendDto>>

    suspend fun getPendingRequests(): Result<List<FriendRequestDto>>

    suspend fun searchUsers(query: String): Result<List<UserSearchDto>>

    suspend fun sendFriendRequest(targetUserId: String): Result<Unit>

    suspend fun acceptRequest(requesterId: String): Result<Unit>

    suspend fun declineRequest(requesterId: String): Result<Unit>

    suspend fun removeFriend(friendId: String): Result<Unit>

    suspend fun getFriendProfile(friendId: String): Result<FriendProfileDto>
}
