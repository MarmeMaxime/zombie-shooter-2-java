package jeu.base;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** Les photos du dossier, lues à part pendant que le jeu continue : on redemande l'image à chaque fois, elle finit par arriver. */
public final class Album {
    /** Ce qu'on rend pour un fichier effacé ou abîmé. */
    public static final BufferedImage ILLISIBLE = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    private static final int GARDEES = 36, EN_MEME_TEMPS = 2;
    private static volatile List<Path> photos;          // null : on regarde encore dans le dossier
    private static final Set<String> EN_COURS = ConcurrentHashMap.newKeySet();
    private static final Map<String, BufferedImage> PRETES = Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> e) { return size() > GARDEES; }
    });

    /** Regarde de nouveau dans le dossier. */
    public static void ouvrir() {
        photos = null;
        Thread.ofVirtual().start(() -> {
            try (Stream<Path> l = Files.list(Photos.dossier())) {
                photos = l.filter(p -> p.getFileName().toString().toLowerCase().matches(".*\\.(png|jpe?g)")).sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed()).toList();
            } catch (IOException | RuntimeException e) { photos = List.of(); }     // pas encore de dossier : pas de photo
            PRETES.values().removeIf(i -> i == ILLISIBLE);
        });
    }
    /** Les photos, la plus récente d'abord ; null tant qu'on cherche. */
    public static List<Path> photos() { return photos; }

    /** Cette photo, réduite à peu près à cette largeur ; null si elle n'est pas encore lue. */
    public static BufferedImage image(String nom, int largeur) {
        String cle = largeur + " " + nom;
        BufferedImage i = PRETES.get(cle);
        if (i != null || EN_COURS.size() >= EN_MEME_TEMPS || !EN_COURS.add(cle)) return i;
        Thread.ofVirtual().start(() -> {
            BufferedImage lue = ILLISIBLE;
            try { lue = lire(Photos.dossier().resolve(nom), largeur); }
            catch (IOException | RuntimeException | OutOfMemoryError e) { /* effacée, abîmée, ou bien trop grande */ }
            PRETES.put(cle, lue);
            EN_COURS.remove(cle);
        });
        return null;
    }
    private static BufferedImage lire(Path f, int largeur) throws IOException {
        try (ImageInputStream flux = ImageIO.createImageInputStream(f.toFile())) {
            Iterator<ImageReader> l = flux == null ? Collections.emptyIterator() : ImageIO.getImageReaders(flux);
            if (!l.hasNext()) throw new IOException("ce n'est pas une image");
            ImageReader r = l.next();
            try {
                r.setInput(flux, true, true);
                var reglage = r.getDefaultReadParam();
                int pas = Math.max(1, r.getWidth(0) / largeur);
                reglage.setSourceSubsampling(pas, pas, 0, 0);
                BufferedImage lue = r.read(0, reglage), copie = Images.vide(lue.getWidth(), lue.getHeight());
                Graphics2D g = copie.createGraphics();
                g.drawImage(lue, 0, 0, null);
                g.dispose();
                return copie;
            } finally { r.dispose(); }
        }
    }

    private Album() { }
}
