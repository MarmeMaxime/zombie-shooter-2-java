package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Boite;
import jeu.base.Langue;
import jeu.base.Monde;
import jeu.base.Photos;
import jeu.commandes.Manette;
import jeu.monstres.Monstre;
import jeu.partie.Partie;
import jeu.progression.Fiche;

/** « Revoir » : les dernières secondes d'une partie, gardées en petites images et rejouées depuis l'écran de fin.
 *  Rien ne va sur le disque, et la partie n'en sait rien : on ne fait que la dessiner une fois de plus. */
final class Revoir {
    static final int PAR_SECONDE = 24, HAUT = 300;
    private static final double DUREE = 4, LENT = 0.4, FIN_LENTE = 1, TENUE = 1.3;
    private static final int NOMBRE = (int) (DUREE * PAR_SECONDE);
    /** Les images servent d'une partie à l'autre ; de retour au menu, on les rend. */
    private static BufferedImage[] images;

    private static final class Vue { double t; Monstre[] qui = new Monstre[0]; double[] ou = new double[0]; int n; }
    private final Partie p;
    private final Vue[] vues = new Vue[NOMBRE];
    private final BufferedImage[] miennes;
    private int suivante, prises;
    private double derniere = -9;
    // Pendant qu'on regarde
    private double t, tenue;
    private boolean gardee;

    Revoir(Partie p) {
        this.p = p;
        if (images == null) images = new BufferedImage[NOMBRE];
        miennes = images;
        for (int i = 0; i < NOMBRE; i++) vues[i] = new Vue();
    }
    static void rendre() { images = null; }
    boolean possible() { return prises > PAR_SECONDE / 2 && miennes == images; }

    /* ---------- Pendant la partie ---------- */
    void prendre() {
        if (miennes != images || p.horloge - derniere < 1.0 / PAR_SECONDE - 0.002) return;
        derniere = p.horloge;
        double k = HAUT / Monde.HAUTEUR;
        int l = (int) Math.ceil(Monde.largeur * k);
        BufferedImage img = miennes[suivante];
        if (img == null || img.getWidth() != l) img = miennes[suivante] = new BufferedImage(l, HAUT, BufferedImage.TYPE_USHORT_565_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.scale(k, k);
            p.dessiner(g);
        } finally { g.dispose(); }
        noter(vues[suivante]);
        suivante = (suivante + 1) % NOMBRE;
        prises = Math.min(NOMBRE, prises + 1);
    }
    /** Où est chaque monstre : on ne sait pas encore lequel sera le bon. */
    private void noter(Vue v) {
        v.t = p.horloge;
        int n = p.monstres.size();
        if (v.qui.length < n) { v.qui = new Monstre[n + 8]; v.ou = new double[4 * (n + 8)]; }
        boolean miroir = p.scenario != null && p.scenario.miroir();
        for (int i = 0; i < n; i++) {
            Monstre z = p.monstres.get(i);
            Boite b = z.silhouette();
            v.qui[i] = z;
            v.ou[4 * i] = miroir ? Monde.largeur - b.x() - b.l() : b.x(); v.ou[4 * i + 1] = b.y(); v.ou[4 * i + 2] = b.l(); v.ou[4 * i + 3] = b.h();
        }
        for (int i = n; i < v.n; i++) v.qui[i] = null;
        v.n = n;
    }

    /* ---------- À l'écran de fin ---------- */
    void lancer() { t = Math.max(debut(), fin() - DUREE); tenue = 0; }
    private int rang(int i) { return (suivante - prises + i + NOMBRE) % NOMBRE; }
    private double debut() { return vues[rang(0)].t; }
    private double fin() { return vues[rang(prises - 1)].t; }
    private boolean lent() { return t > fin() - FIN_LENTE; }
    /** Une image de plus ; rend false quand c'est fini. */
    boolean maj(double dt) {
        if (t < fin()) t = Math.min(fin(), t + dt * (lent() ? LENT : 1)); else tenue += dt;
        return tenue < TENUE;
    }
    void dessiner(Graphics2D g) { dessiner(g, t); }
    private void dessiner(Graphics2D g, double t) {
        int i = 0;
        while (i < prises - 1 && vues[rang(i + 1)].t <= t + 1e-6) i++;
        BufferedImage img = miennes[rang(i)];
        double l = img.getWidth() * Monde.HAUTEUR / HAUT, x = (Monde.largeur - l) / 2;
        rect(g, 0, 0, Monde.largeur + 1, Monde.HAUTEUR, "#000000");
        image(g, img, x, 0, l, Monde.HAUTEUR);
        if (p.fatal == null || p.fatal.monstre() == null || t <= fin() - FIN_LENTE) return;
        Vue v = vues[rang(i)];
        for (int k = 0; k < v.n; k++) if (v.qui[k] == p.fatal.monstre() && v.ou[4 * k + 2] > 0) {
            double cx = x + v.ou[4 * k] + v.ou[4 * k + 2] / 2, cy = v.ou[4 * k + 1] + v.ou[4 * k + 3] / 2, rx = v.ou[4 * k + 2] / 2 + 12, ry = v.ou[4 * k + 3] / 2 + 12;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            couleur(g, "#000000"); contour(g, cx, cy, rx, ry, 6);
            couleur(g, Ui.ROUGE); contour(g, cx, cy, rx, ry, 3);
        }
    }
    /** La scène en image animée, dans le dossier des photos : douze images par seconde, puis toutes celles du ralenti. */
    void garder(Fenetre f) {
        if (gardee) return;
        gardee = true;
        List<BufferedImage> scene = new ArrayList<>();
        List<Integer> durees = new ArrayList<>();
        BufferedImage modele = miennes[rang(prises - 1)];
        double k = HAUT / Monde.HAUTEUR, pas;
        for (double q = debut(); ; q += pas) {
            boolean lent = q > fin() - FIN_LENTE, bout = q >= fin();
            pas = lent ? 1.0 / PAR_SECONDE : 2.0 / PAR_SECONDE;
            q = Math.min(q, fin());
            BufferedImage img = new BufferedImage(modele.getWidth(), HAUT, BufferedImage.TYPE_USHORT_565_RGB);
            Graphics2D g = img.createGraphics();
            try {
                g.scale(k, k);
                dessiner(g, q);
                if (lent && !cause().isEmpty()) {
                    rect(g, 0, 0, Monde.largeur + 1, 34, "#1c1614");
                    texte(g, Langue.traduire("Coup fatal :") + " " + Langue.traduire(cause()), Monde.largeur / 2, 23, police(17, true, 0), Ui.BLANC, 0, null);
                }
            } finally { g.dispose(); }
            scene.add(img);
            durees.add(bout ? 150 : (int) Math.round(100 * pas / (lent ? LENT : 1)));
            if (bout) break;
        }
        f.garder(() -> Photos.ecrire(scene, durees), "Scène enregistrée : ", "Scène impossible à enregistrer");
    }
    /** Ce qui a pris la dernière vie, ou rien. */
    private String cause() { return p.fatal == null ? "" : p.fatal.train() ? "Le train fantôme" : p.fatal.explosion() ? "L'explosion" : p.fatal.espece() != null ? Fiche.nom(p.fatal.espece()) : ""; }
    void dessiner(Ui ui, Runnable garder) {
        String cause = lent() ? cause() : "";
        ui.g.setColor(new Color(0, 0, 0, 175));
        rect(ui.g, 0, 0, ui.l, 38);
        rect(ui.g, 0, ui.h - 20, ui.l, 20);
        if (cause.isEmpty()) ui.texte("REVOIR", ui.cx(), 25, 15, true, Ui.ROUGE); else ui.morceaux(ui.cx(), 26, 19, true, "Coup fatal : ", Ui.GRIS, cause, Ui.BLANC);
        ui.texte("Une touche pour passer", ui.cx(), ui.h - 6, 11, false, "#bbbbbb");
        if (gardee) ui.droite("Scène gardée", ui.l - 12, 24, 12, true, Ui.OR);
        else ui.bouton("GARDER", Manette.sert ? "Y" : "G", ui.l - 118, 6, 110, 26, 12.5, Ui.Style.CONTOUR, garder);
    }
}
