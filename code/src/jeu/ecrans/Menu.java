package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import jeu.Fenetre;
import jeu.base.Images;
import jeu.boxe.BoxeADeux;
import jeu.boxe.Garderobe;
import jeu.boxe.Pugiliste;
import jeu.campagne.Campagne;
import jeu.modes.Duo;
import jeu.persos.Perso;
import jeu.persos.Tenue;

/** Ce que partagent les menus : le camp animé derrière, et Échap qui ramène au menu principal. */
public abstract class Menu implements Ecran {
    public final Fenetre f;
    private double t;

    public Menu(Fenetre f) { this.f = f; }
    /** La pièce du camp où se passe cet écran. */
    protected Lieu lieu() { return Lieu.TENTE; }
    @Override public void dessinerFond(Graphics2D g, double dt) { t += dt; Lieu l = lieu(); if (l == null) f.fond.dessiner(g, dt, f.perso, -FondMenu.recul()); else l.dessiner(g, t); }
    @Override public boolean calme() { return true; }
    @Override public void retour() { f.montrer(new MenuPrincipal(f)); }
    public final double temps() { return t; }
    /** À appeler par ceux qui dessinent eux-mêmes leur fond. */
    protected final void avancer(double dt) { t += dt; }

    /** La barre du haut d'un écran entier ; rend le y du contenu. */
    protected final double page(Ui ui, String titre) { return ui.page(titre, Ui.ROUGE, -1, this::retour); }

    /** Normal ou Hardcore, en deux onglets sur cette largeur. */
    final void difficultes(Ui ui, double x, double y, double l) {
        ui.onglet("Normal", "", x, y, (l - 8) / 2, 30, !f.hardcore, () -> f.difficulte(false));
        ui.onglet("Hardcore", "", x + (l + 8) / 2, y, (l - 8) / 2, 30, f.hardcore, () -> f.difficulte(true));
    }
    /** Un perso dans sa tenue, à l'arrêt ; en ombre s'il n'est pas encore au camp. */
    final void heros(Graphics2D g, Perso p, double x, double y, double taille) {
        Tenue tenue = Tenue.portee(p);
        if (Campagne.debloque(p)) Tenue.dessiner(g, tenue, Tenue.sprites(p, tenue).arret(), x, y, taille, 0, t);
        else { alpha(g, 0.7); image(g, Images.ombre(p.arret), x, y, taille, taille); alpha(g, 1); }
    }
    /** Le lieu d'une mission, recadré pour remplir ce rectangle : cadre dit quelle partie (0 à gauche, 1 à droite), zoom de combien on s'approche. */
    static void lieu(Graphics2D g, String mission, double x, double y, double l, double h, double cadre, double zoom) {
        BufferedImage v = Images.une("campagne/vignettes/" + mission);
        double sl = Math.min(v.getWidth(), v.getHeight() * l / h) / zoom, sh = sl * h / l, sx = (v.getWidth() - sl) * cadre, sy = (v.getHeight() - sh) * 0.4;
        Object avant = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        java.awt.Shape decoupe = g.getClip();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.clip(new java.awt.geom.Rectangle2D.Double(x, y, l, h));
        image(g, v, x - sx * l / sl, y - sy * h / sh, v.getWidth() * l / sl, v.getHeight() * h / sh);
        g.setClip(decoupe);
        if (avant != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, avant);
    }
    /** Le bas d'une image se fond dans son panneau. */
    static void fondu(Graphics2D g, double x, double y, double l, double h) {
        g.setPaint(new GradientPaint(0, (float) y, new Color(26, 26, 26, 0), 0, (float) (y + h), new Color(26, 26, 26, 255)));
        rect(g, x, y, l, h);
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
        BoxeADeux.enGarde(ui.g, p, Garderobe.tenue(BoxeADeux.cle(solo), i, p), x + 40, y + 22, 110, temps());
        if (BoxeADeux.choix()) fleches(ui, x + 10, y + 66, 170, () -> BoxeADeux.choisir(solo, i, -1), () -> BoxeADeux.choisir(solo, i, 1));
        ui.texte(p.nom.toUpperCase(), x + 95, y + 146, 16, true, Ui.BLANC);
        tenues(ui, BoxeADeux.cle(solo), i, p, x + 10, y + 155, 170);
    }
    /** Les deux flèches qui passent à un autre, de part et d'autre d'un perso. */
    static void fleches(Ui ui, double x, double y, double l, Runnable avant, Runnable apres) {
        ui.bouton("◀", x, y, 30, 36, 14, Ui.Style.CONTOUR, avant);
        ui.bouton("▶", x + l - 30, y, 30, 36, 14, Ui.Style.CONTOUR, apres);
    }
    /** La carte d'un des deux joueurs, à sa couleur. */
    static void carteDe(Ui ui, int i, String titre, double x, double y, double large, double haut) {
        ui.bloc(x, y, large, haut, Duo.COULEURS[i]);
        ui.texte(titre, x + 95, y + 21, 13, true, Duo.COULEURS[i]);
    }
    /** Ses touches, à droite de sa carte : l'action, puis la touche. */
    static void touchesDe(Ui ui, String[][] l, double x, double y, double large, double pas) {
        for (String[] t : l) {
            ui.ajuste(t[0], x, y, 11, false, large * 0.5, Ui.GRIS, -1);
            ui.ajuste(t[1], x + large, y, 12, true, large * 0.5 - 4, Ui.BLANC, 1);
            rect(ui.g, x, y + pas * 0.35, large, 1, "#333333");
            y += pas;
        }
    }

    /** Le titre en néon rouge, qui grésille de temps en temps. */
    public final void neon(Ui ui, String texte, double x, double y, double taille, double ecart, boolean blanc) {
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
