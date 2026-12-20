package com.familia.listacompra.notifications

import com.familia.listacompra.data.model.FamilyNews
import com.familia.listacompra.data.model.FamilySnapshot
import com.familia.listacompra.data.repository.AuthRepository
import com.familia.listacompra.data.repository.FamilyRepository
import com.familia.listacompra.data.repository.FamilySnapshotRepository
import com.familia.listacompra.data.repository.ShoppingListRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Compara la familia con lo que este móvil ya conocía de ella. */
class FamilyNewsChecker @Inject constructor(
    private val authRepository: AuthRepository,
    private val familyRepository: FamilyRepository,
    private val listRepository: ShoppingListRepository,
    private val snapshotRepository: FamilySnapshotRepository,
) {
    /**
     * Listas y miembros nuevos desde la última vez, sin contar lo que ha hecho el propio usuario.
     * La primera vez en una familia solo toma nota: si no, avisaría de todo lo que ya había.
     */
    suspend fun check(): List<FamilyNews> {
        val userId = authRepository.currentUser.first()?.id
        val family = userId
            ?.let { familyRepository.observeFamilyId(it).first() }
            ?.let { familyRepository.fetchFamily(it) }
        if (family == null) {
            // Sin sesión o sin familia. Al volver se empezará de cero.
            snapshotRepository.save(null)
            return emptyList()
        }
        val lists = listRepository.fetchLists(family.id)
        val known = snapshotRepository.load()
        // Se guarda antes de avisar: si algo falla, mejor perder un aviso que repetirlo siempre.
        snapshotRepository.save(
            FamilySnapshot(
                familyId = family.id,
                listIds = lists.map { it.id }.toSet(),
                memberIds = family.members.map { it.id }.toSet(),
            ),
        )
        if (known?.familyId != family.id) return emptyList()

        val newMembers = family.members
            .filter { it.id != userId && it.id !in known.memberIds }
            .map { FamilyNews.NewMember(family.id, it.id, it.name) }
        val newLists = lists
            .filter { it.createdBy != userId && it.id !in known.listIds }
            .map { list ->
                val creator = family.members.find { it.id == list.createdBy }
                FamilyNews.NewList(family.id, list.id, list.name, creator?.name)
            }
        return newMembers + newLists
    }
}
