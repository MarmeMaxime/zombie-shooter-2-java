package jeu.progression;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import jeu.base.Langue;
import jeu.base.Version;
import jeu.persos.Perso;

/** Les réglages et les records, dans un petit fichier texte du dossier de l'utilisateur. */
public final class Sauvegarde {
    private static final Path PREMIER = Path.of(System.getProperty("sauvegarde",
        System.getProperty("user.home") + "/.zombie-shooter-2/sauvegarde.properties"));
    /** Trois parties séparées. La première garde le fichier de toujours : une version plus ancienne du jeu la retrouve. */
    public static final int EMPLACEMENTS = 3;
    private static int emplacement = 1;
    private static Path FICHIER = PREMIER;
    private static final Properties DONNEES = new Properties();
    private static boolean aEcrire;

    public static void charger() {
        try { placer(Integer.parseInt(Files.readString(MARQUE).strip())); } catch (IOException | NumberFormatException e) { placer(1); }
        if (!Files.exists(FICHIER)) placer(1);
        lire();
    }
    private static void lire() {
        if (!Files.exists(FICHIER)) return;
        try (Reader r = Files.newBufferedReader(FICHIER, StandardCharsets.UTF_8)) { DONNEES.load(r); }
        catch (IOException | IllegalArgumentException e) { System.err.println("Sauvegarde illisible : " + e.getMessage()); DONNEES.clear(); }
        if (!DONNEES.isEmpty()) return;
        // Fichier abîmé ou vide : on le met de côté, et on repart du dernier point de restauration
        try { Files.copy(FICHIER, FICHIER.resolveSibling(emplacement == 1 ? "sauvegarde-abimee.properties" : "sauvegarde-abimee-" + emplacement + ".properties"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { System.err.println(e.getMessage()); }
        List<Point> points = points();
        if (!points.isEmpty()) { DONNEES.putAll(points.getFirst().donnees); aEcrire = true; }
    }
    public static Path erreurs() { return PREMIER.resolveSibling("erreurs.txt"); }
    /** Une erreur du jeu, avec la date, dans erreurs.txt à côté de la sauvegarde. */
    public static void noter(Throwable erreur) {
        erreur.printStackTrace();
        StringWriter t = new StringWriter();
        t.write("Version " + Version.ACTUELLE + ", " + System.getProperty("os.name") + "\n");
        erreur.printStackTrace(new PrintWriter(t));
        try {
            Files.createDirectories(FICHIER.toAbsolutePath().getParent());
            Files.writeString(erreurs(), LocalDateTime.now() + "\n" + t + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) { System.err.println(e.getMessage()); }
    }
    public static String lire(String cle, String defaut) { return DONNEES.getProperty(cle, defaut); }
    public static int nombre(String cle, int defaut) {
        try { return Integer.parseInt(lire(cle, "" + defaut)); } catch (NumberFormatException e) { return defaut; }
    }
    /** Change une valeur en mémoire ; sauver() l'écrira sur le disque. */
    public static void poser(String cle, Object valeur) {
        if (!String.valueOf(valeur).equals(DONNEES.setProperty(cle, String.valueOf(valeur)))) aEcrire = true;
    }
    /** Oublie tout ce qui commence ainsi. */
    public static void effacer(String debut) { DONNEES.keySet().removeIf(c -> c.toString().startsWith(debut)); aEcrire = true; }
    public static void ecrire(String cle, Object valeur) { poser(cle, valeur); sauver(); }
    /** Rend false si le fichier n'a pas pu être écrit. On écrit à côté, puis on remplace : une coupure ne peut pas abîmer la sauvegarde. */
    public static synchronized boolean sauver() {
        if (!aEcrire) return true;
        aEcrire = false;
        try {
            Files.createDirectories(FICHIER.toAbsolutePath().getParent());
            Path neuf = FICHIER.resolveSibling(FICHIER.getFileName() + ".tmp");
            try (Writer w = Files.newBufferedWriter(neuf, StandardCharsets.UTF_8)) { DONNEES.store(w, "Zombie Shooter 2, version Java"); }
            Files.move(neuf, FICHIER, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) { aEcrire = true; System.err.println("Sauvegarde impossible : " + e.getMessage()); }   // (on réessaiera)
        return !aEcrire;
    }

    /* ---------- Records, par perso, règles (normal, hardcore ou cafe) et mode ---------- */
    public static String cle(Perso perso, String regles, boolean vagues, String quoi) {
        return "record." + perso.name().toLowerCase() + "." + regles + (vagues ? ".vagues." : ".classique.") + quoi;
    }
    /** Garde la valeur si elle bat le record ; rend true dans ce cas. */
    public static boolean record(String cle, int valeur) {
        if (valeur <= nombre(cle, 0)) return false;
        poser(cle, valeur);
        return true;
    }

    /* ---------- Points de restauration : des copies datées, à côté de la sauvegarde ---------- */
    public record Point(Path fichier, String date, String raison, Properties donnees) { }
    private static Path HISTORIQUE = historique(1);
    private static Path historique(int n) { return PREMIER.resolveSibling(n == 1 ? "historique" : "historique-" + n); }
    private static final String RAISON = "point.raison";
    private static final int POINTS_MAX = 15;

    /** La partie de Vagues mise de côté : jamais dans une copie, sinon on pourrait la reprendre deux fois. */
    public static final String ATTENTE = "attente.";
    public static Properties sansAttente(Properties d) { d.keySet().removeIf(c -> c.toString().startsWith(ATTENTE)); return d; }

    public static void point(String raison) {
        sauver();
        Properties d = sansAttente(copie());
        List<Point> points = points();
        if (DONNEES.isEmpty() || !points.isEmpty() && points.getFirst().donnees.equals(d)) return;   // rien n'a changé
        try {
            garder(HISTORIQUE, d, raison);
            for (int i = POINTS_MAX - 1; i < points.size(); i++) Files.deleteIfExists(points.get(i).fichier);
        } catch (IOException e) { System.err.println("Point de restauration impossible : " + e.getMessage()); }
    }
    private static void garder(Path historique, Properties copie, String raison) throws IOException {
        copie.setProperty(RAISON, raison);
        Files.createDirectories(historique);
        ecrireDans(historique.resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS")) + ".properties"), copie);
    }

    /* ---------- Les emplacements : une partie chacun, avec son historique ; les réglages, eux, suivent le joueur ---------- */
    private static final java.util.regex.Pattern REGLAGE = java.util.regex.Pattern.compile("langue|son|volume\\..*|musique\\..*|pleinEcran|vibrations|conseils|confort|maj|versionVue|touche\\..*|duo\\.manette");
    private static final Path MARQUE = PREMIER.resolveSibling(racine() + "-emplacement.txt");   // celui de la dernière fois
    /** Le fichier que tient le jeu ouvert : à côté de la sauvegarde, pour que chacune ait le sien. */
    static Path verrou() { return PREMIER.resolveSibling(racine() + ".verrou"); }
    /** Traduit ce texte sans rien charger ni rien écrire : un autre jeu tient peut-être la sauvegarde. */
    static String dansSaLangue(String t) {
        try { String l = lireDans(PREMIER).getProperty("langue", "fr"); Langue.choisir(l.equals("en") || l.equals("es") ? l : "fr"); return Langue.traduire(t); }
        catch (IOException | RuntimeException e) { return t; }
    }
    private static String racine() { return PREMIER.getFileName().toString().replaceFirst("\\.properties$", ""); }
    private static Path fichier(int n) { return n == 1 ? PREMIER : PREMIER.resolveSibling(racine() + "-" + n + ".properties"); }
    private static void placer(int n) {
        emplacement = n >= 1 && n <= EMPLACEMENTS ? n : 1;
        FICHIER = fichier(emplacement);
        HISTORIQUE = historique(emplacement);
        AVANT_TRICHES = PREMIER.resolveSibling(emplacement == 1 ? "avant-triches.properties" : "avant-triches-" + emplacement + ".properties");
    }
    public static int emplacement() { return emplacement; }
    /** Ce que contient cet emplacement ; null s'il est libre. */
    public static Properties contenu(int n) {
        if (n == emplacement) return copie();
        if (!Files.exists(fichier(n))) return null;
        try { return lireDans(fichier(n)); } catch (IOException | IllegalArgumentException e) { return new Properties(); }   // (abîmé : pris quand même)
    }
    /** Passe à une autre partie, neuve si l'emplacement est libre. Rend false, sans rien changer, si celle en cours n'a pas pu être écrite. */
    public static boolean aller(int n) {
        if (n == emplacement || n < 1 || n > EMPLACEMENTS) return false;
        point("Avant de changer de partie");
        if (aEcrire) return false;
        Properties reglages = copie(), avant = copie();
        reglages.keySet().removeIf(c -> !REGLAGE.matcher(c.toString()).matches());
        int ancien = emplacement;
        placer(n);
        DONNEES.clear();
        lire();
        DONNEES.keySet().removeIf(c -> REGLAGE.matcher(c.toString()).matches());
        DONNEES.putAll(reglages);
        aEcrire = true;
        sauver();
        try {
            if (aEcrire) throw new IOException("emplacement " + n + " impossible à écrire");
            Files.writeString(MARQUE, "" + n);
            return true;
        } catch (IOException e) {
            System.err.println("Changement de partie impossible : " + e.getMessage());
            placer(ancien);
            DONNEES.clear();
            DONNEES.putAll(avant);
            aEcrire = false;
            return false;
        }
    }
    /** Libère un emplacement où l'on n'est pas ; ce qu'il contenait reste dans son historique. */
    public static boolean vider(int n) {
        if (n == emplacement || !Files.exists(fichier(n))) return false;
        try { garder(historique(n), sansAttente(lireDans(fichier(n))), "Avant de supprimer la partie"); Files.delete(fichier(n)); return true; }
        catch (IOException | IllegalArgumentException e) { return false; }
    }

    /** Du plus récent au plus ancien ; un fichier illisible est ignoré. */
    public static List<Point> points() {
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
    private static Path AVANT_TRICHES = FICHIER.resolveSibling("avant-triches.properties");
    public static boolean garderAvantTriches() {
        if (DONNEES.containsKey("triche")) return true;
        try {
            Files.createDirectories(HISTORIQUE);
            ecrireDans(AVANT_TRICHES, copie());
        } catch (IOException e) { return false; }
        ecrire("triche", true);
        return true;
    }
    public static boolean annulerTriches() {
        if (!DONNEES.containsKey("triche")) return false;
        try { remplacer(lireDans(AVANT_TRICHES), "Avant d'annuler les triches"); return true; }
        catch (IOException | IllegalArgumentException e) { return false; }   // (pas de copie : une sauvegarde trichée venue d'ailleurs)
    }
    public static Properties copie() { Properties c = new Properties(); c.putAll(DONNEES); return c; }
    /** Remplace toute la progression ; l'état d'avant reste dans l'historique, et la partie de Vagues mise de côté reste la même. */
    public static void remplacer(Properties neuves, String raison) {
        point(raison);
        Properties attente = copie();
        attente.keySet().removeIf(c -> !c.toString().startsWith(ATTENTE));
        DONNEES.clear();
        DONNEES.putAll(sansAttente(neuves));
        DONNEES.putAll(attente);
        aEcrire = true;
        sauver();
    }
    public static void ecrireDans(Path fichier, Properties d) throws IOException {
        try (Writer w = Files.newBufferedWriter(fichier, StandardCharsets.UTF_8)) { d.store(w, "Zombie Shooter 2, version Java"); }
    }
    public static Properties lireDans(Path fichier) throws IOException {
        Properties d = new Properties();
        try (Reader r = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) { d.load(r); }
        return d;
    }

    private Sauvegarde() { }
}
