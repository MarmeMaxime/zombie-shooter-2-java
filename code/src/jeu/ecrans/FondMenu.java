package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.camp.Climat;
import jeu.camp.Tente;
import jeu.campagne.Decors;
import jeu.monstres.Espece;
import jeu.persos.Perso;
import jeu.persos.Tenue;

/** Derrière les menus : le camp et ses habitants, le feu, et le perso choisi qui abat les zombies qui arrivent. */
public final class FondMenu {
    private static final Espece[] ARRIVANTS = { Espece.NORMAL, Espece.NORMAL, Espece.NORMAL, Espece.NORMAL, Espece.TANK, Espece.JOGGEUR, Espece.EMEUTE, Espece.PONDEUSE, Espece.INFIRMIER };

    private static final class Passant { Espece e; double x, y, v, temps, saut, mort = -1; int pv; }

    private final List<Passant> passants = new ArrayList<>();
    private final List<double[]> balles = new ArrayList<>();
    public final Habitants habitants = new Habitants();
    private final Climat climat = new Climat();
    private double t, arrivee, y = 200, recharge = 1, tir;

    /** Juste devant le mur du camp, et la largeur qu'il prend avec son arme. */
    private static final double DEVANT = 247, ENVERGURE = 48;
    /** De combien le camp recule vers la gauche, pour que le perso tienne entre son mur et le panneau du menu, sur tous les écrans. */
    public static double recul() {
        double k = Math.max(1, 800 / Monde.largeur), milieu = Monde.largeur * k / 2;   // du décor à l'écran
        return Monde.borner(DEVANT + ENVERGURE - (milieu - MenuPrincipal.panneau(k) / 2) / k, 0, 40);
    }

    public FondMenu() { for (int i = 0; i < 3; i++) { arriver(); passants.get(i).x = Monde.largeur * (0.5 + i * 0.2); } }

    private void arriver() {
        Passant z = new Passant();
        z.e = ARRIVANTS[(int) (Math.random() * ARRIVANTS.length)];
        z.x = Monde.largeur + 20; z.y = 50 + Math.random() * 270; z.v = 25 + Math.random() * 30; z.pv = z.e.pv;
        passants.add(z);
    }

    private static final double SAUT = 0.3;
    /** Un clic sur le décor, en coordonnées du monde : un zombie sursaute, le perso tire, le reste du camp réagit. */
    void toucher(double x, double y, double dx) {
        for (Passant z : passants.reversed()) if (z.mort < 0 && x > z.x + 10 && x < z.x + 54 && y > z.y && y < z.y + 64) { z.saut = SAUT; z.x += 14; Son.effet("grognement"); return; }
        double devant = DEVANT + dx;
        if (x > devant && x < devant + 52 && y > this.y && y < this.y + 64) { tir = 0.25; balles.add(new double[] { devant + 50, this.y + 28 }); Son.effet("fusil"); return; }
        climat.toucher(x - dx, y);
    }

    /** Derrière la table de poker : ceux qui y sont assis ne se promènent pas en même temps dans le camp. */
    public void table(Graphics2D g) { climat.coin(g); }

    /** dx : où est le camp dans l'écran (négatif : il dépasse à gauche). */
    void dessiner(Graphics2D g, double dt, Perso perso, double dx) {
        t += dt;
        double xPerso = DEVANT + dx;
        if ((arrivee -= dt) <= 0) { arriver(); arrivee = 1.4 + Math.random() * 1.2; }
        Passant cible = null;
        for (Passant z : passants) {
            z.temps += dt;
            z.saut -= dt;
            if (z.mort >= 0) { z.mort += dt; continue; }
            z.x -= z.v * dt;
            if (z.x < Monde.largeur * 0.85 && (cible == null || z.x < cible.x)) cible = z;
        }
        passants.removeIf(z -> z.mort > 0.8 || z.x < xPerso + 20);
        if (cible != null) y += Math.signum(cible.y - y) * Math.min(Math.abs(cible.y - y), 90 * dt);
        recharge -= dt;
        tir = Math.max(0, tir - dt);
        if (cible != null && recharge <= 0 && Math.abs(cible.y - y) < 10) { recharge = 0.7; tir = 0.25; balles.add(new double[] { xPerso + 50, y + 28 }); }
        balles.removeIf(b -> {
            b[0] += 700 * dt;
            for (Passant z : passants) if (z.mort < 0 && b[0] > z.x + 12 && b[0] < z.x + 52 && b[1] > z.y && b[1] < z.y + 64) { if (--z.pv <= 0) z.mort = 0; return true; }
            return b[0] > Monde.largeur;
        });

        habitants.maj(dt, perso);
        climat.avancer(dt);
        AffineTransform avant = g.getTransform();
        g.translate(dx, 0);
        climat.sol(g, dx, Monde.largeur - dx);
        Decors.feu(g, t);
        habitants.dessiner(g, t);
        climat.jeep(g);
        g.setTransform(avant);
        for (Passant z : passants) {
            BufferedImage img = z.e.marche[(int) (z.temps / z.e.dureeImage) % z.e.marche.length];
            if (z.mort < 0) { image(g, img, z.x, z.y - 10 * Math.sin(Math.max(0, z.saut) / SAUT * Math.PI), 64, 64); continue; }
            alpha(g, 1 - z.mort / 0.8);
            g.translate(z.x + 32, z.y + 64);
            g.rotate(Math.min(1, z.mort / 0.3) * Math.PI / 2);
            image(g, img, -32, -64, 64, 64);
            g.setTransform(avant);
            alpha(g, 1);
        }
        for (double[] b : balles) rect(g, b[0], b[1], 14, 4, "#ffd541");
        Tenue tenue = Tenue.portee(perso);
        Tenue.Sprites s = Tenue.sprites(perso, tenue);
        Tenue.dessiner(g, tenue, tir > 0 ? s.tir() : s.arret(), xPerso, y, 64, 0, System.nanoTime() / 1e9);
        climat.ciel(g, dx, t);
        g.translate(dx, 0);
        for (Tente q : Tente.montees()) if (q.perso != perso && habitants.dort(q.perso)) Climat.dormir(g, q.dehors, t + q.ordinal());
        g.setTransform(avant);
    }

}
