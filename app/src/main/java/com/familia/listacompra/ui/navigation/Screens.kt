package com.familia.listacompra.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Pantallas de la app con los parámetros que necesita cada una. Son serializables para que
// Android pueda restaurar la pila si cierra la app en segundo plano.

/** Comprobando la sesión, o el error si no se ha podido comprobar. */
@Serializable
data object Start : NavKey

@Serializable
data object Login : NavKey

/** @property email lo que ya se hubiera escrito al iniciar sesión, para no repetirlo. */
@Serializable
data class Register(val email: String) : NavKey

@Serializable
data class FamilySetup(val userId: String) : NavKey

/** Inicio de quien ya tiene familia; siempre es la primera pantalla de la pila. */
@Serializable
data class Lists(val userId: String, val familyId: String) : NavKey

@Serializable
data class ListDetail(val familyId: String, val listId: String) : NavKey

@Serializable
data class Products(val familyId: String) : NavKey

/** Lector de códigos de barras con la cámara. */
@Serializable
data class Scanner(val familyId: String) : NavKey

@Serializable
data class FamilyMembers(val userId: String, val familyId: String) : NavKey

@Serializable
data class Profile(val userId: String, val familyId: String) : NavKey
