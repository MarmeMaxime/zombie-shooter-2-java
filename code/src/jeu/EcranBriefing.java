package jeu;

import static jeu.Dessin.*;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.List;
import java.util.stream.Stream;

/** L'écran « ? » : les touches, et l'entraînement à refaire. */
final class EcranBriefing extends EcranListe {
    private static final Font TOUCHE = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    EcranBriefing(Fenetre f) { super(f); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.9);
        double y = ui.carte(450, 376, "MISSION BRIEFING", 40), x = ui.cx() - 193;
        liste(ui, x, y + 66, 396, 300);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        double haut = y;
        y = ligne(ui, x, y + 6, l, "SE DÉPLACER", "", Stream.concat(noms(Commande.HAUT), noms(Commande.BAS)).toList());
        y = ligne(ui, x, y, l, "TIRER", "", noms(Commande.TIR).toList());
        y = ligne(ui, x, y, l, "ACHETER VIE", "(SI SCORE VERT)", noms(Commande.VIE).toList());
        y = ligne(ui, x, y, l, "PAUSE", "", noms(Commande.PAUSE).toList());
        y = ligne(ui, x, y, l, "PASSER LES DISCUSSIONS", "", List.of("Tab"));
        y = ligne(ui, x, y, l, "POUVOIR SPÉCIAL", "(QUAND LA ★ EST PLEINE)", noms(Commande.POUVOIR).toList());
        ui.texte("Toutes les 3 min, un boss débarque : esquive ses attaques.", x + l / 2, y + 18, 10.8, false, Ui.GRIS);
        ui.texte("Tes points rapportent des 💀 pour ouvrir des caisses.", x + l / 2, y + 35, 10.8, false, Ui.GRIS);
        // (un peu moins larges que les lignes : ils grossissent au survol)
        ui.bouton("🎯 ENTRAÎNEMENT", x + 10, y + 52, l - 20, 44, 17.6, Ui.Style.DORE, f::entrainer);
        ui.parDefaut();
        ui.bouton("À L'ATTAQUE !", x + 10, y + 108, l - 20, 40, 17.6, Ui.Style.PLEIN, this::retour);
        return y + 156 - haut;
    }
    /** Deux touches au plus, puis son clic. */
    private static Stream<String> noms(Commande c) { return Stream.concat(c.touches().stream().filter(t -> t >= 0).limit(2), c.touches().stream().filter(t -> t < 0)).map(Reglable::nomTouche).distinct(); }
    private double ligne(Ui ui, double x, double y, double l, String action, String note, List<String> touches) {
        Graphics2D g = ui.g;
        double h = note.isEmpty() ? 49 : 52.5, tx = x + 15;
        ui.zone(x, y, l, h, false, null);   // (une étape au clavier, pour faire défiler)
        arrondi(g, x, y, l, h, 8, "#222222");
        for (String t : touches) {
            double large = Math.max(t.equals("Espace") ? 80 : 30, largeur(g, t, TOUCHE) + 20);
            arrondi(g, tx, y + h / 2 - 14.5, large, 29, 6, "#999999");
            arrondi(g, tx, y + h / 2 - 14.5, large, 26, 6, "#e0e0e0");
            texte(g, t, tx + large / 2, y + h / 2 + 3.5, TOUCHE, "#333333", 0, null);
            tx += large + 10;
        }
        ui.droite(action, x + l - 15, y + (note.isEmpty() ? h / 2 + 5 : 22), 14.4, true, Ui.BLANC);
        ui.droite(note, x + l - 18, y + 40, 10.1, false, "#00ff00");
        return y + h + 10;
    }
}
