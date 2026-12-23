package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.util.*;

/** Le mode Classique à deux, sur le même écran : les vies et les points sont à l'équipe, chacun a son arme et son pouvoir. */
class Duo extends Scenario {
    static final int VIES = 5;
    static final String[] COULEURS = { "#ffd23c", "#5ac8ff" };
    final List<Perso> equipe;
    final boolean hardcore, cafe;
    private final List<String> battus = new ArrayList<>();
    private java.awt.image.BufferedImage[] tetes;

    Duo(List<Perso> equipe, boolean hardcore, boolean cafe) { this.equipe = List.copyOf(equipe); this.hardcore = hardcore; this.cafe = cafe; }

    /* ---------- Les réglages, gardés d'une fois sur l'autre ---------- */
    static List<Perso> equipeChoisie() {
        List<Perso> l = new ArrayList<>();
        for (String n : Sauvegarde.lire("duo.persos", "").split(",")) for (Perso p : Perso.values()) if (p.name().equals(n) && Campagne.debloque(p) && l.size() < 2) l.add(p);
        while (l.size() < 2) l.add(Perso.SOLDAT);
        return l;
    }
    /** Le perso suivant (1) ou précédent (-1) pour ce joueur, parmi ceux du camp. Les deux peuvent prendre le même. */
    static void changer(int joueur, int sens) {
        List<Perso> camp = Arrays.stream(Perso.values()).filter(Campagne::debloque).toList(), l = equipeChoisie();
        l.set(joueur, camp.get(Math.floorMod(camp.indexOf(l.get(joueur)) + sens, camp.size())));
        Sauvegarde.ecrire("duo.persos", l.get(0).name() + "," + l.get(1).name());
    }
    /** À quoi on joue à deux. */
    enum Mode { EQUIPE, DUEL, BOXE }
    static Mode mode() { for (Mode m : Mode.values()) if (m.name().equals(Sauvegarde.lire("duo.mode", "")) && (m != Mode.BOXE || BoxeADeux.possible())) return m; return Mode.EQUIPE; }
    /** Qui tient la manette : 0 ou 1, ou -1 si personne. */
    static int manette() { return Sauvegarde.nombre("duo.manette", 1); }
    static void passerManette() { Sauvegarde.ecrire("duo.manette", manette() == 1 ? 0 : manette() == 0 ? -1 : 1); }

    private static String cle(String regles, String quoi) { return "record.duo." + regles + "." + quoi; }
    /** « temps » (en secondes) ou « score » ; 0 : aucun. */
    static int record(String regles, String quoi) { return Sauvegarde.nombre(cle(regles, quoi), 0); }

    /* ---------- La partie ---------- */
    @Override Partie partie() { Partie q = new Partie(equipe.get(0), hardcore, false, cafe, this); q.rejoindre(equipe.get(1)); q.vies = VIES; q.joueur.y = 130; q.joueurs.get(1).y = 250; return q; }
    @Override Duo nouveau() { return new Duo(equipe, hardcore, cafe); }
    /** Le même dans l'autre difficulté. */
    Duo avec(boolean hardcore) { return new Duo(equipe, hardcore, false); }
    @Override String musique() { return p.hardcore ? "hardcore" : "normal"; }
    @Override String decor() { return "desert"; }
    @Override void demarrer() { p.bandeau("À DEUX"); }
    @Override void maj(double dt) {
        p.apparitions(dt);
        if (!chacunPourSoi() && p.suivi.actif) Progres.auMoins("duo.tenu", (int) p.temps);
    }
    @Override boolean collectif() { return true; }
    @Override boolean train() { return true; }
    @Override double renfort() { return 2; }
    @Override int places() { return p.hardcore ? 6 : 5; }

    List<Perso> equipe() { return equipe; }
    /** Sa tête, avec la tenue qu'il porte. */
    java.awt.image.BufferedImage tete(int i) {
        if (tetes == null) tetes = equipe.stream().map(q -> Orateur.valueOf(q.name()).visage(false)).toArray(java.awt.image.BufferedImage[]::new);
        return tetes[i];
    }

    /** Un 1 et un 2 au-dessus des têtes, même la nuit : ils peuvent jouer le même perso. Chacun de son côté, pour rester lisibles quand ils se croisent. */
    @Override void dessinerDessus(Graphics2D g) {
        for (int i = 0; i < 2; i++) {
            double x = Joueur.X + (i == 0 ? 14 : 38), y = Math.max(1, p.joueurs.get(i).y - 13);
            rect(g, x - 1, y - 1, 14, 14, "#000000");
            rect(g, x, y, 12, 12, COULEURS[i]);
            texte(g, "" + (i + 1), x + 6, y + 10, police(11, true, 0), "#1a1208", 0, null);
        }
    }

    @Override void garder() {
        if (!p.suivi.actif) return;                   // (partie trichée)
        for (String quoi : new String[] { "temps", "score" }) {
            boolean avait = record(p.regles(), quoi) > 0;
            if (Sauvegarde.record(cle(p.regles(), quoi), quoi.equals("temps") ? (int) p.temps : p.gagnes) && avait && !battus.contains(quoi)) battus.add(quoi);
        }
        Sauvegarde.sauver();
    }
    @Override String titreFin() { return "L'ÉQUIPE EST TOMBÉE"; }
    @Override String texteFin() { return "Zombies abattus par chacun :"; }
    @Override String record() { return battus.isEmpty() ? "" : "Nouveau record à deux : " + String.join(" et ", battus) + " !"; }
}
