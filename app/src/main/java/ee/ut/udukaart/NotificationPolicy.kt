package ee.ut.udukaart

import kotlin.math.floor

enum class NotificationKind {
    TRACKING,
    DISCOVERY,
    BACKGROUND
}

enum class LockScreenVisibility {
    PUBLIC,
    PRIVATE,
    SECRET
}

fun channelIdFor(
    kind: NotificationKind
): String = when (kind) {

    NotificationKind.TRACKING -> "tracking"

    NotificationKind.DISCOVERY -> "discovery"

    NotificationKind.BACKGROUND -> "background"
}

fun visibilityFor(
    kind: NotificationKind
): LockScreenVisibility = when (kind) {

    NotificationKind.TRACKING ->
        LockScreenVisibility.PUBLIC

    NotificationKind.DISCOVERY ->
        LockScreenVisibility.PRIVATE

    NotificationKind.BACKGROUND ->
        LockScreenVisibility.SECRET
}

const val QUIET_HOUR_START = 22

const val QUIET_HOUR_END = 8

fun isQuietHour(
    hourOfDay: Int
): Boolean =
    hourOfDay >= QUIET_HOUR_START ||
            hourOfDay < QUIET_HOUR_END

fun shouldNotifyVisit(
    appInForeground: Boolean,
    hourOfDay: Int,
    notificationsEnabled: Boolean
): Boolean =
    notificationsEnabled &&
            !appInForeground &&
            !isQuietHour(hourOfDay)

sealed interface VisitNotice {

    data object Start : VisitNotice

    data class Report(
        val meters: Int
    ) : VisitNotice
}

fun visitNotices(
    step: VisitStep,
    endedMeters: Double
): List<VisitNotice> {

    val report =
        floor(endedMeters)
            .toInt()
            .takeIf { it >= 1 }
            ?.let {
                VisitNotice.Report(it)
            }

    return when (step) {

        VisitStep.START ->
            listOf(VisitNotice.Start)

        VisitStep.END ->
            listOfNotNull(report)

        VisitStep.END_AND_START ->
            listOfNotNull(
                report,
                VisitNotice.Start
            )

        VisitStep.CONTINUE,
        VisitStep.NONE ->
            emptyList()
    }
}