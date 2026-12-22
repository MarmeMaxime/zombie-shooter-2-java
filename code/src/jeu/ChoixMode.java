package jeu;

import static jeu.Dessin.*;
import java.awt.geom.AffineTransform;

class ChoixMode extends Menu {
    ChoixMode(Fenetre f) { super(f); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(660, 318, "MODE DE JEU", 44.5), x = ui.cx() - 298;
        int score = record("score", false), temps = record("temps", false), vague = record("vague", true);
        String aucun = "Pas encore de record pour " + f.perso.nom;
        mode(ui, x, y + 82, "♾ CLASSIQUE", "Les zombies arrivent sans fin, de plus en plus nombreux.", () -> f.jouer(false),
            temps == 0 ? aucun : String.format("Record de " + f.perso.nom + " : %d min %02d · %d pts", temps / 60, temps % 60, score));
        mode(ui, x + 202, y + 82, "🌊 VAGUES", "Une vague à la fois, une amélioration à acheter entre chaque vague, un boss toutes les 5 vagues.", () -> f.jouer(true),
            vague == 0 ? aucun : "Record de " + f.perso.nom + " : vague " + vague + " · " + record("score", true) + " pts");
        mode(ui, x + 404, y + 82, "📖 CAMPAGNE", "L'histoire du camp. Chapitre 1 : La Recrue.", () -> Campagne.ouvrir(f), "");
        ui.bouton("RETOUR", x, y + 250, 596, 46, 19.2, Ui.Style.CONTOUR, this::retour);
    }
    @Override public boolean manette(Manette.Bouton b) { if (b == Manette.Bouton.X) f.jouer(true); return b == Manette.Bouton.X; }
    private int record(String quoi, boolean vagues) { return Sauvegarde.nombre(Sauvegarde.cle(f.perso, f.regles(), vagues, quoi), 0); }

    private void mode(Ui ui, double x, double y, String nom, String description, Runnable jouer, String record) {
        boolean survol = ui.zone(x, y, 192, 156, true, jouer);
        AffineTransform avant = ui.g.getTransform();
        if (survol) { ui.grossir(x, y, 192, 156, 1.03); rect(ui.g, x, y, 192, 156, "#3a3a3a"); }
        ui.cadre(x, y, 192, 156, 2, Ui.BLANC);
        ui.gauche(nom, x + 14, y + 28, 16, true, Ui.BLANC);
        double suite = paragraphe(ui.g, description, x + 14, y + 49, 166, 15.5, police(11.5, false, 0), Ui.GRIS, -1);
        paragraphe(ui.g, (record.startsWith("Record") ? "🏅 " : "") + record, x + 14, Math.max(suite + 6, y + 118), 166, 14, police(10.9, false, 0), Ui.OR, -1);
        ui.g.setTransform(avant);
    }
}
