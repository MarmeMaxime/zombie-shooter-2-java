package jeu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Un morceau des données de l'histoire (campagne/histoire.json) : ses champs se lisent par leur nom, un champ absent est « vide ». */
record Donnees(Object valeur) {
    static final Donnees RIEN = new Donnees(null);

    static Donnees lire(String chemin) {
        try (InputStream flux = Donnees.class.getResourceAsStream("/" + chemin + ".json")) {
            return new Donnees(Json.lire(new String(flux.readAllBytes(), StandardCharsets.UTF_8)));
        } catch (IOException e) { throw new IllegalStateException("Données illisibles : " + chemin, e); }
    }

    Donnees de(String cle) { return valeur instanceof Map<?, ?> m && m.get(cle) != null ? new Donnees(m.get(cle)) : RIEN; }
    /** Ce champ existe, et ne vaut pas « faux ». */
    boolean a(String cle) { Object v = de(cle).valeur; return v != null && !Boolean.FALSE.equals(v); }
    boolean vide() { return valeur == null; }
    /** Sa valeur en Normal ou en Hardcore ; elle-même si c'est la même partout. */
    Donnees mode(boolean hardcore) { String m = hardcore ? "hardcore" : "normal"; return a(m) ? de(m) : this; }
    /** Sa valeur pour ce perso ; elle-même si c'est la même pour tous. */
    Donnees pour(Perso p) { return de(id(p)).vide() ? this : de(id(p)); }

    double nombre() { return valeur instanceof Double d ? d : 0; }
    double nombre(String cle) { return de(cle).nombre(); }
    double nombre(String cle, double defaut) { return de(cle).vide() ? defaut : nombre(cle); }
    String texte() { return valeur instanceof String t ? t : ""; }
    String texte(String cle) { return de(cle).texte(); }
    List<Donnees> liste() { return valeur instanceof List<?> l ? l.stream().map(Donnees::new).toList() : List.of(); }
    List<Donnees> liste(String cle) { return de(cle).liste(); }
    double[] nombres(String cle) { return liste(cle).stream().mapToDouble(Donnees::nombre).toArray(); }
    /** Les noms de ses champs. */
    Set<String> champs() { Set<String> s = new LinkedHashSet<>(); if (valeur instanceof Map<?, ?> m) for (Object k : m.keySet()) s.add((String) k); return s; }
    /** Les champs de l'autre remplacent les siens. */
    Donnees avec(Donnees autre) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (String c : champs()) m.put(c, de(c).valeur);
        for (String c : autre.champs()) m.put(c, autre.de(c).valeur);
        return new Donnees(m);
    }

    /* ---------- Les répliques et les persos ---------- */
    List<Dialogue.Replique> repliques() { return liste().stream().map(Donnees::replique).toList(); }
    Dialogue.Replique replique() { return new Dialogue.Replique(orateur(texte("qui")), texte("texte"), texte("bouton"), texte("action")); }
    /** « sergentRadio » devient SERGENT_RADIO. */
    static Orateur orateur(String id) { return Orateur.valueOf(id.replaceAll("([A-Z])", "_$1").toUpperCase()); }
    private static String id(Perso p) { return switch (p) { case SOLDAT -> "soldat"; case BRUTUS -> "brute"; case MIRA -> "grenadier"; case LASSIE -> "lassie"; }; }
    Perso perso() { for (Perso p : Perso.values()) if (id(p).equals(texte())) return p; return Perso.SOLDAT; }
}
