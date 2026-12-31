package jeu.ecrans;

import java.util.HashSet;
import java.util.Set;
import jeu.base.Confort;
import jeu.partie.Partie;
import jeu.persos.Joueur;

/** Les gros coups se sentent : l'image s'arrête un instant, et la chute d'un boss se voit au ralenti.
 *  C'est l'écran qui fait avancer la partie moins vite ; elle, elle n'en sait rien. */
final class Ralenti {
    private static final double ARRET = 0.05, ECART = 0.4, BOSS = 1, LENT = 0.3;
    private double arret, depuis = 99, boss, temps;
    private final Set<Joueur> lachees = new HashSet<>();   // les gâchettes relevées pendant l'arrêt

    /** Une image de plus. Rend true si la partie ne doit pas avancer ; sinon, temps() dit de combien. */
    boolean fige(double dt) {
        depuis += dt;
        temps = dt;
        if (arret > 0) {
            temps = dt - arret;
            arret = Math.max(0, arret - dt);
            if (arret > 0) return true;
        }
        if (boss <= 0) return false;
        boss -= dt;
        double q = 1 - Math.max(0, boss) / BOSS;
        temps *= LENT + (1 - LENT) * q * q;
        return false;
    }
    double temps() { return temps; }
    boolean arrete() { return arret > 0; }
    /** Un boss tombe encore : la boutique des Vagues attend qu'on l'ait vu. */
    boolean boss() { return boss > 0; }

    /** La partie vient d'avancer : ce qu'on a relevé pendant l'arrêt l'est maintenant, et un gros coup en commence un autre. */
    void apres(Partie p) {
        for (Joueur j : lachees) j.tir = false;
        lachees.clear();
        if (!Confort.reduit) {
            if (p.bossTombe) boss = BOSS;
            else if (p.grosCoup && depuis >= ECART && boss <= 0) { arret = ARRET; depuis = 0; }
        }
        p.bossTombe = p.grosCoup = false;
    }
    /** Un appui pendant l'arrêt n'est pas perdu, même très court : il compte dès que la partie repart. */
    void gachette(Joueur j, boolean appui) {
        if (arret <= 0) j.tir = appui;
        else if (appui) { j.appuyer(); lachees.remove(j); }
        else lachees.add(j);
    }
    void oublier() { arret = boss = 0; lachees.clear(); }
}
