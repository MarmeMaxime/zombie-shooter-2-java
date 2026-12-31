package jeu.campagne;

import java.util.*;
import jeu.base.Boite;
import jeu.base.Monde;
import jeu.campagne.regles.Boxe;
import jeu.campagne.regles.Desert;
import jeu.campagne.regles.MonteCharge;
import jeu.commandes.Commande;
import jeu.monstres.Boss;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.partie.Partie;
import jeu.persos.Joueur;
import jeu.persos.Perso;
import jeu.persos.Tirs;

/** Le Sergent joue tout seul (difficulté « Bébé ») : il choisit sa cible, tire juste, et s'écarte de ce que lancent les boss. */
public final class Pilote {
    private static final double VITESSE = 255, DELAI = 0.3, BOUCHE = Joueur.X + Joueur.CANON_X;   // il est vif, pour son âge
    private static final double GENE = 6;       // la marge autour de ce qui vole vers lui
    /** Ce qui arrive sur lui : les hauteurs du perso qui seraient touchées, et quand. */
    public record Menace(double haut, double bas, double debut, double fin) { }

    private final Mission m;
    private final Partie p;
    private final Joueur j;
    private final Map<Monstre, double[]> suivis = new HashMap<>();   // sa hauteur d'avant et sa vitesse verticale, puis pareil en largeur
    private double depuisCommande = 99;
    private int reproches;
    private boolean appui;
    private double arret;           // depuis quand il n'avance plus

    /** Ce qu'il pense de ce monstre, pour les essais. */
    public String avis(Monstre z) { return (int) j.y + ">" + (int) vise + (condamne(z) ? "C" : "") + (engage == z ? "E" : "") + (visible(z) ? "" : "i") + (j.recharge > 0 ? "r" : "") + String.format("/%.0f,%.0f/%.1f", z.x, z.y, echeance(z)); }
    private double vise;
    Pilote(Mission m) {
        this.m = m;
        p = m.p;
        j = p.joueur;
        j.vitesse = VITESSE;
        j.cadence = Math.min(1, DELAI / j.perso.delaiTir * (j.perso == Perso.BRUTUS ? 1.1 : 1));
    }

    void maj(double dt) {
        depuisCommande += dt;
        j.haut = j.bas = j.tir = j.tirManette = j.tirPilote = j.avancer = j.reculer = false;
        j.axe = 0;
        if (m.termine()) return;
        if (m.regle instanceof Boxe b) { boxer(b); return; }
        if (m.regle.pilote(j, dt)) return;
        observer(dt);
        arret = j.avance && arret < 5 ? 0 : arret + dt;
        boolean passe = m.regle instanceof Desert && arret > 5;   // il a assez attendu
        if (arret > 7.5) arret = 0;
        double but = m.regle.finale() ? repos() : passe ? Double.isNaN(m.regle.cible()) ? j.y : m.regle.cible() : decider();
        vise = esquiver(Monde.borner(but, Monde.Y_MIN, Monde.Y_MAX));
        aller(vise, dt);
        j.tirPilote = !m.regle.finale() && bonneLigne();
        if (j.tirPilote && engage != null && echeance(engage) < 2) j.recharge = Math.min(j.recharge, 0.02);   // quand ça presse, il tire plus vite
        j.avancer = passe || p.monstres.stream().noneMatch(z -> !condamne(z) && z.x < Monde.largeur * 0.42 && !hors(z));
        if (p.pouvoir.pret() && !m.regle.finale() && pouvoirUtile()) p.pouvoir.activer();
    }

    /* ---------- Viser ---------- */
    private void observer(double dt) {
        suivis.keySet().retainAll(new HashSet<>(p.monstres));
        for (Monstre z : p.monstres) {
            double[] s = suivis.computeIfAbsent(z, k -> new double[] { z.y, 0, z.x, 0 });
            if (dt > 0) s[3] = Math.max(s[3] * 0.98, Math.min(420, (s[2] - z.x) / dt));   // (un tapis roulant va plus vite que ses jambes)
            s[2] = z.x;
            double v = dt > 0 ? Monde.borner((z.y - s[0]) / dt, -160, 160) : 0;
            s[1] = z.sousTerre() ? 0 : v;
            s[0] = z.y;
        }
    }
    private double balle() { return switch (j.perso) { case SOLDAT -> 1200; case BRUTUS -> 900; case MIRA -> 750; case LASSIE -> 1600; }; }
    private double demi() { return switch (j.perso) { case BRUTUS -> 2; case LASSIE -> 3; default -> 5; }; }
    private double portee() { return switch (j.perso) { case BRUTUS -> 420; case MIRA -> 650; default -> 2000; } * Monde.echelleX; }
    private double vol(Monstre z) { return Math.max(0, z.x - BOUCHE) / ((balle() + Math.max(0, z.vitesseActuelle)) * Monde.echelleX); }
    private boolean visible(Monstre z) { return !z.sousTerre() && z.x < Monde.largeur - 14 && z.x + z.taille > BOUCHE - 30; }
    /** La hauteur d'où la balle le touche en plein milieu, ou un peu à côté s'il y a quelque chose à épargner devant lui. */
    private double viser(Monstre z) {
        Boite s = z.silhouette();
        double dy = suivis.containsKey(z) ? suivis.get(z)[1] * vol(z) : 0, y = s.y() + dy - Joueur.CANON_Y - demi(), milieu = y + s.h() / 2;
        for (double e = 0; e < s.h() / 2 - 5; e += 3) for (int k = -1; k <= 1; k += 2) if (!m.regle.epargne(milieu + k * e, z.x)) return milieu + k * e;
        return milieu;
    }
    /** Une balle déjà partie va le toucher : pas la peine d'en gâcher une autre. */
    private boolean condamne(Monstre z) {
        if (z.espece.estBoss()) return false;
        Boite s = z.silhouette();
        for (Tirs.Projectile t : p.tirs.projectiles) {
            if (t.x > z.x + z.taille * 0.6 || t.portee < (z.x - t.x) / Monde.echelleX) continue;
            double vol = Math.max(0, z.x - t.x) / (Math.max(1, t.vx) * Monde.echelleX), y = t.y + t.vy * vol + t.h / 2, dy = suivis.containsKey(z) ? suivis.get(z)[1] * vol : 0;
            if (y + demi() < s.y() + dy + 2 || y - demi() > s.y() + s.h() + dy - 2) continue;
            if (t.sorte == Tirs.Sorte.GRENADE && !Double.isNaN(m.regle.obstacle(new Boite(t.x, t.y, Math.max(1, z.x - t.x), t.h)))) continue;   // elle s'arrêtera sur un muret
            return true;
        }
        return false;
    }
    /** Dans combien de temps il fera du dégât. */
    private double echeance(Monstre z) {
        double v = Math.max(18, Math.max(z.vitesse, z.vitesseActuelle)) * Monde.echelleX;
        if (suivis.containsKey(z)) v = Math.max(v, suivis.get(z)[3]);
        v += m.regle.elan();
        if (z.espece == Espece.JOGGEUR) v = Math.max(v, 200 * Monde.echelleX);
        return (z.x - m.regle.limite(z)) / v;
    }
    /** Dans le désert, ceux que cache un rocher ou qui errent encore au loin ne gênent personne. */
    private boolean hors(Monstre z) { return m.regle instanceof Desert && (z.x > Monde.largeur * 0.6 || z.x < j.x + 40 || m.regle.epargne(viser(z), z.x)); }
    private record Cible(Monstre z, double y, double limite, double arrive, double vol) { }
    /** Où aller : vers ce que demande la mission ou vers le boss s'il en a le temps, sinon vers le zombie le plus pressant. */
    private double decider() {
        List<Cible> l = new ArrayList<>();
        for (Monstre z : p.monstres) if (z != p.boss && visible(z) && !condamne(z) && !hors(z)) l.add(new Cible(z, viser(z), echeance(z), Math.max(0, z.x - BOUCHE - portee() * 0.95) / Math.max(20, z.vitesse * Monde.echelleX), Math.min(portee() / (balle() * Monde.echelleX), vol(z))));
        l.sort(Comparator.comparingDouble(Cible::limite));
        if (l.size() > 5) l = l.subList(0, 5);
        double devoir = m.regle.cible(), boss = p.boss != null && visible(p.boss) ? viser(p.boss) : Double.NaN;
        if (engage != null && l.stream().noneMatch(c -> c.z == engage)) engage = null;
        if (m.regle instanceof Desert && !Double.isNaN(devoir) && (l.isEmpty() || l.get(0).limite > 1.2)) return devoir;   // un rocher barre la route
        if (engage == null && !Double.isNaN(devoir) && detour(devoir, 0.15, l)) return devoir;
        if (engage == null && !Double.isNaN(boss) && detour(boss, 1.5, l)) return boss;
        if (l.isEmpty()) return !Double.isNaN(devoir) ? devoir : !Double.isNaN(boss) ? boss : repos();
        premier = 0;
        ordre(l, new boolean[l.size()], 0, -1, j.y, 0, j.recharge, 0, Double.MAX_VALUE);
        engage = l.get(premier).z;
        return l.get(premier).y;
    }
    /** En passant d'abord par là, il a encore le temps pour tous les autres. */
    private boolean detour(double y, double duree, List<Cible> l) {
        double t = Math.max(Math.abs(y - j.y) / VITESSE, j.recharge) + duree;   // (avec un peu d'avance)
        return l.isEmpty() || ordre(l, new boolean[l.size()], 0, -1, y, t, t + j.perso.delaiTir * j.cadence, 0, Double.MAX_VALUE) < RETARD * 0.5;
    }
    private int premier;
    private static final double RETARD = 100, AVANCE = 0.4;
    private Monstre engage;   // il s'occupe de lui jusqu'au bout, sans hésiter
    /** Essaie tous les ordres : le moins de retard d'abord, puis le moins de chemin. */
    private double ordre(List<Cible> l, boolean[] faits, int n, int tete, double y, double t, double pret, double cout, double meilleur) {
        if (cout >= meilleur) return meilleur;
        if (n == l.size()) { premier = tete; return cout; }
        for (int i = 0; i < l.size(); i++) {
            if (faits[i]) continue;
            Cible c = l.get(i);
            double tir = Math.max(t + Math.abs(c.y - y) / VITESSE, Math.max(pret, c.arrive)), retard = tir + c.vol + AVANCE - c.limite;
            faits[i] = true;
            meilleur = ordre(l, faits, n + 1, n == 0 ? i : tete, c.y, tir, tir + j.perso.delaiTir * j.cadence, cout + tir + (retard > 0 ? RETARD * (1 + retard) : 0), meilleur);
            faits[i] = false;
        }
        return meilleur;
    }
    private double repos() { return m.regle instanceof MonteCharge ? 56 : 170; }

    /** Quelqu'un est au bout du canon, à portée, et rien à épargner entre les deux. */
    private boolean bonneLigne() {
        double y = j.y + Joueur.CANON_Y + demi();
        if (m.regle.tirUtile(y)) return true;
        for (Monstre z : p.monstres) {
            if (!visible(z) || condamne(z) || z.x - BOUCHE > portee() * 0.96 || m.regle.epargne(j.y, z.x)) continue;
            Boite s = z.silhouette();
            double dy = suivis.get(z) == null ? 0 : suivis.get(z)[1] * vol(z), marge = Math.min(7, s.h() * 0.2);
            if (j.y >= Monde.Y_MAX - 2 || j.y <= Monde.Y_MIN + 2) marge = 3 - demi();   // au bord, il ne peut pas mieux viser
            if (z == engage && echeance(z) < 0.7) marge = 2 - demi();   // pas le temps de fignoler
            if (y > s.y() + dy + marge && y < s.y() + s.h() + dy - marge) return true;
        }
        return false;
    }
    /** Un zombie est presque sur lui : il a de quoi faire. */
    boolean deborde() { return p.monstres.stream().anyMatch(z -> visible(z) && !z.espece.estBoss() && !condamne(z) && echeance(z) < 1.5); }
    private boolean pouvoirUtile() {
        if (m.regle.special() != null) return true;
        long n = p.monstres.stream().filter(z -> !z.espece.estBoss() && z.x < Monde.largeur * 0.95 && !z.sousTerre()).count();
        return m.regle.pouvoirPermis() && (n >= 4 || p.monstres.stream().anyMatch(z -> visible(z) && !z.espece.estBoss() && !condamne(z) && echeance(z) < 0.7) || p.boss != null && p.boss.x < Monde.largeur * 0.8 && !p.boss.sousTerre());
    }

    /* ---------- Bouger ---------- */
    private void aller(double but, double dt) {
        double d = but - j.y, pas = j.vitesse * Math.max(dt, 1e-3);
        j.axe = Math.abs(d) < 1.2 ? 0 : Monde.borner(d / pas, -1, 1);
    }
    /** La hauteur la plus proche de celle qu'il voulait, sans rien prendre en chemin. */
    private double esquiver(double but) {
        List<Menace> l = new ArrayList<>();
        for (Boss.Attaque a : p.attaques) { Menace q = a.menace(); if (q.fin > -0.03) l.add(q); }   // (ce qui est déjà passé ne compte plus)
        for (Monstre z : p.monstres) if (z != engage && !condamne(z) && !z.sousTerre() && z.x < Joueur.X + 230) {   // et personne ne lui rentre dedans (sauf celui qu'il vise)
            Boite c = z.corps();
            double v = Math.max(20, z.vitesseActuelle) * Monde.echelleX, t = (c.x() - Joueur.X - 52) / v;
            if (t < 0.35) l.add(new Menace(c.y() - 52, c.y() + c.h() - 12, t, t + (40 + c.l()) / v));
        }
        if (l.isEmpty() || sur(but, l)) return but;
        double choix = but, ecart = Double.MAX_VALUE;
        for (double y = Monde.Y_MIN; y <= Monde.Y_MAX; y += 4) if (Math.abs(y - but) < ecart && sur(y, l)) { ecart = Math.abs(y - but); choix = y; }
        return ecart < Double.MAX_VALUE ? choix : enDeuxTemps(but, l);
    }
    /** Trop serré : il laisse passer les premiers d'un côté, puis change de place. Rend la première des deux. */
    private double enDeuxTemps(double but, List<Menace> l) {
        double choix = j.y, meilleur = Double.MAX_VALUE;
        for (double y1 = Monde.Y_MIN; y1 <= Monde.Y_MAX; y1 += 10) for (Menace q : l) {
            double t = q.fin + 0.06;
            for (double y2 = Monde.Y_MIN; y2 <= Monde.Y_MAX; y2 += 10) {
                double chemin = Math.abs(y1 - j.y) + Math.abs(y2 - y1);
                if (chemin < meilleur && sur(y1, t, y2, l)) { meilleur = chemin; choix = y1; }
            }
        }
        return choix;
    }
    /** En y allant tout de suite puis en y restant, il n'est touché par rien. */
    private boolean sur(double but, List<Menace> l) { return sur(but, 99, but, l); }
    private static double vers(double de, double a, double t) { return de + Math.signum(a - de) * Math.min(Math.abs(a - de), VITESSE * Math.max(0, t)); }
    /** Vers le premier but, puis, à cet instant, vers le second. */
    private boolean sur(double but, double change, double ensuite, List<Menace> l) {
        for (Menace q : l) for (int k = 0; k <= 4; k++) {
            double t = Math.max(0, q.debut - 0.05 + (q.fin - q.debut + 0.1) * k / 4), y = t <= change ? vers(j.y, but, t) : vers(vers(j.y, but, change), ensuite, t - change);
            double marge = Math.min(GENE, 1 + t * 25);   // là où il est déjà, il voit bien que ça passe à côté
            if (y > q.haut - marge && y < q.bas + marge) return false;
        }
        return true;
    }

    /* ---------- Sur le ring ---------- */
    private void boxer(Boxe b) {
        appui = !appui;
        j.haut = appui && b.impactDans(0.14);   // (il réappuie tant que l'esquive n'est pas partie)
        j.tir = appui && !b.impactDans(0.32);
        b.commande(Commande.POUVOIR, !b.impactDans(0.6));
    }

    /* ---------- « On ne touche à rien » ---------- */
    /** Le joueur a pressé une commande : il se fait gronder, de temps en temps. */
    void agacer() {
        if (depuisCommande < 14 || p.temps < 4 || m.termine() || !m.sousTitre.isEmpty()) return;
        depuisCommande = 0;
        m.parler(Bebe.COMMANDES.get(reproches++ % Bebe.COMMANDES.size()).texte());
    }
}
