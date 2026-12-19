# Launcher Facile

[![build](https://github.com/anicolod78/launcherFacile/actions/workflows/build.yml/badge.svg)](https://github.com/anicolod78/launcherFacile/actions/workflows/build.yml)

Launcher Android a riquadri grandi, in stile Windows Phone, pensato per persone
anziane. Una sola schermata, nessuna pagina da sfogliare, nessun trascinamento,
nessun menu nascosto dietro una pressione prolungata.

| Schermata principale | Riquadri delle persone | Impostazioni |
|---|---|---|
| ![](docs/schermata-principale.png) | ![](docs/riquadri-contatti.png) | ![](docs/impostazioni.png) |

(Schermate prese dall'emulatore. Le foto dei contatti sono immagini di prova.)

## Com'è fatta la schermata principale

- Orologio grande, data per esteso e percentuale della batteria.
- Una sola griglia di riquadri colorati a tinta unita, con icona bianca e nome
  dell'app in basso a sinistra.
- Se i riquadri non ci stanno, la griglia scorre verticalmente: è sempre una
  lista sola, mai pagine affiancate.
- Ogni riquadro ha la **misura che si vuole**, contata in caselle della griglia:
  1×1 il quadratino, 2×1 largo, 3×1 tutta la riga, 2×2 un quadrato grande,
  fino a 3×3. I riquadri si incastrano da soli nel primo posto libero, quindi
  accanto a un 2×2 i due successivi riempiono la colonna rimasta: niente buchi.
  Serve per dare peso alle cose più usate — il telefono grande, il resto piccolo.

## Cosa è stato tolto di proposito

| Funzione tipica di un launcher | Qui |
|---|---|
| Trascinare le icone | disattivato: `setOnLongClickListener { true }` su ogni riquadro |
| Menu a pressione prolungata, scorciatoie, widget | non esistono |
| Pagine orizzontali da sfogliare | una sola griglia verticale |
| Cassetto delle app (tutte le app) | non c'è: si vedono solo le app scelte |
| Tasto Indietro che porta altrove | intercettato e ignorato sulla home |
| Sfondo, temi, personalizzazioni accidentali | nessun gesto le raggiunge |

Il tasto Home riporta sempre in cima alla lista.

## Impostazioni (per chi assiste)

Si entra **tenendo premuto l'orologio**. Compare una finestra che dice cosa
sta per succedere e mostra **un numero di quattro cifre, diverso ogni volta**:
va ricopiato nel campo sotto.

Non è una password e non vuole esserlo: il numero è scritto lì, quindi chiunque
può entrare. Serve a un'altra cosa — impedire che ci si finisca dentro **senza
volerlo**. Un codice fisso avrebbe fatto il contrario: o lo si dimentica, e
allora nemmeno chi assiste riesce più a entrare, o lo si impara a memoria e si
torna a digitarlo distrattamente.

Dentro si può:

- **Scegliere le app da mostrare** — elenco di tutto ciò che è installato, con
  casella da spuntare e campo di ricerca.
- **Ordinare e colorare i riquadri** — si sposta con i pulsanti ▲ ▼, non con il
  trascinamento. Per ogni riquadro: colore (10 tinte), simbolo (16 disegni
  bianchi inclusi, oppure l'icona originale dell'app), **misura** (dalle nove
  combinazioni fra 1 e 3 caselle di lato, limitate alle colonne impostate),
  rinomina (per esempio "WhatsApp" → "Messaggi"), elimina.
- **Aggiungere un riquadro "Chiama"** — nome + numero: toccandolo parte la
  chiamata a quella persona, senza passare dalla rubrica.
- **Scegliere le persone dalla rubrica** — fino a 5 contatti, ognuno diventa un
  riquadro con la sua foto (vedi sotto).
- **Meteo** — attiva il riquadro meteo, sceglie la città e, volendo, l'app meteo
  che si apre toccandolo (vedi sotto).
- **Riquadri per riga**: 1, 2 o 3.
- **Dimensione del testo**: normale, grande, molto grande.
- **Mostrare o nascondere** orologio e batteria.
- **Icone bianche** on/off (se off, si vedono le icone originali a colori).
- **Pallini di notifica** on/off e **Consenti la lettura delle notifiche**
  (vedi sotto).
- **Impostare come schermata principale** (apre le impostazioni Android).

Alla prima apertura la schermata viene già riempita da sola con quello che
trova sul telefono: Telefono, Messaggi, Contatti, Fotocamera, Foto, Internet,
Email, Sveglia, Calendario, Impostazioni.

## L'orologio

Un tocco sull'orologio apre le **sveglie**, come su qualunque telefono Android:
viene lanciato l'intento standard `SHOW_ALARMS`, quindi risponde l'app orologio
di sistema, qualunque sia. La **pressione prolungata** resta quella delle
impostazioni, altrimenti proprio sull'orologio non ci si arriverebbe più.

Sotto la data compare una riga con la **prossima sveglia** e l'avviso che c'è un
**timer in corso**. Sparisce quando non c'è né l'una né l'altro, invece di
restare lì vuota. Toccandola si apre l'orologio: sui timer se ce n'è uno in
corso, altrimenti sulle sveglie.

La sveglia la dichiara il sistema (`AlarmManager.getNextAlarmClock`): vale per
qualunque app di sveglie e non richiede alcun permesso.

Il timer no. **Android non offre alcun modo per chiedere "ci sono timer
attivi?"**: i timer vivono dentro l'app dell'orologio e basta. L'unica traccia
visibile è la notifica che l'orologio lascia mentre il timer scorre, ed è quella
che il launcher cerca — quindi serve l'accesso alle notifiche, lo stesso che
accende i pallini. Senza quel permesso la sveglia si vede lo stesso, il timer
no.

Riconoscere quella notifica è una scommessa ragionata, non una certezza:
l'orologio di Google non la marca come fissa, non dichiara una categoria e non
espone il cronometro, perché disegna una vista tutta sua. Resta il nome del
canale ("Timers"), ed è quello che si guarda, insieme alla categoria
`stopwatch` e al cronometro per le altre app. Le notifiche delle sveglie sono
escluse di proposito: la sveglia è già scritta accanto, con la sua ora. Quella
del timer non accende anche il pallino rosso sul riquadro dell'orologio: si
racconta già da sola sotto l'ora.

## Il riquadro meteo

Usa **Open-Meteo** (open-meteo.com): gratuito, senza chiave e senza
registrazione. Si attiva dalle impostazioni con *Mostra il riquadro meteo*;
al primo colpo chiede la città.

- **Scelta della città**: si digita il nome, il servizio di geocodifica di
  Open-Meteo restituisce i risultati in italiano (es. "Trento — Trentino-Alto
  Adige, Italia") e si tocca quello giusto. Le coordinate restano salvate sul
  telefono.
- **Niente permesso di posizione**: la città è fissata una volta da chi assiste,
  il GPS non viene mai acceso. All'anziano non compare nessuna richiesta.
- **Cosa mostra**: temperatura in gradi, condizione in italiano (Sereno, Poco
  nuvoloso, Pioggia, Temporale…) e nome della città, con un disegno bianco
  diverso per ogni condizione — sole di giorno, luna di notte quando è sereno.
- **Previsioni dei prossimi 3 giorni**, in piccolo sul lato destro: sigla del
  giorno, disegno della condizione, massima e minima. Compaiono solo sul
  riquadro largo; su un quadrato sarebbero illeggibili. Arrivano con la stessa
  richiesta del dato attuale, quindi non costano un giro in più.
- **Al tocco si può aprire un'app meteo** a scelta (impostazioni → *App meteo
  da aprire*), per chi vuole il dettaglio: radar, ore, settimana. Se non se ne
  sceglie nessuna, il tocco aggiorna il dato e basta. Se l'app scelta viene
  disinstallata, il riquadro torna da solo ad aggiornare soltanto.
- **Quando si aggiorna**: tornando alla schermata principale, se il dato ha più
  di 15 minuti. Toccando il riquadro si aggiorna subito, a meno che non sia
  stata scelta un'app da aprire.
- **Cosa viene spedito**: solo le coordinate della città scelta, in una
  normale richiesta HTTPS. Nessun identificativo, nessun dato personale.
- **Senza rete** resta visibile l'ultimo dato letto; il riquadro non sparisce e
  non dà errore.

I codici meteo sono quelli WMO che Open-Meteo restituisce, tradotti in
[Weather.kt](app/src/main/java/it/launcherfacile/Weather.kt).

## I riquadri delle persone

Dalle impostazioni, *Scegli le persone dalla rubrica*: si spuntano **fino a 5
contatti** e ognuno diventa un riquadro grande con la **sua foto**.

- **Un tocco, parte la chiamata**: niente rubrica da scorrere, niente tastierino.
- **Foto dalla rubrica**: viene copiata una volta nella memoria dell'app
  (`filesDir/contatti/`), ridotta a 512 px. Così il riquadro resta pieno anche
  se la rubrica è lenta, e si cancella da sola quando si toglie la spunta.
- **Senza foto**: restano le **iniziali** grandi in bianco su un colore della
  tavolozza. Si riconosce lo stesso a colpo d'occhio.
- Il nome sta su una fascia scura in basso, leggibile anche sulle foto chiare.
- Il permesso **Contatti** viene chiesto solo quando chi assiste apre quella
  schermata. All'anziano non compare mai.

Il limite di 5 è voluto: una schermata con venti facce non è più semplice.

## I pallini di notifica

Sul riquadro compare un **pallino rosso con il numero** di chiamate perse o
messaggi non letti — lo stesso conteggio che Android mostra sull'icona dell'app.
Sparisce da solo quando la notifica viene letta o cancellata.

- Si attiva da *Pallini di notifica*, ma serve anche **Consenti la lettura delle
  notifiche**: apre la schermata Android in cui si concede l'accesso a Launcher
  Facile. La riga mostra *Attivo* o *Da attivare*, così si vede subito se manca.
- Vengono contate solo le notifiche vere: quelle permanenti (musica in
  riproduzione, chiamata in corso, sincronizzazioni) e i riepiloghi di gruppo
  sono esclusi.
- Oltre 99 il pallino scrive `99+`.
- I conteggi restano solo sul telefono, in `SharedPreferences`; il servizio
  `NotificationWatcher` legge i titoli delle notifiche ma non li salva e non li
  manda da nessuna parte.
- I riquadri delle persone non mostrano pallini: il conteggio di Android è per
  app, non per singolo contatto.

## Compilare

Serve un JDK 17 e l'SDK Android (compileSdk 36). Da Android Studio: apri la
cartella e premi Run. Da riga di comando, con il wrapper incluso nel
repository (scarica da solo la versione giusta di Gradle):

    ./gradlew assembleDebug        # su Windows: gradlew.bat assembleDebug

L'APK esce in `app/build/outputs/apk/debug/app-debug.apk`.

La variante di debug usa l'id `it.launcherfacile.debug`, così può stare
installata accanto a una eventuale versione di release.

## Installare sul telefono

L'APK non sta nel repository: si prende dalle **Release**, oppure dalla scheda
**Actions** (ogni compilazione allega `launcher-facile-debug`), oppure si
compila come sopra.

1. Copia l'APK sul telefono e aprilo (serve consentire l'installazione da
   origini sconosciute), oppure `adb install -r app-debug.apk`.
2. Premi il tasto Home: Android chiede quale schermata usare. Scegli
   **Launcher Facile** e **Sempre**.

Per tornare al launcher originale: Impostazioni Android → App → App predefinite
→ App Home. È anche la via d'uscita se il telefono resta "bloccato" su questo
launcher.

## Note tecniche

- Kotlin, View classiche (niente Compose): leggero anche su telefoni economici.
- `minSdk 26` (Android 8), `targetSdk 35`.
- Dipendenze: solo `core-ktx`, `appcompat`, `recyclerview`.
- Le icone bianche si ricavano dal livello monocromatico (Android 13+) o dal
  primo piano dell'icona adattiva, ritagliato e colorato di bianco. Se l'icona
  è un quadrato pieno — e in bianco diventerebbe una macchia — si tiene
  l'originale a colori.
- Permessi: `INTERNET` per il meteo, `READ_CONTACTS` per i riquadri delle
  persone (chiesto solo in quella schermata), e l'accesso alle notifiche per i
  pallini. Il permesso `CALL_PHONE` è facoltativo: se non viene concesso, i
  riquadri "Chiama" aprono il tastierino con il numero già scritto.
- Il nome sul riquadro si rimpicciolisce da solo se non ci sta, invece di venire
  troncato: su schermi stretti a 3 colonne "Fotocamera" o "Impostazioni"
  finivano a metà.
- I riquadri iniziali si ricavano dagli intenti di ruolo (telefono, rubrica,
  galleria...). Due casi dei telefoni veri sono gestiti a parte: quando risponde
  la finestra "apri con" si prende la prima app vera, e quando rubrica e
  telefono stanno nello stesso pacchetto con due scorciatoie diverse (succede
  su ColorOS) si tengono entrambi i riquadri.
- La griglia è un `ViewGroup` scritto a mano (`TileGrid`) dentro uno
  `ScrollView`, non una `RecyclerView`: con riquadri che occupano più righe
  serve un incastro a due dimensioni, che un `GridLayoutManager` non sa fare —
  sa allargare, non allungare. I riquadri sono poche decine, stanno in memoria
  senza problemi, e il riciclo delle viste non serviva.
- L'autodimensionamento del nome vuole un'altezza esplicita: con
  `wrap_content` Android misura la riga alla dimensione più piccola, e su un
  riquadro grande le lettere con la coda restano tagliate.
- Le impostazioni stanno in `SharedPreferences`; l'elenco dei riquadri è JSON.
- Provato su emulatore Android 16 e su un **Oppo A5 2020** (Android 10,
  ColorOS 7.1), che è il tipo di telefono economico a cui è destinato.

## Limiti noti

- I pallini di notifica funzionano solo dopo aver concesso a mano l'accesso alle
  notifiche nelle impostazioni Android: è un permesso che Android non lascia
  chiedere con la finestrella normale.
- Il **timer in corso** si riconosce dalla notifica dell'app orologio, non da
  un'interfaccia ufficiale che non esiste: con un'app orologio che nomina i
  propri canali in modo diverso, l'avviso può non comparire. La sveglia invece
  arriva dal sistema ed è affidabile.
- Un riquadro più largo delle colonne impostate viene **stretto** a quelle: un
  3×1 su una schermata a 2 colonne occupa 2 caselle. La misura salvata resta
  quella scelta, e torna com'era rimettendo le 3 colonne.
- I contatti vengono letti una volta, quando si scelgono. Se in rubrica cambia
  il numero o la foto, il riquadro va rifatto togliendo e rimettendo la spunta.
- Le impostazioni non sono protette: il numero da digitare è scritto nella
  finestra stessa. Tengono fuori dagli sbagli involontari, non da chi vuole
  entrare. Se serve impedirlo davvero, la strada è il controllo parentale di
  Android, non questo launcher.

## Licenza

MIT — vedi [LICENSE](LICENSE).
