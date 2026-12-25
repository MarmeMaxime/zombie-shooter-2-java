package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Color;
import jeu.Fenetre;
import jeu.base.Langue;
import jeu.base.MiseAJour;
import jeu.base.Son;
import jeu.commandes.Manette;

public class EcranTitre extends Menu {
    public EcranTitre(Fenetre f) { super(f); QuoiDeNeuf.preparer(); }
    @Override public void retour() { if (QuoiDeNeuf.prevu()) f.montrer(new QuoiDeNeuf(f, null)); else super.retour(); }
    @Override public void dessiner(Ui ui) {
        ui.vignette(new Color(40, 0, 0, 89), new Color(0, 0, 0, 224), 0.75);
        double x = ui.cx(), y = ui.cy(), lettre = largeur(ui.g, "0", police(67.2, true, 4));
        texte(ui.g, "ILS ARRIVENT…", x, y - 117, police(14.4, false, 8), "#b0b0b0", 0, null);
        neon(ui, Langue.fixe("ZOMBIE"), x, y - 56, 67.2, 4, false);
        neon(ui, Langue.fixe("SHOOTER"), x - lettre, y + 7, 67.2, 4, false);
        neon(ui, "2", x + lettre * 4, y + 7, 67.2, 4, true);
        texte(ui.g, "Survivez. Regrettez.", x, y + 49, italique(16), "#dddddd", 0, null);
        texte(ui.g, "version Java 1.0".replace("1.0", MiseAJour.VERSION), x, y + 69, police(12.8, false, 3), "#888888", 0, null);
        if (temps() % 1.2 >= 0.6) alpha(ui.g, 0.57);
        texte(ui.g, "▶ Appuie sur une touche ou clique ◀", x, y + 124, police(16, true, 2), "#ffe14d", 0, null);
        alpha(ui.g, 1);
    }
    @Override public boolean manette(Manette.Bouton b) { return touche(0, true); }
    @Override public boolean touche(int code, boolean appui) { if (appui) { Son.effet("bouton"); retour(); } return true; }
}
