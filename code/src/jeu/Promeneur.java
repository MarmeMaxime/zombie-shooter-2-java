package jeu;

/** Il promène son chien ; si on abat le maître d'abord, le chien est lâché. */
class Promeneur extends Monstre {
    static final int[][] MAIN = { { 10, 31 }, { 18, 36 }, { 26, 29 }, { 24, 31 }, { 17, 36 }, { 11, 33 } };
    Chien chien;
    Promeneur(Partie p) { super(p, Espece.PROMENEUR); }
    @Override void apparait() { chien = (Chien) p.ajouter(Espece.CHIEN); chien.maitre = this; }
    @Override void meurt() {
        if (chien == null || !p.monstres.contains(chien)) return;
        chien.maitre = null;
        chien.vy = Math.random() < 0.5 ? -150 : 150;
        Son.effet("aboiement");
    }
}
