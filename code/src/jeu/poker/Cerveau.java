package jeu.poker;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Ce que décide un adversaire. Il ne connaît que ses cartes et celles de la table : il imagine les autres. */
final class Cerveau {
    private static final int ESSAIS = 220, RELANCES = 3;
    private final Random hasard;
    Cerveau(Random hasard) { this.hasard = hasard; }

    /** Ses chances de gagner contre autant d'autres, dont il imagine les cartes, comme celles qui manquent sur la table. */
    double chances(List<Carte> siennes, List<Carte> table, int autres) {
        List<Carte> reste = Carte.paquet();
        reste.removeAll(siennes);
        reste.removeAll(table);
        double gagne = 0;
        List<Carte> main = new ArrayList<>(7);
        for (int n = 0; n < ESSAIS; n++) {
            int[] pris = { 0 };
            main.clear();
            main.addAll(table);
            while (main.size() < 5) main.add(tirer(reste, pris));
            main.addAll(siennes);
            int force = Combinaison.force(main);
            double part = 1;
            for (int k = 0; k < autres && part > 0; k++) {
                main.set(5, tirer(reste, pris));
                main.set(6, tirer(reste, pris));
                int f = Combinaison.force(main);
                part = f > force ? 0 : f == force ? part / 2 : part;
            }
            gagne += part;
        }
        return gagne / ESSAIS;
    }
    /** La prochaine carte au hasard, sans remise : le paquet se mélange au fur et à mesure. */
    private Carte tirer(List<Carte> reste, int[] pris) {
        int i = pris[0]++, j = i + hasard.nextInt(reste.size() - i);
        Carte c = reste.get(j);
        reste.set(j, reste.get(i));
        reste.set(i, c);
        return c;
    }

    /** Ce qu'il fait à son tour : -1, il se couche ; 0, il suit ; sinon, de combien il relance. */
    int decider(Partie t, Siege s) {
        Caractere q = s.qui;
        int suivre = t.aSuivre(s), pot = t.pot(), autres = t.enMain().size() - 1;
        double chances = chances(s.cartes, t.table, autres);
        double risque = (double) suivre / Math.max(1, s.points + s.mise);
        chances *= 1 - q.peur * Math.sqrt(risque) * (1 - 0.8 * t.audaceDuJoueur());   // une grosse mise fait peur, moins si le joueur en fait tout le temps
        int place = t.relanceMax();
        boolean peut = place > 0 && t.relances() < RELANCES, avant = t.phase() == Partie.Phase.PREFLOP;
        s.bluffe = false;
        double egal = 1.0 / (autres + 1);
        if (peut && chances > egal * (avant ? 1.5 : 1.35) + q.marge * 0.5 && hasard.nextDouble() < 0.3 + 0.4 * q.audace) return miser(pot * q.audace * (0.35 + 0.7 * hasard.nextDouble()) * Math.min(1.6, chances / egal / 1.5), place);
        if (peut && chances < egal * 0.8 && risque < 0.25 && hasard.nextDouble() < q.bluff * (t.phase() == Partie.Phase.RIVIERE ? 0.9 : 0.25)) { s.bluffe = true; return miser(pot * (0.4 + 0.5 * hasard.nextDouble()) * Math.max(0.8, q.audace), place); }
        if (suivre == 0) return 0;
        return chances >= (double) suivre / (pot + suivre) + q.marge ? 0 : -1;
    }
    private static int miser(double combien, int place) { return Math.min(place, Math.max(1, (int) Math.round(combien / Partie.PAS)) * Partie.PAS); }
}
