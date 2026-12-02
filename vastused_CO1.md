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


Ülesanne 5 – Udukaardi ekraanikaart ja õigused

1. Rakenduse ekraanid.

Kaart

Näitab kasutaja asukohta, läbitud teid ja avastatud protsenti.
Osaliselt töötab võrguta, Google Mapsi kaardipilt vajab internetti.

Avastatud

Näitab avastatud tänavaid, statistikat ja kõndide ajalugu.
Töötab võrguta

Album

Näitab kasutaja tehtud fotosid ja nende asukohti.
Töötab võrguta, välja arvatud kaardipilt.

Seaded

Võimaldab muuta rakenduse seadeid ja hallata isikuandmeid.
töötav võrguta, välja arvatud linna allalaadimine ja pilvevarundus.

2. Jälgimine ja andmete eksport.

Kasutaja saab jälgimise välja lülitada ja oma andmed eksportida seadete ekraanil. Kaardi ekraanil saab jälgimise kiiresti peatada.

3. Ligipääsetav alternatiiv.

Kaardi ligipääsetav alternatiiv on tänavate nimekiri Avastatud-ekraanil. Seda saab kasutada ka ekraanilugejaga.

4. Ekraanide õigused.

Kaart – asukoht, taustaasukoht, kehaline aktiivsus, kaamera ja teavitused.
Avastatud – asukoht lähedalasuvate tänavate leidmiseks.
Album – kaamera ja asukoht uue foto tegemisel.
Seaded – biomeetriline autentimine ning jälgimise aktiveerimisel vajalikud õigused.

Olemasolevate fotode ja ajaloo vaatamiseks ei ole vaja uut asukohaõigust.

5. Õiguste küsimine.

ACCESS_FINE_LOCATION ja ACCESS_COARSE_LOCATION

Kui kasutaja soovib kasutada oma asukohta.
Asukoha ja läbitud tee määramiseks.

ACCESS_BACKGROUND_LOCATION

Automaatse jälgimise sisselülitamisel, pärast tavalise asukohaõiguse saamist.
Kõndimise salvestamiseks ka siis, kui telefon on taskus.

ACTIVITY_RECOGNITION

Automaatse jälgimise sisselülitamisel.
Kõndimise ja muu liikumise eristamiseks.

CAMERA

Kaamera nupule vajutamisel.
Foto tegemiseks.

POST_NOTIFICATIONS

Teavituste või automaatse jälgimise aktiveerimisel, alates Android 13-st.
Jälgimise oleku ja uute avastuste näitamiseks.

USE_BIOMETRIC

Seadete avamisel küsitakse biomeetrilist kinnitust.
Isikuandmete kaitsmiseks.

INTERNET

Kasutajalt eraldi ei küsita.
Kaardi ja tänavavõrgu allalaadimiseks.

Taustaasukoht on kõige rangem asukohaõigus. Seda küsitakse eraldi ja ainult siis, kui kasutaja soovib automaatset jälgimist.
Taustal salvestamiseks on manifestis vajalikud ka FOREGROUND_SERVICE ja alates API 34-st FOREGROUND_SERVICE_LOCATION.

6. Õigusest keeldumine.

Kui kasutaja keeldub asukohaõigusest, siis rakendus ei salvesta tema asukohta ega ava uusi tänavaid.
Rakendus ei lähe katki. Kasutaja saab vaadata varem salvestatud andmeid, statistikat ja fotosid ning kasutada seadeid.
Kui kasutaja keeldub taustaasukoha õigusest, ei tööta automaatne jälgimine taustal.
Kui kasutaja keeldub kaameraõigusest, ei saa ta uusi fotosid teha.
Kui kasutaja keeldub kehalise aktiivsuse õigusest, ei saa rakendus automaatselt kõndimist usaldusväärselt tuvastada.
Kui kasutaja keeldub teavituste õigusest, ei kuvata tavalisi teavitusi.

7. Privaatsus.
Kontrollisin õiguste nimekirja projektikirjelduse privaatsuse peatükiga.

Automaatne jälgimine on vaikimisi välja lülitatud.
Õigusi küsitakse ainult vajaduse korral.
Kasutaja saab jälgimise igal ajal peatada.
Isikuandmeid hoitakse seadmes ja ajalugu krüpteeritakse.
Krüpteerimisvõti asub Androidi Keystore'is.
Asukohaandmeid ei lisata Androidi automaatvarundusse.
Kasutaja saab oma andmed eksportida või täielikult kustutada.
Pilvevarundus on vabatahtlik ja vaikimisi välja lülitatud.
Seaded on kaitstud biomeetrilise kinnitusega.
Enne foto jagamist saab eemaldada asukohaandmed.