package com.scalarun.app.di

import android.content.Context
import androidx.room.Room
import com.scalarun.app.data.local.db.ScalaRunDatabase
import com.scalarun.app.data.local.db.dao.AchievementDao
import com.scalarun.app.data.local.db.dao.GhostDao
import com.scalarun.app.data.local.db.dao.RunDao
import com.scalarun.app.data.local.db.dao.UserDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ScalaRunDatabase {
        return Room.databaseBuilder(
            context,
            ScalaRunDatabase::class.java,
            "scalarun_database"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    @Singleton
    fun provideRunDao(database: ScalaRunDatabase): RunDao = database.runDao()

    @Provides
    @Singleton
    fun provideUserDao(database: ScalaRunDatabase): UserDao = database.userDao()

    @Provides
    @Singleton
    fun provideGhostDao(database: ScalaRunDatabase): GhostDao = database.ghostDao()

    @Provides
    @Singleton
    fun provideAchievementDao(database: ScalaRunDatabase): AchievementDao = database.achievementDao()
}
