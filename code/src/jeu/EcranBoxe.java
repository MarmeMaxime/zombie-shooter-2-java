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
        double marge = ui.cx() - 330 * Math.min(1, ui.h * 0.96 / 430), large = Math.min(78, marge - 16);
        boolean affiche = Affiche.permise(), mur = large >= 44;        // à côté de la carte s'il y a la place, sinon dans son coin
        if (affiche && mur) Affiche.accrocher(ui, (marge - large) / 2, 70, large, () -> f.montrer(new Affiche(f, this)));
        double y = ui.carte(660, 430, "BOXE", 38), x = ui.cx() - 298;
        if (affiche && !mur) Affiche.accrocher(ui, x + 560, y + 7, 32, () -> f.montrer(new Affiche(f, this)));
        ui.bouton("Normal", x, y + 57, 294, 28, 14, f.hardcore ? Ui.Style.CONTOUR : Ui.Style.PLEIN, () -> f.difficulte(false));
        ui.bouton("Hardcore", x + 302, y + 57, 294, 28, 14, f.hardcore ? Ui.Style.PLEIN : Ui.Style.CONTOUR, () -> f.difficulte(true));
        List<Pugiliste> l = BoxeADeux.boxeurs(true);
        for (int i = 0; i < 2; i++) carte(ui, l.get(i), i, x + i * (LARGE + 8), y + 91);
        ui.texte("Trois manches : le premier à en gagner deux l'emporte.", ui.cx(), y + 284, 11.5, false, Ui.BLANC);
        ui.texte("Esquive au bon moment, puis contre : le coup fait le double.", ui.cx(), y + 299, 12, true, Ui.OR);
        ui.parDefaut();
        ui.bouton("JOUER", x, y + 306, 194, 40, 16, Ui.Style.PLEIN, () -> f.montrer(new EcranJeu(f, BoxeADeux.solo(BoxeADeux.boxeurs(true), f.hardcore))));
        ui.bouton("CHAMPIONNAT", x + 201, y + 306, 194, 40, 16, Ui.Style.DORE, () -> f.montrer(new EcranChampionnat(f)));
        ui.bouton("ENTRAÎNEMENT", x + 402, y + 306, 194, 40, 16, Ui.Style.CONTOUR, () -> f.montrer(new EcranJeu(f, new LeconBoxe(BoxeADeux.boxeurs(true)))));
        ui.bouton("BOT CONTRE BOT", x, y + 354, 194, 34, 14, Ui.Style.CONTOUR, () -> f.montrer(new EcranBots(f)));
        ui.bouton("TOUCHES", x + 201, y + 354, 194, 34, 14, Ui.Style.CONTOUR, () -> f.montrer(new Options(f, this, CommandeBoxe.RAPIDE)));
        ui.bouton("RETOUR", x + 402, y + 354, 194, 34, 14, Ui.Style.CONTOUR, this::retour);
        ui.texte("Feinte : garde-toi au début d'un coup lourd. Trop longue, la garde casse.", ui.cx(), y + 412, 11, false, Ui.GRIS);
    }
    private void carte(Ui ui, Pugiliste p, int i, double x, double y) {
        String c = Duo.COULEURS[i];
        arrondi(ui.g, x, y, LARGE, HAUT, 6, c);
        arrondi(ui.g, x + 2, y + 2, LARGE - 4, HAUT - 4, 4, "#222222");
        ui.texte(BoxeADeux.SOLO[i], x + 80, y + 21, 13, true, c);
        BoxeADeux.enGarde(ui.g, p, x + 42, y + 22, 88, temps());
        ui.texte(p.nom.toUpperCase(), x + 80, y + 118, 15, true, Ui.BLANC);
        if (i == 0) Championnat.ceintures(ui.g, x + 10, y + 50, 40, true);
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
            paragraphe(ui.g, p.style, lx, suite + 8, 124, 14, police(11, true, 0), Ui.OR, -1);
        }
    }
}
