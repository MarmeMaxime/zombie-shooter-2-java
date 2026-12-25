package jeu.boxe;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.commandes.Commande;
import jeu.modes.Duo;
import jeu.partie.Orateur;
import jeu.persos.Joueur;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Après la ceinture du hardcore, celui qui commentait depuis le début pose son chapeau et monte sur le ring.
 *  Mêmes règles que les autres : il est seulement patient, menteur, et il s'habitue à toi d'une manche à l'autre. */
public final class CombatSergent extends BoxeADeux {
    private enum Etape { CEINTURE, SILENCE, MONTE, CHAPEAU, PAROLE }
    private static final List<Etape> PREMIERE = List.of(Etape.values()), DEFI = List.of(Etape.MONTE, Etape.CHAPEAU);
    private static final String VU = "boxe.sergent.vu", BATTU = "boxe.sergent", RACONTE = "boxe.sergent.raconte";
    /** Ce que lui répétait son entraîneur : pour qui a tout gagné sur le ring (Affiche). */
    private static final List<String> METHODE = List.of("Mon vieil entraîneur répétait toujours : deux en haut, deux en bas, gauche, droite, gauche, droite.",
        "B, A, et tu entres. J'ai jamais compris.", "Il le récitait aussi à l'envers. Il disait que ça réveillait les morts.");

    private final boolean essai;           // lancé par la console : rien n'est retenu
    private final boolean arrivee;         // il interrompt la remise de la ceinture ; sinon, c'est toi qui viens le chercher
    private final List<Etape> etapes;
    private int rang = -1;                 // l'étape en cours
    private double depuis;
    private Son.Voix fanfare;
    private int conte = -1;                // où il en est de cette histoire, ou -1

    public CombatSergent(Pugiliste moi, boolean arrivee) { this(moi, arrivee, false); }
    public CombatSergent(Pugiliste moi, boolean arrivee, boolean essai) { this(moi, arrivee, essai, new int[2]); }
    private CombatSergent(Pugiliste moi, boolean arrivee, boolean essai, int[] victoires) {
        super(List.of(moi, Pugiliste.SERGENT), victoires, true, Pugiliste.SERGENT.bot(true));
        this.arrivee = arrivee;
        this.essai = essai;
        etapes = arrivee ? PREMIERE : DEFI;
    }

    /* ---------- Ce qu'on retient ---------- */
    /** Il est déjà monté sur le ring : on peut retourner le défier. */
    public static boolean rencontre() { return Sauvegarde.nombre(VU, 0) > 0; }
    public static boolean battu() { return Sauvegarde.nombre(BATTU, 0) > 0; }
    /** Comme si on l'avait battu (console). */
    public static void debloquer() { rencontrer(); Sauvegarde.ecrire(BATTU, 1); }
    public static void rencontrer() { Sauvegarde.ecrire(VU, 1); }

    @Override public BoxeADeux nouveau() { return new CombatSergent(coins.get(0), false, essai, victoires); }
    @Override public Duo avec(boolean hardcore) { return nouveau(); }
    @Override public String nom(int i) { return i == 0 ? "TOI" : "SERGENT"; }
    @Override public String titreFin() { return vainqueur() == 0 ? "TU GAGNES !" : "LE SERGENT GAGNE !"; }
    @Override public String musique() { return arrivee ? "" : musiqueDuCombat(); }
    private String musiqueDuCombat() { return duel() ? DuelSpectacle.MUSIQUE : "hardcore"; }
    @Override boolean compte() { return false; }
    @Override double apres() { return vainqueur() < 0 ? super.apres() : conte >= 0 ? Double.MAX_VALUE : 5; }
    @Override public void maj(double dt) {
        super.maj(dt);
        if (conte < 0 || !sousTitre.isEmpty()) return;
        conte = conte + 1 < METHODE.size() ? conte + 1 : -1;
        if (conte >= 0) parler(METHODE.get(conte));
    }
    @Override public void arreter() { couper(); }
    private void couper() { if (fanfare != null) fanfare.arreter(0); fanfare = null; }

    @Override public void mancheCommence(int numero) {
        if (numero == 1) { couper(); Son.ambiance(musiqueDuCombat()); }
        if (numero == 2) parler("Bien. J'arrête de m'échauffer.");
        if (numero == 3) parler("Celle-là, je ne l'ai apprise à personne.");
    }
    /** Gardé aussitôt, comme une ceinture. */
    @Override void combatFini() {
        if (!essai && Affiche.permise() && (Sauvegarde.nombre(RACONTE, 0) == 0 || Math.random() < 0.2)) {
            Sauvegarde.ecrire(RACONTE, 1);
            conte = 0;
            parler(METHODE.getFirst());
            return;                                                    // (il est déjà battu : rien d'autre à retenir)
        }
        if (vainqueur() == 1) { parler("La ceinture est à toi. Le ring est à moi. Reviens quand tu veux."); return; }
        parler("J'ai glissé. … Bien joué, recrue.");
        if (essai || !propre || battu()) return;
        Sauvegarde.ecrire(BATTU, 1);
        Progres.annoncer("🥊 Nouveau boxeur : le Sergent est jouable en boxe !");
        Progres.verifierSucces();
    }
    private void parler(String t) { dire(Orateur.SERGENT, t); }

    /* ---------- Son arrivée ---------- */
    @Override boolean entree() { return true; }
    private Etape etape() { return rang < 0 || rang >= etapes.size() ? null : etapes.get(rang); }
    private static double duree(Etape e, boolean arrivee) { return switch (e) { case CEINTURE -> 2.8; case SILENCE -> 2.6; case MONTE -> arrivee ? 1.8 : 2.4; case CHAPEAU -> arrivee ? 3 : 1.4; case PAROLE -> 3.8; }; }
    /** Où en est cette étape, de 0 (pas commencée) à 1 (passée), si elle prenait tant de secondes. */
    private double part(Etape e, double s) {
        int i = etapes.indexOf(e);
        return rang > i ? 1 : rang < i ? 0 : Math.min(1, depuis / s);
    }
    @Override boolean entre(double dt) {
        depuis += dt;
        if (rang >= 0 && depuis < duree(etapes.get(rang), arrivee)) return false;
        return suite();
    }
    /** L'étape suivante ; rend true si le combat peut commencer. */
    private boolean suite() {
        rang++;
        depuis = 0;
        if (etape() == null) { taire(); return true; }
        switch (etape()) {
            case CEINTURE -> { fanfare = Son.effet("fanfare"); ring.chauffer(1); combat.b[0].etat = Combat.Etat.VICTOIRE; }
            case SILENCE -> { couper(); combat.b[0].etat = Combat.Etat.REPOS; parler("Coupez-moi cette musique."); }
            case MONTE -> { if (!arrivee) parler("Encore toi ? Tiens-moi mon chapeau."); }
            case CHAPEAU -> { Son.effet("esquive"); if (arrivee) parler("Que personne ne touche au chapeau."); }
            case PAROLE -> parler("Tu as battu tout le monde, recrue. Tout le monde sauf moi.");
        }
        return false;
    }
    /** Un coup rapide passe à la suite. */
    @Override public boolean commande(Joueur j, Commande c, boolean appui) {
        if (conte >= 0 && appui && c == Commande.TIR) { if (ageSousTitre > 0.8) taire(); return true; }
        if (etape() != null && appui && c == Commande.TIR) { depuis = 99; return true; }
        return super.commande(j, c, appui);
    }

    /* ---------- Dessin ---------- */
    @Override boolean present(int i) { return i == 0 || part(Etape.MONTE, 1) > 0; }
    @Override double decalage(int i) { return i == 0 ? 0 : -400 * (1 - part(Etape.MONTE, 1.6)); }
    private static final BufferedImage CHAPEAU = Images.une("campagne/sergent/repos").getSubimage(20, 0, 22, 9);
    /** Tant qu'il l'a sur la tête : dans le même miroir que lui. */
    @Override void parer(Graphics2D g, int i, double x, double y) {
        if (i == 1 && part(Etape.CHAPEAU, 0.6) == 0) image(g, CHAPEAU, x + 14 * ECH, y + 2 * ECH, 22 * ECH, 9 * ECH);
    }
    @Override void decorer(Graphics2D g) {
        double q = part(Etape.CHAPEAU, 0.6), l = 22 * ECH, h = 9 * ECH, m = Monde.largeur / 2;
        if (q > 0) {                                                   // de sa tête au poteau, en cloche ; il y reste tout le combat
            double x0 = m + ECART + 29 * ECH - 36 * ECH, y0 = Ring.SOL - 69 * ECH, x1 = m + 270 - l / 2, y1 = 284 - h * 0.8;
            image(g, CHAPEAU, x0 + (x1 - x0) * q, y0 + (y1 - y0) * q - 70 * Math.sin(Math.PI * q), l, h);
        }
        if (arrivee && (etape() == Etape.CEINTURE || etape() == Etape.SILENCE)) {   // la ceinture descend au bout de ses deux cordes, jusqu'au-dessus du champion
            double bas = part(Etape.CEINTURE, 2.4), x = m - ECART, y = -20 + 160 * bas * (2 - bas);
            rect(g, x - 40, 0, 2, y, "#d8c9a4"); rect(g, x + 38, 0, 2, y);
            Championnat.dessiner(g, true, x, y, 120);
        }
    }
}
