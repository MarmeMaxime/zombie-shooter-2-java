package jeu;

import java.util.*;

/** Ce que la partie en cours rapporte aux compteurs, aux succès et aux défis. */
final class Suivi {
    private static final class Coup { int victimes; double t; }

    private final Partie p;
    private final Perso perso;
    private final String mode;
    private final Map<Object, Coup> coups = new HashMap<>();   // les victimes de chaque tir
    private Object groupe;                                     // un pouvoir qui frappe plusieurs fois compte pour un seul coup
    private double debutSansDegat;
    private int secondes;
    boolean actif = true;                                      // (l'entraînement et les triches ne comptent pas)
    final List<String> succes = new ArrayList<>(), defis = new ArrayList<>();

    Suivi(Partie p) { this.p = p; perso = p.joueur.perso; mode = p.hardcore ? ".hardcore" : ".normal"; }

    void rencontre(Espece e) { if (!actif) return; Fiche.rencontre(e); Conseils.monstre(p, e); }

    /** Tout ce qui meurt pendant l'action compte comme un seul coup. */
    void groupe(Object cle, Runnable action) {
        groupe = cle;
        try { action.run(); } finally { groupe = null; }
    }

    void victime(Espece e, int tir) {
        if (!actif) return;
        Progres.plus("tues." + e.id(), 1);
        Progres.plus(Progres.cle(perso, "tues." + e.id()), 1);
        Progres.plus(Progres.cle(perso, "total"), 1);
        if (e.estBoss()) { Progres.plus("bossTues", 1); Progres.plus(Progres.cle(perso, "boss"), 1); }
        Coup c = coups.computeIfAbsent(groupe != null ? groupe : (Object) tir, k -> new Coup());
        if (c.victimes++ == 0) c.t = p.temps;
        verifier();
    }
    void compter(String quoi, int combien) {
        if (!actif) return;
        Progres.plus(quoi, combien);
        succes.addAll(Progres.verifierSucces());
    }
    void pouvoir() {
        if (!actif) return;
        Progres.plus(Progres.cle(perso, "pouvoirs"), 1);
        compter("pouvoirs", 1);
    }
    void degat() { debutSansDegat = p.temps; }

    void maj(double dt) {
        if (!actif) return;
        for (Iterator<Coup> i = coups.values().iterator(); i.hasNext(); ) {
            Coup c = i.next();
            if (c.victimes > Math.max(1, Progres.compte(perso, "coupMax"))) { Progres.auMoins(Progres.cle(perso, "coupMax"), c.victimes); verifier(); }
            if (p.temps - c.t > 3) i.remove();
        }
        if ((int) p.temps != (int) (p.temps - dt)) seconde();
    }
    private void seconde() {
        for (String debut : new String[] { "", Progres.cle(perso, "") }) {
            Progres.auMoins(debut + "temps" + mode, (int) p.temps);
            Progres.auMoins(debut + "score" + mode, p.gagnes);
        }
        Progres.auMoins(Progres.cle(perso, "sansDegat"), (int) (p.temps - debutSansDegat));
        verifier();
        if (++secondes % 10 == 0) Sauvegarde.sauver();   // si l'appli est coupée, on ne perd presque rien
    }
    void vagueTerminee(int numero) {
        if (!actif) return;
        Progres.auMoins("meilleureVague", numero);
        Progres.auMoins(Sauvegarde.cle(perso, p.regles(), true, "vague"), numero);
        verifier();
    }
    void finPartie() {
        if (!actif) return;
        Progres.plus("parties", 1);
        Progres.plus(Progres.cle(perso, "parties"), 1);
        Progres.ajouter("persosJoues", perso.name().toLowerCase());
        seconde();
        Sauvegarde.sauver();
    }
    void verifier() {
        defis.addAll(Progres.verifierDefis(perso));
        succes.addAll(Progres.verifierSucces());
    }
}
