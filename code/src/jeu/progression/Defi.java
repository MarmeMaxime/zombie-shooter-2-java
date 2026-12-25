package jeu.progression;

import java.util.Arrays;
import java.util.List;
import java.util.function.ToIntFunction;
import jeu.monstres.Espece;
import jeu.persos.Perso;

/** Un défi : il ne se valide qu'en jouant avec son personnage. Chaque perso en a vingt. */
public record Defi(Perso perso, int numero, String nom, String description, int objectif, String unite, int recompense, ToIntFunction<Perso> mesure) {
    /** Rangés du plus simple au plus dur ; le numéro, lui, ne change jamais (il est dans la sauvegarde). */
    public static final List<Defi> LISTE = List.of(
        new Defi(Perso.SOLDAT, 1, "Recrue", "Tuer 50 zombies", 50, "", 40, p -> Progres.compte(p, "total")),
        new Defi(Perso.SOLDAT, 4, "Perce-blindage", "Tuer 15 tanks", 15, "", 100, p -> Progres.tues(p, Espece.TANK)),
        new Defi(Perso.SOLDAT, 6, "Tenir la ligne", "Survivre 5 min en une partie", 300, "s", 100, p -> Progres.meilleur(p, "temps")),
        new Defi(Perso.SOLDAT, 2, "Tireur", "Tuer 300 zombies", 300, "", 100, p -> Progres.compte(p, "total")),
        new Defi(Perso.SOLDAT, 11, "Pluie de plomb", "Utiliser 10 fois Rafale", 10, "", 120, p -> Progres.compte(p, "pouvoirs")),
        new Defi(Perso.SOLDAT, 13, "Chasse aux asticots", "Tuer 40 larves", 40, "", 120, p -> Progres.tues(p, Espece.LARVE)),
        new Defi(Perso.SOLDAT, 7, "Intouchable", "Tenir 90 s sans perdre de vie", 90, "s", 150, p -> Progres.compte(p, "sansDegat")),
        new Defi(Perso.SOLDAT, 12, "Pas de quartier", "Tuer 10 Infirmiers", 10, "", 120, p -> Progres.tues(p, Espece.INFIRMIER)),
        new Defi(Perso.SOLDAT, 17, "Rideau de fumée", "Tuer 20 Émeutiers", 20, "", 120, p -> Progres.tues(p, Espece.EMEUTIER)),
        new Defi(Perso.SOLDAT, 16, "Coup de grisou", "Tuer 15 Mineurs", 15, "", 120, p -> Progres.tues(p, Espece.MINEUR)),
        new Defi(Perso.SOLDAT, 8, "Feu nourri", "Gagner 3000 points en une partie", 3000, "", 150, p -> Progres.meilleur(p, "score")),
        new Defi(Perso.SOLDAT, 14, "Mise en terre", "Vaincre le Fossoyeur", 1, "", 250, p -> Progres.tues(p, Espece.FOSSOYEUR)),
        new Defi(Perso.SOLDAT, 9, "Chasseur de géants", "Vaincre 2 boss", 2, "", 200, p -> Progres.compte(p, "boss")),
        new Defi(Perso.SOLDAT, 18, "Tir à la casse", "Vaincre le Ferrailleur", 1, "", 250, p -> Progres.tues(p, Espece.FERRAILLEUR)),
        new Defi(Perso.SOLDAT, 19, "Vote sanction", "Vaincre le Candidat", 1, "", 300, p -> Progres.tues(p, Espece.CANDIDAT)),
        new Defi(Perso.SOLDAT, 15, "Sentinelle", "Survivre 10 min en une partie", 600, "s", 300, p -> Progres.meilleur(p, "temps")),
        new Defi(Perso.SOLDAT, 5, "Anti-magie", "Tuer 10 magical girls", 10, "", 120, p -> Progres.tues(p, Espece.MAGICALGIRL)),
        new Defi(Perso.SOLDAT, 20, "Sacs de sable", "Terminer la vague 15", 15, "", 250, Progres::meilleureVague),
        new Defi(Perso.SOLDAT, 3, "Tireur d'élite", "Tuer 1000 zombies", 1000, "", 300, p -> Progres.compte(p, "total")),
        new Defi(Perso.SOLDAT, 10, "Dernier rempart", "Survivre 8 min en hardcore", 480, "s", 300, p -> Progres.compte(p, "temps.hardcore")),
        new Defi(Perso.BRUTUS, 1, "Bagarreur", "Tuer 50 zombies", 50, "", 40, p -> Progres.compte(p, "total")),
        new Defi(Perso.BRUTUS, 4, "Doublé", "Tuer 2 zombies d'un seul coup", 2, "", 80, p -> Progres.compte(p, "coupMax")),
        new Defi(Perso.BRUTUS, 8, "Vieux de la vieille", "Survivre 5 min en une partie", 300, "s", 100, p -> Progres.meilleur(p, "temps")),
        new Defi(Perso.BRUTUS, 2, "Cogneur", "Tuer 300 zombies", 300, "", 100, p -> Progres.compte(p, "total")),
        new Defi(Perso.BRUTUS, 11, "Tremblement de terre", "Utiliser 15 fois Onde de choc", 15, "", 120, p -> Progres.compte(p, "pouvoirs")),
        new Defi(Perso.BRUTUS, 6, "Démolisseur", "Tuer 25 tanks", 25, "", 150, p -> Progres.tues(p, Espece.TANK)),
        new Defi(Perso.BRUTUS, 14, "Écrase-larves", "Tuer 40 larves", 40, "", 120, p -> Progres.tues(p, Espece.LARVE)),
        new Defi(Perso.BRUTUS, 12, "Crève-ventre", "Tuer 15 Pondeuses", 15, "", 120, p -> Progres.tues(p, Espece.PONDEUSE)),
        new Defi(Perso.BRUTUS, 16, "Fourrière", "Tuer 20 Chiens", 20, "", 120, p -> Progres.tues(p, Espece.CHIEN)),
        new Defi(Perso.BRUTUS, 13, "Briseur de lignes", "Tuer 15 Anti-émeutes", 15, "", 150, p -> Progres.tues(p, Espece.EMEUTE)),
        new Defi(Perso.BRUTUS, 17, "Fermeture de la mine", "Tuer 20 Mineurs", 20, "", 150, p -> Progres.tues(p, Espece.MINEUR)),
        new Defi(Perso.BRUTUS, 7, "Peau de cuir", "Tenir 90 s sans perdre de vie", 90, "s", 150, p -> Progres.compte(p, "sansDegat")),
        new Defi(Perso.BRUTUS, 5, "Carnage", "Gagner 3000 points en une partie", 3000, "", 150, p -> Progres.meilleur(p, "score")),
        new Defi(Perso.BRUTUS, 15, "Fossoyé", "Vaincre le Fossoyeur", 1, "", 250, p -> Progres.tues(p, Espece.FOSSOYEUR)),
        new Defi(Perso.BRUTUS, 9, "Poids lourd", "Vaincre 2 boss", 2, "", 200, p -> Progres.compte(p, "boss")),
        new Defi(Perso.BRUTUS, 18, "Mise en pièces", "Vaincre le Ferrailleur", 1, "", 250, p -> Progres.tues(p, Espece.FERRAILLEUR)),
        new Defi(Perso.BRUTUS, 19, "Coup de poing sur la table", "Vaincre le Candidat", 1, "", 300, p -> Progres.tues(p, Espece.CANDIDAT)),
        new Defi(Perso.BRUTUS, 20, "Mur porteur", "Terminer la vague 15", 15, "", 250, Progres::meilleureVague),
        new Defi(Perso.BRUTUS, 3, "Broyeur", "Tuer 1000 zombies", 1000, "", 300, p -> Progres.compte(p, "total")),
        new Defi(Perso.BRUTUS, 10, "Increvable", "Survivre 8 min en hardcore", 480, "s", 300, p -> Progres.compte(p, "temps.hardcore")),
        new Defi(Perso.MIRA, 1, "Apprentie", "Tuer 50 zombies", 50, "", 40, p -> Progres.compte(p, "total")),
        new Defi(Perso.MIRA, 4, "Explosion groupée", "Tuer 2 zombies d'un seul coup", 2, "", 80, p -> Progres.compte(p, "coupMax")),
        new Defi(Perso.MIRA, 7, "Sang-froid", "Survivre 5 min en une partie", 300, "s", 100, p -> Progres.meilleur(p, "temps")),
        new Defi(Perso.MIRA, 2, "Artificière", "Tuer 300 zombies", 300, "", 100, p -> Progres.compte(p, "total")),
        new Defi(Perso.MIRA, 5, "Feu d'artifice", "Tuer 3 zombies d'un seul coup", 3, "", 200, p -> Progres.compte(p, "coupMax")),
        new Defi(Perso.MIRA, 11, "Bombardement", "Utiliser 10 fois Tapis de bombes", 10, "", 120, p -> Progres.compte(p, "pouvoirs")),
        new Defi(Perso.MIRA, 12, "Nid d'asticots", "Tuer 60 larves", 60, "", 120, p -> Progres.tues(p, Espece.LARVE)),
        new Defi(Perso.MIRA, 16, "Au ras du sol", "Tuer 30 Rampants", 30, "", 120, p -> Progres.tues(p, Espece.RAMPANT)),
        new Defi(Perso.MIRA, 17, "Pas de fumée sans feu", "Tuer 25 Émeutiers", 25, "", 150, p -> Progres.tues(p, Espece.EMEUTIER)),
        new Defi(Perso.MIRA, 8, "Insaisissable", "Tenir 120 s sans perdre de vie", 120, "s", 180, p -> Progres.compte(p, "sansDegat")),
        new Defi(Perso.MIRA, 15, "Mise à feu", "Vaincre le Fossoyeur", 1, "", 250, p -> Progres.tues(p, Espece.FOSSOYEUR)),
        new Defi(Perso.MIRA, 13, "Pelleteuse", "Détruire 15 tombes", 15, "", 150, p -> Progres.tues(p, Espece.TOMBE)),
        new Defi(Perso.MIRA, 9, "Démolition", "Vaincre 2 boss", 2, "", 200, p -> Progres.compte(p, "boss")),
        new Defi(Perso.MIRA, 18, "Pièces détachées", "Vaincre le Ferrailleur", 1, "", 250, p -> Progres.tues(p, Espece.FERRAILLEUR)),
        new Defi(Perso.MIRA, 19, "Explosion des sondages", "Vaincre le Candidat", 1, "", 300, p -> Progres.tues(p, Espece.CANDIDAT)),
        new Defi(Perso.MIRA, 14, "Bouquet final", "Tuer 4 zombies d'un seul coup", 4, "", 250, p -> Progres.compte(p, "coupMax")),
        new Defi(Perso.MIRA, 6, "Duel de magiciennes", "Tuer 10 magical girls", 10, "", 120, p -> Progres.tues(p, Espece.MAGICALGIRL)),
        new Defi(Perso.MIRA, 20, "Onde de souffle", "Terminer la vague 15", 15, "", 250, Progres::meilleureVague),
        new Defi(Perso.MIRA, 3, "Pluie de feu", "Tuer 1000 zombies", 1000, "", 300, p -> Progres.compte(p, "total")),
        new Defi(Perso.MIRA, 10, "Reine du chaos", "Survivre 8 min en hardcore", 480, "s", 300, p -> Progres.compte(p, "temps.hardcore")),
        new Defi(Perso.LASSIE, 1, "Étincelle", "Tuer 50 zombies", 50, "", 40, p -> Progres.compte(p, "total")),
        new Defi(Perso.LASSIE, 4, "Court-circuit", "Tuer 2 zombies d'un seul coup", 2, "", 80, p -> Progres.compte(p, "coupMax")),
        new Defi(Perso.LASSIE, 7, "Coupe-circuit", "Tuer 15 Joggeurs", 15, "", 120, p -> Progres.tues(p, Espece.JOGGEUR)),
        new Defi(Perso.LASSIE, 2, "Survoltée", "Tuer 300 zombies", 300, "", 100, p -> Progres.compte(p, "total")),
        new Defi(Perso.LASSIE, 5, "Réaction en chaîne", "Tuer 3 zombies d'un seul coup", 3, "", 200, p -> Progres.compte(p, "coupMax")),
        new Defi(Perso.LASSIE, 11, "Avis de tempête", "Utiliser 10 fois Orage", 10, "", 120, p -> Progres.compte(p, "pouvoirs")),
        new Defi(Perso.LASSIE, 8, "Mise à la terre", "Tenir 90 s sans perdre de vie", 90, "s", 150, p -> Progres.compte(p, "sansDegat")),
        new Defi(Perso.LASSIE, 13, "Électrochoc", "Tuer 10 Infirmiers", 10, "", 120, p -> Progres.tues(p, Espece.INFIRMIER)),
        new Defi(Perso.LASSIE, 17, "Lampe grillée", "Tuer 20 Mineurs", 20, "", 150, p -> Progres.tues(p, Espece.MINEUR)),
        new Defi(Perso.LASSIE, 15, "Foudroyé", "Vaincre le Fossoyeur", 1, "", 250, p -> Progres.tues(p, Espece.FOSSOYEUR)),
        new Defi(Perso.LASSIE, 12, "Orage parfait", "Tuer 5 zombies d'un seul coup", 5, "", 250, p -> Progres.compte(p, "coupMax")),
        new Defi(Perso.LASSIE, 9, "Haute tension", "Vaincre 2 boss", 2, "", 200, p -> Progres.compte(p, "boss")),
        new Defi(Perso.LASSIE, 18, "Bon conducteur", "Vaincre le Ferrailleur", 1, "", 250, p -> Progres.tues(p, Espece.FERRAILLEUR)),
        new Defi(Perso.LASSIE, 19, "Coupure générale", "Vaincre le Candidat", 1, "", 300, p -> Progres.tues(p, Espece.CANDIDAT)),
        new Defi(Perso.LASSIE, 6, "Paratonnerre", "Tuer 10 magical girls", 10, "", 120, p -> Progres.tues(p, Espece.MAGICALGIRL)),
        new Defi(Perso.LASSIE, 16, "Micro coupé", "Tuer 10 Divas (hardcore)", 10, "", 200, p -> Progres.tues(p, Espece.CHANTEUSE)),
        new Defi(Perso.LASSIE, 14, "Ne bouge plus", "Tuer 10 Boxeurs (hardcore)", 10, "", 200, p -> Progres.tues(p, Espece.BOXEUR)),
        new Defi(Perso.LASSIE, 20, "Courant marin", "Terminer la vague 15", 15, "", 250, Progres::meilleureVague),
        new Defi(Perso.LASSIE, 3, "Orage", "Tuer 1000 zombies", 1000, "", 300, p -> Progres.compte(p, "total")),
        new Defi(Perso.LASSIE, 10, "Tempête", "Survivre 8 min en hardcore", 480, "s", 300, p -> Progres.compte(p, "temps.hardcore"))
    );

    String id() { return perso.name().toLowerCase() + "_" + numero; }
    public int valeur() { return mesure.applyAsInt(perso); }
    public boolean reussi() { return Progres.liste("defis").contains(id()); }

    public static List<Defi> de(Perso p) { return LISTE.stream().filter(d -> d.perso == p).toList(); }
    public static int reussis(Perso p) { return (int) de(p).stream().filter(Defi::reussi).count(); }
    public static int reussis() { return Arrays.stream(Perso.values()).mapToInt(Defi::reussis).sum(); }
}
