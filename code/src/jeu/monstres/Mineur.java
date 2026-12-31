package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;

/** Il creuse hors d'atteinte, puis ressort dans la moitié droite de l'écran. */
public class Mineur extends Monstre {
    private enum Etat { CREUSE, SORTIE, MARCHE }
    private static final BufferedImage[] SORTIE = Images.serie("monstres/mineur/sortie", 6);
    private static final String[] TERRE = { "#6b4a2e", "#8a6440", "#4a3220" };
    private static final double DUREE_SORTIE = 1.1;
    private Etat etat = Etat.CREUSE;
    private final double xSortie = Monde.largeur * Monde.hasard(0.5, 0.92);
    private double t, motte, pelle, trouX, ageTrou;

    Mineur(Partie p) { super(p, Espece.MINEUR); }

    private void motte(double mx, double my, double force) {
        p.effets.eclat(mx, my, (Math.random() - 0.5) * 90 * force, -(50 + Math.random() * 110) * force, 0.45 + Math.random() * 0.25, TERRE[(int) (Math.random() * 3)]);
    }
    private double sol() { return y + taille - 2; }
    public boolean marche() { return etat == Etat.MARCHE; }

    @Override void maj(double dt) {
        ageTrou += dt;
        if (etat == Etat.CREUSE) {
            if ((motte -= dt) <= 0) { motte = 0.08; motte(cx() + (Math.random() - 0.5) * 16, sol() - 4, 1); }
            if ((pelle -= dt) <= 0) { pelle = 1.6; Son.effet("pelletee"); }
            if (x <= xSortie) {
                etat = Etat.SORTIE;
                trouX = cx();
                ageTrou = 0;
                for (int k = 0; k < 18; k++) motte(cx() + (Math.random() - 0.5) * 24, sol() - 6, 1.4);
                Son.effet("impactTerre");
            }
        } else if (etat == Etat.SORTIE && (t += dt) >= DUREE_SORTIE) etat = Etat.MARCHE;
    }
    @Override public boolean sousTerre() { return etat == Etat.CREUSE; }
    @Override public boolean pasDeCadavre() { return sousTerre(); }
    @Override double vitesseDuMoment() { return etat == Etat.CREUSE ? mode(120, 140) : etat == Etat.SORTIE ? 0 : vitesse; }
    @Override public double rythme() { return marche() ? 1 : 0; }
    @Override public void meurt() { if (sousTerre()) for (int k = 0; k < 14; k++) motte(cx() + (Math.random() - 0.5) * 20, y + taille - 6, 1.2); }
    @Override public int[][] yeux() { int[][] o = { { 28, 8 }, { 29, 9 }, { 28, 9 }, { 28, 9 }, { 29, 9 }, { 31, 9 } }; return marche() ? new int[][] { o[etape % 6] } : new int[0][]; }
    public int[] lampe() { int[][] l = { { 25, 3 }, { 26, 4 }, { 25, 4 }, { 25, 4 }, { 26, 4 }, { 28, 4 } }; return l[etape % 6]; }

    @Override public void dessiner(Graphics2D g) {
        if (etat == Etat.SORTIE) { image(g, eclairee(SORTIE[Math.min(5, (int) (t / DUREE_SORTIE * 6))]), x, y, taille, taille); return; }
        if (etat == Etat.MARCHE) {
            if (ageTrou < 3) {
                alpha(g, Math.min(1, 3 - ageTrou));
                couleur(g, TERRE[0]); ovale(g, trouX, sol(), 18, 5);
                couleur(g, "#1e140c"); ovale(g, trouX, sol(), 12, 3);
                alpha(g, 1);
            }
            super.dessiner(g);
            return;
        }
        double h = p.horloge * 11;   // la terre qui bouge, au ras du sol
        couleur(g, TERRE[2]); g.fill(new Arc2D.Double(cx() - 17, sol() - 7, 34, 14 + Math.sin(h) * 2, 0, 180, Arc2D.CHORD));
        couleur(g, TERRE[0]); g.fill(new Arc2D.Double(cx() - 14, sol() - 5.5, 28, 11 + Math.sin(h) * 2, 0, 180, Arc2D.CHORD));
        for (int k = 0; k < 4; k++) rect(g, cx() - 10 + k * 6.5, sol() - 3 - Math.abs(Math.sin(h * 1.3 + k * 1.7)) * 3, 3, 2, TERRE[1]);
    }
}
