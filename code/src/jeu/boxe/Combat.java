package jeu.boxe;

import jeu.partie.Triche;

/** Les règles de la boxe à deux, sans rien d'affiché. Une seule machine pour les deux côtés : personne n'y a d'avantage, pas même le premier.
 *  Rapide interrompt lourd, lourd passe la garde, la garde arrête rapide, et une esquive au bon moment évite tout et ouvre l'adversaire.
 *  La garde s'use : vide, elle casse et on reste ouvert. Et un lourd s'annule à son début, en se gardant : c'est la feinte. */
public final class Combat {
    public enum Etat { REPOS, GARDE, FRAPPE, ESQUIVE, DECOUVERT, OUVERT, SONNE, KO, VICTOIRE }
    /** « impact » : du début visible du coup au contact. Tout le reste s'y accorde : c'est le temps qu'on a pour répondre. « puni » : ses dégâts sur un adversaire ouvert. */
    public enum Coup {
        RAPIDE(0.30, 0.48, 7, 14, 12, 0.28), LOURD(0.55, 0.85, 15, 30, 20, 0.45), UPPERCUT(0.50, 0.90, 30, 45, 0, 0.70);
        public final double impact, duree, gain, sonne;
        public final int degats, puni;
        Coup(double impact, double duree, int degats, int puni, double gain, double sonne) { this.impact = impact; this.duree = duree; this.degats = degats; this.puni = puni; this.gain = gain; this.sonne = sonne; }
    }
    /** Celui qui tient un côté à la place de quelqu'un : un bot, un mannequin. À appeler juste avant maj. */
    interface Adversaire {
        void jouer(Combat c, int i, double dt);
        /** Une nouvelle manche. */
        void oublier();
    }
    public enum Ordre { RAPIDE, LOURD, UPPERCUT, ESQUIVE }
    private enum Issue { TOUCHE, BLOQUE, ESQUIVE }
    /** Ce qui se voit et s'entend. */
    public interface Suites {
        void touche(int qui, Coup c, int degats, boolean contre);
        void bloque(int qui);
        void esquive(int qui, Coup c);
        void lance(int qui, Ordre o);
        void casse(int qui);
        void feinte(int qui);
        /* Pour un combat à part ; jamais dans les autres. */
        /** Ce coup devait le mettre K.-O. ; rend true s'il s'accroche à son dernier point de vie. */
        default boolean sauve(int qui, Coup c) { return false; }
        /** Sauvé aussi s'il ne devait lui rester que cela. */
        default double marge() { return 0; }
        /** Ce coup allait le toucher ; rend true s'il le bloque ou l'esquive quand même. */
        default boolean intouchable(int qui, Coup c, int degats) { return false; }
    }
    static final double PV = 100, JAUGE = 100;
    /** Évité pendant ESQUIVE ; ratée, on reste DECOUVERT ; réussie, l'autre reste OUVERT ; une garde cassée laisse un peu plus longtemps (CASSE) : juste de quoi placer l'uppercut. MEMOIRE : un ordre donné un peu trop tôt n'est pas perdu. */
    static final double ESQUIVE = 0.34, DECOUVERT = 0.35, OUVERT = 0.75, CASSE = 0.95, PAR_ESQUIVE = 18, ENCAISSE = 6, FREIN = 0.12, MEMOIRE = 0.18;

    /** La garde, de 1 à 0 : ce qu'elle perd par seconde et par coup bloqué, ce qu'elle regagne poings baissés (par seconde) et en touchant. FEINTE : jusqu'à quand un lourd s'annule. */
    static final double TENIR = 0.22, BLOQUER = 0.2, SOUFFLER = 0.3, TOUCHER = 0.1, FEINTE = 0.3;

    public static final class Boxeur {
        public double pv = PV, jauge, age, duree, souffle = 1;   // souffle : ce qu'il reste de sa garde
        public Etat etat = Etat.REPOS;
        public Coup coup;
        public boolean garde;                     // la touche est tenue
        boolean solide;                    // sa garde ne s'use pas, et arrête tout
        boolean droite;                    // un poing, puis l'autre
        public boolean reussie;                   // son esquive a servi
        private boolean porte;             // son coup est déjà arrivé
        private boolean gardeAvant;
        private Ordre attente;
        private double depuis;
        double avance() { return duree > 0 ? Math.min(1, age / duree) : 0; }
        /** Peut-il choisir ce qu'il fait ? */
        public boolean libre() { return etat == Etat.REPOS || etat == Etat.GARDE || etat == Etat.ESQUIVE && reussie; }
        private void changer(Etat e, double d) { etat = e; age = 0; duree = d; reussie = false; porte = false; }
    }
    public final Boxeur[] b = { new Boxeur(), new Boxeur() };
    private final Suites suites;
    public boolean fini;                          // au moins un K.-O.

    private final double pvMax, force;     // ceux de tout le monde, sauf pour un combat à part

    public Combat(Suites s, double jauge1, double jauge2) { this(s, jauge1, jauge2, PV, 1); }
    /** Un combat plus long : d'autres points de vie, et des coups plus ou moins forts ; les mêmes des deux côtés. */
    Combat(Suites s, double jauge1, double jauge2, double pvMax, double force) { suites = s; this.pvMax = pvMax; this.force = force; b[0].pv = b[1].pv = pvMax; b[0].jauge = jauge1; b[1].jauge = jauge2; }

    /** Ce qu'il lui reste, de 0 à 1. */
    double vie(int i) { return b[i].pv / pvMax; }
    public void ordonner(int i, Ordre o) { b[i].attente = o; b[i].depuis = 0; }
    /** 0 ou 1, ou -1 : le combat continue, ou les deux sont tombés. */
    public int vainqueur() { return !fini || b[0].pv <= 0 && b[1].pv <= 0 ? -1 : b[0].pv > 0 ? 0 : 1; }

    public void maj(double dt) {
        for (Boxeur q : b) { q.age += dt; q.depuis += dt; }
        // Les deux coups se jugent sur la même image : ils peuvent se toucher en même temps
        Issue[] issues = new Issue[2];
        boolean[] contre = new boolean[2];
        for (int i = 0; i < 2; i++) {
            Boxeur q = b[i], autre = b[1 - i];
            if (fini || q.etat != Etat.FRAPPE || q.porte || q.age < q.coup.impact) continue;
            issues[i] = autre.etat == Etat.ESQUIVE && autre.age <= ESQUIVE + 1e-9 ? Issue.ESQUIVE : autre.etat == Etat.GARDE && (q.coup == Coup.RAPIDE || autre.solide) ? Issue.BLOQUE : Issue.TOUCHE;
            contre[i] = autre.etat == Etat.OUVERT;
            if (issues[i] == Issue.TOUCHE && suites.intouchable(1 - i, q.coup, degats(q.coup, contre[i]))) {
                boolean rapide = q.coup == Coup.RAPIDE;
                autre.changer(rapide ? Etat.GARDE : Etat.ESQUIVE, rapide ? 0 : ESQUIVE);
                issues[i] = rapide ? Issue.BLOQUE : Issue.ESQUIVE;
            }
        }
        Coup[] coups = { b[0].coup, b[1].coup };
        for (int i = 0; i < 2; i++) if (issues[i] != null) b[i].porte = true;
        for (int i = 0; i < 2; i++) if (issues[i] != null) resoudre(i, coups[i], issues[i], contre[i]);
        if (!fini && (b[0].pv <= 0 || b[1].pv <= 0)) {
            fini = true;
            for (Boxeur q : b) if (q.pv <= 0) q.changer(Etat.KO, 0);
        }
        for (Boxeur q : b) finir(q);
        if (!fini) for (int i = 0; i < 2; i++) { obeir(i); user(i, dt); }
    }
    private int degats(Coup c, boolean contre) { return (int) Math.round((contre ? c.puni : c.degats) * force); }
    private void resoudre(int i, Coup c, Issue issue, boolean contre) {
        Boxeur q = b[i], autre = b[1 - i];
        switch (issue) {
            case ESQUIVE -> {
                autre.reussie = true;
                autre.jauge = Math.min(JAUGE, autre.jauge + PAR_ESQUIVE);
                if (c == Coup.UPPERCUT) q.jauge = JAUGE / 2;       // dans le vide, il n'en perd que la moitié
                if (q.etat == Etat.FRAPPE) q.changer(Etat.OUVERT, OUVERT);
                suites.esquive(1 - i, c);
            }
            case BLOQUE -> { if (!autre.solide) autre.souffle -= BLOQUER; q.duree += FREIN; suites.bloque(1 - i); }
            case TOUCHE -> {
                int degats = degats(c, contre);
                boolean sauve = autre.pv <= degats + suites.marge() && suites.sauve(1 - i, c);
                autre.pv = sauve ? 1 : Math.max(0, autre.pv - degats);
                if (sauve) autre.attente = null;                       // il ne pense plus qu'à se défendre
                autre.jauge = Math.min(JAUGE, autre.jauge + ENCAISSE);
                q.jauge = Math.min(JAUGE, q.jauge + c.gain);
                q.souffle = Math.min(1, q.souffle + TOUCHER);
                boolean tient = c == Coup.RAPIDE && autre.etat == Etat.FRAPPE && autre.coup == Coup.UPPERCUT;   // un uppercut lancé ne s'arrête pas pour si peu
                if (!tient) autre.changer(Etat.SONNE, c.sonne);
                suites.touche(1 - i, c, degats, contre);
            }
        }
    }
    private void user(int i, double dt) {
        Boxeur q = b[i];
        q.souffle = Math.min(1, q.souffle + (q.etat == Etat.GARDE && !q.solide ? -TENIR : SOUFFLER) * dt);
        if (q.souffle > 0 || q.etat != Etat.GARDE) return;
        q.changer(Etat.OUVERT, CASSE);
        q.souffle = 0.4;                   // de quoi se couvrir un peu en se reprenant
        q.attente = null;
        suites.casse(i);
    }
    private void finir(Boxeur q) {
        if (q.etat == Etat.REPOS || q.etat == Etat.GARDE || q.etat == Etat.KO || q.etat == Etat.VICTOIRE) return;
        if (q.age < q.duree) return;
        if (fini) q.changer(Etat.VICTOIRE, 0);
        else if (q.etat == Etat.ESQUIVE && !q.reussie) q.changer(Etat.DECOUVERT, DECOUVERT);
        else q.changer(Etat.REPOS, 0);
    }
    private void obeir(int i) {
        Boxeur q = b[i];
        boolean leve = q.garde && !q.gardeAvant;
        q.gardeAvant = q.garde;
        if (leve && q.etat == Etat.FRAPPE && q.coup == Coup.LOURD && q.age <= FEINTE) { q.changer(Etat.REPOS, 0); q.attente = null; suites.feinte(i); return; }
        if (q.attente != null && q.depuis > MEMOIRE) q.attente = null;
        if (q.attente != null && q.libre()) {
            Ordre o = q.attente;
            q.attente = null;
            if (o == Ordre.UPPERCUT && q.jauge < JAUGE && !Triche.pouvoir) return;
            if (o == Ordre.ESQUIVE) q.changer(Etat.ESQUIVE, ESQUIVE);
            else {
                q.changer(Etat.FRAPPE, 0);
                q.coup = Coup.valueOf(o.name());
                q.duree = q.coup.duree;
                q.droite = !q.droite;
                if (q.coup == Coup.UPPERCUT) q.jauge = 0;
            }
            suites.lance(i, o);
        } else if (q.etat == Etat.REPOS && q.garde) q.changer(Etat.GARDE, 0);
        else if (q.etat == Etat.GARDE && !q.garde) q.changer(Etat.REPOS, 0);
    }
}
