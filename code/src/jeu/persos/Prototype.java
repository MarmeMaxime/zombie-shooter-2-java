package jeu.persos;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;
import jeu.base.Images;

/** La tenue unique du Soldat : la visière balaie, et de l'énergie court le long des coutures ; pendant la rafale, toute l'armure entre en surcharge. */
public final class Prototype {
    private static final int TOUR = 24, VISIERE = 0x3CF0FF;                              // une vague d'énergie tous les 24 pixels
    private static final Set<Integer> COUTURES = Set.of(0x6A7684, 0xA8B4C2);             // les ombres et les bords de l'armure
    private static final Map<String, BufferedImage> CHARGEES = new HashMap<>();
    private static final Map<BufferedImage, List<int[]>> VISIERES = new HashMap<>();

    static boolean porte(Joueur j) { return j.tenue != null && j.tenue.id().equals("soldat_prototype"); }

    /** phase : les tours déjà faits par l'énergie. force : 0 au calme, 1 en pleine rafale. */
    public static BufferedImage charger(BufferedImage img, double phase, double force) {
        int pas = Math.floorMod((int) Math.floor(phase * TOUR), TOUR);
        boolean forte = force > 0.5;
        return CHARGEES.computeIfAbsent(System.identityHashCode(img) + "+" + pas + forte, c -> {
            BufferedImage r = Images.vide(img.getWidth(), img.getHeight());
            for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
                int p = img.getRGB(x, y);
                if (forte) {
                    if (p >>> 24 > 100 && !(y < 12 && (p & 0xffffff) == VISIERE)) {
                        double q = Math.floorMod(pas * 2 - (int) (Math.hypot(x - 16, y - 18) * 1.2), TOUR);
                        p = p & 0xff000000 | surcharger(p & 0xffffff, q < 3 ? 1 : q < 10 ? 1 - (q - 3) / 7 : 0);
                    }
                } else if (y > 11 && p >>> 24 > 200 && COUTURES.contains(p & 0xffffff)) {
                    double loin = Math.hypot(x - 16, y - 18);           // elle part de la poitrine
                    double q = Math.floorMod(pas - (int) loin, TOUR);                       // 0 : la tête de la vague, puis sa traînée
                    double eclat = q < 2 ? 1 : q < 8 ? 0.75 * (1 - (q - 2) / 6) : 0;
                    p = p & 0xff000000 | meler(p, q < 1 ? 0xE8FFFF : 0x2ED8FF, eclat);
                }
                r.setRGB(x, y, p);
            }
            return r;
        });
    }
    static int meler(int a, int b, double t) {
        int r = 0;
        for (int d = 16; d >= 0; d -= 8) r |= (int) Math.round((a >> d & 255) * (1 - t) + (b >> d & 255) * t) << d;
        return r;
    }

    /** Un pixel en surcharge : l'armure devient de la lumière, le contour bleuit, la flamme du canon aussi. vague : de 0 à 1. */
    private static int surcharger(int p, double vague) {
        int r = p >> 16 & 255, v = p >> 8 & 255, b = p & 255, clair = Math.max(r, Math.max(v, b));
        if (r > 200 && v > 90 && b < 170) return v > 190 ? 0xE8FFFF : 0x2ED8FF;                 // la flamme
        if (clair < 40) return meler(0x06335C, 0x18B4FF, vague * 0.8);                          // le contour
        if (clair > 95 && clair - Math.min(r, Math.min(v, b)) < 60) return meler(meler(p, 0x35D6FF, 0.6), 0xFFFFFF, vague * 0.85);   // l'armure
        return meler(meler(p, 0x1478D8, 0.5), 0x7CEBFF, vague * 0.6);
    }
    /** Pendant la rafale : une aura qui bat, et une onde qui part quand elle se déclenche. age : depuis combien de temps. */
    static void aura(Graphics2D g, double cx, double cy, double age, double t) {
        double bat = 1 + 0.08 * Math.sin(t * 16);
        for (int k = 0; k < 4; k++) { alpha(g, 0.16); couleur(g, k < 2 ? "#1e8cff" : "#5ae6ff"); ovale(g, cx, cy, (54 - k * 9) * bat, (60 - k * 9) * bat); }
        double q = age / 0.4;
        if (q < 1) { alpha(g, 1 - q); couleur(g, "#d8fbff"); contour(g, cx, cy, 30 + 90 * q, 30 + 70 * q, 7 * (1 - q) + 1); }
        alpha(g, 1);
    }
    /** … et des arcs électriques qui sautent autour de lui. */
    static void arcs(Graphics2D g, double x, double y, double taille, double t) {
        long n = (long) (t * 14);
        double s = taille / 64;
        for (int k = 0; k < 4; k++) {
            Random h = new Random(n * 31 + k * 977);
            double a = h.nextDouble() * 2 * Math.PI, px = x + (17 + Math.cos(a) * 15) * s, py = y + (32 + Math.sin(a) * 26) * s;
            double[] points = new double[10];
            for (int i = 0; i < 5; i++) {
                points[i * 2] = px; points[i * 2 + 1] = py;
                a += (h.nextDouble() - 0.5) * 2;
                px += Math.cos(a) * 6 * s; py += Math.sin(a) * 6 * s;
            }
            alpha(g, 0.6); couleur(g, "#1ea0ff"); trait(g, 3 * s); ligne(g, points);
            alpha(g, 1); couleur(g, "#f0ffff"); trait(g, 1.2 * s); ligne(g, points);
        }
    }

    /** Un trait de lumière va et vient dans la visière. */
    public static void visiere(Graphics2D g, BufferedImage img, double x, double y, double taille, double t, double force) {
        List<int[]> v = VISIERES.computeIfAbsent(img, c -> {
            List<int[]> l = new ArrayList<>();
            for (int b = 0; b < (img.getHeight() == 80 ? 21 : 12); b++) for (int a = 0; a < img.getWidth(); a++)   // (la toile du boxeur a 8 lignes de plus au-dessus, et il se baisse)
                if ((img.getRGB(a, b) & 0xffffff) == VISIERE && img.getRGB(a, b) >>> 24 > 200) l.add(new int[] { a, b });
            return l;
        });
        if (v.isEmpty()) return;
        int de = v.stream().mapToInt(q -> q[0]).min().getAsInt(), a = v.stream().mapToInt(q -> q[0]).max().getAsInt();
        double s = taille / img.getWidth(), q = t * (force > 0.5 ? 1.6 : 0.55) % 2, tete = de + (a - de) * (q < 1 ? q : 2 - q);
        for (int[] p : v) {
            double pres = 1 - Math.abs(p[0] - tete) / 2.6;
            if (pres <= 0) continue;
            alpha(g, pres);
            rect(g, x + p[0] * s, y + p[1] * s, s, s, "#ffffff");
        }
        alpha(g, 1);
    }

    private Prototype() { }
}
