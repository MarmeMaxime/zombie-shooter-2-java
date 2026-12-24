package jeu;

import java.util.Arrays;
import java.util.List;

/** Qui peut monter sur le ring : les persos du camp, dans la tenue qu'ils portent, et ceux qui n'existent que pour la boxe. */
enum Pugiliste {
    SOLDAT(Perso.SOLDAT, Bot.Habitude.METHODIQUE, "Ne feinte jamais. Ne pardonne rien."),
    BRUTUS(Perso.BRUTUS, Bot.Habitude.FONCEUR, "Attaque sans arrêt."),
    MIRA(Perso.MIRA, Bot.Habitude.GUETTEUR, "Attend ta faute, bien à l'abri."),
    LASSIE(Perso.LASSIE, Bot.Habitude.FEINTEUR, "Feinte, et punit ceux qui y croient."),
    SERGENT(null, Bot.Habitude.RENARD, "Prend son temps, et s'habitue à toi.");

    private final Perso perso;              // null : il ne joue à rien d'autre
    private final Bot.Habitude habitude;    // sa façon de se battre, quand c'est un bot
    final String nom, style;
    Pugiliste(Perso perso, Bot.Habitude habitude, String style) { this.perso = perso; this.habitude = habitude; this.style = style; nom = perso == null ? "Sergent" : perso.nom; }

    static Pugiliste de(Perso p) { return valueOf(p.name()); }
    /** Ceux qu'on peut choisir ; un autre n'apparaît nulle part. */
    static List<Pugiliste> disponibles() { return Arrays.stream(values()).filter(q -> q.perso != null ? Campagne.debloque(q.perso) : CombatSergent.battu()).toList(); }
    /** De quoi ouvrir une partie, qui veut des persos : sur le ring, seul le pugiliste compte. */
    static List<Perso> persos(List<Pugiliste> l) { return l.stream().map(q -> q.perso == null ? Perso.SOLDAT : q.perso).toList(); }

    Bot bot(boolean hardcore) { return new Bot(hardcore, habitude, new java.util.Random()); }
    /** Face à un autre bot. */
    Bot entreBots(boolean hardcore) { return new Bot(hardcore, habitude.entreBots(), new java.util.Random()); }
    Orateur orateur() { return Orateur.valueOf(name()); }
    Tenue tenue() { return perso == null ? null : Tenue.portee(perso); }
    /** Ses images ; une tenue qui n'en a pas laisse la place à la tenue d'origine. */
    String dossier() {
        if (perso == null) return "campagne/sergent/boxe/";
        String d = Tenue.dossier(perso, tenue()) + "boxe/";
        return Images.existe(d + "garde1") ? d : Tenue.dossier(perso, null) + "boxe/";
    }
}
