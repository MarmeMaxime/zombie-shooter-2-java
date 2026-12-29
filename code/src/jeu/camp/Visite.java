package jeu.camp;

import java.util.ArrayList;
import java.util.List;
import jeu.base.Donnees;
import jeu.campagne.Campagne;
import jeu.partie.Dialogue.Replique;
import jeu.partie.Orateur;
import jeu.persos.Perso;
import jeu.progression.Progres;

/** Une petite scène sur laquelle on tombe parfois en entrant dans une tente (camp/visites.json). dehors : elle finit par nous mettre à la porte. */
public record Visite(String id, Tente tente, List<Replique> lignes, boolean dehors) {
    public static final List<Visite> LISTE = lire();
    private static final String VUES = "visites";
    private static final double JAMAIS_VUE = 0.3, DEJA_VUE = 0.08;
    private static final int PATIENCE = 5;            // après tant de tentes sans personne, il se passe quelque chose
    /** Pour la console : la prochaine visite (vide : aucune ; null : au hasard). */
    public static String forcee;
    private static int rien;

    private static List<Visite> lire() {
        List<Visite> l = new ArrayList<>();
        for (Donnees d : Donnees.lire("camp/visites").liste())
            l.add(new Visite(d.texte("id"), Tente.valueOf(d.texte("tente")), d.liste("lignes").stream().map(r -> Replique.de(Orateur.valueOf(r.liste().get(0).texte()), r.liste().get(1).texte())).toList(), d.a("dehors")));
        return List.copyOf(l);
    }
    /** Ceux qui y sont, dans l'ordre où ils parlent. */
    List<Orateur> qui() { return lignes.stream().map(Replique::qui).distinct().toList(); }
    /** Le perso derrière ce nom ; null : le Sergent. */
    static Perso perso(Orateur o) { return o == Orateur.SERGENT ? null : Perso.valueOf(o.name()); }
    private boolean possible() { return qui().stream().map(Visite::perso).allMatch(p -> p == null || Campagne.debloque(p)); }

    /** On entre dans cette tente : la scène qui s'y joue, ou null. */
    static Visite tirer(Tente t) {
        List<Visite> l = LISTE.stream().filter(v -> v.tente == t && v.possible()).toList();
        if (forcee != null) return l.stream().filter(v -> v.id.equals(forcee)).findFirst().orElse(null);
        if (l.isEmpty()) return null;
        Visite v = l.get((int) (Math.random() * l.size()));
        boolean vue = Progres.liste(VUES).contains(v.id);
        if (Math.random() >= (vue ? DEJA_VUE : ++rien > PATIENCE ? 1 : JAMAIS_VUE)) return null;
        rien = 0;
        return v;
    }
    /** Écoutée jusqu'au bout. */
    void vue() { if (forcee == null) Tente.noter(VUES, id); }
    public static int vues() { return Progres.liste(VUES).size(); }
}
