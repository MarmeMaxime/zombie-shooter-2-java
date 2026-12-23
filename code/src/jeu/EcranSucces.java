package jeu;

import static jeu.Dessin.*;

class EcranSucces extends EcranListe {
    EcranSucces(Fenetre f) { super(f); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.9);
        double y = ui.carte(640, 393, "SUCCÈS", 41), x = ui.cx() - 300;
        ui.texte(Succes.avancee() + " succès · clique sur un succès débloqué pour porter son titre", ui.cx(), y + 65, 11.5, false, "#aaaaaa");
        liste(ui, x, y + 73.7, 600, 250);
        fermer(ui, x, y + 333.7);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        double debut = y;
        String porte = Sauvegarde.lire("titre", "");
        java.util.Set<String> obtenus = Progres.liste("succes");   // une fois par image, pas une fois par ligne
        for (Succes s : Succes.visibles()) {
            boolean ok = obtenus.contains(s.id()), titre = ok && porte.equals(s.id()), cache = s.secret() && !ok;
            boolean survol = ui.ligne(x, y, l, 53, titre ? "#2a2410" : "#151515", titre ? "#ffd700" : ok ? "#6a5a1a" : "#333333", ok ? () -> Sauvegarde.ecrire("titre", titre ? "" : s.id()) : null);
            if (!ui.g.hitClip((int) x, (int) y - 1, (int) l, 56)) { y += 57; continue; }   // plus haut ou plus bas que la liste
            if (survol && ok) rect(ui.g, x + 1, y + 1, l - 2, 51, "#2a2410");
            int v = Math.min(s.valeur().getAsInt(), s.objectif());
            alpha(ui.g, ok ? 1 : 0.75);
            ui.texte(ok ? "🏆" : "🔒", x + 22, y + 33, 19.2, false, Ui.BLANC);
            ui.gauche(cache ? "???" : s.nom(), x + 45, y + 16.5, 12, true, ok ? "#eeeeee" : "#777777");
            String detail = cache ? "Succès secret. Certains disent qu'on le trouve en désobéissant."
                : s.description() + " · " + (ok ? "fait" : v + s.unite() + " / " + s.objectif() + s.unite()) + s.gain() + " · titre « " + s.titre() + " »";
            ui.gauche(detail, x + 45, y + 31, Math.min(10, 10 * (l - 65) / largeur(ui.g, detail, police(10, false, 0))), false, ok ? "#c9b26a" : "#999999");   // (une longue description se serre pour montrer le titre)
            if (!cache) texte(ui.g, s.commentaire(), x + 45, y + 44.5, italique(11.2), ok ? "#a89a78" : "#777777", -1, null);
            alpha(ui.g, 1);
            y += 57;
        }
        return y - debut - 4;
    }
}
