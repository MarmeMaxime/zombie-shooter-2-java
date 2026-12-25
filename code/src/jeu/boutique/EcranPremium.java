package jeu.boutique;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.*;
import jeu.Fenetre;
import jeu.base.Son;
import jeu.ecrans.Lieu;
import jeu.ecrans.Menu;
import jeu.ecrans.Ui;

/** Une fausse boutique : rien n'est à vendre, aucun argent n'est demandé, et chaque « paiement » est refusé. */
public class EcranPremium extends Menu {
    @Override protected Lieu lieu() { return Lieu.RESERVE; }
    private static final double OFFRE = (Ui.LARGE - 24) / 4;   // la largeur d'une offre
    private record Offre(String icone, String nom, String texte, String avant, String prix, int tickets, String refus) { }
    private static final Offre[] OFFRES = {
        new Offre("💀", "10 000 crânes", "Prélevés sur des gens qui n'en avaient plus besoin.", "99,99 €", "9,99 €", 0, ""),
        new Offre("📦", "Caisse premium", "La même caisse, mais avec un ruban.", "49,99 €", "4,99 €", 1, "refusTicket"),
        new Offre("🎁", "Caisse premium ULTRA", "La même caisse, avec deux rubans.", "499,99 €", "49,99 €", 10, "refusUltra"),
        new Offre("👑", "Abonnement VIP", "Vous donne le droit de dire que vous l'avez.", "199,99 €", "19,99 € / mois", 0, "refusVip") };

    private final Andree andree = new Andree();
    private final Map<String, Integer> rangs = new HashMap<>();
    private final List<String> etapes = new ArrayList<>();
    private int choisie = -1, refuses, etape;
    private double dt, agePaiement, ageRefus = 9;

    private final EcranCaisses boutique;   // celle d'où on vient
    public EcranPremium(Fenetre f) { this(f, null); }
    EcranPremium(Fenetre f, EcranCaisses boutique) { super(f); this.boutique = boutique; dire("accueil"); }
    @Override public void dessinerFond(Graphics2D g, double dt) { super.dessinerFond(g, dt); this.dt = dt; }
    @Override public void retour() { f.montrer(boutique != null ? boutique : new EcranCaisses(f)); }

    /** Dans l'ordre la première fois (plus on insiste, plus ça pique), puis au hasard. */
    private void dire(String liste) {
        List<String> l = Andree.liste("premium." + liste);
        int n = rangs.merge(liste, 1, Integer::sum) - 1;
        andree.dire(l.get(n < l.size() ? n : (int) (Math.random() * l.size())));
    }
    private static int tickets() { return Caisse.Dechet.TICKET.combien(); }
    private void payer(int i) {
        if (choisie >= 0 && ageRefus > 5) return;
        if (tickets() < OFFRES[i].tickets) { dire("sansTicket"); return; }
        List<String> toutes = new ArrayList<>(Andree.liste("premium.etapes"));
        Collections.shuffle(toutes);
        etapes.clear();
        etapes.addAll(toutes.subList(0, 3));
        if (OFFRES[i].tickets > 0) etapes.set(0, "Le ticket est accepté ! Il ne reste plus qu'à payer…");
        choisie = i; etape = 0; agePaiement = 0; ageRefus = 9;
        Son.effet("caisse-tick", 1.2);
    }
    private void refuser() {
        String propre = OFFRES[choisie].refus;
        refuses++;
        ageRefus = 0;
        etapes.clear();
        Son.effet("caisse-commun");
        dire(!propre.isEmpty() && (!rangs.containsKey(propre) || Math.random() < 0.5) ? propre : "refus");
    }

    @Override public void dessiner(Ui ui) {
        Graphics2D g = ui.g;
        ageRefus += dt;
        if (!etapes.isEmpty()) {
            agePaiement += dt;
            if ((int) (agePaiement / 0.9) > etape) { if (++etape == 3) refuser(); else Son.effet("caisse-tick", 1.2 + etape * 0.2); }
        }
        double y = ui.page("BOUTIQUE PREMIUM", Ui.OR, -1, this::retour), x = ui.cx() - Ui.LARGE / 2;
        ui.bloc(x, y, Ui.LARGE, 34, Ui.BORD);
        int reste = 10 - (int) (temps() % 13);
        ui.gauche(reste > 0 ? "⏳ L'offre expire dans " + reste + " s !" : "⏳ Offre prolongée. Comme d'habitude.", x + 14, y + 22, 13.5, true, "#ff6a5a");
        ui.droite("🎟 " + tickets(), x + Ui.LARGE - 14, y + 22, 13.5, true, "#ffb04a");
        for (int i = 0; i < 4; i++) offre(ui, i, x + i * (OFFRE + 8), y + 42);
        ui.bloc(x, y + 214, Ui.LARGE, 70, Ui.BORD);
        if (etapes.isEmpty()) andree.dessiner(ui, x + 5, y + 219, 60, Ui.LARGE - 100, dt);
        else {
            ui.texte(etapes.get(etape), ui.cx(), y + 242, 13.6, false, "#cccccc");
            arrondi(g, x + 144, y + 256, 480, 10, 5, "#8a6a1c"); arrondi(g, x + 145, y + 257, 478, 8, 4, "#1a1a1a");
            double[] parts = { 0, 0.4, 0.75, 0.99 };
            arrondi(g, x + 145, y + 257, 478 * (parts[etape] + (parts[etape + 1] - parts[etape]) * Math.min(1, agePaiement % 0.9 / 0.7)), 8, 4, Ui.OR);
        }
        ui.parDefaut();
        ui.bouton("PARTIR AVEC DIGNITÉ", x, y + 292, Ui.LARGE, 32, 15, Ui.Style.CONTOUR, this::retour);
        ui.gauche("Paiements refusés : " + refuses, x + 4, y + 341, 11.2, false, "#aaaaaa");
        ui.droite("Fausse boutique : rien n'est à vendre, aucun argent n'est demandé.", x + Ui.LARGE - 4, y + 341, 11.2, false, "#aaaaaa");
    }
    private void offre(Ui ui, int i, double x, double y) {
        Graphics2D g = ui.g;
        Offre o = OFFRES[i];
        boolean enCours = !etapes.isEmpty(), survol = ui.zone(x, y, OFFRE, 164, !enCours, () -> payer(i)) || enCours && choisie == i;
        double m = x + OFFRE / 2;
        alpha(g, enCours && choisie != i ? 0.4 : 1);
        rect(g, x, y, OFFRE, 164, survol ? "#33290f" : "#1c1810");
        ui.cadre(x, y, OFFRE, 164, survol ? 2 : 1, survol ? Ui.OR : "#8a6a1c");
        ui.texte(o.icone, m, y + 34, 26, false, Ui.BLANC);
        double s = paragraphe(g, o.nom, m, y + 60, 170, 15.3, police(13.6, true, 0), Ui.OR, 0);
        s = paragraphe(g, o.texte, m, s + 3, 168, 13.5, police(11.5, false, 0), "#aaaaaa", 0);
        double la = largeur(g, o.avant, police(12, false, 0)), lp = largeur(g, o.prix, police(13.6, true, 0));
        boolean long_ = la + lp + 6 > 174;
        double x0 = m - (long_ ? la : la + lp + 6) / 2;
        ui.gauche(o.avant, x0, s + 5, 12, false, "#888888");
        rect(g, x0, s + 1, la, 1, "#888888");
        if (long_) s += 16;
        ui.gauche(o.prix, long_ ? m - lp / 2 : x0 + la + 6, s + 5, 13.6, true, "#3cff7a");
        if (o.tickets > 0) ui.texte("+ 🎟 " + Math.min(tickets(), o.tickets) + " / " + o.tickets, m, s + 21, 10.4, false, tickets() < o.tickets ? "#ff6a5a" : "#3cff7a");
        alpha(g, 1);
        if (choisie == i && ageRefus < 1.6) {   // le tampon rouge
            double q = ageRefus / 1.6, k = q < 0.15 ? 2.4 - 1.4 * q / 0.15 : 1;
            AffineTransform avant = g.getTransform();
            alpha(g, q < 0.15 ? 0.9 * q / 0.15 : q < 0.7 ? 0.9 : 3 * (1 - q));
            g.translate(m, y + 82); g.scale(k, k); g.rotate(Math.toRadians(-14));
            couleur(g, Ui.ROUGE); trait(g, 9);
            ligne(g, -26, -26, 26, 26); ligne(g, 26, -26, -26, 26);
            alpha(g, 1);
            g.setTransform(avant);
        }
    }
}
