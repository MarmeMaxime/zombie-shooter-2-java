package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Langue;
import jeu.base.Monde;
import jeu.campagne.Campagne;
import jeu.campagne.Mission;
import jeu.commandes.Commande;
import jeu.commandes.CommandeDuo;
import jeu.commandes.Manette;
import jeu.modes.Cauchemar;
import jeu.modes.Duel;
import jeu.modes.Duo;
import jeu.modes.Relais;
import jeu.partie.Contrat;
import jeu.partie.Partie;
import jeu.partie.Scenario;
import jeu.partie.Triche;
import jeu.persos.Pouvoir;

/** Ce qui s'écrit par-dessus la partie : la barre du haut, la vie du boss, les annonces et les sous-titres. */
final class BarreDuHaut {
    private final EcranJeu ecran;
    private final Partie p;
    private final boolean modeVagues;
    private final Scenario scenario;
    private final Duo duo;   // à deux, ou null
    private final Mission mission;   // la mission de la campagne, ou null

    BarreDuHaut(EcranJeu ecran) {
        this.ecran = ecran;
        p = ecran.partie();
        modeVagues = p.vagues != null;
        scenario = p.scenario;
        duo = scenario instanceof Duo d ? d : null;
        mission = scenario instanceof Mission m ? m : null;
    }

    /** Les infos du haut ; pendant le jeu, avec ses deux boutons. */
    void dessiner(Ui ui, boolean enJeu) {
        if (enJeu && duo == null) {   // (à deux, la souris tire : pas de bouton à l'écran)
            ui.rond("pause", 10, 10, 34, 16, new Color(0, 0, 0, 102), new Color(255, 255, 255, 153), ecran::pause);
            ui.rond("options", ui.l - 44, 10, 34, 20, new Color(0, 0, 0, 102), new Color(255, 255, 255, 153), ecran::options);
        }
        if (scenario instanceof Cauchemar) { boss(ui); return; }   // (BarreDesMonstres dessine le reste)
        if (p.regle().toutSeule()) return;   // (sur le ring, les jauges des boxeurs suffisent)
        double bord = duo != null ? 10 : 54, gauche = duo instanceof Duel d ? cote(ui, d, 0) : survie(ui, bord), droite = duo instanceof Duel d ? cote(ui, d, 1) : points(ui, ui.l - bord);
        avancement(ui, gauche + 6, droite - 6);
        boss(ui);
    }
    private void boss(Ui ui) {
        if (p.boss == null) return;
        double l = ui.l * 0.6, x = ui.cx() - l / 2;
        texte(ui.g, p.boss.nomAffiche().toUpperCase(), ui.cx(), 58, police(14.4, true, 3), Ui.ROUGE, 0, "#000000");
        for (int i = 4; i > 0; i--) { alpha(ui.g, 0.12); arrondi(ui.g, x - i * 2, 65 - i * 2, l + i * 4, 10 + i * 4, i * 2, "#ff0000"); }
        alpha(ui.g, 1);
        rect(ui.g, x, 65, l, 10, "#000000");
        rect(ui.g, x + 2, 67, l - 4, 6, "#330000");
        ui.g.setPaint(new GradientPaint(0, 67, new Color(0xff5a3a), 0, 73, new Color(0xb01010)));
        rect(ui.g, x + 2, 67, (l - 4) * Math.max(0, p.boss.pv / p.boss.pvMax), 6);
    }

    private static final double HAUT = 15, EPAIS = 24, TAILLE = 14;
    private static final String VERT = "#7dff6a";
    static final String ALERTE = "#ff4a3a";
    /** Le fond sombre d'une info : on la lit sur tous les décors. */
    private static void plaque(Ui ui, double x, double l, String bord) {
        ui.g.setColor(new Color(12, 10, 14, 165));
        rect(ui.g, x, HAUT, l, EPAIS);
        if (bord != null) ui.cadre(x, HAUT, l, EPAIS, 1.5, bord);
    }
    /** Écrit une suite de (texte, couleur) ; une couleur vide veut dire que le texte est le nom d'un émoji. Rend où elle finit. */
    private static double ecrire(Ui ui, double x, double taille, String... m) {
        for (int i = 0; i < m.length; i += 2) {
            if (m[i + 1].isEmpty()) ui.emoji(m[i], x + taille * 0.65, HAUT + EPAIS / 2, taille * 0.93);
            else texte(ui.g, m[i], x, HAUT + EPAIS / 2 + taille * 0.34, police(taille, true, 0), m[i + 1], -1, "#000000");
            x += large(ui, taille, m[i], m[i + 1]);
        }
        return x;
    }
    private static double large(Ui ui, double taille, String... m) {
        double total = 0;
        for (int i = 0; i < m.length; i += 2) total += m[i + 1].isEmpty() ? taille * 1.3 : largeur(ui.g, m[i], police(taille, true, 0));
        return total;
    }

    /** Au duel, chacun son côté : son score au bord, sa jauge à la suite. Rend où il finit, vers le milieu. */
    private double cote(Ui ui, Duel d, int i) {
        String[] score = { "" + d.points(i), d.points(i) < 0 ? ALERTE : Ui.BLANC, " pts", Ui.GRIS };
        double texte = large(ui, TAILLE, score), l = Math.max(104, texte + 36), x = i == 0 ? 10 : ui.l - 10 - l;
        plaque(ui, x, l, p.joueurs.get(i).repit > 0 ? ALERTE : null);
        rect(ui.g, x + 5, HAUT + 5, 14, EPAIS - 10, Duo.COULEURS[i]);   // le même numéro qu'au-dessus de sa tête
        texte(ui.g, "" + (i + 1), x + 12, HAUT + 16, police(12, true, 0), "#1a1208", 0, null);
        ecrire(ui, x + 22 + (l - 26 - texte) / 2, TAILLE, score);
        Pouvoir q = p.joueurs.get(i).pouvoir;
        String touche = touche(i, Commande.POUVOIR, "X");
        if (i == 0) return pouvoir(ui, x + l + 6, q, "", "", touche);
        double debut = x - 6 - largeJauge(ui, jauge(q, "", "", touche));
        pouvoir(ui, debut, q, "", "", touche);
        return debut;
    }
    /** À gauche : les vies (toujours la même place, qu'on en ait 1 ou 15), et la jauge du pouvoir. */
    private double survie(Ui ui, double x) {
        if (scenario instanceof Relais r) return pouvoir(ui, equipe(ui, r, x) + 6, p.pouvoir, "", "", Commande.POUVOIR.libelle());
        String[] vies = p.vies > 3 ? new String[] { "vie", "", "×" + p.vies, Ui.BLANC } : new String[2 * Math.max(0, p.vies)];
        if (p.vies <= 3) for (int i = 0; i < vies.length; i += 2) { vies[i] = "vie"; vies[i + 1] = ""; }
        double l = Math.max(3 * TAILLE * 1.3, large(ui, TAILLE, vies)) + 10;
        plaque(ui, x, l, p.vies == 1 && p.horloge % 0.8 < 0.4 ? ALERTE : null);
        ecrire(ui, x + 5, TAILLE, vies);
        x += l + 6;
        if (duo == null) return pouvoir(ui, x, p.pouvoir, "", "", Commande.POUVOIR.libelle());
        for (int i = 0; i < 2; i++) x = pouvoir(ui, x, p.joueurs.get(i).pouvoir, (i + 1) + " ", Duo.COULEURS[i], touche(i, Commande.POUVOIR, "X")) + 6;
        return x - 6;
    }
    /** Au relais, l'équipe à la place des cœurs : celui qui joue en grand, ceux qui attendent, et en gris ceux qui sont tombés. */
    private static double equipe(Ui ui, Relais r, double x) {
        int n = r.equipe().size();
        plaque(ui, x, n * 21 + 17, null);
        double cx = x + 5;
        for (int i = 0; i < n; i++) {
            boolean joue = i == r.rang() && !r.tombe(i);
            double t = joue ? 28 : 18, y = HAUT + (EPAIS - t) / 2;
            if (joue) { rect(ui.g, cx, y, t, t, "#33290f"); ui.cadre(cx, y, t, t, 1.5, Ui.OR); }
            alpha(ui.g, r.tombe(i) ? 0.55 : 1);
            image(ui.g, r.tete(i, r.tombe(i)), cx + (joue ? 2 : 0), y + (joue ? 2 : 0), joue ? 24 : 18, joue ? 24 : 18);
            alpha(ui.g, 1);
            cx += t + 3;
        }
        return x + n * 21 + 17;
    }
    private static String[] jauge(Pouvoir q, String numero, String couleur, String touche) {
        boolean pret = q.pret();
        if (q.bloque()) return new String[] { numero, numero.isEmpty() ? Ui.BLANC : couleur, "u1f512", "", " " + 100 * q.charge / q.requis() + " %", "#888888" };
        return new String[] { numero, numero.isEmpty() ? Ui.BLANC : couleur, pret ? "★ PRÊT" : "★ " + 100 * q.charge / q.requis() + " %", pret ? Ui.OR : Ui.BLANC, " (" + touche + ")", Ui.BLANC };
    }
    private static double largeJauge(Ui ui, String[] jauge) { return Math.max(112, large(ui, 13, jauge) + 16); }
    /** La jauge du pouvoir. */
    private double pouvoir(Ui ui, double x, Pouvoir q, String numero, String couleur, String touche) {
        boolean pret = q.pret();
        String[] pouvoir = jauge(q, numero, couleur, touche);
        double texte = large(ui, 13, pouvoir), l = largeJauge(ui, pouvoir);
        plaque(ui, x, l, pret ? Ui.OR : null);
        rect(ui.g, x + 3, HAUT + 3, (l - 6) * Math.min(1, (double) q.charge / q.requis()), EPAIS - 6, q.bloque() ? "#3a3a3a" : pret ? "#7a5a10" : "#5a4a78");
        ecrire(ui, x + (l - texte) / 2, 13, pouvoir);
        return x + l;
    }

    /** La touche de l'un des deux, ou son bouton de manette. */
    private static String touche(int i, Commande c, String bouton) { return Manette.tenue(i) ? bouton : CommandeDuo.de(i, c).libelle(); }

    /** À droite : le score, et la vie qu'il peut acheter (en Vagues, on l'achète à la boutique). */
    private double points(Ui ui, double x) {
        boolean achat = !modeVagues && p.viePossible();
        if (!modeVagues && p.achat()) {
            String c = achat ? VERT : Ui.GRIS;
            String[] vie = { "+", c, "vie", "", " " + p.prixVie + (duo != null ? "" : " (" + Commande.VIE.libelle() + ")"), c };
            double l = large(ui, TAILLE, vie) + 14;
            plaque(ui, x -= l, l, achat ? VERT : null);
            ecrire(ui, x + 7, TAILLE, vie);
            x -= 6;
        }
        String[] score = { "" + p.score, achat ? VERT : Ui.OR, " pts", Ui.GRIS };
        double texte = large(ui, TAILLE, score), l = Math.max(80, texte + 14);
        plaque(ui, x -= l, l, null);
        ecrire(ui, x + (l - texte) / 2, TAILLE, score);
        return x;
    }

    /** Au milieu : la vague, l'objectif de la mission, ou le temps. */
    private void avancement(Ui ui, double debut, double fin) {
        String temps = Campagne.duree((int) (scenario != null ? scenario.chrono() : p.temps));
        boolean alerte = false;
        String[] m = { temps, Ui.BLANC };
        if (modeVagues) {
            List<String> v = new ArrayList<>(List.of("Vague " + p.vagues.numero + " · ", Ui.BLANC, "zombie", "", " " + p.vagues.restants() + " · " + temps, Ui.BLANC));
            List<String> reserve = p.vagues.reserve();
            Contrat[] contrats = { p.vagues.contrat, p.vagues.contrat2 };
            for (Contrat c : contrats) if (c != null) v.addAll(List.of(" · ", Ui.BLANC, c.icone, "", " " + c.nom, p.vagues.rate && c == Contrat.INTOUCHABLE ? "#888888" : BoutiqueVagues.CONTRAT));
            if (p.vagues.amende > 0) v.addAll(List.of(" −" + p.vagues.amende, "#ff6b6b"));
            if (!reserve.isEmpty()) v.addAll(List.of(" ", Ui.BLANC));
            for (String icone : reserve) v.addAll(List.of(icone, ""));
            m = v.toArray(String[]::new);
        } else if (scenario != null && !scenario.hud().isEmpty()) {
            alerte = p.regle().alerte() && p.horloge % 0.6 < 0.3;
            String couleur = alerte ? ALERTE : Ui.OR;
            m = new String[] { scenario.hud(), couleur, " · " + temps, Ui.BLANC };
            if (large(ui, TAILLE, m) + 16 > fin - debut) m = new String[] { scenario.hud(), couleur };   // l'objectif d'abord
        }
        if (p.classique != null && p.classique.dixiemes() > 10) m = new String[] { "Série", Ui.OR, " ×1," + p.classique.dixiemes() % 10, Ui.OR, " · " + temps, Ui.BLANC };
        if (duo instanceof Duel d) alerte = d.chrono() <= 10 && p.horloge % 0.6 < 0.3;
        double place = fin - debut - 16, l = large(ui, TAILLE, m), taille = l > place ? Math.floor(TAILLE * place / l * 4) / 4 : TAILLE;   // (trop de choses à dire : on écrit plus petit)
        l = large(ui, taille, m) + 16;
        double x = Monde.borner(ui.cx() - l / 2, debut, Math.max(debut, fin - l));
        plaque(ui, x, l, alerte ? ALERTE : null);
        ecrire(ui, x + 8, taille, m);
    }

    /** Les infos de la console, dans le coin. */
    void infos(Ui ui, double images) {
        String[] l = { Math.round(images) + " images/s", (modeVagues ? "vague " + p.vagues.numero : mission != null ? mission.id() : scenario != null ? scenario.getClass().getSimpleName() : "classique") + " (" + p.regles() + ")", p.monstres.size() + " monstres",
            String.format("%.1f s", p.temps), "perso : y " + Math.round(p.joueur.y), "vitesse " + Triche.fois() };
        Font police = new Font("Consolas", Font.PLAIN, 10);
        double large = 0;
        for (String t : l) large = Math.max(large, largeur(ui.g, t, police));
        ui.g.setColor(new Color(0, 0, 0, 153));
        rect(ui.g, 8, ui.h - 98, large + 16, 90);
        for (int i = 0; i < l.length; i++) texte(ui.g, l[i], 16, ui.h - 84 + i * 14, police, "#7dff9a", -1, null);
    }

    void bandeau(Ui ui) {
        double t = p.ageBandeau / 2.4, a = t < 0.15 ? t / 0.15 : t < 0.75 ? 1 : 1 - (t - 0.75) / 0.25;
        String[] lignes = Langue.traduire(p.bandeau).split("\n");
        for (int i = 0; i < lignes.length; i++) lignes[i] = Langue.fixe(lignes[i]);
        double taille = mission != null ? 24 : 38.4;
        for (String s : lignes) while (taille > 12 && largeur(ui.g, s, police(taille, true, 6)) > ui.l - 40) taille = Math.ceil(taille) - 1;   // (l'espace entre les lettres, lui, ne rétrécit pas)
        AffineTransform avant = ui.g.getTransform();
        ui.grossir(0, ui.h * 0.38, ui.l, 44, t < 0.15 ? 1.6 - 0.6 * t / 0.15 : 1);
        alpha(ui.g, a);
        for (int i = 0; i < lignes.length; i++) {
            double y = ui.h * 0.38 + 33 + i * taille * 1.25;
            lueur(ui.g, lignes[i], ui.cx(), y, police(taille, true, 6), "#000000", 10);
            texte(ui.g, lignes[i], ui.cx(), y, police(taille, true, 6), Ui.OR, 0, "#8a0000");
        }
        alpha(ui.g, 1);
        ui.g.setTransform(avant);
    }

    /** Ce que quelqu'un dit sans arrêter le jeu, en bas de l'écran. */
    void sousTitre(Ui ui) {
        if (scenario.sousTitre.isEmpty()) return;
        String t = scenario.sousTitreQui.nom + " : « " + scenario.sousTitre + " »";
        Font police = police(12, true, 0);
        double max = Math.min(ui.l - 40, 760), age = scenario.ageSousTitre, a = Math.min(1, Math.min(age * 4, (scenario.dureeSousTitre() - age) * 2));
        int n = lignes(ui.g, t, max, police);
        double l = n > 1 ? max : largeur(ui.g, t, police), h = n * 16 + 8, y = ui.h - 10 - h;
        alpha(ui.g, 0.7 * a); rect(ui.g, ui.cx() - l / 2 - 10, y, l + 20, h, "#000000");
        alpha(ui.g, a); paragraphe(ui.g, t, ui.cx(), y + 16, max, 16, police, "#ffe8f4", 0);
        alpha(ui.g, 1);
    }
}
