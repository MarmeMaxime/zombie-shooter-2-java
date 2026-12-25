package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.Fenetre;
import jeu.base.Donnees;
import jeu.campagne.Campagne;
import jeu.persos.Perso;
import jeu.progression.Progres;

/** Une mission qui se joue au choix : une carte par perso, avec sa tenue, son arme et son record. */
public final class ChoixPersoMission extends Menu {
    private final Donnees m;
    public ChoixPersoMission(Fenetre f, Donnees m) { super(f); this.m = m; }
    @Override public void retour() { f.montrer(new EcranCampagne(f)); }
    @Override public void dessiner(Ui ui) {
        var persos = Campagne.persos(m);
        double y = page(ui, "QUI Y VA ?"), x = ui.cx() - Ui.LARGE / 2, l = (Ui.LARGE - 8 * (persos.size() - 1)) / persos.size();
        ui.bloc(x, y, Ui.LARGE, 38, Ui.BORD);
        ui.texte("Mission " + (int) m.nombre("numero") + " — " + m.texte("titre"), ui.cx(), y + 24, 14.4, true, Ui.BLANC);
        for (int i = 0; i < persos.size(); i++) carte(ui, persos.get(i), x + i * (l + 8), y + 46, l, 302);
    }
    private void carte(Ui ui, Perso q, double x, double y, double l, double h) {
        Graphics2D g = ui.g;
        if (q == Campagne.dernierPerso(m)) ui.parDefaut();
        boolean survol = ui.zone(x, y, l, h, true, () -> Campagne.lancer(f, m.texte("id"), q));
        var avant = g.getTransform();
        if (survol) ui.grossir(x, y, l, h, 1.02);
        ui.bloc(x, y, l, h, Ui.BORD);
        lieu(g, m.texte("id"), x + 1, y + 1, l - 2, 210, 0.6, 1);
        teinte(g, 0, survol ? 0.2 : 0.45); rect(g, x + 1, y + 1, l - 2, 210);
        fondu(g, x + 1, y + 171, l - 2, 41);
        if (survol) ui.cadre(x, y, l, h, 2, Ui.OR);
        double cx = x + l / 2, t = Math.min(180, l - 16);
        heros(g, q, cx - t / 2, y + 206 - t, t);
        ui.texte(q.nom.toUpperCase(), cx, y + 236, 19, true, survol ? Ui.OR : Ui.BLANC);
        ui.texte(q.nomArme, cx, y + 256, 13, true, Ui.ROUGE);
        String mode = f.hardcore ? "hardcore" : "normal";
        int s = Progres.compte(Campagne.cleRecord(m.texte("id"), q, mode, "temps"));
        ui.ajuste(s > 0 ? "🏅 " + Campagne.duree(s) + " · ❤ " + Progres.compte(Campagne.cleRecord(m.texte("id"), q, mode, "vies")) : "Pas encore de record", cx, y + 281, 12, true, l - 16, s > 0 ? Ui.OR : "#888888", 0);
        g.setTransform(avant);
    }
}
