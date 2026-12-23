package jeu;

import static java.awt.event.KeyEvent.*;
import java.util.List;

/** Ce que le joueur peut faire, et les touches qui le font (réglables dans les options). */
enum Commande implements Reglable {
    HAUT("Monter", VK_UP, VK_Z, VK_W), BAS("Descendre", VK_DOWN, VK_S), AVANCER("Avancer", VK_RIGHT, VK_D), TIR("Tirer", VK_SPACE),
    POUVOIR("Pouvoir spécial", VK_E, VK_SHIFT), VIE("Acheter une vie", VK_V), PAUSE("Pause", VK_ESCAPE, VK_P);

    private final String nom;
    private final List<Integer> parDefaut;
    Commande(String nom, Integer... touches) { this.nom = nom; parDefaut = List.of(touches); }

    @Override public String nom() { return nom; }
    @Override public String cle() { return "touche." + name().toLowerCase(); }
    @Override public List<Integer> parDefaut() { return parDefaut; }
    @Override public Reglable[] famille() { return values(); }

    static Commande de(int code) {
        for (Commande c : values()) if (c.touches().contains(code)) return c;
        return null;
    }
    static void toutParDefaut() { Reglable.toutParDefaut(values()); }
}
