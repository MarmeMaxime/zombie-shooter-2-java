package jeu.camp;

import java.awt.Color;
import jeu.Fenetre;
import jeu.base.Boite;
import jeu.base.Monde;
import jeu.ecrans.SurCamp;
import jeu.ecrans.Ui;
import jeu.poker.Bourses;
import jeu.poker.EcranPoker;

/** Le camp en entier, au milieu de l'écran et sans rien devant : on y choisit une tente. */
public final class EcranCamp extends SurCamp {
    private static final double MILIEU = 118;       // celui du camp, dans son décor
    public EcranCamp(Fenetre f) { super(f); f.fond.habitants.arriver(f.perso); }
    @Override protected double decalage() { return Math.round(Monde.largeur / 2 - MILIEU); }
    @Override public void dessiner(Ui ui) {
        ui.vignette(new Color(0, 0, 0, 0), new Color(0, 0, 0, 90), 1);
        double k = ui.l / Monde.largeur, haut = Math.max(0, ui.cy() - Monde.HAUTEUR / 2 * k);
        Boite libre = new Boite(0, haut + 4, ui.l, ui.h - 2 * haut - 4);
        habitants(ui, ui.l - 8, libre);
        tentes(ui, true, libre);
        if (Bourses.ouverte()) porte(ui, "Poker", Climat.POKER, libre, () -> f.montrer(new EcranPoker(f)));
        ui.parDefaut();
        ui.bouton("◀ RETOUR", ui.l - 124, haut + 12, 112, 32, 13, Ui.Style.CONTOUR, this::retour);
    }
}
