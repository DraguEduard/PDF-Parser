package ro.prospectparser;

/**
 * Launcher wrapper - necesar pentru fat JAR cu JavaFX.
 * JavaFX detecteaza daca clasa principala extinde Application
 * si da eroare in fat JAR. Acest wrapper evita problema.
 *
 * Developed by Dragu Eduard
 */
public class Launcher {
    public static void main(String[] args) {
        App.main(args);
    }
}
