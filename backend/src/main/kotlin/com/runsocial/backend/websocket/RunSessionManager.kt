package com.runsocial.backend.websocket

import com.runsocial.backend.data.dao.UserDao
import com.runsocial.backend.data.models.ParticipantDto
import io.ktor.websocket.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/**
 * DTO, который отправляет Android‑клиент через WebSocket.
 * Формат соответствует NetworkLocationPoint на клиенте.
 */
@Serializable
data class ClientLocationUpdate(
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val altitude: Double? = null,
    val speed: Float? = null,
    val distanceMeters: Double? = null
)

@Serializable
data class InstantInviteMessage(
    val type: String, // "INVITE", "ACCEPT", "DECLINE", "MEETING_CREATED"
    val initiatorId: String,
    val initiatorName: String? = null,
    val targetId: String? = null,
    val meetingId: String? = null
)

class RunSessionManager(private val userDao: UserDao) {

    /**
     * meetingId -> активные WebSocket‑сессии этого забега
     */
    private val sessions = ConcurrentHashMap<String, MutableSet<WebSocketSession>>()

    /**
     * meetingId -> (userId -> состояние участника)
     * Хранит последние координаты и онлайн‑статус.
     */
    private val participants =
        ConcurrentHashMap<String, MutableMap<String, ParticipantDto>>()

    /**
     * Обратная мапа, чтобы по сессии знать, какой пользователь и какая встреча.
     */
    private val sessionUsers =
        ConcurrentHashMap<WebSocketSession, Pair<String /* meetingId */, String /* userId */>>()

    /**
     * Кэш имён пользователей, чтобы не ходить в БД каждый раз.
     */
    private val userNameCache = ConcurrentHashMap<String, String>()

    /**
     * Получить имя пользователя из кэша или БД.
     */
    private suspend fun resolveUserName(userId: String): String {
        return userNameCache.getOrPut(userId) {
            userDao.findUserById(userId)?.username ?: "Runner"
        }
    }

    suspend fun join(meetingId: String, userId: String, session: WebSocketSession) {
        sessions.computeIfAbsent(meetingId) { ConcurrentHashMap.newKeySet() }
            .add(session)

        sessionUsers[session] = meetingId to userId

        val meetingParticipants = participants.computeIfAbsent(meetingId) {
            ConcurrentHashMap()
        }

        val userName = resolveUserName(userId)

        // Если участник уже был, просто помечаем онлайн
        val existing = meetingParticipants[userId]
        val nowIso = Instant.now().toString()

        val updated = (existing ?: ParticipantDto(
            userId = userId,
            userName = userName,
            avatarUrl = null,
            joinedAt = nowIso
        )).copy(
            userName = userName,
            isOnline = true
        )

        meetingParticipants[userId] = updated
    }

    fun leave(meetingId: String, session: WebSocketSession) {
        sessions[meetingId]?.remove(session)

        val (storedMeetingId, userId) = sessionUsers.remove(session) ?: (null to null)

        if (storedMeetingId != null && userId != null) {
            val meetingParticipants = participants[storedMeetingId]
            if (meetingParticipants != null) {
                meetingParticipants[userId] = meetingParticipants[userId]
                    ?.copy(isOnline = false)
                    ?: ParticipantDto(
                        userId = userId,
                        userName = userNameCache[userId] ?: "Runner",
                        avatarUrl = null,
                        isOnline = false,
                        joinedAt = Instant.now().toString()
                    )

                // Рассылаем обновленный список (с isOnline = false для покинувшего)
                val snapshot = meetingParticipants.values.toList()
                val json = Json.encodeToString(snapshot)
                
                // Кодируем в локальную переменную, чтобы отправить асинхронно
                // В корутине не получится, так как функцию нельзя сделать suspend, 
                // если она вызывается из блока finally
                sessions[storedMeetingId]?.forEach { activeSession ->
                    GlobalScope.launch {
                        try {
                            activeSession.send(Frame.Text(json))
                        } catch (e: Exception) {
                            // Игнорируем ошибки при отправке во время отключения
                        }
                    }
                }

                if (meetingParticipants.isEmpty()) {
                    participants.remove(storedMeetingId)
                }
            }
        }

        if (sessions[meetingId]?.isEmpty() == true) {
            sessions.remove(meetingId)
            participants.remove(meetingId)
        }
    }

    /**
     * Обработка входящего location‑update от клиента:
     * 1) парсим координаты
     * 2) обновляем состояние участника
     * 3) рассылаем всем клиентам актуальный список участников (List<ParticipantDto>)
     */
    suspend fun handleLocationUpdate(
        meetingId: String,
        userId: String,
        rawMessage: String
    ) {
        val update = try {
            Json.decodeFromString<ClientLocationUpdate>(rawMessage)
        } catch (e: Exception) {
            // Если не координаты, возможно это сообщение приглашения
            handleSocialMessage(meetingId, userId, rawMessage)
            return
        }

        val meetingParticipants = participants.computeIfAbsent(meetingId) {
            ConcurrentHashMap()
        }

        val userName = resolveUserName(userId)

        val existing = meetingParticipants[userId]
        val joinedAtIso = existing?.joinedAt ?: Instant.ofEpochMilli(update.timestamp).toString()

        val updated = (existing ?: ParticipantDto(
            userId = userId,
            userName = userName,
            avatarUrl = null,
            joinedAt = joinedAtIso
        )).copy(
            userName = userName,
            currentLatitude = update.latitude,
            currentLongitude = update.longitude,
            distanceCovered = (update.distanceMeters ?: 0.0) / 1000.0, // Convert to KM
            isOnline = true
        )

        meetingParticipants[userId] = updated

        val snapshot = meetingParticipants.values.toList()
        val json = Json.encodeToString(snapshot)

        // Рассылаем актуальный список всем клиентам встречи (включая отправителя)
        sessions[meetingId]?.forEach { session ->
            try {
                session.send(Frame.Text(json))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Обработка социальных сообщений (инвайты и т.д.)
     */
    private suspend fun handleSocialMessage(meetingId: String, userId: String, rawMessage: String) {
        val invite = try {
            Json.decodeFromString<InstantInviteMessage>(rawMessage)
        } catch (e: Exception) {
            return
        }

        // Если есть targetId, отправляем персонально ему
        if (invite.targetId != null) {
            sessions[meetingId]?.forEach { session ->
                val sessionPair = sessionUsers[session]
                if (sessionPair?.second == invite.targetId) {
                    try {
                        session.send(Frame.Text(rawMessage))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        } else {
            // Иначе рассылаем всем (например MEETING_CREATED)
            sessions[meetingId]?.forEach { session ->
                try {
                    session.send(Frame.Text(rawMessage))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
