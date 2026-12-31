package jeu.partie;

import static jeu.base.Dessin.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import jeu.base.Confort;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.monstres.Infirmier;
import jeu.monstres.Mineur;
import jeu.monstres.Monstre;
import jeu.persos.Joueur;

/** La nuit à la lampe : tout est noir sauf le faisceau du perso ; les victimes rapportent 50 % de plus. */
public final class Nuit {
    public static final double[][] NEONS_METRO = { { 0.12, 40 }, { 0.38, 40 }, { 0.64, 40 }, { 0.9, 40 }, { 0.25, 362 }, { 0.51, 362 }, { 0.77, 362 } };
    private final Partie p;
    private double niveau, prochaine = Monde.hasard(120, 180), restant;
    private boolean cible, neons;
    private BufferedImage voile;

    Nuit(Partie p) { this.p = p; }

    /** Il fait vraiment noir. */
    public boolean noire() { return niveau > 0.5; }
    /** Elle est là, ou elle vient. */
    boolean tombee() { return cible || niveau > 0; }
    double bonus() { return niveau >= 0.5 && !p.enMission() ? 1.5 : 1; }

    void maj(double dt) {
        if (p.enMission()) { niveau = p.scenario.nuit(); return; }
        if (p.vagues == null && (p.scenario == null || p.scenario.collectif())) {   // Classique et relais : elle vient et repart toute seule, jamais pendant un boss
            if (!cible) { if ((prochaine -= dt) <= 0 && p.boss == null && !p.tempete.active() && p.ageBandeau > 2.5) { restant = 40; p.bandeau("LA NUIT TOMBE"); changer(true); } }
            else if ((restant -= dt) <= 0 || p.boss != null) { prochaine = Monde.hasard(150, 240); p.bandeau("LE JOUR SE LÈVE"); changer(false); }
        }
        niveau = Monde.borner(niveau + (cible ? dt : -dt) / 3, 0, 1);
    }
    private void changer(boolean nuit) {
        if (nuit && !cible) Son.effet("grognementTank");
        cible = nuit;
    }
    /** La console : la nuit tombe, ou le jour se lève. */
    public void basculer() {
        if (cible) prochaine = Monde.hasard(150, 240); else restant = 40;
        p.bandeau(cible ? "LE JOUR SE LÈVE" : "LA NUIT TOMBE");
        changer(!cible);
    }
    /** Mode Vagues : la vague qui commence se joue de jour ou de nuit. */
    public void regler(boolean nuit, boolean metro) { neons = metro; changer(nuit); }
    /** On a changé d'endroit : au métro, il reste les néons. */
    void lieu(boolean metro) { neons = metro; }

    void dessiner(Graphics2D ecran) {
        if (niveau <= 0) return;
        int l = Math.max(1, (int) Math.round(Monde.largeur)), h = (int) Monde.HAUTEUR;
        if (voile == null || voile.getWidth() != l) voile = new BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = voile.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.setColor(new Color(6, 10, 28, (int) (255 * 0.985 * niveau)));
        g.fillRect(0, 0, l, h);
        g.setComposite(AlphaComposite.DstOut);
        boolean coupee = p.sousContrat(Contrat.SANS_LAMPE);   // plus de lampe : juste de quoi deviner où on est
        for (Joueur j : p.joueurs) {   // chacun a sa lampe
            double sens = j.gauche ? -1 : 1, x = j.cx() + sens * (Joueur.CANON_X - Joueur.TAILLE / 2), y = j.y + Joueur.CANON_Y, portee = Monde.largeur * 0.62, ouverture = Math.tan(0.34) * portee;
            Path2D cone = new Path2D.Double();
            cone.moveTo(x, y); cone.lineTo(x + sens * portee, y - ouverture); cone.lineTo(x + sens * portee, y + ouverture); cone.closePath();
            if (coupee) eclairer(g, j.cx(), j.y + 32, 34, 0.3);
            else { g.setPaint(degrade(x, y, portee, 1, 0.7f, 0.85)); g.fill(cone); eclairer(g, j.cx(), j.y + 34, 70, 0.85); }
            if (j.animTir > 0) eclairer(g, x + sens * 30, y, 260, Confort.doux(0.55));
        }
        double[][] lumieres = p.enMission() ? p.scenario.neons() : neons ? NEONS_METRO : null;   // part de la largeur, y, et parfois rayon et force
        if (lumieres != null) for (int i = 0; i < lumieres.length; i++) {
            double[] n = lumieres[i];
            if (Math.sin(p.temps * (3 + i) + i * 7) + Math.sin(p.temps * 11.3 + i * 2) <= 1.5) eclairer(g, n[0] * l, n[1], n.length > 2 ? n[2] : 58, n.length > 3 ? n[3] : 0.55);
        }
        for (Monstre z : p.monstres) {
            if (z instanceof Infirmier i && i.soin > 0) eclairer(g, z.cx(), z.cy(), 90, 0.7);
            if (z instanceof Mineur m && m.marche()) eclairer(g, z.x + m.lampe()[0], z.y + m.lampe()[1], 34, 0.6);
        }
        double[] phare = p.surprises == null ? null : p.surprises.phare();
        if (phare != null) eclairer(g, phare[0], phare[1], 150, 0.9);
        g.dispose();
        image(ecran, voile, 0, 0, Monde.largeur, Monde.HAUTEUR);
        alpha(ecran, niveau);
        for (Monstre z : p.monstres) {   // les yeux brillent dans le noir
            for (int[] o : z.yeux()) {
                double k = z.taille / z.espece.taille, ox = z.x + (z.aLEnvers() ? z.taille - o[0] * k - 2 : o[0] * k), oy = z.y + o[1] * k;
                if (p.fumee.cache(ox, oy)) continue;
                if (coupee) { alpha(ecran, 0.3 * niveau); couleur(ecran, "#ffc040"); ovale(ecran, ox + 1, oy + 1, 6, 6); alpha(ecran, niveau); }
                rect(ecran, Math.round(ox), Math.round(oy), 2, 2, "#ffe070");
            }
            if (z instanceof Infirmier i) image(ecran, i.brassard(), z.aLEnvers() ? z.x + z.taille : z.x, z.y, z.aLEnvers() ? -z.taille : z.taille, z.taille);
        }
        alpha(ecran, 1);
    }

    /** Une scène de nuit : un voile sombre, percé de lumières rondes { x, y, rayon, force }. */
    public static void voile(Graphics2D ecran, double largeur, double opacite, java.util.List<double[]> lumieres) {
        int l = (int) Math.ceil(largeur), h = (int) Monde.HAUTEUR;
        if (voileScene == null || voileScene.getWidth() != l) voileScene = new BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = voileScene.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.setColor(new Color(6, 10, 28, (int) (255 * opacite)));
        g.fillRect(0, 0, l, h);
        g.setComposite(AlphaComposite.DstOut);
        for (double[] n : lumieres) eclairer(g, n[0], n[1], n[2], n[3]);
        g.dispose();
        image(ecran, voileScene, 0, 0, l, h);
    }
    private static BufferedImage voileScene;

    private static RadialGradientPaint degrade(double x, double y, double r, double force, float milieu, double part) {
        return new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[] { 0, milieu, 1 },
            new Color[] { new Color(0, 0, 0, (int) (255 * force)), new Color(0, 0, 0, (int) (255 * force * part)), new Color(0, 0, 0, 0) });
    }
    private static void eclairer(Graphics2D g, double x, double y, double r, double force) {
        g.setPaint(degrade(x, y, r, force, 0.6f, 0.7));
        rect(g, x - r, y - r, 2 * r, 2 * r);
    }
}
