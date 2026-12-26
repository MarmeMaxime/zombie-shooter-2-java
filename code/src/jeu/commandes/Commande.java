package jeu.commandes;

import static java.awt.event.KeyEvent.*;
import java.util.List;

/** Ce que le joueur peut faire, et les touches qui le font (réglables dans les options). */
public enum Commande implements Reglable {
    HAUT("Monter", VK_UP, VK_Z, VK_W), BAS("Descendre", VK_DOWN, VK_S), AVANCER("Avancer", VK_RIGHT, VK_D), GAUCHE("Vers la gauche", VK_LEFT, VK_Q), TIR("Tirer", VK_SPACE, Reglable.CLIC_GAUCHE),
    POUVOIR("Pouvoir spécial", VK_E, VK_SHIFT, Reglable.CLIC_DROIT), VIE("Acheter une vie", VK_V, Reglable.CLIC_MOLETTE), PAUSE("Pause", VK_ESCAPE, VK_P);

    private final String nom;
    private final List<Integer> parDefaut;
    Commande(String nom, Integer... touches) { this.nom = nom; parDefaut = List.of(touches); }

    @Override public String nom() { return nom; }
    @Override public String cle() { return "touche." + name().toLowerCase(); }
    @Override public List<Integer> parDefaut() { return parDefaut; }
    @Override public Reglable[] famille() { return values(); }
    @Override public boolean souris() { return true; }
    @Override public boolean lesDeux() { return true; }
    /** Des touches choisies avant que la souris ne serve : elles gardent leur clic, si personne ne l'a pris. */
    @Override public List<Integer> touches() {
        List<Integer> l = Reglable.super.touches();
        if (l.stream().anyMatch(c -> c < 0)) return l;
        return java.util.stream.Stream.concat(l.stream(), parDefaut.stream().filter(c -> c < 0 && !priseAilleurs(c))).toList();
    }

    public static Commande de(int code) {
        for (Commande c : values()) if (c.touches().contains(code)) return c;
        return null;
    }
    public static void toutParDefaut() { Reglable.toutParDefaut(values()); }
}
