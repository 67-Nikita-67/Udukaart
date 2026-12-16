# C16 – Väljalase, avaldamine ja mobiilimaastik
## Ülesanne 1 – Väljalaskevalmidus

Enne viimase ülesande alustamist kontrollisin oma projekti ja eelmiste ülesannete teste.
Käivitasin kõik JVM-testid uuesti.
Tulemus oli BUILD SUCCESSFUL in 28s.
Rakendus ehitamise tulemus oli BUILD SUCCESSFUL in 1s.
Minu rakenduse compileSdk on 36, targetSdk on 36 ja minSdk on 29.
Minimaalne toetatud Androidi versioon on Android 10.

### Rakenduse õigused

Kontrollisin AndroidManifest.xml faili.
Enne C16 muudatusi oli seal üheksa õigust.
INTERNET – interneti kasutamiseks.
ACCESS_NETWORK_STATE – võrguühenduse kontrollimiseks.
ACCESS_COARSE_LOCATION – ligikaudse asukoha kasutamiseks.
ACCESS_FINE_LOCATION – täpse asukoha kasutamiseks.
ACCESS_BACKGROUND_LOCATION – asukoha kasutamiseks taustal.
ACTIVITY_RECOGNITION – kasutaja liikumise ja kõndimise tuvastamiseks.
FOREGROUND_SERVICE – esiplaani teenuse kasutamiseks.
FOREGROUND_SERVICE_LOCATION – asukoha tüüpi esiplaani teenuse kasutamiseks.
POST_NOTIFICATIONS – teavituste näitamiseks. Lisasin ka REQUEST_IGNORE_BATTERY_OPTIMIZATIONS õiguse aku optimeerimise erandi küsimiseks.
Taustaasukoha kasutamist tuleb Google Playle eraldi põhjendada.
Rakendus peab kasutajale selgitama, miks sellist õigust vaja on.

### Andmete turvalisus

Rakendus kasutab asukohaandmeid, fotosid ja kasutaja ajalugu.
Asukohaandmed võivad olla tundlikud, sest nende järgi saab teada, kus inimene on liikunud. GPS-koordinaatide kaitsmiseks kasutan rakenduses krüpteerimist.
Kasutaja saab oma ajalugu kustutada ja andmeid eksportida.
Enne avaldamist tuleb kontrollida ka Google Mapsi ja teiste teekide andmetöötlust.

### Rakenduse versioon

versionName on versiooni nimi, mida kasutaja näeb.
versionCode on arv, mille järgi Android saab aru, milline versioon on uuem.
Näiteks:
1.5.0-rc1 = 1050001
1.5.0-rc2 = 1050002
1.5.0 = 1050099
1.5.1 = 1050199

Lõpliku versiooni number peab olema suurem kui eelmisel versioonil.
Minu rakenduse lõplik versioon on 1.0.0. versionCode on 1000099.
Lisasin ka ReleaseVersion.kt faili ja selle jaoks testid.

### JVM-testide piirangud

JVM-testid ei saa täielikult kontrollida:
1. Rakenduse digitaalset allkirja.
2. R8 optimeeritud rakenduse tegelikku tööd.
3. Google Play avaldamise kontrolli.

Sellepärast tuleb lisaks testidele ehitada ja käivitada ka release-versioon.


## Ülesanne 2 – Kolm väljalaske viga

BrokenRelease.kt failis oli kolm viga.
Parandasin allkirjastamise,
sunduuenduse ja analüütika loogikat.
Lisasin ka feature flag kontrolli.

### Esimene viga – allkirjastamine

Esimeses lahenduses kasutati vaikimisi paroole, kui keskkonnamuutujad puudusid.
See ei ole turvaline, sest keegi võib saada paroolid lähtekoodist.
Parandatud lahenduses kontrollin, kas kõik vajalikud saladused on olemas.
Kui üks neist puudub, siis allkirjastamise konfiguratsiooni ei looda.

Kasutan järgmisi keskkonnamuutujaid:

- UDUKAART_KEYSTORE_BASE64
- UDUKAART_STORE_PASSWORD
- UDUKAART_KEY_ALIAS
- UDUKAART_KEY_PASSWORD

Base64 ei ole krüpteerimine. See on ainult andmete esitamise viis.
Päris allkirjastamise võtit ja paroole ei tohi panna GitHubi.
Kui võti on juba avalikku hoidlasse jõudnud,
siis tuleb see välja vahetada.
Ainult faili kustutamisest ei piisa, sest fail võib jääda Git ajalukku.
Võõra hoidla pull request võib läbida tavalised testid ilma päris võtmeta.
Sellisele ehitusele ei ole vaja anda allkirjastamise saladusi.
Lisasin vajalikud failitüübid .gitignore faili.
Kontrollisin ka git check-ignore käsuga, et keystore.properties ei läheks GitHubi.
Git ei jälgi minu allkirjastamise võtit ega paroolide faili.

### Teine viga – sunduuendus

Vanas lahenduses pidi kasutaja uuendama rakendust iga uue versiooni korral.
See ei ole alati vajalik.
Parandatud lahenduses on kolm võimalust:

NONE – uuendamist ei ole vaja.
OPTIONAL – uuendamine on soovituslik.
FORCE – uuendamine on vajalik.

Kui vana versioon veel töötab ja on toetatud, ei pea kasutajat kohe uuendama sundima.
Kui vana versioon ei ole enam toetatud, siis võib uuendamine olla kohustuslik.

### Kolmas viga – analüütika

Vanas lahenduses saadeti analüütikasse kasutaja koordinaadid ja linna nimi.
Ka ümardatud koordinaadid võivad anda infot kasutaja asukoha kohta.
Eemaldasin sündmusest koordinaadid ja linna nime.
Analüütika saatmiseks peab olema kasutaja nõusolek.
Minu lahendus kontrollib sündmusi, aga ei lisa päris analüütikaserverit.

### Feature flag

Feature flag võimaldab funktsiooni sisse või välja lülitada.
See on kasulik siis, kui uus funktsioon ei tööta õigesti.
Kui server ei vasta või väärtus puudub, siis jääb uus funktsioon välja lülitatuks.
See on turvalisem vaikimisi käitumine.
Samuti saab määrata, kui suur osa kasutajatest saab uut funktsiooni kasutada.

### Testimine

Lõin BrokenReleaseTest.kt faili.
Testid kontrollivad puuduvaid saladusi, allkirjastamise konfiguratsiooni, uuendamise reegleid ja analüütikat.
Samuti kontrollivad testid feature flag käitumist ilma serverita.


## Ülesanne 3 – Asukoha põhjendus ja kontroll

Udukaart kasutab taustaasukohta, et automaatselt tuvastada kõndimist ja märkida läbitud tänavameetrid kaardile.
Esiplaani asukohaloast ei piisa, sest kõndimine võib alata ka siis, kui rakendus ei ole nähtav.
Kasutaja ei pea iga kord salvestamist käsitsi käivitama.
Kui kasutaja ei anna taustaasukoha luba, siis automaatne avastamine ei tööta.
Kaart, fotod ja varasem ajalugu peavad siiski kasutatavad olema.

### Video stsenaarium

Koostasin 30-sekundilise video stsenaariumi.
0–4 sekundit:
rakendus selgitab asukoha vajadust.
4–7 sekundit:
kasutaja lubab täpse asukoha.
7–10 sekundit:
kasutaja lubab liikumistuvastuse.
10–14 sekundit:
kasutaja annab taustaasukoha loa.
14–19 sekundit:
kõnni algus käivitab salvestamise.
19–22 sekundit:
näidatakse salvestamise püsiteavitust.
22–26 sekundit:
kasutaja keeldub taustaasukoha loast.
26–30 sekundit:
kaart ja varasem ajalugu on kasutatavad.

Stsenaariumi eesmärk on näidata, miks rakendus vajab taustaasukohta.
Lisasin projekti background_video.md faili.

### Privaatsuspoliitika

Lisasin ka privacy_policy.md faili.
Seal selgitasin, milliseid andmeid rakendus kasutab ja miks neid vaja on.
Kasutaja peab saama ise otsustada, kas ta lubab asukoha kasutamist.
Samuti peab kasutaja saama oma andmeid kustutada.

### Automaatne kontroll

Lõin Justification.kt faili.
Kontroll ei kasuta Androidi klasse.
See kontrollib, kas põhjendus nimetab konkreetset rakenduse funktsiooni.
Samuti kontrollib see video kaadreid, video kestust ja privaatsuspoliitika väiteid.
Puuduv kaader ja liiga pikk video on erinevad vead.
Lõin ka JustificationTest.kt faili.
Testides kontrollin tervet deklaratsiooni ja tahtlikult puudulikke deklaratsioone.

### Google Play võimalikud keeldumise põhjused

1. Taustaasukoha põhjendus on liiga üldine.
Selle vältimiseks kirjeldan konkreetset automaatse kõndimise tuvastamise funktsiooni.
2. Video ei näita kõiki vajalikke samme.
Selle vältimiseks koostasin stsenaariumi ja lisasin puuduvate kaadrite kontrolli.
3. Privaatsuspoliitika ei vasta rakendusele.
Selle vältimiseks kontrollin deklaratsiooni väiteid ja kirjeldatud funktsioone.
Praegu on olemas video stsenaarium.
Päris tõendusvideo tuleb salvestada enne rakenduse avaldamist Google Plays.

## Ülesanne 4 – Väljalaske ahel

Lõin ReleaseChain.kt faili.
Väljalaske olek sisaldab:

- Versiooni numbrit.
- Väljalaske rada.
- Kasutajate osakaalu.
- Olekut.
- Lähtejoont.
- Ajalugu.

Lähtejoon sisaldab eelmise terve versiooni mõõdikuid.
Väljalaske rajad on:

INTERNAL – sisemine testimine.
CLOSED – suletud testimine.
OPEN – avatud testimine.
PRODUCTION – avalik väljalase.

### Järkjärguline väljalase

Minu lahenduses algab väljalase ühest protsendist kasutajatest.
Väljalaske sammud on:
1%, 5%, 20%, 50% ja 100%.

Kui mõõdikud on korras, saab liikuda järgmisele sammule.
Kui kasutajaid on liiga vähe, siis jääb väljalase praegusele sammule.
Minimaalne kasutajate arv on 500.
Crash rate näitab rakenduse krahhide määra.
ANR näitab olukordi, kus rakendus ei vasta.
Minu mudelis on crash rate piir 1,09%.
ANR piir on 0,47%.
Kui mõõdikud on liiga halvad, siis väljalase peatatakse.
Samuti võrdlen uusi mõõdikuid eelmise terve versiooni mõõdikutega.

### Peatamine ja taastumine

Kui väljalase peatatakse, siis rohkem kasutajaid uuendust ei saa.
Kasutajad, kes on uuenduse juba saanud, jäävad selle versiooni peale.
Peatamine ei eemalda nende rakendust.
Probleemi parandamiseks tuleb luua uus versioon.
Uue versiooni number peab olema suurem kui peatatud versiooni number.
Uus väljalase algab uuesti ühest protsendist.
Kasutan muutumatuid olekuid.
Iga üleminek loob uue oleku ja vana olek ei muutu.

### Invariandid

1. Osakaal peab olema 1 ja 100 protsendi vahel.
2. Sama versiooni osakaal ei tohi väheneda.
3. Versiooni number ei tohi väheneda.
4. Peatatud väljalase ei tohi ise jätkuda.
5. Taastumine vajab uut versiooni.
6. Ahel peab saama jõuda 100 protsendini.

Lõin ReleaseChainTest.kt faili.
Testid kontrollivad tervet väljalaske teed, peatamist igal sammul ja taastumist.
Samuti kontrollin 100 juhuslikku väljalaske ahelat.
Kui testis tekib viga, näitab veateade juhusliku generaatori seed väärtust.
Minu lahendus on väljalaske simulatsioon.
Päris kasutajatele ma rakendust
Google Play kaudu ei avaldanud.


## Ülesanne 5 – R8 ja hoiureeglid

R8 aitab vähendada rakenduse suurust.
See eemaldab kasutamata koodi, optimeerib koodi ja muudab klasside nimesid.
Kõiki klasse ei saa vabalt eemaldada ega ümber nimetada.
Mõnda klassi kutsub Android või teek nime järgi.
Näiteks:

MainActivity – AndroidManifest.
CityPickerActivity – AndroidManifest.
TrackingService – AndroidManifest.
DiscoveryTile – AndroidManifest.
ActivityTransitionReceiver – AndroidManifest.
UdukaartDatabase_Impl – Room.
VisitCheckWorker – WorkManager.
RetentionWorker – WorkManager.
C14ChainWorker – WorkManager.

Retrofit kasutab liideseid ja annotatsioone.
Kui vajalik klass või meetod eemaldatakse, siis võib rakendus valesti töötada.

### Hoiureeglite kontroll

Lõin KeepRules.kt ja KeepRulesTest.kt failid.
Nende abil saab kontrollida,
kas vajalik tõendirida on olemas.
Kontroll leiab ka liiga laia hoiureegli.
Kogu rakenduse paketi alles hoidmine ei ole hea lahendus.
See võib takistada R8 optimeerimist.
Lõin ka proguard-rules.pro faili.
Ma ei lisanud sinna reeglit, mis hoiaks kogu rakenduse alles.
Kasutasin Androidi ja teekide olemasolevaid hoiureegleid.

### R8 väljundfailid

R8 väljundis kasutatakse järgmisi faile:
configuration.txt – ühendatud hoiureeglid.
mapping.txt – algsed ja muudetud nimed.
seeds.txt – reeglitega alles hoitud elemendid.
usage.txt – eemaldatud elemendid.

Mapping-fail aitab muuta hägustatud krahhijälje uuesti loetavaks.
Kontrollisin configuration.txt faili.
Leidsi sealt erinevate teekide reeglid.
Näiteks:

- Room.
- WorkManager.
- Retrofit.
- Kotlin Serialization.
- Navigation.
- DataStore.
- Lifecycle.
- Google Maps.
- Coroutines.

Roomi reeglites oli järgmine reegel:-keep class * extends androidx.room.RoomDatabase
See aitab säilitada Roomi andmebaasi klasse.
Retrofitil olid reeglid annotatsioonide ja Signature atribuudi jaoks.
Kotlin Serializationil olid oma reeglid serialiseerimise jaoks.
WorkManageri reeglid tulid samuti teegist.
Sain aru, et kõiki hoiureegleid ei ole vaja ise kirjutada.
Paljud teegid lisavad vajalikud reeglid automaatselt.
### Teegi reeglite eemaldamine

Minu projektis kasutatakse AGP versiooni 8.13.2. ignoreFrom katse jaoks vajalik võimalus on uuemas AGP versioonis.
Ma ei uuendanud kogu projekti Gradle'i süsteemi, sest see võis mõjutada eelmisi ülesandeid.
Sellepärast ei ole teegi reeglite eemaldamise ja päris krahhi katse dokumenteeritud.

### Rakenduse suurus enne ja pärast R8

Ehitasin rakenduse kaks korda.
Esimest korda ehitasin release-versiooni ilma R8 optimeerimiseta.
Teist korda ehitasin release-versiooni
koos R8 ja ressursside optimeerimisega.
Tulemused:
| Fail | Suurus baitides | Suurus MiB |
| APK ilma R8-ta | 48253458 | 46,02 |
| APK koos R8-ga | 3893235 | 3,71 |
| AAB | 4770525 | 4,55 |

Arvutasin APK suuruse vähenemise
järgmise valemiga:
(enne - pärast) / enne × 100.
Tulemus oli 91,93%.
Rakendus muutus umbes 12,4 korda väiksemaks.
Minu jaoks oli see väga suur erinevus.
Sain aru, kui palju kasutamata koodi ja ressursse võib rakenduses olla.

### Rakenduse allkirjastamine

Lõin Android Studios oma allkirjastamise võtme.
Võti asub väljaspool projekti kausta.
Paroolide jaoks kasutan keystore.properties faili.
Võtit ja paroole ei pannud GitHubi.
Alguses tekkis mul allkirjastamisel
parooliga seotud probleem.
Kontrollisin võtme seadistusi ja lõpuks õnnestus rakendus allkirjastada.
Kontrollisin APK digitaalset allkirja apksigner tööriistaga.
Kontrolli tulemus oli:
Verifies.
Verified using v2 scheme: true.
Number of signers: 1.
Key algorithm: RSA.
Key size: 2048 bits.

See tähendab, et APK digitaalne allkiri läbis kontrolli.

### APK ja AAB

APK on fail, mida saab otse
Androidi seadmesse paigaldada.
AAB on avaldamiseks mõeldud pakett.
Google Play saab AAB põhjal luua APK-d, mis sobivad konkreetse kasutaja seadmele.
Minu projekti lõplikud väljalaskefailid on:
- udukaart-before-r8.apk
- udukaart-after-r8.apk
- udukaart-release.aab

Kõik kolm faili on edukalt loodud.

### Release-versiooni kontroll

Paigaldasin optimeeritud ja allkirjastatud
APK Pixel 8 emulaatorisse.
Emulaator kasutab Android 16 süsteemi.
Rakendus käivitus edukalt.
Release-versioonis on järgmised põhivaated:
- Map.
- Streets.
- Album.
- Settings.
- Search.

Debug-versiooni lisavaated Lifecycle,
State ja Intents ei ole enam nähtavad.
Seenäitab, et diagnostika on
release-versioonis välja lülitatud.
Rakenduse avalehel oli näha:
Linn: Tallinn.
GPS-punktide arv: 10.
Avastatud osakaal: 33,1%.
Google Mapsi kaart ei olnud nähtav, sest projektis puudub Maps API võti.
See piirang oli olemas ka enne R8 kasutamist.
Rakenduse käivitamine õnnestus ja põhivaated olid olemas.

### R8 ja turvalisus

R8 ei ole täielik turvameede.
See muudab lähtekoodi lugemise raskemaks, aga ei kaitse kõiki saladusi.
Rakendusse ei tohi panna serveri paroole ega teisi olulisi saladusi.
Olulised andmete ja õiguste kontrollid peavad toimuma ka serveris.


## Kokkuvõte

Selle töö käigus sain rohkem teada Androidi rakenduse avaldamisest.
Õppisin, kuidas luua allkirjastamise võtit, kuidas allkirjastada rakendust ja kuidas kontrollida digitaalset allkirja.
Samuti sain aru, miks on oluline hoida võtmeid ja paroole turvaliselt.
Õppisin, kuidas töötab järkjärguline väljalase ja miks tuleb mõõdikuid jälgida.
R8 kasutamine oli minu jaoks huvitav, sest rakenduse suurus vähenes väga palju.
Enne optimeerimist oli APK suurus 46,02 MiB ja pärast optimeerimist 3,71 MiB.
Suurus vähenes 91,93%.
Töö lõpus lõin APK ja AAB failid, kontrollisin APK allkirja ja käivitasin rakenduse emulaatoris.
Kogu projekti jooksul õppisin palju
Kotlini, Androidi, andmebaaside, võrguühenduse ja testimise kohta.
Alguses oli projekt üsna lihtne, aga iga ülesandega lisandus uusi funktsioone.
Nüüd on mul olemas Androidi rakendus, mida saab ehitada, testida, allkirjastada ja seadmesse paigaldada.
Olen saanud selle projektiga palju praktilist kogemust Androidi arenduses.