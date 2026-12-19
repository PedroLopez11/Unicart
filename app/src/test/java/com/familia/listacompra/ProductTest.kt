package com.familia.listacompra

import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.ProductCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductTest {

    private val milk = Product("1", "Leche", "Mercadona", brand = "Hacendado")

    @Test
    fun `sin código compara nombre, marca y supermercado sin mayúsculas ni tildes`() {
        assertTrue(milk.isSameAs(Product("2", " LÉCHE ", "mercadona", brand = "hacendado")))
        assertFalse(milk.isSameAs(milk.copy(name = "Nata")))
        assertFalse(milk.isSameAs(milk.copy(brand = "Pascual")))
        assertFalse(milk.isSameAs(milk.copy(brand = null)))
        assertFalse(milk.isSameAs(milk.copy(supermarket = null)))
    }

    @Test
    fun `la categoría no distingue productos`() {
        assertTrue(milk.isSameAs(milk.copy(category = ProductCategory.DRINKS)))
    }

    @Test
    fun `si los dos tienen código, decide el código`() {
        val liter = milk.copy(barcode = "8480000107411")

        assertTrue(liter.isSameAs(Product("2", "Leche entera", barcode = "8480000107411")))
        assertFalse(liter.isSameAs(milk.copy(barcode = "8480000433206")))
    }

    @Test
    fun `si solo uno tiene código, se comparan los demás datos`() {
        val liter = milk.copy(barcode = "8480000107411")

        assertTrue(liter.isSameAs(milk))
        assertTrue(milk.isSameAs(liter))
    }

    @Test
    fun `una categoría desconocida o ausente es Otros`() {
        assertEquals(ProductCategory.FROZEN, ProductCategory.fromName("FROZEN"))
        assertEquals(ProductCategory.OTHER, ProductCategory.fromName("PETS"))
        assertEquals(ProductCategory.OTHER, ProductCategory.fromName(null))
    }
}
