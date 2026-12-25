package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import jeu.Fenetre;
import jeu.base.Donnees;
import jeu.base.Langue;
import jeu.base.MiseAJour;
import jeu.base.Monde;
import jeu.boutique.EcranCaisses;
import jeu.campagne.Bebe;
import jeu.campagne.Campagne;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.persos.Tenue;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

public class MenuPrincipal extends Menu {
    @Override protected Lieu lieu() { return null; }
    public MenuPrincipal(Fenetre f) { super(f); }
    @Override public void retour() { }
    @Override public void dessiner(Ui ui) {
        ui.vignette(new Color(0, 0, 0, 60), new Color(0, 0, 0, 150), 1);
        Graphics2D g = ui.g;
        double x = ui.cx(), y = ui.cy();
        // Le titre et sa version, centrés ensemble
        Font petite = police(17, true, 0);
        String nom = Langue.fixe("ZOMBIE SHOOTER 2");
        double titre = largeur(g, nom, police(44, true, 0)), version = largeur(g, MiseAJour.VERSION, petite), debut = x - (titre + 18 + version) / 2;
        neon(ui, nom, debut + titre / 2, y - 151.5, 44, 0, false);
        texte(g, MiseAJour.VERSION, debut + titre + 18, y - 165.5, petite, "#aaaaaa", -1, "#3a0000");

        habitants(ui);
        panneau(ui, panneau(ui.l / Monde.largeur), y - 135);
        barre(ui, x - 384, y + 151);
        Color noir = new Color(0, 0, 0, 102);
        ui.rond("?", 20, 20, 40, 19, noir, Color.WHITE, () -> f.montrer(new EcranBriefing(f)));
        ui.rond("u1f4be", 66, 20, 40, 17.6, noir, Color.WHITE, () -> f.montrer(new EcranSauvegarde(f)));
        ui.rond("options", ui.l - 106, 20, 40, 24, noir, Color.WHITE, () -> f.montrer(new Options(f, this)));
        ui.rond("✕", ui.l - 60, 20, 40, 12, noir, new Color(255, 120, 120), () -> f.montrer(new EcranQuitter(f)));
    }

    /* ---------- Au milieu : qui joue, et à quoi ---------- */
    /** Sa largeur ; k : la taille du décor à l'écran. Plus il est grand, plus le petit perso a besoin de place. */
    static double panneau(double k) { return Monde.borner(264 - 200 * (k - 1.03), 244, 264); }
    private void panneau(Ui ui, double large, double y) {
        Graphics2D g = ui.g;
        double m = ui.cx(), l = Math.min(224, large - 28), x = m - l / 2;
        Donnees suite = Campagne.prochaine();
        double bas = suite == null ? 211 : 241, haut = bas + 37;
        alpha(g, 0.9);
        rect(g, m - large / 2, y, large, haut, "#1a1a1a");
        alpha(g, 1);
        ui.cadre(m - large / 2, y, large, haut, 1, "#444444");
        rect(g, m - large / 2, y, large, 3, Ui.ROUGE);
        perso(ui, m, x, l, y);
        ui.parDefaut();
        ui.bouton("PLAY", x, y + 156, l, 44, 24, Ui.Style.PLEIN, () -> partir(f));
        if (suite != null) {   // là où on en est dans l'histoire
            boolean survol = ui.zone(x, y + 209, l, 23, true, () -> Campagne.lancer(f, suite.texte("id"), null));
            if (survol) rect(g, x, y + 209, l, 23, Ui.OR); else ui.cadre(x, y + 209, l, 23, 1, Ui.OR);
            ajuste(ui, "📖 CONTINUER · " + suite.texte("titre"), m, y + 224.5, 11.5, l - 10, survol ? "#000000" : Ui.OR);
        }
        if (Vertige.sousCafe()) { sousCafe(ui, x, y + bas, l); return; }
        boolean bebe = Bebe.choisi();
        ui.bouton("Normal", x, y + bas, 64, 26, 11.8, bebe || f.hardcore ? Ui.Style.CONTOUR : Ui.Style.CHOISI, () -> f.difficulte(false));
        ui.bouton("Hardcore", x + 71, y + bas, l - 148, 26, 11.8, !bebe && f.hardcore ? Ui.Style.CHOISI : Ui.Style.CONTOUR, () -> f.difficulte(true));
        ui.bouton("🍼 Bébé", x + l - 70, y + bas, 70, 26, 11.8, bebe ? Ui.Style.CHOISI : Ui.Style.CONTOUR, () -> { if (!bebe) f.montrer(new EcranBebe(f, () -> new MenuPrincipal(f))); });
    }
    /** Le perso choisi, dans sa tenue : un clic ouvre sa fiche, les flèches passent à un autre. */
    private void perso(Ui ui, double m, double x, double l, double y) {
        Graphics2D g = ui.g;
        Tenue t = Tenue.portee(f.perso);
        AffineTransform avant = g.getTransform();
        if (ui.zone(m - 60, y + 8, 120, 138, true, () -> f.montrer(new ChoixPerso(f)))) ui.grossir(m - 60, y + 8, 120, 138, 1.04);
        Tenue.dessiner(g, t, Tenue.sprites(f.perso, t).arret(), m - 50, y + 10, 100, 0, temps());
        String honneur = Progres.titre();
        ui.texte(f.perso.nom, m, y + (honneur.isEmpty() ? 127 : 123), 17, true, Ui.BLANC);
        g.setTransform(avant);
        // Sa tenue (sinon son arme), et dessous le titre gagné avec les succès
        ajuste(ui, t == null ? f.perso.nomArme : t.nom(), m, y + (honneur.isEmpty() ? 143 : 136), honneur.isEmpty() ? 11.5 : 10.5, l, t == null ? "#999999" : t.rarete().couleur);
        if (!honneur.isEmpty()) ajuste(ui, "« " + honneur + " »", m, y + 149, 10.5, l, "#ffd700");
        ui.bouton("◀", x, y + 46, 36, 36, 15, Ui.Style.CONTOUR, () -> changer(-1));
        ui.bouton("▶", x + l - 36, y + 46, 36, 36, 15, Ui.Style.CONTOUR, () -> changer(1));
    }
    /** Le perso débloqué d'à côté ; s'il n'y en a qu'un, la fiche montre comment avoir les autres. */
    private void changer(int sens) {
        Perso[] tous = Perso.values();
        int i = f.perso.ordinal();
        do i = (i + sens + tous.length) % tous.length; while (!Campagne.debloque(tous[i]) && tous[i] != f.perso);
        if (tous[i] == f.perso) f.montrer(new ChoixPerso(f)); else f.choisir(tous[i]);
    }
    /** Un texte centré, en plus petit s'il est trop long. */
    private static void ajuste(Ui ui, String t, double x, double y, double taille, double place, String couleur) {
        while (taille > 7 && largeur(ui.g, t, police(taille, true, 0)) > place) taille -= 0.25;
        ui.texte(t, x, y, taille, true, couleur);
    }

    /* ---------- En bas : tout le reste ---------- */
    private record Rubrique(String icone, String nom, Runnable action, boolean nouveau) { }
    private void barre(Ui ui, double x, double y) {
        Graphics2D g = ui.g;
        boolean monstre = Progres.liste("nouveautes").stream().anyMatch(n -> n.startsWith("monstre:")), tenue = Progres.liste("nouveautes").stream().anyMatch(n -> !n.startsWith("monstre:"));
        Rubrique[] l = {
            new Rubrique("u1f480", "Boutique", () -> f.montrer(new EcranCaisses(f)), tenue),
            new Rubrique("u1f455", "Vestiaire", () -> f.montrer(new EcranVestiaire(f, this)), tenue),
            new Rubrique("u1f3af", "Défis", () -> f.montrer(new EcranDefis(f)), false),
            new Rubrique("u1f3c6", "Succès", () -> f.montrer(new EcranSucces(f)), false),
            new Rubrique("u1f4d6", "Bestiaire", () -> f.montrer(new EcranBestiaire(f)), monstre),
            new Rubrique("u1f4ca", "Stats", () -> f.montrer(new EcranStats(f)), false) };
        double large = 768.0 / l.length;
        alpha(g, 0.9);
        rect(g, x, y, 768, 44, "#1a1a1a");
        alpha(g, 1);
        ui.cadre(x, y, 768, 44, 1, "#444444");
        for (int i = 0; i < l.length; i++) {
            Rubrique r = l[i];
            double x0 = x + i * large;
            boolean survol = ui.zone(x0, y, large, 44, true, r.action), crane = i == 0;
            if (survol) { rect(g, x0 + 1, y + 1, large - 2, 42, "#3a3a3a"); rect(g, x0 + 1, y + 41, large - 2, 2, Ui.ROUGE); }
            if (i > 0) rect(g, x0, y + 10, 1, 24, "#444444");
            ui.emoji(r.icone, x0 + 24, y + 22, 22);
            double taille = 13.5;
            while (taille > 8 && largeur(g, r.nom, police(taille, true, 0)) > large - 50) taille -= 0.25;
            ui.gauche(r.nom, x0 + 42, y + (crane ? 19.5 : 26.5), taille, true, survol ? Ui.BLANC : "#dddddd");
            if (crane) { String c = Langue.fixe(Progres.compte("cranes") + " " + Langue.traduire("crânes")); ui.gauche(c, x0 + 42, y + 34, Math.min(11, 11 * (large - 48) / largeur(g, c, police(11, true, 0))), true, "#ffb04a"); }
            if (r.nouveau) ui.pastille(x0 + large - 8, y + 6, temps());
        }
    }

    /** Ceux qui se promènent dans le camp, derrière : un clic, et ils répondent. */
    private void habitants(Ui ui) {
        Habitants h = f.fond.habitants;
        double k = ui.l / Monde.largeur, recul = FondMenu.recul();   // du décor à l'écran
        for (Habitants.Habitant r : h.tous()) {
            double x = (r.x - recul) * k, bas = ui.cy() + (r.y - Monde.HAUTEUR / 2) * k;
            if (ui.zone(x - 15 * k, bas - 60 * k, 30 * k, 60 * k, true, () -> h.parler(r)) && h.parle != r) etiquette(ui, r, x, bas - 66 * k);
        }
        Habitants.Habitant q = h.parle;                        // la bulle en dernier, par-dessus les noms
        if (q != null) { double bas = ui.cy() + (q.y - Monde.HAUTEUR / 2) * k; bulle(ui, q, h.bulle, (q.x - recul) * k, bas - 60 * k, bas); }
    }
    private void etiquette(Ui ui, Habitants.Habitant q, double x, double y) {
        double l = largeur(ui.g, q.nom(), police(12.8, true, 0)) + 16, x0 = Math.max(6, x - l / 2);
        teinte(ui.g, 0, 0.75);
        rect(ui.g, x0, y - 14, l, 20);
        ui.texte(q.nom(), x0 + l / 2, y + 0.5, 12.8, true, q.couleur());
    }
    /** Sa réplique, au-dessus de lui ou à ses pieds : elle reste dans le camp, sans cacher ni le titre ni les boutons (quatre lignes au plus). */
    private void bulle(Ui ui, Habitants.Habitant q, String texte, double x, double tete, double pieds) {
        Graphics2D g = ui.g;
        Font police = police(12, true, 0);
        double l = 214, h = 25 + 15 * lignes(g, texte, l - 18, police), x0 = Monde.borner(x - 60, 8, Math.max(8, ui.cx() - 138 - l)), haut = ui.cy() - 141;
        boolean dessous = tete - h - 8 < haut && pieds + 10 + h < ui.cy() + 148;
        double y0 = dessous ? pieds + 10 : Math.max(haut, tete - h - 8), p = Monde.borner(x, x0 + 14, x0 + l - 14), base = dessous ? y0 + 1 : y0 + h - 1;
        couleur(g, "#000000");
        Path2D.Double pointe = new Path2D.Double();
        pointe.moveTo(p - 8, base); pointe.lineTo(p + 8, base); pointe.lineTo(p, base + (dessous ? -9 : 9)); pointe.closePath();
        g.fill(pointe);
        rect(g, x0, y0, l, h);
        rect(g, x0 + 2, y0 + 2, l - 4, h - 4, "#f4efe0");
        rect(g, x0 + 2, y0 + 2, l - 4, 16, "#2a2a2a");
        ui.gauche(q.nom(), x0 + 9, y0 + 14, 11.2, true, q.couleur());
        paragraphe(g, texte, x0 + 9, y0 + 31, l - 18, 15, police, "#1a1a1a", -1);
    }

    /** Sous café, plus de difficulté à choisir : le chemin vers l'antidote. */
    private void sousCafe(Ui ui, double x, double y, double l) {
        boolean survol = ui.zone(x, y, l, 26, true, () -> { EcranCaisses e = new EcranCaisses(f); f.montrer(e); e.onglet(true); });
        rect(ui.g, x, y, l, 26, "#4a1f7a");
        ui.cadre(x, y, l, 26, 2, "#b070ff");
        ajuste(ui, "☕ SOUS CAFÉ · demander l'antidote", x + l / 2, y + 17, 11.5, l - 10, survol ? Ui.BLANC : "#dcb8ff");
    }
    /** En Bébé, tout droit dans la campagne ; sinon, le choix du mode. */
    static void partir(Fenetre f) {
        if (Bebe.choisi()) Campagne.ouvrir(f);
        else f.montrer(Progres.compte("tutoPropose") == 0 ? proposition(f) : new ChoixMode(f));
    }
    /** Toute première partie : le Sergent propose son entraînement. */
    private static Ecran proposition(Fenetre f) { Sauvegarde.ecrire("tutoPropose", 1); return new PropositionSergent(f); }
}
