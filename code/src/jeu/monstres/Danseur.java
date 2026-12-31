package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;
import jeu.partie.Vertige;

/** Il traverse en moonwalk, tourne sur lui-même et prend la pose : les zombies autour dansent sur place.
 *  Il ne vient que quand le disco tourne, donc sous café. */
public class Danseur extends Monstre {
    private enum Etat { GLISSE, TOUR, POSE }
    private static final double GLISSE = 3.2, TOUR = 0.8, POSE = 2, RAYON = 230;
    private static final BufferedImage[] POSES = Images.serie("monstres/danseur/pose", 1), CHUTE = Images.serie("monstres/danseur/chute", 1);
    private Etat etat = Etat.GLISSE;
    private double reste = GLISSE * 0.6;
    private boolean mort;

    Danseur(Partie p) { super(p, Espece.DANSEUR); }
    @Override public void apparait() { Son.effet("danseur"); }
    @Override void maj(double dt) {
        reste -= dt;
        if (reste <= 0 && (etat != Etat.GLISSE || x < Monde.largeur * 0.55)) {   // il attend d'être à portée de tous les fusils
            etat = switch (etat) { case GLISSE -> Etat.TOUR; case TOUR -> Etat.POSE; case POSE -> Etat.GLISSE; };
            reste = switch (etat) { case GLISSE -> GLISSE; case TOUR -> TOUR; case POSE -> POSE; };
            if (etat == Etat.POSE) Son.effet("pose");
        }
        if (etat != Etat.POSE) return;
        for (Monstre z : p.monstres) {
            if (z == this || z.espece.estBoss() || z.sousTerre() || Math.hypot(z.x - x, z.y - y) > RAYON) continue;
            z.danse = 0.1;
            z.x += z.vitesseActuelle * Monde.echelleX * dt;
        }
    }
    @Override double vitesseDuMoment() { return etat == Etat.GLISSE ? vitesse : 0; }
    @Override public BufferedImage[] images() { return mort ? CHUTE : etat == Etat.POSE ? POSES : espece.marche; }
    @Override Cadavre.Mort mort() { mort = true; return foudroye ? Cadavre.Mort.ELECTRO : new Cadavre.Mort(Cadavre.Style.DOS, 12, "#8a0f0f", "#b01818", "#5a0808"); }
    @Override public void meurt() { p.piste.chapeau(x + taille * 0.35, y, y + taille - 10); }
    @Override public int[][] yeux() {   // (il regarde derrière lui)
        if (etat == Etat.TOUR) return new int[0][];
        int[] o = super.yeux()[0];
        return oeil(62 - o[0], o[1]);
    }
    @Override public void dessiner(Graphics2D g) {
        AffineTransform avant = g.getTransform();
        double tour = etat == Etat.TOUR ? Math.cos((1 - reste / TOUR) * Math.PI * 4) : 1;
        if (Math.abs(tour) < 0.01) return;
        g.translate(cx(), y);
        g.scale(tour, 1);
        image(g, eclairee(imageDuMoment()), -taille / 2, 0, taille, taille);
        g.setTransform(avant);
    }

    /** Quand il vient, les chapeaux qu'il laisse, et les notes au-dessus de ceux qui dansent. */
    public static final class Piste {
        private static final BufferedImage CHAPEAU = Images.une("monstres/danseur/chapeau1");
        private static final class Chapeau { double x, y, sol, vy = -170, age; }
        private final Partie p;
        private final List<Chapeau> chapeaux = new ArrayList<>();
        private double attente = 15;

        public Piste(Partie p) { this.p = p; }
        void chapeau(double x, double y, double sol) { Chapeau c = new Chapeau(); c.x = x; c.y = y; c.sol = sol; chapeaux.add(c); }
        public void maj(double dt) {
            for (Monstre z : p.monstres) if (z.danse > 0) z.danse -= dt;
            for (Chapeau c : chapeaux) {
                c.age += dt;
                if (c.y < c.sol) { c.vy += 420 * dt; c.y = Math.min(c.sol, c.y + c.vy * dt); }
            }
            chapeaux.removeIf(c -> c.age >= 12);
            if (!p.cafe && Vertige.disco == 0 || p.boss != null || (attente -= dt) > 0) return;
            attente = 35 * Monde.hasard(0.8, 1.2);
            if (p.monstres.stream().noneMatch(z -> z instanceof Danseur)) p.ajouter(Espece.DANSEUR);
        }
        public void dessiner(Graphics2D g) {
            for (Chapeau c : chapeaux) { alpha(g, Math.min(1, 12 - c.age)); image(g, CHAPEAU, c.x, c.y, 24, 12); }
            for (Monstre z : p.monstres) if (z.danse > 0) {
                double q = (p.temps * 1.4 + z.x * 0.01) % 1;
                alpha(g, 1 - Math.abs(q));
                texte(g, "♪", z.cx() + Math.sin(q * 6) * 6, z.y - q * 18, police(16, true, 0), "#ffe14d", 0, null);
            }
            alpha(g, 1);
        }
    }
}
