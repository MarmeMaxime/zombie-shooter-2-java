package jeu.boutique;

import java.util.*;
import jeu.partie.Triche;
import jeu.persos.Perso;
import jeu.persos.Rarete;
import jeu.persos.Tenue;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** La « caisse de ravitaillement douteuse » : ce qu'elle contient et ce qu'elle donne. Que des cosmétiques, payés en crânes gagnés en jouant. */
public final class Caisse {
    public static final int PRIX = 100, DOUBLON = 10;

    /** Les objets des caisses communes. Ils ne servent à rien. C'est le principe. */
    public enum Dechet {
        RIEN("Rien", "∅", "Merci de votre soutien."), CAILLOU("Un caillou", "🪨", "Il ne fait rien. Il est juste là."),
        CHAUSSETTE("Chaussette orpheline", "🧦", "Sa jumelle est dans une autre caisse. Peut-être."),
        TICKET("Ticket « Retentez votre chance »", "🎟", "Valable sur une autre caisse. Que vous devez payer."), PIGEON("Le pigeon", "🐦", "C'est vous.");
        public final String nom, emoji, texte;
        Dechet(String nom, String emoji, String texte) { this.nom = nom; this.emoji = emoji; this.texte = texte; }
        public String cle() { return "dechet." + name().toLowerCase(); }
        public int combien() { return Progres.compte(cle()); }
    }

    /** Ce qui sort : une tenue pour un perso, ou un déchet. */
    public record Objet(Rarete rarete, Tenue tenue, Perso perso, Dechet dechet, boolean doublon) {
        String nom() { return tenue == null ? dechet.nom : tenue.nom(); }
        public boolean nouveau() { return tenue != null && !doublon; }
    }

    private static <T> T hasard(List<T> l) { return l.get((int) (Math.random() * l.size())); }
    private static List<Tenue> uniques() { return Tenue.LISTE.stream().filter(t -> t.rarete() == Rarete.UNIQUE && !t.possedee(t.perso())).toList(); }

    /** Les chances du moment : sans unique à gagner, sa part revient aux communs. */
    public static Map<Rarete, Double> chances() {
        Map<Rarete, Double> m = new EnumMap<>(Rarete.class);
        for (Rarete r : Rarete.values()) m.put(r, r.poids);
        if (uniques().isEmpty()) { m.remove(Rarete.UNIQUE); m.merge(Rarete.COMMUN, Rarete.UNIQUE.poids, Double::sum); }
        return m;
    }
    /** Tire un objet sans le donner (sert aussi à remplir la roulette). « presque » : seulement du légendaire ou du mythique. */
    public static Objet tirer(boolean presque) { return tirer(presque, null); }
    /** impose : un rang choisi dans la console de triche. */
    private static Objet tirer(boolean presque, Rarete impose) {
        Map<Rarete, Double> m = chances();
        if (presque) m.keySet().retainAll(Set.of(Rarete.LEGENDAIRE, Rarete.MYTHIQUE));
        double t = Math.random() * m.values().stream().mapToDouble(Double::doubleValue).sum();
        Rarete r = null;
        for (var e : m.entrySet()) { r = e.getKey(); if ((t -= e.getValue()) < 0) break; }
        if (impose != null) r = impose;
        if (r == Rarete.COMMUN && Math.random() < 0.5) return new Objet(r, null, null, hasard(List.of(Dechet.values())), false);
        Rarete rang = r;
        Tenue tenue = hasard(r == Rarete.UNIQUE ? uniques() : Tenue.LISTE.stream().filter(x -> x.rarete() == rang).toList());
        Perso perso = tenue.perso() != null ? tenue.perso() : hasard(List.of(Perso.values()));
        return new Objet(r, tenue, perso, null, tenue.possedee(perso));
    }

    /** Ouvre n caisses ; vide si on n'a pas de quoi. Tout est donné et sauvé tout de suite, avant la roulette. */
    public static List<Objet> ouvrir(int n) {
        List<Objet> lot = new ArrayList<>();
        if (Progres.compte("cranes") < PRIX * n) return lot;
        for (int k = 0; k < n; k++) {
            Progres.plus("cranes", -PRIX);
            Progres.plus("ouvertes", 1);
            Objet o = tirer(false, Triche.rarete);
            if (o.dechet != null) Progres.plus(o.dechet.cle(), 1);
            else if (o.doublon) Progres.plus("cranes", DOUBLON);
            else { Progres.ajouter("tenues", o.tenue.cle(o.perso)); Progres.ajouter("nouveautes", o.tenue.cle(o.perso)); }
            if (o.rarete == Rarete.MYTHIQUE) Progres.plus("mythiques", 1);
            if (o.rarete == Rarete.UNIQUE) Progres.plus("uniques", 1);
            lot.add(o);
        }
        Triche.rarete = null;
        Sauvegarde.sauver();
        return lot;
    }
    /* ---------- La réserve du torréfacteur : toujours une tenue qu'on n'a pas encore, tant qu'il en reste ---------- */
    static final int CRANES_PAR_GRAIN = 1000, GRAINS_PRIX = 50, GRAINS_RENDUS = 25;
    private static final Map<Rarete, Integer> POIDS_CAFE = new EnumMap<>(Map.of(Rarete.LEGENDAIRE, 65, Rarete.MYTHIQUE, 30, Rarete.UNIQUE, 5));
    private record Lot(Tenue tenue, Perso perso) { }

    /** Elle ouvre une fois la mission 3 du chapitre 1 réussie : le camion livre le café du Sergent. */
    public static boolean cafeOuvert() { return Progres.compte("campagne.c1m3.normal") + Progres.compte("campagne.c1m3.hardcore") > 0; }
    public static boolean acheterGrains(int n) {
        if (n < 1 || Progres.compte("cranes") < n * CRANES_PAR_GRAIN) return false;
        Progres.plus("cranes", -n * CRANES_PAR_GRAIN);
        Progres.plus("grains", n);
        Sauvegarde.sauver();
        return true;
    }
    private static List<Lot> lots(Rarete r, boolean nouveaux) {
        List<Lot> l = new ArrayList<>();
        for (Tenue t : Tenue.LISTE) if (t.rarete() == r) for (Perso p : t.perso() != null ? new Perso[] { t.perso() } : Perso.values()) if (!nouveaux || !t.possedee(p)) l.add(new Lot(t, p));
        return l;
    }
    /** Les chances en % : la part d'un rang complet va aux autres. Tout est déjà gagné : un doublon, mais jamais d'un unique. */
    public static Map<Rarete, Double> chancesCafe() {
        Map<Rarete, Double> m = new EnumMap<>(Rarete.class);
        for (var e : POIDS_CAFE.entrySet()) if (!lots(e.getKey(), true).isEmpty()) m.put(e.getKey(), (double) e.getValue());
        if (m.isEmpty()) for (Rarete r : List.of(Rarete.LEGENDAIRE, Rarete.MYTHIQUE)) m.put(r, (double) POIDS_CAFE.get(r));
        double total = m.values().stream().mapToDouble(Double::doubleValue).sum();
        m.replaceAll((r, v) -> v / total * 100);
        return m;
    }
    /** Rend null si on n'a pas assez de grains. */
    public static Objet moudre() {
        if (Progres.compte("grains") < GRAINS_PRIX) return null;
        double t = Math.random() * 100;
        Rarete r = null;
        for (var e : chancesCafe().entrySet()) { r = e.getKey(); if ((t -= e.getValue()) < 0) break; }
        List<Lot> neufs = lots(r, true);
        Lot l = hasard(neufs.isEmpty() ? lots(r, false) : neufs);
        Objet o = new Objet(r, l.tenue, l.perso, null, neufs.isEmpty());
        Progres.plus("grains", o.doublon ? GRAINS_RENDUS - GRAINS_PRIX : -GRAINS_PRIX);
        Progres.plus("ouvertes", 1);
        if (o.nouveau()) { Progres.ajouter("tenues", l.tenue.cle(l.perso)); Progres.ajouter("nouveautes", l.tenue.cle(l.perso)); }
        if (r == Rarete.MYTHIQUE) Progres.plus("mythiques", 1);
        if (r == Rarete.UNIQUE) Progres.plus("uniques", 1);
        Sauvegarde.sauver();
        return o;
    }
    private Caisse() { }
}
