package jeu.progression;

import java.util.*;
import jeu.base.Json;
import jeu.campagne.Campagne;
import jeu.persos.Perso;

/** Convertit une sauvegarde téléchargée depuis la version navigateur. Ce qu'on ne reconnaît pas est ignoré. */
public final class ImportWeb {
    private static final Map<String, Perso> PERSOS = Map.of("soldat", Perso.SOLDAT, "brute", Perso.BRUTUS, "grenadier", Perso.MIRA, "lassie", Perso.LASSIE);
    private final Properties p = new Properties();

    public static Properties convertir(String texte) {
        Map<String, Object> racine = objet(Json.lire(texte));
        if (!"zombie-shooter-2".equals(racine.get("format")) || objet(racine.get("donnees")).isEmpty()) throw new IllegalArgumentException("Ce fichier n'est pas une sauvegarde de Zombie Shooter 2.");
        ImportWeb i = new ImportWeb();
        // Le son et l'écran restent réglés comme ici
        for (String cle : new String[] { "son", "volume.musique", "volume.effets", "pleinEcran", "maj", "versionVue" }) if (!Sauvegarde.lire(cle, "").isEmpty()) i.p.setProperty(cle, Sauvegarde.lire(cle, ""));
        i.tout(objet(racine.get("donnees")));
        return i.p;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> objet(Object o) { return o instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of(); }
    private static List<String> textes(Object o) { return o instanceof List<?> l ? l.stream().filter(x -> x instanceof String s && !s.contains(",")).map(String::valueOf).toList() : List.of(); }
    private void nombre(String cle, Object v) { if (v instanceof Double d && d >= 0) p.setProperty(cle, "" + (int) (double) d); }
    private void vrai(String cle, Object v) { if (v instanceof Boolean b ? b : v instanceof Double d && d > 0) p.setProperty(cle, v instanceof Double d ? "" + (int) (double) d : "1"); }
    private void liste(String cle, List<String> l) { if (!l.isEmpty()) p.setProperty(cle, String.join(",", new LinkedHashSet<>(l))); }
    private static String espece(String type) { return type.equals("boss") ? "mastodonte" : type; }
    /** « brute » + séparateur + suite devient « brutus » + séparateur + suite. */
    private static String renommer(String t, char separateur) {
        int k = t.indexOf(separateur);
        Perso q = k < 0 ? null : PERSOS.get(t.substring(0, k));
        return q == null ? t : q.name().toLowerCase() + t.substring(k);
    }

    private void tout(Map<String, Object> d) {
        if (PERSOS.get(String.valueOf(d.get("perso"))) != null) p.setProperty("perso", PERSOS.get(String.valueOf(d.get("perso"))).name());
        p.setProperty("hardcore", "" + "hardcore".equals(d.get("difficulte")));
        if (Boolean.TRUE.equals(d.get("sousCafe"))) p.setProperty("sousCafe", "true");
        if (d.get("titre") instanceof String t) p.setProperty("titre", t);
        liste("succes", textes(d.get("succes")));
        liste("defis", textes(d.get("missions")).stream().map(m -> renommer(m, '_')).toList());
        liste("bestiaire", textes(d.get("bestiaire")).stream().map(ImportWeb::espece).toList());
        liste("nouveautes", textes(d.get("nouveautes")).stream().map(n -> n.startsWith("monstre:") ? "monstre:" + espece(n.substring(8)) : renommer(n, ':')).toList());
        liste("persosDebloques", persos(d.get("persosDebloques")));

        Map<String, Object> o = objet(d.get("options"));
        if (o.get("conseils") instanceof Boolean b) p.setProperty("conseils", "" + b);
        if (o.get("langue") instanceof String l) p.setProperty("langue", l);
        vrai("tutoPropose", o.get("tutoPropose"));
        liste("conseilsVus", textes(o.get("conseilsVus")).stream().map(c -> c.startsWith("monstre_") ? "monstre_" + espece(c.substring(8)) : c).toList());

        Map<String, Object> loot = objet(d.get("loot")), st = objet(d.get("stats")), c = objet(d.get("campagne"));
        for (String n : new String[] { "cranes", "grains", "ouvertes" }) nombre(n, loot.get(n));
        liste("tenues", textes(loot.get("possedes")).stream().map(t -> renommer(t, ':')).toList());
        objet(loot.get("dechets")).forEach((k, v) -> nombre("dechet." + k, v));
        objet(loot.get("equipes")).forEach((k, v) -> { if (PERSOS.containsKey(k) && v instanceof String t) p.setProperty(Progres.cle(PERSOS.get(k), "tenue"), t); });

        objet(st.get("tues")).forEach((k, v) -> nombre("tues." + espece(k), v));
        objet(st.get("meilleurTemps")).forEach((k, v) -> nombre("temps." + k, v));
        objet(st.get("meilleurScore")).forEach((k, v) -> nombre("score." + k, v));
        for (String n : new String[] { "parties", "bossTues", "mythiques", "uniques", "esquives", "sprintsStoppes", "bouclierBrises", "pouvoirs", "soins", "esquivesBoxeur", "meilleureVague", "promessesCoupees" }) nombre(n, st.get(n));
        liste("persosJoues", persos(st.get("persosJoues")));
        objet(st.get("persos")).forEach((k, v) -> { if (PERSOS.containsKey(k)) perso(PERSOS.get(k), objet(v)); });

        objet(c.get("missions")).forEach((m, modes) -> objet(modes).forEach((mode, v) -> vrai("campagne." + m + "." + mode, v)));
        objet(c.get("parfaites")).forEach((k, v) -> vrai("campagne.parfaite." + k, v));
        objet(c.get("exploits")).forEach((k, v) -> vrai("campagne.exploit." + k, v));
        objet(c.get("secrets")).forEach((k, v) -> vrai("campagne.secret." + k, v));
        objet(c.get("intros")).forEach((k, v) -> vrai("campagne.intro." + k, v));
        vrai("campagne.introVue", c.get("introVue"));
        objet(c.get("chapitres")).forEach((k, v) -> vrai("campagne.chapitre." + k, v));
        objet(c.get("meilleurs")).forEach((m, v) -> records(m, null, v));
        objet(c.get("meilleursPerso")).forEach((m, v) -> objet(v).forEach((q, w) -> { if (PERSOS.containsKey(q)) records(m, PERSOS.get(q), w); }));
        objet(c.get("persoMission")).forEach((m, q) -> { if (PERSOS.containsKey(String.valueOf(q))) p.setProperty("campagne.perso." + m, PERSOS.get(q).name()); });
    }
    private void records(String mission, Perso q, Object modes) { objet(modes).forEach((mode, v) -> objet(v).forEach((quoi, n) -> nombre(Campagne.cleRecord(mission, q, mode, quoi), n))); }
    private static List<String> persos(Object o) { return textes(o).stream().filter(PERSOS::containsKey).map(k -> PERSOS.get(k).name().toLowerCase()).toList(); }
    private void perso(Perso q, Map<String, Object> d) {
        objet(d.get("tues")).forEach((k, v) -> nombre(Progres.cle(q, "tues." + espece(k)), v));
        for (String n : new String[] { "total", "boss", "parties", "sansDegat", "coupMax", "pouvoirs" }) nombre(Progres.cle(q, n), d.get(n));
        objet(d.get("meilleurTemps")).forEach((k, v) -> nombre(Progres.cle(q, "temps." + k), v));
        nombre(Progres.cle(q, "score.normal"), d.get("meilleurScore"));
        objet(d.get("records")).forEach((k, v) -> {
            String[] m = k.split("-");
            if (m.length == 2 && Set.of("normal", "hardcore", "cafe").contains(m[0])) objet(v).forEach((quoi, n) -> nombre(Sauvegarde.cle(q, m[0], m[1].equals("vagues"), quoi), n));
        });
    }
}
