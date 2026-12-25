package jeu.boutique;

import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.DoubleConsumer;
import jeu.base.Dessin;
import jeu.base.Monde;
import jeu.base.Son;

/** Ce que les deux comptoirs de Monsieur Andrée ont en commun : les petits pixels, les poussières, et lui. */
public abstract class SceneAndree {
    public static final int L = 456, CX = L / 2;
    static final class Poussiere { double x, y, vx, vy, age, vie = 1, poids, voile = 1; int taille = 2; String couleur; boolean note, coeur; }

    Graphics2D g;
    double t;
    final List<Poussiere> poussieres = new ArrayList<>();

    /* ---------- Ce qu'on peut toucher ---------- */
    /** Un objet du décor, à la souris. action reçoit l'endroit du clic, de 0 (à gauche) à 1. nom : vide pour Monsieur Andrée. */
    public record Chose(String nom, int x, int y, int l, int h, DoubleConsumer action) { }
    private final Map<String, Double> touches = new HashMap<>();

    /** Du fond vers l'avant. */
    public List<Chose> choses() { return List.of(); }
    void toucher(Chose c, double ou) { touches.put(c.nom, t); c.action.accept(ou); }
    /** Depuis combien de secondes on y a touché. */
    public double depuis(String nom) { return t - touches.getOrDefault(nom, -999.0); }
    static void bruit(String nom, double ton, double force) { Son.Voix v = Son.effet(nom, ton); if (v != null) v.force(force); }
    void eclats(double x, double y, int n, String... couleurs) {
        for (int k = 0; k < n; k++) { Poussiere p = jeter(x + Monde.hasard(-4, 4), y, couleurs[k % couleurs.length], Monde.hasard(-28, 28), Monde.hasard(-55, -20), Monde.hasard(0.4, 0.8)); p.poids = 150; p.taille = 1 + k % 2; }
    }

    /* ---------- Outils ---------- */
    void r(double x, double y, double l, double h, String c) { Dessin.couleur(g, c); g.fillRect((int) Math.round(x), (int) Math.round(y), (int) Math.round(l), (int) Math.round(h)); }
    void voile(double x, double y, double l, double h, Color c) { g.setColor(c); g.fillRect((int) Math.round(x), (int) Math.round(y), (int) Math.round(l), (int) Math.round(h)); }
    static double entre(double v, double a, double b) { return Monde.borner((v - a) / (b - a), 0, 1); }
    static Color clair(String c, double a) { Color d = Color.decode(c); return new Color(d.getRed(), d.getGreen(), d.getBlue(), (int) (255 * Monde.borner(a, 0, 1))); }
    void halo(double x, double y, double rayon, Color dedans) {
        Color bord = new Color(dedans.getRed(), dedans.getGreen(), dedans.getBlue(), 0);
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) rayon, new float[] { 0, 1 }, new Color[] { dedans, bord }));
        g.fillRect((int) (x - rayon), (int) (y - rayon), (int) (2 * rayon), (int) (2 * rayon));
    }
    Poussiere jeter(double x, double y, String c, double vx, double vy, double vie) {
        Poussiere p = new Poussiere();
        p.x = x; p.y = y; p.couleur = c; p.vx = vx; p.vy = vy; p.vie = vie;
        if (poussieres.size() < 260) poussieres.add(p);
        return p;
    }
    void vieillir(double dt) {
        for (Poussiere p : poussieres) { p.age += dt; p.vy += p.poids * dt; p.x += p.vx * dt; p.y += p.vy * dt; }
        poussieres.removeIf(p -> p.age >= p.vie);
    }
    void dessinerPoussieres() {
        for (Poussiere p : poussieres) {
            Color c = clair(p.couleur, p.voile * (1 - p.age / p.vie));
            if (p.coeur) { voile(p.x, p.y, 2, 2, c); voile(p.x + 3, p.y, 2, 2, c); voile(p.x, p.y + 2, 5, 1, c); voile(p.x + 1, p.y + 3, 3, 1, c); voile(p.x + 2, p.y + 4, 1, 1, c); }
            else voile(p.x, p.y, p.taille, p.taille, c);
        }
    }

    /* ---------- Monsieur Andrée : soixante-dix ans, une moustache cirée et un monocle ---------- */
    private static final Map<Character, String> PEAU = Map.ofEntries(Map.entry('k', "#1c1210"), Map.entry('h', "#dedad2"), Map.entry('H', "#a8a29c"), Map.entry('w', "#faf7f0"), Map.entry('l', "#f0c8a4"),
        Map.entry('s', "#dca47e"), Map.entry('S', "#ac7454"), Map.entry('e', "#fdfdfd"), Map.entry('m', "#e8bc58"), Map.entry('v', "#d4ecf0"), Map.entry('g', "#c8963c"));
    static final String[] TETE = {
        "......kkkkkkkk......", "....kkhhhhhhhhkk....", "...khhhwhhhhhhhHk...", "..khhwhhhhhhhhhhHk..", "..khhhHhhhhhhHhhHk..", "..khhHllllllllsHHk..", "..khHlllllllllssHk..",
        "..kHllllllllllssHk..", "..kHlwwwllwwwwlsHk..", "..kslllllmmmmmlsSk..", ".kslleklmvvekvmssSsk", ".kSlleklmvvekvmsSsk.", "..kslllSlmmmmmgsSk..", "..kslllSssSllllgSk..",
        "..kswwwwSSwwwwlgSk..", ".wwwwwwwwwwwwwwsgk..", "wwHwwwHkkkHwwwHwwk..", "w.kHssllllllsHsSk...", "...ksswwwwwsssSk....", "....ksswwwwssSk.....", ".....kksHHsskk......" };
    private static final int[] EPAULES = { 7, 10, 13, 15, 16, 17, 17 };

    // x : le milieu du buste ; y : le haut de la tête ; coudeG, coudeD : la ligne du buste où le bras se plie
    void andree(int x, int y, int hauteur, boolean cligne, boolean bouche, int regard, boolean surpris, int coudeG, int coudeD) {
        int b = y + TETE.length - 1;
        for (int j = 0; j < hauteur; j++) {
            int l0 = EPAULES[Math.min(j, 6)], l = j > coudeG ? 11 : l0, d = j > coudeD ? 11 : l0;
            r(x - l - 1, b + j, l + d + 2, 1, "#1c1210");
            r(x - l, b + j, l + d, 1, "#ece6da"); r(x + d - 5, b + j, 5, 1, "#c0b8ac");   // la chemise et ses plis
            if (j > 5) { if (l > 11) r(x - 12, b + j, 1, 1, "#8c857c"); if (d > 11) r(x + 11, b + j, 1, 1, "#8c857c"); }
            int v = Math.max(0, 7 - (j >> 1)), large = Math.min(l0 - 1, 10);               // le gilet rayé, ouvert en V
            if (j > 0) for (int i = -large; i < large; i++) if (Math.abs(i + 0.5) > v) r(x + i, b + j, 1, 1, (i + 20) % 4 == 0 ? "#54506a" : i > 5 ? "#23212e" : "#332f42");
            if (j > 0 && v > 0) { r(x - v - 1, b + j, 1, 1, "#6c6888"); r(x + v, b + j, 1, 1, "#6c6888"); }
        }
        for (int j = 16; j < hauteur; j += 4) r(x, b + j, 1, 1, "#f0cc78");
        for (int i = 0; i < 8; i++) r(x + 1 + i, b + 20 + Math.round(Math.sin(i / 7.0 * Math.PI) * 2), 1, 1, "#e8bc58");   // la chaîne de montre
        for (int s : coudeD < 15 ? new int[] { -17 } : new int[] { -17, 12 }) { r(x + s, b + 13, 5, 2, "#8a2434"); r(x + s, b + 13, 5, 1, "#b84050"); }
        // Le nœud papillon
        r(x - 6, b + 1, 12, 5, "#1c1210"); r(x - 5, b + 2, 4, 3, "#a82c40"); r(x + 1, b + 2, 4, 3, "#8a2434"); r(x - 1, b + 2, 2, 3, "#d8586a"); r(x - 5, b + 2, 4, 1, "#d04c5e");
        for (int j = 0; j < TETE.length; j++) for (int i = 0; i < 20; i++) { String c = PEAU.get(TETE[j].charAt(i)); if (c != null) r(x - 10 + i, y + j, 1, 1, c); }
        // Les yeux suivent le moulin, et clignent
        r(x - 6, y + 10, 3, 2, cligne ? "#f0c8a4" : "#fdfdfd"); r(x - 1, y + 10, 5, 2, cligne ? "#dca47e" : "#d4ecf0");
        if (cligne) { r(x - 6, y + 11, 3, 1, "#ac7454"); r(x, y + 11, 3, 1, "#ac7454"); }
        else { r(x - 5 + regard, y + 10, 2, 2, "#1c1210"); r(x + 1 + regard, y + 10, 2, 2, "#1c1210"); r(x + 3, y + 10, 1, 1, "#fdfdfd"); }
        if (surpris) { r(x - 5, y + 8, 3, 1, "#f0c8a4"); r(x, y + 8, 4, 1, "#f0c8a4"); r(x - 5, y + 7, 3, 1, "#faf7f0"); r(x, y + 7, 4, 1, "#faf7f0"); }
        if (bouche) { r(x - 3, y + 17, 3, 1, "#5a1c1c"); r(x - 4, y + 16, 5, 1, "#1c1210"); }
    }
    void main(double x, double y) { r(x - 1, y - 1, 7, 6, "#1c1210"); r(x, y, 5, 4, "#f0c8a4"); r(x, y + 3, 5, 1, "#dca47e"); }
    void avantBras(double x0, double y0, double x1, double y1) {
        String[] c = { "#1c1210", "#b4aca0", "#ece6da" };
        int[][] f = { { -1, 6, 8 }, { 0, 4, 6 }, { 0, 4, 4 } };
        for (int q = 0; q < 3; q++) for (int k = 0; k <= 16; k++) r(x0 + (x1 - x0) * k / 16 + f[q][0], y0 + (y1 - y0) * k / 16 + f[q][0], f[q][1], f[q][2], c[q]);
        r(x1, y1, 4, 6, "#faf7f0"); r(x1 + 1, y1 + 2, 1, 1, "#e8bc58");   // la manchette et son bouton doré
    }
}
