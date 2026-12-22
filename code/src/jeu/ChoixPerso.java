package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

class ChoixPerso extends Menu {
    ChoixPerso(Fenetre f) { super(f); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.9);
        double haut = ui.carte(720, 378, "CHOIX DU PERSONNAGE", 26), x = ui.cx() - 338, y = haut + 48;
        for (Perso q : Perso.values()) { carte(ui, q, x, y); x += 171.6; }
        ui.parDefaut();
        ui.bouton("VALIDER", ui.cx() - 338, haut + 331, 676, 40, 17.6, Ui.Style.PLEIN, this::retour);
    }
    private void carte(Ui ui, Perso q, double x, double y) {
        Graphics2D g = ui.g;
        Donnees verrou = Campagne.debloque(q) ? null : Campagne.condition(q);
        boolean survol = ui.zone(x, y, 161.5, 272, verrou == null, () -> f.choisir(q)) && verrou == null, choisi = q == f.perso;
        if (verrou != null) { verrouillee(ui, q, verrou, x, y); return; }
        AffineTransform avant = g.getTransform();
        if (survol) ui.grossir(x, y, 161.5, 272, 1.03);
        arrondi(g, x, y, 161.5, 272, 6, choisi ? Ui.ROUGE : "#444444");
        arrondi(g, x + 2, y + 2, 157.5, 268, 4, survol ? "#2c2c2c" : choisi ? "#3c1e1f" : "#222222");
        double m = x + 80.75;
        Tenue tenue = Tenue.portee(q);
        Tenue.dessiner(g, tenue, Tenue.sprites(q, tenue).arret(), m - 32, y + 9, 64, 0, temps());
        ui.texte(q.nom.toUpperCase(), m, y + 91, 16, true, Ui.BLANC);
        ui.texte(q.nomArme, m, y + 110.5, 12, true, Ui.ROUGE);
        String pouvoir = "★ " + q.pouvoir + " : " + q.descriptionPouvoir;
        int n = lignes(g, q.description, 146, police(12, false, 0)) + lignes(g, pouvoir, 146, police(12, false, 0));
        double interligne = Math.min(14.4, 134.0 / n);   // (une langue plus bavarde se serre un peu)
        double suite = paragraphe(g, q.description, m, y + 127.5, 146, interligne, police(12, false, 0), Ui.GRIS, 0);
        paragraphe(g, pouvoir, m, suite + 4, 146, interligne, police(12, false, 0), Ui.OR, 0);
        g.setTransform(avant);
    }
    /** Pas encore dans le camp : son ombre, et la mission à réussir. */
    private static void verrouillee(Ui ui, Perso q, Donnees m, double x, double y) {
        Graphics2D g = ui.g;
        double c = x + 80.75;
        alpha(g, 0.75);
        arrondi(g, x, y, 161.5, 272, 6, "#444444");
        arrondi(g, x + 2, y + 2, 157.5, 268, 4, "#222222");
        ui.texte(q.nom.toUpperCase(), c, y + 91, 16, true, Ui.BLANC);
        double suite = paragraphe(g, "🔒 Campagne : réussir « " + m.texte("titre") + " » (chapitre " + (int) m.nombre("chapitre") + ", mission " + (int) m.nombre("numero") + ")", c, y + 109, 150, 12.5, police(11, true, 0), "#ffb347", 0);
        alpha(g, 0.45);
        image(g, Images.ombre(q.arret), c - 32, y + 9, 64, 64);
        alpha(g, 0.34);
        ui.texte(q.nomArme, c, suite + 3, 12, true, Ui.ROUGE);
        suite = paragraphe(g, q.description, c, suite + 18, 150, 12.5, police(11, false, 0), Ui.GRIS, 0);
        paragraphe(g, "★ " + q.pouvoir, c, suite + 3, 150, 12.5, police(11, false, 0), Ui.OR, 0);
        alpha(g, 1);
    }
}
