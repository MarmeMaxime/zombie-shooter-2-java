package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.*;
import jeu.base.Son;
import jeu.partie.Attente;
import jeu.partie.Contrat;
import jeu.partie.Partie;
import jeu.partie.Vagues;

/** La boutique entre deux vagues : les améliorations, le contrat et les objets. */
final class BoutiqueVagues {
    private final EcranJeu ecran;
    private final Partie p;
    private boolean themes;      // on choisit le thème de la prochaine vague

    BoutiqueVagues(EcranJeu ecran) {
        this.ecran = ecran;
        p = ecran.partie();
    }

    void dessiner(Ui ui) {
        Vagues v = p.vagues;
        if (themes) { themes(ui, v); return; }
        double y = ui.bilan("VAGUE " + v.numero + " TERMINÉE", Ui.OR), x = ui.cx() - Ui.LARGE / 2;
        ui.gauche("Points : " + p.score, x + 14, v.verse != 0 ? y - 32 : y - 24, 14, true, Ui.OR);
        if (v.verse != 0) ui.gauche(v.verse > 0 ? "Contrat réussi : +" + v.verse : "Contrat raté", x + 14, y - 15, 12, true, v.verse > 0 ? "#6fbf4a" : "#ff6b6b");
        if (!Attente.existe()) ui.bouton("PLUS TARD", x + Ui.LARGE - 124, y - 44, 114, 28, 13, Ui.Style.CONTOUR, () -> { if (ecran.boutiquePrete()) ecran.plusTard(); });
        int n = v.propositions.size();
        boolean theme = !v.choix().isEmpty();
        int cartes = n + (theme ? 1 : 0) + (v.propose == null ? 0 : 1) + (v.propose2 == null ? 0 : 1);   // les améliorations, puis le thème et les contrats
        double l = (Ui.LARGE - 8 * (cartes - 1)) / cartes, large = n * (l + 8) - 8;
        boolean autres = v.relancable();
        ui.ajuste(v.complet() ? "Tu as tout acheté" : "Achète une amélioration, si tu en as les moyens", autres ? x : x + large / 2, y + 13, 14, true, large - (autres ? 190 : 0), Ui.OR, autres ? -1 : 0);
        if (autres) {
            boolean peut = p.score >= v.prixRelance() && ecran.boutiquePrete();
            alpha(ui.g, peut ? 1 : 0.5);
            ui.tuile(x + large - 182, y - 3, 182, 22, false, peut ? () -> { v.relancer(); ui.revenir(); } : null);
            alpha(ui.g, peut ? 1 : 0.5);
            ui.ajuste("Autres cartes · " + v.prixRelance() + " pts", x + large - 91, y + 12.5, 12.5, true, 172, Ui.BLANC, 0);
            alpha(ui.g, 1);
        }
        for (int i = 0; i < n; i++) amelioration(ui, v, v.propositions.get(i), x + i * (l + 8), y + 22, l);
        double cx = x + n * (l + 8);
        if (theme) { theme(ui, v, cx, y + 22, l); cx += l + 8; }
        if (v.propose != null) { contrat(ui, v.propose, 0, v.accepte, true, cx, y + 22, l, v::changerAvis); cx += l + 8; }
        if (v.propose2 != null) contrat(ui, v.propose2, Vagues.PRIX_SECOND, v.accepte2, v.secondPossible(), cx, y + 22, l, v::changerAvisSecond);
        ui.texte("Objets : ils servent une fois", ui.cx(), y + 193, 14, true, Ui.OR);
        double lo = (Ui.LARGE - 8 * (v.objets.size() - 1)) / v.objets.size();
        for (int i = 0; i < v.objets.size(); i++) objet(ui, v, v.objets.get(i), x + i * (lo + 8), y + 201, lo);

        double demi = (Ui.LARGE - 8) / 2;
        boolean vie = p.viePossible(), pret = ecran.boutiquePrete();
        alpha(ui.g, vie ? 1 : 0.5);
        ui.tuile(x, y + 304, demi, 44, false, vie && pret ? () -> { if (p.acheterVie()) Son.effet("pouvoirPret"); } : null);
        alpha(ui.g, vie ? 1 : 0.5);
        ui.emoji("vie", x + 24, y + 326, 17);
        ui.gauche("Acheter une vie (" + p.vies + ")", x + 44, y + 331, 14.4, true, Ui.BLANC);
        ui.droite(p.prixVie + " pts", x + demi - 14, y + 331, 14.4, true, Ui.OR);
        alpha(ui.g, 1);
        ui.ajuste(v.suite(), ui.cx(), y + 296, 12, true, Ui.LARGE, "#8fc0ff", 0);
        ui.parDefaut();
        boolean survol = ui.zone(x + demi + 8, y + 304, demi, 44, pret, ecran::vagueSuivante) && pret;
        alpha(ui.g, pret ? 1 : 0.4);
        rect(ui.g, x + demi + 8, y + 304, demi, 44, survol ? "#ff5a5a" : Ui.ROUGE);
        ui.texte("VAGUE SUIVANTE ▶", x + demi * 1.5 + 8, y + 332, 18, true, Ui.BLANC);
        alpha(ui.g, 1);
    }

    static final String CONTRAT = "#ff9a4a";
    /** Un pari pour la prochaine vague : un clic le prend, un autre y renonce. */
    private void contrat(Ui ui, Contrat c, int prix, boolean pris, boolean possible, double x, double y, double l, Runnable changer) {
        double m = x + l / 2;
        ui.ajuste(prix > 0 ? "Second contrat" : l < 200 ? "Contrat" : "Contrat pour la prochaine vague", m, y - 9, 14, true, l, CONTRAT, 0);
        ui.tuile(x, y, l, 154, false, possible && ecran.boutiquePrete() ? () -> { changer.run(); ui.revenir(); } : null);
        ui.cadre(x, y, l, 154, pris ? 2 : 1, pris ? "#6fbf4a" : CONTRAT);
        ui.emoji(c.icone, m, y + 26, 28);
        ui.ajuste(c.nom, m, y + 60, 15.2, true, l - 14, Ui.BLANC, 0);
        ui.ajuste(c.gain(), m, y + 79, 13.5, true, l - 14, Ui.OR, 0);
        paragraphe(ui.g, c.contrainte, m, y + 97, l - 20, 14, police(11.5, false, 0), Ui.GRIS, 0);
        ui.texte(pris ? "Accepté · Annuler" : prix > 0 ? prix + " pts" : "Accepter", m, y + 146, 13.5, true, pris ? "#6fbf4a" : prix == 0 ? Ui.BLANC : possible ? Ui.OR : "#ff6b6b");
    }

    private static final String THEME = "#8fc0ff";
    /** Tout est acheté : les points servent à choisir ce qui arrive. */
    private void theme(Ui ui, Vagues v, double x, double y, double l) {
        double m = x + l / 2;
        ui.ajuste("Prochaine vague", m, y - 9, 14, true, l, THEME, 0);
        ui.tuile(x, y, l, 154, false, ecran.boutiquePrete() ? () -> { themes = true; ui.changerEcran(); } : null);
        ui.cadre(x, y, l, 154, 1, THEME);
        image(ui.g, v.choix().getFirst().monstre().marche[0], m - 24, y + 4, 48, 48);
        ui.ajuste("Choisir le thème", m, y + 68, 15.2, true, l - 14, Ui.BLANC, 0);
        paragraphe(ui.g, "C'est toi qui décides de ce qui arrive.", m, y + 92, l - 20, 14, police(11.5, false, 0), Ui.GRIS, 0);
        ui.texte(Vagues.PRIX_THEME + " pts", m, y + 146, 13.5, true, p.score >= Vagues.PRIX_THEME ? Ui.OR : "#ff6b6b");
    }
    private void themes(Ui ui, Vagues v) {
        double y = ui.bilan("CHOISIR LE THÈME", Ui.OR), x = ui.cx() - Ui.LARGE / 2, l = (Ui.LARGE - 24) / 4;
        ui.gauche("Points : " + p.score, x + 14, y - 24, 14, true, Ui.OR);
        var choix = v.choix();
        for (int i = 0; i < choix.size(); i++) {
            Vagues.Choix c = choix.get(i);
            double cx = x + i % 4 * (l + 8), cy = y + i / 4 * 142, m = cx + l / 2;
            boolean prevu = v.prevu(c), peut = v.demandable(c);
            ui.tuile(cx, cy, l, 134, prevu, peut ? () -> { v.demander(c); fermer(ui); } : null);
            alpha(ui.g, prevu || peut ? 1 : 0.5);
            image(ui.g, c.monstre().marche[0], m - 32, cy + 12, 64, 64);
            ui.ajuste(c.nom(), m, cy + 98, 15, true, l - 14, Ui.BLANC, 0);
            ui.texte(prevu ? "Prévu" : Vagues.PRIX_THEME + " pts", m, cy + 122, 13, true, prevu || peut ? Ui.OR : "#ff6b6b");
            alpha(ui.g, 1);
        }
        ui.parDefaut();
        ui.bouton("◀ RETOUR", x, y + 304, Ui.LARGE, 44, 16, Ui.Style.CONTOUR, () -> fermer(ui));
    }
    private void fermer(Ui ui) { themes = false; ui.changerEcran(); }
    /** Échap : rend true si ça a refermé le choix du thème. */
    boolean retour(Ui ui) { if (!themes) return false; fermer(ui); return true; }

    private void amelioration(Ui ui, Vagues v, Vagues.Amelioration a, double x, double y, double l) {
        boolean prise = a == v.choisie, possible = v.abordable(a), pret = ecran.boutiquePrete();
        double m = x + l / 2, force = prise || possible ? 1 : v.choisie != null ? 0.35 : 0.5;
        ui.tuile(x, y, l, 154, prise, possible && pret ? () -> v.choisir(a) : null);
        alpha(ui.g, force);
        ui.emoji(a.icone, m, y + 26, 28);
        ui.ajuste(a.nom, m, y + 60, 15.2, true, l - 14, Ui.BLANC, 0);
        texte(ui.g, "●".repeat(a.niveau) + "○".repeat(Math.max(0, a.max - a.niveau)), m, y + 78, police(12, false, 2), Ui.OR, 0, null);
        paragraphe(ui.g, a.description, m, y + 95, l - 20, 14, police(11.5, false, 0), Ui.GRIS, 0);
        ui.texte(prise ? "Acheté" : a.prix() == 0 ? "Gratuit" : a.prix() + " pts", m, y + 146, 13.5, true, !prise && v.choisie == null && !possible ? "#ff6b6b" : Ui.OR);
        alpha(ui.g, 1);
    }

    private void objet(Ui ui, Vagues v, Vagues.Objet o, double x, double y, double l) {
        boolean enService = v.enService(o), possible = v.possible(o);
        ui.tuile(x, y, l, 82, false, possible && ecran.boutiquePrete() ? () -> v.acheter(o) : null);
        if (enService) ui.cadre(x, y, l, 82, 2, "#6fbf4a");
        alpha(ui.g, enService || possible ? 1 : 0.5);
        ui.emoji(o.icone, x + 18, y + 18, 18);
        ui.ajuste(o.nom, x + 33, y + 22, 12.5, true, l - 40, Ui.BLANC, -1);
        paragraphe(ui.g, o.description, x + 10, y + 39, l - 16, 12, police(10.2, false, 0), Ui.GRIS, -1);
        ui.droite(enService ? "En réserve" : o.prix() + " pts", x + l - 9, y + 76, 12, true, enService ? "#6fbf4a" : Ui.OR);
        alpha(ui.g, 1);
    }
}
