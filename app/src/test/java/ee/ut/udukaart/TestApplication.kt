package ee.ut.udukaart

import javax.crypto.KeyGenerator

fun createTestCipher(): SecretCipher {

    val key = KeyGenerator.getInstance("AES")
        .apply {
            init(256)
        }
        .generateKey()

    return AesSecretCipher(key)
}

fun testSecretConverters(): SecretConverters {
    return SecretConverters(
        createTestCipher()
    )
}

class TestApplication : UdukaartApplication() {

    private val cipher by lazy {
        createTestCipher()
    }

    override fun createContainer(): AppContainer {

        return AppContainer(
            context = this,
            pointCipher = cipher
        )
    }
}