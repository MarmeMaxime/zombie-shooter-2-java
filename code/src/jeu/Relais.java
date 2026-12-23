package jeu;

import java.util.*;

/** Toute l'équipe à la suite, une seule vie chacun : quand l'un tombe, le suivant prend sa place. Pour le reste, c'est le mode Classique. */
final class Relais extends Scenario {
    static final double REPIT = 2;                    // le temps, pour celui qui entre, où rien ne peut le toucher
    private static final Donnees REPLIQUES = Donnees.lire("relais");
    private final List<Perso> equipe;
    private final boolean hardcore, cafe;
    private final double[] tenus;                     // combien de temps chacun a tenu, en secondes
    private int rang;
    private double repit;
    private int avant;                                // l'ancien record, en secondes
    private boolean battu;

    Relais(List<Perso> equipe, boolean hardcore, boolean cafe) { this.equipe = List.copyOf(equipe); this.hardcore = hardcore; this.cafe = cafe; tenus = new double[equipe.size()]; }

    /* ---------- L'équipe, dans l'ordre choisi (gardé d'une fois sur l'autre) ---------- */
    static boolean ouvert() { return equipeChoisie().size() > 1; }
    static List<Perso> equipeChoisie() {
        List<Perso> l = new ArrayList<>();
        for (String n : Progres.liste("relais.ordre")) for (Perso p : Perso.values()) if (p.name().equals(n) && Campagne.debloque(p) && !l.contains(p)) l.add(p);
        for (Perso p : Perso.values()) if (Campagne.debloque(p) && !l.contains(p)) l.add(p);   // un nouveau venu se met au bout
        return l;
    }
    /** Avance (-1) ou recule (1) quelqu'un d'une place. */
    static void deplacer(Perso p, int sens) {
        List<Perso> l = equipeChoisie();
        int i = l.indexOf(p), j = i + sens;
        if (i < 0 || j < 0 || j >= l.size()) return;
        Collections.swap(l, i, j);
        Sauvegarde.ecrire("relais.ordre", String.join(",", l.stream().map(Perso::name).toList()));
    }
    private static String cle(int combien, String regles) { return "record.relais." + combien + "." + regles + ".temps"; }
    /** Le meilleur temps d'une équipe de cette taille, en secondes (0 : aucun). */
    static int record(int combien, String regles) { return Sauvegarde.nombre(cle(combien, regles), 0); }

    /* ---------- La partie ---------- */
    @Override Partie partie() { Partie q = new Partie(equipe.get(0), hardcore, false, cafe, this); q.vies = 1; return q; }
    @Override Scenario nouveau() { return new Relais(equipe, hardcore, cafe); }
    @Override String musique() { return p.hardcore ? "hardcore" : "normal"; }
    @Override String decor() { return "desert"; }
    @Override void demarrer() { p.bandeau("RELAIS : " + equipe.get(0).nom.toUpperCase()); parler("ouvre"); }
    /** Celui qui joue dit un mot en arrivant : « ouvre » la partie, ou « entre » à la place d'un autre. */
    private void parler(String quand) {
        Perso q = equipe.get(rang);
        List<Donnees> l = REPLIQUES.de(q.name().toLowerCase()).liste(quand);
        dire(Orateur.valueOf(q.name()), l.get((int) (Math.random() * l.size())).texte());
    }
    @Override double dureeSousTitre() { return 3; }
    @Override void maj(double dt) {
        repit = Math.max(0, repit - dt);
        majSousTitre(dt);
        tenus[rang] += dt;
        p.apparitions(dt);
    }
    @Override boolean unSeulCoup() { return true; }
    @Override boolean sansAchat() { return true; }
    @Override boolean collectif() { return true; }
    @Override boolean intouchable() { return repit > 0; }
    /** Celui qui jouait est tombé ; rend true si quelqu'un prend sa place. */
    @Override boolean releve() {
        if (rang + 1 >= equipe.size()) return false;
        Perso suivant = equipe.get(++rang);
        repit = REPIT;
        if (p.suivi.actif && equipe.size() == 4 && rang == 3) Progres.auMoins("relais.dernier", 1);
        p.vies = 1;
        p.joueur.releve(suivant);
        p.suivi.releve(suivant);
        p.pouvoir.remplacer();
        p.bandeau(suivant.nom.toUpperCase() + " PREND LE RELAIS");
        parler("entre");
        p.secouer(2);
        Son.effet("pouvoirPret");
        return true;
    }

    List<Perso> equipe() { return equipe; }
    int rang() { return rang; }
    boolean tombe(int i) { return i < rang || i == rang && !p.enCours; }
    int tenu(int i) { return (int) tenus[i]; }

    private java.awt.image.BufferedImage[] tetes;
    /** Sa tête, avec la tenue qu'il porte. */
    java.awt.image.BufferedImage tete(int i, boolean grise) {
        if (tetes == null) tetes = equipe.stream().map(q -> Orateur.valueOf(q.name()).visage(false)).toArray(java.awt.image.BufferedImage[]::new);
        return Images.filtree(tetes[i], grise ? Images.Filtre.GRIS : null);
    }

    @Override void garder() {
        if (!p.suivi.actif) return;                   // (partie trichée)
        String cle = cle(equipe.size(), p.regles());
        int ancien = Sauvegarde.nombre(cle, 0);
        if (!Sauvegarde.record(cle, (int) p.temps)) return;
        avant = ancien;
        battu = true;
        Sauvegarde.sauver();
    }
    @Override String titreFin() { return "L'ÉQUIPE EST TOMBÉE"; }
    @Override String texteFin() { return "Ce que chacun a tenu :"; }
    @Override String record() { return !battu || avant == 0 ? "" : "Nouveau record à " + equipe.size() + " : " + Campagne.duree((int) p.temps) + " (avant : " + Campagne.duree(avant) + ") !"; }
}
