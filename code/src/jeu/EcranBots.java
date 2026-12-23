package jeu;

import static jeu.Dessin.*;
import java.util.List;

/** Avant un combat de bots : qui contre qui, et leur niveau. */
final class EcranBots extends Menu {
    private static final double LARGE = 294, HAUT = 200;
    EcranBots(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new EcranBoxe(f)); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(660, 432, "BOT CONTRE BOT", 34), x = ui.cx() - 298;
        ui.bouton("Normal", x, y + 57, 294, 28, 14, f.hardcore ? Ui.Style.CONTOUR : Ui.Style.PLEIN, () -> f.difficulte(false));
        ui.bouton("Hardcore", x + 302, y + 57, 294, 28, 14, f.hardcore ? Ui.Style.PLEIN : Ui.Style.CONTOUR, () -> f.difficulte(true));
        List<Pugiliste> l = CombatDeBots.choisis();
        for (int i = 0; i < 2; i++) carte(ui, l.get(i), l.get(1 - i), i, x + i * (LARGE + 8), y + 93);
        mise(ui, l, x, y + 301);
        ui.parDefaut();
        ui.bouton("COMMENCER", x, y + 374, 294, 40, 16, Ui.Style.PLEIN, () -> { List<Pugiliste> q = CombatDeBots.choisis(); f.montrer(new EcranJeu(f, new CombatDeBots(q, f.hardcore, Pari.prendre(q, f.hardcore)))); });
        ui.bouton("RETOUR", x + 302, y + 374, 294, 40, 16, Ui.Style.CONTOUR, this::retour);
    }
    private void mise(Ui ui, List<Pugiliste> l, double x, double y) {
        int n = Pari.prevue(), c = Pari.choix;
        if (!Pari.ouverts()) { ui.texte("Pas de paris avec une triche ou le bot parfait.", ui.cx(), y + 34, 12.5, true, Ui.GRIS); return; }
        ui.gauche("Mise : " + EcranStats.nombre(n) + " 💀", x, y + 14, 14, true, Ui.BLANC);
        ui.droite("Tu as " + EcranStats.nombre(Pari.cranes()) + " 💀", x + 596, y + 14, 12, false, Ui.GRIS);
        String[] noms = { "Rien", "+100", "+1 000", "+10 000", "Doubler", "Tout" };
        long[] mises = { 0, n + 100L, n + 1000L, n + 10000L, n * 2L, Integer.MAX_VALUE };
        for (int k = 0; k < noms.length; k++) { long m = mises[k]; ui.bouton(noms[k], x + k * 100, y + 22, 96, 26, 12, Ui.Style.CONTOUR, () -> Pari.miser(m)); }
        String t = n == 0 ? "Sans mise, tu regardes seulement." : c < 0 ? "Choisis sur qui tu mises." : "Si " + l.get(c).nom + " gagne : " + EcranStats.nombre(Pari.gain(n, Pari.taux(l.get(c), l.get(1 - c), f.hardcore))) + " 💀";
        ui.texte(t, ui.cx(), y + 63, 12.5, true, n > 0 && c >= 0 ? Ui.OR : Ui.GRIS);
    }
    private void carte(Ui ui, Pugiliste p, Pugiliste autre, int i, double x, double y) {
        arrondi(ui.g, x, y, LARGE, HAUT, 6, Duo.COULEURS[i]);
        arrondi(ui.g, x + 2, y + 2, LARGE - 4, HAUT - 4, 4, "#222222");
        java.awt.geom.AffineTransform droit = ui.g.getTransform();
        if (i == 1) { ui.g.translate(2 * x + LARGE, 0); ui.g.scale(-1, 1); }   // face à face
        BoxeADeux.enGarde(ui.g, p, x + 100, y + 8, 110, temps());
        ui.g.setTransform(droit);
        ui.texte(p.nom.toUpperCase(), x + LARGE / 2, y + 136, 16, true, Ui.BLANC);
        ui.texte(p.style, x + LARGE / 2, y + 153, 11, false, Ui.GRIS);
        if (Pari.ouverts()) ui.bouton("Miser " + Pari.ecrire(Pari.taux(p, autre, f.hardcore)), x + 82, y + 162, 130, 28, 13, Pari.choix == i ? Ui.Style.PLEIN : Ui.Style.DORE, () -> Pari.choix = Pari.choix == i ? -1 : i);
        ui.bouton("◀", x + 12, y + 60, 48, 32, 14, Ui.Style.CONTOUR, () -> CombatDeBots.changer(i, -1));
        ui.bouton("▶", x + LARGE - 60, y + 60, 48, 32, 14, Ui.Style.CONTOUR, () -> CombatDeBots.changer(i, 1));
    }
}
