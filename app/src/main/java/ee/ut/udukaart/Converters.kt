package ee.ut.udukaart

import androidx.room.ProvidedTypeConverter
import androidx.room.TypeConverter

data class SecretText(
    val value: String
)

@ProvidedTypeConverter
class SecretConverters(
    private val crypto: SecretCipher
) {

    @TypeConverter
    fun toStored(
        secret: SecretText?
    ): String? =
        secret?.let {
            crypto.encryptToBase64(it.value)
        }

    @TypeConverter
    fun fromStored(
        stored: String?
    ): SecretText? =
        stored?.let {
            SecretText(
                crypto.decryptFromBase64(it)
            )
        }
}

interface SecretCipher {

    fun encryptToBase64(
        plain: String
    ): String

    fun decryptFromBase64(
        stored: String
    ): String
}