package jeu.partie;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.monstres.Espece;

/** Ce qui fait monter une partie Classique : des ruées de plus en plus fortes, un nouveau lieu après chaque boss, et une série tant qu'on ne perd pas de vie. */
public final class Classique {
    private static final String[] LIEUX = { "desert", "ville", "metro" };
    private static final int PAS_SERIE = 20, SERIE_MAX = 5;       // tant de victimes par palier de 10 %
    static final int PRIX_EN_PLUS = 30;                            // chaque vie coûte ça de plus que la précédente, sans fin
    private static final double ENTRE = 60, FONDU = 0.7, ATTENTE_MAX = 6;

    private final Partie p;
    private int lieu, ruees;
    private boolean survecue = true;                               // la dernière ruée est derrière nous
    public int serie;                                              // victimes depuis la dernière vie perdue
    // La ruée
    private final Deque<Espece> foule = new ArrayDeque<>();
    private double prochaine = ENTRE, chrono;
    // Le départ : on attend que ça se vide, puis tout devient noir, le temps de changer d'endroit
    private double depart = -1, noir = -1;

    Classique(Partie p) { this.p = p; }

    public String decor() { return LIEUX[lieu % LIEUX.length]; }
    /** Chacun chez lui. Au retour dans un lieu, c'est le tour du suivant. */
    Espece boss() {
        List<Espece> l = switch (decor()) {
            case "ville" -> List.of(Espece.FOSSOYEUR, Espece.CANDIDAT);
            case "metro" -> List.of(Espece.FERRAILLEUR);
            default -> Espece.PATIENT.connue() ? List.of(Espece.MASTODONTE, Espece.PATIENT) : List.of(Espece.MASTODONTE);
        };
        return l.get(lieu / LIEUX.length % l.size());
    }

    /* ---------- La série ---------- */
    private int palier() { return Math.min(SERIE_MAX, serie / PAS_SERIE); }
    /** De combien les points sont multipliés, en dixièmes : de 10 à 15. */
    public int dixiemes() { return 10 + palier(); }
    double bonus() { return dixiemes() / 10.0; }
    void victime() {
        int avant = palier();
        serie++;
        if (palier() == avant) return;
        Son.effet("ton660");
        if (palier() == SERIE_MAX) p.suivi.atteindre("classique.serie", 1);
    }
    void blesse() { serie = 0; }

    /* ---------- Les ruées ---------- */
    public int ruees() { return ruees; }
    public boolean ruee() { return !foule.isEmpty(); }
    /** Elles grossissent et accélèrent à chaque fois ; à partir de la troisième, elles amènent aussi des monstres déjà croisés. */
    private void lancerRuee() {
        survivre();
        survecue = false;
        ruees++;
        int normaux = Math.min(40, 6 + 2 * ruees), speciaux = Math.min(12, (ruees - 1) / 2);
        List<Espece> l = new ArrayList<>(), possibles = new ArrayList<>();
        for (Espece e : Espece.values()) if (p.arrive(e) && e != Espece.NORMAL && e != Espece.CHANTEUSE) possibles.add(e);
        for (int k = 0; k < normaux; k++) l.add(Espece.NORMAL);
        if (!possibles.isEmpty()) for (int k = 0; k < speciaux; k++) l.add((int) (Math.random() * (l.size() + 1)), possibles.get((int) (Math.random() * possibles.size())));
        foule.addAll(l);
        chrono = -1.2;
        p.bandeau("RUÉE !");
        Son.effet("grognementTank");
    }
    private void survivre() { if (!survecue) p.suivi.atteindre("classique.ruees", ruees); survecue = true; }
    private void ruer(double dt) {
        chrono += dt;
        while (chrono >= 0 && !foule.isEmpty()) {
            p.ajouter(Triche.voulue(foule.poll())).vitesse *= Math.min(1.5, 1 + 0.02 * ruees);
            chrono -= Math.max(0.35, 0.85 - 0.02 * ruees) * (p.hardcore ? 0.9 : 1);
        }
        if (foule.isEmpty()) prochaine = ENTRE;
    }

    /* ---------- Changer de lieu ---------- */
    /** Un boss vient de tomber, ou de passer. */
    void finBoss() { survivre(); depart = 0; prochaine = ENTRE; }
    public boolean enRoute() { return depart >= 0; }
    /** Plus personne n'arrive : on attend le noir, un instant après le dernier. */
    private void partir(double dt) {
        depart += dt;
        if (noir < 0 && depart > 2.4 && (p.monstres.isEmpty() || depart > ATTENTE_MAX)) noir = 0;
        if (noir < 0) return;
        boolean avant = noir < FONDU;
        noir += dt;
        if (avant && noir >= FONDU) arriver();
        if (noir >= 2 * FONDU) depart = noir = -1;
    }
    private void arriver() {
        lieu++;
        p.suivi.atteindre("classique.lieux", Math.min(LIEUX.length, lieu + 1));
        p.vider();
        p.nuit.lieu(decor().equals("metro"));
        p.bandeau(switch (decor()) { case "ville" -> "LA VILLE"; case "metro" -> "LE MÉTRO"; default -> "LE DÉSERT"; });
    }
    /** À quel point l'écran est noir, de 0 à 1. */
    double voile() { return noir < 0 ? 0 : Monde.borner(1.15 - Math.abs(noir / FONDU - 1) * 1.15, 0, 1); }

    /** Rend true si personne d'autre ne doit arriver pour l'instant. */
    boolean maj(double dt) {
        if (enRoute()) { partir(dt); return true; }
        if (ruee()) { ruer(dt); return true; }
        if (p.boss != null) return false;
        prochaine -= dt;
        if (prochaine < ENTRE - 10) survivre();
        if (prochaine > 0 || p.bossDans() < 25 || p.ageBandeau < 2.5) return false;   // (pas juste avant un boss, ni par-dessus une autre annonce)
        lancerRuee();
        return true;
    }
}
