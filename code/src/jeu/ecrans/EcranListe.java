package jeu.ecrans;

import jeu.Fenetre;

/** Un écran dont le milieu défile (à la molette, ou en descendant au clavier) : succès, défis, bestiaire, stats. */
public abstract class EcranListe extends Menu {
    public double defile;

    EcranListe(Fenetre f) { super(f); }
    @Override public void molette(double crans) { defile += crans * 45; }

    /** Dessine le contenu à partir de ce y ; rend sa hauteur. */
    abstract double contenu(Ui ui, double x, double y, double l);

    final void liste(Ui ui, double x, double y, double l, double h) {
        ui.debutListe(x, y, l, h);
        double hauteur = contenu(ui, x, y - defile, l - 9);
        defile = ui.finListe(x + l, y, h, hauteur, defile);
    }
}
