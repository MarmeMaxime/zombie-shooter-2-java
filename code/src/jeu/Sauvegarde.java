package jeu;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Les réglages et les records, dans un petit fichier texte du dossier de l'utilisateur. */
final class Sauvegarde {
    private static final Path FICHIER = Path.of(System.getProperty("sauvegarde",
        System.getProperty("user.home") + "/.zombie-shooter-2/sauvegarde.properties"));
    private static final Properties DONNEES = new Properties();
    private static boolean aEcrire;

    static void charger() {
        if (!Files.exists(FICHIER)) return;
        try (Reader r = Files.newBufferedReader(FICHIER, StandardCharsets.UTF_8)) { DONNEES.load(r); }
        catch (IOException | IllegalArgumentException e) { System.err.println("Sauvegarde illisible : " + e.getMessage()); DONNEES.clear(); }
        if (!DONNEES.isEmpty()) return;
        // Fichier abîmé ou vide : on le met de côté, et on repart du dernier point de restauration
        try { Files.copy(FICHIER, FICHIER.resolveSibling("sauvegarde-abimee.properties"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { System.err.println(e.getMessage()); }
        List<Point> points = points();
        if (!points.isEmpty()) { DONNEES.putAll(points.getFirst().donnees); aEcrire = true; }
    }
    static Path erreurs() { return FICHIER.resolveSibling("erreurs.txt"); }
    /** Une erreur du jeu, avec la date, dans erreurs.txt à côté de la sauvegarde. */
    static void noter(Throwable erreur) {
        erreur.printStackTrace();
        StringWriter t = new StringWriter();
        t.write("Version " + MiseAJour.VERSION + ", " + System.getProperty("os.name") + "\n");
        erreur.printStackTrace(new PrintWriter(t));
        try {
            Files.createDirectories(FICHIER.toAbsolutePath().getParent());
            Files.writeString(FICHIER.resolveSibling("erreurs.txt"), LocalDateTime.now() + "\n" + t + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) { System.err.println(e.getMessage()); }
    }
    static String lire(String cle, String defaut) { return DONNEES.getProperty(cle, defaut); }
    static int nombre(String cle, int defaut) {
        try { return Integer.parseInt(lire(cle, "" + defaut)); } catch (NumberFormatException e) { return defaut; }
    }
    /** Change une valeur en mémoire ; sauver() l'écrira sur le disque. */
    static void poser(String cle, Object valeur) {
        if (!String.valueOf(valeur).equals(DONNEES.setProperty(cle, String.valueOf(valeur)))) aEcrire = true;
    }
    /** Oublie tout ce qui commence ainsi. */
    static void effacer(String debut) { DONNEES.keySet().removeIf(c -> c.toString().startsWith(debut)); aEcrire = true; }
    static void ecrire(String cle, Object valeur) { poser(cle, valeur); sauver(); }
    /** On écrit à côté, puis on remplace : une coupure ne peut pas abîmer la sauvegarde. */
    static synchronized void sauver() {
        if (!aEcrire) return;
        aEcrire = false;
        try {
            Files.createDirectories(FICHIER.toAbsolutePath().getParent());
            Path neuf = FICHIER.resolveSibling(FICHIER.getFileName() + ".tmp");
            try (Writer w = Files.newBufferedWriter(neuf, StandardCharsets.UTF_8)) { DONNEES.store(w, "Zombie Shooter 2, version Java"); }
            Files.move(neuf, FICHIER, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) { aEcrire = true; System.err.println("Sauvegarde impossible : " + e.getMessage()); }   // (on réessaiera)
    }

    /* ---------- Records, par perso, règles (normal, hardcore ou cafe) et mode ---------- */
    static String cle(Perso perso, String regles, boolean vagues, String quoi) {
        return "record." + perso.name().toLowerCase() + "." + regles + (vagues ? ".vagues." : ".classique.") + quoi;
    }
    /** Garde la valeur si elle bat le record ; rend true dans ce cas. */
    static boolean record(String cle, int valeur) {
        if (valeur <= nombre(cle, 0)) return false;
        poser(cle, valeur);
        return true;
    }

    /* ---------- Points de restauration : des copies datées, à côté de la sauvegarde ---------- */
    record Point(Path fichier, String date, String raison, Properties donnees) { }
    private static final Path HISTORIQUE = FICHIER.resolveSibling("historique");
    private static final String RAISON = "point.raison";
    private static final int POINTS_MAX = 15;

    static void point(String raison) {
        sauver();
        List<Point> points = points();
        if (DONNEES.isEmpty() || !points.isEmpty() && points.getFirst().donnees.equals(DONNEES)) return;   // rien n'a changé
        Properties copie = copie();
        copie.setProperty(RAISON, raison);
        try {
            Files.createDirectories(HISTORIQUE);
            ecrireDans(HISTORIQUE.resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS")) + ".properties"), copie);
            for (int i = POINTS_MAX - 1; i < points.size(); i++) Files.deleteIfExists(points.get(i).fichier);
        } catch (IOException e) { System.err.println("Point de restauration impossible : " + e.getMessage()); }
    }
    /** Du plus récent au plus ancien ; un fichier illisible est ignoré. */
    static List<Point> points() {
        List<Point> l = new ArrayList<>();
        if (!Files.isDirectory(HISTORIQUE)) return l;
        try (var fichiers = Files.newDirectoryStream(HISTORIQUE, "*.properties")) {
            for (Path f : fichiers) try {
                Properties d = lireDans(f);
                String raison = String.valueOf(d.remove(RAISON)), n = f.getFileName().toString();
                l.add(new Point(f, n.substring(8, 10) + "/" + n.substring(5, 7) + "/" + n.substring(0, 4) + " " + n.substring(11, 13) + ":" + n.substring(14, 16), raison, d));
            } catch (IOException | RuntimeException e) { System.err.println("Point ignoré : " + f); }
        } catch (IOException e) { System.err.println("Historique illisible : " + e.getMessage()); }
        l.sort(Comparator.comparing((Point q) -> q.fichier.getFileName().toString()).reversed());
        return l;
    }
    /* ---------- Les triches : la vraie progression est mise de côté à la première, hors de l'historique ---------- */
    private static final Path AVANT_TRICHES = FICHIER.resolveSibling("avant-triches.properties");
    static boolean garderAvantTriches() {
        if (DONNEES.containsKey("triche")) return true;
        try {
            Files.createDirectories(HISTORIQUE);
            ecrireDans(AVANT_TRICHES, copie());
        } catch (IOException e) { return false; }
        ecrire("triche", true);
        return true;
    }
    static boolean annulerTriches() {
        if (!DONNEES.containsKey("triche")) return false;
        try { remplacer(lireDans(AVANT_TRICHES), "Avant d'annuler les triches"); return true; }
        catch (IOException | IllegalArgumentException e) { return false; }   // (pas de copie : une sauvegarde trichée venue d'ailleurs)
    }
    static Properties copie() { Properties c = new Properties(); c.putAll(DONNEES); return c; }
    /** Remplace toute la progression ; l'état d'avant reste dans l'historique. */
    static void remplacer(Properties neuves, String raison) {
        point(raison);
        DONNEES.clear();
        DONNEES.putAll(neuves);
        aEcrire = true;
        sauver();
    }
    static void ecrireDans(Path fichier, Properties d) throws IOException {
        try (Writer w = Files.newBufferedWriter(fichier, StandardCharsets.UTF_8)) { d.store(w, "Zombie Shooter 2, version Java"); }
    }
    static Properties lireDans(Path fichier) throws IOException {
        Properties d = new Properties();
        try (Reader r = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) { d.load(r); }
        return d;
    }

    private Sauvegarde() { }
}
