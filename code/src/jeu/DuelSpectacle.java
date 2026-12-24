package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;

/** Le zombie Boxeur contre le Sergent : le même talent des deux côtés, et tout pour le spectacle.
 *  Ils attaquent sans arrêt, feintent, bloquent, esquivent et répliquent, avec les règles de Combat et rien de plus. Le reste ne change que l'image. */
final class DuelSpectacle {
    /** Il voit tout sur l'instant, mais choisit d'encaisser parfois : un combat où personne ne touche ne se regarde pas. */
    private static final class Virtuose implements Combat.Adversaire {
        private enum Reponse { RIEN, ESQUIVE, GARDE, ARRET, ECHANGE }
        private Reponse reponse = Reponse.RIEN;
        private boolean vu, suite;             // il a déjà choisi quoi faire de ce coup ; il vient de réagir à l'état de l'autre
        private Combat.Etat avant;
        private double pause, attente, quand, annule;
        private double forme;                  // de quoi dominer un moment, ou être dominé
        private boolean fige;                  // il laisse venir la riposte
        private boolean tient, presse;         // il survit à 1 PV : il ne fait plus que se défendre ; l'autre le sait, et ne le lâche pas

        @Override public void oublier() { vu = suite = false; avant = Combat.Etat.REPOS; annule = 0; reposer(); }
        private void reposer() { attente = 0; pause = Monde.hasard(0.12, 0.6) * (1 - forme); }
        private static boolean chance(double p) { return Math.random() < p; }

        @Override public void jouer(Combat c, int i, double dt) {
            Combat.Boxeur moi = c.b[i], lui = c.b[1 - i];
            boolean arrive = lui.etat == Combat.Etat.FRAPPE && lui.age < lui.coup.impact;
            if (!arrive) vu = false;
            if (lui.etat != avant) { suite = false; avant = lui.etat; }
            moi.garde = false;
            if (moi.etat == Combat.Etat.FRAPPE) {                      // une feinte : il lève sa garde avant la fin
                if (annule > 0 && moi.coup == Combat.Coup.LOURD && moi.age >= annule) { moi.garde = moi.age < Combat.FEINTE; annule = 0; attente = 0; pause = 0.12; }
                return;
            }
            if (tient) moi.souffle = 1;                                // sa garde ne cède pas
            if (!moi.libre() || fige) return;
            if (tient) {
                if (arrive && !vu) { vu = true; reponse = lui.coup == Combat.Coup.RAPIDE && chance(0.7) ? Reponse.GARDE : Reponse.ESQUIVE; quand = lui.coup.impact - Combat.ESQUIVE / 2; }
                if (arrive) repondre(c, i, moi, lui);
                return;
            }
            if (arrive) { if (!vu) { vu = true; choisir(moi, lui); } repondre(c, i, moi, lui); return; }
            attente += dt;
            switch (lui.etat) {
                case OUVERT -> { if (!suite) { suite = true; punir(c, i, lui.duree - lui.age); } }
                case DECOUVERT -> { if (!suite) { suite = true; frapper(c, i, chance(0.4) ? Combat.Ordre.LOURD : Combat.Ordre.RAPIDE); } }
                case SONNE -> { if (!suite) { suite = true; if (chance(0.7)) frapper(c, i, chance(0.35) ? Combat.Ordre.LOURD : Combat.Ordre.RAPIDE); } }   // il enchaîne
                case REPOS, GARDE -> { if (attente >= (presse ? Math.min(pause, 0.05) : pause)) attaquer(c, i, moi); }
                default -> { }
            }
        }
        private void choisir(Combat.Boxeur moi, Combat.Boxeur lui) {
            double sang = moi.pv < DuelSpectacle.DOS_AU_MUR ? 0.2 : 0, p = Math.random() - sang - forme;   // dos au mur, il se défend mieux
            reponse = switch (lui.coup) {
                case RAPIDE -> p < 0.3 ? Reponse.ESQUIVE : p < 0.62 ? Reponse.GARDE : p < 0.75 ? Reponse.ECHANGE : Reponse.RIEN;
                case LOURD -> p < 0.58 ? Reponse.ESQUIVE : p < 0.74 ? Reponse.ARRET : p < 0.86 ? Reponse.ECHANGE : Reponse.RIEN;
                case UPPERCUT -> moi.jauge >= Combat.JAUGE && chance(0.45) ? Reponse.ECHANGE : p < 0.62 ? Reponse.ESQUIVE : Reponse.RIEN;
            };
            if (moi.souffle < 0.4 && reponse == Reponse.GARDE) reponse = Reponse.ESQUIVE;
            quand = lui.coup == Combat.Coup.RAPIDE ? Combat.Coup.RAPIDE.impact - Combat.ESQUIVE / 2 : lui.coup.impact - Monde.hasard(0.12, 0.31);   // plus il part tôt, plus une feinte le trompe
        }
        private void repondre(Combat c, int i, Combat.Boxeur moi, Combat.Boxeur lui) {
            switch (reponse) {
                case ESQUIVE -> { if (lui.age >= quand) { c.ordonner(i, Combat.Ordre.ESQUIVE); reposer(); } }
                case GARDE -> { moi.garde = true; attente = 0; pause = Monde.hasard(0.02, 0.2); }
                case ARRET -> frapper(c, i, Combat.Ordre.RAPIDE);
                case ECHANGE -> frapper(c, i, Combat.Ordre.valueOf(lui.coup.name()));
                case RIEN -> { }
            }
        }
        private void punir(Combat c, int i, double reste) {
            Combat.Boxeur moi = c.b[i];
            if (moi.jauge >= Combat.JAUGE && reste > Combat.Coup.UPPERCUT.impact && chance(0.7)) frapper(c, i, Combat.Ordre.UPPERCUT);
            else frapper(c, i, reste > Combat.Coup.LOURD.impact && chance(0.3) ? Combat.Ordre.LOURD : Combat.Ordre.RAPIDE);
        }
        private void attaquer(Combat c, int i, Combat.Boxeur moi) {
            if (moi.jauge >= Combat.JAUGE && chance(0.3)) { frapper(c, i, Combat.Ordre.UPPERCUT); return; }
            boolean lourd = chance(0.45);
            frapper(c, i, lourd ? Combat.Ordre.LOURD : Combat.Ordre.RAPIDE);
            if (lourd && chance(0.4)) annule = Monde.hasard(0.2, Combat.FEINTE - 0.03);
        }
        private void frapper(Combat c, int i, Combat.Ordre o) { annule = 0; reposer(); c.ordonner(i, o); }
    }

    /* ---------- La mise en scène ---------- */
    private static final String[] LUEURS = { "#7aff5a", "#ff8a2a" };   // le zombie, le Sergent
    private static final double MOITIE = 115;                           // jusqu'où ils se repoussent
    static final double ENTREE = 3.4;                                   // ils tombent du plafond, l'un après l'autre
    private static final double[] CHUTES = { 0.9, 1.7 };                // quand chacun touche le sol
    private static final double DECOLLE = 0.58, RABAT = 1.76, DEPART = 0.16, ARRIVEE = 0.72, BATTEMENT = 0.085, IMPACT = 0.1;
    static final double PV = 160, FORCE = 0.8, DOS_AU_MUR = PV * 0.35;                          // un combat à part : deux fois plus long que les autres
    private static final double GENOU = 1.3, DEBOUT = 2.5, SOUFFLE = PV / 2; // il tombe, met un genou à terre, puis repart avec ce qu'il lui reste
    private record Onde(double x, double y, double ne, boolean grosse) { }
    private final Virtuose[] bots = { new Virtuose(), new Virtuose() };
    private final List<Onde> ondes = new ArrayList<>();
    private final double[] pas = new double[2];
    private double t, ralenti, nuit, zoom, but, touche = -1;
    private int touchee = -1;
    private final List<double[]> fissures = new ArrayList<>();         // où, et sa graine : le ring garde les traces de tout le match
    private final double[] vol = new double[2], tombe = new double[2];  // celui qui décolle : depuis combien de temps, ou -1 ; et la hauteur d'où il arrive
    private double rafale, impact, feux, flashs;
    private double chaleur, attise;        // le feu, de 0 à 1 : celui de la manche, et le coup de chaud d'un grand moment
    private int coupRafale;
    private Echange echange = Echange.LUTTE;
    private final List<Echange> ordre = new ArrayList<>(), pioche = new ArrayList<>();   // ceux de la manche ; la pioche ne se remplit qu'une fois vide
    private double repos;                  // depuis le dernier
    private boolean croises;                                            // le zombie est à droite, le Sergent à gauche
    private int auteur = Math.random() < 0.5 ? 0 : 1;                   // qui a eu le dernier combo aérien
    private int sauteur;
    private final double[] haut = new double[2];                        // à quelle hauteur il les porte
    private double secousse, coup, emballe;                             // de combien l'écran tremble (à 1 ou moins, seulement la manette) : on doit toujours voir ce qui se passe ; l'image qui sursaute ; après un ralenti, le temps rattrape son retard
    /* Le scénario d'une manche : l'un domine, l'autre remonte, puis plus rien n'est écrit. Celui qui a perdu la première manche est porté dans la deuxième : on veut une belle. */
    private static final double DOMINE = 0.2, PORTE = 0.42, RETARD = 56, AVANCE = 22;
    private int acte, meneur, porte = -1;
    private final double[] seuils = new double[7];                      // à quels points de vie viennent leurs grands échanges : un bras de fer, une rafale, et ainsi de suite
    private int grands;                    // combien ont eu lieu dans la manche
    private double depart, ausol;
    private int tombeur = -1, ambiance = 1;  // tombeur : celui qui est à terre et va se relever, ou -1
    private final boolean[] releve = new boolean[2];                   // une fois chacun par match
    /* Le dernier coup du match : ils reculent jusqu'aux cordes, se chargent, sautent, arment le poing en l'air, et leurs deux poings s'entrechoquent ; tout devient blanc, et on découvre qui l'a eu. */
    private static final double RECUL = 0.9, CHARGE = 1.7, ARME = 2.15, FRAPPE = 2.66, CROISE = 2.84, ECLAIR = 3.24, VERDICT = 3.75, SAUT = 84, CORDES = -168, CONTACT = -35;
    private double blanc;                  // l'écran blanc, de 1 à 0
    private double finale = -1;
    static final String MUSIQUE = "sergentVSzombie";
    static final double EXPLOSION = 270.18, APOGEE = 292.73;   // ses deux grands départs, en secondes : quand l'un se relève, et sur le coup final
    private int acheve = -1;               // celui qui a porté le dernier coup
    final ParolesDuel paroles;
    private static final double SECOND_SOUFFLE = 24;                    // ce que sa riposte lui rend
    private static final double STUPEUR = 0.9, SURSIS = 5;                              // combien de temps il tient, à son dernier point de vie
    private final double[] sursis = new double[2];                      // ce qu'il en reste à chacun
    private final int[] vies = new int[2];                              // combien de fois il peut encore tenir : une par manche, deux pour celui qu'on porte
    private double stupeur;                // le ralenti du coup qui aurait dû le tuer ne lui prend rien
    private int riposte = -1;              // il a tenu : à lui de frapper
    double centre;                         // de combien ils ont glissé sur le ring

    DuelSpectacle(ParolesDuel paroles) { this.paroles = paroles; }
    /** perdant : celui qui est mené, ou -1. */
    void oublier(int numero, int perdant) {
        Arrays.fill(sursis, 0); Arrays.fill(vies, 1); riposte = -1; repos = stupeur = 0;
        porte = perdant; acte = 0; meneur = perdant < 0 ? Math.random() < 0.5 ? 0 : 1 : 1 - perdant;
        if (perdant >= 0) vies[perdant] = 2;
        ambiance = 2 * numero - 1; melanger(); croises = false; haut[0] = haut[1] = 0; grands = 0; for (int k = 0; k < seuils.length; k++) seuils[k] = PV * (0.92 - 0.12 * k + Monde.hasard(-0.04, 0.04)); tombeur = -1; for (Virtuose v : bots) v.oublier(); but = 0; ralenti = rafale = 0; vol[0] = vol[1] = -1; tombe[0] = tombe[1] = 0;
    }

    /* Avant la première manche */
    /** Rend true quand quelqu'un vient de toucher le sol. */
    boolean entrer(double avant, double age) {
        nuit = age < 2.3 ? 1 : nuit;
        boolean pose = false;
        for (int i = 0; i < 2; i++) {
            double u = (CHUTES[i] - age) / 0.35;
            tombe[i] = u > 0 ? 420 * Math.min(1, u) : 0;
            if (avant < CHUTES[i] && age >= CHUTES[i]) { pose = true; frapperSol(Monde.largeur / 2 + cote(i) * 50); }
        }
        if (avant < 2.3 && age >= 2.3) { feux = 1; flashs = 1; }
        return pose;
    }
    /** Il vient d'atterrir : accroupi, le temps de se relever. */
    boolean accroupi(int i, double age) { return age < CHUTES[i] + 0.35; }
    private void frapperSol(double x) { fissures.add(new double[] { x, fissures.size() + 1 }); if (fissures.size() > 9) fissures.removeFirst(); ondes.add(new Onde(x, Ring.SOL - 20, t, true)); }

    /* Plusieurs fois par manche, un grand moment réglé d'avance ; le combat attend. */
    /* Dans chacun, un coup qui touche fait baisser la vie ; les autres sont bloqués ou esquivés, et cela se voit et s'entend. */
    private enum Echange {
        LUTTE(2, 5), RAFALE(1.7, 11),             // poing contre poing ; les deux frappent plus vite que l'œil
        ESCALADE(1.95, 5), AERIEN(2.6, 24),       // coup, esquive, coup, esquive, de plus en plus vite ; l'un envoie l'autre en l'air et le rabat au sol
        CROISEMENT(1.05, 0, true),            // l'un saute par-dessus l'autre : ils changent de côté
        TACLE(1.6, 6, true),               // il glisse au ras du sol et lui fauche les jambes : ils changent aussi de côté
        REBOND(2.2, 16, true), MITRAILLE(2.3, 24, true),   // jeté dans les cordes, il en revient sur un poing ; onze coups, puis un uppercut
        AIR(2.1, 13, true),                    // ils sautent ensemble et se battent là-haut
        RIPOSTE(2.5, 36, true);                // celui qui a tenu à 1 PV rend tout
        final double duree;
        final boolean place;               // il décide lui-même où ils se tiennent
        final double cout;                 // ce qu'il enlève en tout à celui qui le prend (aux deux, s'il n'a pas d'auteur)
        Echange(double duree, double cout) { this(duree, cout, false); }
        Echange(double duree, double cout, boolean place) { this.duree = duree; this.cout = cout; this.place = place; }
        boolean pourDeux() { return this != AERIEN && this != REBOND && this != TACLE && this != MITRAILLE; }
    }
    /** Rend true tant qu'il dure. */
    boolean rafale(Combat c, Ring ring, double dt) {
        if (rafale <= 0) {
            boolean calmes = c.b[0].etat == Combat.Etat.REPOS && c.b[1].etat == Combat.Etat.REPOS;
            double pire = Math.min(c.b[0].pv, c.b[1].pv);
            repos += dt;
            if (!calmes || sursis[0] > 0 || sursis[1] > 0) return false;
            if (riposte >= 0 && c.b[1 - riposte].pv < 4) { c.b[riposte].pv = Math.max(c.b[riposte].pv, SECOND_SOUFFLE); riposte = -1; }   // l'autre ne tient plus debout : rien à lui rendre
            if (riposte >= 0) echange = Echange.RIPOSTE;
            else {
                if (repos < 2.5 || grands >= seuils.length || pire > seuils[grands]) return false;
                int qui = acte < 2 ? meneur : 1 - auteur, k = grands;
                while (k < ordre.size() && !tiendra(ordre.get(k), c, qui)) k++;
                if (k == ordre.size()) return false;                    // plus assez de vie pour en montrer un : la suite se joue aux poings
                Collections.swap(ordre, grands, k);
                echange = ordre.get(grands++);
            }
            repos = 0;
            if (grands == 3 && ambiance % 2 == 1) ambiance++;                                // à la moitié de la manche, la salle s'abîme
            rafale = echange.duree; coupRafale = -1; depart = but;
            auteur = echange == Echange.RIPOSTE ? riposte : acte < 2 ? meneur : 1 - auteur;   // celui qui domine a l'initiative ; ensuite, chacun son tour
            if (echange == Echange.CROISEMENT) sauteur = Math.random() < 0.5 ? 0 : 1;
            if (echange == Echange.LUTTE) paroles.glisser(ParolesDuel.Moment.LUTTE);
            if (echange == Echange.RAFALE) paroles.glisser(ParolesDuel.Moment.RAFALE);
        }
        double avant = passe();
        rafale -= dt;
        double x = Monde.largeur / 2 + centre;
        if (echange == Echange.AERIEN) { aerien(c, ring, avant, x); return rafale > 0; }
        if (echange == Echange.CROISEMENT) { croiser(ring, avant); return rafale > 0; }
        if (echange.place) {
            switch (echange) { case TACLE -> tacler(c, ring, avant); case REBOND -> rebond(c, ring, avant, x); case MITRAILLE -> mitraille(c, ring, avant, x); case AIR -> enLAir(c, ring, avant, x); default -> riposter(c, ring, avant, x); }
            if (rafale <= 0) { haut[0] = haut[1] = 0; riposte = -1; }
            return rafale > 0;
        }
        int k = echange == Echange.ESCALADE ? temps(passe()) : (int) (passe() / BATTEMENT);
        if (k != coupRafale) {
            coupRafale = k;
            switch (echange) {
                case LUTTE -> {                                         // l'un pousse, puis l'autre
                    if (k % 3 == 0) Son.effet("coupBloque");
                    ring.eclat(x + Monde.hasard(-8, 8), Ring.SOL - 108 + Monde.hasard(-10, 10), k % 4 == 0);
                    ring.chauffer(0.05);
                    secousse = 0.4 + 0.6 * force();
                    but = Monde.borner(depart + 34 * Math.sin(k * 0.55) * force(), -MOITIE, MOITIE);
                }
                case RAFALE -> {
                    boolean porte = k % 5 == 4;                         // un sur cinq passe, chacun son tour ; les autres finissent sur les gants
                    Son.effet(porte ? "coupFort" : k % 5 == 3 ? "esquive" : "coupBloque");
                    if (porte) blesser(c, encaisse(k), 3);
                    if (k % 5 != 3) ring.eclat(x + Monde.hasard(-16, 16), Ring.SOL - Monde.hasard(75, 140), porte);
                    ring.chauffer(0.06);
                    secousse = k % 5 == 4 ? 1 : 0.5;
                    but = Monde.borner(but + (k % 8 < 4 ? 9 : -9), -MOITIE, MOITIE);
                }
                default -> {
                    Son.effet("esquive");
                    ring.chauffer(0.05);
                    secousse = Math.min(1, 0.3 + k * 0.07);
                    but = Monde.borner(but + (k % 2 == 0 ? 14 : -14), -MOITIE, MOITIE);
                }
            }
        }
        if (rafale > 0) return true;
        ondes.add(new Onde(x, Ring.SOL - 110, t, true));                // le dernier coup les sépare
        for (int i = 0; i < 2; i++) blesser(c, ring, i, 5, x + cote(i) * 60);
        impact = IMPACT; ralenti = 0.45; flashs = 1; feux = 0.6; pas[0] = pas[1] = -78; secousse = 3;
        Son.effet("coupFort");
        return false;
    }
    /** Lui restera-t-il de la vie après ce moment ? Un coup sans effet ne se montre pas. */
    private static boolean tiendra(Echange e, Combat c, int auteur) {
        double pv = e.pourDeux() ? Math.min(c.b[0].pv, c.b[1].pv) : c.b[1 - auteur].pv;
        return e.cout == 0 || pv >= e.cout + RESTE;
    }
    /** Depuis combien de temps dure ce moment. */
    private double passe() { return echange.duree - rafale; }
    /** L'escalade : combien d'attaques ont déjà eu lieu ; chacune vient plus vite que la précédente. */
    private static int temps(double u) { int k = 0; for (double d = 0.36; u > d && k < 40; k++) { u -= d; d = Math.max(0.065, d * 0.8); } return k; }
    /** Trois coups, un uppercut, il le suit en l'air, trois autres, et il le rabat des deux poings. Chacun son tour : l'auteur change à chaque fois. */
    private void aerien(Combat c, Ring ring, double avant, double x) {
        double u = passe();
        int v = 1 - auteur;
        double sens = cote(v), xv = x + sens * 38;
        for (double q : new double[] { 0.12, 0.27, 0.42, 0.95, 1.12, 1.29 }) if (avant < q && u >= q) {
            Son.effet("coupPoing");
            ring.eclat(xv + Monde.hasard(-10, 10), Ring.SOL - 115 - haut[v], false);
            secousse = 1; ring.chauffer(0.08);
            blesser(c, v, 2.5);
        }
        if (avant < DECOLLE && u >= DECOLLE) {
            blesser(c, v, 3);
            Son.effet("coupFort"); ondes.add(new Onde(xv, Ring.SOL - 110, t, true));
            impact = IMPACT; ralenti = 0.3; flashs = 1; secousse = 3; coup = 0.1;
        }
        if (avant < 1.42 && u >= 1.42) ralenti = 0.55;                  // les deux poings en l'air : on a le temps de comprendre
        if (avant < RABAT && u >= RABAT) {
            blesser(c, ring, v, 6, xv);
            frapperSol(xv);
            Son.effet("explosion"); Son.effet("coupFort");
            impact = IMPACT; flashs = 1.2; feux = 0.8; secousse = 5; coup = 0.12; ring.chauffer(0.6);
            but = Monde.borner(but + sens * 40, -MOITIE, MOITIE);
        }
        haut[v] = u < DECOLLE ? 0 : u < 1.42 ? 80 * Math.sin(Math.PI / 2 * Math.min(1, (u - DECOLLE) / 0.35)) : u < RABAT ? 80 * (1 - Math.pow((u - 1.42) / (RABAT - 1.42), 6)) : 0;
        haut[auteur] = u < 0.72 ? 0 : u < 1.42 ? 80 * Math.sin(Math.PI / 2 * Math.min(1, (u - 0.72) / 0.22)) : Math.max(0, 80 + 14 * Math.min(1, (u - 1.42) / 0.2) - (u > 1.66 ? 94 * Math.pow((u - 1.66) / 0.24, 2) : 0));
        if (rafale <= 0) { haut[0] = haut[1] = 0; pas[0] = pas[1] = -40; }
    }
    /** Ils se quittent accroupis, l'un saute, l'autre se baisse et file dessous. Quand chacun est arrivé, il se retourne. */
    private void croiser(Ring ring, double avant) {
        double u = passe(), e = Monde.borner((u - DEPART) / (ARRIVEE - DEPART), 0, 1);
        if (avant < DEPART && u >= DEPART) { Son.effet("esquive"); ondes.add(new Onde(Monde.largeur / 2 + centre + cote(sauteur) * 50, Ring.SOL - 10, t, false)); secousse = 1; ring.chauffer(0.15); }
        if (avant < 0.42 && u >= 0.42) ralenti = 0.3;                   // l'un au-dessus de l'autre
        if (avant < ARRIVEE && u >= ARRIVEE) { croises = !croises; frapperSol(Monde.largeur / 2 + centre + cote(sauteur) * 50); Son.effet("coupBloque"); secousse = 2; }
        haut[sauteur] = u < ARRIVEE ? 104 * Math.sin(Math.PI * e) : 0;
        for (int i = 0; i < 2; i++) pas[i] = u < ARRIVEE ? 100 * e : 0;
    }
    private String poseCroisee(int i) {
        double u = passe();
        if (u < DEPART) return "accroupi";
        if (u >= ARRIVEE) return i == sauteur ? "accroupi" : "redresse";
        return i == sauteur ? u < 0.35 ? "saut1" : "saut2" : "accroupi";
    }
    static final double RESTE = 6;                                       // ces coups ne finissent personne ; et tant qu'il peut encore être sauvé, il lui en reste assez pour qu'on voie le suivant
    private void blesser(Combat c, int v, double n) { double pv = c.b[v].pv; c.b[v].pv = Math.max(Math.min(pv, vies[v] > 0 && echange != Echange.RIPOSTE ? RESTE + 1 : 1), pv - n); }
    /** Un gros, avec son chiffre. */
    private void blesser(Combat c, Ring ring, int v, double n, double x) {
        double avant = c.b[v].pv;
        blesser(c, v, n);
        double degats = avant - c.b[v].pv;
        if (degats > 0) ring.mot("-" + (int) Math.ceil(degats), x + cote(v) * 26, Ring.SOL - 60, "#ffd060", 17, 1);
    }
    private static boolean passe(double avant, double u, double quand) { return avant < quand && u >= quand; }
    /** De a à b, pendant que u va de « de » à « jusque ». */
    private static double aller(double u, double de, double jusque, double a, double b) { return a + (b - a) * Monde.borner((u - de) / (jusque - de), 0, 1); }
    /** Le petit bond d'un corps projeté. */
    private static double bond(double u, double de, double jusque, double h) { return u < de || u > jusque ? 0 : h * Math.sin(Math.PI * (u - de) / (jusque - de)); }
    /** Le pas qui le met dos aux cordes, où que soit le combat sur le ring. */
    private double cordes(int i) { return Math.min(-40, -165 + cote(i) * centre); }
    private void grosCoup(Ring ring, double x, double y) {
        Son.effet("coupFort"); ondes.add(new Onde(x, y, t, true));
        impact = IMPACT; ralenti = 0.35; flashs = 1; feux = 0.6; secousse = 3; coup = 0.1; ring.chauffer(0.4);
    }
    private static final double GLISSE = 0.22, FAUCHE = 0.4, PASSE = 0.88;
    private void tacler(Combat c, Ring ring, double avant) {
        double u = passe(), m = Monde.largeur / 2 + centre;
        int v = 1 - auteur;
        if (passe(avant, u, GLISSE)) Son.effet("esquive");
        for (int k = 0; k < 6; k++) if (passe(avant, u, GLISSE + 0.05 + k * 0.08)) ondes.add(new Onde(m + cote(auteur) * (50 - pas[auteur]), Ring.SOL - 6, t, false));   // la poussière derrière lui
        if (passe(avant, u, FAUCHE)) { grosCoup(ring, m + cote(v) * 40, Ring.SOL - 22); blesser(c, ring, v, 6, m + cote(v) * 60); }
        if (passe(avant, u, PASSE)) { croises = !croises; frapperSol(m + cote(v) * 50); Son.effet("coupBloque"); secousse = 2; }
        pas[auteur] = u < PASSE ? 100 * aller(u, GLISSE, PASSE, 0, 1) : 0;
        pas[v] = u < PASSE ? 100 * aller(u, FAUCHE, PASSE, 0, 1) : 0;
        haut[v] = bond(u, FAUCHE, PASSE, 62);
    }
    private void rebond(Combat c, Ring ring, double avant, double x) {
        double u = passe(), corde = cordes(1 - auteur);
        int v = 1 - auteur;
        if (passe(avant, u, 0.18)) { Son.effet("coupFort"); ring.eclat(x + cote(v) * 30, Ring.SOL - 115, true); secousse = 1; ring.chauffer(0.15); blesser(c, v, 4); }
        if (passe(avant, u, 0.55)) { Son.effet("coupBloque"); secousse = 1; }       // les cordes le renvoient
        if (passe(avant, u, 1.1)) { grosCoup(ring, x + cote(v) * 30, Ring.SOL - 110); blesser(c, ring, v, 12, x + cote(v) * 38); }
        if (passe(avant, u, 1.6)) { frapperSol(x + cote(v) * 130); Son.effet("coupBloque"); secousse = 2; }
        pas[v] = u < 0.55 ? aller(u, 0.18, 0.55, 0, corde) : u < 1.1 ? aller(u, 0.68, 1.1, corde, 14) : aller(u, 1.1, 1.6, 14, Math.max(corde, -80));
        pas[auteur] = u < 0.18 ? 12 : u < 0.9 ? 0 : aller(u, 0.95, 1.1, 0, 14);
        haut[v] = bond(u, 1.1, 1.6, 46);
    }
    private void mitraille(Combat c, Ring ring, double avant, double x) {
        double u = passe();
        int v = 1 - auteur;
        for (int k = 0; k < 11; k++) if (passe(avant, u, 0.15 + k * 0.11)) {
            boolean bloque = k % 3 == 0;
            Son.effet(bloque ? "coupBloque" : "coupPoing");
            if (!bloque) blesser(c, v, 2.5);
            ring.eclat(x + cote(v) * 34 + Monde.hasard(-8, 8), Ring.SOL - Monde.hasard(80, 130), !bloque);
            secousse = 0.5; ring.chauffer(0.05);
            but = Monde.borner(but + cote(v) * 8, -MOITIE, MOITIE);
        }
        if (passe(avant, u, 1.6)) { grosCoup(ring, x + cote(v) * 32, Ring.SOL - 110); blesser(c, ring, v, 6.5, x + cote(v) * 38); }
        if (passe(avant, u, 2.1)) { frapperSol(x + cote(v) * 80); Son.effet("coupBloque"); secousse = 2; }
        pas[auteur] = 12; pas[v] = u < 1.6 ? 6 * Math.sin(t * 60) : aller(u, 1.6, 2.1, 0, -40);
        haut[v] = bond(u, 1.6, 2.1, 74);
    }
    private void enLAir(Combat c, Ring ring, double avant, double x) {
        double u = passe(), h = u < 1.5 ? 88 * Math.sin(Math.PI / 2 * Monde.borner((u - 0.16) / 0.32, 0, 1)) : 88 * (1 - Math.pow(Math.min(1, (u - 1.5) / 0.25), 2));
        if (passe(avant, u, 0.16)) { Son.effet("esquive"); for (int i = 0; i < 2; i++) ondes.add(new Onde(x + cote(i) * 50, Ring.SOL - 10, t, false)); }
        for (int k = 0; k < 6; k++) if (passe(avant, u, 0.5 + k * 0.14)) { Son.effet("coupPoing"); blesser(c, 1 - k % 2, 2.5); ring.eclat(x + Monde.hasard(-12, 12), Ring.SOL - 110 - h, k % 3 == 2); secousse = 0.8; ring.chauffer(0.07); }
        if (passe(avant, u, 1.38)) { grosCoup(ring, x, Ring.SOL - 110 - h); for (int i = 0; i < 2; i++) blesser(c, ring, i, 5, x + cote(i) * 40); }
        if (passe(avant, u, 1.75)) { for (int i = 0; i < 2; i++) frapperSol(x + cote(i) * 120); Son.effet("coupBloque"); secousse = 2; }
        haut[0] = haut[1] = h;
        pas[0] = pas[1] = u < 0.5 ? aller(u, 0.16, 0.5, 0, 10) : u < 1.38 ? 10 : aller(u, 1.38, 1.75, 10, -72);
    }
    /** Il arrête le dernier poing, puis il rend tout, jusqu'aux cordes. */
    private void riposter(Combat c, Ring ring, double avant, double x) {
        double u = passe();
        int v = 1 - auteur;
        if (passe(avant, u, 0.12)) { Son.effet("coupBloque"); ring.eclat(x + cote(auteur) * 20, Ring.SOL - 112, true); ralenti = 0.5; secousse = 2; feux = 1; flashs = 0.8; Son.effet("pouvoirPret"); c.b[auteur].pv = Math.max(c.b[auteur].pv, SECOND_SOUFFLE); }
        if (passe(avant, u, 0.45) && c.b[v].pv < Echange.RIPOSTE.cout + RESTE) { rafale = echange.duree - 1.3; return; }   // l'autre est trop bas pour tout prendre : un seul coup, le gros
        for (int k = 0; k < 7; k++) if (passe(avant, u, 0.5 + k * 0.12)) { blesser(c, v, 3.5); Son.effet(k % 3 == 2 ? "coupFort" : "coupPoing"); ring.eclat(x + cote(v) * 34 + Monde.hasard(-8, 8), Ring.SOL - Monde.hasard(80, 130), k % 3 == 2); secousse = 0.8; ring.chauffer(0.08); but = Monde.borner(but + cote(v) * 6, -MOITIE, MOITIE); }
        if (passe(avant, u, 1.6)) { grosCoup(ring, x + cote(v) * 32, Ring.SOL - 112); Son.effet("explosion"); ralenti = 0.5; blesser(c, ring, v, Math.min(11.5, Math.max(3, c.b[v].pv / 2)), x + cote(v) * 38); }
        if (passe(avant, u, 1.95)) { Son.effet("coupBloque"); secousse = 2; }
        pas[auteur] = u < 0.5 ? 0 : 13;
        pas[v] = u < 0.45 ? 13 : u < 1.6 ? 5 * Math.sin(t * 60) : u < 1.95 ? aller(u, 1.6, 1.95, 0, cordes(v)) : aller(u, 2.1, 2.5, cordes(v), Math.max(cordes(v), -60));
        haut[v] = bond(u, 1.6, 1.95, 26);
        if (rafale <= 0) { for (Virtuose b : bots) b.oublier(); acte = Math.max(acte, 1); if (acte == 1) meneur = auteur; }
    }
    private String poseReglee(int i) {
        double u = passe();
        boolean lui = i == auteur;
        return switch (echange) {
            case TACLE -> lui ? u < GLISSE ? "accroupi" : u < PASSE + 0.12 ? "glisse" : u < 1.3 ? "accroupi" : "redresse"
                : u < FAUCHE ? "bloc" : u < PASSE ? "fauche" : u < 1.35 ? "accroupi" : "redresse";
            case REBOND -> lui ? u < 0.1 ? "arme2" : u < 0.42 ? "direct2" : u < 0.8 ? "garde1" : u < 1.05 ? "arme" : u < 1.55 ? "direct2" : "retour"
                : u < 0.18 ? "bloc" : u < 0.5 ? "touche" : u < 0.7 ? "etourdi" : u < 1.1 ? "touche" : u < 1.6 ? "envol" : u < 1.95 ? "accroupi" : "redresse";
            case MITRAILLE -> {
                int k = (int) ((u - 0.15 + 1e-9) / 0.11);
                yield lui ? u < 1.35 ? k % 2 == 0 ? "jab2" : "direct2" : u < 1.55 ? "accroupi" : u < 1.95 ? "uppercut3" : "retombe" : u < 0.15 ? "bloc" : u < 1.35 ? k % 3 == 0 ? "bloc" : "touche" : u < 1.6 ? "etourdi" : u < 2.1 ? "envol" : "accroupi";
            }
            case AIR -> u < 0.16 ? "accroupi" : u < 0.45 ? "saut1" : u < 1.38 ? u < 0.5 ? "saut2" : (int) ((u - 0.5 + 1e-9) / 0.14) % 2 == i ? "choc" : "envol" : u < 1.75 ? "envol" : u < 1.95 ? "accroupi" : "redresse";
            default -> {
                int k = (int) ((u - 0.5 + 1e-9) / 0.12);
                yield lui ? u < 0.45 ? "bloc" : u < 1.3 ? k % 2 == 0 ? "jab2" : "direct2" : u < 1.45 ? "arme" : u < 1.55 ? "arme2" : u < 2.1 ? "direct2" : "retour" : u < 0.45 ? "direct2" : u < 1.6 ? k % 3 == 2 ? "etourdi" : "touche" : u < 1.95 ? "envol" : u < 2.3 ? "etourdi" : "redresse";
            }
        };
    }
    /** Cinq grands moments, un saut et un tacle qui les font changer de côté. */
    private void melanger() {
        ordre.clear();
        for (int k = 0; k < 5; k++) {
            if (pioche.isEmpty()) { pioche.addAll(List.of(Echange.LUTTE, Echange.RAFALE, Echange.ESCALADE, Echange.AERIEN, Echange.REBOND, Echange.MITRAILLE, Echange.AIR)); Collections.shuffle(pioche); }
            ordre.add(pioche.removeFirst());
        }
        boolean tacle = Images.existe("monstres/boxeur/boxe/glisse"), dabord = Math.random() < 0.5;
        ordre.add(Math.random() < 0.5 ? 3 : 4, tacle && !dabord ? Echange.TACLE : Echange.CROISEMENT);
        ordre.add(1, tacle && dabord ? Echange.TACLE : Echange.CROISEMENT);
    }
    /** Qui a le dessus, et jusqu'à quand. */
    private void scenario(Combat c) {
        double ecart = c.b[meneur].pv - c.b[1 - meneur].pv;
        if (acte == 0 && ecart >= RETARD) { acte = 1; meneur = 1 - meneur; }
        else if (acte == 1 && ecart >= AVANCE) acte = 2;
        for (int i = 0; i < 2; i++) bots[i].forme = acte < 2 ? i == meneur ? DOMINE : -DOMINE : porte < 0 ? 0 : i == porte ? PORTE : -PORTE;
    }
    /** -1 : à gauche ; 1 : à droite. */
    int cote(int i) { return i == 0 != croises ? -1 : 1; }
    private String poseAerienne(int i) {
        double u = passe();
        if (i == auteur) return u < DECOLLE - 0.06 ? (int) (u / 0.15) % 2 == 0 ? "jab2" : "direct2" : u < 0.72 ? "uppercut3" : u < 0.92 ? "saut2" : u < 1.42 ? (int) (u / 0.17) % 2 == 0 ? "saut3" : "saut2" : u < 1.66 ? "marteau1" : u < 1.98 ? "marteau2" : "retombe";
        return u < 0.12 ? "bloc" : u < DECOLLE ? "touche" : u < RABAT ? "envol" : u < 2.2 ? "chute2" : "accroupi";
    }
    /** De 0 à 1 : ce que leur bras de fer a accumulé. */
    private double force() { return echange == Echange.LUTTE && rafale > 0 ? 1 - rafale / echange.duree : 0; }

    /* Une fois par match, celui qu'on croit K.-O. se relève. */
    boolean compte() { return tombeur >= 0; }
    /** Rend true tant qu'il est à terre : le combat attend. */
    boolean compte(Combat c, Ring ring, double dt) {
        if (tombeur < 0) {
            int v = c.vainqueur();
            if (v < 0 || releve[1 - v]) return false;
            tombeur = 1 - v; releve[tombeur] = true; ausol = 0;
            ralenti = 1.1; flashs = 1.2; impact = IMPACT;
            Son.couper("foule");                                       // plus un bruit : la salle y croit
            paroles.relever(tombeur);
        }
        Combat.Boxeur lui = c.b[tombeur], autre = c.b[1 - tombeur];
        double avant = ausol;
        ausol += dt; lui.age += dt; autre.age += dt;
        Son.retenir(0.25);
        if (ausol > 0.35) poser(autre);
        if (ausol >= GENOU) { poser(lui); lui.pv = SOUFFLE * Math.min(1, (ausol - GENOU) / (DEBOUT - GENOU)); }
        if (avant < GENOU && ausol >= GENOU) Son.effet("pouvoirPret");
        if (ausol < DEBOUT) return true;
        lui.pv = SOUFFLE; lui.jauge = Combat.JAUGE; lui.souffle = autre.souffle = 1;
        c.fini = false;
        frapperSol(Monde.largeur / 2 + centre + cote(tombeur) * 50);
        impact = IMPACT; feux = 1; flashs = 1.2; ralenti = 0.5; pas[1 - tombeur] = -78;
        tombeur = -1; melanger(); grands = Math.min(grands, 3); acte = 2;
        for (Virtuose v : bots) v.oublier();
        Son.reprendre(MUSIQUE, EXPLOSION);
        Son.effet("explosion"); Son.effet("foule"); ring.chauffer(1);
        return true;
    }

    /* Le vainqueur est déjà connu : ce dernier échange ne fait que le montrer. */
    boolean finale() { return finale >= 0; }
    /** Rend true tant que dure leur dernier échange ; ensuite, le perdant tombe. */
    boolean finale(Combat c, Ring ring, double dt) {
        int v = c.vainqueur();
        if (finale < 0) { finale = 0; ralenti = 0; paroles.taire(); Son.couper("foule"); but = 0; }
        double avant = finale;
        finale += dt;
        Son.retenir(0.25);
        if (finale > RECUL && finale < CROISE && (int) (finale * 14) != (int) (avant * 14)) secousse = 0.2 + 0.8 * etape(RECUL, CROISE);
        for (Combat.Boxeur q : c.b) { poser(q); q.age += dt; }
        if (avant < RECUL && finale >= RECUL) Son.effet("pouvoirPret");
        if (avant < CHARGE && finale >= CHARGE) { Son.effet("esquive"); for (int i = 0; i < 2; i++) ondes.add(new Onde(Monde.largeur / 2 + centre + cote(i) * 215, Ring.SOL - 10, t, false)); }
        if (avant < ARME && finale >= ARME) ralenti = 0.7;              // suspendus, le poing armé ; puis le temps rattrape son retard
        if (avant < CROISE && finale >= CROISE) { Son.effet("coupFort"); secousse = 6; }
        if (finale >= CROISE && finale < ECLAIR) {                      // poing contre poing, aucun ne cède
            double y = Ring.SOL - 99 - SAUT, x = Monde.largeur / 2 + centre;
            if (avant < CROISE) { ondes.add(new Onde(x, y, t, true)); flashs = 1; coup = 0.12; ring.eclat(x, y, true); }
            else if ((int) (finale * 20) != (int) (avant * 20)) { ring.eclat(x + Monde.hasard(-12, 12), y + Monde.hasard(-12, 12), false); secousse = 1; }
        }
        if (finale >= ECLAIR) blanc = 1;                                // personne ne voit qui a touché
        if (finale < VERDICT) return true;
        finale = -1;
        Combat.Boxeur gagnant = c.b[v], perdant = c.b[1 - v];
        gagnant.etat = Combat.Etat.FRAPPE; gagnant.coup = Combat.Coup.LOURD; gagnant.age = gagnant.coup.impact; gagnant.duree = gagnant.age + 0.9;
        perdant.etat = Combat.Etat.KO; perdant.age = perdant.duree = 0;
        acheve = v; secousse = 6;
        tombe[v] = 16; vol[1 - v] = 0.06;                             // il part de là où il était
        but = Monde.borner(centre - cote(v) * 60, -MOITIE, MOITIE);
        ondes.add(new Onde(Monde.largeur / 2 + centre, Ring.SOL - 130, t, true));
        Son.reprendre(MUSIQUE, APOGEE);
        Son.effet("explosion");
        return false;
    }
    /** Où en est cette partie du dernier échange, de 0 à 1. */
    private double etape(double de, double a) { return Monde.borner((finale - de) / (a - de), 0, 1); }
    private static void poser(Combat.Boxeur q) { if (q.etat != Combat.Etat.REPOS) { q.etat = Combat.Etat.REPOS; q.age = q.duree = 0; } }
    /** De combien l'écran doit trembler maintenant ; ensuite, plus rien. */
    double secousse() { double s = secousse; secousse = 0; return s; }
    /** Son geste pendant la rafale, ou null. */
    String pose(int i) {
        if (tombeur == i && ausol >= GENOU) return "accroupi";
        if (finale >= 0) return finale < 0.3 ? "etourdi" : finale < RECUL ? "redresse" : finale < CHARGE ? "accroupi" : finale < ARME ? "saut1" : finale < FRAPPE ? "saut2" : "choc";
        if (vol[i] >= 0) return "envol";
        if (acheve == i && tombe[i] > 0) return "choc";
        if (rafale <= 0) return null;
        int k = Math.max(0, coupRafale);
        if (echange == Echange.AERIEN) return poseAerienne(i);
        if (echange == Echange.CROISEMENT) return poseCroisee(i);
        if (echange.place) return poseReglee(i);
        if (echange == Echange.LUTTE) return "direct2";
        if (echange == Echange.ESCALADE) return k % 2 == i ? k % 4 < 2 ? "jab2" : "direct2" : "penche";
        return (k + i) % 2 == 0 ? k / 2 % 2 == 0 ? "jab2" : "direct2" : k % 5 == 3 ? "penche" : k % 5 == 4 ? "touche" : "bloc";
    }
    /** Pendant la rafale : celui qui reçoit le coup numéro k. */
    private static int encaisse(int k) { return k % 2 == 0 ? 1 : 0; }

    /* Un gros coup ne tue pas du premier coup : il reste debout, à 1 PV, et rien ne le touche pendant quelques secondes. */
    boolean sauve(int qui) {
        if (vies[qui] <= 0) return false;
        vies[qui]--;
        if (sursis[1 - qui] == SURSIS && stupeur == STUPEUR && Math.random() < 0.5) { vies[qui] = 0; return true; }   // touchés au même instant : un seul des deux tiendra
        sursis[qui] = SURSIS; stupeur = STUPEUR;
        if (sursis[1 - qui] > 0) sursis[1 - qui] = vies[1 - qui] = 0;                                            // à deux, personne n'attaquerait plus : c'est le dernier touché qui tient
        ralenti = Math.max(ralenti, 0.9); flashs = 1; feux = 0.8; secousse = 5; coup = 0.15;
        return true;
    }
    boolean intouchable(int qui) { return sursis[qui] > 0 || riposte == qui; }
    void jouer(Combat c, double dt) {
        scenario(c);
        for (int i = 0; i < 2; i++) { bots[i].tient = intouchable(i); bots[i].presse = sursis[1 - i] > 0; bots[i].fige = riposte >= 0 && riposte != i; }
        for (int i = 0; i < 2; i++) { bots[i].jouer(c, i, dt); if (c.b[i].pv < DOS_AU_MUR) paroles.glisser(ParolesDuel.Moment.DOS_AU_MUR, i, 1); }
    }
    /** Le temps qui passe vraiment : un grand moment se regarde au ralenti. */
    double temps(Combat c, double dt) {
        ralenti = Math.max(0, ralenti - dt);
        for (int i = 0; i < 2; i++) if (sursis[i] > 0 && stupeur <= 0 && (sursis[i] -= dt) <= 0) { sursis[i] = 0; riposte = i; }   // en vraies secondes, même au ralenti
        stupeur = Math.max(0, stupeur - dt);
        boolean charge = false;
        for (Combat.Boxeur q : c.b) charge |= q.etat == Combat.Etat.FRAPPE && q.coup == Combat.Coup.UPPERCUT && q.age < q.coup.impact;
        charge |= tombeur >= 0 && ausol > 0.6 || force() > 0.35 || finale > RECUL;
        nuit += ((charge ? 1 : 0) - nuit) * Math.min(1, dt * 12);
        zoom += ((ralenti > 0 || finale > ARME ? 1 : 0) - zoom) * Math.min(1, dt * 9);
        coup = Math.max(0, coup - dt * 0.6);
        if (finale < 0) blanc = Math.max(0, blanc - dt / 0.7);
        emballe = ralenti > 0 ? 0.4 : Math.max(0, emballe - dt);
        double q = dt * (ralenti > 0 ? 0.35 : emballe > 0 ? 1.6 : sursis[0] > 0 || sursis[1] > 0 ? 1.4 : 1);
        t += q;
        impact = Math.max(0, impact - dt); feux = Math.max(0, feux - dt); chaleur += (ambiance / 6.0 - chaleur) * Math.min(1, dt * 2); attise += (Math.min(1, feux * 2.5) - attise) * Math.min(1, dt * 9); flashs = Math.max(0, flashs - dt);
        for (int i = 0; i < 2; i++) if (vol[i] >= 0 && (vol[i] += q) > 0.62) { vol[i] = -1; frapperSol(Monde.largeur / 2 + centre + cote(i) * 60); }
        centre += (but - centre) * Math.min(1, q * 7);
        for (int i = 0; i < 2; i++) {                                   // un pas en arrière entre deux échanges ; ils se rejoignent pour frapper
            if (finale < 0 && tombe[i] > 0) tombe[i] = Math.max(0, tombe[i] - 150 * q);
            if (finale >= 0) { double e = etape(CHARGE, CROISE); pas[i] = finale < CHARGE ? pas[i] + (CORDES - pas[i]) * Math.min(1, q * 7) + (finale > RECUL ? Math.sin(t * 55 + i) : 0) : CORDES + (CONTACT - CORDES) * e + (finale > CROISE ? 1.5 * Math.sin(t * 70) * cote(i) : 0); continue; }
            if (c.b[i].etat == Combat.Etat.KO) { pas[i] += (-46 - pas[i]) * Math.min(1, q * 6); continue; }   // il part dans les cordes
            if (rafale > 0 && echange.place) continue;
            if (rafale > 0) { pas[i] = switch (echange) { case LUTTE -> -13; case RAFALE -> 12; case ESCALADE -> k(i) ? 14 : -8; default -> i == auteur ? 6 : 2; } + (echange == Echange.AERIEN ? 0 : 3) * Math.sin(t * 60 + i); continue; }
            boolean calme = c.b[i].etat == Combat.Etat.REPOS && c.b[1 - i].etat != Combat.Etat.FRAPPE;
            pas[i] += ((calme ? -16 - 9 * Math.sin(t * 5 + i * 2) : 0) - pas[i]) * Math.min(1, q * (calme ? 6 : 16));
        }
        ondes.removeIf(o -> t - o.ne > 0.45);
        return q;
    }
    private boolean k(int i) { return Math.max(0, coupRafale) % 2 == i; }
    double pas(int i) { return pas[i]; }
    /** À quelle hauteur il est : il arrive du plafond, ou un uppercut vient de le soulever. */
    double hauteur(int i) { return (finale > CHARGE ? SAUT * Math.sin(Math.PI / 2 * etape(CHARGE, ARME + 0.15)) : tombe[i]) + haut[i] + (vol[i] >= 0 ? 74 * Math.sin(Math.PI * Math.min(1, vol[i] / 0.62)) : 0); }
    /** L'instant du choc : plus de salle, seulement leurs silhouettes. */
    boolean impact() { return impact > 0 && !Confort.reduit; }
    /** Un coup vient de porter sur ce côté ; rend true si les deux se touchent au même instant. */
    boolean touche(int qui, Combat.Coup c, boolean contre, double x, double y) {
        boolean ensemble = touchee == 1 - qui && touche == t;
        touchee = qui; touche = t;
        boolean gros = contre || c != Combat.Coup.RAPIDE;
        but = ensemble ? but : Monde.borner(but + cote(qui) * (c == Combat.Coup.UPPERCUT ? 70 : gros ? 34 : 12), -MOITIE, MOITIE);
        if (c == Combat.Coup.UPPERCUT) { impact = IMPACT; vol[qui] = 0; flashs = 0.8; }
        if (gros) { coup = c == Combat.Coup.UPPERCUT ? 0.08 : 0; secousse = c == Combat.Coup.UPPERCUT ? 3 : 1; }
        if (contre) ralenti = Math.max(ralenti, 0.22);
        if (gros && Math.abs(but) >= MOITIE && but < 0 == cote(qui) < 0) pas[qui] = -52;   // dans les cordes, qui le renvoient
        if (gros || ensemble) ondes.add(new Onde(x, y, t, c == Combat.Coup.UPPERCUT || ensemble));
        if (ensemble) ralenti = Math.max(ralenti, 0.35);
        if (contre || c == Combat.Coup.UPPERCUT) paroles.glisser(ParolesDuel.Moment.TOUCHE, qui, 8);
        return ensemble;
    }
    void esquive(int qui, Combat.Coup c) {
        if (c == Combat.Coup.RAPIDE) return;
        ralenti = Math.max(ralenti, (c == Combat.Coup.UPPERCUT ? 0.6 : 0.3) * (sursis[qui] > 0 ? 0.4 : 1));   // quand il survit, tout va vite
        paroles.glisser(ParolesDuel.Moment.ESQUIVE, qui, 8);
    }
    void fini() { ralenti = 1.3; coup = 0.15; feux = 1.4; flashs = 1.6; if (acheve < 0) impact = IMPACT; }

    boolean pres() { return zoom > 0.01 || coup > 0 || rafale > 0; }
    /** L'image se rapproche d'eux pendant un ralenti. */
    void cadrer(Graphics2D g) {
        double z = 1 + 0.14 * zoom + coup + (rafale > 0 && echange != Echange.AERIEN && !echange.place ? 0.10 : 0), x = Monde.largeur / 2 + centre, y = Ring.SOL - 40;
        g.translate(x, y); g.scale(z, z); g.translate(-x, -y);
    }
    /** Par-dessus tout, le temps d'un doute. */
    void blanc(Graphics2D g) {
        if (blanc <= 0) return;
        alpha(g, Confort.doux(blanc)); rect(g, -200, -200, Monde.largeur + 400, Monde.HAUTEUR + 400, "#ffffff"); alpha(g, 1);
    }
    /** La salle s'éteint quand un uppercut se charge : il ne reste que le projecteur. */
    void salle(Graphics2D g) {
        ambiance(g);
        if (nuit < 0.02) return;
        double x = Monde.largeur / 2 + centre;
        teinte(g, 0, 0.6 * nuit); rect(g, -200, -200, Monde.largeur + 400, Monde.HAUTEUR + 400);
        g.setColor(new java.awt.Color(255, 244, 200, (int) (34 * nuit)));
        java.awt.geom.Path2D c = new java.awt.geom.Path2D.Double();
        c.moveTo(x - 30, -20); c.lineTo(x + 30, -20); c.lineTo(x + 165, Ring.SOL + 6); c.lineTo(x - 165, Ring.SOL + 6); c.closePath();
        g.fill(c);
        g.setColor(new java.awt.Color(255, 244, 200, (int) (60 * nuit))); ovale(g, x, Ring.SOL + 4, 165, 18);
    }
    /** Peu à peu, la salle s'abîme : des projecteurs à leurs couleurs, puis des braises, le feu aux poteaux, et la lumière qui lâche. */
    private void ambiance(Graphics2D g) {
        if (ambiance >= 5) { teinte(g, 0x100408, 0.34); rect(g, -200, -200, Monde.largeur + 400, Monde.HAUTEUR + 400); }
        if (ambiance < 2) return;
        for (int i = 0; i < 2; i++) {
            double haut = Monde.largeur / 2 + cote(i) * 230, bas = Monde.largeur / 2 + centre + cote(i) * 70 + 60 * Math.sin(t * 1.3 + i * 2.4);
            java.awt.geom.Path2D c = new java.awt.geom.Path2D.Double();
            c.moveTo(haut - 10, -20); c.lineTo(haut + 10, -20); c.lineTo(bas + 75, Ring.SOL + 6); c.lineTo(bas - 75, Ring.SOL + 6); c.closePath();
            alpha(g, ambiance >= 5 ? 0.24 : 0.15); couleur(g, LUEURS[i]); g.fill(c); ovale(g, bas, Ring.SOL + 4, 75, 10);
        }
        alpha(g, 1);
    }
    /** La lumière qui gonfle entre leurs deux poings, moitié l'un, moitié l'autre. */
    private void bouleDeForce(Graphics2D g) {
        double f = force(), x = Monde.largeur / 2 + centre, y = Ring.SOL - 108, r = 8 + 34 * f + 3 * Math.sin(t * 50);
        if (f <= 0) return;
        for (int k = 0; k < 18; k++) {
            double a = k * Math.PI / 9 + 0.17, n = Decors.hasard(Math.floor(t * 22) * 1.7 + k * 5.3), d = r * (1.1 + 1.3 * n);
            alpha(g, Confort.doux(0.85)); couleur(g, k % 3 == 0 ? "#fff6c0" : LUEURS[Math.cos(a) < 0 == cote(0) < 0 ? 0 : 1]); trait(g, 2 + 3 * f);
            ligne(g, x + Math.cos(a) * r * 0.8, y + Math.sin(a) * r * 0.8, x + Math.cos(a) * d, y + Math.sin(a) * d);
        }
        for (int i = 0; i < 2; i++) {
            alpha(g, Confort.doux(0.45)); couleur(g, LUEURS[i]);
            g.fill(new java.awt.geom.Arc2D.Double(x - r * 1.3, y - r * 1.3, r * 2.6, r * 2.6, cote(i) < 0 ? 90 : -90, 180, java.awt.geom.Arc2D.PIE));
        }
        alpha(g, Confort.doux(0.95)); couleur(g, "#fffbe6"); ovale(g, x, y, r * 0.62, r * 0.62);
        alpha(g, 1);
    }
    /** Le noir, et des traits qui partent du choc. */
    void choc(Graphics2D g) {
        rect(g, -200, -200, Monde.largeur + 400, Monde.HAUTEUR + 400, "#0c0a10");
        double x = Monde.largeur / 2 + centre, y = Ring.SOL - 100;
        for (int k = 0; k < 44; k++) {
            double a = k * Math.PI / 22 + Decors.hasard(k) * 0.12, d = 95 + 70 * Decors.hasard(k * 2.7);
            couleur(g, k % 4 == 0 ? LUEURS[0] : k % 4 == 2 ? LUEURS[1] : "#fff6c0"); trait(g, 1.5 + 5 * Decors.hasard(k * 1.3));
            ligne(g, x + Math.cos(a) * d, y + Math.sin(a) * d * 0.8, x + Math.cos(a) * 900, y + Math.sin(a) * 720);
        }
    }
    void silhouette(Graphics2D g, BufferedImage img, double x, double y, double cote, double haut) { Dessin.image(g, ombre(img, 2), x, y, cote, haut); }
    /** Au sol et dans le public, avant les boxeurs. */
    void sol(Graphics2D g) {
        for (double[] f : fissures) for (int b = 0; b < 9; b++) {
            double a = b * 2 * Math.PI / 9 + Decors.hasard(f[1] * 7 + b), x = f[0], y = Ring.SOL + 2;
            double[] pts = new double[8];
            for (int k = 0; k < 4; k++) { double d = k * (9 + 7 * Decors.hasard(f[1] + b * 3.1)); pts[2 * k] = x + Math.cos(a + (k == 0 ? 0 : 0.7 * (Decors.hasard(f[1] * 3 + b * 5 + k) - 0.5))) * d; pts[2 * k + 1] = y + Math.sin(a) * d * 0.26; }
            teinte(g, 0x0a1420, 0.75); trait(g, 2); ligne(g, pts);
        }
        if (chaleur > 0.3) for (double[] f : fissures) for (int k = 0; k < 3; k++)      // le feu sort des fissures
            flamme(g, f[0] + (k - 1) * 17, Ring.SOL + 4 + k % 2 * 4, 8 + 17 * chaleur, 10, f[1] * 5 + k, 0.85);
        if (flashs > 0) for (int k = 0; k < (Confort.reduit ? 2 : 9); k++) {   // les photos du public
            double n = Math.floor(t * 14) * 3.7 + k * 11.3, x = Decors.hasard(n) * Monde.largeur, y = 150 + 55 * Decors.hasard(n + 0.6), c = 3 + 5 * Decors.hasard(n + 0.2);
            alpha(g, Confort.doux(0.9)); couleur(g, "#ffffff"); rect(g, x - c, y - 1, 2 * c, 2); rect(g, x - 1, y - c, 2, 2 * c); alpha(g, Confort.doux(0.25)); ovale(g, x, y, c * 1.8, c * 1.8);
        }
        alpha(g, 1);
    }
    /* Le feu : quelques flammes dès le début, le ring encerclé à la fin ; chaque grand moment l'attise. */
    private static final BufferedImage[] FLAMMES = Images.serie("effets/flammes/flamme", 12);
    private void flamme(Graphics2D g, double x, double base, double h, double large, double n, double force) {
        double l = large * 1.47;
        alpha(g, force); Dessin.image(g, FLAMMES[(int) ((t * 1.5 + Decors.hasard(n)) * FLAMMES.length) % FLAMMES.length], x - l / 2, base - h, l, h);
    }
    /** Le rideau derrière le ring, puis la rampe devant : elle reste sous leurs pieds et au-dessus des répliques. */
    void feux(Graphics2D g, boolean devant) {
        if (impact()) return;
        double m = Monde.largeur / 2, vif = Math.min(1, chaleur + 0.5 * attise);
        int n = Confort.reduit ? 12 : devant ? 26 : 22;
        for (int k = 0; k <= n; k++) {
            double x = m + (k * 2.0 / n - 1) * (devant ? 270 : 232) + 8 * Decors.hasard(k * 1.9), danse = 0.65 + 0.35 * Math.sin(t * 2.3 + k * 1.7) * Math.sin(t * 1.3 + k * 0.6);
            if (devant) flamme(g, x, 366, 9 + 19 * vif * danse, 15, k, 0.95);
            else flamme(g, x, 226, 12 + 62 * vif * danse, 21, k + 50, 0.5 + 0.25 * vif);
        }
        for (int c = -1; c <= 1; c += 2) for (int k = 0; k < 3; k++)      // les quatre poteaux
            flamme(g, m + c * (devant ? 281 : 238) + (k == 2 ? 0 : k * 16 - 8), devant ? 290 : 186, (28 + 60 * vif + 45 * attise) * (k == 2 ? 1 : 0.6), k == 2 ? 24 : 15, k + c * 9 + 120, 0.95);
        alpha(g, 1);
    }
    /** Derrière le boxeur, dans son sens : les traînées de ses gestes, et sa jauge pleine qui déborde. */
    void derriere(Graphics2D g, int i, Combat.Boxeur q, BufferedImage img, double x, double y, double cote, double haut, double elan) {
        if ((q.jauge >= Combat.JAUGE || finale > RECUL) && q.etat != Combat.Etat.KO) for (int k = 0; k < 14; k++) {
            double h = (t * 70 + k * 37) % 120, c = 7 * (1 - h / 120) + 2;
            alpha(g, 0.75 * (1 - h / 120)); pave(g, x + cote * 0.36 - 44 + k * 23 % 88 + 5 * Math.sin(h / 12 + k), Ring.SOL - h, c, c, k % 3 == 0 ? "#fff6c0" : LUEURS[i]);
        }
        if ((q.pv < DOS_AU_MUR || tombeur == i || finale >= 0) && q.etat != Combat.Etat.KO) {                    // dos au mur : tout son corps rayonne
            double e = 5 + 3 * Math.sin(t * 13);
            alpha(g, 0.34 + 0.12 * Math.sin(t * 13));
            for (int k = 0; k < 4; k++) Dessin.image(g, ombre(img, i), x + (k == 0 ? e : k == 1 ? -e : 0), y + (k == 2 ? e : k == 3 ? -e : 0), cote, haut);
        }
        boolean esquive = q.etat == Combat.Etat.ESQUIVE, coup = rafale > 0 || finale > CHARGE || q.etat == Combat.Etat.FRAPPE && (q.age > q.coup.impact - 0.08 && q.age < q.coup.impact + 0.16);
        if (esquive || coup) {
            BufferedImage o = ombre(img, i);
            for (int k = 3; k > 0; k--) {
                alpha(g, (esquive ? 1 - q.avance() * 0.7 : 1) * 0.16 * (4 - k));
                Dessin.image(g, o, esquive ? x - elan * k / 3.2 : x - 11 * k, y, cote, haut);
            }
        }
        alpha(g, 1);
    }
    private static final List<Map<BufferedImage, BufferedImage>> OMBRES = List.of(new IdentityHashMap<>(), new IdentityHashMap<>(), new IdentityHashMap<>());   // la troisième : blanche, pour les silhouettes
    private static BufferedImage ombre(BufferedImage img, int i) {
        return OMBRES.get(i).computeIfAbsent(img, a -> {
            int teinte = i == 2 ? 0xfffaf0 : Integer.parseInt(LUEURS[i].substring(1), 16);
            BufferedImage o = new BufferedImage(a.getWidth(), a.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < a.getHeight(); y++) for (int x = 0; x < a.getWidth(); x++) o.setRGB(x, y, a.getRGB(x, y) & 0xff000000 | teinte);
            return o;
        });
    }
    /** Les gros coups soufflent autour d'eux et soulèvent la poussière. */
    void devant(Graphics2D g) {
        bouleDeForce(g);
        if (ambiance >= 3) for (int k = 0; k < 26; k++) {                 // le plafond brûle
            double h = (t * (38 + k % 5 * 9) + k * 47) % 340, c = 2 + k % 3;
            alpha(g, 0.8 * (1 - h / 340)); pave(g, Monde.largeur * Decors.hasard(k * 3.3) + 14 * Math.sin(h / 25 + k), h - 20, c, c, k % 3 == 0 ? "#ffd060" : "#ff7a1a");
        }
        for (Onde o : ondes) {
            double q = (t - o.ne) / 0.45, r = (o.grosse ? 130 : 62) * (1 - (1 - q) * (1 - q));
            alpha(g, Confort.doux(0.8 * (1 - q))); trait(g, (o.grosse ? 7 : 4) * (1 - q) + 1); couleur(g, "#fff6c0");
            g.draw(forme(o.x, o.y, r + 6, r + 6));
            for (int k = 0; k < (o.grosse ? 16 : 8); k++) {
                double a = k * 2 * Math.PI / (o.grosse ? 16 : 8) + 0.2, d = 18 + r;
                ligne(g, o.x + Math.cos(a) * d, o.y + Math.sin(a) * d, o.x + Math.cos(a) * (d + 26 * (1 - q)), o.y + Math.sin(a) * (d + 26 * (1 - q)));
            }
            for (int k = 0; k < 10; k++) {
                double s = k % 2 == 0 ? 1 : -1;
                alpha(g, 0.4 * (1 - q)); couleur(g, "#d8ccb4"); ovale(g, o.x + s * (12 + k * 5 + 60 * q), Ring.SOL + 3 - (k % 4) * 6 * q, 4 + 7 * q, 3 + 4 * q);
            }
        }
        alpha(g, 1);
    }
}
