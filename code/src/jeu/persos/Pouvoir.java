package jeu.persos;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.*;
import jeu.base.Confort;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.regles.Regle;
import jeu.commandes.Manette;
import jeu.monstres.Monstre;
import jeu.partie.Conseils;
import jeu.partie.Contrat;
import jeu.partie.Partie;
import jeu.partie.Triche;

/** Le pouvoir spécial : la jauge se remplit en tuant des zombies, puis touche E. */
public final class Pouvoir {
    private static final class Obus { double x, y, chrono; int tir; Monstre cible; Object salve; }
    private static final class Onde { double x, y, age, front; int tir; final Set<Monstre> touches = new HashSet<>(); final List<double[]> cailloux = new ArrayList<>(); }

    private final Partie p;
    private final Joueur j;    // celui qui le lance
    private final List<Obus> obus = new ArrayList<>();
    private final List<Onde> ondes = new ArrayList<>();
    private final Celeste.Pluie etoiles = new Celeste.Pluie();   // La Renarde céleste : son orage fait tomber des étoiles
    private double rafale, flash;
    public int charge;
    public double reduction = 1;      // améliorations du mode Vagues

    public Pouvoir(Partie p, Joueur j) { this.p = p; this.j = j; }

    public int requis() {
        Regle.Special s = p.regle().special();
        return s != null ? s.victimes() : (int) Math.max(5, Math.round(j.perso.victimes * reduction));
    }
    public boolean pret() {
        Regle.Special s = p.regle().special();
        return !bloque() && (s == null || s.possible()) && (Triche.pouvoir || charge >= requis());
    }
    public void victime() { remplir(1); }
    /** Le contrat « Sans pouvoir » gèle la jauge. */
    public boolean bloque() { return p.sousContrat(Contrat.SANS_POUVOIR); }
    public void remplir(int n) {
        if (bloque()) return;
        boolean avant = pret();
        charge = Math.min(requis(), charge + n);
        if (!avant && pret()) { Son.effet("pouvoirPret"); Conseils.pouvoirPret(p); }
    }

    public void activer() {
        if (!pret()) return;
        charge = 0;
        if (p.regle().special() != null) { p.regle().special().activer(); return; }
        p.suivi.pouvoir(j.perso);
        p.regle().pouvoir();
        Manette.vibrer(p.joueurs.indexOf(j), 0.6, 120);
        switch (j.perso) {
            case SOLDAT -> { rafale = 3; Son.effet("rafale"); }
            case BRUTUS -> {
                Onde o = new Onde();
                o.tir = p.tirs.nouveauTir(j);
                o.x = o.front = j.cx();
                o.y = j.y + Joueur.TAILLE * 0.8;
                ondes.add(o);
                j.sauter();
                p.secouer(4);
                Son.effet("onde");
            }
            case MIRA -> {
                List<Monstre> cibles = visibles();
                Object salve = new Object();   // tout le tapis compte pour un seul coup
                cibles.sort(Comparator.comparingDouble(z -> z.x));
                for (int k = 0; k < 6; k++) {
                    Obus o = new Obus();
                    o.salve = salve;
                    o.tir = p.tirs.nouveauTir(j);
                    o.cible = k < cibles.size() ? cibles.get(k) : null;
                    o.x = o.cible != null ? o.cible.cx() : Monde.largeur * Monde.hasard(0.35, 0.85);
                    o.y = o.cible != null ? o.cible.cy() : Monde.yAuHasard() + 30;
                    o.chrono = 0.7 + k * 0.12;
                    obus.add(o);
                }
                j.forer(1.4);
                Son.effet("sifflement");
            }
            case LASSIE -> {
                if (Celeste.porte(j)) etoiles.tomber(visibles());
                p.suivi.groupe(new Object(), () -> { for (Monstre z : visibles()) {
                    p.tirs.eclair(new double[] { z.cx() + (Math.random() - 0.5) * 60, -20 }, new double[] { z.cx() + (Math.random() - 0.5) * 30, z.cy() / 2 }, new double[] { z.cx(), z.cy() });
                    z.foudroye = true;
                    p.toucher(z, z == p.boss ? 3 : 1, p.tirs.nouveauTir(j));
                } });
                flash = 0.25;
                p.secouer(2);
                Son.effet("orage");
            }
        }
    }

    public boolean enRafale() { return rafale > 0; }
    public void vider() { charge = 0; rafale = 0; }
    public void couperRafale() { rafale = 0; }
    /** Au relais : la jauge du nouveau est pleine, et la rafale de l'ancien s'arrête. Ses obus et son onde, eux, finissent leur course. */
    public void remplacer() { rafale = 0; charge = requis(); }
    /** Roulette : la jauge passe à l'autre perso, comme elle est. */
    public void transmettre() { rafale = 0; charge = Math.min(charge, requis()); }
    /** Le ciel est encore blanc de la foudre de Lassie. */
    public boolean foudroie() { return flash > 0; }

    private List<Monstre> visibles() {
        List<Monstre> l = new ArrayList<>();
        for (Monstre z : p.monstres) if (z.x < Monde.largeur - z.taille * 0.3 && z.x + z.taille > 0 && !z.sousTerre()) l.add(z);
        return l;
    }

    public void maj(double dt) {
        if (rafale > 0) {
            rafale = Math.max(0, rafale - dt);
            if (j.recharge == 0) j.tirer(p, 0.1);
        }
        for (Obus o : obus) {
            o.chrono -= dt;
            if (o.cible != null && p.monstres.contains(o.cible)) { o.x = o.cible.cx(); o.y = o.cible.cy(); }
            if (o.chrono <= 0) p.suivi.groupe(o.salve, () -> p.tirs.exploser(o.x, o.y, 2, o.tir, true));
        }
        obus.removeIf(o -> o.chrono <= 0);
        for (Onde o : ondes) {
            o.age += dt;
            o.front = o.x + 900 * Monde.echelleX * o.age;
            for (Monstre z : List.copyOf(p.monstres)) {   // même sous terre : l'onde passe par le sol
                if (z.cx() < o.x - z.taille * 0.3 || z.cx() > o.front || !o.touches.add(z)) continue;
                p.suivi.groupe(o, () -> p.toucher(z, 1, o.tir));
            }
            if (o.front < Monde.largeur) for (int k = 0; k < 3; k++) o.cailloux.add(new double[] { o.front + (Math.random() - 0.5) * 10, 20 + Math.random() * 360, 0 });
            for (double[] c : o.cailloux) c[2] += dt;
            o.cailloux.removeIf(c -> c[2] >= 0.45);
        }
        ondes.removeIf(o -> o.front >= Monde.largeur + 40 && o.cailloux.isEmpty());
        etoiles.maj(dt);
        flash = Math.max(0, flash - dt);
    }

    public void dessiner(Graphics2D g) {
        if (rafale > 0 && !p.fumee.cache(j.cx(), j.cy())) {
            if (Prototype.porte(j)) Prototype.aura(g, j.x + 18, j.cy(), 3 - rafale, p.horloge);
            else {
                alpha(g, 0.25 + 0.15 * Math.sin(p.horloge * 20));
                couleur(g, "#ffd23c");
                ovale(g, j.cx(), j.cy(), Joueur.TAILLE * 0.6, Joueur.TAILLE * 0.7);
            }
        }
        for (Onde o : ondes) {
            if (o.age < 0.35) {
                double q = o.age / 0.35;
                alpha(g, 1 - q);
                couleur(g, "#e8d2a0");
                contour(g, o.x, o.y, 90 * Monde.echelleX * q + 10, 40 * q + 5, 8 * (1 - q) + 2);
            }
            double x = Math.min(o.front, Monde.largeur + 20), x0 = Math.max(o.x, x - 220);
            alpha(g, 1);
            if (x > x0 + 1) {
                g.setPaint(new GradientPaint((float) x0, 0, new Color(232, 210, 160, 0), (float) x, 0, new Color(232, 210, 160, 89)));
                rect(g, x0, 0, x - x0, Monde.HAUTEUR);
            }
            if (o.front < Monde.largeur + 20) {   // la fissure
                Path2D f = new Path2D.Double();
                f.moveTo(x + Math.sin(o.x) * 6, 0);
                for (int y = 12; y <= 408; y += 12) f.lineTo(x + Math.sin(y * 0.7 + o.x) * 6, y);
                alpha(g, 0.8); couleur(g, "#e8d2a0"); trait(g, 8); g.draw(f);
                alpha(g, 1); couleur(g, "#2a1a10"); trait(g, 3); g.draw(f);
            }
            for (double[] c : o.cailloux) {
                double h = Math.sin(c[2] / 0.45 * Math.PI) * 18;
                alpha(g, 1 - c[2] / 0.45);
                rect(g, c[0] - 3, c[1] - h - 3, 6, 5, "#6a5a48");
                rect(g, c[0] - 3, c[1] - h - 3, 6, 2, "#9a8a70");
            }
        }
        for (Obus o : obus) {
            double q = Math.max(0, 1 - o.chrono / 0.7);
            alpha(g, 0.9);
            couleur(g, "#ff3a3a");
            contour(g, o.x, o.y + 22, 16, 6, 2);
            ligne(g, o.x - 20, o.y + 22, o.x + 20, o.y + 22);
            if (q > 0) { double y = o.y - 300 * (1 - q); rect(g, o.x - 3, y - 10, 6, 12, "#3a4a2a"); rect(g, o.x - 3, y + 2, 6, 3, "#c8a040"); }
        }
        alpha(g, 1);
    }

    /** Par-dessus la nuit : les étoiles s'y voient encore mieux. */
    public void dessinerEtoiles(Graphics2D g) { etoiles.dessiner(g); }

    public void dessinerFlash(Graphics2D g) {
        if (flash <= 0) return;
        alpha(g, Confort.doux(flash * 2));
        rect(g, 0, 0, Monde.largeur, Monde.HAUTEUR, "#e8f6ff");
        alpha(g, 1);
    }
}
