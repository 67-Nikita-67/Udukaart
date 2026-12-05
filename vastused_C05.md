Ülesanne 1 – Loe paigutus eelvaadetest välja
StreetListi neli eelvaadet:

1. Täidetud – kuvatakse tänavate nimekiri ja läbitud meetrid.
2. Tühi – kuvatakse teade, et tänavaid ei ole veel laetud.
3. Laadib – kuvatakse laadimisindikaator.
4. Suur font – tekst on suurem ja paigutus kohandub.

Kõik nimekirja olekud kasutavad sama komponenti. Erinevus tuleb olekust, mitte erinevast koodist.
Tühi ja laadimisolek on ekraani loomulikud olekud, sest andmed ei pruugi kohe olemas olla.

SettingsFormi vigane väli
Viga antakse komponendile väljastpoolt parameetriga cityError. isError muudab välja punaseks ja supportingText näitab veateadet.

Tume režiim
dynamicColor = false võimaldab näha rakenduse enda värvipaletti, mitte Androidi süsteemi värve.

Suur font
Tekst muutub suuremaks ja paigutus kohandub. Teksti stiilid tulevad MaterialTheme.typography kaudu.

Miks kasutatakse contentPaddingut?
contentPadding lisab vahed nimekirja sisu sisse. Tavaline padding vähendab nimekirja nähtavat ala.

Kus asuvad näidisandmed?
Näidisandmed asuvad failis MapUiState.kt. Nii saab samu andmeid kasutada erinevates komponentides ja eelvaadetes.

Eelvaadete arv
C05 jaoks lisasin 9 uut eelvaadet. Koos varem loodud 16 eelvaatega on minu projektis kokku 25 eelvaadet.



Ülesanne 2 – Paranda viis paigutuse- ja teemaviga

1. CityCard – muutsin background ja padding järjekorda. Nüüd katab taust kogu kaardi ja padding jääb sissepoole.
2. CityCard – asendasin kindlad värvid ja fondisuurused MaterialTheme värvide ja tekstistiilidega.
surface ja onSurface moodustavad värvipaari. Nii on tekst loetav nii heledas kui tumedas režiimis.
Tekstistiil valitakse teksti rolli järgi, mitte ainult suuruse järgi.
3. StreetScreen – kasutasin Scaffoldi antud innerPaddingut. Nüüd ei jää esimene tänav ülemise riba alla.
4. StreetScreen – kasutasin contentPaddingut tavalise paddingu asemel. Nii saab nimekirja sisu kerida ülemise riba alt läbi.
5. PhotoList – lisasin key = { it.id }, et igal elemendil oleks püsiv identiteet ka nimekirja ümberjärjestamisel.
Kõige märkamatum viga on key puudumine, sest tavalises eelvaates ei ole seda näha. Probleem võib tekkida nimekirja muutmisel.



Ülesanne 3 – Teemast tulev kaardikomponent

Lõin komponendi CityProgressCard.
Värvid ja tekstistiilid tulevad MaterialTheme kaudu. Kasutasin animateFloatAsState, et edenemisriba muutuks sujuvalt.
coerceIn piirab edenemise väärtuse vahemikku 0 kuni 1.
Lõin neli eelvaadet: hele režiim, tume režiim, suur font ja äärmuslikud väärtused.



Ülesanne 4 – Nimekiri kolme olekuga

Lõin komponendi PhotoGrid ja sealed interface PhotoGridState.
Kolm olekut on Loading, Empty ja Ready.
Kasutasin LazyVerticalGrid ja GridCells.Adaptive. Kitsal ekraanil on kaks veergu ja laial ekraanil neli veergu.
Igal elemendil on püsiv key. Tühja oleku tekst tuleb strings.xml failist.



Ülesanne 5 – Vorm valideerimise ja fookusega

Lõin komponendid DiscoverySetupForm ja DiscoverySetupRoute.
Linna nime kontrollitakse kataloogi järgi. GPS-i täpsus peab olema täisarv vahemikus 5–50.
Vigased väljad kuvatakse punaselt koos veateatega. Tühjade väljade korral on salvestamise nupp välja lülitatud.
Kasutasin FocusRequesterit ja KeyboardActionsit väljade vahel liikumiseks.
rememberSaveable aitab säilitada vormi olekut ekraani pööramisel.
Lõin kolm eelvaadet: tühi, vigane ja korrektne vorm.
Kontrollisin vormi emulaatoris. Korrektsete andmete korral kuvatakse salvestamise teade.
