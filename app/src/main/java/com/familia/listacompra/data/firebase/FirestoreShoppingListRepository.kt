package com.familia.listacompra.data.firebase

import com.familia.listacompra.data.model.ProductCategory
import com.familia.listacompra.data.model.ShoppingItem
import com.familia.listacompra.data.model.ShoppingList
import com.familia.listacompra.data.model.normalized
import com.familia.listacompra.data.repository.ShoppingListRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Documentos que usa:
 * - `families/{familyId}/lists/{listId}`: `name`, `createdAt` y `createdBy`
 * - `families/{familyId}/lists/{listId}/items/{itemId}`: `name`, `supermarket`, `brand`,
 *   `category`, `quantity` y `checked`
 */
class FirestoreShoppingListRepository(
    private val firestore: FirebaseFirestore,
) : ShoppingListRepository {

    private fun list(familyId: String, listId: String) =
        firestore.listsCollection(familyId).document(listId)

    private fun items(familyId: String, listId: String) =
        list(familyId, listId).collection("items")

    override fun observeLists(familyId: String): Flow<List<ShoppingList>> =
        firestore.listsCollection(familyId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshotFlow()
            .map { snapshot -> snapshot.documents.map { it.toShoppingList() } }

    override suspend fun fetchLists(familyId: String): List<ShoppingList> = firebaseCall {
        firestore.listsCollection(familyId).get(Source.SERVER).await()
            .documents.map { it.toShoppingList() }
    }

    override fun observeList(familyId: String, listId: String): Flow<ShoppingList?> =
        list(familyId, listId).snapshotFlow()
            .map { if (it.exists()) it.toShoppingList() else null }

    override suspend fun createList(familyId: String, name: String, userId: String) {
        firebaseCall {
            firestore.listsCollection(familyId).document()
                .set(
                    mapOf(
                        "name" to name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "createdBy" to userId,
                    ),
                )
                .await()
        }
    }

    override suspend fun renameList(familyId: String, listId: String, name: String) {
        firebaseCall { list(familyId, listId).update("name", name).await() }
    }

    override suspend fun deleteList(familyId: String, listId: String) {
        firebaseCall {
            // Firestore no borra las subcolecciones al borrar un documento.
            val items = items(familyId, listId).get().await()
            firestore.runBatch { batch ->
                items.documents.forEach { batch.delete(it.reference) }
                batch.delete(list(familyId, listId))
            }.await()
        }
    }

    override fun observeItems(familyId: String, listId: String): Flow<List<ShoppingItem>> =
        items(familyId, listId).snapshotFlow().map { snapshot ->
            snapshot.documents.map { it.toShoppingItem() }.sortedBy { it.name.normalized() }
        }

    override suspend fun saveItem(familyId: String, listId: String, item: ShoppingItem) {
        firebaseCall {
            items(familyId, listId).document(item.id)
                .set(
                    mapOf(
                        "name" to item.name,
                        "supermarket" to item.supermarket,
                        "brand" to item.brand,
                        "category" to item.category.name,
                        "quantity" to item.quantity,
                        "checked" to item.isChecked,
                    ),
                )
                .await()
        }
    }

    override suspend fun setItemChecked(
        familyId: String,
        listId: String,
        itemId: String,
        checked: Boolean,
    ) {
        firebaseCall {
            items(familyId, listId).document(itemId).update("checked", checked).await()
        }
    }

    override suspend fun changeItemQuantity(
        familyId: String,
        listId: String,
        itemId: String,
        delta: Int,
    ) {
        firebaseCall {
            items(familyId, listId).document(itemId)
                .update("quantity", FieldValue.increment(delta.toLong()))
                .await()
        }
    }

    override suspend fun deleteItems(familyId: String, listId: String, itemIds: List<String>) {
        firebaseCall {
            firestore.runBatch { batch ->
                itemIds.forEach { batch.delete(items(familyId, listId).document(it)) }
            }.await()
        }
    }

    private fun DocumentSnapshot.toShoppingList() = ShoppingList(
        id = id,
        name = getString("name").orEmpty(),
        // Hasta que el servidor confirma la creación, la fecha es la estimada por el móvil.
        createdAt = getDate("createdAt", ServerTimestampBehavior.ESTIMATE),
        createdBy = getString("createdBy"),
    )

    private fun DocumentSnapshot.toShoppingItem() = ShoppingItem(
        id = id,
        name = getString("name").orEmpty(),
        supermarket = getString("supermarket"),
        brand = getString("brand"),
        category = ProductCategory.fromName(getString("category")),
        // Dos móviles restando a la vez podrían dejarla por debajo de 1.
        quantity = (getLong("quantity") ?: 1L).coerceAtLeast(1L).toInt(),
        isChecked = getBoolean("checked") ?: false,
    )
}
