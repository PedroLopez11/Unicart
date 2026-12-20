package com.familia.listacompra.data.repository

import com.familia.listacompra.data.model.ShoppingItem
import com.familia.listacompra.data.model.ShoppingList
import kotlinx.coroutines.flow.Flow

/**
 * Listas de la compra de la familia y sus productos.
 *
 * Como en [ProductRepository], los cambios se ven al momento pero las funciones `suspend` no
 * terminan hasta que el servidor los confirma.
 */
interface ShoppingListRepository {
    fun observeLists(familyId: String): Flow<List<ShoppingList>>

    /** Las listas que hay ahora en el servidor, sin usar la copia local. Falla sin conexión. */
    suspend fun fetchLists(familyId: String): List<ShoppingList>

    /** Emite null si la lista no existe o la ha borrado alguien. */
    fun observeList(familyId: String, listId: String): Flow<ShoppingList?>

    suspend fun createList(familyId: String, name: String, userId: String)

    suspend fun renameList(familyId: String, listId: String, name: String)

    /** Borra la lista y todo su contenido. */
    suspend fun deleteList(familyId: String, listId: String)

    fun observeItems(familyId: String, listId: String): Flow<List<ShoppingItem>>

    /** Añade la línea o reemplaza la que tenga el mismo id. */
    suspend fun saveItem(familyId: String, listId: String, item: ShoppingItem)

    suspend fun setItemChecked(familyId: String, listId: String, itemId: String, checked: Boolean)

    /** Suma [delta] a la cantidad, de modo que se acumulan los cambios hechos desde varios móviles. */
    suspend fun changeItemQuantity(familyId: String, listId: String, itemId: String, delta: Int)

    suspend fun deleteItems(familyId: String, listId: String, itemIds: List<String>)
}
