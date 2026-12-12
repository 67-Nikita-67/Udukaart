package ee.ut.udukaart

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.ColumnScope

// Loeng 10 · ühekordne nõusolek ja õiguste voog
//
// Rakendus avastab ise, ilma nuputa — ka siis, kui ta on suletud. Selleks on
// vaja KOLME luba ja need küsitakse ükshaaval, kindlas järjekorras:
//
//   selgitus → täpne asukoht → kehaline tegevus → „Luba kogu aeg“
//
// ★ SELGITUS ENNE SÜSTEEMI DIALOOGI. Google Play nõuab, et rakendus ütleks
// OMA ekraanil, milleks ta asukohta taustal kasutab, enne kui süsteem luba
// küsib. See on ka ainus ekraan, mida kasutaja näeb ainult üks kord.
//
// ★★ „LUBA KOGU AEG“ ON VIIMANE JA ERALDI. Android 11-st alates ei näita
// süsteem seda valikut samas dialoogis: taustaloa küsimine viib seadetesse
// ja koos tavalise loaga küsituna jäetakse ta lihtsalt tähelepanuta.
// Seepärast küsitakse teda alles siis, kui täpne asukoht on juba antud.
//
// ★★ KEELDUMINE EI SULGE RAKENDUST. Kaart ja ajalugu on nähtavad ka ilma
// lubadeta; avastamine lihtsalt ei käi, ja ekraan ütleb, mis puudu on.
//
// ★ ILMA PLAY TEENUSTETA EI KÜSITA ÜHTKI LUBA. Sulandatud asukohapakkuja ja
// liikumistuvastus töötavad Google Play teenuste protsessis: kui neid seadmes
// kasutada ei saa, ei annaks ükski luba punkti. Ekraan ütleb põhjuse.

/** Loa seis. Kolm eri „ei“ on kolm eri olekut, mitte üks. */
enum class LocationPermission { NOT_ASKED, DENIED_ONCE, DENIED_PERMANENTLY, COARSE, FINE }

/**
 * Loa seis SÜSTEEMILT, mitte omaenda muutujast.
 *
 * Kasutaja võib loa ära võtta ajal, mil rakendus on taustal. Salvestatud
 * muutuja ei tea sellest midagi — seepärast küsitakse süsteemilt iga kord.
 */
fun Context.locationPermission(
    activity: Activity?,
    askedBefore: Boolean,
): LocationPermission {
    val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)

    if (fine == PackageManager.PERMISSION_GRANTED) return LocationPermission.FINE
    if (coarse == PackageManager.PERMISSION_GRANTED) return LocationPermission.COARSE
    if (activity == null) return LocationPermission.NOT_ASKED

    // shouldShowRationale on TRUE ainult siis, kui kasutaja on korra keeldunud.
    // FALSE tähendab kas „pole veel küsitud“ VÕI „püsivalt keeldunud“ —
    // ja neid kahte eristab AINULT `askedBefore` (vt `PermissionLog`).
    val rationale = ActivityCompat.shouldShowRequestPermissionRationale(
        activity, Manifest.permission.ACCESS_FINE_LOCATION,
    )
    return when {
        rationale -> LocationPermission.DENIED_ONCE
        askedBefore -> LocationPermission.DENIED_PERMANENTLY
        else -> LocationPermission.NOT_ASKED
    }
}

/** Kas loa on andnud süsteem — üks kontroll kõigi kolme jaoks. */
fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/** Loa seis, mis UUENEB, kui ekraan esiplaanile naaseb. */
@Composable
fun rememberLocationPermission(refreshKey: Any = Unit): LocationPermission {
    val context = LocalContext.current
    val activity = context as? Activity
    // Ketta lugemine on suspend: esimene kaader tuleb ilma temata ja paraneb
    // kohe, kui väärtus kohal on. Vale suund on siin ohutu — „pole küsitud“
    // näitab selgitust, mitte tupikut.
    var asked by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf(context.locationPermission(activity, false)) }

    // `refreshKey` on see, mis toob seisu kohe pärast dialoogi: ilma
    // temata uueneks ta alles järgmisel ON_START-il ehk pärast taustale
    // minekut, ja kasutaja näeks sekundi jooksul veel vana ekraani.
    LaunchedEffect(context, refreshKey) {
        state = context.locationPermission(activity, asked)
        PermissionLog.askedFlow(context, Manifest.permission.ACCESS_FINE_LOCATION)
            .collect { value ->
                asked = value
                state = context.locationPermission(activity, value)
            }
    }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, asked) {
        val observer = LifecycleEventObserver { _, event ->
            // Kasutaja käis seadetes ja tuli tagasi — kontrolli UUESTI
            if (event == Lifecycle.Event.ON_START) {
                state = context.locationPermission(activity, asked)
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return state
}

/** Avab rakenduse seaded — ainus tee pärast püsivat keeldumist. */
fun Context.openAppSettings() {
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        )
    )
}

/**
 * Kas kasutaja on täpsest asukohast püsivalt keeldunud, kuigi ligikaudne on antud.
 *
 * Esimene dialoog ja täpsuse uuendus on süsteemi jaoks eri küsimused. Kui kasutaja
 * valib esimeses dialoogis ligikaudse, on `shouldShowRationale` FALSE, aga süsteem
 * näitab uuendusdialoogi veel. Püsiv on keeldumine alles siis, kui ligikaudse kõrvalt
 * on täpset juba küsitud (`PermissionLog.PRECISE_UPGRADE`) ja `shouldShowRationale`
 * on FALSE: „Luba täpne asukoht“ ei teeks siis midagi ja ainus tee on seaded.
 */
private fun Context.preciseDeniedPermanently(activity: Activity?, upgradeAsked: Boolean): Boolean =
    activity != null && upgradeAsked &&
            isGranted(Manifest.permission.ACCESS_COARSE_LOCATION) &&
            !isGranted(Manifest.permission.ACCESS_FINE_LOCATION) &&
            !ActivityCompat.shouldShowRequestPermissionRationale(
                activity, Manifest.permission.ACCESS_FINE_LOCATION,
            )

/**
 * Kas Google Play teenused on selles seadmes kasutatavad.
 *
 * Kõik peale `SUCCESS`-i tähendab, et sulandatud pakkuja ei anna punkte:
 * teenuseid ei ole, need on välja lülitatud või vajavad uuendust.
 */
private fun Context.hasPlayServices(): Boolean =
    GoogleApiAvailability.getInstance()
        .isGooglePlayServicesAvailable(this) == ConnectionResult.SUCCESS


// ── Mälu sellest, mida oleme küsinud ─────────────────────────────────

private val Context.permissionStore by preferencesDataStore(name = "permissions")

/**
 * Mälu sellest, MIDA OLEME JUBA KÜSINUD.
 *
 * ★★★ ILMA SELLETA EI OLE `DENIED_PERMANENTLY`-T OLEMAS. Android ei anna
 * ühtki API-t, mis ütleks „kasutaja keeldus lõplikult“:
 * `shouldShowRequestPermissionRationale` on FALSE **nii enne esimest
 * küsimist kui ka pärast lõplikku keeldumist**. Neid kahte eristab ainult
 * see, kas MEIE oleme juba küsinud — ja seda teab ainult meie oma mälu.
 *
 * ★★ MIKS KETTALE, MITTE MUUTUJASSE. Kasutaja keeldub täna ja avab
 * rakenduse homme. Muutuja on siis läinud ja ekraan ütleks jälle „anna
 * luba“ — nupp, mille vajutamisel süsteem enam dialoogi ei näitagi. Just
 * see on see tupik, mille pärast „ava seaded“ haru olemas on.
 */
object PermissionLog {

    /** Selgitus ei ole luba, aga tema „on näidatud“ elab samas mälus. */
    const val DISCLOSURE = "udukaart.disclosure"

    /** Täpset on küsitud ajal, mil ligikaudne oli juba antud (uuendusdialoog). */
    const val PRECISE_UPGRADE = "udukaart.precise_upgrade"

    private fun key(permission: String) = booleanPreferencesKey("asked_$permission")

    /** Kas seda luba on juba korra küsitud. Voog: muutus jõuab ekraanile ise. */
    fun askedFlow(context: Context, permission: String): Flow<Boolean> =
        context.permissionStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { prefs -> prefs[key(permission)] ?: false }

    /** Märgi küsituks. Kutsutakse siis, kui dialoog on ÄRA OLNUD. */
    suspend fun markAsked(context: Context, permission: String) {
        context.permissionStore.edit { it[key(permission)] = true }
    }

    /** Loeng 12: „kustuta kõik minu andmed“ nullib ka selle mälu. */
    suspend fun clear(context: Context) {
        context.permissionStore.edit { it.clear() }
    }
}

// ── Nõusoleku samm: puhas otsus ──────────────────────────────────────

/** Järgmine samm ühekordses nõusolekus. */
enum class ConsentStep {
    /** Oma selgitusekraan enne ühtki süsteemi dialoogi. */
    DISCLOSURE,

    /** Täpne asukoht: pole küsitud või keeldus korra. */
    PRECISE_LOCATION,

    /** Anti ligikaudne. See ei ole keeldumine, aga tänavat ta ei näita. */
    UPGRADE_TO_PRECISE,

    /** Keeldus püsivalt: dialoogi enam ei tule, ainus tee on seaded. */
    OPEN_SETTINGS,

    /** Kehaline tegevus: ilma selleta ei tea rakendus, millal inimene kõnnib. */
    ACTIVITY_RECOGNITION,

    /** „Luba kogu aeg“: avastamine ka siis, kui rakendus on suletud. */
    BACKGROUND_LOCATION,

    /** Kõik olemas — avastamine käib. */
    DONE,
}

/**
 * Mis järgmiseks — ainult süsteemi seisust ja selgituse märkest.
 *
 * ★★ TAUSTALUBA ALLES PÄRAST TÄPSET. Ligikaudne asukoht kehtib ka taustal,
 * aga tänava meetreid ta ei näita — seega „kogu aeg“ ligikaudsega oleks luba
 * ilma kasuta. Järjekord on siin, mitte ekraanil, ja on seega testitud.
 *
 * @param preciseDeniedPermanently ligikaudse kõrval: täpse dialoogi süsteem enam ei näita.
 */
fun nextConsentStep(
    disclosureSeen: Boolean,
    location: LocationPermission,
    activityRecognition: Boolean,
    backgroundLocation: Boolean,
    preciseDeniedPermanently: Boolean = false,
): ConsentStep = when {
    !disclosureSeen -> ConsentStep.DISCLOSURE
    // Ammendav when ILMA else-haruta: uus loa seis ei saa vaikselt lisanduda
    else -> when (location) {
        LocationPermission.NOT_ASKED, LocationPermission.DENIED_ONCE -> ConsentStep.PRECISE_LOCATION
        LocationPermission.DENIED_PERMANENTLY -> ConsentStep.OPEN_SETTINGS
        LocationPermission.COARSE -> when {
            preciseDeniedPermanently -> ConsentStep.OPEN_SETTINGS
            else -> ConsentStep.UPGRADE_TO_PRECISE
        }
        LocationPermission.FINE -> when {
            !activityRecognition -> ConsentStep.ACTIVITY_RECOGNITION
            !backgroundLocation -> ConsentStep.BACKGROUND_LOCATION
            else -> ConsentStep.DONE
        }
    }
}

/**
 * Seadete valiku nimi, mille kasutaja peab valima.
 *
 * ★ KAKS HARU. Android 11-st alates annab süsteem selle sõna ise
 * (`backgroundPermissionOptionLabel`) ja see on seadme keeles täpselt see,
 * mis seadetes kirjas on. Android 10-l on valik dialoogis ja nimi on meie oma.
 */
fun Context.allowAllTheTimeLabel(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        packageManager.backgroundPermissionOptionLabel.toString()
    } else {
        getString(R.string.consent_allow_always_label)
    }

// ── Nõusoleku ekraanid ───────────────────────────────────────────────

/**
 * Nõusolek ekraani ees.
 *
 * Esimesel käivitusel on see selgitusekraan. Pärast seda näidatakse
 * `content` ALATI — kaart on nähtav ka ilma lubadeta — ja `discovering`
 * ütleb, kas avastamine käib. Kuni ta ei käi, on sisu kohal riba, mis ütleb,
 * mis puudu on, ja annab ühe nupu selle parandamiseks. Puuduvaid Play teenuseid
 * ei paranda ükski nupp: siis on riba ilma nuputa ja lube ei küsita.
 */
@Composable
fun ConsentGate(
    content: @Composable ColumnScope.(discovering: Boolean) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableIntStateOf(0) }
    val location = rememberLocationPermission(refresh)
    // Voog jääb meelde: uus voog igal rekompositsioonil alustaks `null`-ist ja sisuni ei jõutaks
    val disclosureSeen by remember(context) {
        PermissionLog.askedFlow(context, PermissionLog.DISCLOSURE)
    }.collectAsNullableState()
    val upgradeAsked by remember(context) {
        PermissionLog.askedFlow(context, PermissionLog.PRECISE_UPGRADE)
    }.collectAsNullableState()
    val playServices = remember(context) { context.hasPlayServices() }

    // Kaks ülejäänud luba küsitakse süsteemilt iga kord, sest kasutaja võib
    // nad seadetes ära võtta. `refresh` ja `location` toovad uue arvutuse.
    val step = nextConsentStep(
        disclosureSeen = disclosureSeen ?: return,
        location = location,
        activityRecognition = remember(refresh, location) {
            context.isGranted(Manifest.permission.ACTIVITY_RECOGNITION)
        },
        backgroundLocation = remember(refresh, location) {
            context.isGranted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        },
        preciseDeniedPermanently = remember(refresh, location, upgradeAsked) {
            context.preciseDeniedPermanently(activity, upgradeAsked == true)
        },
    )

    // Kas käimasolev päring on täpsuse uuendus ligikaudse kõrvalt, mitte esimene küsimine
    var upgrading by remember { mutableStateOf(false) }

    // Käivitajad registreeritakse TINGIMUSTETA, komposiidi tipptasemel
    val preciseLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val wasUpgrade = upgrading
        // ★ DIALOOG ON ÄRA OLNUD — ja just see fakt eristab järgmisel korral
        //   „pole küsitud“ püsivast keeldumisest.
        scope.launch {
            PermissionLog.markAsked(context, Manifest.permission.ACCESS_FINE_LOCATION)
            if (wasUpgrade) PermissionLog.markAsked(context, PermissionLog.PRECISE_UPGRADE)
        }
        refresh++
    }
    val singleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { refresh++ }

    val askPrecise = {
        upgrading = location == LocationPermission.COARSE
        // Mõlemad korraga: süsteem näitab siis valikut „täpne / ligikaudne“
        preciseLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        )
    }

    if (!playServices) {
        Column(modifier = Modifier.fillMaxSize()) {
            PlayServicesBar()
            content(false)
        }
        return
    }

    if (step == ConsentStep.DISCLOSURE) {
        Disclosure(
            onContinue = {
                scope.launch { PermissionLog.markAsked(context, PermissionLog.DISCLOSURE) }
                askPrecise()
            },
            onLater = {
                scope.launch { PermissionLog.markAsked(context, PermissionLog.DISCLOSURE) }
            },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (step != ConsentStep.DONE) {
            MissingPermissionBar(
                step = step,
                location = location,
                allowAllTheTime = context.allowAllTheTimeLabel(),
                onAllow = {
                    when (step) {
                        ConsentStep.PRECISE_LOCATION, ConsentStep.UPGRADE_TO_PRECISE -> askPrecise()
                        ConsentStep.ACTIVITY_RECOGNITION ->
                            singleLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        // Android 11+ viib see päring seadetesse, Android 10 näitab dialoogi
                        ConsentStep.BACKGROUND_LOCATION ->
                            singleLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        ConsentStep.OPEN_SETTINGS, ConsentStep.DISCLOSURE, ConsentStep.DONE ->
                            context.openAppSettings()
                    }
                },
                onOpenSettings = { context.openAppSettings() },
            )
        }
        content(step == ConsentStep.DONE)
    }
}

/** DataStore'i voog olekuks; `null` tähendab „ketas pole veel vastanud“. */
@Composable
private fun Flow<Boolean>.collectAsNullableState(): androidx.compose.runtime.State<Boolean?> {
    val state = remember(this) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(this) { collect { state.value = it } }
    return state
}

/**
 * Selgitus: mida rakendus teeb, et ta teeb seda ka suletuna, kuhu andmed
 * lähevad ja mida küsitakse järgmisena. Neli lauset, neli fakti.
 */
@Composable
private fun Disclosure(onContinue: () -> Unit, onLater: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.consent_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.consent_what))
        Text(stringResource(R.string.consent_always))
        Text(stringResource(R.string.gate_why_where))
        Text(stringResource(R.string.consent_steps))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.consent_continue))
        }
        TextButton(onClick = onLater, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.consent_later))
        }
    }
}

/** Riba kaardi kohal: mis puudu on ja üks nupp selle parandamiseks. */
@Composable
private fun MissingPermissionBar(
    step: ConsentStep,
    location: LocationPermission,
    allowAllTheTime: String,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = when (step) {
                    ConsentStep.PRECISE_LOCATION -> stringResource(R.string.discovery_off_location)
                    ConsentStep.UPGRADE_TO_PRECISE -> stringResource(R.string.discovery_off_coarse)
                    // Ligikaudne on olemas: puudu on ainult täpne, mitte kogu asukoht
                    ConsentStep.OPEN_SETTINGS -> stringResource(
                        if (location == LocationPermission.COARSE) {
                            R.string.discovery_off_coarse_blocked
                        } else {
                            R.string.discovery_off_blocked
                        }
                    )
                    ConsentStep.ACTIVITY_RECOGNITION ->
                        stringResource(R.string.discovery_off_activity)
                    ConsentStep.BACKGROUND_LOCATION ->
                        stringResource(R.string.discovery_off_background, allowAllTheTime)
                    ConsentStep.DISCLOSURE, ConsentStep.DONE -> ""
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAllow) {
                    Text(
                        stringResource(
                            when (step) {
                                ConsentStep.UPGRADE_TO_PRECISE -> R.string.gate_allow_precise
                                ConsentStep.OPEN_SETTINGS -> R.string.gate_open_settings
                                else -> R.string.consent_allow
                            }
                        )
                    )
                }
                // Keeldutud taust- ja tegevusloa dialoogi süsteem enam ei näita
                if (step == ConsentStep.ACTIVITY_RECOGNITION ||
                    step == ConsentStep.BACKGROUND_LOCATION
                ) {
                    OutlinedButton(onClick = onOpenSettings) {
                        Text(stringResource(R.string.gate_open_settings))
                    }
                }
            }
        }
    }
}

/** Riba ilma nuputa: Play teenuseid ei saa rakendus ise parandada. */
@Composable
private fun PlayServicesBar() {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            text = stringResource(R.string.discovery_off_play_services),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Preview(name = "Selgitus", showBackground = true, heightDp = 560)
@Composable
private fun DisclosurePreview() {
    UdukaartTheme { Disclosure({}, {}) }
}

@Preview(name = "Ligikaudne", showBackground = true, heightDp = 160)
@Composable
private fun CoarseBarPreview() {
    UdukaartTheme {
        MissingPermissionBar(ConsentStep.UPGRADE_TO_PRECISE, LocationPermission.COARSE, "", {}, {})
    }
}

@Preview(name = "Taustaluba", showBackground = true, heightDp = 180)
@Composable
private fun BackgroundBarPreview() {
    UdukaartTheme {
        MissingPermissionBar(
            ConsentStep.BACKGROUND_LOCATION,
            LocationPermission.FINE,
            stringResource(R.string.consent_allow_always_label),
            {},
            {},
        )
    }
}
