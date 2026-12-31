package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import jeu.base.Boite;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Pilote;
import jeu.partie.Partie;

/** Chaque tir arrache une pièce de son armure ; nu, il creuse pour s'en refaire une : c'est là qu'il faut taper. */
public class Ferrailleur extends Boss {
    private static final BufferedImage[] CREUSE = Images.serie("monstres/ferrailleur/creuse", 4), PLAQUES = Images.serie("monstres/ferrailleur/plaque", 6);
    private static final BufferedImage[][] PORTEES = new BufferedImage[6][];
    static { for (int k = 0; k < 6; k++) PORTEES[k] = Images.serie("monstres/ferrailleur/armure" + (k + 1) + "-", 8); }
    private static final int[][] ANCRES = { { 39, 80 }, { 42, 62 }, { 59, 34 }, { 38, 41 }, { 23, 57 }, { 42, 3 } };
    private static final int[][] YEUX = { { 51, 19 }, { 53, 18 }, { 52, 20 }, { 52, 19 }, { 51, 19 }, { 50, 19 }, { 49, 21 }, { 49, 20 } }, YEUX_CREUSE = { { 41, 43 }, { 35, 50 }, { 40, 43 }, { 60, 32 } };
    private static final double R = 13;
    private int plaques = 6, dernierTir = -1;
    private double creuse, ferraille = mode(2.1, 1.65), son;

    Ferrailleur(Partie p) { super(p, Espece.FERRAILLEUR, 4, 32); }

    @Override public String nomAffiche() { return espece.nom + " · " + (creuse > 0 ? "VULNÉRABLE !" : "|".repeat(plaques)); }

    @Override public double degats(double d, int tir) {
        if (tir == dernierTir) return -1;   // (même la salve qui l'a mis à nu)
        if (creuse > 0) return d;
        dernierTir = tir;
        plaques--;
        p.effets.piece(PLAQUES[plaques], x + ANCRES[plaques][0], y + ANCRES[plaques][1]);
        Son.effet("clang");
        if (plaques == 0) { creuse = mode(5.5, 4.5); son = 0; etape = 0; }
        return -1;
    }

    @Override void maj(double dt) {
        age += dt;
        if (creuse > 0) {
            creuse -= dt;
            if ((son -= dt) <= 0) { son = 0.8; Son.effet("creuse"); }
            if (creuse <= 0) { creuse = 0; plaques = 6; ferraille = mode(2.1, 1.65); etape = 0; Son.effet("armure"); p.secouer(1); }
            return;
        }
        suivreJoueur(p.vise(cy()).cy() - taille / 2, mode(40, 50), dt);
        if ((ferraille -= dt) > 0) return;
        ferraille = mode(2.1, 1.65);
        int cote = Math.random() < 0.5 ? -1 : 1;
        for (int k = 0; k < (p.hardcore ? 3 : 2); k++) {   // sur la ligne du joueur, et sur les voisines
            double ligne = p.vise(cy()).cy() + (k == 0 ? 0 : k == 1 ? cote : -cote) * 48;
            rouler(x + 10 + k * 34, Monde.borner(ligne, Monde.Y_MIN + 32, Monde.Y_MAX + 32));
        }
        Son.effet("roulement");
    }

    private void rouler(double depart, double my) {
        envoyer(new Attaque() {
            double mx = depart, rotation;
            final int sorte = (int) (Math.random() * 3);
            @Override public boolean maj(double dt) {
                double v = mode(270, 310) * Monde.echelleX;
                mx -= v * dt;
                rotation -= v * dt / R;
                if (p.frapper(new Boite(mx - R + 4, my - R + 4, R * 2 - 8, R * 2 - 8))) { Son.effet("clang"); return false; }
                return mx + R > 0;
            }
            @Override public Pilote.Menace menace() { return traversee(my - 9, my + 9, mx - 9, 18, mode(270, 310)); }
            @Override public void dessiner(Graphics2D g) {
                AffineTransform avant = g.getTransform();
                g.translate(mx, my);
                alpha(g, 0.3); couleur(g, "#000000"); ovale(g, 0, R + 1, R, 3); alpha(g, 1);
                g.rotate(rotation);
                if (sorte == 0) {          // un pneu
                    couleur(g, "#1c1c20"); ovale(g, 0, 0, R, R);
                    couleur(g, "#8a8c96"); ovale(g, 0, 0, R / 2, R / 2);
                    for (int k = 0; k < 8; k++) { g.rotate(Math.PI / 4); rect(g, R - 4, -1, 3, 2, "#3a3a40"); }
                    rect(g, -2, -2, 4, 4, "#5e5e66");
                } else if (sorte == 1) {   // un enjoliveur
                    couleur(g, "#c8ccd6"); ovale(g, 0, 0, R - 2, R - 2);
                    couleur(g, "#6a6e78"); trait(g, 2);
                    for (int k = 0; k < 5; k++) { g.rotate(Math.PI * 2 / 5); ligne(g, 0, 0, R - 3, 0); }
                    rect(g, -R / 2, -R / 2, 3, 2, "#ffffff");
                } else {                   // un bidon d'huile
                    rect(g, -R + 2, -R + 3, (R - 2) * 2, (R - 3) * 2, "#a82a22");
                    rect(g, -R + 2, -2, (R - 2) * 2, 3, "#6a1a14");
                    rect(g, -3, -R + 5, 6, 4, "#d8d2c0");
                }
                g.setTransform(avant);
            }
        });
    }

    @Override double vitesseDuMoment() { return creuse > 0 ? 0 : avanceJusquaSaPlace(75, 26); }
    @Override public BufferedImage[] images() { return creuse > 0 ? CREUSE : espece.marche; }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.COLOSSE, 55, "#8a8c96", "#46709e", "#b8642a"); }
    @Override public int[][] yeux() { return oeil(creuse > 0 ? YEUX_CREUSE : YEUX); }
    @Override public void dessiner(Graphics2D g) {
        if (age >= 75 && creuse <= 0) rougeoyer(g, "#ff7a2a");
        super.dessiner(g);
        if (creuse <= 0) { for (int k = 0; k < plaques; k++) image(g, PORTEES[k][etape % 8], x, y, taille, taille); return; }
        if (creuse > 1) return;
        AffineTransform avant = g.getTransform();   // la dernière seconde : la ferraille sort du sol et vole vers lui
        for (int k = 0; k < 6; k++) {
            double q = Monde.borner((1 - creuse) * 1.6 - k * 0.12, 0, 1);
            if (q <= 0) continue;
            double x0 = x + taille * (0.15 + 0.14 * k), y0 = y + taille;
            g.translate(x0 + (x + ANCRES[k][0] - x0) * q, y0 + (y + ANCRES[k][1] - y0) * q - Math.sin(q * Math.PI) * 40);
            g.rotate((1 - q) * (k % 2 == 1 ? 3 : -3));
            image(g, PLAQUES[k], 0, 0, PLAQUES[k].getWidth(), PLAQUES[k].getHeight());
            g.setTransform(avant);
        }
    }
}
