package com.runsocial.backend.data

import com.runsocial.backend.data.models.Users
import com.runsocial.backend.data.models.Runs
import com.runsocial.backend.data.models.Friendships
import io.ktor.server.config.*
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.transaction

object DatabaseFactory {
    fun init(config: ApplicationConfig) {
        val driverClassName = config.property("storage.driverClassName").getString()
        val jdbcURL = config.property("storage.jdbcURL").getString()
        val user = config.property("storage.user").getString()
        val password = config.property("storage.password").getString()
        
        val database = Database.connect(jdbcURL, driverClassName, user, password)
        
        transaction(database) {
            SchemaUtils.createMissingTablesAndColumns(
                Users,
                Runs,
                com.runsocial.backend.data.models.Meetings,
                com.runsocial.backend.data.models.Participants,
                com.runsocial.backend.data.models.PasswordResetTokens,
                Friendships,
                com.runsocial.backend.data.models.MeetingInvitations
            )
        }
    }

    suspend fun <T> dbQuery(block: suspend () -> T): T =
        newSuspendedTransaction(Dispatchers.IO) { block() }
}
