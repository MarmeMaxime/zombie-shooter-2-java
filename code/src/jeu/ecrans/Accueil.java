package jeu.ecrans;

import java.util.ArrayList;
import java.util.List;
import jeu.campagne.Campagne;
import jeu.campagne.Mission;
import jeu.monstres.Espece;
import jeu.partie.Partie;
import jeu.persos.Perso;
import jeu.progression.Progres;

/** Ce qu'on nous dit en arrivant au camp : une seule phrase, selon la dernière partie. */
final class Accueil {
    /** qui nul : le Sergent. */
    record Mot(Perso qui, String dit) { }
    private static final String DITS = "accueil";                       // ceux du chapitre 5, une fois chacun
    private static final Mot DOSSIER = new Mot(null, "Ton dossier est dans ta tente. Je ne l'ai pas ouvert."), PLOMBERIE = new Mot(Perso.MIRA, "Le premier de tous, avec de la plomberie. Je suis jalouse.");
    private static List<Mot> partie = List.of();                        // ce qu'on peut dire de la dernière, le plus important d'abord

    /** Une partie de Classique, de Vagues ou de campagne vient de finir. */
    static void finie(Partie p, boolean record) {
        if (p.scenario != null && !(p.scenario instanceof Mission m && !m.bebe)) return;
        List<Mot> l = new ArrayList<>();
        boolean tueParBoss = p.dernierCoup != null && p.dernierCoup.estBoss() && !p.parLeTrain;
        if (p.scenario instanceof Mission m) {
            if (!m.victoire) l.add(tueParBoss ? new Mot(Perso.LASSIE, "Il était grand, au moins ?") : new Mot(Perso.BRUTUS, "Mange. Tu y retournes après."));
        } else {
            if (p.temps < 60) l.add(new Mot(null, "Déjà ?"));
            if (record) l.add(new Mot(Perso.BRUTUS, "J'avais parié contre toi. Je fais la vaisselle."));
            if (tueParBoss) l.add(new Mot(Perso.LASSIE, "Il était grand, au moins ?"));
            if (p.vagues != null && p.vagues.numero >= 20) l.add(new Mot(Perso.LASSIE, "Toi non plus, tu ne dors pas ?"));
        }
        if (p.victimes.keySet().stream().anyMatch(Espece::estBoss) && (!(p.scenario instanceof Mission m) || m.victoire)) l.add(new Mot(Perso.MIRA, "On l'a entendu tomber d'ici."));
        partie = l;
    }
    /** On arrive au camp : quelqu'un parle, s'il y a de quoi. */
    static void arriver(Habitants h) {
        if (Campagne.passee("c5m5")) for (Mot m : List.of(DOSSIER, PLOMBERIE)) {
            String cle = m == DOSSIER ? "dossier" : "plomberie";
            if (!Progres.liste(DITS).contains(cle) && h.accueillir(m)) { Progres.ajouter(DITS, cle); return; }
        }
        if (partie.isEmpty()) return;
        // Celui qui devait parler n'est pas là : le suivant, sinon le Soldat, à sa façon
        if (partie.stream().noneMatch(h::accueillir)) h.accueillir(new Mot(Perso.SOLDAT, "…"));
        partie = List.of();
    }
}
