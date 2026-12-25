package jeu.commandes;

import static java.awt.event.KeyEvent.*;
import java.util.*;
import jeu.boxe.BoxeADeux;

/** Les touches de la boxe, à part de celles des autres modes : un jeu en solo, un autre à deux. */
public enum CommandeBoxe implements Geste {
    RAPIDE(true, 0, Commande.TIR, VK_SPACE), LOURD(true, 0, Commande.VIE, VK_D), ESQUIVE(true, 0, Commande.HAUT, VK_Z), GARDE(true, 0, Commande.BAS, VK_S), UPPERCUT(true, 0, Commande.POUVOIR, VK_E),
    RAPIDE_1(false, 0, Commande.TIR, VK_SPACE), LOURD_1(false, 0, Commande.VIE, VK_D), ESQUIVE_1(false, 0, Commande.HAUT, VK_Z), GARDE_1(false, 0, Commande.BAS, VK_S), UPPERCUT_1(false, 0, Commande.POUVOIR, VK_E),
    RAPIDE_2(false, 1, Commande.TIR, CLIC_GAUCHE), LOURD_2(false, 1, Commande.VIE, CLIC_DROIT), ESQUIVE_2(false, 1, Commande.HAUT, VK_UP), GARDE_2(false, 1, Commande.BAS, VK_DOWN), UPPERCUT_2(false, 1, Commande.POUVOIR, CLIC_MOLETTE);

    private static final CommandeBoxe[] SOLO = famille(true), DEUX = famille(false);
    private final boolean solo;
    private final int joueur, parDefaut;
    private final Commande action;
    CommandeBoxe(boolean solo, int joueur, Commande action, int touche) { this.solo = solo; this.joueur = joueur; this.action = action; parDefaut = touche; }

    public static CommandeBoxe[] famille(boolean solo) { return Arrays.stream(values()).filter(c -> c.solo == solo).toArray(CommandeBoxe[]::new); }
    @Override public Reglable[] famille() { return solo ? SOLO : DEUX; }
    @Override public int joueur() { return joueur; }
    @Override public Commande action() { return action; }
    @Override public String nom() { String n = BoxeADeux.action(action); return solo ? n : "Joueur " + (joueur + 1) + " : " + n.toLowerCase(); }
    @Override public String cle() { return "touche.boxe." + name().toLowerCase(); }
    @Override public List<Integer> parDefaut() { return List.of(parDefaut); }

    public static CommandeBoxe de(boolean solo, int code) {
        for (CommandeBoxe c : solo ? SOLO : DEUX) if (c.touches().contains(code)) return c;
        return null;
    }
    public static CommandeBoxe de(boolean solo, int joueur, Commande action) {
        for (CommandeBoxe c : solo ? SOLO : DEUX) if (c.joueur == joueur && c.action == action) return c;
        return null;
    }
}
