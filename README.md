# footballGameMobile

Gioco di calcetto 3D per Android (nome provvisorio: **Calcetto Savana**), scritto in Java nativo con OpenGL ES (3.0 dove c'è, altrimenti 2.0), senza librerie esterne.
Nasce dal livello 48 (calcetto) di [platformGameMobile](https://github.com/valeriodipaolo/platformGameMobile).

## La partita

- Partite da 3 contro 3 a 8 contro 8 in un campo chiuso da sponde e rete (la palla non esce mai), nella savana col
  Kilimangiaro sullo sfondo.
- I robot (la tua squadra) contro una di otto squadre avversarie, in ordine di difficoltà, ognuna col suo carattere:
  1. **Babbuini** (babbuini oliva: muso lungo da cane, criniera, coda ad arco): disordinati, corrono tutti sul pallone e
     lasciano buchi dietro; i più facili da contrastare.
  2. **Iene** (iene maculate: spalle alte e groppa bassa, testa massiccia, macchie brune, criniera corta, coda col fiocco nero):
     branco ordinato che parte piano e più passa la partita più morde.
  3. **Tigri**: arancioni a strisce, letali da vicino; partono forte e alla lunga calano.
  4. **Ghepardi** (snelli, zampe lunghissime, macchie nere piene, le "lacrime" sul muso, coda ad anelli con la punta bianca):
     i più veloci, ma presto si stancano; poco ordinati.
  5. **Gorilla**: grossi, neri col dorso argentato; tiro potentissimo e duri da contrastare.
  6. **Rinoceronti** (rinoceronti bianchi: due corni, gobba sul collo, pieghe della pelle, fango secco sulle zampe): lenti a
     girarsi ma inamovibili, tiro a cannone, resistono ai contrasti meglio di tutti; diesel, crescono col tempo.
  7. **Cyborg**: pantere di metallo con le luci azzurre; organizzatissimi, precisi, mai stanchi.
  8. **Draghi**: squame verdi, spine, corna, ali e occhi di fuoco; i più forti, e si scaldano col tempo.
  Ogni squadra ha il suo profilo (`core3d/Foes.java`): velocità, precisione e potenza del tiro, precisione da vicino,
  frequenza dei tackle, resistenza ai contrasti, organizzazione (solo i disordinati, babbuini e rinoceronti, corrono in mandria sul pallone; le altre tengono
  le posizioni, marcano a zona chi è lontano dal pallone e passano in avanti; i compagni del robot guidato non vanno sul
  pallone se ci sta già andando lui), andamento dell'intensità nel corso della partita (a metà partita un messaggio avvisa:
  "I GHEPARDI SONO STANCHI!"), bravura del portiere; e il corpo: peso (chi spinge chi), agilità (quanto in fretta si gira)
  e ingombro misurato sul modello. Le taglie sono realistiche rispetto ai robot: il babbuino arriva al petto del robot, il
  rinoceronte (il più grosso, ma ridotto perché ci stia in campo) è alto 1,2 m al garrese e lungo 2,7 m, come una tigre. Si parte dai babbuini; battendo una squadra si sblocca la successiva
  su quel campo (chi aveva già battuto le squadre della vecchia scala le trova ancora aperte).
- Quattro campi, scelti con le schede in cima al menu iniziale (ognuno con le sue otto squadre da sbloccare, su due colonne):
  1. **Campo piccolo**, 3 contro 3: campo 16 x 25 m, porte da 3,6 m; portiere, centrale e punta (quando il centrale sale
     col pallone la punta rientra al suo posto).
  2. **Calcetto nella savana**, 5 contro 5: campo 20 x 32 m, porte da 3,6 m (il livello 48 di platformGameMobile).
  3. **Campo grande**, 5 contro 5: campo 28 x 44 m, porte da 5,2 m.
  4. **Campo a otto**, 8 contro 8: campo 32 x 52 m, porte da 6 m; portiere, tre dietro (due terzini e il centrale), tre a
     centrocampo (due ali e il mediano) e una punta. I terzini dei robot restano dietro, quelli avversari salgono a sostegno.
  Formazioni, camera e portieri si adattano a ogni campo.
- Comandi: joystick a sinistra; a destra tre tasti, che cambiano con la fase: sono quelli della difesa solo quando il
  pallone ce l'hanno gli avversari (col pallone libero restano quelli dell'attacco, e un tocco di PASSAGGIO o TIRO a un
  passo dal pallone lo prende al volo).
  - **In possesso palla**: PASSAGGIO (semiautomatico: al compagno verso cui spingi la levetta), TIRO (semiautomatico: tenendo
    premuto si carica, la levetta sceglie il palo; a metà barra, dopo mezzo secondo, la potenza piena di prima, 19-25 m/s;
    la barra si riempie alla stessa velocità fino in fondo, in un secondo, per un tiro fino a 33 m/s, un po' meno preciso;
    nel basket la barra resta quella corta del tempismo), DRIBBLING (giravolta che scarta i contrasti, poi 1,6 s di ripresa: la barra
    sul tasto mostra quando è di nuovo pronto). Col pallone in mano al portiere: PASSA e LANCIO lungo.
  - **In difesa**: TACKLE pulito (solo a un passo dal pallone; se riesce si riparte subito col pallone), SCIVOLATA (arriva più
    lontano; se va a vuoto si resta a terra un attimo, se riesce ci si rialza subito), CAMBIO del robot guidato.
- Anche i babbuini hanno il tempo di ripresa tra un dribbling e l'altro, e usano sia il tackle pulito sia la scivolata.
- Tiro spalle alla porta: chi tira (robot o animale) prima si gira col pallone verso la porta e poi calcia, e il tiro è più
  impreciso e un po' più debole quanto più ha dovuto girarsi.
- Tackle pulito: toglie il pallone solo se è alla portata del piede e il corpo di chi lo porta non ci sta in mezzo; da
  dietro (o col pallone troppo lontano) arriva addosso e basta: chi porta palla rallenta per un attimo ma la tiene.
  Contro le squadre che resistono ai contrasti (rinoceronti, gorilla, draghi) anche di fronte non sempre si ruba palla; il
  contrasto del robot guidato dal giocatore è più deciso (la resistenza conta poco più della metà), e quando è lui a portare
  palla la protegge come una belva media (un contrasto regolare su cinque non riesce).
  L'affondo mira dove sarà il pallone (non dove è ora) e lo segue mentre chi lo porta scarta: di fronte e in diagonale
  riesce fino a circa 2 m. Chi porta palla (gli animali, a calcio) non può girarsi di scatto: scansa, ma non sparisce.
- Scivolata: parte verso il punto in cui il pallone arriverà e nei primi tre decimi di secondo si corregge un poco; la gamba
  tesa spazza tutto il tratto dal bacino al piede, e la corsa è lunga circa 3,5 m. Ferma chi porta palla di fronte e di
  lato (salvo la resistenza della squadra), da dietro circa una volta su due; il computer la tenta da dietro meno spesso.
  Se riesce, il pallone resta al piede di chi l'ha fatta e schizza appena di lato (non verso chi l'ha perso), chi l'ha
  subita si rialza dopo e i suoi compagni vicini restano sorpresi un attimo: così il pallone resta quasi sempre a chi ha
  fatto la scivolata, e il giocatore continua a guidare lo stesso robot mentre si rialza. Dopo chi l'ha fatta resta a terra
  un attimo (0,6 s; quasi un secondo se va a vuoto). Animazione: il robot si lascia cadere sul fianco con la gamba tesa a raso sul pallone e
  la mano a terra; gli animali si allungano a pancia bassa sull'erba con le zampe davanti tese.
- Passaggi tesi (12,5-21 m/s) che il compagno stoppa anche se arrivano forte; il lancio lungo del portiere (tasto del tiro)
  è un campanile che cade poco prima della metà campo, perde la corsa al primo rimbalzo e arriva lento a metà campo (sul
  compagno più vicino, se c'è): non finisce mai nell'area avversaria. Il rinvio a un compagno non scavalca la metà campo.
- Tiri tesi: da lontano il colpo è più forte e la parabola non sale più di 0,9 m sopra il punto mirato (sempre sotto la
  traversa): se serve, il pallone tocca terra prima della porta e ci arriva basso.
- Aree di rigore rettangolari con l'area piccola e il dischetto, profonde 3,6 m nel calcetto (in proporzione negli altri
  campi): è lo spazio del portiere, che ci prende il pallone con le mani ed esce a prendere i palloni liberi se ci arriva
  prima degli avversari.
- Col pallone in mano al portiere il tempo si ferma. La sua squadra si apre per ripartire (i laterali larghi al limite
  dell'area, il centrale davanti, gli altri a centrocampo e la punta oltre la metà campo, ognuno a una distanza diversa);
  gli avversari si schierano al loro posto nella loro metà, con la punta a disturbare di lato.
- I corpi lunghi (tigri, ghepardi, draghi, rinoceronti) sono capsule orientate: si spingono di lato e di testa, il pallone
  si controlla solo con le zampe davanti e col muso, e nessuno esce dalle sponde con la groppa.
- In campo: in attacco il centrale (e fra i robot i laterali, o i terzini nel campo a otto) restano dietro al pallone a
  coprire il contropiede; gli altri si smarcano davanti a chi porta palla (le ali larghe, la punta in fondo, il mediano
  appena davanti), mai sulla sua stessa linea, e scattano più veloci di chi conduce. In difesa la punta non rincorre il
  pallone nella propria metà campo: resta avanti, pronta al contropiede (nel 3 contro 3 torna fino a poco dentro la
  propria metà). L'ultimo uomo, se nessun compagno chiude chi porta palla, gli va incontro; altrimenti tiene la linea a
  pochi metri da lui, tra lui e la porta. A basket si marca a uomo.
- Durata 2:30; in parità si va al golden gol (col passare del tempo i portieri si stancano). A fine partita: RIVINCITA (o, se hai
  vinto, SFIDA la squadra successiva) e MENU; il tasto indietro torna al menu.
- Traguardi salvati per ogni campo e ogni squadra: **gemma** (segnare tre gol) e **gettone d'oro** (gol con un tiro partito dalla propria metà campo).

## Hockey e basket

Nel menu, accanto ai quattro campi da calcio, le schede **HOCKEY** e **BASKET**: stesse otto squadre (con la loro scala
di difficoltà, sbloccate a parte per ogni sport), stessi comandi, stesse regole di possesso, passaggi e contrasti.

- **Hockey sul ghiaccio** (5 contro 5, pista 18 x 34 m all'aperto nella savana, porte rosse da 2,1 m): il ghiaccio è
  lucido, con le linee rosse e blu, i cerchi d'ingaggio e l'area azzurra del portiere. Sui pattini si va più forte ma si
  accelera, si frena e si curva più piano; il disco scivola lontano, rimbalza sulle sponde e resta sul ghiaccio (i
  passaggi sono rasoterra, i tiri si alzano poco). I robot hanno bastone e pattini; le belve spingono il disco con le
  zampe e col muso. In difesa i tasti sono BASTONE (il colpo che toglie il disco se è alla portata) e CARICA (la
  scivolata). Il lancio lungo del portiere manda il disco lungo il ghiaccio fino a metà pista.
- **Basket** (5 contro 5, campo 15 x 28 m in cemento, canestri a 3,05 m con tabellone, ferro e retina): i portieri vanno
  in panchina. Si palleggia (il pallone va su e giù dalla mano), si passa con un arco e si tira col tasto TIRO: lasciandolo
  al momento giusto (barra a tre quarti) il tiro è più preciso. Entra più spesso da vicino e da liberi, meno se si è
  marcati o girati; il pallone che sbaglia rimbalza sul ferro o sul tabellone, e i rimbalzi li prende più facilmente
  chi difende. Da fuori della linea da tre punti il canestro vale 3. In difesa: RUBA (riesce meno che a calcio: il
  pallone si protegge con la mano) e STOPPATA (un salto a braccia alte davanti al tiratore). Più passa il tempo
  dell'azione, più chi attacca si decide a tirare. Gemma: venti punti; gettone d'oro: un canestro da tre.

## Struttura

- `core3d/Soccer.java` — regole della partita, misure dei campi e intelligenza dei giocatori (Java puro, senza grafica).
- `core3d/Match.java` — menu, scelta del campo, traguardi, salvataggio, vittoria o sconfitta; passo fisso a 120 Hz.
- `core3d/SportModels.java` — modelli dell'hockey (ghiaccio, linee, disco, bastone, pattini) e del basket (campo, linee,
  canestro con tabellone e retina, pallone a spicchi).
- `core3d/SoccerScene.java` — camera e disegno: campo, sponde, porte, fari, acacie, giocatori animati, pallone che rotola.
  Portieri: attesa sulle punte, tuffo disteso all'altezza del pallone (braccia sopra la testa se è alto, schiaffo nella
  respinta), atterraggio sul fianco e rialzata; presa con le braccia che stringono il pallone al petto; rinvio.
  Tigri, cyborg e draghi restano sempre a quattro zampe: in porta aspettano acquattati, parano con un balzo felino
  verso il pallone e atterrano sulle zampe, bloccano il pallone sdraiati fra le zampe davanti, rinviano con una zampata;
  festeggiano con inchini di gioco e balzi. In porta stanno tutti a quattro zampe, anche babbuini e gorilla: acquattati, balzano sul tiro e bloccano il pallone tra le zampe anteriori.
  Andature dei quadrupedi secondo la velocità: passo (una zampa alla volta), trotto (in diagonale) e galoppo (con la
  sospensione e la schiena che si flette), con i passi calcolati sulla lunghezza delle zampe perché i piedi non scivolino;
  in curva il corpo si inclina e la coda resta indietro come una molla. Tiro e passaggio dei quadrupedi: zampata.
  Dopo un gol: i robot festeggiano ognuno a modo suo (salti, aeroplano, pugno al cielo, balletto) o si disperano (mani
  sulla testa, mani sulle ginocchia, testa bassa); il gorilla si batte il petto, gli altri animali giocano a quattro
  zampe; chi subisce si siede o si sdraia col muso sulle zampe.
  Il robot ha pose complete di braccia e gambe (calcio, tuffo, presa, festa).
- `core3d/SoccerFx.java` — effetti: la rete della porta che si gonfia e oscilla dove la colpisce il pallone; zolle d'erba
  e terra dalle scivolate, dai tiri forti e dai portieri che atterrano; coriandoli nei colori di chi ha segnato; scia dei
  tiri forti; scossa della camera al gol. Al gol la camera si avvicina alla porta e il primo istante va al rallentatore.
- `core3d/SoccerModels.java` — modelli: pallone, porte, reti, fari, acacia. `HeroModel.java` — il robot: casco di lamiera
  smaltata con le giunture fra i pannelli e le viti, visiera di vetro, veste di lino con le pieghe vere, cuoio a grana su zaino,
  cintura e stivali (impolverati di savana), arti di acciaio verniciato.
- `core3d/Foes.java` — le otto squadre avversarie (nomi, colori, carattere, corpo, ordine della scala); `core3d/Creatures.java` — i modelli di
  babbuino, iena, tigre, ghepardo, gorilla, rinoceronte, cyborg e drago: corpo modellato per anatomia (spina dorsale, muscoli, zampe, artigli, occhi lucidi), ognuno
  con il suo scheletro (spalle, anche, collo, coda) e proporzioni. Babbuini, iene, tigri, ghepardi e gorilla hanno la pelliccia a strati: il
  corpo ridisegnato fino a sei volte, gonfiato lungo la normale, con fili che si assottigliano salendo, pettinati verso la coda e
  le zampe, radici in ombra e punte schiarite (meno strati da lontano); le macchie di ghepardi e iene sono celle sparse sulla
  pelle; il rinoceronte ha la pelle nuda e opaca con le pieghe scavate e le rughe; cyborg e draghi hanno pannelli laccati e
  squame lucide; le zampe sono impolverate. Il rinoceronte porta il pallone col muso e tira con un colpo di testa e di corno.
- `core3d/FoeModels.java`, `MeshBuilder.java`, `Mesh.java`, `Mat4.java` — attrezzi di modellazione e matrici.
- `core3d/Hud.java` — menu dei campi e delle squadre, tabellone, joystick, tre tasti, schermata finale. `core/Controls.java` — posizione dei tasti.
- `GlRenderer.java` e `core3d/GlShaders.java` — la grafica: luce fisica in spazio lineare (sole di metà pomeriggio con ombre
  vere e lunghe, cielo e terra che illuminano, riflessi GGX con Fresnel e il cielo riflesso sulle superfici lucide, cromo dei
  cyborg), occlusione vicino al terreno e ombre di contatto sotto giocatori e pallone; prato con due letture della texture
  mescolate dal rumore (niente quadretti ripetuti), chiazze secche, usura davanti alle porte, strisce del taglio che cambiano
  con lo sguardo e fili fitti da vicino; linee dipinte sull'erba; savana con la foto dell'erba secca, a chiazze e senza
  ripetizioni visibili; tutto attorno il panorama fotografico vero (montagne, valle, cielo), che si riflette anche sulle
  superfici lucide, con il sole e la foschia del gioco allineati a quelli della foto; reti a maglie con la trasparenza (da lontano
  un velo, non righe spezzate); pelliccia a strati; vernice trasparente (smalto, vetro, pallone, occhi) con un secondo riflesso
  quasi a specchio. Antialiasing a 4 campioni con OpenGL ES 3 (anche sul fogliame e sul pelo), che si spegne da solo se il
  telefono scende sotto i 45 fotogrammi al secondo; se non basta, gli strati del pelo si dimezzano e poi spariscono; bagliore,
  tono filmico e correzione colore.
- `MatchView.java` (tocchi), `MainActivity.java`, `AndroidPainter.java`, `AndroidSave.java`.
- `app/src/main/res/drawable-nodpi` — texture e immagini dell'interfaccia (prese da platformGameMobile) e le foto del paesaggio.
- `tools/gen_icon.py` — icona dell'app; `tools/gen_buttons.py` — i tre tasti rotondi; `tools/gen_textures.py` — rumore, maglia di rete e ombra di contatto (`fx_*.png`).
- `tools/gen_photo.py` — panorama (`sky_pano.jpg`), cielo dei riflessi (`sky_env.jpg`) ed erba secca (`savanna_grass.jpg`) da
  materiale CC0 di [Poly Haven](https://polyhaven.com): l'HDRI
  [Drakensberg Solitary Mountain](https://polyhaven.com/a/drakensberg_solitary_mountain) (Dimitrios Savva, Jarod Guest) e la
  texture [Withered Grass](https://polyhaven.com/a/withered_grass). Si scaricano a parte (l'HDRI in 4K) e si passano al programma:
  `python3 tools/gen_photo.py drakensberg_solitary_mountain_4k.hdr withered_grass_diff_2k.jpg`.
- `tools/gen_materials.py` — materiali dei giocatori: i fili della pelliccia (`fx_strands.png`) e lo smalto graffiato del casco
  (`hero_metal.png`), procedurali; il lino della veste (`r3_cloth.png`) e il cuoio (`hero_leather.png`) dalle foto CC0 di Poly
  Haven [Rough Linen](https://polyhaven.com/a/rough_linen) e [Brown Leather](https://polyhaven.com/a/brown_leather):
  `python3 tools/gen_materials.py rough_linen_diff_1k.jpg brown_leather_albedo_1k.jpg`.

## Controlli al PC

- `tools/preview/check.sh` — controlli automatici sulla logica (partite intere col pilota automatico nei due campi e contro
  tutte le squadre, difficoltà crescente lungo la scala, sblocchi e vecchi salvataggi, tiri, giro prima del tiro spalle alla
  porta, contrasti alle spalle, resistenza ai contrasti, intensità che sale o cala, organizzazione,
  passaggi, portieri, tackle, raggio d'azione di tackle e scivolata su chi corre, squadre larghe o a mandria, tempo di
  ripresa del dribbling, disposizione in campo).
- `tools/glview/glview.sh` — anteprima fedele: registra le scene (menu, `menu4` a metà scala, partite nei quattro campi, le
  otto squadre `foe1`..`foe7`, primi piani: `close0`..`close7`, `near0`..`near7` più vicini, `fur0`..`fur7` a un metro dal
  pelo, `bot0` il robot di fronte, `side0`..`side7` ogni specie di fianco accanto a un robot, per le taglie; `sp<campo><squadra><fase>` una partita di
  hockey (campo 4) o basket (campo 5) contro una squadra, fase 0..2 nel tempo e 3 da vicino; `slide<squadra><fase>` la scivolata; `keep<campo>` dall'alto col pallone in mano al portiere dei robot, le
  squadre schierate; `bar` la barra del tiro a tre quarti) e le ridisegna in WebGL con gli stessi shader e la stessa sequenza di passate del telefono (Chromium senza schermo,
  con Playwright); immagini in `build/glview`.
- `tools/preview/scenes.sh` — schermate veloci in `build/preview`, disegnate da un renderer software (approssimato).

## Build

Ogni push su `main` compila l'APK con GitHub Actions e lo pubblica nella release `latest`:
<https://github.com/valeriodipaolo/footballGameMobile/releases/latest/download/footballGame.apk>

La chiave di firma è nel repository (`keystore/release.jks`, password in `app/build.gradle`), per scelta: così ogni APK ha
la stessa firma e si installa sopra il precedente. Essendo il repository pubblico, chiunque potrebbe firmare un APK che il
telefono prende per un aggiornamento del gioco; se un giorno servisse, si sposta la chiave nei segreti di GitHub.
