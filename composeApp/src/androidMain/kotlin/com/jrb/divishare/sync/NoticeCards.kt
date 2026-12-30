package com.jrb.divishare.sync

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import com.jrb.divishare.data.sync.PaymentAnswer
import com.jrb.divishare.data.sync.PaymentAnswers
import com.jrb.divishare.domain.repo.Notice
import com.jrb.divishare.domain.repo.NoticeKind
import com.jrb.divishare.platform.deviceLanguageTag
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform

private const val CHANNEL = "groups"
private const val PICTURE_DP = 48
private const val GLYPH_DP = 26
private const val GREEN = 0xFF1F6F5C.toInt()
private const val CIRCLE = 0xFFD4F5E6.toInt()

private fun words(es: String, en: String) = if (deviceLanguageTag().startsWith("es")) es else en

/** How a notice looks: what has happened as the title, the group above and, on a locked screen that hides things, only that there is news. */
internal object NoticeCards {

    fun show(context: Context, notice: Notice) {
        val open = openGroup(context, notice.groupId)
        val builder = base(context, notice.groupName)
            .setContentTitle(notice.title)
            .setContentText(notice.text)
            .setStyle(styleOf(notice))
            .setContentIntent(open)
            // Android shows this one instead when the phone is locked and the person has chosen to hide what is private
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(
                base(context, null).setContentTitle(words("Novedades en ${notice.groupName}", "News in ${notice.groupName}")).setContentIntent(open).build()
            )
        pictureOf(context, notice.kind)?.let { builder.setLargeIcon(it) }
        val paymentId = notice.paymentId
        when {
            paymentId != null -> {
                builder.addAction(answer(context, notice, paymentId, hasArrived = true, words("Sí, recibido", "Yes, received")))
                builder.addAction(answer(context, notice, paymentId, hasArrived = false, words("No me ha llegado", "Not received")))
            }
            notice.kind == NoticeKind.REMINDER && open != null -> builder.addAction(action(context, words("Ver cuentas", "See balance"), open))
        }
        // Without the permission the system simply does not show it
        manager(context).notify(notice.groupId, idOf(notice), builder.build())
    }

    /** What has come of the button. When all went well there is nothing left to say. */
    fun answered(context: Context, groupId: String, groupName: String, id: Int, result: PaymentAnswer) {
        val text = when (result) {
            PaymentAnswer.DONE -> return manager(context).cancel(groupId, id)
            PaymentAnswer.ALREADY_ANSWERED -> words("Este pago ya estaba contestado", "This payment had already been answered")
            PaymentAnswer.FAILED -> words("No se ha podido guardar. Toca para hacerlo en la app", "It could not be saved. Tap to do it in the app")
        }
        manager(context).notify(groupId, id, base(context, groupName).setContentTitle(text).setContentIntent(openGroup(context, groupId)).build())
    }

    private fun manager(context: Context) = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    // Each one has its own, so a new one does not cover what has not been read. Android puts them together by itself
    private fun idOf(notice: Notice) = (notice.paymentId ?: (notice.title + notice.text)).hashCode()

    private fun base(context: Context, groupName: String?): Notification.Builder {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager(context).createNotificationChannel(NotificationChannel(CHANNEL, words("Tus grupos", "Your groups"), NotificationManager.IMPORTANCE_DEFAULT))
            Notification.Builder(context, CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        return builder.setSmallIcon(NoticeSettings.icon).setColor(GREEN).setSubText(groupName).setAutoCancel(true)
    }

    private fun styleOf(notice: Notice): Notification.Style {
        if (notice.lines.isEmpty()) return Notification.BigTextStyle().bigText(notice.text)
        val style = Notification.InboxStyle()
        notice.lines.forEach { style.addLine(it) }
        return style.setSummaryText(notice.groupName)
    }

    private fun openGroup(context: Context, groupId: String): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.setData(Uri.parse("divishare://group/$groupId"))
            ?.let { PendingIntent.getActivity(context, groupId.hashCode(), it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }

    private fun action(context: Context, label: String, intent: PendingIntent): Notification.Action =
        Notification.Action.Builder(Icon.createWithResource(context, NoticeSettings.icon), label, intent).build()

    private fun answer(context: Context, notice: Notice, paymentId: String, hasArrived: Boolean, label: String): Notification.Action {
        val intent = Intent(context, PaymentAnswerReceiver::class.java)
            // Without a different address Android would take both buttons for the same one
            .setData(Uri.parse("divishare://payment/$paymentId/$hasArrived"))
            .putExtra(PaymentAnswerReceiver.GROUP, notice.groupId).putExtra(PaymentAnswerReceiver.GROUP_NAME, notice.groupName)
            .putExtra(PaymentAnswerReceiver.PAYMENT, paymentId).putExtra(PaymentAnswerReceiver.HAS_ARRIVED, hasArrived)
            .putExtra(PaymentAnswerReceiver.NOTICE, idOf(notice))
        val pending = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = Notification.Action.Builder(Icon.createWithResource(context, NoticeSettings.icon), label, pending)
        // It changes the accounts: not for whoever finds the phone locked
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) builder.setAuthenticationRequired(true)
        return builder.build()
    }

    /** The drawing of what it is about, in a circle of the green of the app. */
    private fun pictureOf(context: Context, kind: NoticeKind): Bitmap? {
        val glyph = NoticeSettings.pictures[kind]?.let(context::getDrawable)?.mutate() ?: return null
        val density = context.resources.displayMetrics.density
        val size = (PICTURE_DP * density).toInt()
        val margin = ((PICTURE_DP - GLYPH_DP) / 2 * density).toInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CIRCLE })
        glyph.setTint(GREEN)
        glyph.setBounds(margin, margin, size - margin, size - margin)
        glyph.draw(canvas)
        return bitmap
    }
}

/** The two buttons of a payment that waits for an answer. */
class PaymentAnswerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val groupId = intent.getStringExtra(GROUP) ?: return
        val paymentId = intent.getStringExtra(PAYMENT) ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = withTimeoutOrNull(WAIT_MS) {
                    KoinPlatform.getKoin().get<PaymentAnswers>().answer(groupId, paymentId, intent.getBooleanExtra(HAS_ARRIVED, false))
                }
                NoticeCards.answered(
                    context.applicationContext, groupId, intent.getStringExtra(GROUP_NAME).orEmpty(), intent.getIntExtra(NOTICE, 0), result ?: PaymentAnswer.FAILED
                )
            } finally {
                pending.finish()
            }
        }
    }

    internal companion object {
        const val GROUP = "group"
        const val GROUP_NAME = "groupName"
        const val PAYMENT = "payment"
        const val HAS_ARRIVED = "hasArrived"
        const val NOTICE = "notice"
        // Android gives a receiver ten seconds
        private const val WAIT_MS = 8_000L
    }
}
