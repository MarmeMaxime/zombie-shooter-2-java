package jeu.camp;

import static jeu.base.Dessin.*;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import jeu.base.Confort;
import jeu.base.Donnees;
import jeu.base.Images;
import jeu.base.Son;

/** Ce qui répond quand on touche à quelque chose. Chaque chose a son geste (elle se balance, elle saute…), son bruit,
 *  et ce qui en sort (de la fumée, des notes…) : tout est dans camp/tentes.json et camp/touches.json. */
final class Reactions {
    /** Combien de temps dure chaque geste. */
    private static final Map<String, Double> DUREES = Map.ofEntries(Map.entry("balance", 1.5), Map.entry("saut", 0.8), Map.entry("tremble", 0.8), Map.entry("sonne", 1.4), Map.entry("culbute", 1.3), Map.entry("roule", 1.3),
        Map.entry("souleve", 1.3), Map.entry("recul", 0.6), Map.entry("gonfle", 0.9), Map.entry("tourne", 1.1), Map.entry("vague", 1.2), Map.entry("envol", 1.5));
    private static final double RETARD = 0.09;       // d'une boîte de conserve à la suivante
    /** Une chose qui bouge ; dessous : ce qu'il y a derrière elle (null : on l'a déjà retirée du décor). */
    private record Geste(String id, BufferedImage image, BufferedImage dessous, double x, double y, double l, double h, String nom, double debut, double duree) { }
    /** De quoi sortent des éclats, un moment. */
    private static final class Source { String nom; double x, y, fin, attente; String[] couleurs; }
    private static final class Eclat { double x, y, vx, vy, poids, age, vie = 0.8, taille = 2, phase = Math.random() * 6; String forme = "", couleur; }

    private final List<Geste> gestes = new ArrayList<>();
    private final List<Source> sources = new ArrayList<>();
    private final List<Eclat> eclats = new ArrayList<>();
    private double t;

    /* ---------- Déclencher ---------- */
    /** Le bruit et les éclats de d (« son », « ton », « eclats », « effet »), à cet endroit. */
    void jouer(Donnees d, double x, double y) {
        if (d.a("son")) Son.effet(d.texte("son"), d.a("ton") ? d.nombre("ton") : 1);
        String[] couleurs = d.a("eclats") ? d.texte("eclats").split(" ") : new String[] { "#c8b090", "#a08868" };
        jaillir(x, y, couleurs);
        for (String e : d.texte("effet").split(" ")) if (!e.isEmpty()) {
            Source s = new Source();
            s.nom = e; s.x = x; s.y = y; s.fin = t + 1.1; s.couleurs = couleurs;
            sources.add(s);
        }
        while (sources.size() > 12) sources.removeFirst();
    }
    void jaillir(double x, double y, String... couleurs) {
        for (int k = 0; k < (Confort.reduit ? 4 : 12); k++) ajouter("", x, y, (Math.random() - 0.5) * 120, -30 - Math.random() * 90, 260, couleurs[k % couleurs.length]);
    }
    private Eclat ajouter(String forme, double x, double y, double vx, double vy, double poids, String couleur) {
        Eclat e = new Eclat();
        e.forme = forme; e.x = x; e.y = y; e.vx = vx; e.vy = vy; e.poids = poids; e.couleur = couleur;
        eclats.add(e);
        if (eclats.size() > 220) eclats.removeFirst();
        return e;
    }
    /** rang : pour que plusieurs morceaux partent l'un après l'autre. */
    void bouger(String id, BufferedImage image, BufferedImage dessous, double x, double y, double l, double h, String geste, int rang) {
        gestes.removeIf(g -> g.id.equals(id) && g.x == x && g.y == y);
        gestes.add(new Geste(id, image, dessous, x, y, l, h, geste, t + rang * RETARD, DUREES.getOrDefault(geste, 0.8)));
    }
    boolean bouge(String id) { return gestes.stream().anyMatch(g -> g.id.equals(id)); }
    void oublier() { gestes.clear(); sources.clear(); eclats.clear(); }

    /* ---------- Le temps passe ---------- */
    void avancer(double dt) {
        for (Geste g : gestes) if (g.nom.equals("souleve") && avant(g, 0.8, dt)) {   // il retombe
            Son.effet("impactTerre");
            for (int k = 0; k < 3; k++) jaillir(g.x + g.l * (0.2 + 0.3 * k), g.y + g.h, "#c8b090", "#a08868");
        }
        t += dt;
        gestes.removeIf(g -> t - g.debut > g.duree);
        sources.removeIf(s -> t > s.fin);
        for (Source s : sources) if ((s.attente -= dt) <= 0) { s.attente = emettre(s) * (Confort.reduit ? 3 : 1); }
        eclats.removeIf(e -> (e.age += dt) > e.vie);
        for (Eclat e : eclats) { e.x += e.vx * dt; e.y += e.vy * dt; e.vy += e.poids * dt; }
    }
    private boolean avant(Geste g, double part, double dt) { double m = g.debut + part * g.duree; return t < m && t + dt >= m; }
    private static double h(double a) { return (Math.random() - 0.5) * 2 * a; }
    /** Ce qui sort d'une source ; rend le temps jusqu'au suivant. */
    private double emettre(Source s) {
        String c = s.couleurs[(int) (Math.random() * s.couleurs.length)];
        double x = s.x, y = s.y;
        switch (s.nom) {
            case "fumee" -> { Eclat e = ajouter("rond", x + h(8), y - 6, h(8), -34 - Math.random() * 16, 0, "#b8b8b8"); e.taille = 4; e.vie = 1.1; return 0.05; }
            case "vapeur" -> { Eclat e = ajouter("rond", x + h(8), y - 12, h(5), -44, 0, "#ffffff"); e.taille = 3; return 0.06; }
            case "nuage" -> { Eclat e = ajouter("rond", x + h(24), y + h(8), h(26), -24 - Math.random() * 20, 0, c); e.taille = 6; e.vie = 1.2; return 0.03; }
            case "bulles" -> { Eclat e = ajouter("bulle", x + h(10), y, h(6), -40 - Math.random() * 20, 0, c); e.taille = 3 + Math.random() * 3; e.vie = 1.1; return 0.09; }
            case "notes" -> { Eclat e = ajouter("note", x + h(14), y - 10, h(22), -46, 0, c); e.vie = 1.3; return 0.18; }
            case "coeurs" -> { Eclat e = ajouter("coeur", x + h(16), y - 8, h(12), -40, 0, "#ff5a8a"); e.vie = 1.2; return 0.22; }
            case "papiers" -> { Eclat e = ajouter("papier", x + h(14), y - 6, h(70), -90 - Math.random() * 40, 130, c); e.vie = 1.4; return 0.11; }
            case "plumes" -> { Eclat e = ajouter("plume", x + h(40), y - 10, h(36), -60, 55, "#ffffff"); e.vie = 1.6; return 0.07; }
            case "confettis" -> { for (int k = 0; k < 2; k++) { Eclat e = ajouter("", x + h(44), y - 4, h(60), -100 - Math.random() * 50, 200, new String[] { "#ff5a4a", "#ffe060", "#5af08a", "#6ac8ff" }[(int) (Math.random() * 4)]); e.taille = 3; e.vie = 1.3; } return 0.04; }
            case "etincelles" -> { for (int k = 0; k < 2; k++) ajouter("", x + h(8), y - 6, h(90), -40 - Math.random() * 110, 260, Math.random() < 0.5 ? "#fff0a0" : "#ffa030"); return 0.03; }
            case "eclairs" -> { Eclat e = ajouter("eclair", x + h(30), y + h(20), 0, 0, 0, "#bff4ff"); e.vie = 0.14; e.taille = 26; return 0.06; }
            case "ondes" -> { Eclat e = ajouter("onde", x, y, 0, 0, 0, c); e.vie = 0.7; e.taille = 60; return 0.24; }
            case "jet" -> { for (int k = 0; k < 4; k++) { Eclat e = ajouter("rond", x + 6, y - 34, 130 + Math.random() * 90, -20 + h(46), 40, "#ffffff"); e.taille = 5; e.vie = 0.7; } return 0.02; }
            case "souffle" -> { Eclat e = ajouter("trait", x + 22, y - 4 + h(12), 190, h(12), 0, "#ffffff"); e.taille = 14; e.vie = 0.45; return 0.04; }
            case "eau" -> { for (int k = 0; k < 2; k++) ajouter("", x + h(14), y - 10, h(70), -110 - Math.random() * 60, 320, c).taille = 3; return 0.03; }
            case "feuilles" -> { Eclat e = ajouter("plume", x + h(14), y - 4, h(60), -80 - Math.random() * 40, 90, c); e.vie = 1.4; return 0.05; }
            case "tir" -> {
                s.fin = 0;
                ajouter("flamme", x + 60, y - 2, 0, 0, 0, "#fff0a0").vie = 0.22;
                for (int k = 0; k < 6; k++) { Eclat e = ajouter("rond", x + 62, y - 4, 20 + Math.random() * 50, -20 - Math.random() * 30, 0, "#c8c8c8"); e.taille = 4; e.vie = 1; }
                for (int k = 0; k < 8; k++) ajouter("", x + 62, y - 4, 60 + Math.random() * 120, h(50), 0, k % 2 == 0 ? "#fff0a0" : "#ffa030").vie = 0.25; Eclat e = ajouter("", x, y - 6, -40, -120, 380, "#ffd23c"); e.taille = 4; e.vie = 0.9;
                return 1;
            }
            case "etoiles" -> { s.fin = 0; for (int k = 0; k < 7; k++) { Eclat e = ajouter("etoile", x, y, Math.cos(k * 0.9) * 80, Math.sin(k * 0.9) * 80, 0, "#ffe060"); e.vie = 0.55; } return 1; }
            case "faisceau" -> { s.fin = 0; Eclat e = ajouter("faisceau", x, y - 30, 0, 0, 0, "#fff6c0"); e.vie = 2.6; return 1; }
            case "halo" -> { Eclat e = ajouter("halo", x, y, 0, 0, 0, c); e.vie = 0.3; e.taille = 40; return 0.16 + Math.random() * 0.12; }
            default -> { return 1; }
        }
    }

    /* ---------- Dessiner ---------- */
    /** nuit : la couleur du moment, à poser sur les images (null : on les laisse telles quelles). */
    void gestes(Graphics2D g, Color nuit) {
        var avant = g.getTransform();
        for (Geste q : gestes) {
            if (q.dessous != null) image(g, q.dessous, q.x, q.y, q.l, q.h);
        }
        for (Geste q : gestes) {
            double a = Math.clamp((t - q.debut) / q.duree, 0, 1), fin = 1 - a, bas = q.y + q.h, mx = q.x + q.l / 2, onde = Math.sin(a * Math.PI), force = Confort.doux(1);
            BufferedImage i = nuit == null ? q.image : teintee(q.image, nuit);
            switch (q.nom) {
                case "balance" -> g.rotate(0.24 * Math.sin(a * 6 * Math.PI) * fin, mx, q.y);
                case "saut" -> { g.translate(0, -20 * Math.abs(Math.sin(a * 2.5 * Math.PI)) * fin); g.rotate(0.16 * Math.sin(a * 5 * Math.PI) * fin, mx, bas); }
                case "tremble" -> { g.translate(Math.round(3 * force * Math.sin(t * 75) * fin), 0); }
                case "sonne" -> { g.translate(0, -6 * Math.abs(Math.sin(t * 22)) * fin); g.rotate(0.14 * force * Math.sin(t * 55) * (a < 0.8 ? 1 : 5 * fin), mx, bas); }
                case "culbute" -> g.rotate(0.3 * Math.sin(a * 3 * Math.PI) * fin, a * 3 % 2 < 1 ? q.x + q.l : q.x, bas);
                case "roule" -> g.translate(Math.round(26 * Math.sin(a * 2 * Math.PI) * fin), a * 20 % 2 < 1 ? 0 : -1);
                case "souleve" -> { double haut = a < 0.7 ? 30 * Math.sin(a / 0.7 * Math.PI / 2) : a < 0.8 ? 30 * (1 - (a - 0.7) / 0.1) : 0; g.translate(a > 0.3 && a < 0.7 ? 2 * force * Math.sin(t * 60) : 0, -haut); }
                case "recul" -> { double r = Math.exp(-a * 6) * Math.min(1, a * 20); g.translate(-18 * r, 0); g.rotate(-0.12 * r, q.x, q.y + q.h / 2); }
                case "gonfle" -> { double k = 1 - 0.4 * Math.sin(a * 3 * Math.PI) * fin; g.translate(mx, bas); g.scale(1 + (1 - k) * 0.3, k); g.translate(-mx, -bas); }
                case "tourne" -> { double k = Math.cos(a * 4 * Math.PI); g.translate(mx, -14 * onde); g.scale(Math.abs(k) < 0.08 ? 0.08 : k, 1); g.translate(-mx, 0); }
                case "envol" -> { g.translate(24 * Math.sin(a * 2 * Math.PI), -44 * onde); g.rotate(0.5 * Math.sin(a * 4 * Math.PI) * fin, mx, q.y + q.h / 2); }
                default -> { }
            }
            if (q.nom.equals("vague")) {   // par tranches, comme un drapeau
                int l = i.getWidth(), pas = 2;
                double k = q.l / l;
                for (int u = 0; u < l; u += pas) {
                    int large = Math.min(pas, l - u);
                    double dy = Math.round(7 * onde * Math.sin(a * 5 * Math.PI - u * 0.16)), x = q.x + u * k;
                    g.drawImage(i, (int) Math.round(x), (int) Math.round(q.y + dy), (int) Math.round(x + large * k), (int) Math.round(q.y + dy + q.h), u, 0, u + large, i.getHeight(), null);
                }
            } else image(g, i, q.x, q.y, q.l, q.h);
            g.setTransform(avant);
        }
    }
    static BufferedImage teintee(BufferedImage i, Color c) {
        BufferedImage r = Images.vide(i.getWidth(), i.getHeight());
        Graphics2D g = r.createGraphics();
        g.drawImage(i, 0, 0, null);
        g.setComposite(AlphaComposite.SrcAtop);
        g.setColor(c);
        g.fillRect(0, 0, i.getWidth(), i.getHeight());
        g.dispose();
        return r;
    }

    void eclats(Graphics2D g) {
        for (Eclat e : eclats) {
            double a = e.age / e.vie, x = Math.round(e.x), y = Math.round(e.y), s = Math.sin(e.age * 9 + e.phase);
            alpha(g, Math.min(1, 2 * (1 - a)));
            couleur(g, e.couleur);
            switch (e.forme) {
                case "rond" -> { alpha(g, 0.6 * (1 - a)); double r = e.taille * (0.7 + a); ovale(g, x, y, r, r); }
                case "bulle" -> { trait(g, 1.5); g.draw(new java.awt.geom.Ellipse2D.Double(x + 2 * s - e.taille, y - e.taille, 2 * e.taille, 2 * e.taille)); }
                case "note" -> { double u = x + 3 * s; rect(g, u, y, 4, 3); rect(g, u + 3, y - 8, 1.5, 9); rect(g, u + 3, y - 8, 5, 2); }
                case "coeur" -> motif(g, x + 2 * s, y, "-4,-2,3,3,ff5a8a 1,-2,3,3,ff5a8a -4,0,8,2,ff5a8a -3,2,6,2,ff5a8a -1,4,2,2,ff5a8a");
                case "papier" -> rect(g, x, y, 2 + 6 * Math.abs(s), 9);
                case "plume" -> rect(g, x + 5 * s, y, 5, 2 + (s > 0 ? 1 : 0));
                case "trait" -> { alpha(g, 0.7 * (1 - a)); rect(g, x, y, e.taille, 1.5); }
                case "etoile" -> { rect(g, x - 5, y - 1, 10, 2); rect(g, x - 1, y - 5, 2, 10); }
                case "onde" -> { alpha(g, 0.7 * (1 - a)); trait(g, 2); double r = 8 + e.taille * a; g.draw(new java.awt.geom.Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r)); }
                case "halo" -> {
                    Color c = Color.decode(e.couleur);
                    g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) e.taille, new float[] { 0, 1 }, new Color[] { new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (Confort.doux(150) * (1 - a))), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0) }));
                    alpha(g, 1);
                    ovale(g, x, y, e.taille, e.taille);
                }
                case "flamme" -> { alpha(g, 1); double r = 20 * (1 - a); rect(g, x, y - r / 4, r * 1.5, r / 2, "#ffa030"); rect(g, x, y - r / 2, r / 2, r, "#ffd23c"); rect(g, x, y - r / 6, r, r / 3, "#fff6c0"); }
                case "faisceau" -> {   // le projecteur de la tour balaie le champ
                    double u = 0.55 * Math.sin(a * 2 * Math.PI);
                    alpha(g, 0.3 * Math.sin(a * Math.PI));
                    var p = new java.awt.geom.Path2D.Double();
                    p.moveTo(x, y); p.lineTo(x + 520 * Math.cos(u - 0.09), y + 520 * Math.sin(u - 0.09)); p.lineTo(x + 520 * Math.cos(u + 0.09), y + 520 * Math.sin(u + 0.09)); p.closePath();
                    g.fill(p);
                }
                case "eclair" -> { trait(g, 2); double u = e.phase; ligne(g, x, y, x + e.taille * 0.35 * Math.cos(u), y + e.taille * 0.35 * Math.sin(u), x + e.taille * 0.6 * Math.cos(u + 0.7), y + e.taille * 0.6 * Math.sin(u + 0.7), x + e.taille * Math.cos(u + 0.1), y + e.taille * Math.sin(u + 0.1)); }
                default -> rect(g, x, y, e.taille, e.taille);
            }
        }
        alpha(g, 1);
    }
}
