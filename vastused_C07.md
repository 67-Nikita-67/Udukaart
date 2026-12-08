Ülesanne 1 – Jälgi elutsüklit ja oleku ellujäämist

remember hoiab väärtust kompositsioonis. Pööramisel luuakse kompositsioon uuesti ja väärtus võib kaduda.
rememberSaveable salvestab väärtuse ning võimaldab seda pärast pööramist ja protsessi surma taastada.
Märkus kasutab rememberSaveable funktsiooni.
Valitud foto id asub SavedStateHandle'is. Uus ViewModel saab salvestatud väärtuse sealt tagasi.
MainActivity kontrollib savedInstanceState väärtust. Kui see on null, on tegemist puhta käivitusega. Muul juhul taastatakse olekut.
Protsessi tapmisel ei ole ON_DESTROY sündmus garanteeritud.
Eestikeelsed tekstid tulevad values-et/strings.xml failist. Ingliskeelsed tekstid tulevad values/strings.xml failist. Soome keele korral kasutatakse vaikimisi ingliskeelseid ressursse.



Ülesanne 2 – Paranda neli elutsükli viga

1. Kasutasin repeatOnLifecycle funktsiooni. Värskendamine toimub ainult nähtaval ekraanil. Taustale minnes korutiin peatatakse.
2. Kasutasin GridCells.Adaptive(160.dp). Veergude arv sõltub ekraani laiusest ja muutub pööramisel.
3. Salvestasin valitud tänava id SavedStateHandle'i. Seetõttu saab valiku pärast protsessi surma taastada.
4. Eemaldasin maxLines ja TextOverflow.Ellipsis piirangud. Meetrite tekst saab vajadusel liikuda järgmisele reale.
Kõige kallim viga oleks korduv värskendamine, sest see kulutab seadme ressursse ja võib põhjustada liigseid päringuid.


Ülesanne 3 – Hoia olek protsessi surma üle

Lõin SearchViewModeli ja SearchScreeni.
SearchViewModel saab konstruktoris StreetRepository ja SavedStateHandle'i.
Otsingusõna salvestatakse SavedStateHandle'i ning loetakse getStateFlow abil.
combine ühendab otsingusõna ja tänavate nimekirja.
uiState kasutab stateIn ja WhileSubscribed(5000).
SearchScreen saab oleku ja kaks tagasikutset. Ekraan ei sõltu ViewModelist.
Lõin kolm eelvaadet: tühi otsing, tulemusteta otsing ja leitud tulemused.
SavedStateHandle võimaldab taastada otsingusõna pärast pööramist ja protsessi surma. Rakenduse eemaldamisel hiljutiste rakenduste nimekirjast alustatakse uut olekut.


Ülesanne 4 – Tee Udukaardist jagamise sihtmärk

Lisasin manifesti ACTION_SEND filtri koos text/plain andmetüübiga.
Rakendus saab kaudseid kavatsusi vastu võtta.
Jagatud tekst loetakse Intent.EXTRA_TEXT väljalt.
Uue Activity korral töödeldakse kavatsust onCreate meetodis. Olemasoleva Activity korral kasutatakse onNewIntent meetodit ja singleTop käivitusrežiimi.
setIntent uuendab Activity kavatsust, et uus tekst oleks pärast pööramist taastatav.
Puuduv või tühi tekst annab tühja oleku. Pikka teksti saab kerida.
Jagamilehel valib kasutaja rakenduse, millele tekst saadetakse.



Ülesanne 5 – Linnavalija oma lepinguga

Lõin CityPickerActivity ja PickCity lepingu.
CityPickerActivity näitab nelja linna: Tartu, Tallinn, Pärnu ja Narva.
Valitud linn tagastatakse setResult ja Intent.EXTRA kaudu.
PickCity kasutab ActivityResultContract<String, String?> tüüpi.
parseResult tagastab linna ainult RESULT_OK korral. Tagasinupu korral tagastatakse null ja eelmine linn jääb alles.
Käivitaja registreeritakse rememberLauncherForActivityResult abil tingimusteta.
Valitud linna hoitakse rememberSaveable abil.
GetContent on Androidi valmis leping sisu valimiseks. PickCity on minu enda leping linna valimiseks.

Ülesanne 6 – Linnakaart igas konfiguratsioonis

Lõin CityCard komponendi.
Tekstid tulevad strings.xml failist.
Sisevahed ja komponentide vahed tulevad dimens.xml failist.
Suurel ekraanil kasutatakse values-sw600dp kausta väärtusi.
Rõhtpaigutuse korral kasutatakse values-land/integers.xml väärtust. Nupud asuvad andmete kõrval.
Püstpaigutuses asuvad nupud andmete all.
Tumedas režiimis kasutatakse values-night/colors.xml värvi.
Android valib sobivad ressursid automaatselt.
Teksti suurused tulevad MaterialTheme.typography kaudu. Fikseeritud kõrgusi ei kasuta.
Lõin viis eelvaadet: hele, tume, rõhtpaigutus, 600 dp ekraan ja suur font.


Ülesanne 7 – Kolm käivitust Logcatis

Külm käivitus loob uue protsessi ja uue Activity.
Soe käivitus kasutab olemasolevat protsessi, kuid loob uue Activity.
Kuum käivitus kasutab olemasolevat protsessi ja Activityt.
Application.onCreate käivitatakse protsessi loomisel.
Kasutasin Log.i taset ja Startup silti. Logirida ei sisalda kasutaja andmeid.
MainActivity kontrollib savedInstanceState väärtust.
Thread.sleep(1000) lisab Application.onCreate meetodisse ühe sekundi pikkuse viivituse. See mõjutab külma käivitust, kuid mitte olemasoleva protsessiga käivitusi.


Ülesanne 8 – Arendaja vahekaardid ainult silumisehituses

Lisasin BuildConfig välja DIAGNOSTICS.
Debug ehituses on vaikimisi DIAGNOSTICS true. Release ehituses on väärtus false.
Gradle'i omadus udukaart.diagnostics võimaldab vaikimisi väärtust muuta.
Elutsükli, oleku ja kavatsuste vahekaardid ning nende sihtkohad sõltuvad BuildConfig.DIAGNOSTICS väärtusest.
Elutsükli logimine sõltub BuildConfig.DEBUG väärtusest.
Gradle loeb omaduse ehitamise ajal, sest BuildConfig genereeritakse ehitamise ajal.
Rakenduse kood ei pea Gradle'i omadusi ise lugema.
Logidesse ei tohi kirjutada kasutaja teksti ega koordinaate.