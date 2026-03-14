package com.scalarun.backend.data.dao

import com.scalarun.backend.data.DatabaseFactory.dbQuery
import com.scalarun.backend.data.models.User
import com.scalarun.backend.data.models.Users
import org.jetbrains.exposed.sql.*
import java.util.*

class UserDao {
    suspend fun createUser(email: String, username: String, passwordHash: String): User? = dbQuery {
        val insertStatement = Users.insert {
            it[Users.id] = UUID.randomUUID()
            it[Users.email] = email
            it[Users.username] = username
            it[Users.passwordHash] = passwordHash
        }
        
        insertStatement.resultedValues?.singleOrNull()?.let(::rowToUser)
    }

    suspend fun findUserByEmail(email: String): User? = dbQuery {
        Users.selectAll()
            .where { Users.email eq email }
            .map(::rowToUser)
            .singleOrNull()
    }

    suspend fun findUserByUsername(username: String): User? = dbQuery {
        Users.selectAll()
            .where { Users.username eq username }
            .map(::rowToUser)
            .singleOrNull()
    }

    suspend fun findUserById(id: String): User? = dbQuery {
        Users.selectAll()
            .where { Users.id eq UUID.fromString(id) }
            .map(::rowToUser)
            .singleOrNull()
    }

    private fun rowToUser(row: ResultRow): User {
        return User(
            id = row[Users.id].toString(),
            email = row[Users.email],
            username = row[Users.username],
            avatarUrl = row[Users.avatarUrl]
        )
    }
    
    suspend fun getPasswordHash(email: String): String? = dbQuery {
        Users.select(Users.passwordHash)
            .where { Users.email eq email }
            .map { it[Users.passwordHash] }
            .singleOrNull()
    }

    suspend fun getPasswordHashById(id: String): String? = dbQuery {
        Users.select(Users.passwordHash)
            .where { Users.id eq UUID.fromString(id) }
            .map { it[Users.passwordHash] }
            .singleOrNull()
    }

    suspend fun updatePassword(id: String, newHash: String): Boolean = dbQuery {
        Users.update({ Users.id eq UUID.fromString(id) }) {
            it[Users.passwordHash] = newHash
        } > 0
    }

    suspend fun updateEmail(id: String, newEmail: String): Boolean = dbQuery {
        // Check if email is already taken by another user
        val existing = Users.selectAll()
            .where { (Users.email eq newEmail) and (Users.id neq UUID.fromString(id)) }
            .singleOrNull()
        
        if (existing != null) return@dbQuery false

        Users.update({ Users.id eq UUID.fromString(id) }) {
            it[Users.email] = newEmail
        } > 0
    }


    suspend fun updateAvatar(id: String, avatarUrl: String?): Boolean = dbQuery {
        Users.update({ Users.id eq UUID.fromString(id) }) {
            it[Users.avatarUrl] = avatarUrl
        } > 0
    }

    suspend fun searchUsers(query: String, limit: Int = 20): List<User> = dbQuery {
        Users.selectAll()
            .where {
                (Users.username.lowerCase() like "%${query.lowercase()}%") or
                (Users.email.lowerCase() like "%${query.lowercase()}%")
            }
            .limit(limit)
            .map(::rowToUser)
    }

}
