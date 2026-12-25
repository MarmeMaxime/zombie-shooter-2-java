package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.util.List;
import jeu.Fenetre;
import jeu.persos.Perso;
import jeu.progression.Defi;

/** Les défis de chaque perso, sur deux colonnes. */
public class EcranDefis extends EcranListe {
    @Override protected Lieu lieu() { return Lieu.BUREAU; }
    private static final double HAUT = 56, ECART = 7;
    private Perso onglet;

    public EcranDefis(Fenetre f) { super(f); onglet = f.perso; }
    @Override public void dessiner(Ui ui) {
        double y = page(ui, "DÉFIS"), x = ui.cx() - Ui.LARGE / 2, l = (Ui.LARGE - 24) / 4;
        for (Perso p : Perso.values()) ui.onglet(p.nom, Defi.reussis(p) + " / " + Defi.de(p).size(), x + p.ordinal() * (l + 8), y, l, 36, p == onglet, () -> { onglet = p; defile = 0; });
        liste(ui, x, y + 43, Ui.LARGE, Ui.HAUT - 43);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        List<Defi> tous = Defi.de(onglet);
        double large = (l - 3 - ECART) / 2;
        for (int i = 0; i < tous.size(); i++) carte(ui, tous.get(i), x + i % 2 * (large + ECART), y + i / 2 * (HAUT + ECART), large);
        return (tous.size() + 1) / 2 * (HAUT + ECART) - ECART;
    }
    private static void carte(Ui ui, Defi d, double x, double y, double l) {
        boolean ok = d.reussi();
        ui.tuile(x, y, l, HAUT, false, null);
        if (!ui.g.hitClip((int) x, (int) y - 1, (int) l, (int) HAUT + 3)) return;
        if (ok) rect(ui.g, x + 1, y + 1, 3, HAUT - 2, "#3cc83c");
        rect(ui.g, x + 10, y + 8, 40, 40, ok ? "#14301a" : "#111111");
        ui.texte(ok ? "✅" : "📋", x + 30, y + 35, 19.2, false, Ui.BLANC);
        double tx = x + 59, place = l - 69;
        String gain = "+" + d.recompense() + " 💀", ou = Math.min(d.valeur(), d.objectif()) + d.unite() + " / " + d.objectif() + d.unite();
        ui.ajuste(d.nom(), tx, y + 18, 13.5, true, place - largeur(ui.g, gain, police(11, true, 0)) - 8, ok ? Ui.BLANC : "#dddddd", -1);
        ui.droite(gain, x + l - 10, y + 18, 11, true, ok ? "#ffb04a" : "#888888");
        ui.ajuste(d.description(), tx, y + 32, 10.5, false, place, Ui.GRIS, -1);
        ui.jauge(tx, y + 41, place - largeur(ui.g, ou, police(10.5, true, 0)) - 10, 6, d.valeur() / (double) d.objectif(), ok ? "#3cc83c" : "#4a90e2");
        ui.droite(ou, x + l - 10, y + 48, 10.5, true, ok ? "#7fd07f" : "#aaaaaa");
    }
}
