package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;

class EcranDefis extends EcranListe {
    private Perso onglet;

    EcranDefis(Fenetre f) { super(f); onglet = f.perso; }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.9);
        double y = ui.carte(640, 411, "DÉFIS", 41), x = ui.cx() - 300, l = (600 - 18) / 4.0;
        for (Perso p : Perso.values()) onglet(ui, p.nom + " · " + Defi.reussis(p) + "/" + Defi.de(p).size(), x + p.ordinal() * (l + 6), y + 54.7, l, p == onglet, () -> { onglet = p; defile = 0; });
        liste(ui, x, y + 91.3, 600, 250);
        fermer(ui, x, y + 351.3);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        Graphics2D g = ui.g;
        double debut = y;
        for (Defi d : Defi.de(onglet)) {
            boolean ok = d.reussi();
            int v = Math.min(d.valeur(), d.objectif());
            ui.ligne(x, y, l, 46.3, ok ? "#142014" : "#151515", ok ? "#2e6a2e" : "#333333", null);
            ui.texte(ok ? "✅" : "📋", x + 22, y + 30, 19.2, false, Ui.BLANC);
            ui.gauche(d.nom(), x + 45, y + 16.5, 12, true, "#dddddd");
            String t = d.description() + " · " + (ok ? "fait" : v + d.unite() + " / " + d.objectif() + d.unite()) + " · +" + d.recompense() + " 💀";
            ui.gauche(t, x + 45, y + 31, 10, false, ok ? "#7fd07f" : "#999999");
            double lb = Math.max(largeur(g, t, police(10, false, 0)), largeur(g, d.nom(), police(12, true, 0)));
            arrondi(g, x + 45, y + 36.5, lb, 4, 2, "#333333");
            if (v > 0) arrondi(g, x + 45, y + 36.5, lb * v / d.objectif(), 4, 2, ok ? "#3cc83c" : "#4fa8ff");
            y += 50.3;
        }
        return y - debut - 4;
    }
}
