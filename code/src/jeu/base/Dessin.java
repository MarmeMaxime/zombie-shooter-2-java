package jeu.base;

import java.awt.*;
import java.awt.font.TextAttribute;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** Les petits outils de dessin partagés par tout le jeu (coordonnées à virgule). */
public final class Dessin {
    private static final Map<String, Color> COULEURS = new HashMap<>();
    private static final Map<String, Font> POLICES = new HashMap<>();
    private static final Map<String, BufferedImage> LUEURS = new HashMap<>();

    public static void couleur(Graphics2D g, String hexa) { g.setColor(COULEURS.computeIfAbsent(hexa, Color::decode)); }
    public static void alpha(Graphics2D g, double a) { g.setComposite(AlphaComposite.SrcOver.derive((float) Monde.borner(a, 0, 1))); }
    public static void rect(Graphics2D g, double x, double y, double l, double h) { if (l > 0 && h > 0) g.fill(new Rectangle2D.Double(x, y, l, h)); }
    public static void rect(Graphics2D g, double x, double y, double l, double h, String c) { couleur(g, c); rect(g, x, y, l, h); }

    /** Un rectangle posé sur des pixels entiers, comme les décors. */
    public static void pave(Graphics2D g, double x, double y, double l, double h, String c) { rect(g, Math.round(x), Math.round(y), l, h, c); }
    /** Une couleur (0xRRVVBB) à moitié transparente. */
    public static void teinte(Graphics2D g, int rvb, double a) { g.setColor(new Color(rvb >> 16 & 255, rvb >> 8 & 255, rvb & 255, (int) (255 * Monde.borner(a, 0, 1)))); }
    private static final Map<String, String[][]> MOTIFS = new HashMap<>();
    /** Un petit dessin fait de rectangles : « x,y,largeur,hauteur,couleur » séparés par des espaces, à partir de ce coin. */
    public static void motif(Graphics2D g, double x, double y, String m) {
        for (String[] r : MOTIFS.computeIfAbsent(m, c -> java.util.Arrays.stream(c.split(" ")).map(t -> t.split(",")).toArray(String[][]::new)))
            rect(g, x + Double.parseDouble(r[0]), y + Double.parseDouble(r[1]), Double.parseDouble(r[2]), Double.parseDouble(r[3]), "#" + r[4]);
    }

    /** Un texte cerné de noir, lisible sur n'importe quel fond. */
    public static void cerne(Graphics2D g, String t, double x, double y, double taille, double bord, String c, int cote) {
        Font f = police(taille, true, 0);
        double l = largeur(g, t, f), x0 = cote == 0 ? x - l / 2 : cote > 0 ? x - l : x;
        for (int k = 0; k < 12; k++) texte(g, t, x0 + Math.cos(k * Math.PI / 6) * bord / 2, y + Math.sin(k * Math.PI / 6) * bord / 2, f, "#000000", -1, null);
        texte(g, t, x0, y, f, c, -1, null);
    }

    public static Ellipse2D forme(double cx, double cy, double rx, double ry) { return new Ellipse2D.Double(cx - rx, cy - ry, 2 * rx, 2 * ry); }
    public static void arrondi(Graphics2D g, double x, double y, double l, double h, double r, String c) {
        couleur(g, c);
        AffineTransform t = g.getTransform();
        double sx = t.getScaleX(), sy = t.getScaleY();
        if (t.getShearX() == 0 && t.getShearY() == 0 && sx > 0 && sy > 0 && r > 0) {
            // Un grand arrondi d'un bloc est calculé par le processeur, donc lent : on le coupe en trois rectangles, que la carte
            // graphique dessine elle-même, et quatre petits coins. Les coupes tombent sur des pixels entiers : elles ne se voient pas.
            double x0 = t.getTranslateX() + x * sx, y0 = t.getTranslateY() + y * sy, x1 = x0 + l * sx, y1 = y0 + h * sy, rx = r * sx, ry = r * sy;
            double xa = Math.ceil(x0 + rx), xb = Math.floor(x1 - rx), ya = Math.ceil(y0 + ry), yb = Math.floor(y1 - ry);
            if (xb - xa > 1 && yb - ya > 1 && (x1 - x0) * (y1 - y0) > 3000) {
                g.setTransform(new AffineTransform());
                rect(g, xa, y0, xb - xa, y1 - y0);
                rect(g, x0, ya, xa - x0, yb - ya);
                rect(g, xb, ya, x1 - xb, yb - ya);
                coin(g, x0, y0, xa, ya, rx, ry); coin(g, x1, y0, xb, ya, -rx, ry); coin(g, x0, y1, xa, yb, rx, -ry); coin(g, x1, y1, xb, yb, -rx, -ry);
                g.setTransform(t);
                return;
            }
        }
        g.fill(new RoundRectangle2D.Double(x, y, l, h, 2 * r, 2 * r));
    }
    /** Un coin arrondi : de sa pointe (x, y) jusqu'à la coupe (xc, yc). */
    private static void coin(Graphics2D g, double x, double y, double xc, double yc, double rx, double ry) {
        final double k = 0.4477;   // ce qu'il faut à une courbe pour imiter un quart de cercle
        Path2D p = new Path2D.Double();
        p.moveTo(x, yc); p.lineTo(x, y + ry); p.curveTo(x, y + ry * k, x + rx * k, y, x + rx, y); p.lineTo(xc, y); p.lineTo(xc, yc);
        p.closePath();
        g.fill(p);
    }
    public static void ovale(Graphics2D g, double cx, double cy, double rx, double ry) { g.fill(forme(cx, cy, rx, ry)); }
    public static void contour(Graphics2D g, double cx, double cy, double rx, double ry, double epaisseur) { trait(g, epaisseur); g.draw(forme(cx, cy, rx, ry)); }
    public static void trait(Graphics2D g, double epaisseur) { g.setStroke(new BasicStroke((float) epaisseur, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND)); }
    public static void ligne(Graphics2D g, double... points) {
        Path2D p = new Path2D.Double();
        p.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) p.lineTo(points[i], points[i + 1]);
        g.draw(p);
    }

    public static void image(Graphics2D g, BufferedImage img, double x, double y, double l, double h) {
        g.drawImage(img, new AffineTransform(l / img.getWidth(), 0, 0, h / img.getHeight(), x, y), null);
    }

    public static void etoile(Graphics2D g, double x, double y, double r) {
        Path2D p = new Path2D.Double();
        double c = r * 0.3;
        p.moveTo(x, y - r); p.lineTo(x + c, y - c); p.lineTo(x + r, y); p.lineTo(x + c, y + c);
        p.lineTo(x, y + r); p.lineTo(x - c, y + c); p.lineTo(x - r, y); p.lineTo(x - c, y - c);
        p.closePath();
        g.fill(p);
    }

    /* ---------- Texte ---------- */
    public static Font police(double taille, boolean gras, double ecart) {
        return POLICES.computeIfAbsent(taille + "|" + gras + "|" + ecart, c -> new Font("Monospaced", gras ? Font.BOLD : Font.PLAIN, 1)
            .deriveFont(Map.of(TextAttribute.SIZE, (float) taille, TextAttribute.TRACKING, (float) (ecart / taille))));
    }

    public static Font italique(double taille) { return police(taille, false, 0).deriveFont(Font.ITALIC); }

    /** Le halo flou derrière un texte (text-shadow de la version web), calculé une fois puis gardé. */
    public static void lueur(Graphics2D g, String t, double x, double y, Font f, String c, double rayon) {
        String ici = Langue.traduire(t);
        double l = mesurer(g, ici, f), h = f.getSize2D() * 1.4, marge = rayon * 2;
        BufferedImage halo = LUEURS.computeIfAbsent(ici + "|" + f.getSize2D() + "|" + c + "|" + rayon, cle -> {
            BufferedImage img = new BufferedImage((int) (l + 2 * marge), (int) (h + 2 * marge), BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D i = img.createGraphics();
            i.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            i.setFont(f);
            couleur(i, c);
            i.drawString(ici, (float) marge, (float) (marge + f.getSize2D()));
            i.dispose();
            int n = Math.max(3, (int) rayon | 1);
            float[] noyau = new float[n];
            java.util.Arrays.fill(noyau, 1f / n);
            for (int passe = 0; passe < 2; passe++) {   // deux flous simples de suite valent presque un flou gaussien
                img = new java.awt.image.ConvolveOp(new java.awt.image.Kernel(n, 1, noyau)).filter(img, null);
                img = new java.awt.image.ConvolveOp(new java.awt.image.Kernel(1, n, noyau)).filter(img, null);
            }
            return img;
        });
        Object avant = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        image(g, halo, x - l / 2 - marge, y - f.getSize2D() - marge, halo.getWidth(), halo.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, avant);
    }

    /** La largeur d'un texte français, une fois dans la langue choisie. */
    public static double largeur(Graphics2D g, String t, Font f) { return mesurer(g, Langue.traduire(t), f); }
    private record Mesure(String texte, Font police, double echelle) { }
    private static final Map<Mesure, Double> MESURES = new HashMap<>();
    private static double mesurer(Graphics2D g, String t, Font f) {
        if (!aDesEmojis(t)) {
            Mesure cle = new Mesure(t, f, g.getTransform().getScaleX());
            Double connue = MESURES.get(cle);
            if (connue != null) return connue;
            if (MESURES.size() > 5000) MESURES.clear();   // (scores et temps changent sans arrêt)
            double l = f.getStringBounds(t, g.getFontRenderContext()).getWidth();
            MESURES.put(cle, l);
            return l;
        }
        double l = 0;
        for (String m : morceaux(t)) l += emoji(m.codePointAt(0)) ? f.getSize2D() * 1.37 : mesurer(g, m, f);
        return l;
    }

    /* ---------- Émojis : Java ne les dessine pas en couleur, ce sont donc des images ---------- */
    private static final Map<String, BufferedImage> EMOJIS = new HashMap<>();
    private static final String SYMBOLES = "⏭⏳⏸☀☕♾⚙⚠⚡✅✔❤⬆⬇⭐";
    private static boolean emoji(int c) { return c >= 0x1F000 || c > 0x2000 && SYMBOLES.indexOf(c) >= 0; }
    private static boolean aDesEmojis(String t) {
        for (int i = 0; i < t.length(); i++) if (Character.isHighSurrogate(t.charAt(i)) || emoji(t.charAt(i))) return true;
        return false;
    }
    /** Coupe un texte en morceaux : du texte, un émoji, du texte… */
    private static java.util.List<String> morceaux(String t) {
        java.util.List<String> l = new java.util.ArrayList<>();
        StringBuilder suite = new StringBuilder();
        for (int c : t.codePoints().toArray()) {
            if (c == 0xFE0F) continue;   // « en couleur » : déjà le cas
            if (!emoji(c)) { suite.appendCodePoint(c); continue; }
            if (!suite.isEmpty()) l.add(suite.toString());
            suite.setLength(0);
            l.add(Character.toString(c));
        }
        if (!suite.isEmpty()) l.add(suite.toString());
        return l;
    }
    /** Un émoji centré, de la taille d'un texte, réduit une fois pour toutes à sa taille en vrais pixels. */
    public static void emoji(Graphics2D g, String nom, double x, double y, double taille) {
        double cote = taille * 160 / 112;
        int px = Math.max(1, (int) Math.round(cote * Math.abs(g.getTransform().getScaleY())));
        BufferedImage img = EMOJIS.computeIfAbsent(nom + px, c -> {
            Image petite = Images.une("emojis/" + nom).getScaledInstance(px, px, Image.SCALE_AREA_AVERAGING);
            BufferedImage r = Images.vide(px, px);
            Graphics2D i = r.createGraphics();
            i.drawImage(petite, 0, 0, null);
            i.dispose();
            return r;
        });
        image(g, img, x - cote / 2, y - cote / 2, cote, cote);
    }

    /** cote : -1 aligné à gauche, 0 centré, 1 à droite. ombre : couleur de l'ombre dure, ou null. */
    public static void texte(Graphics2D g, String t, double x, double y, Font f, String c, int cote, String ombre) { ecrire(g, Langue.traduire(t), x, y, f, c, cote, ombre); }
    private static void ecrire(Graphics2D g, String t, double x, double y, Font f, String c, int cote, String ombre) {
        if (t.isEmpty()) return;
        if (g.getClip() != null && !g.hitClip(-10000, (int) (y - f.getSize2D() * 1.5) - 4, 30000, (int) (f.getSize2D() * 2.5) + 12)) return;   // plus haut ou plus bas que la liste
        if (aDesEmojis(t)) {
            if (cote >= 0) x -= mesurer(g, t, f) * (cote == 0 ? 0.5 : 1);
            for (String m : morceaux(t)) {
                double l = mesurer(g, m, f);
                if (emoji(m.codePointAt(0))) emoji(g, "u" + Integer.toHexString(m.codePointAt(0)), x + l / 2, y - f.getSize2D() * 0.33, f.getSize2D());
                else ecrire(g, m, x, y, f, c, -1, ombre);
                x += l;
            }
            return;
        }
        double corps = f.getSize2D(), x0 = cote < 0 ? x : x - mesurer(g, t, f) * (cote == 0 ? 0.5 : 1);
        if (g.getClip() != null && !g.hitClip((int) x0 - 4, (int) (y - corps * 1.5) - 4, (int) (t.length() * corps * 1.5) + 12, (int) (corps * 2.5) + 12)) return;   // hors de la liste qui défile
        g.setFont(f);
        if (ombre != null) {
            double d = Math.max(1, f.getSize2D() / 16);
            couleur(g, ombre);
            g.drawString(t, (float) (x0 + d), (float) (y + d));
        }
        couleur(g, c);
        g.drawString(t, (float) x0, (float) y);
        if (!f.isBold()) g.drawString(t, (float) x0, (float) y);   // deux fois : les traits fins sont aussi denses que dans un navigateur
    }

    /** Les mots d'un texte, dans la langue choisie ; « ! », « : » ou un guillemet ne se retrouvent jamais seuls au bord d'une ligne. */
    private static String[] mots(String t) { return INSECABLE.matcher(Langue.traduire(t)).replaceAll("\u00a0").split(" "); }
    private static final java.util.regex.Pattern INSECABLE = java.util.regex.Pattern.compile(" (?=[!?:;»])|(?<=«) ");
    /** Écrit un paragraphe centré ou à gauche, avec retour à la ligne ; rend le y de la ligne d'après. */
    public static double paragraphe(Graphics2D g, String t, double x, double y, double l, double interligne, Font f, String c, int cote) {
        for (String ligne : couper(g, t, l, f)) { ecrire(g, ligne, x, y, f, c, cote, null); y += interligne; }
        return y;
    }

    /** Le nombre de lignes que prendra ce paragraphe. */
    public static int lignes(Graphics2D g, String t, double l, Font f) {
        return couper(g, t, l, f).size();
    }
    private record Coupe(String texte, Font police, double largeur, double echelle) { }
    private static final Map<Coupe, java.util.List<String>> COUPES = new HashMap<>();
    /** Les lignes d'un paragraphe, gardées en mémoire : les recouper à chaque image ferait ramer les longues listes. */
    private static java.util.List<String> couper(Graphics2D g, String t, double l, Font f) {
        Coupe cle = new Coupe(Langue.traduire(t), f, l, g.getTransform().getScaleX());
        java.util.List<String> lignes = COUPES.get(cle);
        if (lignes != null) return lignes;
        if (COUPES.size() > 1500) COUPES.clear();
        lignes = new java.util.ArrayList<>();
        String ligne = "";
        for (String mot : mots(t)) {
            String suite = ligne.isEmpty() ? mot : ligne + " " + mot;
            if (!ligne.isEmpty() && mesurer(g, suite, f) > l) { lignes.add(ligne); suite = mot; }
            ligne = suite;
        }
        lignes.add(ligne);
        COUPES.put(cle, lignes);
        return lignes;
    }

    private Dessin() { }
}
