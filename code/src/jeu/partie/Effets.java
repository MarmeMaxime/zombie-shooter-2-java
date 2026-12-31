package jeu.partie;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.monstres.Infirmier;
import jeu.monstres.Monstre;

/** Les petits effets visuels qui ne changent rien au jeu : étincelles, soins, notes de musique… */
public final class Effets {
    private enum Sorte { ECLAT, BOUCLIER, PAILLETTES, ECLABOUSSURE, ONDE_SOIN, CROIX, JAMBES, NOTE, PIECE }

    private static final class Effet {
        Sorte sorte; double x, y, vx, vy, age, duree, rotation, taille; String couleur; BufferedImage image;
    }
    private final List<Effet> liste = new ArrayList<>();

    private Effet ajouter(Sorte s, double x, double y, double vx, double vy, double duree) {
        Effet e = new Effet();
        e.sorte = s; e.x = x; e.y = y; e.vx = vx; e.vy = vy; e.duree = duree;
        liste.add(e);
        return e;
    }
    public void eclat(double x, double y, double vx, double vy, double duree, String couleur) { ajouter(Sorte.ECLAT, x, y, vx, vy, duree).couleur = couleur; }
    public void bouclier(double x, double y) { ajouter(Sorte.BOUCLIER, x, y, -20, -90, 0.9); }
    public void paillettes(double x, double y) { ajouter(Sorte.PAILLETTES, x, y, 0, 0, 0.35); }
    public void eclaboussure(double x, double y) { ajouter(Sorte.ECLABOUSSURE, x, y, 0, 0, 0.6); }
    public void soin(double x, double y, boolean onde) { ajouter(onde ? Sorte.ONDE_SOIN : Sorte.CROIX, x, y, 0, 0, 0.8); }
    public void note(double x, double y) { ajouter(Sorte.NOTE, x, y, -10 - Math.random() * 30, -35 - Math.random() * 25, 1.1).taille = Math.random(); }
    public void jambes(Monstre z) { Effet e = ajouter(Sorte.JAMBES, z.x, z.y, 0, 0, 1.2); e.taille = z.taille; e.image = z.imageDuMoment(); }
    public void piece(BufferedImage image, double x, double y) { ajouter(Sorte.PIECE, x, y, 40 + Math.random() * 80, -120 - Math.random() * 80, 1).image = image; }

    public void piece(BufferedImage image, double x, double y, double vx, double vy) { Effet e = ajouter(Sorte.PIECE, x, y, vx, vy, 1); e.image = image; }

    void vider() { liste.clear(); }
    void decaler(double dx) { for (Effet e : liste) e.x -= dx; }
    void maj(double dt) {
        for (Effet e : liste) {
            e.age += dt;
            e.x += e.vx * dt;
            e.y += e.vy * dt;
            if (e.sorte == Sorte.ECLAT || e.sorte == Sorte.BOUCLIER) e.vy += 400 * dt;
            if (e.sorte == Sorte.BOUCLIER) e.rotation -= dt * 5;
            if (e.sorte == Sorte.PIECE) { e.vy += 420 * dt; e.rotation += dt * 6; }
        }
        liste.removeIf(e -> e.age >= e.duree);
    }

    void dessiner(Graphics2D g) {
        AffineTransform avant = g.getTransform();
        for (Effet e : liste) {
            double q = e.age / e.duree;
            alpha(g, 1 - q);
            switch (e.sorte) {
                case ECLAT -> rect(g, e.x, e.y, 2, 2, e.couleur);
                case BOUCLIER -> {
                    g.translate(e.x, e.y); g.rotate(e.rotation);
                    rect(g, -4, -20, 8, 40, "#8396a6"); rect(g, -3, -19, 4, 38, "#bccbd6");
                    g.setTransform(avant);
                }
                case PAILLETTES -> {
                    couleur(g, "#ff9ad5");
                    double r = 6 + e.age * 80;
                    for (int k = 0; k < 6; k++) etoile(g, e.x + Math.cos(k * Math.PI / 3) * r, e.y + Math.sin(k * Math.PI / 3) * r, 4);
                }
                case ECLABOUSSURE -> {
                    alpha(g, 0.8 * (1 - q));
                    couleur(g, "#c8d24a");
                    double r = 6 + 34 * q, t = 4 * (1 - q) + 1.5;
                    for (int k = 0; k < 8; k++) ovale(g, e.x + Math.cos(k * Math.PI / 4 + 0.3) * r, e.y + Math.sin(k * Math.PI / 4 + 0.3) * r * 0.5, t, t);
                }
                case ONDE_SOIN -> { couleur(g, "#7aff9a"); contour(g, e.x, e.y, Infirmier.RAYON * Monde.echelleX * q, Infirmier.RAYON * q, 3); }
                case CROIX -> { double y = e.y - 6 - 18 * q; rect(g, e.x - 1.5, y - 5, 3, 10, "#7aff9a"); rect(g, e.x - 5, y - 1.5, 10, 3); }
                case JAMBES -> {   // elles tiennent un instant, puis basculent en arrière
                    alpha(g, e.age < 0.8 ? 1 : 1 - (e.age - 0.8) / 0.4);
                    g.translate(e.x + e.taille / 2, e.y + e.taille);
                    g.rotate(Monde.borner((e.age - 0.15) / 0.35, 0, 1) * 1.35);
                    image(g, Images.tranche(e.image, 0.6, 1), -e.taille / 2, -e.taille * 0.4, e.taille, e.taille * 0.4);
                    g.setTransform(avant);
                }
                case NOTE -> {
                    double x = Math.round(e.x + Math.sin(e.age * 9) * 3), y = Math.round(e.y);
                    rect(g, x - 1, y - 1, 6, 5, "#1a0a14"); rect(g, x + 3, y - 10, 3, 10);
                    rect(g, x, y, 4, 3, "#ff9ad5"); rect(g, x + 4, y - 9, 1, 9);
                    if (e.taille < 0.5) { rect(g, x + 5, y - 9, 3, 1); rect(g, x + 7, y - 8, 1, 3); }
                }
                case PIECE -> {
                    alpha(g, e.age < 0.7 ? 1 : 1 - (e.age - 0.7) / 0.3);
                    double l = e.image.getWidth(), h = e.image.getHeight();
                    g.translate(e.x + l / 2, e.y + h / 2); g.rotate(e.rotation);
                    image(g, e.image, -l / 2, -h / 2, l, h);
                    g.setTransform(avant);
                }
            }
        }
        alpha(g, 1);
    }
}
