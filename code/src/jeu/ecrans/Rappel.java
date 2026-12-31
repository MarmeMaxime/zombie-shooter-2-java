package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Font;
import jeu.base.Langue;
import jeu.campagne.Campagne;
import jeu.campagne.Mission;
import jeu.commandes.Commande;
import jeu.commandes.Manette;
import jeu.modes.Entrainement;
import jeu.partie.Conseils;
import jeu.partie.Partie;
import jeu.progression.Progres;
import jeu.persos.Joueur;

/** Une ligne en bas de l'écran, sans arrêter le jeu : les touches au début de la première mission si l'on n'a pas fait l'entraînement, et comment on tire pendant celui-ci. */
public final class Rappel {
    private static final String VU = "touches";
    private static final double DEBUT = 1.9, COURT = 5, LONG = 20;   // (la discussion du début commence à 1,7 s)
    private final Partie p;
    private final boolean voulu;
    private double depuis = -1, y;
    private boolean bouge, tire, fini;

    Rappel(Partie p) {
        this.p = p;
        voulu = p.scenario instanceof Mission m && m.id().equals("c1m1") && !m.bebe && Conseils.actifs && !Campagne.passee("c1m1") && !Progres.liste("conseilsVus").contains(VU);
    }
    /** Il connaît ses touches : plus besoin de les lui montrer. */
    public static void connu() { Progres.ajouter("conseilsVus", VU); }

    void dessiner(Ui ui) {
        if (p.scenario instanceof Entrainement e) { if (e.tir() && !Joueur.tirAuto) ligne(ui, (Manette.sert ? "[A]" : touche(Commande.TIR)) + " · " + Langue.traduire("Un appui = un tir"), 1); return; }
        if (!voulu || fini || p.temps < DEBUT || p.scenario.termine()) return;
        if (depuis < 0) { depuis = p.temps; y = p.joueur.y; }
        bouge |= Math.abs(p.joueur.y - y) > 15;
        tire |= p.joueur.recharge > 0;
        double age = p.temps - depuis;
        if (age > LONG || age > COURT && bouge && tire) { fini = true; connu(); return; }
        String tirer = Joueur.tirAuto ? "tirer" : "tirer : un appui, un tir";
        ligne(ui, Manette.sert ? Langue.traduire("Stick : bouger") + " · [A] " + Langue.traduire(tirer)
            : touche(Commande.HAUT) + " " + touche(Commande.BAS) + " " + Langue.traduire("bouger") + " · " + touche(Commande.TIR) + " " + Langue.traduire(tirer), Math.min(1, age * 4));
    }
    private static String touche(Commande c) { return "[" + Langue.traduire(c.libelle()) + "]"; }
    private void ligne(Ui ui, String t, double opacite) {
        String texte = Langue.fixe(t);
        Font police = police(14, true, 0);
        double l = largeur(ui.g, texte, police) + 28, y = ui.h - 38 - (p.scenario.sousTitre.isEmpty() ? 0 : 44);
        alpha(ui.g, 0.65 * opacite); rect(ui.g, ui.cx() - l / 2, y, l, 26, "#000000");
        alpha(ui.g, opacite); texte(ui.g, texte, ui.cx(), y + 18, police, Ui.BLANC, 0, null);
        alpha(ui.g, 1);
    }
}
