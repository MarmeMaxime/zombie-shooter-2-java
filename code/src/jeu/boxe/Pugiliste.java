package jeu.boxe;

import java.util.Arrays;
import java.util.List;
import jeu.base.Images;
import jeu.campagne.Campagne;
import jeu.partie.Orateur;
import jeu.persos.Perso;
import jeu.persos.Tenue;

/** Qui peut monter sur le ring : les persos du camp, dans la tenue qu'ils portent, et ceux qui n'existent que pour la boxe. */
public enum Pugiliste {
    SOLDAT(Perso.SOLDAT, Bot.Habitude.METHODIQUE, "Ne feinte jamais. Ne pardonne rien."),
    BRUTUS(Perso.BRUTUS, Bot.Habitude.FONCEUR, "Attaque sans arrêt."),
    MIRA(Perso.MIRA, Bot.Habitude.GUETTEUR, "Attend ta faute, bien à l'abri."),
    LASSIE(Perso.LASSIE, Bot.Habitude.FEINTEUR, "Feinte, et punit ceux qui y croient."),
    SERGENT(null, Bot.Habitude.RENARD, "Prend son temps, et s'habitue à toi."),
    GEGE(null, null, "Que des coups forts. Garde incassable.");   // dans l'arène des bots seulement

    final Perso perso;                      // null : il ne joue à rien d'autre
    private final Bot.Habitude habitude;    // sa façon de se battre, quand c'est un bot
    public final String nom, style;
    Pugiliste(Perso perso, Bot.Habitude habitude, String style) { this.perso = perso; this.habitude = habitude; this.style = style; nom = perso != null ? perso.nom : habitude == null ? "Gégé" : "Sergent"; }

    static Pugiliste de(Perso p) { return valueOf(p.name()); }
    /** Ceux qu'on peut choisir ; un autre n'apparaît nulle part. */
    public static List<Pugiliste> disponibles() { return Arrays.stream(values()).filter(q -> q.perso != null ? Campagne.debloque(q.perso) : q == SERGENT && CombatSergent.battu()).toList(); }
    /** De quoi ouvrir une partie, qui veut des persos : sur le ring, seul le pugiliste compte. */
    static List<Perso> persos(List<Pugiliste> l) { return l.stream().map(q -> q.perso == null ? Perso.SOLDAT : q.perso).toList(); }

    Combat.Adversaire bot(boolean hardcore) { return this == GEGE ? new Colosse(hardcore) : new Bot(hardcore, habitude, new java.util.Random()); }
    /** Face à un autre bot. Brutus s'est déjà battu contre Gégé : il sait comment s'y prendre. */
    Combat.Adversaire entreBots(boolean hardcore, Pugiliste autre) {
        if (this == GEGE) return bot(hardcore);
        boolean sait = this == BRUTUS && autre == GEGE;
        Bot b = new Bot(hardcore, sait ? Bot.Habitude.FONCEUR_CONTRE_GEGE : habitude.entreBots(), new java.util.Random());
        return autre != GEGE ? b : b.perplexe(sait ? hardcore ? 0.5 : 0.7 : hardcore ? 0.35 : 0.88);
    }
    Orateur orateur() { return this == GEGE ? Orateur.GORILLE : Orateur.valueOf(name()); }
    /** Celle qu'il porte partout ailleurs. */
    public Tenue tenue() { return perso == null ? null : Tenue.portee(perso); }
    /** Ses images dans cette tenue ; une qui n'en a pas laisse la place à la tenue d'origine. */
    String dossier(Tenue tenue) {
        if (perso == null) return this == GEGE ? "campagne/gege/boxe/" : "campagne/sergent/boxe/";
        String d = Tenue.dossier(perso, tenue) + "boxe/";
        return Images.existe(d + "garde1") ? d : Tenue.dossier(perso, null) + "boxe/";
    }
}
