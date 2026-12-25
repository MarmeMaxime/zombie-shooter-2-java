package jeu.partie;

import java.util.*;
import jeu.base.Donnees;
import jeu.campagne.Mission;

/** Ce qui se dit pendant une mission sans arrêter le jeu : une réplique après l'autre, et chaque sujet une seule fois. */
public final class Bavardage {
    private final Mission m;
    private final double rythme;
    private final Deque<Donnees> file = new ArrayDeque<>();
    private final Set<String> dits = new HashSet<>();
    private double reste;

    public Bavardage(Mission m, double rythme) { this.m = m; this.rythme = rythme; }
    public boolean silence() { return file.isEmpty() && reste <= 0; }
    public boolean rienEnAttente() { return file.isEmpty(); }
    public boolean dit(String sujet) { return dits.contains(sujet); }
    /** Vrai la première fois qu'on aborde ce sujet. */
    boolean nouveau(String sujet) { return dits.add(sujet); }
    public void ajouter(List<Donnees> lignes) { file.addAll(lignes); }
    public void uneFois(String sujet, List<Donnees> lignes) { if (nouveau(sujet)) ajouter(lignes); }
    /** Celle-ci passe devant tout le monde. */
    public void toutDeSuite(Donnees ligne) { file.addFirst(ligne); reste = Math.min(reste, 0); }
    public void vider() { file.clear(); reste = 0; }
    public static Donnees ligne(String qui, String texte) { return new Donnees(Map.of("qui", qui, "texte", texte)); }
    void dire(Donnees l) { m.dire(Donnees.orateur(l.texte("qui")), l.texte("texte")); }

    /** Rend la réplique qui vient de commencer (vide sinon). */
    public Donnees maj(double dt) {
        reste -= dt;
        if (reste > 0 || file.isEmpty()) return Donnees.RIEN;
        Donnees l = file.poll();
        dire(l);
        reste = rythme;
        return l;
    }
}
