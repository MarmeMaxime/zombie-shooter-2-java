package jeu.progression;

import java.util.*;
import jeu.monstres.Espece;
import jeu.partie.Conseils;
import jeu.partie.Partie;
import jeu.persos.Perso;

/** Ce que la partie en cours rapporte aux compteurs, aux succès et aux défis. */
public final class Suivi {
    private static final class Coup { int victimes; double t; Perso perso; }

    private final Partie p;
    private Perso perso;                                       // (au relais, celui qui joue)
    private final Set<Perso> joueurs = new LinkedHashSet<>();  // tous ceux qui ont joué
    private final String mode;
    private final Map<Object, Coup> coups = new HashMap<>();   // les victimes de chaque tir
    private Object groupe;                                     // un pouvoir qui frappe plusieurs fois compte pour un seul coup
    private double debutSansDegat;
    private int secondes;
    public boolean actif = true;                                      // (l'entraînement et les triches ne comptent pas)
    public final List<String> succes = new ArrayList<>(), defis = new ArrayList<>();

    public Suivi(Partie p) { this.p = p; perso = p.joueur.perso; joueurs.add(perso); mode = p.hardcore ? ".hardcore" : ".normal"; }

    public void releve(Perso suivant) { perso = suivant; joueurs.add(suivant); }
    /** À deux : il joue aussi. */
    public void rejoint(Perso autre) { joueurs.add(autre); }
    private boolean collectif() { return p.scenario != null && p.scenario.collectif(); }

    public void rencontre(Espece e) { if (!actif) return; Fiche.rencontre(e); Conseils.monstre(p, e); }

    /** Tout ce qui meurt pendant l'action compte comme un seul coup. */
    public void groupe(Object cle, Runnable action) {
        groupe = cle;
        try { action.run(); } finally { groupe = null; }
    }

    public void victime(Espece e, int tir) {
        if (!actif) return;
        Perso perso = collectif() ? p.tirs.auteur(tir).perso() : this.perso;
        Progres.plus("tues." + e.id(), 1);
        Progres.plus(Progres.cle(perso, "tues." + e.id()), 1);
        Progres.plus(Progres.cle(perso, "total"), 1);
        if (e.estBoss()) { Progres.plus("bossTues", 1); Progres.plus(Progres.cle(perso, "boss"), 1); }
        Coup c = coups.computeIfAbsent(groupe != null ? groupe : (Object) tir, k -> new Coup());
        if (c.victimes++ == 0) { c.t = p.temps; c.perso = perso; }
        verifier(perso);
    }
    public void compter(String quoi, int combien) {
        if (!actif) return;
        Progres.plus(quoi, combien);
        succes.addAll(Progres.verifierSucces());
    }
    /** Un exploit de la partie, à garder s'il est meilleur que le précédent. */
    public void atteindre(String quoi, int valeur) {
        if (!actif) return;
        Progres.auMoins(quoi, valeur);
        succes.addAll(Progres.verifierSucces());
    }
    public void pouvoir(Perso perso) {
        if (!actif) return;
        Progres.plus(Progres.cle(perso, "pouvoirs"), 1);
        compter("pouvoirs", 1);
    }
    public double debutSansDegat() { return debutSansDegat; }
    /** Une partie mise de côté reprend là où elle en était. */
    public void reprendre(boolean actif, double debutSansDegat, List<String> succes, List<String> defis) {
        this.actif = actif;
        this.debutSansDegat = debutSansDegat;
        this.succes.addAll(succes);
        this.defis.addAll(defis);
    }
    public void degat() { debutSansDegat = p.temps; }

    public void maj(double dt) {
        if (!actif) return;
        for (Iterator<Coup> i = coups.values().iterator(); i.hasNext(); ) {
            Coup c = i.next();
            if (c.victimes > Math.max(1, Progres.compte(c.perso, "coupMax"))) { Progres.auMoins(Progres.cle(c.perso, "coupMax"), c.victimes); verifier(c.perso); }
            if (p.temps - c.t > 3) i.remove();
        }
        if ((int) p.temps != (int) (p.temps - dt)) seconde();
    }
    private void seconde() {
        if (!collectif()) {   // (au relais ou à deux, tenir longtemps n'est l'exploit de personne en particulier)
            for (String debut : new String[] { "", Progres.cle(perso, "") }) {
                Progres.auMoins(debut + "temps" + mode, (int) p.temps);
                Progres.auMoins(debut + "score" + mode, p.gagnes);
            }
            Progres.auMoins(Progres.cle(perso, "sansDegat"), (int) (p.temps - debutSansDegat));
        }
        verifier();
        if (++secondes % 10 == 0) Sauvegarde.sauver();   // si l'appli est coupée, on ne perd presque rien
    }
    public void vagueTerminee(int numero) {
        if (!actif) return;
        Progres.auMoins("meilleureVague", numero);
        Progres.auMoins(Sauvegarde.cle(perso, p.regles(), true, "vague"), numero);
        verifier();
    }
    public void finPartie() {
        if (!actif) return;
        Progres.plus("parties", 1);
        for (Perso q : joueurs) {
            Progres.plus(Progres.cle(q, "parties"), 1);
            Progres.ajouter("persosJoues", q.name().toLowerCase());
        }
        seconde();
        Sauvegarde.sauver();
    }
    void verifier() { if (collectif()) joueurs.forEach(this::verifier); else verifier(perso); }
    private void verifier(Perso perso) {
        defis.addAll(Progres.verifierDefis(perso));
        succes.addAll(Progres.verifierSucces());
    }
}
