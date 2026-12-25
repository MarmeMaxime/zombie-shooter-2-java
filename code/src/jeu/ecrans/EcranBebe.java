package jeu.ecrans;

import java.util.function.Supplier;
import jeu.Fenetre;
import jeu.campagne.Bebe;

/** Avant de choisir la difficulté « Bébé » : ce qu'elle veut dire. */
public final class EcranBebe extends Menu {
    @Override protected Lieu lieu() { return null; }
    private final Supplier<Ecran> avant;   // d'où l'on vient

    public EcranBebe(Fenetre f, Supplier<Ecran> avant) { super(f); this.avant = avant; }
    @Override public void retour() { f.montrer(avant.get()); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(600, 260, "🍼 Bébé", 40), x = ui.cx() - 270;
        ui.texte("C'est seulement pour la campagne, et tu ne joueras pas :", ui.cx(), y + 92, 15, true, Ui.BLANC);
        ui.texte("c'est le Sergent qui joue à ta place. Toi, tu regardes.", ui.cx(), y + 114, 15, true, Ui.BLANC);
        ui.texte("Ça ouvre la suite, mais sans succès ni crânes.", ui.cx(), y + 146, 12.5, false, "#aaaaaa");
        ui.bouton("ANNULER", x, y + 196, 264, 40, 14.4, Ui.Style.CONTOUR, this::retour);
        ui.parDefaut();
        ui.bouton("CHOISIR BÉBÉ", x + 276, y + 196, 264, 40, 14.4, Ui.Style.PLEIN, () -> { Bebe.choisir(true); retour(); });
    }
}
