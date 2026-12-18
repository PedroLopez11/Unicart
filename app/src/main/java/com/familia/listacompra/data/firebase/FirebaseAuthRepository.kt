package com.familia.listacompra.data.firebase

import com.familia.listacompra.data.model.User
import com.familia.listacompra.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository(private val auth: FirebaseAuth) : AuthRepository {

    override val currentUser: Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { state ->
            trySend(state.currentUser?.let { User(id = it.uid, email = it.email.orEmpty()) })
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.conflate().distinctUntilChanged()

    override suspend fun signIn(email: String, password: String) {
        firebaseCall { auth.signInWithEmailAndPassword(email, password).await() }
    }

    override suspend fun register(email: String, password: String) {
        firebaseCall { auth.createUserWithEmailAndPassword(email, password).await() }
    }

    override suspend fun sendPasswordReset(email: String) {
        firebaseCall { auth.sendPasswordResetEmail(email).await() }
    }

    override fun signOut() = auth.signOut()
}
