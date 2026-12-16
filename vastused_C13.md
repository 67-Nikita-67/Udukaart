# C13 – Kaamera, meedia ja pildid kaardil

## Ülesanne 1 – Jälgi fotot päästikust albumini

12 MP foto võib olla näiteks 4000 × 3000 pikslit.
ARGB_8888 formaadis võtab üks piksel 4 baiti.
4000 × 3000 × 4 = 48 000 000 baiti.
Mälus võtab selline foto umbes 48 MB.
JPEG-fail on väiksem, sest pilt on kokku pakitud.
Faili täpne suurus sõltub pildist ja kvaliteedist.
inSampleSize kasutatakse pildi vähendamiseks.
Tavaliselt kasutatakse kahe astmeid: 1, 2, 4, 8, 16.
Kui inSampleSize on 4, siis vähenevad pildi
laius ja kõrgus neli korda. Pikslite arv väheneb
16 korda ja pilt võtab vähem mälu.
Foto töötlemise üldine järjekord on järgmine:

1. Foto jaoks luuakse fail.
2. Kaamerarakendus teeb foto.
3. Kontrollitakse foto andmeid ja asukohta.
4. Töödeldakse EXIF-andmeid ja luuakse pisipilt.
5. Foto andmed salvestatakse andmebaasi.

Kaamerarakendus saab content:// aadressi.
Seda aadressi annab FileProvider.
file:// aadressi ei kasutata, sest teine
rakendus ei peaks saama otse ligipääsu
meie rakenduse failidele.
Photos.kt failis kasutasin SET NULL reeglit.
Kui tänav kustutatakse, jääb foto alles,
aga streetId muutub nulliks.
CASCADE korral kustutatakse koos tänavaga
ka sellega seotud foto andmebaasirida.
Õpetaja näites kasutatakse migratsiooni 1 → 2.
Minu projektis oli andmebaasi versioon juba 6.
Sellepärast kasutasin migratsiooni 6 → 7.
Ilma migratsioonita ei oska Room vana
andmebaasi uue versiooniga avada.
fallbackToDestructiveMigration võib vana
andmebaasi kustutada ja luua uue.
Sellisel juhul võivad kaduda kaart,
GPS-punktid ja kasutaja avatud meetrid.
Foto ja pisipildi tegelikud suurused:
vajavad mõõtmist Device Exploreris.


## Ülesanne 2 – Paranda kolm fotoviga

BrokenPhotos.kt failis oli kolm probleemi.
Esimene probleem oli foto aeg.
Kui pilt tuli fotovalijast, kasutati valimise
aega, mitte pildistamise aega.
Parandatud lahenduses loen pildistamise aega
EXIF-andmetest.
Kui pildistamise aeg puudub, on vigane või
on tulevikus, kasutan valimise aega.
Kui EXIF-is ei ole ajavööndit, kasutan
seadme ajavööndit.
Testis kasutasin pildistamise aega
2024:05:10 12:30:00.
Teine probleem oli seotud foto asukohaga kettal.
Kui rakendus kasutab ainult fotovalija aadressi,
võib pilt hiljem enam mitte avaneda.
Parandatud lahenduses kopeerin pildi
rakenduse enda photos kausta.
Kui algne fail kustutatakse, peab rakenduse
enda koopia alles jääma.
Fotovaijast tulnud pildile ei lisa ma
kaardi asukohta. Eemaldan ka GPS-andmed EXIF-ist.
Kolmas probleem oli kustutamine.
Kui kustutada ainult andmebaasirida, võivad
foto ja pisipilt kettale alles jääda.
Parandasin kustutamist nii, et eemaldatakse
nii foto, pisipilt kui ka andmebaasirida.
Pärast ühe foto kustutamist peab mõlemas
kaustas olema 0 selle fotoga seotud faili.
Need probleemid ei pruugi arendaja telefonis
kohe välja tulla, sest algne fail võib olla
alles ja testimiseks kasutatakse uusi pilte.
Algse ja parandatud koodi testitulemused
tuleb võrrelda eraldi.


## Ülesanne 3 – Fotomarkerite klasterdamine

Kui kaardil on palju fotosid, siis võivad
markerid üksteise peale minna.
Klasterdamise eesmärk on panna lähedal
olevad fotod ühte gruppi.
Klaster sisaldab keskpunkti, liikmeid
ja fotode arvu.
Klastri keskpunkt arvutatakse kõikide
liikmete koordinaatide keskmisena.
Kui fotol ei ole samas lahtris teisi fotosid,
siis jääb see üksikuks markeriks.
Suurendusastme muutmisel muutub fotode
asukoht ekraanipikslites.
Suurema suurendusega on fotode vahe
ekraanil suurem ja klastrid võivad laguneda.
Lahenduses ei ole vaja võrrelda iga fotot
kõikide teiste fotodega.
Fotod jagatakse lahtritesse.
Rühmitamise keskmine keerukus on O(n).
Oluline on, et ükski foto ei kaoks
ja sama fotot ei loetaks kaks korda.
Kolme enda foto kontroll kaardil
ja kaamerarakenduse väljalülitamise katse
tuleb teha eraldi.


## Ülesanne 4 – Kollaaž

Kollaaž võimaldab panna mitu fotot
ühele pildile.
Fotode jaoks arvutatakse lahtrid.
Arvestatakse ka piltide vahel olevate
vahede ja kollaaži äärtega.
Veergude arv sõltub fotode arvust.
Pildi kuvasuhe peab säilima.
Sellepärast ei tohi pilti lihtsalt venitada.
Kui pilt on lahtrist erineva kujuga,
kärbitakse pilt keskelt.
Ühe pildiga peab samuti saama kollaaži teha.
Piltide laadimiseks kasutatakse Coili.
Pilti ei ole vaja laadida originaalsuuruses,
kui kollaažis on ainult väike lahter.
Kollaaži joonistamine peab toimuma
taustal, et rakenduse ekraan ei jääks kinni.
Kollaaži jagamisel kasutatakse content://
aadressi ja FileProviderit.
MediaStore võimaldab salvestada pildi
telefoni galeriisse.
IS_PENDING abil saab pooleli oleva faili
kasutaja eest peita.
Kui salvestamine ebaõnnestub, tuleb
pooleli olev kirje kustutada.
Ühe, nelja ja üheksa pildiga kollaaži
praktilised tulemused ning mälukasutus
tuleb veel eraldi mõõta.


## Ülesanne 5 – Jagatav link kohale

Lõin DeepLink.kt faili.
Rakenduse lingi skeem on udukaart://.
Näiteks:

udukaart://koht?lat=59.437&lon=24.745

See link sisaldab koha laiuskraadi
ja pikkuskraadi.
Kntrollin lingi skeemi, sihtkohta
ja parameetreid.
Laiuskraad peab olema vahemikus -90 kuni 90.
Pikkuskraad peab olema vahemikus -180 kuni 180.
Kui koordinaat ei ole arv või jääb lubatud
vahemikust välja, lükatakse link tagasi.
Samuti kontrollin puuduvaid, tundmatuid
ja korduvaid parameetreid.
similarSchemeIsRejected test kontrollib,
et udukaartfake:// skeemi ei lubata.
startsWith kontroll ei oleks piisav,
sest vale skeem võib alata sama sõnaga.
Link sisaldab koordinaate, mitte foto ID-d.
Teises telefonis ei pruugi sama foto ID
olemas olla.
Minu lahenduses on järgmised sihid:

- koht
- linnaosa
- album
- kaart
- ajalugu

Ajalugu on kaitstud sisu.
Seda ei tohi lingiga ilma kinnitamiseta avada.
MainActivity võtab lingi vastu nii
rakenduse käivitamisel kui ka onNewIntent-is.
Vale lingi korral näidatakse veateadet.
Google Mapsi kuvamiseks on vaja API-võtit.
Ilma võtmeta saab minu jagatud koha ekraan
näidata koordinaate, kuid mitte päris kaarti.


## Ülesanne 6 – Jagatud pildi vastuvõtt ja otseteed

ShareTarget.kt failis lisasin ühe ja
mitme pildi vastuvõtmise.
Ühe pildi jaoks kasutatakse ACTION_SEND.
Mitme pildi jaoks ACTION_SEND_MULTIPLE.
Pildi MIME-tüüp peab algama image/ väärtusega.
Kui failide loend on tühi või tüüp on vale,
lükatakse kavatsus tagasi.
file:// aadressi ei lubata.
Lubatud on content:// aadress.
Piltide maksimaalseks arvuks valisin 20.
Saabunud pildid kopeeritakse rakenduse
enda kausta addPicked meetodiga.
Piltidelt eemaldatakse GPS-andmed.
Saabunud pildile ei lisata kaardi asukohta.
Lisasin kolm dünaamilist otseteed:

1. Album.
2. Kaart.
3. Linnaosa.

Otseteede jaoks kasutan
ShortcutManagerCompat klassi.
Otseteede nimed tulevad strings.xml failist.
Linnaosa otsetee sisaldab linnaosa nime.
Otseteed kasutavad sama lingi formaati,
mille tegin viiendas ülesandes.
Lisasin testid, mis kontrollivad, et
iga otsetee link annab õige sihtkoha.
Praegu kasutatakse linnaosa otsetee
näitena Tallinna Kesklinna.
Otsetee automaatne uuendamine uue
linnaosa avastamisel vajab veel lõpetamist.


