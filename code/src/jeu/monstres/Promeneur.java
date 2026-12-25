package jeu.monstres;

import jeu.base.Son;
import jeu.partie.Partie;

/** Il promène son chien ; si on abat le maître d'abord, le chien est lâché. */
public class Promeneur extends Monstre {
    static final int[][] MAIN = { { 10, 31 }, { 18, 36 }, { 26, 29 }, { 24, 31 }, { 17, 36 }, { 11, 33 } };
    Chien chien;
    Promeneur(Partie p) { super(p, Espece.PROMENEUR); }
    @Override public void apparait() { chien = (Chien) p.ajouter(Espece.CHIEN); chien.maitre = this; }
    @Override public void meurt() {
        if (chien == null || !p.monstres.contains(chien)) return;
        chien.maitre = null;
        chien.vy = Math.random() < 0.5 ? -150 : 150;
        Son.effet("aboiement");
    }
}
