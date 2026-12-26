package jeu.modes;

import java.util.*;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Campagne;
import jeu.monstres.Espece;
import jeu.partie.Partie;
import jeu.partie.Scenario;
import jeu.partie.Triche;
import jeu.persos.Perso;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Une partie aux réglages du joueur : décor, moment, vitesse et monstres. Rien n'y est compté, et elle ne rapporte rien. */
public final class SurMesure extends Scenario {
    /** Un décor, et la mission qui le fait découvrir (vide : toujours là). */
    public record Lieu(String id, String nom, String mission) { public boolean connu() { return mission.isEmpty() || Campagne.introVue(mission) || Campagne.passee(mission); } }
    public static final List<Lieu> LIEUX = List.of(new Lieu("desert", "Le désert", ""), new Lieu("ville", "La ville", ""), new Lieu("metro", "Le métro", ""),
        new Lieu("pont", "Le pont", "c3m1"), new Lieu("lotissement", "Le lotissement", "c3m3"), new Lieu("bouchon", "Le bouchon", "c3m4"), new Lieu("casse", "La casse", "c3m5"),
        new Lieu("mine", "La mine", "c4m2"), new Lieu("prefecture", "La préfecture", "c4m3"), new Lieu("entrepot", "L'entrepôt", "c4m4"),
        new Lieu("batiment", "Le bâtiment", "c5m3"), new Lieu("archives", "Les archives", "c5m4"));
    public static final String[] VITESSES = { "lente", "normale", "rapide", "folle" };
    private static final double[] FACTEURS = { 0.65, 1, 1.4, 1.9 };
    /** Ceux qu'on peut choisir : pas ceux que d'autres amènent (la Larve, le Chien, le Rampant…). */
    public static final List<Espece> MONSTRES = Arrays.stream(Espece.values()).filter(e -> !Set.of(Espece.LARVE, Espece.RAMPANT, Espece.CHIEN, Espece.TOMBE, Espece.ARCHIVISTE, Espece.COBAYE).contains(e)).toList();
    private static final int SPECIAUX_MAX = 5;

    /* ---------- Les réglages, gardés d'une fois sur l'autre ---------- */
    public static boolean nuitChoisie() { return Boolean.parseBoolean(Sauvegarde.lire("surmesure.nuit", "false")); }
    public static int vitesse() { return (int) Monde.borner(Sauvegarde.nombre("surmesure.vitesse", 1), 0, VITESSES.length - 1); }
    public static Lieu lieu() {
        String id = Sauvegarde.lire("surmesure.decor", "");
        for (Lieu l : LIEUX) if (l.id.equals(id) && l.connu()) return l;
        return LIEUX.get(0);
    }
    public static void lieuSuivant() {
        int i = LIEUX.indexOf(lieu());
        do i = (i + 1) % LIEUX.size(); while (!LIEUX.get(i).connu());
        Sauvegarde.ecrire("surmesure.decor", LIEUX.get(i).id);
    }
    /** Seulement ceux déjà rencontrés : les autres restent une surprise. */
    public static boolean connu(Espece e) { return e == Espece.NORMAL || e == Espece.GUETTEUR && e.connue() || Progres.liste("bestiaire").contains(e.id()); }
    /** On garde ceux qu'il a retirés : un monstre tout juste rencontré est donc présent d'office. */
    public static boolean pris(Espece e) { return connu(e) && !Progres.liste("surmesure.sans").contains(e.id()); }
    public static List<Espece> choisis() {
        List<Espece> l = new ArrayList<>(MONSTRES);
        l.removeIf(e -> !pris(e));
        return l.isEmpty() ? List.of(Espece.NORMAL) : l;
    }
    /** Il en faut au moins un : on ne peut pas retirer le dernier. */
    public static void basculer(Espece e) {
        if (!pris(e)) Progres.retirer("surmesure.sans", e.id());
        else if (choisis().size() > 1) Progres.ajouter("surmesure.sans", e.id());
        Sauvegarde.sauver();
    }

    /* ---------- La partie ---------- */
    private final Perso perso;
    private final boolean hardcore, cafe, nuit = nuitChoisie();
    private final double facteur = FACTEURS[vitesse()];
    private final String decor = lieu().id;
    private final List<Espece> speciaux = new ArrayList<>(choisis()), boss = new ArrayList<>(speciaux);
    private final boolean normaux = speciaux.remove(Espece.NORMAL);
    private final Set<Bizarrerie> regles = Bizarrerie.actives();
    private double averse = 6, alerte = Monde.hasard(20, 35), tour = TOUR;
    private static final double TOUR = 20;
    private double chrono = 1, prochainBoss;
    private int rangBoss;

    public SurMesure(Perso perso, boolean hardcore, boolean cafe) {
        this.perso = perso; this.hardcore = hardcore; this.cafe = cafe;
        speciaux.removeIf(Espece::estBoss);
        boss.removeIf(e -> !e.estBoss());
        prochainBoss = normaux || !speciaux.isEmpty() ? 60 : 2;   // (rien que des boss : inutile d'attendre)
    }
    @Override public Partie partie() { return new Partie(perso, hardcore, false, cafe, this); }
    @Override public Scenario nouveau() { return new SurMesure(perso, hardcore, cafe); }
    @Override public String musique() { return p.hardcore ? "hardcore" : "normal"; }
    @Override public String decor() { return decor; }
    @Override public boolean sansRecompense() { return true; }
    @Override public void demarrer() { p.suivi.actif = false; p.nuit.regler(nuit, decor.equals("metro")); if (p.a(Bizarrerie.VERRE)) p.vies = 1; }
    @Override public Set<Bizarrerie> bizarreries() { return regles; }
    @Override public boolean miroir() { return regles.contains(Bizarrerie.MIROIR); }
    @Override public boolean train() { return regles.contains(Bizarrerie.TRAIN); }
    @Override public boolean sansAchat() { return regles.contains(Bizarrerie.VERRE); }

    /** Roulette : un autre perso, sans rien garder des gestes de celui d'avant (comme au relais). */
    @Override public void toujours(double dt) {
        if (!p.a(Bizarrerie.ROULETTE) || (tour -= dt) > 0) return;
        tour = TOUR;
        List<Perso> autres = new ArrayList<>(Bizarrerie.persos());
        autres.remove(p.joueur.perso);
        if (autres.isEmpty()) return;
        Perso q = autres.get((int) (Math.random() * autres.size()));
        p.joueur.releve(q);
        p.suivi.releve(q);
        p.pouvoir.transmettre();
        p.bandeau(q.nom.toUpperCase() + " !");
        Son.effet("pouvoirPret");
    }
    private void annoncerBoss() { p.bandeau("UN BOSS ARRIVE !"); }

    @Override public void maj(double dt) {
        if (p.boss != null) return;                   // comme en Classique : pendant un boss, seules ses invocations
        if (!boss.isEmpty() && (prochainBoss -= dt) <= 0) {
            p.bossApparus++;
            p.faireVenirBoss(boss.get(rangBoss++ % boss.size()));
            p.boss.vitesse *= facteur;
            if (p.a(Bizarrerie.FAUSSE_ALERTE)) annoncerBoss();
            prochainBoss = normaux || !speciaux.isEmpty() ? 60 : 4;
            return;
        }
        if (p.a(Bizarrerie.CHIENS) && (averse -= dt) <= 0) { averse = Monde.hasard(14, 24); p.pluie.tomber(4 + (int) (Math.random() * 3)); }
        if (p.a(Bizarrerie.FAUSSE_ALERTE) && (alerte -= dt) <= 0) {
            alerte = Monde.hasard(30, 55);
            annoncerBoss();
            List<Espece> connus = Arrays.stream(Espece.BOSS).filter(SurMesure::connu).toList();
            if (!connus.isEmpty() && Math.random() < 0.2) { p.bossApparus++; p.faireVenirBoss(connus.get((int) (Math.random() * connus.size()))); return; }
            Son.effet("bossArrive");
            p.secouer(2);
        }
        if ((chrono -= dt) > 0 || !normaux && speciaux.isEmpty()) return;
        long dehors = p.monstres.stream().filter(z -> z.espece != Espece.NORMAL).count();
        boolean special = !speciaux.isEmpty() && dehors < SPECIAUX_MAX && (!normaux || Math.random() < 0.3);
        if (!special && !normaux) return;             // que des spéciaux, et assez pour l'instant
        p.ajouter(Triche.voulue(special ? speciaux.get((int) (Math.random() * speciaux.size())) : Espece.NORMAL)).vitesse *= facteur;
        chrono = Math.max(hardcore ? 1.2 : 1.5, 2.5 - p.temps * 0.005);
    }
    @Override public String texteFin() { return "C'était pour s'amuser : ni crânes, ni records."; }
}
