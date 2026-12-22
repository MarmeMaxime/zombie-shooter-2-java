package jeu;

import static java.awt.event.KeyEvent.*;
import java.awt.event.KeyEvent;
import java.util.*;
import java.util.stream.Collectors;

/** Ce que le joueur peut faire, et les touches qui le font (réglables dans les options). */
enum Commande {
    HAUT("Monter", VK_UP, VK_Z, VK_W), BAS("Descendre", VK_DOWN, VK_S), AVANCER("Avancer", VK_RIGHT, VK_D), TIR("Tirer", VK_SPACE),
    POUVOIR("Pouvoir spécial", VK_E, VK_SHIFT), VIE("Acheter une vie", VK_V), PAUSE("Pause", VK_ESCAPE, VK_P);

    final String nom;
    private final List<Integer> parDefaut;
    Commande(String nom, Integer... touches) { this.nom = nom; parDefaut = List.of(touches); }

    private String cle() { return "touche." + name().toLowerCase(); }
    private List<Integer> choix() { return Progres.liste(cle()).stream().map(Integer::valueOf).toList(); }
    private void choisir(List<Integer> l) { Sauvegarde.poser(cle(), l.stream().map(String::valueOf).collect(Collectors.joining(","))); }
    private boolean priseAilleurs(int code) { return Arrays.stream(values()).anyMatch(c -> c != this && c.choix().contains(code)); }

    /** Sans choix : les touches par défaut, moins celles qu'une autre action a prises. */
    List<Integer> touches() {
        List<Integer> l = choix();
        return !l.isEmpty() ? l : parDefaut.stream().filter(c -> !priseAilleurs(c)).toList();
    }
    static Commande de(int code) {
        for (Commande c : values()) if (c.touches().contains(code)) return c;
        return null;
    }

    /** Donne une autre touche à cette action. Une touche ne fait jamais deux choses, et aucune action ne reste sans touche. */
    void changer(int code) {
        List<Integer> anciennes = touches().stream().filter(c -> c != code).toList();
        for (Commande autre : values()) {
            if (autre == this || !autre.touches().contains(code)) continue;
            List<Integer> reste = autre.touches().stream().filter(c -> c != code).toList();
            autre.choisir(!reste.isEmpty() ? reste : !anciennes.isEmpty() ? List.of(anciennes.getFirst())
                : autre.parDefaut.stream().filter(c -> c != code && !autre.priseAilleurs(c)).toList());
        }
        choisir(List.of(code));
        Sauvegarde.sauver();
    }
    static void toutParDefaut() { for (Commande c : values()) c.choisir(List.of()); Sauvegarde.sauver(); }

    /** Sa première touche, pour la barre du haut et les textes. */
    String libelle() { return touches().isEmpty() ? "—" : nomTouche(touches().getFirst()); }
    String libelles() { return touches().isEmpty() ? "—" : touches().stream().map(Commande::nomTouche).distinct().collect(Collectors.joining(" / ")); }
    static String nomTouche(int code) {
        return switch (code) {
            case VK_UP -> "↑"; case VK_DOWN -> "↓"; case VK_LEFT -> "←"; case VK_RIGHT -> "→";
            case VK_SPACE -> "Espace"; case VK_ESCAPE -> "Échap"; case VK_SHIFT -> "Maj"; case VK_ENTER -> "Entrée";
            case VK_BACK_SPACE -> "Retour arrière"; case VK_DELETE -> "Suppr"; case VK_TAB -> "Tab"; case VK_CONTROL -> "Ctrl"; case VK_ALT -> "Alt"; case VK_ALT_GRAPH -> "Alt Gr";
            default -> {
                if (code >= 0x1000000) yield String.valueOf((char) (code - 0x1000000)).toUpperCase();   // é, è, à, ç…
                if (code >= VK_NUMPAD0 && code <= VK_NUMPAD9) yield "Num " + (code - VK_NUMPAD0);
                yield KeyEvent.getKeyText(code);
            }
        };
    }
}
