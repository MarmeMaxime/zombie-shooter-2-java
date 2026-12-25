package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.util.List;
import java.util.Set;
import jeu.Fenetre;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;
import jeu.progression.Succes;

/** Tous les succès, sur deux colonnes ; un clic sur un succès débloqué fait porter son titre. */
public class EcranSucces extends EcranListe {
    @Override protected Lieu lieu() { return Lieu.BUREAU; }
    private static final double HAUT = 68, ECART = 7;
    public EcranSucces(Fenetre f) { super(f); }
    @Override public void dessiner(Ui ui) {
        double y = page(ui, "SUCCÈS"), x = ui.cx() - Ui.LARGE / 2;
        String avancee = Succes.avancee(), porte = Progres.titre();
        String[] n = avancee.split("/");
        ui.bloc(x, y, Ui.LARGE, 40, Ui.BORD);
        ui.emoji("u1f3c6", x + 22, y + 20, 20);
        ui.gauche(avancee, x + 40, y + 25, 15, true, Ui.OR);
        ui.jauge(x + 122, y + 16, 215, 9, Double.parseDouble(n[0].strip()) / Double.parseDouble(n[1].strip()), Ui.OR);
        ui.ajuste(porte.isEmpty() ? "Clique sur un succès débloqué pour porter son titre" : "Titre porté : « " + porte + " »", x + Ui.LARGE - 12, y + 25, 12, true, 406, porte.isEmpty() ? "#aaaaaa" : "#ffd700", 1);
        liste(ui, x, y + 47, Ui.LARGE, Ui.HAUT - 47);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        String porte = Sauvegarde.lire("titre", "");
        Set<String> obtenus = Progres.liste("succes");   // une fois par image, pas une fois par case
        List<Succes> tous = Succes.visibles();
        double large = (l - 3 - ECART) / 2;
        for (int i = 0; i < tous.size(); i++) carte(ui, tous.get(i), obtenus.contains(tous.get(i).id()), porte, x + i % 2 * (large + ECART), y + i / 2 * (HAUT + ECART), large);
        return (tous.size() + 1) / 2 * (HAUT + ECART) - ECART;
    }
    private static void carte(Ui ui, Succes s, boolean ok, String porte, double x, double y, double l) {
        boolean titre = ok && porte.equals(s.id()), cache = s.secret() && !ok;
        ui.tuile(x, y, l, HAUT, titre, ok ? () -> Sauvegarde.ecrire("titre", titre ? "" : s.id()) : null);
        if (!ui.g.hitClip((int) x, (int) y - 1, (int) l, (int) HAUT + 3)) return;   // plus haut ou plus bas que la liste
        if (ok && !titre) rect(ui.g, x + 1, y + 1, 3, HAUT - 2, Ui.OR);
        rect(ui.g, x + 10, y + 14, 40, 40, ok ? "#3a3010" : "#111111");
        ui.emoji(ok ? "u1f3c6" : "u1f512", x + 30, y + 34, 21);
        double tx = x + 59, place = l - 69;
        if (cache) {
            ui.gauche("???", tx, y + 24, 13.5, true, "#999999");
            paragraphe(ui.g, "Succès secret. Certains disent qu'on le trouve en désobéissant.", tx, y + 40, place, 12.5, police(10.5, false, 0), "#999999", -1);
            return;
        }
        String gain = s.gain().replace(" · ", "").strip();
        double lg = gain.isEmpty() ? 0 : largeur(ui.g, gain, police(11, true, 0)) + 8;
        ui.ajuste(s.nom(), tx, y + 18, 13.5, true, place - lg, ok ? Ui.BLANC : "#aaaaaa", -1);
        ui.droite(gain, x + l - 10, y + 18, 11, true, ok ? "#ffb04a" : "#888888");
        ui.ajuste(s.description(), tx, y + 32, 10.5, false, place, Ui.GRIS, -1);
        if (ok) {
            ui.ajuste("« " + s.titre() + " »", tx, y + 46, 11, true, place, "#ffd700", -1);
            ui.ajuste(s.commentaire(), tx, y + 60, 10.5, false, place, "#a89a78", -1);
            return;
        }
        int v = Math.min(s.valeur().getAsInt(), s.objectif());
        String ou = v + s.unite() + " / " + s.objectif() + s.unite();
        ui.jauge(tx, y + 47, place - largeur(ui.g, ou, police(10.5, true, 0)) - 10, 6, v / (double) s.objectif(), "#4a90e2");
        ui.droite(ou, x + l - 10, y + 54, 10.5, true, "#aaaaaa");
    }
}
