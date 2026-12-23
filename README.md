# footballGameMobile

Gioco di calcetto 3D per Android (nome provvisorio: **Calcetto Savana**), scritto in Java nativo con OpenGL ES (3.0 dove c'è, altrimenti 2.0), senza librerie esterne.
Nasce dal livello 48 (calcetto) di [platformGameMobile](https://github.com/valeriodipaolo/platformGameMobile).

## La partita

- Partite da 3 contro 3 a 8 contro 8 in un campo chiuso da sponde e rete (la palla non esce mai), nella savana col
  Kilimangiaro sullo sfondo.
- I robot (la tua squadra) contro una di cinque squadre avversarie di difficoltà crescente:
  1. **Babbuini** (babbuini oliva: muso lungo da cane, criniera, coda ad arco): agili ma imprecisi, per cominciare.
  2. **Tigri**: arancioni a strisce, più veloci (anche col pallone), letali in contropiede.
  3. **Gorilla**: grossi, neri col dorso argentato e senza coda; tiri potenti e tackle duri.
  4. **Cyborg**: pantere di metallo con le luci azzurre e la fessura rossa degli occhi; precisi e veloci.
  5. **Draghi**: squame verdi, spine, corna, ali e occhi di fuoco; i più veloci e potenti, col portiere migliore.
  Ogni squadra ha il suo profilo (`core3d/Foes.java`): velocità, precisione e potenza del tiro, tiri da lontano, frequenza dei
  tackle, dribbling e bravura del portiere. Si parte dai babbuini; battendo una squadra si sblocca la successiva su quel campo.
- Quattro campi, scelti con le schede in cima al menu iniziale (ognuno con le sue cinque squadre da sbloccare):
  1. **Campo piccolo**, 3 contro 3: campo 16 x 25 m, porte da 3,6 m; portiere, centrale e punta (quando il centrale sale
     col pallone la punta rientra al suo posto).
  2. **Calcetto nella savana**, 5 contro 5: campo 20 x 32 m, porte da 3,6 m (il livello 48 di platformGameMobile).
  3. **Campo grande**, 5 contro 5: campo 28 x 44 m, porte da 5,2 m.
  4. **Campo a otto**, 8 contro 8: campo 32 x 52 m, porte da 6 m; portiere, tre dietro (due terzini e il centrale), tre a
     centrocampo (due ali e il mediano) e una punta. I terzini dei robot restano dietro, quelli avversari salgono a sostegno.
  Formazioni, camera e portieri si adattano a ogni campo.
- Comandi: joystick a sinistra; a destra tre tasti, che cambiano con la fase.
  - **In possesso palla**: PASSAGGIO (semiautomatico: al compagno verso cui spingi la levetta), TIRO (semiautomatico: tenendo
    premuto si carica, la levetta sceglie il palo), DRIBBLING (giravolta che scarta i contrasti, poi 1,6 s di ripresa: la barra
    sul tasto mostra quando è di nuovo pronto). Col pallone in mano al portiere: PASSA e LANCIO lungo.
  - **In difesa**: TACKLE pulito (solo a un passo dal pallone; se riesce si riparte subito col pallone), SCIVOLATA (arriva più
    lontano; se va a vuoto si resta a terra un attimo, se riesce ci si rialza subito), CAMBIO del robot guidato.
- Anche i babbuini hanno il tempo di ripresa tra un dribbling e l'altro, e usano sia il tackle pulito sia la scivolata.
- In campo: in attacco il centrale (e un laterale, o i terzini nel campo a otto) restano dietro al pallone; a palla persa chi è rimasto avanti rientra di
  corsa e il centrale si mette fra il pallone e la porta, così i contropiede non trovano la difesa vuota.
- Durata 2:30; in parità si va al golden gol (col passare del tempo i portieri si stancano). A fine partita: RIVINCITA (o, se hai
  vinto, SFIDA la squadra successiva) e MENU; il tasto indietro torna al menu.
- Traguardi salvati per ogni campo e ogni squadra: **gemma** (segnare tre gol) e **gettone d'oro** (gol con un tiro partito dalla propria metà campo).

## Struttura

- `core3d/Soccer.java` — regole della partita, misure dei campi e intelligenza dei giocatori (Java puro, senza grafica).
- `core3d/Match.java` — menu, scelta del campo, traguardi, salvataggio, vittoria o sconfitta; passo fisso a 120 Hz.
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
- `core3d/Foes.java` — le cinque squadre avversarie (nomi, colori, profili di gioco); `core3d/Creatures.java` — i modelli di
  babbuino, tigre, gorilla, cyborg e drago: corpo modellato per anatomia (spina dorsale, muscoli, zampe, artigli, occhi lucidi), ognuno
  con il suo scheletro (spalle, anche, collo, coda) e proporzioni. Babbuini, tigri e gorilla hanno la pelliccia a strati: il
  corpo ridisegnato fino a sei volte, gonfiato lungo la normale, con fili che si assottigliano salendo, pettinati verso la coda e
  le zampe, radici in ombra e punte schiarite (meno strati da lontano); cyborg e draghi hanno pannelli laccati e squame lucide;
  le zampe sono impolverate.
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
  tutte le squadre, difficoltà crescente, sblocchi, tiri,
  passaggi, portieri, tackle, tempo di ripresa del dribbling, disposizione in campo).
- `tools/glview/glview.sh` — anteprima fedele: registra le scene (menu, partite nei quattro campi, le cinque squadre, primi
  piani: `close0`..`close4`, `near0`..`near4` più vicini, `fur0`..`fur2` a un metro dal pelo, `bot0` il robot di fronte) e le ridisegna in WebGL con gli stessi shader e la stessa sequenza di passate del telefono (Chromium senza schermo,
  con Playwright); immagini in `build/glview`.
- `tools/preview/scenes.sh` — schermate veloci in `build/preview`, disegnate da un renderer software (approssimato).

## Build

Ogni push su `main` compila l'APK con GitHub Actions e lo pubblica nella release `latest`:
<https://github.com/valeriodipaolo/footballGameMobile/releases/latest/download/footballGame.apk>

La chiave di firma è nel repository (`keystore/release.jks`, password in `app/build.gradle`), per scelta: così ogni APK ha
la stessa firma e si installa sopra il precedente. Essendo il repository pubblico, chiunque potrebbe firmare un APK che il
telefono prende per un aggiornamento del gioco; se un giorno servisse, si sposta la chiave nei segreti di GitHub.
