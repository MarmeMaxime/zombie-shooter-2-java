package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.modes.Bizarrerie;
import jeu.partie.Partie;

/** Un corps qui tombe : articulé à la hanche, il recule, titube, plie les genoux, bascule et rebondit. */
public final class Cadavre {
    enum Style {
        //        durée titube  genoux      chute      sens recul hanche glisse électro
        FACE      (2.6, 0.4,  0.1,  0.45, 0.45, 0.78, -1, 4,  0.6,  0,  0),
        DOS       (2.6, 0.15, 0.12, 0.32, 0.32, 0.62, 1,  12, 0.6,  0,  0),
        GLISSADE  (2.6, 0,    0,    0.05, 0.05, 0.28, -1, 0,  0.6,  70, 0),
        ELECTRO   (2.6, 0,    0.6,  0.78, 0.78, 1.08, -1, 0,  0.6,  0,  0.6),
        COLOSSE   (3.8, 0.8,  0.8,  1.3,  1.3,  1.9,  -1, 0,  0.66, 0,  0),
        PAILLETTES(1.5, 0,    0,    0,    0,    0,    1,  0,  0,    0,  0),
        BALLON    (3,   0,    0,    0,    0,    0,    1,  0,  0,    0,  0);
        final double duree, titube, genoux0, genoux1, chute0, chute1, recul, hanche, glisse, electro;
        final int sens;
        Style(double duree, double titube, double genoux0, double genoux1, double chute0, double chute1, int sens, double recul, double hanche, double glisse, double electro) {
            this.duree = duree; this.titube = titube; this.genoux0 = genoux0; this.genoux1 = genoux1; this.chute0 = chute0; this.chute1 = chute1;
            this.sens = sens; this.recul = recul; this.hanche = hanche; this.glisse = glisse; this.electro = electro;
        }
    }

    /** Comment meurt un monstre : le style, le nombre de particules et leurs couleurs. */
    record Mort(Style style, int particules, String... couleurs) {
        static final Mort ORDINAIRE = new Mort(Style.FACE, 12, "#8a0f0f", "#b01818", "#5a0808");
        static final Mort ELECTRO = new Mort(Style.ELECTRO, 12, "#5ae6ff", "#c8f8ff", "#2ab8ff");
    }

    private static final class Grain { double x, y, vx, vy, t; String c; }
    private static final class Poussiere { double x, y, vx, r, age; }

    private final Partie p;
    private final Style s;
    private final BufferedImage[] images;
    private final int etape;
    private final double y, taille;
    private double x;
    double age;
    private boolean impact;
    private final List<Grain> grains = new ArrayList<>();
    private final List<Poussiere> poussiere = new ArrayList<>();

    static double entre(double t, double a, double b) { return b <= a ? (t >= b ? 1 : 0) : Monde.borner((t - a) / (b - a), 0, 1); }
    static double lisse(double t) { return t * t * (3 - 2 * t); }

    public Cadavre(Partie p, Monstre z) {
        this.p = p;
        Mort m = p.a(Bizarrerie.BALLONS) ? new Mort(Style.BALLON, 0) : z.mort();
        s = m.style;
        images = z.images();
        etape = z.etape % images.length;
        x = z.x; y = z.y; taille = z.taille;
        envers = z.versDroite;
        for (int i = 0; i < m.particules; i++)
            grain(z.cx(), y + taille * 0.4, (30 + Math.random() * 140) * (s.sens < 0 ? 0.6 : 1), -60 - Math.random() * 140, 2 + Math.random() * 3, m.couleurs[(int) (Math.random() * m.couleurs.length)]);
    }
    private void grain(double gx, double gy, double vx, double vy, double t, String c) {
        Grain g = new Grain();
        g.x = gx; g.y = gy; g.vx = vx; g.vy = vy; g.t = t; g.c = c;
        grains.add(g);
    }

    private final boolean envers;   // il marchait dans l'autre sens
    public boolean fini() { return age >= s.duree; }
    /** Emporté par la route ou par un tapis, avec ses éclaboussures. */
    public void decaler(double dx) {
        x -= dx;
        for (Grain g : grains) g.x -= dx;
        for (Poussiere d : poussiere) d.x -= dx;
    }
    public double milieu() { return x + taille / 2; }
    public double y() { return y; }

    public void maj(double dt) {
        age += dt;
        for (Grain g : grains) { g.x += g.vx * dt; g.y += g.vy * dt; g.vy += 420 * dt; }
        for (Poussiere d : poussiere) { d.age += dt; d.x += d.vx * dt; d.y -= 8 * dt; }
        poussiere.removeIf(d -> d.age >= 0.7);
        if (s == Style.BALLON) return;
        if (s == Style.PAILLETTES) {
            if (age > 0.5 && age < 1.3 && Math.random() < 0.7)
                grain(x + 16 + Math.random() * 32, y + taille * entre(age, 0.5, 1.3), (Math.random() - 0.5) * 40, -40 - Math.random() * 60, 2 + Math.random() * 2, new String[] { "#ff6ec7", "#ffe14d", "#ffffff" }[(int) (Math.random() * 3)]);
            return;
        }
        if (!impact && age >= s.chute1) {   // le corps touche le sol
            impact = true;
            boolean gros = s == Style.COLOSSE;
            for (int k = 0; k < (gros ? 14 : 5); k++) {
                Poussiere d = new Poussiere();
                d.x = x + taille * (0.1 + Math.random() * 0.8) + s.sens * taille * 0.3; d.y = y + taille - 4;
                d.vx = (Math.random() - 0.5) * 60; d.r = gros ? 10 : 5;
                poussiere.add(d);
            }
            if (gros) { p.secouer(3); Son.effet("explosion"); }
        }
        if (s.glisse > 0 && age > s.chute0) x -= s.glisse * Math.exp(-3 * (age - s.chute0)) * dt * 3;
    }

    public void dessiner(Graphics2D g) {
        AffineTransform droit = g.getTransform();
        if (envers) { g.translate(2 * x + taille, 0); g.scale(-1, 1); }
        dessinerDroit(g);
        g.setTransform(droit);
    }
    private void dessinerDroit(Graphics2D g) {
        double a = age < s.duree - 0.5 ? 1 : 1 - entre(age, s.duree - 0.5, s.duree);
        if (s == Style.PAILLETTES) dissoudre(g); else if (s == Style.BALLON) envoler(g); else dessinerCorps(g, a);
        couleur(g, "#c8a878");
        for (Poussiere d : poussiere) { alpha(g, 0.5 * (1 - d.age / 0.7)); ovale(g, d.x, d.y, d.r * (1 + d.age * 2), d.r * (1 + d.age * 2)); }
        alpha(g, 1 - age * 0.9);
        if (age < 1.1) for (Grain q : grains) { couleur(g, q.c); if (s == Style.PAILLETTES) etoile(g, q.x, q.y, q.t + 1); else rect(g, q.x, q.y, q.t, q.t); }
        alpha(g, 1);
    }

    // La Magical Girl tourne sur elle-même et se dissout de haut en bas
    private void dissoudre(Graphics2D g) {
        AffineTransform avant = g.getTransform();
        Shape cadre = g.getClip();
        double coupe = taille * entre(age, 0.5, 1.3), tour = Math.cos(entre(age, 0.1, 0.9) * Math.PI * 4);
        g.translate(x + taille / 2, y + taille - 8 * entre(age, 0.1, 0.6));
        if (coupe < taille && Math.abs(tour) > 0.01) {
            g.clip(new Rectangle2D.Double(-taille, -taille + coupe, taille * 2, taille));
            g.scale(tour, 1);
            image(g, Images.filtree(images[etape], age < 0.08 ? Images.Filtre.BLANC : null), -taille / 2, -taille, taille, taille);
        }
        g.setTransform(avant);
        g.setClip(cadre);
    }

    // Ballons : il gonfle, ses pieds quittent le sol, et il s'en va en se balançant
    private void envoler(Graphics2D g) {
        AffineTransform avant = g.getTransform();
        double gonfle = lisse(entre(age, 0, 0.45)), vol = Math.max(0, age - 0.35), haut = 60 * vol + 45 * vol * vol;
        alpha(g, 0.3 * Math.max(0, 1 - haut / 150));
        couleur(g, "#000000");
        ovale(g, x + taille / 2, y + taille - 2, taille * 0.32, 4);
        alpha(g, 1);
        g.translate(x + taille / 2 + Math.sin(vol * 3) * 9, y + taille / 2 - haut);
        g.rotate(Math.sin(vol * 2.4) * 0.22);
        g.scale(1 + 0.75 * gonfle + 0.05 * Math.sin(age * 9), 1 + 0.25 * gonfle);
        image(g, Images.filtree(images[etape], age < 0.08 ? Images.Filtre.BLANC : null), -taille / 2, -taille / 2, taille, taille);
        g.setTransform(avant);
    }

    private void dessinerCorps(Graphics2D g, double visible) {
        double t = age, dx = 0, buste = 0;
        double genoux = lisse(entre(t, s.genoux0, s.genoux1)), chute = Math.pow(entre(t, s.chute0, s.chute1), 2);
        Images.Filtre filtre = t < 0.08 ? Images.Filtre.BLANC : null;
        // Recul à l'impact
        if (s.sens > 0) { dx = s.recul * lisse(entre(t, 0, 0.25)); buste = 0.25 * entre(t, 0, 0.15); }
        else { dx = s.recul * Math.sin(entre(t, 0, 0.14) * Math.PI); buste = 0.22 * Math.sin(entre(t, 0, 0.16) * Math.PI); }
        // Titube
        if (t < s.titube) { buste += 0.08 * Math.sin(t * 18) * (1 - t / s.titube); if (s == Style.COLOSSE) dx += (Math.random() - 0.5) * 6; }
        // Électrocuté
        if (t < s.electro) { dx += (Math.random() - 0.5) * 5; buste += (Math.random() - 0.5) * 0.15; filtre = (int) (t / 0.05) % 2 == 1 ? Images.Filtre.ELECTRO : Images.Filtre.INVERSE; }
        // Les genoux plient, puis tout bascule
        double plie = 1 - 0.4 * genoux, jambes = s.sens * Math.PI / 2 * chute;
        buste += s.sens * 0.35 * genoux + s.sens * (Math.PI / 2 - 0.35 * genoux) * chute;
        plie += (0.9 - plie) * chute;
        // Rebond, puis dernier spasme
        double rebond = entre(t, s.chute1, s.chute1 + 0.18), spasme = entre(t, s.chute1 + 0.6, s.chute1 + 0.9);
        if (rebond < 1) buste -= s.sens * 0.14 * Math.sin(rebond * Math.PI);
        if (spasme < 1) { buste -= s.sens * 0.05 * Math.sin(spasme * Math.PI * 6); jambes += s.sens * 0.04 * Math.sin(spasme * Math.PI * 4); }

        double longueur = taille * (1 - s.hanche) * plie, sol = y + taille;
        double hx = x + taille / 2 + dx + Math.sin(jambes) * longueur;
        double hy = Math.min(sol - Math.cos(jambes) * longueur, sol - taille * 0.14);
        double flaque = entre(t, s.chute1, s.chute1 + 1.2);
        if (flaque > 0) {
            alpha(g, 0.75 * visible);
            couleur(g, s == Style.COLOSSE ? "#4a6a1a" : "#5a0808");
            ovale(g, hx + s.sens * taille * 0.3, sol - 3, taille * 0.42 * flaque, taille * 0.1 * flaque);
        }
        alpha(g, visible);
        BufferedImage img = Images.filtree(images[(etape + (int) (Math.min(t, s.titube) / 0.12)) % images.length], filtre);
        AffineTransform avant = g.getTransform();
        g.translate(hx, hy); g.rotate(jambes); g.scale(1, plie);
        image(g, Images.tranche(img, s.hanche, 1), -taille / 2, 0, taille, taille * (1 - s.hanche));
        g.setTransform(avant);
        g.translate(hx, hy); g.rotate(buste);
        image(g, Images.tranche(img, 0, s.hanche), -taille / 2, -taille * s.hanche, taille, taille * s.hanche);
        g.setTransform(avant);
    }
}
