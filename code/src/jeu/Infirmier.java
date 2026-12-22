package jeu;

import java.awt.image.BufferedImage;

/** Il s'arrête pour soigner les blessés autour de lui (jamais lui-même, ni un boss). */
class Infirmier extends Monstre {
    private static final BufferedImage[] SOIN = Images.serie("monstres/infirmier/soin", 4);
    static final double RAYON = 220;
    private double chrono = 2;
    double soin;               // temps restant de son geste

    Infirmier(Partie p) { super(p, Espece.INFIRMIER); }

    @Override void maj(double dt) {
        soin = Math.max(0, soin - dt);
        chrono -= dt;
        if (chrono > 0) return;
        int soignes = 0;
        for (Monstre o : p.monstres) {
            if (o == this || o == p.boss || o.espece == Espece.TOMBE || o.pv >= o.pvMax) continue;
            if (Math.hypot((o.cx() - cx()) / Monde.echelleX, o.cy() - cy()) > RAYON) continue;
            o.pv = Math.min(o.pvMax, o.pv + 1);
            p.effets.soin(o.cx(), o.y, false);
            soignes++;
        }
        if (soignes == 0) { chrono = 0.3; return; }
        p.effets.soin(cx(), cy(), true);
        soin = 0.6;
        chrono = 2;
        etape = 0;
        Son.effet("soin");
        if (p.scenario != null) p.scenario.soin();
        p.suivi.compter("soins", soignes);
    }
    @Override double vitesseDuMoment() { return soin > 0 ? 0 : vitesse; }
    @Override BufferedImage[] images() { return soin > 0 ? SOIN : espece.marche; }
    @Override int[][] yeux() { return oeil(24, 11); }
}
