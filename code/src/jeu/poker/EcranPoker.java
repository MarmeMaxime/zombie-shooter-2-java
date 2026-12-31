package jeu.poker;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import jeu.Fenetre;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.camp.EcranCamp;
import jeu.ecrans.EcranStats;
import jeu.ecrans.Menu;
import jeu.ecrans.Ui;
import jeu.partie.Dialogue;
import jeu.partie.Orateur;
import jeu.persos.Perso;
import jeu.progression.Progres;

/** La table de poker du camp : on s'assoit, on joue des mains, on repart avec ce qui reste. */
public final class EcranPoker extends Menu {
    private enum Etat { ASSEOIR, JEU, COMPTE }
    private enum Fiche { AUCUNE, REGLES, MAINS, PARTIR }
    private static final int[] MISES = { 50, 100, 250, 500 };
    private static final double BULLE = 3.2, COMPTER = 1.4;
    private static final Map<Caractere, String> DITS = new EnumMap<>(Map.of(Caractere.BRUTUS, "Elle est tombée toute seule.", Caractere.LASSIE, "C'est l'électricité statique. Prouve le contraire."));

    private final boolean vrai = Bourses.pourDeVrai();
    private final Random hasard = new Random();
    private final Dialogue dialogue = new Dialogue();
    private Etat etat = Etat.ASSEOIR;
    private Fiche fiche = Fiche.AUCUNE;
    private Partie t;
    private int apport, relance = Partie.PAS, garde;      // garde : les points du joueur la dernière fois qu'on les a écrits
    private double attente, age, affiche;                 // affiche : le nombre de points qui défile
    private String message = "", couleurMessage = Ui.BLANC, bulle = "";
    private Siege parle;
    private double ageBulle, ageMessage;
    private int compte;                                   // les points avec lesquels on repart

    public EcranPoker(Fenetre f) { super(f); }
    @Override public boolean calme() { return true; }

    /* ---------- S'asseoir, partir ---------- */
    private static int cranes() { return Progres.compte("cranes"); }
    private void asseoir(int cranes) {
        apport = cranes;
        if (vrai) Bourses.asseoir(cranes);
        t = new Partie(Caractere.de(f.perso), cranes * Bourses.POINTS_PAR_CRANE, Bourses.adversaires(f.perso), Bourses::de, hasard);
        t.prises = Bourses.prises();
        garde = t.joueur.points;
        affiche = garde;
        etat = Etat.JEU;
        dire(t.sieges.get(1), "On joue proprement. Je regarde vos manches.");
        donner();
        if (Progres.ajouter("conseilsVus", "poker")) fiche = Fiche.REGLES;   // la première fois, on commence par là
    }
    private void donner() { relance = Partie.PAS; message = ""; t.donner(); attente = 1.1; ecrire(); }
    private boolean enPleineMain() { return etat == Etat.JEU && t.phase() != Partie.Phase.FIN; }
    @Override public void retour() {
        if (fiche != Fiche.AUCUNE) { fiche = Fiche.AUCUNE; return; }
        if (dialogue.ouvert()) return;
        if (etat != Etat.JEU) { f.montrer(new EcranCamp(f)); return; }
        if (enPleineMain() && t.joueur.enMain()) fiche = Fiche.PARTIR; else partir();
    }
    /** Le compteur défile, puis les points redeviennent des crânes. */
    private void partir() {
        ecrire();
        fiche = Fiche.AUCUNE;
        compte = t.joueur.points;
        if (vrai) Bourses.rendre();
        etat = Etat.COMPTE;
        age = 0;
        f.ui.changerEcran();
    }
    private void ecrire() { garde = t.joueur.points; if (vrai) Bourses.garder(t); }

    /* ---------- Le temps passe ---------- */
    @Override public void dessinerFond(Graphics2D g, double dt) {
        avancer(dt);
        f.fond.table(g);
        dt = Math.min(dt, 0.1);
        dialogue.maj(dt);
        double avant = age;
        age += dt;
        if (etat == Etat.COMPTE && age < COMPTER && (int) (age * 14) != (int) (avant * 14)) Son.effet("bouton", 1.2 + age / 3);
        if (etat != Etat.JEU || fiche != Fiche.AUCUNE || dialogue.ouvert()) return;
        if (parle != null && (ageBulle += dt) > BULLE) parle = null;
        affiche += Math.signum(t.joueur.points - affiche) * Math.min(Math.abs(t.joueur.points - affiche), Math.max(600, Math.abs(t.joueur.points - affiche) * 5) * dt);
        ageMessage += dt;
        t.avancer(dt);
        if (t.tour() != null && !t.tour().humain && (attente -= dt) <= 0) { t.jouer(); attente = 0.7 + 0.7 * hasard.nextDouble(); }
        t.faits.forEach(this::raconter);
        t.faits.clear();
        if (t.joueur.points != garde) ecrire();
    }
    private void dire(Siege s, String texte) { parle = s; bulle = texte; ageBulle = 0; if (!s.qui.orateur.voix.isEmpty()) Son.effet(s.qui.orateur.voix); }
    private static String nombre(int n) { return EcranStats.nombre(n); }
    private void annoncer(String texte, String couleur) { message = texte; couleurMessage = couleur; ageMessage = 0; }
    private void raconter(Partie.Evenement e) {
        Siege s = e.qui();
        String nom = s.nom(), n = nombre(e.points());
        switch (e.fait()) {
            case MAIN, CARTE -> Son.effet("esquive", 1.6);
            case MISE -> Son.effet("bouton", 0.8);
            case TOUT -> { Son.effet("bouton", 0.6); if (s.qui == Caractere.MIRA && !s.humain) dire(s, "Tout. J'aime quand ça saute."); }
            case COUCHE -> { }
            case GESTE -> { if (s.qui == Caractere.MIRA) Son.effet("explosion", 1.3); else if (s.qui == Caractere.LASSIE) Son.effet("bipCharge", 1.6); else if (s.qui == Caractere.BRUTUS) Son.effet("pose", 1.5); }
            case PRIS -> { annoncer(nom + " trichait ! Tu prends " + n + " points", "#7ae08a"); if (DITS.containsKey(s.qui)) dire(s, DITS.get(s.qui)); }
            case ERREUR -> { annoncer(nom + " ne trichait pas. Tu lui paies " + n + " points", "#ff8a7a"); if (s.qui == Caractere.LASSIE) dire(s, DITS.get(s.qui)); }
            case JOUEUR_PRIS -> { Bourses.prise(); ecrire(); annoncer(nom + " t'a vu tricher ! Tu perds " + n + " points", "#ff8a7a"); }
            case REUSSI -> { Son.effet("ton660"); annoncer(s.humain ? "Un as dans ta main" : "Tu as vu les cartes de " + nom, "#7ae08a"); }
            case JOUEUR_VIRE -> { if (vrai) Bourses.virer(); ecrire(); dialogue.dire(Orateur.SERGENT, "Dehors. Et rends la carte.", "Suite ▶", this::partir); }
            case GAGNE -> {
                boolean pareil = t.gagnants.size() > 1 && t.gagnants.stream().allMatch(q -> q.gain == s.gain);
                if (pareil) annoncer("Égalité : " + n + " points chacun", Ui.OR);
                else if (s.humain || !t.gagnants.contains(t.joueur)) annoncer((s.humain ? "Tu gagnes " + n + " points" : nom + " gagne " + n + " points") + (t.montrees ? " · " + Combinaison.de(t.visibles(s)).figure().nom : ""), s.humain ? "#7ae08a" : Ui.BLANC);
                if (s.humain) Son.effet("cloche", 1.4); else if (s.qui == Caractere.SOLDAT) dire(s, "…");
                ecrire();
            }
        }
    }

    /* ---------- L'écran ---------- */
    @Override public void dessiner(Ui ui) {
        if (fiche == Fiche.REGLES) { Fiches.regles(ui, () -> fiche = Fiche.AUCUNE); return; }
        if (fiche == Fiche.MAINS) { Fiches.mains(ui, etat == Etat.JEU && !t.joueur.cartes.isEmpty() ? Combinaison.de(t.visibles(t.joueur)).figure() : null, () -> fiche = Fiche.AUCUNE); return; }
        switch (etat) { case ASSEOIR -> accueil(ui); case COMPTE -> compter(ui); case JEU -> table(ui); }
        if (dialogue.ouvert()) dialogue.dessiner(ui, false);
    }
    private void fiches(Ui ui, double droite, double y) {
        ui.bouton("Règles", droite - 92, y, 92, 27, 12.5, Ui.Style.DISCRET, () -> fiche = Fiche.REGLES);
        ui.bouton("Les mains", droite - 194, y, 96, 27, 12.5, Ui.Style.DISCRET, () -> fiche = Fiche.MAINS);
    }

    private void accueil(Ui ui) {
        double y = ui.page("Poker", Ui.OR, -1, this::retour), m = ui.cx();
        ui.bloc(m - 250, y + 20, 500, 280, Ui.BORD);
        List<Caractere> l = Bourses.adversaires(f.perso);
        for (int i = 0; i < l.size(); i++) {
            double x = m + (i - l.size() / 2.0) * 112 + 6;
            Tics.dessiner(ui.g, l.get(i), "repos", temps(), x + 2, y + 24, 96, 72);
            ui.texte(l.get(i).nom(), x + 50, y + 110, 13, true, Ui.BLANC);
            ui.texte(nombre(Bourses.de(l.get(i))), x + 50, y + 127, 12.5, true, "#ffb04a");
        }
        fiches(ui, m + 238, y + 262);
        if (vrai && Bourses.vire()) { ui.texte("Tu t'es fait sortir.", m, y + 180, 16, true, "#ff8a7a"); ui.texte("Reviens après une partie.", m, y + 204, 13.5, false, "#dddddd"); return; }
        if (l.stream().noneMatch(c -> Bourses.de(c) >= Partie.DEPART)) { ui.texte("Ils n'ont plus rien. Reviens après une partie.", m, y + 190, 14, true, "#dddddd"); return; }
        if (!vrai) {
            ui.texte("Triches actives : on joue pour rien.", m, y + 170, 13.5, false, "#dddddd");
            ui.parDefaut();
            ui.bouton("S'ASSEOIR", m - 90, y + 188, 180, 40, 17, Ui.Style.PLEIN, () -> asseoir(500));
            return;
        }
        ui.texte("Avec combien de crânes ? Un crâne = 10 points", m, y + 162, 13.5, false, "#dddddd");
        for (int i = 0; i < MISES.length; i++) {
            int n = MISES[i];
            boolean peut = cranes() >= n;
            double x = m - 236 + i * 119;
            if (peut) ui.parDefaut();
            alpha(ui.g, peut ? 1 : 0.35);
            if (peut) ui.tuile(x, y + 176, 113, 62, false, () -> asseoir(n)); else ui.cadre(x, y + 176, 113, 62, 1, "#777777");
            ui.texte(n + " 💀", x + 56, y + 202, 19, true, Ui.BLANC);
            ui.texte(nombre(n * Bourses.POINTS_PAR_CRANE) + " points", x + 56, y + 224, 12, false, "#ffb04a");
            alpha(ui.g, 1);
        }
        if (cranes() < MISES[0]) ui.texte("Il te faut 50 crânes.", m, y + 253, 12.5, true, "#ff8a7a");
    }

    private void compter(Ui ui) {
        double y = ui.page("Poker", Ui.OR, -1, this::retour), m = ui.cx(), u = Math.min(1, age / COMPTER), v = Monde.borner((age - COMPTER - 0.3) / COMPTER, 0, 1);
        ui.bloc(m - 200, y + 50, 400, 230, Ui.OR);
        ui.texte("Tu repars avec", m, y + 84, 14, false, "#dddddd");
        ui.texte(nombre((int) Math.round(compte * u * (1 - v))) + " points", m, y + 126, 36, true, Ui.BLANC);
        int gagnes = compte / Bourses.POINTS_PAR_CRANE, difference = gagnes - apport;
        ui.texte(nombre((int) Math.round(gagnes * v)) + " 💀", m, y + 176, 36, true, "#ffb04a");
        if (!vrai) ui.texte("Pour rien : les triches sont actives.", m, y + 206, 13, false, "#dddddd");
        else if (v >= 1) ui.texte((difference >= 0 ? "+" : "−") + nombre(Math.abs(difference)) + " 💀", m, y + 206, 16, true, difference >= 0 ? "#7ae08a" : "#ff8a7a");
        ui.parDefaut();
        ui.bouton("RETOUR AU CAMP", m - 90, y + 226, 180, 36, 14, Ui.Style.PLEIN, this::retour);
    }

    /* ---------- La table ---------- */
    // Tout se dessine à la même échelle. Le bord de la table est une ellipse : plus on est assis loin du milieu, plus on est bas.
    private static final double ECHELLE = 2.5, BORD = 128, DEMI = 145 * ECHELLE, PROFOND = 40 * ECHELLE, CACHE = 44, PLACE = 184, PLAQUE = 146, MESSAGE = 3.5;
    private static final double MILIEU = 214, LARGE = 46, DEVANT = 286;   // les cartes de la table ; ce qui est devant nous
    private void table(Ui ui) {
        Graphics2D g = ui.g;
        ui.vignette(new Color(0, 0, 0, 90), new Color(0, 0, 0, 170), 1);
        double x = ui.cx() - 380, y = ui.cy() - 206, m = ui.cx();
        boolean enPause = fiche == Fiche.PARTIR || dialogue.ouvert(), fini = t.phase() == Partie.Phase.FIN;
        List<Siege> l = t.adversaires();
        double debut = m - PLACE * (l.size() - 1) / 2.0;
        for (int i = 0; i < l.size(); i++) assis(ui, l.get(i), debut + i * PLACE, y);
        image(g, Images.une("poker/table"), m - DEMI, y + BORD, 2 * DEMI, 112 * ECHELLE);
        for (int i = 0; i < l.size(); i++) cartes(ui, l.get(i), debut + i * PLACE, y);
        for (int i = 0; i < l.size(); i++) plaque(ui, l.get(i), debut + i * PLACE - 88, y + PLAQUE, 176, enPause);
        for (int i = 0; i < l.size(); i++) tete(ui, l.get(i), debut + i * PLACE + 48, y + 34);
        if (!enPause) { ui.bouton("◀ PARTIR", x, y + 2, 104, 27, 12.5, Ui.Style.CONTOUR, this::retour); fiches(ui, x + 760, y + 2); }
        // Au milieu : ce qui vient d'arriver, puis les cinq cartes de tout le monde
        boolean annonce = !message.isEmpty() && (fini || ageMessage < MESSAGE);
        String texte = annonce ? message : switch (t.phase()) { case PREFLOP -> "Avant le flop · 5 cartes à venir"; case FLOP -> "Le flop · 2 cartes à venir"; case TOURNANT -> "Le turn · 1 carte à venir"; case RIVIERE -> "La river · dernières mises"; case FIN -> ""; };
        cerne(g, texte, m, y + 206, Math.min(17, 17 * 740 / Math.max(1, largeur(g, texte, police(17, true, 0)))), 4, annonce ? couleurMessage : "#dddddd", 0);
        List<Carte> fortes = fortes();
        for (int i = 0; i < 5; i++) {
            double cx = m + (i - 2.5) * (LARGE + 6) + 3, h = LARGE * Tapis.RAPPORT;
            if (i >= t.table.size()) { alpha(g, 0.35); ui.cadre(cx, y + MILIEU, LARGE, h, 1.5, "#ffffff"); alpha(g, 1); continue; }
            carte(ui, t.table.get(i), cx, y + MILIEU, LARGE, fortes);
        }
        // À gauche, nos points et ce qu'on a ; à droite, le pot
        cerne(g, nombre((int) Math.round(affiche)) + " points", x + 8, y + MILIEU + 26, 21, 4, "#ffb04a", -1);
        if (t.joueur.enMain()) { Combinaison.Figure q = Combinaison.de(t.visibles(t.joueur)).figure(); boolean rien = q == Combinaison.Figure.CARTE_HAUTE && t.phase() != Partie.Phase.FIN; cerne(g, rien ? "Rien pour l'instant" : "Tu as : " + q.nom, x + 8, y + MILIEU + 52, 16, 4, rien ? "#dddddd" : Ui.OR, -1); }
        if (!fini) {
            cerne(g, "Pot : " + nombre(t.pot()), x + 752, y + MILIEU + 26, 21, 4, Ui.OR, 1);
            Tapis.jetons(g, t.pot(), x + 640, y + MILIEU + 62);
        }
        joueur(ui, x, y + DEVANT, enPause);
        if (parle != null) bulle(ui, debut + l.indexOf(parle) * PLACE, y + PLAQUE - 6);
        if (fiche == Fiche.PARTIR) confirmer(ui);
    }
    /** Les cartes à entourer : celles qui font notre figure ; à la fin, celles du gagnant. */
    private List<Carte> fortes() {
        boolean fini = t.phase() == Partie.Phase.FIN;
        Siege s = fini && t.montrees ? t.gagnants.getFirst() : t.joueur;
        if (!s.enMain() || fini && !t.montrees) return List.of();
        List<Carte> l = Combinaison.meilleures(t.visibles(s));
        if (Combinaison.de(l).figure() == Combinaison.Figure.CARTE_HAUTE) return List.of();
        return l.stream().filter(c -> Combinaison.compte(l, c)).toList();
    }
    private void carte(Ui ui, Carte c, double x, double y, double l, List<Carte> fortes) {
        Tapis.carte(ui.g, c, x, y, l);
        if (fortes.contains(c)) ui.cadre(x - 1.5, y - 1.5, l + 3, l * Tapis.RAPPORT + 3, 2.5, Ui.OR);
    }
    /** Au-dessus de sa tête : il nous regarde, ou il va le faire. */
    private void tete(Ui ui, Siege s, double x, double y) {
        if (!t.joueur.enMain() || t.phase() == Partie.Phase.FIN || !s.nousRegarde() && !s.seTourne()) return;
        signe(ui, s.nousRegarde(), x, y);
    }
    /** L'œil rouge, ou le « ! » jaune. */
    static void signe(Ui ui, boolean nous, double x, double y) {
        Graphics2D g = ui.g;
        arrondi(g, x - 15, y - 12, 30, 24, 7, "#000000");
        arrondi(g, x - 13, y - 10, 26, 20, 5, nous ? Ui.ROUGE : Ui.OR);
        if (!nous) { ui.texte("!", x, y + 7, 19, true, "#1a1a1a"); return; }
        couleur(g, "#ffffff");
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x - 10, y); p.quadTo(x, y - 11, x + 10, y); p.quadTo(x, y + 11, x - 10, y); p.closePath();
        g.fill(p);
        couleur(g, "#1a1a1a"); ovale(g, x, y, 3.5, 3.5);
    }
    /** Où passe le bord de la table, à cette distance du milieu. */
    private double bord(Ui ui, double x, double y) { double u = (x - ui.cx()) / DEMI; return y + BORD + PROFOND * (1 - Math.sqrt(1 - u * u)); }
    private void assis(Ui ui, Siege s, double x, double y) {
        boolean fini = t.phase() == Partie.Phase.FIN;
        double haut = bord(ui, x, y) - CACHE * ECHELLE;
        Tics.dessiner(ui.g, s.qui, Tics.pose(s, fini, fini && t.gagnants.contains(s), parle == s && ageBulle < 1.8, temps()), temps(), x - 32 * ECHELLE, haut, 64 * ECHELLE, 48 * ECHELLE);
        if (s.qui == Caractere.SOLDAT && s.enMain() && t.phase() == Partie.Phase.RIVIERE) Tics.points(ui.g, s, x + 46, haut + 12);
    }
    /** Ses deux cartes, quand on peut les voir : à la fin, ou en trichant. */
    private void cartes(Ui ui, Siege s, double x, double y) {
        if (!s.enMain()) return;
        boolean fini = t.phase() == Partie.Phase.FIN;
        if (s.vu || fini && t.montrees) for (int i = 0; i < 2; i++) carte(ui, s.cartes.get(i), x - 90 + i * 40, y + PLAQUE - 56, 38, fini && t.gagnants.contains(s) ? fortes() : List.of());
    }
    private void confirmer(Ui ui) {
        ui.voile(0, 0, 0, 0.6);
        double m = ui.cx(), y = ui.cy() - 70;
        ui.bloc(m - 190, y, 380, 130, Ui.ROUGE);
        ui.texte("Partir en pleine main ?", m, y + 34, 17, true, Ui.BLANC);
        ui.texte("Tu perds les " + nombre(t.joueur.mise) + " points déjà misés.", m, y + 58, 13, false, "#dddddd");
        ui.parDefaut();
        ui.bouton("RESTER", m - 170, y + 78, 160, 34, 14, Ui.Style.PLEIN, () -> fiche = Fiche.AUCUNE);
        ui.bouton("PARTIR", m + 10, y + 78, 160, 34, 14, Ui.Style.CONTOUR, this::partir);
    }

    /** Devant lui : son nom, ses points, ce qu'il vient de faire, et un seul bouton. */
    private void plaque(Ui ui, Siege s, double x, double y, double l, boolean enPause) {
        Graphics2D g = ui.g;
        boolean fini = t.phase() == Partie.Phase.FIN, gagne = fini && t.gagnants.contains(s), accuser = !enPause && t.peutAccuser(s), regarder = !enPause && !accuser && t.peutRegarder(s);
        alpha(g, 0.88); rect(g, x, y, l, 42, Ui.FOND); alpha(g, 1);
        ui.cadre(x, y, l, 42, gagne || accuser || s == t.tour() ? 2 : 1, gagne ? Ui.OR : accuser ? Ui.ROUGE : s == t.tour() ? Ui.BLANC : Ui.BORD);
        alpha(g, s.enMain() ? 1 : 0.5);
        ui.gauche(s.nom(), x + 7, y + 15, 12.5, true, Ui.BLANC);
        ui.droite(nombre(s.points), x + l - 7, y + 15, 13, true, "#ffb04a");
        String fait = s.absent ? "À sec" : fini && t.montrees && s.enMain() ? Combinaison.de(t.visibles(s)).figure().nom : accuser ? "Geste louche" : s == t.tour() ? "Réfléchit…" : s.action;
        double b = accuser || regarder ? 78 : 0;
        ui.ajuste(fait, x + 7, y + 32, 11.5, gagne || accuser, l - b - 16, gagne ? Ui.OR : accuser ? "#ff8a7a" : s == t.tour() ? "#999999" : "#dddddd", -1);
        alpha(g, 1);
        if (accuser) ui.bouton("ACCUSER", x + l - b - 4, y + 20, b, 19, 11, Ui.Style.PLEIN, () -> t.accuser(s));
        else if (regarder) ui.bouton("Espionner", x + l - b - 4, y + 20, b, 19, 10.5, Ui.Style.DISCRET, () -> t.regarder(s));
    }
    private void bulle(Ui ui, double x, double y) {
        Graphics2D g = ui.g;
        double l = 190, h = 16 + 15 * lignes(g, bulle, l - 20, police(12.5, true, 0)), x0 = Monde.borner(x - l / 2, 6, ui.l - l - 6);
        couleur(g, "#000000");
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x - 8, y + 9); p.lineTo(x + 8, y + 9); p.lineTo(x, y); p.closePath();
        g.fill(p);
        rect(g, x0, y + 8, l, h);
        rect(g, x0 + 2, y + 10, l - 4, h - 4, "#f4efe0");
        paragraphe(g, bulle, x0 + l / 2, y + 26, l - 20, 15, police(12.5, true, 0), "#1a1a1a", 0);
    }

    /* ---------- Le joueur ---------- */
    private void joueur(Ui ui, double x, double y, boolean enPause) {
        Graphics2D g = ui.g;
        Siege j = t.joueur;
        boolean fini = t.phase() == Partie.Phase.FIN, gagne = fini && t.gagnants.contains(j);
        alpha(g, 0.92); rect(g, x, y, 760, 126, Ui.FOND); alpha(g, 1);
        ui.cadre(x, y, 760, 126, t.tour() == j || gagne ? 2 : 1, gagne ? Ui.OR : t.tour() == j ? Ui.BLANC : Ui.BORD);
        List<Carte> fortes = fortes();
        alpha(g, j.enMain() ? 1 : 0.4);
        for (int i = 0; i < j.cartes.size(); i++) carte(ui, j.cartes.get(i), x + 10 + i * 84, y + 9, 77, j.enMain() ? fortes : List.of());
        alpha(g, 1);
        if (!j.enMain()) cerne(g, j.action, x + 90, y + 70, 17, 4, "#ff8a7a", 0);
        if (enPause) return;
        double bx = x + 446, large = 304;
        if (fini) { entreDeux(ui, bx, y, large); return; }
        if (j.enMain()) triche(ui, x + 190, y + 10, 240);
        if (t.tour() != j) { ui.ajuste(!j.enMain() ? "La main continue sans toi" : t.tour() == null ? "Les cartes arrivent…" : t.tour().nom() + " réfléchit…", bx + large / 2, y + 68, 15, false, large, "#cccccc", 0); return; }
        miser(ui, bx, y + 14, large);
    }
    /** Le feu du haut dit si on peut y aller ; dessous, tricher, ou s'arrêter à temps. */
    private void triche(Ui ui, double x, double y, double l) {
        Graphics2D g = ui.g;
        Siege nous = null, bientot = null;
        for (Siege s : t.adversaires()) if (s.nousRegarde()) nous = s; else if (s.seTourne()) bientot = s;
        String c = nous != null ? Ui.ROUGE : bientot != null ? Ui.OR : "#2f8f4a";
        rect(g, x, y, l, 27, c);
        ui.ajuste(nous != null ? nous.nom() + " te regarde" : bientot != null ? bientot.nom() + " va te regarder !" : "Personne ne te regarde", x + l / 2, y + 18.5, 13.5, true, l - 12, nous == null && bientot != null ? "#1a1a1a" : Ui.BLANC, 0);
        double fait = t.tricherie();
        if (fait >= 0) {
            rect(g, x, y + 35, l, 20, "#111111");
            rect(g, x, y + 35, l * fait, 20, Ui.OR);
            ui.cadre(x, y + 35, l, 20, 1, Ui.BLANC);
            cerne(g, t.cible() == null ? "Un as sort de ta manche…" : "Tu espionnes " + t.cible().nom() + "…", x + l / 2, y + 49.5, 12.5, 3, Ui.BLANC, 0);
            deux(ui, bientot != null ? "VITE, ANNULE !" : "ANNULER", "Si on te regarde, tu perds ta mise", x, y + 62, l, 44, Ui.Style.PLEIN, t::renoncer);
            return;
        }
        if (t.peutSortirUnAs()) deux(ui, "TRICHER : SORTIR UN AS", "Il remplace une de tes cartes", x, y + 34, l, 44, Ui.Style.CONTOUR, t::sortirUnAs);
        else ui.texte("Un seul as par main", x + l / 2, y + 60, 12.5, false, "#999999");
        Siege louche = t.adversaires().stream().filter(t::peutAccuser).findFirst().orElse(null);
        if (louche != null) {
            ui.ajuste("Accuser " + louche.nom() + " :", x + l / 2, y + 91, 11.5, true, l, "#ff8a7a", 0);
            ui.ajuste("Il triche : +" + nombre(louche.mise) + ". Sinon : −" + nombre(t.joueur.mise) + ".", x + l / 2, y + 106, 11.5, false, l, "#dddddd", 0);
        } else ui.ajuste(t.prises > 0 ? "Pris une fois. Encore une, et tu sors." : "Ou espionne les cartes de quelqu'un.", x + l / 2, y + 97, 12, false, l, t.prises > 0 ? "#ff8a7a" : "#cccccc", 0);
    }
    private void entreDeux(Ui ui, double x, double y, double l) {
        if (!t.peutContinuer()) {
            ui.texte(t.joueur.points < Partie.DEPART ? "Tu n'as plus de quoi miser." : "Ils n'ont plus rien.", x + l / 2, y + 44, 15, true, Ui.BLANC);
            ui.parDefaut();
            ui.bouton("PARTIR", x, y + 62, l, 44, 17, Ui.Style.PLEIN, this::partir);
            return;
        }
        ui.parDefaut();
        ui.bouton("MAIN SUIVANTE", x, y + 20, l, 46, 18, Ui.Style.PLEIN, this::donner);
        ui.bouton("PARTIR", x, y + 76, l, 32, 14, Ui.Style.CONTOUR, this::partir);
    }
    /** Un bouton qui dit aussi, en petit, ce qu'il fait. */
    private static void deux(Ui ui, String quoi, String effet, double x, double y, double l, double h, Ui.Style style, Runnable action) {
        ui.bouton("", x, y, l, h, 14, style, action);
        String c = style == Ui.Style.DORE ? Ui.OR : Ui.BLANC;
        ui.ajuste(quoi, x + l / 2, y + h / 2 - 1, 13.5, true, l - 10, c, 0);
        ui.ajuste(effet, x + l / 2, y + h / 2 + 14, 11, false, l - 10, c, 0);
    }
    private void miser(Ui ui, double x, double y, double l) {
        Siege j = t.joueur;
        int n = t.aSuivre(j), max = t.relanceMax(), pas = Partie.PAS;
        relance = Math.max(Math.min(pas, max), Math.min(relance, max));
        double b = (l - 8) / 2;
        deux(ui, "SE COUCHER", "Abandonner la main", x, y, b, 46, Ui.Style.CONTOUR, t::seCoucher);
        ui.parDefaut();
        deux(ui, n == 0 ? "CHECK" : n == j.points ? "TAPIS" : "SUIVRE", n == 0 ? "Rester sans payer" : "Payer " + nombre(n) + " pour rester", x + b + 8, y, b, 46, Ui.Style.PLEIN, () -> { t.suivre(); attente = 0.8; });
        if (max == 0) return;
        ui.bouton("−", x, y + 54, 32, 44, 18, Ui.Style.CONTOUR, () -> relance = Math.max(Math.min(pas, max), (relance - 1) / pas * pas));
        rect(ui.g, x + 36, y + 54, 66, 44, "#111111");
        ui.ajuste("+" + nombre(relance), x + 69, y + 82, 17, true, 60, Ui.OR, 0);
        ui.bouton("+", x + 106, y + 54, 32, 44, 18, Ui.Style.CONTOUR, () -> relance = Math.min(max, relance + pas));
        ui.bouton("MAX", x + 142, y + 54, 46, 44, 12.5, Ui.Style.CONTOUR, () -> relance = max);
        deux(ui, "RELANCER", "Miser plus", x + 194, y + 54, l - 194, 44, Ui.Style.DORE, () -> { t.relancer(relance); attente = 0.8; });
    }
}
