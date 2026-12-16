## Ülesanne 1 – Jälgi punkti kogumisest kustutamiseni

GPS-punkt sisaldab kasutaja koordinaate, aega ja asukoha täpsust. Kõigepealt sobitatakse punkt kaardil oleva lõiguga. Recording.kt failis salvestatakse punkt ja avatud lõiguosad ühe tehinguga. Kui salvestamisel tekib viga, ei salvestata ainult osa andmetest.
SecretBlob koosneb kolmest osast:

- Versioon – näitab andmete vormingut.
- IV – 12-baidine väärtus, mida kasutatakse krüpteerimisel.
- Krüptogramm – krüpteeritud andmed koos autentimissildiga.

Õpetaja näites on andmebaasi read avatekstis, aga ajaloo arhiiv on krüpteeritud.
Kui vahetada versioon ja IV omavahel ära, siis versionIsFirstByte ja ivFollowsVersion testid peaksid ebaõnnestuma.
Õpetaja näites ei lähe pilve andmebaas ega seadete fail. Kaabliga saab andmebaasi teise seadmesse üle viia. Minu lahenduses ei lähe andmebaas ka automaatselt teise seadmesse, sest krüpteerimise võti asub konkreetses seadmes.
Kui data_extraction_rules.xml fail puuduks, võiksid kasutaja andmed sattuda automaatsesse varukoopiasse.
Lisasin rakendusse uue seadete lehe Privaatsus ja varundus. Selle kaudu saab andmeid eksportida.
Ekspordisin andmed GeoJSON-failina ja avasin faili Android Studios.

Tulemused:
- Avatud lõiguosade arv: 7.
- Kõige varasem openedAt: 2026-09-12T14:30:00Z.
- Kõige hilisem openedAt: 2026-09-25T09:20:00Z.

Fail sisaldab koordinaate, avatud meetreid ja avamise aega. Võõras inimene saaks selle faili järgi teada, kus ja millal kasutaja liikus.
Enne andmete kustutamist tuleb peatada punktide salvestamine. Seejärel tuleb kustutada GPS-punktid, avatud lõiguosad, ajaloo arhiiv ja vajalikud ajutised failid.
Eksporditud fail võib alles jääda, sest see asub väljaspool rakendust.

## Ülesanne 2 – Paranda viis turbeviga

BrokenSecurity.kt failis oli viis turvaprobleemi.

1. Kui kasutaja ei olnud varundamise küsimusele vastanud, võis varundamine ikkagi toimuda. Parandasin seda nii, et varundamine toimub ainult siis, kui kasutaja vastus on true.
2. Pilve saadeti ka GPS-punkte. Pärast parandamist saadetakse ainult avatud lõiguosad ja nende avamise ajad.
3. Kui kasutaja lülitas varundamise välja, võis pooleli olev varundamine edasi töötada. Lisasin nõusoleku kontrolli enne iga kirjutamist.
4. Logides võis olla kasutaja asukoht ja liikumise aeg. Eemaldasin sellise informatsiooni logidest.
5. Varundamise väljalülitamisel jäid andmed pilve alles. Lisasin andmete kustutamise deleteAll meetodiga.

Pärast parandamist saadetakse pilve ainult järgmised väljad: wayId, seq, fromM, toM ja openedAtMillis.
GPS-koordinaadid ja asukoha täpsus jäävad seadmesse.
Pooleli oleva varundamise kontrollimiseks kasutasin CompletableDeferred objekti. Selle abil saab esimese kirjutamise peatada ja samal ajal varundamise välja lülitada.
Logide kontrollimiseks kasutasin ShadowLogi.
Nõusoleku ja GPS-punktide saatmise probleemi saab leida ka koodi lugedes. Pooleli oleva varundamise probleemi on lihtsam leida testiga, sest see sõltub tegevuste järjekorrast.
Pärast parandamist ei jõua ilma nõusolekuta pilve ühtegi dokumenti. Varundamise väljalülitamisel kustutatakse ka pilves olevad andmed.
Parandatud koodi testid läbisin edukalt. Algse koodi täpseid testitulemusi eraldi ei salvestanud.

## Ülesanne 3 – Krüpteeritud koordinaadid ja tõestus failist

Koordinaatide krüpteerimiseks kasutasin AES/GCM algoritmi, AesSecretCipher klassi ja SecretConverters muundurit.
Krüpteerimise võti asub Android Keystore'is. Kasutaja ei pea iga GPS-punkti salvestamisel ennast autentima, sest rakendus peab saama punkte salvestada ka taustal.
Krüpteerimine kaitseb koordinaate juhul, kui keegi saab andmebaasifaili kätte, aga tal ei ole krüpteerimise võtit.
Koordinaadid salvestatakse krüpteeritud kujul. Aeg, täpsus, kiirus ja liikumise suund jäävad avatekstina.
Lahtri suuruseks valisin 0,01 kraadi. Eestis on sellise lahtri kõrgus umbes 1,1 km ja laius umbes 0,6 km.
Lahter näitab kasutaja ligikaudset asukohta, aga mitte tema täpseid koordinaate.
Kõigepealt otsitakse andmebaasist sobivates lahtrites olevad punktid. Seejärel dekrüpteeritakse koordinaadid ja kontrollitakse, kas punktid asuvad täpselt soovitud piirkonnas.
Ühes testis on kaks punkti samas lahtris, aga pärast täpset kontrollimist jääb alles ainult üks punkt.
Muutsin andmebaasi versiooni 5 pealt versioonile 6. Migratsiooni käigus viiakse vanad punktid uude encrypted_points tabelisse.
Punktide ID, aeg, täpsus, kiirus ja liikumise suund säilivad. Üleviimine toimub ühe tehinguga.
Lõin DatabaseScanner.kt faili, mis otsib koordinaate failist tekstina ja binaarsete baitidena.
Lisasin testid, mis kontrollivad, kas skaneerija leiab tekstina ja Double-tüüpi väärtusena salvestatud koordinaate.
Pärast muudatusi käivitasin rakenduse edukalt. Rakenduses oli näha 10 GPS-punkti ja Tallinna avastamise protsent oli 33,1%.
Krüpteeritud punktide testid läbisin edukalt. Tegeliku andmebaasifaili täielik kontroll enne ja pärast migratsiooni ning 1000 punkti kirjutamise aegade võrdlus jäid veel tegemata.

## Ülesanne 4 – Parooliga krüpteeritud eksport

Paroolist võtme loomiseks kasutasin PBKDF2WithHmacSHA256 algoritmi.
Valisin 600 000 iteratsiooni, sest võtme aeglasem loomine teeb paroolide proovimise raskemaks.
Iga ekspordi jaoks luuakse uus juhuslik 16-baidine sool. Tänu sellele ei teki sama parooliga iga kord sama krüpteerimise võti.
Faili päises on:

- Tunnus UDUK – 4 baiti.
- Versioon – 1 bait.
- Iteratsioonide arv – 4 baiti.
- Sool – 16 baiti.

Pärast päist salvestatakse 12-baidine IV ja krüpteeritud andmed koos autentimissildiga.
Krüpteerimiseks kasutasin vooge. Praeguses rakenduse ekspordis valmistatakse GeoJSON-andmed enne krüpteerimist mälus ette.
Parooli ei salvestata faili ega kirjutata logidesse.
Vale parooli või rikutud faili korral antakse veateade. Tühja parooliga eksportimine ei ole lubatud.
Lisasin testid, mis kontrollivad:

- Õiget parooli.
- Valet parooli.
- Rikutud faili.
- Tühja parooli.
- Erinevaid sooli.

Lisasin rakendusse nupu Krüpteeri eksport parooliga.
Proovisin eksportida andmeid nii tavalise GeoJSON-failina kui ka parooliga krüpteeritud failina.
Tavalie faili suurus oli 3,11 kB ja krüpteeritud faili suurus oli 3,16 kB.
Mõlemad failid salvestati edukalt.
Automaatsed testid läbisin edukalt. Võtme loomise täpset aega ma eraldi ei salvestanud.

## Ülesanne 5 – Kolimine uude telefoni

Imporditavat faili ei saa kohe usaldada. Enne andmete taastamist tuleb kontrollida kogu faili.
Minu lahenduses on faili maksimaalne suurus 25 MB ja maksimaalne kirjete arv 100 000.
Kontrollin faili suurust enne faili avamist. Faili päises olevat kirjete arvu ei usalda, vaid loen kirjeid ise.
Kontrollin faili versiooni, linna, struktuuri, lõigu identifikaatorit, pikkust, avatud meetreid ja aega.
Avatud meetrid ei tohi olla lõigust väljaspool. Sama lõigu avatud osad ei tohi omavahel kattuda.
Kontrollin ka GPS-punktide koordinaate.
Kui failis on üks vigane kirje, lükatakse kogu fail tagasi.

Luku seisud:

- READY – autentimist saab alustada.
- UNSUPPORTED – seade ei toeta vajalikku autentimist.
- TEMPORARILY_DOWN – autentimine ei ole hetkel võimalik.
- NOT_ENROLLED – autentimine ei ole seadistatud.
- NEEDS_REENROLLMENT – autentimine või võti tuleb uuesti seadistada.

Andmeid saab taastada ainult siis, kui kasutaja autentimine õnnestus ja Cipher on kehtiv.
Kui kasutaja katkestab autentimise, autentimine ebaõnnestub või Cipher puudub, siis andmeid ei kirjutata.
Kui võtit on vaja uuesti seadistada, katkestatakse taastamine. Pärast võtme seadistamist saab uuesti proovida.
Kui Ciher on juba kasutatud, tuleb taastamine samuti katkestada. Seda kontrollib confirmedCipherAllowsRestore test.
Taastamisel peavad punktid, avatud lõiguosad ja krüpteeritud arhiiv olema salvestatud ühe tehinguga. Kui tekib viga, ei tohi alles jääda ainult osa andmetest.
Biomeetria kinnitab kasutaja õigust kasutada krüpteerimise võtit, aga see ei tõesta, et imporditav fail on õige.
Lisasin failide kontrollimise ja autentimise loogika testid. Testid läbisin edukalt.
Tegeliku biomeetrilise dialoogi ja andmebaasi taastamise ühendamine rakendusega jäi veel lõpetamata.

## Ülesanne 6 – Kaks seadet: ühenda ja kustuta

Lõin Merge.kt faili, mis võimaldab erinevate seadmete avatud lõiguosasid ühendada.
Igal avatud osal on lõigu identifikaator, algusmeeter, lõppmeeter ja avamise aeg.
Kattuvaid meetreid ei loeta kaks korda. Kui sama meeter avati mitu korda, kasutatakse nähtava tulemuse jaoks kõige varasemat aega.

Kontrollisin kolme omadust:
- Idempotentsus – sama oleku kaks korda ühendamine ei muuda tulemust.
- Kommutatiivsus – ühendamise järjekord ei muuda tulemust.
- Assotsiatiivsus – seadmete rühmitamine ei muuda tulemust.

Kustutamiseks kasutan DeleteMarker objekti, mis sisaldab lõikude identifikaatoreid ja kustutamise aega.
Kõik märgendist varasemad avamised kustutatakse. Hilisemad avamised jäävad alles.
Olekus võib ühe meetri kohta olla mitu avamise aega. See on vajalik, sest üks avamine võis toimuda enne kustutamist ja teine pärast kustutamist.
Kui valida kõige varasem aeg enne kustutamise kontrollimist, võib kaduma minna ka hilisem avamine.
Kustutamise märgendit hoitakse 30 päeva.
Pärast märgendi aegumist ei tule kohalikud kustutatud andmed automaatselt tagasi. Kui aga vana seade ühendub pärast märgendi aegumist, võivad selle seadme vanad andmed uuesti tagasi tulla.
Kui ühe seadme kell on näiteks tund aega ees, võib vana avamine tunduda uuem kui kustutamine. Selle tõttu võib kustutamise reegel anda vale tulemuse.

### Kolme seadme näide

- Seade A avas 0–60 meetrit ajal 1000.
- Seade B avas 40–90 meetrit ajal 2000.
- Seade C avas 80–100 meetrit ajal 3000.
Pärast ühendamist on avatud kokku 100 meetrit.
- 
Avamise ajad:
- 0–60 m – 1000.
- 60–90 m – 2000.
- 90–100 m – 3000.

Kui kustutamise aeg on 1500, siis seadme A avamine kustutatakse. Seadmete B ja C avamised jäävad alles.
Tulemuseks on 40–100 meetrit ehk kokku 60 meetrit.
MergeTest testid läbisin edukalt.

