package jeu.boutique;

import static jeu.base.Dessin.*;
import jeu.Fenetre;
import jeu.ecrans.EcranStats;
import jeu.ecrans.Menu;
import jeu.ecrans.Ui;
import jeu.progression.Progres;

/** Avant de changer tous ses crânes en grains : on ne peut pas revenir en arrière. */
class ToutEchanger extends Menu {
    private final EcranCaisses boutique;
    private final int grains = Progres.compte("cranes") / Caisse.CRANES_PAR_GRAIN;

    ToutEchanger(Fenetre f, EcranCaisses boutique) { super(f); this.boutique = boutique; }
    @Override public void retour() { f.montrer(boutique); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.92);
        double y = ui.carte(500, 206, "TOUT ÉCHANGER ?", 44, 24, Ui.ROUGE, Ui.ROUGE, "#333333"), x = ui.cx() - 218;
        ui.texte(EcranStats.nombre(grains * Caisse.CRANES_PAR_GRAIN) + " 💀 → " + EcranStats.nombre(grains) + " grains", ui.cx(), y + 90, 19, true, Ui.OR);
        ui.texte("Sans retour : les grains ne redeviennent pas des crânes.", ui.cx(), y + 116, 13, false, Ui.BLANC);
        ui.bouton("ÉCHANGER", x, y + 140, 214, 40, 14.4, Ui.Style.CONTOUR, () -> { f.montrer(boutique); boutique.echanger(grains); });
        ui.parDefaut();
        ui.bouton("ANNULER", x + 222, y + 140, 214, 40, 14.4, Ui.Style.PLEIN, this::retour);
    }
}
