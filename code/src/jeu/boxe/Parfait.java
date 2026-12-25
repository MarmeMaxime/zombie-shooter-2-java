package jeu.boxe;

import java.awt.event.KeyEvent;
import java.util.List;
import jeu.progression.Progres;

/** Un boxeur sans défaut, qui tient les gants à ta place : il voit tout sur l'instant, mais suit les règles de Combat comme les autres.
 *  Il attend qu'on l'attaque, esquive au dernier moment, puis place le plus gros coup qui a le temps d'arriver. */
public final class Parfait implements Combat.Adversaire {
    public static boolean actif, peau;            // jusqu'à la fermeture du jeu ; peau : le boxeur du joueur a l'air du zombie Boxeur
    private static final double MARGE = 0.02, PATIENCE = 0.45;
    private double attente;

    @Override public void oublier() { attente = 0; }
    @Override public void jouer(Combat c, int i, double dt) {
        Combat.Boxeur moi = c.b[i], lui = c.b[1 - i];
        double reste = lui.duree - lui.age;
        boolean frappe = lui.etat == Combat.Etat.FRAPPE, arrive = frappe && lui.age < lui.coup.impact;
        // Mal parti : tant qu'un lourd s'annule, il lève sa garde
        moi.garde = moi.etat == Combat.Etat.FRAPPE && moi.coup == Combat.Coup.LOURD && moi.age <= Combat.FEINTE - MARGE && (lui.etat == Combat.Etat.ESQUIVE
            || arrive && lui.coup.impact - lui.age < moi.coup.impact - moi.age);
        if (!moi.libre()) return;
        attente += dt;
        if (arrive) {
            if (lui.coup.impact - lui.age <= Combat.ESQUIVE / 2) c.ordonner(i, Combat.Ordre.ESQUIVE);
            return;
        }
        switch (lui.etat) {
            case OUVERT, DECOUVERT, SONNE, FRAPPE -> placer(c, i, 0, reste);
            case ESQUIVE -> { if (!lui.reussie) placer(c, i, reste, reste + Combat.DECOUVERT); }
            case REPOS, GARDE -> { if (attente > PATIENCE) donner(c, i, lui.etat == Combat.Etat.GARDE ? Combat.Ordre.LOURD : Combat.Ordre.RAPIDE); }
            default -> { }
        }
    }
    /** Le plus gros coup qui arrive entre ces deux instants. */
    private void placer(Combat c, int i, double de, double a) {
        for (Combat.Ordre o : new Combat.Ordre[] { Combat.Ordre.UPPERCUT, Combat.Ordre.LOURD, Combat.Ordre.RAPIDE }) {
            double impact = Combat.Coup.valueOf(o.name()).impact;
            if (o == Combat.Ordre.UPPERCUT && c.b[i].jauge < Combat.JAUGE || impact < de + MARGE || impact > a - MARGE) continue;
            donner(c, i, o);
            return;
        }
    }
    private void donner(Combat c, int i, Combat.Ordre o) { attente = 0; c.ordonner(i, o); }

    /* ---------- Le code ---------- */
    private static final List<Integer> CODE = List.of(KeyEvent.VK_UP, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_B, KeyEvent.VK_A, KeyEvent.VK_ENTER),
        ENVERS = List.of(KeyEvent.VK_A, KeyEvent.VK_B, KeyEvent.VK_RIGHT, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_LEFT, KeyEvent.VK_DOWN, KeyEvent.VK_DOWN, KeyEvent.VK_UP, KeyEvent.VK_UP, KeyEvent.VK_ENTER);
    private static final java.util.ArrayDeque<Integer> TAPEES = new java.util.ArrayDeque<>();
    /** Rend true si cette touche vient de finir un code : à l'endroit, le bot ; à l'envers, la peau. */
    public static boolean code(int touche) {
        if (!BoxeADeux.possible()) return false;
        TAPEES.add(touche);
        if (TAPEES.size() > CODE.size()) TAPEES.poll();
        List<Integer> l = List.copyOf(TAPEES);
        if (!l.equals(CODE) && !l.equals(ENVERS)) return false;
        TAPEES.clear();
        if (l.equals(ENVERS)) {
            peau = !peau;
            Progres.annoncerVite(peau ? "🧟 Peau du zombie boxeur : enfilée" : "🧟 Peau du zombie boxeur : retirée");
            return true;
        }
        actif = !actif;
        Progres.annoncerVite(actif ? "🥊 Bot parfait : il boxe à ta place" : "🥊 Bot parfait : à toi de jouer");
        return true;
    }
}
