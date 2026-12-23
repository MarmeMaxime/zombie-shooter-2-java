package jeu;

import static jeu.Dessin.*;
import java.awt.geom.AffineTransform;

class ChoixMode extends Menu {
    ChoixMode(Fenetre f) { super(f); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        boolean boxe = BoxeADeux.possible();
        double y = ui.carte(660, boxe ? 454 : 428, "MODE DE JEU", 38), x = ui.cx() - 298;
        int score = record("score", false), temps = record("temps", false), vague = record("vague", true);
        String aucun = "Pas encore de record pour " + f.perso.nom;
        int boss = BossALaChaine.record(f.perso, f.regles());
        mode(ui, x, y + 66, "♾ CLASSIQUE", "Les zombies arrivent sans fin, de plus en plus nombreux.", () -> f.jouer(false),
            temps == 0 ? aucun : String.format("Record de " + f.perso.nom + " : %d min %02d · %d pts", temps / 60, temps % 60, score));
        mode(ui, x + 202, y + 66, "🌊 VAGUES", "Une vague à la fois, une amélioration à acheter entre chaque vague, un boss toutes les 5 vagues.", () -> f.jouer(true),
            vague == 0 ? aucun : "Record de " + f.perso.nom + " : vague " + vague + " · " + record("score", true) + " pts");
        mode(ui, x + 404, y + 66, "📖 CAMPAGNE", "L'histoire du camp. Chapitre 1 : La Recrue.", () -> Campagne.ouvrir(f), "");
        petit(ui, x, y + 230, "👹 BOSS À LA CHAÎNE", "Les quatre boss d'affilée, contre la montre.", boss == 0 ? aucun : "🏅 Record de " + f.perso.nom + " : " + BossALaChaine.duree(boss),
            () -> f.montrer(new EcranJeu(f, new BossALaChaine(f.perso, f.hardcore, Vertige.sousCafe()))));
        int equipe = Relais.equipeChoisie().size(), relais = Relais.record(equipe, f.regles());
        if (Relais.ouvert()) petit(ui, x + 302, y + 230, "🏁 RELAIS", "Toute l'équipe à la suite, une seule vie chacun.", relais == 0 ? "Pas encore de record à " + equipe : "🏅 Record à " + equipe + " : " + Campagne.duree(relais), () -> f.montrer(new EcranRelais(f)));
        else petit(ui, x + 302, y + 230, "🏁 RELAIS", "Il faut être au moins deux : débloque un autre personnage dans la campagne.", "", null);
        int duo = Duo.record(f.regles(), "temps");
        petit(ui, x, y + 302, "🎮 À DEUX", "Sur le même écran : en équipe, ou en duel.", duo == 0 ? "Pas encore de record à 2" : "🏅 Record à 2 : " + Campagne.duree(duo) + " · " + Duo.record(f.regles(), "score") + " pts", () -> f.montrer(new EcranDuo(f)));
        petit(ui, x + 302, y + 302, "⚙ PARTIE SUR MESURE", "Choisis le décor, la nuit, la vitesse et les monstres.", "Pour s'amuser : sans récompense", () -> f.montrer(new EcranSurMesure(f)));
        if (boxe) petit(ui, x, y + 374, "🥊 BOXE", "Seul contre un bot, sur le ring de Gégé.", "Pour s'amuser : sans récompense", () -> f.montrer(new EcranBoxe(f)));
        ui.bouton("RETOUR", boxe ? x + 302 : x, y + 374, boxe ? 294 : 596, boxe ? 66 : 40, 19.2, Ui.Style.CONTOUR, this::retour);
    }
    @Override public boolean manette(Manette.Bouton b) { if (b == Manette.Bouton.X) f.jouer(true); return b == Manette.Bouton.X; }
    private int record(String quoi, boolean vagues) { return Sauvegarde.nombre(Sauvegarde.cle(f.perso, f.regles(), vagues, quoi), 0); }

    /** jouer nul : le mode est encore fermé. */
    private void petit(Ui ui, double x, double y, String nom, String description, String bas, Runnable jouer) {
        boolean survol = ui.zone(x, y, 294, 66, jouer != null, jouer) && jouer != null;
        AffineTransform avant = ui.g.getTransform();
        if (survol) { ui.grossir(x, y, 294, 66, 1.03); rect(ui.g, x, y, 294, 66, "#3a3a3a"); }
        alpha(ui.g, jouer == null ? 0.5 : 1);
        ui.cadre(x, y, 294, 66, 2, Ui.BLANC);
        ui.gauche((jouer == null ? "🔒 " : "") + nom, x + 11, y + 19, Math.min(14.4, 14.4 * 272 / largeur(ui.g, nom, police(14.4, true, 0))), true, Ui.BLANC);
        paragraphe(ui.g, description, x + 11, y + 33, 274, 12, police(10.5, false, 0), Ui.GRIS, -1);
        ui.gauche(bas, x + 11, y + 59, Math.min(10.5, 10.5 * 274 / Math.max(1, largeur(ui.g, bas, police(10.5, false, 0)))), false, Ui.OR);
        alpha(ui.g, 1);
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
