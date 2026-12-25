package jeu.boxe;

import jeu.base.Monde;

/** Le bot des deux boxeurs du duel. Il voit tout sur l'instant, mais choisit d'encaisser parfois : un combat où personne ne touche ne se regarde pas. */
final class Virtuose implements Combat.Adversaire {
    private enum Reponse { RIEN, ESQUIVE, GARDE, ARRET, ECHANGE }
    private Reponse reponse = Reponse.RIEN;
    private boolean vu, suite;             // il a déjà choisi quoi faire de ce coup ; il vient de réagir à l'état de l'autre
    private Combat.Etat avant;
    private double pause, attente, quand, annule;
    double forme;                  // de quoi dominer un moment, ou être dominé
    boolean fige;                  // il laisse venir la riposte
    boolean tient, presse;         // il survit à 1 PV : il ne fait plus que se défendre ; l'autre le sait, et ne le lâche pas

    @Override public void oublier() { vu = suite = false; avant = Combat.Etat.REPOS; annule = 0; reposer(); }
    private void reposer() { attente = 0; pause = Monde.hasard(0.12, 0.6) * (1 - forme); }
    private static boolean chance(double p) { return Math.random() < p; }

    @Override public void jouer(Combat c, int i, double dt) {
        Combat.Boxeur moi = c.b[i], lui = c.b[1 - i];
        boolean arrive = lui.etat == Combat.Etat.FRAPPE && lui.age < lui.coup.impact;
        if (!arrive) vu = false;
        if (lui.etat != avant) { suite = false; avant = lui.etat; }
        moi.garde = false;
        if (moi.etat == Combat.Etat.FRAPPE) {                      // une feinte : il lève sa garde avant la fin
            if (annule > 0 && moi.coup == Combat.Coup.LOURD && moi.age >= annule) { moi.garde = moi.age < Combat.FEINTE; annule = 0; attente = 0; pause = 0.12; }
            return;
        }
        if (tient) moi.souffle = 1;                                // sa garde ne cède pas
        if (!moi.libre() || fige) return;
        if (tient) {
            if (arrive && !vu) { vu = true; reponse = lui.coup == Combat.Coup.RAPIDE && chance(0.7) ? Reponse.GARDE : Reponse.ESQUIVE; quand = lui.coup.impact - Combat.ESQUIVE / 2; }
            if (arrive) repondre(c, i, moi, lui);
            return;
        }
        if (arrive) { if (!vu) { vu = true; choisir(moi, lui); } repondre(c, i, moi, lui); return; }
        attente += dt;
        switch (lui.etat) {
            case OUVERT -> { if (!suite) { suite = true; punir(c, i, lui.duree - lui.age); } }
            case DECOUVERT -> { if (!suite) { suite = true; frapper(c, i, chance(0.4) ? Combat.Ordre.LOURD : Combat.Ordre.RAPIDE); } }
            case SONNE -> { if (!suite) { suite = true; if (chance(0.7)) frapper(c, i, chance(0.35) ? Combat.Ordre.LOURD : Combat.Ordre.RAPIDE); } }   // il enchaîne
            case REPOS, GARDE -> { if (attente >= (presse ? Math.min(pause, 0.05) : pause)) attaquer(c, i, moi); }
            default -> { }
        }
    }
    private void choisir(Combat.Boxeur moi, Combat.Boxeur lui) {
        double sang = moi.pv < DuelSpectacle.DOS_AU_MUR ? 0.2 : 0, p = Math.random() - sang - forme;   // dos au mur, il se défend mieux
        reponse = switch (lui.coup) {
            case RAPIDE -> p < 0.3 ? Reponse.ESQUIVE : p < 0.62 ? Reponse.GARDE : p < 0.75 ? Reponse.ECHANGE : Reponse.RIEN;
            case LOURD -> p < 0.58 ? Reponse.ESQUIVE : p < 0.74 ? Reponse.ARRET : p < 0.86 ? Reponse.ECHANGE : Reponse.RIEN;
            case UPPERCUT -> moi.jauge >= Combat.JAUGE && chance(0.45) ? Reponse.ECHANGE : p < 0.62 ? Reponse.ESQUIVE : Reponse.RIEN;
        };
        if (moi.souffle < 0.4 && reponse == Reponse.GARDE) reponse = Reponse.ESQUIVE;
        quand = lui.coup == Combat.Coup.RAPIDE ? Combat.Coup.RAPIDE.impact - Combat.ESQUIVE / 2 : lui.coup.impact - Monde.hasard(0.12, 0.31);   // plus il part tôt, plus une feinte le trompe
    }
    private void repondre(Combat c, int i, Combat.Boxeur moi, Combat.Boxeur lui) {
        switch (reponse) {
            case ESQUIVE -> { if (lui.age >= quand) { c.ordonner(i, Combat.Ordre.ESQUIVE); reposer(); } }
            case GARDE -> { moi.garde = true; attente = 0; pause = Monde.hasard(0.02, 0.2); }
            case ARRET -> frapper(c, i, Combat.Ordre.RAPIDE);
            case ECHANGE -> frapper(c, i, Combat.Ordre.valueOf(lui.coup.name()));
            case RIEN -> { }
        }
    }
    private void punir(Combat c, int i, double reste) {
        Combat.Boxeur moi = c.b[i];
        if (moi.jauge >= Combat.JAUGE && reste > Combat.Coup.UPPERCUT.impact && chance(0.7)) frapper(c, i, Combat.Ordre.UPPERCUT);
        else frapper(c, i, reste > Combat.Coup.LOURD.impact && chance(0.3) ? Combat.Ordre.LOURD : Combat.Ordre.RAPIDE);
    }
    private void attaquer(Combat c, int i, Combat.Boxeur moi) {
        if (moi.jauge >= Combat.JAUGE && chance(0.3)) { frapper(c, i, Combat.Ordre.UPPERCUT); return; }
        boolean lourd = chance(0.45);
        frapper(c, i, lourd ? Combat.Ordre.LOURD : Combat.Ordre.RAPIDE);
        if (lourd && chance(0.4)) annule = Monde.hasard(0.2, Combat.FEINTE - 0.03);
    }
    private void frapper(Combat c, int i, Combat.Ordre o) { annule = 0; reposer(); c.ordonner(i, o); }
}
