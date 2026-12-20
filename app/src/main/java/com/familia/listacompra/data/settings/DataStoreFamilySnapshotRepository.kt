package com.familia.listacompra.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.familia.listacompra.data.model.FamilySnapshot
import com.familia.listacompra.data.repository.FamilySnapshotRepository
import kotlinx.coroutines.flow.first
import java.io.IOException

private val FAMILY_ID = stringPreferencesKey("known_family_id")
private val LIST_IDS = stringSetPreferencesKey("known_list_ids")
private val MEMBER_IDS = stringSetPreferencesKey("known_member_ids")

class DataStoreFamilySnapshotRepository(
    private val dataStore: DataStore<Preferences>,
) : FamilySnapshotRepository {

    override suspend fun load(): FamilySnapshot? = ioCall { dataStore.data.first().toSnapshot() }

    override suspend fun save(snapshot: FamilySnapshot?) {
        ioCall {
            dataStore.edit { preferences ->
                if (snapshot == null) {
                    preferences.remove(FAMILY_ID)
                    preferences.remove(LIST_IDS)
                    preferences.remove(MEMBER_IDS)
                } else {
                    preferences[FAMILY_ID] = snapshot.familyId
                    preferences[LIST_IDS] = snapshot.listIds
                    preferences[MEMBER_IDS] = snapshot.memberIds
                }
            }
        }
    }

    override suspend fun markSeen(
        familyId: String,
        listIds: Set<String>,
        memberIds: Set<String>,
    ) {
        try {
            dataStore.edit { preferences ->
                val known = preferences.toSnapshot()
                if (known?.familyId == familyId) {
                    preferences[LIST_IDS] = known.listIds + listIds
                    preferences[MEMBER_IDS] = known.memberIds + memberIds
                }
            }
        } catch (_: IOException) {
            // Como mucho llegará un aviso de algo ya visto: no merece mostrar un error.
        }
    }

    private fun Preferences.toSnapshot(): FamilySnapshot? = this[FAMILY_ID]?.let { familyId ->
        FamilySnapshot(familyId, this[LIST_IDS].orEmpty(), this[MEMBER_IDS].orEmpty())
    }

    private suspend fun <T> ioCall(block: suspend () -> T): T =
        try {
            block()
        } catch (e: IOException) {
            throw AppException(AppError.UNKNOWN, e)
        }
}
