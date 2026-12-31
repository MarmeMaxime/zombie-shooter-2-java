package jeu.partie;

import java.util.List;
import jeu.monstres.Espece;

/** Les lieux qui se suivent en Classique et en Vagues, et le boss de chacun : dans l'ordre de l'histoire, puis on recommence. */
final class Tournee {
    private record Etape(String lieu, Espece boss) { }
    private static final List<Etape> ETAPES = List.of(
        new Etape("desert", Espece.MASTODONTE), new Etape("ville", Espece.FOSSOYEUR), new Etape("metro", Espece.FERRAILLEUR),
        new Etape("ville", Espece.CANDIDAT), new Etape("desert", Espece.PATIENT), new Etape("metro", Espece.FERRAILLEUR));
    static final int LIEUX = (int) ETAPES.stream().map(Etape::lieu).distinct().count();

    private Tournee() { }
    private static Etape etape(int n) { return ETAPES.get(n % ETAPES.size()); }
    static String lieu(int n) { return etape(n).lieu; }
    /** Le Patient zéro ne vient qu'une fois croisé dans la campagne ; avant, le Mastodonte garde sa place. */
    static Espece boss(int n) {
        Espece e = etape(n).boss;
        return e == Espece.PATIENT && !e.connue() ? Espece.MASTODONTE : e;
    }
}
