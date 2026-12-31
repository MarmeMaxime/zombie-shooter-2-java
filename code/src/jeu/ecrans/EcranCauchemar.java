package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.Fenetre;
import jeu.modes.BossALaChaine;
import jeu.modes.Cauchemar;
import jeu.persos.Perso;
import jeu.progression.Sauvegarde;

/** Dans le cauchemar de qui ? Une carte par perso, avec ses vies et notre meilleur temps contre lui. */
public final class EcranCauchemar extends Menu {
    private static final String[] LIEUX = { "c1m1", "c2m1", "c3m1", "c4m2" };
    public EcranCauchemar(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "CAUCHEMAR"), x = ui.cx() - Ui.LARGE / 2, l = (Ui.LARGE - 24) / 4;
        ui.bloc(x, y, Ui.LARGE - 268, 40, Ui.BORD);
        ui.ajuste("Ici, tu envoies les monstres. Prends toutes les vies avant le jour.", x + 14, y + 25, 13.5, true, Ui.LARGE - 296, Ui.BLANC, -1);
        difficultes(ui, x + Ui.LARGE - 260, y + 5, 260);
        for (Perso q : Perso.values()) carte(ui, q, x + q.ordinal() * (l + 8), y + 48, l, 300);
    }
    private void carte(Ui ui, Perso q, double x, double y, double l, double h) {
        Graphics2D g = ui.g;
        if (q.name().equals(Sauvegarde.lire("cauchemar.contre", "SOLDAT"))) ui.parDefaut();
        boolean survol = ui.zone(x, y, l, h, true, () -> { Sauvegarde.ecrire("cauchemar.contre", q.name()); f.montrer(new EcranJeu(f, new Cauchemar(q, f.hardcore))); });
        var avant = g.getTransform();
        if (survol) ui.grossir(x, y, l, h, 1.02);
        ui.bloc(x, y, l, h, Ui.BORD);
        lieu(g, LIEUX[q.ordinal()], x + 1, y + 1, l - 2, 210, 0.6, 1);
        teinte(g, 0x140C38, survol ? 0.4 : 0.6); rect(g, x + 1, y + 1, l - 2, 210);
        fondu(g, x + 1, y + 171, l - 2, 41);
        if (survol) ui.cadre(x, y, l, h, 2, Ui.OR);
        double cx = x + l / 2, t = Math.min(170, l - 16);
        heros(g, q, cx - t / 2, y + 206 - t, t);
        ui.texte(q.nom.toUpperCase(), cx, y + 236, 19, true, survol ? Ui.OR : Ui.BLANC);
        int n = Cauchemar.vies(q), r = Cauchemar.record(q, f.hardcore);
        for (int i = 0; i < n; i++) ui.emoji("vie", cx + (i - (n - 1) / 2.0) * 20, y + 253, 15);
        ui.ajuste(r > 0 ? "🏅 " + BossALaChaine.duree(r) : "Pas encore de record", cx, y + 284, 12, true, l - 16, r > 0 ? Ui.OR : "#888888", 0);
        g.setTransform(avant);
    }
}
