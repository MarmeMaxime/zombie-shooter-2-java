package jeu.camp;

import static jeu.base.Dessin.*;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jeu.base.Boite;
import jeu.base.Confort;
import jeu.base.Donnees;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.campagne.Campagne;
import jeu.campagne.Decors;
import jeu.poker.Bourses;
import jeu.camp.Horloge.Moment;
import jeu.camp.Horloge.Saison;

/** Le camp vu de dehors, à l'heure et à la saison du PC. Le sol et tout ce qui ne bouge pas tiennent dans une image,
 *  refaite seulement quand quelque chose change ; par-dessus, il ne reste que quelques flocons et la lumière. */
public final class Climat {
    private BufferedImage sol, voile;
    private String cleSol = "", cleVoile = "";
    private static final Donnees TOUCHES = Donnees.lire("camp/touches");
    private record Pose(String nom, BufferedImage image, BufferedImage dessous, int x, int y) { }
    private final List<Pose> poses = new ArrayList<>();      // ce qui est posé sur le sol, du fond vers l'avant
    private final Reactions reactions = new Reactions();
    private int gauche;                        // combien le sol déborde à gauche du camp

    private static BufferedImage objet(String nom) { return Images.une("camp/dehors/" + nom); }

    /* ---------- Le sol ---------- */
    /** Le camp entre -aGauche et aDroite (0 : son bord d'origine). */
    public void sol(Graphics2D g, double aGauche, double aDroite) {
        int etape = Campagne.etape(), gauche = (int) Math.ceil(Math.max(0, aGauche)), droite = (int) Math.ceil(aDroite);
        Saison s = Horloge.saison();
        Moment m = Horloge.moment();
        String cle = gauche + " " + droite + etape + s + m + Horloge.noel() + Horloge.halloween() + laTable();
        if (!cle.equals(cleSol)) {
            cleSol = cle;
            poses.clear();
            this.gauche = gauche;
            sol = Images.vide(gauche + droite, (int) Monde.HAUTEUR);
            Graphics2D i = sol.createGraphics();
            if (gauche > 0) arriere(i, gauche);
            i.translate(gauche, 0);
            i.clipRect(0, 0, droite, (int) Monde.HAUTEUR);
            Decors.camp(i, droite, etape);
            i.dispose();
            saison(sol, s, m, etape, gauche);
            i = sol.createGraphics();
            i.translate(gauche, 0);
            if (gauche > 0) coulisses(i, s);
            objets(i, s, m);
            i.dispose();
        }
        image(g, sol, -this.gauche, 0, sol.getWidth(), sol.getHeight());
        reactions.gestes(g, null);
    }

    private boolean assis;                       // on est à la table : elle est dessinée en grand, devant
    private boolean laTable() { return Bourses.ouverte() && !assis; }
    /** Le coin de la table de poker, vu de près : personne, et rien ne bouge. */
    public void coin(Graphics2D g) {
        double dx = Math.round(Monde.largeur / 2 - POKER.x() - POKER.l() / 2), m = Monde.largeur / 2, haut = 245;   // haut : ce qui est au milieu de l'écran
        AffineTransform avant = g.getTransform();
        g.translate(m, Monde.HAUTEUR / 2); g.scale(2, 2); g.translate(-m, -haut);
        g.translate(dx, 0);
        assis = true;
        sol(g, dx, Monde.largeur - dx);
        assis = false;
        jeep(g);
        g.translate(-dx, 0);
        voile(g, Horloge.moment(), dx);
        g.setTransform(avant);
        if (Horloge.moment() != Moment.SOIR && Horloge.moment() != Moment.NUIT) return;
        g.setPaint(new RadialGradientPaint(new Point2D.Double(m, 150), 330, new float[] { 0, 1 }, new Color[] { new Color(255, 190, 100, 70), new Color(255, 190, 100, 0) }));   // une lampe au-dessus de la table
        rect(g, 0, 0, Monde.largeur, Monde.HAUTEUR);
    }

    /** On touche au décor, en coordonnées du camp : ce qui est là réagit. */
    public void toucher(double x, double y) {
        for (Pose p : poses.reversed()) {
            int l = p.image.getWidth(), h = p.image.getHeight();
            if (!new Boite(p.x - 3, p.y - 3, l + 6, h + 6).contient(x, y)) continue;
            Donnees d = TOUCHES.de("poses").de(p.nom);
            Tente.noter(Tente.TOUCHE, "camp." + p.nom);
            if (d.a("geste")) reactions.bouger(p.nom, p.image, p.dessous, p.x, p.y, l, h, d.texte("geste"), 0);
            reactions.jouer(d, x, y);
            return;
        }
        if (new Boite(Decors.JEEP_X, Decors.JEEP_Y + 26, 90, 56).contient(x, y)) { klaxon = 0.36; Tente.noter(Tente.TOUCHE, "camp.jeep"); reactions.jouer(TOUCHES.de("poses").de("jeep"), x, y); return; }
        for (Donnees d : TOUCHES.liste("camp").reversed()) {
            double[] z = d.nombres("zone");
            if (d.nombre("etape") <= Campagne.etape() && new Boite(z[0], z[1], z[2], z[3]).contient(x, y)) {
                Tente.noter(Tente.TOUCHE, "camp." + TOUCHES.liste("camp").indexOf(d));
                if (d.a("geste")) reactions.bouger("camp", EcranTente.copie(sol, (int) z[0] + gauche, (int) z[1], (int) z[2], (int) z[3]), null, z[0], z[1], z[2], z[3], d.texte("geste"), 0);
                reactions.jouer(d, x, y);
                return;
            }
        }
        reactions.jouer(Donnees.RIEN, x, y);         // rien : un peu de poussière
    }
    private double klaxon;
    public void avancer(double dt) { reactions.avancer(dt); klaxon = Math.max(0, klaxon - dt); }
    /** La jeep, garée devant tout le monde ; elle tressaute quand on la klaxonne. */
    public void jeep(Graphics2D g) { image(g, dehors(Decors.JEEP), Decors.JEEP_X, Decors.JEEP_Y - Math.round(3 * Math.abs(Math.sin(klaxon * 17))), Decors.JEEP.getWidth(), Decors.JEEP.getHeight()); }

    /** Un nombre au hasard entre 0 et 1, toujours le même pour cet endroit. */
    private static double hasard(int x, int y, int n) {
        int h = x * 374761393 + y * 668265263 + n * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xffffff) / (double) 0x1000000;
    }
    /** Le même, mais en grandes taches douces. */
    private static double tache(int x, int y, int n) {
        int c = 30, i = Math.floorDiv(x, c), j = Math.floorDiv(y, c);
        double u = (x - i * c) / (double) c, v = (y - j * c) / (double) c;
        u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
        return (hasard(i, j, n) * (1 - u) + hasard(i + 1, j, n) * u) * (1 - v) + (hasard(i, j + 1, n) * (1 - u) + hasard(i + 1, j + 1, n) * u) * v;
    }

    /** L'arrière du camp : le même sable, le mur de sacs retourné, et le désert derrière. */
    private static void arriere(Graphics2D g, int l) {
        BufferedImage camp = Images.une("decors/camp-1440");
        int mur = 250;
        for (int x = 0; x < l; x += 2) for (int y = 0; y < 400; y += 2) {
            int d = l - x;                                       // la distance au bord d'origine
            double h = hasard(d / 2, y / 2, 1), grain = h < 0.02 ? 0.88 : h > 0.985 ? 1.08 : 1, ligne = hasard(d / 6, y / 2, 2) < 0.012 ? 0.9 : 1;
            boolean dehors = d > mur, piste = !dehors && y > 260 && y < 280 && (Math.abs(y - 264 - 2 * Math.sin(d / 40.0)) < 2 || Math.abs(y - 276 - 2 * Math.sin(d / 40.0)) < 2);
            double k = grain * ligne * (piste ? 0.93 : 1);
            int c = dehors ? 0xc4956a : 0xb28456;
            g.setColor(new Color((int) Math.min(255, (c >> 16) * k), (int) Math.min(255, (c >> 8 & 255) * k), (int) Math.min(255, (c & 255) * k)));
            g.fillRect(x, y, 2, 2);
        }
        // Le mur du camp, vu dans un miroir
        for (int x = 222; x < 250; x++) g.drawImage(camp, l - x - 1, 0, l - x, 400, x, 0, x + 1, 400, null);
    }
    /** Ce qu'il y a dans l'arrière du camp : on n'y va pas, mais c'est là qu'on vit. */
    public static final Boite POKER = new Boite(-131, 298, 64, 46);
    private void coulisses(Graphics2D g, Saison s) {
        poser(g, "potager", -200, 86, s); poser(g, "linge", -84, 92, s); poser(g, "citerne", -206, 176, s); poser(g, "cantine", -112, 196, s);
        poser(g, "bois", -58, 326, s); poser(g, "stand", -200, 356, s);
        if (laTable()) poser(g, "poker", (int) POKER.x(), (int) (POKER.y() + POKER.h()), s);
        for (int[] q : new int[][] { { -278, 90, 1 }, { -330, 230, 2 }, { -300, 350, 1 }, { -420, 150, 2 }, { -500, 300, 1 }, { -585, 90, 2 } }) poser(g, "rocher" + q[2], Images.une("campagne/objets/rocher" + q[2]), q[0], q[1], s);
        for (int[] q : new int[][] { { -310, 150 }, { -370, 330 }, { -455, 80 }, { -540, 220 } }) poser(g, "cactus", Images.une("campagne/objets/cactus"), q[0], q[1], s);
    }
    /** Ce que la saison et les fêtes ajoutent au camp. */
    private void objets(Graphics2D g, Saison s, Moment m) {
        if (s == Saison.HIVER) poser(g, "bonhomme", 94, 334, s);
        if (s == Saison.ETE) poser(g, "linge", 76, 122, s);
        if (s == Saison.AUTOMNE) for (int[] q : new int[][] { { 74, 92 }, { 104, 316 }, { 178, 128 }, { 4, 118 }, { -110, 262 }, { -56, 150 } }) poser(g, "feuilles", q[0], q[1], s);
        if (m == Moment.MATIN) poser(g, "cafetiere", (int) Decors.FEU_X - 34, (int) Decors.FEU_Y + 6, s);
        if (Horloge.halloween()) {
            for (int[] q : CITROUILLES) poser(g, "citrouille" + q[2], q[0], q[1], s);
            for (int[] q : BOUGIES) poser(g, "bougie", q[0], q[1], s);
        }
        if (Horloge.noel()) poser(g, "sapin", 168, 152, s);
    }
    private static final int[][] CITROUILLES = { { 66, 346, 2 }, { 2, 348, 1 }, { 152, 84, 1 }, { 60, 70, 1 }, { 186, 330, 2 } }, BOUGIES = { { 88, 336 }, { 96, 339 }, { 178, 334 }, { 146, 82 } };

    /** Posé par le bas, avec son ombre ; en hiver, de la neige dessus. */
    private void poser(Graphics2D g, String nom, int x, int bas, Saison s) { poser(g, nom, objet(nom), x, bas, s); }
    private void poser(Graphics2D g, String nom, BufferedImage img, int x, int bas, Saison s) {
        int l = img.getWidth(), h = img.getHeight();
        if (!nom.equals("poker")) { teinte(g, 0, 0.2); ovale(g, x + l / 2.0 + 2, bas - 1, l / 2.0, 3); }   // (son ombre est dans l'image)
        BufferedImage vue = s == Saison.HIVER ? enneigee(img) : img;
        poses.add(new Pose(nom, vue, EcranTente.copie(sol, x + gauche, bas - h, l, h), x, bas - h));   // ce qu'il cache, pour quand il bougera
        image(g, vue, x, bas - h, l, h);
    }
    private static final Map<BufferedImage, BufferedImage> ENNEIGEES = new HashMap<>();
    /** La même image, avec de la neige sur tout ce qui est tourné vers le ciel. */
    static BufferedImage enneigee(BufferedImage img) {
        return ENNEIGEES.computeIfAbsent(img, i -> {
            int l = i.getWidth(), h = i.getHeight();
            BufferedImage r = Images.vide(l, h);
            for (int x = 0; x < l; x++) for (int y = 0, plein = 0; y < h; y++) {
                int p = i.getRGB(x, y);
                boolean la = p >>> 24 > 200;
                plein = la ? plein + 1 : 0;
                if (plein == 1) { int sous = y; while (sous < h && i.getRGB(x, sous) >>> 24 > 200) sous++; if (sous - y < 5) plein = 99; }
                r.setRGB(x, y, la && plein <= 3 ? plein == 3 ? 0xffc8d8e8 : 0xfff4faff : p);
            }
            return r;
        });
    }
    /** La jeep, garée dehors elle aussi. */
    private static BufferedImage dehors(BufferedImage img) { return Horloge.saison() == Saison.HIVER ? enneigee(img) : img; }

    /** Repeint le sable (neige, herbe, feuilles), et la neige sur les tentes et les caisses. */
    private static void saison(BufferedImage img, Saison s, Moment m, int etape, int gauche) {
        int l = img.getWidth(), h = img.getHeight();
        int[] p = img.getRGB(0, 0, l, h, null, 0, l);
        boolean[] sable = new boolean[p.length];
        for (int i = 0; i < p.length; i++) sable[i] = sable(p[i]);
        for (int i = 0; i < p.length; i++) if (sable[i] && s != Saison.ETE) {
            int x = (i % l - gauche) / 2, y = i / l / 2;         // par carrés de deux
            double clair = Math.min(1.12, (p[i] >> 16 & 255) / 184.0), n = tache(2 * x, 2 * y, 5) * 0.75 + hasard(x, y, 6) * 0.25;
            p[i] = switch (s) {
                case HIVER -> melange(p[i], rvb(222, 232, 243, Math.pow(clair, 0.7)), n < 0.24 ? 0.55 : 0.93);
                case PRINTEMPS -> {
                    double f = hasard(x, y, 7);
                    if (n > 0.5 && f < 0.012) yield new int[] { 0xfff0a0c0, 0xfffff0a0, 0xffffffff, 0xffc8a0f0 }[(int) (f / 0.003)];
                    yield n > 0.44 ? melange(p[i], rvb(f > 0.85 ? 146 : 118, f > 0.85 ? 172 : 146, 72, clair), n > 0.52 ? 0.8 : 0.45) : p[i];
                }
                default -> {
                    double f = hasard(x, y, 8);
                    yield f < 0.022 + (n > 0.6 ? 0.05 : 0) ? new int[] { 0xffd87828, 0xffb04820, 0xffe0a838, 0xff9a4420 }[(int) (f * 997) % 4] : melange(p[i], rvb(172, 118, 66, clair), n * 0.6);
                }
            };
        }
        if (s == Saison.HIVER) for (int x = 0; x < l; x++) for (int y = 1; y < h; y++) {   // le dessus des choses : ce qui a du sable juste au-dessus
            int i = y * l + x;
            if (sable[i] || !sable[i - l]) continue;
            int sous = y;
            while (sous < h && sous < y + 5 && !sable[sous * l + x]) sous++;
            if (sous - y >= 5) { p[i] = p[i + l] = 0xfff4faff; p[i + 2 * l] = 0xffc8d8e8; }
        }
        // Le soir, de la lumière dans les tentes ; la nuit, il n'en reste qu'une
        if (m == Moment.SOIR || m == Moment.NUIT) for (Tente t : Tente.values()) {
            Boite b = t.dehors;
            if (!Tente.montees().contains(t) || m == Moment.NUIT && t != Tente.SERGENT) continue;
            for (int y = (int) (b.y() + b.h() * 0.3); y < b.y() + b.h() - 1; y++) for (int x = (int) b.x(); x < b.x() + b.l(); x++) {
                int i = y * l + x + gauche;
                if (x + gauche >= l || Math.abs(x + 0.5 - b.x() - b.l() / 2) > (y - b.y()) / b.h() * b.l() * 0.2 || (p[i] >> 16 & 255) > 70) continue;
                p[i] = melange(0xffc87830, 0xffffd890, (y - b.y()) / b.h());
            }
        }
        img.setRGB(0, 0, l, h, p, 0, l);
    }
    private static boolean sable(int p) { double r = p >> 16 & 255, v = (p >> 8 & 255) / r, b = (p & 255) / r; return r > 116 && r < 226 && Math.abs(v - 0.74) < 0.065 && Math.abs(b - 0.5) < 0.1; }
    private static int rvb(int r, int v, int b, double k) { return 0xff000000 | (int) Math.min(255, r * k) << 16 | (int) Math.min(255, v * k) << 8 | (int) Math.min(255, b * k); }
    private static int melange(int a, int b, double k) { int s = 0xff000000; for (int d = 0; d < 24; d += 8) s |= (int) ((a >> d & 255) * (1 - k) + (b >> d & 255) * k) << d; return s; }

    /* ---------- Par-dessus : ce qui tombe, et la lumière ---------- */
    /** dx : où est le camp dans l'écran. */
    public void ciel(Graphics2D g, double dx, double t) {
        Moment m = Horloge.moment();
        Saison s = Horloge.saison();
        t = t % 100000;
        tomber(g, s, m, dx, t);
        voile(g, m, dx);
        lumieres(g, m, dx, t);
        g.translate(dx, 0); reactions.eclats(g); g.translate(-dx, 0);
        if (s == Saison.ETE && m == Moment.NUIT) for (int k = 0; k < combien(14); k++) {   // les lucioles
            double a = Math.sin(t * 1.1 + k * 2.1);
            if (a < 0) continue;
            alpha(g, a);
            rect(g, dx + 20 + hasard(k, 1, 9) * 190 + Math.sin(t * 0.4 + k) * 14, 60 + hasard(k, 2, 9) * 320 + Math.sin(t * 0.6 + k * 1.7) * 10, 2, 2, "#e8ff8a");
        }
        alpha(g, 1);
        if (Horloge.nouvelAn() && m == Moment.NUIT) artifice(g, dx, t);
    }
    private static int combien(int n) { return Confort.reduit ? n / 3 : n; }

    private static void tomber(Graphics2D g, Saison s, Moment m, double dx, double t) {
        double l = Monde.largeur, v = Confort.reduit ? 0.5 : 1;
        if (s == Saison.HIVER) {
            couleur(g, "#ffffff");
            for (int k = 0; k < combien(44); k++) rect(g, modulo(hasard(k, 3, 9) * l + Math.sin(t * 0.7 + k) * 12 - t * 6 * v, l), modulo(hasard(k, 4, 9) * 400 + t * (18 + k % 4 * 7) * v, 404) - 2, k % 3 == 0 ? 3 : 2, k % 3 == 0 ? 3 : 2);
        }
        if (s == Saison.AUTOMNE) {
            String[] c = { "#d87828", "#b04820", "#e0a838" };
            for (int k = 0; k < combien(13); k++) rect(g, modulo(hasard(k, 5, 9) * l + Math.sin(t * 1.1 + k * 2) * 22 - t * 14 * v, l), modulo(hasard(k, 6, 9) * 400 + t * (16 + k % 3 * 6) * v, 404) - 2, Math.sin(t * 3 + k) > 0 ? 4 : 2, 3, c[k % 3]);
            if (m == Moment.MATIN) for (int k = 0; k < 5; k++) {   // la brume, en nappes
                double x = modulo(k * 260 + t * 5 * v, l + 500) - 250, y = 40 + k * 83 % 340;
                g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y * 4), 230, new float[] { 0, 1 }, new Color[] { new Color(236, 232, 224, 74), new Color(236, 232, 224, 0) }));
                var avant = g.getTransform();
                g.scale(1, 0.25);
                g.fillRect((int) x - 230, (int) (y * 4) - 230, 460, 460);
                g.setTransform(avant);
            }
        }
        if (Horloge.pluie()) { teinte(g, 0xb8d0e8, 0.45); for (int k = 0; k < combien(36); k++) rect(g, modulo(hasard(k, 7, 9) * l - t * 60 * v, l), modulo(hasard(k, 8, 9) * 400 + t * (330 + k % 3 * 40) * v, 420) - 14, 1, 9); }
    }
    private static double modulo(double a, double n) { return a - Math.floor(a / n) * n; }

    /** L'ombre du moment, trouée là où il y a de la lumière : une image, refaite quand l'heure change. */
    private void voile(Graphics2D g, Moment m, double dx) {
        if (m == Moment.JOUR) return;
        int l = (int) Math.ceil(Monde.largeur), h = (int) Monde.HAUTEUR, etape = Campagne.etape();
        String cle = m + " " + l + " " + dx + etape + Horloge.halloween() + Horloge.noel();
        if (!cle.equals(cleVoile)) {
            cleVoile = cle;
            voile = Images.vide(l, h);
            Graphics2D v = voile.createGraphics();
            v.setColor(switch (m) { case MATIN -> new Color(255, 206, 140, 34); case SOIR -> new Color(122, 48, 48, 92); default -> new Color(8, 14, 44, 150); });
            v.fillRect(0, 0, l, h);
            if (m != Moment.MATIN) {
                v.setComposite(AlphaComposite.DstOut);
                trouer(v, dx + Decors.FEU_X, Decors.FEU_Y - 4, 125, 0.95);
                for (Tente t : Tente.montees()) if (m == Moment.SOIR || t == Tente.SERGENT) trouer(v, dx + t.dehors.x() + t.dehors.l() / 2, t.dehors.y() + t.dehors.h() * 0.85, 42, 0.85);
                if (etape >= 5) for (double[] a : Decors.ampoules()) trouer(v, dx + a[0] + 1, a[1] + 2, 13, 0.5);
                if (Horloge.noel()) trouer(v, dx + 190, 118, 44, 0.75);
                if (Horloge.halloween()) for (int[][] l2 : List.of(CITROUILLES, BOUGIES)) for (int[] q : l2) trouer(v, dx + q[0] + 6, q[1] - 8, 24, 0.75);
            }
            v.dispose();
        }
        image(g, voile, 0, 0, l, h);
    }
    private static void trouer(Graphics2D g, double x, double y, double r, double force) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[] { 0, 0.35f, 1 }, new Color[] { new Color(0, 0, 0, (int) (255 * force)), new Color(0, 0, 0, (int) (170 * force)), new Color(0, 0, 0, 0) }));
        g.fillRect((int) (x - r), (int) (y - r), (int) (2 * r), (int) (2 * r));
    }
    private static void lumieres(Graphics2D g, Moment m, double dx, double t) {
        boolean noir = m == Moment.SOIR || m == Moment.NUIT;
        if (noir) {   // le feu éclaire autour de lui
            double r = 96, x = dx + Decors.FEU_X, y = Decors.FEU_Y - 6, f = 0.2 + Confort.doux(0.03) * (Math.sin(t * 7) + Math.sin(t * 13));
            g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[] { 0, 1 }, new Color[] { new Color(255, 160, 60, (int) (255 * f)), new Color(255, 120, 40, 0) }));
            g.fillRect((int) (x - r), (int) (y - r), (int) (2 * r), (int) (2 * r));
        }
        if (Horloge.noel()) {   // une guirlande sur la tente du Sergent
            String[] c = { "#ff5a4a", "#ffe060", "#5af08a", "#6ac8ff" };
            Boite b = Tente.SERGENT.dehors;
            for (int k = 0; k < 18; k++) {
                double p = (k % 9 + 0.7) / 9.4;
                alpha(g, 0.55 + 0.45 * Math.sin(t * 1.6 + k * 1.9));
                rect(g, Math.round(dx + b.x() + b.l() / 2 + (k < 9 ? -1 : 1) * p * b.l() / 2 - 1), Math.round(b.y() + 6 + p * (b.h() - 6)), 3, 3, c[k % 4]);
            }
        }
        if (Horloge.halloween()) for (int k = 0; k < BOUGIES.length; k++) { alpha(g, 1); rect(g, dx + BOUGIES[k][0] + 2, BOUGIES[k][1] - 13 + (Math.sin(t * 8 + k) > 0.6 ? 1 : 0), 2, 4, "#ffd060"); }
        if (m == Moment.MATIN) for (int k = 0; k < 4; k++) {    // le café fume
            double a = (t * 0.45 + k / 4.0) % 1;
            alpha(g, 0.6 * (1 - a));
            rect(g, Math.round(dx + Decors.FEU_X - 26 + Math.sin(t * 2 + k * 1.9) * 2), Math.round(Decors.FEU_Y - 14 - a * 20), 2, 2, "#f4f4f4");
        }
        alpha(g, 1);
    }
    /** Le feu d'artifice du Nouvel An, au loin, au-dessus du champ. */
    private static void artifice(Graphics2D g, double dx, double t) {
        String[] c = { "#ff6a5a", "#ffe060", "#6ac8ff", "#8af0a0", "#f08af0" };
        for (int f = 0; f < (Confort.reduit ? 1 : 3); f++) {
            double temps = t / 2.7 + f * 0.37;
            int n = (int) temps;
            double a = temps - n, x0 = dx + 270 + hasard(n, f, 11) * Math.max(80, Monde.largeur - dx - 300), y0 = 40 + hasard(n, f, 12) * 90, r = 40 * (1 - Math.pow(1 - a, 3)) * (0.7 + 0.5 * hasard(n, f, 13));
            alpha(g, Confort.doux(0.9) * (1 - a));
            couleur(g, c[(int) (hasard(n, f, 14) * 5)]);
            for (int k = 0; k < 16; k++) for (int q = 1; q < 3; q++) rect(g, x0 + Math.cos(k * Math.PI / 8) * r * q / 2, y0 + Math.sin(k * Math.PI / 8) * r * q / 2 + a * a * 12, 2, 2);
        }
        alpha(g, 1);
    }
    /** Un petit « z » qui monte d'une tente où l'on dort. */
    public static void dormir(Graphics2D g, Boite b, double t) {
        for (int k = 0; k < 2; k++) {
            double a = (t * 0.28 + k * 0.5) % 1, x = Math.round(b.x() + b.l() / 2 + 6 + a * 12), y = Math.round(b.y() - 2 - a * 18);
            alpha(g, 0.9 * Math.sin(a * Math.PI));
            motif(g, x, y, "0,0,5,1,e8f0ff 3,1,1,1,e8f0ff 2,2,1,1,e8f0ff 1,3,1,1,e8f0ff 0,4,5,1,e8f0ff");
        }
        alpha(g, 1);
    }
}
