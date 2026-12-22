package jeu;

import static jeu.Dessin.*;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

class MenuPrincipal extends Menu {
    MenuPrincipal(Fenetre f) { super(f); }
    @Override public void retour() { }
    @Override public void dessiner(Ui ui) {
        ui.vignette(new Color(0, 0, 0, 115), new Color(0, 0, 0, 204), 1);
        Graphics2D g = ui.g;
        double x = ui.cx(), y = ui.cy() - 23.4;
        // Le titre et sa version, centrés ensemble
        Font petite = police(21.6, true, 0);
        String nom = Langue.fixe("ZOMBIE SHOOTER 2");
        double titre = largeur(g, nom, police(48, true, 0)), version = largeur(g, MiseAJour.VERSION, petite), debut = x - (titre + 28 + version) / 2;
        neon(ui, nom, debut + titre / 2, y - 118, 48, 0, false);
        texte(g, MiseAJour.VERSION, debut + titre + 28, y - 134, petite, "#aaaaaa", -1, "#3a0000");

        ui.parDefaut();
        jouer(ui, x - 101, y - 57.5, 202, 71.6);
        Donnees suite = Campagne.prochaine();
        if (suite != null) {   // là où on en est dans l'histoire
            String t = "📖 CONTINUER · " + suite.texte("titre");
            double l = largeur(g, t, police(15.2, false, 0)) + 36;
            boolean survol = ui.zone(x - l / 2, y + 19, l, 33, true, () -> Campagne.lancer(f, suite.texte("id"), null));
            if (survol) rect(g, x - l / 2, y + 19, l, 33, Ui.OR); else { teinte(g, 0, 0.45); rect(g, x - l / 2, y + 19, l, 33); ui.cadre(x - l / 2, y + 19, l, 33, 2, Ui.OR); }
            ui.texte(t, x, y + 40.5, 15.2, false, survol ? "#000000" : Ui.OR);
        }
        alpha(g, 0.95);
        if (Vertige.sousCafe()) sousCafe(ui, x - 170, y + 57);
        else {
            ui.bouton("Normal", x - 119, y + 57, 102, 41, 17.3, f.hardcore ? Ui.Style.CONTOUR : Ui.Style.CHOISI, () -> f.difficulte(false));
            ui.bouton("Hardcore", x - 3, y + 57, 123, 41, 17.3, f.hardcore ? Ui.Style.CHOISI : Ui.Style.CONTOUR, () -> f.difficulte(true));
        }
        alpha(g, 1);
        String titre2 = Progres.titre();
        if (!titre2.isEmpty()) texte(g, "« " + titre2 + " »", x, y - 80, italique(13.6), "#ffd700", 0, null);
        rangee(ui, y + 120.5, new Petit("PERSONNAGE : ", f.perso.nom, "#888888", "#cccccc", () -> f.montrer(new ChoixPerso(f)), false),
            new Petit("BOUTIQUE · " + Progres.compte("cranes") + " 💀", "", "#ff9a1a", "#ffb04a", () -> f.montrer(new EcranCaisses(f)), Progres.liste("nouveautes").stream().anyMatch(n -> !n.startsWith("monstre:"))),
            new Petit("🎯 DÉFIS", "", "#3a8dff", "#8fc0ff", () -> f.montrer(new EcranDefis(f)), false),
            new Petit("🏆 SUCCÈS", "", "#c9a227", "#ffe38a", () -> f.montrer(new EcranSucces(f)), false));
        rangee(ui, y + 167.5, new Petit("📖 BESTIAIRE", "", "#3aa86a", "#8fe0b0", () -> f.montrer(new EcranBestiaire(f)), Progres.liste("nouveautes").stream().anyMatch(n -> n.startsWith("monstre:"))),
            new Petit("📊 STATS", "", "#a06ae0", "#cdb0f5", () -> f.montrer(new EcranStats(f)), false),
            new Petit("QUITTER", "", "#888888", "#cccccc", f::quitter, false));
        ui.rond("?", 20, 20, 40, 19, new Color(0, 0, 0, 102), Color.WHITE, () -> f.montrer(new EcranBriefing(f)));
        ui.rond("u1f4be", 70, 20, 40, 17.6, new Color(0, 0, 0, 102), Color.WHITE, () -> f.montrer(new EcranSauvegarde(f)));
        ui.engrenage(() -> f.montrer(new Options(f, this)));
    }

    /** Sous café, plus de difficulté à choisir : le chemin vers l'antidote. */
    private void sousCafe(Ui ui, double x, double y) {
        boolean survol = ui.zone(x, y, 340, 41, true, () -> { EcranCaisses e = new EcranCaisses(f); f.montrer(e); e.onglet(true); });
        AffineTransform avant = ui.g.getTransform();
        if (survol) ui.grossir(x, y, 340, 41, 1.05);
        rect(ui.g, x, y, 340, 41, "#4a1f7a");
        ui.cadre(x, y, 340, 41, 2, "#b070ff");
        ui.texte("☕ SOUS CAFÉ · demander l'antidote", x + 170, y + 25.5, 14.4, false, survol ? Ui.BLANC : "#dcb8ff");
        ui.g.setTransform(avant);
    }
    private void jouer(Ui ui, double x, double y, double l, double h) {
        boolean survol = ui.zone(x, y, l, h, true, () -> f.montrer(Progres.compte("tutoPropose") == 0 ? proposition() : new ChoixMode(f)));
        AffineTransform avant = ui.g.getTransform();
        if (survol) { ui.grossir(x, y, l, h, 1.05); rect(ui.g, x, y, l, h, Ui.ROUGE); }
        else { ui.g.setColor(new Color(255, 0, 0, 38)); rect(ui.g, x, y, l, h); ui.cadre(x, y, l, h, 3, Ui.BLANC); }
        ui.texte("PLAY", x + l / 2, y + h / 2 + 9.5, 32, false, Ui.BLANC);
        ui.g.setTransform(avant);
    }
    /** Toute première partie : le Sergent propose son entraînement. */
    private Ecran proposition() { Sauvegarde.ecrire("tutoPropose", 1); return new PropositionSergent(f); }
    /** Un des petits boutons du bas : son texte, une suite en rouge, ses couleurs ; « nouveau » lui met une pastille. */
    record Petit(String texte, String suite, String bord, String couleur, Runnable action, boolean nouveau) { }
    private void rangee(Ui ui, double y, Petit... boutons) {
        Graphics2D g = ui.g;
        Font fine = police(15.2, false, 0), grasse = police(15.2, true, 0);
        double[] l = new double[boutons.length];
        double total = -10;
        for (int i = 0; i < l.length; i++) total += 10 + (l[i] = largeur(g, boutons[i].texte, fine) + largeur(g, boutons[i].suite, grasse) + 32);
        double x = ui.cx() - total / 2;
        for (int i = 0; i < l.length; i++) {
            Petit b = boutons[i];
            boolean survol = ui.zone(x, y, l[i], 37, true, b.action);
            AffineTransform avant = g.getTransform();
            if (survol) { ui.grossir(x, y, l[i], 37, 1.05); rect(g, x, y, l[i], 37, b.bord); }
            else ui.cadre(x, y, l[i], 37, 2, b.bord);
            ui.gauche(b.texte, x + 16, y + 23, 15.2, false, survol ? Ui.BLANC : b.couleur);
            ui.gauche(b.suite, x + 16 + largeur(g, b.texte, fine), y + 23, 15.2, true, survol ? Ui.BLANC : Ui.ROUGE);
            if (b.nouveau) ui.pastille(x + l[i], y, temps());
            g.setTransform(avant);
            x += l[i] + 10;
        }
    }
}
