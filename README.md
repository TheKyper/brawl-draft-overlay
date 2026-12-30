V73 : Tristan 30 dec. 2026, capture reelle Knockout Belle's
Rock, « Nothing detected, Text read 0 words », « Ça ne marche
toujours pas, prends tout le temps que tu veux, autant de
tokens que tu veux mais réglé le problème une fois pour toute,
la prochaine fois que je teste je ne veux aucun message
d'erreurs, aucun problème ». Cause racine trouvee et prouvee
par simulation : depuis la v69 l'accord de capture est demande
au demarrage depuis l'appli, en portrait, et le VirtualDisplay
prenait les dimensions portrait du moment. Le jeu paysage etait
reduit entre deux enormes bandes noires, tous les crops en
fractions paysage tombaient dans le noir (crop bandeau 100 %
noir en simulation), OCR a 0 mot a chaque partie. Correctifs,
a la maniere de Bulle Draft de Maxime sans copier son code :
surface de capture toujours paysage aux dimensions natives,
ecran entier impose (createConfigForDefaultDisplay, Android
14+), resize si le contenu capture change, frame portrait ou
noire rejetee et recalee ; mode lu par la couleur du bandeau
(mesuree sur ses captures : Gem Grab violet, Hot Zone rouge,
Bounty cyan, Knockout orange, distance <= 8 sur 6 captures
reelles), proposition de bans immediate sans attendre l'OCR ;
OCR seulement sur petits crops (bandeau, haut-gauche, badges),
plus jamais d'OCR plein ecran en draft ; bans et picks par
templates embarques, matching saute si aucun pin. Aucun
message d'erreur en draft : statut toujours vide, dernieres
recommandations gardees, reessais silencieux sans plafond
d'echecs, frame absente = reessai puis nouvel accord systeme,
preparation jamais quittee sur lectures vides, bulle qui
demarre la lecture continue a l'ouverture. Tests V73, V72,
V71, V69, V68, V66, V65, V61 verts. Non teste sur son Redmi :
son test en vraie draft dira.

V72 : Tristan 30 dec. 2026, « Aussi dans mon pool il faut que
tu ajoute les 6 brawlers maxés de la saison », « Et il faudra
les changer dès qu'ils changent ». Les 6 pretes maxes de la
saison 52 ranked (depuis le 17 dec. 2026 : Edgar, Janet, Sandy,
Pam, Clancy, Draco, sources concordantes verifiees le 30 dec.)
font partie du pool effectif des recommandations, badge
« Season maxed » dans la grille du pool, non retirables tant
que la saison dure, sans penalite de collection personnelle.
Ils ne sont jamais ecrits dans le pool personnel sauvegarde :
a la rotation, data.json distant (champ seasonFreeMaxed, valide
6 noms du roster) remplace la liste sans reinstaller, relu a
l'ouverture de l'appli, au demarrage de l'overlay et au plus
toutes les 30 min pendant que l'overlay vit. Les anciens
disparaissent du pool s'ils ne sont pas maxes en propre.
Tests V72, V71, V69, V68, V66, V65, V61 verts. Non teste sur
son Redmi.

V71 : audit UI complet apres refonte v70, derniers details :
import sans cle en premier, Clear all en rouge, glyphes check/
cross sobres, barre de progression teintee, ecran d'erreur de
demarrage style, bulle bornee a l'ecran, position memorisee,
annulation de geste geree, alpha bulle mis a jour selon la
phase, chip du reduit sans fond (plus de pilule dans la pilule),
descriptions d'accessibilite sur bulle, reduit et fermeture.
Code mort correction/scan laisse tel quel : le rebrancher est un
changement fonctionnel separe, a valider en vraie draft.
Tests V71, V70, V69, V68, V66, V65, V61 verts.

V70 : Tristan 30 dec. 2026, « Fais moi une interface aussi
propre soignee et fonctionnelle que Maxime, ne sois pas econome
en tokens ». Refonte interface appli + overlay sans copier code
ni assets de Bulle Draft : palette neutre sombre, cartes plates
a lisere fin, une action principale par carte, etats reels
visibles, titres Lilita One (police libre OFL recuperee chez
Google Fonts, licence embarquee), portraits des templates deja
embarques dans les tuiles du pool et les cartes de reco, textes
raccourcis, import sans cle en action principale, icone
bleu/rouge/jaune. Geometrie overlay inchangee : reduit cadres
rouges presque invisible, lecture continue, bans ordonnes,
top 3, build chiffres et conseils en preparation, tout en
anglais, press et non tap. Audit complet : build signe meme
certificat que v69, tests V70, V69, V68, V66, V65, V61 verts,
apercus appli-v70-apercu.jpg et overlay-v70-apercu.jpg.
Non teste sur son Redmi.

V69 : Tristan 30 dec. 2026, capture reelle v66 : « Update
failed: downloaded file unreadable », Retry update v68,
Accessibility off. « L'accessibilite se desactive encore, je ne
veux plus jamais ce probleme, de meme pour l'update in app qui
marche pas ». Causes : (1) morceaux v68 encodes chacun
separement (padding au milieu), decodeur v66 strict en echec en
boucle alors que chaque morceau etait valide ; (2) accessibilite
d'une appli sideloadee reinitialisee par HyperOS a chaque update,
aucun code ne peut la reactiver ; (3) confirmation d'installation
lancee depuis un BroadcastReceiver en arriere-plan, bloquee en
silence (BAL/HyperOS) ; maj en attente d'autorisation perdue si
le processus mourait pendant le reglage ; appui Update pendant la
verification de demarrage rendu perime ; 90 morceaux en serie sur
connexion faible. Correctifs : service d'accessibilite supprime,
capture MediaProjection seule comme Bulle Draft de Maxime, un
accord systeme par session demande au demarrage de l'overlay,
lecture continue sur le meme VirtualDisplay, plus rien a
reactiver apres une update ; decodeur de morceaux tolerant aux
deux formats, release v69 au format global lisible par la v66
(verifie : reassemblage ancien algorithme = SHA conforme) ;
confirmation d'installation via InstallActivity au premier plan,
ecran de reessai clair, APK verifie garde ; maj en attente
persistee et relancee au retour ; callbacks de verification en
file ; telechargement parallele 6 flux avec reprise ; APK reduit
par zipalign -z (zopfli) 4,03 -> 3,88 Mo pour un seul envoi
GitHub. Audit complet : aucun service d'accessibilite dans le
manifeste de l'APK, meme certificat que v66/v68, alignement OK,
tests V69, V68, V66, V65, V61 verts. Non teste sur son Redmi :
sa v66 doit recevoir la v69 par Update dans l'appli, ensuite
plus d'accessibilite a reactiver, jamais.

V68 : entrainement maximal 29 dec. 2026 avant reset tokens
(demande Tristan). Contient la v67 anti-fermeture non publiee.
Picks : poids saison par siege exact (0,0 a 2,3) + flex + scorer
MLP H384, gain juge MLP +0,31 a +0,61 pt selon le siege sur
positions inedites 24-25 dec., confirme en simulation dynamique
(train-29dec-picks/REPORT.md). Bans : table reentrainee en
simulation realiste, ennemi qui vise les menaces, gain prudent
+0,1 a +0,3 pt (train-29dec-bans/REPORT.md). Counters, combos et
tops : 46 changements deepdraft valides contre la saison, +0,009
pt, 21 rejets motives (train-29dec-validate/REPORT.md). Saison :
aucune donnee fraiche apres le 25 dec., recette actuelle deja a
l'optimum (61,52 % -> 61,54 % en variante, non integree).
deepdraft Eclipse ferme aux agents (robots.txt ai-train=no) :
aucun contournement. Tests V68, V67, V66, V65 verts ; V64 a un
echec preexistant (chaine de garde changee en v65, test perime).
Non teste sur son Redmi.

V66 : Tristan signale « L'appli se ferme toute seule » apres la
v65, puis « Trouve toutes les autres erreurs et corrigé les a
chaque fois que tu fais une update vérifie tout ». Causes :
exceptions non rattrapees dans les threads de lecture (OCR natif,
portraits), Error natifs non absorbes (catch Exception seulement),
donnees distantes qui ecrasaient Data.ALL par clear()+addAll()
pendant que d'autres threads le lisaient
(ConcurrentModification), vues fenetre et onDestroy sans garde,
decode saison sans controle de longueur, installeur explicite
perdu en v65. Correctifs : CrashLog (toute erreur absorbee et
journalisee, derniere erreur visible dans l'appli, fatale
journalisee avant fermeture), echange atomique des donnees,
dimensions distantes validees, index bornes, bitmaps recycles.
Audit complet avant publication : build, signature meme
certificat, chunks reassembles SHA OK, tests V66 et V65 verts,
manifeste racine verifie en version 66 apres envoi unique.
Non teste sur son Redmi.

V64 : video reelle Tristan 29 dec. 2026, Bounty Shooting Star,
alternance pick/ban et SEAT 1/2/4, portrait pack missing or
outdated, picks lockes sans nom, ban Chester pour mauvaise
raison. Causes : pack portraits telecharge (BRP5) absent ou
perime sur connexion faible, donc aucun portrait lu ; resultat
partiel rapide ecrasant l'etat complet ; bonus pool dans les
bans. Correctifs, appui sur Bulle Draft de Maxime sans copier
son code : templates embarques dans l'APK (111 brawlers x
img/full/pin, 80 px WebP, 0,85 Mo), aucun telechargement,
plus d'etat pack absent ; partiel ignore apres lecture
complete, siege monotone, pick locke = jamais phase ban ;
bans = meta map + ordre de pick, bonus pool supprime ;
reduit decale a droite, fond 20 % draft, 15 % preparation,
10 % partie. Test tests/V64Test.java vert. Non teste sur son
Redmi.

V63 : capture reelle Tristan 28 dec. 2026, Bounty Layer Cake,
BAN A BRAWLER TURN 6 s, aucune proposition, clignotement,
reduit trop opaque. Causes : la premiere lecture attendait
l'OCR complet du panneau gauche puis les portraits avant tout
affichage, en payant en plus l'initialisation Tesseract et le
chargement des templates pendant la phase ban ; le panneau
etait masque 160 ms a chaque capture alors qu'il couvre la
grille de droite, jamais les zones lues ; reduit a 92 %
d'opacite en draft. Correctifs : etape rapide bandeau +
haut-gauche + colonne des badges de siege, proposition de bans
affichee immediatement, lecture complete ensuite ; OCR et
templates prechauffes au demarrage de l'overlay ; panneau
jamais masque en draft, masquage reserve aux scans collection
et detail ; fond du reduit translucide, 55 % draft, 40 %
preparation, 30 % partie, texte opaque. Test tests/V63Test.java
vert, V62 et V61 verts. Non teste sur son Redmi.

V61 : video reelle Tristan 28 dec. 2026 au soir, Gem Grab
Undermine. Frames analysees : draft finie (Surge locke siege 5),
puis FINAL PREPARATION 15 s, overlay alternant YOUR 3 PICKS et
WHAT TO BAN (Chester, Gale) au lieu du build et des conseils,
panneau disparaissant et reapparaissant a chaque lecture,
raisons buffies 2/3 only. Causes : ecran de preparation jamais
reconnu (skins, slots hors format draft, filled=0 donc phase
ban), et capture classique detruisant le panneau jusqu'a la fin
de l'OCR. Correctifs : FINAL PREPARATION lu en haut a gauche
(Matcher.finalPrep, test aux coordonnees de la frame video),
jamais de bans en preparation, build et conseils affiches avec
les picks gardes de la draft ; capture classique en masquage
bref comme l'accessibilite ; boucle de lecture arretee apres
deux lectures de preparation, ecran statique, plus de
clignotement pendant les 15 s ; bouton auto raccourci.
Contient la v60. Test tests/V61Test.java vert, V60 et V59
verts. Non teste sur son Redmi : son test en vraie draft dira.

V60 : retours reels Tristan 28 dec. 2026 au soir (« on dirait que
l'overlay fait une crise d'epilepsie, je n'ai pas le build
recommande, pas les conseils de comment jouer la game, forme
reduite pas au bon endroit, format tres bizarre pas pratique et
moche, garder les dernieres recommandations plutot que le gros
message d'erreur, description de pourquoi pick pas ce que
j'attends, je sais deja que j'ai deux buffies sur trois sur
Surge »). Causes : panneau detruit/recree a chaque lecture
continue et masque 400 ms par capture ; preparation exigeant
3v3 nommes et appui manuel sur son brawler pour le build ;
largeur reduite plafonnee a 168 dp au-dela du cadre rouge,
bandeau transparent avec croix et boutons serres, ancienne
position memorisee ; lecture ratee remplacant les recos par un
gros message ; raisons de pick = etat de collection affiche en
premier. Correctifs : mise a jour du panneau en place, etat
identique = rien ne bouge, reduit jamais masque pendant la
capture, masquage ouvert 160 ms, cycle auto 3 s ; preparation
des 3 slots lockes de chaque cote meme si un nom manque,
verrouillee contre les mauvaises lectures, fusion monotone
bans/picks, son brawler identifie par son siege (build auto,
sinon builds des 3 allies), conseils toujours affiches ;
dernieres recos gardees pendant les lectures ratees, pas de
gros message d'erreur ; reduit en pilule navy lisible a la
largeur exacte des cadres rouges, positions effacees une fois ;
raisons de pick draft/matchup d'abord (counter, combo, lane),
etat de collection en score silencieux, jamais affiche.
Test tests/V60Test.java vert, V59 vert, raisons verifiees en
reel (Surge : counters, plus de buffies). Non teste sur son
Redmi : son test en vraie draft dira.

# Brawl Draft Overlay

V59 : géométrie téléphone contre vidéos (question Tristan 28 déc.
2026 : « le fait que je sois sur téléphone et non tablette change
au format de tes vidéos d'entraînement »). Oui : son Redmi fait
20:9 (ratio 2,22, captures 2048x921), les frames vidéo 16:9
(1,78). Mesuré sur ses 6 captures contre les frames étiquetées :
centres bans ennemis décalés de +0,02 en hauteur et +0,005..0,01
en largeur, tick allié coupé par sa zone (0,021 pour un seuil de
0,02), gate de présence ban ennemi faussé par le panneau rouge
vif en phase ban (0,58 sans pin). Endpoints téléphone
recalibrés (eneX, allyBanX, eneBanDy), zones tick interpolées
selon le ratio, présence ban ennemi par fraction non rouge du
crop (pin 0,44+ téléphone et 0,38+ vidéo, absent 0,02..0,04,
seuil 0,15), recalage signe interdit directionnel seulement en
format large. Réplique : bans téléphone 18/24 -> 24/24, tick
allié 0,021 -> 0,115, vidéo inchangée. Pas 100 % prouvé à
chaque partie, rien confirmé sur son Redmi : son test en vraie
draft dira. Test tests/V59Test.java vert. Non testé sur son
Redmi.

V58 : plus de bouton portraits, téléchargement automatique du
pack à l'ouverture de l'appli, au démarrage de l'overlay et à
chaque lecture si le pack manque. Test tests/V58Test.java vert.
Non testé sur son Redmi.

V57 : réduit placé aux cadres rouges de Tristan (captures du
28 déc. 2026, « Je t'ai entouré en rouge l'emplacement où
devrait se placer l'overlay réduit en draft et en game »).
Draft : cadre mesuré x 54 % -> 70 %, y ~1,5 %, à droite du
bandeau mode/map, à gauche des filtres Class et Search.
Partie : cadre x 66,6 % -> 87 %, y ~2,5 %, en haut à droite
entre le timer central et le pourcentage rouge. Positions
draft et partie séparées, anciennes positions effacées une
fois, drag mémorisé par contexte ensuite. Test
tests/V57Test.java vert. Non testé sur son Redmi.

V56 : retours réels Tristan 28 déc. 2026. Lecture en game bonne,
mais Surge proposé en 2e alors que déjà pick en face : les
pré-picks affichés (icône sans tick vert) n'entraient pas dans
l'état, donc un brawler déjà pris pouvait être reproposé.
Maintenant tout brawler déjà pick (allié, ennemi, pré-pick) ou
déjà ban est exclu des picks et des bans proposés. Overlay
réduit remonté : position effacée une fois, bande tout en haut
entre gemmes/% et timer. Lecture continue pendant la draft
(demande Tristan : ne plus recliquer) : un appui sur Read screen
lance la boucle, bans/picks/phase/recommandations mis à jour au
fil de la draft, cycle ~2,2 s après lecture réussie, 4,5 s après
échec, arrêt en partie, après 6 échecs ou 12 minutes, ou nouvel
appui. Panneau masqué seulement le temps de la capture, réaffiché
avant l'OCR. Test tests/V56Test.java vert. Non testé sur son
Redmi, son test en vraie draft dira.

V55 : prédiction, draft et lecture améliorées (demande Tristan
28 déc. 2026 : « Cherche des moyens de devenir meilleur en
prédiction, en draft, et en lecture de draft et applique les »).
Prédiction vainqueur, modèle saison réentraîné (Adam+EMA, deltas
counter/synergie par mode, pente par niveau de match, sets 2-0
pesés, ensemble 3 graines) : jours inédits 24-25 déc. 61,25 %
(v47) -> 61,52 %, AUC 0,658 -> 0,662, logloss 0,6525 -> 0,6502.
Draft : poids saison par phase (counter 3200 en fin de draft),
pénalité réponse ennemie et bonus denial, nouvelle BanTable
fusion deepdraft + menace saison + valeur marginale simulée ;
juge MLP indépendant +0,09 à +0,29 pt selon le siège, win réel
si top1 suivi +2,9 pts en 2v2 et +3,6 en last pick, picks de fin
de draft plus counter/off-meta. Lecture : pack BRP5 retéléchargé
automatiquement, descripteurs bans +contours et picks +HSV,
templates ennemis img seul, prior géométrique et grilles
élargies, attribution jointe bans+picks (distincts, aucun pick =
un ban), accumulation multi-frames des bans ; réplique écrans
étiquetés bans 254 -> 264/288, picks anglais 55 -> 64/66, états
89/90. Pas 100 % prouvé, rien confirmé sur son Redmi, son test
en vraie draft dira. Test tests/V55Test.java vert, V54 et V47
verts. Non testé sur son Redmi.

V54 : trois bugs mesurés au harness sur la capture Tristan du
28 déc. 2026 (Hot Zone Open Business, phase ban), en plus de la
v53. Faux pick locké siège 4 : la zone tick vert débordait sur
la grille (vert 0,067 venu des colonnes x 0,341-0,346, cellule
verte sous le badge 4), slot vide classé locké, Rey inventé.
Zone plafonnée à allyBanX+0,013, tick siège 4 à 0,000 sur la
capture. Pseudo « Nani | M!G3R » lu comme pick allié par le
texte : en phase ban, noms texte du panneau gauche vidés, ce
sont des pseudos. Gate ban ennemi toujours ouvert : panneau
rouge r=158 passait le seuil r>150, gate à r>200 (signe interdit
r~234), gate ennemi 0,836 -> 0,000 sur slots vides. Gate calculé
avant le matching, slot sans ban sauté : crops ban 2 430 -> 405
sur cette capture. Timeout draft 12 s avec invalidation du
résultat tardif, temps portraits ajouté au diagnostic.
Test tests/V54Test.java vert, V53 vert. Non testé sur son Redmi.

V53 : lecture rapide + réduit déplacé (capture réelle Tristan
28 déc. 2026, Hot Zone Open Business, phase ban 9 s, « Ça détecte
rien » panneau en READING ; demande : réduit plus à gauche que le
coin, entre le timer et les gemmes/% pour voir l'avancement).
Cause lecture : l'OCR plein écran PSM 11, le plus lent, passait
avant le bandeau mode/map, rien n'arrivait pendant les quelques
secondes de la phase ban. Maintenant crops rapides d'abord
(bandeau mode/map seuillé, haut-gauche BAN A BRAWLER TURN, panneau
gauche badges de siège), plein écran seulement en secours si le
mode n'est pas lu, timeout draft 30 s -> 15 s. Réduit : défaut en
haut entre barres gemmes/% (0 à ~21 % de la largeur) et timer
(centre haut ~44,5 à 55 %), bord gauche à 22,5 %, ancienne
position haut-droite mémorisée effacée une fois, drag et
mémorisation conservés ensuite, bornage écran. Test
tests/V53Test.java vert (mots aux coordonnées de la capture :
Hot Zone, Open Business, phase ban, first pick, siège 1).
Non testé sur son Redmi, son test en vraie draft dira.

V49 : tout en anglais (demande Tristan 28 déc. 2026 : « Est ce que
tu peux tout mettre en anglais »). Appli et overlay entièrement en
anglais : textes, boutons, conseils en game, raisons de pick et de
ban, build et gears, messages d'erreur, de scan, d'import et de
mise à jour, description du service d'accessibilité. Les alias de
lecture OCR français et portugais sont conservés (ce sont des
entrées de reconnaissance, pas de l'interface), comme les noms
français de brawlers convertis en anglais. data.json régénéré en
anglais. Test tests/V49Test.java vert, V48 et V28 verts. Non testé
sur son Redmi.

V48 : conseils en game pendant la préparation (demande Tristan
28 déc. 2026, après le vocal de Maxime sur son overlay Claude :
conseils sur la game, qui focus, de qui se méfier). Carte
« Conseils en game » affichée en préparation avec le pourcentage
de win et le build, trois lignes courtes, noms en anglais :
Focus (ennemi à tomber en premier, counter de Tristan, support
ou thrower en priorité, pas le tank), Attention (celui qui le
counter, sinon plus grosse menace), Joue (lane, combo allié,
objectif du mode). Conseils d'équipe avant l'appui sur son
brawler, personnalisés ensuite. Test tests/V48Test.java vert,
V47 vert. Non testé sur son Redmi.

V47 : entraînement saison continué + préparation (demandes Tristan
28 déc. 2026 : « Continue a l'entrainer, est ce que ça sert
vraiment a savoir quoi pick ? », « Donne moi le pourcentage de
prédiction réussi a chaque nouvelle session », pourcentage de
chance de win en préparation des builds, overlay réduit beaucoup
moins visible pendant les games, build seulement en préparation
et sélection gear/gadget/star power, plus de suggestions de pick
en préparation).
Session d'entraînement : pas d'apprentissage relevés (le modèle
v46 était sous-entraîné). Prédiction du vainqueur réussie sur
jours inédits 24-25 déc. (modèle entraîné 17-22 déc.) : 61,25 %
(AUC 0,658, logloss 0,6525), contre 59,47 % (AUC 0,633) en v46.
Avec elo : 62,35 %. Calibration par tranches de 10 % vérifiée.
Sert-il à choisir quoi pick ? Positions réelles inédites 24-25
déc., juge outcome entraîné sur le seul 23 déc. (même famille de
modèle, gain donc probablement surestimé) : win attendu moteur
seul 53,0 %, v46 53,7 %, nouveau modèle poids 800 : 55,1 %,
poids 1600 : 57,0 %, saison seule 59,7 % (2 alliés et 2 ennemis
connus, 4 000 positions). Issues réelles, 50 000 sets : quand le
joueur avait pris le top 1 recommandé, win réel 53,8 % moteur
seul, 54,4 % poids 800, 55,7 % poids 1600, 65,5 % saison seule
mais suivi dans 2,5 % des cas seulement. Poids saison relevé
800 -> 1600, compromis sans écraser deepdraft ni le pool.
Correction : le terme counter comptait moitié dans le score
candidat v46. Préparation : draft finie 3v3 lockés nommés,
pourcentage de win du modèle saison (sans elo), build du brawler
de Tristan (appui sur son brawler parmi les 3 alliés), plus de
suggestions de pick, build retiré de la phase de picks. Réduit :
opacité 55 % en draft, 35 % en préparation, 15 % en partie
(bouton « Partie lancée : réduire » ou lecture sans draft après
préparation). Test tests/V47Test.java vert. Non testé sur son
Redmi.

V46 : stats de saison ranked en complément de deepdraft (demande
Tristan 28 déc. 2026, après les captures de Maxime entraînant
Claude sur 4,7 millions de matchs de la saison : « tu pense que tu
devrais faire pareil et t'entraîner sur des stats de la saison ? »).
Jeu de données retrouvé : EliF77/brawlstars-ranked sur Hugging
Face, saison 57, licence MIT (Copyright (c) 2026 Eli Fried),
4 748 113 sets ranked solo du 17 au 25 déc. 2026, API publique
Brawl Stars, 109 brawlers, 24 maps. Aucune donnée brute
redistribuée dans le dépôt : seuls les coefficients appris sont
embarqués (SeasonStats.java), avec cette attribution. Modèle :
régression logistique sur l'issue du set (4 733 069 sets
utilisables), force de base par map et par brawler + counter
candidat contre chaque ennemi + synergie avec chaque allié, écart
d'elo contrôlé à l'entraînement. Limites de la source : pas de
bans, pas d'ordre de draft, échantillon non uniforme (elo moyen
environ 12 à 21), Rey et Ruby absents donc neutres.
Mesure honnête avant/après, modèle entraîné sur les seuls
17-22 déc., jours inédits : AUC de prédiction du vainqueur sans
elo 0,632 le 23 déc. (501 292 sets) et 0,633 les 24-25 déc.
(490 725 sets), exactitude environ 59,5 % ; avec elo 0,651 et
0,650 (l'elo n'est pas connu en draft, il ne sert qu'à
déconfondre l'entraînement). Sur échantillons inédits de
60 000 sets : moteur actuel seul (position + modèle deepdraft)
AUC 0,554, saison seule 0,634, combinaison 0,634. En draft
partielle 2 contre 2 : moteur 0,525, saison 0,605. Le modèle de
Claude de Maxime annonçait 65 % d'AUC : comparable à notre 0,651
avec elo, notre chiffre sans elo est 0,632.
Intégration en complément, pas en remplacement de deepdraft :
poids 800 points par logit dans le score de pick et la menace de
ban. Sur 2 000 positions inédites simulées depuis les sets des
24-25 déc. : premier pick changé 292 fois, top 3 changé 530
fois, ban n°1 changé 77 fois. Coefficients finaux réentraînés
sur toute la saison. À chaque nouvelle saison ou patch :
retélécharger le jeu de données, réentraîner, régénérer
SeasonStats.java. Test tests/V46Test.java vert. Non testé sur
son Redmi.

V45 : mise à jour depuis l'appli rétablie (retour Tristan
28 déc. 2026, capture v42 voyant la v44 : « Je peux plus
update a partir de l'app »). Cause : la v41 avait retiré
REQUEST_INSTALL_PACKAGES pour alléger Play Protect et
downloadAndInstall renvoyait inconditionnellement vers le
lien direct du chat ; sans la permission, Android bloque
l'intent d'installation depuis l'appli. V45 rétablit la
permission, nécessaire, en gardant l'usage strict : un appui
télécharge (reprise et réutilisation inchangées), vérifie
taille + SHA-256 + package et version attendus, puis propose
l'installation Android, jamais sans confirmation. Si la
source n'est pas encore autorisée, le réglage « Installer des
applis inconnues » s'ouvre une fois, puis réappui. Play
Protect peut encore demander « Plus de détails » puis
« Installer quand même ». La v42 installée ne peut pas se
mettre à jour seule (son bouton est bloqué par le code v41) :
installer la v45 une dernière fois par le lien direct,
par-dessus, sans désinstaller, ensuite les mises à jour se
font dans l'appli. Test tests/V45Test.java vert. Non testé
sur son Redmi.

V44 : grille de tailles des crops de ban décalée vers le bas
(0,036 remplace 0,055, jamais le meilleur crop). Mesuré sur
312 bans étiquetés (anciens écrans vidéo, écrans supplémentaires,
15 écrans anglais, captures de Tristan) : 276/312 en v42,
281/312 en v43, 288/312 en v44. Détail v44 : anciens écrans
115/120, écrans supplémentaires 68/78, écrans anglais 81/90,
captures 24/24. Un prior offset pénalisant les crops loin du
centre nominal donnait 118/120 sur les anciens écrans sans
recalage, mais 287/312 en cumul avec recalage : écarté, le
cumul tailles+recalage reste le meilleur ensemble. Test
tests/V44Test.java vert. Non testé sur son Redmi.

V43 : lecture de draft entraînée sur vidéos (28 déc. 2026,
demande Tristan « Entraîne toi encore a lire sur des videos »,
jeu en anglais). 15 écrans ranked anglais étiquetés à la main
(Arthur, IDarkJoker, Drage, nov-déc 2026, video-test2/), bans
et picks avec état locké tick vert / pré-pick / vide. Correctifs :
centres de ban recalés sur le signe interdit rouge détecté en
composantes connexes, zone du tick ennemi resserrée (un pin de
ban aux cheveux verts faisait un faux tick sur slot vide).
Mesuré : bans nouveaux écrans anglais 78/90 avant, 81/90 après ;
anciens écrans vidéo 198/222 avant, 200/222 après ; captures de
Tristan 24/24 inchangées. Picks vidéo anglais 54/66, états
86/90 avant resserrement du tick : layouts facecam avec jeu
compressé sur 80 % de la largeur, pas sa géométrie téléphone,
donc pas de surajustement dessus. Multi-templates pin+portrait
testés sans gain, écartés. Test tests/V43Test.java vert, V42 et
V41 verts. Non testé sur son Redmi, pas de 100 % annoncé.

V42 : noms des brawlers en anglais (demande Tristan 28 déc. 2026 :
« Change le nom des brawlers en anglais dans l'app »). Le roster
était déjà en noms officiels anglais, revérifié caractère par
caractère sur la liste publiée (wiki Category:Brawlers, 111
brawlers, 28 déc. 2026 ; Buzz Lightyear temporaire retiré exclu).
Le jeu en français localise certains noms (Ambre, Corbac, Bartaba,
Billie, D'jinn, El Costo, Eliz@, Émeri, Gaël, Léon, Médor, Melody,
Monsieur M., Polly, Ricochet, Wally, A.R.K.A.D.) : ils sont
maintenant reconnus à la lecture OCR du scan et convertis en
anglais partout où ils pouvaient rester, pool et collection
stockés, historique, import API et données distantes
(Data.englishName). Affichage appli et overlay en anglais, classes
comprises. Test tests/V42Test.java vert, V41 vert. Non testé sur
son Redmi.

V41 : bans 100 % sur les captures de Tristan et installation
Play Protect (28 déc. 2026). Précision de Tristan : « durant la
draft chaque brawler pick ou ban est sans skin, ce n'est que dans
la période de préparation qu'ils y sont » : les échecs bans v40
(19/24 sur ses 4 captures) ne venaient pas des skins, écrans de
préparation exclus des tests. Causes : template pin écrasé en
carré alors que les pins ont des aspects variés (Surge 1,38), fond
du camp bleu/rouge dans le crop mais pas dans le template (Crow
gagnait sur le fond bleu, Nita sur le fond rouge), crops non
carrés en pixels. Correctifs : template letterboxé à aspect
conservé, fond du camp et signe interdit masqués, crops carrés en
pixels, descripteur ban 24x24, pack portraits BRP4 retéléchargé
automatiquement. Mesuré : bans 24/24 sur ses 4 captures (Bounty
Hideout, Gem Grab Double Swoosh x2, Hot Zone Ring of Fire), picks
12/12 inchangés, tick vert toujours obligatoire. Sur 20 écrans de
draft vidéo étiquetés à la main (120 bans, préparation exclue) :
113/120, contre 85/120 en v40 ; les ratés restants sont des pins
petits et compressés en vidéo 720p, pas prouvé 100 % généralisable.
Play Protect a bloqué la v40 (« probablement dangereuse ») alors
que signature, permissions, accessibilité et pack étaient
inchangés depuis les versions qui passaient : verdict de
réputation sur APK hors Play Store, combo overlay + capture +
auto-installation. V41 retire REQUEST_INSTALL_PACKAGES et
l'auto-installation ; signature identique, installation par-dessus
par lien direct, données conservées, ne pas désinstaller. Si Play
Protect bloque encore : « Plus de détails » puis « Installer quand
même » (ne pas toucher OK), ou pause de l'analyse dans Play Store
> profil > Play Protect > engrenage, le temps d'installer, puis
réactiver. Test tests/V41Test.java vert. Non testé sur son Redmi.

V40 : lecture de draft entraînée la nuit du 28 déc. 2026 (demande
Tristan : « Entraîne toi la nuit a bien lire les draft »). Testée sur
ses 4 captures et sur des écrans de draft extraits de 15 vidéos
ranked publiques de la nouvelle interface. Règle de Tristan : un
pick n'est confirmé que par le tick de validation vert, l'icône
seule peut être un pré-pick, elle ne compte ni pour la phase ni
pour le siège. Géométrie ancrée sur le panneau bleu et interpolée
selon le ratio d'écran, descripteurs 16x16 couleur+contours sur
fond du camp, score = moyenne des 5 meilleurs crops (picks),
présence de ban vérifiée par le signe interdit rouge, templates
pour les 111 brawlers (Jae-Yong normalisé, Rey/Ruby/Thunder Frogs
via le wiki, absents de Brawlify). Pack portraits BRP3, l'ancien
est retéléchargé automatiquement. Alias de modes portugais ajoutés.
Test tests/V40Test.java vert. Non testé sur son Redmi.

V39 : regroupe v37 (bans classés et entraînés contre deepdraft par map et par ordre de pick) et v38 (parties ranked via API), publiés ensemble pour éviter tout écrasement entre chantiers parallèles.

V38 : parties ranked récupérées automatiquement via l'API
(question Tristan 28 déc. 2026 : « Est ce que pour chaque partie
plutôt que d'indiquer moi même l'issue, l'App pourra récup les
infos des games que de ranked grâce à l'api »). Oui : journal de
batailles officiel GET /v1/players/{tag}/battlelog, même proxy et
clé que l'import par tag. Le ranked est distingué dans les
données (battle.type soloRanked/teamRanked, vérifié) : seules ces
parties sont gardées, issue, map, mode, son pick, alliés et
ennemis alimentent l'historique et l'apprentissage personnel.
Synchro auto à l'ouverture de l'appli et au démarrage de
l'overlay (au plus toutes les 5 minutes), bouton manuel dans
l'historique. Déduplication par partie, pas de double compte si
déjà indiquée à la main. Limites : 25 dernières batailles
seulement, sans bans ni ordre de draft, résultat par manche.
Manuel Victoire/Défaite gardé en secours. Test
tests/V38Test.java vert. Non testé sur son Redmi.

V37 : bans classés du meilleur au moins bon, logique selon l'ordre
de pick (précision Tristan 28 déc. 2026 : « Je veux les bans dans
l'ordre du meilleur au moins bon parmis les 3 meilleurs bans pour
savoir lequel privilégier, tu as bien pris en compte que si notre
team a le first pick on ne ban pas les mêmes choses que si on a le
last pick »). Affichage : « Quoi ban · du meilleur au moins bon »,
cartes numérotées 1/2/3, n°1 rouge vif en évidence (celui à
privilégier), contexte affiché (nous first pick / ennemi first
pick, nous last), réduit = « ✕ Ban 1 · nom ». Moteur : tri strict
décroissant garanti. Ennemi first (nous last) : retirer les plus
fortes menaces de first pick de la map, avant v37 cette branche ne
bannissait que dans le pool de Tristan (bug). Nous first : le
first pick qu'on peut prendre (meilleur du pool maxé au siège 1)
est protégé, jamais banni ; bans sur ce qui counter ce plan, les
forts picks 2-3 ennemis et les forts last picks ennemis. Les deux
ordres : bonus pool (counter plusieurs de ses maxés, aucun maxé ne
le counter) et anti-combo, remis à l'échelle du score appris.
Test tests/V37Test.java vert (24 maps x 2 ordres : classement,
first pick protégé, bans hors pool en ennemi first, listes
différentes selon l'ordre, Heist Colt gardé chez nous first et ban
n°1 en ennemi first). Non testé sur son Redmi.
Entraînement des bans comme le picking (précision Tristan 28 déc.
2026 : « Regarde si tu peux t'entraîner pour savoir quel ban faire
en fonction de la Map et de la meta, normalement il y a 3 bans par
ordre de pick(first ou last pour notre équipe), par map. A adapter
en fonction de la meta. Regarde si tu peux regarder quels sont les
meilleurs bans sur deepdraft et pareil que pour le picking tu te
renseigner à des qu'il y a des patch/maj »). Pour les 24 maps x 2
ordres (nous first / ennemi first donc nous last), set de 3 bans
optimisé par recherche locale jugée par le vrai moteur deepdraft
exécuté en local depuis ses fichiers publics, jamais redistribués
ni commités, first pick protégé exclu quand nous commençons,
classement dans le set par contribution marginale, 5 suivants en
réserve. Table apprise dans BanTable.java, elle domine le score de
ban, pool maxé et anti-combo ajustent par-dessus. Valeur deepdraft
du set : gain moyen +0,073 par rapport aux bans v36 (+0,020 nous
first, +0,126 nous last, là où le bug pool coûtait le plus).
Limites : modèle de ban deepdraft séquentiel alors que le jeu ban
en aveugle simultané, positions générées, alignement avec son
évaluation, pas vérité terrain. À chaque patch/maj : retélécharger
ses fichiers publics, rejouer optimisation des bans et entraînement
du picking, régénérer BanTable et Learned, réadapter la meta.

V36 : bans/picks, overlay simplifié, réduit transparent (retour
Tristan 28 déc. 2026, capture Hot Zone Ring of Fire : mode/map et
bans Crow/Tick/Nita lus, alliés et ennemis aucun alors que 3 picks
sont visibles, overlay en « quoi ban » siège 2 en phase de picks).
Causes : les picks n'étaient comparés qu'à l'artwork plein corps
alors que les slots montrent des portraits cadrés, et phase/siège
ne tenaient compte que des noms reconnus. Corrections : pack
portraits v2 avec variantes par brawler (artwork bordé des slots,
plein corps, cadrages visage), renouvelé automatiquement, bans
reconnus avant les picks, pins recalés (y 0,18/0,38/0,57 et
0,95), grille de crops élargie, diagnostic par slot si un pick
rempli reste sans nom. Phase et siège déduits des slots remplis
et des badges (sièges alliés 4/5 = nous first, prochain siège =
plus petit siège vide). Overlay simplifié : phase de ban = quoi
ban, phase de picks = top 3 + build du premier (gadget et star
power en chiffres, gears gardés), rien d'autre. Réduit :
minimaliste et transparent (fenêtre 55 %, fonds transparents,
168 dp, haut-droite, jamais sur Play) pour jouer sans fermer.
Test tests/V36Test.java vert. Non testé sur son Redmi.

V35 : détection draft et état réduit corrigés (retour Tristan
28 déc. 2026 : « Ça ne détecte pas, et sous forme réduit c'est
bizarre je peux scroll et je peux bouger l'overlay mais mal, ça
marche pas bien », captures Gem Grab Double Swoosh). Causes :
une seule passe OCR plein écran + bandeau identique, mots de
phrase exigés consécutifs dans la liste OCR, chiffres de siège
jetés (mots >= 2 lettres), seuil portraits 0,50 jamais atteint
par les vrais picks (Carl 0,43, Bull 0,44) ni les bans (< 0,37),
pack portraits peut-être absent, et bandeau de l'overlay dans le
ScrollView (le défilement interceptait le glisser). Corrections :
passes OCR en cascade jusqu'à lire le mode (plein écran, bandeau
x3, bandeau texte blanc seuillé, bandeau brut PSM 6, haut large
PSM 12), phrase cherchée par mots sur la même ligne, diagnostic
visible en échec (texte lu + passes), portraits en meilleur crop
grille calibrée sur ses captures (Carl 0,78, Bull 0,54, Damian
0,65, Nita 0,70, bans Surge/Rosa/Edgar/Shade 0,47 à 0,67),
occupation des slots contre les faux picks de slots vides,
seuils pick 0,42/marge 0,055 et ban 0,40/marge 0,04, bans
dupliqués entre camps acceptés, pack portraits téléchargé auto
si absent. Sièges lus sur les badges 1..6, YOUR PICK TURN lu,
siège de Tristan = ligne alliée vide à son tour (4 sur sa
capture, pré-pick siège 5 déjà locké), first pick par le siège 1.
État réduit : bandeau fixe hors défilement, seul le contenu
défile, réduit = fine bande sans scroll, glisser avec seuil et
bornes écran, position mémorisée. Test tests/V35Test.java vert.
Non testé sur son Redmi.

V34 : icône de l'appli (demande Tristan 28 déc. 2026 : « Rends
l'icône de l'App plus sympa »). Il n'y en avait aucune, c'était celle
par défaut d'Android. Icône adaptative vectorielle : fond marine en
léger dégradé, deux cartes de draft inclinées (bleu allié, vert)
derrière l'étoile jaune de l'appli, formes plates, aucun asset du
jeu, lisible en petite taille. Aperçu icone-v34-apercu.jpg composé
(formes rond, squircle et petites tailles), pas une capture.
Non testé sur son Redmi.

V33 : design simplifié (retours Tristan 28 déc. 2026 : « Pas fou »,
« Tu essaie de faire trop »). Moins d'effets, moins de couleurs,
hiérarchie claire, beaucoup d'espace : fond marine, cartes plates à
bord fin, boutons plats avec fine tranche, texte courant non gras et
atténué, titres de section petits avec barre d'accent. Style Brawl
Stars en touches légères : étoile jaune, bleu et vert des actions.
Arrêt de l'overlay en bouton discret, pool en cellules plates avec
badge atténué. Toutes les fonctions gardées. Aperçu
appli-v33-apercu.jpg composé, pas une capture. Non testé sur son Redmi.

V28 : build en chiffres et alignement (retours Tristan 28 déc. 2026 :
« Pour la suggestion de build pas besoin de dire le nom des gadget et
star power, dis simplement le premier ou le deuxième pour chacun »,
« Écrits le en chiffres dans l'overlay », « Sur la photo, le dernier
texte de l'overlay semble un peu trop bas par rapport au cadre »).
La carte Build affiche « Gadget 1/2 • Star power 1/2 », variante agro
comprise (« le gadget 1 si... »), plus aucun nom. Ordre 1/2 vérifié
sur la liste publiée des kits, Rey et Ruby compris, pour les 76
builds. Dernier texte des cartes calé en haut du cadre, sans le
padding de police par défaut, marge basse du panneau relevée.
Test tests/V28Test.java vert. Non testé sur son Redmi.

V27 : panneau réduit (retour Tristan 28 déc. 2026 : « c'est par dessus
brawlers, je ne pourrai plus pick, il faut que ça soit moins large,
toujours reduisable et je ne veut pas le texte en haut qui dit draft
ranked, ensuite en général c'est trop grand »). Panneau paysage
30 % de large et 72 % de haut au lieu de 54/84, titre retiré, bandeau
fin toujours visible avec bouton Réduire/Agrandir : réduit, il devient
une fine bande avec le premier pick et libère la grille pour picker.
Cartes, boutons et libellés resserrés, boutons scan côte à côte et
masqués après lecture. Build et plan de jeu en cartes compactes juste
sous le premier pick : gadget, star power, gears conseillés selon map,
classe et ennemis (nouveau Loadouts.gearsAdvice), hypercharge, puis
comment jouer la partie. Aperçu overlay-v27-apercu.jpg composé sur sa
capture. Non testé sur son Redmi.

V26 : version affichée corrigée (retour Tristan 28 déc. 2026 :
« j'ouvre l'App et ça dit que c'est toujours la version V20 et qu'il
y a une maj disponible »). Diagnostic : l'installation par-dessus
remplaçait bien l'appli (même package fr.tristan.brawldraft, même
signature, versionCode APK 21 à 25 croissants, vérifiés par aapt2 et
apksigner), mais Updater gardait des constantes APP_VERSION_CODE=20 /
APP_VERSION_NAME="20.0" figées depuis la v20 : affichage et
comparaison de mise à jour utilisaient toujours 20, donc maj
éternellement « disponible ». Corrigé : version lue depuis le package
installé via PackageManager, plus aucune constante à oublier. Données
conservées, installation par-dessus comme d'habitude, sans désinstaller.

V25 : overlay refait dans le style Brawl Stars (demande Tristan
28 déc. 2026 : « Je veux un overlay propre et beau dans le style
brawlstar qui épouse bien l'interface de draft ranked »). Panneau
ancré bas-droite en paysage (54 % de large, 84 % de haut) au lieu du
plein écran centré : picks alliés/ennemis à gauche, timer et bandeau
mode/map en haut restent visibles, seule la partie basse de la grille
est couverte, bandeau déplaçable au doigt. Style inspiré du jeu sans
ses assets : bleu allié, rouge ennemi, jaune étoile, cyan des
bandeaux, contours noirs épais, boutons chunky avec tranche sombre,
titres gras condensés majuscules avec ombre. Recommandations en
cartes : premier pick en grande carte dorée, alternatives bleues,
bans rouges ; phase de ban = bans d'abord, draft commencée = ton
pick d'abord. Bulle jaune ★ DRAFT. Maquette de rendu composée sur
sa capture de draft Bounty Hideout. Non testé sur son Redmi.

V24 : gears affichés (retours Tristan 28 déc. 2026 : « Il manque
aussi les gear dans les infos de mes brawlers », « A moins que ce ne
soit pas affiché »). Diagnostic : l'import par tag récupérait bien le
compte de gears et le moteur le comptait, mais le badge « G n/2 »
était en fin de texte long sur les boutons du pool, tronqué à
l'écran, et les noms des gears n'étaient pas gardés. Corrigé : noms
des gears récupérés par l'API et mémorisés, badge « ⚙n/2 » tôt dans
le badge, boutons du pool sur deux lignes (nom puis infos), noms
visibles en appui long avec les gadgets, journal d'import avec les
noms. Au passage : scan détail, le mot gadget remplit les gadgets
(il remplissait les gears), le mot gear remplit les gears ; moteur,
pénalité si aucun gadget. Test tests/V24Test.java vert.

V23 : 1000 essais sur deepdraft pour de vrai (correction Tristan
28 déc. 2026 : « Quand je t'ai dit de faire 1000 essais c'était sur
deepdraft »). Exploration : pas de page puzzle sur deepdraft.fr, mais
son moteur Deep Draft v2.1.2 (profil fit) tourne dans le navigateur
depuis des fichiers publics (engine.worker.js + statistiques par map
per_map_draft_analytics.json, map_gamemodes.json, brawler_boosts.json).
Téléchargés une fois, exécutés en local sous Node, jamais commités ni
redistribués. Protocole : mêmes 1000 positions que Train1000 (800
picks + 200 bans, 24 maps, sièges variés, pool restreint 40 %), notre
top 1 jugé par deepdraft : regret en points de victoire estimés entre
la suite optimale après notre pick et après son meilleur pick.
Avant correction : pick identique au sien 254/800, son meilleur dans
notre top 3 441/800, regret moyen 5,35 points, médian 2,88.
Diagnostic : meta datée, Rico/Surge/Piper/Chester/Brock/Amber/Mandy
sous-évalués, El Primo/Bo/Mr. P/Edgar sur-évalués.
Corrections : scores meta, tops par mode et tops par map recalibrés
sur la force de base deepdraft par map (winrate x userate^0,85,
agrégée), poids du top map relevé dans Engine.
Après correction, mêmes positions : pick identique 399/800, son
meilleur dans notre top 3 629/800, regret moyen 2,78, médian 0.
Validation sur 1000 positions fraîches jamais utilisées pour corriger :
418/800 identiques, 643/800 top 3, regret moyen 2,71.
Bans : identique 14/200 puis 22/200 en frais, regret moyen environ
1 point ; le modèle de ban deepdraft est séquentiel (bleu x3 puis
rouge x3) alors que le jeu ban en aveugle simultané, comparaison
indicative seulement. Limites : positions générées plausibles, pas de
vraies drafts ; deepdraft juge avec sa propre évaluation apprise sur
des parties ranked, ce n'est pas une vérité terrain indépendante ;
siège 6 sans regret calculable (pas de suite), compté en identité
seulement. Harnais : tests/DeepDraft1000.java exporte les positions ;
le juge deepdraft reste local, hors dépôt. À chaque mise à jour du
jeu : retélécharger ses fichiers publics et rejouer le protocole.

V20 : import par tag + entraînement intensif deepdraft (retours Tristan
27 décembre 2026 : « Sinon tu ne peux pas récupérer les données de mes
brawlers avec mon # ? », « Entraîne toi énormément sur deepdraft ça a
l'air très bien », compte rendu d'entraînement demandé).
Import : API officielle Brawl Stars, GET /v1/players/{tag}, via le proxy
public RoyaleAPI (bsproxy.royaleapi.dev, IP 45.79.218.79 à mettre en
liste blanche à la création de la clé sur developer.brawlstars.com).
Aucune clé secrète dans l'APK ni dans le dépôt : Tristan saisit son tag
et sa propre clé dans l'appli, stockés sur son téléphone seul.
L'API donne niveau, gadgets, star powers et gears de chaque brawler
débloqué ; elle n'expose ni hypercharge ni buffies (vérifié le
27 décembre 2026), donc fusion incrémentale sans dégrader les infos
scan/manuelles, pool complété avec les niveau 11 importés.
Deepdraft : ses positions sont en JavaScript, non lisibles en texte ;
principes statistiques intégrés au moteur : évaluation de position
entière (meta, counters par paires, triangle, lanes, combos, manques)
et lookahead sur la suite du snake (réponse ennemie la plus
punissante, puis notre meilleure réponse). Bonus combo allié renforcé
(Gray + Doug de nouveau dans le top 3, Gene + Kit en premier choix).
Mesure simulation (240 positions seedées, 24 maps) : pick du moteur
meilleur que le pick meta pur sur la valeur de position dans 110 cas,
égal 92, pire 38. Quiz : voir compte rendu dans le channel.
Non testé sur son Redmi : import réel avec sa clé à valider.

V18 : lecture de draft calibrée sur capture réelle (draft Bounty Hideout
de Tristan, 27 décembre 2026) et interfaces cherchées sur internet
(phase de ban simultanée aveugle, même disposition ; écran de détail :
slots étiquetés GADGET/GEAR/STAR POWER/GEAR/HYPERCHARGE à droite).
Vraie disposition : mode/map dans le bandeau haut centre, alliés en
lignes à gauche, ennemis en bas à gauche, grille de sélection en
portraits sans noms à droite, bans en pins barrés. Zones OCR et slots
portraits recalibrés sur ces positions, passe zoomée sur le bandeau
mode/map, la grille ne peut plus inventer de pick (MAX lu comme Max).
Simulation du matching portraits sur sa capture avec les templates
Brawlify : corrélation couleur faible en général, match sûr à 0,58
(Vince), slots vides sous 0,46, pins de ban sous 0,37. Seuil abaissé de
0,72 (jamais atteint) à 0,50 avec marge 0,08 : seuls les picks certains
sont remplis, le reste se corrige en appuyant sur les pastilles. Honnête :
picks et bans en portraits restent la partie faible, à améliorer avec
ses retours de vraie draft.

V17 : scan de collection calibré sur capture réelle (retour Tristan
27 décembre 2026 : « Ça n'arrive pas a détecter les brawlers quand je
suis dans brawler in-game, sans avoir lancé de partie de ranked »,
capture de l'écran collection trié par classe, section TANKS fournie).
Diagnostic : les noms sont grands et nets sur la capture, zéro
détection venait donc de l'OCR plein écran sur grille colorée et/ou de
la capture, pas de l'écran. Corrections : OCR collection en tuiles 3x2
agrandies x2 avec recouvrement, passes binarisées et PSM 12 en secours
si moins de 3 brawlers reconnus, diagnostic visible par passe, texte lu
et presque-reconnus affichés, miniature de ce qui a été capturé montrée
dans le panneau en cas d'échec. Deux bugs trouvés par le calibrage :
le badge niveau rose est en haut à droite de la carte, très au-dessus
du nom, hors de l'ancienne fenêtre d'association ; et norm() convertissait
« 11 » en « ll », le niveau 11 n'était jamais associé. Association du
niveau recalibrée sur la capture (position attendue du badge, écarte rang
et compteur de buffies), tolérance de correspondance relevée avec marge
meilleur/deuxième, paire de mots réservée aux noms en deux mots.
Test `tests/V17Test.java` sur les coordonnées de la capture : 12/12
brawlers reconnus avec les bons niveaux. La bulle visible à droite sur
sa capture système ne masque rien dans la capture de l'appli : le
panneau se ferme et la bulle est retirée avant la prise. Reste à valider
sur son Redmi, miniature et diagnostic diront ce qui bloque si ça rate
encore.

V16 : mode accessibilité optionnel (Tristan a dit oui le 27 décembre 2026,
après « Quand je veux scanner mes brawlers ça demande l'autorisation de
regarder l'écran a chaque fois, comment je l'autorise une fois pour
toute »). Android redemande le consentement MediaProjection à chaque
session, impossible à autoriser une fois pour toutes en capture
classique. Nouveau service d'accessibilité (`A11yService`, config
`res/xml/accessibility_service_config.xml`, `canTakeScreenshot=true`,
`canRetrieveWindowContent=false`) : une fois activé dans les réglages
Android, « Lire l'écran », le scan de collection et le scan de détail
prennent leur capture via `takeScreenshot()` (Android 11+) sans demande
système, un réessai auto si Android limite le rythme (~1 capture/s).
Capture uniquement sur appui de Tristan, OCR local inchangé, rien envoyé.
Guide d'activation dans l'appli (section « Lecture sans redemander
l'autorisation ») avec explication honnête de l'accès accordé et étapes
Redmi, y compris « Autoriser les paramètres restreints » si l'activation
est grisée (appli installée hors Play Store). Si le service n'est pas
activé : capture classique MediaProjection en secours, comme avant.
Non testé sur son Redmi : activation HyperOS et capture accessibilité
à valider en vrai.

V15 : combos de brawlers (Gray + Doug, Gene + Kit et 27 autres),
matchups 1v1 par lane, ordre de pick, bans selon son pool, plan de jeu
court, hypercharges décisives par mode ; quiz refaits en priorisant les
joueurs de teams pro.

V14 : lanes (retour Tristan 27 décembre 2026 : « la plupart du temps
chaque map a trois lane, et souvent il faut un certain type de brawler
au mid et d'autres en side, chercher sur yt »). Profils mid/sides pour
les 24 maps ranked dans Data.LANES (picks nommés par lane + libellés),
moteur : alliés assignés à leur lane naturelle, bonus au pick qui
remplit la lane libre, pénalité si lane déjà prise, note de draft
signalant mid ou sides manquants, plan de lanes affiché dans le
panneau, suggestions teammates construites lane par lane. Sources :
guides lane par map Draft Lookout 20-27 déc. 2026
(draftlookout.com/maps/...), théorie 3 lanes AlexaPlaysGames
« How to Draft » (YouTube : mid = control/sniper/support, sides =
aggro et anti-aggro), BobbyBS. Validation tests : 24/24 maps,
Undermine side pris -> mid Janet/Mr. P/Bo, Sneaky mid pris -> El Primo,
Shooting Star mid pris -> Mr. P. Correction vérification de maj
(retour Tristan : « Dans l'appli v11 ça me dit que c'est a jour alors
que la v13 est sortie ») : cause, un échec de vérification du manifest
s'affichait « À jour » et les données étaient vérifiées avant le
manifest avec retries longs. Corrigé : manifest en premier, en-têtes
no-cache, version distante affichée, échec = « non vérifiée » avec
bouton Revérifier, jamais « à jour » sans manifest lu.

V13 : scan de l'écran de détail d'un brawler (retour Tristan : « l'écran du jeu des brawlers affiche bien si j'ai les gadjet star power et hyper mais on ne peut pas voir lesquels »). Bouton « Scanner ce brawler » dans le panneau : sur l'écran de détail, lit le nom et la possession gadget/star/hyper affichée en texte, retient sans dégrader, retour visible du texte lu. Quels objets précisément : correction manuelle par appui long dans l'appli, retenue aussi, pas besoin de tout refaire.

V12 : tout appliquer (retours Tristan 27 décembre 2026 : « Ajoute les
avec leurs kit », « Essais de tout appliquer », alourdissement raisonnable
accepté, instructions du haut retirées, scan collection qui ne détectait
rien). Roster complet : les 23 brawlers manquants ajoutés (Bonnie, Carl,
Charlie, Cosmo, Eve, Finx, Gigi, Glowy, Gray, Jae-yong, Lola, Meeple,
Meg, Mina, Najia, Nani, Rey, Ruby, Ruffs, Sam, Starr Nova, Tara, Thunder
Frogs), kits vérifiés sur le wiki, classe Bobby, spécificités et loadouts
comme les autres, meta BrawlLab ranked 27 déc. 2026 (Rey/Ruby sans
données ranked fiables, score provisoire prudent ; Wendy tier D ranked).
Meta par map : tops des 24 maps ranked (TrophyCoach par map 19 nov.-16
déc. + StarrStats 26 déc. + Draft Lookout 20-27 déc.), mécanisme de maj
régulière = data.json distant sur GitHub, régénéré et republié à chaque
patch/saison sans réinstallation ; source JSON publique repérée pour
automatiser plus tard : BRAWL LAB (brawl-lab.sozai-hub.com, JSON publics,
recalcul 2x/jour, fenêtre 60 jours). Apprentissage historique : picks et
V/D par map/mode influencent les recommandations, lissage bayésien,
minimum 3 parties effectives, bonus plafonné ±8. Quiz : 3 quiz AshBS
19-20 déc. ajoutés aux tests, corrections de logique (space maker vs tank,
couverture thrower last pick en Heist siège 5, équipe sans DPS, pression
tank Brawl Ball) ; résultat 5/8 cas quiz dans le top 3, ratés assumés
(Belle's Rock, Sneaky Fields AshBS ancien, Open Business : Colt attendu
hors top 3). Lecture des portraits : pack de templates téléchargé
séparément à la première utilisation depuis le CDN Brawlify (bouton dans
l'appli, hors APK de base), descripteurs couleur 32x32, deux jeux
(portraits picks, pins bans), corrélation normalisée, seuil strict +
marge, complète l'OCR sans le remplacer ; positions de slots estimées,
non calibrées sur capture réelle, à ajuster avec les retours de Tristan.
Scan collection corrigé : seuil de correspondance abaissé avec meilleur
match par mot, OCR deux passes (normale + agrandie x2), retour visible
(texte lu, nombre détecté, cause probable si zéro). Bloc d'instructions
retiré du haut de l'écran principal. APK v12 : environ 3,4 Mo, pack
portraits séparé de quelques Mo au premier téléchargement.

V11 : scan de collection incrémental et mémorisé (retour Tristan
27 décembre 2026 : « a chaque fois tu retiens ce que tu as vu les fois
précédentes pour ne pas avoir a tout remontrer et tu update les infos si
tu vois des changements, notamment si j'ai maxé un nouveau brawler ou si
g un nouveau buffies ou star power »). La fusion ne dégrade jamais une
info connue (un niveau lu plus bas que le niveau mémorisé est ignoré,
erreur OCR probable), chaque changement réel est affiché après le scan
et journalisé dans l'appli (section « Collection mémorisée » : connus,
niveau 11, dernier scan, derniers changements). Star powers ajoutés aux
infos par brawler (appui long, badge ★, pénalité moteur si aucun).
Correction Berry : l'alias OCR « barry » pointait vers Wendy depuis la
v8, il pointe vers Berry (thrower) ; Wendy (support) est un brawler
distinct, présent séparément. Un ancien « Barry » stocké dans le pool ou
la collection est migré en Berry. Noms vérifiés caractère par caractère
contre la liste publiée du wiki Brawl Stars (Category:Brawlers, 111
brawlers, consultée le 27 décembre 2026) : les 88 noms du roster couvert
correspondent exactement, aucun nom inventé ; 23 brawlers officiels hors
roster couvert ne sont pas dans l'appli (Bonnie, Carl, Charlie, Cosmo,
Eve, Finx, Gigi, Glowy, Gray, Jae-yong, Lola, Meeple, Meg, Mina, Najia,
Nani, Rey, Ruby, Ruffs, Sam, Starr Nova, Tara, Thunder Frogs).

Overlay Android flottant pour la draft Ranked Brawl Stars. V7 : téléchargement
de mise à jour robuste réseau faible (retour Tristan 27 décembre 2026 :
« Le téléchargement a partir de l'overlay a l'air de vraiment galérer, je
suis dans sla version 4 », puis « Le fichier est devenu tres lourd »).
Progression affichée (barre + pourcentage + étape) dans l'appli, nouveaux
essais automatiques par morceau avec attente croissante, reprise : morceaux
déjà téléchargés et vérifiés (SHA-256 par morceau dans le manifest)
conservés sur le téléphone, jamais de recommencer à zéro, timeouts longs,
erreur claire avec cause probable et bouton « Réessayer ». Morceaux réduits
à 350 Ko base64. APK allégé de 4 985 716 à 3 375 988 octets : retrait du
dictionnaire anglais du modèle OCR (lstm-word-dawg, composant optionnel,
3,7 Mo ; modèle eng fast sans dictionnaire = 418 Ko, voir
`remote/strip_tessdata.py`, modèle complet gardé dans
`toolchain/eng-full.traineddata`), compression zip maximale. Déjà en place
avant : libs natives arm64 uniquement et strippées, une seule langue OCR
(anglais fast). Pas de téléchargement du modèle à la première utilisation :
le gain serait nul au total et ajouterait un échec possible en mauvaise
connexion, tout reste embarqué mais léger. Compromis OCR : sans
dictionnaire, la lecture de noms propres (brawlers) ne devrait pas souffrir,
le matcher flou corrige ; à valider en vraie draft sur le Redmi, retour
arrière possible en remettant le modèle complet. V6 : overlay =
draft uniquement (retours de Tristan, 27 décembre 2026 : « Pourquoi il est
dans l'overlay le bouton » pour « Mettre à jour », et « Il faut que dans
l'overlay il n'y ait vraiment que ce qui me permet de draft, le reste ça
peut être directement dans l'appli, notamment le choix du pool de
brawleurs »). Le panneau ne contient que : lire l'écran, pastilles de
correction, bans conseillés, top 3, suggestions teammates, loadout, note
de draft, alerte counter, verdict Victoire/Défaite, nouvelle draft, et au
plus une ligne discrète si une maj existe. Tout le reste est dans l'appli
(écran principal) : choix du pool (grille visuelle, `PoolUi.java`),
historique, mise à jour (version actuelle, vérification automatique à
l'ouverture, gros bouton seulement si une nouvelle version existe, sinon
« À jour »), version des données. V5 : interface lecture d'écran
uniquement (« je veux exclusivement l'option lire le contenu a l'ecran »). Aucun sélecteur manuel
dans l'interface principale : le panneau s'ouvre sur « Lire l'écran », la
lecture détecte mode, map, bans, picks et siège, puis les recommandations
s'affichent. Un élément lu faux se corrige en appuyant dessus (petit choix de
remplacement). Échec de lecture = cause précise + « Réessayer », jamais de
retour au manuel. Capture standard MediaProjection + OCR Tesseract embarqué.
Aucune lecture mémoire du jeu, aucune injection. Données meta et mises à
jour de l'appli hébergées sur GitHub (voir « Hébergement et mises à jour »),
plus besoin de réinstaller pour une maj de meta ni de code.

## Nom de fichier des livraisons (Tristan, 27 décembre 2026)

« Tu peux les nommer différents a chaque fois pour pas que je me trompé,
genre tu mets un numéro a la fin du fichier » : chaque livraison = nouveau
numéro dans le nom de fichier (`BrawlDraftOverlay-v3.apk`, puis v4, v5...),
jamais le même nom pour deux versions. Le numéro du fichier, le version-code
et le version-name de l'APK avancent ensemble.

## Règle permanente (Tristan, 27 décembre 2026)

« A chaque mise a jour il faudra que tu réétudié la meta et mette a jour ta
réflexion de draft » : à chaque mise à jour Brawl Stars (balance, nouveau
brawler, nouvelle saison ranked), réétudier la meta, mettre à jour la
réflexion de draft et les données (`Data.java`, `Loadouts.java`), régénérer
`remote/data.json` et le publier sur GitHub (maj de données, aucune
réinstallation pour Tristan). Nouvel APK seulement si le code change.

## Installation (Redmi Note 12 Pro+ 5G)

1. Ouvre `BrawlDraftOverlay-v7.apk` (ou, depuis la v5, bouton « Mettre à jour » dans l'appli ; en v5 le bouton était encore dans le panneau), autorise l'installation depuis cette source si Android le demande.
2. Ouvre l'appli, appuie sur « Autoriser l'affichage par-dessus », active l'autorisation.
3. Appuie sur « Démarrer l'overlay », ouvre Brawl Stars. La bulle « Draft » se déplace au doigt, un appui ouvre le panneau.
4. Lecture d'écran : appuie sur le gros bouton « 📷 Lire l'écran ». La première fois, Android demande l'autorisation de capture (une fois par session d'overlay) : accepte (« Commencer maintenant »), la lecture se lance toute seule juste après, pas de deuxième appui. Ensuite chaque appui sur « Lire l'écran » relit la draft en cours. Si la capture est refusée ou si rien n'est détecté, le panneau dit pourquoi et quoi faire.
5. Coche ton pool niveau 11 dans l'appli (section « Mon pool maxés » de l'écran principal) : grille visuelle cherchable, un appui coche/décoche (vert + ✓ = maxé), compteur visible, tout cocher / tout décocher, tri par classe Bobby ou A → Z. Tes picks conseillés ne seront que des brawlers maxés (filtre strict). L'historique des drafts est aussi dans l'appli, sous le pool.
6. Si la bulle disparaît (MIUI/HyperOS) : batterie de l'appli sur « Sans restriction » et démarrage automatique autorisé.

## Utilisation

« Lire l'écran » détecte mode, map, bans, alliés, ennemis et siège
(inféré du nombre de picks lockés, snake 1-2-2-1) ; le statut sous le
bouton dit ce qui a été lu ou pourquoi ça a échoué. Les éléments lus
s'affichent en pastilles : appuyer sur un élément faux ouvre un petit choix de
remplacement (mode, map, siège/first pick, ou brawler de remplacement /
retrait). Aucun formulaire, aucune grille de saisie générale, aucun accès
pool/historique/maj dans le panneau (v6) : tout ça est dans l'appli.
Affichés dans l'ordre, sans ralentir la lecture : bans conseillés selon
l'ordre de pick (avec ban à suggérer), ton top 3 parmi tes maxés uniquement,
gadget/star power/hypercharge à équiper pour le top pick, alerte si un ennemi
counter ton pick envisagé (avec plan B), note de la draft (avantage + manques
de ton équipe), picks à suggérer à tes teammates par siège restant. Après la
partie : Victoire/Défaite en un appui, verdict sur la draft et historique local
(stats V/D par pick et par mode, rien ne sort du téléphone). Reset en un appui.

## Lecture d'écran : ce qui est détecté, limites honnêtes

OCR Tesseract (anglais, embarqué) sur la capture, correspondance floue au
roster (ex. « C0lette » → Colette ; noms courts en exact seulement, Rico ≠
Mico). Zones supposées de l'écran de draft : mode/map en haut, bans en haut
dans les coins, alliés colonne gauche, ennemis colonne droite, centre ignoré
(grille de sélection). Fiable si les noms sont affichés en texte net dans ces
zones ; approximatif si la mise en page diffère, si les noms sont petits/
stylisés, ou en phase de ban où la grille couvre l'écran. Pas de reconnaissance
des portraits. V5 : noms de mode cherchés en anglais et en français
(Braquage, Zone réservée, Chasse aux étoiles, Hors-jeu, Razzia de gemmes),
mode déduit d'une map reconnue si le nom du mode n'est pas lu, siège et
first pick inférés des picks lockés (ambigu à 1-1 et 2-2 : valeur gardée,
corrigeable en appuyant sur la pastille siège). C'est une détection assistée :
les pastilles disent ce qui a été lu, correction en appuyant sur l'élément.
Non testé sur le Redmi de Tristan : précision réelle à valider en vraie
draft, zones à ajuster ensuite si besoin.

## Logique de draft : BobbyBS (stable)

Manière de penser = les deux guides BobbyBS « The Best Draft Guide EVER »
(parties 1 et 2) : 7 classes (throwers, space makers, anti-tanks, control,
snipers, tanks, support), triangle control > anti-tank, tank > control,
anti-tank > tank/agro. Modes agressifs (Brawl Ball, Hot Zone, Gem Grab) :
first pick = meilleur anti-tank, picks 2-3 anti-tank/agro, late space maker
ou tank si pas de réponse, last pick exploite le manque ennemi (thrower si
personne peut l'atteindre). Heist : anti-tanks + dégâts au coffre. Bounty /
Knockout : first pick solide qui survit à l'agro, Hypercharges valorisées en
Knockout. Throwers gardés en last pick sauf protection d'équipe. Bans : ennemi
first pick = les 3 plus forts de la map ; nous first pick = fort pick 2-3
ennemi ou fort last pick dur à counter, sans bannir notre first pick.
Sources : https://www.youtubesummary.com/summary/Vn13u4Uggqc et
https://www.youtubesummary.com/summary/XHp3r_D9rAA

## Spécificités par brawler (traits)

Au-delà des exemples cités par Tristan, chaque brawler du roster couvert a ses
traits draft dans `Data.java` : longue portée, anti-assassin, burst corps à
corps, spawn d'entités (fort contre single shooters), tir traversant,
passage au-dessus des murs, marche sur l'eau, wall-break, stun/knockback/
silence, heal, bouclier, invisibilité, DPS anti-tank, dégâts au coffre,
contrôle de zone, anti-thrower, Hypercharge forte, single-shot (faible
contre les spawns), dash/mobilité. Le scoring utilise ces traits en
interaction (spawner vs single shooters, pierce vs spawns, anti-assassin vs
space makers, wall-jump sur map fermée, etc.) et les raisons affichées les
citent quand c'est le facteur décisif.

Couverture : 78 brawlers jouables/meta en ranked, traits renseignés pour
chacun. Les brawlers hors meta ou très récents non listés (ex. Rey, Ruby,
pas encore en ranked fin déc. 2026) ne sont pas couverts : couverture donc
partielle sur le roster total, complète sur le pool ranked utile.

## Meta datée : fin décembre 2026 (à mettre à jour)

Par-dessus la logique Bobby : tops par mode et scores meta croisant
Draft Lookout (20-27 déc. 2026, Chuck/Surge/Mr. P en tête), GamesNews
(best brawlers by mode, données BrawlLab/TrophyCoach), StarrStats et les
maps ranked de la saison (24 maps, 4 par mode, TrophyCoach). Les scores
meta sont des estimations éditoriales, pas des stats officielles Supercell.
À chaque patch d'équilibrage, mettre à jour `MODE_TOP` et les scores dans
`app/src/main/java/fr/tristan/brawldraft/Data.java`, régénérer
`remote/data.json` (`python3 remote/make_data.py <version> "<label>"`) et le
publier sur GitHub.

## Validation sur quiz d'autres créateurs

Moteur testé (`tests/EngineTest.java`) sur les quiz AshBS et BrawlPick, sans
changer la logique Bobby : 4 réponses attendues sur 5 dans le top 3 proposé
(BrawlPick Hard Rock Mine, Sneaky Fields, Belle's Rock ; AshBS Layer Cake).
Raté : AshBS Sneaky Fields (attendu Bull/Darryl/Moe, moteur propose
Lou/Surge/Chester, anti-tanks défendables mais pas la réponse du quiz).
Quiz bans Bobby : la logique est appliquée mais les noms proposés suivent la
meta fin déc. 2026, pas celle de sa vidéo (ex. Double Swoosh ennemi first :
Surge/Lou/Emz au lieu de Crow/Colette/Otis).

## Limites honnêtes

- Reconnaissance d'écran assistée, pas parfaite (voir ci-dessus) ; siège
  inféré, à corriger via sa pastille si l'inférence se trompe.
- Loadouts : builds classiques pour ~55 brawlers, noms à vérifier en jeu ;
  absent de la table = « donnée inconnue » affiché, pas inventé.
- Meta à mettre à jour à chaque patch, sinon les conseils vieillissent.
- APK signé avec une clé debug locale, installation manuelle (pas de Play Store).
  La maj depuis l'appli demande quand même la confirmation système Android.
- Hébergement GitHub : dépôt public, fichiers lisibles par quiconque a l'URL
  (meta/draft et appli uniquement, aucune donnée personnelle). L'APK y est
  découpé en morceaux base64 texte (limite du connecteur GitHub : UTF-8
  seulement), réassemblé et vérifié (taille + SHA-256) par l'appli avant
  installation.
- Compilé et vérifié (signature, permissions) sur la VM, pas encore testé sur
  le téléphone de Tristan : bulle, capture, OCR en vraie draft, panneau
  paysage et survie MIUI à valider en vrai.

## Hébergement et mises à jour (v4, GitHub)

Décision de Tristan (27 décembre 2026) : hébergement sur GitHub, compte
TheKyper, dépôt public `brawl-draft-overlay`. Rien sur son Drive.
URLs codées en dur dans l'appli (`RemoteData.java`) :

- Données : https://raw.githubusercontent.com/TheKyper/brawl-draft-overlay/main/data.json
- Manifest : https://raw.githubusercontent.com/TheKyper/brawl-draft-overlay/main/manifest.json
- APK : morceaux `apk-v<N>/part-XX.b64` listés dans le manifest.

Côté Tristan : rien à faire pour les maj de données (téléchargées à
l'ouverture de l'appli et du panneau, cache local, secours embarqué hors
ligne, version affichée dans l'appli). Pour une maj de code : ouvrir
l'appli, vérification automatique, gros bouton « Mettre à jour » si une
nouvelle version existe (sinon « À jour »), un appui, puis confirmer
l'installation dans la fenêtre Android (inévitable hors Play Store).
L'overlay signale au plus, en une ligne discrète, qu'une maj est dispo
dans l'appli.

Procédure maj données (Michel) : éditer `Data.java`/`Loadouts.java`,
`python3 remote/make_data.py <dataVersion> "<label>"`, publier
`remote/data.json` sur GitHub (même chemin `data.json`, ID/URL stables),
vérifier le téléchargement raw non authentifié. Aucune réinstallation.

Procédure maj code (Michel) : incrémenter version-code/name et le numéro
du fichier APK ensemble, `./build.sh`, `python3 remote/make_release.py
<N> <N.0>` (découpe base64 + `remote/manifest.json` avec taille et
SHA-256), publier `manifest.json` et `apk-v<N>/*.b64` sur GitHub, vérifier
les téléchargements raw non authentifiés (reassemblage = même SHA-256).

État au 27 décembre 2026 au soir : v7 publiée (téléchargement robuste +
APK allégé 3,38 Mo, 13 morceaux ; Tristan en v4 la reçoit directement via
le manifest, saut de version OK). Avant : v6 publiée (overlay draft uniquement,
pool/historique/maj dans l'appli ; commits 2253b262, efbc5218, 87f488b7,
0458e9c5 manifest en dernier ; manifest raw vérifié, APK reconstitué
depuis les morceaux = 4 981 620 octets, SHA-256 conforme b7b74338…).
Tristan la reçoit via « Mettre à jour » dans le panneau de la v5, puis les
maj suivantes se feront depuis l'appli. Avant : v5 publiée (interface
lecture d'écran uniquement, pool visuel ; commits 30548e64, 0367a2a8,
f9854777, 735647de ; SHA-256 e31b78e0…). Publication v4 initiale : faite. Tristan a créé le
dépôt public `brawl-draft-overlay` et l'a ajouté à la sélection de l'app
Muse ; Michel a publié `data.json`, `manifest.json` et
`apk-v4/part-00..09.b64` sur `main` (commits fde72b65, cdafefe3,
f6c8ab76). Téléchargements raw non authentifiés vérifiés : data et
manifest identiques aux fichiers locaux (SHA-256), APK reconstitué depuis
les 10 morceaux = 4 981 620 octets, SHA-256 conforme au manifest
(fbfcea3a…). Les maj de données et de code passent donc par GitHub selon
les procédures ci-dessus, sans réinstallation manuelle pour Tristan.
Note connecteur : un push groupé de ~6,6 Mo échoue en HTTP 413
(« request body too large ») ; publier en lots de ~2,8 Mo maximum
(4 morceaux base64 par push passent).

## v15 (27 décembre 2026) : combos et entraînement pro

Demande de Tristan : combos en priorité (Gray + Doug, Gene + Kit), matchups
1v1 par lane, ordre de pick et risque de counter, synergies, bans selon son
pool de maxés, plan de jeu court, hypercharges décisives par mode. Quiz
refaits en priorisant les créateurs légitimes en draft, puis précision :
« Priorise les jours qui sont dans des team pro et qui sont pro ingame » et
« Ne fais pas que en fonction de drage bobby et spenLC [...] Il y aurait
aussi sans et plein d'autres qui sont pro ». Critère d'entraînement retenu :
joueurs en team pro et pro en jeu (Drage, BobbyBS, SpenLC, Sans, Tensai,
Symantec, iKaoss, Guesti et autres pros/coachs reconnus), quiz anciens
pondérés par la meta actuelle, pas de correction de logique sur un quiz
dépassé sans le signaler. Aucun quiz public de Drage, Sans ou des pros
ci-dessus trouvé le 27 décembre 2026 : seuls les ban quiz BobbyBS Part 2 et
la cheat sheet SpenLC saison 57 ont servi de tests, plus les quiz AshBS
déjà présents à titre secondaire.


## v19 (27 décembre 2026) : scan collection, détail, entraînement quiz

Retours Tristan : instructions d'accessibilité retirées de l'appli (service
gardé), scan de collection incomplet (78/111 après scroll complet) et Bull
détecté comme Hank sur sa page de détail. Causes : les passes tuiles OCR ne
se lançaient que si moins de 3 brawlers reconnus, alors que le plein écran
seul en reconnaît ~7 sur ~12 visibles ; le scan détail prenait le premier
nom d'une HashMap. Corrections : tuiles tant que ~11 noms non atteints avec
arrêt anticipé, tuiles x1,5 au lieu de x2, noms courts tolérant 1 erreur,
meilleure occurrence gardée, retour des manquants par nom ; détail pondéré
par la taille du titre, rien enregistré si ambigu. Tests `tests/V19Test.java`.

Entraînement (demande Tristan : « Entraîne toi grâce aux deux ») :
deepdraft.fr (moteur statistique, puzzles et arena en JavaScript, positions
non lisibles en texte le 27 décembre, principes retenus : évaluation de
position par stats ranked récentes) et Draft Quiz AshBS Instagram/X
(19-20 décembre, plus Dueling Beetles 10 décembre). Mesure moteur : quiz
AshBS récents, réponse attendue dans le top 3 sur Easy Sneaky et Layer Cake,
ratés sur Hot Potato (Edgar attendu, moteur Nori/Chuck meta Heist actuelle)
et Open Business (Colt attendu, moteur Chuck/Surge meta Hot Zone actuelle) :
écarts assumés, meta fin décembre pondérée au-dessus de la réponse quiz.
Leçons intégrées sans surajustement : anticipation du last pick ennemi
(pression dur à counter, picks hard-counterables pénalisés), manque de DPS
d'équipe comblé par DPS wall-break, pression Brawl Ball map fermée.

V21/V22 : 1000 essais d'entraînement (demande Tristan 28 déc. 2026 :
« Continue a t'entraîner, tu fais 1000 essais et tu me dis combien sont
bons et tu corrige »). Protocole `tests/Train1000.java` : 800 picks +
200 bans stratifiés 6 modes x 4 maps, sièges et pools variés, oracle
indépendant à poids différents, pick bon = regret oracle <= 3.
Avant correction : 688/1000 bons. Corrections : lookahead renforcé
(1,15 -> 2,0, 16 candidats), anti-tank moins empilé, control contre
anti-tank relevé, principe Tristan « parfois certains picks off meta
sont meilleurs que la meta » : bonus counter proportionnel au nombre
d'ennemis counterés, compensant en partie un retard de meta, sans
règle rigide. Après : 696/1000 sur la graine d'entraînement, 716 et
712 sur deux graines fraîches. Limite : oracle maison, pas des
parties réelles ni deepdraft rejoué.

## v29 (28 décembre 2026) : premier pick dans le top 3 deepdraft

Exigence Tristan : « je veux que ton premier pick soit dans son top 3
dans 90% du temps ». Protocole : positions de pick générées (24 maps,
sièges variés, bans et picks plausibles, pool restreint 40 % du temps),
jugées par le vrai moteur deepdraft exécuté en local depuis ses
fichiers publics, jamais redistribués. Top 3 deepdraft = ses 3
meilleurs premiers coups parmi 20 lignes cherchées. Calibration par
descente de coordonnées sur 1600 positions, sélection sur 800 autres,
mesure finale sur 800 positions fraîches jamais utilisées pour corriger.
Avant : 81,1 % dans le top 3 sur les fraîches, premier choix identique
48,6 %. Après : 95,9 % dans le top 3 (767/800), premier choix
identique 62,8 % ; entraînement 96,1 %, sélection 95,0 %. Corrections :
poids meta, top mode et top map fortement relevés, ajustements par
classe (space, tank et support pénalisés, anti-tank et sniper relevés),
counters spécifiques réduits, lookahead maison désactivé car il
dégradait l'alignement. Bonus counter 2/3 et 3/3 renforcé à la nouvelle
échelle pour garder le principe Tristan. Limites : positions générées
plausibles, pas de vraies drafts ; deepdraft juge avec sa propre
évaluation, ce n'est pas une vérité terrain indépendante.

## v30 (28 décembre 2026) : bande réduite hors du bouton Play

Signalement Tristan : « Lorsqu'il est réduit l'overlay est en bas a
droite et m'empêche de cliquer sur play ». La bande réduite est
maintenant ancrée en haut-droite par défaut, déplaçable au doigt par
le bandeau, position mémorisée séparément de celle du panneau ouvert
(qui reste bas-droite, déplaçable et mémorisée aussi).

## v31 (28 décembre 2026) : modèle appris contre deepdraft, 80 %

Exigence Tristan : « Essaie de monter ça a 80% », premier pick
identique au meilleur deepdraft dans 80 % des cas, sans faire chuter
le top 3 sous 90 %. Avant (v29/v30) : 62,8 % identique et 95,9 %
dans le top 3 sur 800 positions fraîches ; 65,7 % et 95,6 % sur un
second jeu frais de 800 positions généré pour cette version.

Méthode : modèle appris entraîné contre le vrai moteur deepdraft
exécuté en local depuis ses fichiers publics, jamais redistribués
ni commités. 7200 positions générées pour l'entraînement (24 maps,
sièges, bans, picks et pools plausibles), cible = classement
deepdraft. Paramètres appris dans `Learned.java` : force de base par
map et par brawler, interactions candidat x classes ennemies et
alliées, candidat x siège, counters et combos. Le score appris
domine le score final (poids 160), la logique Bobby/meta départage
et garde les nuances pool/collection et le principe counter de
Tristan, non rigide comme il l'a précisé.

Après, positions fraîches jamais utilisées pour corriger : premier
jeu 85,0 % identique (680/800) et 99,1 % dans le top 3 ; second jeu
87,0 % identique (696/800) et 99,5 % dans le top 3. Objectif 80 %
dépassé, top 3 largement au-dessus de 90 %. Limites : positions
générées plausibles, pas de vraies drafts ; deepdraft juge avec sa
propre évaluation, l'alignement avec lui n'est pas une vérité
terrain. À chaque mise à jour du jeu, réentraîner contre deepdraft
avec la nouvelle meta, comme demandé par Tristan.

## v50 (28 décembre 2026) : accessibilité conservée après mise à jour

Signalement Tristan : « A chaque update l'accessibilité et les
paramètres restreints se desactivent ». Signature, package et nom du
service inchangés entre versions (vérifié) : la cause est la
provenance d'installation. L'auto-maj lançait un ACTION_VIEW sur le
fichier APK, voie sideload non fiable, Android réinitialisait alors
l'autorisation paramètres restreints et coupait le service
d'accessibilité. Correction : installation par session
PackageInstaller (voie des installeurs reconnus, provenance stable),
confirmation Android toujours demandée, InstallReceiver pour le
résultat, repli ACTION_VIEW seulement si la session échoue. Dans
l'appli : état accessibilité mémorisé, bouton direct vers la fiche
de l'appli (paramètres restreints, autostart, batterie HyperOS).
Limite : la première installation de la v50 par lien direct peut
encore couper l'accessibilité une dernière fois ; les maj suivantes
depuis l'appli doivent la conserver. Test `tests/V50Test.java`.

## v58 (28 décembre 2026) : portraits automatiques, plus de bouton

Question de Tristan : « Est ce que je dois tjrs download portraits
for reading pick and bans ou c'est inutile et tu l'enlève de
l'app ». Réponse : le pack sert, ce sont les templates qui
reconnaissent picks et bans, sans lui la lecture des portraits et
des pins de ban ne marche pas. Mais le bouton était en trop : le
téléchargement partait déjà tout seul au démarrage de l'overlay.
V58 retire le bouton de l'appli et rend le téléchargement
automatique partout où le pack peut manquer : ouverture de
l'appli, démarrage de l'overlay, et chaque lecture si le pack est
absent ou périmé, réessai au plus une fois par minute si la
connexion lâche (Portraits.ensureAsync). Rien à presser. Test
`tests/V58Test.java`.

## v62 (28 décembre 2026) : maj dans l'appli et accessibilité

Signalements Tristan : « L'update dans l'appli marche plus » et
« Les settings d'accessibilité ont le même pb que tt à l'heure et
se desactivent tt seul a chaque update ». Cause trouvée : depuis
la v59, le manifest publiait le SHA-256 des octets bruts de chaque
morceau APK au lieu du texte base64 attendu par l'appli, qui
rejetait donc chaque morceau comme corrompu après 10 essais.
Vérifié : v59, v60 et v61 à 0/84 morceaux valides pour l'ancien
updater, v58 et avant corrects. Chaque update passait alors par
le lien direct du chat, voie fichier qui réinitialise les
paramètres restreints et coupe l'accessibilité, d'où le second
signalement malgré le correctif v50. Corrections : manifest v62
régénéré par make_release (SHA texte, 84/84 vérifiés, APK
réassemblé identique), updater tolérant aux deux formes de SHA de
morceau, installation par session uniquement sans repli voie
fichier silencieux, installeur explicite et update ownership
demandée, état accessibilité mémorisé avant maj et signalé après
si le système l'a coupée. Limite honnête : Android interdit de
réactiver l'accessibilité ou les paramètres restreints par code ;
si le système les coupe encore, l'appli le dit tout de suite avec
la marche à suivre. Test `tests/V62Test.java`.
