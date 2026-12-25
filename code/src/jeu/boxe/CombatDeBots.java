package jeu.boxe;

import java.util.List;
import jeu.base.Dessin;
import jeu.base.Monde;
import jeu.ecrans.EcranStats;
import jeu.modes.Duo;

/** Deux bots sur le ring, chacun avec sa façon de se battre : on regarde, et on parie si on veut. Rien n'y compte pour les succès. */
public final class CombatDeBots extends BoxeADeux {
    public static final String CLE = "boxe.bots";
    private final Combat.Adversaire gauche;
    public final Pari pari;                       // ou null
    private boolean paye;

    public CombatDeBots(List<Pugiliste> coins, boolean hardcore) { this(coins, hardcore, null); }
    public CombatDeBots(List<Pugiliste> coins, boolean hardcore, Pari pari) { this(coins, new int[2], hardcore, pari); }
    private CombatDeBots(List<Pugiliste> coins, int[] victoires, boolean hardcore, Pari pari) { super(coins, victoires, hardcore, coins.get(1).entreBots(hardcore, coins.get(0))); gauche = coins.get(0).entreBots(hardcore, coins.get(1)); this.pari = pari; }
    /** Ceux qu'on peut y envoyer : ceux qu'on joue, et ceux qu'on peut affronter. */
    public static List<Pugiliste> arene() {
        List<Pugiliste> l = new java.util.ArrayList<>(Pugiliste.disponibles());
        if (CombatSergent.rencontre() && !l.contains(Pugiliste.SERGENT)) l.add(Pugiliste.SERGENT);
        l.add(Pugiliste.GEGE);             // la boxe s'ouvre en le battant
        return l;
    }
    public static List<Pugiliste> choisis() { return boxeurs(CLE, arene()); }
    public static void changer(int cote, int sens) { choisir(CLE, arene(), cote, sens); }
    @Override String garderobe(int i) { return CLE; }
    @Override Combat.Adversaire aGauche() { return gauche; }
    @Override boolean compte() { return false; }
    @Override public BoxeADeux nouveau() { return new CombatDeBots(coins, victoires, hardcore, null); }
    @Override public Duo avec(boolean hardcore) { return new CombatDeBots(coins, hardcore); }
    /** Le bot parfait n'entre pas dans un combat où l'on a misé, ni dans la peau de Gégé, qui n'a qu'un coup. */
    @Override public boolean remplace() { return pari == null && (coins.get(0) != Pugiliste.GEGE || Parfait.peau) && super.remplace(); }
    public boolean gagne() { return pari != null && vainqueur() == pari.cote() && propre; }
    /** Payé aussitôt : fermer le jeu juste après ne fait rien perdre. */
    @Override void combatFini() { if (gagne() && !paye) { paye = true; pari.payer(); } }
    /** Ce que le pari a donné ; perdu de peu, on le dit. */
    public String bilan() {
        if (gagne()) return "PARI GAGNÉ : +" + EcranStats.nombre(pari.gain()) + " 💀";
        String perdu = "PARI PERDU : -" + EcranStats.nombre(pari.mise()) + " 💀";
        int pv = (int) Math.ceil(combat.b[1 - pari.cote()].pv);
        return vainqueur() != pari.cote() && manches[pari.cote()] == POUR_GAGNER - 1 && pv <= 30 ? perdu + " · à " + pv + " PV près" : perdu;
    }
    @Override void decorer(java.awt.Graphics2D g) {
        if (pari == null) return;
        String t = "Ta mise : " + EcranStats.nombre(pari.mise()) + " 💀 sur " + nom(pari.cote()) + " " + Pari.ecrire(pari.taux());
        java.awt.Font police = Dessin.police(12, true, 0);
        double l = Dessin.largeur(g, t, police) + 24, m = Monde.largeur / 2;
        Dessin.teinte(g, 0, 0.75); Dessin.rect(g, m - l / 2, 366, l, 22);
        Dessin.texte(g, t, m, 381, police, Duo.COULEURS[pari.cote()], 0, null);
    }
    @Override public String nom(int i) { return coins.get(i).nom.toUpperCase(); }
    @Override public String titreFin() { return nom(Math.max(0, vainqueur())) + " GAGNE !"; }
}
