package jeu.boxe;

import static jeu.base.Dessin.*;
import java.util.List;
import java.util.Random;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.commandes.Commande;
import jeu.commandes.Manette;
import jeu.ecrans.Ui;
import jeu.modes.Duo;
import jeu.partie.Orateur;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Apprendre à boxer : une notion à la fois, puis un mannequin qui fait ce qu'on lui demande. Personne n'y tombe, et rien n'y est compté. */
public final class LeconBoxe extends BoxeADeux {
    /** Ce que fait celui d'en face. */
    public enum Exercice {
        RIEN("Rien"), GARDE("Se garder"), RAPIDE("Coup rapide"), LOURD("Coup lourd"), UPPERCUT("Uppercut"), HASARD("Au hasard");
        public final String nom;
        Exercice(String nom) { this.nom = nom; }
    }
    /** Il ne choisit rien : il répète. */
    private static final class Mannequin implements Combat.Adversaire {
        private static final double REPOS = 1.1;
        private final Random r = new Random();
        Exercice exercice = Exercice.RIEN;
        private double attente, couvert, calme, souffle = 1;
        void passer(Exercice e) { exercice = e; oublier(); }
        @Override public void oublier() { attente = 0.8; couvert = calme = 0; }
        @Override public void jouer(Combat c, int i, double dt) {
            Combat.Boxeur q = c.b[i];
            calme = souffle - q.souffle > 0.1 ? 0 : calme + dt;
            if (calme > 0.9) q.souffle = 1;                        // sa garde ne casse que sous les coups
            souffle = q.souffle;
            couvert -= dt;
            q.garde = exercice == Exercice.GARDE || couvert > 0;
            if (q.etat != Combat.Etat.REPOS || exercice == Exercice.RIEN || exercice == Exercice.GARDE) return;
            if ((attente -= dt) > 0) return;
            attente = REPOS;
            Exercice e = exercice == Exercice.HASARD ? Exercice.values()[1 + r.nextInt(4)] : exercice;
            if (e == Exercice.GARDE) { couvert = 1.2; return; }
            if (e == Exercice.UPPERCUT) q.jauge = Combat.JAUGE;
            c.ordonner(i, Combat.Ordre.valueOf(e.name()));
        }
    }
    /** Une leçon : son nom, ce qu'en dit le Sergent, la consigne, les gestes à montrer, ce que fait le mannequin, et combien de fois la réussir. */
    private record Lecon(String nom, String sergent, String consigne, Commande une, Commande deux, Exercice exercice, int fois) { }
    private static final List<Lecon> LECONS = List.of(
        new Lecon("Coup rapide", "Frappe vite. Le mannequin ne t'en voudra pas.",
            "Touche-le trois fois.", Commande.TIR, null, Exercice.RIEN, 3),
        new Lecon("La garde", "Lève les poings. Ton visage n'est pas une garde.",
            "Elle arrête les coups rapides. Tiens-la, et bloque deux coups.", Commande.BAS, null, Exercice.RAPIDE, 2),
        new Lecon("Casser une garde", "Personne ne se cache éternellement. Insiste.",
            "Une garde s'use à chaque coup. Enchaîne les coups rapides jusqu'à ce que la sienne casse.", Commande.TIR, null, Exercice.GARDE, 1),
        new Lecon("L'esquive", "Le meilleur coup, c'est celui que tu ne prends pas.",
            "Un « ! » annonce un coup lourd. Dès que tu le vois, esquive. Deux fois.", Commande.HAUT, null, Exercice.LOURD, 2),
        new Lecon("Punir", "Il a raté ? Fais-lui regretter.",
            "Un coup esquivé le laisse ouvert. Esquive, puis frappe tout de suite : le coup fait le double.", Commande.HAUT, Commande.TIR, Exercice.LOURD, 1),
        new Lecon("Coup lourd", "Il se cache derrière ses gants ? Passe à travers.",
            "La garde ne l'arrête pas. Passe la sienne.", Commande.VIE, null, Exercice.GARDE, 1),
        new Lecon("La feinte", "Mens-lui. C'est le seul endroit où je l'autorise.",
            "Lance un coup lourd, puis garde-toi aussitôt : il s'annule.", Commande.VIE, Commande.BAS, Exercice.RIEN, 1),
        new Lecon("L'uppercut", "Garde celui-là pour le bon moment. Le bon moment, c'est maintenant.",
            "Il lui faut une jauge pleine : la tienne l'est. Place-le.", Commande.POUVOIR, null, Exercice.RIEN, 1));
    static final double[] VITESSES = { 1, 0.5, 0.25 };

    private final Mannequin mannequin;
    private int numero, reussis, vitesse, apprises;   // apprises : les leçons réussies, pas passées
    private boolean pleine, gardait;
    private double bravo;
    private boolean accueil;               // il souhaite la bienvenue, puis passe à la première leçon

    public LeconBoxe(List<Pugiliste> coins) { this(coins, new Mannequin()); }
    private LeconBoxe(List<Pugiliste> coins, Mannequin m) { super(coins, new int[2], false, m); mannequin = m; }
    @Override public BoxeADeux nouveau() { return new LeconBoxe(coins); }
    @Override public Duo avec(boolean hardcore) { return nouveau(); }
    @Override public String nom(int i) { return i == 0 ? "TOI" : "MANNEQUIN"; }
    @Override public String musique() { return "entrainement"; }
    @Override public boolean enMatch() { return false; }
    @Override public void demarrer() { super.demarrer(); commencer(0); dire(Orateur.SERGENT, "Recrue ! Ici, pas de fusil. Tes poings, tes pieds, et moi qui crie."); accueil = true; }

    public boolean libre() { return numero >= LECONS.size(); }
    public int numero() { return numero; }
    public Exercice exercice() { return mannequin.exercice; }
    public boolean pleine() { return pleine; }
    public double vitesse() { return VITESSES[vitesse]; }

    private void commencer(int n) {
        if (n < LECONS.size()) dire(Orateur.SERGENT, LECONS.get(n).sergent); else taire();
        numero = n;
        reussis = 0;
        bravo = 0;
        mannequin.passer(libre() ? Exercice.RIEN : LECONS.get(n).exercice);
    }
    void suivante() { if (!libre()) commencer(numero + 1); }
    public void toutPasser() { commencer(LECONS.size()); }
    public void choisir(Exercice e) { if (libre()) mannequin.passer(e); }
    void remplir() { if (libre()) pleine = !pleine; }
    void ralentir() { if (libre()) vitesse = (vitesse + 1) % VITESSES.length; }
    /** Les flèches ; à la manette, la croix pour les côtés, LB et RB pour le haut et le bas (sa croix esquive et se garde déjà). */
    public void fleche(int dx, int dy) {
        if (!libre()) { if (dx > 0) suivante(); return; }
        if (dx != 0) choisir(Exercice.values()[Math.floorMod(mannequin.exercice.ordinal() + dx, Exercice.values().length)]);
        if (dy < 0) remplir();
        if (dy > 0) ralentir();
    }

    private void reussir(int lecon) {
        if (numero != lecon || bravo > 0 || ++reussis < LECONS.get(numero).fois) return;
        bravo = 1.1;
        if (++apprises == LECONS.size() && propre) { Progres.auMoins("boxe.diplome", 1); Progres.verifierSucces(); Sauvegarde.sauver(); }
        Son.effet("succes");
        ring.mot("RÉUSSI !", Monde.largeur / 2, 215, "#7aff9a", 24, 1);
    }
    @Override public void maj(double dt) {
        dt *= vitesse();
        for (Combat.Boxeur q : combat.b) if (q.pv <= Combat.Coup.UPPERCUT.puni) q.pv = Combat.PV;   // personne ne tombe
        if (pleine || numero == LECONS.size() - 1) combat.b[0].jauge = Combat.JAUGE;
        gardait = combat.b[1].etat == Combat.Etat.GARDE;
        super.maj(dt);
        if (accueil && sousTitre.isEmpty()) { accueil = false; if (numero == 0) dire(Orateur.SERGENT, LECONS.get(0).sergent); }
        if (bravo > 0 && (bravo -= dt) <= 0) { suivante(); if (libre()) dire(Orateur.SERGENT, "C'est moins pire que prévu. Ne le répète à personne."); }
    }
    @Override public void touche(int qui, Combat.Coup c, int degats, boolean contre) {
        super.touche(qui, c, degats, contre);
        if (qui == 0) return;
        if (c == Combat.Coup.RAPIDE) reussir(0);
        if (contre) reussir(4);
        if (c == Combat.Coup.LOURD && gardait) reussir(5);
        if (c == Combat.Coup.UPPERCUT) reussir(7);
    }
    @Override public void bloque(int qui) { super.bloque(qui); if (qui == 0) reussir(1); }
    @Override public void casse(int qui) { super.casse(qui); if (qui == 1) reussir(2); }
    @Override public void esquive(int qui, Combat.Coup c) { super.esquive(qui, c); if (qui == 0) reussir(3); }
    @Override public void feinte(int qui) { super.feinte(qui); if (qui == 0) reussir(6); }

    /* ---------- L'interface, autour du ring ---------- */
    public void interfaceLecon(Ui ui, Runnable quitter) {
        double l = 196, x = 12, y = 178, d = ui.l - 12 - l;
        if (libre()) {
            fond(ui, x, y, l, 112);
            ui.gauche("MANNEQUIN LIBRE", x + 12, y + 20, 13, true, Ui.OR);
            for (int k = 0; k < ACTIONS.length; k++) {
                ui.gauche(action(ACTIONS[k]), x + 12, y + 40 + k * 15, 11, false, Ui.GRIS);
                ui.droite(touche(0, ACTIONS[k], true), x + l - 12, y + 40 + k * 15, 11, true, Ui.BLANC);
            }
            y -= 20;                                           // (la place de ce que dit le Sergent, en bas)
            fond(ui, d, y, l, 206);
            ui.gauche("Ce qu'il fait ◀ ▶", d + 10, y + 17, 11, true, Ui.OR);
            for (Exercice e : Exercice.values()) ui.bouton(e.nom, d + 10 + e.ordinal() % 2 * 90, y + 25 + e.ordinal() / 2 * 29, 86, 25, 10, e == exercice() ? Ui.Style.CHOISI : Ui.Style.CONTOUR, () -> choisir(e));
            ui.bouton(pleine ? "Jauge toujours pleine" : "Jauge normale", Manette.branchee() ? "LB" : "▲", d + 10, y + 115, 176, 25, 11, pleine ? Ui.Style.CHOISI : Ui.Style.CONTOUR, this::remplir);
            ui.bouton("Vitesse : " + (int) (vitesse() * 100) + " %", Manette.branchee() ? "RB" : "▼", d + 10, y + 144, 176, 25, 11, vitesse > 0 ? Ui.Style.CHOISI : Ui.Style.CONTOUR, this::ralentir);
            ui.bouton("Quitter", d + 10, y + 173, 176, 25, 11, Ui.Style.DISCRET, quitter);
            return;
        }
        Lecon c = LECONS.get(numero);
        int n = lignes(ui.g, c.consigne, l - 24, police(12, false, 0));
        double h = 78 + n * 15.5 + (c.deux != null ? 18 : 0);
        fond(ui, x, y, l, h);
        ui.gauche("Leçon " + (numero + 1) + " / " + LECONS.size(), x + 12, y + 17, 10.5, false, Ui.GRIS);
        if (c.fois > 1) ui.droite(Math.min(reussis, c.fois) + " / " + c.fois, x + l - 12, y + 17, 12, true, "#7aff9a");
        ui.gauche(c.nom, x + 12, y + 36, 15, true, Ui.OR);
        double suite = paragraphe(ui.g, c.consigne, x + 12, y + 54, l - 24, 15.5, police(12, false, 0), Ui.BLANC, -1);
        for (Commande k : c.deux == null ? new Commande[] { c.une } : new Commande[] { c.une, c.deux }) {
            ui.gauche(action(k), x + 12, suite + 7, 12, false, Ui.GRIS);
            ui.droite(touche(0, k, true), x + l - 12, suite + 7, 13, true, COULEURS[0]);
            suite += 18;
        }
        fond(ui, d, y, l, 98);
        ui.bouton("Leçon suivante", "▶", d + 10, y + 10, 176, 25, 11.5, Ui.Style.CONTOUR, this::suivante);
        ui.bouton("Mannequin libre", d + 10, y + 38, 176, 25, 11.5, Ui.Style.CONTOUR, this::toutPasser);
        ui.bouton("Quitter", d + 10, y + 66, 176, 25, 11.5, Ui.Style.DISCRET, quitter);
    }
    private static void fond(Ui ui, double x, double y, double l, double h) {
        ui.g.setColor(new java.awt.Color(0, 0, 0, 200));
        rect(ui.g, x, y, l, h);
    }
}
