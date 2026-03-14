package com.scalarun.app.data.remote.websocket

import android.util.Log
import com.scalarun.app.data.remote.dto.NetworkLocationPoint
import com.scalarun.app.domain.model.Participant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.*
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RunningSessionSocket @Inject constructor(
    private val client: OkHttpClient,
    private val gson: com.google.gson.Gson
) {
    private var webSocket: WebSocket? = null
    @Volatile
    private var pendingLocationPayload: String? = null
    private val _participants = MutableStateFlow<List<Participant>>(emptyList())
    val participants: StateFlow<List<Participant>> = _participants.asStateFlow()

    private val _socialMessages = MutableStateFlow<String?>(null)
    val socialMessages: StateFlow<String?> = _socialMessages.asStateFlow()

    fun connect(meetingId: String, token: String) {
        if (webSocket != null) return // Already connected

        val request = Request.Builder()
            .url("wss://scala-run-production.up.railway.app/ws/run-session/$meetingId")
            .addHeader("Authorization", "Bearer $token")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d("RunningSocket", "Connected to session $meetingId")
                pendingLocationPayload?.let { payload ->
                    if (webSocket.send(payload)) {
                        pendingLocationPayload = null
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    if (text.startsWith("[")) {
                        // Expecting a list of participants
                        val typeToken = object : com.google.gson.reflect.TypeToken<List<com.scalarun.app.data.remote.dto.ParticipantDto>>() {}.type
                        val dtos: List<com.scalarun.app.data.remote.dto.ParticipantDto> = gson.fromJson(text, typeToken)
                        
                        val domainParticipants = dtos.map { dto ->
                            Participant(
                                userId = dto.userId,
                                userName = dto.userName,
                                avatarUrl = dto.avatarUrl,
                                currentLocation = if (dto.currentLatitude != null && dto.currentLongitude != null) {
                                    com.scalarun.app.domain.model.LatLng(dto.currentLatitude, dto.currentLongitude)
                                } else null,
                                distanceCovered = dto.distanceCovered,
                                isOnline = dto.isOnline
                            )
                        }
                        _participants.value = domainParticipants
                    } else {
                        // Single message (presumably InstantInviteMessage)
                        _socialMessages.value = text
                    }
                } catch (e: Exception) {
                    Log.e("RunningSocket", "Failed to parse message: ${e.message}")
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.d("RunningSocket", "Closed: $reason")
                _participants.value = emptyList()
                this@RunningSessionSocket.webSocket = null
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e("RunningSocket", "Error: ${t.message}")
                _participants.value = emptyList()
                this@RunningSessionSocket.webSocket = null
            }
        })
    }

    fun sendLocation(location: NetworkLocationPoint) {
        val json = gson.toJson(location)
        val wasSent = webSocket?.send(json) == true
        if (!wasSent) {
            pendingLocationPayload = json
        }
    }

    fun sendMessage(text: String) {
        webSocket?.send(text)
    }

    fun disconnect() {
        webSocket?.close(1000, "User left")
        webSocket = null
        pendingLocationPayload = null
        _participants.value = emptyList()
    }
}
