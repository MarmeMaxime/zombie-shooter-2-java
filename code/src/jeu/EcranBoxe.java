package jeu;

import static jeu.Dessin.*;
import java.util.List;

/** Avant un combat en solo : son perso, celui du bot, et la difficulté (la même que dans le menu). */
final class EcranBoxe extends Menu {
    private static final double LARGE = 294, HAUT = 178;
    EcranBoxe(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(660, 384, "BOXE", 38), x = ui.cx() - 298;
        ui.bouton("Normal", x, y + 57, 294, 28, 14, f.hardcore ? Ui.Style.CONTOUR : Ui.Style.PLEIN, () -> f.difficulte(false));
        ui.bouton("Hardcore", x + 302, y + 57, 294, 28, 14, f.hardcore ? Ui.Style.PLEIN : Ui.Style.CONTOUR, () -> f.difficulte(true));
        List<Perso> l = BoxeADeux.boxeurs(true);
        for (int i = 0; i < 2; i++) carte(ui, l.get(i), i, x + i * (LARGE + 8), y + 91);
        ui.texte("Trois manches : le premier à en gagner deux l'emporte.", ui.cx(), y + 284, 11.5, false, Ui.BLANC);
        ui.texte("Esquive au bon moment, puis contre : le coup fait le double.", ui.cx(), y + 299, 12, true, Ui.OR);
        ui.parDefaut();
        ui.bouton("JOUER", x, y + 306, 194, 40, 16, Ui.Style.PLEIN, () -> f.montrer(new EcranJeu(f, BoxeADeux.solo(BoxeADeux.boxeurs(true), f.hardcore))));
        ui.bouton("TOUCHES", x + 201, y + 306, 194, 40, 16, Ui.Style.CONTOUR, () -> f.montrer(new Options(f, this, CommandeBoxe.RAPIDE)));
        ui.bouton("RETOUR", x + 402, y + 306, 194, 40, 16, Ui.Style.CONTOUR, this::retour);
        ui.texte("Feinte : garde-toi au début d'un coup lourd. Trop longue, la garde casse.", ui.cx(), y + 364, 11, false, Ui.GRIS);
    }
    private void carte(Ui ui, Perso p, int i, double x, double y) {
        String c = Duo.COULEURS[i];
        arrondi(ui.g, x, y, LARGE, HAUT, 6, c);
        arrondi(ui.g, x + 2, y + 2, LARGE - 4, HAUT - 4, 4, "#222222");
        ui.texte(BoxeADeux.SOLO[i], x + 80, y + 21, 13, true, c);
        BoxeADeux.habille(ui.g, Tenue.portee(p), BoxeADeux.enGarde(p), true, x + 42, y + 22, 88, 88, temps());
        ui.texte(p.nom.toUpperCase(), x + 80, y + 118, 15, true, Ui.BLANC);
        if (BoxeADeux.choix()) {
            ui.bouton("◀", x + 12, y + 128, 64, 30, 14, Ui.Style.CONTOUR, () -> BoxeADeux.choisir(true, i, -1));
            ui.bouton("▶", x + 84, y + 128, 64, 30, 14, Ui.Style.CONTOUR, () -> BoxeADeux.choisir(true, i, 1));
        }
        double lx = x + 162, ly = y + 27;
        if (i == 0) for (Commande k : BoxeADeux.ACTIONS) {
            ui.gauche(BoxeADeux.action(k), lx, ly, 10.5, false, Ui.GRIS);
            ui.gauche(BoxeADeux.touche(0, k, true), lx, ly + 13, 12, true, Ui.BLANC);
            ly += 31;
        } else {
            double suite = paragraphe(ui.g, f.hardcore ? "Il réagit vite, lit tes coups, esquive et contre." : "Il réagit lentement et se laisse surprendre.", lx, ly + 12, 124, 15, police(11.5, true, 0), Ui.BLANC, -1);
            paragraphe(ui.g, "Il a les mêmes PV, les mêmes dégâts et la même portée que toi.", lx, suite + 8, 124, 14, police(10.5, false, 0), Ui.GRIS, -1);
        }
    }
}
