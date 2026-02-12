package ro.prospectparser.parser;

/**
 * Model care contine toate datele extrase dintr-un prospect ANMDMR.
 */
public class ProspectData {

    private String numeProdus = "N/A";
    private String substanteActiveDCI = "";
    private String nrAutorizatie = "N/A";
    private String dataRevizuire = "N/A";
    private String fabricant = "N/A";
    private String indicatii = "N/A";
    private String contraindicatii = "N/A";
    private String precautii = "N/A";
    private String sarcinaAlaptare = "N/A";
    private String conducereVehicule = "N/A";
    private String modAdministrare = "N/A";
    private String compozitie = "N/A";
    private String prezentare = "N/A";

    public String getNumeProdus() { return numeProdus; }
    public void setNumeProdus(String numeProdus) { this.numeProdus = numeProdus; }

    public String getSubstanteActiveDCI() { return substanteActiveDCI; }
    public void setSubstanteActiveDCI(String substanteActiveDCI) { this.substanteActiveDCI = substanteActiveDCI; }

    public String getNrAutorizatie() { return nrAutorizatie; }
    public void setNrAutorizatie(String nrAutorizatie) { this.nrAutorizatie = nrAutorizatie; }

    public String getDataRevizuire() { return dataRevizuire; }
    public void setDataRevizuire(String dataRevizuire) { this.dataRevizuire = dataRevizuire; }

    public String getFabricant() { return fabricant; }
    public void setFabricant(String fabricant) { this.fabricant = fabricant; }

    public String getIndicatii() { return indicatii; }
    public void setIndicatii(String indicatii) { this.indicatii = indicatii; }

    public String getContraindicatii() { return contraindicatii; }
    public void setContraindicatii(String contraindicatii) { this.contraindicatii = contraindicatii; }

    public String getPrecautii() { return precautii; }
    public void setPrecautii(String precautii) { this.precautii = precautii; }

    public String getSarcinaAlaptare() { return sarcinaAlaptare; }
    public void setSarcinaAlaptare(String sarcinaAlaptare) { this.sarcinaAlaptare = sarcinaAlaptare; }

    public String getConducereVehicule() { return conducereVehicule; }
    public void setConducereVehicule(String conducereVehicule) { this.conducereVehicule = conducereVehicule; }

    public String getModAdministrare() { return modAdministrare; }
    public void setModAdministrare(String modAdministrare) { this.modAdministrare = modAdministrare; }

    public String getCompozitie() { return compozitie; }
    public void setCompozitie(String compozitie) { this.compozitie = compozitie; }

    public String getPrezentare() { return prezentare; }
    public void setPrezentare(String prezentare) { this.prezentare = prezentare; }

    /**
     * Genereaza un nume de fisier valid din numele produsului.
     */
    public String toFileName() {
        if (numeProdus == null || numeProdus.equals("N/A")) {
            return "produs_necunoscut";
        }
        String name = numeProdus;
        name = name.replace("ă", "a").replace("â", "a").replace("î", "i");
        name = name.replace("ș", "s").replace("ş", "s");
        name = name.replace("ț", "t").replace("ţ", "t");
        name = name.replace("Ă", "A").replace("Â", "A").replace("Î", "I");
        name = name.replace("Ș", "S").replace("Ş", "S");
        name = name.replace("Ț", "T").replace("Ţ", "T");
        name = name.replaceAll("[^\\w\\s-]", "");
        name = name.replaceAll("\\s+", "_");
        name = name.replaceAll("^_+|_+$", "");
        if (name.length() > 100) {
            name = name.substring(0, 100);
        }
        return name;
    }

    @Override
    public String toString() {
        return "ProspectData{numeProdus='" + numeProdus + "', fabricant='" + fabricant + "'}";
    }
}
