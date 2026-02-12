package ro.prospectparser.output;

import ro.prospectparser.parser.ProspectData;

import java.io.*;
import java.nio.charset.StandardCharsets;

/**
 * Genereaza fisierul TXT cu sablonul structurat.
 */
public class TxtGenerator {

    public void generate(ProspectData data, File outputFile) throws IOException {
        String separator = "=".repeat(70);

        StringBuilder sb = new StringBuilder();
        sb.append(data.getNumeProdus()).append(", ").append(data.getFabricant()).append("\n");
        sb.append("Nr. autorizație: ").append(data.getNrAutorizatie()).append("\n");
        sb.append("Data revizuire prospect: ").append(data.getDataRevizuire()).append("\n");
        sb.append("\n").append(separator).append("\n");

        sb.append("\nIndicații:\n").append(data.getIndicatii()).append("\n");
        sb.append("\nContraindicații:\n").append(data.getContraindicatii()).append("\n");
        sb.append("\nPrecauții:\n").append(data.getPrecautii()).append("\n");
        sb.append("\nSarcina, alăptarea și fertilitatea:\n").append(data.getSarcinaAlaptare()).append("\n");
        sb.append("\nConducerea vehiculelor și folosirea utilajelor:\n").append(data.getConducereVehicule()).append("\n");
        sb.append("\nMod de administrare:\n").append(data.getModAdministrare()).append("\n");
        sb.append("\nCompoziție:\n").append(data.getCompozitie()).append("\n");
        sb.append("\nPrezentare:\n").append(data.getPrezentare()).append("\n");

        sb.append("\n").append(separator).append("\n");
        sb.append("Developed by Dragu Eduard\n");

        try (Writer writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(outputFile), StandardCharsets.UTF_8))) {
            writer.write(sb.toString());
        }
    }
}
