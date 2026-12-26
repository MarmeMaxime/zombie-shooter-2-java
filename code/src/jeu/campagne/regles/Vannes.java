package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.*;
import jeu.base.Boite;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.monstres.Monstre;
import jeu.monstres.Patient;
import jeu.partie.Partie;
import jeu.persos.Joueur;

/** De l'eau à portée de tir : une balle dans la vanne la fait couler, et elle met un moment à se remplir. Le Patient zéro la craint. Au labo, ce sont
 *  des tuyaux, et tous les enragés reculent ; dans le désert du Classique, de vieilles bornes au bord des
 *  rails : un simple décor, jusqu'à ce qu'il arrive. */
public final class Vannes {
    private static final double LARGE = 105, DUREE = 2.6;
    private static final double[][] DESERT = { { 0.4, 300 }, { 0.56, 90 }, { 0.72, 178 } };   // part de la largeur, hauteur de la vanne
    private static final class Vanne { double x, y, coule, vide; }
    private final Partie p;
    private final double remplit;
    private final boolean bornes;
    private final List<Vanne> vannes = new ArrayList<>();
    private double eveil;             // les bornes se réveillent : de 0 à 1

    Vannes(Partie p, double remplit) { this.p = p; this.remplit = remplit; bornes = false; eveil = 1; }
    /** Celles du désert, le temps du combat. */
    public Vannes(Partie p) {
        this.p = p;
        remplit = p.hardcore ? 8 : 7;
        bornes = true;
        for (double[] q : DESERT) ajouter(q[0] * Monde.largeur, q[1]);
    }
    void ajouter(double x, double y) { Vanne t = new Vanne(); t.x = x; t.y = y; vannes.add(t); }

    private static Boite roue(Vanne t) { return new Boite(t.x - 15, t.y - 18, 30, 36); }
    private static boolean mouille(Vanne t, Monstre z) { return z.cx() > t.x - LARGE * Monde.echelleX && z.cx() < t.x + LARGE * Monde.echelleX; }
    private boolean pret(Vanne t) { return eveil >= 1 && t.coule <= 0 && t.vide <= 0; }

    /** L'eau tomberait sur le Patient zéro, et il ne l'est pas déjà. */
    private boolean atteint(Vanne t) { return p.boss instanceof Patient q && !q.trempe() && !q.fonce() && mouille(t, q); }

    public void maj(double dt) {
        if (eveil < 1 && (eveil += dt / 0.8) >= 1) Son.effet("pouvoirPret");
        for (Vanne t : vannes) {
            if (t.coule > 0 && (t.coule -= dt) <= 0) t.vide = remplit;
            else if (t.vide > 0 && (t.vide -= dt) <= 0) Son.effet("pouvoirPret");
        }
    }
    /** Après que les monstres ont avancé. */
    public void arroser(double dt) {
        for (Vanne t : vannes) if (t.coule > 0) for (Monstre z : p.monstres) {
            if (!mouille(t, z)) continue;
            if (z instanceof Patient q) { if (t.coule > DUREE - 0.5 && !q.fonce()) q.tremper(); }
            else if (!bornes && !z.espece.estBoss()) z.x += z.vitesseActuelle * 1.5 * Monde.echelleX * dt;   // les autres n'osent pas passer
        }
    }
    /** Ce tir ouvre une vanne, s'il ne touche pas quelqu'un avant elle. Dans le désert, il passe à travers celles qui ne serviraient à rien : pas d'eau gâchée. */
    public boolean ouvrir(Boite trajet, Monstre cible) {
        for (Vanne t : vannes) if (pret(t) && (!bornes || atteint(t)) && trajet.touche(roue(t)) && (cible == null || cible.silhouette().x() > t.x - 15)) {
            t.coule = DUREE;
            Son.effet("clang", 1.4);
            Son.effet("pschitt");
            return true;
        }
        return false;
    }

    /* ---------- Pour qui joue tout seul ---------- */
    private Vanne utile() {
        for (Vanne t : vannes) if (pret(t) && atteint(t) && p.boss.silhouette().x() > t.x - 15) return t;
        return null;
    }
    public double cible() { Vanne t = utile(); return t == null ? Double.NaN : t.y - Joueur.CANON_Y - 5; }
    public boolean tirUtile(double y) { Vanne t = utile(); return t != null && Math.abs(y - t.y) < 15; }

    /* ---------- Dessin ---------- */
    public void dessinerSol(Graphics2D g) {
        if (!bornes) for (Vanne t : vannes) if (t.coule > 0) { alpha(g, 0.8); for (int k = 0; k < 4; k++) Objet.dessiner(g, "flaque", t.x - 42 + (k % 2 == 0 ? -38 : 34), 110 + k * 76, 84, 26); alpha(g, 1); }
        if (bornes) for (Vanne t : vannes) {
            if (t.coule > 0) { alpha(g, 0.55); couleur(g, "#5a8aa8"); ovale(g, t.x, t.y + 20, 46, 9); alpha(g, 1); }
            borne(g, t.x, t.y);
            if (eveil >= 1) reveillee(g, t);
        }
    }
    public void dessinerDessus(Graphics2D g) {
        for (Vanne t : vannes) {
            double x = t.x, force = Math.min(1, Math.min(t.coule * 2, (DUREE - t.coule) * 5));
            if (bornes) { if (t.coule > 0) gerbe(g, t, force); continue; }
            if (t.coule > 0) {
                double l = LARGE * Monde.echelleX;
                alpha(g, 0.14 * force); rect(g, x - l, 74, 2 * l, Monde.HAUTEUR - 74, "#8ad0ff");
                alpha(g, 0.8 * force); Objet.dessiner(g, "jet" + (1 + (int) (p.horloge * 12) % 4), x - l, 70, 2 * l, Monde.HAUTEUR - 70);
                alpha(g, 1);
            }
            Objet.dessiner(g, "tuyau" + (t.coule > 0 ? 3 : t.vide > 0 ? 2 : 1), x - 28, 44, 56, 40);
            motif(g, x, 0, "-5,82,10," + (int) (t.y - 90) + ",10141c -4,82,8," + (int) (t.y - 90) + ",2a6a9a -3,82,2," + (int) (t.y - 90) + ",8ac8e8");   // la descente, jusqu'à sa vanne
            roue(g, t);
        }
    }
    /** Le décor : les mêmes bornes, endormies. */
    public static void dessinerBornes(Graphics2D g) { for (double[] q : DESERT) borne(g, q[0] * Monde.largeur, q[1]); }
    /** Une petite borne rouillée, couleur de sable, et sa vanne au bout. */
    private static void borne(Graphics2D g, double x, double y) {
        alpha(g, 0.25); couleur(g, "#000000"); ovale(g, x + 3, y + 20, 11, 3); alpha(g, 1);
        motif(g, Math.round(x), Math.round(y), "-6,16,12,4,4a3626 -5,16,10,2,7a5a3e -3,-2,6,18,4a3626 -2,-2,4,18,8a5e3e -2,-2,1,18,a87a52 -3,7,6,2,5e4530 -9,2,7,4,4a3626 -9,3,7,2,8a5e3e -10,3,3,6,4a3626 -5,-7,10,6,4a3626 -4,-6,8,4,7a5038 -1,-5,2,2,b0906a");
    }
    /** Le Patient zéro est là : la vanne rougit, et brille quand l'eau peut l'atteindre. */
    private void reveillee(Graphics2D g, Vanne t) {
        double x = t.x, y = t.y - 4;
        boolean prete = pret(t);
        couleur(g, "#2a1410"); contour(g, x, y, 8, 8, 5); couleur(g, prete ? "#e03a2a" : "#7a4a40"); contour(g, x, y, 8, 8, 3);
        rect(g, x - 7, y - 1, 14, 2, prete ? "#e03a2a" : "#7a4a40"); rect(g, x - 1, y - 7, 2, 14);
        if (t.vide > 0) { rect(g, x - 14, t.y + 25, 28, 4, "#14181c"); rect(g, x - 13, t.y + 26, 26 * (1 - t.vide / remplit), 2, "#5ac8ff"); }
        else if (prete && atteint(t)) { alpha(g, 0.7 + 0.25 * Math.sin(p.horloge * 8)); couleur(g, "#5ac8ff"); contour(g, x, y, 15, 15, 2.5); alpha(g, 1); }
    }
    /** L'eau jaillit de la borne et retombe tout autour. */
    private void gerbe(Graphics2D g, Vanne t, double force) {
        double l = LARGE * Monde.echelleX;
        java.awt.Color plein = new java.awt.Color(138, 208, 255, (int) (60 * force)), rien = new java.awt.Color(138, 208, 255, 0);
        g.setPaint(new java.awt.GradientPaint((float) (t.x - l), 0, rien, (float) t.x, 0, plein, true));   // jusqu'où elle mouille
        rect(g, t.x - l, 0, 2 * l, Monde.HAUTEUR);
        for (int k = 0; k < 90; k++) {
            double part = k * 0.618 % 1, sens = part * 2 - 1, q = (p.horloge * 1.5 + k * 0.377) % 1, arrivee = 30 + (k * 0.271 % 1) * 350;
            double x = t.x + sens * l * 0.95 * q, y = t.y - 6 + (arrivee - t.y) * q - 170 * q * (1 - q);
            alpha(g, force * (0.85 - 0.5 * q));
            rect(g, x, y, k % 3 == 0 ? 4 : 3, 5 + 4 * q, k % 4 == 0 ? "#ffffff" : "#8ad0ff");
        }
        for (int k = 0; k < 6; k++) { alpha(g, force * 0.8); rect(g, t.x - 5 + k * 2, t.y - 40 - 14 * Math.sin(p.horloge * 25 + k * 2), 2, 38 + 14 * Math.sin(p.horloge * 25 + k * 2), k % 2 == 0 ? "#ffffff" : "#8ad0ff"); }
        alpha(g, 1);
    }
    private void roue(Graphics2D g, Vanne t) {
        double x = t.x, y = t.y;
        String rouge = t.coule <= 0 && t.vide <= 0 ? "#e03a2a" : "#6a4040";
        couleur(g, "#10141c"); contour(g, x, y, 13, 13, 8); couleur(g, rouge); contour(g, x, y, 13, 13, 4);
        rect(g, x - 12, y - 2, 24, 4, rouge); rect(g, x - 2, y - 12, 4, 24, rouge); rect(g, x - 4, y - 4, 8, 8, "#c8d0d8");
        if (t.vide > 0) { rect(g, x - 24, y + 20, 48, 5, "#14181c"); rect(g, x - 23, y + 21, 46 * (1 - t.vide / remplit), 3, "#5ac8ff"); }
        else if (t.coule <= 0) { alpha(g, 0.35 + 0.25 * Math.sin(p.horloge * 5)); couleur(g, "#5ac8ff"); contour(g, x, y, 21, 21, 2); alpha(g, 1); }
    }
}
