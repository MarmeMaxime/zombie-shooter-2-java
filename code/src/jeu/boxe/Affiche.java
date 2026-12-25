package jeu.boxe;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.util.List;
import jeu.Fenetre;
import jeu.campagne.Decors;
import jeu.ecrans.Menu;
import jeu.ecrans.Ui;
import jeu.progression.Progres;

/** La vieille affiche au mur de la salle : pour qui a tout gagné sur le ring, et pour personne d'autre. */
public final class Affiche extends Menu {
    static final double L = 300, H = 400;
    private static final List<String> TOUS = List.of("diplome_ring", "du_vent", "bluffeur", "service_apres_vente", "ceinture", "insubordination");
    private static final String GANT = "3,0,10,1,2a0c0c 2,1,12,10,2a0c0c 0,5,3,6,2a0c0c 4,11,8,7,2a0c0c 3,1,10,9,a8281f 1,6,3,4,a8281f 4,2,4,2,d8584a 3,9,10,1,7a1a16 5,12,6,5,efe3c6 5,14,6,1,a8281f";
    private static final String SENS = "HHBBGDGD";
    private final Menu avant;

    public Affiche(Fenetre f, Menu avant) { super(f); this.avant = avant; }
    public static boolean permise() { return BoxeADeux.possible() && Progres.liste("succes").containsAll(TOUS); }
    @Override public void retour() { f.montrer(avant); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.86);
        double h = ui.h - 58, l = h * L / H;
        dessiner(ui.g, ui.cx() - l / 2, 10, l, 0);
        ui.parDefaut();
        ui.bouton("RETOUR", ui.cx() - 80, ui.h - 38, 160, 28, 14, Ui.Style.CONTOUR, this::retour);
    }
    /** Petite, de travers sur le mur ; un clic la rapproche. */
    public static void accrocher(Ui ui, double x, double y, double l, Runnable action) {
        boolean survol = ui.zone(x, y, l, l * H / L, true, action);
        dessiner(ui.g, x, y, l, survol ? 0 : -0.07);
    }

    private static void dessiner(Graphics2D g, double x, double y, double l, double angle) {
        AffineTransform droit = g.getTransform();
        g.translate(x + l / 2, y + l * H / L / 2); g.rotate(angle); g.scale(l / L, l / L); g.translate(-L / 2, -H / 2);
        Path2D papier = papier();
        g.translate(5, 6); teinte(g, 0, 0.45); g.fill(papier); g.translate(-5, -6);
        couleur(g, "#d6c08e"); g.fill(papier);
        java.awt.Shape tout = g.getClip();
        g.clip(papier);
        for (int k = 0; k < 90; k++) { teinte(g, k % 3 == 0 ? 0x6a4a20 : 0xf4e6bc, 0.10); double t = 3 + 9 * Decors.hasard(k * 1.7); rect(g, Math.round(Decors.hasard(k) * L), Math.round(Decors.hasard(k + 0.4) * H), t, t * 0.6); }
        teinte(g, 0x5a3a14, 0.16); ovale(g, 246, 330, 46, 38); ovale(g, 30, 60, 40, 30);
        teinte(g, 0x4a3010, 0.30); rect(g, 0, 199, L, 1.5); rect(g, 149, 0, 1.5, H);      // les plis
        teinte(g, 0xfff4d0, 0.35); rect(g, 0, 201, L, 1.5); rect(g, 151, 0, 1.5, H);
        g.setClip(tout);
        for (double[] c : new double[][] { { 22, 16 }, { L - 24, 14 } }) { couleur(g, "#3a3a40"); ovale(g, c[0], c[1], 4.5, 4.5); couleur(g, "#a8a8b0"); ovale(g, c[0] - 1, c[1] - 1, 2, 2); }

        paragraphe(g, "LA MÉTHODE DU CHAMPION", L / 2, 52, 220, 30, police(27, true, 1), "#8a1c16", 0);
        couleur(g, "#4a2c14"); rect(g, 36, 96, L - 72, 3); rect(g, 36, 101, L - 72, 1);
        for (int i = 0; i < 8; i++) gant(g, 54 + i % 4 * 64, i < 4 ? 142 : 210, SENS.charAt(i));
        texte(g, "B. A.", L / 2, 300, police(50, true, 2), "#2a1a10", 0, null);

        alpha(g, 0.6); texte(g, "Entrée des artistes", L / 2, 336, police(17, true, 1), "#4a2c14", 0, null); alpha(g, 1);
        for (int k = 0; k < 34; k++) {                                 // à moitié effacé
            couleur(g, k % 2 == 0 ? "#d6c08e" : "#cdb684");
            rect(g, 34 + Decors.hasard(k * 2.3) * 226, 323 + Decors.hasard(k * 5.1) * 14, 3 + 13 * Decors.hasard(k * 0.9), 1.6);
        }
        AffineTransform a = g.getTransform();                          // écrit à l'envers, comme dans un miroir
        g.translate(L / 2, 0); g.scale(-1, 1);
        texte(g, "Marche aussi pour les morts.", 0, 367, police(10.5, true, 0), "#5a3a1c", 0, null);
        g.setTransform(a);
        g.setTransform(droit);
    }
    /** Les bords déchirés, et un coin parti. */
    private static Path2D papier() {
        Path2D c = new Path2D.Double();
        c.moveTo(4, 3);
        for (int k = 1; k < 20; k++) c.lineTo(k * L / 20, 2 + 5 * Decors.hasard(k * 3.3));
        c.lineTo(L - 4, 4);
        for (int k = 1; k < 24; k++) c.lineTo(L - 2 - 6 * Decors.hasard(k * 4.7), k * 344 / 24.0);
        c.lineTo(L - 8, 346); c.lineTo(L - 24, 352); c.lineTo(L - 30, 368); c.lineTo(L - 46, 374); c.lineTo(L - 52, 392);
        for (int k = 16; k > 0; k--) c.lineTo(k * L / 20, H - 3 - 8 * Decors.hasard(k * 2.9));
        c.lineTo(4, H - 5);
        for (int k = 23; k > 0; k--) c.lineTo(2 + 6 * Decors.hasard(k * 6.1), k * H / 24);
        c.closePath();
        return c;
    }
    /** Un gant qui frappe par là, avec le vent du coup derrière lui. */
    private static void gant(Graphics2D g, double x, double y, char sens) {
        AffineTransform a = g.getTransform();
        g.translate(x, y);
        g.rotate(switch (sens) { case 'H' -> 0; case 'B' -> Math.PI; case 'G' -> -Math.PI / 2; default -> Math.PI / 2; });
        g.scale(2, 2);
        motif(g, -8, -13, GANT);
        couleur(g, "#6a4420");
        rect(g, -4.5, 6.5, 1.4, 3); rect(g, -0.7, 6.5, 1.4, 5); rect(g, 3.1, 6.5, 1.4, 3);
        g.setTransform(a);
    }
}
