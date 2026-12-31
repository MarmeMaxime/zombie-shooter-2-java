package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;
import jeu.persos.Joueur;

/** Il guette. S'il voit le joueur assez longtemps, il hurle et envoie les autres sur sa ligne. Posté dans le désert, il ne bouge pas et entend
 *  aussi les bruits ; après son cri, il attaque. */
public class Guetteur extends Monstre {
    public static final double PORTEE = 300;
    private static final double PENTE = 0.27, DELAI = 0.9, CRI = 1.3;
    private static final BufferedImage[] BOUCHE = Images.toutes("monstres/guetteur/cri"), VEILLE = Images.toutes("monstres/guetteur/veille");
    private double vu, cri, repos;
    public boolean poste;             // la mission l'a mis à sa place : il y reste…
    public boolean attaque;           // … jusqu'à son premier cri
    public boolean crie() { return cri > 0; }

    Guetteur(Partie p) { super(p, Espece.GUETTEUR); }

    private boolean immobile() { return crie() || poste && !attaque; }
    /** Le joueur est devant lui, assez près, et rien ne le cache. */
    public boolean voit(Joueur j) {
        double loin = x - j.x - 40;
        return x < Monde.largeur - 20 && loin > 0 && loin < PORTEE * Monde.echelleX && Math.abs(j.cy() - cy()) < 14 + loin * PENTE && !p.regle().cache(this, j);
    }
    @Override void maj(double dt) {
        repos -= dt;
        if (cri > 0) { cri -= dt; return; }
        if (attaque || repos > 0) { vu = 0; return; }
        vu = Monde.borner(vu + (p.joueurs.stream().anyMatch(this::voit) ? dt : -dt * 1.5), 0, DELAI);
        if (vu >= DELAI) hurler();
    }
    /** Un bruit tout près, ou une balle qui ne l'a pas tué : il hurle aussi, sans avoir besoin de voir. */
    public void entendre() { if (!attaque && cri <= 0 && repos <= 0) hurler(); }
    private void hurler() {
        vu = 0;
        cri = CRI;
        repos = 5;
        Son.Voix v = Son.effet("hurlement");
        if (v != null) v.force(0.6);
        p.secouer(1);
        if (!p.regle().cri(this)) for (Monstre z : p.monstres) if (!z.espece.estBoss()) z.traque = TRAQUE;
    }
    @Override double vitesseDuMoment() { return immobile() ? 0 : vitesse; }
    @Override public double rythme() { return crie() ? 2 : 1; }
    @Override public BufferedImage[] images() { return crie() ? BOUCHE : immobile() ? VEILLE : espece.marche; }
    @Override public int[][] yeux() {   // les deux verres de ses lunettes
        int n = etape % 4, ox = crie() ? new int[] { 22, 23, 24, 23 }[n] : immobile() ? new int[] { 22, 21, 20, 21 }[n] : 25 - new int[] { 0, 1, 2, 3, 3, 1 }[etape % 6];
        int oy = crie() ? n == 0 ? 7 : 5 : immobile() && n == 2 ? 8 : 7;
        return new int[][] { { ox, oy }, { ox + 4, oy } };
    }

    /** Ce qu'il voit, par terre : jaune, puis de plus en plus rouge. */
    public void dessinerVue(Graphics2D g) {
        if (attaque && !crie() || x > Monde.largeur) return;
        double q = cri > 0 ? 1 : vu / DELAI, oy = y + 34, l = PORTEE * Monde.echelleX, d = 14 + l * PENTE;
        Path2D f = new Path2D.Double();
        f.moveTo(x + 14, oy - 10); f.lineTo(x - l, oy - d); f.lineTo(x - l, oy + d); f.lineTo(x + 14, oy + 10); f.closePath();
        alpha(g, 0.13 + 0.2 * q);
        couleur(g, q > 0.5 ? "#ff4a2a" : "#ffe070");
        g.fill(f);
        alpha(g, 1);
    }
    @Override public void dessiner(Graphics2D g) {
        if (!poste) dessinerVue(g);   // (dans le désert, la mission la dessine par terre)
        super.dessiner(g);
        if (vu > 0) { rect(g, x + 16, y - 14, 32, 5, "#221a10"); rect(g, x + 17, y - 13, 30 * vu / DELAI, 3, "#ff5a2a"); }
        if (cri > 0) for (int k = 0; k < 3; k++) {
            double r = ((CRI - cri) * 130 + k * 26) % 100;
            alpha(g, 0.7 * (1 - r / 100)); couleur(g, "#ffd0a0"); contour(g, cx(), y + 14, 12 + r, (12 + r) * 0.6, 2);
        }
        alpha(g, 1);
    }
}
