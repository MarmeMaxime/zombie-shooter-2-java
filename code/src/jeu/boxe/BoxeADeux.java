package jeu.boxe;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;
import jeu.base.Confort;
import jeu.base.Dessin;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Campagne;
import jeu.campagne.regles.Regle;
import jeu.commandes.Commande;
import jeu.commandes.CommandeBoxe;
import jeu.commandes.Manette;
import jeu.modes.Duo;
import jeu.partie.Partie;
import jeu.partie.Triche;
import jeu.persos.Celeste;
import jeu.persos.Joueur;
import jeu.persos.Prototype;
import jeu.persos.Tenue;
import jeu.persos.Tirs;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** La boxe sur le ring de Gégé, à deux ou en solo contre un Bot : les règles sont dans Combat, ici les manches, ce qu'on voit et ce qu'on entend. Le championnat et la leçon s'en servent aussi. */
public class BoxeADeux extends Duo implements Combat.Suites {
    static final int POUR_GAGNER = 2;
    public static final String[] SOLO = { "TOI", "BOT" };
    static final double ECH = 2.25, ECART = 50;
    private static final double SOL = Ring.SOL, ANNONCE = 1.5, APRES = 2.8;
    private enum Phase { ENTREE, ANNONCE, COMBAT, APRES, FINI }

    private final Parfait parfait = new Parfait();
    private final DuelSpectacle duel = new DuelSpectacle(new ParolesDuel(this));   // le zombie et le Sergent, quand ils se rencontrent
    private final Combat.Adversaire bot;   // celui d'en face, ou null à deux
    public final List<Pugiliste> coins;           // qui boxe, de chaque côté
    private Tenue[] tenues;                // celle de chacun, pour tout le combat
    final int[] victoires;                 // les combats gagnés, tant qu'on enchaîne les revanches
    public final int[] manches = new int[2];
    private final int[] coups = new int[2], esquives = new int[2], contres = new int[2];
    private final Regle regle = new Regle() { @Override public boolean toutSeule() { return true; } @Override public String hud() { return ""; } };
    private final double[] axeAvant = new double[2];
    private final boolean[] tirAvant = new boolean[2];
    Ring ring;
    public Combat combat;
    private Phase phase = Phase.ANNONCE;
    private int numero = 1;
    private double t, age, arret, choc;
    boolean propre = true;                 // aucune triche depuis le début
    private Combat.Coup dernier;           // le dernier coup du premier boxeur à avoir porté
    private int cogneur;                   // celui qui vient de placer son uppercut

    public BoxeADeux(List<Pugiliste> coins) { this(coins, new int[2], false, null); }
    BoxeADeux(List<Pugiliste> coins, int[] victoires, boolean hardcore, Combat.Adversaire bot) { super(Pugiliste.persos(coins), hardcore, false); this.coins = List.copyOf(coins); this.victoires = victoires; this.bot = bot; }
    public static BoxeADeux solo(List<Pugiliste> coins, boolean hardcore) { return new BoxeADeux(coins, new int[2], hardcore, coins.get(1).bot(hardcore)); }
    public boolean solo() { return bot != null; }
    /** Celui qui tient le côté gauche quand personne ne joue, ou null. */
    Combat.Adversaire aGauche() { return null; }
    boolean spectateur() { return aGauche() != null; }
    /** Un vrai combat, avec ses manches ; sinon, on apprend. */
    public boolean enMatch() { return true; }
    /** Ses beaux gestes comptent-ils pour les succès ? */
    boolean compte() { return true; }
    /** Combien de temps on regarde celui qui est tombé. */
    double apres() { return APRES; }
    /** Une manche va commencer. */
    void mancheCommence(int numero) { }
    /* Ce qui se passe avant la première manche, quand il y a quelque chose. */
    boolean entree() { return false; }
    /** Rend true quand le combat peut commencer. */
    boolean entre(double dt) { return true; }
    boolean present(int i) { return true; }
    /** De combien il s'approche du milieu. */
    double decalage(int i) { return 0; }
    /** Ce qu'il porte en plus ; (x, y) : le coin de sa toile. */
    void parer(Graphics2D g, int i, double x, double y) { }
    void decorer(Graphics2D g) { }
    /** Le vainqueur vient d'être connu. */
    void combatFini() { if (vainqueur() == 0 && dernier == Combat.Coup.UPPERCUT) compter("boxe.uppercuts", false); }
    /** Pour les succès : contre un bot seulement, et sans triche. « record » : c'est le plus grand nombre qui compte. */
    private void compter(String quoi, boolean record) {
        if (!solo() || !enMatch() || !compte() || !propre) return;
        if (record) Progres.auMoins(quoi, esquives[0]); else Progres.plus(quoi, 1);
        Progres.verifierSucces();
    }
    /** Pour les statistiques : ses vrais combats, quand c'est bien le joueur qui boxe. Une manche finit toujours par un K.-O. */
    private void retenir(int manche) {
        if (!solo() || !enMatch() || !compte() || !propre || spectateur() || remplace()) return;
        if (manche == 0) Progres.plus("boxe.ko", 1);
        if (vainqueur() >= 0) Progres.plus(vainqueur() == 0 ? "boxe.gagnes" : "boxe.perdus", 1);
        Sauvegarde.sauver();
    }
    /** Où est gardée la tenue choisie pour ce coin ; null : celle du vestiaire. */
    String garderobe(int i) { return cle(solo()); }
    final Tenue tenue(int i) {
        if (tenues == null) tenues = new Tenue[] { Garderobe.tenue(garderobe(0), 0, coins.get(0)), Garderobe.tenue(garderobe(1), 1, coins.get(1)) };
        return tenues[i];
    }
    /** Comment s'appelle ce côté du ring. */
    public String nom(int i) { return solo() ? SOLO[i] : "JOUEUR " + (i + 1); }

    /** La boxe s'ouvre en réussissant « Le Ring » ; avant, rien dans le jeu n'en parle. */
    public static boolean possible() { return Campagne.passee("c2m4"); }
    public static String cle(boolean solo) { return solo ? "boxe.solo" : "boxe.persos"; }
    /** Les deux boxeurs choisis, gardés d'une fois sur l'autre. */
    public static List<Pugiliste> boxeurs(boolean solo) {
        List<Pugiliste> l = boxeurs(cle(solo), Pugiliste.disponibles());
        if (solo && Sauvegarde.lire(cle(true), "").isEmpty() && Pugiliste.disponibles().contains(Pugiliste.BRUTUS)) l.set(1, Pugiliste.BRUTUS);   // (rien de choisi : pas le plus dur pour commencer)
        return l;
    }
    static List<Pugiliste> boxeurs(String cle, List<Pugiliste> camp) {
        List<Pugiliste> l = new java.util.ArrayList<>();
        for (String n : Sauvegarde.lire(cle, "").split(",")) for (Pugiliste q : camp) if (q.name().equals(n) && l.size() < 2) l.add(q);
        while (l.size() < 2) l.add(camp.getFirst());
        return l;
    }
    public static boolean choix() { return Pugiliste.disponibles().size() > 1; }
    public static void choisir(boolean solo, int joueur, int sens) { choisir(cle(solo), Pugiliste.disponibles(), joueur, sens); }
    static void choisir(String cle, List<Pugiliste> camp, int joueur, int sens) {
        List<Pugiliste> l = cle.equals(cle(true)) ? boxeurs(true) : boxeurs(cle, camp);
        l.set(joueur, camp.get(Math.floorMod(camp.indexOf(l.get(joueur)) + sens, camp.size())));
        Sauvegarde.ecrire(cle, l.get(0).name() + "," + l.get(1).name());
    }

    @Override public BoxeADeux nouveau() { return new BoxeADeux(coins, victoires, hardcore, solo() ? coins.get(1).bot(hardcore) : null); }
    @Override public Duo avec(boolean hardcore) { return solo() ? solo(coins, hardcore) : nouveau(); }
    @Override public String musique() { return duel() ? DuelSpectacle.MUSIQUE : hardcore ? "hardcore" : "normal"; }
    @Override public String decor() { return "arene"; }
    @Override public Regle regle() { return regle; }
    @Override public boolean sansRecompense() { return true; }
    @Override public boolean sansAchat() { return true; }
    @Override public boolean train() { return false; }
    @Override public void garder() { }
    @Override public String record() { return ""; }
    @Override public void demarrer() {
        if (zombie(0) && remplace() && !Triche.actives()) { Progres.auMoins("boxe.zombie", 1); Progres.verifierSucces(); }
        p.suivi.actif = false; ring = new Ring(); if (!entree()) { manche(0, 0); return; } combat = new Combat(this, 0, 0); passer(Phase.ENTREE); }
    @Override public BufferedImage tete(int i) { return coins.get(i).orateur().visage(tenue(i)); }

    public Combat combat() { return combat; }
    public boolean enCombat() { return phase == Phase.COMBAT; }
    public int victoires(int i) { return victoires[i]; }
    public int vainqueur() { return manches[0] >= POUR_GAGNER ? 0 : manches[1] >= POUR_GAGNER ? 1 : -1; }
    public int coups(int i) { return coups[i]; }
    public int esquives(int i) { return esquives[i]; }
    public int contres(int i) { return contres[i]; }
    @Override public String titreFin() { return !solo() ? "JOUEUR " + (vainqueur() + 1) + " GAGNE !" : vainqueur() == 0 ? "TU GAGNES !" : "LE BOT GAGNE !"; }

    private void passer(Phase q) { phase = q; age = 0; }
    /** Chacun garde sa jauge d'une manche à l'autre. */
    private void manche(double jauge1, double jauge2) {
        combat = duel() ? new Combat(this, jauge1, jauge2, DuelSpectacle.PV, DuelSpectacle.FORCE) : new Combat(this, jauge1, jauge2);
        for (int i = 0; i < 2; i++) combat.b[i].solide = coins.get(i) == Pugiliste.GEGE && !zombie(i);
        if (bot != null) bot.oublier();
        parfait.oublier();
        duel.oublier(numero, manches);
        if (spectateur()) aGauche().oublier();
        if (!enMatch()) { passer(Phase.COMBAT); return; }
        mancheCommence(numero);
        if (duel() && numero == 1) duel.paroles.ensemble(ParolesDuel.Moment.ENTREE);
        else if (duel() && manches[0] + manches[1] == 2) duel.paroles.ensemble(ParolesDuel.Moment.DERNIERE);
        else if (duel() && numero == 2) duel.paroles.ensemble(ParolesDuel.Moment.DEUXIEME);
        passer(Phase.ANNONCE);
        if (!arrive()) ring.mot("MANCHE " + numero, Monde.largeur / 2, 190, "#ffd060", 26, ANNONCE - 0.1);
    }

    /* ---------- Les commandes ---------- */
    public static String action(Commande c) {
        return switch (c) { case HAUT -> "Esquiver"; case BAS -> "Se garder"; case TIR -> "Coup rapide"; case VIE -> "Coup lourd"; default -> "Uppercut"; };
    }
    public static final Commande[] ACTIONS = { Commande.TIR, Commande.VIE, Commande.HAUT, Commande.BAS, Commande.POUVOIR };
    /** Un appui est un ordre ; la garde, elle, se tient (Joueur.bas). */
    @Override public boolean commande(Joueur j, Commande c, boolean appui) {
        if (c == Commande.BAS) return false;
        if (appui && phase == Phase.COMBAT && !remplace() && !spectateur()) combat.ordonner(p.joueurs.indexOf(j), switch (c) {
            case HAUT -> Combat.Ordre.ESQUIVE; case TIR -> Combat.Ordre.RAPIDE; case VIE -> Combat.Ordre.LOURD; default -> Combat.Ordre.UPPERCUT; });
        return true;
    }
    /** La manette n'a pas d'appuis pour le stick et la gâchette : on regarde quand ils bougent. */
    private void manette(int i) {
        Joueur j = p.joueurs.get(i);
        if (j.axe < -0.5 && axeAvant[i] >= -0.5) commande(j, Commande.HAUT, true);
        if (j.tirManette && !tirAvant[i]) commande(j, Commande.TIR, true);
        axeAvant[i] = j.axe;
        tirAvant[i] = j.tirManette;
        combat.b[i].garde = j.bas || j.axe > 0.5;
    }

    /** La peau du zombie Boxeur : seulement sur le ring et sur le boxeur du joueur, en solo ; les menus et la fin ne la montrent pas. */
    private boolean zombie(int i) { return i == 0 && Parfait.peau && solo() && (!spectateur() || remplace()); }
    /** Celui dont l'uppercut a les effets ; le zombie cogne comme Brutus. */
    private Pugiliste effets() { return zombie(cogneur) ? Pugiliste.BRUTUS : coins.get(cogneur); }

    /** Le bot parfait tient les gants du joueur : en solo, jamais à l'entraînement. */
    boolean remplace() { return Parfait.actif && solo() && enMatch(); }
    /** Le vrai zombie Boxeur, avec le bot parfait, contre le Sergent : lui seul sait boxer aussi bien que lui. */
    boolean duel() { return zombie(0) && remplace() && coins.get(1) == Pugiliste.SERGENT; }
    /** Leur entrée, avant la première manche ; le Sergent a déjà la sienne quand on vient le défier. */
    private boolean arrive() { return duel() && numero == 1 && !entree(); }
    @Override public double dureeSousTitre() { return duel() && duel.paroles.enCours() ? ParolesDuel.DUREE : super.dureeSousTitre(); }
    private int humains() { return spectateur() ? 0 : solo() ? 1 : 2; }

    /* ---------- Le déroulement ---------- */
    @Override public void maj(double dt) {
        propre &= !Triche.actives();
        majSousTitre(dt);
        if (duel()) { duel.paroles.maj(dt); dt = duel.temps(combat, dt); double s = duel.secousse(); if (s > 1) p.secouer(s, 0.22); if (s > 0) { Manette.vibrer(Math.min(1, s / 6), 120); } }
        t += dt;
        age += dt;
        choc = Math.max(0, choc - dt);
        for (int i = 0; i < humains(); i++) manette(i);
        ring.maj(dt);
        switch (phase) {
            case ENTREE -> { if (entre(dt)) manche(0, 0); }
            case ANNONCE -> {
                if (arrive()) {
                    if (duel.entrer(age - dt, age)) { p.secouer(4, 0.25); Son.effet("explosion"); ring.chauffer(0.5); }
                    if (age - dt < 1.9 && age >= 1.9) ring.mot("MANCHE 1", Monde.largeur / 2, 190, "#ffd060", 26, 1.4);
                }
                if (age < (arrive() ? DuelSpectacle.ENTREE : ANNONCE)) return;
                passer(Phase.COMBAT);
                Son.effet("cloche");
                ring.mot("COMBAT !", Monde.largeur / 2, 190, "#ffd060", 26, 0.9);
            }
            case COMBAT -> {
                if ((arret -= dt) > 0) return;     // un gros coup fige tout un instant
                if (duel.compte()) { if (duel.compte(combat, ring, dt) && !duel.compte()) p.secouer(5, 0.25); return; }
                if (duel.finale()) { if (!duel.finale(combat, ring, dt)) finManche(); return; }
                if (duel()) {
                    if (duel.rafale(combat, ring, dt)) return;
                    duel.jouer(combat, dt);
                }
                else {
                    if (bot != null) bot.jouer(combat, 1, dt);
                    if (remplace()) parfait.jouer(combat, 0, dt); else if (spectateur()) aGauche().jouer(combat, 0, dt);
                }
                combat.maj(dt);
                if (combat.fini && !(duel() && (duel.finale() || duel.compte(combat, ring, 0)))) finManche();
            }
            case APRES -> {
                combat.maj(dt);
                if (age < (duel() && vainqueur() >= 0 ? Math.max(apres(), 2 * ParolesDuel.DUREE) : apres())) return;   // le temps de se dire au revoir
                if (vainqueur() < 0) { numero++; manche(combat.b[0].jauge, combat.b[1].jauge); return; }
                victoires[vainqueur()]++;
                passer(Phase.FINI);
                p.enCours = false;
            }
            case FINI -> { }
        }
    }
    private void finManche() {
        int v = combat.vainqueur();
        if (v >= 0) manches[v]++;
        retenir(v);
        if (vainqueur() >= 0) combatFini();
        if (duel()) { duel.fini(); if (vainqueur() >= 0) { duel.gagne(vainqueur()); duel.paroles.finir(vainqueur()); } }
        if (duel() && propre && vainqueur() == 1) { Progres.auMoins("boxe.zombieBattu", 1); Progres.verifierSucces(); }
        passer(Phase.APRES);
        Son.effet("cloche");
        Son.effet("foule");
        ring.chauffer(1);
        ring.mot(v < 0 ? "DOUBLE K.-O. !" : "K.-O. !", Monde.largeur / 2, duel() ? 200 : 245, v < 0 ? "#ffffff" : COULEURS[v], 30, APRES - 0.3);
        if (v < 0) ring.mot("La manche est à refaire", Monde.largeur / 2, 271, "#ffffff", 13, APRES - 0.3);
    }

    /* ---------- Ce que donne un coup ---------- */
    /** Où est sa tête : à gauche pour le premier, à droite pour le second. */
    private double visage(int i) { return Monde.largeur / 2 + cote(i) * (ECART - 6); }
    /** Au même endroit, là où ils ont glissé pendant le duel. */
    private double ici(int i) { return visage(i) + (duel() ? duel.centre : 0); }
    /** -1 : à gauche ; 1 : à droite. Le zombie et le Sergent échangent parfois leurs places ; leurs jauges, elles, ne bougent pas. */
    private int cote(int i) { return duel() ? duel.cote(i) : i == 0 ? -1 : 1; }
    @Override public void lance(int qui, Combat.Ordre o) {
        if (o == Combat.Ordre.ESQUIVE) Son.effet("esquive");
        if (o == Combat.Ordre.UPPERCUT) Son.effet("pouvoirPret");
    }
    @Override public void touche(int qui, Combat.Coup c, int degats, boolean contre) {
        boolean gros = contre || c != Combat.Coup.RAPIDE;
        double x = ici(qui), y = SOL - 122;
        coups[1 - qui]++;
        if (qui == 1) dernier = c;
        arret = Math.max(arret, c == Combat.Coup.UPPERCUT ? 0.12 : gros ? 0.07 : 0);
        if (duel() && duel.touche(qui, c, contre, x, y)) ring.chauffer(0.4);
        Son.effet(gros ? "coupFort" : "coupPoing");
        Manette.vibrer(gros ? 1 : 0.5, 120);
        ring.eclat(x, y, gros);
        ring.mot("-" + degats, x + cote(qui) * 26, y - 6, contre ? "#ffd060" : "#ffffff", gros ? 17 : 13, 0.9);
        if (contre) { contres[1 - qui]++; ring.mot("CONTRE !", x, y - 40, "#ffd060", 16, 1); }
        ring.chauffer(gros ? 0.25 : 0.08);
        if (gros && !duel()) p.secouer(c == Combat.Coup.UPPERCUT ? 4 : 2);
        if (c == Combat.Coup.UPPERCUT) { choc = 0.5; cogneur = 1 - qui; if (effets() == Pugiliste.MIRA) Son.effet(teto() ? "artifice" : "explosion"); if (effets() == Pugiliste.LASSIE) Son.effet("foudreImpact"); if (!contre) ring.mot("UPPERCUT !", x, y - 40, "#ffb040", 16, 1); }
    }
    @Override public double marge() { return duel() ? DuelSpectacle.RESTE : 0; }
    @Override public boolean sauve(int qui, Combat.Coup c) { return duel() && duel.sauve(qui); }
    @Override public boolean intouchable(int qui, Combat.Coup c, int degats) { return duel() && (duel.intouchable(qui) || (c == Combat.Coup.RAPIDE ? combat.b[qui].pv <= degats + marge() : duel.dernier(combat, qui, degats))); }   // seul un gros coup finit quelqu'un
    @Override public void bloque(int qui) {
        if (duel.finale()) return;                                     // (ce coup ouvre leur dernier échange)
        Son.effet("coupBloque");
        ring.mot("BLOQUÉ", ici(qui) + cote(qui) * 10, SOL - 140, "#b8b8c0", 11, 0.6);
    }
    @Override public void casse(int qui) {
        Son.effet("coupFort");
        ring.mot("GARDE CASSÉE !", ici(qui) + cote(qui) * 20, SOL - 162, "#ff6a5a", 15, 1);
        ring.chauffer(0.2);
    }
    @Override public void feinte(int qui) {
        if (qui == 0) compter("boxe.feintes", false);
        Son.effet("esquive");
        ring.mot("FEINTE", ici(qui) + cote(qui) * 10, SOL - 150, "#b8b8c0", 11, 0.6);
    }
    @Override public void esquive(int qui, Combat.Coup c) {
        if (duel.finale()) return;
        esquives[qui]++;
        if (qui == 0) compter("boxe.esquives", true);
        ring.mot("ESQUIVÉ !", ici(qui) + cote(qui) * 40, SOL - 140, "#7aff9a", 14, 0.8);
        ring.chauffer(0.12);
        if (duel()) duel.esquive(qui, c);
    }

    /* ---------- Dessin ---------- */
    private static final double CHUTE = 0.3;     // le temps de tomber
    private static final String ZOMBIE = "monstres/boxeur/boxe/";
    private BufferedImage image(Combat.Boxeur q, String d) {
        boolean avant = q.etat == Combat.Etat.FRAPPE && q.age < q.coup.impact, net = Images.existe(d + "bloc");   // net : un geste, une silhouette (sinon, celles du combat contre Gégé)
        String nom = switch (q.etat) {
            case FRAPPE -> switch (q.coup) {
                case RAPIDE -> (q.droite ? "jab" : "direct") + (avant ? 1 : q.age < q.coup.impact + 0.1 ? 2 : 1);
                case LOURD -> avant ? q.age < q.coup.impact - 0.08 ? net ? q.age < 0.2 ? "arme" : "arme2" : "uppercut1" : "direct1" : q.age < q.coup.impact + 0.16 ? "direct2" : net ? "retour" : "direct1";
                case UPPERCUT -> avant ? q.age < q.coup.impact - 0.08 ? net ? "accroupi" : "uppercut1" : "uppercut2" : net && q.age > q.coup.impact + 0.2 ? "retombe" : "uppercut3";
            };
            case GARDE -> net ? "bloc" : "esquive2";
            case ESQUIVE -> net ? "penche" : q.age < 0.05 ? "esquive1" : "esquive2";
            case DECOUVERT -> net ? "redresse" : "touche";
            case OUVERT -> net ? "etourdi" : "touche";
            case SONNE -> "touche";
            case KO -> !net || q.age > CHUTE || !Images.existe(d + "chute1") ? "ko" : q.age < CHUTE * 0.4 ? "chute1" : "chute2";
            case VICTOIRE -> "victoire";
            case REPOS -> "garde" + (1 + (int) (t * 6) % 4);
        };
        return Images.une(Images.existe(d + nom) ? d + nom : d + nom + (1 + (int) (t * 5) % 2));   // Gégé souffle et rugit en deux images
    }
    /** Un boxeur dans la tenue qu'il porte, sur sa toile de 80 sur 80 : filtre et armure qui brille compris. */
    static void habille(Graphics2D g, Tenue tenue, BufferedImage img, boolean debout, double x, double y, double l, double h, double t) {
        boolean prototype = tenue != null && tenue.id().equals("soldat_prototype"), celeste = tenue != null && tenue.id().equals("lassie_celeste");
        AffineTransform droit = g.getTransform();
        g.translate(x, y);
        g.scale(1, h / l);                                             // (quand il se baisse, ses lumières se tassent avec lui)
        if (celeste) Celeste.etoileFilante(g, l * 3 / 80, l * 8 / 80, l * 64 / 80, t);
        BufferedImage f = prototype ? Prototype.charger(img, t * 0.8, 0) : celeste && debout ? Celeste.onduler(img, t) : Tenue.filtrer(tenue, img, t);
        Dessin.image(g, f, 0, 0, l, l);
        if (prototype) Prototype.visiere(g, img, 0, 0, l, t, 0);
        if (celeste) Tenue.etoiles(g, f, 0, 0, l, 0, t);
        g.setTransform(droit);
    }
    /** Sa garde, dans un menu. */
    public static void enGarde(Graphics2D g, Pugiliste q, Tenue tenue, double x, double y, double cote, double t) {
        BufferedImage img = Images.une(q.dossier(tenue) + "garde1");
        double e = cote / 80, plus = img.getWidth() - 80;                 // une toile plus grande déborde sur les côtés et vers le haut
        habille(g, tenue, img, true, x - plus / 2 * e, y - plus * e, (80 + plus) * e, (80 + plus) * e, t);
    }
    /** De combien il s'avance (ou recule, en négatif) vers l'autre. */
    private static double elan(Combat.Boxeur q) {
        return switch (q.etat) {
            case FRAPPE -> {
                double recul = q.coup == Combat.Coup.RAPIDE ? -5 : q.coup == Combat.Coup.LOURD ? -4 : -8, prepare = q.coup.impact - 0.08;
                if (q.age < prepare) yield recul * Math.sin(Math.PI / 2 * q.age / prepare);
                if (q.age < q.coup.impact) yield recul + (16 - recul) * (q.age - prepare) / 0.08;
                yield 16 * Math.max(0, 1 - (q.age - q.coup.impact) / 0.25);
            }
            case ESQUIVE -> -46 * Math.sin(Math.PI / 2 * Math.min(1, q.age / 0.09));
            case DECOUVERT -> -46 * (1 - q.avance());
            case SONNE -> -20 * (1 - q.avance());
            case OUVERT -> 14 + 5 * Math.sin(q.age * 11);             // il vacille
            case KO -> -22 * Math.min(1, q.age / CHUTE);
            default -> 0;
        };
    }
    /** Il se penche en arrière, hors du coup. */
    private static double baisse(Combat.Boxeur q) {
        return q.etat == Combat.Etat.ESQUIVE ? 4 * Math.sin(Math.PI / 2 * Math.min(1, q.age / 0.09)) : q.etat == Combat.Etat.DECOUVERT ? 4 * (1 - q.avance()) : 0;
    }
    /** Le second est le premier dans un miroir : ses effets aussi. */
    private void boxeur(Graphics2D g, int i) {
        if (!present(i)) return;
        Combat.Boxeur q = combat.b[i];
        double cx = Monde.largeur / 2, x = cx - ECART + elan(q) + decalage(i) + (duel() ? duel.pas(i) : 0), bas = baisse(q);
        AffineTransform droit = g.getTransform();
        if (cote(i) > 0) { g.translate(2 * cx, 0); g.scale(-1, 1); }
        g.setColor(new java.awt.Color(Integer.parseInt(COULEURS[i].substring(1), 16) | 0x99000000, true));
        ovale(g, x - 4, SOL, 44, 9);
        teinte(g, 0, 0.45); ovale(g, x - 4, SOL, 38, 6.5);
        if (q.etat == Combat.Etat.FRAPPE && q.coup == Combat.Coup.UPPERCUT && q.age < q.coup.impact) for (int k = 0; k < 7; k++) {   // il se charge : on doit le voir venir
            double h = (t * 90 + k * 23) % 90;
            alpha(g, 0.8 * (1 - h / 90)); pave(g, x - 42 + k * 13, SOL - h, 4, 12, k % 2 == 0 ? "#ffd060" : "#ff8a2a");
        }
        alpha(g, 1);
        String dossier = zombie(i) ? ZOMBIE : coins.get(i).dossier(tenue(i)), pose = !duel() ? null : phase == Phase.ANNONCE && arrive() && duel.accroupi(i, age) ? "accroupi" : duel.pose(i);
        BufferedImage img = pose == null ? image(q, dossier) : Images.une(dossier + pose);
        double toile = img.getWidth(), tx = Math.round(x - (toile / 2 - 11) * ECH), ty = Math.round(SOL - (toile - 9) * ECH + bas - (duel() ? duel.hauteur(i) : 0));
        if (duel() && duel.impact()) { duel.scene.silhouette(g, img, tx, ty, 80 * ECH, 80 * ECH - bas); g.setTransform(droit); return; }
        if (duel()) duel.scene.derriere(g, i, q, img, tx, ty, 80 * ECH, 80 * ECH - bas, elan(q));
        habille(g, zombie(i) ? null : tenue(i), img, q.etat != Combat.Etat.KO, tx, ty, toile * ECH, toile * ECH - bas, t);
        if (coins.get(i) == Pugiliste.SERGENT && !zombie(i)) cigare(g, q, img, tx, ty);
        parer(g, i, tx, ty);
        if (q.etat == Combat.Etat.GARDE) {   // la garde se voit de loin
            double use = 1 - q.souffle;                                  // elle rougit en s'usant
            g.setColor(new java.awt.Color((int) (150 + 105 * use), (int) (215 - 135 * use), (int) (255 - 185 * use), 170));
            double m = x + 42 + (toile - 80) * 0.4;                      // (Gégé est plus large)
            trait(g, 3); ligne(g, m, SOL - 132, m + 7, SOL - 112); ligne(g, m + 7, SOL - 112, m + 7, SOL - 84); ligne(g, m + 7, SOL - 84, m, SOL - 64);
        }
        g.setTransform(droit);
        double vrai = cote(i) < 0 ? x : 2 * cx - x;
        if (q.etat == Combat.Etat.OUVERT) ring.etoiles(g, vrai - cote(i) * 12, SOL - 142);
        else if (q.etat == Combat.Etat.KO && q.age > CHUTE) ring.etoiles(g, vrai + cote(i) * 45, SOL - 44);
        if (q.etat == Combat.Etat.FRAPPE && q.coup != Combat.Coup.RAPIDE && q.age < q.coup.impact)
            cerne(g, q.coup == Combat.Coup.LOURD ? "!" : "!!", vrai, SOL - 176, 26, 5, q.coup == Combat.Coup.LOURD ? "#ffd060" : "#ff4a3a", 0);
        else if (q.etat != Combat.Etat.KO && !solo()) {
            rect(g, vrai - 8, SOL - 180, 16, 16, "#000000"); rect(g, vrai - 7, SOL - 179, 14, 14, COULEURS[i]);
            texte(g, "" + (i + 1), vrai, SOL - 167.5, police(12, true, 0), "#1a1208", 0, null);
        }
    }
    /** L'uppercut du Soldat : un éclair de la couleur de ses yeux, sur le chemin de son poing. */
    private void eclair(Graphics2D g) {
        AffineTransform droit = g.getTransform();
        if (cogneur == 1) { g.translate(Monde.largeur, 0); g.scale(-1, 1); }
        Tenue tenue = tenue(cogneur);
        int[] teintes = switch (tenue == null ? "" : tenue.id()) {      // le halo, le trait, le cœur
            case "soldat_neige", "soldat_prototype" -> new int[] { 0x1e8cff, 0x3cf0ff, 0xf0ffff };
            case "soldat_cyber" -> new int[] { 0xc0106a, 0xff2e88, 0xffe0f0 };
            case "soldat_apparat" -> new int[] { 0xe8c24a, 0xfff0a0, 0xffffff };
            default -> new int[] { 0xfa6a0a, 0xf9a31b, 0xfff2c8 };
        };
        java.util.Random r = new java.util.Random((long) (choc * 25) * 31 + 7);     // il change de forme 25 fois par seconde
        double x0 = Monde.largeur / 2 - ECART;
        for (int brin = 0; brin < 3; brin++) {
            java.awt.geom.Path2D c = new java.awt.geom.Path2D.Double();
            for (int k = 0; k <= 9; k++) {
                double u = k / 9.0, ecart = k == 0 ? 0 : 7 + brin * 5;   // du bas de sa hanche jusqu'au-dessus de sa tête
                double x = x0 + 22 + 44 * Math.sin(Math.PI * Math.min(1, u * 0.85)) + (r.nextDouble() - 0.5) * ecart, y = SOL - 66 - 128 * (1 - Math.cos(Math.PI * u)) / 2 + (r.nextDouble() - 0.5) * ecart;
                if (k == 0) c.moveTo(x, y); else c.lineTo(x, y);
            }
            for (int passe = 0; passe < 3; passe++) {
                alpha(g, Confort.doux(Math.min(1, choc * 2.6) * (brin == 0 ? 1 : 0.55)) * (passe == 0 ? 0.35 : 1));
                g.setColor(new java.awt.Color(teintes[passe]));
                trait(g, (passe == 0 ? 9 : passe == 1 ? 4 : 1.6) * (brin == 0 ? 1 : 0.6));
                g.draw(c);
            }
        }
        alpha(g, 1);
        g.setTransform(droit);
    }
    private boolean teto() { Tenue t = tenue(cogneur); return t != null && t.id().equals("mira_teto"); }
    /** L'uppercut de Mira : une petite explosion au bout du poing, les mêmes couleurs que celles de ses grenades. */
    private void boum(Graphics2D g) {
        double q = 1 - choc / 0.5, x = visage(1 - cogneur) - cote(1 - cogneur) * 10, y = SOL - 142;
        java.util.Random r = new java.util.Random(7);
        if (teto()) {                                                  // Kasane Teto : un bouquet de paillettes, comme ses grenades
            alpha(g, Confort.doux(Math.max(0, 0.6 * (1 - q * 2.5)))); couleur(g, "#ff9ad5"); ovale(g, x, y, 20 + 40 * q, 20 + 40 * q);
            for (int k = 0; k < 26; k++) {
                double a = r.nextDouble() * 2 * Math.PI, loin = (34 + 62 * r.nextDouble()) * (1 - (1 - q) * (1 - q)), c = 3 + 2.5 * Math.abs(Math.sin(q * 9 + k)), px = x + Math.cos(a) * loin, py = y + Math.sin(a) * loin - 12 * q + 34 * q * q;
                String teinte = Tirs.PAILLETTES[k % Tirs.PAILLETTES.length];
                alpha(g, 1 - q * q); rect(g, px - c, py - 1, c * 2, 2, teinte); rect(g, px - 1, py - c, 2, c * 2, teinte);
            }
            alpha(g, 1);
            return;
        }
        for (int k = 0; k < 7; k++) {                                  // la fumée monte et s'élargit
            double a = r.nextDouble() * 2 * Math.PI, loin = 14 + 30 * q, t = 7 + 9 * q;
            alpha(g, 0.55 * (1 - q)); couleur(g, k % 2 == 0 ? "#4a4640" : "#6a645c");
            ovale(g, x + Math.cos(a) * loin, y + Math.sin(a) * loin * 0.8 - 22 * q, t, t);
        }
        double r1 = 40 * (0.45 + 0.55 * Math.min(1, q * 2.5)), feu = Math.max(0, 1 - q * 1.6);
        alpha(g, Confort.doux(feu));
        couleur(g, "#ff7a1a"); ovale(g, x, y, r1, r1);
        couleur(g, "#ffb040"); ovale(g, x, y, r1 * 0.72 * feu, r1 * 0.72 * feu);
        couleur(g, "#ffe14d"); ovale(g, x, y, r1 * 0.45 * feu, r1 * 0.45 * feu);
        for (int k = 0; k < 14; k++) {                                 // les éclats
            double a = k * Math.PI / 7 + r.nextDouble() * 0.4, loin = 24 + (40 + 45 * r.nextDouble()) * q, c = 5 * (1 - q) + 1;
            alpha(g, 1 - q * q); pave(g, x + Math.cos(a) * loin, y + Math.sin(a) * loin + 50 * q * q, c, c, k % 3 == 0 ? "#ffe14d" : "#ff7a1a");
        }
        alpha(g, 1);
    }
    /** L'uppercut de Lassie : une gerbe d'étincelles, du même bleu que sa foudre ; dorées et en étoiles pour la Renarde céleste. */
    private void etincelles(Graphics2D g) {
        double q = 1 - choc / 0.5, x = visage(1 - cogneur) - cote(1 - cogneur) * 10, y = SOL - 136;
        Tenue tenue = tenue(cogneur);
        boolean celeste = tenue != null && tenue.id().equals("lassie_celeste");
        java.util.Random r = new java.util.Random((long) (choc * 25) * 31 + 7);   // les arcs changent 25 fois par seconde
        if (q < 0.55) for (int k = 0; k < 7; k++) {
            double a = k * 2 * Math.PI / 7 + r.nextDouble() * 0.7, loin = 30 + 26 * r.nextDouble();
            double[] pts = new double[10];
            for (int i = 0; i < 5; i++) { double d = 6 + loin * i / 4, b = a + (i == 0 ? 0 : (r.nextDouble() - 0.5) * 0.7); pts[i * 2] = x + Math.cos(b) * d; pts[i * 2 + 1] = y + Math.sin(b) * d; }
            double force = Confort.doux(1 - q / 0.55);
            alpha(g, force * 0.35); couleur(g, "#2ab8ff"); trait(g, 7); ligne(g, pts);
            alpha(g, force); couleur(g, "#5ae6ff"); trait(g, 3); ligne(g, pts);
            couleur(g, "#ffffff"); trait(g, 1.2); ligne(g, pts);
        }
        alpha(g, Confort.doux(Math.max(0, 1 - q * 3))); couleur(g, "#d8fbff"); ovale(g, x, y, 14 + 20 * q, 14 + 20 * q);
        java.util.Random s = new java.util.Random(11);
        for (int k = 0; k < 24; k++) {                                 // les étincelles sautent, puis retombent
            double a = s.nextDouble() * 2 * Math.PI, v = 50 + 85 * s.nextDouble(), px = x + Math.cos(a) * v * q, py = y + Math.sin(a) * v * q - 26 * q + 95 * q * q, c = 2.5 + 3 * (1 - q);
            alpha(g, (1 - q * q) * (0.6 + 0.4 * Math.sin(q * 40 + k * 2)));
            couleur(g, celeste && k % 2 == 0 ? "#ffe14d" : k % 3 == 0 ? "#ffffff" : "#5ae6ff");
            if (celeste && k % 2 == 0) Dessin.etoile(g, px, py, c * 1.8);
            else { trait(g, 2); ligne(g, px, py, px - Math.cos(a) * c * 2, py - Math.sin(a) * c * 2); }
        }
        alpha(g, 1);
    }
    private static final java.util.Map<BufferedImage, double[]> BRAISES = new java.util.IdentityHashMap<>();
    /** Le bout rouge du cigare sur cette image ; vide si un poing le cache. */
    private static double[] braise(BufferedImage img) {
        return BRAISES.computeIfAbsent(img, i -> {
            for (int y = 0; y < i.getHeight(); y++) for (int x = 0; x < i.getWidth(); x++) if (i.getRGB(x, y) == 0xffff8a2a) return new double[] { x + 0.5, y + 1 };
            return new double[0];
        });
    }
    /** Le cigare du Sergent : il rougeoie quand l'uppercut se charge, et ne tombe qu'à la chute. */
    private void cigare(Graphics2D g, Combat.Boxeur q, BufferedImage img, double tx, double ty) {
        double[] b = braise(img);
        if (b.length > 0 && q.etat == Combat.Etat.FRAPPE && q.coup == Combat.Coup.UPPERCUT && q.age < q.coup.impact) {
            double u = q.age / q.coup.impact, x = tx + b[0] * ECH, y = ty + b[1] * ECH;
            alpha(g, Confort.doux(0.25 + 0.35 * u)); couleur(g, "#ff4a1a"); ovale(g, x, y, 5 + 13 * u, 5 + 13 * u);
            alpha(g, 1); couleur(g, "#ffb040"); ovale(g, x, y, 2 + 4 * u, 2 + 4 * u);
        }
        if (q.etat != Combat.Etat.KO) return;
        double vol = Math.min(q.age, 0.62), x = tx + 40 * ECH + 90 * vol, y = Math.min(SOL + 6, ty + 20 * ECH - 150 * vol + 460 * vol * vol);
        AffineTransform avant = g.getTransform();
        g.translate(x, y);
        g.rotate(vol * 4 * Math.PI / 0.62);
        rect(g, -9, -3, 18, 6, "#050403"); rect(g, -8, -2, 13, 4, "#8a5630"); rect(g, 5, -2, 3, 4, "#ff8a2a");
        g.setTransform(avant);
        if (q.age > 0.62) for (int k = 0; k < 4; k++) { double h = (t * 14 + k * 7) % 28; alpha(g, 0.7 * (1 - h / 28)); rect(g, x + 6 + 2 * Math.sin(h / 4 + k), y - 5 - h, 2, 4, "#dcdcdc"); }
        alpha(g, 1);
    }
    /** L'uppercut du Sergent : un nuage de cigare et une pluie de braises. La fumée reste claire : on voit toujours les deux boxeurs. */
    private void braises(Graphics2D g) {
        double q = 1 - choc / 0.5, x = visage(1 - cogneur) - cote(1 - cogneur) * 10, y = SOL - 142;
        java.util.Random r = new java.util.Random(5);
        for (int k = 0; k < 12; k++) {
            double a = r.nextDouble() * 2 * Math.PI, loin = 18 + 50 * q, l = 12 + 15 * q;
            alpha(g, 0.55 * (1 - q)); couleur(g, k % 2 == 0 ? "#e6e2da" : "#a8a49c");
            ovale(g, x + Math.cos(a) * loin, y + Math.sin(a) * loin * 0.8 - 26 * q, l, l);
        }
        alpha(g, Confort.doux(Math.max(0, 0.8 * (1 - q * 3)))); couleur(g, "#ff8a2a"); ovale(g, x, y, 14 + 26 * q, 14 + 26 * q);
        for (int k = 0; k < 26; k++) {                                 // elles sautent, puis retombent en s'éteignant
            double a = -Math.PI * r.nextDouble(), v = 45 + 85 * r.nextDouble(), c = 2 + 3 * (1 - q);
            alpha(g, 1 - q * q); pave(g, x + Math.cos(a) * v * q, y + Math.sin(a) * v * q + 120 * q * q, c, c, q > 0.7 ? "#a83a1a" : k % 3 == 0 ? "#ffe14d" : k % 3 == 1 ? "#ff8a2a" : "#ff4a1a");
        }
        alpha(g, 1);
    }
    @Override public void dessinerDessus(Graphics2D g) {
        boolean duel = duel();
        AffineTransform cadre = g.getTransform();
        if (duel) { this.duel.scene.cadrer(g); if (this.duel.scene.pres()) Partie.dessinerDecor(g, p.decor()); }
        ring.derriere(g);
        if (duel) { this.duel.scene.feux(g, false); this.duel.scene.sol(g); this.duel.scene.salle(g); if (this.duel.impact()) this.duel.scene.choc(g); g.translate(this.duel.centre, 0); }
        if (choc > 0 && effets() == Pugiliste.BRUTUS) {   // l'uppercut de Brutus : le sol en tremble
            double r = (0.5 - choc) * 420;
            for (int k = 0; k < 2; k++) { alpha(g, Confort.doux(choc * 1.6)); trait(g, 4); g.setColor(java.awt.Color.WHITE); g.draw(forme(Monde.largeur / 2, SOL + 2, Math.max(4, r - k * 34), Math.max(1, (r - k * 34) * 0.16))); }
            alpha(g, 1);
        }
        int devant = combat.b[1].etat == Combat.Etat.FRAPPE && combat.b[0].etat != Combat.Etat.FRAPPE ? 1 : 0;   // celui qui frappe passe devant
        boxeur(g, 1 - devant);
        boxeur(g, devant);
        if (choc > 0 && effets() == Pugiliste.SOLDAT) eclair(g);
        if (choc > 0 && effets() == Pugiliste.MIRA) boum(g);
        if (choc > 0 && effets() == Pugiliste.LASSIE) etincelles(g);
        if (choc > 0 && effets() == Pugiliste.SERGENT) braises(g);
        if (duel) { g.translate(-this.duel.centre, 0); this.duel.scene.devant(g); }
        if (!duel || !this.duel.impact()) ring.devant(g);
        if (duel) this.duel.scene.feux(g, true);
        decorer(g);
        ring.eclats(g);
        ring.mots(g);
        g.setTransform(cadre);
        if (phase == Phase.ENTREE) return;
        boolean cache = duel && this.duel.finale();                      // rien ne doit couvrir leurs deux poings
        if (!cache) for (int i = 0; i < 2; i++) jauges(g, i);
        if (!enMatch()) return;
        if (solo() && !spectateur() && phase == Phase.ANNONCE) Championnat.ceintures(g, 26 + largeur(g, nom(0), police(12, true, 0)), 113, 38, false);   // à côté de son nom
        if (!cache) cerne(g, manches[0] + " - " + manches[1], Monde.largeur / 2, 134, 20, 4, "#ffffff", 0);
        if (phase == Phase.ANNONCE || phase == Phase.COMBAT && numero == 1 && age < 9) for (int i = 0; i < humains(); i++) touches(g, i, phase == Phase.ANNONCE ? 1 : Math.min(1, (9 - age) / 1.5));
        if (duel) this.duel.scene.blanc(g);
    }
    private void jauges(Graphics2D g, int i) {
        Combat.Boxeur q = combat.b[i];
        double l = Math.min(260, Monde.largeur * 0.36), y = 124, x = i == 0 ? 16 : Monde.largeur - 16 - l, l2 = l * 0.6, x2 = i == 0 ? x : x + l - l2, part = q.jauge / Combat.JAUGE;
        boolean pret = q.jauge >= Combat.JAUGE;
        Ring.jauge(g, x, l, combat.vie(i), combat.vie(i) > 0.35 ? "#4ad060" : "#e83a3a", zombie(i) ? "ZOMBIE BOXEUR" : nom(i), i == 1);
        rect(g, i == 0 ? x : x + l - 40, y + 13, 40, 3, COULEURS[i]);
        teinte(g, 0, 0.6); rect(g, x2 - 2, y + 18, l2 + 4, 8);
        rect(g, i == 0 ? x2 : x2 + l2 * (1 - part), y + 20, l2 * part, 4, pret && (int) (t * 6) % 2 == 1 ? "#fff0a0" : "#ff8a2a");
        teinte(g, 0, 0.6); rect(g, x2 - 2, y + 27, l2 + 4, 7);           // ce qu'il reste de sa garde
        rect(g, i == 0 ? x2 : x2 + l2 * (1 - q.souffle), y + 29, l2 * Math.max(0, q.souffle), 3, q.souffle < 0.35 && (int) (t * 8) % 2 == 1 ? "#ff6a5a" : "#7ac8ff");
        if (pret) cerne(g, solo() && i == 1 || spectateur() ? "★ UPPERCUT" : "★ UPPERCUT (" + touche(i, Commande.POUVOIR, solo()) + ")", i == 0 ? x : x + l, y + 47, 11, 3, "#ffd060", i == 0 ? -1 : 1);
    }
    /** Ses touches, de son côté, au début. */
    private void touches(Graphics2D g, int i, double a) {
        double l = 190, x = i == 0 ? 12 : Monde.largeur - 12 - l, y = 176;
        alpha(g, 0.78 * a); rect(g, x, y, l, 88, "#000000");
        alpha(g, a); rect(g, i == 0 ? x : x + l - 3, y, 3, 88, COULEURS[i]);
        for (int k = 0; k < ACTIONS.length; k++) {
            texte(g, action(ACTIONS[k]), x + 12, y + 17 + k * 16, police(11, false, 0), "#cccccc", -1, null);
            texte(g, touche(i, ACTIONS[k], solo()), x + l - 12, y + 17 + k * 16, police(11, true, 0), COULEURS[i], 1, null);
        }
        alpha(g, 1);
    }
    /** En solo, la manette est toujours à toi. */
    public static String touche(int i, Commande c, boolean solo) {
        if (!Manette.branchee() || !solo && !Manette.tenue(i)) return CommandeBoxe.de(solo, i, c).libelle();
        return switch (c) { case HAUT -> "Stick ↑"; case BAS -> "Stick ↓"; case TIR -> "A"; case VIE -> "Y"; default -> "X"; };
    }
}
