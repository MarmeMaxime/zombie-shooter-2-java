package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.util.List;
import jeu.Fenetre;
import jeu.campagne.Campagne;
import jeu.modes.Relais;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.persos.Tenue;

/** Avant un relais : qui commence, qui suit. */
public final class EcranRelais extends Menu {
    private static final double CARTE = (Ui.LARGE - 24) / 4, ECART = 8;
    public EcranRelais(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "RELAIS"), x = ui.cx() - Ui.LARGE / 2;
        List<Perso> equipe = Relais.equipeChoisie();
        ui.bloc(x, y, Ui.LARGE, 44, Ui.BORD);
        String regle = "Toute l'équipe à la suite, une seule vie chacun. Quand l'un tombe, le suivant prend sa place avec son pouvoir prêt.";
        paragraphe(ui.g, regle, ui.cx(), y + (lignes(ui.g, regle, 740, police(12.5, false, 0)) > 1 ? 19 : 27), 740, 16, police(12.5, false, 0), Ui.BLANC, 0);
        double debut = ui.cx() - (equipe.size() * (CARTE + ECART) - ECART) / 2;
        for (int i = 0; i < equipe.size(); i++) carte(ui, equipe.get(i), i, equipe.size(), debut + i * (CARTE + ECART), y + 52);
        int r = Relais.record(equipe.size(), f.regles());
        ui.bloc(x, y + 264, Ui.LARGE, 28, Ui.BORD);
        ui.texte(r == 0 ? "Pas encore de record à " + equipe.size() : "🏅 Record à " + equipe.size() + " : " + Campagne.duree(r), ui.cx(), y + 282, 12.5, true, Ui.OR);
        ui.parDefaut();
        ui.bouton("JOUER", x, y + 300, Ui.LARGE, 48, 20, Ui.Style.PLEIN, () -> f.montrer(new EcranJeu(f, new Relais(equipe, f.hardcore, Vertige.sousCafe()))));
    }
    private void carte(Ui ui, Perso p, int i, int n, double x, double y) {
        double m = x + CARTE / 2;
        ui.bloc(x, y, CARTE, 204, i == 0 ? Ui.OR : Ui.BORD);
        if (i == 0) rect(ui.g, x + 2, y + 2, CARTE - 4, 200, Ui.CHOISI);
        ui.texte(i == 0 ? "Commence" : "Relais " + i, m, y + 22, 13, true, i == 0 ? Ui.OR : Ui.GRIS);
        heros(ui.g, p, m - 55, y + 28, 110);
        ui.texte(p.nom.toUpperCase(), m, y + 157, 16, true, Ui.BLANC);
        if (i > 0) ui.bouton("◀", x + 12, y + 167, 76, 28, 14, Ui.Style.CONTOUR, () -> Relais.deplacer(p, -1));
        if (i < n - 1) ui.bouton("▶", x + CARTE - 88, y + 167, 76, 28, 14, Ui.Style.CONTOUR, () -> Relais.deplacer(p, 1));
    }
}
