package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.util.List;
import jeu.Fenetre;
import jeu.boxe.Affiche;
import jeu.boxe.BoxeADeux;
import jeu.boxe.Championnat;
import jeu.boxe.LeconBoxe;
import jeu.boxe.Pugiliste;
import jeu.commandes.Commande;
import jeu.commandes.CommandeBoxe;

/** Avant un combat en solo : son perso, celui du bot, et la difficulté (la même que dans le menu). */
public final class EcranBoxe extends Menu {
    @Override protected Lieu lieu() { return Lieu.SALLE; }
    private static final double LARGE = 346, HAUT = 188;
    public EcranBoxe(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "BOXE"), x = ui.cx() - Ui.LARGE / 2;
        difficultes(ui, x, y, Ui.LARGE);
        List<Pugiliste> l = BoxeADeux.boxeurs(true);
        for (int i = 0; i < 2; i++) carte(ui, l.get(i), i, x + i * (Ui.LARGE - LARGE), y + 38);
        boolean affiche = Affiche.permise();
        ui.texte("VS", ui.cx(), y + (affiche ? 74 : 140), 28, true, Ui.ROUGE);
        if (affiche) Affiche.accrocher(ui, ui.cx() - 29, y + 100, 58, () -> f.montrer(new Affiche(f, this)));
        ui.bloc(x, y + 234, Ui.LARGE, 44, Ui.BORD);
        ui.ajuste("Trois manches : le premier à en gagner deux l'emporte.", x + 14, y + 252, 11.5, false, 340, Ui.BLANC, -1);
        ui.ajuste("Esquive au bon moment, puis contre : le coup fait le double.", x + Ui.LARGE - 14, y + 252, 11.5, true, 390, Ui.OR, 1);
        ui.ajuste("Feinte : garde-toi au début d'un coup lourd. Trop longue, la garde casse.", x + 14, y + 269, 11.5, false, Ui.LARGE - 28, Ui.GRIS, -1);
        ui.parDefaut();
        ui.bouton("JOUER", x, y + 286, 250, 62, 21, Ui.Style.PLEIN, () -> f.montrer(new EcranJeu(f, BoxeADeux.solo(BoxeADeux.boxeurs(true), f.hardcore))));
        ui.bouton("CHAMPIONNAT", x + 259, y + 286, 250, 28, 14, Ui.Style.DORE, () -> f.montrer(new EcranChampionnat(f)));
        ui.bouton("ENTRAÎNEMENT", x + 518, y + 286, 250, 28, 14, Ui.Style.CONTOUR, () -> f.montrer(new EcranJeu(f, new LeconBoxe(BoxeADeux.boxeurs(true)))));
        ui.bouton("BOT CONTRE BOT", x + 259, y + 320, 250, 28, 14, Ui.Style.CONTOUR, () -> f.montrer(new EcranBots(f)));
        ui.bouton("TOUCHES", x + 518, y + 320, 250, 28, 14, Ui.Style.CONTOUR, () -> f.montrer(new Options(f, this, CommandeBoxe.RAPIDE)));
    }
    private void carte(Ui ui, Pugiliste p, int i, double x, double y) {
        carteDe(ui, i, BoxeADeux.SOLO[i], x, y, LARGE, HAUT);
        boxeurDe(ui, true, i, p, x, y);
        if (i == 0) {
            Championnat.ceintures(ui.g, x + 10, y + 32, 40, true);
            touchesDe(ui, java.util.Arrays.stream(BoxeADeux.ACTIONS).map(k -> new String[] { BoxeADeux.action(k), BoxeADeux.touche(0, k, true) }).toArray(String[][]::new), x + 194, y + 36, 140, 29);
            return;
        }
        double suite = paragraphe(ui.g, f.hardcore ? "Il réagit vite, lit tes coups, esquive et contre." : "Il réagit lentement et se laisse surprendre.", x + 194, y + 44, 142, 16, police(12.5, true, 0), Ui.BLANC, -1);
        paragraphe(ui.g, p.style, x + 194, suite + 10, 142, 15, police(12, true, 0), Ui.OR, -1);
    }
}
