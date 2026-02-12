# ProspectParser Pro

Aplicație Java cu interfață grafică (JavaFX) pentru extragerea automată a datelor structurate din prospectele medicamentelor aprobate de ANMDMR (Agenția Națională a Medicamentului și a Dispozitivelor Medicale din România).

## Ce face

Primește un PDF de prospect farmaceutic și extrage automat:

- **Numele produsului** și substanțele active
- **Nr. autorizație de punere pe piață** și data revizuirii
- **Fabricantul / Deținătorul autorizației**
- **Indicații terapeutice**
- **Contraindicații**
- **Precauții** (Atenționări și precauții / Aveți grijă deosebită)
- **Sarcina, alăptarea și fertilitatea**
- **Conducerea vehiculelor și folosirea utilajelor**
- **Mod de administrare** (doze, durată tratament)
- **Compoziție** (substanțe active + excipienți)
- **Prezentare** (forme de ambalare)

Exportă rezultatele în format **TXT** sau **PDF**.

## Formate suportate

Parserul recunoaște ambele formate oficiale de prospect ANMDMR:

- **Format nou** (post-2015): secțiuni cu „Ce trebuie să știți...", „Conținutul ambalajului...", „Atenționări și precauții", „revizuit în"
- **Format vechi**: secțiuni cu „Înainte să utilizați...", „Informații suplimentare", „Aveți grijă deosebită", „aprobat în"

Testat pe prospecte diverse: comprimate, capsule, siropuri, supozitoare, suspensii orale, granule pentru soluție orală.

## Tehnologii

- **Java 17+** cu **JavaFX** (interfață grafică)
- **Apache PDFBox** — extragere text din PDF
- **OpenPDF** — generare PDF export
- **Maven** — build system
- **ProGuard** — obfuscare cod (opțional, la build)

## Build

### Linux (Ubuntu)

```bash
# Build complet cu JRE Windows inclus pentru distribuție
./build-all.sh

# Sau doar JAR
./build.sh
```

### Windows

```bat
REM Necesită JDK 17+ și Maven instalate
BUILD.bat
```

### Rulare

```bash
# Linux
./run.sh

# Windows (cu JRE inclus)
ProspectParser.bat
```

## Distribuție Windows

Scriptul `build-all.sh` creează un folder `ProspectParser-Windows/` care conține:

- JAR-ul compilat (cu toate dependențele)
- JRE portabil (Adoptium 21)
- Launcher `.bat`

Arhivați folderul și distribuiți — utilizatorul final nu trebuie să instaleze nimic, doar dezarhivează și dublu-click pe `ProspectParser.bat`.

## Structura proiectului

```
src/main/java/ro/prospectparser/
├── App.java                    # Entry point JavaFX
├── Launcher.java               # Wrapper pentru fat JAR
├── gui/
│   └── MainWindow.java         # Interfața grafică
├── parser/
│   ├── PdfExtractor.java       # Extragere + normalizare text din PDF
│   ├── SectionParser.java      # Parsare secțiuni prospect (logica principală)
│   └── ProspectData.java       # Model date extrase
├── output/
│   ├── TxtGenerator.java       # Export TXT
│   └── PdfGenerator.java       # Export PDF
└── license/
    ├── LicenseManager.java     # Verificare licență
    └── LicenseGenerator.java   # Generare chei licență
```

## Autor

Dezvoltat de **Dragu Eduard**
