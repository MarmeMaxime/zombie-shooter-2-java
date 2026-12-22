package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.*;

/** « Second tour » : la sono du Candidat, et la panne ; un tir dans le boîtier qui fait des étincelles rallume la salle. */
class Gala extends Regle {
    private Bavardage paroles;
    private double temps, noir, panne, eclat;
    private int boitier = -1, tues, promesses;

    private double largeur() { return Partie.largeurDecor("gala", Monde.largeur); }
    private double bx() { return Math.round(Decors.BOITIERS[boitier][0] * largeur()); }
    private double by() { return Decors.BOITIERS[boitier][1]; }
    private void uneFois(String sujet) { if (d.de("repliques").a(sujet)) paroles.uneFois(sujet, d.de("repliques").liste(sujet)); }
    @Override void demarrer() { paroles = new Bavardage(m, 3.6); }
    @Override double cible() { return panne > 0 ? by() - Joueur.CANON_Y - 5 : Double.NaN; }

    /** Ce que fait le Candidat : la sono le répète, Lassie lui répond. */
    void evenement(String nom) {
        if (nom.equals("promesse")) {
            List<Donnees> l = d.liste("promesses");
            paroles.toutDeSuite(Bavardage.ligne("sono", l.get(promesses++ % l.size()).texte()));
            return;
        }
        if (nom.equals("enfume") && !paroles.dit(nom)) paroles.vider();   // (le combat est presque fini : elle le dit tout de suite)
        uneFois(nom);
    }
    boolean peutCouper() { return panne <= 0; }
    void couper() {
        panne = mode("panne");
        int n = (int) (Math.random() * (boitier < 0 ? 3 : 2));
        boitier = boitier >= 0 && n >= boitier ? n + 1 : n;   // jamais deux fois de suite le même
        Son.effet("foudre");
        p.secouer(1);
        uneFois("noir");
    }
    private void rallumer(boolean tir) {
        panne = 0;
        eclat = 0.6;
        Son.effet("foudreImpact");
        Son.effet("pouvoirPret");
        uneFois(tir ? "rallume" : "revient");
    }

    @Override boolean maj(double dt) {
        temps += dt;
        eclat = Math.max(0, eclat - dt);
        if (p.boss != null) uneFois("arrive");
        if (panne > 0 && (panne -= dt) <= 0) rallumer(false);
        noir += Monde.borner((panne > 0 ? 1 : 0) - noir, -4 * dt, 3 * dt);
        paroles.maj(dt);
        return false;
    }
    @Override boolean tue(Monstre z) {
        for (Donnees s : d.liste("salle")) if (s.nombre("a") == tues) paroles.uneFois("salle" + tues, s.liste("lignes"));
        tues++;
        return false;
    }
    @Override Donnees apparition() {
        if (panne <= 0) return Donnees.RIEN;
        Donnees a = m.d.de("apparition").mode(p.hardcore);
        double k = d.nombre("presses");
        return a.avec(new Donnees(Map.of("depart", a.nombre("depart") * k, "min", a.nombre("min") * k)));
    }
    @Override boolean arrete(Boite t) {
        if (panne <= 0 || noir < 0.5 || !t.touche(new Boite(bx() - 4, by() - 22, 34, 44))) return false;
        rallumer(true);
        return true;
    }

    @Override double nuit() { return noir; }
    @Override double[][] neons() {
        List<double[]> l = new ArrayList<>();
        for (int dx = 30; dx <= 240; dx += 70) l.add(new double[] { (Decors.neonX(largeur()) + dx) / Monde.largeur, 24, 62, 0.5 });
        if (panne > 0) l.add(new double[] { (bx() + 13) / Monde.largeur, by(), 44, 0.75 });
        return l.toArray(double[][]::new);
    }
    @Override void dessinerSol(Graphics2D g) {
        Decors.neonGala(g, largeur(), temps);
        if (noir >= 0.5) return;
        couleur(g, "#fff0c0");
        alpha(g, 0.07 + 0.015 * Math.sin(temps * 2));   // les projecteurs, sur lui
        double cx = p.boss != null ? p.boss.x + 64 : Monde.largeur - 80, cy = p.boss != null ? p.boss.y + 118 : 250;
        for (int dx : new int[] { -120, 120 }) {
            Path2D f = new Path2D.Double();
            f.moveTo(cx + dx - 6, 0); f.lineTo(cx + dx + 6, 0); f.lineTo(cx + 52, cy); f.lineTo(cx - 52, cy); f.closePath();
            g.fill(f);
        }
        alpha(g, 0.16); ovale(g, cx, cy, 58, 13); alpha(g, 1);
    }
    @Override void dessinerDessus(Graphics2D g) {
        if (m.termine() || boitier < 0) return;
        double x = bx(), y = by();
        if (panne > 0) {
            double bat = 0.5 + 0.5 * Math.sin(temps * 7);
            alpha(g, 0.5 + 0.5 * bat); couleur(g, "#bfe8ff"); trait(g, 2); g.draw(new java.awt.geom.Rectangle2D.Double(x - 6, y - 24, 38, 48));
            alpha(g, 1); rect(g, x + 10, y - 16, 6, 6, bat > 0.5 ? "#ff5040" : "#801c14");
            for (int k = 0; k < 6; k++) {
                double q = temps * 2.2 + k * 0.17, r = q % 1, a = k * 1.9 + Math.floor(q);
                alpha(g, 1 - r); pave(g, x + 13 + Math.cos(a) * r * 26, y - 4 + Math.sin(a) * r * 18 + r * r * 14, 2, 2, "#e8f6ff");
            }
        }
        if (eclat > 0) { alpha(g, eclat / 0.6 * 0.55); couleur(g, "#e8f8ff"); double r = 30 + (0.6 - eclat) * 160; ovale(g, x + 13, y, r, r); }
        alpha(g, 1);
    }
}
