package com.familia.listacompra.data

import com.familia.listacompra.data.firebase.FirebaseAuthRepository
import com.familia.listacompra.data.firebase.FirestoreFamilyRepository
import com.familia.listacompra.data.firebase.FirestoreProductRepository
import com.familia.listacompra.data.firebase.FirestoreShoppingListRepository
import com.familia.listacompra.data.repository.AuthRepository
import com.familia.listacompra.data.repository.FamilyRepository
import com.familia.listacompra.data.repository.ProductRepository
import com.familia.listacompra.data.repository.ShoppingListRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/** Dependencias que necesitan los ViewModels. */
interface AppContainer {
    val authRepository: AuthRepository
    val familyRepository: FamilyRepository
    val productRepository: ProductRepository
    val shoppingListRepository: ShoppingListRepository
}

/** Implementación real, con Firebase Authentication y Cloud Firestore. */
class FirebaseAppContainer : AppContainer {
    // Firestore guarda una copia local por defecto: la app sigue funcionando sin cobertura
    // y sincroniza los cambios al recuperarla.
    private val firestore = FirebaseFirestore.getInstance()

    override val authRepository = FirebaseAuthRepository(FirebaseAuth.getInstance())
    override val familyRepository = FirestoreFamilyRepository(firestore)
    override val productRepository = FirestoreProductRepository(firestore)
    override val shoppingListRepository = FirestoreShoppingListRepository(firestore)
}
