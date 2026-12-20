package com.familia.listacompra.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.familia.listacompra.data.AppException
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Tarea en segundo plano: busca novedades y avisa de ellas, aunque la app esté cerrada. */
@HiltWorker
class FamilyNewsWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted parameters: WorkerParameters,
    private val checker: FamilyNewsChecker,
    private val notifier: FamilyNewsNotifier,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result =
        try {
            checker.check().forEach(notifier::show)
            Result.success()
        } catch (_: AppException) {
            // No cancela las siguientes: se volverá a intentar cuando toque.
            Result.failure()
        }
}
