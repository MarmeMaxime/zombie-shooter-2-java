package jeu;

import static jeu.Dessin.*;

/** Une mission qui se joue au choix : une carte par perso, avec sa tenue, son arme et son record. */
final class ChoixPersoMission extends Menu {
    private final Donnees m;
    ChoixPersoMission(Fenetre f, Donnees m) { super(f); this.m = m; }
    @Override public void retour() { f.montrer(new EcranCampagne(f)); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.85);
        var persos = Campagne.persos(m);
        double y = ui.carte(640, 296, "QUI Y VA ?", 41), x = ui.cx() - 300, l = (600 - 10 * (persos.size() - 1)) / (double) persos.size();
        ui.texte("Mission " + (int) m.nombre("numero") + " — " + m.texte("titre"), ui.cx(), y + 72, 14.4, false, Ui.GRIS);
        for (int i = 0; i < persos.size(); i++) carte(ui, persos.get(i), x + i * (l + 10), y + 86, l);
        ui.bouton("RETOUR", x, y + 234, 600, 42, 17.6, Ui.Style.CONTOUR, this::retour);
    }
    private void carte(Ui ui, Perso q, double x, double y, double l) {
        if (q == Campagne.dernierPerso(m)) ui.parDefaut();
        boolean survol = ui.zone(x, y, l, 136, true, () -> Campagne.lancer(f, m.texte("id"), q));
        var avant = ui.g.getTransform();
        if (survol) ui.grossir(x, y, l, 136, 1.03);
        arrondi(ui.g, x, y, l, 136, 6, survol ? Ui.BLANC : "#444444");
        arrondi(ui.g, x + 2, y + 2, l - 4, 132, 4, survol ? "#2c2c2c" : "#222222");
        double cx = x + l / 2;
        Tenue tenue = Tenue.portee(q);
        Tenue.dessiner(ui.g, tenue, Tenue.sprites(q, tenue).arret(), cx - 32, y + 8, 64, 0, temps());
        ui.texte(q.nom.toUpperCase(), cx, y + 90, 16, true, Ui.BLANC);
        ui.texte(q.nomArme, cx, y + 107, 12, true, Ui.ROUGE);
        String mode = f.hardcore ? "hardcore" : "normal";
        int t = Progres.compte(Campagne.cleRecord(m.texte("id"), q, mode, "temps"));
        ui.texte(t > 0 ? "🏅 " + Campagne.duree(t) + " · ❤ " + Progres.compte(Campagne.cleRecord(m.texte("id"), q, mode, "vies")) : "Pas encore de record", cx, y + 125, 12, false, Ui.GRIS);
        ui.g.setTransform(avant);
    }
}
