package es.alejandro.grandarbiter.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import es.alejandro.grandarbiter.BuildConfig

/** Where "Send feedback" writes to. It is shown to anyone who taps the row. */
internal const val FEEDBACK_EMAIL = "al.rojas.perez@gmail.com"

internal const val FEEDBACK_SUBJECT = "Grand Arbiter feedback"

/**
 * The body of the feedback email: room to write first, then what a bug report needs. The judge
 * sees all of it in their email app and can change or delete it before sending.
 */
internal fun feedbackBody(appVersion: String, appVersionCode: Int, androidRelease: String, sdk: Int, manufacturer: String, model: String): String {
    val device = if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"
    return "\n\n\n--\nApp: $appVersion ($appVersionCode)\nAndroid: $androidRelease (API $sdk)\nDevice: $device\n"
}

/** A mailto: link with the subject and body; standard (RFC 6068), so any email app fills them in. */
internal fun feedbackUri(email: String, subject: String, body: String): String =
    "mailto:$email?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"

/** Opens a draft in the judge's email app. False when there is none, so the caller can show the address. */
internal fun sendFeedback(context: Context): Boolean {
    val body = feedbackBody(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.MODEL)
    val intent = Intent(Intent.ACTION_SENDTO, feedbackUri(FEEDBACK_EMAIL, FEEDBACK_SUBJECT, body).toUri())
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
