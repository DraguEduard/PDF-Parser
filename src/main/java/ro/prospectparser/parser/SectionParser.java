package ro.prospectparser.parser;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parseaza textul unui prospect ANMDMR si extrage datele structurate.
 *
 * Suporta AMBELE formate de prospect:
 * FORMAT NOU (post-2015): "2. Ce trebuie sa stiti...", "6. Continutul ambalajului...",
 *   "Atentionari si precautii", "revizuit in"
 * FORMAT VECHI: "2. Inainte sa utilizati...", "6. Informatii suplimentare",
 *   "Aveti grija deosebita", "aprobat in"
 *
 * PRINCIPII:
 * - Sectiunile 1-6 gasite DOAR dupa numar (punct optional) + keyword
 * - ULTIMA aparitie (prima e din cuprins)
 * - pos > start safety (previne crash la cuprins)
 * - "si" = [şșs]i (toate variantele diacritice)
 * - Contraindicatii = tot inainte de header precautii
 * - Fallback chain pentru fiecare camp
 *
 * Developed by Dragu Eduard
 */
public class SectionParser {

    // "si" in TOATE variantele: si, și, şi
    private static final String SI = "[şșs]i";

    // Sectiunile 1-6: punct OPTIONAL, AMBELE formate
    private static final Map<Integer, Pattern> SECTION_PATTERNS = new LinkedHashMap<>();
    static {
        SECTION_PATTERNS.put(1, Pattern.compile(
                "1\\.?\\s+(?:CE\\s+ESTE|Ce\\s+este)\\s+",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        // Format nou: "Ce trebuie" / Format vechi: "Inainte"
        SECTION_PATTERNS.put(2, Pattern.compile(
                "2\\.?\\s+(?:CE\\s+TREBUIE|Ce\\s+trebuie|[ÎI]NAINTE|[Îî]nainte)\\s+",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        SECTION_PATTERNS.put(3, Pattern.compile(
                "3\\.?\\s+(?:CUM\\s+S[ĂA]|Cum\\s+s[ăa])\\s+",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        SECTION_PATTERNS.put(4, Pattern.compile(
                "4\\.?\\s+(?:REAC[ŢȚ]II|Reac[ţț]ii)\\s+",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        SECTION_PATTERNS.put(5, Pattern.compile(
                "5\\.?\\s+(?:CUM\\s+SE|Cum\\s+se)\\s+",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        // Format nou: "Continutul ambalajului" / Format vechi: "Informatii suplimentare"
        // PUNCT OBLIGATORIU la sect 6 - previne matching pe "6\nInformatii detaliate" (numar pagina)
        SECTION_PATTERNS.put(6, Pattern.compile(
                "6\\.\\s+(?:CON[ŢȚ]INUTUL|Con[ţț]inutul|INFORMA[ŢȚ]II|Informa[ţț]ii)\\s+",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
    }

    // Header precautii - format NOU (pe linie proprie)
    private static final Pattern PAT_ATENTIONARI_STANDALONE = Pattern.compile(
            "^\\s*Aten[ţț]ion[ăa]ri\\s+" + SI + "\\s+precau[ţț]ii\\s*$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.MULTILINE);
    private static final Pattern PAT_ATENTIONARI_FALLBACK = Pattern.compile(
            "Aten[ţț]ion[ăa]ri\\s+" + SI + "\\s+precau[ţț]ii\\s*\\n",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    // Header precautii - format VECHI
    private static final Pattern PAT_GRIJA_DEOSEBITA = Pattern.compile(
            "Ave[ţț]i\\s+grij[ăa]\\s+deosebit[ăa]",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    // End patterns pentru precautii - toate subsectiunile posibile
    private static final String[] PRECAUTION_END_PATTERNS = {
            "Infec[ţț]ii\\b",
            "Reac[ţț]ii\\s+(?:adverse\\s+)?(?:la\\s+nivelul|cutanate)",
            "Copii\\b",
            "Dac[ăa]\\s+sunte[ţț]i\\s+o\\s+persoan",
            "Pacien[ţț]i\\s+v[âa]rstnici",
            "V[âa]rstnici\\b",
            "[îi]mpreun[ăa]\\s+cu\\s+alte\\s+medicamente",
            "Utilizarea\\s+altor\\s+medicamente",
            "Sarcina",
            "Conducerea",
    };

    private final List<String> warnings = new ArrayList<>();

    // ================================================================
    // API PRINCIPAL
    // ================================================================

    public ProspectData parse(String text) {
        warnings.clear();
        ProspectData data = new ProspectData();

        if (text == null || text.length() < 100) {
            warnings.add("Textul este prea scurt sau gol.");
            return data;
        }

        Map<Integer, Integer> positions = findSectionPositions(text);

        for (int i = 1; i <= 6; i++) {
            if (!positions.containsKey(i)) {
                warnings.add("Sectiunea " + i + " nu a fost gasita.");
            }
        }

        String section1 = extractSection(text, positions, 1);
        String section2 = extractSection(text, positions, 2);
        String section3 = extractSection(text, positions, 3);
        String section6 = extractSection(text, positions, 6);

        data.setNumeProdus(extractProductName(text));
        data.setSubstanteActiveDCI(extractActiveSubstances(text));
        data.setNrAutorizatie(extractAuthorizationNumber(text));
        data.setDataRevizuire(extractRevisionDate(text));
        data.setFabricant(extractManufacturer(text));
        data.setIndicatii(extractIndications(section1));
        data.setContraindicatii(extractContraindications(section2));
        data.setPrecautii(extractPrecautions(section2));
        data.setSarcinaAlaptare(extractPregnancy(section2));
        data.setConducereVehicule(extractDriving(section2));
        data.setModAdministrare(extractAdministration(section3));
        data.setCompozitie(extractComposition(section6));
        data.setPrezentare(extractPresentation(section6));

        return data;
    }

    public List<String> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }

    // ================================================================
    // SECTIUNI 1-6
    // ================================================================

    private Map<Integer, Integer> findSectionPositions(String text) {
        Map<Integer, Integer> positions = new TreeMap<>();
        for (Map.Entry<Integer, Pattern> entry : SECTION_PATTERNS.entrySet()) {
            Matcher matcher = entry.getValue().matcher(text);
            int lastPos = -1;
            while (matcher.find()) lastPos = matcher.start();
            if (lastPos >= 0) positions.put(entry.getKey(), lastPos);
        }
        return positions;
    }

    private String extractSection(String text, Map<Integer, Integer> positions, int sectionNum) {
        if (!positions.containsKey(sectionNum)) return "";
        int start = positions.get(sectionNum);
        int end = text.length();
        for (Map.Entry<Integer, Integer> entry : positions.entrySet()) {
            int pos = entry.getValue();
            if (entry.getKey() > sectionNum && pos > start && pos < end) {
                end = pos;
            }
        }
        return text.substring(start, end).trim();
    }

    private String sectionBody(String section) {
        if (section.isEmpty()) return "";
        int nl = section.indexOf('\n');
        return nl < 0 ? "" : section.substring(nl + 1).trim();
    }

    // ================================================================
    // HEADER
    // ================================================================

    private String extractProductName(String text) {
        // Pattern 1: "...UTILIZATOR/PACIENT" urmat de (posibil linii goale) apoi numele produsului
        Pattern p1 = Pattern.compile(
                "(?:UTILIZATOR|PACIENT)\\s*(?:\\n\\s*)*\\n(.+?)(?:\\n|$)",
                Pattern.CASE_INSENSITIVE);
        Matcher m1 = p1.matcher(text);
        if (m1.find()) {
            String name = m1.group(1).trim();
            if (name.length() > 3 && !name.matches("(?i)^(?:Citi|Lua|Utiliza|Acest|Pentru|De |\\d).*")) {
                return name;
            }
        }

        // Pattern 2: linia cu mg/ml + forma farmaceutica
        Pattern p2 = Pattern.compile(
                "\\n([A-Z].+?\\d+\\s*(?:mg|ml|g)[/\\d\\s]*(?:mg|ml|g)?\\s+(?:comprimate|capsule|solu.ie|sirop|supozitoare|granule|plicuri?|gel|crem.?|suspensie|unguent).*)(?:\\n|$)",
                Pattern.CASE_INSENSITIVE);
        Matcher m2 = p2.matcher(text);
        if (m2.find()) return m2.group(1).trim();

        return "N/A";
    }

    private String extractActiveSubstances(String text) {
        Pattern p = Pattern.compile(
                "(?:PROSPECT:?\\s*INFORMA[ŢȚţț]II|Prospect:?\\s*[Ii]nforma[ţțŢȚ]ii)\\s+pentru\\s+utilizator\\s*\\n.+?\\n(.+?)(?:\\n|$)",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        Matcher m = p.matcher(text);
        if (m.find()) {
            String line = m.group(1).trim();
            if (!line.matches("(?i)^(?:Citi|Utiliza|Lua|Admini|Pentru|Pent|De |\\d|Prospect|Acest).*") &&
                    line.length() > 3 && line.length() < 200) {
                return line;
            }
        }
        return "";
    }

    private String extractAuthorizationNumber(String text) {
        Pattern p = Pattern.compile(
                "AUTORIZA[ŢȚ]IE\\s+DE\\s+PUNERE\\s+PE\\s+PIA[ŢȚ][ĂA]\\s+NR\\.?\\s*([^\\n]+)",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        Matcher m = p.matcher(text);
        if (m.find()) return m.group(1).trim().replaceAll("\\s*Anexa\\s*\\d*", "").trim();
        return "N/A";
    }

    /** Suporta "revizuit in" SI "aprobat in". */
    private String extractRevisionDate(String text) {
        Pattern p = Pattern.compile(
                "(?:prospect(?:ul)?\\s+a\\s+fost\\s+(?:revizuit|aprobat)\\s+[îi]n)\\s+([^.\\n]+)",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        Matcher m = p.matcher(text);
        if (m.find()) return m.group(1).trim().replaceAll("[,.]$", "").trim();
        return "N/A";
    }

    private String extractManufacturer(String text) {
        // Accepta: "Deținătorul autorizației" SAU "Deținător al autorizației"
        Pattern p = Pattern.compile(
                "De[ţțŢȚ]in[ăaĂA]tor(?:ul)?\\s+(?:al\\s+)?autoriza[ţțŢȚ]iei\\s+de\\s+(?:punere|introducere)\\s+pe\\s+pia[ţțŢȚ][ăaĂA]",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        Matcher m = p.matcher(text);
        int lastPos = -1;
        while (m.find()) lastPos = m.start();
        if (lastPos < 0) return "N/A";

        String[] lines = text.substring(lastPos).split("\\n");
        for (int i = 1; i < Math.min(lines.length, 12); i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            // Skip header lines
            if (line.matches("(?i)^De[ţțŢȚ]in[ăaĂA]tor.*")) continue;
            if (line.matches("(?i)^Fabricant.*")) continue;
            if (line.matches("(?i)^[şșs]i\\s+fabricant.*")) continue;
            if (line.matches("(?i)^Acest\\s+medicament.*")) continue;
            if (line.matches("(?i)^Pentru\\s+orice\\s+informa.*")) continue;
            if (line.length() > 3) return line;
        }
        return "N/A";
    }

    // ================================================================
    // SECTIUNEA 1: Indicatii
    // ================================================================

    private String extractIndications(String section1) {
        if (section1.isEmpty()) return "N/A";
        return summarize(sectionBody(section1), 4);
    }

    // ================================================================
    // SECTIUNEA 2
    // ================================================================

    /**
     * Gaseste headerul de precautii. Incearca in ordine:
     * 1. "Atentionari si precautii" pe linie proprie
     * 2. "Atentionari si precautii" + newline
     * 3. "Aveti grija deosebita" (format vechi)
     */
    private Matcher findPrecautionHeader(String section2) {
        Matcher m = PAT_ATENTIONARI_STANDALONE.matcher(section2);
        if (m.find()) return m;
        m = PAT_ATENTIONARI_FALLBACK.matcher(section2);
        if (m.find()) return m;
        m = PAT_GRIJA_DEOSEBITA.matcher(section2);
        if (m.find()) return m;
        return null;
    }

    private String extractContraindications(String section2) {
        if (section2.isEmpty()) return "N/A";

        Matcher m = findPrecautionHeader(section2);
        if (m != null) {
            String before = section2.substring(0, m.start());
            int nl = before.indexOf('\n');
            if (nl >= 0) {
                String body = before.substring(nl + 1).trim();
                // Cauta inceputul real: "Nu luați/utilizați" (skip wrap-uri de titlu)
                Matcher mNuStart = Pattern.compile("Nu\\s+(?:lua|utiliza|folosi)",
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(body);
                if (mNuStart.find()) {
                    body = body.substring(mNuStart.start()).trim();
                }
                if (body.length() > 30) return body;
            }
        }

        // Fallback: "Nu [verb]" block
        Matcher mNu = Pattern.compile("Nu\\s+(?:lua|utiliza|folosi)",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section2);
        if (mNu.find()) {
            int start = mNu.start();
            int end = section2.length();
            int sf = Math.min(start + 10, section2.length());
            for (String ep : new String[]{"Aten[ţț]ion", "Ave[ţț]i\\s+grij[ăa]", "Copii\\b"}) {
                Matcher em = Pattern.compile(ep, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section2.substring(sf));
                if (em.find() && (sf + em.start()) < end) end = sf + em.start();
            }
            String block = section2.substring(start, end).trim();
            if (block.length() > 30) return block;
        }

        // Last resort
        String body = sectionBody(section2);
        return body.isEmpty() ? "N/A" : (body.length() > 500 ? body.substring(0, 500) : body);
    }

    private String extractPrecautions(String section2) {
        if (section2.isEmpty()) return "N/A";
        Matcher m = findPrecautionHeader(section2);
        if (m == null) return "N/A";

        int start = m.start();
        int end = section2.length();
        int sf = Math.min(start + 20, section2.length());
        for (String ep : PRECAUTION_END_PATTERNS) {
            Matcher em = Pattern.compile(ep, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.MULTILINE)
                    .matcher(section2.substring(sf));
            if (em.find() && (sf + em.start()) < end) end = sf + em.start();
        }
        return summarize(section2.substring(start, end), 3);
    }

    private String extractPregnancy(String section2) {
        if (section2.isEmpty()) return "N/A";

        // "Sarcina si/,  alaptarea"
        Matcher m = Pattern.compile(
                "Sarcina\\s*[,]?\\s*(?:" + SI + "\\s+)?al[ăa]ptare",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section2);
        if (m.find()) {
            int start = m.start();
            int end = section2.length();
            int sf = Math.min(start + 10, section2.length());
            for (String ep : new String[]{"Conducerea\\s+vehiculelor", "Informa[ţț]ii\\s+importante", "\\w+\\s+con[ţț]ine\\s+", "3\\.?\\s+"}) {
                Matcher em = Pattern.compile(ep, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section2.substring(sf));
                if (em.find() && (sf + em.start()) < end) end = sf + em.start();
            }
            return summarize(section2.substring(start, end), 4);
        }

        // Fallback: "Daca sunteti o persoana adulta"
        Matcher mA = Pattern.compile("Dac[ăa]\\s+sunte[ţț]i\\s+o\\s+persoan[ăa]\\s+adult", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section2);
        if (mA.find()) {
            int start = mA.start();
            int end = section2.length();
            int sf = Math.min(start + 10, section2.length());
            for (String ep : new String[]{"Pacien[ţț]i\\s+v[âa]rstnici", "[îi]mpreun[ăa]\\s+cu\\s+alte"}) {
                Matcher em = Pattern.compile(ep, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section2.substring(sf));
                if (em.find() && (sf + em.start()) < end) end = sf + em.start();
            }
            return summarize(section2.substring(start, end), 4);
        }

        return "N/A";
    }

    private String extractDriving(String section2) {
        if (section2.isEmpty()) return "N/A";
        Matcher m = Pattern.compile("Conducerea\\s+vehiculelor", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section2);
        if (!m.find()) return "N/A";
        int start = m.start();
        int end = section2.length();
        int sf = Math.min(start + 10, section2.length());
        for (String ep : new String[]{"Informa[ţț]ii\\s+importante", "con[ţț]ine\\s+\\w+", "\\w+\\s+con[ţț]ine\\s+", "3\\.?\\s+(?:CUM|Cum)"}) {
            Matcher em = Pattern.compile(ep, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section2.substring(sf));
            if (em.find() && (sf + em.start()) < end) end = sf + em.start();
        }
        return summarize(section2.substring(start, end), 3);
    }

    // ================================================================
    // SECTIUNEA 3
    // ================================================================

    private String extractAdministration(String section3) {
        if (section3.isEmpty()) return "N/A";
        String body = sectionBody(section3);
        if (body.isEmpty()) return "N/A";
        String[] endPats = {
                "Dac[ăa]\\s+.{0,30}?mai\\s+mult",
                "[ÎI]n\\s+cazul\\s+[îi]n\\s+care\\s+.{0,30}?mai\\s+mult",
        };
        int end = body.length();
        for (String ep : endPats) {
            Matcher m = Pattern.compile(ep, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(body);
            if (m.find() && m.start() < end) end = m.start();
        }
        return summarize(body.substring(0, end), 8);
    }

    // ================================================================
    // SECTIUNEA 6
    // ================================================================

    private String extractComposition(String section6) {
        if (section6.isEmpty()) return "N/A";
        Matcher m = Pattern.compile("Ce\\s+con[ţț]ine\\s+", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section6);
        if (!m.find()) return "N/A";
        int start = m.start();
        int end = section6.length();
        int sf = Math.min(start + 10, section6.length());
        for (String ep : new String[]{"Cum\\s+arat[ăa]\\s+", "De[ţț]in[ăa]torul"}) {
            Matcher em = Pattern.compile(ep, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section6.substring(sf));
            if (em.find() && (sf + em.start()) < end) end = sf + em.start();
        }
        return section6.substring(start, end).trim().replaceAll("\\s+", " ");
    }

    private String extractPresentation(String section6) {
        if (section6.isEmpty()) return "N/A";
        Matcher mStart = Pattern.compile("Cum\\s+arat[ăa]\\s+", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section6);
        if (!mStart.find()) return "N/A";

        int start = mStart.start();
        int end = section6.length();
        int sf = Math.min(start + 10, section6.length());
        for (String ep : new String[]{
                "De[ţț]in[ăa]torul",
                "Este\\s+posibil\\s+ca\\s+nu",
                "Acest\\s+medicament\\s+este\\s+autorizat",
                "Ambalajul\\s+con[ţț]ine",
                "Solu[ţț]ie\\s+"}) {
            Matcher em = Pattern.compile(ep, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(section6.substring(sf));
            if (em.find() && (sf + em.start()) < end) end = sf + em.start();
        }

        String block = section6.substring(start, end);
        List<String> results = new ArrayList<>();

        String formaRx = "(?:comprimate\\s+filmate|comprimate|capsule(?:\\s+moi\\s+masticabile)?|" +
                "plicuri(?:\\s+cu\\s+dou[ăa]\\s+compartimente)?|" +
                "supozitoare|drajeuri|fiole|flacoane|ml|g|doze|sirop)";

        // Pattern 1: "Ambalaje cu 2, 4 ... capsule" or "Marimi de ambalaj"
        Pattern pAmb = Pattern.compile(
                "(?:Ambalaje|M[ăa]rimi\\s+de\\s+ambalaj:?\\s*(?:cutii?\\s+cu\\s+)?)\\s+" +
                "((?:\\d+[,\\s]*(?:" + SI + "\\s*)?)+)\\s+(?:de\\s+)?(" + formaRx + ")",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        extractNumbers(pAmb.matcher(block), results);

        // Pattern 2: "cutii cu X, Y comprimate" or "Cutie cu: 2, 4, 6... comprimate"
        if (results.isEmpty()) {
            Pattern pCutii = Pattern.compile(
                    "cutii?\\s+(?:cu:?\\s+)?((?:\\d+[,\\s]*(?:" + SI + "\\s*)?)+)\\s+(?:de\\s+)?(" + formaRx + ")",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            extractNumbers(pCutii.matcher(block), results);
        }

        // Pattern 3: "flacon continand X ml"
        if (results.isEmpty()) {
            Pattern pFlacon = Pattern.compile(
                    "(?:flacon|tub|recipient)\\s+.*?con[ţț]in[âa]nd\\s+(\\d+)\\s*(" + formaRx + ")",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            extractDirect(pFlacon.matcher(block), results);
        }

        // Pattern 4: "Cutie cu un flacon continand X ml" (multiple)
        if (results.isEmpty()) {
            Pattern pCutie = Pattern.compile(
                    "(?:Cutie|Flacon)\\s+.*?(\\d+)\\s*(ml|g)",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            extractDirect(pCutie.matcher(block), results);
        }

        // Pattern 5: "X blistere ... a cate Y comprimate" -> X*Y comprimate
        if (results.isEmpty()) {
            Pattern pBlistere = Pattern.compile(
                    "(?:cutii?\\s+cu\\s+)?((?:\\d+(?:\\s+(?:sau|" + SI + ")\\s+)?)+)\\s+blistere.*?" +
                    "(?:a\\s+c[âa]te|con[ţț]in[âa]nd)\\s+(\\d+)\\s+(" + formaRx + ")",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            Matcher mBl = pBlistere.matcher(block);
            while (mBl.find()) {
                String forma = mBl.group(3).trim();
                int perBlister = Integer.parseInt(mBl.group(2));
                Matcher numM = Pattern.compile("\\d+").matcher(mBl.group(1));
                while (numM.find()) {
                    int total = Integer.parseInt(numM.group()) * perBlister;
                    String entry = total + " " + forma;
                    if (!results.contains(entry)) results.add(entry);
                }
            }
        }

        // Pattern 6: fallback - any number + forma
        if (results.isEmpty()) {
            Pattern pDirect = Pattern.compile(
                    "(\\d+)\\s+(?:de\\s+)?(" + formaRx + ")",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            extractDirect(pDirect.matcher(block), results);
        }

        return results.isEmpty() ? "N/A" : String.join(" / ", results);
    }

    /** Extrage "N forma" din match-uri cu grup de numere. */
    private void extractNumbers(Matcher m, List<String> results) {
        while (m.find()) {
            String forma = m.group(2).trim();
            Matcher numM = Pattern.compile("\\d+").matcher(m.group(1));
            while (numM.find()) {
                String entry = numM.group() + " " + forma;
                if (!results.contains(entry)) results.add(entry);
            }
        }
    }

    /** Extrage "N forma" din match-uri directe. */
    private void extractDirect(Matcher m, List<String> results) {
        while (m.find()) {
            String entry = m.group(1) + " " + m.group(2);
            if (!results.contains(entry)) results.add(entry);
        }
    }

    // ================================================================
    // UTILITARE
    // ================================================================

    private String summarize(String text, int maxSentences) {
        if (text == null || text.isEmpty()) return "N/A";
        String clean = text.replaceAll("\\n", " ").replaceAll("\\s+", " ").trim();
        String[] sentences = clean.split("(?<=[.!])\\s+");
        List<String> relevant = new ArrayList<>();
        for (String s : sentences) {
            s = s.trim();
            if (s.length() > 20 && !s.matches("^\\d+$")) {
                relevant.add(s);
            }
            if (relevant.size() >= maxSentences) break;
        }
        if (!relevant.isEmpty()) return String.join(" ", relevant);
        return clean.length() > 500 ? clean.substring(0, 500) : clean;
    }
}
