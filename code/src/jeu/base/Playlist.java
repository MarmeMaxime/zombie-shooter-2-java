package jeu.base;

import java.util.*;

/** Les musiques des parties. Le Hardcore a deux playlists au choix ; si le joueur en a coché dans le jukebox, ce sont elles qui passent. */
public enum Playlist {
    NORMALE("NORMAL", "musiques/", 0, "normal", "Le Thème", "siege", "Le Siège", "traque", "La Traque", "rempart", "Le Rempart", "percee", "La Percée", "horde", "La Horde", "cendres", "Les Cendres", "aube", "L'Aube", "eclipse", "L'Éclipse", "ouragan", "L'Ouragan"),
    HARDCORE("HARDCORE", "hardcore_gamer", 0.05, "_music", "Kiss Me Again!", "2", "Shukusei!!", "3", "Bad Boy", "4", "Bumble Bee", "5", "Rasputin",
        "6", "How Do You Do", "7", "Take a Hint", "8", "Corneria", "9", "Megalovania", "10", "Smooth Criminal"),
    EUROBEAT("HARDCORE ALTERNATIF", "eurobeat/", 0.042, "normal", "Le Thème", "siege", "Le Siège", "traque", "La Traque", "rempart", "Le Rempart", "percee", "La Percée", "horde", "La Horde", "cendres", "Les Cendres", "aube", "L'Aube", "eclipse", "L'Éclipse", "ouragan", "L'Ouragan");

    /** Une musique : son fichier, son titre, et de combien la monter pour qu'elles s'entendent toutes aussi fort (volume perçu, mesuré). */
    public record Morceau(String fichier, String titre, double volume) { }

    public final String nom;
    public final List<Morceau> morceaux;
    Playlist(String nom, String debut, double volume, String... liste) {
        this.nom = nom;
        List<Morceau> l = new ArrayList<>();
        for (int i = 0; i < liste.length; i += 2) l.add(new Morceau(debut + liste[i], liste[i + 1], volume(debut + liste[i], volume)));
        morceaux = List.copyOf(l);
    }
    private static double volume(String fichier, double defaut) {
        return switch (fichier) {
            case "musiques/normal", "musiques/horde" -> 1.55;
            case "musiques/siege" -> 1.76;
            case "musiques/traque" -> 1.48;
            case "musiques/rempart" -> 1.38;
            case "musiques/percee" -> 1.35;
            case "musiques/cendres" -> 1.51;
            case "musiques/aube" -> 1.53;
            case "musiques/eclipse", "musiques/ouragan" -> 1.45;
            case "hardcore_gamer5" -> 0.0825;
            default -> defaut;
        };
    }

    /** Celles des boss ne sont dans aucune playlist ; elles sont à peine plus fortes que les autres. */
    static Morceau duBoss(String nom, boolean alternatif) {
        if (alternatif) return new Morceau("boss/eurobeat/" + nom, "", nom.equals("mastodonte") ? 0.048 : 0.0467);
        return new Morceau("boss/" + nom, "", switch (nom) { case "mastodonte" -> 1.73; case "ferrailleur", "patient" -> 1.61; default -> 1.54; });
    }

    /* ---------- Les choix du joueur ---------- */
    private static volatile boolean eurobeat;                    // la playlist du Hardcore
    private static volatile Set<String> jukebox = Set.of();      // les fichiers cochés ; vide : les playlists habituelles

    public static boolean eurobeat() { return eurobeat; }
    public static void eurobeat(boolean oui) { eurobeat = oui; }
    public static int cochees() { return jukebox.size(); }
    public static boolean cochee(Morceau m) { return jukebox.contains(m.fichier); }
    public int cocheesIci() { return (int) morceaux.stream().filter(Playlist::cochee).count(); }
    public static void cocher(Collection<Morceau> l, boolean oui) {
        Set<String> s = new TreeSet<>(jukebox);
        for (Morceau m : l) if (oui) s.add(m.fichier); else s.remove(m.fichier);
        jukebox = Set.copyOf(s);
    }
    /** Le jukebox en une ligne, pour la sauvegarde ; à la lecture, ce qui n'existe pas est oublié. */
    public static String ecrire() { return String.join(",", new TreeSet<>(jukebox)); }
    public static void lire(String ligne) {
        Set<String> s = new HashSet<>(List.of(ligne.split(",")));
        jukebox = Set.of();
        for (Playlist p : values()) cocher(p.morceaux.stream().filter(m -> s.contains(m.fichier)).toList(), true);
    }

    /** Ce qui peut passer dans une partie de cette difficulté ("normal" ou "hardcore") ; vide pour les autres ambiances. */
    static List<Morceau> possibles(String ambiance) {
        if (!ambiance.equals("normal") && !ambiance.equals("hardcore")) return List.of();
        if (!jukebox.isEmpty()) return Arrays.stream(values()).flatMap(p -> p.morceaux.stream()).filter(Playlist::cochee).toList();
        return (ambiance.equals("normal") ? NORMALE : eurobeat ? EUROBEAT : HARDCORE).morceaux;
    }
}
