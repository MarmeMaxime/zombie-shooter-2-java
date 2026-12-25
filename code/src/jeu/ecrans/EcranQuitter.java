package jeu.ecrans;

import jeu.Fenetre;

/** Avant de fermer le jeu : la croix est juste à côté des réglages. */
public final class EcranQuitter extends Menu {
    @Override protected Lieu lieu() { return null; }
    EcranQuitter(Fenetre f) { super(f); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(440, 150, "QUITTER LE JEU ?", 40), x = ui.cx() - 190;
        ui.bouton("QUITTER", x, y + 84, 184, 40, 14.4, Ui.Style.CONTOUR, f::quitter);
        ui.parDefaut();
        ui.bouton("RESTER", x + 196, y + 84, 184, 40, 14.4, Ui.Style.PLEIN, this::retour);
    }
}
