package ro.prospectparser.output;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.draw.LineSeparator;
import ro.prospectparser.parser.ProspectData;

import java.awt.Color;
import java.io.*;

/**
 * Genereaza PDF-ul formatat cu sablonul structurat.
 * Developed by Dragu Eduard
 */
public class PdfGenerator {

    private static final Color COLOR_TITLE = new Color(0x1a, 0x1a, 0x2e);
    private static final Color COLOR_SECTION = new Color(0x16, 0x21, 0x3e);
    private static final Color COLOR_BODY = new Color(0x33, 0x33, 0x33);
    private static final Color COLOR_META = new Color(0x66, 0x66, 0x66);
    private static final Color COLOR_LINE = new Color(0xcc, 0xcc, 0xcc);
    private static final Color COLOR_CREDIT = new Color(0x99, 0x99, 0x99);

    private BaseFont baseFont;
    private BaseFont baseFontBold;

    public void generate(ProspectData data, File outputFile) throws Exception {
        loadFonts();

        Document doc = new Document(PageSize.A4, 56, 56, 42, 42);
        PdfWriter.getInstance(doc, new FileOutputStream(outputFile));
        doc.open();

        // Header
        addParagraph(doc, data.getNumeProdus(), baseFontBold, 14, COLOR_TITLE,
                Element.ALIGN_CENTER, 0, 10);

        if (data.getSubstanteActiveDCI() != null && !data.getSubstanteActiveDCI().isEmpty()) {
            addParagraph(doc, data.getSubstanteActiveDCI(), baseFont, 9, COLOR_META,
                    Element.ALIGN_CENTER, 0, 6);
        }

        String meta = String.format("Fabricant: %s  |  Nr. autorizație: %s  |  Revizuit: %s",
                data.getFabricant(), data.getNrAutorizatie(), data.getDataRevizuire());
        addParagraph(doc, meta, baseFont, 8, COLOR_META, Element.ALIGN_CENTER, 0, 8);

        LineSeparator line = new LineSeparator();
        line.setLineColor(COLOR_LINE);
        line.setLineWidth(0.5f);
        doc.add(new Chunk(line));
        doc.add(new Paragraph(" "));

        // Sectiuni
        addSection(doc, "Indicații:", data.getIndicatii());
        addSection(doc, "Contraindicații:", data.getContraindicatii());
        addSection(doc, "Precauții:", data.getPrecautii());
        addSection(doc, "Sarcina, alăptarea și fertilitatea:", data.getSarcinaAlaptare());
        addSection(doc, "Conducerea vehiculelor și folosirea utilajelor:", data.getConducereVehicule());
        addSection(doc, "Mod de administrare:", data.getModAdministrare());
        addSection(doc, "Compoziție:", data.getCompozitie());
        addSection(doc, "Prezentare:", data.getPrezentare());

        // Credit footer
        doc.add(new Paragraph(" "));
        LineSeparator footerLine = new LineSeparator();
        footerLine.setLineColor(COLOR_LINE);
        footerLine.setLineWidth(0.3f);
        doc.add(new Chunk(footerLine));
        addParagraph(doc, "Developed by Dragu Eduard", baseFont, 7, COLOR_CREDIT,
                Element.ALIGN_CENTER, 6, 0);

        doc.close();
    }

    private void loadFonts() throws Exception {
        String[] fontPaths = {
                "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
                "C:/Windows/Fonts/arial.ttf",
                "/Library/Fonts/Arial.ttf",
        };
        String[] fontBoldPaths = {
                "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
                "C:/Windows/Fonts/arialbd.ttf",
                "/Library/Fonts/Arial Bold.ttf",
        };

        baseFont = loadFirstAvailable(fontPaths);
        baseFontBold = loadFirstAvailable(fontBoldPaths);

        if (baseFont == null) {
            baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1250, BaseFont.NOT_EMBEDDED);
        }
        if (baseFontBold == null) {
            baseFontBold = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.CP1250, BaseFont.NOT_EMBEDDED);
        }
    }

    private BaseFont loadFirstAvailable(String[] paths) {
        for (String path : paths) {
            File f = new File(path);
            if (f.exists()) {
                try {
                    return BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                } catch (Exception e) {
                    // continua cu urmatorul
                }
            }
        }
        return null;
    }

    private void addSection(Document doc, String header, String content) throws DocumentException {
        addParagraph(doc, header, baseFontBold, 11, COLOR_SECTION,
                Element.ALIGN_LEFT, 14, 5);

        if (content == null || content.equals("N/A")) {
            addParagraph(doc, "N/A", baseFont, 9, COLOR_BODY, Element.ALIGN_LEFT, 0, 6);
            return;
        }

        String[] lines = content.split("\\n");
        boolean hasItems = false;
        for (String l : lines) {
            if (l.trim().startsWith("- ")) {
                hasItems = true;
                break;
            }
        }

        if (hasItems) {
            for (String l : lines) {
                l = l.trim();
                if (l.startsWith("- ")) {
                    addParagraph(doc, "\u2022 " + l.substring(2), baseFont, 9, COLOR_BODY,
                            Element.ALIGN_LEFT, 28, 2, 14);
                } else if (!l.isEmpty()) {
                    addParagraph(doc, l, baseFont, 9, COLOR_BODY, Element.ALIGN_LEFT, 0, 4);
                }
            }
        } else {
            addParagraph(doc, content, baseFont, 9, COLOR_BODY, Element.ALIGN_LEFT, 0, 6);
        }
    }

    private void addParagraph(Document doc, String text, BaseFont font, float size,
                              Color color, int alignment, float spaceBefore,
                              float spaceAfter) throws DocumentException {
        addParagraph(doc, text, font, size, color, alignment, spaceBefore, spaceAfter, 0);
    }

    private void addParagraph(Document doc, String text, BaseFont font, float size,
                              Color color, int alignment, float spaceBefore,
                              float spaceAfter, float indentLeft) throws DocumentException {
        Font f = new Font(font, size, Font.NORMAL, color);
        Paragraph p = new Paragraph(text, f);
        p.setAlignment(alignment);
        p.setSpacingBefore(spaceBefore);
        p.setSpacingAfter(spaceAfter);
        p.setLeading(size * 1.45f);
        if (indentLeft > 0) {
            p.setIndentationLeft(indentLeft);
        }
        doc.add(p);
    }
}
