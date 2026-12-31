package jeu.partie;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Le monstre qui a pris la dernière vie revient dans les parties d'après, en Classique ou en Vagues, tant qu'on ne l'a pas abattu.
 *  Il n'est ni plus fort, ni en plus : c'est le premier de son espèce à venir de lui-même qui porte son nom. */
public final class Vengeance {
    private static final String QUI = "vengeance.espece", FOIS = "vengeance.fois";
    private static final int CRANES = 5;
    private static final double DUREE = 1.8;
    private final Partie p;
    private Monstre cible;
    private double x, y, age = 99;

    Vengeance(Partie p) { this.p = p; }

    /** L'espèce à retrouver, ou null. */
    public static Espece attendue() {
        try { return Espece.valueOf(Sauvegarde.lire(QUI, "")); } catch (IllegalArgumentException e) { return null; }
    }
    /** Combien de fois de suite il nous a eus. */
    public static int fois() { return Math.max(1, Sauvegarde.nombre(FOIS, 1)); }

    void arrive(Monstre z) {
        if (z.espece == attendue() && p.suivi.actif && !p.monstres.contains(cible)) cible = z;
    }
    void abattu(Monstre z) {
        if (z != cible) return;
        cible = null;
        if (!p.suivi.actif) return;
        Sauvegarde.effacer("vengeance.");
        Progres.plus("cranes", CRANES);
        x = z.cx(); y = z.y; age = 0;
        Son.effet("pouvoirPret");
    }
    /** On vient de mourir de sa main. */
    void perdu(Espece par) {
        if (par == null || !p.suivi.actif) return;
        Sauvegarde.poser(FOIS, par == attendue() ? fois() + 1 : 1);
        Sauvegarde.poser(QUI, par.name());
    }
    void maj(double dt) { age += dt; }

    void dessiner(Graphics2D g) {
        if (cible != null && p.monstres.contains(cible) && !cible.sousTerre() && cible.cx() < Monde.largeur) {
            String t = fois() < 2 ? "Ton tueur" : "Ton tueur : " + fois() + " à 0";
            etiquette(g, t, cible.cx(), Math.max(58, cible.y - 11), 11, "#ff8a7a", true);
        }
        if (age >= DUREE) return;
        alpha(g, Math.min(1, (DUREE - age) / 0.5));
        double h = Math.max(74, y - 22 * Math.min(1, age / 0.4));
        etiquette(g, "VENGEANCE !", x, h, 20, "#ffd700", false);
        etiquette(g, "+" + CRANES + " 💀", x, h + 16, 12, "#ffffff", false);
        alpha(g, 1);
    }
    /** Jamais coupée par le bord de l'écran. */
    private static void etiquette(Graphics2D g, String t, double x, double y, double taille, String c, boolean fond) {
        var f = police(taille, true, 0);
        double demi = largeur(g, t, f) / 2 + 5;
        x = Monde.borner(x, demi, Math.max(demi, Monde.largeur - demi));
        if (fond) rect(g, x - demi, y - 11, 2 * demi, 15, "#1a1012");
        texte(g, t, x, y, f, c, 0, fond ? null : "#000000");
    }
}
