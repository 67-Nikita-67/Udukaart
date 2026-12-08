package ee.ut.udukaart
import androidx.annotation.StringRes

data class UserMessage(
    @StringRes val text: Int,
    val args: List<Any> = emptyList()
)