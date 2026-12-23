package jeu;

import static jeu.Dessin.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** La partie à l'écran : la barre du haut, la pause, la boutique des Vagues et l'écran de fin. */
final class EcranJeu implements Ecran {
    private enum Etat { JEU, PAUSE, DECOMPTE, BOUTIQUE, FIN }

    private final Fenetre f;
    private final Partie p;
    private final boolean modeVagues;
    private final Scenario scenario;
    private final Duo duo;                // à deux, ou null
    private final Mission mission;        // la mission de la campagne, ou null
    private final Dialogue dialogue = new Dialogue();
    private final MenuPause menu = new MenuPause();
    private Etat etat = Etat.JEU;
    private int cranes;            // gagnés à la fin de la partie
    private double decompte, ageFin, images = 60;
    private String record = "";

    EcranJeu(Fenetre f, boolean modeVagues) { this(f, new Partie(f.perso, f.hardcore, modeVagues, Vertige.sousCafe())); }
    EcranJeu(Fenetre f, Scenario s) { this(f, s.partie()); }
    private EcranJeu(Fenetre f, Partie p) {
        this.f = f;
        this.p = p;
        modeVagues = p.vagues != null;
        scenario = p.scenario;
        mission = scenario instanceof Mission m ? m : null;
        duo = scenario instanceof Duo d ? d : null;
        p.dialogue = dialogue;
        Son.ambiance(scenario != null ? scenario.musique() : p.hardcore ? "hardcore" : "normal");
        if (scenario == null) return;
        scenario.dialogue = dialogue;
        scenario.fin = scenario instanceof Entrainement ? this::quitter : this::bilan;
        if (mission != null) mission.fenetre = f;
        scenario.demarrer();
    }

    private void changer(Etat e) { etat = e; menu.oublier(); for (Joueur j : p.joueurs) j.relacher(); f.ui.changerEcran(); }

    /* ---------- Déroulement ---------- */
    @Override public void dessinerFond(Graphics2D g, double dt) {
        if (etat == Etat.DECOMPTE) {
            double avant = decompte;
            decompte -= dt;
            if (decompte <= 0) { etat = Etat.JEU; Son.pause(false); reprendreLesGestes(); }
            else if (Math.ceil(decompte * 2) != Math.ceil(avant * 2)) Son.effet(decompte <= 0.5 ? "ton660" : "ton440");
        }
        if (etat == Etat.JEU && dialogue.ouvert()) dialogue.maj(dt);
        else if (etat == Etat.JEU) {
            double reste = dt * Triche.vitesse;   // jeu accéléré : plusieurs petits pas, jamais un grand
            do { p.maj(Math.min(reste, Partie.DT_MAX)); reste -= Partie.DT_MAX; } while (reste > 0 && p.enCours && !dialogue.ouvert() && f.ecran() == this && (p.vagues == null || !p.vagues.boutique));
            if (dialogue.ouvert()) { p.joueur.relacher(); f.ui.changerEcran(); }
            if (!p.enCours) finir();
            else if (p.vagues != null && p.vagues.boutique) { enregistrer(); changer(Etat.BOUTIQUE); }
        }
        if (etat == Etat.FIN || etat == Etat.BOUTIQUE || duo != null && etat == Etat.PAUSE) ageFin += dt; else ageFin = 0;
        if (dt > 0) images += (1 / dt - images) * Math.min(1, dt * 3);
        p.dessiner(g);
    }

    /** C'est fini, et tout a été raconté : le bilan. */
    private void bilan() { p.enCours = false; if (f.ecran() != this) f.montrer(this); finir(); }
    private void finir() {
        if (etat == Etat.FIN) return;
        if (scenario != null) scenario.arreter();
        if (scenario instanceof Championnat c && c.defi()) { Progres.verifierSucces(); Sauvegarde.sauver(); f.montrer(new EcranJeu(f, new CombatSergent(c.coins.get(0), true))); return; }
        enregistrer();
        if (mission != null && mission.victoire) {
            Campagne.debloquerPersos(true);
            if (!mission.battus.isEmpty()) record = "Record de la mission : " + String.join(" et ", mission.battus) + " !";
        } else if (mission == null && scenario != null) record = scenario.record();
        p.suivi.finPartie(); cranes = sansCranes() ? 0 : p.score / 10; Progres.plus("cranes", cranes); Progres.verifierSucces(); Sauvegarde.point("Fin de partie (" + p.joueur.perso.nom + ", score " + p.score + ")"); changer(Etat.FIN); Son.ambiance(""); }

    private void enregistrer() {
        if (scenario != null) scenario.garder();
        if (!p.suivi.actif || scenario != null) return;   // (partie trichée ; un scénario a ses propres records)
        boolean avait = Sauvegarde.nombre(cle("score"), 0) > 0;
        List<String> battus = new ArrayList<>();
        if (Sauvegarde.record(cle("score"), p.gagnes)) battus.add("score");
        if (modeVagues) { if (p.vagues.battu) battus.add("vague"); }   // (gardé à la fin de chaque vague : Suivi)
        else if (Sauvegarde.record(cle("temps"), (int) p.temps)) battus.add("temps");
        Sauvegarde.sauver();
        if (avait && !battus.isEmpty()) record = "Nouveau record de " + p.joueur.perso.nom + " : " + String.join(" et ", battus) + " !";
    }
    private String cle(String quoi) { return Sauvegarde.cle(p.joueur.perso, p.regles(), modeVagues, quoi); }

    private void pause() { if (etat == Etat.JEU || etat == Etat.DECOMPTE) { changer(Etat.PAUSE); Son.pause(true); } }
    private void reprendre() { if (dialogue.ouvert()) { repartir(); return; } changer(Etat.DECOMPTE); decompte = 1.5; Son.effet("ton440"); }
    private void rejouer() { if (scenario != null) scenario.arreter(); Son.ambiance(""); if (scenario != null) f.montrer(new EcranJeu(f, scenario.nouveau())); else f.jouer(modeVagues); }
    private void quitter() { if (etat != Etat.FIN) enregistrer(); if (scenario != null) scenario.arreter(); f.montrer(new MenuPrincipal(f)); }
    /** Une mission déjà gagnée garde son bilan, même si on n'écoute pas la fin. */
    private void abandonner() { if (mission != null && mission.termine()) { dialogue.fermer(); Son.pause(false); bilan(); } else quitter(); }
    /** Rien à perdre : un seul clic suffit. */
    private boolean sansRisque() { return scenario != null && !(scenario instanceof Championnat) && !(scenario instanceof CombatDeBots b && b.pari != null) && (scenario.termine() || scenario instanceof Entrainement || sansRecompense()); }
    private boolean sansRecompense() { return scenario != null && scenario.sansRecompense(); }
    private boolean sansCranes() { return scenario != null && (scenario.sansRecompense() || scenario.sansCranes()); }
    private void recommencer() { enregistrer(); rejouer(); }

    /* ---------- À deux ---------- */
    private final java.util.Set<Geste> tenues = new java.util.HashSet<>();
    /** Une touche ou un bouton de la souris ; rend true si c'est une commande de l'un des deux. */
    private boolean aDeux(int code, boolean appui) {
        Geste c = duo instanceof BoxeADeux b ? CommandeBoxe.de(b.solo(), code) : CommandeDuo.de(code);
        if (c == null) return false;
        if (appui) tenues.add(c); else tenues.remove(c);   // (gardé même pendant le décompte : deux joueurs, mais une seule répétition de clavier)
        if (etat == Etat.JEU) agir(p.joueurs.get(c.joueur()), c.action(), appui);
        return true;
    }
    /** En solo, la manette est toujours à toi. */
    private boolean contreBot() { return duo instanceof BoxeADeux b && b.solo(); }
    private boolean lecon() { return scenario instanceof LeconBoxe; }
    private void quitterLecon() { scenario.arreter(); Son.ambiance(""); f.montrer(new EcranBoxe(f)); }
    private void agir(Joueur j, Commande c, boolean appui) {
        if (scenario.commande(j, c, appui)) return;
        switch (c) {
            case HAUT -> j.haut = appui;
            case BAS -> j.bas = appui;
            case TIR -> j.tir = appui;
            case POUVOIR -> { if (appui) j.pouvoir.activer(); }
            case VIE -> { if (appui) acheterVie(); }
            default -> { }
        }
    }
    private void reprendreLesGestes() { for (Geste c : tenues) if (c.action() == Commande.BAS || c.action() == Commande.HAUT && !p.regle().toutSeule()) agir(p.joueurs.get(c.joueur()), c.action(), true); }
    /** En pleine partie, un clic est un tir : il ne presse aucun bouton. */
    @Override public boolean souris(int bouton, boolean appui) {
        if (duo == null) return seul(bouton, appui);
        if (lecon() && CommandeBoxe.de(true, bouton) == null) return false;   // (la leçon a des boutons à l'écran)
        if (!appui) { aDeux(bouton, false); return false; }
        if (etat == Etat.PAUSE) return ageFin < ATTENTE_PAUSE;
        if (etat == Etat.FIN) return ageFin < ATTENTE_DUO;
        aDeux(bouton, true);
        return true;
    }
    /** Seul, un clic tire, sauf sur un bouton de l'écran. On mitraillait encore quand un menu s'ouvre : il attend un peu. */
    private boolean seul(int bouton, boolean appui) {
        if (!appui) { touche(bouton, false); return false; }
        Commande c = Commande.de(bouton);
        if (etat == Etat.FIN) return ageFin < ATTENTE_DUO;
        if (etat == Etat.BOUTIQUE) return !boutiquePrete();
        if (dialogue.ouvert()) return dialogue.recente();
        if (c == null || etat != Etat.JEU && c != Commande.PAUSE || bouton == Reglable.CLIC_GAUCHE && f.ui.surBouton()) return false;
        touche(bouton, true);
        return true;
    }
    private static final double ATTENTE_DUO = 1.2;     // on mitraillait encore : l'écran de fin attend un peu
    private static final double ATTENTE_PAUSE = 0.6;   // l'un met en pause, l'autre cliquait encore
    /** À deux, la souris reste dans la fenêtre tant qu'on joue. */
    boolean tientLaSouris() { return duo != null && !lecon() && (etat == Etat.JEU || etat == Etat.DECOMPTE); }
    /** La manette sert-elle dans cette partie ? */
    boolean aLaManette() { return duo == null || contreBot() || Duo.manette() >= 0; }

    /* ---------- Commandes ---------- */
    @Override public void retour() {
        switch (etat) {
            case JEU, DECOMPTE -> pause();
            case PAUSE -> reprendre();
            case FIN -> { if (ageFin > 0.6) quitter(); }
            case BOUTIQUE -> { }
        }
    }
    @Override public void perdreFocus() { tenues.clear(); pause(); }
    @Override public boolean touche(int code, boolean appui) {
        if (etat == Etat.FIN && ageFin < (duo != null ? ATTENTE_DUO : 0.6)) return true;   // une touche encore enfoncée au moment de mourir
        if (duo != null && (aDeux(code, appui) && (etat == Etat.JEU || etat == Etat.DECOMPTE))) return true;
        Commande c = Commande.de(code);
        if ((c == Commande.PAUSE || duo != null && code == KeyEvent.VK_P) && appui && etat != Etat.FIN && etat != Etat.BOUTIQUE) { retour(); return true; }
        if (duo != null && etat == Etat.PAUSE && ageFin < ATTENTE_PAUSE) return code != KeyEvent.VK_ESCAPE;
        if (etat == Etat.BOUTIQUE && !boutiquePrete()) return true;
        if (etat == Etat.DECOMPTE) return code != KeyEvent.VK_ESCAPE;
        if (etat != Etat.JEU) return false;
        if (dialogue.ouvert()) { if (appui) dialogue.touche(code); return code != KeyEvent.VK_ESCAPE; }
        if (appui && scenario instanceof LeconBoxe b) switch (code) {
            case KeyEvent.VK_LEFT -> b.fleche(-1, 0);
            case KeyEvent.VK_RIGHT -> b.fleche(1, 0);
            case KeyEvent.VK_UP -> b.fleche(0, -1);
            case KeyEvent.VK_DOWN -> b.fleche(0, 1);
            default -> { }
        }
        if (c == null || duo != null) return code != KeyEvent.VK_ESCAPE;   // (Entrée ne doit pas presser le bouton pause)
        if (p.regle().commande(c, appui)) return true;
        switch (c) {
            case HAUT -> p.joueur.haut = appui;
            case BAS -> p.joueur.bas = appui;
            case TIR -> p.joueur.tir = appui;
            case POUVOIR -> { if (appui) p.pouvoir.activer(); }
            case VIE -> { if (appui) acheterVie(); }
            case AVANCER -> p.joueur.avancer = appui;
            case PAUSE -> { }
        }
        return true;
    }
    /** Une touche tenue se répète : un déplacement commencé pendant le décompte ou une discussion n'est pas perdu. */
    void repeter(int code) {
        if (etat != Etat.JEU || dialogue.ouvert() || duo != null) return;
        Commande c = Commande.de(code);
        if (c == Commande.HAUT || c == Commande.BAS || c == Commande.AVANCER) touche(code, true);
    }
    /** On ferme la fenêtre en pleine partie : ses records sont gardés, comme en l'abandonnant. */
    void fermer() { if (etat != Etat.FIN) enregistrer(); Sauvegarde.sauver(); }
    private void acheterVie() { if (!modeVagues && p.acheterVie()) Son.effet("pouvoirPret"); }

    /** La manette : ce qui est tenu… */
    void commander(double axe, boolean tir, boolean avancer) {
        if (etat != Etat.JEU || !aLaManette()) return;
        Joueur j = manetteDe();
        j.axe = axe; j.tirManette = tir; j.avancerManette = avancer;
    }
    private Joueur manetteDe() { return duo != null && !contreBot() ? p.joueurs.get(Duo.manette()) : p.joueur; }
    /** … et ce qui vient d'être pressé. */
    @Override public boolean manette(Manette.Bouton b) {
        if (etat == Etat.JEU && dialogue.ouvert() && dialogue.manette(b)) return true;
        if (etat == Etat.JEU && scenario instanceof LeconBoxe q) switch (b) {
            case GAUCHE -> { q.fleche(-1, 0); return true; }
            case DROITE -> { q.fleche(1, 0); return true; }
            case LB -> { q.fleche(0, -1); return true; }
            case RB -> { q.fleche(0, 1); return true; }
            default -> { }
        }
        switch (etat) {
            case JEU -> { if (!aLaManette() && b != Manette.Bouton.START) return true; switch (b) { case X, LB, RB -> { if (duo != null) agir(manetteDe(), Commande.POUVOIR, true); else if (!p.regle().commande(Commande.POUVOIR, true)) p.pouvoir.activer(); } case Y -> { if (duo != null) agir(manetteDe(), Commande.VIE, true); else acheterVie(); } case START -> pause(); default -> { } } }
            case DECOMPTE -> { if (b == Manette.Bouton.START) pause(); }
            case PAUSE -> { switch (b) { case START -> reprendre(); case X -> menu.presser("RECOMMENCER", sansRisque(), this::recommencer); case B -> menu.presser("ABANDONNER", sansRisque(), this::abandonner); default -> { return false; } } }
            case BOUTIQUE -> { if (!boutiquePrete()) return true; if (b == Manette.Bouton.START) vagueSuivante(); else return false; }
            case FIN -> { return ageFin < (duo != null ? ATTENTE_DUO : 0.6); }
        }
        return true;
    }
    /** Comme les dialogues : au début, rien ne s'y achète et rien ne la ferme. On tirait encore, il ne faut pas la passer sans l'avoir vue. */
    private boolean boutiquePrete() { return ageFin >= Dialogue.LECTURE; }
    private void vagueSuivante() { if (!boutiquePrete()) return; changer(Etat.JEU); p.vagues.suivante(); }
    /** La console de triche : la partie repart tout de suite, sans décompte. */
    void repartir() { f.montrer(this); changer(Etat.JEU); Son.pause(false); }

    /* ---------- Interface ---------- */
    @Override public void dessiner(Ui ui) {
        barre(ui);
        if (Triche.infos) infos(ui);
        if (etat == Etat.JEU && p.ageBandeau < 2.4) bandeau(ui);
        if (etat == Etat.JEU && scenario instanceof Entrainement) passerEntrainement(ui);
        if (etat == Etat.JEU && scenario instanceof LeconBoxe b) b.interfaceLecon(ui, this::quitterLecon);
        if (scenario != null && etat != Etat.FIN) sousTitre(ui);
        if (etat == Etat.JEU) dialogue.dessiner(ui, false);
        switch (etat) {
            case PAUSE -> menu.dessiner(ui, sansRisque(), this::reprendre, this::recommencer, this::abandonner);
            case DECOMPTE -> texte(ui.g, "" + (int) Math.ceil(decompte * 2), ui.cx(), ui.h * 0.34 + 72, police(80, true, 0), Ui.BLANC, 0, "#8a0000");
            case BOUTIQUE -> boutique(ui);
            case FIN -> fin(ui);
            case JEU -> { }
        }
    }

    private void barre(Ui ui) {
        if (etat == Etat.JEU && duo == null) {   // (à deux, la souris tire : pas de bouton à l'écran)
            ui.rond("pause", 10, 10, 34, 16, new Color(0, 0, 0, 102), new Color(255, 255, 255, 153), this::pause);
            ui.rond("options", ui.l - 44, 10, 34, 20, new Color(0, 0, 0, 102), new Color(255, 255, 255, 153), this::options);
        }
        if (p.regle().toutSeule()) return;   // (sur le ring, les jauges des boxeurs suffisent)
        double bord = duo != null ? 10 : 54, gauche = duo instanceof Duel d ? cote(ui, d, 0) : survie(ui, bord), droite = duo instanceof Duel d ? cote(ui, d, 1) : points(ui, ui.l - bord);
        avancement(ui, gauche + 6, droite - 6);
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
    /** Où descendre une annonce pour qu'elle ne cache ni la barre du haut, ni la vie du boss. */
    double sousLaBarre() { return etat != Etat.JEU ? 0 : p.boss != null ? 70 : 34; }

    private static final double HAUT = 15, EPAIS = 24, TAILLE = 14;
    private static final String VERT = "#7dff6a", ALERTE = "#ff4a3a";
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
        return new String[] { numero, numero.isEmpty() ? Ui.BLANC : couleur, pret ? "★ PRÊT" : "★ " + 100 * q.charge / q.requis() + " %", pret ? Ui.OR : Ui.BLANC, " (" + touche + ")", Ui.BLANC };
    }
    private static double largeJauge(Ui ui, String[] jauge) { return Math.max(112, large(ui, 13, jauge) + 16); }
    /** La jauge du pouvoir. */
    private double pouvoir(Ui ui, double x, Pouvoir q, String numero, String couleur, String touche) {
        boolean pret = q.pret();
        String[] pouvoir = jauge(q, numero, couleur, touche);
        double texte = large(ui, 13, pouvoir), l = largeJauge(ui, pouvoir);
        plaque(ui, x, l, pret ? Ui.OR : null);
        rect(ui.g, x + 3, HAUT + 3, (l - 6) * Math.min(1, (double) q.charge / q.requis()), EPAIS - 6, pret ? "#7a5a10" : "#5a4a78");
        ecrire(ui, x + (l - texte) / 2, 13, pouvoir);
        return x + l;
    }

    /** La touche de l'un des deux, ou son bouton de manette. */
    private static String touche(int i, Commande c, String bouton) { return Manette.branchee() && Duo.manette() == i ? bouton : CommandeDuo.de(i, c).libelle(); }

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
            if (!reserve.isEmpty()) v.addAll(List.of(" ", Ui.BLANC));
            for (String icone : reserve) v.addAll(List.of(icone, ""));
            m = v.toArray(String[]::new);
        } else if (scenario != null && !scenario.hud().isEmpty()) {
            alerte = p.regle().alerte() && p.horloge % 0.6 < 0.3;
            String couleur = alerte ? ALERTE : Ui.OR;
            m = new String[] { scenario.hud(), couleur, " · " + temps, Ui.BLANC };
            if (large(ui, TAILLE, m) + 16 > fin - debut) m = new String[] { scenario.hud(), couleur };   // l'objectif d'abord
        }
        if (duo instanceof Duel d) alerte = d.chrono() <= 10 && p.horloge % 0.6 < 0.3;
        double place = fin - debut - 16, l = large(ui, TAILLE, m), taille = l > place ? Math.floor(TAILLE * place / l * 4) / 4 : TAILLE;   // (trop de choses à dire : on écrit plus petit)
        l = large(ui, taille, m) + 16;
        double x = Monde.borner(ui.cx() - l / 2, debut, Math.max(debut, fin - l));
        plaque(ui, x, l, alerte ? ALERTE : null);
        ecrire(ui, x + 8, taille, m);
    }
    private void passerEntrainement(Ui ui) {
        ui.g.setColor(new Color(0, 0, 0, 153));
        rect(ui.g, ui.l - 212.3, 66, 192.3, 28.7);
        ui.bouton("Passer l'entraînement ⏭", ui.l - 212.3, 66, 192.3, 28.7, 12, Ui.Style.CONTOUR, this::quitter);
    }
    private void options() { tenues.clear(); pause(); f.montrer(new Options(f, this)); }

    /** Les infos de la console, dans le coin. */
    private void infos(Ui ui) {
        String[] l = { Math.round(images) + " images/s", (modeVagues ? "vague " + p.vagues.numero : mission != null ? mission.id() : scenario != null ? scenario.getClass().getSimpleName() : "classique") + " (" + p.regles() + ")", p.monstres.size() + " monstres",
            String.format("%.1f s", p.temps), "perso : y " + Math.round(p.joueur.y), "vitesse " + Triche.fois() };
        Font police = new Font("Consolas", Font.PLAIN, 10);
        double large = 0;
        for (String t : l) large = Math.max(large, largeur(ui.g, t, police));
        ui.g.setColor(new Color(0, 0, 0, 153));
        rect(ui.g, 8, ui.h - 98, large + 16, 90);
        for (int i = 0; i < l.length; i++) texte(ui.g, l[i], 16, ui.h - 84 + i * 14, police, "#7dff9a", -1, null);
    }

    private void bandeau(Ui ui) {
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
    private void sousTitre(Ui ui) {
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

    private void boutique(Ui ui) {
        Vagues v = p.vagues;
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(640, 532, "VAGUE " + v.numero + " TERMINÉE", 32.5), x = ui.cx() - 300;
        ui.texte("Achète une amélioration, si tu en as les moyens", ui.cx(), y + 69, 16, true, Ui.OR);
        double l = (600 - 10 * (v.propositions.size() - 1)) / (double) v.propositions.size();
        for (int i = 0; i < v.propositions.size(); i++) amelioration(ui, v, v.propositions.get(i), x + i * (l + 10), y + 82, l);
        ui.texte("Objets : ils servent une fois", ui.cx(), y + 260, 16, true, Ui.OR);
        for (int i = 0; i < v.objets.size(); i++) objet(ui, v, v.objets.get(i), x + i % 2 * 303, y + (i < 2 ? 273 : 323), i < 2 ? 44 : 69);

        boolean vie = p.viePossible();
        if (ui.zone(x, y + 402, 600, 35, vie && boutiquePrete(), () -> { if (p.acheterVie()) Son.effet("pouvoirPret"); })) rect(ui.g, x, y + 402, 600, 35, "#33290f");
        alpha(ui.g, vie ? 1 : 0.45);
        ui.cadre(x, y + 402, 600, 35, 2, Ui.BLANC);
        ui.emoji("vie", x + 21, y + 419, 12.8);
        ui.gauche("Acheter une vie (" + p.vies + ")", x + 37, y + 424, 12.8, false, Ui.BLANC);
        ui.texte("Points : " + p.score, x + 355, y + 424, 12.8, false, Ui.OR);
        ui.droite(p.prixVie + " pts", x + 588, y + 424, 12.8, true, Ui.OR);
        alpha(ui.g, 1);
        ui.texte(v.suite(), ui.cx(), y + 459, 13.6, true, "#8fc0ff");
        ui.parDefaut();
        boolean survol = ui.zone(x, y + 473, 600, 42, boutiquePrete(), this::vagueSuivante) && boutiquePrete();
        alpha(ui.g, boutiquePrete() ? 1 : 0.4);
        rect(ui.g, x, y + 473, 600, 42, survol ? "#ff5a5a" : Ui.ROUGE);
        ui.texte("VAGUE SUIVANTE ▶", ui.cx(), y + 499.5, 19.2, true, Ui.BLANC);
        alpha(ui.g, 1);
    }

    private void amelioration(Ui ui, Vagues v, Vagues.Amelioration a, double x, double y, double l) {
        boolean prise = a == v.choisie, possible = v.abordable(a), survol = ui.zone(x, y, l, 154, possible && boutiquePrete(), () -> v.choisir(a)) && possible && boutiquePrete();
        double m = x + l / 2;
        alpha(ui.g, prise || possible ? 1 : v.choisie != null ? 0.3 : 0.45);
        if (prise || survol) rect(ui.g, x, y, l, 154, "#33290f");
        ui.cadre(x, y, l, 154, 2, prise || survol ? Ui.OR : "#6a5a2c");
        ui.emoji(a.icone, m, y + 28, 27);
        ui.texte(a.nom, m, y + 63, 15.2, true, Ui.BLANC);
        texte(ui.g, "●".repeat(a.niveau) + "○".repeat(Math.max(0, a.max - a.niveau)), m, y + 82, police(12, false, 2), Ui.OR, 0, null);
        double suite = paragraphe(ui.g, a.description, m, y + 101, l - 24, 15.5, police(11.5, false, 0), Ui.GRIS, 0);
        ui.texte(prise ? "Acheté" : a.prix() == 0 ? "Gratuit" : a.prix() + " pts", m, suite + 5, 12.8, true, !prise && v.choisie == null && !possible ? "#ff6b6b" : Ui.OR);
        alpha(ui.g, 1);
    }

    private void objet(Ui ui, Vagues v, Vagues.Objet o, double x, double y, double h) {
        boolean pret = v.enService(o), possible = v.possible(o);
        if (ui.zone(x, y, 297, h, possible && boutiquePrete(), () -> v.acheter(o)) && possible && boutiquePrete()) rect(ui.g, x, y, 297, h, "#33290f");
        alpha(ui.g, pret || possible ? 1 : 0.45);
        ui.cadre(x, y, 297, h, 2, pret ? "#6fbf4a" : Ui.BLANC);
        ui.emoji(o.icone, x + 25, y + h / 2, 20.8);
        ui.gauche(o.nom, x + 46, y + 18, 12, true, Ui.BLANC);
        ui.droite(pret ? "En réserve" : o.prix() + " pts", x + 287, y + 18, 12, true, pret ? "#6fbf4a" : Ui.OR);
        paragraphe(ui.g, o.description, x + 46, y + 33, 242, 13.5, police(10.4, false, 0), "#aaaaaa", -1);
        alpha(ui.g, 1);
    }

    private void fin(Ui ui) {
        if (duo instanceof Duel d) { finDuel(ui, d); return; }
        if (duo instanceof BoxeADeux b) { finBoxe(ui, b); return; }
        Graphics2D g = ui.g;
        ui.voile(50, 0, 0, 0.9);
        boolean gagne = mission != null ? mission.victoire : scenario != null && scenario.victoire(), secrete = mission != null && mission.finSecrete;
        Donnees suivante = gagne && mission != null ? Campagne.suivante(mission.d) : null;
        double y = ui.carte(740, suivante != null ? 364 : 312, mission != null ? mission.titreFin() : scenario != null ? scenario.titreFin() : "VOUS ÊTES MORT", 34, 20.8, secrete ? "#b04aff" : gagne ? "#3ac060" : "#555555", secrete ? "#d08aff" : gagne ? "#7dff9a" : Ui.BLANC, Ui.BLANC);
        double x = ui.cx() - 348, m = x + 170;
        if (scenario instanceof Relais r) chacun(ui, r, m, y);
        else if (duo != null) {
            ui.texte(duo.texteFin(), m, y + 67, 12, false, Ui.GRIS);
            for (int i = 0; i < 2; i++) {
                double tx = m + (i - 1) * 110 + 14;
                ui.gauche("" + (i + 1), tx, y + 93, 14.4, true, Duo.COULEURS[i]);
                image(g, duo.tete(i), tx + 14, y + 75, 26, 26);
                ui.gauche("×" + p.joueurs.get(i).victimes, tx + 45, y + 93, 14.4, true, Ui.BLANC);
            }
        }
        else if (scenario != null) {
            int n = lignes(g, scenario.texteFin(), 340, police(13.6, false, 0));
            paragraphe(g, scenario.texteFin(), m, y + (n > 3 ? 60 : n > 2 ? 64 : 71), 340, n > 3 ? 14 : 17, police(n > 3 ? 12 : 13.6, false, 0), Ui.BLANC, 0);
        } else {
            ui.texte("Les zombies ont envahi la zone.", m, y + 70, 15.2, false, Ui.BLANC);
            ui.texte("Votre mission s'arrête ici, soldat.", m, y + 90.5, 15.2, false, Ui.BLANC);
        }
        double h = 85 + (modeVagues ? 24 : 0) + (record.isEmpty() ? 0 : 38), ligne = y + 159.5;
        arrondi(g, x, y + 108, 340, h, 8, "#666666");
        arrondi(g, x + 1, y + 109, 338, h - 2, 7, "#333333");
        if (scenario instanceof BossALaChaine b) ui.morceaux(m, y + 134.5, 19.2, true, "TEMPS : ", Ui.ROUGE, BossALaChaine.duree((int) Math.round(b.chrono() * 10)), Ui.BLANC);
        else if (scenario instanceof Relais || duo != null) ui.morceaux(m, y + 134.5, 19.2, true, "TEMPS : ", Ui.ROUGE, Campagne.duree((int) p.temps), Ui.BLANC);
        else ui.morceaux(m, y + 134.5, 19.2, true, "TEMPS : ", Ui.ROUGE, "" + (int) p.temps, Ui.BLANC, " secondes", Ui.ROUGE);
        ui.morceaux(m, ligne, 16, false, "SCORE : ", "#aaaaaa", "" + p.score, Ui.BLANC);
        if (!sansCranes()) ui.texte("CRÂNES GAGNÉS : +" + cranes + " 💀", m, ligne += 21, 14.4, true, "#ffb04a");
        if (modeVagues) {
            ui.emoji("vague", m - 100, (ligne += 24) - 4.5, 14.4);
            ui.texte("Vague atteinte : " + p.vagues.numero, m + 10, ligne, 14.4, true, "#8fc0ff");
        }
        if (!record.isEmpty()) {
            ui.emoji("medaille", x + 18, ligne + (duo != null ? 16 : 24), 13.6);
            paragraphe(g, record, m + 12, ligne + 21, 290, 16, police(13.6, true, 0), Ui.OR, 0);
        }

        x += 358;
        int total = p.victimes.values().stream().mapToInt(Integer::intValue).sum();
        ui.gauche(total == 0 ? "Aucune victime… les zombies te remercient." : "Victimes : " + total, x, y + 68, 12.8, false, "#cccccc");
        List<Map.Entry<Espece, Integer>> especes = new ArrayList<>(p.victimes.entrySet());
        especes.sort((a, b) -> b.getValue() - a.getValue());
        double vx = x, vy = y + 77;
        for (var e : especes) {
            String n = "×" + e.getValue();
            boolean boss = e.getKey().estBoss();
            double l = 41 + largeur(g, n, police(12, false, 0));
            if (vx + l > x + 338) { vx = x; vy += 40; }
            arrondi(g, vx, vy, l, 34, 4, boss ? Ui.ROUGE : "#444444");
            arrondi(g, vx + 1, vy + 1, l - 2, 32, 3, boss ? "#3a1414" : "#2a2a2a");
            image(g, e.getKey().marche[0], vx + 3, vy + 3, 28, 28);
            ui.gauche(n, vx + 34, vy + 21, 12, false, Ui.BLANC);
            vx += l + 6;
        }
        vy += especes.isEmpty() ? 8 : 52;
        if (!p.suivi.defis.isEmpty()) vy = paragraphe(g, "🎯 Défis réussis (" + p.suivi.defis.size() + ") : " + String.join(", ", p.suivi.defis), x, vy, 338, 14, police(11.5, false, 0), "#8fc0ff", -1) + 3;
        if (!p.suivi.succes.isEmpty()) paragraphe(g, "🏆 Succès débloqués (" + p.suivi.succes.size() + ") : " + String.join(", ", p.suivi.succes), x, vy, 338, 14, police(11.5, false, 0), "#ffe38a", -1);
        x -= 358;
        ui.parDefaut();
        if (mission != null) { boutonsMission(ui, suivante, x, y + 253); return; }
        ui.bouton("RÉESSAYER", "Entrée", x, y + 253, 340, 46, 17.6, Ui.Style.PLEIN, this::rejouer);
        ui.bouton("RETOUR MENU", "Échap", x + 352, y + 253, 344, 46, 19.2, Ui.Style.CONTOUR, this::quitter);
    }
    /** Le vainqueur, l'écart, et ce que chacun a tué. */
    private void finDuel(Ui ui, Duel d) {
        ui.voile(0, 0, 0, 0.85);
        int v = d.vainqueur();
        String c = v < 0 ? Ui.BLANC : Duo.COULEURS[v];
        double y = ui.carte(740, 372, d.titreFin(), 34, 24, v < 0 ? "#555555" : c, c, Ui.BLANC), x = ui.cx() - 348;
        int e = d.ecart();
        ui.texte(v < 0 ? "Autant de points l'un que l'autre." : e == 1 ? "1 point d'écart" : e + " points d'écart", ui.cx(), y + 68, 14.4, true, Ui.BLANC);
        for (int i = 0; i < 2; i++) joueurDuel(ui, d, i, x + i * 352, y + 80);
        ui.morceaux(ui.cx(), y + 299, 16, true, "MANCHES GAGNÉES : ", "#aaaaaa", "" + d.manches(0), Duo.COULEURS[0], " - ", Ui.BLANC, "" + d.manches(1), Duo.COULEURS[1]);
        ui.parDefaut();
        ui.bouton("REVANCHE", "Entrée", x, y + 312, 224, 46, 17.6, Ui.Style.PLEIN, this::rejouer);
        boolean pareils = d.equipe().get(0) == d.equipe().get(1);
        if (!pareils) ui.bouton("ÉCHANGER LES PERSOS", x + 236, y + 312, 224, 46, 14.4, Ui.Style.CONTOUR, () -> { Son.ambiance(""); f.montrer(new EcranJeu(f, d.echange())); });
        ui.bouton("RETOUR MENU", "Échap", pareils ? x + 236 : x + 472, y + 312, pareils ? 460 : 224, 46, 16, Ui.Style.CONTOUR, this::quitter);
    }
    private void finBoxe(Ui ui, BoxeADeux b) {
        ui.voile(0, 0, 0, 0.8);
        int v = Math.max(0, b.vainqueur());
        double plus = b instanceof Championnat c && c.champion() && c.propre() ? 62 : 0;   // la place de la ceinture
        double y = ui.carte(740, 292 + plus, b.titreFin(), 34, 24, Duo.COULEURS[v], Duo.COULEURS[v], Ui.BLANC), x = ui.cx() - 348;
        ui.texte(b.manches[0] + " - " + b.manches[1], ui.cx(), y + 74, 22, true, Ui.BLANC);
        for (int i = 0; i < 2; i++) {
            double cx = x + i * 352;
            arrondi(ui.g, cx, y + 86, 344, 106, 6, v == i ? Duo.COULEURS[i] : "#555555");
            arrondi(ui.g, cx + 2, y + 88, 340, 102, 4, "#2a2a2a");
            image(ui.g, b.tete(i), cx + 14, y + 104, 64, 64);
            ui.gauche(b.nom(i), cx + 96, y + 109, 12.8, true, Duo.COULEURS[i]);
            ui.gauche("Coups portés : " + b.coups(i), cx + 96, y + 132, 12.8, false, Ui.BLANC);
            ui.gauche("Esquives : " + b.esquives(i), cx + 96, y + 152, 12.8, false, Ui.BLANC);
            ui.gauche("Contres : " + b.contres(i), cx + 96, y + 172, 12.8, false, Ui.BLANC);
        }
        if (b instanceof Championnat c) {
            ui.texte(c.bilan(), ui.cx(), y + 216 + plus, 15, true, c.champion() ? Ui.OR : "#aaaaaa");
            if (c.champion() && c.propre()) Championnat.dessiner(ui.g, c.hardcore, ui.cx(), y + 228, 140);
        } else if (b instanceof CombatDeBots c && c.pari != null) ui.texte(c.bilan(), ui.cx(), y + 216, 16, true, c.gagne() ? Ui.OR : "#aaaaaa");
        else ui.morceaux(ui.cx(), y + 216, 16, true, "COMBATS GAGNÉS : ", "#aaaaaa", "" + b.victoires(0), Duo.COULEURS[0], " - ", Ui.BLANC, "" + b.victoires(1), Duo.COULEURS[1]);
        ui.parDefaut();
        boolean paris = b instanceof CombatDeBots;                  // la suite se décide dans l'arène
        ui.bouton(b instanceof Championnat c ? c.suite() : paris ? "NOUVEAU COMBAT" : "REVANCHE", "Entrée", x, y + 230 + plus, 342, 46, 17.6, Ui.Style.PLEIN, paris ? () -> { Son.ambiance("menu"); f.montrer(new EcranBots(f)); } : this::rejouer);
        ui.bouton("RETOUR MENU", "Échap", x + 354, y + 230 + plus, 342, 46, 17.6, Ui.Style.CONTOUR, this::quitter);
    }
    private void joueurDuel(Ui ui, Duel d, int i, double x, double y) {
        Joueur j = p.joueurs.get(i);
        arrondi(ui.g, x, y, 344, 200, 6, d.vainqueur() == i ? Duo.COULEURS[i] : "#555555");
        arrondi(ui.g, x + 2, y + 2, 340, 196, 4, "#2a2a2a");
        image(ui.g, d.tete(i), x + 12, y + 9, 40, 40);
        ui.gauche("JOUEUR " + (i + 1), x + 62, y + 24, 12.8, true, Duo.COULEURS[i]);
        ui.gauche(j.victimes < 2 ? j.victimes + " zombie abattu" : j.victimes + " zombies abattus", x + 62, y + 43, 12, false, "#cccccc");
        ui.droite(d.points(i) + " pts", x + 332, y + 38, 22, true, d.points(i) < 0 ? ALERTE : Ui.BLANC);
        List<Map.Entry<Espece, Integer>> l = new ArrayList<>(j.tues.entrySet());
        l.sort((a, b) -> b.getValue() - a.getValue());
        int n = l.size() > 20 ? 6 : 5;           // par ligne : tout doit tenir sur quatre
        for (int k = 0; k < l.size(); k++) {
            double cx = x + 12 + k % n * (n == 6 ? 54.5 : 65), cy = y + 59 + k / n * 33;
            image(ui.g, l.get(k).getKey().marche[0], cx, cy, 28, 28);
            ui.gauche("×" + l.get(k).getValue(), cx + 28, cy + 19, n == 6 ? 10 : 11.5, l.get(k).getKey().estBoss(), Ui.BLANC);
        }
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
        if (suivante == null) {
            ui.bouton(mission.victoire ? "REJOUER" : "RÉESSAYER", "Entrée", x, y, 224, 46, 17.6, Ui.Style.PLEIN, this::rejouer);
            ui.colore("RETOUR CAMPAGNE", x + 236, y, 224, 46, 15.2, "#2a2a2a", "#e8c24a", "#e8c24a", campagne);
            ui.bouton("RETOUR MENU", "Échap", x + 472, y, 224, 46, 16, Ui.Style.CONTOUR, this::quitter);
            return;
        }
        ui.colore("MISSION SUIVANTE", x, y, 342, 46, 17.6, "#2e9a4a", "#2e9a4a", Ui.BLANC, () -> Campagne.lancer(f, suivante.texte("id"), null));
        ui.colore("REJOUER", x + 354, y, 342, 46, 17.6, "#2a2a2a", Ui.ROUGE, Ui.BLANC, this::rejouer);
        ui.colore("RETOUR CAMPAGNE", x, y + 54, 342, 42, 16, "#2a2a2a", "#e8c24a", "#e8c24a", campagne);
        ui.bouton("RETOUR MENU", "Échap", x + 354, y + 54, 342, 42, 17.6, Ui.Style.CONTOUR, this::quitter);
    }
    Partie partie() { return p; }
    /** Pour les décalages de l'écran qui tremble (fenêtre). */
    double tremblementX() { return etat == Etat.JEU ? p.decalageX() : 0; }
    double tremblementY() { return etat == Etat.JEU ? p.decalageY() : 0; }
}
