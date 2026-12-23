package jeu;

import static jeu.Dessin.*;

/** Les règles bizarres à cocher pour la partie sur mesure. */
final class EcranBizarre extends Menu {
    private static final double L = 195, H = 42;
    EcranBizarre(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new EcranSurMesure(f)); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(660, 384, "RÈGLES BIZARRES", 34), x = ui.cx() - 298;
        for (Bizarrerie b : Bizarrerie.values()) regle(ui, b, x + b.ordinal() % 3 * (L + 5.5), y + 60 + b.ordinal() / 3 * (H + 3.5));
        int n = Bizarrerie.actives().size();
        ui.texte(n == 0 ? "Aucune règle active" : n == 1 ? "1 règle active" : n + " règles actives", x + 2 * (L + 5.5) + L / 2, y + 60 + 5 * (H + 3.5) + 25, 12.5, true, n == 0 ? Ui.GRIS : Ui.OR);
        ui.bouton("AU HASARD", x, y + 336, 194, 38, 15, Ui.Style.CONTOUR, Bizarrerie::auHasard);
        ui.bouton("TOUT DÉCOCHER", x + 201, y + 336, 194, 38, 15, Ui.Style.CONTOUR, Bizarrerie::toutDecocher);
        ui.parDefaut();
        ui.bouton("RETOUR", x + 402, y + 336, 194, 38, 15, Ui.Style.PLEIN, this::retour);
    }
    private static void regle(Ui ui, Bizarrerie b, double x, double y) {
        boolean possible = b.possible(), prise = b.cochee() && possible, survol = ui.zone(x, y, L, H, possible, possible ? b::basculer : null) && possible;
        rect(ui.g, x, y, L, H, prise ? "#33290f" : "#1a1a1a");
        ui.cadre(x, y, L, H, 1.5, survol ? Ui.BLANC : prise ? Ui.OR : "#4a4a4a");
        alpha(ui.g, possible ? 1 : 0.45);
        ui.cadre(x + 7, y + 5, 11, 11, 1.5, prise ? Ui.OR : "#aaaaaa");
        if (prise) rect(ui.g, x + 10, y + 8, 5, 5, Ui.OR);
        double taille = 11.5;
        while (largeur(ui.g, b.nom, police(taille, true, 0)) > L - 30) taille -= 0.5;
        ui.gauche(b.nom, x + 24, y + 14.5, taille, true, prise ? Ui.OR : Ui.BLANC);
        paragraphe(ui.g, possible ? b.phrase : b.empeche, x + 7, y + 25.5, L - 12, 10.5, police(9, false, 0), "#bbbbbb", -1);
        alpha(ui.g, 1);
    }
}
