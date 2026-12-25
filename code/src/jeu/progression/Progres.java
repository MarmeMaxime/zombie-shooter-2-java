package jeu.progression;

import java.util.stream.Stream;
import java.util.*;
import jeu.base.Monde;
import jeu.monstres.Espece;
import jeu.persos.Perso;

/** Tout ce que le joueur a accompli : ses compteurs, ses crânes, ses succès et ses défis (gardés dans la sauvegarde). */
public final class Progres {
    /** Les messages à montrer en haut de l'écran, l'un après l'autre. */
    public static final Deque<String> ANNONCES = new ArrayDeque<>();
    public static boolean presse;                 // la première n'attend pas que celle à l'écran ait fini

    /* ---------- Compteurs, pour tout le monde ou pour un perso ---------- */
    public static String cle(Perso p, String quoi) { return "perso." + p.name().toLowerCase() + "." + quoi; }
    public static int compte(String quoi) { return Sauvegarde.nombre(quoi, 0); }
    public static int compte(Perso p, String quoi) { return compte(cle(p, quoi)); }
    public static void plus(String quoi, int combien) { Sauvegarde.poser(quoi, (int) Monde.borner((double) compte(quoi) + combien, 0, Integer.MAX_VALUE)); }   // (un trop grand nombre ne repart pas de zéro)
    public static void auMoins(String quoi, int valeur) { if (valeur > compte(quoi)) Sauvegarde.poser(quoi, valeur); }
    public static int meilleur(String quoi) { return Math.max(compte(quoi + ".normal"), compte(quoi + ".hardcore")); }
    public static int meilleur(Perso p, String quoi) { return meilleur(cle(p, quoi)); }

    public static int tues(Espece e) { return compte("tues." + e.id()); }
    public static int tues(Perso p, Espece e) { return compte(p, "tues." + e.id()); }
    public static int totalTues() { return Arrays.stream(Espece.values()).mapToInt(Progres::tues).sum(); }
    static int bossDifferents() { return (int) Arrays.stream(Espece.BOSS).filter(b -> tues(b) > 0).count(); }
    static int meilleureVague(Perso p) { return Stream.of("normal", "hardcore", "cafe").mapToInt(r -> compte(Sauvegarde.cle(p, r, true, "vague"))).max().getAsInt(); }
    /** Les missions réussies d'un chapitre, dans l'une de ces difficultés. */
    public static int chapitre(int n, String... modes) {
        int total = 0;
        for (int m = 1; m <= 5; m++) for (String mode : modes) if (compte("campagne.c" + n + "m" + m + "." + mode) > 0) { total++; break; }
        return total;
    }

    /* ---------- Listes d'identifiants, séparés par des virgules ---------- */
    public static Set<String> liste(String cle) {
        String t = Sauvegarde.lire(cle, "");
        return t.isEmpty() ? Set.of() : new LinkedHashSet<>(Arrays.asList(t.split(",")));
    }
    /** Rend true si c'est nouveau. */
    public static boolean ajouter(String cle, String id) {
        Set<String> l = new LinkedHashSet<>(liste(cle));
        if (!l.add(id)) return false;
        Sauvegarde.poser(cle, String.join(",", l));
        return true;
    }
    public static void retirer(String cle, String id) {
        Set<String> l = new LinkedHashSet<>(liste(cle));
        if (l.remove(id)) Sauvegarde.poser(cle, String.join(",", l));
    }

    /* ---------- Récompenses ---------- */
    public static void annoncer(String texte) { ANNONCES.add(texte); }
    /** Tout de suite, devant les autres. */
    public static void annoncerVite(String texte) { ANNONCES.addFirst(texte); presse = true; }

    /** Donne les succès mérités ; rend leurs noms. */
    public static List<String> verifierSucces() {
        List<String> noms = new ArrayList<>();
        Set<String> obtenus = liste("succes");
        for (Succes s : Succes.visibles()) {
            if (obtenus.contains(s.id()) || s.valeur().getAsInt() < s.objectif()) continue;
            ajouter("succes", s.id());
            plus("cranes", s.recompense());
            annoncer("🏆 Succès débloqué : " + s.nom() + s.gain() + " · titre « " + s.titre() + " »");
            noms.add(s.nom());
        }
        if (!noms.isEmpty()) Sauvegarde.sauver();
        return noms;
    }
    /** Même chose pour les défis de ce perso. */
    public static List<String> verifierDefis(Perso p) {
        List<String> noms = new ArrayList<>();
        for (Defi d : Defi.de(p)) {
            if (d.reussi() || d.valeur() < d.objectif()) continue;
            ajouter("defis", d.id());
            plus("cranes", d.recompense());
            annoncer("🎯 Défi réussi (" + p.nom + ") : " + d.nom() + " · +" + d.recompense() + " 💀");
            noms.add(d.nom());
        }
        if (!noms.isEmpty()) Sauvegarde.sauver();
        return noms;
    }
    public static String titre() {
        String id = Sauvegarde.lire("titre", "");
        for (Succes s : Succes.LISTE) if (s.id().equals(id) && s.obtenu()) return s.titre();
        return "";
    }

    private Progres() { }
}
