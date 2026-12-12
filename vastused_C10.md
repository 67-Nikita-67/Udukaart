# Ülesanne 1 – Jälgi punkti allikast kettani

Tracking.kt sisaldab kolme filtrit. Kõigepealt kontrollitakse täpsust, seejärel nihet ja lõpuks kiirust.
Tracking.kt ei impordi Androidi klasse. Funktsioone saab testida ilma emulaatorita.
Maksimaalne täpsuse raadius on 30 meetrit. Minimaalne nihe on 10 meetrit.
Kõnni kiirus on 0,3–3 m/s. Liikumistuvastuse minimaalne kindlus on 70 ja sammude lävend on 10.
Kõnni otsus vajab vähemalt kahte tõendit kolmest: liikumistuvastus, sammud ja kiirus.
IN_VEHICLE, ON_BICYCLE ja RUNNING välistavad kõnni, kui liikumistuvastuse kindlus on piisav.
Ummikus buss võib liikuda kõndija kiirusega, kuid sõiduki tuvastamine välistab kõnni.
Kui aeglane kõnd ei anna punkte, saab vähendada minimaalse nihke või kõnnikiiruse lävendit. Muuta tuleb üht lävendit korraga.
GPS-i täpsus tähendab raadiust, mille sees asub tegelik asukoht umbes 68% tõenäosusega.
Ligikaudne asukohaluba ei ole keeldumine, kuid sellest ei piisa tänavate avastamiseks.
ActivityTransitionReceiver käivitab TrackingService teenuse kõnni alguses. Teenus salvestab punktid ka siis, kui ekraan on suletud. Kõnni lõpp peatab teenuse.
Iga vastu võetud punkt salvestatakse kohe andmebaasi.


## Ülesanne 2 – Paranda neli õiguste ja asukoha viga

Esimene viga oli asukohalubade küsimises. Täpset asukohta ja taustaluba küsiti korraga. Nüüd küsitakse kõigepealt täpset asukohta ja seejärel taustaluba.
Teine viga oli loaseisus. Esimest käivitust käsitleti püsiva keeldumisena. Lisasin kettale märke, kas luba on juba küsitud.
Kolmas viga oli liikumistuvastuses. Vana kood jälgis kõnni ja jooksu algust. Uus kood jälgib ainult kõnni algust ja lõppu.
Neljas viga oli asukohapäringus. Vana kood kasutas viimast teadaolevat asukohta ning 60-sekundilist intervalli.
Nüüd kasutatakse ainult värskeid punkte, kõrget täpsust ja viiesekundilist intervalli.
Lõin kolm testi kõnni alguse, kõnnilõpu ja jooksu kontrollimiseks.



## Ülesanne 3 – Kolmas tõend: sammulugeja otsusesse

Varem kasutati acceptPoint funktsioonis stepDelta väärtust 0. Seetõttu sammud otsust ei mõjutanud.
Lõin StepEvidence.kt faili.
Sammulugeja vool on neli olekut: NoSensor, NoPermission, Waiting ja Counting.
Kuulaja registreeritakse voo alguses ja eemaldatakse awaitClose abil.
Andur töötab TrackingService teenuse ajal.
Kasutan SENSOR_DELAY_NORMAL sagedust, sest sammulugeja ei vaja väga sagedasi uuendusi.
StepAccumulator säilitab sammude summa ka siis, kui anduri loendur nullitakse aktiivse salvestuse ajal.
Otsuses kasutatakse kahe vastu võetud punkti vahelist sammudearvu, mitte kogu kõnni summat.
Sammudüksi ei ole piisav tõend. Ilma andurita töötab varasem kahe signaali reegel edasi.



## Ülesanne 4 – Aknapõhine filter

Vana filter vaatab kahte punkti korraga. Sellepärast võib üksik vale punkt filtrist läbi minna.
Lõin WindowFilter.kt faili.
Us filter vaatab kolme punkti korraga.
Keskmine punkt eemaldatakse, kui ta on mõlemast naabrist kaugel ja naabrid on üksteisele lähedal.
Kasutasin alguses hüppe lävendit 50 meetrit ja tagasipöördumise lävendit 25 meetrit.
Esimene ja viimane punkt ei ole akna keskmised punktid.
Tühi, ühe punktiga ja kahe punktiga rada ei tekita erindit.
Vana paarikaupa filter jääb alles. Aknapõhine filter täiendab seda.
Funktsioonid ei kasuta Androidi klasse.
Lõin kümme automaatset testi.


Ülesanne 5 – Päris kõnd ja lävendid

Lõin Replay.kt faili GPS-punktide salvestamiseks ja korduvaks analüüsimiseks.
Iga GPS-punkti juurde salvestatakse:

Laiuskraad ja pikkuskraad.

-GPS-i täpsus.
-Aeg.
-Kiirus.
-Sammude arv.
-Kõnni olek.
-Filtreerimise otsus.
-Otsuse põhjus.

Salvestatakse nii vastu võetud kui ka tagasi lükatud punktid.
Andmed kirjutatakse faili tracking_replay.csv.
Iga punkt kirjutatakse kohe faili. Salvestamiseks ei pea ootama kõnni lõppu.
Vastu võetud punktid salvestatakse ka Roomi andmebaasi.
Lõin TrackingDiagnostics.kt faili ja lisasin seadete ekraanile diagnostika vaate.
Diagnostika vaates saab muuta GPS-i täpsuse, nihke, kiiruse ja sammude lävendeid.
Lävendite muutmiseks ei ole vaja rakendust uuesti ehitada.
Replay funktsioon võimaldab salvestatud punkte uute lävenditega uuesti analüüsida.

Kunstlik katse

Katsepunkti GPS-i täpsus on 35 meetrit.
Esimeses katses on maksimaalne lubatud täpsuse raadius 30 meetrit. Punkt peab filtrist välja jääma.
Teises katses muudan ainult täpsuse lävendit 40 meetrini. Sama punkt peab nüüd filtrist läbi minema.
Teised lävendid jäävad samaks.
Lõin ReplayTest.kt faili, mis kontrollib filtreerimist, lävendite muutmist, kordusesitust ja punktide faili salvestamist.
Päris 30-minutilist kõndi ja bussisõitu ei ole tehtud. Akukulu, valepositiivide ja valenegatiivide tegelikke tulemusi ei ole mõõdetud.
Programmi kontrollimiseks kasutan automaatseid teste ja kunstlikke GPS-andmeid.