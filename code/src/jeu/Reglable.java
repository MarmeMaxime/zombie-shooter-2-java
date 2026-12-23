package jeu;

import static java.awt.event.KeyEvent.*;
import java.awt.event.KeyEvent;
import java.util.*;
import java.util.stream.Collectors;

/** Une action dont on choisit les touches dans les options : celles du jeu (Commande), celles du mode à deux (CommandeDuo) ou de la boxe (CommandeBoxe).
 *  Un bouton de la souris est une touche comme une autre, avec un numéro négatif. */
interface Reglable {
    int CLIC_GAUCHE = -1, CLIC_MOLETTE = -2, CLIC_DROIT = -3;

    String nom();
    /** Où son choix est gardé dans la sauvegarde. */
    String cle();
    List<Integer> parDefaut();
    /** Toutes celles du même jeu de touches : une touche n'y fait jamais deux choses. */
    Reglable[] famille();
    /** Accepte-t-elle un bouton de la souris ? */
    default boolean souris() { return false; }

    private List<Integer> choix() { return Progres.liste(cle()).stream().map(Integer::valueOf).toList(); }
    private void choisir(List<Integer> l) { Sauvegarde.poser(cle(), l.stream().map(String::valueOf).collect(Collectors.joining(","))); }
    private boolean priseAilleurs(int code) { return Arrays.stream(famille()).anyMatch(c -> c != this && c.choix().contains(code)); }

    /** Sans choix : les touches par défaut, moins celles qu'une autre action a prises. */
    default List<Integer> touches() {
        List<Integer> l = choix();
        return !l.isEmpty() ? l : parDefaut().stream().filter(c -> !priseAilleurs(c)).toList();
    }
    /** Donne une autre touche à cette action. Une touche ne fait jamais deux choses, et aucune action ne reste sans touche. */
    default void changer(int code) {
        List<Integer> anciennes = touches().stream().filter(c -> c != code).toList();
        for (Reglable autre : famille()) {
            if (autre == this || !autre.touches().contains(code)) continue;
            List<Integer> reste = autre.touches().stream().filter(c -> c != code).toList();
            autre.choisir(!reste.isEmpty() ? reste : !anciennes.isEmpty() ? List.of(anciennes.getFirst())
                : autre.parDefaut().stream().filter(c -> c != code && !autre.priseAilleurs(c)).toList());
        }
        choisir(List.of(code));
        Sauvegarde.sauver();
    }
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
