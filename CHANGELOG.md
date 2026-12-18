# Cronologia delle versioni

## 1.2 — 18 dicembre 2026

- Per aprire le impostazioni non serve più un codice fisso: la finestra mostra
  **un numero di quattro cifre, diverso ogni volta**, e chiede di ricopiarlo.
  Lo scopo non era tenere fuori l'anziano, ma evitare che ci entrasse senza
  volerlo; un codice fisso si dimentica o si impara a memoria, e in entrambi i
  casi manca il bersaglio.
- Sparita la voce *Cambia il codice delle impostazioni*: non serve più.

## 1.1 — 17 dicembre 2026

- Il riquadro meteo largo mostra anche le **previsioni dei prossimi 3 giorni**
  (giorno, condizione, massima e minima) sul lato destro, con la stessa
  richiesta a Open-Meteo che porta il dato attuale.
- Si può scegliere un'**app meteo da aprire** toccando il riquadro, dalle
  impostazioni. Senza sceglierne una, il tocco continua ad aggiornare il dato.

## 1.0 — 17 dicembre 2026

Prima versione pubblicata.

### La schermata

- Riquadri grandi a tinta unita, in stile Windows Phone, con icona bianca e
  nome in basso. Un riquadro può essere quadrato o largo quanto la riga.
- Orologio, data per esteso e percentuale della batteria.
- Una sola griglia che scorre: niente pagine da sfogliare, niente cassetto
  delle app, niente widget.
- Trascinamento e menu a pressione prolungata disattivati: un riquadro si può
  solo toccare. Il tasto Indietro sulla home non porta da nessuna parte.

### Riquadri speciali

- **Meteo** con Open-Meteo: città scelta una volta da chi assiste, nessun
  permesso di posizione, nessun GPS acceso. Mostra temperatura, condizione in
  italiano e nome della città; si aggiorna al rientro sulla schermata se il
  dato ha più di 15 minuti.
- **Persone**: fino a 5 contatti della rubrica, ognuno un riquadro con la sua
  foto (o le iniziali se la foto non c'è). Un tocco e parte la chiamata.
- **Chiama**: riquadro con nome e numero scritti a mano, senza passare dalla
  rubrica.
- **Pallini di notifica** rossi con il numero di chiamate perse e messaggi non
  letti. Richiede l'accesso alle notifiche, da concedere una volta.

### Impostazioni (protette da codice, iniziale 1234)

Scelta delle app da mostrare, ordine con i pulsanti ▲ ▼ (non con il
trascinamento), colore e simbolo di ogni riquadro, rinomina, larghezza,
riquadri per riga (1, 2 o 3), dimensione del testo, icone bianche on/off.

### Note

- Android 8 o superiore (`minSdk 26`).
- Provato su emulatore Android 16 e su Oppo A5 2020 (Android 10, ColorOS 7.1).
- Il nome sul riquadro si rimpicciolisce da solo se non ci sta, invece di
  essere troncato.
