package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.util.List;
import jeu.Fenetre;
import jeu.boxe.BoxeADeux;
import jeu.boxe.CombatDeBots;
import jeu.boxe.Garderobe;
import jeu.boxe.Pari;
import jeu.boxe.Pugiliste;
import jeu.modes.Duo;

/** Avant un combat de bots : qui contre qui, et leur niveau. */
public final class EcranBots extends Menu {
    @Override protected Lieu lieu() { return Lieu.SALLE; }
    private static final double LARGE = 380, HAUT = 196;
    public EcranBots(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new EcranBoxe(f)); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "BOT CONTRE BOT"), x = ui.cx() - Ui.LARGE / 2;
        difficultes(ui, x, y, Ui.LARGE);
        List<Pugiliste> l = CombatDeBots.choisis();
        for (int i = 0; i < 2; i++) carte(ui, l.get(i), l.get(1 - i), i, x + i * (LARGE + 8), y + 38);
        mise(ui, l, x, y + 241);
        ui.parDefaut();
        ui.bouton("COMMENCER", x, y + 312, Ui.LARGE, 36, 17, Ui.Style.PLEIN, () -> { List<Pugiliste> q = CombatDeBots.choisis(); f.montrer(new EcranJeu(f, new CombatDeBots(q, f.hardcore, Pari.prendre(q, f.hardcore)))); });
    }
    private void mise(Ui ui, List<Pugiliste> l, double x, double y) {
        int n = Pari.prevue(), c = Pari.choix;
        ui.bloc(x, y, Ui.LARGE, 65, Ui.BORD);
        if (!Pari.ouverts()) { ui.texte("Pas de paris avec une triche ou le bot parfait.", ui.cx(), y + 37, 12.5, true, Ui.GRIS); return; }
        ui.gauche("Mise : " + EcranStats.nombre(n) + " 💀", x + 12, y + 21, 14, true, Ui.BLANC);
        String[] noms = { "Rien", "+100", "+1 000", "+10 000", "Doubler", "Tout" };
        long[] mises = { 0, n + 100L, n + 1000L, n + 10000L, n * 2L, Integer.MAX_VALUE };
        for (int k = 0; k < noms.length; k++) { long m = mises[k]; ui.bouton(noms[k], x + 12 + k * 125, y + 31, 119, 26, 12, Ui.Style.CONTOUR, () -> Pari.miser(m)); }
        String t = n == 0 ? "Sans mise, tu regardes seulement." : c < 0 ? "Choisis sur qui tu mises." : "Si " + l.get(c).nom + " gagne : " + EcranStats.nombre(Pari.gain(n, Pari.taux(l.get(c), l.get(1 - c), f.hardcore))) + " 💀";
        ui.ajuste(t, x + Ui.LARGE - 12, y + 21, 12.5, true, 480, n > 0 && c >= 0 ? Ui.OR : Ui.GRIS, 1);
    }
    private void carte(Ui ui, Pugiliste p, Pugiliste autre, int i, double x, double y) {
        ui.bloc(x, y, LARGE, HAUT, Duo.COULEURS[i]);
        java.awt.geom.AffineTransform droit = ui.g.getTransform();
        if (i == 1) { ui.g.translate(2 * x + LARGE, 0); ui.g.scale(-1, 1); }   // face à face
        BoxeADeux.enGarde(ui.g, p, Garderobe.tenue(CombatDeBots.CLE, i, p), x + LARGE / 2 - 54, y + 2, 108, temps());
        ui.g.setTransform(droit);
        ui.texte(p.nom.toUpperCase(), x + LARGE / 2, y + 122, 16, true, Ui.BLANC);
        tenues(ui, CombatDeBots.CLE, i, p, x + LARGE / 2 - 100, y + 128, 200);
        if (Pari.ouverts()) ui.ajuste(p.style, x + 12, y + 177, 11, false, 216, Ui.GRIS, -1); else ui.texte(p.style, x + LARGE / 2, y + 177, 11.5, false, Ui.GRIS);
        if (Pari.ouverts()) ui.bouton("Miser " + Pari.ecrire(Pari.taux(p, autre, f.hardcore)), x + LARGE - 142, y + 159, 132, 28, 13, Pari.choix == i ? Ui.Style.PLEIN : Ui.Style.DORE, () -> Pari.choix = Pari.choix == i ? -1 : i);
        fleches(ui, x + 60, y + 46, LARGE - 120, () -> CombatDeBots.changer(i, -1), () -> CombatDeBots.changer(i, 1));
    }
}
