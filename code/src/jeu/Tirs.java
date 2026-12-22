package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** Les projectiles des quatre armes, les explosions et la foudre en chaîne. */
final class Tirs {
    enum Sorte { BALLE, PLOMB, GRENADE, ECLAIR }
    static final class Projectile {
        Sorte sorte;
        double x, y, vx, vy, l, h, degats, portee = Double.POSITIVE_INFINITY, rotation;
        boolean feu;
        int tir;           // les plombs d'une même salve partagent ce numéro
    }
    private static final class Explosion { double x, y, age, duree = 0.4, rayon = RAYON; List<Paillette> paillettes = List.of(), notes = List.of(); }
    private record Paillette(double vx, double vy, double phase, String couleur) { }
    private static final String[] PAILLETTES = { "#ff6ec7", "#ff2e4d", "#ffffff", "#ffe14d", "#ff9ad5" };
    private static final class Arc { double[][] points; double age; }

    static final double RAYON = 75;
    private static final double DUREE_ARC = 0.35;
    private static final BufferedImage BALLE = Images.une("balle");

    private final Partie p;
    List<Projectile> projectiles = new ArrayList<>();
    private final List<Explosion> explosions = new ArrayList<>();
    private final List<Arc> arcs = new ArrayList<>();
    private int compteur;

    Tirs(Partie p) { this.p = p; }

    int nouveauTir() { return ++compteur; }

    void tirer(Joueur j) {
        nouveauTir();
        j.perso.arme.tirer(this, j);
    }

    Projectile creer(Joueur j, Sorte sorte, double vitesse, double angle, double l, double h, double degats) {
        Projectile t = new Projectile();
        t.sorte = sorte;
        t.x = Joueur.X + Joueur.CANON_X; t.y = j.y + Joueur.CANON_Y;
        t.vx = Math.cos(angle) * vitesse; t.vy = Math.sin(angle) * vitesse;
        t.l = l; t.h = h;
        t.degats = degats + (Math.random() < j.critique ? 1 : 0) + (j.incendiaire ? 1 : 0);
        t.feu = j.incendiaire;
        t.tir = compteur;
        projectiles.add(t);
        return t;
    }

    void maj(double dt) {
        List<Projectile> restants = new ArrayList<>();
        for (Projectile t : projectiles) if (avancer(t, dt)) restants.add(t);
        projectiles = restants;
        for (Explosion e : explosions) e.age += dt;
        explosions.removeIf(e -> e.age >= e.duree);
        for (Arc a : arcs) a.age += dt;
        arcs.removeIf(a -> a.age >= DUREE_ARC);
    }

    private boolean avancer(Projectile t, double dt) {
        double dx = t.vx * Monde.echelleX * dt, dy = t.vy * dt;
        // Tout le trajet de l'image, pour ne jamais traverser un zombie
        Boite trajet = new Boite(t.x, Math.min(t.y, t.y + dy), t.l + dx, t.h + Math.abs(dy));
        t.x += dx;
        t.y += dy;
        t.portee -= Math.hypot(dx / Monde.echelleX, dy);
        t.rotation += dt * 12;
        Monstre cible = null;
        for (Monstre z : p.monstres) if (trajet.touche(z.silhouette()) && (cible == null || z.x < cible.x)) cible = z;
        if (t.sorte == Sorte.GRENADE) {   // un muret ou une voiture avant le premier zombie : elle explose contre
            double mur = p.regle().obstacle(trajet);
            if (!Double.isNaN(mur) && (cible == null || cible.x > mur)) { t.x = mur - t.l; exploser(t.x + 5, t.y + 5, t.degats, t.tir); return false; }
        }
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
        return t.x < Monde.largeur && t.y > -20 && t.y < Monde.HAUTEUR + 20;
    }

    void exploser(double x, double y, double degats, int tir) { exploser(x, y, degats, tir, false); }
    /** duCiel : une bombe qui tombe, aucun mur ne protège d'elle. */
    void exploser(double x, double y, double degats, int tir, boolean duCiel) {
        double rayon = RAYON * p.regle().souffle();
        p.regle().explosion(x, y, rayon, duCiel);
        for (Monstre z : List.copyOf(p.monstres)) {
            if (!duCiel && p.regle().protege(x, y, z)) continue;
            Boite b = z.boite();
            double dx = Math.max(Math.max(b.x() - x, 0), x - b.x() - b.l()), dy = Math.max(Math.max(b.y() - y, 0), y - b.y() - b.h());
            if (dx * dx + dy * dy <= rayon * rayon) p.toucher(z, degats, tir);
        }
        Explosion e = new Explosion();
        e.x = x; e.y = y; e.rayon = rayon;
        if (p.joueur.tenue != null && p.joueur.tenue.id().equals("mira_teto")) {   // Kasane Teto : des paillettes et des notes de musique à la place du feu
            e.duree = 1.1;
            e.paillettes = new ArrayList<>();
            for (int i = 0; i < 26; i++) {
                double angle = Math.random() * Math.PI * 2, v = rayon * (0.6 + Math.random() * 1.4);
                e.paillettes.add(new Paillette(Math.cos(angle) * v, Math.sin(angle) * v - rayon * 0.4, Math.random() * 6, PAILLETTES[i % 5]));
            }
            e.notes = new ArrayList<>();
            for (int i = 0; i < 5; i++) e.notes.add(new Paillette((i - 2) * rayon * 0.42 + (Math.random() - 0.5) * 12, -rayon * (0.7 + Math.random() * 0.6), Math.random() * 6, PAILLETTES[i]));
        }
        explosions.add(e);
        Son.effet("explosion");
        if (rayon < RAYON * 0.85 && !duCiel) Son.effet("pschitt");   // la mèche mouillée
        Manette.vibrer(0.35, 50);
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

    void dessiner(Graphics2D g) {
        AffineTransform avant = g.getTransform();
        for (Projectile t : projectiles) {
            if (t.feu) {
                alpha(g, 0.55); rect(g, t.x - 10, t.y - 2, t.l + 10, t.h + 4, "#ff7a1a");
                alpha(g, 0.8); rect(g, t.x - 4, t.y, t.l + 4, t.h, "#ffd23c");
                alpha(g, 1);
            }
            switch (t.sorte) {
                case BALLE -> image(g, BALLE, t.x, t.y, t.l, t.h);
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
        double eclat = Math.min(1, t / 0.8);   // elles s'éteignent avant les notes
        alpha(g, 1 - eclat * eclat);
        for (Paillette s : e.paillettes) {
            double x = e.x + s.vx * t, y = e.y + s.vy * t + e.rayon * 1.2 * t * t, r = taille * (0.5 + 0.5 * Math.abs(Math.sin(t * 18 + s.phase)));
            rect(g, x - r, y - taille / 4, r * 2, taille / 2, s.couleur);
            rect(g, x - taille / 4, y - r, taille / 2, r * 2);
        }
        // Les notes montent en se dandinant
        alpha(g, Math.min(1, 2.5 * (1 - q)));
        double n = Math.max(1, e.rayon / 38);
        for (Paillette s : e.notes) note(g, e.x + s.vx * Math.min(1, t * 2.5) + Math.sin(t * 9 + s.phase) * 4, e.y + s.vy * t, n, s.couleur);
    }
    private static void note(Graphics2D g, double x, double y, double n, String couleur) {
        for (int k = 0; k < 2; k++) {   // le contour, puis la couleur
            double b = k == 0 ? n : 0;
            String c = k == 0 ? "#33101c" : couleur;
            rect(g, x - 3 * n - b, y - b, 4 * n + 2 * b, 3 * n + 2 * b, c);
            rect(g, x - b, y - 8 * n - b, n + 2 * b, 9 * n + 2 * b, c);
            rect(g, x + n - b, y - 8 * n - b, 2 * n + 2 * b, 2 * n + 2 * b, c);
            rect(g, x + 2 * n - b, y - 6 * n - b, n + 2 * b, 2 * n + 2 * b, c);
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
