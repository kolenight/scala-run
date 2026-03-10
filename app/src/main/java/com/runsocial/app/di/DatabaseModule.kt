package com.runsocial.app.di

import android.content.Context
import androidx.room.Room
import com.runsocial.app.data.local.db.RunSocialDatabase
import com.runsocial.app.data.local.db.dao.AchievementDao
import com.runsocial.app.data.local.db.dao.GhostDao
import com.runsocial.app.data.local.db.dao.RunDao
import com.runsocial.app.data.local.db.dao.UserDao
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
    fun provideDatabase(@ApplicationContext context: Context): RunSocialDatabase {
        return Room.databaseBuilder(
            context,
            RunSocialDatabase::class.java,
            "runsocial_database"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    @Singleton
    fun provideRunDao(database: RunSocialDatabase): RunDao = database.runDao()

    @Provides
    @Singleton
    fun provideUserDao(database: RunSocialDatabase): UserDao = database.userDao()

    @Provides
    @Singleton
    fun provideGhostDao(database: RunSocialDatabase): GhostDao = database.ghostDao()

    @Provides
    @Singleton
    fun provideAchievementDao(database: RunSocialDatabase): AchievementDao = database.achievementDao()
}
