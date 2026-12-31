package jeu.partie;

import java.util.ArrayList;
import java.util.List;

/** Un pari pour une seule vague : une contrainte contre des points en plus. On le prend, ou pas, à la boutique. */
public enum Contrat {
    PRESSES("vitesse", "Pressés", "Les zombies avancent plus vite.", 1.5),
    FOULE("zombie", "Foule", "Un tiers de zombies en plus.", 1.5),
    SANS_POUVOIR("u1f512", "Sans pouvoir", "Ta jauge est bloquée.", 1.5),
    ECONOME("u1f3af", "Économe", "Chaque tir raté coûte 5 points.", 1.5),
    INTOUCHABLE("u1f6e1", "Intouchable", "Ne perds aucune vie.", 1.75),
    SANS_LAMPE("u1f319", "Sans lampe", "De nuit, sans ta lampe. Vise les yeux.", 1.75),
    TOUT_OU_RIEN("u1f480", "Tout ou rien", "Un seul coup te tue.", 3);

    static final int PREMIERE = 4, TIR_RATE = 5;
    static final double PRESSE = 1.25;

    public final String icone, nom, contrainte;
    final double bonus;
    Contrat(String icone, String nom, String contrainte, double bonus) { this.icone = icone; this.nom = nom; this.contrainte = contrainte; this.bonus = bonus; }
    public String gain() { return bonus == Math.rint(bonus) ? "Points ×" + (int) bonus : "+" + Math.round((bonus - 1) * 100) + " % de points"; }

    /** Ces deux-là demandent la même chose : jamais ensemble. */
    Contrat jumeau() { return this == INTOUCHABLE ? TOUT_OU_RIEN : this == TOUT_OU_RIEN ? INTOUCHABLE : null; }
    /** Au hasard, mais jamais deux fois de suite le même ; aucun avant la vague 4, ni contre un boss. */
    static Contrat proposer(int vague, boolean boss, Contrat... exclus) {
        if (vague < PREMIERE || boss) return null;
        List<Contrat> l = new ArrayList<>(List.of(values()));
        for (Contrat c : exclus) l.remove(c);
        return l.get((int) (Math.random() * l.size()));
    }
}
