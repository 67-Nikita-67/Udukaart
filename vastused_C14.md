## Ülesanne 1 – Jälgi kõndi algusest aruandeni

Rakendus jälgib kasutaja kõndimist ainult siis,
kui avastamine on sisse lülitatud ja vajalikud
load on olemas.
Vaja on kolme luba:

- Täpse asukoha luba.
- Taustal asukoha kasutamise luba.
- Füüsilise aktiivsuse tuvastamise luba.

ActivityRecognition aitab aru saada,
millal kasutaja hakkab kõndima ja millal
ta lõpetab kõndimise.
Kui kasutaja hakkab kõndima, käivitatakse
TrackingService.
TrackingService kogub GPS-punkte.
Recording.kt failis salvestatakse GPS-punkt,
avatud meetrid ja külastuse andmed ühe tehinguga.
Üks tehing on vajalik selleks, et vea korral
ei jääks andmebaasi ainult osa andmetest.
Külastus algab siis, kui kasutaja avab
esimese uue meetri.
Kui kasutaja ei ava 15 minuti jooksul
ühtegi uut meetrit, lõpeb külastus.
Kui viimane uus meeter avanes kell 16.50
ja kõnd lõppes kell 17.00, siis külastuse
lõpuaeg on 17.05.
Kontroll planeeritakse 15 minutit pärast
kõnni lõppu ehk kell 17.15.
Kui kontroll toimub hiljem, jääb külastuse
lõpuajaks ikkagi 17.05.
Kui teenus lõpetab töö ja uusi GPS-punkte
enam ei tule, kontrollib külastuse lõppu
WorkManageri taustatöö.
Kui Android tapab protsessi ootamatult,
ei pruugi onDestroy käivituda.
Sellisel juhul on vaja ka perioodilist kontrolli.
WorkMaager võimaldab teha töid taustal.
Igal tööl võivad olla erinevad piirangud.
Näiteks võrguühendus on vajalik andmete
allalaadimiseks, aga kohaliku andmebaasi
kontrollimiseks ei ole internetti vaja.
KEEP jätab olemasoleva töö alles.
UPDATE uuendab perioodilise töö seadistust,
aga säilitab selle ajakava.
CANCEL_AND_REENQUEUE katkestab vana töö
ja loob uue töö koos uue ajakavaga.
Kui rakendus avatakse kolm korda,
ei teki KEEP kasutamisel samanimelisest
perioodilisest tööst kolme koopiat.
BootReceiver saab pärast telefoni
taaskäivitamist taastada aktiivsuse jälgimise,
kui avastamine on lubatud.
BootReceiver ei käivita kohe salvestamise
teenust, sest kasutaja ei pruugi kõndida.
Kui kasutaja lülitab avastamise välja,
tuleb eemaldada aktiivsuse jälgimise tellimus
ja peatada TrackingService.


## Ülesanne 2 – Paranda kuus taustatöö viga

BrokenBackground.kt failis oli mitu probleemi,
mis ei pruugi tavalisel kasutamisel kohe nähtavad olla.

### 1. Vale külastuse lõpuaeg

Algne lahendus kasutas kontrollimise aega
külastuse lõpuajana.
Kui viimane uus meeter avanes kell 08.40
ja kontroll toimus kell 11.40,
siis algses lahenduses oli lõpuaeg 11.40.
See tähendab, et külastus kestis vale
arvutuse järgi kolm tundi kauem
alates viimase meetri avamisest.
Õige lõpuaeg on 08.55, sest viimasele
uuele meetrile lisatakse 15 minutit.
Kontrollimise aeg ei tohi muuta
külastuse tegelikku lõpuaega.

### 2. Teise kõnni kontroll

Kui kasutaja lõpetab kõnni mitu korda,
peab viimane kontroll asendama eelmise.
KEEP ei sobi siin hästi, sest see võib
jätta esimese kontrolli alles.
Kasutasin REPLACE põhimõtet,
et uue kõnni lõpp planeeriks uue kontrolli.

### 3. Kontroll ilma internetita

Külastuse lõpetamiseks ei ole internetti vaja.
Kui kasutaja on metsas või telefon on
lennukirežiimis, peab kontroll ikkagi töötama.
Sellepärast eemaldasin kontrollilt
võrguühenduse piirangu.
WorkManager võib tööd käivitada hiljem,
aga külastuse lõpuaeg peab jääma õigeks.

### 4. Vale külastuse avamine

Igal aruandel peab olema oma PendingIntent.
Kui kõik aruanded kasutavad sama identifikaatorit,
võib uuem aruanne vana aruande andmed üle kirjutada.
Sellisel juhul võib hommikuse aruande
vajutamine avada hoopis õhtuse külastuse.
Iga teavitus peab avama enda külastuse.

### 5. Teavitus lukustuskuval

Külastuse alguse teavitus võib sisaldada
kasutaja kohta privaatset informatsiooni.
Sellepärast peab teavitus kasutama
VISIBILITY_PRIVATE väärtust.
Kõik külastuse aruanded peavad olema
ühes teavituste rühmas.
Rühmal peab olema ka kokkuvõttev teavitus.

### 6. Avastamise lüliti

Kui kasutaja lülitab avastamise välja,
tuleb lõpetada aktiivsuse jälgimine
ja peatada salvestamise teenus.
Kui kasutaja lülitab avastamise sisse,
kontrollitakse kõigepealt vajalikke lubasid.
Kui load puuduvad, ei alustata
aktiivsuse jälgimist.
Mõned vead saab leida lihtsalt koodi lugedes,
näiteks vale lõpuaeg ja võrgu piirang.
PendingIntenti ja tööde järjekorra probleeme
on lihtsam kontrollida automaatsete testidega.
Parandatud projekti automaatsed testid
lõppesid tulemusega BUILD SUCCESSFUL.
Algse vigase koodi kõiki testitulemusi
ma eraldi ei salvestanud.


## Ülesanne 3 – Kiirseadete plaat

Lisasin rakendusele Androidi kiirseadete plaadi.
Selle jaoks lõin DiscoveryTile.kt faili.
Plaat näitab kasutajale avastamise olekut.
Plaadil on neli võimalikku olekut.

1. Salvestab – kasutaja kõnnib ja toimub salvestamine.
2. Ootab kõndi – avastamine on sisse lülitatud,
   aga kasutaja hetkel ei kõnni.
3. Luba puudub – rakendusel ei ole kõiki vajalikke lubasid.
4. Avastamine väljas – kasutaja lülitas avastamise välja.

Salvestamise ja kõndi ootamise ajal
on plaat aktiivne.
Kui vajalik luba puudub, on plaat kättesaamatu.
Kui avastamine on välja lülitatud,
on plaat mitteaktiivne.
Väljalülitatud olek on tähtsam kui puuduv luba.
Näiteks kui avastamine on väljas
ja taustal asukoha luba puudub,
näitab plaat ikkagi, et avastamine on väljas.
Salvestamise ajal saab plaat näidata
külastuse meetreid ja avastatud protsenti.
Olekut kontrollitakse ainult siis,
kui kiirseadete paneel on avatud.
Kui olek ei muutu, ei ole vaja plaati uuendada.
Kui kasutaja avab uue meetri ja kuvatav
väärtus muutub, uuendatakse plaati.
Plaadile vajutades avatakse rakenduse kaart.
Plaat ei lülita salvestamist ise sisse ega välja.
Android 14 ja uuemates versioonides
kasutan kaardi avamiseks PendingIntenti.
Vanemates versioonides kasutan Intendi.
Lisasin seadetesse nupu, millega saab
paluda Androidil lisada kiirseadete plaat.
Lisasin ka aku optimeerimise erandi küsimise.
Aku optimeerimise erandit küsitakse ainult
siis, kui kasutaja ise vajutab vastavat nuppu.
Kui kasutaja ei anna aku erandit,
näitab ootava plaadi tekst aku piirangut.
DiscoveryTileTest kontrollib nelja olekut,
aku piirangut ja plaadi uuendamist.
Kõik automaatsed testid läbisin edukalt.
Plaadi kõiki olekuid ja telefoni taaskäivitamist
ei ole ma veel eraldi praktiliselt kontrollinud.

## Ülesanne 4 – Tööde ahel

Lõin WorkChain.kt faili.
Minu tööde ahel koosneb kolmest sammust:

1. Andmete kontrollimine.
2. Linna uuendamine.
3. Aruande koostamine.

Kõik sammud toimuvad kindlas järjekorras.
Järgmine samm algab ainult siis,
kui eelmine samm lõpetas edukalt.
Kui üks samm ebaõnnestub,
ei käivitata järgmisi samme.
Ahela loomiseks kasutasin WorkManageri
beginUniqueWork ja then meetodeid.
Ahelal on unikaalne nimi c14_work_chain.
Kasutasin KEEP poliitikat, et sama ahel
ei käivituks mitu korda korraga.
Edenemise arvutamiseks kasutan sammu
numbrit ja sammu enda edenemist.
Valem:

edenemine = (lõpetatud sammud + sammu osa) / 3 * 100

Näiteks:

- Esimese sammu algus: 0%.
- Esimese sammu lõpp: 33%.
- Teise sammu keskkoht: 50%.
- Teise sammu lõpp: 67%.
- Kolmanda sammu lõpp: 100%.

Edenemise arvutamise funktsioon ei vaja
Androidi klasse.
Töö saadab oma edenemise setProgress meetodiga.
Lisasin rakendusse uue ekraani
Taustatööde ahel.
Ekraan näitab sammu nime, protsenti
ja edenemise riba.
Kui töö ebaõnnestub, näidatakse veateadet.
Lisasin ka nupu Katkesta.
Katkestamiseks kasutan cancelUniqueWork meetodit.
Kui kasutaja katkestab töö, ei tohi
järgmised sammud enam käivituda.
Teine samm vajab internetiühendust,
sest see uuendab linna andmeid.
Kui internet puudub enne teise sammu algust,
ootab WorkManager võrguühendust.
Kui võrgu kasutamisel tekib viga,
võib töö ebaõnnestuda või oodata uut ühendust.
WorkChainTest kontrollib sammude järjekorda,
edenemise arvutamist ja katkestamise loogikat.
Automaatsed testid läbisin edukalt.
Interneti kadumist poole töö ajal ja
tegeliku katkestamise kiirust ei ole
ma eraldi mõõtnud.

## Ülesanne 5 – Andmete aegumine taustatööna

GPS-punktide pidev salvestamine tähendab,
et andmebaas muutub aja jooksul suuremaks.
Vanad GPS-punktid võivad sisaldada ka
kasutaja privaatset informatsiooni.
Sellepärast lõin automaatse andmete
koristamise süsteemi.
Lõin Retenion.kt faili.
GPS-punktide säilitamise tähtajaks
valisin 30 päeva.
Tähtaeg on ühes konstandis:
RAW_POINT_RETENTION_MS
Kõiki vanu GPS-punkte ei tohi kustutada.
Kustutatakse ainult punktid, mis on
vanemad kui 30 päeva ja asuvad linnas,
mille andmed on alla laaditud ning töödeldud.
Kui linn ei ole alla laaditud,
jäävad vanad GPS-punktid alles.
Need punktid võivad olla vajalikud hiljem,
kui kasutaja laadib selle linna alla.
Näiteks kui Tallinn on alla laaditud,
aga Narva ei ole, siis Tallinna vanu
punkte võib pärast töötlemist kustutada.
Narva vanad punktid peavad alles jääma.
Avatud meetrid ja külastused ei aegu.
Samuti ei kustuta see töö fotosid
ega linna kaardi andmeid.
Kustutamise otsustamiseks kasutan
expiredPointIds funktsiooni.
See funktsioon kontrollib punkti vanust
ja asukohta ning tagastab kustutatavate
punktide identifikaatorid.
Kustutamine toimub ühe andmebaasitehinguga.
Kustutamiseks kasutan punktide ID väärtusi,
et vajalikud punktid kogemata ei kaoks.
Lisasin RetentionWorker klassi.
Töö planeeritakse käivituma iga 24 tunni järel.
Koristamiseks ei ole vaja internetti
ega laadijat.
Pärast edukat koristamist salvestatakse
viimase koristuse aeg ja kustutatud punktide arv.
Kui koristamisel tekib viga,
ei tohi viimase eduka koristuse aega muuta.
Kui rakendust ei ole kaua avatud,
kontrollitakse käivitamisel viimase koristuse aega.
Kui koristust ei ole ammu tehtud,
planeeritakse uus koristamise töö.
Lisasin seadetesse uue osa Andmete säilitamine.
Seal kuvatakse:

- GPS-punktide säilitamise tähtaeg.
- Viimase koristuse aeg.
- Kustutatud punktide arv.

Lisasin ka nupu Käivita koristus,
millega saab töö käsitsi käivitada.
RetentionTest kontrollib järgmisi olukordi:

- Vana punkt alla laaditud linnas aegub.
- Uus punkt jääb alles.
- Vana punkt väljaspool linna jääb alles.
- Ilma alla laaditud linnadeta punktid säilivad.
- Tühja punktide loendiga ei teki viga.
- Täpselt tähtaja piiril olev punkt jääb alles.
- Koristamise otsust saab korrata.

Automaatsed testid läbisin edukalt.
Tegeliku SQLite andmebaasi kustutamise
kontroll ja linnade täieliku töötlemise
ühendamine koristusega vajavad veel lõpetamist.


## Kokkuvõte

Selle töö käigus sain rohkem teada
Androidi taustatöödest ja WorkManagerist.
Sain teada, kuidas planeerida töid,
määrata töödele piiranguid ning panna
mitu tööd kindlas järjekorras käima.
Samuti õppisin, kuidas teha kiirseadete
plaati ja näidata kasutajale töö edenemist.
Andmete koristamise ülesandes sain aru,
et vanu GPS-punkte ei tohi lihtsalt
vanuse järgi kustutada.
Kõigepealt tuleb kontrollida,
kas neid andmeid võib veel vaja minna.
Muutsin andmebaasi versiooni 7 pealt
versioonile 8 ja lisasin külastuste tabeli.
Käivitasin projekti assembleDebug ja
testDebugUnitTest kontrollid.
Mõlemal juhul sain tulemuseks BUILD SUCCESSFUL.
Mõned praktilised kontrollid jäid
veel eraldi tegemata.