package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.monstres.Monstre;
import jeu.partie.Dialogue;
import jeu.persos.Joueur;

/** Les lumières s'allument et s'éteignent ; quelque part, un dossier à ramasser. */
public class Archives extends Regle {
    private static final double DX = 78;       // où le dossier tombe : à portée de main
    private static final double[] LAMPES = { 0.2, 0.45, 0.7, 0.93 };
    private boolean allume = true, trouve;
    private double reste = 7, noir, dossier = Double.NaN;
    private int tues;

    private double duree() { var q = d.de(allume ? "allume" : "noir").mode(p.hardcore).liste(); return Monde.hasard(q.get(0).nombre(), q.get(1).nombre()); }
    @Override public boolean maj(double dt) {
        if ((reste -= dt) <= 0) {
            allume = !allume;
            reste = duree();
            Son.effet(allume ? "foudreImpact" : "panneCourant");
        }
        double but = allume ? reste < 1.1 && (int) (reste * 9) % 2 == 0 ? 0.45 : 0 : 1;   // elles clignotent avant de lâcher
        noir += Monde.borner(but - noir, -9 * dt, 9 * dt);
        if (!Double.isNaN(dossier) && !trouve && Math.abs(p.joueur.y - dossier) < 26) {
            trouve = true;
            Son.effet("pouvoirPret");
            p.bandeau("DOSSIER TROUVÉ");
            boolean fini = tues >= objectif();
            m.raconter(Dialogue.Replique.toutes(d.de("trouve")), () -> { if (fini) m.terminer(true); });
        }
        return false;
    }
    private double objectif() { return m.d.de("objectif").mode(p.hardcore).nombre(); }
    @Override public boolean tue(Monstre z) {
        tues++;
        if (Double.isNaN(dossier) && tues >= d.nombre("dossier") * objectif()) {
            do dossier = Monde.yAuHasard(); while (Math.abs(dossier - p.joueur.y) < 90);
            Son.effet("impactTerre");
        }
        return false;
    }
    @Override public boolean objectifAtteint() { return !trouve; }
    @Override public double cible() { return !Double.isNaN(dossier) && !trouve ? dossier : Double.NaN; }
    @Override public String suffixe() { return " · 📋 " + (trouve ? 1 : 0) + " / 1"; }
    @Override public double nuit() { return noir; }
    @Override public double[][] neons() {
        return Double.isNaN(dossier) || trouve ? new double[][] { { 0.5, 30, 50, 0.35 } } : new double[][] { { 0.5, 30, 50, 0.35 }, { DX / Monde.largeur, dossier + 50, 46, 0.9 } };
    }
    @Override public void dessinerSol(Graphics2D g) {
        if (Double.isNaN(dossier) || trouve) return;
        double y = dossier + Joueur.TAILLE - 22;
        alpha(g, 0.3 + 0.2 * Math.sin(p.horloge * 6)); couleur(g, "#ffe890"); ovale(g, DX, y + 10, 26, 18); alpha(g, 1);
        Objet.dessiner(g, "dossier", DX - 17, y - 4, 34, 28);
    }
    @Override public void dessinerDessus(Graphics2D g) {
        if (trouve && p.dialogue.ouvert() && !m.termine()) Objet.dessiner(g, "dossier-ouvert", Monde.largeur / 2 - 60, 24, 120, 84);
        for (double part : LAMPES) Objet.dessiner(g, noir > 0.4 ? "plafonnier-eteint" : "plafonnier-allume", Math.round(part * Monde.largeur) - 30, 46, 60, 20);
    }
    @Override public String resume() { return "Trouver le dossier dans les archives"; }
}
