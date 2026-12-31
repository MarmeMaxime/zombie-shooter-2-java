package jeu.base;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** Charge les PNG de ressources/ (une seule fois chacun) et prépare leurs variantes. */
public final class Images {
    public enum Filtre { ECLAT, BLANC, ROUGE, ELECTRO, INVERSE, GRIS }

    private record CleFiltre(BufferedImage image, Filtre filtre) { }
    private record CleTranche(BufferedImage image, int de, int a) { }

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private static final Map<CleFiltre, BufferedImage> FILTREES = new HashMap<>();
    private static final Map<CleTranche, BufferedImage> TRANCHES = new HashMap<>();

    public static BufferedImage une(String chemin) {
        return CACHE.computeIfAbsent(chemin, c -> {
            try (InputStream flux = Images.class.getResourceAsStream("/" + c + ".png")) {
                if (flux == null) throw new IllegalStateException("Image introuvable : " + c);
                BufferedImage lue = ImageIO.read(flux), copie = vide(lue.getWidth(), lue.getHeight());
                Graphics2D g = copie.createGraphics();
                g.drawImage(lue, 0, 0, null);
                g.dispose();
                return copie;
            } catch (IOException e) { throw new IllegalStateException("Image illisible : " + c, e); }
        });
    }

    private static final Map<String, Boolean> EXISTENT = new HashMap<>();
    public static boolean existe(String chemin) { return EXISTENT.computeIfAbsent(chemin, c -> Images.class.getResource("/" + c + ".png") != null); }

    /** Toutes les images numérotées à partir de 1 (aucune, si la première n'existe pas). */
    public static BufferedImage[] toutes(String chemin) {
        int n = 0;
        while (existe(chemin + (n + 1))) n++;
        return serie(chemin, n);
    }
    /** serie("monstres/tank/marche", 12) : marche1 … marche12. */
    public static BufferedImage[] serie(String chemin, int n) {
        BufferedImage[] s = new BufferedImage[n];
        for (int i = 0; i < n; i++) s[i] = une(chemin + (i + 1));
        return s;
    }

    // Au format de l'écran quand il y en a un : la carte graphique peut alors la dessiner elle-même
    public static BufferedImage vide(int l, int h) {
        if (GraphicsEnvironment.isHeadless()) return new BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB);
        return GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
            .getDefaultConfiguration().createCompatibleImage(l, h, Transparency.TRANSLUCENT);
    }

    /** L'image passée par un filtre de couleur, préparée une fois puis gardée. */
    public static BufferedImage filtree(BufferedImage image, Filtre filtre) {
        if (filtre == null) return image;
        return FILTREES.computeIfAbsent(new CleFiltre(image, filtre), c -> {
            BufferedImage r = vide(image.getWidth(), image.getHeight());
            for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
                int p = image.getRGB(x, y), rouge = p >> 16 & 255, vert = p >> 8 & 255, bleu = p & 255;
                int gris = (rouge * 3 + vert * 6 + bleu) / 10;
                int couleur = switch (filtre) {
                    case BLANC -> rgb(rouge * 3, vert * 3, bleu * 3);
                    case ECLAT -> rgb(150 + rouge * 4 / 10, 150 + vert * 4 / 10, 150 + bleu * 4 / 10);
                    case ROUGE -> rgb(90 + gris * 2, gris / 2, gris / 2);
                    case ELECTRO -> rgb(gris, 60 + gris * 2, 110 + gris * 2);
                    case GRIS -> rgb(gris * 6 / 10, gris * 6 / 10, gris * 6 / 10);
                    case INVERSE -> rgb((255 - rouge) * 14 / 10, (255 - vert) * 14 / 10, (255 - bleu) * 14 / 10);
                };
                r.setRGB(x, y, p & 0xff000000 | couleur);
            }
            return r;
        });
    }

    private static int rgb(int r, int v, int b) { return Math.min(255, r) << 16 | Math.min(255, v) << 8 | Math.min(255, b); }

    /** Une bande de l'image, entre deux hauteurs (fractions) : le buste, les jambes. */
    public static BufferedImage tranche(BufferedImage image, double de, double a) {
        int y0 = (int) Math.round(de * image.getHeight()), y1 = (int) Math.round(a * image.getHeight());
        return TRANCHES.computeIfAbsent(new CleTranche(image, y0, y1), c -> {
            BufferedImage r = vide(image.getWidth(), y1 - y0);
            Graphics2D g = r.createGraphics();
            g.drawImage(image, 0, -y0, null);
            g.dispose();
            return r;
        });
    }

    private static final Map<BufferedImage, BufferedImage> OMBRES = new HashMap<>();
    /** La silhouette noire d'une image. */
    public static BufferedImage ombre(BufferedImage img) {
        return OMBRES.computeIfAbsent(img, i -> {
            BufferedImage r = vide(i.getWidth(), i.getHeight());
            for (int x = 0; x < i.getWidth(); x++) for (int y = 0; y < i.getHeight(); y++) r.setRGB(x, y, i.getRGB(x, y) & 0xff000000);
            return r;
        });
    }

    private Images() { }
}
