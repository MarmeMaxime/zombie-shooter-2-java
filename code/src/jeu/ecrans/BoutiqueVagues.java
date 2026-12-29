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

    BoutiqueVagues(EcranJeu ecran) {
        this.ecran = ecran;
        p = ecran.partie();
    }

    void dessiner(Ui ui) {
        Vagues v = p.vagues;
        double y = ui.bilan("VAGUE " + v.numero + " TERMINÉE", Ui.OR), x = ui.cx() - Ui.LARGE / 2;
        ui.gauche("Points : " + p.score, x + 14, v.verse != 0 ? y - 32 : y - 24, 14, true, Ui.OR);
        if (v.verse != 0) ui.gauche(v.verse > 0 ? "Contrat réussi : +" + v.verse : "Contrat raté", x + 14, y - 15, 12, true, v.verse > 0 ? "#6fbf4a" : "#ff6b6b");
        if (!Attente.existe()) ui.bouton("PLUS TARD", x + Ui.LARGE - 124, y - 44, 114, 28, 13, Ui.Style.CONTOUR, () -> { if (ecran.boutiquePrete()) ecran.plusTard(); });
        int n = v.propositions.size();
        int cartes = v.propose == null ? n : n + 1;   // la dernière est le contrat
        double l = (Ui.LARGE - 8 * (cartes - 1)) / cartes, large = n * (l + 8) - 8;
        ui.ajuste("Achète une amélioration, si tu en as les moyens", x + large / 2, y + 13, 14, true, large, Ui.OR, 0);
        for (int i = 0; i < n; i++) amelioration(ui, v, v.propositions.get(i), x + i * (l + 8), y + 22, l);
        if (v.propose != null) contrat(ui, v, x + n * (l + 8), y + 22, l);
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
    private void contrat(Ui ui, Vagues v, double x, double y, double l) {
        Contrat c = v.propose;
        double m = x + l / 2;
        ui.texte("Contrat pour la prochaine vague", m, y - 9, 14, true, CONTRAT);
        ui.tuile(x, y, l, 154, false, ecran.boutiquePrete() ? () -> { v.changerAvis(); ui.revenir(); } : null);
        ui.cadre(x, y, l, 154, v.accepte ? 2 : 1, v.accepte ? "#6fbf4a" : CONTRAT);
        ui.emoji(c.icone, m, y + 26, 28);
        ui.ajuste(c.nom, m, y + 60, 15.2, true, l - 14, Ui.BLANC, 0);
        ui.ajuste(c.gain(), m, y + 79, 13.5, true, l - 14, Ui.OR, 0);
        paragraphe(ui.g, c.contrainte, m, y + 97, l - 20, 14, police(11.5, false, 0), Ui.GRIS, 0);
        ui.texte(v.accepte ? "Accepté · Annuler" : "Accepter", m, y + 146, 13.5, true, v.accepte ? "#6fbf4a" : Ui.BLANC);
    }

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
