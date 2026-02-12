package ro.prospectparser.license;

/**
 * Tool intern pentru generarea cheilor de licenta.
 * NU DISTRIBUI ACEST FISIER!
 *
 * Utilizare: java -cp prospect-parser.jar ro.prospectparser.license.LicenseGenerator [clientId]
 */
public class LicenseGenerator {

    public static void main(String[] args) {
        String clientId = "DEMO";
        if (args.length > 0) {
            clientId = args[0];
        }

        System.out.println("==============================================");
        System.out.println("  ProspectParser Pro - License Generator");
        System.out.println("  Developed by Dragu Eduard");
        System.out.println("==============================================");
        System.out.println();
        System.out.println("  Client ID: " + clientId);

        String key = LicenseManager.generateKey(clientId);
        System.out.println("  License Key: " + key);
        System.out.println();

        LicenseManager lm = new LicenseManager();
        boolean valid = lm.validateKey(key);
        System.out.println("  Validare: " + (valid ? "OK ✓" : "EROARE ✗"));
        System.out.println();
        System.out.println("==============================================");
    }
}
