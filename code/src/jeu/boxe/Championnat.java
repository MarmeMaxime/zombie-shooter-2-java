package jeu.boxe;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.List;
import jeu.base.Monde;
import jeu.modes.Duo;
import jeu.progression.Sauvegarde;

/** Trois autres à la suite, chacun avec sa façon de se battre. Au bout, une ceinture par difficulté. */
public final class Championnat extends BoxeADeux {
    static final int COMBATS = 3;
    public final int rang;
    private boolean neuve;                 // la ceinture vient d'être gagnée

    public Championnat(Pugiliste moi, boolean hardcore) { this(moi, hardcore, 0, true); }
    private Championnat(Pugiliste moi, boolean hardcore, int rang, boolean propre) {
        super(List.of(moi, adversaires(moi).get(rang)), new int[2], hardcore, adversaires(moi).get(rang).bot(hardcore));
        this.rang = rang;
        this.propre = propre;
    }
    /** Même ceux qui ne sont pas encore au camp. Quand on ne le joue pas, le Soldat attend au bout. */
    public static List<Pugiliste> adversaires(Pugiliste moi) {
        return switch (moi) {
            case SOLDAT -> List.of(Pugiliste.BRUTUS, Pugiliste.MIRA, Pugiliste.LASSIE);
            case BRUTUS -> List.of(Pugiliste.MIRA, Pugiliste.LASSIE, Pugiliste.SOLDAT);
            case LASSIE, SERGENT, GEGE -> List.of(Pugiliste.BRUTUS, Pugiliste.MIRA, Pugiliste.SOLDAT);
            case MIRA -> List.of(Pugiliste.BRUTUS, Pugiliste.LASSIE, Pugiliste.SOLDAT);
        };
    }

    private static String cleCeinture(boolean hardcore) { return "boxe.ceinture." + (hardcore ? "hardcore" : "normal"); }
    public static boolean ceinture(boolean hardcore) { return Sauvegarde.nombre(cleCeinture(hardcore), 0) > 0; }

    /** Les adversaires viennent dans leur tenue de tous les jours. */
    @Override String garderobe(int i) { return i == 0 ? super.garderobe(i) : null; }
    public boolean gagne() { return vainqueur() == 0; }
    public boolean champion() { return gagne() && rang == COMBATS - 1; }
    public boolean neuve() { return neuve; }
    public boolean propre() { return propre; }
    /** Gagné : le suivant. Perdu, ou recommencé : le même combat en normal, tout depuis le début en hardcore. */
    @Override public BoxeADeux nouveau() {
        boolean debut = champion() || !gagne() && hardcore;
        return new Championnat(coins.get(0), hardcore, debut ? 0 : gagne() ? rang + 1 : rang, debut || propre);
    }
    @Override public Duo avec(boolean hardcore) { return new Championnat(coins.get(0), hardcore); }
    @Override public String nom(int i) { return i == 0 ? "TOI" : coins.get(1).nom.toUpperCase(); }
    @Override public String titreFin() { return champion() ? "CHAMPION !" : gagne() ? "TU GAGNES !" : nom(1) + " GAGNE !"; }
    /** Le bouton qui mène à la suite. */
    public String suite() { return champion() ? "RECOMMENCER" : gagne() ? "ADVERSAIRE SUIVANT" : hardcore ? "REPARTIR DU DÉBUT" : "REFAIRE CE COMBAT"; }
    public String bilan() {
        if (!champion()) return "Combat " + (rang + 1) + " / " + COMBATS;
        return !propre ? "Pas de ceinture : une triche était active." : neuve ? "La ceinture est à toi." : "Ta ceinture reste à toi.";
    }

    /** Ce qu'il dit en montant sur le ring. Le Soldat ne parle pas : il fait un geste. */
    private static String replique(Pugiliste p) {
        return switch (p) {
            case SOLDAT -> "… (remonte ses gants, et attend)";
            case BRUTUS -> "Je vais y aller doucement. Non, je plaisante.";
            case MIRA -> "Sans explosifs ? Bon. Je vais improviser.";
            case LASSIE -> "Essaie de me toucher, pour voir.";
            case SERGENT, GEGE -> "";
        };
    }
    @Override public void demarrer() { super.demarrer(); dire(coins.get(1).orateur(), replique(coins.get(1))); ring.mot("Combat " + (rang + 1) + " / " + COMBATS + " · " + coins.get(1).nom, Monde.largeur / 2, 209, "#ffffff", 13, 1.4); }
    /** Gardée aussitôt : fermer le jeu juste après ne la fait pas perdre. */
    @Override void combatFini() {
        super.combatFini();
        if (!champion() || !propre) return;
        neuve = !ceinture(hardcore);
        Sauvegarde.ecrire(cleCeinture(hardcore), 1);
        if (defi()) CombatSergent.rencontrer();
    }
    /** Le hardcore gagné, il reste quelqu'un. */
    public boolean defi() { return champion() && hardcore && propre && !CombatSergent.battu(); }

    /** Une ceinture de champion : cuir et or, ou noire et rouge pour le hardcore. (x, y) : son milieu. */
    public static void dessiner(Graphics2D g, boolean hardcore, double x, double y, double l) {
        double c = l / 24;
        String cuir = hardcore ? "#1c1a20" : "#5a3420", bord = hardcore ? "#4a4650" : "#8a5a34", pierre = hardcore ? "#ff3333" : "#3ab0ff";
        String[] forme = {                                         // # contour, c cuir, b bord, o or, l clair, p pierre
            "        ########        ",
            "  ######ollllooo######  ",
            " #bb#oo#olpppplo#oo#bb# ",
            "#cccollooplllppooollccc#",
            "#cccolpooppppppoolpoccc#",
            "#cccooooopppppooooooccc#",
            " #cc#oo#ooppppoo#oo#cc# ",
            "  ######oooooooo######  ",
            "        ########        " };
        for (int j = 0; j < forme.length; j++) for (int i = 0; i < 24; i++) {
            char k = forme[j].charAt(i);
            if (k != ' ') rect(g, x - l / 2 + i * c, y + (j - 4.5) * c, c * 1.04, c * 1.04, switch (k) { case '#' -> "#0c0808"; case 'c' -> cuir; case 'b' -> bord; case 'o' -> "#e0a020"; case 'l' -> "#fff0a0"; default -> pierre; });
        }
    }
    /** Celles qu'on a déjà, l'une à côté de l'autre à partir de x, ou l'une sous l'autre. */
    public static void ceintures(Graphics2D g, double x, double y, double l, boolean colonne) {
        for (boolean dur : new boolean[] { false, true }) if (ceinture(dur)) { dessiner(g, dur, x + l / 2, y, l); if (colonne) y += l * 0.5; else x += l + 5; }
    }
}
