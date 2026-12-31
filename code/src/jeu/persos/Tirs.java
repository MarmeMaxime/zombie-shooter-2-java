package jeu.persos;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import jeu.base.Boite;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.commandes.Manette;
import jeu.modes.Bizarrerie;
import jeu.monstres.AntiEmeute;
import jeu.monstres.Monstre;
import jeu.partie.Contrat;
import jeu.partie.Partie;

/** Les projectiles des quatre armes, les explosions et la foudre en chaîne. */
public final class Tirs {
    public enum Sorte { BALLE, PLOMB, GRENADE, ECLAIR }
    public static final class Projectile {
        public Sorte sorte;
        public double x, y, vx, vy, l, h, degats, portee = Double.POSITIVE_INFINITY, rotation;
        boolean feu;
        boolean charge;    // Le Prototype en pleine rafale : sa balle laisse une traînée bleue (rien que pour les yeux)
        public boolean pouvoir;   // tirée pendant la Rafale
        public int rebonds;       // Ricochet : combien il en a déjà fait
        public int numero() { return tir; }
        int tir;           // les plombs d'une même salve partagent ce numéro
    }
    private static final class Explosion { double x, y, age, duree = 0.4, rayon = RAYON; List<Paillette> paillettes = List.of(); }
    private record Paillette(double vx, double vy, double phase, String couleur) { }
    public static final String[] PAILLETTES = { "#ff6ec7", "#ff2e4d", "#ffffff", "#ffe14d", "#ff9ad5" };
    private static final class Arc { double[][] points; double age; }

    static final double RAYON = 75;
    private static final int REBONDS = 3;
    private static final double DUREE_ARC = 0.35;
    private static final BufferedImage BALLE = Images.une("balle");

    private final Partie p;
    public List<Projectile> projectiles = new ArrayList<>();
    private final List<Explosion> explosions = new ArrayList<>();
    private final List<Arc> arcs = new ArrayList<>();
    private int compteur;
    /** Le contrat « Économe » : pour chaque tir en l'air, ses projectiles restants ; retiré dès que l'un d'eux touche. */
    private final Map<Integer, Integer> comptes = new HashMap<>();
    /** Qui a tiré, tel qu'il était à ce moment-là (au relais, un autre perso a pu prendre sa place depuis). */
    public record Auteur(Joueur joueur, Perso perso, Tenue tenue) { }
    /** Le numéro du premier tir de chaque suite, et son auteur. Ce qui est encore en l'air reste à lui. */
    private final TreeMap<Integer, Auteur> auteurs = new TreeMap<>();

    public Tirs(Partie p) { this.p = p; }

    public int nouveauTir() { return nouveauTir(p.joueur); }
    public int nouveauTir(Joueur j) {
        compteur++;
        Auteur a = new Auteur(j, j.perso, j.tenue);
        if (auteurs.isEmpty() || !auteurs.lastEntry().getValue().equals(a)) auteurs.put(compteur, a);
        if (auteurs.size() > 500) auteurs.pollFirstEntry();   // (à deux, les tirs s'alternent ; les plus vieux sont tombés depuis longtemps)
        return compteur;
    }

    public Auteur auteur(int tir) {
        var e = auteurs.floorEntry(tir);
        return e != null ? e.getValue() : new Auteur(p.joueur, p.joueur.perso, p.joueur.tenue);
    }
    private boolean teto(int tir) {
        Tenue t = auteur(tir).tenue();
        return t != null && t.id().equals("mira_teto");
    }

    void tirer(Joueur j) {
        nouveauTir(j);
        j.perso.arme.tirer(this, j);
        if (teto(compteur)) Son.effet("fusee", Monde.hasard(0.9, 1.15));
    }

    Projectile creer(Joueur j, Sorte sorte, double vitesse, double angle, double l, double h, double degats) {
        Projectile t = new Projectile();
        t.sorte = sorte;
        t.x = j.gauche ? j.x + Joueur.TAILLE - Joueur.CANON_X - l : j.x + Joueur.CANON_X; t.y = j.y + Joueur.CANON_Y;
        t.vx = Math.cos(angle) * vitesse * (j.gauche ? -1 : 1); t.vy = Math.sin(angle) * vitesse;
        t.l = l; t.h = h;
        t.degats = degats + (Math.random() < j.critique ? 1 : 0) + (j.incendiaire ? 1 : 0);
        t.feu = j.incendiaire;
        t.charge = j.pouvoir.enRafale() && Prototype.porte(j);
        t.pouvoir = j.pouvoir.enRafale();
        t.tir = compteur;
        projectiles.add(t);
        if (!t.pouvoir && p.sousContrat(Contrat.ECONOME)) comptes.merge(t.tir, 1, Integer::sum);
        return t;
    }

    /** Ce tir a touché quelqu'un : il ne coûte rien. */
    public void reussi(int tir) { comptes.remove(tir); }
    private void tombe(Projectile t) {
        Integer n = comptes.get(t.tir);
        if (n == null) return;
        if (n > 1) { comptes.put(t.tir, n - 1); return; }
        comptes.remove(t.tir);
        if (p.sousContrat(Contrat.ECONOME)) p.vagues.tirRate();
    }

    public void maj(double dt) {
        if (!comptes.isEmpty() && !p.sousContrat(Contrat.ECONOME)) comptes.clear();
        List<Projectile> restants = new ArrayList<>();
        for (Projectile t : projectiles) if (avancer(t, dt)) restants.add(t); else tombe(t);
        projectiles = restants;
        for (Explosion e : explosions) e.age += dt;
        explosions.removeIf(e -> e.age >= e.duree);
        for (Arc a : arcs) a.age += dt;
        arcs.removeIf(a -> a.age >= DUREE_ARC);
    }

    private boolean avancer(Projectile t, double dt) {
        double dx = t.vx * Monde.echelleX * dt, dy = t.vy * dt;
        // Tout le trajet de l'image, pour ne jamais traverser un zombie
        Boite trajet = new Boite(Math.min(t.x, t.x + dx), Math.min(t.y, t.y + dy), t.l + Math.abs(dx), t.h + Math.abs(dy));
        t.x += dx;
        t.y += dy;
        // Ricochet : la portée ne compte qu'après le dernier rebond, sinon tout le monde n'atteindrait pas le bord
        if (!p.a(Bizarrerie.RICOCHET) || t.rebonds >= REBONDS) t.portee -= Math.hypot(dx / Monde.echelleX, dy);
        t.rotation += dt * 12;
        Monstre cible = null;
        for (Monstre z : p.monstres) if (trajet.touche(z.silhouette()) && (cible == null || (dx < 0 ? z.x > cible.x : z.x < cible.x))) cible = z;
        if (cible != null) reussi(t.tir);
        if (t.sorte == Sorte.GRENADE) {   // un muret ou une voiture avant le premier zombie : elle explose contre
            double mur = p.regle().obstacle(trajet);
            if (!Double.isNaN(mur) && (cible == null || cible.x > mur)) { t.x = mur - t.l; exploser(t.x + 5, t.y + 5, t.degats, t.tir); return false; }
        }
        if (p.surprises != null && p.surprises.tiree(trajet, cible)) {   // la caisse larguée
            reussi(t.tir);
            if (t.sorte == Sorte.GRENADE) exploser(t.x + 5, t.y + 5, t.degats, t.tir);
            return false;
        }
        if (p.regle().barre(t, trajet, cible) || p.vannes != null && p.vannes.ouvrir(trajet, cible)) return false;
        if (cible != null) {
            switch (t.sorte) {
                case GRENADE -> exploser(t.x + 5, t.y + 5, t.degats, t.tir);
                case ECLAIR -> foudroyer(t, cible);
                default -> p.toucher(cible, t.degats, t.tir);
            }
            return false;
        }
        if (p.regle().arrete(trajet)) return false;
        if (t.portee <= 0) {
            if (t.sorte == Sorte.GRENADE) exploser(t.x + 5, t.y + 5, t.degats, t.tir);
            return false;
        }
        if (p.a(Bizarrerie.RICOCHET) && t.rebonds < REBONDS) rebondir(t);
        return t.x < Monde.largeur && t.x > -40 && t.y > -20 && t.y < Monde.HAUTEUR + 20;
    }

    /** Il repart un peu de travers : revenir sur sa propre ligne n'aurait aucun intérêt. */
    private static void rebondir(Projectile t) {
        boolean cote = t.vx > 0 && t.x + t.l >= Monde.largeur || t.vx < 0 && t.x <= 0, sol = t.vy > 0 && t.y + t.h >= Monde.HAUTEUR || t.vy < 0 && t.y <= 0;
        if (!cote && !sol) return;
        t.rebonds++;
        t.x = Monde.borner(t.x, 0, Monde.largeur - t.l);   // (un éclair va si vite qu'il a déjà dépassé)
        t.y = Monde.borner(t.y, 0, Monde.HAUTEUR - t.h);
        if (sol) t.vy = -t.vy;
        if (cote) { t.vx = -t.vx; t.vy += Math.abs(t.vx) * Monde.hasard(-0.3, 0.3); }
        Son.effet("clang", 1.6);
    }

    public void exploser(double x, double y, double degats, int tir) { exploser(x, y, degats, tir, false); }
    /** duCiel : une bombe qui tombe, aucun mur ne protège d'elle. */
    void exploser(double x, double y, double degats, int tir, boolean duCiel) {
        double rayon = RAYON * p.regle().souffle();
        souffler(x, y, rayon, degats, tir, duCiel);
        montrer(x, y, rayon, tir, duCiel);
    }
    /** Ce que fait une explosion : elle blesse tout le monde dans ce rayon, et ça s'entend. Le dessin et le son sont à part. */
    public void souffler(double x, double y, double rayon, double degats, int tir, boolean duCiel) {
        p.regle().explosion(x, y, rayon, duCiel);
        if (p.surprises != null) p.surprises.souffle(x, y, rayon);
        for (Monstre z : List.copyOf(p.monstres)) {
            if (!duCiel && p.regle().protege(x, y, z)) continue;
            Boite b = z.boite();
            double dx = Math.max(Math.max(b.x() - x, 0), x - b.x() - b.l()), dy = Math.max(Math.max(b.y() - y, 0), y - b.y() - b.h());
            if (dx * dx + dy * dy <= rayon * rayon) p.toucher(z, degats, tir);
        }
    }
    private void montrer(double x, double y, double rayon, int tir, boolean duCiel) {
        Explosion e = new Explosion();
        e.x = x; e.y = y; e.rayon = rayon;
        if (teto(tir)) {   // Kasane Teto : des paillettes à la place du feu, et un claquement de feu d'artifice
            e.duree = 0.8;
            e.paillettes = new ArrayList<>();
            for (int i = 0; i < 26; i++) {
                double angle = Math.random() * Math.PI * 2, v = rayon * (0.6 + Math.random() * 1.4);
                e.paillettes.add(new Paillette(Math.cos(angle) * v, Math.sin(angle) * v - rayon * 0.4, Math.random() * 6, PAILLETTES[i % 5]));
            }
        }
        explosions.add(e);
        Son.effet("explosion");
        if (teto(tir)) Son.effet("artifice", Monde.hasard(0.9, 1.15));
        if (rayon < RAYON * 0.85 && !duCiel) Son.effet("pschitt");   // la mèche mouillée
        Manette.vibrer(p.joueurs.indexOf(auteur(tir).joueur()), 0.35, 50);
    }

    // La foudre saute deux fois vers le zombie le plus proche ; un Anti-émeute l'arrête
    private void foudroyer(Projectile t, Monstre premier) {
        List<Monstre> touches = new ArrayList<>(List.of(premier));
        for (int k = 0; k < 2; k++) {
            Monstre de = touches.getLast(), suivant = null;
            if (de instanceof AntiEmeute) break;
            double meilleure = 110;
            for (Monstre z : p.monstres) {
                if (touches.contains(z) || z.x >= Monde.largeur - z.taille * 0.3 || z.sousTerre()) continue;
                double d = Math.hypot((z.cx() - de.cx()) / Monde.echelleX, z.cy() - de.cy());
                if (d <= meilleure) { meilleure = d; suivant = z; }
            }
            if (suivant == null) break;
            touches.add(suivant);
        }
        double[][] points = new double[touches.size() + 1][];
        points[0] = new double[] { t.x, t.y + t.h / 2 };
        for (int i = 0; i < touches.size(); i++) points[i + 1] = new double[] { touches.get(i).cx(), touches.get(i).cy() };
        eclair(points);
        for (Monstre z : touches) { z.foudroye = true; p.toucher(z, t.degats, t.tir); }
        Son.effet("foudreImpact");
    }

    void eclair(double[]... points) { Arc a = new Arc(); a.points = points; arcs.add(a); }

    public void dessiner(Graphics2D g) {
        AffineTransform avant = g.getTransform();
        for (Projectile t : projectiles) {
            g.setTransform(avant);
            if (t.vx < 0) { g.translate(2 * t.x + t.l, 0); g.scale(-1, 1); }
            if (t.feu) {
                alpha(g, 0.55); rect(g, t.x - 10, t.y - 2, t.l + 10, t.h + 4, "#ff7a1a");
                alpha(g, 0.8); rect(g, t.x - 4, t.y, t.l + 4, t.h, "#ffd23c");
                alpha(g, 1);
            }
            switch (t.sorte) {
                case BALLE -> {
                    if (t.charge) {
                        alpha(g, 0.75); rect(g, t.x - 40, t.y, 40 + t.l, t.h, "#1478f0");
                        alpha(g, 1); rect(g, t.x - 26, t.y + 2, 26 + t.l, t.h - 4, "#5ae6ff");
                        alpha(g, 1); rect(g, t.x - 6, t.y + 3.5, 6 + t.l, t.h - 7, "#ffffff");
                    } else image(g, BALLE, t.x, t.y, t.l, t.h);
                }
                case PLOMB -> rect(g, t.x, t.y, t.l, t.h, "#ffd541");
                case ECLAIR -> {
                    alpha(g, 0.4); rect(g, t.x - 6, t.y - 2, t.l + 6, t.h + 4, "#2ab8ff");
                    alpha(g, 1); rect(g, t.x, t.y + 1, t.l, t.h - 2, "#c8f8ff");
                }
                case GRENADE -> {
                    g.translate(t.x + 5, t.y + 5); g.rotate(t.rotation);
                    couleur(g, "#3d4a22"); ovale(g, 0, 0, 6, 6);
                    couleur(g, "#111111"); contour(g, 0, 0, 6, 6, 2);
                    rect(g, -2, -9, 4, 4, "#f9a31b");
                    g.setTransform(avant);
                }
            }
        }
        g.setTransform(avant);
        for (Arc a : arcs) dessinerArc(g, a);
        for (Explosion e : explosions) {
            if (!e.paillettes.isEmpty()) { dessinerPaillettes(g, e); continue; }
            double q = e.age / 0.4, r1 = e.rayon * (0.4 + 0.6 * q), r2 = e.rayon * 0.5 * (1 - q);
            alpha(g, 1 - q);
            couleur(g, "#ff7a1a"); ovale(g, e.x, e.y, r1, r1);
            couleur(g, "#ffe14d"); ovale(g, e.x, e.y, r2, r2);
        }
        alpha(g, 1);
    }

    private static void dessinerPaillettes(Graphics2D g, Explosion e) {
        double q = e.age / e.duree, t = e.age, taille = Math.max(2, e.rayon / 14);
        if (q < 0.4) {
            alpha(g, 0.6 * (1 - q / 0.4));
            couleur(g, "#ff9ad5"); ovale(g, e.x, e.y, e.rayon * (0.5 + q), e.rayon * (0.5 + q));
        }
        alpha(g, Math.max(0, 1 - q * q));
        for (Paillette s : e.paillettes) {
            double x = e.x + s.vx * t, y = e.y + s.vy * t + e.rayon * 1.2 * t * t, r = taille * (0.5 + 0.5 * Math.abs(Math.sin(t * 18 + s.phase)));
            rect(g, x - r, y - taille / 4, r * 2, taille / 2, s.couleur);
            rect(g, x - taille / 4, y - r, taille / 2, r * 2);
        }
    }

    private void dessinerArc(Graphics2D g, Arc a) {
        int visible = Math.min(a.points.length - 1, (int) (a.age / 0.05) + 1);
        double visibilite = 1 - a.age / DUREE_ARC;
        double[] epaisseurs = { 7, 3, 1.5 }, alphas = { 0.35, 0.9, 1 };
        String[] couleurs = { "#2ab8ff", "#5ae6ff", "#ffffff" };
        for (int c = 0; c < 3; c++) {
            Path2D trace = new Path2D.Double();
            for (int k = 0; k < visible; k++) {   // une ligne brisée, redessinée à chaque image : elle grésille
                double[] u = a.points[k], v = a.points[k + 1];
                int n = Math.max(3, (int) (Math.hypot(v[0] - u[0], v[1] - u[1]) / 12));
                trace.moveTo(u[0], u[1]);
                for (int i = 1; i < n; i++) trace.lineTo(u[0] + (v[0] - u[0]) * i / n + (Math.random() - 0.5) * 10, u[1] + (v[1] - u[1]) * i / n + (Math.random() - 0.5) * 10);
                trace.lineTo(v[0], v[1]);
            }
            alpha(g, visibilite * alphas[c]);
            couleur(g, couleurs[c]);
            trait(g, epaisseurs[c]);
            g.draw(trace);
        }
        alpha(g, visibilite);
        couleur(g, "#c8f8ff");
        for (int k = 1; k <= visible; k++) { double r = 6 + 4 * Math.random(); ovale(g, a.points[k][0], a.points[k][1], r, r); }
        alpha(g, 1);
    }
}
