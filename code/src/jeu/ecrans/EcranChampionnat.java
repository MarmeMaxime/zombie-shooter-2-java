package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.util.List;
import jeu.Fenetre;
import jeu.boxe.BoxeADeux;
import jeu.boxe.Championnat;
import jeu.boxe.CombatSergent;
import jeu.boxe.Garderobe;
import jeu.boxe.Pugiliste;
import jeu.modes.Duo;

/** Avant le championnat : son perso, la difficulté, et les trois qui attendent. */
public final class EcranChampionnat extends Menu {
    @Override protected Lieu lieu() { return Lieu.SALLE; }
    public EcranChampionnat(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new EcranBoxe(f)); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "CHAMPIONNAT"), x = ui.cx() - Ui.LARGE / 2;
        difficultes(ui, x, y, Ui.LARGE);
        for (int i = 0; i < 2; i++) if (Championnat.ceinture(i == 1)) Championnat.dessiner(ui.g, i == 1, x + 345 + i * 388, y + 15, 46);
        Pugiliste moi = BoxeADeux.boxeurs(true).get(0);
        boxeur(ui, moi, "TOI", x, y + 38, Duo.COULEURS[0], false);
        if (BoxeADeux.choix()) fleches(ui, x + 8, y + 96, CARTE - 16, () -> BoxeADeux.choisir(true, 0, -1), () -> BoxeADeux.choisir(true, 0, 1));
        tenues(ui, BoxeADeux.cle(true), 0, moi, x + 10, y + 228, CARTE - 20);
        List<Pugiliste> l = Championnat.adversaires(moi);
        for (int i = 0; i < l.size(); i++) {
            double cx = x + (i + 1) * (CARTE + 8);
            boxeur(ui, l.get(i), "COMBAT " + (i + 1), cx, y + 38, Duo.COULEURS[1], true);
            paragraphe(ui.g, l.get(i).style, cx + CARTE / 2, y + 236, CARTE - 20, 15, police(12, false, 0), Ui.GRIS, 0);
        }
        ui.bloc(x, y + 270, Ui.LARGE, 28, Ui.BORD);
        ui.texte(f.hardcore ? "Une défaite, et tout repart du début." : "Une défaite, et tu refais le même combat.", ui.cx(), y + 288, 12.5, true, Ui.OR);
        ui.parDefaut();
        boolean defi = CombatSergent.rencontre();
        double b = defi ? (Ui.LARGE - 8) / 2 : Ui.LARGE;
        ui.bouton("COMMENCER", x, y + 306, b, 42, 18, Ui.Style.PLEIN, () -> f.montrer(new EcranJeu(f, new Championnat(moi, f.hardcore))));
        if (defi) ui.bouton("DÉFIER LE SERGENT", x + b + 8, y + 306, b, 42, 16, Ui.Style.DORE, () -> f.montrer(new EcranJeu(f, new CombatSergent(moi, false))));
    }
    private static final double CARTE = (Ui.LARGE - 24) / 4;
    private void boxeur(Ui ui, Pugiliste p, String titre, double x, double y, String c, boolean enFace) {
        double m = x + CARTE / 2;
        ui.bloc(x, y, CARTE, 224, c);
        ui.texte(titre, m, y + 21, 13, true, c);
        java.awt.geom.AffineTransform droit = ui.g.getTransform();
        if (enFace) { ui.g.translate(2 * m, 0); ui.g.scale(-1, 1); }   // ils te regardent
        BoxeADeux.enGarde(ui.g, p, enFace ? p.tenue() : Garderobe.tenue(BoxeADeux.cle(true), 0, p), m - (enFace ? 68 : 56), y + (enFace ? 26 : 34), enFace ? 136 : 118, temps());
        ui.g.setTransform(droit);
        ui.texte(p.nom.toUpperCase(), m, y + 177, 16, true, Ui.BLANC);
    }
}
