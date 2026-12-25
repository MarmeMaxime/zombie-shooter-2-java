package jeu.ecrans;

import static jeu.base.Dessin.*;
import jeu.Fenetre;
import jeu.partie.Dialogue;
import jeu.partie.Orateur;

/** Au tout premier PLAY, le Sergent propose son entraînement. */
public final class PropositionSergent extends Menu {
    @Override protected Lieu lieu() { return null; }
    PropositionSergent(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(620, 232, "", 0), x = ui.cx() - 278, m = x + 348;
        rect(ui.g, ui.cx() - 290, y + 10, 580, 10, "#1a1a1a");   // (pas de titre centré : il est à droite du visage)
        Dialogue.portrait(ui, Orateur.SERGENT, false, x, y + 24, 120, 2);
        texte(ui.g, "SERGENT", m, y + 45, police(24, true, 2), Ui.ROUGE, 0, null);
        rect(ui.g, x + 140, y + 61, 416, 1, "#333333");
        paragraphe(ui.g, "Première fois ici, recrue ? Deux minutes d'entraînement, ça t'évitera de mourir bêtement. Enfin, moins bêtement.", x + 140, y + 89, 416, 24, police(16, false, 0), Ui.BLANC, -1);
        ui.parDefaut();
        ui.bouton("🎯 Entraînement", x, y + 164, 271, 46, 16, Ui.Style.CONTOUR, f::entrainer);
        ui.bouton("Jouer directement", x + 285, y + 164, 271, 46, 16, Ui.Style.CONTOUR, this::retour);
    }
}
