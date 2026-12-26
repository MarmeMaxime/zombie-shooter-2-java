package jeu.ecrans;

import jeu.Fenetre;
import jeu.campagne.Campagne;
import jeu.partie.Attente;
import jeu.persos.Perso;

/** Une partie de Vagues attend : la reprendre, ou en commencer une autre à sa place. */
public final class EcranAttente extends Menu {
    private static final double L = 440;
    private final MenuPause confirmation = new MenuPause();
    public EcranAttente(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "VAGUES"), x = ui.cx() - L / 2;
        Perso p = Attente.perso();
        if (p == null) { retour(); return; }
        ui.bloc(x, y + 20, L, 190, Ui.OR);
        heros(ui.g, p, x + 20, y + 45, 140);
        ui.gauche(p.nom.toUpperCase(), x + 190, y + 62, 20, true, Ui.BLANC);
        String[][] l = { { "Vague", "" + Attente.vague() }, { "Points", EcranStats.nombre(Attente.nombre("score")) }, { "Vies", "" + Attente.nombre("vies") }, { "Temps", Campagne.duree((int) Attente.temps()) },
            { "Difficulté", Attente.regles().equals("cafe") ? "☕ Sous café" : Attente.regles().equals("hardcore") ? "Hardcore" : "Normal" } };
        for (int i = 0; i < l.length; i++) {
            ui.gauche(l[i][0], x + 190, y + 90 + i * 25, 13, false, Ui.GRIS);
            ui.droite(l[i][1], x + L - 20, y + 90 + i * 25, 14, true, i == 0 ? Ui.OR : Ui.BLANC);
        }
        ui.parDefaut();
        ui.bouton("REPRENDRE", x, y + 224, L, 50, 20, Ui.Style.PLEIN, () -> f.montrer(EcranJeu.reprendre(f)));
        confirmation.bouton(ui, "NOUVELLE PARTIE", x, y + 284, L, 40, 16, false, () -> { Attente.effacer(); f.jouer(true); });
        ui.texte("Efface la partie en attente", ui.cx(), y + 341, 11.5, false, Ui.GRIS);
    }
}
