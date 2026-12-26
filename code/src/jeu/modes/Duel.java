package jeu.modes;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.*;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.commandes.Manette;
import jeu.monstres.Monstre;
import jeu.partie.Triche;
import jeu.persos.Joueur;
import jeu.persos.Perso;
import jeu.progression.Progres;

/** Le duel : cinq minutes, chacun ses points, et le plus riche gagne. On n'y meurt pas : un coup reçu coûte des points, même quand on n'en a plus. */
public final class Duel extends Duo {
    public static final double DUREE = 300, REPIT = 1.5;      // le répit après un coup : on ne perd pas tout d'un seul élan
    public static final int PERTE = 50;
    private record Perte(Joueur joueur, double quand) { }
    private final int[] manches;                       // gagnées par chacun, tant qu'on enchaîne les revanches
    private final List<Perte> pertes = new ArrayList<>();
    private boolean fini, marque;                      // marque : au moins un point a été gagné

    public Duel(List<Perso> equipe, boolean hardcore, boolean cafe) { this(equipe, hardcore, cafe, new int[2]); }
    private Duel(List<Perso> equipe, boolean hardcore, boolean cafe, int[] manches) { super(equipe, hardcore, cafe); this.manches = manches; }

    @Override public Duel nouveau() { return new Duel(equipe, hardcore, cafe, manches); }
    @Override public Duel avec(boolean hardcore) { return new Duel(equipe, hardcore, false); }
    /** La revanche avec les persos échangés. Les manches restent à celui qui les a gagnées. */
    public Duel echange() { return new Duel(equipe.reversed(), hardcore, cafe, manches); }

    @Override public void demarrer() { p.bandeau("EN DUEL"); }
    @Override public void maj(double dt) {
        pertes.removeIf(q -> p.temps - q.quand > 1);
        if (p.temps < DUREE) { super.maj(dt); return; }
        if (fini) return;
        fini = true;
        p.enCours = false;
        if (vainqueur() >= 0) manches[vainqueur()]++;
        if (!p.suivi.actif) return;                    // (partie trichée)
        if (marque && ecart() < 50) Progres.plus("duel.serres", 1);
        if (Math.min(points(0), points(1)) < 0) Progres.plus("duel.sousZero", 1);
    }
    public boolean fini() { return fini; }
    public int points(int i) { return p.joueurs.get(i).points; }
    /** 0 ou 1, ou -1 à égalité. */
    public int vainqueur() { return points(0) == points(1) ? -1 : points(0) > points(1) ? 0 : 1; }
    public int ecart() { return Math.abs(points(0) - points(1)); }
    public int manches(int i) { return manches[i]; }

    /* ---------- Les points ---------- */
    /** À celui qui donne le coup final ; ceux d'un boss se partagent selon les dégâts de chacun. */
    @Override public void marquer(Monstre z, Joueur auteur, int points) {
        marque |= points > 0;
        double total = p.joueurs.stream().mapToDouble(j -> j.surBoss).sum();
        if (z != p.boss || total <= 0) { auteur.points += points; return; }
        Joueur un = p.joueurs.get(0), deux = p.joueurs.get(1);
        int part = (int) Math.round(points * un.surBoss / total);
        un.points += part;
        deux.points += points - part;
    }
    @Override public boolean chacunPourSoi() { return true; }
    @Override public boolean perd(Joueur j) { perdre(j, true); return true; }
    /** S'il n'a touché personne, il a échappé au plus proche. */
    @Override public boolean arrive(Monstre z) {
        List<Joueur> touches = p.joueurs.stream().filter(j -> j.boite().touche(z.boite())).toList();
        if (touches.isEmpty()) perdre(p.vise(z.cy()), false); else for (Joueur j : touches) perdre(j, true);
        return true;
    }
    private void perdre(Joueur j, boolean coup) {
        if (coup && j.repit > 0) return;
        if (coup) j.repit = REPIT;
        j.touche();
        Son.effet("degat");
        Manette.vibrer(p.joueurs.indexOf(j), 1, 200);
        if (Triche.invincible) return;
        j.points -= PERTE;
        pertes.add(new Perte(j, p.temps));
    }

    @Override public boolean sansAchat() { return true; }
    @Override public boolean sansCranes() { return true; }
    @Override public void garder() { }
    @Override public String record() { return ""; }
    @Override public double chrono() { return Math.max(0, Math.ceil(DUREE - p.temps)); }
    @Override public String titreFin() { return vainqueur() < 0 ? "ÉGALITÉ !" : "JOUEUR " + (vainqueur() + 1) + " GAGNE !"; }

    @Override public void dessinerDessus(Graphics2D g) {
        super.dessinerDessus(g);
        for (Perte q : pertes) {
            double age = p.temps - q.quand;
            alpha(g, Monde.borner(2 - 2 * age, 0, 1));
            texte(g, "-" + PERTE, Joueur.X + 78, q.joueur.y + 24 - age * 26, police(16, true, 0), "#ff4a3a", 0, "#000000");
        }
        alpha(g, 1);
    }
}
