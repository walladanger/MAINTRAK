package com.maintrak.app.domain.repository

import com.maintrak.app.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun getCurrentUser(): Flow<User?>
    suspend fun getCurrentUserOnce(): User?
    fun getAllUsers(): Flow<List<User>>
    suspend fun saveUser(user: User)
    suspend fun updateFcmToken(uid: String, token: String)
    suspend fun signIn(email: String, password: String): Result<User>
    suspend fun signOut()
    suspend fun reAuthenticate(email: String, password: String): Result<Unit>
    fun isLoggedIn(): Boolean
    fun getFirebaseUid(): String?
}
