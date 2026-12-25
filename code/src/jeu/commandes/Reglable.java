package jeu.commandes;

import static java.awt.event.KeyEvent.*;
import java.awt.event.KeyEvent;
import java.util.*;
import java.util.stream.Collectors;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Une action dont on choisit les touches dans les options : celles du jeu (Commande), celles du mode à deux (CommandeDuo) ou de la boxe (CommandeBoxe).
 *  Un bouton de la souris est une touche comme une autre, avec un numéro négatif. */
public interface Reglable {
    int CLIC_GAUCHE = -1, CLIC_MOLETTE = -2, CLIC_DROIT = -3;

    String nom();
    /** Où son choix est gardé dans la sauvegarde. */
    String cle();
    List<Integer> parDefaut();
    /** Toutes celles du même jeu de touches : une touche n'y fait jamais deux choses. */
    Reglable[] famille();
    /** Accepte-t-elle un bouton de la souris ? */
    default boolean souris() { return false; }
    /** Garde-t-elle à la fois ses touches et son bouton de souris ? Changer l'un ne touche alors pas à l'autre. */
    default boolean lesDeux() { return false; }

    private List<Integer> choix() { return Progres.liste(cle()).stream().map(Integer::valueOf).toList(); }
    private void choisir(List<Integer> l) { Sauvegarde.poser(cle(), l.stream().map(String::valueOf).collect(Collectors.joining(","))); }
    default boolean priseAilleurs(int code) { return Arrays.stream(famille()).anyMatch(c -> c != this && c.choix().contains(code)); }

    /** Sans choix : les touches par défaut, moins celles qu'une autre action a prises. */
    default List<Integer> touches() {
        List<Integer> l = choix();
        return !l.isEmpty() ? l : parDefaut().stream().filter(c -> !priseAilleurs(c)).toList();
    }
    /** Donne une autre touche à cette action. Une touche ne fait jamais deux choses, et aucune action ne reste sans touche. */
    default void changer(int code) {
        java.util.function.Predicate<Integer> pareille = c -> !lesDeux() || c < 0 == code < 0;   // une touche remplace une touche, un clic remplace un clic
        List<Integer> anciennes = touches().stream().filter(c -> c != code && pareille.test(c)).toList(), gardees = touches().stream().filter(c -> !pareille.test(c)).toList();
        Map<Reglable, List<Integer>> avant = new LinkedHashMap<>();
        for (Reglable c : famille()) avant.put(c, c.touches());
        choisir(ranger(gardees, List.of(code)));                 // d'abord : une touche libérée en route irait à une autre action
        for (Reglable autre : famille()) {
            if (autre == this || !avant.get(autre).contains(code)) continue;
            List<Integer> reste = avant.get(autre).stream().filter(c -> c != code).toList();
            List<Integer> echange = reste.stream().anyMatch(pareille) ? List.of() : !anciennes.isEmpty() ? List.of(anciennes.getFirst())
                : autre.parDefaut().stream().filter(c -> c != code && pareille.test(c) && !autre.priseAilleurs(c)).toList();
            autre.choisir(ranger(reste, echange));
        }
        Sauvegarde.sauver();
    }
    /** Le clavier d'abord : c'est la première touche qu'on montre partout. */
    private static List<Integer> ranger(List<Integer> a, List<Integer> b) { return java.util.stream.Stream.concat(a.stream(), b.stream()).sorted(Comparator.comparing(c -> c < 0)).toList(); }
    static void toutParDefaut(Reglable[] famille) { for (Reglable c : famille) c.choisir(List.of()); Sauvegarde.sauver(); }

    /** Sa première touche, pour la barre du haut et les textes. */
    default String libelle() { return touches().isEmpty() ? "—" : nomTouche(touches().getFirst()); }
    default String libelles() { return touches().isEmpty() ? "—" : touches().stream().map(Reglable::nomTouche).distinct().collect(Collectors.joining(" / ")); }
    static String nomTouche(int code) {
        return switch (code) {
            case CLIC_GAUCHE -> "Clic gauche"; case CLIC_DROIT -> "Clic droit"; case CLIC_MOLETTE -> "Clic molette";
            case VK_UP -> "↑"; case VK_DOWN -> "↓"; case VK_LEFT -> "←"; case VK_RIGHT -> "→";
            case VK_SPACE -> "Espace"; case VK_ESCAPE -> "Échap"; case VK_SHIFT -> "Maj"; case VK_ENTER -> "Entrée";
            case VK_BACK_SPACE -> "Retour arrière"; case VK_DELETE -> "Suppr"; case VK_TAB -> "Tab"; case VK_CONTROL -> "Ctrl"; case VK_ALT -> "Alt"; case VK_ALT_GRAPH -> "Alt Gr";
            default -> {
                if (code < 0) yield "Souris " + -code;
                if (code >= 0x1000000) yield String.valueOf((char) (code - 0x1000000)).toUpperCase();   // é, è, à, ç…
                if (code >= VK_NUMPAD0 && code <= VK_NUMPAD9) yield "Num " + (code - VK_NUMPAD0);
                yield KeyEvent.getKeyText(code);
            }
        };
    }
}
