package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import jeu.Fenetre;
import jeu.base.Donnees;
import jeu.base.Son;
import jeu.boxe.BoxeADeux;
import jeu.boxe.Championnat;
import jeu.boxe.CombatDeBots;
import jeu.campagne.Campagne;
import jeu.campagne.Mission;
import jeu.modes.BossALaChaine;
import jeu.modes.Cauchemar;
import jeu.modes.Duel;
import jeu.modes.Duo;
import jeu.modes.Relais;
import jeu.monstres.Espece;
import jeu.partie.Partie;
import jeu.partie.Scenario;
import jeu.partie.Surprises;
import jeu.partie.Vengeance;
import jeu.persos.Joueur;
import jeu.persos.Tenue;
import jeu.progression.Fiche;

/** L'écran de fin : le bilan d'une partie, d'une mission, d'un duel ou d'un combat de boxe. */
final class FinDePartie {
    private final EcranJeu ecran;
    private final Fenetre f;
    private final Partie p;
    private final boolean modeVagues;
    private final Scenario scenario;
    private final Mission mission;   // la mission de la campagne, ou null
    private final Duo duo;   // à deux, ou null

    FinDePartie(EcranJeu ecran) {
        this.ecran = ecran;
        f = ecran.f;
        p = ecran.partie();
        modeVagues = p.vagues != null;
        scenario = p.scenario;
        mission = scenario instanceof Mission m ? m : null;
        duo = scenario instanceof Duo d ? d : null;
    }

    void dessiner(Ui ui) {
        if (duo instanceof Duel d) { finDuel(ui, d); return; }
        if (duo instanceof BoxeADeux b) { finBoxe(ui, b); return; }
        if (scenario instanceof Cauchemar c) { finCauchemar(ui, c); return; }
        boolean gagne = mission != null ? mission.victoire : scenario != null && scenario.victoire(), secrete = mission != null && mission.finSecrete;
        Donnees suivante = gagne && mission != null ? Campagne.suivante(mission.d) : null;
        if (!gagne) ui.voile(50, 0, 0, 0.75);
        double y = ui.bilan(mission != null ? mission.titreFin() : scenario != null ? scenario.titreFin() : "VOUS ÊTES MORT", secrete ? "#d08aff" : gagne ? "#7dff9a" : Ui.ROUGE), x = ui.cx() - Ui.LARGE / 2;
        resume(ui, x, y, (Ui.LARGE - 8) / 2);
        victimes(ui, x + (Ui.LARGE + 8) / 2, y, (Ui.LARGE - 8) / 2);
        ui.parDefaut();
        if (mission != null) { boutonsMission(ui, suivante, x, y + 300); return; }
        boolean revoir = ecran.revoyable();
        double b = revoir ? (Ui.LARGE - 16) / 3 : 380;
        ui.bouton("RÉESSAYER", "Entrée", x, y + 300, b, 48, 18, Ui.Style.PLEIN, ecran::rejouer);
        if (revoir) ui.bouton("REVOIR", x + b + 8, y + 300, b, 48, 18, Ui.Style.CONTOUR, ecran::revoir);
        ui.bouton("RETOUR MENU", "Échap", x + Ui.LARGE - b, y + 300, b, 48, revoir ? 16 : 18, Ui.Style.CONTOUR, ecran::quitter);
    }
    /** À gauche : comment ça s'est fini, le temps, le score, les crânes et le record. */
    private void resume(Ui ui, double x, double y, double l) {
        Graphics2D g = ui.g;
        double m = x + l / 2;
        ui.bloc(x, y, l, 292, Ui.BORD);
        if (scenario instanceof Relais r) chacun(ui, r, m, y - 35);
        else if (duo != null) {
            ui.ajuste(duo.texteFin(), m, y + 32, 12, false, l - 24, Ui.GRIS, 0);
            for (int i = 0; i < 2; i++) {
                double tx = m + (i - 1) * 110 + 14;
                ui.gauche("" + (i + 1), tx, y + 66, 14.4, true, Duo.COULEURS[i]);
                image(g, duo.tete(i), tx + 14, y + 48, 26, 26);
                ui.gauche("×" + p.joueurs.get(i).victimes, tx + 45, y + 66, 14.4, true, Ui.BLANC);
            }
        }
        else if (scenario == null && !dernierCoup().isEmpty()) {
            image(g, tueur(), m - 80, y + 12, 64, 64);
            int fois = p.vengeance != null && p.fatal != null && p.fatal.espece() != null && p.fatal.espece() == Vengeance.attendue() ? Vengeance.fois() : 0;
            double h = fois > 1 ? -8 : 0;
            ui.gauche("Dernier coup", m, y + 38 + h, 12.5, false, Ui.GRIS);
            ui.ajuste(dernierCoup(), m, y + 60 + h, 17, true, l / 2 - 14, Ui.BLANC, -1);
            if (fois > 1) ui.gauche(fois + " à 0 contre toi", m, y + 72, 12.5, true, Ui.ROUGE);
        }
        else {
            String t = scenario != null ? scenario.texteFin() : "Les zombies ont envahi la zone. Votre mission s'arrête ici, soldat.";
            int n = lignes(g, t, l - 32, police(14, false, 0));
            double pas = Math.min(18, 72.0 / n);
            paragraphe(g, t, m, y + 50 - (n - 1) * pas / 2, l - 32, pas, police(Math.min(14, pas * 0.8), false, 0), Ui.BLANC, 0);
        }
        rect(g, x + 16, y + 88, l - 32, 1, "#333333");
        String temps = scenario instanceof BossALaChaine b ? BossALaChaine.duree((int) Math.round(b.chrono() * 10)) : Campagne.duree((int) p.temps);
        boolean relais = scenario instanceof Relais;
        String ecart = ecart();
        int rangs = 2 + (ecran.sansCranes() ? 0 : 1) + (modeVagues ? 1 : 0) + (relais && !dernierCoup().isEmpty() ? 1 : 0) + (ecart.isEmpty() ? 0 : 1);
        double ly = y + 114, pas = rangs > 4 ? 26 : 30;
        chiffre(ui, "⏱", "Temps", temps, x, ly, l, Ui.BLANC);
        chiffre(ui, "🎯", "Score", EcranStats.nombre(p.score), x, ly += pas, l, Ui.BLANC);
        if (!ecran.sansCranes()) chiffre(ui, "💀", "Crânes gagnés", "+" + EcranStats.nombre(ecran.cranes), x, ly += pas, l, "#ffb04a");
        if (modeVagues) chiffre(ui, "🌊", "Vague atteinte", "" + p.vagues.numero, x, ly += pas, l, "#8fc0ff");
        if (relais && !dernierCoup().isEmpty()) chiffre(ui, "💥", "Dernier coup", dernierCoup(), x, ly += pas, l, Ui.BLANC);
        if (!ecart.isEmpty()) chiffre(ui, "🏅", "Record", ecart, x, ly += pas, l, ecart.startsWith("+") ? "#7dff9a" : BarreDuHaut.ALERTE);
        if (ecran.record.isEmpty()) return;
        Font police = police(12.5, true, 0);
        int n = lignes(g, ecran.record, l - 66, police);
        double hr = 18 + 15 * n, ry = y + 284 - hr;
        rect(g, x + 8, ry, l - 16, hr, Ui.CHOISI);
        ui.cadre(x + 8, ry, l - 16, hr, 1, Ui.OR);
        ui.emoji("medaille", x + 28, ry + hr / 2, 18);
        paragraphe(g, ecran.record, x + 46, ry + 21, l - 66, 15, police, Ui.OR, -1);
    }
    /** Qui a donné le dernier coup, ou rien. */
    private String dernierCoup() { return p.parLeTrain ? "Le train fantôme" : p.dernierCoup == null ? "" : Fiche.nom(p.dernierCoup); }
    private BufferedImage tueur() { return p.parLeTrain ? Surprises.locomotive : p.dernierCoup.marche[0]; }
    /** De combien on a battu ou manqué le record d'avant (rien s'il n'y en avait pas). */
    private String ecart() {
        if (ecran.recordAvant == 0 || !p.suivi.actif) return "";
        int e = (scenario instanceof Relais ? (int) p.temps : p.gagnes) - ecran.recordAvant;
        String signe = e < 0 ? "-" : "+";
        return scenario instanceof Relais ? signe + Campagne.duree(Math.abs(e)) : signe + EcranStats.nombre(Math.abs(e)) + " pts";
    }
    /** Les points au fil de la partie. */
    private void courbe(Ui ui, double x, double y, double l, double h) {
        Graphics2D g = ui.g;
        rect(g, x, y, l, h, "#141414");
        ui.cadre(x, y, l, h, 1, "#333333");
        int n = p.courbe.size(), max = Math.max(1, p.gagnes);
        double pas = (l - 12) / Math.max(1, n), bas = y + h - 6, haut = h - 28;
        double[] points = new double[2 * n + 2];
        for (int i = 0; i <= n; i++) { points[2 * i] = x + 6 + i * pas; points[2 * i + 1] = bas - haut * (i == n ? p.gagnes : p.courbe.get(i)) / max; }
        Path2D aire = new Path2D.Double();
        aire.moveTo(x + 6, bas);
        for (int i = 0; i <= n; i++) aire.lineTo(points[2 * i], points[2 * i + 1]);
        aire.lineTo(x + 6 + n * pas, bas);
        aire.closePath();
        g.setColor(new Color(255, 215, 0, 45));
        g.fill(aire);
        couleur(g, Ui.OR); trait(g, 2);
        ligne(g, points);
        ui.gauche("Points gagnés", x + 8, y + 15, 11, false, Ui.GRIS);
        ui.droite(EcranStats.nombre(p.gagnes), x + l - 8, y + 16, 12.5, true, Ui.OR);
    }
    private static void chiffre(Ui ui, String icone, String nom, String valeur, double x, double y, double l, String c) {
        ui.texte(icone, x + 28, y + 1, 15, false, Ui.BLANC);
        ui.gauche(nom, x + 48, y, 14, false, Ui.GRIS);
        ui.droite(valeur, x + l - 18, y + 1, 17, true, c);
        rect(ui.g, x + 16, y + 10, l - 32, 1, "#2a2a2a");
    }
    /** À droite : qui on a tué, puis les défis et les succès gagnés. */
    private void victimes(Ui ui, double x, double y, double l) {
        Graphics2D g = ui.g;
        ui.bloc(x, y, l, 292, Ui.BORD);
        int total = p.victimes.values().stream().mapToInt(Integer::intValue).sum();
        ui.ajuste(total == 0 ? "Aucune victime… les zombies te remercient." : "Victimes : " + total, x + 16, y + 24, 14, true, l - 32, "#dddddd", -1);
        List<Map.Entry<Espece, Integer>> especes = new ArrayList<>(p.victimes.entrySet());
        especes.sort((a, b) -> b.getValue() - a.getValue());
        String defis = p.suivi.defis.isEmpty() ? "" : "🎯 Défis réussis (" + p.suivi.defis.size() + ") : " + String.join(", ", p.suivi.defis);
        String succes = p.suivi.succes.isEmpty() ? "" : "🏆 Succès débloqués (" + p.suivi.succes.size() + ") : " + String.join(", ", p.suivi.succes);
        Font petite = police(11.5, false, 0);
        int texte = (defis.isEmpty() ? 0 : lignes(g, defis, l - 28, petite)) + (succes.isEmpty() ? 0 : lignes(g, succes, l - 28, petite));
        boolean courbe = (scenario == null || scenario instanceof Relais) && p.courbe.size() > 1;
        double hc = texte > 3 ? 62 : 82, bas = y + 284 - texte * 14 - (courbe ? hc + 8 : 0), vx = x + 14, vy = y + 34;
        int rangs = Math.max(1, (especes.size() + 4) / 5);
        grille(ui, especes, vx, vy, l, Math.min(52, (bas - vy) / rangs - 4));
        if (courbe) { courbe(ui, x + 12, bas + 4, l - 24, hc); bas += hc + 8; }
        bas += 10;
        if (!defis.isEmpty()) bas = paragraphe(g, defis, x + 14, bas, l - 28, 14, petite, "#8fc0ff", -1);
        if (!succes.isEmpty()) paragraphe(g, succes, x + 14, bas, l - 28, 14, petite, "#ffe38a", -1);
    }
    /** Des monstres et leur nombre, cinq par rangée ; cote : la hauteur d'une case. */
    private static void grille(Ui ui, List<Map.Entry<Espece, Integer>> especes, double vx, double vy, double l, double cote) {
        Graphics2D g = ui.g;
        double large = (l - 28 + 6) / 5;
        for (int i = 0; i < especes.size(); i++) {
            var e = especes.get(i);
            boolean boss = e.getKey().estBoss();
            double cx = vx + i % 5 * large, cy = vy + i / 5 * (cote + 4);
            rect(g, cx, cy, large - 6, cote, boss ? "#3a1414" : "#242424");
            ui.cadre(cx, cy, large - 6, cote, 1, boss ? Ui.ROUGE : Ui.BORD);
            double t = Math.min(cote - 4, 34);
            image(g, e.getKey().marche[0], cx + 2, cy + (cote - t) / 2, t, t);
            ui.ajuste("×" + e.getValue(), cx + large - 11, cy + cote / 2 + 4.5, 12.5, true, large - 12 - t, Ui.BLANC, 1);
        }
    }
    /** Lui et les vies qui lui restent, le temps qu'il a fallu, et tout ce qu'on lui a envoyé. */
    private void finCauchemar(Ui ui, Cauchemar c) {
        Graphics2D g = ui.g;
        boolean gagne = c.victoire();
        double y = ui.bilan(c.titreFin(), gagne ? "#7dff9a" : "#ffb04a"), x = ui.cx() - Ui.LARGE / 2, l = (Ui.LARGE - 8) / 2, b = (Ui.LARGE - 16) / 3;
        ui.bloc(x, y, l, 292, Ui.BORD);
        Tenue tenue = Tenue.portee(c.perso());
        Tenue.dessiner(g, tenue, Tenue.sprites(c.perso(), tenue).arret(), x + 24, y + 10, 76, 0, 0);
        ui.ajuste(c.perso().nom, x + 120, y + 36, 19, true, l - 134, Ui.BLANC, -1);
        ui.ajuste(gagne ? c.texteFin() : "Toujours debout.", x + 120, y + 55, 12.5, false, l - 134, Ui.GRIS, -1);
        for (int i = 0; i < c.viesAuDepart(); i++) { alpha(g, i < p.vies ? 1 : 0.2); ui.emoji("vie", x + 128 + i * 20, y + 72, 15); }
        alpha(g, 1);
        rect(g, x + 16, y + 96, l - 32, 1, "#333333");
        int record = Cauchemar.record(c.perso(), c.hardcore());
        chiffre(ui, "⏱", "Temps", BossALaChaine.duree((int) Math.round(c.temps() * 10)), x, y + 124, l, Ui.BLANC);
        chiffre(ui, "❤", "Vies prises", c.viesAuDepart() - Math.max(0, p.vies) + " / " + c.viesAuDepart(), x, y + 154, l, gagne ? "#7dff9a" : Ui.BLANC);
        chiffre(ui, "🏅", "Meilleur temps", record == 0 ? "—" : BossALaChaine.duree(record), x, y + 184, l, record == 0 ? "#888888" : Ui.OR);
        ui.texte(c.hardcore() ? "Hardcore" : "Normal", x + l / 2, y + 214, 12, true, "#999999");
        if (!ecran.record.isEmpty()) {
            rect(g, x + 8, y + 236, l - 16, 44, Ui.CHOISI);
            ui.cadre(x + 8, y + 236, l - 16, 44, 1, Ui.OR);
            ui.ajuste(ecran.record, x + l / 2, y + 263, 12.5, true, l - 36, Ui.OR, 0);
        }
        double vx = x + l + 8;
        ui.bloc(vx, y, l, 292, Ui.BORD);
        ui.ajuste(c.envois.isEmpty() ? "Aucun groupe envoyé…" : "Groupes envoyés : " + c.envois.size(), vx + 16, y + 24, 14, true, l - 32, "#dddddd", -1);
        List<Map.Entry<Espece, Integer>> especes = new ArrayList<>(c.envoyes.entrySet());
        especes.sort((q, r) -> r.getValue() - q.getValue());
        grille(ui, especes, vx + 14, y + 36, l, 48);
        rect(g, vx + 16, y + 198, l - 32, 1, "#333333");
        ui.gauche("Ton meilleur groupe", vx + 16, y + 218, 12.5, true, "#dddddd");
        Cauchemar.Envoi n = c.meilleur();
        if (n == null) ui.gauche("—", vx + 16, y + 254, 14, true, "#888888");
        else {
            for (int i = 0; i < n.qui.size(); i++) image(g, n.qui.get(i).marche[0], vx + 14 + i * 46, y + 230, 46, 46);
            if (n.qui.size() > 1) ui.ajuste(n.ecartes ? "Écartés" : "À la file", vx + l - 76, y + 258, 12.5, true, 90, Ui.GRIS, 1);
            ui.texte("-" + n.prises, vx + l - 48, y + 259, 18, true, "#ff4a3a");
            ui.emoji("vie", vx + l - 26, y + 252, 18);
        }
        ui.parDefaut();
        ui.bouton(gagne ? "REJOUER" : "RÉESSAYER", "Entrée", x, y + 300, b, 48, 18, Ui.Style.PLEIN, ecran::rejouer);
        ui.bouton("QUELQU'UN D'AUTRE", x + b + 8, y + 300, b, 48, 15.5, Ui.Style.DORE, () -> { Son.ambiance("menu"); f.montrer(new EcranCauchemar(f)); });
        ui.bouton("RETOUR MENU", "Échap", x + 2 * (b + 8), y + 300, b, 48, 16, Ui.Style.CONTOUR, ecran::quitter);
    }
    /** Le vainqueur, l'écart, et ce que chacun a tué. */
    private void finDuel(Ui ui, Duel d) {
        int v = d.vainqueur(), e = d.ecart();
        double y = ui.bilan(d.titreFin(), v < 0 ? Ui.BLANC : Duo.COULEURS[v]), x = ui.cx() - Ui.LARGE / 2;
        ui.bloc(x, y, Ui.LARGE, 34, Ui.BORD);
        ui.gauche(v < 0 ? "Autant de points l'un que l'autre." : e == 1 ? "1 point d'écart" : e + " points d'écart", x + 14, y + 22, 14.4, true, Ui.BLANC);
        ui.morceaux(x + Ui.LARGE - 180, y + 22, 14.4, true, "MANCHES GAGNÉES : ", "#aaaaaa", "" + d.manches(0), Duo.COULEURS[0], " - ", Ui.BLANC, "" + d.manches(1), Duo.COULEURS[1]);
        for (int i = 0; i < 2; i++) joueurDuel(ui, d, i, x + i * 388, y + 42);
        ui.parDefaut();
        double b = (Ui.LARGE - 16) / 3;
        ui.bouton("REVANCHE", "Entrée", x, y + 300, b, 48, 18, Ui.Style.PLEIN, ecran::rejouer);
        boolean pareils = d.equipe().get(0) == d.equipe().get(1);
        if (!pareils) ui.bouton("ÉCHANGER LES PERSOS", x + b + 8, y + 300, b, 48, 15, Ui.Style.CONTOUR, () -> { Son.ambiance(""); f.montrer(new EcranJeu(f, d.echange())); });
        ui.bouton("RETOUR MENU", "Échap", pareils ? x + b + 8 : x + 2 * (b + 8), y + 300, pareils ? 2 * b + 8 : b, 48, 16, Ui.Style.CONTOUR, ecran::quitter);
    }
    private void joueurDuel(Ui ui, Duel d, int i, double x, double y) {
        Joueur j = p.joueurs.get(i);
        ui.bloc(x, y, 380, 250, d.vainqueur() == i ? Duo.COULEURS[i] : Ui.BORD);
        image(ui.g, d.tete(i), x + 12, y + 10, 52, 52);
        ui.gauche("JOUEUR " + (i + 1), x + 76, y + 31, 14, true, Duo.COULEURS[i]);
        ui.gauche(j.victimes < 2 ? j.victimes + " zombie abattu" : j.victimes + " zombies abattus", x + 76, y + 51, 12, false, "#cccccc");
        ui.droite(d.points(i) + " pts", x + 366, y + 44, 24, true, d.points(i) < 0 ? BarreDuHaut.ALERTE : Ui.BLANC);
        rect(ui.g, x + 12, y + 70, 356, 1, "#333333");
        List<Map.Entry<Espece, Integer>> l = new ArrayList<>(j.tues.entrySet());
        l.sort((a, b) -> b.getValue() - a.getValue());
        for (int k = 0; k < l.size(); k++) {     // (toutes les espèces du jeu tiennent sur quatre rangées)
            double cx = x + 12 + k % 6 * 60, cy = y + 80 + k / 6 * 41;
            image(ui.g, l.get(k).getKey().marche[0], cx, cy, 32, 32);
            ui.ajuste("×" + l.get(k).getValue(), cx + 32, cy + 21, 11.5, true, 27, l.get(k).getKey().estBoss() ? "#ff8a8a" : Ui.BLANC, -1);
        }
    }
    private void finBoxe(Ui ui, BoxeADeux b) {
        int v = Math.max(0, b.vainqueur());
        boolean ceinture = b instanceof Championnat c && c.champion() && c.propre();
        double y = ui.bilan(b.titreFin(), Duo.COULEURS[v]), x = ui.cx() - Ui.LARGE / 2, bas = ceinture ? 172 : 220;
        for (int i = 0; i < 2; i++) {
            double cx = x + i * 434;
            ui.bloc(cx, y, 334, bas, v == i ? Duo.COULEURS[i] : Ui.BORD);
            image(ui.g, b.tete(i), cx + 14, y + bas / 2 - 48, 96, 96);
            double lx = cx + 126, ly = y + bas / 2 - 40;
            ui.ajuste(b.nom(i), lx, ly, 16, true, 196, Duo.COULEURS[i], -1);
            ui.gauche("Coups portés : " + b.coups(i), lx, ly + 30, 13.5, false, Ui.BLANC);
            ui.gauche("Esquives : " + b.esquives(i), lx, ly + 54, 13.5, false, Ui.BLANC);
            ui.gauche("Contres : " + b.contres(i), lx, ly + 78, 13.5, false, Ui.BLANC);
        }
        ui.bloc(x + 342, y, 84, bas, Ui.BORD);
        ui.texte(b.manches[0] + " - " + b.manches[1], ui.cx(), y + bas / 2 + 9, 26, true, Ui.BLANC);
        ui.bloc(x, y + bas + 8, Ui.LARGE, 284 - bas, Ui.BORD);
        double milieu = y + bas + 8 + (284 - bas) / 2 + 5;
        if (b instanceof Championnat c) {
            ui.ajuste(c.bilan(), ui.cx(), ceinture ? y + 284 : milieu, 15, true, Ui.LARGE - 24, c.champion() ? Ui.OR : "#aaaaaa", 0);
            if (ceinture) Championnat.dessiner(ui.g, c.hardcore, ui.cx(), y + bas + 52, 150);
        } else if (b instanceof CombatDeBots c && c.pari != null) ui.ajuste(c.bilan(), ui.cx(), milieu, 16, true, Ui.LARGE - 24, c.gagne() ? Ui.OR : "#aaaaaa", 0);
        else ui.morceaux(ui.cx(), milieu, 16, true, "COMBATS GAGNÉS : ", "#aaaaaa", "" + b.victoires(0), Duo.COULEURS[0], " - ", Ui.BLANC, "" + b.victoires(1), Duo.COULEURS[1]);
        ui.parDefaut();
        boolean paris = b instanceof CombatDeBots;                  // la suite se décide dans l'arène
        ui.bouton(b instanceof Championnat c ? c.suite() : paris ? "NOUVEAU COMBAT" : "REVANCHE", "Entrée", x, y + 300, 380, 48, 18, Ui.Style.PLEIN, paris ? () -> { Son.ambiance("menu"); f.montrer(new EcranBots(f)); } : ecran::rejouer);
        ui.bouton("RETOUR MENU", "Échap", x + 388, y + 300, 380, 48, 18, Ui.Style.CONTOUR, ecran::quitter);
    }
    /** Le temps tenu par chacun, dans l'ordre du relais. */
    private static void chacun(Ui ui, Relais r, double m, double y) {
        ui.texte(r.texteFin(), m, y + 67, 12, false, Ui.GRIS);
        int n = r.equipe().size();
        for (int i = 0; i < n; i++) {
            double x = m + (i - n / 2.0) * 82 + 6;
            image(ui.g, r.tete(i, false), x, y + 75, 26, 26);
            ui.gauche(i > r.rang() ? "—" : Campagne.duree(r.tenu(i)), x + 31, y + 93, 14.4, true, Ui.BLANC);
        }
    }
    private void boutonsMission(Ui ui, Donnees suivante, double x, double y) {
        Runnable campagne = () -> f.montrer(new EcranCampagne(f));
        double b = (Ui.LARGE - 16) / 3, q = (Ui.LARGE - 24) / 4;
        if (suivante == null && ecran.revoyable()) {
            ui.bouton("RÉESSAYER", "Entrée", x, y, q, 48, 16, Ui.Style.PLEIN, ecran::rejouer);
            ui.bouton("REVOIR", x + q + 8, y, q, 48, 16, Ui.Style.CONTOUR, ecran::revoir);
            ui.bouton("RETOUR CAMPAGNE", x + 2 * (q + 8), y, q, 48, 15.5, Ui.Style.DORE, campagne);
            ui.bouton("RETOUR MENU", "Échap", x + 3 * (q + 8), y, q, 48, 15, Ui.Style.CONTOUR, ecran::quitter);
            return;
        }
        if (suivante == null) {
            ui.bouton(mission.victoire ? "REJOUER" : "RÉESSAYER", "Entrée", x, y, b, 48, 18, Ui.Style.PLEIN, ecran::rejouer);
            ui.bouton("RETOUR CAMPAGNE", x + b + 8, y, b, 48, 16, Ui.Style.DORE, campagne);
            ui.bouton("RETOUR MENU", "Échap", x + 2 * (b + 8), y, b, 48, 16, Ui.Style.CONTOUR, ecran::quitter);
            return;
        }
        ui.colore("MISSION SUIVANTE", x, y, q, 48, 15.5, "#2e9a4a", "#2e9a4a", Ui.BLANC, () -> Campagne.lancer(f, suivante.texte("id"), null));
        ui.bouton("REJOUER", x + q + 8, y, q, 48, 16, Ui.Style.CONTOUR, ecran::rejouer);
        ui.bouton("RETOUR CAMPAGNE", x + 2 * (q + 8), y, q, 48, 15.5, Ui.Style.DORE, campagne);
        ui.bouton("RETOUR MENU", "Échap", x + 3 * (q + 8), y, q, 48, 15, Ui.Style.CONTOUR, ecran::quitter);
    }
}
