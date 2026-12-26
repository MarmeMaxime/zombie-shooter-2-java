package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.*;
import jeu.base.Boite;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Decors;
import jeu.campagne.Mission;
import jeu.commandes.Commande;
import jeu.monstres.Espece;
import jeu.monstres.Guetteur;
import jeu.monstres.Monstre;
import jeu.persos.Joueur;
import jeu.persos.Tirs;

/** Traverser le désert, sans limite de temps. Les zombies errent au hasard ; le bruit d'un tir ou d'une explosion attire ceux d'à côté. */
public class Desert extends Regle {
    private static final double BRUIT = 235, BOUM = 400, SOUFFLE = 70;
    private static final String SABLE = "decors/sable";   // il se répète tous les 800
    private static final class Rocher { double x, y, l, h; String image; }      // x : sur la route, en partant du joueur
    private record Forme(String image, double l, double h) { }
    private static final Forme[] FORMES = { new Forme("rocher1", 67, 55), new Forme("rocher1", 67, 55), new Forme("rocher2", 56, 48), new Forme("rocher2", 56, 48), new Forme("cactus", 40, 58), new Forme("epave", 108, 54) };
    private static final class Bidon { double x, y; double meche = -1; }
    private static final class Errance { double vx, vy, reste; }
    private record Cercle(double x, double y, double rayon, double[] age) { }

    private final List<Rocher> rochers = new ArrayList<>();
    private final List<Bidon> bidons = new ArrayList<>();
    private final Map<Monstre, Errance> errants = new HashMap<>();
    private final Map<Monstre, Double> alertes = new HashMap<>();            // depuis quand
    private final List<Cercle> cercles = new ArrayList<>();
    private final List<double[]> restes = new ArrayList<>();                 // les bidons déjà sautés
    private double parcouru;
    private boolean frotte;          // il pousse contre un rocher
    private boolean repere;          // quelqu'un l'a vu ou entendu

    private double distance() { return d.nombre("distance"); }
    /** Où se trouve à l'écran un point de la route. */
    private double ecran(double route) { return Joueur.X + Joueur.TAILLE + (route - parcouru) * Monde.echelleX; }
    @Override public boolean sansLigne() { return true; }
    @Override public boolean tue(Monstre z) { return true; }
    @Override public void go() { if (!m.bebe) p.bandeau("AVANCER : " + Commande.AVANCER.libelle()); }

    /* ---------- La traversée ---------- */
    /** Toujours la même route, tirée de « graine » : on peut l'apprendre. */
    @Override public void demarrer() {
        Random r = new Random((long) d.nombre("graine", 7));
        double hasard = 0;
        double x = 380;
        while (x < distance() - 150) {
            Rocher q = new Rocher();
            Forme f = FORMES[r.nextInt(FORMES.length)];
            q.image = f.image; q.l = f.l; q.h = f.h;
            do q.y = 30 + r.nextDouble() * 270; while (Math.abs(q.y - hasard) < 60);
            hasard = q.y;
            q.x = x;
            rochers.add(q);
            if (r.nextDouble() < 0.36) { Bidon b = new Bidon(); b.x = x + 60 + r.nextDouble() * 50; b.y = 40 + r.nextDouble() * 280; if (libre(b.x, b.y)) bidons.add(b); }
            x += (q.l + 62) / 0.75 + r.nextDouble() * 60;   // toujours la place de passer entre deux, même sur un écran étroit
        }
        double part = mode("zombies");
        for (int i = 0; i < part; i++) {
            double la = 460 + (distance() - 560) * (i + r.nextDouble() * 0.9) / part;
            poser(r.nextDouble() < d.nombre("tanks") ? Espece.TANK : Espece.NORMAL, la, Monde.Y_MIN + r.nextDouble() * (Monde.Y_MAX - Monde.Y_MIN));
        }
        for (double[] g : d.de("guetteurs").mode(p.hardcore).liste().stream().map(q -> new double[] { q.liste().get(0).nombre(), q.liste().get(1).nombre() }).toList()) {
            rochers.removeIf(q -> Math.abs(q.x - g[0]) < 80 && q.y + q.h > g[1] - 4 && q.y < g[1] + 64);   // (jamais dans un rocher)
            Monstre z = poser(Espece.GUETTEUR, g[0], g[1]);
            if (z instanceof Guetteur q) q.poste = true;
        }
    }
    private boolean libre(double x, double y) { for (Rocher q : rochers) if (Math.abs(q.x - x) < 90 && y < q.y + q.h + 6 && y + 40 > q.y) return false; return true; }
    private Monstre poser(Espece e, double route, double y) {
        Monstre z = p.ajouter(e);
        z.x = ecran(route); z.y = y;
        if (e != Espece.GUETTEUR) errants.put(z, new Errance());
        return z;
    }

    @Override public boolean maj(double dt) {
        Joueur j = p.joueur;
        double pas = d.nombre("vitesse") * dt;
        j.avance = (j.avancer || j.avancerManette || m.bebe && frotte) && parcouru < distance() && !bloque(j.y, pas);
        if (j.avance) { parcouru += pas; p.decalerMonde(pas * Monde.echelleX); }
        longer(j);
        for (Cercle c : cercles) c.age[0] += dt;
        cercles.removeIf(c -> c.age[0] > 0.5);
        for (Bidon b : List.copyOf(bidons)) if (b.meche >= 0 && (b.meche -= dt) < 0) sauter(b, p.tirs.nouveauTir(j));
        if (parcouru >= distance()) { m.terminer(true); return true; }
        return true;   // tout le monde est déjà là
    }
    @Override public void terminer(boolean victoire) {
        p.joueur.avance = false;
        if (victoire && !m.bebe && !repere) Mission.exploit("jamaisVu", 1);
    }
    public boolean repere() { return repere; }

    /** Les pieds du joueur à cette hauteur, un pas plus loin, seraient dans ce rocher. */
    private boolean dedans(Rocher q, double y, double pas) {
        double x0 = ecran(q.x) - pas * Monde.echelleX;
        return x0 < Joueur.X + 48 && x0 + q.l > Joueur.X + 16 && y + 62 > q.y + 14 && y + 34 < q.y + q.h;
    }
    private boolean bloque(double y, double pas) { for (Rocher q : rochers) if (dedans(q, y, pas)) return true; return false; }
    public boolean frotte() { return frotte; }
    /** Il ne monte pas sur un rocher : il glisse le long. */
    private void longer(Joueur j) {
        frotte = false;
        for (Rocher q : rochers) if (dedans(q, j.y, 0)) {
            frotte = true;
            double haut = q.y + 14 - 62, bas = q.y + q.h - 34;
            j.y = haut >= Monde.Y_MIN && (j.y - haut < bas - j.y || bas > Monde.Y_MAX) ? haut : Math.min(Monde.Y_MAX, bas);
        }
    }

    /* ---------- Le bruit ---------- */
    @Override public void tir(Joueur j) { bruit(j.cx(), j.cy(), BRUIT); }
    private void bruit(double x, double y, double rayon) {
        cercles.add(new Cercle(x, y, rayon, new double[1]));
        for (Monstre z : List.copyOf(p.monstres)) if (Math.hypot((z.cx() - x) / Monde.echelleX, z.cy() - y) < rayon) reagir(z);
    }
    /** Il a entendu, ou pris un coup : il attaque ; un Guetteur, lui, hurle. */
    private void reagir(Monstre z) { if (z instanceof Guetteur g) g.entendre(); else alerter(z); }
    @Override public void blesse(Monstre z) { reagir(z); }
    private void alerter(Monstre z) {
        if (errants.remove(z) == null) return;
        repere = true;
        alertes.put(z, 0.0);
        z.versDroite = false;
    }
    @Override public boolean cri(Monstre g) {
        repere = true;
        cercles.add(new Cercle(g.cx(), g.y + 14, 700, new double[1]));
        for (Monstre z : List.copyOf(errants.keySet())) if (z.x < Monde.largeur + 120) alerter(z);
        if (g instanceof Guetteur q) q.attaque = true;   // et il vient aussi
        alertes.put(g, 0.0);
        return true;
    }
    @Override public boolean porte(Monstre z) { return errants.containsKey(z); }   // il va où il veut

    @Override public void apres(double dt) {
        errants.keySet().retainAll(p.monstres);
        alertes.keySet().retainAll(p.monstres);
        p.monstres.removeIf(z -> z.x < -120);
        errants.forEach((z, e) -> errer(z, e, dt));
        for (Map.Entry<Monstre, Double> a : alertes.entrySet()) { a.setValue(a.getValue() + dt); chasser(a.getKey(), dt); }
    }
    private void errer(Monstre z, Errance e, double dt) {
        if ((e.reste -= dt) <= 0) {
            boolean arret = Math.random() < 0.3;
            double v = arret ? 0 : Monde.hasard(16, 34), a = Math.random() * Math.PI * 2;
            e.vx = Math.cos(a) * v; e.vy = Math.sin(a) * v * 0.8; e.reste = Monde.hasard(1.2, 3.4);
            if (!arret) z.versDroite = e.vx > 0;
        }
        double nx = z.x + e.vx * Monde.echelleX * dt, ny = z.y + e.vy * dt;
        if (ny < Monde.Y_MIN || ny > Monde.Y_MAX || contre(z, nx, ny) != null && contre(z, z.x, z.y) == null) { e.reste = 0; return; }
        z.x = nx; z.y = ny;
    }
    /** Il marche comme d'habitude, vers la ligne du joueur, et contourne les rochers. */
    private void chasser(Monstre z, double dt) {
        if (z instanceof Guetteur g && g.crie()) return;
        Rocher q = contre(z, z.x, z.y);
        if (q != null) {
            z.x += z.vitesseActuelle * Monde.echelleX * dt;
            double haut = q.y - 60, bas = q.y + q.h - 30;
            boolean monte = haut >= Monde.Y_MIN && (z.y - haut < bas - z.y || bas > Monde.Y_MAX);
            z.y = Monde.borner(z.y + (monte ? -80 : 80) * dt, Monde.Y_MIN, Monde.Y_MAX);
            return;
        }
        double dy = p.joueur.y - z.y;
        if (Math.abs(dy) > 4 && z.x > p.joueur.x && contre(z, z.x - 12, z.y + Math.signum(dy) * 6) == null) z.y += Math.signum(dy) * Math.min(Math.abs(dy), mode("glisse") * dt);
    }
    private Rocher contre(Monstre z, double x, double y) {
        double pieds = y + z.taille;
        for (Rocher q : rochers) { double rx = ecran(q.x); if (x + z.taille * 0.35 < rx + q.l && x + z.taille * 0.65 > rx && pieds - 6 > q.y + 10 && pieds - 30 < q.y + q.h) return q; }
        return null;
    }

    /* ---------- Ce qui arrête les tirs, et ce qui explose ---------- */
    private Boite boite(Rocher q) { return new Boite(ecran(q.x) + 4, q.y + 4, q.l - 8, q.h - 8); }
    private Boite boite(Bidon b) { return new Boite(ecran(b.x), b.y, 26, 36); }
    @Override public boolean barre(Tirs.Projectile t, Boite trajet, Monstre cible) {
        double avant = cible == null ? 1e9 : cible.silhouette().x();
        Rocher mur = null;
        Bidon touche = null;
        for (Rocher q : rochers) if (trajet.touche(boite(q)) && ecran(q.x) < avant) { mur = q; avant = ecran(q.x); }
        for (Bidon b : bidons) if (trajet.touche(boite(b)) && ecran(b.x) < avant) { touche = b; avant = ecran(b.x); }
        if (touche != null) { sauter(touche, t.numero()); return true; }
        if (mur != null) for (int k = 0; k < 4; k++) p.effets.eclat(ecran(mur.x) + 6, t.y + 4, -30 - Math.random() * 70, Monde.hasard(-80, 20), 0.35, "#b0a690");
        return mur != null;
    }
    @Override public double obstacle(Boite t) {
        double x = Double.NaN;
        for (Rocher q : rochers) if (t.touche(boite(q)) && !(ecran(q.x) >= x)) x = ecran(q.x);
        for (Bidon b : bidons) if (t.touche(boite(b)) && !(ecran(b.x) >= x)) x = ecran(b.x);
        return x;
    }
    private void sauter(Bidon b, int tir) {
        if (!bidons.remove(b)) return;
        restes.add(new double[] { b.x, b.y });
        double x = ecran(b.x) + 13, y = b.y + 18;
        p.secouer(2);
        p.tirs.exploser(x, y, 3, tir);
        if (Math.hypot(p.joueur.cx() - x, p.joueur.cy() - y) < SOUFFLE + 14) p.perdreVie();
    }
    @Override public void explosion(double x, double y, double rayon, boolean duCiel) {
        bruit(x, y, BOUM);
        for (Bidon b : bidons) if (b.meche < 0 && Math.hypot(ecran(b.x) + 13 - x, b.y + 18 - y) < rayon + 16) b.meche = 0.14;
    }
    @Override public boolean cache(Monstre z, Joueur j) {
        double x0 = j.cx(), y0 = j.cy(), x1 = z.x + 14, y1 = z.cy();
        for (Rocher q : rochers) {
            double mx = ecran(q.x) + q.l / 2, my = y0 + (y1 - y0) * (mx - x0) / (x1 - x0);
            if (mx > x0 && mx < x1 && my > q.y - 2 && my < q.y + q.h + 2) return true;
        }
        return false;
    }

    /* ---------- En Bébé ---------- */
    @Override public double cible() {
        for (Rocher q : rochers) {
            double x = ecran(q.x);
            if (x + q.l < Joueur.X + 10 || x > Joueur.X + 100 || p.joueur.y + 66 <= q.y + 14 || p.joueur.y + 30 >= q.y + q.h) continue;
            double haut = q.y - 56, bas = q.y + q.h - 26;
            return haut >= Monde.Y_MIN && (p.joueur.y - haut < bas - p.joueur.y || bas > Monde.Y_MAX) ? haut : bas;
        }
        return Double.NaN;
    }
    @Override public boolean epargne(double y, double x) {
        double ligne = y + Joueur.CANON_Y + 5;
        for (Rocher q : rochers) if (ecran(q.x) > Joueur.X && ecran(q.x) < x && ligne > q.y && ligne < q.y + q.h) return true;
        return false;
    }

    /* ---------- Dessin ---------- */
    @Override public String hud() { return "🏁 " + (int) (100 * parcouru / distance()) + " %"; }
    @Override public boolean fond(Graphics2D g) {
        double pas = parcouru * Monde.echelleX;
        if (!Images.existe(SABLE)) { Decors.route(g, pas, Monde.largeur); return true; }
        for (double x = -(pas % 800); x < Monde.largeur; x += 800) image(g, Images.une(SABLE), x, 0, 800, Monde.HAUTEUR);
        return true;
    }
    @Override public void dessinerSol(Graphics2D g) {
        for (Monstre z : p.monstres) if (z instanceof Guetteur q) q.dessinerVue(g);
        for (Rocher q : rochers) { double x = ecran(q.x); if (x < Monde.largeur + 10 && x + q.l > -10) Objet.dessiner(g, q.image, x, q.y, q.l, q.h); }
        for (Bidon b : bidons) { double x = ecran(b.x); if (x < Monde.largeur + 10 && x > -40) Objet.dessiner(g, b.meche >= 0 ? "bidon2" : "bidon1", x - 3, b.y - 5, 33, 43); }
        for (double[] b : restes) { double x = ecran(b[0]); if (x < Monde.largeur + 10 && x > -40) Objet.dessiner(g, "bidon3", x - 3, b[1] - 5, 33, 43); }
        for (Cercle c : cercles) {
            double q = c.age[0] / 0.5;
            alpha(g, 0.35 * (1 - q)); couleur(g, "#ffffff"); contour(g, c.x, c.y, c.rayon * Monde.echelleX * q + 4, c.rayon * q + 4, 2);
        }
        alpha(g, 1);
    }
    @Override public void dessinerDessus(Graphics2D g) {
        alertes.forEach((z, a) -> { if (a < 0.8) texte(g, "!", z.cx(), z.y - 4 - 6 * Math.sin(Math.min(1, a * 5) * Math.PI), police(20, true, 0), "#ffe14d", 0, "#000000"); });
    }
    @Override public String resume() { return "Traverser le désert sans réveiller tout le monde"; }
}
