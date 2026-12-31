package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.stream.Stream;
import jeu.Fenetre;
import jeu.base.Images;
import jeu.commandes.Commande;
import jeu.commandes.Reglable;
import jeu.modes.SurMesure;
import jeu.monstres.Espece;
import jeu.persos.Joueur;

/** L'écran « ? » : les touches, et l'entraînement à refaire. */
public final class EcranBriefing extends Menu {
    private static final Font TOUCHE = new Font(Font.SANS_SERIF, Font.BOLD, 13);
    public EcranBriefing(Fenetre f) { super(f); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "MISSION BRIEFING"), x = ui.cx() - Ui.LARGE / 2, l = (Ui.LARGE - 8) / 2;
        ligne(ui, x, y, l, "SE DÉPLACER", "", Stream.concat(noms(Commande.HAUT), noms(Commande.BAS)).toList());
        ligne(ui, x + l + 8, y, l, "TIRER", Joueur.tirAuto ? "" : "(UN APPUI = UN TIR)", noms(Commande.TIR).toList());
        ligne(ui, x, y + 66, l, "ACHETER VIE", "(SI SCORE VERT)", noms(Commande.VIE).toList());
        ligne(ui, x + l + 8, y + 66, l, "POUVOIR SPÉCIAL", "(QUAND LA ★ EST PLEINE)", noms(Commande.POUVOIR).toList());
        ligne(ui, x, y + 132, l, "PAUSE", "", noms(Commande.PAUSE).toList());
        ligne(ui, x + l + 8, y + 132, l, "PASSER LES DISCUSSIONS", "", List.of("Tab"));
        ui.bloc(x, y + 198, Ui.LARGE, 78, Ui.BORD);
        BufferedImage boss = Espece.MASTODONTE.marche[0];
        image(ui.g, SurMesure.connu(Espece.MASTODONTE) ? boss : Images.ombre(boss), x + 10, y + 203, 68, 68);
        ui.ajuste("Toutes les 3 min, un boss débarque : esquive ses attaques.", x + 90, y + 232, 13, false, Ui.LARGE - 104, "#dddddd", -1);
        ui.ajuste("Tes points rapportent des 💀 pour ouvrir des caisses.", x + 90, y + 256, 13, false, Ui.LARGE - 104, "#dddddd", -1);
        ui.bouton("🎯 ENTRAÎNEMENT", x, y + 286, l, 62, 19, Ui.Style.DORE, f::entrainer);
        ui.parDefaut();
        ui.bouton("À L'ATTAQUE !", x + l + 8, y + 286, l, 62, 19, Ui.Style.PLEIN, this::retour);
    }
    /** Deux touches au plus, puis son clic. */
    private static Stream<String> noms(Commande c) { return Stream.concat(c.touches().stream().filter(t -> t >= 0).limit(2), c.touches().stream().filter(t -> t < 0)).map(Reglable::nomTouche).distinct(); }
    private static void ligne(Ui ui, double x, double y, double l, String action, String note, List<String> touches) {
        Graphics2D g = ui.g;
        double tx = x + 12;
        ui.bloc(x, y, l, 58, Ui.BORD);
        for (String t : touches) {
            double large = Math.max(t.equals("Espace") ? 64 : 30, largeur(g, t, TOUCHE) + 16);
            arrondi(g, tx, y + 14.5, large, 29, 6, "#999999");
            arrondi(g, tx, y + 14.5, large, 26, 6, "#e0e0e0");
            texte(g, t, tx + large / 2, y + 32, TOUCHE, "#333333", 0, null);
            tx += large + 7;
        }
        double place = x + l - 12 - tx;
        ui.ajuste(action, x + l - 12, y + (note.isEmpty() ? 34 : 28), 14.4, true, place, Ui.BLANC, 1);
        ui.ajuste(note, x + l - 12, y + 44, 10.1, false, place, "#7dff6a", 1);
    }
}
