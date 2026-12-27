package jeu.base;

/** Un rectangle, pour les collisions. */
public record Boite(double x, double y, double l, double h) {
    public static final Boite HORS_ATTEINTE = new Boite(-1e6, -1e6, 0, 0);

    public boolean contient(double px, double py) { return px >= x && px < x + l && py >= y && py < y + h; }
    public boolean touche(Boite b) { return x < b.x + b.l && x + l > b.x && y < b.y + b.h && y + h > b.y; }

    /** Les sprites ont des bords transparents : la hitbox est un peu plus petite que l'image. */
    public static Boite sprite(double x, double y, double taille) {
        double r = 12 * Math.min(1, taille / 64);
        return new Boite(x + r, y + r, taille - 2 * r, taille - 2 * r);
    }
}
