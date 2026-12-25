package jeu.commandes;

import static java.awt.event.KeyEvent.*;
import java.util.List;

/** Les touches du mode à deux, en équipe et en duel : chacun les siennes. Celles des autres modes n'y changent rien. */
public enum CommandeDuo implements Geste {
    HAUT_1(0, Commande.HAUT, VK_Z), BAS_1(0, Commande.BAS, VK_S), TIR_1(0, Commande.TIR, VK_SPACE), POUVOIR_1(0, Commande.POUVOIR, VK_E), VIE_1(0, Commande.VIE, VK_A),
    HAUT_2(1, Commande.HAUT, VK_UP), BAS_2(1, Commande.BAS, VK_DOWN), TIR_2(1, Commande.TIR, CLIC_GAUCHE), POUVOIR_2(1, Commande.POUVOIR, CLIC_DROIT), VIE_2(1, Commande.VIE, CLIC_MOLETTE);

    final int joueur;          // 0 : le premier, 1 : le second
    final Commande action;
    private final int parDefaut;
    CommandeDuo(int joueur, Commande action, int touche) { this.joueur = joueur; this.action = action; parDefaut = touche; }

    @Override public String nom() { return "Joueur " + (joueur + 1) + " : " + action.nom().toLowerCase(); }
    @Override public String cle() { return "touche.duo." + name().toLowerCase(); }
    @Override public List<Integer> parDefaut() { return List.of(parDefaut); }
    @Override public Reglable[] famille() { return values(); }
    @Override public int joueur() { return joueur; }
    @Override public Commande action() { return action; }

    public static CommandeDuo de(int code) {
        for (CommandeDuo c : values()) if (c.touches().contains(code)) return c;
        return null;
    }
    public static CommandeDuo de(int joueur, Commande action) {
        for (CommandeDuo c : values()) if (c.joueur == joueur && c.action == action) return c;
        return null;
    }
}
