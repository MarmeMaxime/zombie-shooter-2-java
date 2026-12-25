package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Decors;
import jeu.monstres.Monstre;
import jeu.partie.Bavardage;
import jeu.partie.Partie;
import jeu.persos.Joueur;

/** « Dispersez-vous » : trois disjoncteurs à réarmer, ceux que la lumière réveille à repousser, puis tenir jusqu'au bout. */
public class Disjoncteurs extends Regle {
    private static final double[] ARMOIRES = { 30, 326, 178 };   // leur hauteur (30 sur 44, à x = 6)
    private Bavardage paroles;
    private Donnees melange = Donnees.RIEN;
    private final List<Double> allumes = new ArrayList<>();       // quand chaque réverbère s'est rallumé
    private int numero, reponse;
    private double temps, fait, loin, rappel, ondes, mega = -1;
    private boolean megaphone;

    private Donnees etape() { return d.liste("etapes").get(numero); }
    private boolean est(String sorte) { return etape().texte("type").equals(sorte); }
    private double milieu() { return ARMOIRES[(int) etape().nombre("armoire")] + 22 - Joueur.TAILLE / 2; }
    private boolean proche() { return est("armoire") && Math.abs(p.joueur.y - milieu()) <= d.nombre("zone"); }
    private int but() { return (int) etape().de(est("vague") ? "tues" : "duree").mode(p.hardcore).nombre(); }
    private double part() { return Math.min(1, fait / but()); }

    @Override public void demarrer() { paroles = new Bavardage(m, 3.8); entrer(0); }
    private void entrer(int n) {
        numero = n;
        fait = loin = 0;
        melange = m.d.de("apparition").mode(p.hardcore).avec(etape().de("parts"));
        if (etape().a("bandeau")) p.bandeau(etape().texte("bandeau"));
        if (etape().a("megaphone") && !megaphone) { megaphone = true; mega = 1.5; }
    }
    private void suivante() {
        if (est("armoire")) { allumes.add(temps); allumes.add(temps + 0.5); Son.effet("foudreImpact"); Son.effet("pouvoirPret"); }
        if (numero + 1 >= d.liste("etapes").size()) m.terminer(true); else entrer(numero + 1);
    }
    @Override public double cible() { return est("armoire") ? milieu() : Double.NaN; }
    @Override public Donnees apparition() { return melange; }

    @Override public boolean maj(double dt) {
        temps += dt;
        if (est("armoire")) {
            loin = proche() ? 0 : loin + dt;
            if (proche()) fait += dt; else if (loin > d.nombre("delai")) fait = Math.max(0, fait - mode("perte") * dt);
        } else if (est("finale")) {
            fait += dt;
            if (allumes.size() < Decors.REVERBERES.length && part() > (allumes.size() - 5) / 3.0) allumes.add(temps);
        }
        for (Donnees l : etape().liste("repliques")) if (part() >= l.nombre("a")) paroles.uneFois(l.texte("texte"), List.of(l));
        if (!p.fumee.vide()) paroles.uneFois("fumee", d.liste("fumee"));
        rappel = Math.max(0, rappel - dt);
        if (loin > 5 && rappel == 0 && paroles.rienEnAttente()) { List<Donnees> l = d.liste("loin"); paroles.ajouter(List.of(l.get((int) (Math.random() * l.size())))); rappel = 16; }
        if (megaphone && (mega -= dt) <= 0 && paroles.silence()) {
            Donnees c = d.de("megaphone");
            mega = c.nombre("toutes");
            paroles.ajouter(List.of(c.de("avertissement")));
            if (reponse < c.liste("reponses").size()) paroles.ajouter(List.of(Bavardage.ligne("lassie", c.liste("reponses").get(reponse++).texte())));
        }
        ondes = Math.max(0, ondes - dt);
        if (paroles.maj(dt).texte("qui").equals("megaphone")) { Son.effet("megaphone"); ondes = 2.5; }
        if (part() >= 1) suivante();
        return false;
    }
    @Override public boolean tue(Monstre z) { if (est("vague")) fait++; return true; }
    @Override public boolean alerte() { return est("armoire") && !proche(); }
    @Override public String hud() {
        if (est("vague")) return "🎯 " + (int) Math.min(fait, but()) + " / " + but();
        int pc = (int) (100 * part());
        if (est("finale")) return "⚡ Courant vers le camp : " + pc + " %";
        return "⚡ Disjoncteur " + ((int) etape().nombre("armoire") + 1) + "/3 : " + pc + " %" + (proche() ? "" : milieu() < p.joueur.y ? " · ⬆ Plus haut !" : " · ⬇ Plus bas !");
    }

    @Override public boolean fond(Graphics2D g) { Partie.dessinerDecor(g, "prefecture"); return true; }
    private double largeur() { return Partie.largeurDecor("prefecture", Monde.largeur); }
    @Override public double[][] neons() {
        List<double[]> l = new ArrayList<>();
        for (int i = 0; i < allumes.size(); i++) {
            double age = temps - allumes.get(i), k = largeur() / Monde.largeur;
            if (age > 1 || age > 0 && (int) (age * 12) % 3 != 0) l.add(new double[] { Decors.REVERBERES[i][0] * k, Decors.REVERBERES[i][1] + 8, 125, 0.9 });
        }
        return l.toArray(double[][]::new);
    }
    @Override public void dessinerSol(Graphics2D g) { for (int i = 0; i < allumes.size(); i++) if (temps > allumes.get(i)) Decors.reverbere(g, largeur(), i); }
    @Override public void dessinerDessus(Graphics2D g) {
        if (m.termine()) return;
        for (int k = 0; k < 3; k++) {
            boolean visee = est("armoire") && etape().nombre("armoire") == k, armee = false;
            for (int i = 0; i < numero; i++) armee |= d.liste("etapes").get(i).texte("type").equals("armoire") && d.liste("etapes").get(i).nombre("armoire") == k;
            for (int v = 0; v < 4; v++) {
                boolean allume = armee || visee && part() * 4 > v;
                alpha(g, allume ? 1 : visee ? 0.5 + 0.5 * Math.sin(temps * 6) : 0.5);
                rect(g, 12 + v * 5, ARMOIRES[k] + (allume ? 8 : 14), 3, 4, allume ? "#60f070" : "#c83a30");   // la manette, relevée ou tombée
            }
            if (!visee || proche()) continue;
            alpha(g, 0.35 + 0.225 * (Math.sin(temps * 6) + 1));
            couleur(g, "#bfe8ff"); trait(g, 2);
            g.draw(new java.awt.geom.Rectangle2D.Double(3, ARMOIRES[k] - 3, 40, 50));
        }
        alpha(g, 1);
        if (proche()) Decors.brancher(g, Joueur.X + 22, p.joueur.y + 24, 39, milieu() + 32, 5);
        if (megaphone) {   // le gyrophare de la fourgonnette
            boolean bleu = (int) (temps * 4) % 2 == 1;
            double x = largeur() * Decors.FOURGON_X - 28, y = Decors.FOURGON_Y + (bleu ? -11 : 11);
            couleur(g, bleu ? "#4a8aff" : "#ff4a40");
            for (double[] r : new double[][] { { 26, 0.14 }, { 14, 0.25 }, { 4, 0.9 } }) { alpha(g, r[1]); ovale(g, x, y, r[0], r[0]); }
            alpha(g, 1);
        }
        if (ondes > 0) Decors.ondes(g, largeur(), temps, Math.min(1, ondes));
    }
    @Override public String resume() { return "Réarmer les trois disjoncteurs de la place, et tenir"; }
}
