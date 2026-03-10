package com.runsocial.app.data.remote.api

import com.runsocial.app.data.remote.dto.FriendDto
import com.runsocial.app.data.remote.dto.FriendRequestBody
import com.runsocial.app.data.remote.dto.FriendRequestDto
import com.runsocial.app.data.remote.dto.UserSearchDto
import com.runsocial.app.data.remote.dto.FriendProfileDto
import retrofit2.Response
import retrofit2.http.*

interface FriendsApi {

    @GET("api/friends")
    suspend fun getFriends(): Response<List<FriendDto>>

    @GET("api/friends/requests")
    suspend fun getPendingRequests(): Response<List<FriendRequestDto>>

    @GET("api/friends/search")
    suspend fun searchUsers(@Query("q") query: String): Response<List<UserSearchDto>>

    @POST("api/friends/request")
    suspend fun sendFriendRequest(@Body body: FriendRequestBody): Response<Unit>

    @POST("api/friends/{id}/accept")
    suspend fun acceptRequest(@Path("id") userId: String): Response<Unit>

    @POST("api/friends/{id}/decline")
    suspend fun declineRequest(@Path("id") userId: String): Response<Unit>

    @DELETE("api/friends/{id}")
    suspend fun removeFriend(@Path("id") userId: String): Response<Unit>

    @GET("api/friends/{id}/profile")
    suspend fun getFriendProfile(@Path("id") userId: String): Response<FriendProfileDto>
}
