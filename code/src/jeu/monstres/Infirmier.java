package jeu.monstres;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;

/** Il s'arrête pour soigner les blessés autour de lui (jamais lui-même, ni un boss). */
public class Infirmier extends Monstre {
    private static final BufferedImage[] SOIN = Images.serie("monstres/infirmier/soin", 4);
    private static final Map<BufferedImage, BufferedImage> BRASSARDS = new HashMap<>();
    public static final double RAYON = 220;
    private double chrono = 2;
    public double soin;               // temps restant de son geste

    Infirmier(Partie p) { super(p, Espece.INFIRMIER); }

    @Override void maj(double dt) {
        soin = Math.max(0, soin - dt);
        chrono -= dt;
        if (chrono > 0) return;
        int soignes = 0;
        for (Monstre o : p.monstres) {
            if (o.espece == Espece.INFIRMIER && p.scenario instanceof jeu.modes.Cauchemar) continue;   // (là, une file d'infirmiers seuls serait increvable)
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
    @Override public BufferedImage[] images() { return soin > 0 ? SOIN : espece.marche; }
    @Override public int[][] yeux() { return soin > 0 ? oeil(25, 8) : oeil(24, new int[] { 8, 9, 9, 10, 9, 9, 8, 9, 9, 11, 9, 9 }[etape % 12]); }

    /** Son brassard seul, tel qu'il est sur l'image du moment : il reste visible la nuit. */
    public BufferedImage brassard() {
        return BRASSARDS.computeIfAbsent(imageDuMoment(), img -> {
            BufferedImage b = Images.vide(img.getWidth(), img.getHeight());
            for (int j = 0; j < img.getHeight(); j++) for (int i = 0; i < img.getWidth(); i++) {
                int c = img.getRGB(i, j) & 0xffffff;
                if (c == 0xd8302e || c == 0xb02428 || c == 0x8e1a1e || c == 0xfbf6ea) b.setRGB(i, j, img.getRGB(i, j));
            }
            return b;
        });
    }
}
