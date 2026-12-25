package jeu.boxe;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.*;
import jeu.base.Confort;
import jeu.base.Dessin;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.campagne.Decors;

/** Tout ce qu'on voit du duel en plus des deux boxeurs : la lumière, le feu, les chocs. Elle regarde DuelSpectacle et n'y change rien. */
final class SceneDuel {
    private static final String[] LUEURS = { "#7aff5a", "#ff8a2a" };   // le zombie, le Sergent
    private final DuelSpectacle duel;

    SceneDuel(DuelSpectacle duel) { this.duel = duel; }

    /** Tout l'écran, même quand l'image s'est rapprochée ou qu'elle tremble. */
    private static void partout(Graphics2D g) { rect(g, -200, -200, Monde.largeur + 400, Monde.HAUTEUR + 400); }
    /** La lumière d'un projecteur : du plafond (haut) au ring (bas), avec la moitié de sa largeur à chaque bout. */
    private static void faisceau(Graphics2D g, double haut, double etroit, double bas, double large) {
        Path2D c = new Path2D.Double();
        c.moveTo(haut - etroit, -20); c.lineTo(haut + etroit, -20); c.lineTo(bas + large, Ring.SOL + 6); c.lineTo(bas - large, Ring.SOL + 6); c.closePath();
        g.fill(c);
    }

    boolean pres() { return duel.zoom > 0.01 || duel.coup > 0 || duel.rafale > 0; }
    /** L'image se rapproche d'eux pendant un ralenti. */
    void cadrer(Graphics2D g) {
        double z = 1 + 0.14 * duel.zoom + duel.coup + (duel.rafale > 0 && duel.echange != DuelSpectacle.Echange.AERIEN && !duel.echange.place ? 0.10 : 0), x = duel.milieu(), y = Ring.SOL - 40;
        g.translate(x, y); g.scale(z, z); g.translate(-x, -y);
    }
    /** Par-dessus tout, le temps d'un doute. */
    void blanc(Graphics2D g) {
        if (duel.blanc <= 0) return;
        alpha(g, Confort.doux(duel.blanc)); couleur(g, "#ffffff"); partout(g); alpha(g, 1);
    }
    /** La salle s'éteint quand un uppercut se charge : il ne reste que le projecteur. */
    void salle(Graphics2D g) {
        ambiance(g);
        if (duel.nuit < 0.02) return;
        double x = duel.milieu();
        teinte(g, 0, 0.6 * duel.nuit); partout(g);
        g.setColor(new Color(255, 244, 200, (int) (34 * duel.nuit)));
        faisceau(g, x, 30, x, 165);
        g.setColor(new Color(255, 244, 200, (int) (60 * duel.nuit))); ovale(g, x, Ring.SOL + 4, 165, 18);
    }
    /** Peu à peu, la salle s'abîme : des projecteurs à leurs couleurs, puis des braises, le feu aux poteaux, et la lumière qui lâche. */
    private void ambiance(Graphics2D g) {
        if (duel.ambiance >= 5) { teinte(g, 0x100408, 0.34); partout(g); }
        if (duel.ambiance < 2) return;
        for (int i = 0; i < 2; i++) {
            double haut = Monde.largeur / 2 + duel.cote(i) * 230, bas = duel.milieu() + duel.cote(i) * 70 + 60 * Math.sin(duel.t * 1.3 + i * 2.4);
            alpha(g, duel.ambiance >= 5 ? 0.24 : 0.15); couleur(g, LUEURS[i]); faisceau(g, haut, 10, bas, 75); ovale(g, bas, Ring.SOL + 4, 75, 10);
        }
        alpha(g, 1);
    }
    /** La lumière qui gonfle entre leurs deux poings, moitié l'un, moitié l'autre. */
    private void bouleDeForce(Graphics2D g) {
        double f = duel.force(), x = duel.milieu(), y = Ring.SOL - 108, r = 8 + 34 * f + 3 * Math.sin(duel.t * 50);
        if (f <= 0) return;
        for (int k = 0; k < 18; k++) {
            double a = k * Math.PI / 9 + 0.17, n = Decors.hasard(Math.floor(duel.t * 22) * 1.7 + k * 5.3), d = r * (1.1 + 1.3 * n);
            alpha(g, Confort.doux(0.85)); couleur(g, k % 3 == 0 ? "#fff6c0" : LUEURS[Math.cos(a) < 0 == duel.cote(0) < 0 ? 0 : 1]); trait(g, 2 + 3 * f);
            ligne(g, x + Math.cos(a) * r * 0.8, y + Math.sin(a) * r * 0.8, x + Math.cos(a) * d, y + Math.sin(a) * d);
        }
        for (int i = 0; i < 2; i++) {
            alpha(g, Confort.doux(0.45)); couleur(g, LUEURS[i]);
            g.fill(new Arc2D.Double(x - r * 1.3, y - r * 1.3, r * 2.6, r * 2.6, duel.cote(i) < 0 ? 90 : -90, 180, Arc2D.PIE));
        }
        alpha(g, Confort.doux(0.95)); couleur(g, "#fffbe6"); ovale(g, x, y, r * 0.62, r * 0.62);
        alpha(g, 1);
    }
    /** Le noir, et des traits qui partent du choc. */
    void choc(Graphics2D g) {
        couleur(g, "#0c0a10"); partout(g);
        double x = duel.milieu(), y = Ring.SOL - 100;
        for (int k = 0; k < 44; k++) {
            double a = k * Math.PI / 22 + Decors.hasard(k) * 0.12, d = 95 + 70 * Decors.hasard(k * 2.7);
            couleur(g, k % 4 == 0 ? LUEURS[0] : k % 4 == 2 ? LUEURS[1] : "#fff6c0"); trait(g, 1.5 + 5 * Decors.hasard(k * 1.3));
            ligne(g, x + Math.cos(a) * d, y + Math.sin(a) * d * 0.8, x + Math.cos(a) * 900, y + Math.sin(a) * 720);
        }
    }
    void silhouette(Graphics2D g, BufferedImage img, double x, double y, double cote, double haut) { Dessin.image(g, ombre(img, 2), x, y, cote, haut); }
    /** Au sol et dans le public, avant les boxeurs. */
    void sol(Graphics2D g) {
        for (double[] f : duel.fissures) for (int b = 0; b < 9; b++) {
            double a = b * 2 * Math.PI / 9 + Decors.hasard(f[1] * 7 + b), x = f[0], y = Ring.SOL + 2;
            double[] pts = new double[8];
            for (int k = 0; k < 4; k++) { double d = k * (9 + 7 * Decors.hasard(f[1] + b * 3.1)); pts[2 * k] = x + Math.cos(a + (k == 0 ? 0 : 0.7 * (Decors.hasard(f[1] * 3 + b * 5 + k) - 0.5))) * d; pts[2 * k + 1] = y + Math.sin(a) * d * 0.26; }
            teinte(g, 0x0a1420, 0.75); trait(g, 2); ligne(g, pts);
        }
        if (duel.chaleur > 0.3) for (double[] f : duel.fissures) for (int k = 0; k < 3; k++)      // le feu sort des fissures
            flamme(g, f[0] + (k - 1) * 17, Ring.SOL + 4 + k % 2 * 4, 8 + 17 * duel.chaleur, 10, f[1] * 5 + k, 0.85);
        if (duel.flashs > 0) for (int k = 0; k < (Confort.reduit ? 2 : 9); k++) {   // les photos du public
            double n = Math.floor(duel.t * 14) * 3.7 + k * 11.3, x = Decors.hasard(n) * Monde.largeur, y = 150 + 55 * Decors.hasard(n + 0.6), c = 3 + 5 * Decors.hasard(n + 0.2);
            alpha(g, Confort.doux(0.9)); couleur(g, "#ffffff"); rect(g, x - c, y - 1, 2 * c, 2); rect(g, x - 1, y - c, 2, 2 * c); alpha(g, Confort.doux(0.25)); ovale(g, x, y, c * 1.8, c * 1.8);
        }
        alpha(g, 1);
    }
    /* Le feu : quelques flammes dès le début, le ring encerclé à la fin ; chaque grand moment l'attise. */
    private static final BufferedImage[] FLAMMES = Images.serie("effets/flammes/flamme", 12);
    private void flamme(Graphics2D g, double x, double base, double h, double large, double n, double force) {
        double l = large * 1.47;
        alpha(g, force); Dessin.image(g, FLAMMES[(int) ((duel.t * 1.5 + Decors.hasard(n)) * FLAMMES.length) % FLAMMES.length], x - l / 2, base - h, l, h);
    }
    /** Le rideau derrière le ring, puis la rampe devant : elle reste sous leurs pieds et au-dessus des répliques. */
    void feux(Graphics2D g, boolean devant) {
        if (duel.impact()) return;
        double m = Monde.largeur / 2, vif = Math.min(1, duel.chaleur + 0.5 * duel.attise);
        int n = Confort.reduit ? 12 : devant ? 26 : 22;
        for (int k = 0; k <= n; k++) {
            double x = m + (k * 2.0 / n - 1) * (devant ? 270 : 232) + 8 * Decors.hasard(k * 1.9), danse = 0.65 + 0.35 * Math.sin(duel.t * 2.3 + k * 1.7) * Math.sin(duel.t * 1.3 + k * 0.6);
            if (devant) flamme(g, x, 366, 9 + 19 * vif * danse, 15, k, 0.95);
            else flamme(g, x, 226, 12 + 62 * vif * danse, 21, k + 50, 0.5 + 0.25 * vif);
        }
        for (int c = -1; c <= 1; c += 2) for (int k = 0; k < 3; k++)      // les quatre poteaux
            flamme(g, m + c * (devant ? 281 : 238) + (k == 2 ? 0 : k * 16 - 8), devant ? 290 : 186, (28 + 60 * vif + 45 * duel.attise) * (k == 2 ? 1 : 0.6), k == 2 ? 24 : 15, k + c * 9 + 120, 0.95);
        alpha(g, 1);
    }
    /** Derrière le boxeur, dans son sens : les traînées de ses gestes, et sa jauge pleine qui déborde. */
    void derriere(Graphics2D g, int i, Combat.Boxeur q, BufferedImage img, double x, double y, double cote, double haut, double elan) {
        if ((q.jauge >= Combat.JAUGE || duel.finale > DuelSpectacle.RECUL) && q.etat != Combat.Etat.KO) for (int k = 0; k < 14; k++) {
            double h = (duel.t * 70 + k * 37) % 120, c = 7 * (1 - h / 120) + 2;
            alpha(g, 0.75 * (1 - h / 120)); pave(g, x + cote * 0.36 - 44 + k * 23 % 88 + 5 * Math.sin(h / 12 + k), Ring.SOL - h, c, c, k % 3 == 0 ? "#fff6c0" : LUEURS[i]);
        }
        if ((q.pv < DuelSpectacle.DOS_AU_MUR || duel.tombeur == i || duel.finale >= 0) && q.etat != Combat.Etat.KO) {                    // dos au mur : tout son corps rayonne
            double e = 5 + 3 * Math.sin(duel.t * 13);
            alpha(g, 0.34 + 0.12 * Math.sin(duel.t * 13));
            for (int k = 0; k < 4; k++) Dessin.image(g, ombre(img, i), x + (k == 0 ? e : k == 1 ? -e : 0), y + (k == 2 ? e : k == 3 ? -e : 0), cote, haut);
        }
        boolean esquive = q.etat == Combat.Etat.ESQUIVE, frappe = duel.rafale > 0 || duel.finale > DuelSpectacle.CHARGE || q.etat == Combat.Etat.FRAPPE && (q.age > q.coup.impact - 0.08 && q.age < q.coup.impact + 0.16);
        if (esquive || frappe) {
            BufferedImage o = ombre(img, i);
            for (int k = 3; k > 0; k--) {
                alpha(g, (esquive ? 1 - q.avance() * 0.7 : 1) * 0.16 * (4 - k));
                Dessin.image(g, o, esquive ? x - elan * k / 3.2 : x - 11 * k, y, cote, haut);
            }
        }
        alpha(g, 1);
    }
    private static final List<Map<BufferedImage, BufferedImage>> OMBRES = List.of(new IdentityHashMap<>(), new IdentityHashMap<>(), new IdentityHashMap<>());   // la troisième : blanche, pour les silhouettes
    private static BufferedImage ombre(BufferedImage img, int i) {
        return OMBRES.get(i).computeIfAbsent(img, a -> {
            int teinte = i == 2 ? 0xfffaf0 : Integer.parseInt(LUEURS[i].substring(1), 16);
            BufferedImage o = new BufferedImage(a.getWidth(), a.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < a.getHeight(); y++) for (int x = 0; x < a.getWidth(); x++) o.setRGB(x, y, a.getRGB(x, y) & 0xff000000 | teinte);
            return o;
        });
    }
    /** Les gros coups soufflent autour d'eux et soulèvent la poussière. */
    void devant(Graphics2D g) {
        bouleDeForce(g);
        if (duel.ambiance >= 3) for (int k = 0; k < 26; k++) {                 // le plafond brûle
            double h = (duel.t * (38 + k % 5 * 9) + k * 47) % 340, c = 2 + k % 3;
            alpha(g, 0.8 * (1 - h / 340)); pave(g, Monde.largeur * Decors.hasard(k * 3.3) + 14 * Math.sin(h / 25 + k), h - 20, c, c, k % 3 == 0 ? "#ffd060" : "#ff7a1a");
        }
        for (DuelSpectacle.Onde o : duel.ondes) {
            double q = (duel.t - o.ne()) / 0.45, r = (o.grosse() ? 130 : 62) * (1 - (1 - q) * (1 - q));
            alpha(g, Confort.doux(0.8 * (1 - q))); trait(g, (o.grosse() ? 7 : 4) * (1 - q) + 1); couleur(g, "#fff6c0");
            g.draw(forme(o.x(), o.y(), r + 6, r + 6));
            for (int k = 0; k < (o.grosse() ? 16 : 8); k++) {
                double a = k * 2 * Math.PI / (o.grosse() ? 16 : 8) + 0.2, d = 18 + r;
                ligne(g, o.x() + Math.cos(a) * d, o.y() + Math.sin(a) * d, o.x() + Math.cos(a) * (d + 26 * (1 - q)), o.y() + Math.sin(a) * (d + 26 * (1 - q)));
            }
            for (int k = 0; k < 10; k++) {
                double s = k % 2 == 0 ? 1 : -1;
                alpha(g, 0.4 * (1 - q)); couleur(g, "#d8ccb4"); ovale(g, o.x() + s * (12 + k * 5 + 60 * q), Ring.SOL + 3 - (k % 4) * 6 * q, 4 + 7 * q, 3 + 4 * q);
            }
        }
        alpha(g, 1);
    }
}
