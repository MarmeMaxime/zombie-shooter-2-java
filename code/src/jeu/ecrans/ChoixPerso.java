package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import jeu.Fenetre;
import jeu.base.Donnees;
import jeu.campagne.Campagne;
import jeu.persos.Perso;
import jeu.persos.Tenue;
import jeu.progression.Progres;

/** Les quatre persos à gauche, celui qu'on regarde au milieu, ce qu'il sait faire à droite. */
public class ChoixPerso extends Menu {
    @Override protected Lieu lieu() { return Lieu.CASIERS; }
    private static final String[] LIEUX = { "c1m1", "c2m1", "c3m1", "c4m1" };   // chez chacun, là où son chapitre commence
    private Perso vu;                   // peut être un perso qui n'est pas encore au camp

    public ChoixPerso(Fenetre f) { super(f); vu = f.perso; }
    private void regarder(Perso p) { vu = p; if (Campagne.debloque(p)) f.choisir(p); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "PERSONNAGES"), x = ui.cx() - Ui.LARGE / 2;
        for (Perso p : Perso.values()) vignette(ui, p, x, y + p.ordinal() * 89, 150, 81);
        portrait(ui, x + 158, y);
        arme(ui, x + 392, y);
        pouvoir(ui, x + 392, y + 150);
        Donnees verrou = Campagne.debloque(vu) ? null : Campagne.condition(vu);
        if (verrou == null) {
            ui.parDefaut();
            ui.bouton("JOUER AVEC " + vu.nom.toUpperCase(), x + 392, y + 292, 376, 56, 19, Ui.Style.PLEIN, () -> MenuPrincipal.partir(f));
            return;
        }
        ui.bloc(x + 392, y + 292, 376, 56, "#8a6a1c");
        String t = "🔒 Campagne : réussir « " + verrou.texte("titre") + " » (chapitre " + (int) verrou.nombre("chapitre") + ", mission " + (int) verrou.nombre("numero") + ")";
        int n = lignes(ui.g, t, 352, police(12, true, 0));
        paragraphe(ui.g, t, x + 580, y + 332 - n * 8, 352, 15, police(12, true, 0), Ui.OR, 0);
    }
    private void vignette(Ui ui, Perso p, double x, double y, double l, double h) {
        boolean ouvert = Campagne.debloque(p), choisi = p == vu;
        ui.tuile(x, y, l, h, choisi, () -> regarder(p));
        heros(ui.g, p, x + 2, y + 8, 66);
        ui.ajuste(p.nom, x + 74, y + 38, 14, true, l - 80, !ouvert ? "#888888" : choisi ? Ui.OR : Ui.BLANC, -1);
        ui.ajuste(ouvert ? "Parties : " + Progres.compte(p, "parties") : "🔒", x + 74, y + 54, 10, false, l - 80, "#999999", -1);
    }
    private void portrait(Ui ui, double x, double y) {
        Graphics2D g = ui.g;
        boolean ouvert = Campagne.debloque(vu);
        ui.bloc(x, y, 226, 348, Ui.BORD);
        if (ouvert) lieu(g, LIEUX[vu.ordinal()], x + 1, y + 1, 224, 248, 0.75, 1.1); else rect(g, x + 1, y + 1, 224, 248, "#111111");
        g.setPaint(new RadialGradientPaint((float) x + 113, (float) y + 130, 170, new float[] { 0, 1 }, new Color[] { new Color(20, 20, 30, 50), new Color(10, 10, 14, 235) }));
        rect(g, x + 1, y + 1, 224, 248);
        teinte(g, 0, 0.35); ovale(g, x + 113, y + 236, 60, 9);
        heros(g, vu, x + 14, y + 36, 200);
        ui.texte(vu.nom.toUpperCase(), x + 113, y + 276, 21, true, Ui.BLANC);
        if (!ouvert) { ui.texte("🔒", x + 113, y + 318, 26, false, Ui.GRIS); return; }
        Tenue t = Tenue.portee(vu);
        ui.ajuste("Tenue : " + (t == null ? "par défaut" : t.nom()), x + 113, y + 293, 11, true, 206, t == null ? "#999999" : t.rarete().couleur, 0);
        ui.bouton("👕 Changer de tenue", x + 20, y + 307, 186, 28, 12, Ui.Style.CONTOUR, () -> f.montrer(new EcranVestiaire(f, this)));
    }
    /** Son arme en quatre jauges, avec les vrais chiffres du jeu : pleines, c'est le meilleur des quatre. */
    private void arme(Ui ui, double x, double y) {
        ui.bloc(x, y, 376, 142, Ui.BORD);
        ui.gauche(vu.nomArme, x + 16, y + 26, 15, true, Ui.ROUGE);
        double rapide = 0, bref = 9;
        int cibles = 0;
        for (Perso p : Perso.values()) { rapide = Math.max(rapide, p.vitesse); bref = Math.min(bref, p.delaiTir); cibles = Math.max(cibles, p.cibles()); }
        String[] noms = { "Vitesse", "Cadence", "Portée", "Cibles" };
        double[] v = { vu.vitesse / rapide, bref / vu.delaiTir, Math.min(1, vu.portee() / 800), vu.cibles() / (double) cibles };
        for (int i = 0; i < 4; i++) {
            double ly = y + 52 + i * 24;
            ui.ajuste(noms[i], x + 16, ly, 12, false, 82, Ui.GRIS, -1);
            for (int k = 0; k < 10; k++) rect(ui.g, x + 104 + k * 26, ly - 9, 22, 9, k < Math.round(v[i] * 10) ? Ui.ROUGE : "#333333");
        }
    }
    private void pouvoir(Ui ui, double x, double y) {
        Graphics2D g = ui.g;
        ui.bloc(x, y, 376, 134, Ui.BORD);
        ui.gauche("★ " + vu.pouvoir, x + 16, y + 25, 15, true, Ui.OR);
        int n = lignes(g, vu.descriptionPouvoir, 346, police(12, false, 0)) + lignes(g, vu.description, 346, police(12, false, 0));
        double pas = Math.min(15, 78.0 / n);   // (une langue plus bavarde se serre un peu)
        double suite = paragraphe(g, vu.descriptionPouvoir, x + 16, y + 45, 346, pas, police(12, false, 0), "#dddddd", -1);
        paragraphe(g, vu.description, x + 16, suite + 7, 346, pas, police(12, false, 0), Ui.GRIS, -1);
    }
}
