package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;
import jeu.base.Boite;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Mission;
import jeu.monstres.Monstre;
import jeu.persos.Joueur;
import jeu.persos.Tirs;

/** Des civils courent vers le camp au milieu des zombies : en toucher trop fait perdre. Les pouvoirs les épargnent. */
public class Refugies extends Regle {
    private static final double TAILLE = 64;
    private static final List<BufferedImage[]> MARCHES = java.util.stream.Stream.of("a", "b", "c", "d").map(q -> Images.toutes("campagne/refugies/" + q)).filter(q -> q.length > 0).toList();
    private static final String[][] HABITS = { { "#3a7ac8", "#4a3a2a" }, { "#48a058", "#2a3a58" }, { "#d8a03a", "#5a4a3a" }, { "#c85a8a", "#3a3a4a" } };
    private static final class Civil { double x, y, vitesse, age, touche = -1; int genre; Boite boite() { return new Boite(x + 23, y + TETES[genre], 23, PIEDS - TETES[genre]); } }
    private static final double[] TETES = { 15, 15, 20, 19 };   // le haut du crâne de chacun, un peu en dedans : une balle qui le frôle ne compte pas
    private static final double PIEDS = 60, COEUR = 1.5;

    private final List<Civil> civils = new ArrayList<>();
    private double prochain = 3;
    private int erreurs, sauves;

    private int permis() { return (int) mode("erreurs"); }
    @Override public String suffixe() { return " · ⚠ " + erreurs + " / " + permis() + " · ✅ " + sauves; }
    @Override public boolean alerte() { return erreurs >= permis() - 1; }

    @Override public boolean maj(double dt) {
        if ((prochain -= dt) <= 0) {
            prochain = mode("civils") * Monde.hasard(0.7, 1.3);
            Civil c = new Civil();
            c.x = Monde.largeur; c.y = Monde.yAuHasard(); c.vitesse = Monde.hasard(78, 108); c.genre = (int) (Math.random() * 4);
            civils.add(c);
        }
        for (Civil c : civils) {
            c.age += dt;
            if (c.touche >= 0) { c.touche += dt; continue; }
            c.x -= c.vitesse * Monde.echelleX * dt;
            if (c.x < -TAILLE) sauves++;
        }
        civils.removeIf(c -> c.x < -TAILLE || c.touche > 1.6);
        return false;
    }
    private void blesser(Civil c) {
        if (c.touche >= 0 || m.termine()) return;
        c.touche = 0;
        erreurs++;
        Son.effet("degat");
        p.secouer(1);
        p.bandeau("ERREUR " + erreurs + " / " + permis());
        if (erreurs >= permis()) m.terminer(false, "civils");
    }
    /** Le civil le plus proche que ce tir toucherait avant son monstre. */
    @Override public boolean barre(Tirs.Projectile t, Boite trajet, Monstre cible) {
        if (t.pouvoir || m.bebe) return false;
        Civil touche = null;
        double avant = cible == null ? 1e9 : cible.silhouette().x();
        double retrait = Math.max(0, trajet.h() / 2 - COEUR);
        Boite coeur = new Boite(trajet.x(), trajet.y() + retrait, trajet.l(), trajet.h() - 2 * retrait);   // le milieu de la balle, pas ses bords
        for (Civil c : civils) if (c.touche < 0 && c.x + 23 < avant && coeur.touche(c.boite())) { touche = c; avant = c.x + 23; }
        if (touche == null) return false;
        if (t.sorte == Tirs.Sorte.GRENADE) p.tirs.exploser(t.x + 5, t.y + 5, t.degats, t.numero()); else blesser(touche);
        return true;
    }
    @Override public void explosion(double x, double y, double rayon, boolean duCiel) {
        if (!duCiel) for (Civil c : List.copyOf(civils)) if (Math.hypot(c.x + 32 - x, c.y + 32 - y) < rayon) blesser(c);
    }
    @Override public boolean epargne(double y, double x) {
        double ligne = y + Joueur.CANON_Y + 5;
        for (Civil c : civils) if (c.touche < 0 && c.x < x + 30 && c.x > Joueur.X && ligne > c.y + TETES[c.genre] - 4 && ligne < c.y + PIEDS + 4) return true;
        return false;
    }

    @Override public void dessinerSol(Graphics2D g) {
        for (Civil c : civils) if (c.touche >= 0) dessiner(g, c);
    }
    @Override public void dessinerDessus(Graphics2D g) {
        for (Civil c : civils) if (c.touche < 0) dessiner(g, c);
    }
    private static void dessiner(Graphics2D g, Civil c) {
        var droit = g.getTransform();
        if (c.touche >= 0) {   // il trébuche, puis on l'évacue
            alpha(g, Math.min(1, (1.6 - c.touche) * 2));
            g.translate(c.x + 32, c.y + TAILLE); g.rotate(Math.min(1, c.touche * 4) * Math.PI / 2); g.translate(-c.x - 32, -c.y - TAILLE);
        }
        int pas = (int) (c.age / 0.09);
        if (!MARCHES.isEmpty()) { BufferedImage[] s = MARCHES.get(c.genre % MARCHES.size()); image(g, s[pas % s.length], c.x, c.y, TAILLE, TAILLE); }
        else {
            double b = pas % 2 == 0 ? 0 : 1, e = Math.sin(c.age * 14) * 6;
            String haut = HABITS[c.genre][0], bas = HABITS[c.genre][1];
            rect(g, c.x + 28 + e, c.y + 44, 6, 19, bas); rect(g, c.x + 32 - e, c.y + 44, 6, 19, bas);
            rect(g, c.x + 25, c.y + 22 + b, 16, 24, haut); rect(g, c.x + 38, c.y + 21 + b, 8, 17, "#8a5a30");   // son sac
            rect(g, c.x + 20, c.y + 8 + b, 4, 20, haut); rect(g, c.x + 20, c.y + 4 + b, 4, 5, "#e8b890");      // il fait signe
            rect(g, c.x + 27, c.y + 8 + b, 12, 13, "#e8b890"); rect(g, c.x + 27, c.y + 5 + b, 13, 5, "#5a3a20");
        }
        g.setTransform(droit);
        alpha(g, 1);
    }
    @Override public String resume() { return "Repousser les zombies sans toucher les réfugiés"; }
    /** Tout le monde au camp, et personne n'est passé : l'exploit ne compte qu'en hardcore. */
    @Override public void terminer(boolean victoire) { if (victoire && p.hardcore && !m.bebe && erreurs == 0 && p.viesPerdues == 0) Mission.exploit("tousSauves", 1); }
    /** Combien sont arrivés au camp. */
    public int sauves() { return sauves; }
    public int erreurs() { return erreurs; }
}
