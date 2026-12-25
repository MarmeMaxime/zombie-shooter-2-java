package jeu.campagne;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import jeu.base.Confort;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.monstres.Candidat;
import jeu.monstres.Espece;
import jeu.partie.Nuit;
import jeu.partie.Orateur;
import jeu.partie.Partie;
import jeu.persos.Perso;

/** Le chapitre 4 : la centrale, l'éboulement, la préfecture, l'entrepôt et la salle des fêtes. */
final class LieuxLassie {
    private LieuxLassie() { }

    private static void ombre(Graphics2D g, double x, double y) { teinte(g, 0x140E0A, 0.33); rect(g, x + 18, y + 60, 30, 4); }
    private static void rond(Graphics2D g, double x, double y, double r) { ovale(g, x, y, r, r); }
    private static double doux(double f) { f = Monde.borner(f, 0, 1); return f * f * (3 - 2 * f); }
    /** Une image de 64 sur 64, retournée ou non. */
    private static void figure(Graphics2D g, BufferedImage img, double x, double y, double cote, boolean retournee) {
        if (retournee) g.drawImage(img, new AffineTransform(-cote / img.getWidth(), 0, 0, cote / img.getHeight(), x + cote, y), null); else image(g, img, x, y, cote, cote);
    }
    private static void quad(Graphics2D g, double x0, double y0, double cx, double cy, double x1, double y1) { g.draw(new QuadCurve2D.Double(x0, y0, cx, cy, x1, y1)); }

    /* ---------- Devant la centrale ---------- */
    static void centrale(Graphics2D g, double l, double t, EcranScene s) {
        double xG = Math.round(l * 0.5) + 6;   // Odette tient à gauche de la bulle
        Decors.route(g, 0, l);
        Decors.centrale(g, xG - Decors.GRILLAGE, t);
        ombre(g, xG - 196, 186);
        Decors.perso(g, s.perso, false, xG - 196, 186 - s.saute(Orateur.valueOf(s.perso.name())), false, t);
        ombre(g, xG - 70, 182);
        figure(g, Images.une("campagne/odette/" + (s.bouche(Orateur.ODETTE) ? "parle" : "repos")), xG - 70, 182 + Math.round((Math.sin(t * 1.4) + 1) / 2), 64, true);
        double la = s.depuis("lassie"), e = s.depuis("etincelle") / 0.9;
        if (la < 0) return;
        double a = Math.min(1, la / 2.2), x = Math.round(xG + 150 - 282 * a);   // elle sort par l'allée
        ombre(g, x, 200);
        Decors.perso(g, Perso.LASSIE, a < 1, x, 200 - s.saute(Orateur.LASSIE), true, t);
        if (e < 0 || e >= 1) return;
        double[] p = new double[12];
        p[0] = x + 8; p[1] = 228;
        for (int k = 0; k < 5; k++) { p[2 * k + 2] = p[2 * k] - 4; p[2 * k + 3] = p[2 * k + 1] + (k % 2 == 1 ? 4 : -4) * Math.random(); }
        couleur(g, "#bfe8ff"); trait(g, 1.5); alpha(g, 1 - e); ligne(g, p); alpha(g, 1);
    }

    /* ---------- L'éboulement ---------- */
    private record Roche(double dx, double dy, double rx, double ry, int teinte, boolean reste, double vx, double vy) { }
    private static final String[][] TEINTES = { { "#7a6a5a", "#9a8a76", "#5a4c40" }, { "#8a7660", "#a8927a", "#64543e" }, { "#6a6058", "#8a8078", "#4a4440" }, { "#947c62", "#b09878", "#6a5844" } };
    private static final List<Roche> ROCHES = roches();
    private static List<Roche> roches() {
        Random r = new Random(4242);
        List<Roche> l = new ArrayList<>();
        for (int i = 0; i < 46; i++) l.add(new Roche(Math.cos(r.nextDouble() * Math.PI) * Math.sqrt(r.nextDouble()) * 70 - 10, (r.nextDouble() - 0.5) * 250, 10 + r.nextDouble() * 16, 8 + r.nextDouble() * 11,
            r.nextInt(4), r.nextDouble() < 0.3, (r.nextDouble() - 0.3) * 260, -80 - r.nextDouble() * 200));
        l.sort(Comparator.comparingDouble(Roche::dy));
        return l;
    }
    private static void roche(Graphics2D g, double x, double y, double rx, double ry, int k) {
        String[] c = TEINTES[k];
        teinte(g, 0x14100C, 0.35); ovale(g, x + 4, y + 4, rx, ry);
        couleur(g, c[2]); ovale(g, x, y + 1, rx, ry);
        couleur(g, c[0]); ovale(g, x - 1, y - 1, rx * 0.9, ry * 0.85);
        couleur(g, c[1]); ovale(g, x - rx * 0.3, y - ry * 0.35, rx * 0.4, ry * 0.3);
        pave(g, x + rx * 0.1, Math.round(y - ry * 0.2), Math.max(1, Math.round(rx * 0.4)), 1, c[2]);
    }
    /** La charge de Mira, le sol qui se fend, et Lassie qui tombe dans le trou. */
    static void eboulement(Graphics2D g, double l, double t, EcranScene s) {
        double boum = s.depuis("boum"), fissure = s.depuis("fissure"), chute = s.depuis("chute");
        double xR = Math.round(l * 0.72), yR = 215, xL = Math.round(l * 0.5), yL = 196, xM = Math.round(l * 0.26), yM = 184;
        AffineTransform avant = g.getTransform();
        double tremble = Confort.doux((boum >= 0 && boum < 0.6 ? 5 * (1 - boum / 0.6) : 0) + (fissure >= 0 && chute < 0 ? 1.5 : 0) + (chute >= 0 && chute < 0.8 ? 4 : 0));
        g.translate((Math.random() - 0.5) * tremble, (Math.random() - 0.5) * tremble);
        Decors.route(g, 0, l);
        trait(g, 2);
        for (double[] c : new double[][] { { -40, 34, -20, 150 }, { -30, 40, 6, 170 }, { 30, 36, 50, 140 } }) {   // les câbles arrachés
            couleur(g, "#1a1816"); quad(g, xR + c[0], c[1], xR + c[0] - 20, (c[1] + c[3]) / 2 + 30, xR + c[2], c[3]);
            rect(g, xR + c[2] - 1, c[3] - 1, 3, 3, "#c08040");
        }
        for (Roche p : ROCHES) {
            double k = boum < 0 ? 1 : 0.6;
            if (boum < 0 || p.reste) roche(g, xR + p.dx * (boum < 0 ? 1 : 1.3), yR + p.dy, p.rx * k, p.ry * k, p.teinte);
            else if (boum <= 1.2) roche(g, xR + p.dx + p.vx * boum, yR + p.dy + p.vy * boum + 260 * boum * boum, p.rx * 0.4, p.ry * 0.4, p.teinte);
        }
        if (boum < 0) {   // des bâtons ficelés, un voyant, et le fil jusqu'au détonateur
            for (int k = 0; k < 4; k++) motif(g, xR - 54 + k * 4, yR, "0,-6,3,14,c03028 0,-6,1,14,e06050");
            rect(g, xR - 56, yR, 18, 2, "#2a2a2e");
            rect(g, xR - 48, yR - 9, 3, 3, (int) (t * 3) % 2 == 1 ? "#ff4030" : "#601810");
            couleur(g, "#3a3a3e"); trait(g, 1); quad(g, xR - 46, yR + 8, xR - 80, yR + 30, xM + 60, yM + 54);
        }
        if (fissure >= 0) fentes(g, Math.min(1, fissure / 1.2), xR - 46, yR, xL + 32, yL + 58);
        double trou = chute < 0 ? 0 : Math.min(1, chute / 0.35);
        if (trou > 0) {
            couleur(g, "#5a4630"); ovale(g, xL + 32, yL + 60, 46 * trou + 3, 16 * trou + 2);
            couleur(g, "#0c0806"); ovale(g, xL + 32, yL + 61, 42 * trou, 13 * trou);
        }
        ombre(g, xM, yM);
        Decors.perso(g, Perso.MIRA, false, xM, yM - s.saute(Orateur.MIRA) - (chute >= 0 && chute < 0.4 ? 4 : 0), false, t);
        double descend = chute < 0.15 ? 0 : (chute - 0.15) * (chute - 0.15) * 900;
        if (descend < 80) {
            Shape cadre = g.getClip();
            if (trou > 0) g.clip(new Rectangle2D.Double(0, 0, l, yL + 60)); else ombre(g, xL, yL);
            Decors.perso(g, Perso.LASSIE, false, xL, yL - s.saute(Orateur.LASSIE) + descend, false, t);
            g.setClip(cadre);
        }
        if (boum >= 0) {
            if (boum < 0.15) { teinte(g, 0xFFFAE6, Confort.doux((1 - boum / 0.15) * 0.8)); rect(g, 0, 0, l, 400); }
            double f = boum / 0.5;
            if (f < 1) { teinte(g, 0xFFC850, 1 - f); rond(g, xR - 30, yR, 20 + 70 * f); teinte(g, 0xFF7828, (1 - f) * 0.8); rond(g, xR - 30, yR, 10 + 40 * f); }
            for (int k = 0; k < 14; k++) {
                double age = boum - k * 0.04, d = 20 + age * 30;
                if (age < 0 || age > 5) continue;
                teinte(g, 0x786E64, 0.55 - age * 0.11);
                rond(g, xR - 30 + Math.cos(k * 2.4) * d, yR + Math.sin(k * 2.4) * d * 0.6 - age * 14, 14 + age * 9);
            }
        }
        if (chute >= 0 && chute < 2.5) for (int k = 0; k < 10; k++) {
            double a = -Math.PI * (k + 0.5) / 10, d = 14 + chute * 40;
            teinte(g, 0x96785A, 0.5 - chute * 0.2);
            rond(g, xL + 32 + Math.cos(a) * d * 1.6, yL + 58 + Math.sin(a) * d * 0.6, 6 + chute * 6);
        }
        g.setTransform(avant);
    }
    private static double bruit(double i) { double v = Math.sin(i * 91.7 + 13.3) * 43758.5; return v - Math.floor(v) - 0.5; }
    /** Trois fentes qui filent en zigzag jusque sous les pieds de Lassie. */
    private static void fentes(Graphics2D g, double long_, double x0, double y0, double x1, double y1) {
        double[][] trois = { { -6, -8 }, { 10, 6 }, { 26, 20 } };
        for (int k = 0; k < 3; k++) {
            double ya = y0 + trois[k][0], xb = x1 + trois[k][1], yb = y1 + trois[k][1] * 0.3;
            int fin = (int) Math.ceil(16 * long_);
            for (int c = 0; c < 2; c++) {
                double[] p = new double[2 * fin + 2];
                p[0] = x0; p[1] = ya + 1 - c;
                for (int i = 1; i <= fin; i++) { double f = i / 16.0; p[2 * i] = x0 + (xb - x0) * f + bruit(i * 3 + k) * 3; p[2 * i + 1] = ya + (yb - ya) * f + (i == 16 ? 0 : bruit(i + k * 20) * 10) + 1 - c; }
                if (c == 0) teinte(g, 0xFFE6C8, 0.25); else couleur(g, "#140e0a");
                trait(g, 1 + c);
                if (fin > 0) ligne(g, p);
            }
            if (long_ <= 0.6) continue;
            double xm = (x0 + xb) / 2, ym = (ya + yb) / 2, sens = k == 0 ? -1 : 1;
            trait(g, 1); ligne(g, xm, ym, xm - 8, ym + 9 * sens, xm - 14, ym + 11 * sens);
        }
    }

    /* ---------- La préfecture ---------- */
    private record Fige(boolean emeutier, double part, double y, int image) { }
    private static final Fige[] FIGES = { new Fige(false, 0.72, 92, 0), new Fige(true, 0.43, 100, 0), new Fige(true, 0.5, 126, 3), new Fige(false, 0.74, 126, 4), new Fige(false, 0.72, 162, 8), new Fige(true, 0.44, 164, 2),
        new Fige(true, 0.53, 196, 5), new Fige(false, 0.74, 198, 2), new Fige(true, 0.46, 226, 1), new Fige(false, 0.72, 234, 6), new Fige(true, 0.54, 256, 4), new Fige(false, 0.75, 268, 10), new Fige(true, 0.42, 270, 2) };
    /** La foule et la police, figées face à face ; à la sortie, la place rallumée et la cartouche. */
    static void prefecture(Graphics2D g, double l, double t, EcranScene s) {
        boolean allume = s.d.a("allume");
        double regard = s.depuis("regard"), reveil = s.depuis("reveil"), lumieres = s.depuis("lumieres"), ramasse = s.depuis("ramasse"), ondes = s.depuis("ondes");
        double w = Math.max(Math.round(l), 800), xL = allume ? Math.round(w * 0.53) : 150, yL = 190, f = doux(regard / 2.4);
        AffineTransform avant = g.getTransform();
        g.translate(-Math.round(Monde.borner(allume ? xL + 90 - l / 2 : (w - l) * f, 0, w - l)), 0);
        Partie.dessinerDecor(g, "prefecture", w);
        List<double[]> lampes = new ArrayList<>(), yeux = new ArrayList<>();
        lampes.add(new double[] { xL + 32, yL + 34, 110, 0.95 });
        for (int i = 0; i < Decors.REVERBERES.length && allume; i++) if (i < 6 || lumieres > (i - 5) * 0.4) {
            Decors.reverbere(g, w, i);
            lampes.add(new double[] { w * Decors.REVERBERES[i][0], Decors.REVERBERES[i][1] + 8, 170, 0.9 });
        }
        for (int k = 0; k < FIGES.length && !allume; k++) {   // à leur réveil, tous se tournent vers Lassie
            Fige z = FIGES[k];
            boolean vu = reveil > 0.15 + k * 0.37 % 0.9;
            double x = Math.round(w * z.part);
            ombre(g, x, z.y);
            figure(g, (z.emeutier ? Espece.EMEUTIER : Espece.EMEUTE).marche[z.image], x, z.y + (vu ? Math.round(Math.sin(t * 5 + k)) : 0), 64, z.emeutier && !vu);
            if (vu) yeux.add(z.emeutier ? new double[] { x + 28, z.y + 8 } : new double[] { x + 25, z.y + 14 });
        }
        double baisse = ramasse >= 0 && ramasse < 0.7 ? Math.round(Math.sin(ramasse / 0.7 * Math.PI) * 9) : 0;
        ombre(g, xL, yL);
        Decors.perso(g, Perso.LASSIE, false, xL, yL + baisse - s.saute(Orateur.LASSIE), !allume && regard < 0, t);
        if (allume) {   // par terre, puis dans sa main
            boolean main = ramasse > 0.35;
            AffineTransform ici = g.getTransform();
            g.translate(xL + (main ? 54 : 66), main ? yL + 32 + baisse : yL + 60);
            g.rotate(main ? Math.sin(t * 1.5) * 0.4 - 0.5 : 0.3);
            motif(g, 0, 0, "-7,-4,14,8,2a2e2a -6,-3,12,6,8a9488 -6,-3,12,1,b0b8ac 2,-2,1,1,e8ece0 3,-1,1,1,e8ece0 2,0,1,1,e8ece0 4,1,1,1,e8ece0");
            rect(g, -3, -3, 3, 6, (int) (t * 2) % 2 == 1 ? "#c8ff90" : "#6fa040");
            g.setTransform(ici);
        }
        if (f > 0) lampes.add(new double[] { w * 0.6, 200, 320, 0.75 * f });   // ses yeux s'habituent au noir
        Nuit.voile(g, w, allume ? 0.6 : 0.86, lampes);
        for (double[] o : yeux) rect(g, o[0], o[1], 2, 2, "#ffe070");
        if (ondes >= 0 && ondes < 3) Decors.ondes(g, w, ondes, Math.min(1, 3 - ondes));
        g.setTransform(avant);
    }

    /* ---------- L'entrepôt ---------- */
    /** Brutus entre par le mur ; le registre, puis l'étiquette collée sous une caisse. */
    static void entrepot(Graphics2D g, double l, double t, EcranScene s) {
        double mur = s.depuis("mur"), registre = s.depuis("registre"), etiquette = s.depuis("etiquette"), appel = s.depuis("appel");
        double w = Math.max(Math.round(l), 800), xL = 44, yL = 128, xB = 106;
        AffineTransform avant = g.getTransform();
        if (mur >= 0 && mur < 0.5) g.translate(Math.round(Math.sin(mur * 60) * 3 * (1 - mur * 2)), 0);
        Partie.dessinerDecor(g, "entrepot", w);
        for (int k = 0; k < 3; k++) Decors.tapis(g, w, k, t * 50, "#60e070");
        Decors.pile(g, 6);
        motif(g, 0, 0, "4,153,31,80,16181b 6,155,24,76,e8c878 6,200,24,12,8a6a42 6,200,24,2,b08a58 10,196,9,5,f4f0e4 22,190,6,4,2c7a4a 23,194,4,3,fff8d0");
        Path2D lueur = new Path2D.Double();
        lueur.moveTo(34, 160); lueur.lineTo(150, 150); lueur.lineTo(150, 246); lueur.lineTo(34, 232);
        teinte(g, 0xFFE090, 0.16); g.fill(lueur);
        Decors.murBrutus(g, mur < 0 ? 0.28 : Math.min(1, 0.4 + mur * 4), mur < 0 ? 0 : Math.max(0, 0.5 - mur));
        if (mur >= 0.1) {
            double f = (mur - 0.1) / 1.5, k = doux(f), saut = s.saute(Orateur.BRUTUS), x = Math.round(Decors.MUR - 32 - (Decors.MUR - 32 - xB) * k), y = Math.round(10 + (yL - 12) * k);
            ombre(g, x, y);
            Decors.perso(g, Perso.BRUTUS, f < 1, x, y - saut, true, t);
            for (int i = 0; i < 7; i++) rect(g, x + 22 + i * 11 % 22, y + 16 + i * 5 % 9 - saut, 2, 1, "#ece4dc");   // le plâtre sur ses épaules
        }
        if (mur >= 0 && mur < 2.6) for (int k = 0; k < 16; k++) {
            double a = 0.2 + k * 0.18, v = 60 + k * 31 % 70;
            if (mur < 0.7) pave(g, Decors.MUR + Math.cos(a) * v * mur, 38 + Math.sin(a) * v * 0.5 * mur + 130 * mur * mur, 9, 5, k % 2 == 1 ? "#95594d" : "#b87a68");
            teinte(g, 0xE0D4CA, 0.5 - mur * 0.2);
            rond(g, Decors.MUR + Math.cos(k * 2.1) * (14 + mur * 30), 44 + Math.sin(k * 1.4) * (12 + mur * 14), 9 + mur * 8);
        }
        double saut = s.saute(Orateur.LASSIE);
        ombre(g, xL, yL);
        Decors.perso(g, Perso.LASSIE, false, xL, yL - saut, false, t);
        if (registre >= 0 && etiquette < 0) motif(g, xL + 44, yL + 29 - saut + Math.round(Math.max(0, 1 - registre * 3) * 10),
            "-1,-1,24,16,3a2416 0,0,11,13,f4ecd8 11,0,11,13,e8dec6 11,0,1,13,a89878 2,2,7,1,6a6456 2,4,6,1,6a6456 2,6,7,1,6a6456 2,8,5,1,6a6456 13,2,7,1,6a6456 13,4,6,1,6a6456 13,8,5,1,2a50c8 19,7,2,2,2a50c8");
        if (etiquette >= 0) {
            double f = Math.min(1, etiquette * 3);
            teinte(g, 0x0A0C0E, 0.4); rect(g, 92, 226, 42, 5);
            AffineTransform ici = g.getTransform();
            g.translate(110, 210 - Math.round(Math.sin(f * Math.PI) * 14));
            g.rotate((1 - f) * 1.5);
            motif(g, 0, 0, "-20,-20,40,40,4e3418 -19,-19,38,38,a87a44 -19,-10,38,1,7a5528 -19,0,38,1,7a5528 -19,10,38,1,7a5528 -19,-19,38,1,dcb47a -20,-20,6,6,5c646c 14,-20,6,6,5c646c -20,14,6,6,5c646c 14,14,6,6,5c646c "
                + "-15,-12,30,24,8a6234 -14,-13,28,24,f4eedc -14,-13,28,5,c8382c -12,-11,3,1,f8f0e4 -8,-11,6,1,f8f0e4 -1,-11,9,1,f8f0e4 -12,-5,7,1,4a463e -4,-5,5,1,4a463e -12,-2,6,1,4a463e -5,-2,7,1,4a463e "
                + "5,-5,6,5,d83a2c 6,-6,4,7,d83a2c 7,1,2,3,d83a2c 7,-4,2,2,f4eedc -2,4,2,2,2e1a0c");
            for (int dx : new int[] { -12, -7 }) for (int k = 0; k < 3; k++) { rect(g, dx + k, 3 + k, 1, 1, "#2e1a0c"); rect(g, dx + k, 7 - k, 1, 1); }
            g.setTransform(ici);
        }
        if (appel >= 0) {
            double x = xL + 46, y = yL + 16;
            motif(g, x, y, "0,0,8,13,1c2024 6,-8,1,8,1c2024 1,1,6,4,6a7278");
            rect(g, x + 1, y + 7, 2, 2, (int) (t * 6) % 2 == 1 ? "#ff5040" : "#601810");
            for (int k = 0; k < 7; k++) { double h = 2 + Math.abs(Math.sin(t * 17 + k * 2.4)) * 9; pave(g, x + 13 + k * 3, y + 5 - h / 2, 2, Math.round(h), "#c8d4dc"); }
        }
        g.setTransform(avant);
    }

    /* ---------- La salle des fêtes ---------- */
    private static final Fige[] PUBLIC = { new Fige(false, 0.5, 70, 0), new Fige(true, 0.66, 72, 1), new Fige(false, 0.58, 88, 2), new Fige(false, 0.74, 90, 1), new Fige(false, 0.53, 128, 3), new Fige(false, 0.69, 130, 0),
        new Fige(true, 0.61, 142, 4), new Fige(false, 0.75, 152, 2), new Fige(false, 0.5, 182, 1), new Fige(true, 0.67, 190, 2), new Fige(false, 0.58, 200, 0), new Fige(false, 0.75, 212, 3) };
    /** Le Candidat sur son estrade, devant son public ; à la sortie, il est tombé. */
    static void gala(Graphics2D g, double l, double t, EcranScene s) {
        boolean fin = s.d.a("fin");
        double silence = s.depuis("silence"), livraison = s.depuis("livraison"), plan = s.depuis("plan"), bordereau = s.depuis("bordereau"), eteint = s.depuis("eteint"), reveil = s.depuis("reveil");
        double w = Math.max(Math.round(l), 800), xE = w - Decors.ESTRADE, xL = fin ? xE - 70 : 40, yL = fin ? 150 : 172, saut = s.saute(Orateur.LASSIE);
        AffineTransform avant = g.getTransform();
        g.translate(-Math.round(Math.max(0, w - l / 2 - (fin ? 130 : 0)) * (fin ? 1 : doux(s.depuis("regard") / 2.6))), 0);
        Partie.dessinerDecor(g, "gala", w);
        for (int k = 0; k * 14 < l; k++) motif(g, w + k * 14, 0, "0,0,14,400,6a1420 0,0,5,400,8a1c2c 12,0,2,400,3e0a12");   // le rideau
        rect(g, w, 0, 3, 400, "#d8a838");
        if (eteint < 0) Decors.neonGala(g, w, t);
        if (s.parle(Orateur.SONO)) {
            couleur(g, "#ffe890"); trait(g, 2);
            for (int y : new int[] { 111, 329 }) for (int k = 0; k < 3; k++) { double r = (t * 34 + k * 15) % 45 + 8; alpha(g, 0.7 * (1 - r / 54)); Decors.demiCercle(g, xE + 48, y, r, 108); }
            alpha(g, 1);
        }
        List<double[]> yeux = new ArrayList<>();
        if (!fin) {
            Path2D f = new Path2D.Double();
            f.moveTo(xE + 60, 0); f.lineTo(xE + 74, 0); f.lineTo(xE + 116, 236); f.lineTo(xE + 4, 236);
            teinte(g, 0xFFF0C0, 0.1 + 0.02 * Math.sin(t * 2)); g.fill(f);
            teinte(g, 0x140806, 0.4); rect(g, xE + 34, 232, 60, 6);
            image(g, reveil >= 0 ? Candidat.DISCOURS[(int) (t * 4) % 4] : Espece.CANDIDAT.marche[0], xE - 2, 112, 128, 128);
            for (int k = 0; k < PUBLIC.length; k++) {
                Fige z = PUBLIC[k];
                boolean vu = reveil > 0.1 + k * 0.37 % 0.9;
                double x = Math.round(w * z.part);
                ombre(g, x, z.y);
                figure(g, (z.emeutier ? Espece.EMEUTIER : Espece.NORMAL).marche[z.image], x, z.y + (vu ? Math.round(Math.sin(t * 5 + k)) : 0), 64, !vu);
                if (vu) yeux.add(new double[] { x + (z.emeutier ? 28 : 24), z.y + (z.emeutier ? 8 : 12) });
            }
        } else {
            teinte(g, 0x140806, 0.4); rect(g, xE - 190, 248, 116, 7);
            AffineTransform ici = g.getTransform();
            g.translate(xE - 190, 296); g.rotate(-Math.PI / 2);
            image(g, Espece.CANDIDAT.marche[0], 0, 0, 110, 110);
            g.setTransform(ici);
            if (livraison >= 0) caisses(g, livraison / 1.8, bordereau, xE, t, s);
        }
        ombre(g, xL, yL);
        Decors.perso(g, Perso.LASSIE, false, xL, yL - saut, fin && livraison >= 0, t);
        if (silence >= 0 && silence < 0.5) Decors.arc(g, xL + 46, yL + 30, xE + 50, 110, t, 1 - silence * 2);
        if (eteint >= 0 && eteint < 0.5) Decors.arc(g, xL + 20, yL + 30, w * Decors.BOITIERS[1][0] + 13, Decors.BOITIERS[1][1], t, 1 - eteint * 2);
        if (plan >= 0 && bordereau < 0) {   // la feuille trouvée sous le discours
            double x = xL - 4, y = yL + 26 - saut + Math.round(Math.max(0, 1 - plan * 3) * 10);
            motif(g, x, y, "-1,-1,18,23,5a4c38 0,0,16,21,f6f0dc");
            for (int k = 0; k < 4; k++) { rect(g, x + 2, y + 3 + k * 4, 1, 2, "#c8382c"); rect(g, x + 5, y + 3 + k * 4, 8 - k % 2 * 2, 1, "#2a3c88"); rect(g, x + 5, y + 5 + k * 4, 5 + k % 3, 1); }
        }
        if (eteint >= 0) Nuit.voile(g, w + l, Math.min(0.9, eteint * 4), List.of(new double[] { xL + 24, yL + 34, 120, 0.95 }));
        for (double[] o : yeux) rect(g, o[0], o[1], 2, 2, "#ffe070");
        g.setTransform(avant);
    }
    /** Brutus apporte les caisses, puis les pose ; le bordereau finit collé sur la pile. */
    private static void caisses(Graphics2D g, double f, double bordereau, double xE, double t, EcranScene s) {
        boolean porte = f < 1;
        double x = Math.round(xE - 480 + 296 * doux(f)), y = 132, cx = porte ? x + 36 : x + 62, cy = porte ? y + 14 + Math.round(Math.sin(t * 16)) : y + 40;
        ombre(g, x, y);
        Decors.perso(g, Perso.BRUTUS, porte, x, y - s.saute(Orateur.BRUTUS), false, t);
        if (!porte) { teinte(g, 0x140806, 0.4); rect(g, cx - 2, cy + 18, 50, 4); }
        for (double[] d : new double[][] { { 0, 0 }, { 23, 0 }, { 0, -19 }, { 23, -19 }, { 11, -38 } })
            motif(g, cx + d[0] * (porte ? 0.5 : 1), cy + d[1], "0,0,22,18,4e3418 1,1,20,16,a87a44 1,1,20,1,dcb47a 1,9,20,1,7a5528 0,0,4,4,5c646c 18,0,4,4,5c646c 9,4,5,5,2e1a0c 10,5,3,3,a87a44");
        if (bordereau > 0.5) motif(g, cx, cy, "14,-12,18,14,f4eedc 14,-12,18,4,c8382c 16,-6,11,1,4a463e 16,-3,8,1,4a463e 24,-3,6,2,2a50c8");
    }
}
