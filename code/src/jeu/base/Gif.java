package jeu.base;

import java.awt.Rectangle;
import java.awt.image.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.IntStream;
import javax.imageio.*;
import javax.imageio.metadata.*;
import javax.imageio.stream.ImageOutputStream;

/** Une petite scène animée. Une seule palette pour toutes les images, et seulement ce qui change de l'une à l'autre : le fichier reste léger. */
public final class Gif {
    private static final int RIEN = 255;            // la case transparente de la palette

    /** images : toutes de la même taille, en 565 ; durees : en centièmes de seconde. */
    public static void ecrire(List<BufferedImage> images, List<Integer> durees, Path fichier) throws IOException {
        int l = images.getFirst().getWidth(), h = images.getFirst().getHeight();
        int[] combien = new int[65536];
        for (BufferedImage i : images) for (short c : pixels(i)) combien[c & 0xffff]++;
        int[] couleurs = IntStream.range(0, 65536).filter(c -> combien[c] > 0).boxed().sorted(Comparator.comparingInt(c -> -combien[c])).limit(RIEN).mapToInt(Integer::intValue).toArray();
        byte[][] rvb = new byte[3][256];
        for (int i = 0; i < couleurs.length; i++) for (int k = 0; k < 3; k++) rvb[k][i] = (byte) canal(couleurs[i], k);
        byte[] proche = new byte[65536];
        IntStream.range(0, 65536).parallel().filter(c -> combien[c] > 0).forEach(c -> proche[c] = (byte) proche(c, couleurs));
        IndexColorModel palette = new IndexColorModel(8, 256, rvb[0], rvb[1], rvb[2], RIEN);
        ImageWriter w = ImageIO.getImageWritersByFormatName("gif").next();
        try (ImageOutputStream flux = ImageIO.createImageOutputStream(fichier.toFile())) {
            if (flux == null) throw new IOException("fichier impossible");
            w.setOutput(flux);
            ImageWriteParam reglage = w.getDefaultWriteParam();
            ImageTypeSpecifier genre = new ImageTypeSpecifier(palette, palette.createCompatibleSampleModel(l, h));
            w.prepareWriteSequence(null);
            byte[] avant = null;
            for (int n = 0; n < images.size(); n++) {
                short[] s = pixels(images.get(n));
                byte[] ici = new byte[s.length];
                for (int i = 0; i < s.length; i++) ici[i] = proche[s[i] & 0xffff];
                Rectangle r = avant == null ? new Rectangle(l, h) : difference(avant, ici, l, h);
                BufferedImage bout = new BufferedImage(r.width, r.height, BufferedImage.TYPE_BYTE_INDEXED, palette);
                byte[] b = ((DataBufferByte) bout.getRaster().getDataBuffer()).getData();
                for (int y = 0; y < r.height; y++) for (int x = 0; x < r.width; x++) {
                    int i = (y + r.y) * l + x + r.x;
                    b[y * r.width + x] = avant != null && avant[i] == ici[i] ? (byte) RIEN : ici[i];
                }
                w.writeToSequence(new IIOImage(bout, null, infos(w, genre, reglage, r, durees.get(n), n == 0)), reglage);
                avant = ici;
            }
            w.endWriteSequence();
        } finally { w.dispose(); }
    }
    private static short[] pixels(BufferedImage i) { return ((DataBufferUShort) i.getRaster().getDataBuffer()).getData(); }
    private static int canal(int c, int k) { return k == 0 ? (c >> 11 & 31) * 255 / 31 : k == 1 ? (c >> 5 & 63) * 255 / 63 : (c & 31) * 255 / 31; }
    private static int proche(int c, int[] couleurs) {
        int mieux = 0, ecart = Integer.MAX_VALUE;
        for (int i = 0; i < couleurs.length; i++) {
            int e = 0;
            for (int k = 0; k < 3; k++) { int d = canal(c, k) - canal(couleurs[i], k); e += d * d * (k == 1 ? 4 : k == 0 ? 3 : 2); }
            if (e < ecart) { ecart = e; mieux = i; }
        }
        return mieux;
    }
    /** Le rectangle où deux images diffèrent (un pixel si elles sont pareilles). */
    private static Rectangle difference(byte[] a, byte[] b, int l, int h) {
        int x0 = l, y0 = h, x1 = -1, y1 = -1;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) { int x = i % l, y = i / l; x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = y; }
        return x1 < 0 ? new Rectangle(1, 1) : new Rectangle(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
    }
    private static IIOMetadata infos(ImageWriter w, ImageTypeSpecifier genre, ImageWriteParam reglage, Rectangle r, int duree, boolean premiere) throws IOException {
        IIOMetadata m = w.getDefaultImageMetadata(genre, reglage);
        String format = m.getNativeMetadataFormatName();
        IIOMetadataNode racine = (IIOMetadataNode) m.getAsTree(format);
        IIOMetadataNode place = noeud(racine, "ImageDescriptor"), temps = noeud(racine, "GraphicControlExtension");
        place.setAttribute("imageLeftPosition", "" + r.x); place.setAttribute("imageTopPosition", "" + r.y);
        temps.setAttribute("disposalMethod", "doNotDispose"); temps.setAttribute("userInputFlag", "FALSE");
        temps.setAttribute("transparentColorFlag", "TRUE"); temps.setAttribute("transparentColorIndex", "" + RIEN);
        temps.setAttribute("delayTime", "" + duree);
        if (premiere) {                               // elle recommence sans fin
            IIOMetadataNode boucle = new IIOMetadataNode("ApplicationExtension");
            boucle.setAttribute("applicationID", "NETSCAPE"); boucle.setAttribute("authenticationCode", "2.0");
            boucle.setUserObject(new byte[] { 1, 0, 0 });
            noeud(racine, "ApplicationExtensions").appendChild(boucle);
        }
        m.setFromTree(format, racine);
        return m;
    }
    private static IIOMetadataNode noeud(IIOMetadataNode racine, String nom) {
        for (var n = racine.getFirstChild(); n != null; n = n.getNextSibling()) if (n.getNodeName().equals(nom)) return (IIOMetadataNode) n;
        IIOMetadataNode n = new IIOMetadataNode(nom);
        racine.appendChild(n);
        return n;
    }

    private Gif() { }
}
