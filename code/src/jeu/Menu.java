package jeu;

import static jeu.Dessin.*;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/** Ce que partagent les menus : le camp animé derrière, et Échap qui ramène au menu principal. */
abstract class Menu implements Ecran {
    final Fenetre f;
    private double t;

    Menu(Fenetre f) { this.f = f; }
    @Override public void dessinerFond(Graphics2D g, double dt) { t += dt; f.fond.dessiner(g, dt, f.perso); }
    @Override public void retour() { f.montrer(new MenuPrincipal(f)); }
    final double temps() { return t; }

    /** Normal ou Hardcore, sur la largeur d'une carte de combat. */
    final void difficultes(Ui ui, double x, double y) {
        ui.bouton("Normal", x, y, 294, 28, 14, f.hardcore ? Ui.Style.CONTOUR : Ui.Style.PLEIN, () -> f.difficulte(false));
        ui.bouton("Hardcore", x + 302, y, 294, 28, 14, f.hardcore ? Ui.Style.PLEIN : Ui.Style.CONTOUR, () -> f.difficulte(true));
    }
    /** De quoi changer la tenue d'un boxeur, pour ce coin du ring ; rien s'il n'en a qu'une. */
    static void tenues(Ui ui, String ring, int coin, Pugiliste p, double x, double y, double l) {
        if (Garderobe.choix(p).size() < 2) return;
        ui.bouton("◀", x, y, 24, 24, 10, Ui.Style.DISCRET, () -> Garderobe.changer(ring, coin, p, -1));
        ui.bouton("▶", x + l - 24, y, 24, 24, 10, Ui.Style.DISCRET, () -> Garderobe.changer(ring, coin, p, 1));
        Tenue t = Garderobe.tenue(ring, coin, p);
        String nom = t == null ? "Par défaut" : t.nom();
        java.awt.Font police = police(11.5, true, 0);
        boolean court = lignes(ui.g, nom, l - 54, police) == 1;
        if (!court) police = police(9.8, true, 0);                       // les longs, en deux petites lignes
        paragraphe(ui.g, nom, x + l / 2, (court ? 21 : 20.5) + y - 5 * lignes(ui.g, nom, l - 54, police), l - 54, 10, police, t == null ? "#cccccc" : t.rarete().couleur, 0);
    }
    /** Le boxeur d'un côté, à gauche de sa carte : qui, et dans quelle tenue. */
    final void boxeurDe(Ui ui, boolean solo, int i, Pugiliste p, double x, double y) {
        BoxeADeux.enGarde(ui.g, p, Garderobe.tenue(BoxeADeux.cle(solo), i, p), x + 38, y + 20, 84, temps());
        ui.texte(p.nom.toUpperCase(), x + 80, y + 111, 15, true, Ui.BLANC);
        if (BoxeADeux.choix()) {
            ui.bouton("◀", x + 12, y + 118, 64, 24, 14, Ui.Style.CONTOUR, () -> BoxeADeux.choisir(solo, i, -1));
            ui.bouton("▶", x + 84, y + 118, 64, 24, 14, Ui.Style.CONTOUR, () -> BoxeADeux.choisir(solo, i, 1));
        }
        tenues(ui, BoxeADeux.cle(solo), i, p, x + 12, y + 148, 136);
    }
    /** La carte d'un des deux joueurs, à sa couleur. */
    static void carteDe(Ui ui, int i, String titre, double x, double y, double large, double haut) {
        arrondi(ui.g, x, y, large, haut, 6, Duo.COULEURS[i]);
        arrondi(ui.g, x + 2, y + 2, large - 4, haut - 4, 4, "#222222");
        ui.texte(titre, x + 80, y + 21, 13, true, Duo.COULEURS[i]);
    }

    /** Le titre en néon rouge, qui grésille de temps en temps. */
    final void neon(Ui ui, String texte, double x, double y, double taille, double ecart, boolean blanc) {
        Graphics2D g = ui.g;
        Font police = police(taille, true, ecart);
        AffineTransform avant = g.getTransform();
        double q = t % 5 / 5, creux = Math.max(0, 1 - Math.abs(q - 0.20) / 0.02), saut = Math.max(0, 1 - Math.abs(q - 0.63) / 0.01), ombre = taille > 50 ? 4 : 3;
        alpha(g, 1 - 0.6 * creux - 0.3 * saut);
        g.translate(-3 * creux + 4 * saut, 0);
        lueur(g, texte, x, y, police, "#ff0000", 12);
        texte(g, texte, x + ombre, y + ombre, police, blanc ? "#8a0000" : "#3a0000", 0, null);
        if (!blanc) texte(g, texte, x - ombre / 2 + 0.5, y - ombre / 2 + 0.5, police, "#000000", 0, null);
        texte(g, texte, x, y, police, blanc ? "#ffffff" : "#ff2a2a", 0, null);
        alpha(g, 1);
        g.setTransform(avant);
    }
}
