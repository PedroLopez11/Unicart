package com.familia.listacompra.data.firebase

import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.ProductCategory
import com.familia.listacompra.data.model.normalized
import com.familia.listacompra.data.repository.ProductRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Documentos `families/{familyId}/products/{productId}`: `name`, `supermarket`, `brand`,
 * `category` y `barcode`. Solo `name` es obligatorio.
 */
class FirestoreProductRepository(private val firestore: FirebaseFirestore) : ProductRepository {

    override fun observeProducts(familyId: String): Flow<List<Product>> =
        firestore.productsCollection(familyId).snapshotFlow().map { snapshot ->
            // Se ordena aquí porque Firestore pondría las mayúsculas y las tildes aparte.
            snapshot.documents.map { it.toProduct() }.sortedBy { it.name.normalized() }
        }

    override suspend fun saveProduct(familyId: String, product: Product) {
        firebaseCall {
            firestore.productsCollection(familyId).document(product.id)
                .set(
                    mapOf(
                        "name" to product.name,
                        "supermarket" to product.supermarket,
                        "brand" to product.brand,
                        "category" to product.category.name,
                        "barcode" to product.barcode,
                    ),
                )
                .await()
        }
    }

    override suspend fun deleteProduct(familyId: String, productId: String) {
        firebaseCall {
            firestore.productsCollection(familyId).document(productId).delete().await()
        }
    }

    private fun DocumentSnapshot.toProduct() = Product(
        id = id,
        name = getString("name").orEmpty(),
        supermarket = getString("supermarket"),
        brand = getString("brand"),
        category = ProductCategory.fromName(getString("category")),
        barcode = getString("barcode"),
    )
}
