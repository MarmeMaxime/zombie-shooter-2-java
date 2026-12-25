package jeu.partie;

import java.awt.Color;
import java.awt.image.*;
import java.util.stream.IntStream;
import jeu.base.Confort;
import jeu.modes.Bizarrerie;
import jeu.progression.Sauvegarde;

/** Le disco et l'ivresse (le café bizarre, ou la console), à trois niveaux chacun. Tout glisse doucement, rien ne clignote.
 *  Le disco colore l'image ; l'ivresse la fait pencher et onduler. Les monstres, eux, ne bougent pas : seule l'image ment. */
public final class Vertige {
    public static final int MAX = 3;
    public static int disco, ivresse;                    // les niveaux de la console ; sous café, c'est toujours le plus fort

    // La couleur de la salle, les faisceaux et leur force, les taches de la boule, la force des couleurs
    private record Disco(double teinte, int faisceaux, double eclat, int taches, double sature) { }
    private static final Disco[] DISCO = { null, new Disco(0.45, 6, 0.45, 0, 0), new Disco(0.6, 9, 0.55, 40, 0.3), new Disco(0.75, 12, 0.65, 90, 0.7) };
    // L'angle (degrés), la hauteur des vagues (unités du monde), leur largeur, combien il y en a, et la vitesse de réaction du perso
    private record Ivresse(double angle, double vague, double cote, double serre, double reflexe) { }
    private static final Ivresse[] IVRESSE = { null, new Ivresse(3, 8, 5, 7, 9), new Ivresse(6, 18, 11, 7, 5), new Ivresse(6, 37, 24, 11, 7) };

    public static boolean sousCafe() { return Boolean.parseBoolean(Sauvegarde.lire("sousCafe", "false")); }
    public static int disco(Partie p) { return p.cafe ? MAX : Math.max(disco, !p.a(Bizarrerie.DISCO) ? 0 : Confort.reduit ? 1 : 2); }
    public static int ivresse(Partie p) { return p.cafe ? MAX : ivresse; }

    /** Où va vraiment le perso (de -1 à 1) quand on lui demande d'aller vers « voulue » : ivre, il glisse. */
    public static double direction(double elan, double voulue, double dt, int niveau) {
        if (niveau == 0) return voulue;
        elan += (voulue - elan) * Math.min(1, dt * IVRESSE[niveau].reflexe);
        return voulue == 0 && Math.abs(elan) < 0.02 ? 0 : elan;
    }

    /** La savonnette : il met du temps à partir, et bien plus à s'arrêter. */
    public static double glisser(double elan, double voulue, double dt) {
        elan += (voulue - elan) * Math.min(1, dt * (voulue == 0 ? 1.4 : 4));
        return voulue == 0 && Math.abs(elan) < 0.05 ? 0 : elan;
    }

    private BufferedImage image, resultat;
    /** L'image où dessiner la partie avant de la faire tanguer. */
    public BufferedImage toile(int l, int h) {
        if (image == null || image.getWidth() != l || image.getHeight() != h) { image = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB); resultat = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB); }
        return image;
    }
    /** Applique les effets à la toile ; echelle : pixels par unité du monde. */
    public BufferedImage appliquer(double echelle, int nDisco, int nIvresse) {
        int l = image.getWidth(), h = image.getHeight();
        int[] source = ((DataBufferInt) image.getRaster().getDataBuffer()).getData(), but = ((DataBufferInt) resultat.getRaster().getDataBuffer()).getData();
        double t = System.nanoTime() / 1e9 % 100000;
        if (nDisco > 0) eclairer(source, l, h, echelle, t, DISCO[nDisco]);
        if (nIvresse == 0) return image;
        onduler(source, but, l, h, echelle, t, IVRESSE[nIvresse]);
        return resultat;
    }

    /* ---------- Le disco ---------- */
    private static float[] couleur(double degres, double clarte) {
        float[] c = Color.getHSBColor((float) (degres / 360 % 1), 1, 1).getRGBColorComponents(null);
        for (int k = 0; k < 3; k++) c[k] = (float) (clarte > 0.5 ? c[k] * (2 - 2 * clarte) + 2 * clarte - 1 : c[k] * 2 * clarte);
        return c;
    }
    private static void eclairer(int[] px, int l, int h, double e, double t, Disco n) {
        float[] a = couleur(t * 40, 0.5), b = couleur(t * 40 + 150, 0.5);
        float[][] faisceaux = new float[n.faisceaux][], taches = new float[n.taches][];
        for (int k = 0; k < n.faisceaux; k++) faisceaux[k] = couleur(t * 60 + k * 60, 0.55);
        for (int k = 0; k < n.taches; k++) taches[k] = couleur(k * 47, 0.65);
        double lm = l / e, hm = h / e;
        IntStream.range(0, h).parallel().forEach(y -> {
            // Les lumières de cette ligne : ce qu'elles laissent d'ombre, couleur par couleur
            float[][] ombre = new float[3][l];
            for (float[] o : ombre) java.util.Arrays.fill(o, 1);
            double ym = y / e, part = (ym + 10) / (hm + 10), eclat = n.eclat * (1 - 0.8 * ym / hm);
            for (int k = 0; k < n.faisceaux; k++) {
                double x0 = lm * (k + 0.5) / n.faisceaux, milieu = x0 + Math.tan(Math.sin(t * 0.9 + k * 1.3) * 0.7) * hm * part;
                eclairer(ombre, (milieu - 45 * part) * e, (milieu + 45 * part) * e, l, faisceaux[k], eclat);
            }
            for (int k = 0; k < n.taches; k++) {   // elles tournent autour du milieu, plus larges loin de la boule
                double angle = k * 2.4 + t * 0.25, loin = Math.sqrt((k + 1.0) / n.taches), r = 3 + 6 * loin, dy = ym - (hm / 2 + Math.sin(angle) * loin * hm * 0.7);
                if (Math.abs(dy) > r * 1.4) continue;
                double c = Math.cos(angle), s = Math.sin(angle), p = 1 / (1.96 * r * r), q = 1 / (r * r), qa = c * c * p + s * s * q, qb = 2 * dy * c * s * (p - q), delta = qb * qb - 4 * qa * (dy * dy * (s * s * p + c * c * q) - 1);
                if (delta <= 0) continue;
                double cx = lm / 2 + c * loin * lm * 0.6 - qb / (2 * qa), demi = Math.sqrt(delta) / (2 * qa);
                eclairer(ombre, (cx - demi) * e, (cx + demi) * e, l, taches[k], 0.5);
            }
            float teinte = (float) n.teinte, sature = (float) n.sature, pente = 1f / (l * (float) l + h * (float) h);
            float[] v = new float[3];
            for (int x = 0, i = y * l; x < l; x++, i++) {
                int p = px[i];
                float d = (x * (float) l + y * (float) h) * pente;
                for (int k = 0; k < 3; k++) {
                    float f = (p >> 16 - 8 * k & 255) / 255f, c = a[k] + (b[k] - a[k]) * d;
                    f += ((f <= 0.5f ? 2 * f * c : 1 - 2 * (1 - f) * (1 - c)) - f) * teinte;   // la salle (« overlay »)
                    v[k] = 1 - (1 - f) * ombre[k][x];                                          // les lumières (« screen »)
                }
                if (sature > 0) vif(v, sature);
                px[i] = (int) (v[0] * 255) << 16 | (int) (v[1] * 255) << 8 | (int) (v[2] * 255);
            }
        });
    }
    private static void eclairer(float[][] ombre, double de, double a, int l, float[] couleur, double force) {
        int x0 = (int) Math.max(0, Math.floor(de)), x1 = (int) Math.min(l - 1, Math.floor(a));
        for (int k = 0; k < 3; k++) {
            float f = (float) force * couleur[k];
            float[] o = ombre[k];
            for (int x = x0; x <= x1; x++) o[x] *= 1 - f * (float) Math.min(1, Math.min(x + 1 - de, a - x));   // (bords adoucis)
        }
    }
    /** Toutes les couleurs deviennent vives, sans changer leur clarté (« saturation »). */
    private static void vif(float[] v, float force) {
        float min = Math.min(v[0], Math.min(v[1], v[2])), max = Math.max(v[0], Math.max(v[1], v[2]));
        if (max - min < 0.004f) return;
        float lum = 0.3f * v[0] + 0.59f * v[1] + 0.11f * v[2], r = (v[0] - min) / (max - min), g = (v[1] - min) / (max - min), b = (v[2] - min) / (max - min);
        float lc = 0.3f * r + 0.59f * g + 0.11f * b, bas = lum - lc, haut = bas + 1, k = 1;
        if (bas < 0) k = lum / (lum - bas);
        if (haut > 1) k = Math.min(k, (1 - lum) / (haut - lum));
        v[0] += (lum + (r - lc) * k - v[0]) * force;
        v[1] += (lum + (g - lc) * k - v[1]) * force;
        v[2] += (lum + (b - lc) * k - v[2]) * force;
        for (int c = 0; c < 3; c++) v[c] = Math.max(0, Math.min(1, v[c]));
    }

    /* ---------- L'ivresse ---------- */
    // Trois vagues qui avancent chacune à sa vitesse, dont une en sens inverse : la forme ne se répète pas
    private static double onde(double x, double t) {
        return (Math.sin(x - t * 0.8) + Math.sin(x * 0.55 + t * 0.47 + 2) + 0.6 * Math.sin(x * 1.63 - t * 1.23 + 4)) * (0.75 + 0.25 * Math.sin(x * 0.31 - t * 0.29)) / 1.7;
    }
    private static void onduler(int[] src, int[] but, int l, int h, double e, double t, Ivresse n) {
        float[] dy = new float[l], dx = new float[h];
        for (int x = 0; x < l; x++) dy[x] = (float) (n.vague * e * onde((double) x / l * n.serre, t));
        for (int y = 0; y < h; y++) dx[y] = (float) (n.cote * e * onde((double) y / h * n.serre * 0.7, t * 0.9 + 50));
        double angle = Math.toRadians(n.angle) * (Math.sin(t * 0.7) + Math.sin(t * 1.13 + 2)) / 2;
        float c = (float) Math.cos(angle), s = (float) Math.sin(angle), ox = l * 0.3f, oy = h / 2f;   // on tourne près du perso : il ne sort pas de l'écran
        IntStream.range(0, h).parallel().forEach(y -> {
            for (int x = 0, i = y * l; x < l; x++, i++) {
                float a = x - ox, b = y - oy, u = ox + c * a + s * b, v = oy - s * a + c * b;
                if (u < 0 || v < 0 || u >= l || v >= h) { but[i] = src[i]; continue; }                // les coins : l'image droite
                u = Math.max(0, Math.min(l - 1.01f, u - dx[(int) v]));
                v = Math.max(0, Math.min(h - 1.01f, v - dy[(int) u]));
                int iu = (int) u, iv = (int) v, fu = (int) ((u - iu) * 16), fv = (int) ((v - iv) * 16), k = iv * l + iu;
                int p = src[k], q = src[k + 1], r = src[k + l], w = src[k + l + 1], pp = (16 - fu) * (16 - fv), qq = fu * (16 - fv), rr = (16 - fu) * fv, ww = fu * fv;
                but[i] = melange(p, q, r, w, pp, qq, rr, ww);
            }
        });
    }
    private static int melange(int p, int q, int r, int w, int pp, int qq, int rr, int ww) {
        int rouge = (p >> 16 & 255) * pp + (q >> 16 & 255) * qq + (r >> 16 & 255) * rr + (w >> 16 & 255) * ww;
        int vert = (p >> 8 & 255) * pp + (q >> 8 & 255) * qq + (r >> 8 & 255) * rr + (w >> 8 & 255) * ww;
        int bleu = (p & 255) * pp + (q & 255) * qq + (r & 255) * rr + (w & 255) * ww;
        return rouge >> 8 << 16 | vert >> 8 << 8 | bleu >> 8;
    }
}
