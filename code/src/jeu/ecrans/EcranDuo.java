package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.util.List;
import jeu.Fenetre;
import jeu.boxe.BoxeADeux;
import jeu.boxe.Pugiliste;
import jeu.campagne.Campagne;
import jeu.commandes.Commande;
import jeu.commandes.CommandeBoxe;
import jeu.commandes.CommandeDuo;
import jeu.commandes.Manette;
import jeu.modes.Duel;
import jeu.modes.Duo;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.persos.Tenue;
import jeu.progression.Sauvegarde;

/** Avant une partie à deux : le perso de chacun, et ses touches. */
public final class EcranDuo extends Menu {
    private static final double LARGE = 380, HAUT = 198;
    public EcranDuo(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "À DEUX"), x = ui.cx() - Ui.LARGE / 2;
        Duo.Mode mode = Duo.mode();
        boolean duel = mode == Duo.Mode.DUEL, boxe = mode == Duo.Mode.BOXE;
        String[] noms = { "EN ÉQUIPE", "EN DUEL", "BOXE" };
        int n = BoxeADeux.possible() ? 3 : 2;     // (tant que la boxe est fermée, on n'en parle pas)
        double l = (Ui.LARGE - 8 * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            Duo.Mode m = Duo.Mode.values()[i];
            ui.onglet(noms[i], "", x + i * (l + 8), y, l, 34, m == mode, () -> Sauvegarde.ecrire("duo.mode", m.name()));
        }
        List<Pugiliste> gants = boxe ? BoxeADeux.boxeurs(false) : List.of();
        List<Perso> equipe = Duo.equipeChoisie();
        for (int i = 0; i < 2; i++) carte(ui, equipe.get(i), boxe ? gants.get(i) : null, i, x + i * (LARGE + 8), y + 42);
        ui.bloc(x, y + 248, Ui.LARGE, 44, Ui.BORD);
        int temps = Duo.record(f.regles(), "temps");
        ui.texte(boxe ? "Trois manches : le premier à en gagner deux l'emporte." : duel ? "Cinq minutes, chacun ses points : le plus riche gagne. Un coup reçu : -" + Duel.PERTE + " points." : Duo.VIES + " vies et des points pour l'équipe, deux fois plus de zombies.", ui.cx(), y + 266, 12, false, Ui.BLANC);
        ui.texte(boxe ? "Esquive au bon moment, puis contre : le coup fait le double." : duel ? "On n'y meurt pas. Ni crânes, ni records." : temps == 0 ? "Pas encore de record à 2" : "🏅 Record à 2 : " + Campagne.duree(temps) + " · " + Duo.record(f.regles(), "score") + " pts", ui.cx(), y + 283, 12, true, Ui.OR);
        ui.parDefaut();
        ui.bouton("JOUER", x, y + 300, 508, 48, 19, Ui.Style.PLEIN, this::jouer);
        ui.bouton("TOUCHES", x + 516, y + 300, 252, 48, 16, Ui.Style.CONTOUR, this::touches);
    }
    private void touches() { f.montrer(new Options(f, this, Duo.mode() == Duo.Mode.BOXE ? CommandeBoxe.RAPIDE_1 : CommandeDuo.HAUT_1)); }
    private void jouer() {
        f.montrer(new EcranJeu(f, switch (Duo.mode()) {
            case EQUIPE -> new Duo(Duo.equipeChoisie(), f.hardcore, Vertige.sousCafe());
            case DUEL -> new Duel(Duo.equipeChoisie(), f.hardcore, Vertige.sousCafe());
            case BOXE -> new BoxeADeux(BoxeADeux.boxeurs(false));
        }));
    }
    /** gants : celui qui boxe, ou null dans les autres modes. */
    private void carte(Ui ui, Perso p, Pugiliste gants, int i, double x, double y) {
        carteDe(ui, i, "JOUEUR " + (i + 1), x, y, LARGE, HAUT);
        boolean boxe = gants != null;
        if (boxe) boxeurDe(ui, false, i, gants, x, y);
        else {
            heros(ui.g, p, x + 40, y + 26, 110);
            fleches(ui, x + 10, y + 66, 170, () -> Duo.changer(i, -1), () -> Duo.changer(i, 1));
            ui.texte(p.nom.toUpperCase(), x + 95, y + 158, 16, true, Ui.BLANC);
            ui.ajuste(p.nomArme, x + 95, y + 177, 12, true, 170, Ui.ROUGE, 0);
        }
        boolean manette = Manette.branchee() && Duo.manette() == i;
        String[][] l = manette ? new String[][] { { "Bouger", "Stick" }, { "Tirer", "A" }, { "Pouvoir", "X" }, { "Vie", "Y" } }
            : new String[][] { { "Monter", touche(i, Commande.HAUT) }, { "Descendre", touche(i, Commande.BAS) }, { "Tirer", touche(i, Commande.TIR) }, { "Pouvoir", touche(i, Commande.POUVOIR) }, { "Vie", touche(i, Commande.VIE) } };
        if (boxe) l = java.util.Arrays.stream(BoxeADeux.ACTIONS).map(k -> new String[] { BoxeADeux.action(k), BoxeADeux.touche(i, k, false) }).toArray(String[][]::new);
        if (Duo.mode() == Duo.Mode.DUEL) l = java.util.Arrays.copyOf(l, l.length - 1);   // (aucun achat)
        touchesDe(ui, l, x + 200, y + 30, LARGE - 214, 27);
        if (Manette.branchee()) ui.bouton(manette ? "🎮 Manette : oui" : "🎮 Manette : non", x + 200, y + HAUT - 34, LARGE - 214, 26, 12, Ui.Style.CONTOUR, Duo::passerManette);
        else ui.bouton("Changer", x + 200, y + HAUT - 34, LARGE - 214, 26, 12, Ui.Style.CONTOUR, this::touches);
    }
    private static String touche(int i, Commande c) { return CommandeDuo.de(i, c).libelle(); }
}
