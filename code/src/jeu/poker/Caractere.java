package jeu.poker;

import jeu.partie.Orateur;
import jeu.persos.Perso;

/** Comment chacun joue, triche, et se trahit. */
public enum Caractere {
    // marge : ce qu'il lui faut en plus des cotes pour suivre ; audace : combien il relance ; peur : ce qu'une grosse mise lui fait ; triche : à chaque main ; habitude : la part du temps où son tic dirait vrai s'il l'avait toujours
    SERGENT(Orateur.SERGENT, null, 0.02, 0.75, 0.3, 0.16, 0, 0.35, 0.19),
    BRUTUS(Orateur.BRUTUS, Perso.BRUTUS, -0.09, 0.5, 0.08, 0.04, 0.07, 0.15, 0.36),
    MIRA(Orateur.MIRA, Perso.MIRA, -0.02, 1.3, 0.16, 0.3, 0.06, 0.2, 0.2),
    LASSIE(Orateur.LASSIE, Perso.LASSIE, 0.06, 0.6, 0.42, 0.05, 0.06, 0.25, 0.37),
    SOLDAT(Orateur.SOLDAT, Perso.SOLDAT, 0, 0.85, 0.25, 0.14, 0.05, 0.2, 0.26);

    public final Orateur orateur;
    public final Perso perso;                 // null : le Sergent
    final double marge, audace, peur, bluff, triche, mefiance, habitude;

    Caractere(Orateur orateur, Perso perso, double marge, double audace, double peur, double bluff, double triche, double mefiance, double habitude) {
        this.orateur = orateur; this.perso = perso; this.marge = marge; this.audace = audace; this.peur = peur; this.bluff = bluff; this.triche = triche; this.mefiance = mefiance; this.habitude = habitude;
    }
    public String nom() { return orateur.nom; }
    /** Son tic annonce un bluff ; sinon, une bonne main. */
    boolean ditLeBluff() { return this == SERGENT || this == MIRA; }
    static Caractere de(Perso p) { for (Caractere c : values()) if (c.perso == p) return c; throw new IllegalArgumentException("" + p); }
}
