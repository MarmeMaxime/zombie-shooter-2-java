package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Langue;
import jeu.base.Playlist;
import jeu.base.Son;
import jeu.progression.Sauvegarde;

/** Les musiques à entendre en partie : on coche, on peut écouter. Une colonne par playlist. */
public final class Jukebox extends Menu {
    private static final double LARGE = 250.7, PAS = 28;
    private final Ecran avant;

    Jukebox(Fenetre f, Ecran avant) { super(f); this.avant = avant; }
    @Override public Ecran dessous() { return avant; }
    @Override public void dessinerFond(Graphics2D g, double dt) { avant.dessinerFond(g, dt); }
    @Override public void retour() { Son.ecouter(null); Son.choixChange(); f.montrer(avant); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "JUKEBOX"), x = ui.cx() - Ui.LARGE / 2;
        ui.ajuste("Coche ce que tu veux entendre en partie. Rien de coché : les playlists habituelles.", ui.cx(), y + 13, 12.5, false, Ui.LARGE - 20, "#cccccc", 0);
        for (Playlist p : Playlist.values()) {
            double ly = y + 24;
            int n = p.cocheesIci(), total = p.morceaux.size();
            ui.onglet(p.nom, n + " / " + total, x, ly, LARGE, 30, n == total, () -> cocher(p.morceaux, p.cocheesIci() < total));
            ly += 36;
            for (Playlist.Morceau m : p.morceaux) { ligne(ui, p, m, x, ly); ly += PAS; }
            x += LARGE + 8;
        }
    }
    private void ligne(Ui ui, Playlist p, Playlist.Morceau m, double x, double y) {
        boolean cochee = Playlist.cochee(m), joue = m.equals(Son.ecoute()), avance = joue && Son.duree() > 0, survol = ui.tuile(x, y, LARGE - 34, PAS - 4, cochee, () -> cocher(List.of(m), !Playlist.cochee(m)));
        ui.cadre(x + 9, y + 6, 12, 12, 1, cochee ? Ui.OR : "#999999");
        if (cochee) ui.texte("✓", x + 15, y + 16.5, 12, true, Ui.OR);
        ui.ajuste(p == Playlist.HARDCORE ? Langue.fixe(m.titre()) : m.titre(), x + 30, y + 16.5, 12.5, true, LARGE - (avance ? 160 : 74), cochee ? Ui.OR : survol ? Ui.BLANC : "#dddddd", -1);
        if (avance) {
            ui.droite(temps(Son.ecoule()) + " / " + temps(Son.duree()), x + LARGE - 42, y + 16, 11, true, Ui.BLANC);
            ui.jauge(x + 2, y + PAS - 8, LARGE - 38, 3, Son.ecoule() / Son.duree(), Ui.ROUGE);
        }
        ui.bouton(joue ? "■" : "▶", x + LARGE - 30, y, 30, PAS - 4, 11, joue ? Ui.Style.CHOISI : Ui.Style.DISCRET, () -> Son.ecouter(m.equals(Son.ecoute()) ? null : m));
    }
    private static String temps(double s) { return (int) s / 60 + ":" + (int) s / 10 % 6 + (int) s % 10; }
    private static void cocher(List<Playlist.Morceau> l, boolean oui) {
        Playlist.cocher(l, oui);
        Sauvegarde.ecrire("musique.jukebox", Playlist.ecrire());
    }
}
