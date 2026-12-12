package ee.ut.udukaart

import android.content.Context
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

// Loeng 8 · DataStore seadete jaoks
//
// DataStore luuakse ÜKS kord failitasemel. Kaks eksemplari sama nimega
// viskaksid erindi — ja see on kõige sagedasem DataStore'i viga.

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** Kõik seaded ühe muutumatu objektina — ekraan saab ühe asja, mitte viis voogu. */
data class UserSettings(
    val city: String = "Tallinn",
    val minAccuracyMeters: Double = MAX_ACCURACY_M.toDouble(),
    val metricUnits: Boolean = true,
)

class SettingsRepository(private val context: Context) {

    // Võtmed on konstandid ühes kohas: literaal mitmes failis on kirjavea koht
    private object Keys {
        val city = stringPreferencesKey("city")
        val accuracy = doublePreferencesKey("min_accuracy_m")
        val metric = booleanPreferencesKey("metric_units")
    }

    /**
     * Lugemine on VOOG: muutus jõuab ekraanile ilma küsimata.
     *
     * `catch` on kohustuslik: esimene lugemine võib kukkuda `IOException`-iga,
     * kui faili veel ei ole või ta on rikutud. Tühi eelistuste hulk annab siis
     * vaikeväärtused, mitte krahhi.
     */
    val settings: Flow<UserSettings> = context.settingsStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> prefs.toSettings() }

    /** Kirjutamine on ATOMAARNE: poolikut olekut ei teki kunagi. */
    suspend fun setCity(value: String) {
        context.settingsStore.edit { it[Keys.city] = value }
    }

    suspend fun setMinAccuracy(meters: Double) {
        context.settingsStore.edit { it[Keys.accuracy] = meters }
    }

    suspend fun setMetricUnits(metric: Boolean) {
        context.settingsStore.edit { it[Keys.metric] = metric }
    }

    private fun Preferences.toSettings() = UserSettings(
        // Vaikeväärtus antakse LUGEMISE kohas, mitte loodetakse olemasolule
        city = this[Keys.city] ?: "Tallinn",
        minAccuracyMeters = this[Keys.accuracy] ?: MAX_ACCURACY_M.toDouble(),
        metricUnits = this[Keys.metric] ?: true,
    )
}
