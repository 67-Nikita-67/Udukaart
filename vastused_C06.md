Ülesanne 1 – Jälgi väärtust läbi kihtide

1. Rakenduses on Tartust avastatud 56,8%. Läbitud on 960 meetrit kokku 1690 meetrist.
2. Tänavate andmed tulevad FakeStreetRepositoryst. Data.kt failis ei ole Compose'i importe.
3. Protsent arvutatakse MapUiState'is, kasutades walkedMeters ja totalMeters väärtusi.
4. Andmete liikumine:
StreetRepository → MapViewModel → MapRoute → MapScreen.

5. Sõltuvused:

- StreetRepository tegeleb tänavate andmetega.
- MapViewModel tunneb StreetRepository ja LocationSource liideseid.
- MapRoute tunneb ViewModelit ja MapScreeni.
- MapScreen saab oleku ja tagasikutsed. Ta ei tunne ViewModelit ega NavControllerit.

6. MapScreen.kt failis on kolm eelvaadet: tavaline, valitud foto ja tühi linn. Eelvaated ei kasuta MapRoute'i.
7. AppContainer.kt failis määravad andmeallikad järgmised read:

val streetRepository: StreetRepository by lazy { FakeStreetRepository() }
val locationSource: LocationSource by lazy { FakeLocationSource() }

8. Selgitus:

Kui vahetada StreetRepository teostust, tuleb lisada uus teostus ja muuta AppContainerit. Ekraane ei pea muutma.
Protsent arvutatakse MapUiState'is, sest see on ekraanil kuvatav väärtus. Data.kt annab andmed ja MapScreen kuvab tulemuse.
MapRoute loob ViewModeli tehase kaudu, kogub olekut ja edastab andmed MapScreenile.
Data.kt kasutab korutiine ja Flow'd, kuid ei sõltu kasutajaliidesest. MapViewModel kasutab Lifecycle'i ja andmekihi liideseid.
MapViewModel saab mõlemad sõltuvused AppContainerist Factory kaudu.
MapScreeni saab eelvaadata näidisandmetega. MapRoute vajab ViewModelit ja rakenduse keskkonda.
Kontrollisin rakendust emulaatoris. Foto valik säilib ekraani pööramisel.



Ülesanne 2 – Paranda neli arhitektuuriviga

1. Asendasin remember abil loodud ViewModeli viewModel() funktsiooniga. ViewModel luuakse Factory kaudu.
2. Viisin kasutajale kuvatava teksti strings.xml faili.
3. Jagasin komponendi kaheks: BrokenProgressRoute ja BrokenProgressScreen. Route suhtleb ViewModeliga ja Screen kuvab andmeid.
4. Eemaldasin navigeerimise ViewModelist. Kasutasin onOpenStreet tagasikutset.

Kontrollisin parandatud komponendi eelvaateid. Tavaline ja tühi olek töötavad õigesti. Tavalises olekus kuvatakse üks läbitud tänav neljast.



Ülesanne 3 – Lisa uus sihtkoht argumendiga

Lõin CityPickerScreeni ja CityPickerRoute'i.
Marsruudid kasutavad Serializable annotatsiooni. Linna nimi antakse edasi CityRoute kaudu ja loetakse toRoute() abil.
Pärast linna valimist eemaldatakse linnade valimise ekraan pinust, kasutades popUpTo ja inclusive = true.
MapViewModel saab linna nime Factory kaudu.
Alumises menüüs on neli vahekaarti. Kaardil ja albumil on eraldi navigatsioonigraafid. saveState ja restoreState aitavad säilitada navigeerimise olekut.
Kontrollisin Narva kaardi avamist emulaatoris. Narva avastatud protsent on 0%.



Ülesanne 4 – Ava jagatud kaart lingiga

Lõin SharedMapRoute marsruudi. Marsruut kasutab Serializable annotatsiooni.
Linna nimi tuleb lingi teest. Foto id tuleb päringu parameetrist. Foto id vaikeväärtus on null.
navDeepLink seob lingi navigatsiooni sihtkohaga. AndroidManifest.xml intent-filter seob lingi rakendusega.
Kui foto id puudub, avatakse kaart ilma valitud fotota.
Marsruudi argumendid loetakse toRoute() abil. Seetõttu saab neid kasutada ka pärast ekraani pööramist.
Vigaste linkide ja tagasi liikumise käitumist kontrollin adb abil.


Ülesanne 5 – ViewModel suletud olekuga

Lõin PhotoRepository liidese ja FakePhotoRepository teostuse.
AlbumViewModel saab repositooriumi konstruktori kaudu. Factory saab sõltuvuse AppContainerist.
AlbumScreenState sisaldab nelja olekut: Loading, Empty, Error ja Ready.
uiState on StateFlow. Kasutasin stateIn ja WhileSubscribed(5000).
catch võimaldab andmete laadimise vea korral kuvada Error olekut.
AlbumRoute kogub olekut collectAsStateWithLifecycle abil. AlbumScreen saab oleku parameetrina.
Kasutasin ammendavat when-lauset ilma else-haruta.
Teate näitamiseks kasutasin SnackbarHostState'i. Pärast teate näitamist kutsub Route välja onMessageShown meetodi.
Lõin neli eelvaadet, ühe iga oleku jaoks.
ViewModel ei sõltu NavControllerist ega Contextist.


Ülesanne 6 – Ühekordne teade kanaliga

Lõin SharedMapViewModeli, mis saab linna nime ja foto id Factory kaudu.
SharedMapEvent.PhotoMissing sisaldab foto id-d. ViewModel ei sisalda kasutajale kuvatavat valmis teksti.
Route kogub sündmusi LaunchedEffect abil ning kuvab Snackbarit.
SharedFlow replay = 0 ei säilita sündmust uue koguja jaoks. Kui sündmus saadetakse enne kogumise algust, võib see kaduda.
Channel.BUFFERED säilitab sündmuse kuni selle vastuvõtmiseni.
StateFlow säilitab viimase väärtuse. Kui teadet ei kustutata, võib see pärast ekraani pööramist uuesti ilmuda.
Lõplikus lahenduses kasutan Channelit, sest puuduva foto kohta on vaja ühekordset teadet.
Olemasoleva foto korral sündmust ei saadeta.



Ülesanne 7 – Teine teostus ja test

Lõin kaks uut StreetRepository teostust: EmptyStreetRepository ja FailingStreetRepository.
EmptyStreetRepository tagastab tühja loendi või nulli.
FailingStreetRepository viskab IllegalStateException erindi.
Lõin viis automaatset testi.
Testid kontrollivad tühja repositooriumi, erindi tekkimist ja FakeStreetRepository andmeid.
Id 2 korral peab FakeStreetRepository tagastama tänava Küüni. Tundmatu id korral peab tulemus olema null.
Kui FailingStreetRepository tagastaks erindi asemel nulli, siis test ebaõnnestuks.
Testifail asub kaustas app/src/test/java/ee/ut/udukaart.
Kasutasin runBlockingut suspend-funktsioonide käivitamiseks testides.
Testid ei vaja emulaatorit. Need kontrollivad repositooriumi liidese meetodeid, mitte kasutajaliidest ega GPS-i.
Hiljem saab FakeStreetRepository asendada päris andmebaasi kasutava repositooriumiga. ViewModelit ja kasutajaliidest ei pea sellepärast ümber kirjutama.
Testide käivitamiseks kasutasin Gradle'i ülesannet testDebugUnitTest.