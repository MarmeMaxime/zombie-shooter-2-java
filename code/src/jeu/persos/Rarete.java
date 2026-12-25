package jeu.persos;

/** De la plus commune à la plus rare ; le poids est la chance (en %) de tomber dessus. */
public enum Rarete {
    COMMUN("Commun", "#9a9a9a", 61.999), RARE("Rare", "#3a8dff", 25), EPIQUE("Épique", "#b04aff", 9), LEGENDAIRE("Légendaire", "#ff9a1a", 3.5), MYTHIQUE("Mythique", "#ff2e4d", 0.5),
    UNIQUE("Unique", "#3cf0ff", 0.001);   // une seule par perso, jamais en double

    public final String nom, couleur;
    public final double poids;
    Rarete(String nom, String couleur, double poids) { this.nom = nom; this.couleur = couleur; this.poids = poids; }
}
