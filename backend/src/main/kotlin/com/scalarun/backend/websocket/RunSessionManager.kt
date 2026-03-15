package com.scalarun.backend.websocket

import com.scalarun.backend.data.dao.UserDao
import com.scalarun.backend.data.models.ParticipantDto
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
    private data class UserIdentity(
        val userName: String,
        val avatarUrl: String?
    )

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
     * Кэш данных пользователя, чтобы не ходить в БД каждый раз.
     */
    private val userIdentityCache = ConcurrentHashMap<String, UserIdentity>()

    /**
     * Получить данные пользователя из кэша или БД.
     */
    private suspend fun resolveUserIdentity(userId: String): UserIdentity {
        return userIdentityCache.getOrPut(userId) {
            val user = userDao.findUserById(userId)
            UserIdentity(
                userName = user?.username ?: "Runner",
                avatarUrl = user?.avatarUrl
            )
        }
    }

    suspend fun join(meetingId: String, userId: String, session: WebSocketSession) {
        sessions.computeIfAbsent(meetingId) { ConcurrentHashMap.newKeySet() }
            .add(session)

        sessionUsers[session] = meetingId to userId

        val meetingParticipants = participants.computeIfAbsent(meetingId) {
            ConcurrentHashMap()
        }

        val userIdentity = resolveUserIdentity(userId)

        // Если участник уже был, просто помечаем онлайн
        val existing = meetingParticipants[userId]
        val nowIso = Instant.now().toString()

        val updated = (existing ?: ParticipantDto(
            userId = userId,
            userName = userIdentity.userName,
            avatarUrl = userIdentity.avatarUrl,
            joinedAt = nowIso
        )).copy(
            userName = userIdentity.userName,
            avatarUrl = userIdentity.avatarUrl,
            isOnline = true
        )

        meetingParticipants[userId] = updated
        broadcastParticipantsSnapshot(meetingId, meetingParticipants.values.toList())
    }

    fun leave(meetingId: String, session: WebSocketSession) {
        sessions[meetingId]?.remove(session)

        val (storedMeetingId, userId) = sessionUsers.remove(session) ?: (null to null)

        if (storedMeetingId != null && userId != null) {
            val meetingParticipants = participants[storedMeetingId]
            if (meetingParticipants != null) {
                val cachedIdentity = userIdentityCache[userId]
                meetingParticipants[userId] = meetingParticipants[userId]
                    ?.copy(isOnline = false)
                    ?: ParticipantDto(
                        userId = userId,
                        userName = cachedIdentity?.userName ?: "Runner",
                        avatarUrl = cachedIdentity?.avatarUrl,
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

        val userIdentity = resolveUserIdentity(userId)

        val existing = meetingParticipants[userId]
        val joinedAtIso = existing?.joinedAt ?: Instant.ofEpochMilli(update.timestamp).toString()

        val updated = (existing ?: ParticipantDto(
            userId = userId,
            userName = userIdentity.userName,
            avatarUrl = userIdentity.avatarUrl,
            joinedAt = joinedAtIso
        )).copy(
            userName = userIdentity.userName,
            avatarUrl = userIdentity.avatarUrl,
            currentLatitude = update.latitude,
            currentLongitude = update.longitude,
            distanceCovered = (update.distanceMeters ?: 0.0) / 1000.0, // Convert to KM
            isOnline = true
        )

        meetingParticipants[userId] = updated

        broadcastParticipantsSnapshot(meetingId, meetingParticipants.values.toList())
    }

    private suspend fun broadcastParticipantsSnapshot(
        meetingId: String,
        snapshot: List<ParticipantDto>
    ) {
        val json = Json.encodeToString(snapshot)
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
