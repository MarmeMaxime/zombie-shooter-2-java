package jeu.partie;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.*;
import jeu.base.Boite;
import jeu.base.Monde;
import jeu.camp.Horloge;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.persos.Joueur;
import jeu.persos.Rarete;
import jeu.persos.Tirs;

/** Les triches qui durent (la console les règle, le jeu les lit là où elles agissent) et ce qu'elles dessinent. */
public final class Triche {
    public static boolean invincible, pouvoir, gel, inverse, moonwalk, contacts, infos;
    public static double vitesse = 1, taille = 1;
    public static int camp = -1;        // le camp du menu à cette étape (-1 : la vraie)
    public static Espece seul;          // la seule espèce qui vient (null : toutes)
    public static String decor;         // un autre décor (null : le vrai)
    public static Rarete rarete;        // le rang de la prochaine caisse

    /** Une de celles qui changent la partie est en marche : elle ne comptera pas. */
    public static boolean actives() { return invincible || pouvoir || gel || vitesse != 1 || taille != 1 || seul != null; }
    public static Espece voulue(Espece e) { return seul == null ? e : seul; }
    public static String fois() { return "× " + (vitesse == (int) vitesse ? "" + (int) vitesse : "" + vitesse); }
    public static void toutArreter() {
        invincible = pouvoir = gel = inverse = moonwalk = contacts = infos = false;
        vitesse = taille = 1;
        seul = null; decor = null; camp = -1;
        Horloge.heure = -1; Horloge.jour = null;
        Vertige.disco = Vertige.ivresse = 0;
    }

    /** Vert : le perso ; rouge : ce qui le touche ; jaune : où tirer ; blanc : ses tirs. */
    static void dessinerContacts(Graphics2D g, Partie p) {
        trait(g, 1.5);
        for (Monstre z : p.monstres) if (!z.sousTerre()) { cadre(g, z.silhouette(), "#ffe14d"); cadre(g, z.boite(), "#ff3b3b"); }
        for (Tirs.Projectile t : p.tirs.projectiles) cadre(g, new Boite(t.x, t.y, t.l, t.h), "#ffffff");
        for (Joueur j : p.joueurs) cadre(g, j.boite(), "#3cff7a");
    }
    private static void cadre(Graphics2D g, Boite b, String c) { couleur(g, c); g.draw(new java.awt.geom.Rectangle2D.Double(b.x(), b.y(), b.l(), b.h())); }

    /** Il pleut des Chiens : ils tombent du ciel, leur ombre au sol, puis repartent en courant. */
    public static final class Pluie {
        private static final class Chute { double x, sol, hauteur, sens; }
        private final Partie p;
        private final List<Chute> chutes = new ArrayList<>();

        Pluie(Partie p) { this.p = p; }
        public void tomber(int n) {
            for (int k = 0; k < n; k++) {
                Chute c = new Chute();
                c.x = Monde.largeur * Monde.hasard(0.35, 0.9);
                c.sol = Monde.yAuHasard();
                c.hauteur = 420 + k * 60 + Math.random() * 60;
                c.sens = Math.random() < 0.5 ? -1 : 1;
                chutes.add(c);
            }
        }
        void maj(double dt) {
            for (Chute c : chutes) if ((c.hauteur -= 420 * dt) <= 0) {
                Monstre z = p.ajouter(Espece.CHIEN);
                z.x = c.x;
                z.y = c.sol + 64 - z.taille;
            }
            chutes.removeIf(c -> c.hauteur <= 0);
        }
        void dessiner(Graphics2D g) {
            double t = Espece.CHIEN.taille * p.facteur(null);
            AffineTransform avant = g.getTransform();
            for (Chute c : chutes) {
                if (c.hauteur > 460) continue;
                double x = c.x + t / 2, sol = c.sol + 64;
                alpha(g, 0.35);
                couleur(g, "#000000");
                ovale(g, x, sol, t * 0.4 * (1 - c.hauteur / 700), 4);
                alpha(g, 1);
                g.translate(x, sol - t / 2 - c.hauteur);
                g.rotate(c.sens * c.hauteur / 60);
                image(g, Espece.CHIEN.marche[0], -t / 2, -t / 2, t, t);
                g.setTransform(avant);
            }
        }
    }
    private Triche() { }
}
