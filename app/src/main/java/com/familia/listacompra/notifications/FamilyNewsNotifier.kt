package com.familia.listacompra.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.familia.listacompra.R
import com.familia.listacompra.data.model.FamilyNews
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

private const val CHANNEL_ID = "family_news"
private const val NOTIFICATION_ID = 1

/** Muestra las novedades como notificaciones de Android. */
class FamilyNewsNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    /** No hace nada si el usuario ha retirado el permiso. */
    fun show(news: FamilyNews) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        createChannel()
        // Con una etiqueta distinta para cada novedad, una no sustituye a otra.
        val tag = when (news) {
            is FamilyNews.NewList -> news.listId
            is FamilyNews.NewMember -> news.memberId
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(news.title())
            .setContentText(news.text())
            .setContentIntent(news.openIntent(requestCode = tag.hashCode()))
            .setAutoCancel(true)
            .build()
        manager.notify(tag, NOTIFICATION_ID, notification)
    }

    /** Android muestra el canal en sus ajustes. Crearlo otra vez no tiene efecto. */
    private fun createChannel() {
        manager.createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.notifications_channel))
                .build(),
        )
    }

    private fun FamilyNews.title(): String = context.getString(
        when (this) {
            is FamilyNews.NewList -> R.string.notification_new_list
            is FamilyNews.NewMember -> R.string.notification_new_member
        },
    )

    private fun FamilyNews.text(): String = when (this) {
        is FamilyNews.NewList ->
            if (creatorName == null) {
                listName
            } else {
                context.getString(R.string.notification_new_list_text, creatorName, listName)
            }
        is FamilyNews.NewMember ->
            context.getString(R.string.notification_new_member_text, memberName)
    }

    private fun FamilyNews.openIntent(requestCode: Int): PendingIntent {
        val target = NewsTarget(familyId, listId = (this as? FamilyNews.NewList)?.listId)
        return PendingIntent.getActivity(
            context,
            requestCode,
            target.toIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
