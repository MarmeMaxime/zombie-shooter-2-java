package jeu.poker;

import java.util.Arrays;
import java.util.List;
import jeu.campagne.Campagne;
import jeu.partie.Triche;
import jeu.persos.Perso;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Les points de chacun, gardés dans la sauvegarde. Ce qui est misé n'est plus à personne tant que la main n'est pas finie : fermer le jeu ne le rend pas. */
public final class Bourses {
    public static final int POINTS_PAR_CRANE = 10, PLAFOND = 5000;
    private static final int REGAIN = 1000;
    private static final String TABLE = "poker.table", VIRE = "poker.vire", PRISES = "poker.prises";

    /** Avec une triche, on joue pour rien. */
    public static boolean pourDeVrai() { return !Triche.actives(); }
    /** La table est là quand Brutus arrive au camp. */
    public static boolean ouverte() { return Campagne.debloque(Perso.BRUTUS); }
    public static boolean vire() { return Progres.compte(VIRE) > 0; }
    static void virer() { Sauvegarde.poser(VIRE, 1); }
    /** Combien de fois on s'est fait prendre depuis la dernière partie : se lever ne l'efface pas. */
    static int prises() { return pourDeVrai() ? Progres.compte(PRISES) : 0; }
    static void prise() { if (pourDeVrai()) Sauvegarde.poser(PRISES, Progres.compte(PRISES) + 1); }

    /** Le Sergent, et tous les persos du camp sauf celui qu'on joue. */
    static List<Caractere> adversaires(Perso joueur) { return Arrays.stream(Caractere.values()).filter(c -> c.perso == null || c.perso != joueur && Campagne.debloque(c.perso)).toList(); }

    private static String cle(Caractere c) { return "poker.bourse." + c.name().toLowerCase(); }
    static int de(Caractere c) { return pourDeVrai() ? Math.min(PLAFOND, Sauvegarde.nombre(cle(c), PLAFOND)) : PLAFOND; }

    /** On s'assoit : les crânes deviennent des points. */
    static void asseoir(int cranes) { Progres.plus("cranes", -cranes); Sauvegarde.poser(TABLE, cranes * POINTS_PAR_CRANE); Sauvegarde.sauver(); }
    /** Ce que chacun a devant lui en ce moment. */
    static void garder(Partie t) {
        Sauvegarde.poser(TABLE, t.joueur.points);
        for (Siege s : t.adversaires()) Sauvegarde.poser(cle(s.qui), Math.min(PLAFOND, s.points + s.mise));
        Sauvegarde.sauver();
    }
    /** Les points encore sur la table redeviennent des crânes : en partant, ou au lancement si on avait fermé le jeu assis. Rend combien. */
    public static int rendre() {
        int n = Progres.compte(TABLE) / POINTS_PAR_CRANE;
        if (Progres.compte(TABLE) == 0) return 0;
        Progres.plus("cranes", n);
        Sauvegarde.poser(TABLE, 0);
        Progres.verifierSucces();
        Sauvegarde.sauver();
        return n;
    }
    /** Une partie ou une mission est finie : ils ont regagné un peu, et on oublie qu'on nous a mis dehors. */
    public static void regagner() {
        for (Caractere c : Caractere.values()) if (Sauvegarde.nombre(cle(c), PLAFOND) < PLAFOND) Sauvegarde.poser(cle(c), Math.min(PLAFOND, Sauvegarde.nombre(cle(c), PLAFOND) + REGAIN));
        if (vire()) Sauvegarde.poser(VIRE, 0);
        if (Progres.compte(PRISES) > 0) Sauvegarde.poser(PRISES, 0);
    }
    private Bourses() { }
}
