package com.familia.listacompra.ui.components

import androidx.annotation.StringRes
import com.familia.listacompra.R
import com.familia.listacompra.data.model.ProductCategory

/** Nombre de la categoría para mostrarlo en pantalla. */
@get:StringRes
val ProductCategory.labelRes: Int
    get() = when (this) {
        ProductCategory.FRUIT_AND_VEGETABLES -> R.string.category_fruit_and_vegetables
        ProductCategory.MEAT -> R.string.category_meat
        ProductCategory.FISH -> R.string.category_fish
        ProductCategory.DAIRY_AND_EGGS -> R.string.category_dairy_and_eggs
        ProductCategory.BAKERY -> R.string.category_bakery
        ProductCategory.PANTRY -> R.string.category_pantry
        ProductCategory.SNACKS_AND_SWEETS -> R.string.category_snacks_and_sweets
        ProductCategory.DRINKS -> R.string.category_drinks
        ProductCategory.FROZEN -> R.string.category_frozen
        ProductCategory.PREPARED_MEALS -> R.string.category_prepared_meals
        ProductCategory.HYGIENE -> R.string.category_hygiene
        ProductCategory.CLEANING -> R.string.category_cleaning
        ProductCategory.OTHER -> R.string.category_other
    }
