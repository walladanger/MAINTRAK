package com.maintrak.app.data.repository

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.firestore.FirebaseFirestore
import com.maintrak.app.data.local.dao.UserDao
import com.maintrak.app.domain.model.Department
import com.maintrak.app.domain.model.User
import com.maintrak.app.domain.model.UserRole
import com.maintrak.app.domain.repository.UserRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val dao: UserDao,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : UserRepository {

    private val usersCollection = firestore.collection("users")

    override fun getCurrentUser(): Flow<User?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) { trySend(null); close(); return@callbackFlow }
        val listener = usersCollection.document(uid).addSnapshotListener { snap, _ ->
            val user = snap?.data?.let { fromMap(it, snap.id) }
            trySend(user)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun getCurrentUserOnce(): User? {
        val uid = auth.currentUser?.uid ?: return null
        return dao.getUserByIdOnce(uid)
            ?: usersCollection.document(uid).get().await()
                .data?.let { fromMap(it, uid) }
                ?.also { dao.insertUser(it) }
    }

    override fun getAllUsers(): Flow<List<User>> = dao.getAllUsers()

    override suspend fun saveUser(user: User) {
        dao.insertUser(user)
        usersCollection.document(user.uid).set(user.toMap()).await()
    }

    override suspend fun updateFcmToken(uid: String, token: String) {
        dao.getUserByIdOnce(uid)?.let { dao.updateUser(it.copy(fcmToken = token)) }
        usersCollection.document(uid).update("fcmToken", token).await()
    }

    override suspend fun signIn(email: String, password: String): Result<User> = runCatching {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val uid = result.user?.uid ?: throw Exception("Authentication failed")
        val snap = usersCollection.document(uid).get().await()
        val user = snap.data?.let { fromMap(it, uid) } ?: throw Exception("User profile not found")
        dao.insertUser(user)
        user
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    override suspend fun reAuthenticate(email: String, password: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: throw Exception("Not logged in")
        val credential = EmailAuthProvider.getCredential(email, password)
        try {
            user.reauthenticate(credential).await()
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            throw Exception("Invalid credentials. Approval blocked.")
        }
    }

    override fun isLoggedIn(): Boolean = auth.currentUser != null
    override fun getFirebaseUid(): String? = auth.currentUser?.uid

    private fun User.toMap(): Map<String, Any?> = mapOf(
        "uid" to uid,
        "displayName" to displayName,
        "email" to email,
        "role" to role.name,
        "department" to department.name,
        "fcmToken" to fcmToken,
        "createdAt" to createdAt
    )

    private fun fromMap(map: Map<String, Any?>, uid: String): User = User(
        uid = uid,
        displayName = map["displayName"] as? String ?: "",
        email = map["email"] as? String ?: "",
        role = UserRole.valueOf(map["role"] as? String ?: "REPORTER"),
        department = Department.valueOf(map["department"] as? String ?: "MAINTENANCE"),
        fcmToken = map["fcmToken"] as? String,
        createdAt = map["createdAt"] as? Long ?: System.currentTimeMillis()
    )
}
