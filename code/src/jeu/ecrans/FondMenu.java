package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Monde;
import jeu.campagne.Campagne;
import jeu.campagne.Decors;
import jeu.monstres.Espece;
import jeu.persos.Perso;
import jeu.persos.Tenue;

/** Derrière les menus : le camp et ses habitants, le feu, et le perso choisi qui abat les zombies qui arrivent. */
public final class FondMenu {
    private static final Espece[] ARRIVANTS = { Espece.NORMAL, Espece.NORMAL, Espece.NORMAL, Espece.NORMAL, Espece.TANK, Espece.JOGGEUR, Espece.EMEUTE, Espece.PONDEUSE, Espece.INFIRMIER };

    private static final class Passant { Espece e; double x, y, v, temps, mort = -1; int pv; }

    private final List<Passant> passants = new ArrayList<>();
    private final List<double[]> balles = new ArrayList<>();
    public final Habitants habitants = new Habitants();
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

    void dessiner(Graphics2D g, double dt, Perso perso) {
        t += dt;
        double recul = recul(), xPerso = DEVANT - recul;
        if ((arrivee -= dt) <= 0) { arriver(); arrivee = 1.4 + Math.random() * 1.2; }
        Passant cible = null;
        for (Passant z : passants) {
            z.temps += dt;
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
        AffineTransform avant = g.getTransform();
        g.translate(-recul, 0);
        Decors.camp(g, Monde.largeur + recul, Campagne.etape());
        Decors.feu(g, t);
        habitants.dessiner(g, t);
        Decors.poser(g, Decors.JEEP, Decors.JEEP_X, Decors.JEEP_Y);
        g.setTransform(avant);
        for (Passant z : passants) {
            BufferedImage img = z.e.marche[(int) (z.temps / z.e.dureeImage) % z.e.marche.length];
            if (z.mort < 0) { image(g, img, z.x, z.y, 64, 64); continue; }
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
    }

}
