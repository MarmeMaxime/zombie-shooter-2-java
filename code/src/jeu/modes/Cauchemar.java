package jeu.modes;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.*;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Campagne;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.partie.Partie;
import jeu.partie.Scenario;
import jeu.partie.Triche;
import jeu.persos.Joueur;
import jeu.persos.Perso;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Le monde à l'envers : on envoie les monstres dans le cauchemar d'un des quatre, qui se défend tout seul.
 *  Gagné si toutes ses vies sont prises avant le jour. Rien n'y est compté, sauf le meilleur temps contre chacun. */
public final class Cauchemar extends Scenario {
    /** Un monstre à mettre dans un groupe, ce qu'il coûte, et combien viennent à la fois (les Zombies vont par deux : seuls, ils ne font peur à personne). */
    public record Carte(Espece espece, int cout, int nombre) { Carte(Espece e, int cout) { this(e, cout, 1); } }
    /** Du moins cher au plus cher. */
    public static final List<Carte> CARTES = List.of(
        new Carte(Espece.NORMAL, 2, 2), new Carte(Espece.POURRI, 2), new Carte(Espece.JOGGEUR, 2), new Carte(Espece.INFIRMIER, 2), new Carte(Espece.PONDEUSE, 3), new Carte(Espece.TANK, 3),
        new Carte(Espece.EMEUTIER, 2), new Carte(Espece.MAGICALGIRL, 3), new Carte(Espece.PROMENEUR, 4), new Carte(Espece.EMEUTE, 5), new Carte(Espece.COBAYE, 6));
    public static final Espece GRAND = Espece.MASTODONTE;             // il vient une fois, sans rien coûter
    public static final int GROUPE = 4, PAREILS = 2;                  // dans un groupe : quatre monstres, dont deux pareils au plus
    /** duree : jusqu'au jour ; boss : quand il est prêt ; revenu : les points par seconde, au début puis à la fin ; aide : par combien les multiplier contre Mira et Lassie, qui touchent plusieurs monstres d'un coup ; reaction et visee : son retard en secondes, son erreur en pixels.
     *  Tout a été réglé avec des robots aussi lents que nous (tests, BancCauchemar) : à remesurer si l'on y touche. */
    public record Reglages(double duree, double boss, double depart, double plafond, double revenu, double revenuFin, double aide, double reaction, double visee) { }
    public static final Reglages NORMAL = new Reglages(180, 90, 12, 24, 1.5, 2.6, 1.3, 0.5, 18), HARDCORE = new Reglages(180, 90, 12, 24, 1.15, 2, 1.5, 0.38, 13);
    public static final int PRESENTS = 16;                            // pas plus à la fois
    public static final double FIN = 20;                              // les dernières secondes
    /** Les cinq lignes par où ils entrent. */
    public static final double[] LIGNES = { 24, 97, 170, 243, 316 };
    private static final double ENTRE = 4, FILE = 44, ECART = 146, COUPLE = 18, LENT = 0.8;   // le temps entre deux envois ; l'écart en file, puis écartés ; le pas du Zombie, qui court trop pour ce mode

    /** Un groupe parti : qui, comment, et combien de vies il a prises. */
    public static final class Envoi {
        public final List<Espece> qui; public final boolean ecartes; public int prises;
        private final List<Monstre> membres = new ArrayList<>();
        Envoi(List<Espece> qui, boolean ecartes) { this.qui = qui; this.ecartes = ecartes; }
    }

    private final Perso perso;
    private final boolean hardcore;
    private final Reglages r;
    private Defenseur defenseur;
    private final List<Espece> groupe = new ArrayList<>(List.of(Espece.NORMAL));
    public boolean ecartes = true;                                           // chacun sur sa ligne, plutôt qu'à la file
    public final List<Envoi> envois = new ArrayList<>();
    private Envoi grand;
    private record Trace(Envoi envoi, double x, double y) { }
    private Map<Monstre, Trace> traces = new IdentityHashMap<>();     // où chacun était à l'image d'avant, et de quel groupe
    public final Map<Espece, Integer> envoyes = new EnumMap<>(Espece.class);
    private record Prise(double quand, double y) { }
    private final List<Prise> prises = new ArrayList<>();             // les vies prises, tant qu'on les voit s'envoler
    private double points, temps, dernierEnvoi = -9;
    private boolean jour, battu, trichee;
    private int avant, vies;                                          // l'ancien record, en dixièmes de seconde ; ses vies au départ
    // Les commandes du moment
    public int ligne = 2;
    public boolean envoie;

    public Cauchemar(Perso perso, boolean hardcore) { this(perso, hardcore, hardcore ? HARDCORE : NORMAL); }
    public Cauchemar(Perso perso, boolean hardcore, Reglages r) { this.perso = perso; this.hardcore = hardcore; this.r = r; points = r.depart; }

    /* ---------- S'ouvre une fois la campagne finie, et ne se referme plus ---------- */
    public static boolean ouvert() { return Sauvegarde.lire("cauchemar.ouvert", "").equals("true"); }
    /** Rend true la première fois qu'il s'ouvre. */
    public static boolean ouvrir() {
        if (ouvert() || !Campagne.MISSIONS.stream().allMatch(m -> Campagne.passee(m.texte("id")))) return false;
        Sauvegarde.ecrire("cauchemar.ouvert", true);
        return true;
    }

    /* ---------- La partie ---------- */
    @Override public Partie partie() { return new Partie(perso, false, this); }   // (les monstres gardent leur vitesse normale : en hardcore, plus rapides, ils aideraient)
    @Override public Cauchemar nouveau() { return new Cauchemar(perso, hardcore, r); }
    public Cauchemar avec(boolean hardcore) { return new Cauchemar(perso, hardcore); }
    @Override public String musique() { return hardcore ? "hardcore" : "normal"; }
    @Override public String decor() { return switch (perso) { case SOLDAT -> "desert"; case BRUTUS -> "ville"; case MIRA -> "pont"; case LASSIE -> "mine"; }; }
    @Override public void demarrer() {
        p.suivi.actif = false;
        p.vies = vies = vies(perso);
        defenseur = new Defenseur(p, r.reaction, r.visee);
        p.bandeau("FAIS TOMBER " + perso.nom.toUpperCase() + "\nAVANT LE JOUR !");
    }
    @Override public boolean sansRecompense() { return true; }
    @Override public boolean sansAchat() { return true; }
    @Override public boolean unSeulCoup() { return true; }
    @Override public double renfort() { return 0.5; }                 // la moitié de la vie d'un boss
    @Override public void maj(double dt) { }                          // (personne ne vient tout seul)
    @Override public void toujours(double dt) {
        if (Triche.actives()) trichee = true;
        temps += dt;
        prises.removeIf(q -> temps - q.quand > 1.2);
        if (temps >= r.duree) { leverLeJour(); return; }
        if (reste() < 5 && Math.ceil(reste()) != Math.ceil(reste() + dt)) Son.effet("ton660");
        if (temps >= r.boss && temps - dt < r.boss) p.bandeau("MASTODONTE PRÊT !");
        points = Math.min(r.plafond, points + dt * facteur() * (r.revenu + (r.revenuFin - r.revenu) * temps / r.duree));
        if (envoie) envoyer();
        ensemble();
        defenseur.maj(dt);
    }
    /** C'est perdu : il est encore debout. */
    public void leverLeJour() { jour = true; p.enCours = false; }
    /** Contre un perso difficile à toucher, moins de vies à prendre. */
    public static int vies(Perso q) { return switch (q) { case SOLDAT -> 5; case BRUTUS -> 6; case MIRA -> 3; case LASSIE -> 4; }; }

    private double facteur() { return perso == Perso.MIRA || perso == Perso.LASSIE ? r.aide : 1; }

    /* ---------- Composer le groupe ---------- */
    public static Carte carte(Espece e) { for (Carte c : CARTES) if (c.espece == e) return c; return null; }
    public List<Espece> groupe() { return groupe; }
    public int combien(Espece e) { return Collections.frequency(groupe, e); }
    public boolean ajoutable(Espece e) { return groupe.size() < GROUPE && combien(e) < PAREILS; }
    public boolean ajouter(Espece e) { return ajoutable(e) && groupe.add(e); }
    public void retirer(int i) { if (i >= 0 && i < groupe.size()) groupe.remove(i); }
    public int cout() { return groupe.stream().mapToInt(e -> carte(e).cout).sum(); }
    public void viser(int sens) { ligne = Math.clamp(ligne + sens, 0, LIGNES.length - 1); }

    /* ---------- L'envoyer ---------- */
    /** Combien sont dehors ; le chien suit son maître, il ne prend pas de place. */
    public int presents() { return (int) p.monstres.stream().filter(z -> z.espece != Espece.CHIEN).count(); }
    /** Dans combien de secondes un autre groupe pourra partir. */
    public double souffle() { return Math.max(0, ENTRE - temps + dernierEnvoi); }
    public double soufflePart() { return souffle() / ENTRE; }
    public boolean complet() { return presents() + groupe.stream().mapToInt(e -> carte(e).nombre).sum() > PRESENTS; }
    public boolean possible() { return p.enCours && !groupe.isEmpty() && points >= cout() && !complet() && temps - dernierEnvoi >= ENTRE; }
    /** Les lignes où il entrera : une seule à la file, sinon chacun la sienne autour de celle qu'on vise. */
    public double[] entrees() {
        double[] y = new double[groupe.size()];
        double pas = !ecartes || y.length < 2 ? 0 : Math.min(ECART, (LIGNES[4] - LIGNES[0]) / (y.length - 1)), haut = Monde.borner(LIGNES[ligne] - pas * (y.length - 1) / 2, LIGNES[0], LIGNES[4] - pas * (y.length - 1));
        for (int i = 0; i < y.length; i++) y[i] = haut + pas * i;
        return y;
    }
    public boolean envoyer() {
        if (!possible()) return false;
        points -= cout();
        dernierEnvoi = temps;
        Envoi n = new Envoi(List.copyOf(groupe), ecartes && groupe.size() > 1);
        double[] y = entrees();
        for (int i = 0; i < y.length; i++) for (int k = 0; k < carte(n.qui.get(i)).nombre; k++) {
            Monstre z = p.ajouter(n.qui.get(i));
            z.y = Monde.borner(y[i] + k * COUPLE, Monde.Y_MIN, Monde.Y_MAX);
            if (z.espece == Espece.NORMAL) z.vitesse *= LENT;
            z.x += ((n.ecartes ? 0 : i * FILE) + k * COUPLE) * Monde.echelleX;
            n.membres.add(z);
            traces.put(z, new Trace(n, z.x, z.y));
            envoyes.merge(z.espece, 1, Integer::sum);
        }
        envois.add(n);
        return true;
    }
    /** Dans combien de secondes le boss sera prêt (0 : il l'est). */
    public double attente() { return Math.max(0, r.boss - temps); }
    public double boss() { return r.boss; }
    /** Il ne vient qu'une fois. */
    public boolean grandVenu() { return grand != null; }
    public boolean envoyerGrand() {
        if (!p.enCours || grandVenu() || attente() > 0) return false;
        envois.add(grand = new Envoi(List.of(GRAND), false));
        p.faireVenirBoss(GRAND);
        traces.put(p.boss, new Trace(grand, p.boss.x, p.boss.y));
        envoyes.merge(GRAND, 1, Integer::sum);
        return true;
    }
    /** À la file, tous vont au pas du premier, tant qu'il est debout : un bouclier devant couvre ceux qui le suivent. Et l'on retient de quel groupe vient chacun, même né d'un autre. */
    private void ensemble() {
        for (Envoi n : envois) {
            if (n.membres.isEmpty()) continue;
            Monstre premier = n.membres.getFirst();
            boolean debout = !n.ecartes && p.monstres.contains(premier);
            for (Monstre z : n.membres) z.allure = debout && z != premier ? Math.max(1, premier.vitesseActuelle) : 0;
            if (!debout) n.membres.clear();
        }
        Map<Monstre, Trace> suite = new IdentityHashMap<>();
        for (Monstre z : p.monstres) {
            Trace t = traces.get(z);
            Envoi n = t != null ? t.envoi : traces.values().stream().min(Comparator.comparingDouble(q -> Math.hypot(q.x - z.x, q.y - z.y))).map(Trace::envoi).orElse(null);
            if (n != null) suite.put(z, new Trace(n, z.x, z.y));
        }
        traces = suite;
    }
    /** Le meilleur groupe : celui qui a pris le plus de vies (null : aucun). */
    public Envoi meilleur() { return envois.stream().filter(n -> n.prises > 0).max(Comparator.comparingInt(n -> n.prises)).orElse(null); }

    /* ---------- Ce qu'il encaisse ---------- */
    @Override public boolean perd(Joueur j) {
        prises.add(new Prise(temps, p.joueur.y));
        traces.values().stream().min(Comparator.comparingDouble(Trace::x)).ifPresent(t -> t.envoi.prises++);   // le plus avancé
        return false;
    }
    @Override public boolean victoire() { return !jour && p.vies <= 0; }
    @Override public void garder() {
        if (!victoire() || trichee || battu) return;
        int dixiemes = (int) Math.round(temps * 10);
        avant = record(perso, hardcore);
        battu = avant == 0 || dixiemes < avant;
        if (battu) Sauvegarde.ecrire(cle(perso, hardcore), dixiemes);
    }
    private static String cle(Perso q, boolean hardcore) { return "cauchemar." + q.name().toLowerCase() + "." + (hardcore ? "hardcore" : "normal"); }
    /** Le meilleur temps, en dixièmes de seconde (0 : aucun). */
    public static int record(Perso q, boolean hardcore) { return Sauvegarde.nombre(cle(q, hardcore), 0); }

    /* ---------- Pour l'écran ---------- */
    public Perso perso() { return perso; }
    public boolean hardcore() { return hardcore; }
    public double points() { return points; }
    public double plafond() { return r.plafond; }
    public double temps() { return temps; }
    public double duree() { return r.duree; }
    public double reste() { return Math.max(0, r.duree - temps); }
    public int viesAuDepart() { return vies; }
    @Override public double chrono() { return reste(); }
    @Override public String titreFin() { return victoire() ? "CAUCHEMAR RÉUSSI" : "LE JOUR SE LÈVE"; }
    @Override public String texteFin() { return victoire() ? "Réveil en sursaut !" : "Vies restantes : " + Math.max(0, p.vies); }
    @Override public String record() { return !battu || avant == 0 ? "" : "Nouveau record : " + BossALaChaine.duree((int) Math.round(temps * 10)) + " (avant : " + BossALaChaine.duree(avant) + ") !"; }

    /** La nuit, puis le ciel qui s'éclaircit ; et les vies qui s'envolent. */
    @Override public void dessinerDessus(Graphics2D g) {
        double q = temps / r.duree;
        teinte(g, 0x1A1246, 0.45 * (1 - q)); rect(g, 0, 0, Monde.largeur + 1, Monde.HAUTEUR);
        if (q > 0.75) { teinte(g, 0xFF9A3C, 0.22 * (q - 0.75) / 0.25); rect(g, 0, 0, Monde.largeur + 1, Monde.HAUTEUR); }
        for (Prise v : prises) {
            double age = temps - v.quand;
            alpha(g, Monde.borner(2.4 - 2 * age, 0, 1));
            texte(g, "-1", Joueur.X + 34, v.y + 4 - age * 24, police(20, true, 0), "#ff4a3a", 0, "#000000");
            emoji(g, "vie", Joueur.X + 58, v.y - 3 - age * 24, 16);
        }
        alpha(g, 1);
    }
}
