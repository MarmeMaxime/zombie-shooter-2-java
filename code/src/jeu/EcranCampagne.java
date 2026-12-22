package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;

/** La liste des missions, chapitre par chapitre : en rejouer une, ou revoir une scène. */
final class EcranCampagne extends EcranListe {
    private Donnees derniere;            // la dernière débloquée : la liste s'ouvre dessus
    private double yDerniere;
    private boolean place;

    EcranCampagne(Fenetre f) { super(f); Son.ambiance("menu"); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(600, 384, "CAMPAGNE", 32, 20.8, Ui.ROUGE, Ui.ROUGE, "#333333"), x = ui.cx() - 282;
        liste(ui, x, y + 50, 564, 274);
        if (!place) { place = true; defile = Math.max(0, yDerniere - 274 + 46); }
        ui.parDefaut();
        ui.bouton("RETOUR", x, y + 332, 564, 40, 17.6, Ui.Style.CONTOUR, this::retour);
    }
    @Override public boolean manette(Manette.Bouton b) {   // (elle joue la dernière mission débloquée)
        if (b == Manette.Bouton.X && derniere != null) Campagne.lancer(f, derniere.texte("id"), null);
        return b == Manette.Bouton.X;
    }

    @Override double contenu(Ui ui, double x, double y, double l) {
        double debut = y;
        ui.gauche("Difficulté : " + (Vertige.sousCafe() ? "Sous café" : f.hardcore ? "Hardcore" : "Normal"), x, y + 11, 11.5, false, "#aaaaaa");
        y += 20;
        for (Campagne.Chapitre c : Campagne.CHAPITRES) {
            ui.gauche("Chapitre " + c.numero() + " — " + c.titre(), x, y + 14, 14.4, true, "#e8c24a");
            y += 22;
            for (Donnees m : Campagne.MISSIONS) if (m.nombre("chapitre") == c.numero()) {
                if (Campagne.ouverte(m)) { derniere = m; yDerniere = y - debut; }
                y += mission(ui, m, x, y, l) + 5;
            }
            y += 3;
        }
        return y - debut;
    }
    private double mission(Ui ui, Donnees m, double x, double y, double l) {
        Graphics2D g = ui.g;
        String id = m.texte("id"), mode = f.hardcore ? "hardcore" : "normal";
        boolean ouverte = Campagne.ouverte(m);
        int temps = Progres.compte(Campagne.cleRecord(id, null, mode, "temps"));
        String detail = ouverte ? Mission.resume(m, f.hardcore) + coche(id, "normal", "Normal") + coche(id, "hardcore", "Hardcore") + (Vertige.sousCafe() || Campagne.reussie(id, "cafe") ? coche(id, "cafe", "Sous café") : "")
            : "🔒 Réussis la mission précédente pour la débloquer";
        double place = l - 172, bas = 30 + (lignes(g, detail, place, police(10.6, false, 0)) - 1) * 13, h = bas + (temps > 0 && ouverte ? 22 : 8);
        alpha(g, ouverte ? 1 : 0.55);
        ui.ligne(x, y, l, h, "#232323", "#444444", null);
        ui.gauche((m.a("nuit") ? "🌙 " : "") + "Mission " + (int) m.nombre("numero") + " — " + m.texte("titre"), x + 9, y + 16, 13.1, true, "#dddddd");
        paragraphe(g, detail, x + 9, y + 30, place, 13, police(10.6, false, 0), "#aaaaaa", -1);
        if (temps > 0 && ouverte) ui.gauche("🏅 " + Campagne.duree(temps) + " · ❤ " + Progres.compte(Campagne.cleRecord(id, null, mode, "vies")), x + 9, y + bas + 14, 10.6, false, Ui.OR);
        double bx = x + l - 72, by = y + h / 2 - 13;
        if (ouverte) ui.bouton("JOUER", bx, by, 64, 26, 12, Ui.Style.PLEIN, () -> Campagne.lancer(f, id, null));
        else { rect(g, bx, by, 64, 26, "#333333"); ui.cadre(bx, by, 64, 26, 2, "#555555"); ui.texte("JOUER", bx + 32, by + 16.5, 12, false, "#888888"); }
        Runnable ici = () -> f.montrer(new EcranCampagne(f));
        if (ouverte && Campagne.reussie(id)) petit(ui, "🏁", bx -= 40, by, () -> Campagne.revoirFin(f, m, m.a("persos") ? Campagne.dernierPerso(m) : Campagne.perso(m), ici));
        if (ouverte && Campagne.introVue(id)) petit(ui, "🎬", bx - 40, by, () -> f.montrer(new EcranScene(f, id, null, null, ici)));
        alpha(g, 1);
        return h;
    }
    private static String coche(String id, String mode, String nom) { return " · " + (Campagne.reussie(id, mode) ? "✔\u00a0" : "✗\u00a0") + nom.replace(' ', '\u00a0'); }
    private static void petit(Ui ui, String t, double x, double y, Runnable action) { ui.bouton(t, x, y, 34, 26, 12, Ui.Style.CONTOUR, action); }
}
