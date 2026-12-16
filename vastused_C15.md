# C15 – Testimine, jõudlus, ligipääsetavus ja lokaliseerimine

## Ülesanne 1 – Projekti testipüramiid

Vaatasin õpetaja L15 näiteprojekti teste.
Näiteprojektis on kokku 503 testimeetodit:

- Tavalised testid – 396.
- Robolectricu testid – 91.
- Liidese testid – 16.

Tavalisi teste on kõige rohkem, sest need on
kiired ja neid on lihtne kirjutada.
Robolectric võimaldab testida Androidi koodi
ilma päris telefonita.
Liidese teste on vähem, sest need kontrollivad
suuremaid rakenduse osi ja kasutaja tegevusi.
Kui liidese teste oleks kõige rohkem,
siis võtaks testimine rohkem aega.
Sellepärast kasutatakse testipüramiidi,
mitte ümberpööratud püramiidi.
Compose'i teste saab JVM-is kiiresti käivitada,
sest iga testi jaoks ei ole vaja käivitada
päris telefoni ega emulaatorit.
JVM-testid ei saa täielikult kontrollida:

1. Päris GPS-i ja telefoni andureid,
   sest test kasutab simuleeritud keskkonda.
2. TalkBacki ja päris kaamera käitumist,
   sest need sõltuvad Androidi süsteemist.
3. Rakenduse tegelikku jõudlust ja mälukasutust,
   sest need sõltuvad konkreetsest seadmest.
AlbumScreenTest failis kasutatakse
onNodeWithText ja onNodeWithContentDescription.
Need otsivad elemente teksti ja kirjelduse järgi,
mitte elemendi ID järgi.
Sama semantikat kasutab ka ekraanilugeja.
TestTag võib olla märk sellest, et elemendil
puudub kasutaja jaoks arusaadav nimetus.
@Config(qualifiers = "et-rEE") määrab
testi jaoks eesti keele ja Eesti piirkonna.
Tänu sellele saab kontrollida päris
eestikeelset teksti.
FormattingTest failis kontrollitakse
erinevate keelte vormindamist ja mitmusevorme.
Vene keeles ei piisa tingimusest if (n == 1),
sest ka arvu 21 puhul kasutatakse ainsust.
Lokaadi annan funktsioonile parameetrina,
et tulemus ei sõltuks arvuti keelest.
Faili koordinaatide jaoks kasutatakse Locale.US,
sest koordinaatide kümnendkoha eraldaja
peab olema punkt, mitte koma.
LeakCanary aitab leida mälulekkeid.
Seda kasutatakse debug-versioonis,
sest tavakasutaja ei vaja seda tööriista.
Oma projekti kõik JVM-testid käivitasin käsuga:
.\gradlew.bat :app:testDebugUnitTest --rerun-tasks
Tulemus oli BUILD SUCCESSFUL in 27s.
Õpetaja näiteprojekti testide arv ja minu
projekti testide arv ei ole samad.


## Ülesanne 2 – Viis testi, mis midagi ei tõesta

Alguses lisasin projekti õpetaja BrokenTests.kt faili.
Käivitasin kõik viis algset testi.
Kõik testid läbisid edukalt.
Tulemus oli BUILD SUCCESSFUL in 5s.
Kuigi testid läbisid, ei tähendanud see,
et kõik funktsioonid töötasid õigesti.

### Esimene test

Esimene test kutsus välja matchPoint funktsiooni,
aga ei kontrollinud selle tulemust.
assertTrue(true) on alati tõene.
Parandatud test kontrollib, kas funktsioon
tagastab õige tänavalõigu.
Samuti kontrollin, et liiga kaugel oleva
punkti korral oleks tulemus null.

### Teine test

Teine test kontrollis ainult seda,
kas vähendustegur on suurem kui null.
Ka vale positiivse väärtusega oleks test läbinud.
Parandatud testis kontrollin täpset väärtust.
4000 × 3000 pildi ja 300 piksli
piirangu korral on minu lahenduses tulemus 16.
Väikese pildi puhul peab tulemus olema 1.

### Kolmas test

Kolmas test kontrollis ainult seda,
kas FakeLocationSource objekt on olemas.
See ei kontrollinud päris rakenduse loogikat.
Test võiks läbida ka siis, kui eemaldada
rakenuse asukoha töötlemise funktsioon.
Asendasin selle kauguse arvutamise testiga.
Kontrollin, et kahe punkti vaheline
kaugus oleks umbes 10 meetrit.
Samuti kontrollin nullkaugust ja seda,
et punktide järjekord ei muudaks kaugust.

### Neljas test

Neljas test kasutas süsteemi kellaaega
ja kontrollis ainult värsket asukohta.
Parandatud testis kasutan kindlat aega.
Kontrollin kolme erinevat olukorda:
- FRESH – värske asukoht.
- STALE – vana asukoht.
- UNKNOWN – asukoha aeg puudub.
Nii ei sõltu test süsteemi kellast.

### Viies test

Viies test kontrollis ainult seda,
kas tekst ei ole tühi.
Samuti püüdis test erindi kinni,
mistõttu võis test ka vea korral läbida.
Eemaldasin erindi neelamise ja kontrollin
nüüd täpset tulemust.
Inglise keeles peab tulemus olema 1.5 km.
Eesti keeles peab tulemus olema 1,5 km.
Kui kasutada süsteemi lokaati,
võib sama test erinevates arvutites
anda erineva tulemuse.
Sellepärast annan lokaadi parameetrina.

### Testide tulemused

Algsete testide tulemus:
BUILD SUCCESSFUL in 5s.
Parandatud testide tulemus:
BUILD SUCCESSFUL in 3s.
Pärast ülejäänud ülesannete tegemist
käivitasin BrokenTests testid uuesti.
Tulemus oli jälle BUILD SUCCESSFUL in 3s.
Kõik viis parandatud testi läbisid edukalt.
Sain aru, et roheline test ei tähenda alati,
et programm töötab õigesti.
Testide katvus võib kasvada ka siis,
kui funktsiooni tulemust ei kontrollita.
Oluline on kontrollida päris tulemust,
mitte ainult funktsiooni väljakutsumist.
assertTrue(true) ei kontrolli rakenduse tööd.
Hea test peab suutma leida vale tulemuse.
Kõigi viie funktsiooni tahtliku rikkumise
eraldi tulemused ei ole dokumenteeritud.


## Ülesanne 3 – Ligipääsetavus ja lokaliseerimine

Lõin AccessibleScreens.kt faili,
et parandada rakenduse ligipääsetavust.
Lisasin tagasinupule contentDescription.
Nüüd saab ekraanilugeja aru,
mida see nupp teeb.
Tagasinupu minimaalne suurus on 48 dp.
Albumi nupul on tekst ja ikoon.
Ikoon contentDescription on null,
sest nupu tekst juba selgitab selle tegevust.
Kui ikoonil oleks sama kirjeldus,
võiks TalkBack sama teksti kaks korda lugeda.
Linna nimele lisasin heading semantika.
Määrasin ka linna nime ja avastamise
protsendi lugemise järjekorra.
GPS-punktide ja fotode arvu jaoks
kasutan plurals ressursse.
Lisasin uued tekstid kolmes keeles:
- Eesti.
- Inglise.
- Vene.

Selle jaoks lõin accessibility_c15.xml failid
kolmes erinevas res kaustas:
- values
- values-et
- values-ru

Vene keele puhul kontrollisin arve
1, 3, 5 ja 21.

Arvu 21 puhul kasutatakse vene keeles
sama vormi nagu arvu 1 puhul.
Lõin AccessibleScreensTest.kt faili.
Testid otsivad elemente teksti
ja contentDescription järgi.
Ma ei kasutanud uusi testTag väärtusi.
Tagasinupu test kontrollib ka,
et nupu suurus oleks vähemalt 48 dp.

### Tahtlikult katkine test

Muutsin ajutiselt tagasinupu kirjeldust.
Enne:
contentDescription = description
Pärast:
contentDescription = null
Seejärel käivitasin backButtonHasDescription testi.
Testi tulemus:
1 test completed, 1 failed.
BUILD FAILED in 9s.
See oli oodatud tulemus.
Test leidis vea, sest tagasinupul
ei olnud enam vajalikku kirjeldust.
See tõestas, et test kontrollib
päriselt nupu ligipääsetavust.
Pärast katset taastasin õige kirjelduse.
Käivitasin kõik AccessibleScreensTest testid uuesti.
Tulemus oli BUILD SUCCESSFUL in 9s.
Kõik selle klassi testid läbisid edukalt.
TalkBacki, Accessibility Scanneri ja 200% fondi
täieliku praktilise kontrolli tulemused
ei ole dokumenteeritud.


## Ülesanne 4 – Invariandid

Lõin Invariants.kt ja InvariantsTest.kt failid.
Generaator loob erinevaid kõnniradu.
Kasutan juhuslike arvude generaatorit,
millele annan seed väärtuse.
Sama seed annab alati sama raja.
Kui testis tekib viga, saan kasutada
sama seed väärtust ja viga korrata.
Ühe sammu pikkus on umbes 0,5 kuni 2 meetrit.
Genereeritud rajad on erineva pikkuse
ja kujuga.
Generaator ei kasuta Androidi klasse.
Lõin neli peamist invarianti.
1. Sobitamine ei tagasta kunagi tänavalõiku,
   mida tänavavõrgus ei ole.
2. Sama raja kaks sobitamist
   annavad sama tulemuse.
3. Uute punktide lisamisel
   avastatud osakaal ei vähene.
4. Avastatud osakaal jääb alati
   nulli ja ühe vahele.
Iga peamist invarianti kontrollin
100 erineva seed väärtusega.
Kontrollin ka tühja rada ja tühja võrku.
Tühja raja korral ei tohi tekkida erindit.
Sama raja uuesti töötlemisel ei tohi
sama tänavalõiku kaks korda arvestada.
Kui test kukub, näitab veateade seed väärtust.
Nii on lihtsam viga üles leida.
Minu lahenduses arvutatakse osakaalu
sobitatud tänavalõikude järgi.
See ei asenda täpsete avatud lõiguosade
andmebaasi teste.

### Testide tulemused

Avasin Gradle'i HTML-aruande ja vaatasin
InvariantsTest klassi tulemusi.
Testide arv: 11.
Ebaõnnestunud testid: 0.
Vahele jäetud testid: 0.
Testide kestus: 0,124 sekundit.
Testide edukus: 100%.
Kõik 11 testi läbisid edukalt.
Ülesandes oli nõutud, et testid
töötaksid alla ühe sekundi.
Minu testid täitsid selle nõude.
Lõpiku kontrolli ajal käivitasin
InvariantsTest testid uuesti.
Tulemus oli BUILD SUCCESSFUL in 3s.
See on kogu Gradle'i töö kestus,
mitte ainult testide kestus.


## Ülesanne 5 – Käivitus ja kerimine

Selles ülesandes uurisin,
kuidas mõõta rakenduse jõudlust.
Lõin BenchmarkStats.kt faili.
Selle abil saab arvutada:
- Minimaalse väärtuse.
- Maksimaalse väärtuse.
- Mediaani.
- 95. protsentiili.
- Protsentuaalse erinevuse.
Mediaan on järjestatud väärtuste keskmine väärtus.
Kui väärtusi on paarisarv, siis arvutan
kahe keskmise väärtuse aritmeetilise keskmise.
95. protsentiil näitab väärtust,
    millest vähemalt 95% mõõtmistest
    ei ole suuremad.
Külm käivitus tähendab seda,
et rakenduse protsess ei tööta
ja rakendus tuleb uuesti käivitada.
Soe käivitus tähendab seda,
et protsess on juba mälus,
aga Activity tuleb uuesti käivitada.
Lisasin projekti eraldi benchmark-mooduli.
Macrobenchmark võimaldab mõõta
rakenduse jõudlust eraldi testimoodulis.
Käivituse mõõtmiseks kasutatakse
StartupTimingMetric mõõdikut.
Kerimise mõõtmiseks kasutatakse
FrameTimingMetric mõõdikut.
Selle abil saab mõõta kaadrite kestust.
Baseline Profile aitab Androidil
olulisi koodiosi ette kompileerida.
See võib muuta rakenduse käivitamise
ja kasutamise kiiremaks.
Jõudluse mõõtmiseks tuleb kasutada
release-tüüpi ehitust, mitte debug-versiooni.
Mõõtmine peab sisaldama vähemalt 10 kordust.
Kõigepealt tuleb mõõta rakendust ilma profiilita.
Seejärel tuleb luua Baseline Profile
ja mõõta rakendust uuesti.
Pärast seda tuleb muuta ühte kitsaskohta
ja teha kolmas mõõtmine.
Protsentuaalse erinevuse arvutamiseks
kasutan järgmist valemit:
(enne - pärast) / enne × 100.
Positiivne tulemus tähendab,
et mõõdetud tegevus muutus kiiremaks.
Negatiivne tulemus tähendab,
et mõõdetud tegevus muutus aeglasemaks.

### Testide tulemused

Lõin BenchmarkStatsTest.kt faili,
mis kontrollib statistika arvutamist.
Testid kontrollivad mediaani,
95. protsentiili ja protsentuaalset erinevust.
Käivitasin BenchmarkStatsTest testid.
Tulemus oli BUILD SUCCESSFUL in 3s.
Kõik selle klassi testid läbisid edukalt.

### Kasutatud seade

Emulaator: Pixel 8.
Androidi versioon: Android 16.
API versioon: 36.
Rakenduse debug-versiooni ehitamine
ja emulaatorisse paigaldamine õnnestus.
Gradle andis hoiatuse Baseline Profile
plugina ja Android Gradle Plugina
versioonide ühilduvuse kohta.
See hoiatus ei takistanud
JVM-testide käivitamist ega rakenduse ehitamist.

### Jõudluse mõõtmised

BenchmarkStatsTest kontrollib arvutusi,
mitte rakenduse tegelikku kiirust.
Külma ja sooja käivituse tegelikud mõõtmised,
kerimise kaadriajad ja Baseline Profile'i
mõju ei ole veel dokumenteeritud.
Samuti ei ole dokumenteeritud
nõrgema seadme mõõtmistulemusi.
Ilma tegelike mõõtmisteta ei saa öelda,
kui palju rakendus kiiremaks muutus
või kas optimeerimine tasus ära.


## Lõplik projekti kontroll

Pärast kõigi muudatuste tegemist
käivitasin C15 testid uuesti.
BrokenTests:
BUILD SUCCESSFUL in 3s.
AccessibleScreensTest:
BUILD SUCCESSFUL in 9s.
InvariantsTest:
BUILD SUCCESSFUL in 3s.
BenchmarkStatsTest:
BUILD SUCCESSFUL in 3s.
Seejärel käivitasin kõik projekti JVM-testid.
Kasutasin käsku:
.\gradlew.bat :app:testDebugUnitTest --rerun-tasks
Tulemus oli BUILD SUCCESSFUL in 27s.
Kõik selle käsuga käivitatud testid
läbisid edukalt.
Käivitasin ka rakenduse ehitamise käsuga:
.\gradlew.bat :app:assembleDebug
Tulemus oli BUILD SUCCESSFUL in 1s.
Seejärel paigaldasin rakenduse emulaatorisse.
.\gradlew.bat :app:installDebug
Tulemus oli BUILD SUCCESSFUL in 5s.
Rakendus paigaldati edukalt
Pixel 8 emulaatorisse.
C15 muudatused ei tekitanud
lõplikus JVM-testide kontrollis uusi vigu.


## Kokkuvõte

Selle töö käigus sain rohkem teada
testimisest, ligipääsetavusest,
lokaliseerimisest ja jõudlusest.
Sain aru, et test peab kontrollima
päris tulemust.
Ainult roheline test ei tähenda,
et programm töötab õigesti.
Samuti sain teada, kuidas kasutada
erinevaid keeli ja õigeid mitmusevorme.
Minu jaoks oli huvitav invariantide testimine,
sest ühe näite asemel saab kontrollida
palju erinevaid olukordi.
Kõik 11 invariantide testi läbisid edukalt
ja nende kestus oli ainult 0,124 sekundit.
Proovisin ka tahtlikult eemaldada
tagasinupu kirjelduse.
Test leidis vea ja ebaõnnestus.
Pärast parandamist töötasid testid jälle.
Sain ka aru, et rakenduse jõudlust
ei saa hinnata ainult tunde järgi.
Selle jaoks on vaja päris mõõtmisi.
Töö lõpus käivitasin kõik projekti JVM-testid,
ehitasin rakenduse ja paigaldasin selle
emulaatorisse.
Kõik need kontrollid õnnestusid.