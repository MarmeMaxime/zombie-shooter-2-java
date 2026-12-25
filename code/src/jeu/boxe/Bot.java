package jeu.boxe;

import java.util.*;

/** L'adversaire de la boxe en solo. Il a les règles de Combat, comme tout le monde : ni PV, ni dégâts, ni portée en plus.
 *  Il ne lit pas les touches : il voit ce que l'autre fait, avec un temps de réaction, et se trompe parfois.
 *  Il retient aussi ses habitudes : une suite de coups déjà vue plusieurs fois, il en devine la fin. */
public final class Bot implements Combat.Adversaire {
    /** Ce qui sépare les deux difficultés. lecture : ses chances de répondre au coup qu'il voit ; riposte : de profiter d'une ouverture ;
     *  erreur : de combien il rate le bon moment ; de et a : ce qu'il attend entre deux initiatives ; feinte : ses chances d'annuler un coup lourd ;
     *  couvert : de se couvrir juste après avoir été touché ; memoire : de se servir d'une habitude, vue au moins « fois » fois ; punir : de placer son uppercut dans une ouverture ;
     *  fort : de préférer un gros coup quand il attaque ; abri : de se couvrir plutôt que d'attaquer. */
    private record Force(double reaction, double lecture, double riposte, double erreur, double de, double a, double feinte, double couvert, double memoire, int fois, double punir, double fort, double abri) {
        /** Les mêmes yeux et les mêmes réflexes, d'autres choix. */
        Force choix(double lecture, double riposte, double de, double a, double feinte, double couvert, double punir, double fort, double abri) { return new Force(reaction, lecture, riposte, erreur, de, a, feinte, couvert, memoire, fois, punir, fort, abri); }
    }
    private static final Force NORMAL = new Force(0.32, 0.46, 0.5, 0.12, 0.6, 1.5, 0.12, 0.45, 0.65, 2, 0.25, 0.3, 0.25), HARDCORE = new Force(0.25, 0.7, 0.7, 0.07, 0.35, 1.1, 0.3, 0.6, 0.85, 2, 0.45, 0.3, 0.25);
    /** Sa façon de se battre. Elle ne change que ses choix : les règles, le temps de réaction et la précision restent ceux de la difficulté. */
    enum Habitude {
        AUCUNE, FONCEUR, GUETTEUR, FEINTEUR, METHODIQUE, RENARD,   // le renard : patient, menteur, et il apprend (acquis)
        FEINTEUR_ENTRE_BOTS, RENARD_ENTRE_BOTS,                    // l'un moins sûr de lui, l'autre plus : contre un joueur, rien ne change
        FONCEUR_CONTRE_GEGE;                                       // il ne tape jamais dans sa garde : il attend son coup, l'esquive, et le fait payer
        private Force force(boolean dur) {
            Force b = dur ? HARDCORE : NORMAL;
            return switch (this) {
                case AUCUNE -> b;
                case FONCEUR -> dur ? b.choix(0.5, 0.55, 0.1, 0.45, 0.08, 0.2, 0.3, 0.2, 0.02) : b.choix(0.18, 0.25, 0.3, 0.9, 0.04, 0.1, 0.1, 0.3, 0.02);
                case FONCEUR_CONTRE_GEGE -> dur ? b.choix(0.8, 0.8, 0.3, 0.9, 0, 0, 0.9, 1, 0) : b.choix(0.7, 0.7, 0.4, 1.2, 0, 0, 0.8, 1, 0);
                case GUETTEUR -> dur ? b.choix(0.6, 0.66, 1.2, 2.2, 0.1, 0.6, 0.3, 0.35, 0.7) : b.choix(0.55, 0.65, 1.2, 2.2, 0.05, 0.6, 0.3, 0.35, 0.65);
                case FEINTEUR -> dur ? b.choix(0.76, 0.9, 0.2, 0.6, 0.45, 0.7, 0.75, 0.45, 0.12) : b.choix(0.62, 0.75, 0.3, 0.9, 0.4, 0.6, 0.55, 0.45, 0.12);
                case FEINTEUR_ENTRE_BOTS -> dur ? b.choix(0.68, 0.9, 0.2, 0.6, 0.45, 0.7, 0.62, 0.45, 0.12) : b.choix(0.54, 0.75, 0.3, 0.9, 0.4, 0.6, 0.55, 0.25, 0.12);
                case RENARD_ENTRE_BOTS -> dur ? b.choix(0.7, 0.75, 0.35, 1.1, 0.5, 0.75, 0.8, 0.8, 0.25) : b.choix(0.68, 0.57, 0.35, 1.21, 0.5, 0.85, 0.72, 0.61, 0.31);
                case METHODIQUE -> dur ? b.choix(0.8, 0.78, 0.86, 1.16, 0, 0.8, 0.85, 0.35, 0.45) : b.choix(0.75, 0.78, 0.6, 1.2, 0, 0.7, 0.65, 0.4, 0.42);   // rien pour rire : il lit, il pare, il punit
                case RENARD -> dur ? b.choix(0.64, 0.9, 0.35, 1.1, 0.5, 0.75, 0.8, 0.8, 0.25) : b.choix(0.64, 0.57, 0.35, 1.21, 0.5, 0.85, 0.61, 0.61, 0.31);
            };
        }
        /** Sa version pour un combat où personne ne joue. */
        Habitude entreBots() { return this == FEINTEUR ? FEINTEUR_ENTRE_BOTS : this == RENARD ? RENARD_ENTRE_BOTS : this; }
    }
    /** reponse : c'était pour répondre à un gros coup du bot déjà bien parti, pas une habitude (un rapide ne laisse pas le temps de réagir). */
    private record Vu(double quand, Combat.Etat etat, Combat.Coup coup, boolean reponse) { }

    private final Force f;
    private final Random r;
    private final Deque<Vu> vus = new ArrayDeque<>();
    private Combat.Etat etatAvant;
    private double t, ageAvant, garde, prochain, quand;
    private Combat.Ordre prevu;
    private Combat.Coup dernier;           // son dernier coup vu, combien de fois de suite, et quand
    private int serie, esquives, feintes;  // ce qu'il a retenu de l'autre pendant le combat
    private boolean enGarde;               // l'autre, la dernière fois qu'il l'a vu
    private double annuler;                // quand il lèvera sa garde pour feinter, ou 0
    private double vuA;
    private int ratees;                    // ses coups esquivés, moins ceux qui ont touché
    private boolean esquivait, casse;      // son esquive vient de servir ; il a déjà vu cette garde cassée
    private boolean sonne, ouvert, franc;          // il vient d'être touché ; son prochain lourd ne sera pas une feinte
    private char attendu = ' ';            // le geste qu'il devine
    private String passe = "";             // les derniers gestes de l'autre : r, l, e, g ; s : il vient d'être touché
    private final Map<String, int[]> suites = new HashMap<>();   // après telle suite, combien de fois chacun
    private static final String GESTES = "rleg";
    private final int[] connus = new int[Combat.Coup.values().length];   // combien de fois il a vu chacun de ses coups, toutes manches confondues
    private final boolean apprend;         // plus il voit un coup, mieux il y répond
    private double lucide = 1;             // moins de 1 : cet adversaire le déroute
    private final boolean patient;         // il n'attaque pas : il attend l'erreur de l'autre
    private final boolean attentif;        // il remarque aussi une suite qui tourne en rond
    private String tout = "";              // tous les gestes de l'autre, même ses réponses

    public Bot(boolean hardcore, Random r) { this(hardcore, Habitude.AUCUNE, r); }
    Bot(boolean hardcore, Habitude h, Random r) { f = h.force(hardcore); attentif = h != Habitude.AUCUNE; patient = h == Habitude.FONCEUR_CONTRE_GEGE; apprend = h == Habitude.RENARD || h == Habitude.RENARD_ENTRE_BOTS; this.r = r; oublier(); }
    /** Face à Gégé, qui n'a qu'un coup : il n'en retient rien, et réagit moins souvent. */
    Bot perplexe(double lucide) { this.lucide = lucide; return this; }
    /** Une nouvelle manche. */
    @Override public void oublier() { vus.clear(); enGarde = false; annuler = 0; etatAvant = Combat.Etat.REPOS; ageAvant = garde = 0; prevu = null; passe = tout = ""; sonne = franc = false; dernier = null; serie = 0; prochain = t + entre(f.de, f.a); }

    /** Il joue le côté i ; à appeler juste avant Combat.maj. */
    @Override public void jouer(Combat c, int i, double dt) {
        Combat.Boxeur moi = c.b[i], lui = c.b[1 - i];
        t += dt;
        boolean surSesGants = moi.etat == Combat.Etat.GARDE && lui.etat == Combat.Etat.FRAPPE && lui.coup == Combat.Coup.RAPIDE && etatAvant == Combat.Etat.FRAPPE && ageAvant < lui.coup.impact && lui.age >= lui.coup.impact;
        if (surSesGants && (attendu == 'e' || chance(f.memoire * Math.min(1, 0.4 * ratees)))) {   // riposter maintenant, ce serait taper dans son esquive : il attend qu'elle passe
            if (prevu == Combat.Ordre.RAPIDE) prevu = null; else if (prevu != null) quand += Combat.FREIN;
            garde = t + 0.35;
            prochain = Math.max(prochain, t + 0.95);
        }
        else if (surSesGants && chance(f.riposte + (serie >= 3 ? 0.4 : 0))) prevoir(Combat.Ordre.RAPIDE, t + entre(0.04, 0.12));   // il l'a senti : c'est à lui
        if (lui.etat != etatAvant || lui.age < ageAvant) vus.add(new Vu(t - lui.age, lui.etat, lui.coup, moi.etat == Combat.Etat.FRAPPE && moi.coup != Combat.Coup.RAPIDE && moi.age > 0.18));
        etatAvant = lui.etat;
        ageAvant = lui.age;
        if (moi.etat == Combat.Etat.OUVERT && !ouvert) ratees = Math.min(4, ratees + 1);   // esquivé !
        if (moi.etat == Combat.Etat.FRAPPE && lui.etat == Combat.Etat.SONNE && moi.age >= moi.coup.impact && moi.age - dt < moi.coup.impact) ratees = Math.max(0, ratees - 1);
        ouvert = moi.etat == Combat.Etat.OUVERT;
        // Il sent son esquive passer, et la garde céder sous son poing : s'il a sa jauge, il n'attend pas de le voir
        boolean servi = moi.etat == Combat.Etat.ESQUIVE && moi.reussie, cede = lui.etat == Combat.Etat.OUVERT && moi.etat == Combat.Etat.FRAPPE;
        if ((servi && !esquivait || cede && !casse) && moi.jauge >= Combat.JAUGE && chance(f.punir)) { garde = 0; prevoir(Combat.Ordre.UPPERCUT, cede ? t + Math.max(0, moi.duree - moi.age) : t + entre(0.04, 0.16)); }
        else if (servi && !esquivait && patient) prevoir(Combat.Ordre.LOURD, t + entre(0.02, 0.1));
        esquivait = servi;
        casse = cede;
        boolean touche = moi.etat == Combat.Etat.SONNE;
        if (sonne && !touche) {                                            // il reprend ses esprits : jamais deux fois pareil
            prochain = Math.max(prochain, t + entre(0, 0.6));
            if (chance(f.couvert)) garde = Math.max(garde, t + entre(0.2, 0.55));
        }
        sonne = touche;
        while (!vus.isEmpty() && vus.peek().quand + f.reaction <= t) reagir(vus.poll(), moi);
        if (prevu == null && t >= prochain && moi.libre()) initiative(moi);
        if (prevu != null && t >= quand) {
            c.ordonner(i, prevu);
            if (prevu == Combat.Ordre.LOURD && !franc && chance(Math.min(0.75, f.feinte * (1 + 0.5 * esquives)))) { annuler = t + entre(0.2, Combat.FEINTE - 0.03); garde = 0; }   // plus l'autre esquive, plus il feinte
            prevu = null;
            franc = false;
        }
        boolean feinte = annuler > 0 && t >= annuler;
        if (feinte) annuler = 0;
        boolean lourd = moi.etat == Combat.Etat.FRAPPE && moi.coup == Combat.Coup.LOURD;   // (lever la garde l'annulerait)
        moi.garde = feinte || annuler == 0 && !lourd && t < garde && moi.souffle > 0.25;   // il baisse les poings avant que sa garde casse
    }
    private void reagir(Vu v, Combat.Boxeur moi) {
        enGarde = v.etat == Combat.Etat.GARDE;
        if (dernier == Combat.Coup.LOURD && v.etat != Combat.Etat.FRAPPE && v.quand - vuA <= Combat.FEINTE + 0.02 && (enGarde || v.etat == Combat.Etat.REPOS)) feintes++;   // il s'est fait avoir : il se méfiera
        switch (v.etat) {
            case FRAPPE -> {
                serie = v.coup == dernier && v.quand - vuA < 1.6 ? serie + 1 : 1;
                dernier = v.coup;
                vuA = v.quand;
                boolean habitude = serie >= 3 && lucide == 1;                             // toujours le même coup : il finit par le voir venir
                if (!chance(lucide * (f.lecture + acquis(v.coup) + (habitude ? 0.3 : 0) - (v.coup == Combat.Coup.LOURD ? Math.min(0.35, 0.07 * feintes) : 0)))) return;
                double contact = v.quand + v.coup.impact;
                prochain = Math.max(prochain, contact + (habitude ? 0.8 : 0.25));
                if (v.coup == Combat.Coup.RAPIDE) {
                    garde = contact + (habitude ? 0.8 : 0.12);             // (et il reste couvert pour le suivant)
                    if (t < contact) prevu = null;                         // (déjà arrivé : sa riposte est en route)
                } else {                                                   // un lourd s'arrête d'un rapide, si on a encore le temps
                    garde = 0;
                    boolean arreter = v.coup == Combat.Coup.LOURD && t + Combat.Coup.RAPIDE.impact + 0.02 < contact && chance(0.4);
                    prevoir(arreter ? Combat.Ordre.RAPIDE : Combat.Ordre.ESQUIVE, arreter ? t : contact - Combat.ESQUIVE / 2 + r.nextGaussian() * f.erreur);
                }
            }
            case OUVERT -> { if (prevu != Combat.Ordre.UPPERCUT && moi.etat != Combat.Etat.FRAPPE && chance(f.riposte)) { garde = 0; prevoir(Combat.Ordre.RAPIDE, t); } }
            case GARDE -> { if (!patient && chance(f.riposte)) prevoir(contreGarde(moi), t + entre(0, 0.3)); }
            case ESQUIVE -> {                                              // dans le vide : il sera à découvert
                if (v.reponse) esquives++;
                if (moi.etat != Combat.Etat.FRAPPE && chance(f.riposte)) { garde = 0; prevoir(Combat.Ordre.RAPIDE, t); }
            }
            case SONNE -> { if (chance(f.riposte * 0.5)) prevoir(Combat.Ordre.RAPIDE, t); }   // il enchaîne
            default -> { }
        }
        if (lucide == 1) deviner(v);
    }
    /** Ce qu'il a appris de ce coup : de rien, la première fois, à 0,5 de chances en plus. */
    private double acquis(Combat.Coup c) { return apprend ? Math.min(0.5, 0.02 * connus[c.ordinal()]++) : 0; }
    /** Il note ce geste, puis se prépare à celui qui suit d'habitude. */
    private void deviner(Vu v) {
        char geste = v.etat == Combat.Etat.FRAPPE ? v.coup == Combat.Coup.RAPIDE ? 'r' : 'l' : v.etat == Combat.Etat.ESQUIVE ? 'e' : v.etat == Combat.Etat.GARDE ? 'g' : v.etat == Combat.Etat.SONNE ? 's' : ' ';
        if (attentif && geste != ' ' && geste != 's') {
            tout = (tout.length() > 11 ? tout.substring(1) : tout) + geste;
            char apres = boucle();
            if (apres != ' ' && chance(0.92)) { attendu = apres; preparer(v, geste); return; }
        }
        if (geste == ' ' || geste == 'e' && v.reponse) return;
        attendu = ' ';
        if (geste != 's') for (int n = 1; n <= Math.min(3, passe.length()); n++) suites.computeIfAbsent(passe.substring(passe.length() - n), k -> new int[4])[GESTES.indexOf(geste)]++;
        passe = (passe.length() > 2 ? passe.substring(1) : passe) + geste;
        if (prevu == Combat.Ordre.ESQUIVE || geste == 'e' && prevu != null || !chance(f.memoire)) return;   // (déjà en train de répondre à un gros coup)
        attendu = suite();
        preparer(v, geste);
    }
    /** Une suite de un à quatre gestes répétée sans rien changer : celui qui vient après ; un espace sinon. */
    private char boucle() {
        int n = tout.length();
        for (int p = 1; p <= 4; p++) {
            int assez = Math.max(4, 2 * p);
            if (n >= assez && tout.substring(n - assez + p).equals(tout.substring(n - assez, n - p))) return tout.charAt(n - p);
        }
        return ' ';
    }
    /** Il se prépare au geste attendu, qui viendra quand celui-ci sera fini. */
    private void preparer(Vu v, char geste) {
        double fin = Math.max(t, v.quand + (v.etat == Combat.Etat.FRAPPE ? v.coup.duree : geste == 's' ? Combat.Coup.RAPIDE.sonne : Combat.ESQUIVE + Combat.DECOUVERT));
        switch (attendu) {
            case 'r' -> { garde = fin + Combat.Coup.RAPIDE.impact + 0.15; prochain = Math.max(prochain, garde); }
            case 'l' -> { garde = 0; prevoir(Combat.Ordre.RAPIDE, fin + 0.04); }                       // avant que le lourd arrive
            case 'e' -> {                                                                            // il le laisse esquiver dans le vide
                garde = fin;
                prochain = Math.max(prochain, fin + Combat.ESQUIVE + Combat.DECOUVERT);
                prevu = null;
                if (chance(0.6)) { franc = true; prevoir(Combat.Ordre.LOURD, fin + 0.03); }   // un lourd arrive juste quand il est à découvert
            }
            default -> { }
        }
    }
    /** Le geste attendu, d'après la plus longue suite qu'il connaît assez ; un espace s'il n'en sait rien. */
    private char suite() {
        for (int n = passe.length(); n > 0; n--) {
            int[] l = suites.get(passe.substring(passe.length() - n));
            if (l == null) continue;
            int total = 0, mieux = 0;
            for (int k = 0; k < 4; k++) { total += l[k]; if (l[k] > l[mieux]) mieux = k; }
            if (total >= f.fois && l[mieux] >= 0.6 * total) return GESTES.charAt(mieux);
        }
        return ' ';
    }
    /** Rien ne se passe : il attaque, ou il se couvre. */
    private void initiative(Combat.Boxeur moi) {
        prochain = t + entre(f.de, f.a);
        if (patient) return;
        if (enGarde) prevoir(contreGarde(moi), t);
        else if (chance(f.abri)) garde = t + entre(0.3, 0.8);
        else prevoir(chance(moi.jauge >= Combat.JAUGE ? 2 * f.fort : f.fort) ? fort(moi) : Combat.Ordre.RAPIDE, t);
    }
    /** Une garde s'use à coups rapides ; de temps en temps, un coup qui la passe. */
    private Combat.Ordre contreGarde(Combat.Boxeur moi) { return chance(0.3) ? fort(moi) : Combat.Ordre.RAPIDE; }
    /** Le plus souvent, il garde son uppercut pour une ouverture. */
    private Combat.Ordre fort(Combat.Boxeur moi) { return moi.jauge >= Combat.JAUGE && chance(0.25) ? Combat.Ordre.UPPERCUT : Combat.Ordre.LOURD; }
    private void prevoir(Combat.Ordre o, double quand) { prevu = o; this.quand = quand; }
    private boolean chance(double p) { return r.nextDouble() < p; }
    private double entre(double a, double b) { return a + (b - a) * r.nextDouble(); }
}
