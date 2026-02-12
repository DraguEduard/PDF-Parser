package ro.prospectparser;

import javafx.application.Application;
import ro.prospectparser.gui.MainWindow;

/**
 * ProspectParser Pro - Extrage date structurate din prospecte ANMDMR (PDF)
 * Developed by Dragu Eduard
 */
public class App {

    public static void main(String[] args) {
        System.setProperty("file.encoding", "UTF-8");
        System.setProperty("sun.jnu.encoding", "UTF-8");

        Application.launch(MainWindow.class, args);
    }
}
