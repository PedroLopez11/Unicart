package com.familia.listacompra.data.openfoodfacts

import com.familia.listacompra.data.model.ProductCategory

// Open Food Facts tiene miles de categorías; aquí solo están las habituales de un supermercado.

/** Los congelados van a su sección sea cual sea el alimento. */
private val frozenTags = setOf("en:frozen-foods", "en:ice-creams")

private val tagsByCategory = mapOf(
    ProductCategory.FRUIT_AND_VEGETABLES to listOf(
        "en:fruits", "en:vegetables", "en:fresh-fruits", "en:fresh-vegetables", "en:salads",
        "en:mushrooms", "en:fresh-foods-vegetables", "en:potatoes",
    ),
    ProductCategory.MEAT to listOf(
        "en:meats", "en:meats-and-their-products", "en:prepared-meats", "en:hams",
        "en:sausages", "en:poultries", "en:cured-meats",
    ),
    ProductCategory.FISH to listOf(
        "en:seafood", "en:fishes", "en:fishes-and-their-products", "en:canned-fishes",
        "en:smoked-fishes", "en:crustaceans", "en:mollusc",
    ),
    ProductCategory.DAIRY_AND_EGGS to listOf(
        "en:dairies", "en:milks", "en:yogurts", "en:cheeses", "en:butters", "en:creams",
        "en:dairy-desserts", "en:eggs", "en:milk-substitutes", "en:dairy-substitutes",
        "en:non-dairy-yogurts", "en:cheese-spreads", "en:cream-cheeses",
    ),
    ProductCategory.BAKERY to listOf(
        "en:breads", "en:sliced-breads", "en:flatbreads", "en:toasts", "en:crispbreads",
        "en:pastries", "en:viennoiseries",
    ),
    ProductCategory.PANTRY to listOf(
        "en:cereals-and-potatoes", "en:pastas", "en:rices", "en:legumes",
        "en:breakfast-cereals", "en:flours", "en:sugars", "en:sweeteners", "en:honeys",
        "en:condiments", "en:sauces", "en:vinegars", "en:fats", "en:olive-oils",
        "en:vegetable-oils", "en:spices", "en:canned-foods", "en:canned-vegetables",
        "en:spreads", "en:sweet-spreads", "en:plant-based-spreads", "en:salted-spreads",
        "en:nut-butters", "en:jams", "en:broths", "en:dried-products",
        "en:cocoa-and-chocolate-powders", "en:baking-powders", "en:olives", "en:pickles",
        "en:seeds", "en:food-additives",
    ),
    ProductCategory.SNACKS_AND_SWEETS to listOf(
        "en:snacks", "en:sweet-snacks", "en:salty-snacks", "en:chocolates",
        "en:chocolate-candies", "en:biscuits", "en:biscuits-and-cakes", "en:cakes",
        "en:confectioneries", "en:candies", "en:crisps", "en:chips-and-fries", "en:appetizers",
        "en:nuts", "en:bars", "en:desserts",
    ),
    ProductCategory.DRINKS to listOf(
        "en:beverages", "en:waters", "en:sodas", "en:juices-and-nectars", "en:fruit-juices",
        "en:coffees", "en:teas", "en:herbal-teas", "en:alcoholic-beverages", "en:beers",
        "en:wines", "en:plant-based-beverages",
    ),
    ProductCategory.PREPARED_MEALS to listOf(
        "en:meals", "en:soups", "en:pizzas", "en:pizzas-pies-and-quiches", "en:sandwiches",
        "en:prepared-salads", "en:microwave-meals", "en:hummus",
    ),
)

private val categoryByTag: Map<String, ProductCategory> =
    tagsByCategory.flatMap { (category, tags) -> tags.map { it to category } }.toMap()

/**
 * Sección que corresponde a las categorías de Open Food Facts, u [ProductCategory.OTHER] si
 * ninguna es conocida. Van de general a concreta, así que se empieza por la última: un yogur es
 * antes «yogures» que «postres».
 */
internal fun categoryFromTags(tags: List<String>): ProductCategory =
    if (tags.any { it in frozenTags }) {
        ProductCategory.FROZEN
    } else {
        tags.asReversed().firstNotNullOfOrNull { categoryByTag[it] } ?: ProductCategory.OTHER
    }
