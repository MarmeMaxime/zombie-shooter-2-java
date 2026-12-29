package jeu.boxe;

import java.util.*;
import jeu.base.Confort;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.progression.Sauvegarde;

/** Le zombie Boxeur contre le Sergent : le même talent des deux côtés (Virtuose), et tout pour le spectacle. Ici, la mise en scène ; le dessin est dans SceneDuel.
 *  Ils attaquent sans arrêt, feintent, bloquent, esquivent et répliquent, avec les règles de Combat et rien de plus. Le reste ne change que l'image. */
public final class DuelSpectacle {
    static final double PV = 160, FORCE = 0.8, DOS_AU_MUR = PV * 0.35;  // un combat à part : deux fois plus long que les autres
    private final Virtuose[] bots = { new Virtuose(), new Virtuose() };
    final ParolesDuel paroles;
    final SceneDuel scene = new SceneDuel(this);

    /* ---------- Où ils sont ---------- */
    private static final double MOITIE = 115;                 // jusqu'où ils se repoussent
    double centre;                                            // de combien ils ont glissé sur le ring
    private double but;                                       // et vers où ils glissent
    private boolean croises;                                  // le zombie est à droite, le Sergent à gauche
    private final double[] pas = new double[2];               // l'écart de chacun avec sa place
    private final double[] haut = new double[2];              // à quelle hauteur un grand moment les porte
    private final double[] tombe = new double[2];             // la hauteur d'où il arrive
    private final double[] vol = new double[2];               // celui qu'un uppercut fait décoller : depuis combien de temps, ou -1

    /* ---------- Le temps et l'image (dessinés par SceneDuel) ---------- */
    private static final double IMPACT = 0.1;
    record Onde(double x, double y, double ne, boolean grosse) { }
    final List<Onde> ondes = new ArrayList<>();
    final List<double[]> fissures = new ArrayList<>();        // où, et sa graine : le ring garde les traces de tout le match
    double t;                                                 // le temps du duel
    private double ralenti, emballe;                          // après un ralenti, le temps rattrape son retard
    double nuit, zoom;                                        // de 0 à 1 : la salle éteinte, l'image rapprochée
    double coup;                                              // l'image qui sursaute
    double flashs, blanc;                                     // les photos du public ; l'écran blanc, de 1 à 0
    private double impact, feux;
    double chaleur, attise;                                   // le feu, de 0 à 1 : celui de la manche, et le coup de chaud d'un grand moment
    int ambiance = 1;                                         // de 1 à 6 : à quel point la salle est abîmée
    private double secousse;                                  // de combien l'écran tremble (à 1 ou moins, seulement la manette) : on doit toujours voir ce qui se passe
    private int touchee = -1;                                 // le dernier touché, et quand
    private double touche = -1;

    /* ---------- Le scénario d'une manche ---------- */
    /* L'un domine, l'autre remonte, puis plus rien n'est écrit. Celui qui a perdu la première manche est porté dans la deuxième : on veut une belle. */
    private static final double DOMINE = 0.2, PORTE = 0.42, RETARD = 56, AVANCE = 22;
    private int acte, meneur, porte = -1;

    /* ---------- Les grands moments ---------- */
    private static final double DECOLLE = 0.58, RABAT = 1.76, DEPART = 0.16, ARRIVEE = 0.72, BATTEMENT = 0.085;
    private final List<Echange> ordre = new ArrayList<>(), pioche = new ArrayList<>();   // ceux de la manche ; la pioche ne se remplit qu'une fois vide
    private final double[] seuils = new double[7];            // à quels points de vie ils viennent
    private int grands;                                       // combien ont eu lieu dans la manche
    private double repos;                                     // depuis le dernier
    Echange echange = Echange.LUTTE;
    double rafale;                                            // ce qu'il reste du moment en cours
    private int coupRafale;                                   // et où il en est
    private double depart;                                    // où ils étaient au début
    private int auteur = Math.random() < 0.5 ? 0 : 1;         // qui mène ce moment
    private int sauteur;

    /* ---------- La survie, à 1 PV ---------- */
    private static final double STUPEUR = 0.9, SURSIS = 5;    // le ralenti du coup, puis combien de temps il tient
    private static final double SECOND_SOUFFLE = 24;          // ce que sa riposte lui rend
    private final double[] sursis = new double[2];            // ce qu'il en reste à chacun
    private final int[] vies = new int[2];                    // combien de fois il peut encore tenir : une par manche, deux pour celui qu'on porte
    private double stupeur;                                   // le ralenti du coup qui aurait dû le tuer ne lui prend rien
    private int riposte = -1;                                 // il a tenu : à lui de frapper

    /* ---------- L'entrée, le faux K.-O. et le dernier coup ---------- */
    static final double ENTREE = 3.4;                         // ils tombent du plafond, l'un après l'autre
    private static final double[] CHUTES = { 0.9, 1.7 };      // quand chacun touche le sol
    private static final double GENOU = 1.3, DEBOUT = 2.5, SOUFFLE = PV / 2;   // il tombe, met un genou à terre, puis repart avec ce qu'il lui reste
    int tombeur = -1;                                         // celui qui est à terre et va se relever, ou -1
    private double ausol;                                     // depuis combien de temps
    private final boolean[] releve = new boolean[2];          // une fois chacun par match
    /* Ils reculent jusqu'aux cordes, se chargent, sautent, arment le poing en l'air, et leurs deux poings s'entrechoquent ; tout devient blanc, et on découvre qui l'a eu. */
    private static final double CHOC = 0.1;
    static final double RECUL = 0.9, CHARGE = 1.7;
    private static final double ARME = 2.15, FRAPPE = 2.66, CROISE = 2.84, ECLAIR = 3.24, VERDICT = 3.75, SAUT = 84, CORDES = -168, CONTACT = -35;
    double finale = -1;                                       // depuis combien de temps il dure, ou -1
    private int elu, acheve = -1;                             // celui qui va porter le dernier coup, puis celui qui l'a porté
    private int chute = -1;                                   // celui que ce coup couche, et qui va se relever
    public static final String MUSIQUE = Son.MUSIQUE_DU_DUEL;
    public static final double EXPLOSION = 270.18, APOGEE = 292.73;  // ses deux grands départs, en secondes : quand l'un se relève, et sur le coup final

    /* ---------- D'un match à l'autre ---------- */
    private static final String SERIE = "boxe.duel.serie";    // combien de matchs de suite le zombie a gagnés
    static final int LIMITE = 3;                              // ensuite, le Sergent ne se laisse plus faire
    private boolean tenace, belle;                            // cette manche, le Sergent ne peut pas la perdre ; c'est la dernière

    DuelSpectacle(ParolesDuel paroles) { this.paroles = paroles; }
    /** manches : celles que chacun a déjà gagnées. */
    void oublier(int numero, int[] manches) {
        int perdant = manches[0] == manches[1] ? -1 : manches[0] < manches[1] ? 0 : 1;   // celui qui est mené, ou -1
        belle = perdant < 0 && manches[0] > 0;
        tenace = manches[0] == BoxeADeux.POUR_GAGNER - 1 && Sauvegarde.nombre(SERIE, 0) >= LIMITE;
        Arrays.fill(sursis, 0); Arrays.fill(vies, 1); riposte = -1; repos = stupeur = 0;
        porte = tenace ? 1 : perdant; acte = 0; meneur = perdant < 0 ? Math.random() < 0.5 ? 0 : 1 : 1 - perdant;
        if (perdant >= 0) vies[perdant] = 2;
        ambiance = 2 * numero - 1;
        melanger();
        grands = 0;
        for (int k = 0; k < seuils.length; k++) seuils[k] = PV * (0.92 - 0.12 * k + Monde.hasard(-0.04, 0.04));
        for (Virtuose v : bots) v.oublier();
        croises = false; tombeur = chute = acheve = -1; but = ralenti = rafale = 0;
        Arrays.fill(haut, 0); Arrays.fill(vol, -1); Arrays.fill(tombe, 0);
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
        if (franchit(avant, age, 2.3)) { feux = 1; flashs = 1; }
        return pose;
    }
    /** Il vient d'atterrir : accroupi, le temps de se relever. */
    boolean accroupi(int i, double age) { return age < CHUTES[i] + 0.35; }
    private void frapperSol(double x) { fissures.add(new double[] { x, fissures.size() + 1 }); if (fissures.size() > 9) fissures.removeFirst(); ondes.add(new Onde(x, Ring.SOL - 20, t, true)); }

    /* Plusieurs fois par manche, un grand moment réglé d'avance ; le combat attend. */
    /* Dans chacun, un coup qui touche fait baisser la vie ; les autres sont bloqués ou esquivés, et cela se voit et s'entend. */
    enum Echange {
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
        double avant = ecoule();
        rafale -= dt;
        double x = milieu();
        if (echange == Echange.AERIEN) { aerien(c, ring, avant, x); return rafale > 0; }
        if (echange == Echange.CROISEMENT) { croiser(ring, avant); return rafale > 0; }
        if (echange.place) {
            switch (echange) {
                case TACLE -> tacler(c, ring, avant);
                case REBOND -> rebond(c, ring, avant, x);
                case MITRAILLE -> mitraille(c, ring, avant, x);
                case AIR -> enLAir(c, ring, avant, x);
                default -> riposter(c, ring, avant, x);
            }
            if (rafale <= 0) { haut[0] = haut[1] = 0; riposte = -1; }
            return rafale > 0;
        }
        int k = echange == Echange.ESCALADE ? temps(ecoule()) : (int) (ecoule() / BATTEMENT);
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
    private double ecoule() { return echange.duree - rafale; }
    /** L'escalade : combien d'attaques ont déjà eu lieu ; chacune vient plus vite que la précédente. */
    private static int temps(double u) { int k = 0; for (double d = 0.36; u > d && k < 40; k++) { u -= d; d = Math.max(0.065, d * 0.8); } return k; }
    /** Trois coups, un uppercut, il le suit en l'air, trois autres, et il le rabat des deux poings. Chacun son tour : l'auteur change à chaque fois. */
    private void aerien(Combat c, Ring ring, double avant, double x) {
        double u = ecoule();
        int v = 1 - auteur;
        double sens = cote(v), xv = x + sens * 38;
        for (double q : new double[] { 0.12, 0.27, 0.42, 0.95, 1.12, 1.29 }) if (franchit(avant, u, q)) {
            Son.effet("coupPoing");
            ring.eclat(xv + Monde.hasard(-10, 10), Ring.SOL - 115 - haut[v], false);
            secousse = 1; ring.chauffer(0.08);
            blesser(c, v, 2.5);
        }
        if (franchit(avant, u, DECOLLE)) {
            blesser(c, v, 3);
            Son.effet("coupFort"); ondes.add(new Onde(xv, Ring.SOL - 110, t, true));
            impact = IMPACT; ralenti = 0.3; flashs = 1; secousse = 3; coup = 0.1;
        }
        if (franchit(avant, u, 1.42)) ralenti = 0.55;                  // les deux poings en l'air : on a le temps de comprendre
        if (franchit(avant, u, RABAT)) {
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
        double u = ecoule(), e = Monde.borner((u - DEPART) / (ARRIVEE - DEPART), 0, 1);
        if (franchit(avant, u, DEPART)) { Son.effet("esquive"); ondes.add(new Onde(milieu() + cote(sauteur) * 50, Ring.SOL - 10, t, false)); secousse = 1; ring.chauffer(0.15); }
        if (franchit(avant, u, 0.42)) ralenti = 0.3;                   // l'un au-dessus de l'autre
        if (franchit(avant, u, ARRIVEE)) { croises = !croises; frapperSol(milieu() + cote(sauteur) * 50); Son.effet("coupBloque"); secousse = 2; }
        haut[sauteur] = u < ARRIVEE ? 104 * Math.sin(Math.PI * e) : 0;
        for (int i = 0; i < 2; i++) pas[i] = u < ARRIVEE ? 100 * e : 0;
    }
    private String poseCroisee(int i) {
        double u = ecoule();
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
    /** Le temps vient-il de dépasser cet instant ? */
    private static boolean franchit(double avant, double u, double quand) { return avant < quand && u >= quand; }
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
        double u = ecoule(), m = milieu();
        int v = 1 - auteur;
        if (franchit(avant, u, GLISSE)) Son.effet("esquive");
        for (int k = 0; k < 6; k++) if (franchit(avant, u, GLISSE + 0.05 + k * 0.08)) ondes.add(new Onde(m + cote(auteur) * (50 - pas[auteur]), Ring.SOL - 6, t, false));   // la poussière derrière lui
        if (franchit(avant, u, FAUCHE)) { grosCoup(ring, m + cote(v) * 40, Ring.SOL - 22); blesser(c, ring, v, 6, m + cote(v) * 60); }
        if (franchit(avant, u, PASSE)) { croises = !croises; frapperSol(m + cote(v) * 50); Son.effet("coupBloque"); secousse = 2; }
        pas[auteur] = u < PASSE ? 100 * aller(u, GLISSE, PASSE, 0, 1) : 0;
        pas[v] = u < PASSE ? 100 * aller(u, FAUCHE, PASSE, 0, 1) : 0;
        haut[v] = bond(u, FAUCHE, PASSE, 62);
    }
    private void rebond(Combat c, Ring ring, double avant, double x) {
        double u = ecoule(), corde = cordes(1 - auteur);
        int v = 1 - auteur;
        if (franchit(avant, u, 0.18)) { Son.effet("coupFort"); ring.eclat(x + cote(v) * 30, Ring.SOL - 115, true); secousse = 1; ring.chauffer(0.15); blesser(c, v, 4); }
        if (franchit(avant, u, 0.55)) { Son.effet("coupBloque"); secousse = 1; }       // les cordes le renvoient
        if (franchit(avant, u, 1.1)) { grosCoup(ring, x + cote(v) * 30, Ring.SOL - 110); blesser(c, ring, v, 12, x + cote(v) * 38); }
        if (franchit(avant, u, 1.6)) { frapperSol(x + cote(v) * 130); Son.effet("coupBloque"); secousse = 2; }
        pas[v] = u < 0.55 ? aller(u, 0.18, 0.55, 0, corde) : u < 1.1 ? aller(u, 0.68, 1.1, corde, 14) : aller(u, 1.1, 1.6, 14, Math.max(corde, -80));
        pas[auteur] = u < 0.18 ? 12 : u < 0.9 ? 0 : aller(u, 0.95, 1.1, 0, 14);
        haut[v] = bond(u, 1.1, 1.6, 46);
    }
    private void mitraille(Combat c, Ring ring, double avant, double x) {
        double u = ecoule();
        int v = 1 - auteur;
        for (int k = 0; k < 11; k++) if (franchit(avant, u, 0.15 + k * 0.11)) {
            boolean bloque = k % 3 == 0;
            Son.effet(bloque ? "coupBloque" : "coupPoing");
            if (!bloque) blesser(c, v, 2.5);
            ring.eclat(x + cote(v) * 34 + Monde.hasard(-8, 8), Ring.SOL - Monde.hasard(80, 130), !bloque);
            secousse = 0.5; ring.chauffer(0.05);
            but = Monde.borner(but + cote(v) * 8, -MOITIE, MOITIE);
        }
        if (franchit(avant, u, 1.6)) { grosCoup(ring, x + cote(v) * 32, Ring.SOL - 110); blesser(c, ring, v, 6.5, x + cote(v) * 38); }
        if (franchit(avant, u, 2.1)) { frapperSol(x + cote(v) * 80); Son.effet("coupBloque"); secousse = 2; }
        pas[auteur] = 12; pas[v] = u < 1.6 ? 6 * Math.sin(t * 60) : aller(u, 1.6, 2.1, 0, -40);
        haut[v] = bond(u, 1.6, 2.1, 74);
    }
    private void enLAir(Combat c, Ring ring, double avant, double x) {
        double u = ecoule(), h = u < 1.5 ? 88 * Math.sin(Math.PI / 2 * Monde.borner((u - 0.16) / 0.32, 0, 1)) : 88 * (1 - Math.pow(Math.min(1, (u - 1.5) / 0.25), 2));
        if (franchit(avant, u, 0.16)) { Son.effet("esquive"); for (int i = 0; i < 2; i++) ondes.add(new Onde(x + cote(i) * 50, Ring.SOL - 10, t, false)); }
        for (int k = 0; k < 6; k++) if (franchit(avant, u, 0.5 + k * 0.14)) { Son.effet("coupPoing"); blesser(c, 1 - k % 2, 2.5); ring.eclat(x + Monde.hasard(-12, 12), Ring.SOL - 110 - h, k % 3 == 2); secousse = 0.8; ring.chauffer(0.07); }
        if (franchit(avant, u, 1.38)) { grosCoup(ring, x, Ring.SOL - 110 - h); for (int i = 0; i < 2; i++) blesser(c, ring, i, 5, x + cote(i) * 40); }
        if (franchit(avant, u, 1.75)) { for (int i = 0; i < 2; i++) frapperSol(x + cote(i) * 120); Son.effet("coupBloque"); secousse = 2; }
        haut[0] = haut[1] = h;
        pas[0] = pas[1] = u < 0.5 ? aller(u, 0.16, 0.5, 0, 10) : u < 1.38 ? 10 : aller(u, 1.38, 1.75, 10, -72);
    }
    /** Il arrête le dernier poing, puis il rend tout, jusqu'aux cordes. */
    private void riposter(Combat c, Ring ring, double avant, double x) {
        double u = ecoule();
        int v = 1 - auteur;
        if (franchit(avant, u, 0.12)) { Son.effet("coupBloque"); ring.eclat(x + cote(auteur) * 20, Ring.SOL - 112, true); ralenti = 0.5; secousse = 2; feux = 1; flashs = 0.8; Son.effet("pouvoirPret"); c.b[auteur].pv = Math.max(c.b[auteur].pv, SECOND_SOUFFLE); }
        if (franchit(avant, u, 0.45) && c.b[v].pv < Echange.RIPOSTE.cout + RESTE) { rafale = echange.duree - 1.3; return; }   // l'autre est trop bas pour tout prendre : un seul coup, le gros
        for (int k = 0; k < 7; k++) if (franchit(avant, u, 0.5 + k * 0.12)) { blesser(c, v, 3.5); Son.effet(k % 3 == 2 ? "coupFort" : "coupPoing"); ring.eclat(x + cote(v) * 34 + Monde.hasard(-8, 8), Ring.SOL - Monde.hasard(80, 130), k % 3 == 2); secousse = 0.8; ring.chauffer(0.08); but = Monde.borner(but + cote(v) * 6, -MOITIE, MOITIE); }
        if (franchit(avant, u, 1.6)) { grosCoup(ring, x + cote(v) * 32, Ring.SOL - 112); Son.effet("explosion"); ralenti = 0.5; blesser(c, ring, v, Math.min(11.5, Math.max(3, c.b[v].pv / 2)), x + cote(v) * 38); }
        if (franchit(avant, u, 1.95)) { Son.effet("coupBloque"); secousse = 2; }
        pas[auteur] = u < 0.5 ? 0 : 13;
        pas[v] = u < 0.45 ? 13 : u < 1.6 ? 5 * Math.sin(t * 60) : u < 1.95 ? aller(u, 1.6, 1.95, 0, cordes(v)) : aller(u, 2.1, 2.5, cordes(v), Math.max(cordes(v), -60));
        haut[v] = bond(u, 1.6, 1.95, 26);
        if (rafale <= 0) { for (Virtuose b : bots) b.oublier(); acte = Math.max(acte, 1); if (acte == 1) meneur = auteur; }
    }
    private String poseReglee(int i) {
        double u = ecoule();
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
        boolean tacle = Math.random() < 0.5;                            // lequel des deux vient en premier
        ordre.add(Math.random() < 0.5 ? 3 : 4, tacle ? Echange.CROISEMENT : Echange.TACLE);
        ordre.add(1, tacle ? Echange.TACLE : Echange.CROISEMENT);
    }
    /** Qui a le dessus, et jusqu'à quand. */
    private void scenario(Combat c) {
        double ecart = c.b[meneur].pv - c.b[1 - meneur].pv;
        if (acte == 0 && ecart >= RETARD) { acte = 1; meneur = 1 - meneur; }
        else if (acte == 1 && ecart >= AVANCE) acte = 2;
        for (int i = 0; i < 2; i++) bots[i].forme = acte < 2 ? i == meneur ? DOMINE : -DOMINE : porte < 0 ? 0 : i == porte ? PORTE : -PORTE;
    }
    /** Là où ils se battent. */
    double milieu() { return Monde.largeur / 2 + centre; }
    /** -1 : à gauche ; 1 : à droite. */
    public int cote(int i) { return i == 0 != croises ? -1 : 1; }
    private String poseAerienne(int i) {
        double u = ecoule();
        if (i == auteur) return u < DECOLLE - 0.06 ? (int) (u / 0.15) % 2 == 0 ? "jab2" : "direct2" : u < 0.72 ? "uppercut3" : u < 0.92 ? "saut2" : u < 1.42 ? (int) (u / 0.17) % 2 == 0 ? "saut3" : "saut2" : u < 1.66 ? "marteau1" : u < 1.98 ? "marteau2" : "retombe";
        return u < 0.12 ? "bloc" : u < DECOLLE ? "touche" : u < RABAT ? "envol" : u < 2.2 ? "chute2" : "accroupi";
    }
    /** De 0 à 1 : ce que leur bras de fer a accumulé. */
    double force() { return echange == Echange.LUTTE && rafale > 0 ? 1 - rafale / echange.duree : 0; }

    /* Dans la dernière manche, celui qu'on croit K.-O. se relève une fois sur deux, et jamais deux fois. */
    boolean compte() { return tombeur >= 0; }
    /** Rend true tant qu'il est à terre : le combat attend. */
    boolean compte(Combat c, Ring ring, double dt) {
        if (tombeur < 0) {
            if (chute < 0 || c.vainqueur() != 1 - chute) return false;
            tombeur = chute; chute = -1; releve[tombeur] = true; ausol = 0;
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
        if (franchit(avant, ausol, GENOU)) Son.effet("pouvoirPret");
        if (ausol < DEBOUT) return true;
        lui.pv = SOUFFLE; lui.jauge = Combat.JAUGE; lui.souffle = autre.souffle = 1;
        c.fini = false;
        frapperSol(milieu() + cote(tombeur) * 50);
        impact = IMPACT; feux = 1; flashs = 1.2; ralenti = 0.5; pas[1 - tombeur] = -78;
        tombeur = -1; melanger(); grands = Math.min(grands, 3); acte = 2;
        for (Virtuose v : bots) v.oublier();
        Son.reprendre(MUSIQUE, EXPLOSION);
        Son.effet("explosion"); Son.effet("foule"); ring.chauffer(1);
        return true;
    }

    /* Le coup qui aurait tout fini ne touche personne : leurs poings se rencontrent, et tout se joue sur ce dernier échange. Rien ne dit d'avance qui l'aura. */
    /** Ce coup allait-il finir la dernière manche ? Une fois sur deux, le dernier échange commence à sa place ; sinon il porte, et celui qui tombe se relèvera. */
    boolean dernier(Combat c, int qui, int degats) {
        if (finale >= 0) return true;
        if (!belle || c.b[qui].pv > degats || vies[qui] > 0 || increvable(qui)) return false;
        boolean oblige = tenace && qui == 1;
        if (!releve[qui] && (oblige || Math.random() < 0.5)) { chute = qui; return false; }
        finale = 0; riposte = -1; Arrays.fill(sursis, 0);
        elu = tenace || Math.random() < 0.5 ? 1 : 0;
        return true;
    }
    /** Le Sergent, quand il ne peut pas perdre : il ne tombe que s'il peut encore se relever. */
    private boolean increvable(int qui) { return tenace && qui == 1 && (releve[1] || !belle); }
    boolean finale() { return finale >= 0; }
    /** Rend true tant que dure leur dernier échange ; ensuite, le perdant tombe. */
    boolean finale(Combat c, Ring ring, double dt) {
        int v = elu;
        if (finale == 0) {                                              // poing contre poing : le choc les renvoie tous les deux
            paroles.taire(); Son.couper("foule"); but = 0; chute = -1;
            Son.effet("coupFort"); Son.effet("coupBloque");
            ring.eclat(milieu(), Ring.SOL - 110, true); ondes.add(new Onde(milieu(), Ring.SOL - 110, t, true));
            impact = IMPACT; ralenti = 0.4; flashs = 1; feux = 1; secousse = 3;
        }
        double avant = finale;
        finale += dt;
        Son.retenir(0.25);
        if (finale > RECUL && finale < CROISE && (int) (finale * 14) != (int) (avant * 14)) secousse = 0.2 + 0.8 * etape(RECUL, CROISE);
        for (Combat.Boxeur q : c.b) { poser(q); q.age += dt; }
        if (franchit(avant, finale, RECUL)) Son.effet("pouvoirPret");
        if (franchit(avant, finale, CHARGE)) { Son.effet("esquive"); for (int i = 0; i < 2; i++) ondes.add(new Onde(milieu() + cote(i) * 215, Ring.SOL - 10, t, false)); }
        if (franchit(avant, finale, ARME)) ralenti = 0.7;              // suspendus, le poing armé ; puis le temps rattrape son retard
        if (franchit(avant, finale, CROISE)) { Son.effet("coupFort"); secousse = 6; }
        if (finale >= CROISE && finale < ECLAIR) {                      // poing contre poing, aucun ne cède
            double y = Ring.SOL - 99 - SAUT, x = milieu();
            if (avant < CROISE) { ondes.add(new Onde(x, y, t, true)); flashs = 1; coup = 0.12; ring.eclat(x, y, true); }
            else if ((int) (finale * 20) != (int) (avant * 20)) { ring.eclat(x + Monde.hasard(-12, 12), y + Monde.hasard(-12, 12), false); secousse = 1; }
        }
        if (finale >= ECLAIR) blanc = 1;                                // personne ne voit qui a touché
        if (finale < VERDICT) return true;
        finale = -1;
        Combat.Boxeur gagnant = c.b[v], perdant = c.b[1 - v];
        c.fini = true; gagnant.pv = Math.max(1, gagnant.pv); perdant.pv = 0;
        gagnant.etat = Combat.Etat.FRAPPE; gagnant.coup = Combat.Coup.LOURD; gagnant.age = gagnant.coup.impact; gagnant.duree = gagnant.age + 0.9;
        perdant.etat = Combat.Etat.KO; perdant.age = perdant.duree = 0;
        acheve = v; secousse = 6;
        tombe[v] = 16; vol[1 - v] = 0.06;                             // il part de là où il était
        but = Monde.borner(centre - cote(v) * 60, -MOITIE, MOITIE);
        ondes.add(new Onde(milieu(), Ring.SOL - 130, t, true));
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
        if (finale >= 0) return finale < CHOC ? "direct2" : finale < 0.35 ? "etourdi" : finale < RECUL ? "redresse" : finale < CHARGE ? "accroupi" : finale < ARME ? "saut1" : finale < FRAPPE ? "saut2" : "choc";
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
        if (increvable(qui)) vies[qui] = Math.max(1, vies[qui]);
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
        impact = Math.max(0, impact - dt); flashs = Math.max(0, flashs - dt); feux = Math.max(0, feux - dt);
        chaleur += (ambiance / 6.0 - chaleur) * Math.min(1, dt * 2);
        attise += (Math.min(1, feux * 2.5) - attise) * Math.min(1, dt * 9);
        for (int i = 0; i < 2; i++) if (vol[i] >= 0 && (vol[i] += q) > 0.62) { vol[i] = -1; frapperSol(milieu() + cote(i) * 60); }
        centre += (but - centre) * Math.min(1, q * 7);
        for (int i = 0; i < 2; i++) {                                   // un pas en arrière entre deux échanges ; ils se rejoignent pour frapper
            if (finale < 0 && tombe[i] > 0) tombe[i] = Math.max(0, tombe[i] - 150 * q);
            if (finale >= 0) { double e = etape(CHARGE, CROISE); pas[i] = finale < CHARGE ? pas[i] + (CORDES - pas[i]) * Math.min(1, q * 7) + (finale > RECUL ? Math.sin(t * 55 + i) : 0) : CORDES + (CONTACT - CORDES) * e + (finale > CROISE ? 1.5 * Math.sin(t * 70) * cote(i) : 0); continue; }
            if (c.b[i].etat == Combat.Etat.KO) { pas[i] += (-46 - pas[i]) * Math.min(1, q * 6); continue; }   // il part dans les cordes
            if (rafale > 0 && echange.place) continue;
            if (rafale > 0) { pas[i] = switch (echange) { case LUTTE -> -13; case RAFALE -> 12; case ESCALADE -> sonTour(i) ? 14 : -8; default -> i == auteur ? 6 : 2; } + (echange == Echange.AERIEN ? 0 : 3) * Math.sin(t * 60 + i); continue; }
            boolean calme = c.b[i].etat == Combat.Etat.REPOS && c.b[1 - i].etat != Combat.Etat.FRAPPE;
            pas[i] += ((calme ? -16 - 9 * Math.sin(t * 5 + i * 2) : 0) - pas[i]) * Math.min(1, q * (calme ? 6 : 16));
        }
        ondes.removeIf(o -> t - o.ne > 0.45);
        return q;
    }
    private boolean sonTour(int i) { return Math.max(0, coupRafale) % 2 == i; }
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
    /** Le match est gagné : la série du zombie continue, ou s'arrête. */
    void gagne(int qui) { Sauvegarde.ecrire(SERIE, qui == 0 ? Math.min(LIMITE, Sauvegarde.nombre(SERIE, 0) + 1) : 0); }
    void fini() { ralenti = 1.3; coup = 0.15; feux = 1.4; flashs = 1.6; if (acheve < 0) impact = IMPACT; }
}
