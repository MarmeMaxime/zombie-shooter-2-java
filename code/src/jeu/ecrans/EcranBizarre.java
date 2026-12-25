package jeu.ecrans;

import static jeu.base.Dessin.*;
import jeu.Fenetre;
import jeu.modes.Bizarrerie;

/** Les règles bizarres à cocher pour la partie sur mesure. */
public final class EcranBizarre extends Menu {
    private static final double L = (Ui.LARGE - 16) / 3, H = 46;
    public EcranBizarre(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new EcranSurMesure(f)); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "RÈGLES BIZARRES"), x = ui.cx() - Ui.LARGE / 2;
        for (Bizarrerie b : Bizarrerie.values()) regle(ui, b, x + b.ordinal() % 3 * (L + 8), y + b.ordinal() / 3 * (H + 5));
        int n = Bizarrerie.actives().size();
        ui.texte(n == 0 ? "Aucune règle active" : n == 1 ? "1 règle active" : n + " règles actives", x + 2 * (L + 8) + L / 2, y + 5 * (H + 5) + 28, 13.5, true, n == 0 ? Ui.GRIS : Ui.OR);
        ui.bouton("AU HASARD", x, y + 312, 380, 36, 15, Ui.Style.CONTOUR, Bizarrerie::auHasard);
        ui.bouton("TOUT DÉCOCHER", x + 388, y + 312, 380, 36, 15, Ui.Style.CONTOUR, Bizarrerie::toutDecocher);
    }
    private static void regle(Ui ui, Bizarrerie b, double x, double y) {
        boolean possible = b.possible(), prise = b.cochee() && possible, survol = ui.zone(x, y, L, H, possible, possible ? b::basculer : null) && possible;
        rect(ui.g, x, y, L, H, prise ? Ui.CHOISI : Ui.FOND);
        ui.cadre(x, y, L, H, 1.5, survol ? Ui.BLANC : prise ? Ui.OR : "#4a4a4a");
        alpha(ui.g, possible ? 1 : 0.45);
        ui.cadre(x + 9, y + 5, 11, 11, 1.5, prise ? Ui.OR : "#aaaaaa");
        if (prise) rect(ui.g, x + 12, y + 8, 5, 5, Ui.OR);
        double taille = 13;
        while (largeur(ui.g, b.nom, police(taille, true, 0)) > L - 30) taille -= 0.5;
        ui.gauche(b.nom, x + 25, y + 15.5, taille, true, prise ? Ui.OR : Ui.BLANC);
        paragraphe(ui.g, possible ? b.phrase : b.empeche, x + 9, y + 28, L - 16, 12, police(10, false, 0), "#bbbbbb", -1);
        alpha(ui.g, 1);
    }
}
