package com.maintrak.app.di

import com.maintrak.app.data.repository.EquipmentRepositoryImpl
import com.maintrak.app.data.repository.EventRepositoryImpl
import com.maintrak.app.data.repository.NotificationRepositoryImpl
import com.maintrak.app.data.repository.UserRepositoryImpl
import com.maintrak.app.domain.repository.EquipmentRepository
import com.maintrak.app.domain.repository.EventRepository
import com.maintrak.app.domain.repository.NotificationRepository
import com.maintrak.app.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds @Singleton
    abstract fun bindEquipmentRepository(impl: EquipmentRepositoryImpl): EquipmentRepository

    @Binds @Singleton
    abstract fun bindEventRepository(impl: EventRepositoryImpl): EventRepository

    @Binds @Singleton
    abstract fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository

    @Binds @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository
}
