package jeu.boxe;

import java.util.*;
import jeu.base.Son;
import jeu.partie.Orateur;
import jeu.partie.Scenario;

/** Ce que le Sergent et le zombie se disent pendant leur duel, en bas de l'écran : jamais deux à la fois, et chaque phrase une seule fois par match. */
final class ParolesDuel {
    /** Pour chacun : le zombie, puis le Sergent. Ses grognements sont presque des mots. */
    enum Moment {
        ENTREE("Hrrr… rrring.", "Toi, je t'ai déjà vu esquiver des balles."),
        DEUXIEME("Dhheuuu…", "Bon. Il apprend, lui aussi."),
        DERNIERE("Grrroisss…", "La dernière. Après, l'un de nous deux se recouche."),
        LUTTE("Nnnnggghhh !", "Pousse, le mort. Pousse."),
        RAFALE("Gah ! Dhah ! Gah ! Dhah !", "Plus vite !"),
        ESQUIVE("Hé… hé… hé.", "Trop lent."),
        TOUCHE("Hourgh.", "Ça, je l'ai senti."),
        DOS_AU_MUR("Mmmal… pas… mmmal…", "J'ai connu pire. Un mardi."),
        A_TERRE("…hhhuit… nnneuf… NNNON.", "Pas maintenant."),
        IL_SE_RELEVE("Encccorrre.", "Évidemment."),
        VICTOIRE("Chhhammm… pion.", "Va dormir, champion. Tu l'as mérité."),
        DEFAITE("Mmmerrr… ci.", "Mon entraîneur t'aurait adoré.");
        private final String[] phrases;
        Moment(String zombie, String sergent) { phrases = new String[] { zombie, sergent }; }
    }
    private record Phrase(Moment quand, int qui) { String texte() { return quand.phrases[qui]; } }
    private static final int ZOMBIE = 0, SERGENT = 1;
    static final double DUREE = 2.6;
    private static final double SOUFFLE = 0.3;                         // entre une phrase et sa réponse

    private final Scenario s;
    private final Deque<Phrase> file = new ArrayDeque<>();
    private final Set<Phrase> dites = new HashSet<>();
    private Phrase enCours;
    private String derniere = "";
    private double silence;                // depuis que plus personne ne parle

    ParolesDuel(Scenario s) { this.s = s; }
    /** La phrase affichée est l'une des leurs. */
    boolean enCours() { return !s.sousTitre.isEmpty() && s.sousTitre.equals(derniere); }
    /** Le Sergent est en train de dire autre chose, qu'on ne coupe pas (CombatSergent). */
    private boolean ailleurs() { return !s.sousTitre.isEmpty() && !enCours(); }

    void maj(double dt) {
        silence = s.sousTitre.isEmpty() ? silence + dt : 0;
        if (!file.isEmpty() && silence >= SOUFFLE) parler(file.poll());
    }
    private void parler(Phrase f) {
        if (!dites.add(f)) return;
        if (enCours() && s.ageSousTitre < 1.2) dites.remove(enCours);   // coupée trop tôt pour être lue : il pourra la redire
        enCours = f;
        derniere = f.texte();
        silence = 0;
        s.dire(f.qui == ZOMBIE ? Orateur.BOXEUR : Orateur.SERGENT, derniere);
        if (f.qui == ZOMBIE) Son.effet("grognement");
    }
    /** Un grand moment : l'un parle aussitôt, l'autre lui répond. */
    private void echange(Phrase un, Phrase deux) {
        file.clear();
        if (ailleurs()) { if (un.qui == ZOMBIE) file.add(un); if (deux.qui == ZOMBIE) file.add(deux); return; }
        parler(un);
        file.add(deux);
    }
    /** Plus un mot. */
    void taire() { file.clear(); if (enCours()) s.taire(); }
    void ensemble(Moment m) { echange(new Phrase(m, SERGENT), new Phrase(m, ZOMBIE)); }
    /** Celui qu'on croit K.-O. ; l'autre commente. */
    void relever(int qui) { echange(new Phrase(Moment.A_TERRE, qui), new Phrase(Moment.IL_SE_RELEVE, 1 - qui)); }
    void finir(int gagnant) {
        if (ailleurs()) { file.clear(); return; }
        echange(new Phrase(Moment.VICTOIRE, gagnant), new Phrase(Moment.DEFAITE, 1 - gagnant));
    }
    /** Il le dit si personne n'a parlé depuis assez longtemps ; sinon, ce sera pour une autre fois. */
    void glisser(Moment m, int qui, double calme) {
        Phrase f = new Phrase(m, qui);
        if (file.isEmpty() && s.sousTitre.isEmpty() && silence >= calme && !dites.contains(f)) parler(f);
    }
    /** L'un ou l'autre, et l'autre la fois suivante. */
    void glisser(Moment m) { int qui = Math.random() < 0.5 ? ZOMBIE : SERGENT; if (dites.contains(new Phrase(m, qui))) qui = 1 - qui; glisser(m, qui, SOUFFLE); }
}
