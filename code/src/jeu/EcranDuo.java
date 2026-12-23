package jeu;

import static jeu.Dessin.*;
import java.util.List;

/** Avant une partie à deux : le perso de chacun, et ses touches. */
final class EcranDuo extends Menu {
    private static final double LARGE = 294, HAUT = 178;
    EcranDuo(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(660, 384, "À DEUX", 38), x = ui.cx() - 298;
        Duo.Mode mode = Duo.mode();
        boolean duel = mode == Duo.Mode.DUEL, boxe = mode == Duo.Mode.BOXE;
        String[] noms = { "EN ÉQUIPE", "EN DUEL", "BOXE" };
        int n = BoxeADeux.possible() ? 3 : 2;     // (tant que la boxe est fermée, on n'en parle pas)
        double l = (596 - 8 * (n - 1)) / (double) n;
        for (int i = 0; i < n; i++) {
            Duo.Mode m = Duo.Mode.values()[i];
            ui.bouton(noms[i], x + i * (l + 8), y + 57, l, 28, 14, m == mode ? Ui.Style.PLEIN : Ui.Style.CONTOUR, () -> Sauvegarde.ecrire("duo.mode", m.name()));
        }
        List<Pugiliste> gants = boxe ? BoxeADeux.boxeurs(false) : List.of();
        List<Perso> equipe = Duo.equipeChoisie();
        for (int i = 0; i < 2; i++) carte(ui, equipe.get(i), boxe ? gants.get(i) : null, i, x + i * (LARGE + 8), y + 91);
        int temps = Duo.record(f.regles(), "temps");
        ui.texte(boxe ? "Trois manches : le premier à en gagner deux l'emporte." : duel ? "Cinq minutes, chacun ses points : le plus riche gagne. Un coup reçu : -" + Duel.PERTE + " points." : Duo.VIES + " vies et des points pour l'équipe, deux fois plus de zombies.", ui.cx(), y + 284, 11.5, false, Ui.BLANC);
        ui.texte(boxe ? "Esquive au bon moment, puis contre : le coup fait le double." : duel ? "On n'y meurt pas. Ni crânes, ni records." : temps == 0 ? "Pas encore de record à 2" : "🏅 Record à 2 : " + Campagne.duree(temps) + " · " + Duo.record(f.regles(), "score") + " pts", ui.cx(), y + 299, 12, true, Ui.OR);
        ui.parDefaut();
        ui.bouton("JOUER", x, y + 306, 194, 40, 16, Ui.Style.PLEIN, this::jouer);
        ui.bouton("TOUCHES", x + 201, y + 306, 194, 40, 16, Ui.Style.CONTOUR, this::touches);
        ui.bouton("RETOUR", x + 402, y + 306, 194, 40, 16, Ui.Style.CONTOUR, this::retour);
        ui.texte(boxe ? "Feinte : garde-toi au début d'un coup lourd. Trop longue, la garde casse." : "Pause : Échap", ui.cx(), y + 364, 11, false, Ui.GRIS);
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
        String c = Duo.COULEURS[i];
        arrondi(ui.g, x, y, LARGE, HAUT, 6, c);
        arrondi(ui.g, x + 2, y + 2, LARGE - 4, HAUT - 4, 4, "#222222");
        ui.texte("JOUEUR " + (i + 1), x + 80, y + 21, 13, true, c);
        boolean boxe = gants != null;
        Tenue tenue = Tenue.portee(p);
        if (boxe) BoxeADeux.enGarde(ui.g, gants, x + 42, y + 22, 88, temps());
        else Tenue.dessiner(ui.g, tenue, Tenue.sprites(p, tenue).arret(), x + 44, y + 28, 72, 0, temps());
        ui.texte((boxe ? gants.nom : p.nom).toUpperCase(), x + 80, y + 118, 15, true, Ui.BLANC);
        if (!boxe || BoxeADeux.choix()) {
            ui.bouton("◀", x + 12, y + 128, 64, 30, 14, Ui.Style.CONTOUR, () -> { if (boxe) BoxeADeux.choisir(false, i, -1); else Duo.changer(i, -1); });
            ui.bouton("▶", x + 84, y + 128, 64, 30, 14, Ui.Style.CONTOUR, () -> { if (boxe) BoxeADeux.choisir(false, i, 1); else Duo.changer(i, 1); });
        }
        double lx = x + 162, ly = y + 21;
        boolean manette = Manette.branchee() && Duo.manette() == i;
        String[][] l = manette ? new String[][] { { "Bouger", "Stick" }, { "Tirer", "A" }, { "Pouvoir", "X" }, { "Vie", "Y" } }
            : new String[][] { { "Monter", touche(i, Commande.HAUT) }, { "Descendre", touche(i, Commande.BAS) }, { "Tirer", touche(i, Commande.TIR) }, { "Pouvoir", touche(i, Commande.POUVOIR) }, { "Vie", touche(i, Commande.VIE) } };
        if (boxe) l = java.util.Arrays.stream(BoxeADeux.ACTIONS).map(k -> new String[] { BoxeADeux.action(k), BoxeADeux.touche(i, k, false) }).toArray(String[][]::new);
        if (Duo.mode() == Duo.Mode.DUEL) l = java.util.Arrays.copyOf(l, l.length - 1);   // (aucun achat)
        for (String[] t : l) { ui.gauche(t[0], lx, ly, 10.5, false, Ui.GRIS); ui.gauche(t[1], lx, ly + 13, 12, true, Ui.BLANC); ly += 27; }
        if (Manette.branchee()) ui.bouton(manette ? "🎮 Manette : oui" : "🎮 Manette : non", x + 160, y + HAUT - 30, 124, 24, 10.5, Ui.Style.CONTOUR, Duo::passerManette);
        else ui.bouton("Changer", x + 160, y + HAUT - 30, 124, 24, 10.5, Ui.Style.CONTOUR, this::touches);
    }
    private static String touche(int i, Commande c) { return CommandeDuo.de(i, c).libelle(); }
}
