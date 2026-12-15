# C11 – Kaart, kaardikihid ja kaardile sobitamine
## Ülesanne 1 – Jälgi punkti sobitamisest pikslini

TileMath.kt teisendab geograafilised koordinaadid maailmapiksliteks. Seejärel leitakse plaadi number ja punkti asukoht plaadi sees.
Plaadi suurus on 256 × 256 pikslit.
Ruudustiku y kasvab lõuna suunas, kuid laiuskraad kasvab põhja suunas.
MapMatching.kt kasutab coerceIn funktsiooni. See hoiab projektsiooni lõigu peal ega lase punktil lõigu otstest kaugemale minna.
Üksik punkt avab kuni 10 meetrit mõlemas suunas. Samal lõigul olev punktipaar avab ka nendevahelise osa.
FogTileProvider joonistab udu. Auk tehakse ainult avatud lõiguosale fromM..toM.
Põlvkonna muutmisel kasutatakse uut vahemäluvõtit.
getTile võib töötada mitmel Maps SDK taustalõimel.
Linnast väljas jääb kaart udu alla, kui seal ei ole avatud lõike.
Protsent arvutatakse läbitud meetrite järgi, sest lõikude pikkused on erinevad.

## Ülesanne 2 – Paranda viis udukihi viga

Parandasin BrokenFog.kt faili.
1. Udu ei sõltu enam valitud linna piiridest.
2. Kasutan ARGB_8888 bittkaarti, millel on alfakanal.
3. Koridori laius arvutatakse meetritest piksliteks vastavalt suurendusastmele.
4. Avatakse ainult läbitud lõiguosa, mitte terve lõik.
5. Ajutine auk eemaldatakse finally plokis ka siis, kui salvestamine ebaõnnestub.
Kui suurendusaste ei muutu, võib vale koridori laius jääda arendaja seadmes märkamata.

## Ülesanne 3 – Kesktelg

Lõin CentreLine.kt faili.
Kesktelje jaoks kasutatakse teid, mille counted väärtus on false.
Mõlema poole avatud lõiguosad projitseeritakse keskteljele.
Pool määratakse geomeetria järgi.
Kattuvad ja kokkupuutuvad vahemikud ühendatakse.
Kesktelg avaneb ainult seal, kus mõlemad pooled on avatud.
Kesktelje avatud osad antakse udukihile. Neid ei lisata läbitud meetrite protsenti.
Lisasin kuus automaatset testi.

## Ülesanne 4 – Polüjoon ja hulknurk

Lõin MapLayers.kt faili.
Plaadikiht sobib kogu maailma katvale udule.
Polüjoon näitab tänast rada. Rada lihtsustatakse vastavalt suurendusastmele.
Hulknurk näitab linnaosa lõikudest arvutatud ümbrist.
Udu z-indeks on 0, hulknurga z-indeks on 1 ja polüjoone z-indeks on 2.
Polüjoone uuendamiseks ei ole vaja tervet kaarti uuesti luua.
Esialgne polüjoone piir on 10 000 punkti. Suurema raja korral jääb nähtavale plaadikiht.

## Ülesanne 5 – Suur võrk vaateakna kaupa

Lõin ViewportLoading.kt faili.
Andmebaasi päring piirab lõigud nähtava piirkonnaga.
Vaateakent laiendatakse pikima lõigu võrra, et serva ulatuvad lõigud ei kaoks.
Lisasin segments tabeli startLat ja startLon veergudele indeksi ning migratsiooni versioonilt 4 versioonile 5.
Vaateakna laadimine toimub pärast kaamera liikumise lõppu.
Juba laaditud piirkonda hoitakse vahemälus.
Katsevõrgus on 20 000 lõiku. Võrdlen täisvõrku, ruumilist indeksit ja väiksemat vaateakna võrku.
Tegelikud mõõtmistulemused lisan pärast testide käivitamist. Mälukulu ja kaardi sujuvust tuleb veel mõõta.