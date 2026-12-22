package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.util.List;

/** « Au fond du trou » : le monte-charge ne se recharge que si Lassie reste en haut, contre la réserve de courant. */
class MonteCharge extends Regle {
    private double charge, loin, rappel;
    private int dites;
    private boolean orage;

    private boolean proche() { return p.joueur.y <= mode("zone"); }
    private double part() { return charge / mode("duree"); }
    private void dire(Donnees l) { m.dire(Donnees.orateur(l.texte("qui")), l.texte("texte")); }

    @Override double cible() { return mode("zone"); }
    @Override boolean maj(double dt) {
        loin = proche() ? 0 : loin + dt;
        if (proche()) charge = Math.min(mode("duree"), charge + dt);
        else if (loin > d.nombre("delai")) charge = Math.max(0, charge - mode("perte") * dt);
        if (part() >= 1) { m.terminer(true); return true; }
        List<Donnees> lignes = d.liste("repliques"), rappels = d.liste("loin");
        if (dites < lignes.size() && part() >= lignes.get(dites).nombre("charge")) dire(lignes.get(dites++));
        rappel = Math.max(0, rappel - dt);
        if (loin > 4 && rappel == 0 && charge > 0) { dire(rappels.get((int) (Math.random() * rappels.size()))); rappel = 18; }
        return false;
    }
    /** La foudre, sous terre : Mira s'étonne, la première fois. */
    @Override void pouvoir() {
        if (orage) return;
        orage = true;
        dire(d.liste("orage").get(0));
        m.plusTard(4.2, () -> dire(d.liste("orage").get(1)));
    }
    @Override boolean tue(Monstre z) { return true; }
    @Override boolean alerte() { return !proche(); }
    @Override String hud() { return "⚡ Monte-charge : " + (int) (100 * part()) + " %" + (proche() ? "" : " · ⬆ La réserve !"); }

    @Override void dessinerSol(Graphics2D g) {
        int allumes = (int) (part() * 10);
        for (int k = 0; k < 10; k++) rect(g, 48, 8 + (9 - k) * 5, 3, 3, k < allumes ? "#60f070" : k == allumes && proche() && (int) (p.temps * 4) % 2 == 1 ? "#c8f0a0" : "#3a1a14");
        if (proche()) return;
        alpha(g, 0.25 + 0.225 * (Math.sin(p.temps * 6) + 1));
        couleur(g, "#bfe8ff"); trait(g, 2);
        g.draw(new java.awt.geom.Rectangle2D.Double(121, 3, 64, 56));
        alpha(g, 1);
    }
    @Override void dessinerDessus(Graphics2D g) { if (proche() && !m.termine()) Decors.brancher(g, Joueur.X + 22, p.joueur.y + 22, 153, 56, 6); }
    @Override String resume() { return "Recharger le monte-charge, collée à la réserve de courant"; }
}
