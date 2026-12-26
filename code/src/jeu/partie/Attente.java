package jeu.partie;

import java.util.*;
import java.util.stream.Collectors;
import jeu.monstres.Espece;
import jeu.persos.Perso;
import jeu.progression.Sauvegarde;

/** La partie de Vagues laissée à la boutique, pour plus tard : une seule par emplacement de sauvegarde, effacée dès qu'on la reprend. */
public final class Attente {
    private static final String DEBUT = Sauvegarde.ATTENTE;
    /** Une partie reprise, le record qu'elle avait à battre et ceux qu'elle a déjà battus. */
    public record Reprise(Partie partie, int recordAvant, String record) { }

    public static boolean existe() { return vague() > 0 && perso() != null; }
    public static int vague() { return Sauvegarde.nombre(DEBUT + "vague", 0); }
    public static int nombre(String quoi) { return Sauvegarde.nombre(DEBUT + quoi, 0); }
    public static Perso perso() { return valeur(Perso.class, lire("perso")); }
    public static double temps() { return decimal("temps"); }
    /** normal, hardcore ou cafe. */
    public static String regles() { return lire("regles"); }
    public static void effacer() { Sauvegarde.effacer(DEBUT); Sauvegarde.sauver(); }

    /** Met cette partie de côté ; rend false, sans rien garder, si le fichier n'a pas pu être écrit. */
    public static boolean garder(Partie p, int recordAvant, String record) {
        Sauvegarde.effacer(DEBUT);
        poser("perso", p.joueur.perso.name());
        poser("regles", p.regles());
        poser("score", p.score); poser("gagnes", p.gagnes); poser("vies", p.vies); poser("perdues", p.viesPerdues); poser("prix", p.prixVie); poser("boss", p.bossApparus);
        poser("temps", p.temps); poser("y", p.joueur.y); poser("charge", p.pouvoir.charge); poser("abattus", p.joueur.victimes);
        poser("victimes", p.victimes.entrySet().stream().map(e -> e.getKey().name() + ":" + e.getValue()).collect(Collectors.joining(",")));
        poser("courbe", joindre(p.courbe)); poser("pas", p.pasCourbe);
        poser("actif", p.suivi.actif); poser("sansDegat", p.suivi.debutSansDegat());
        poser("succes", String.join("|", p.suivi.succes)); poser("defis", String.join("|", p.suivi.defis));
        poser("recordAvant", recordAvant); poser("record", record);
        p.vagues.garder();
        poser("vague", p.vagues.numero);
        if (Sauvegarde.sauver()) return true;
        Sauvegarde.effacer(DEBUT);
        return false;
    }
    /** Rend la partie en attente, et l'efface : pas de deuxième chance. Null si elle est illisible. */
    public static Reprise reprendre() {
        try {
            boolean cafe = regles().equals("cafe");
            Partie p = new Partie(perso(), regles().equals("hardcore"), true, cafe);
            p.score = nombre("score"); p.gagnes = nombre("gagnes"); p.vies = nombre("vies"); p.viesPerdues = nombre("perdues"); p.prixVie = nombre("prix"); p.bossApparus = nombre("boss");
            p.temps = decimal("temps");
            p.joueur.victimes = nombre("abattus");
            for (String v : liste("victimes", ",")) { String[] m = v.split(":"); Espece e = valeur(Espece.class, m[0]); if (e != null) p.victimes.put(e, Integer.parseInt(m[1])); }
            for (String v : liste("courbe", ",")) p.courbe.add(Integer.parseInt(v));
            p.pasCourbe = Math.max(1, decimal("pas"));
            p.suivi.reprendre(Boolean.parseBoolean(lire("actif")), decimal("sansDegat"), liste("succes", "\\|"), liste("defis", "\\|"));
            p.vagues.reprendre(vague());
            p.joueur.y = decimal("y");
            p.pouvoir.charge = Math.min(p.pouvoir.requis(), nombre("charge"));
            p.ageBandeau = 9;
            return new Reprise(p, nombre("recordAvant"), lire("record"));
        } catch (RuntimeException e) { Sauvegarde.noter(e); return null; }
        finally { effacer(); }
    }

    /* ---------- Pour les Vagues, qui rangent leurs affaires ici ---------- */
    static void poser(String quoi, Object valeur) { Sauvegarde.poser(DEBUT + quoi, valeur); }
    static String lire(String quoi) { return Sauvegarde.lire(DEBUT + quoi, ""); }
    static double decimal(String quoi) { return Double.parseDouble(lire(quoi)); }
    static List<String> liste(String quoi, String separateur) { String t = lire(quoi); return t.isEmpty() ? List.of() : List.of(t.split(separateur)); }
    static String joindre(Collection<?> l) { return l.stream().map(String::valueOf).collect(Collectors.joining(",")); }
    /** La valeur de ce nom, ou null (une version plus récente du jeu a pu en changer). */
    static <T extends Enum<T>> T valeur(Class<T> type, String nom) { for (T v : type.getEnumConstants()) if (v.name().equals(nom)) return v; return null; }

    private Attente() { }
}
