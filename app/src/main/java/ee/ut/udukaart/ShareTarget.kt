package ee.ut.udukaart
import android.content.Intent

fun readSharedText(intent: Intent?): String? {
    if (
        intent?.action != Intent.ACTION_SEND ||
        intent.type != "text/plain"
    ) {
        return null
    }

    return intent
        .getCharSequenceExtra(Intent.EXTRA_TEXT)
        ?.toString()
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}