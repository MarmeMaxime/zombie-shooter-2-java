package jeu;

import static jeu.Dessin.*;
import java.awt.geom.AffineTransform;

class ChoixMode extends Menu {
    ChoixMode(Fenetre f) { super(f); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(660, 376, "MODE DE JEU", 38), x = ui.cx() - 298;
        int score = record("score", false), temps = record("temps", false), vague = record("vague", true);
        String aucun = "Pas encore de record pour " + f.perso.nom;
        int boss = BossALaChaine.record(f.perso, f.regles());
        mode(ui, x, y + 66, "♾ CLASSIQUE", "Les zombies arrivent sans fin, de plus en plus nombreux.", () -> f.jouer(false),
            temps == 0 ? aucun : String.format("Record de " + f.perso.nom + " : %d min %02d · %d pts", temps / 60, temps % 60, score));
        mode(ui, x + 202, y + 66, "🌊 VAGUES", "Une vague à la fois, une amélioration à acheter entre chaque vague, un boss toutes les 5 vagues.", () -> f.jouer(true),
            vague == 0 ? aucun : "Record de " + f.perso.nom + " : vague " + vague + " · " + record("score", true) + " pts");
        mode(ui, x + 404, y + 66, "📖 CAMPAGNE", "L'histoire du camp. Chapitre 1 : La Recrue.", () -> Campagne.ouvrir(f), "");
        petit(ui, x, y + 232, "👹 BOSS À LA CHAÎNE", "Les quatre boss d'affilée, contre la montre.", boss == 0 ? aucun : "🏅 Record de " + f.perso.nom + " : " + BossALaChaine.duree(boss),
            () -> f.montrer(new EcranJeu(f, new BossALaChaine(f.perso, f.hardcore, Vertige.sousCafe()))));
        petit(ui, x + 303, y + 232, "⚙ PARTIE SUR MESURE", "Choisis le décor, la nuit, la vitesse et les monstres.", "Pour s'amuser : sans récompense", () -> f.montrer(new EcranSurMesure(f)));
        ui.bouton("RETOUR", x, y + 320, 596, 42, 19.2, Ui.Style.CONTOUR, this::retour);
    }
    @Override public boolean manette(Manette.Bouton b) { if (b == Manette.Bouton.X) f.jouer(true); return b == Manette.Bouton.X; }
    private int record(String quoi, boolean vagues) { return Sauvegarde.nombre(Sauvegarde.cle(f.perso, f.regles(), vagues, quoi), 0); }

    private void petit(Ui ui, double x, double y, String nom, String description, String bas, Runnable jouer) {
        boolean survol = ui.zone(x, y, 293, 78, true, jouer);
        AffineTransform avant = ui.g.getTransform();
        if (survol) { ui.grossir(x, y, 293, 78, 1.03); rect(ui.g, x, y, 293, 78, "#3a3a3a"); }
        ui.cadre(x, y, 293, 78, 2, Ui.BLANC);
        ui.gauche(nom, x + 14, y + 23, 14.4, true, Ui.BLANC);
        paragraphe(ui.g, description, x + 14, y + 40, 268, 13.5, police(11, false, 0), Ui.GRIS, -1);
        ui.gauche(bas, x + 14, y + 69, 10.9, false, Ui.OR);
        ui.g.setTransform(avant);
    }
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
