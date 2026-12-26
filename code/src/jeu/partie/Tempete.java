package jeu.partie;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.base.Confort;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.regles.Orage;
import jeu.monstres.Archiviste;
import jeu.monstres.Espece;

/** L'orage du mode Classique : dans la pénombre, des Archivistes arrivent ; une salve d'éclairs les fige trois ou quatre secondes, puis ils repartent. */
public final class Tempete {
    private static final double DUREE = 40, SOMBRE_MIN = 3.5, SOMBRE_MAX = 5, SALVE_MIN = 3, SALVE_MAX = 4;
    private final Partie p;
    private double prochaine = Monde.hasard(75, 110), restant, force;
    private double phase, eclat, prochainEclat, foudreX, arrivee;
    private boolean salve;
    private Son.Voix pluie;

    Tempete(Partie p) { this.p = p; }

    /** Seulement là où la nuit vient toute seule : en Classique, en relais et à deux. */
    private boolean possible() { return p.vagues == null && (p.scenario == null || p.scenario.collectif()); }
    public boolean active() { return restant > 0; }
    /** Il fait assez sombre pour que les Archivistes avancent. */
    public boolean sombre() { return active() && !salve; }

    void maj(double dt) {
        if (!possible()) return;
        if (active()) {
            if ((restant -= dt) <= 0 || p.boss != null) finir(); else gronder(dt);
        } else if ((prochaine -= dt) <= 0 && Espece.ARCHIVISTE.connue() && !p.nuit.tombee() && !p.bossArrive() && p.ageBandeau > 2.5) lancer();
        force = Monde.borner(force + (active() ? dt : -dt) / 1.6, 0, 1);
        eclat = Math.max(0, eclat - dt / 0.5);
        if (pluie != null) { pluie.force(0.45 * force); if (force <= 0) arreter(); }
    }
    /** Rend false si ce n'est pas possible : ailleurs qu'en Classique, la nuit ou pendant un boss. */
    public boolean lancer() {
        if (!possible() || active() || p.nuit.tombee() || p.boss != null) return false;
        restant = DUREE;
        salve = false;
        phase = SOMBRE_MAX;
        arrivee = 1.5;
        p.bandeau("L'ORAGE ÉCLATE");
        Son.effet("tonnerre");
        if (pluie == null) pluie = Son.boucle("pluie", 0);
        return true;
    }
    private void finir() {
        restant = 0;
        salve = false;
        prochaine = Monde.hasard(150, 240);
        if (p.boss == null) p.bandeau("L'ORAGE S'ÉLOIGNE");
    }
    /** Fin de la partie : on n'entend plus la pluie. */
    public void arreter() { if (pluie != null) pluie.arreter(0.8); pluie = null; }

    private void gronder(double dt) {
        if ((phase -= dt) <= 0) {
            salve = !salve;
            phase = salve ? Monde.hasard(SALVE_MIN, SALVE_MAX) : Monde.hasard(SOMBRE_MIN, SOMBRE_MAX);
            prochainEclat = 0;
        }
        if (salve && (prochainEclat -= dt) <= 0) {
            prochainEclat = Monde.hasard(0.55, 0.85);   // (jamais plus de deux par seconde)
            eclat = 1;
            foudreX = Monde.largeur * Monde.hasard(0.3, 0.95);
            Son.effet("tonnerre", Monde.hasard(0.9, 1.15));
        }
        if ((arrivee -= dt) > 0 || restant < 6) return;
        arrivee = p.hardcore ? 4.5 : 6;
        if (p.monstres.stream().filter(z -> z instanceof Archiviste).count() < (p.hardcore ? 3 : 2)) ((Archiviste) p.ajouter(Espece.ARCHIVISTE)).orage = true;
    }

    void dessiner(Graphics2D g) {
        if (force <= 0) return;
        double l = Monde.largeur, h = Monde.HAUTEUR;
        teinte(g, 0x0E1428, (salve ? 0.22 : 0.52) * force);
        rect(g, 0, 0, l, h);
        alpha(g, 1);
        Orage.gouttes(g, l, h, p.temps, (int) Math.round(180 * force));
        if (eclat <= 0) return;
        if (eclat > 0.5) Orage.foudre(g, foudreX);
        teinte(g, 0xEEF4FF, Confort.doux(0.32 * eclat));
        rect(g, 0, 0, l, h);
        alpha(g, 1);
    }
}
