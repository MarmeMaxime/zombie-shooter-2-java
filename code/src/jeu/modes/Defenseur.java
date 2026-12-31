package jeu.modes;

import java.util.*;
import jeu.base.Monde;
import jeu.campagne.Pilote;
import jeu.monstres.Boss;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.partie.Partie;
import jeu.persos.Joueur;
import jeu.persos.Perso;
import jeu.persos.Tirs;

/** Celui qui se défend dans le mode Cauchemar : il vise, trie les menaces et se sert de son pouvoir, avec la vraie vitesse et la vraie cadence de son perso.
 *  Il voit le monde avec un temps de retard (reaction) et vise avec une erreur (visee, en pixels). Inspiré du Pilote de la difficulté Bébé, sans ses facilités.
 *  Le mode est réglé pour lui : après un changement ici, relancer les mesures de BancCauchemar (tests). */
final class Defenseur {
    private static final double BOUCHE = Joueur.X + Joueur.CANON_X, RETARD = 100, AVANCE = 0.15;
    private static final class Suivi { final ArrayDeque<double[]> h = new ArrayDeque<>(); double x, y, v, vy, erreur; boolean vu; }
    private final Partie p; private final Joueur j; private final double reaction, visee; private final Random r = new Random();
    private final Map<Monstre, Suivi> suivis = new IdentityHashMap<>();
    private final Map<Boss.Attaque, Double> attaques = new IdentityHashMap<>();
    private Monstre engage; private double but = 170, pense, corrige; private int premier;

    Defenseur(Partie p, double reaction, double visee) { this.p = p; j = p.joueur; this.reaction = reaction; this.visee = visee; }

    void maj(double dt) {
        observer(dt);
        if ((pense -= dt) <= 0) { pense = 0.1; but = decider(); }
        if ((corrige -= dt) <= 0) { corrige = 0.6; for (Suivi s : suivis.values()) s.erreur = r.nextGaussian() * visee; }   // il corrige sa visée
        if (engage != null && suivis.containsKey(engage) && !condamne(engage)) but = viser(engage);
        double vise = esquiver(Monde.borner(but, Monde.Y_MIN, Monde.Y_MAX)), d = vise - j.y;
        j.axe = Math.abs(d) < 1.2 ? 0 : Monde.borner(d / (j.vitesse * dt), -1, 1);
        boolean feu = !j.tir && j.recharge == 0 && bonneLigne();
        j.tir = feu;
        if (feu) for (Suivi s : suivis.values()) s.erreur = r.nextGaussian() * visee;
        if (p.pouvoir.pret() && pouvoirUtile()) p.pouvoir.activer();
    }

    private void observer(double dt) {
        suivis.keySet().retainAll(new HashSet<>(p.monstres));
        for (Monstre z : p.monstres) {
            Suivi s = suivis.computeIfAbsent(z, k -> { Suivi n = new Suivi(); n.erreur = r.nextGaussian() * visee; return n; });
            double[] a = s.h.peekLast();
            double vy = a == null ? 0 : (z.y - a[2]) / dt;
            if (Math.abs(vy) > 400) vy = 0;   // une téléportation
            s.h.addLast(new double[] { p.temps, z.x, z.y, z.espece == Espece.CHIEN && a != null ? Math.max(0, (a[1] - z.x) / dt) : z.vitesseActuelle * Monde.echelleX, vy, z.sousTerre() ? 1 : 0 });
            double[] q = null;
            while (s.h.size() > 1 && s.h.peekFirst()[0] <= p.temps - reaction) q = s.h.pollFirst();
            if (q != null) { s.h.addFirst(q); s.vu = q[5] == 0; s.x = q[1] - q[3] * reaction; s.y = q[2] + q[4] * reaction; s.v = q[3]; s.vy = q[4]; }
        }
        attaques.keySet().retainAll(new HashSet<>(p.attaques));
        for (Boss.Attaque a : p.attaques) attaques.putIfAbsent(a, p.temps);
    }
    private double balle() { return switch (j.perso) { case SOLDAT -> 1200; case BRUTUS -> 900; case MIRA -> 750; case LASSIE -> 1600; }; }
    private double demi() { return switch (j.perso) { case BRUTUS -> 2; case LASSIE -> 3; default -> 5; }; }
    private double portee() { return switch (j.perso) { case BRUTUS -> 420; case MIRA -> 650; default -> 2000; } * Monde.echelleX; }
    private double delai() { return j.perso.delaiTir * j.cadence; }
    private double vol(Suivi s) { return Math.max(0, s.x - BOUCHE) / (balle() * Monde.echelleX + Math.max(0, s.v)); }
    private boolean visible(Monstre z) { Suivi s = suivis.get(z); return s != null && s.vu && s.x < Monde.largeur - 14 && s.x + z.taille > BOUCHE - 30; }
    private double haut(Monstre z) { return z.sousTerre() ? 0 : z.silhouette().y() - z.y; }
    private double grand(Monstre z) { return z.sousTerre() ? z.taille : z.silhouette().h(); }
    private double viser(Monstre z) { Suivi s = suivis.get(z); return s.y + haut(z) + s.vy * vol(s) + grand(z) / 2 - Joueur.CANON_Y - demi() + s.erreur; }

    /** Combien de coups il faut encore, sans compter ce qui est déjà parti. */
    private int coups(Monstre z) {
        double reste = z.pv; Suivi s = suivis.get(z); Set<Integer> salves = new HashSet<>();
        for (Tirs.Projectile t : p.tirs.projectiles) {
            if (t.x > s.x + z.taille * 0.6 || t.portee < (s.x - t.x) / Monde.echelleX) continue;
            double vol = Math.max(0, s.x - t.x) / (Math.max(1, t.vx) * Monde.echelleX), y = t.y + t.vy * vol + t.h / 2, h = s.y + haut(z) + s.vy * vol;
            if (y + demi() < h + 1 || y - demi() > h + grand(z) - 1) continue;
            boolean cache = false;   // un autre le prendra avant lui
            for (Monstre o : p.monstres) if (o != z && !o.sousTerre() && o.x < z.x && o.x + o.taille > t.x && y > o.y + 4 && y < o.y + o.taille - 2) { cache = true; break; }
            if (cache && t.sorte != Tirs.Sorte.GRENADE) continue;
            if (z.espece == Espece.EMEUTE) { if (salves.add(t.numero())) reste--; } else reste -= t.degats;
        }
        double parCoup = z.espece == Espece.EMEUTE ? 1 : j.perso == Perso.MIRA ? 2 : j.perso == Perso.BRUTUS ? Monde.borner(900.0 / Math.max(180, s.x - BOUCHE), 1, 5) : 1;
        return reste <= 0 ? 0 : (int) Math.ceil(reste / parCoup);
    }
    private boolean condamne(Monstre z) { return !z.espece.estBoss() && coups(z) == 0; }
    private double echeance(Monstre z) { Suivi s = suivis.get(z); if (z.espece == Espece.CHIEN) return (s.x - Joueur.X - 40) / Math.max(18, s.v);   // en laisse, il va au pas de son maître
        return (s.x - Joueur.X - 40) / (Math.max(18, Math.max(z.vitesse, s.v / Monde.echelleX)) * Monde.echelleX); }

    private record Cible(Monstre z, double y, double limite, double arrive, double vol, double duree) { }
    private double decider() {
        List<Cible> l = new ArrayList<>();
        for (Monstre z : p.monstres) {
            if (z == p.boss || !visible(z)) continue;
            int n = coups(z); if (n == 0) continue;
            Suivi s = suivis.get(z);
            l.add(new Cible(z, viser(z), echeance(z), Math.max(0, s.x - BOUCHE - portee() * 0.95) / Math.max(20, z.espece == Espece.CHIEN ? s.v : z.vitesse * Monde.echelleX), Math.min(portee() / (balle() * Monde.echelleX), vol(s)), (n - 1) * delai()));
        }
        l.sort(Comparator.comparingDouble(c -> c.limite - c.duree));
        if (l.size() > 5) l = l.subList(0, 5);
        double boss = p.boss != null && visible(p.boss) ? viser(p.boss) : Double.NaN;
        if (engage != null && l.stream().noneMatch(c -> c.z == engage)) engage = null;
        if (!Double.isNaN(boss)) {
            double t = Math.max(Math.abs(boss - j.y) / j.vitesse, j.recharge) + 0.6;
            if (l.isEmpty() || ordre(l, new boolean[l.size()], 0, -1, boss, t, t + delai(), 0, Double.MAX_VALUE) < RETARD * 0.5) { engage = null; return boss; }
        }
        if (l.isEmpty()) return 170;
        premier = 0;
        ordre(l, new boolean[l.size()], 0, -1, j.y, 0, j.recharge, 0, Double.MAX_VALUE);
        engage = l.get(premier).z;
        return l.get(premier).y;
    }
    private double ordre(List<Cible> l, boolean[] faits, int n, int tete, double y, double t, double pret, double cout, double meilleur) {
        if (cout >= meilleur) return meilleur;
        if (n == l.size()) { premier = Math.max(0, tete); return cout; }
        for (int i = 0; i < l.size(); i++) {
            if (faits[i]) continue;
            Cible c = l.get(i);
            double tir = Math.max(t + Math.abs(c.y - y) / j.vitesse, Math.max(pret, c.arrive)) + c.duree, retard = tir + c.vol + AVANCE - c.limite;
            faits[i] = true;
            meilleur = ordre(l, faits, n + 1, n == 0 ? i : tete, c.y, tir, tir + delai(), cout + tir + (retard > 0 ? RETARD * (1 + Math.min(retard, 1)) : 0), meilleur);
            faits[i] = false;
        }
        return meilleur;
    }

    private boolean bord() { return j.y >= Monde.Y_MAX - 2 || j.y <= Monde.Y_MIN + 2; }
    private boolean bonneLigne() {
        double y = j.y + Joueur.CANON_Y + demi();
        for (Monstre z : p.monstres) {
            if (!visible(z)) continue;
            Suivi s = suivis.get(z);
            if (s.x - BOUCHE > portee() * 0.96 || condamne(z)) continue;
            double h = s.y + haut(z) + s.vy * vol(s) + (bord() ? 0 : s.erreur), g = grand(z), marge = Math.min(8, g * 0.25);
            if (bord()) marge = 2 - demi();   // il ne peut pas mieux viser
            if (y > h + marge && y < h + g - marge) return true;
        }
        return false;
    }
    private boolean pouvoirUtile() {
        int n = 0; boolean presse = false;
        for (Monstre z : p.monstres) if (!z.espece.estBoss() && visible(z)) { n++; if (echeance(z) < 0.8 && !condamne(z)) presse = true; }
        return n >= 4 || presse || p.boss != null && p.boss.x < Monde.largeur * 0.7;
    }

    /** Seulement ce que lancent les boss : un monstre qui passe coûte autant qu'un monstre qui touche. */
    private double esquiver(double but) {
        List<Pilote.Menace> l = new ArrayList<>();
        for (Boss.Attaque a : p.attaques) if (attaques.getOrDefault(a, p.temps) <= p.temps - reaction) { var q = a.menace(); if (q != null && q.fin() > -0.03) l.add(q); }
        if (l.isEmpty() || sur(but, l)) return but;
        double choix = but, ecart = 1e9;
        for (double y = Monde.Y_MIN; y <= Monde.Y_MAX; y += 6) if (Math.abs(y - but) < ecart && sur(y, l)) { ecart = Math.abs(y - but); choix = y; }
        return choix;
    }
    private boolean sur(double b, List<Pilote.Menace> l) {
        for (var q : l) for (int k = 0; k <= 4; k++) {
            double t = Math.max(0, q.debut() - 0.05 + (q.fin() - q.debut() + 0.1) * k / 4), y = j.y + Math.signum(b - j.y) * Math.min(Math.abs(b - j.y), j.vitesse * t);
            if (y > q.haut() - 6 && y < q.bas() + 6) return false;
        }
        return true;
    }
}
