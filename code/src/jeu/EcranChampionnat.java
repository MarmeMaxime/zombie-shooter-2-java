package jeu;

import static jeu.Dessin.*;
import java.util.List;

/** Avant le championnat : son perso, la difficulté, et les trois qui attendent. */
final class EcranChampionnat extends Menu {
    EcranChampionnat(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new EcranBoxe(f)); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(720, 384, "CHAMPIONNAT", 38), x = ui.cx() - 328;
        for (int i = 0; i < 2; i++) {
            boolean dur = i == 1;
            double bx = x + i * 332;
            ui.bouton(dur ? "Hardcore" : "Normal", bx, y + 57, 324, 28, 14, f.hardcore == dur ? Ui.Style.PLEIN : Ui.Style.CONTOUR, () -> f.difficulte(dur));
            if (Championnat.ceinture(dur)) Championnat.dessiner(ui.g, dur, bx + 290, y + 71, 46);
        }
        Pugiliste moi = BoxeADeux.boxeurs(true).get(0);
        boxeur(ui, moi, "TOI", x, y + 95, Duo.COULEURS[0], false);
        if (BoxeADeux.choix()) {
            ui.bouton("◀", x + 14, y + 226, 60, 26, 13, Ui.Style.CONTOUR, () -> BoxeADeux.choisir(true, 0, -1));
            ui.bouton("▶", x + 82, y + 226, 60, 26, 13, Ui.Style.CONTOUR, () -> BoxeADeux.choisir(true, 0, 1));
        }
        tenues(ui, BoxeADeux.cle(true), 0, moi, x + 14, y + 258, 128);
        List<Pugiliste> l = Championnat.adversaires(moi);
        for (int i = 0; i < l.size(); i++) {
            double cx = x + (i + 1) * 166.7;
            boxeur(ui, l.get(i), "COMBAT " + (i + 1), cx, y + 95, Duo.COULEURS[1], true);
            paragraphe(ui.g, l.get(i).style, cx + 78, y + 258, 140, 14, police(11, false, 0), Ui.GRIS, 0);
        }
        ui.texte(f.hardcore ? "Une défaite, et tout repart du début." : "Une défaite, et tu refais le même combat.", ui.cx(), y + 308, 12, true, Ui.OR);
        ui.parDefaut();
        boolean defi = CombatSergent.rencontre();
        double b = defi ? 213 : 324;
        ui.bouton("COMMENCER", x, y + 322, b, 42, 17, Ui.Style.PLEIN, () -> f.montrer(new EcranJeu(f, new Championnat(moi, f.hardcore))));
        if (defi) ui.bouton("DÉFIER LE SERGENT", x + b + 8, y + 322, b, 42, 15, Ui.Style.DORE, () -> f.montrer(new EcranJeu(f, new CombatSergent(moi, false))));
        ui.bouton("RETOUR", x + 656 - b, y + 322, b, 42, 17, Ui.Style.CONTOUR, this::retour);
    }
    private void boxeur(Ui ui, Pugiliste p, String titre, double x, double y, String c, boolean enFace) {
        arrondi(ui.g, x, y, 156, 194, 6, c);
        arrondi(ui.g, x + 2, y + 2, 152, 190, 4, "#222222");
        ui.texte(titre, x + 78, y + 20, 12, true, c);
        java.awt.geom.AffineTransform droit = ui.g.getTransform();
        if (enFace) { ui.g.translate(2 * x + 156, 0); ui.g.scale(-1, 1); }   // ils te regardent
        BoxeADeux.enGarde(ui.g, p, enFace ? p.tenue() : Garderobe.tenue(BoxeADeux.cle(true), 0, p), x + (enFace ? 36 : 40), y + (enFace ? 22 : 18), enFace ? 100 : 88, temps());
        ui.g.setTransform(droit);
        ui.texte(p.nom.toUpperCase(), x + 78, y + (enFace ? 140 : 123), 14, true, Ui.BLANC);
    }
}
