package com.maintrak.app.di

import android.content.Context
import androidx.room.Room
import com.maintrak.app.data.local.AppDatabase
import com.maintrak.app.data.local.dao.EquipmentDao
import com.maintrak.app.data.local.dao.EventDao
import com.maintrak.app.data.local.dao.UserDao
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
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "maintrak.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideEquipmentDao(db: AppDatabase): EquipmentDao = db.equipmentDao()
    @Provides fun provideEventDao(db: AppDatabase): EventDao = db.eventDao()
    @Provides fun provideUserDao(db: AppDatabase): UserDao = db.userDao()
}
