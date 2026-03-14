package com.scalarun.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.scalarun.app.data.local.db.dao.AchievementDao
import com.scalarun.app.data.local.db.dao.GhostDao
import com.scalarun.app.data.local.db.dao.RunDao
import com.scalarun.app.data.local.db.dao.UserDao
import com.scalarun.app.data.local.entity.AchievementEntity
import com.scalarun.app.data.local.entity.GhostTrackEntity
import com.scalarun.app.data.local.entity.RunEntity
import com.scalarun.app.data.local.entity.UserEntity

@Database(
    entities = [
        RunEntity::class,
        UserEntity::class,
        GhostTrackEntity::class,
        AchievementEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ScalaRunDatabase : RoomDatabase() {
    
    abstract fun runDao(): RunDao
    abstract fun userDao(): UserDao
    abstract fun ghostDao(): GhostDao
    abstract fun achievementDao(): AchievementDao
}
