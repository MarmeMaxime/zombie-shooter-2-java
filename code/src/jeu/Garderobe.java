package jeu;

import java.util.*;

/** Les tenues sur le ring : chaque coin a la sienne, même quand c'est deux fois le même perso. Sans choix, c'est celle du vestiaire, qui ne change jamais d'ici. */
final class Garderobe {
    private static String cle(String ring, int coin, Pugiliste p) { return ring + ".tenue" + (coin + 1) + "." + p.name(); }
    /** Celles qu'il peut mettre : la sienne d'abord (null), puis celles qu'on a trouvées. */
    static List<Tenue> choix(Pugiliste p) {
        List<Tenue> l = new ArrayList<>();
        l.add(null);
        if (p.perso != null) for (Tenue t : Tenue.pour(p.perso)) if (t.possedee(p.perso)) l.add(t);
        return l;
    }
    /** ring : où ce choix est gardé, ou null pour celle du vestiaire. */
    static Tenue tenue(String ring, int coin, Pugiliste p) {
        String id = ring == null || p.perso == null ? "" : Sauvegarde.lire(cle(ring, coin, p), "");
        if (id.equals("aucune")) return null;
        Tenue t = Tenue.une(id);
        return t != null && t.possedee(p.perso) ? t : p.tenue();
    }
    static void changer(String ring, int coin, Pugiliste p, int sens) {
        List<Tenue> l = choix(p);
        Tenue t = l.get(Math.floorMod(l.indexOf(tenue(ring, coin, p)) + sens, l.size()));
        Sauvegarde.ecrire(cle(ring, coin, p), t == null ? "aucune" : t.id());
    }
    private Garderobe() { }
}
