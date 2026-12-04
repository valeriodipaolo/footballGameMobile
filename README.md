# footballGameMobile

Gioco di calcetto 3D per Android (nome provvisorio: **Calcetto Savana**), scritto in Java nativo con OpenGL ES 2.0, senza librerie esterne.
Nasce dal livello 48 (calcetto) di [platformGameMobile](https://github.com/valeriodipaolo/platformGameMobile).

## La partita

- Calcetto 5 contro 5 in un campo chiuso da sponde e rete (la palla non esce mai), nella savana col Kilimangiaro sullo sfondo.
- Cinque robot (la tua squadra) contro cinque cercopitechi verdi della Tanzania (i "babbuini").
- Due campi, da scegliere nel menu iniziale:
  1. **Calcetto nella savana**: campo 20 x 32 m, porte da 3,6 m (il livello 48 di platformGameMobile).
  2. **Campo grande**: campo 28 x 44 m, porte da 5,2 m; formazioni, camera e portieri si adattano.
- Comandi: joystick a sinistra; a destra tre tasti, che cambiano con la fase.
  - **In possesso palla**: PASSAGGIO (semiautomatico: al compagno verso cui spingi la levetta), TIRO (semiautomatico: tenendo
    premuto si carica, la levetta sceglie il palo), DRIBBLING (giravolta che scarta i contrasti, poi 1,6 s di ripresa: la barra
    sul tasto mostra quando è di nuovo pronto). Col pallone in mano al portiere: PASSA e LANCIO lungo.
  - **In difesa**: TACKLE pulito (solo a un passo dal pallone; se riesce si riparte subito col pallone), SCIVOLATA (arriva più
    lontano; se va a vuoto si resta a terra un attimo, se riesce ci si rialza subito), CAMBIO del robot guidato.
- Anche i babbuini hanno il tempo di ripresa tra un dribbling e l'altro, e usano sia il tackle pulito sia la scivolata.
- In campo: in attacco il centrale (e un laterale) restano dietro al pallone; a palla persa chi è rimasto avanti rientra di
  corsa e il centrale si mette fra il pallone e la porta, così i contropiede non trovano la difesa vuota.
- Durata 2:30; in parità si va al golden gol. A fine partita: RIVINCITA o CAMBIA CAMPO; il tasto indietro torna al menu.
- Traguardi salvati per ogni campo: **gemma** (segnare tre gol) e **gettone d'oro** (gol con un tiro partito dalla propria metà campo).

## Struttura

- `core3d/Soccer.java` — regole della partita, misure dei campi e intelligenza dei giocatori (Java puro, senza grafica).
- `core3d/Match.java` — menu, scelta del campo, traguardi, salvataggio, vittoria o sconfitta; passo fisso a 120 Hz.
- `core3d/SoccerScene.java` — camera e disegno: campo, sponde, porte, fari, acacie, giocatori animati, pallone che rotola.
- `core3d/SoccerModels.java` — modelli: cercopiteco a pezzi, pallone, porte, reti, fari, acacia. `HeroModel.java` — il robot.
- `core3d/FoeModels.java`, `MeshBuilder.java`, `Mesh.java`, `Mat4.java` — attrezzi di modellazione e matrici.
- `core3d/Hud.java` — menu dei campi, tabellone, joystick, tre tasti, schermata finale. `core/Controls.java` — posizione dei tasti.
- `GlRenderer.java` (OpenGL con ombre e bagliore), `MatchView.java` (tocchi), `MainActivity.java`, `AndroidPainter.java`, `AndroidSave.java`.
- `app/src/main/res/drawable-nodpi` — texture e immagini dell'interfaccia (prese da platformGameMobile).
- `tools/gen_icon.py` — icona dell'app; `tools/gen_buttons.py` — i tre tasti rotondi.

## Controlli al PC

- `tools/preview/check.sh` — controlli automatici sulla logica (partite intere col pilota automatico nei due campi, tiri,
  passaggi, portieri, tackle, tempo di ripresa del dribbling, disposizione in campo).
- `tools/preview/scenes.sh` — schermate (menu e partite nei due campi, con l'interfaccia) in `build/preview`, disegnate da un renderer software.

## Build

Ogni push su `main` compila l'APK con GitHub Actions e lo pubblica nella release `latest`:
<https://github.com/valeriodipaolo/footballGameMobile/releases/latest/download/footballGame.apk>

La chiave di firma è nel repository (`keystore/release.jks`, password in `app/build.gradle`), per scelta: così ogni APK ha
la stessa firma e si installa sopra il precedente. Essendo il repository pubblico, chiunque potrebbe firmare un APK che il
telefono prende per un aggiornamento del gioco; se un giorno servisse, si sposta la chiave nei segreti di GitHub.
