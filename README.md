# 🧊 Frigo Meal Prep

App Android per tenere sotto controllo **cosa c'è in frigo**, **cosa cucinare** e **cosa comprare**.

## Funzionalità

- **🧊 Frigo** — ingredienti con quantità, unità (pz/g/ml/conf) e data di scadenza. Badge automatici: `SCADUTO` · `SCADE OGGI` · `SCADE TRA N GG` · `OK`. Il pulsante −1 consuma l'ingrediente, a 0 viene rimosso.
- **📅 Meal Prep** — piano settimanale (Pranzo/Cena per ogni giorno). Il pulsante **✨ Suggerisci da Frigo** propone, per il pasto scelto, gli ingredienti che scade dentro 3 giorni (o già scaduti): il suggerimento viene salvato e si può cancellare con ✕.
- **🌐 Ricette** — salva ricette manualmente oppure **importale da un URL**: l'app scarica la pagina ed estrae titolo e ingredienti dai dati strutturati JSON-LD (`schema.org/Recipe`), con fallback sul `<title>` della pagina.
- **🛒 Spesa** — lista della spesa con spunta "acquistato". **📦 Sposta acquistati in Frigo** mette i prodotti spuntati nel Frigo (scadenza di default: +7 giorni) e li rimuove dalla lista.

Tutti i dati restano **in locale** (localStorage del WebView): niente account, niente cloud, niente permessi oltre a INTERNET.

## Come funziona

Una singola `MainActivity` carica `app/src/main/assets/index.html` in un WebView.
Il ponte JavaScript `AndroidBridge.fetchRecipeFromUrl(url)` esegue il download in background
e restituisce il risultato a `window.onRecipeResult(json)` come `{"ok":..., "title":..., "ingredients":[...]}`.
La parsing dei JSON-LD è isolata in [`RecipeParser.kt`](app/src/main/java/com/giobbe/frigomealprep/RecipeParser.kt)
(logica pura, coperta da unit test).

## Build

```bash
./gradlew assembleDebug   # → app/build/outputs/apk/debug/app-debug.apk
./gradlew build           # APK + unit test + androidTest
```

Requisiti: Android SDK con platform 34 e build-tools 34.0.0, JDK 17+ (i test unitari girano su JVM con `org.json` reale).

### APK pronto

Una build pronta all'uso (firmata con debug keystore) è in [`dist/`](dist/):
copia il file sul telefono e aprilo, oppure:

```bash
adb install dist/FrigoMealPrep-v1.0-debug.apk
```

## Struttura

```
app/src/main/
├── java/com/giobbe/frigomealprep/
│   ├── MainActivity.kt     # WebView + bridge AndroidBridge (fetch in background)
│   └── RecipeParser.kt     # parsing JSON-LD schema.org/Recipe (pure, testata)
├── assets/index.html       # tutta l'interfaccia (4 tab) + logica dati in localStorage
└── AndroidManifest.xml
app/src/test/...            # unit test di RecipeParser
app/src/androidTest/...     # test instrumentato minimo
```
