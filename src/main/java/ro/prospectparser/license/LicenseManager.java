package ro.prospectparser.license;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Properties;

/**
 * Sistem de licentiere offline:
 * - La prima pornire: Trial gratuit 30 de zile (fara cheie)
 * - Dupa expirare: necesita cheie de licenta PPRO-XXXX-XXXX-XXXX
 * - Validare HMAC-SHA256 offline
 *
 * Developed by Dragu Eduard
 */
public class LicenseManager {

    // !!! SCHIMBA ACEASTA CHEIE SECRETA INAINTE DE DISTRIBUTIE !!!
    private static final String SECRET_KEY = "ProspectParser-S3cr3t-K3y-Ch4ng3-M3-2024!";

    private static final String LICENSE_FILE = ".prospect-parser-license";
    private static final String PROPS_KEY_LICENSE = "license_key";
    private static final String PROPS_KEY_ACTIVATED = "activated_date";
    private static final String PROPS_KEY_FIRST_RUN = "first_run_date";
    private static final int TRIAL_DAYS = 30;

    private String activeLicenseKey = null;
    private boolean isValid = false;
    private boolean isTrial = false;
    private int trialDaysRemaining = 0;

    /**
     * Verifica starea licentei: trial activ, licenta plina, sau expirat.
     *
     * @return true daca utilizatorul poate folosi programul (trial sau licenta plina)
     */
    public boolean checkSavedLicense() {
        File licFile = getLicenseFile();

        // Daca fisierul nu exista = prima rulare -> initializeaza trial
        if (!licFile.exists()) {
            return initializeTrial(licFile);
        }

        try {
            Properties props = new Properties();
            try (InputStream is = new FileInputStream(licFile)) {
                props.load(is);
            }

            // 1. Verifica daca are licenta plina
            String savedKey = props.getProperty(PROPS_KEY_LICENSE, "");
            if (!savedKey.isEmpty()) {
                String decodedKey = new String(Base64.getDecoder().decode(savedKey), StandardCharsets.UTF_8);
                if (validateKey(decodedKey)) {
                    activeLicenseKey = decodedKey;
                    isValid = true;
                    isTrial = false;
                    return true;
                }
            }

            // 2. Verifica trial
            String firstRunStr = props.getProperty(PROPS_KEY_FIRST_RUN, "");
            if (!firstRunStr.isEmpty()) {
                LocalDate firstRun = LocalDate.parse(firstRunStr, DateTimeFormatter.ISO_DATE);
                LocalDate today = LocalDate.now();
                long daysPassed = ChronoUnit.DAYS.between(firstRun, today);

                if (daysPassed < 0) {
                    // Utilizatorul a dat ceasul inapoi - consideram expirat
                    isValid = false;
                    isTrial = false;
                    return false;
                }

                if (daysPassed <= TRIAL_DAYS) {
                    trialDaysRemaining = (int)(TRIAL_DAYS - daysPassed);
                    isValid = true;
                    isTrial = true;
                    return true;
                } else {
                    // Trial expirat
                    isValid = false;
                    isTrial = false;
                    trialDaysRemaining = 0;
                    return false;
                }
            }

        } catch (Exception e) {
            // Fisier corupt - reinitializare
        }

        return false;
    }

    /**
     * Initializeaza perioada de trial (prima rulare).
     */
    private boolean initializeTrial(File licFile) {
        try {
            Properties props = new Properties();
            props.setProperty(PROPS_KEY_FIRST_RUN,
                    LocalDate.now().format(DateTimeFormatter.ISO_DATE));

            try (OutputStream os = new FileOutputStream(licFile)) {
                props.store(os, "ProspectParser Pro - License Data - DO NOT EDIT");
            }

            trialDaysRemaining = TRIAL_DAYS;
            isValid = true;
            isTrial = true;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Activeaza o licenta plina cu serial key.
     */
    public boolean activate(String key) {
        if (key == null || key.trim().isEmpty()) {
            return false;
        }

        key = key.trim().toUpperCase();

        if (!validateKey(key)) {
            return false;
        }

        try {
            File licFile = getLicenseFile();
            Properties props = new Properties();

            // Pastreaza datele existente (first_run etc.)
            if (licFile.exists()) {
                try (InputStream is = new FileInputStream(licFile)) {
                    props.load(is);
                }
            }

            props.setProperty(PROPS_KEY_LICENSE,
                    Base64.getEncoder().encodeToString(key.getBytes(StandardCharsets.UTF_8)));
            props.setProperty(PROPS_KEY_ACTIVATED,
                    LocalDate.now().format(DateTimeFormatter.ISO_DATE));

            try (OutputStream os = new FileOutputStream(licFile)) {
                props.store(os, "ProspectParser Pro - License Data - DO NOT EDIT");
            }

            activeLicenseKey = key;
            isValid = true;
            isTrial = false;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Valideaza o cheie de licenta.
     * Format: PPRO-[4 chars]-[4 chars]-[4 chars signature]
     */
    public boolean validateKey(String key) {
        if (key == null) return false;
        key = key.trim().toUpperCase();

        String[] parts = key.split("-");
        if (parts.length != 4) return false;
        if (!parts[0].equals("PPRO")) return false;

        String payload = parts[0] + "-" + parts[1] + "-" + parts[2];
        String expectedSig = parts[3];

        String computedSig = computeSignature(payload);
        return computedSig != null && computedSig.equals(expectedSig);
    }

    /**
     * Genereaza o cheie de licenta noua. DOAR PENTRU UZ INTERN!
     */
    public static String generateKey(String clientId) {
        if (clientId == null || clientId.isEmpty()) {
            clientId = "DFLT";
        }
        clientId = clientId.toUpperCase().replaceAll("[^A-Z0-9]", "");
        if (clientId.length() > 4) {
            clientId = clientId.substring(0, 4);
        }
        while (clientId.length() < 4) {
            clientId += "X";
        }

        String timeCode = Long.toString(System.currentTimeMillis() % 1679616, 36).toUpperCase();
        while (timeCode.length() < 4) {
            timeCode = "0" + timeCode;
        }
        timeCode = timeCode.substring(timeCode.length() - 4);

        String payload = "PPRO-" + clientId + "-" + timeCode;
        String signature = computeSignature(payload);

        return payload + "-" + signature;
    }

    private static String computeSignature(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(
                    SECRET_KEY.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));

            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02X", b));
            }
            return sb.substring(0, 4);
        } catch (Exception e) {
            return null;
        }
    }

    private File getLicenseFile() {
        String home = System.getProperty("user.home", ".");
        return new File(home, LICENSE_FILE);
    }

    public boolean isValid() { return isValid; }
    public boolean isTrial() { return isTrial; }
    public int getTrialDaysRemaining() { return trialDaysRemaining; }
    public String getActiveLicenseKey() { return activeLicenseKey; }
}
