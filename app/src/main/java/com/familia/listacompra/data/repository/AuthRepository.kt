package com.familia.listacompra.data.repository

import com.familia.listacompra.data.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    /** Usuario con la sesión iniciada, o null si no hay ninguno. */
    val currentUser: Flow<User?>

    suspend fun signIn(email: String, password: String)

    suspend fun register(email: String, password: String)

    suspend fun sendPasswordReset(email: String)

    fun signOut()
}
