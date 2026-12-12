# Ülesanne 1 – Jälgi päringut kuni andmebaasini

Network.kt failis asub OverpassApi liides. Päring saadetakse POST-meetodiga. Päringu kehas on Overpass QL tekst, mitte JSON.
OverpassApiTest kasutab MockWebServerit. Server annab testis ette valmistatud JSON-vastuse.
Serveri andmed loetakse OverpassResponse ja OverpassElement DTO-desse.
walkableWaysQuery koostab päringu linna ühe osa kohta. Päring küsib kõnnitavaid teid ja kõnniteedega tänavaid. out geom annab tee geomeetria.
importNetwork jätab välja vigase kujuga teed, võrku mittekuuluvad teed ja teed, millel ei ole linna sees ühtegi sobivat lõiku.
isInNetwork funktsioonis kontrollitakse suurema tänava puhul sidewalksOf(tags).hasAttached tingimust. Näiteks sidewalk=both või sidewalk=yes võib tuua tänava võrku.
Testis jääb alles kaks teed. Ühel on nimi Lai ja teisel puudub tänava nimi. Kolmas tee ei vasta võrku kuulumise tingimusele.
CityRepository salvestab andmed WayDao ja SegmentDao kaudu.
database.withTransaction näitab, et ühe osa salvestamine toimub ühe tehinguna.
Ekraan saab tänavad streetsIn voo kaudu andmebaasist, mitte otse serverist.
ignoreUnknownKeys = true võimaldab lugeda JSON-vastust ka siis, kui server lisab uusi välju.
CityRepositoryTest esimene test teeb viis päringut: üks linna piiride päring ja neli linna osade päringut.



## Ülesanne 2 – Paranda viis võrgukoodi viga

Esimene viga oli DTO-s. Server saadab pikkuskraadi välja nimega lon, kuid koodis oli lng. Sellepärast oli ida-lääne suunalise tee pikkus null.
Teine viga oli ristküliku koordinaatide järjekorras. Õige järjekord on minLat, minLon, maxLat, maxLon.
Kolmas viga oli ajalõpus. safeCall oli ümber terve linna allalaadimise. Tõstsin safeCall funktsiooni tsükli sisse, et igal osal oleks oma ajalõpp.
Neljas viga oli HTTP kasutamine. Muutsin aadressi HTTPS-iks.
Viies viga oli BODY logimine. Nüüd kasutatakse BASIC logimist ainult siis, kui BuildConfig.DEBUG on true.
Esimene ja teine viga võivad anda vale tulemuse ilma veateateta. Kolmas annab ajalõpu vea ja neljas võib anda ühenduse vea. Viies viga ei takista allalaadimist, kuid logib liiga palju andmeid.
Lõin kaks MockWebServeri testi. Üks kontrollib tee pikkust ja teine päringu keha.
Enne parandust saadeti ristkülik vales järjekorras: (24.7,59.4,24.8,59.5).
Pärast parandust saadetakse: (59.4,24.7,59.5,24.8).




## Ülesanne 3 – Linna allalaadimine ekraanil

Lõin CityDownload.kt faili.
DownloadState on suletud hierarhia, mille olekud on Idle, Loading, Failed ja Done.
Loading sisaldab salvestatud osade arvu ja osade koguarvu.
CityDownloadViewModel käivitab allalaadimise viewModelScope abil.
Allalaadimise tulemus töödeldakse ammendava when-lausega.
Ühenduse puudumine, ajalõpp, 429, serveri viga, vale päring ja vigane vastus annavad erinevad kasutajale arusaadavad teated.
Kõik teated asuvad strings.xml failides inglise ja eesti keeles.
Katkestamise nupp tühistab korutiini. Katkestamine ei ole viga, seega olek muutub Idle-iks.
Teine vajutus laadimise ajal ei käivita uut allalaadimist.
Tänavate arv tuleb andmebaasi voost ja on nähtav kõikides olekutes.
Juba salvestatud osad jäävad pärast katkestamist alles.
Lõin viis automaatset testi. Testides kasutan võltsitud allalaadimist ja virtuaalset aega.
Katsetasin rakendust lennukirežiimis. Rakendus näitas, et internetiühendus puudub, ja pakkus uut katset.
Pärast interneti taastamist õnnestus esimene päring, kuid järgmine päring andis serveri vea 502. Rakendus näitas õiget veateadet ega jooksnud kokku.
Linna täielikku allalaadimist ei saanud serveri vea tõttu veel kontrollida.



## Ülesanne 4 – Vahemälu ja taustavärskendus

Lisasin CityEntity klassile viimase värskendamise aja.
Andmebaasi skeemi muutmiseks kasutasin migratsiooni.
Värskendamise vajadust kontrollitakse andmete vanuse järgi. Vanuse lävend on konstant.
Ekraan saab olemasolevad andmed kohe andmebaasist. Võrgupäring toimub taustal.
Värskendamise olek on ekraani andmetest eraldi.
Võrguvea korral jäävad vanad andmed alles ja viimase eduka värskendamise aeg ei muutu.
Ühe linna värskendamise viga ei tohi katkestada teiste linnade värskendamist.
Kasutaja näeb andmete vanust ja värskendamise tulemust.




## Ülesanne 5 – Viisakas taasproovimine

Lõin PoliteOverpass.kt faili.
PoliteOverpass realiseerib OverpassApi liidese ja kasutab olemasolevat API-t.
CityRepository koodi ei olnud vaja selles ülesandes muuta.
Uuesti proovitakse ühenduse vea, HTTP 429 ja 5xx vastuste korral.
HTTP 400 ja vigase JSON-i korral uut päringut ei tehta.
Katsete maksimaalne arv on kolm.
Ooteaeg kasvab pärast iga ebaõnnestunud katset. Lisasin ka juhusliku hajutuse, et kõik kliendid ei teeks uut päringut samal ajal.
Kui server saadab 429 vastusega Retry-After päise, kasutatakse serveri määratud ooteaega.
Kui ooteaeg ei mahu ajalõpu sisse, tagastatakse viga ilma uue katsena.
Ootamiseks kasutatakse delay funktsiooni. Kasutaja saab allalaadimise katkestada.
Katkestamise korral uut päringut ei tehta.
AppContainer kasutab nüüd PoliteOverpass klienti.
Lõin kaheksa automaatset testi. MockWebServer võimaldab kontrollida serveri vastuseid ilma päris internetita.
Testides asendan ootamise funktsiooniga, mis salvestab ooteaja.
Katsetasin allalaadimist Elva linnaga.
Esimene päring andis HTTP 502 vea. Rakendus ootas 2406 millisekundit ja proovis automaatselt uuesti.
Teine katse õnnestus ja allalaadimine jätkus.
Kokku salvestati 115 tänavat ja 522 uut teed.
Automaatne taasproovimine töötab ka päris serveriga.