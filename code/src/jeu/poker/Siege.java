package jeu.poker;

import java.util.ArrayList;
import java.util.List;

/** Quelqu'un assis à la table : ses points, ses cartes, et ce qu'on voit de lui. */
public final class Siege {
    public final Caractere qui;               // comment il joue (celui du joueur ne sert qu'à le nommer)
    public final boolean humain;
    public int points, mise, gain;            // mise : ce qu'il a mis dans cette main ; gain : ce qu'il a pris à la fin
    public final List<Carte> cartes = new ArrayList<>();
    public boolean couche, absent;            // absent : plus de quoi payer la blinde
    public String action = "";                // ce qu'il vient de faire
    public boolean tic;                       // on le voit en ce moment
    public double geste;                      // secondes qu'il reste au geste louche
    public boolean louche;                    // il en a fait un dans cette main
    public boolean vu, accuse;                // le joueur a vu ses cartes ; il l'a déjà accusé
    double main, accuseur;                    // comme geste : il pose ses jetons, il montre du doigt
    double regard, duree = 1.2;               // secondes avant qu'il regarde le joueur ; négatif : il le regarde, pendant « duree »

    boolean parle, triche, bluffe;
    double mefiance, fiabilite;
    int perdues;                              // combien de fois de plus le joueur a gagné contre lui

    Siege(Caractere qui, boolean humain, int points) { this.qui = qui; this.humain = humain; this.points = points; mefiance = qui.mefiance; }
    public boolean enMain() { return !couche && !absent; }
    public boolean nousRegarde() { return !humain && !absent && regard <= 0; }
    /** Il va nous regarder dans un instant. */
    public boolean seTourne() { return !humain && !absent && regard > 0 && regard <= Partie.PREVENIR; }
    public String nom() { return qui.nom(); }
}
