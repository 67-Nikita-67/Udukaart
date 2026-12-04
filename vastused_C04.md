Ülesanne 1 – Loe eelvaadetest olek välja

MapScreeni kolm eelvaadet:

1. Tavaline – Tartu, avastatud 56.8%, kolm fotot ja ükski foto ei ole valitud.
2. Valitud foto – Tartu, avastatud 56.8%, valitud on Küüni foto.
3. Tühi linn – Narva, avastatud 0.0%, fotosid ei ole.

Kõik kolm eelvaadet kasutavad sama MapScreeni funktsiooni. Erinevus tuleb ainult olekust, mitte erinevast koodist.
CoverageHeaderi PreviewParameter loob ühest funktsioonist kolm eelvaadet. Väärtused on 0.0, 56.8 ja 100.0. Lisaks on eraldi eelvaade pika linnanimega.
Tühja albumi korral kuvatakse tekst „Fotosid pole“, mitte tühi fotoriba.

Miks saab MapScreeni eelvaadata?
MapScreen on olekuta komponent. Ta saab andmed parameetrite kaudu ega pea neid ise laadima.

Mis juhtuks, kui MapScreen küsiks andmed ise?
Eelvaade võiks mitte töötada, kui andmete saamiseks oleks vaja internetti, andmebaasi või muid Androidi teenuseid.

Miks on eelvaatefunktsioon private?
Eelvaatefunktsioon on vajalik ainult arendamise ajal ja seda ei ole vaja teistes failides kasutada.

Miks kasutatakse igas eelvaates UdukaartTheme?
Et eelvaates oleksid samad värvid ja tekstistiilid nagu päris rakenduses.

Kus asuvad näidisandmed?
Näidisandmed asuvad failis MapUiState.kt. Nii saab samu andmeid kasutada erinevates eelvaadetes ja neid ei pea korduvalt kirjutama.

Mitu eelvaadet on projektis kokku?

MapScreen – 3 eelvaadet.
CoverageHeader – 4 eelvaadet.
PhotoStrip – 2 eelvaadet.

Kokku on projektis 9 eelvaadet.



Ülesanne 2 – Paranda kolm olekuviga

StepCounter
Probleem: tavalise muutuja muutmisel ei uuendata kasutajaliidest.
Lahendus: kasutasin remember ja mutableIntStateOf. Nüüd suureneb sammude arv iga nupuvajutusega.

MeterCounter
Probleem: tavalise muudetava loendi muutmist Compose ei jälgi.
Lahendus: kasutasin remember ja mutableDoubleStateOf. Nüüd suureneb meetrite arv iga nupuvajutusega 10 võrra.

CitySearch
Probleem: otsingutekst ei säilinud.
Lahendus: kasutasin rememberSaveable ja mutableStateOf. Nüüd kuvatakse sisestatud tekst ning see säilib ka ekraani pööramisel.

Mis vahe on remember ja rememberSaveable vahel?
remember säilitab väärtuse rekompositsiooni ajal. rememberSaveable säilitab väärtuse ka ekraani pööramisel.

Kontrollisin kõiki kolme komponenti emulaatoris. Kõik töötavad õigesti.



Ülesanne 3 – Kergita olek ekraanilt välja

Lõin klassi MapControlsState, mis hoiab valitud foto ja albumi olekut.
MapRoute haldab olekut ja edastab andmed MapScreenile.
MapScreen ei muuda ise olekut. Kasutaja tegevused edastatakse funktsioonide kaudu.
Foto vajutamisel valitakse foto. Korduval vajutamisel valik eemaldatakse.
Albumi avamiseks ja sulgemiseks kasutatakse funktsioone openAlbum ja closeAlbum.
Kasutasin rememberSaveable ja Saverit, et olek säiliks ka ekraani pööramisel.



Ülesanne 4 – Paranda neli paigutusviga

StreetCard

Muutsin modifieri järjekorda. Panin background enne paddingut. Nüüd katab taust ka sisemised vahed.

PhotoTile

Panin clip enne clickable-meetodit. Nüüd on vajutuse efekt piiratud ümardatud kujuga.

CoverageBadge

Lisasin parameetri modifier: Modifier = Modifier. Nüüd saab komponendi välimust väljastpoolt muuta.

CityRow

Tõstsin modifieri Text-komponendilt Row-komponendile. Nüüd rakendatakse modifierit kogu reale.
Modifierite järjekord on oluline, sest see mõjutab komponendi välimust ja käitumist.



Ülesanne 5 – Uus komponent koos eelvaadetega

Lõin komponendi DiscoverySettings, mis sisaldab lülitit ja GPS-i täpsuse liugurit vahemikus 5–50 meetrit.
Tekstid asuvad strings.xml failides inglise ja eesti keeles.
Lõin kolm eelvaadet: sisselülitatud olek, väljalülitatud olek ja suure kirjasuurusega vaade.
Olek asub MainActivitys. Kasutasin rememberSaveable, et väärtused säiliksid ekraani pööramisel.
LaunchedEffect kuvab lüliti oleku muutmisel teate kolmeks sekundiks.
DisposableEffect lisab WalkDetectioni kuulaja. onDispose eemaldab kuulaja.
Kasutasin WalkDetectioni testversiooni.
Kontrollisin rakendust emulaatoris. Lüliti ja liugur töötavad, teade kaob kolme sekundi pärast ning väärtused säilivad ekraani pööramisel.