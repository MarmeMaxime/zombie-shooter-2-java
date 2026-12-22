package jeu;

import java.awt.Graphics2D;

/** Un écran dont le milieu défile (à la molette, ou en descendant au clavier) : succès, défis, bestiaire, stats. */
abstract class EcranListe extends Menu {
    double defile;
    private double fond = Double.MAX_VALUE;   // jusqu'où on peut défiler

    EcranListe(Fenetre f) { super(f); }
    @Override public void molette(double crans) { defile += crans * 45; }

    /** Dessine le contenu à partir de ce y ; rend sa hauteur. */
    abstract double contenu(Ui ui, double x, double y, double l);

    final void liste(Ui ui, double x, double y, double l, double h) {
        ui.debutListe(x, y, l, h);
        double hauteur = contenu(ui, x, y - defile, l - 9);
        defile = ui.finListe(x + l, y, h, hauteur, defile);
    }
    final void onglet(Ui ui, String t, double x, double y, double l, boolean actif, Runnable action) {
        Graphics2D g = ui.g;
        boolean survol = ui.zone(x, y, l, 28.7, true, action);
        if (actif) Dessin.rect(g, x, y, l, 28.7, "#3a8dff");
        else if (survol) Dessin.rect(g, x, y, l, 28.7, Ui.BLANC);
        else ui.cadre(x, y, l, 28.7, 2, "#555555");
        ui.texte(t, x + l / 2, y + 18.3, 12.8, false, actif ? Ui.BLANC : survol ? "#000000" : Ui.GRIS);
    }
    final void fermer(Ui ui, double x, double y) {
        ui.parDefaut();
        ui.bouton("FERMER", x, y, 600, 40, 17.6, Ui.Style.PLEIN, this::retour);
    }
}
