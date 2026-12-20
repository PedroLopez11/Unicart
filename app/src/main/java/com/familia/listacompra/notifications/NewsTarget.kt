package com.familia.listacompra.notifications

import android.content.Context
import android.content.Intent
import com.familia.listacompra.MainActivity

private const val EXTRA_FAMILY_ID = "news_family_id"
private const val EXTRA_LIST_ID = "news_list_id"

/**
 * Lo que abre una notificación al tocarla.
 *
 * @property listId lista nueva, o null para ver los miembros de la familia.
 */
data class NewsTarget(val familyId: String, val listId: String?)

/** Si la app ya está abierta, la reutiliza en lugar de abrir otra copia encima. */
fun NewsTarget.toIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .putExtra(EXTRA_FAMILY_ID, familyId)
        .putExtra(EXTRA_LIST_ID, listId)

/** Null si la app no se ha abierto desde una notificación. */
fun Intent.toNewsTarget(): NewsTarget? {
    // Al reabrir la app desde las recientes, Android repite el último intent.
    if (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
    val familyId = getStringExtra(EXTRA_FAMILY_ID) ?: return null
    return NewsTarget(familyId, getStringExtra(EXTRA_LIST_ID))
}
