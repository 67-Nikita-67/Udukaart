Ülesanne 1 – Jälgi arvu andmebaasist ekraanile

Tallinna avastatud osakaal on näidisandmete põhjal 33,1%.
Database.kt failis asub StreetDao.coverage päring.
Lugeja arvutatakse opened_spans tabelist. Kasutatakse ka segments, ways ja cities tabeleid.
Nimetaja arvutatakse segments tabeli lõikude pikkusest. Tingimus w.counted = 1 jätab välja teed, mida ei tohi nimetajas arvestada.
Osakaalu ei salvestata eraldi veergu. CoverageRow arvutab protsendi päringu kahe tulemuse põhjal.

Andmete liikumine:
StreetDao.coverage → AppContainer → MapViewModel → MapUiState → CoverageHeader.
AppContainer annab coverage päringu otse MapViewModelile. See ei käi RoomStreetRepository kaudu.
MapViewModel sai juurde coverage parameetri. Vaikeväärtus on flowOf(CoverageRow(0.0, 0.0)).
combine ühendab tänavate nimekirja ja osakaalu päringu tulemuse.
Minu MapUiState kasutab databaseCoveragePercent välja. Vaikeväärtus on null, et varasemad eelvaated töötaksid edasi.
MapScreeni ei olnud vaja muuta, sest tema saab endiselt MapUiState objekti.
StreetDaoTest failis on test „kirjutus annab voole UUE väärtuse“. Enne kirjutamist kontrollitakse 0% ja pärast kirjutamist 100%.
RunWith(RobolectricTestRunner::class) ja Room.inMemoryDatabaseBuilder võimaldavad andmebaasi testida ilma emulaatorita.



Ülesanne 2 – Paranda neli püsivuse viga

Esimene viga: JOIN tekitas ühe lõigu kohta mitu rida. Sellepärast näitas päring 100 meetri asemel 200 meetrit. Parandasin päringu nii, et avatud osad summeeritakse kõigepealt lõigu kaupa.
Teine viga: tingimus district IS NOT NULL jättis välja linnaosata lõigud. Minu testis jäi puudu 70 meetrit. Eemaldasin selle tingimuse. Õige summa on 170 meetrit.
Kolmas viga: coveragePercent andis ainult esimese väärtuse. Muutsin DAO päringu Flow-ks ja kasutasin map funktsiooni. Pärast kirjutamist peab osakaal muutuma 0 protsendilt 40 protsendile.
Neljas viga: kuupäevi sorteeriti teksti järgi. 31.01.2026 oli enne 01.02.2026. Parandasin sorteerimise, kasutades openedAtMillis väärtust.
Lõin neli testi, mis kontrollivad kõiki nelja viga.
Näidisandmetes ei olnud ühe lõigu mitut avatud osa, tundmatu linnaosaga lõike ega eri kuude kuupäevi. Seetõttu ei olnud need vead alguses nähtavad.



Ülesanne 3 – Skeemimuutus ja migratsioonitest

Lisasin PointEntity klassile bearing välja tüübiga Float?.
Vana punkti suund on teadmata, seetõttu on väärtus null. Null kraadi tähendab põhjasuunda ja seda ei tohi kasutada tundmatu väärtusena.
Lisasin indeksi timeMillis ja bearing väljadele.
Lõin Migration.kt failis MIGRATION_1_2 migratsiooni.
Kasutasin ALTER TABLE käsku uue veeru lisamiseks ja CREATE INDEX käsku indeksi loomiseks.
Tõstsin andmebaasi versiooni ühest kaheni ning registreerisin migratsiooni addMigrations abil.
Vanu tabeleid ega ridu ei kustutata.
Lisasin PointDao päringu withBearing. See annab valitud ajavahemiku punktid, mille suund on teada.
Skeemifailid 1.json ja 2.json asuvad app/schemas kaustas.
MigrationTest loob versiooni 1 andmebaasi, lisab punkti ja käivitab migratsiooni.
Test kontrollib, et vana punkt on alles ja bearing väärtus on null.
Testi nimi on oldPointSurvivesWithNullBearing.



Ülesanne 4 – Salvestusruumi lagi ja linnade ruum

Lõin eraldi DataStore'i nimega storage_settings.
DataStore luuakse failitasemel üks kord.
SharedPreferencesMigration võimaldab vana ceiling_mb väärtuse storage_prefs failist üle tuua.
Lõin StoragePreferences andmeklassi, mis sisaldab salvestusruumi lage ja hoiatuse lülitit.
Vaikeväärtus on 100 MB ja hoiatus on sisse lülitatud.
IOException korral tagastatakse emptyPreferences.
Lae suurendamine loeb ja kirjutab väärtuse samas edit-plokis. Seetõttu ei kao kahe kiire vajutuse korral üks muudatus ära.
StorageDao loendab iga linna lõigud ja avatud lõiguosad.
Ühe lõigu hinnanguline suurus on 160 baiti ja avatud lõiguosal 64 baiti.
StorageViewModel annab kaks StateFlow'd: preferences ja usage.
Ekran arvutab kogukulu ja näitab hoiatust, kui kulu ületab salvestusruumi lae.
Linna kustutamisel küsitakse kinnitust. Kinnituses on linna nimi ja hoiatus avatud meetrite kadumise kohta.
Välisvõtmed eemaldavad seotud read automaatselt. Viimast linna ei saa kustutada.
Testimiseks lisasin diagnostikarežiimis Narva näidislinna.



Ülesanne 5 – Ruumiline indeks ja lähedusotsing

Lõin SpatialIndex.kt faili.
SegmentBounds sisaldab ainult lõigu id-d ja nelja piiri: minLat, maxLat, minLon ja maxLon.
Kõigil neljal piiril on indeks.
boundsOf arvutab lõigu ümbritseva ristküliku.
searchBox arvutab otsinguala kasutaja asukoha ja meetrites antud raadiuse põhjal.
Meetrite teisendamiseks kraadideks kasutan eraldi funktsioone metersToLatitude ja metersToLongitude.
SpatialDao candidates päring kasutab ainult võrdlusi. Kaugust selles SQL-päringus ei arvutata.
Täpne kaugus arvutatakse ainult kandidaatidele distanceMeters funktsiooniga. Kasutan linna mõõtkavas lokaalset meetrite ja kraadide lähendust.
Lõik ja tema piirid lisatakse ühe tehinguga.
ForeignKey.CASCADE eemaldab lõigu kustutamisel ka tema indeksi rea.
Lisasin MIGRATION_2_3 migratsiooni, et olemasolevad lõigud saaksid samuti indeksi.
Lõin viis automaatset testi.
Testid kontrollivad ristkülikut, meetrite teisendamist, kauge lõigu väljajätmist, kustutamist ja otsingu kiirust.
Kiiruse mõõtmisel kasutan mõlema variandi jaoks sama 10 000 lõiguga andmehulka.
Naiivne otsing arvutab kauguse kõigile lõikudele. Indeksiga otsing arvutab kauguse ainult kandidaatidele.
Kontrollisin ka seda, et mõlemad otsingud tagastaksid samad lõigud.