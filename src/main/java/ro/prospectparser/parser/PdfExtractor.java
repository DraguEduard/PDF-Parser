package ro.prospectparser.parser;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.io.IOException;

/**
 * Extrage textul brut din fisierele PDF folosind Apache PDFBox.
 */
public class PdfExtractor {

    /**
     * Extrage tot textul din PDF-ul specificat.
     */
    public String extractText(File pdfFile) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(document);
            return cleanText(text);
        }
    }

    private String cleanText(String text) {
        if (text == null) return "";
        // Normalizare diacritice romanesti - toate variantele la forma standard
        // Ţ (U+0162) -> Ț (U+021A), ţ (U+0163) -> ț (U+021B)
        // Ş (U+015E) -> Ș (U+0218), ş (U+015F) -> ș (U+0219)
        text = text.replace('\u0162', '\u021A');  // Ţ -> Ț
        text = text.replace('\u0163', '\u021B');  // ţ -> ț
        text = text.replace('\u015E', '\u0218');  // Ş -> Ș
        text = text.replace('\u015F', '\u0219');  // ş -> ș

        text = text.replaceAll("(?m)^\\s*\\d{1,3}\\s*$", "");
        text = text.replaceAll("\\s+\\d{1,2}\\s*\\n", "\n");
        text = text.replaceAll("[ \\t]+", " ");
        // Elimina linii goale (inclusiv cele cu doar spatii)
        text = text.replaceAll("(?m)^\\s*$\\n", "\n");
        text = text.replaceAll("\\n{3,}", "\n\n");
        return text.trim();
    }
}
