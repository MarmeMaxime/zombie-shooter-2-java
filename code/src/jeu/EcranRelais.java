package jeu;

import static jeu.Dessin.*;
import java.util.List;

/** Avant un relais : qui commence, qui suit. */
final class EcranRelais extends Menu {
    private static final double CARTE = 140, ECART = 12;
    EcranRelais(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(660, 360, "RELAIS", 38), x = ui.cx() - 298;
        List<Perso> equipe = Relais.equipeChoisie();
        paragraphe(ui.g, "Toute l'équipe à la suite, une seule vie chacun. Quand l'un tombe, le suivant prend sa place avec son pouvoir prêt.", ui.cx(), y + 74, 590, 16, police(12.5, false, 0), Ui.BLANC, 0);
        double debut = ui.cx() - (equipe.size() * (CARTE + ECART) - ECART) / 2;
        for (int i = 0; i < equipe.size(); i++) carte(ui, equipe.get(i), i, equipe.size(), debut + i * (CARTE + ECART), y + 102);
        int r = Relais.record(equipe.size(), f.regles());
        ui.texte(r == 0 ? "Pas encore de record à " + equipe.size() : "🏅 Record à " + equipe.size() + " : " + Campagne.duree(r), ui.cx(), y + 293, 12.5, true, Ui.OR);
        ui.parDefaut();
        ui.bouton("JOUER", x, y + 306, 294, 40, 17.6, Ui.Style.PLEIN, () -> f.montrer(new EcranJeu(f, new Relais(equipe, f.hardcore, Vertige.sousCafe()))));
        ui.bouton("RETOUR", x + 302, y + 306, 294, 40, 17.6, Ui.Style.CONTOUR, this::retour);
    }
    private void carte(Ui ui, Perso p, int i, int n, double x, double y) {
        double m = x + CARTE / 2;
        arrondi(ui.g, x, y, CARTE, 172, 6, i == 0 ? Ui.OR : "#444444");
        arrondi(ui.g, x + 2, y + 2, CARTE - 4, 168, 4, i == 0 ? "#33290f" : "#222222");
        ui.texte(i == 0 ? "Commence" : "Relais " + i, m, y + 20, 12, true, i == 0 ? Ui.OR : Ui.GRIS);
        Tenue tenue = Tenue.portee(p);
        Tenue.dessiner(ui.g, tenue, Tenue.sprites(p, tenue).arret(), m - 36, y + 30, 72, 0, temps());
        ui.texte(p.nom.toUpperCase(), m, y + 121, 15, true, Ui.BLANC);
        if (i > 0) ui.bouton("◀", x + 10, y + 132, 56, 30, 14, Ui.Style.CONTOUR, () -> Relais.deplacer(p, -1));
        if (i < n - 1) ui.bouton("▶", x + CARTE - 66, y + 132, 56, 30, 14, Ui.Style.CONTOUR, () -> Relais.deplacer(p, 1));
    }
}
