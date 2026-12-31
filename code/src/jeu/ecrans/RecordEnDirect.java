package jeu.ecrans;

import static jeu.base.Dessin.*;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Le record du perso, pendant la partie : on le voit approcher, puis tomber, une seule fois. En solo, en Classique (les points) et en Vagues (la vague).
 *  Il ne fait que regarder : c'est EcranJeu et Suivi qui gardent les records. */
final class RecordEnDirect {
    private static final double DUREE = 2.2;
    private final Partie p;
    private final int record;      // celui à battre (0 : aucun, on n'en parle pas)
    private boolean battu;
    private double age = 99;

    RecordEnDirect(Partie p) {
        this.p = p;
        boolean vagues = p.vagues != null;
        record = p.scenario != null ? 0 : Progres.compte(Sauvegarde.cle(p.joueur.perso, p.regles(), vagues, vagues ? "vague" : "score"));
    }
    /** La partie reprise l'avait déjà battu. */
    void dejaBattu() { battu = true; }

    void maj(double dt) {
        age += dt;
        if (record <= 0 || battu || !p.suivi.actif) return;
        if (p.vagues != null ? !p.vagues.battu : p.gagnes <= record) return;   // (une vague compte quand elle est finie)
        battu = true;
        age = 0;
        Son.effet("fanfare");
    }
    /** En Vagues, la boutique attend qu'on l'ait lu. */
    boolean annonce() { return age < DUREE; }

    /** Combien il manque (0 : on en est encore loin, ou il n'y a rien à dire). */
    int reste() {
        if (record <= 0 || battu || !p.suivi.actif) return 0;
        if (p.vagues != null) { int n = record + 1 - p.vagues.numero + 1; return p.vagues.numero > 1 && n >= 1 && n <= 2 ? n : 0; }
        int n = record - p.gagnes + 1;
        return p.gagnes > 0 && n <= Monde.borner(record * 0.15, 20, 300) ? n : 0;
    }

    void dessiner(Ui ui) {
        int n = reste();
        if (n > 0) {
            String t = p.vagues == null ? "Record dans " + n : n == 1 ? "Record dans 1 vague" : "Record dans " + n + " vagues";
            double l = largeur(ui.g, t, police(11.5, true, 0)) + 14, x = ui.l - 10 - l;
            ui.g.setColor(new java.awt.Color(12, 10, 14, 165));
            rect(ui.g, x, 48, l, 19);
            ui.gauche(t, x + 7, 61.5, 11.5, true, Ui.OR);
        }
        if (!annonce()) return;
        double t = age / DUREE, a = t < 0.1 ? t / 0.1 : t < 0.75 ? 1 : 1 - (t - 0.75) / 0.25, y = p.boss != null ? 150 : 128;   // (sous la bulle d'une annonce, au-dessus d'un bandeau)
        String mot = "NOUVEAU RECORD !";
        double taille = 32;
        var avant = ui.g.getTransform();
        ui.grossir(0, y - 26, ui.l, 34, t < 0.1 ? 1.5 - 0.5 * t / 0.1 : 1);
        alpha(ui.g, a);
        lueur(ui.g, mot, ui.cx(), y, police(taille, true, 4), "#000000", 10);
        texte(ui.g, mot, ui.cx(), y, police(taille, true, 4), Ui.OR, 0, "#8a0000");
        alpha(ui.g, 1);
        ui.g.setTransform(avant);
    }
}
