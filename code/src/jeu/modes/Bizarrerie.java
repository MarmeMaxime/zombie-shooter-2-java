package jeu.modes;

import java.util.*;
import java.util.function.Predicate;
import jeu.campagne.Campagne;
import jeu.monstres.Espece;
import jeu.partie.Surprises;
import jeu.persos.Perso;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Les règles bizarres de la partie sur mesure. Chaque partie a les siennes : rien n'en reste pour la suivante. */
public enum Bizarrerie {
    GEANTS("Zombies géants", "Tout le monde a bien grandi."),
    MINUSCULES("Zombies minuscules", "Vise bien, et vise bas."),
    INVERSE("Commandes inversées", "Haut descend, bas monte."),
    MIROIR("Miroir", "Tout est retourné : ils arrivent de l'autre côté."),
    CHIENS("Il pleut des Chiens", "Une averse de temps en temps.", "Pas encore : il manque un monstre à rencontrer.", lieu -> SurMesure.connu(Espece.CHIEN)),
    MOONWALK("Moonwalk", "Les zombies avancent à reculons."),
    DISCO("Disco", "Les lumières de la piste, toute la partie."),
    TRAIN("Heure de pointe", "Le train fantôme passe sans arrêt.", "Il faut un décor avec des rails.", Surprises::rails),
    VERRE("Verre", "Tout se casse en un coup. Toi aussi."),
    POPCORN("Popcorn", "Un zombie mort en fait parfois sauter deux petits."),
    ROULETTE("Roulette", "Ton perso change au hasard toutes les 20 secondes.", "Il faut au moins deux persos débloqués.", lieu -> persos().size() > 1),
    SOLEIL("Un, deux, trois, soleil", "Ils n'avancent que si tu bouges ou tires."),
    LEVURE("Levure", "Plus un zombie attend, plus il gonfle."),
    SAVONNETTE("Savonnette", "Le sol glisse : tu continues sur ta lancée."),
    BALLONS("Ballons", "Les zombies morts gonflent et s'envolent."),
    RICOCHET("Ricochet", "Les tirs ratés rebondissent sur les bords."),
    FAUSSE_ALERTE("Fausse alerte", "On annonce un boss. Il vient une fois sur cinq.");

    private static final String CLE = "surmesure.regles";
    public final String nom, phrase, empeche;            // empeche : pourquoi elle ne marche pas ici
    private final Predicate<String> possible;     // selon le décor
    Bizarrerie(String nom, String phrase) { this(nom, phrase, "", lieu -> true); }
    Bizarrerie(String nom, String phrase, String empeche, Predicate<String> possible) { this.nom = nom; this.phrase = phrase; this.empeche = empeche; this.possible = possible; }

    static List<Perso> persos() { return Arrays.stream(Perso.values()).filter(Campagne::debloque).toList(); }
    public boolean possible() { return possible.test(SurMesure.lieu().id()); }
    public boolean cochee() { return Progres.liste(CLE).contains(name()); }
    /** Géants et minuscules : pas les deux à la fois. */
    private Bizarrerie contraire() { return this == GEANTS ? MINUSCULES : this == MINUSCULES ? GEANTS : null; }

    public void basculer() {
        if (cochee()) Progres.retirer(CLE, name());
        else { if (contraire() != null) Progres.retirer(CLE, contraire().name()); Progres.ajouter(CLE, name()); }
        Sauvegarde.sauver();
    }
    /** Cochées, et qui marchent dans ce décor : une case grisée garde sa coche pour plus tard. */
    public static Set<Bizarrerie> actives() {
        Set<Bizarrerie> s = EnumSet.noneOf(Bizarrerie.class);
        for (Bizarrerie b : values()) if (b.cochee() && b.possible()) s.add(b);
        return s;
    }
    public static void toutDecocher() { for (Bizarrerie b : values()) Progres.retirer(CLE, b.name()); Sauvegarde.sauver(); }
    /** Deux ou trois, qui vont ensemble. */
    public static void auHasard() {
        toutDecocher();
        List<Bizarrerie> l = new ArrayList<>(Arrays.stream(values()).filter(Bizarrerie::possible).toList());
        Collections.shuffle(l);
        for (int n = Math.random() < 0.5 ? 2 : 3; n > 0; n--) { Bizarrerie b = l.removeFirst(); l.remove(b.contraire()); b.basculer(); }
    }
}
