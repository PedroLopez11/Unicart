package com.familia.listacompra.data.model

import java.text.Normalizer
import java.util.Locale

private val diacritics = Regex("\\p{Mn}+")

/** Texto sin espacios sobrantes, tildes ni mayúsculas, para buscar y comparar nombres. */
fun String.normalized(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD)
        .replace(diacritics, "")
        .lowercase(Locale.ROOT)

/** Longitud máxima de cualquier nombre. Las reglas de `firestore.rules` rechazan los más largos. */
const val MAX_NAME_LENGTH = 100
