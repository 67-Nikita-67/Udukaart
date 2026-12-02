Kontrolltöö 1

Ülesanne 1 – Loe Logcatist elutsüklit
Kasutasin Pixel 8 emulaatorit (Android 16, API 36) ja Logcati filtrit package:mine tag:Udukaart.
Rakenduse käivitamine:
onCreate → onStart
Koduekraani nupule vajutamine:
onStop
Rakendusse tagasi tulemine:
onStart
onCreate ei ilmunud uuesti, sest Activity jäi mällu ja seda ei loodud uuesti.
Ekraani pööramine:
onStop → onDestroy → onCreate → onStart
Ekraani pööramisel muutub konfiguratsioon. Android hävitab vana Activity ja loob uue.
onCreate ilmub uuesti ka siis, kui Android lõpetab rakenduse protsessi ja kasutaja avab rakenduse uuesti.
Logi ei tohi sisaldada isikuandmeid, sest need võivad sattuda teiste inimeste kätte. Näiteks ei tohi logida kasutaja asukohta, paroole ega muid tundlikke andmeid.
Kõik elutsükli logiread kasutavad sama silti Udukaart.


Ülesanne 2 – Paranda katkine manifest

Parandatud neli viga:
Lisasin android:exported="true", et rakendust saaks ikoonilt käivitada.
Parandasin Activity nime .MainActivty → .MainActivity.
Lisasin internetiõiguse android.permission.INTERNET.
Asendasin rakenduse nime viitega @string/app_name.
Rakenduse nimi tuleb nüüd failist strings.xml. Inglise keeles on nimi Fog Map ja eesti keeles Udukaart.
Rakendus paigaldub ja käivitub ilma vigadeta. Rakendust saab avada ka telefoni ikoonilt.


Ülesanne 3 – Versioonihaldus korda

Lõin projekti juurkaustas Giti hoidla käsuga git init.

.gitignore
*.iml – Android Studio moodulite failid.
.gradle/ – Gradle'i ajutised failid ja vahemälu.
build/ – projekti ehitustulemused.
local.properties – kohaliku Android SDK asukoht.
.idea/ – Android Studio seaded.
.kotlin/ – Kotlini ajutised failid.
*.apk – Androidi paigaldusfailid.
*.aab – rakenduse avaldamise failid.
*.jks ja *.keystore – võtmehoidlad.
keystore.properties – allkirjastamise seaded ja paroolid.
secrets.properties – salajased võtmed.
.env ja .env.* – keskkonnamuutujad ja võimalikud saladused.

Eemaldasin ajutiselt build/ välistuse. Pärast käsku git status ilmusid nimekirja ehitustulemused. Kui lisasin välistuse tagasi, kadusid need failid nimekirjast.
Hoidlasse lisasin lähtekoodi, ressursid, manifesti, Gradle'i failid, vastused ja ekraanipildid.


Ülesanne 4 – Lisa sõltuvus versioonikataloogi kaudu

Lisasin projekti DataStore Preferences teegi versiooniga 1.1.1.
Teegi versioon ja nimi on failis 'libs.versions.toml'. Failis 'app/build.gradle.kts' kasutasin viidet 'implementation(libs.androidx.datastore.preferences)'.
Gradle'i sünkroniseerimine õnnestus ja rakendus töötab.
Mitu seadet kadus minSdk 34 juures?

Kadus 0 seadet, sest minu ainus emulaator Pixel 8 kasutab API 36. Vanemad seadmed, mille API on alla 34, ei oleks enam toetatud.
Pärast katset muutsin minSdk tagasi väärtusele 29.
Mis vahe on compileSdk, minSdk ja targetSdk vahel?

compileSdk – Android SDK versioon, millega rakendus kompileeritakse.
minSdk – minimaalne Androidi versioon, millel rakendus töötab.
targetSdk – Androidi API tase, mille käitumisreeglite jaoks rakendus on mõeldud.

Miks on versioonikataloog parem?
Kõik teekide versioonid on ühes failis. Neid on lihtsam muuta ja hallata.

Mida teeb BOM ja miks Compose seda kasutab?
BOM aitab valida omavahel sobivad Compose'i teekide versioonid. Iga Compose'i teegi versiooni ei pea eraldi määrama.

Mis juhtub, kui kaks moodulit nõuavad sama teegi eri versiooni?
lahendab versioonikonflikti ja valib tavaliselt kõrgema versiooni, kui teised versioonipiirangud seda lubavad.