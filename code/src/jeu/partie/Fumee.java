package jeu.partie;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.persos.Joueur;

/** Les cartouches de l'Émeutier (et du Candidat) et leur fumée : elle cache, mais les tirs la traversent. */
public final class Fumee {
    private static final double DUREE = 8, VIE = 3.6, RAYON = 40;
    private static final class Cartouche { double x, y, vx, vy, sol, age, rotation, vr, souffle, cadence; }
    private static final class Bouffee { double x, y, vx, vy, r = 5, rMax, age, vie; }

    // La bouffée, dessinée une seule fois en pixel art (trois cercles en paliers)
    private static final BufferedImage BOUFFEE = dessinerBouffee();
    private static BufferedImage dessinerBouffee() {
        BufferedImage i = Images.vide(24, 24);
        Graphics2D g = i.createGraphics();
        int[] rayons = { 12, 10, 7 };
        Color[] couleurs = { new Color(150, 160, 146, 140), new Color(178, 186, 172, 204), new Color(204, 210, 198, 242) };
        for (int k = 0; k < 3; k++) {
            g.setColor(couleurs[k]);
            for (int y = 0; y < 24; y++) for (int x = 0; x < 24; x++) if (Math.hypot(x - 11.5, y - 11.5) <= rayons[k]) g.fillRect(x, y, 1, 1);
        }
        g.dispose();
        return i;
    }

    private final List<Cartouche> cartouches = new ArrayList<>();
    private final List<Bouffee> bouffees = new ArrayList<>();

    private void cartouche(double x, double y, double vx, double vy, double sol, double cadence) {
        Cartouche c = new Cartouche();
        c.x = x; c.y = y; c.vx = vx; c.vy = vy; c.sol = sol; c.cadence = cadence;
        c.rotation = Math.random() * 6; c.vr = (Math.random() - 0.5) * 18;
        cartouches.add(c);
    }

    /** n cartouches lâchées d'un endroit, qui retombent à la hauteur « sol ». */
    public void lacher(double x, double y, double sol, int n) {
        for (int k = 0; k < n; k++) {
            double dir = n == 1 ? 0 : (double) k / (n - 1) - 0.5;
            cartouche(x, y, dir * 120 + (Math.random() - 0.5) * 40, -110 - Math.random() * 70, sol + (Math.random() - 0.5) * 22, 0.06);
        }
        Son.effet("pschitt");
        Son.effet("fumigene");
    }

    /** Les dernières réserves du Candidat : des cartouches tombent partout. */
    public void noyer() {
        for (int k = 0; k < 5; k++) pleuvoir(Joueur.X + 32, 75 + k * 75);
        int colonnes = Math.max(2, (int) Math.round(Monde.largeur / 200));
        for (int c = 0; c < colonnes; c++) for (int k = 0; k < 3; k++) pleuvoir(Monde.largeur * (0.3 + c * 0.6 / (colonnes - 1)), 100 + k * 110 + c % 2 * 50);
        Son.effet("pschitt");
        Son.effet("fumigene");
    }
    private void pleuvoir(double x, double sol) { cartouche(x + (Math.random() - 0.5) * 24, -10 - Math.random() * 90, (Math.random() - 0.5) * 30, 0, sol + (Math.random() - 0.5) * 16, 0.15); }

    public boolean vide() { return cartouches.isEmpty(); }
    void vider() { cartouches.clear(); bouffees.clear(); }
    void decaler(double dx) { for (Cartouche c : cartouches) c.x -= dx; for (Bouffee b : bouffees) b.x -= dx; }
    /** Celles qui sont au sol avancent avec ce qui les porte : de(x, hauteur au sol) rend le déplacement. */
    public void porter(java.util.function.DoubleBinaryOperator de) { for (Cartouche c : cartouches) if (c.y >= c.sol - 2) c.x += de.applyAsDouble(c.x, c.y); }

    void maj(double dt) {
        for (Cartouche c : cartouches) {
            c.age += dt;
            if (c.y < c.sol || c.vy < 0) {   // elle retombe, rebondit un peu, puis roule
                c.vy += 520 * dt;
                c.y += c.vy * dt;
                if (c.y >= c.sol && c.vy > 0) { c.y = c.sol; c.vy = c.vy > 60 ? -c.vy * 0.3 : 0; }
            }
            c.x += c.vx * dt;
            c.vx *= Math.exp(-(c.y >= c.sol ? 3 : 0.4) * dt);
            c.rotation += c.vr * dt * Math.min(1, Math.abs(c.vx) / 40 + 0.1);
            if (c.age >= DUREE) continue;
            for (c.souffle -= dt; c.souffle <= 0; c.souffle += c.cadence) {
                Bouffee b = new Bouffee();
                b.x = c.x + (Math.random() - 0.5) * 10; b.y = c.y - 6 - Math.random() * 16;
                b.vx = (Math.random() - 0.5) * 110; b.vy = (Math.random() - 0.5) * 44 - 3;
                b.rMax = RAYON * (0.7 + Math.random() * 0.5) * (1 - c.age / DUREE * 0.3);
                b.vie = VIE * (0.8 + Math.random() * 0.4);
                bouffees.add(b);
            }
        }
        cartouches.removeIf(c -> c.age >= DUREE + VIE + 1.5);
        for (Bouffee b : bouffees) {
            b.age += dt;
            b.x += b.vx * dt; b.y += b.vy * dt;
            b.vx *= Math.exp(-0.5 * dt); b.vy *= Math.exp(-0.6 * dt);
            b.r += (b.rMax - b.r) * Math.min(1, 2.2 * dt);
        }
        bouffees.removeIf(b -> b.age >= b.vie);
    }

    /** Une fumée assez épaisse pour cacher ce point (les yeux dans la nuit). */
    public boolean cache(double x, double y) {
        for (Bouffee b : bouffees) if (b.r > 14 && b.age < b.vie * 0.75 && Math.hypot(b.x - x, b.y - y) < b.r * 0.75) return true;
        return false;
    }
    /** De la fumée arrive sur le joueur : il est alors dessiné dessous. */
    boolean surJoueur(Joueur j) {
        for (Bouffee b : bouffees) if (Math.abs(b.x - Joueur.X - 32) < b.r + 32 && Math.abs(b.y - j.y - 32) < b.r + 32) return true;
        return false;
    }

    void dessiner(Graphics2D g) {
        AffineTransform avant = g.getTransform();
        for (Cartouche c : cartouches) {
            g.translate(c.x, c.y); g.rotate(c.rotation);
            rect(g, -6, -3, 12, 6, "#2a2e2a"); rect(g, -5, -2, 10, 4, "#8a9488"); rect(g, -5, 1, 10, 1, "#5e665c");
            rect(g, -2, -2, 2, 4, c.age < DUREE && (int) (c.age * 6) % 2 == 0 ? "#c8ff90" : "#6fa040");
            rect(g, 5, -2, 1, 4, "#3c423a");
            g.setTransform(avant);
        }
        for (Bouffee b : bouffees) {
            alpha(g, 0.95 * Math.min(1, b.age / 0.25) * (1 - Math.max(0, (b.age - b.vie * 0.55) / (b.vie * 0.45))));
            image(g, BOUFFEE, b.x - b.r, b.y - b.r, b.r * 2, b.r * 2);
        }
        alpha(g, 1);
    }
}
