package com.familia.listacompra

import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.familia.listacompra.data.model.Family
import com.familia.listacompra.data.model.FamilyMember
import com.familia.listacompra.data.model.FamilySnapshot
import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.ProductForm
import com.familia.listacompra.data.model.ShoppingItem
import com.familia.listacompra.data.model.ShoppingList
import com.familia.listacompra.data.model.ThemeMode
import com.familia.listacompra.data.model.User
import com.familia.listacompra.data.repository.AuthRepository
import com.familia.listacompra.data.repository.FamilyRepository
import com.familia.listacompra.data.repository.FamilySnapshotRepository
import com.familia.listacompra.data.repository.ProductLookupRepository
import com.familia.listacompra.data.repository.ProductRepository
import com.familia.listacompra.data.repository.SettingsRepository
import com.familia.listacompra.data.repository.ShoppingListRepository
import com.familia.listacompra.notifications.FamilyNewsScheduler
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// Repositorios en memoria para probar los ViewModels sin Firebase.

class FakeAuthRepository : AuthRepository {
    override val currentUser = MutableStateFlow<User?>(null)
    var failure: AppError? = null

    override suspend fun signIn(email: String, password: String) {
        failure?.let { throw AppException(it) }
        currentUser.value = User(id = email, email = email)
    }

    override suspend fun register(email: String, password: String) = signIn(email, password)

    override suspend fun sendPasswordReset(email: String) {
        failure?.let { throw AppException(it) }
    }

    override fun signOut() {
        currentUser.value = null
    }
}

class FakeFamilyRepository : FamilyRepository {
    val family = MutableStateFlow<Family?>(null)
    var observeFailure: AppError? = null

    override fun observeFamilyId(userId: String): Flow<String?> = flow {
        observeFailure?.let { throw AppException(it) }
        emitAll(family.map { family -> family?.takeIf { it.hasMember(userId) }?.id })
    }

    override fun observeFamily(familyId: String): Flow<Family?> = family

    override suspend fun fetchFamily(familyId: String): Family? = family.value

    override suspend fun createFamily(familyName: String, userId: String, userName: String) {
        family.value =
            Family("family", familyName, INVITE_CODE, listOf(FamilyMember(userId, userName)))
    }

    override suspend fun joinFamily(inviteCode: String, userId: String, userName: String) {
        if (inviteCode != INVITE_CODE) throw AppException(AppError.INVITE_NOT_FOUND)
        family.update { it?.copy(members = it.members + FamilyMember(userId, userName)) }
    }

    override suspend fun leaveFamily(familyId: String, userId: String) {
        family.update { family ->
            family?.copy(members = family.members.filterNot { it.id == userId })
        }
    }

    private fun Family.hasMember(userId: String) = members.any { it.id == userId }

    companion object {
        const val INVITE_CODE = "ABCD2345"
    }
}

class FakeSettingsRepository : SettingsRepository {
    override val themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    override val notificationsEnabled = MutableStateFlow(false)

    override suspend fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        notificationsEnabled.value = enabled
    }
}

class FakeFamilySnapshotRepository : FamilySnapshotRepository {
    var snapshot: FamilySnapshot? = null

    override suspend fun load(): FamilySnapshot? = snapshot

    override suspend fun save(snapshot: FamilySnapshot?) {
        this.snapshot = snapshot
    }

    override suspend fun markSeen(
        familyId: String,
        listIds: Set<String>,
        memberIds: Set<String>,
    ) {
        val known = snapshot?.takeIf { it.familyId == familyId } ?: return
        snapshot = known.copy(
            listIds = known.listIds + listIds,
            memberIds = known.memberIds + memberIds,
        )
    }
}

class FakeFamilyNewsScheduler : FamilyNewsScheduler {
    var isRunning = false

    override fun start() {
        isRunning = true
    }

    override fun stop() {
        isRunning = false
    }

    override fun checkNow() = Unit
}

/** Con [isOffline] se comporta como Firestore sin cobertura: guarda en local y no termina. */
class FakeProductRepository(vararg initial: Product) : ProductRepository {
    val products = MutableStateFlow(initial.toList())
    var isOffline = false

    override fun observeProducts(familyId: String): Flow<List<Product>> = products

    override suspend fun saveProduct(familyId: String, product: Product) {
        products.update { current -> current.filterNot { it.id == product.id } + product }
        if (isOffline) awaitCancellation()
    }

    override suspend fun deleteProduct(familyId: String, productId: String) {
        products.update { current -> current.filterNot { it.id == productId } }
    }
}

/** Catálogo público con un solo resultado, que puede ser null (no encontrado) o un fallo. */
class FakeProductLookupRepository : ProductLookupRepository {
    var result: ProductForm? = null
    var failure: AppError? = null
    val requested = mutableListOf<String>()

    override suspend fun findByBarcode(barcode: String): ProductForm? {
        requested += barcode
        failure?.let { throw AppException(it) }
        return result
    }
}

class FakeShoppingListRepository : ShoppingListRepository {
    val lists = MutableStateFlow(listOf(ShoppingList(LIST_ID, "Semana")))
    val items = MutableStateFlow(emptyList<ShoppingItem>())
    var failure: AppError? = null

    override fun observeLists(familyId: String): Flow<List<ShoppingList>> = lists

    override suspend fun fetchLists(familyId: String): List<ShoppingList> {
        failure?.let { throw AppException(it) }
        return lists.value
    }

    override fun observeList(familyId: String, listId: String): Flow<ShoppingList?> =
        lists.map { lists -> lists.find { it.id == listId } }

    override suspend fun createList(familyId: String, name: String, userId: String) {
        lists.update { it + ShoppingList("list-${it.size}", name, createdBy = userId) }
    }

    override suspend fun renameList(familyId: String, listId: String, name: String) {
        lists.update { lists -> lists.map { if (it.id == listId) it.copy(name = name) else it } }
    }

    override suspend fun deleteList(familyId: String, listId: String) {
        lists.update { lists -> lists.filterNot { it.id == listId } }
    }

    override fun observeItems(familyId: String, listId: String): Flow<List<ShoppingItem>> = items

    override suspend fun saveItem(familyId: String, listId: String, item: ShoppingItem) {
        items.update { items -> items.filterNot { it.id == item.id } + item }
    }

    override suspend fun setItemChecked(
        familyId: String,
        listId: String,
        itemId: String,
        checked: Boolean,
    ) {
        failure?.let { throw AppException(it) }
        updateItem(itemId) { it.copy(isChecked = checked) }
    }

    override suspend fun changeItemQuantity(
        familyId: String,
        listId: String,
        itemId: String,
        delta: Int,
    ) = updateItem(itemId) { it.copy(quantity = it.quantity + delta) }

    override suspend fun deleteItems(familyId: String, listId: String, itemIds: List<String>) {
        items.update { items -> items.filterNot { it.id in itemIds } }
    }

    private fun updateItem(itemId: String, change: (ShoppingItem) -> ShoppingItem) {
        items.update { items -> items.map { if (it.id == itemId) change(it) else it } }
    }

    companion object {
        const val LIST_ID = "list"
    }
}
