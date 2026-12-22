package jeu;

/** Le mur se répare tant que personne n'en approche ; sinon les ouvriers se mettent à l'abri. */
class Chantier extends Regle {
    private double avance;
    private boolean arret;

    @Override boolean maj(double dt) {
        double seuil = mode("seuil") * Monde.echelleX;
        arret = p.monstres.stream().anyMatch(z -> z.x < seuil);
        if (!arret) avance = Math.min(1, avance + dt / mode("duree"));
        if (avance >= 1) m.terminer(true);
        return false;
    }
    @Override boolean tue(Monstre z) { return true; }
    @Override String hud() { return "🔨 Mur : " + (int) (100 * avance) + " %" + (arret ? " ⏸ à l'abri !" : ""); }
    @Override String resume() { return "Couvrir la réparation du mur"; }
}
