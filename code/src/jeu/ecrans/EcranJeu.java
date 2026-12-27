package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import jeu.Fenetre;
import jeu.base.Donnees;
import jeu.base.Langue;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.boxe.BoxeADeux;
import jeu.boxe.Championnat;
import jeu.boxe.CombatDeBots;
import jeu.boxe.CombatSergent;
import jeu.boxe.LeconBoxe;
import jeu.campagne.Campagne;
import jeu.campagne.Mission;
import jeu.commandes.Commande;
import jeu.commandes.CommandeBoxe;
import jeu.commandes.CommandeDuo;
import jeu.commandes.Geste;
import jeu.commandes.Manette;
import jeu.commandes.Reglable;
import jeu.modes.BossALaChaine;
import jeu.modes.Duel;
import jeu.modes.Duo;
import jeu.modes.Entrainement;
import jeu.modes.Relais;
import jeu.monstres.Espece;
import jeu.partie.Attente;
import jeu.partie.Contrat;
import jeu.partie.Dialogue;
import jeu.partie.Partie;
import jeu.partie.Scenario;
import jeu.partie.Triche;
import jeu.partie.Vagues;
import jeu.partie.Vertige;
import jeu.persos.Joueur;
import jeu.persos.Pouvoir;
import jeu.progression.Fiche;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** La partie à l'écran : la barre du haut, la pause, la boutique des Vagues et l'écran de fin. */
public final class EcranJeu implements Ecran {
    private enum Etat { JEU, PAUSE, PHOTO, DECOMPTE, BOUTIQUE, FIN }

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
    private int recordAvant;       // celui à battre, avant cette partie : des points, ou des secondes au relais
    private boolean reprise;       // mise de côté à la boutique, puis reprise

    public EcranJeu(Fenetre f, boolean modeVagues) { this(f, new Partie(f.perso, f.hardcore, modeVagues, Vertige.sousCafe())); }
    public EcranJeu(Fenetre f, Scenario s) { this(f, s.partie()); }
    private EcranJeu(Fenetre f, Partie p) {
        this.f = f;
        this.p = p;
        modeVagues = p.vagues != null;
        scenario = p.scenario;
        mission = scenario instanceof Mission m ? m : null;
        duo = scenario instanceof Duo d ? d : null;
        p.dialogue = dialogue;
        Son.ambiance(scenario != null ? scenario.musique() : p.hardcore ? "hardcore" : "normal");
        recordAvant = scenario instanceof Relais r ? Relais.record(r.equipe().size(), p.regles()) : scenario == null ? Sauvegarde.nombre(cle("score"), 0) : 0;
        if (scenario == null) return;
        scenario.dialogue = dialogue;
        scenario.fin = scenario instanceof Entrainement ? this::quitter : this::bilan;
        if (mission != null) mission.fenetre = f;
        scenario.demarrer();
    }

    /** La partie de Vagues mise de côté, à la boutique où on l'avait laissée. */
    static Ecran reprendre(Fenetre f) {
        Attente.Reprise r = Attente.reprendre();
        if (r == null) { Progres.annoncer("Partie illisible"); return new ChoixMode(f); }
        EcranJeu j = new EcranJeu(f, r.partie());
        j.recordAvant = r.recordAvant();
        j.record = r.record();
        j.reprise = true;
        j.etat = Etat.BOUTIQUE;
        return j;
    }
    private void plusTard() {
        if (!Attente.garder(p, recordAvant, record)) { Progres.annoncerVite("Sauvegarde impossible"); return; }
        f.montrer(new MenuPrincipal(f));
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
        p.arreter();
        if (scenario instanceof Championnat c && c.defi()) { Progres.verifierSucces(); Sauvegarde.sauver(); f.montrer(new EcranJeu(f, new CombatSergent(c.coins.get(0), true))); return; }
        enregistrer();
        if (mission != null && mission.victoire && !regarde()) {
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
    private void rejouer() { p.arreter(); Son.ambiance(""); if (scenario != null) f.montrer(new EcranJeu(f, scenario.nouveau())); else if (reprise) f.montrer(new EcranJeu(f, new Partie(p.joueur.perso, p.hardcore, true, p.cafe))); else f.jouer(modeVagues); }
    private void quitter() { if (etat != Etat.FIN) enregistrer(); p.arreter(); f.montrer(new MenuPrincipal(f)); }
    /** Une mission déjà gagnée garde son bilan, même si on n'écoute pas la fin. */
    private void abandonner() { if (mission != null && mission.termine()) { dialogue.fermer(); Son.pause(false); bilan(); } else quitter(); }
    /** Rien à perdre : un seul clic suffit. */
    private boolean sansRisque() { return scenario != null && !(scenario instanceof Championnat) && !(scenario instanceof CombatDeBots b && b.pari != null) && (scenario.termine() || scenario instanceof Entrainement || sansRecompense()); }
    private boolean sansRecompense() { return scenario != null && scenario.sansRecompense(); }
    private boolean sansCranes() { return scenario != null && (scenario.sansRecompense() || scenario.sansCranes()); }
    private void recommencer() { enregistrer(); rejouer(); }

    /** En Bébé, on regarde le Sergent jouer. */
    private boolean regarde() { return mission != null && mission.bebe; }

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
        if (etat == Etat.PHOTO) return true;
        if (etat == Etat.PAUSE) return ageFin < ATTENTE_PAUSE;
        if (etat == Etat.FIN) return ageFin < ATTENTE_DUO;
        aDeux(bouton, true);
        return true;
    }
    /** Seul, un clic tire, sauf sur un bouton de l'écran. On mitraillait encore quand un menu s'ouvre : il attend un peu. */
    private boolean seul(int bouton, boolean appui) {
        if (!appui) { touche(bouton, false); return false; }
        Commande c = Commande.de(bouton);
        if (etat == Etat.PHOTO) return true;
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
    public boolean tientLaSouris() { return duo != null && !lecon() && (etat == Etat.JEU || etat == Etat.DECOMPTE); }
    /** La manette sert-elle dans cette partie ? */
    public boolean aLaManette() { return !deuxJoueurs() || Manette.auteur() >= 0; }
    /** Deux vraies personnes jouent, chacune la sienne. */
    public boolean deuxJoueurs() { return duo != null && !contreBot(); }

    /* ---------- Commandes ---------- */
    @Override public void retour() {
        switch (etat) {
            case JEU, DECOMPTE -> pause();
            case PAUSE -> reprendre();
            case PHOTO -> changer(Etat.PAUSE);
            case FIN -> { if (ageFin > 0.6) quitter(); }
            case BOUTIQUE -> { }
        }
    }
    @Override public boolean calme() { return etat == Etat.PAUSE || etat == Etat.PHOTO; }
    @Override public void perdreFocus() { tenues.clear(); pause(); }
    @Override public boolean touche(int code, boolean appui) {
        if (etat == Etat.FIN && ageFin < (duo != null ? ATTENTE_DUO : 0.6)) return true;   // une touche encore enfoncée au moment de mourir
        if (etat == Etat.PHOTO) {
            if (!appui && duo != null) aDeux(code, false);
            if (appui && (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_ENTER)) f.photographier();
            return code != KeyEvent.VK_ESCAPE;
        }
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
        if (regarde()) { if (appui) mission.agacer(); return true; }
        if (p.regle().commande(c, appui)) return true;
        switch (c) {
            case HAUT -> p.joueur.haut = appui;
            case BAS -> p.joueur.bas = appui;
            case TIR -> p.joueur.tir = appui;
            case POUVOIR -> { if (appui) p.pouvoir.activer(); }
            case VIE -> { if (appui) acheterVie(); }
            case AVANCER -> p.joueur.avancer = appui;
            case GAUCHE -> p.joueur.reculer = appui;
            case PAUSE -> { }
        }
        return true;
    }
    /** Une touche tenue se répète : un déplacement commencé pendant le décompte ou une discussion n'est pas perdu. */
    public void repeter(int code) {
        if (etat != Etat.JEU || dialogue.ouvert() || duo != null) return;
        Commande c = Commande.de(code);
        if (c == Commande.HAUT || c == Commande.BAS || c == Commande.AVANCER || c == Commande.GAUCHE) touche(code, true);
    }
    /** On ferme la fenêtre en pleine partie : ses records sont gardés, comme en l'abandonnant. */
    public void fermer() { if (etat != Etat.FIN) enregistrer(); Sauvegarde.sauver(); }
    private void acheterVie() { if (!modeVagues && p.acheterVie()) Son.effet("pouvoirPret"); }

    /** La manette : ce qui est tenu… */
    public void commander(double axe, boolean tir, boolean avancer, boolean reculer) {
        if (etat != Etat.JEU || !aLaManette()) return;
        if (regarde()) { if (axe != 0 || tir || avancer) mission.agacer(); return; }
        Joueur j = manetteDe();
        j.axe = axe; j.tirManette = tir; j.avancerManette = avancer; j.reculerManette = reculer;
    }
    private Joueur manetteDe() { return deuxJoueurs() ? p.joueurs.get(Manette.auteur()) : p.joueur; }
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
            case JEU -> { if (regarde() && b != Manette.Bouton.START) { mission.agacer(); return true; } if (!aLaManette() && b != Manette.Bouton.START) return true; switch (b) { case X, LB, RB -> { if (duo != null) agir(manetteDe(), Commande.POUVOIR, true); else if (!p.regle().commande(Commande.POUVOIR, true)) p.pouvoir.activer(); } case Y -> { if (duo != null) agir(manetteDe(), Commande.VIE, true); else acheterVie(); } case START -> pause(); default -> { } } }
            case PHOTO -> { if (b == Manette.Bouton.A) f.photographier(); else if (b == Manette.Bouton.B || b == Manette.Bouton.START) changer(Etat.PAUSE); }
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
    public void repartir() { f.montrer(this); changer(Etat.JEU); Son.pause(false); }

    /* ---------- Interface ---------- */
    @Override public void dessiner(Ui ui) {
        if (etat == Etat.PHOTO) { photo(ui); return; }
        barre(ui);
        if (Triche.infos) infos(ui);
        if (etat == Etat.JEU && p.ageBandeau < 2.4) bandeau(ui);
        if (etat == Etat.JEU && scenario instanceof Entrainement) passerEntrainement(ui);
        if (etat == Etat.JEU && scenario instanceof LeconBoxe b) b.interfaceLecon(ui, this::quitterLecon);
        if (scenario != null && etat != Etat.FIN) sousTitre(ui);
        if (etat == Etat.JEU) dialogue.dessiner(ui, false);
        switch (etat) {
            case PAUSE -> menu.dessiner(ui, sansRisque(), this::reprendre, this::recommencer, this::abandonner, () -> changer(Etat.PHOTO));
            case DECOMPTE -> texte(ui.g, "" + (int) Math.ceil(decompte * 2), ui.cx(), ui.h * 0.34 + 72, police(80, true, 0), Ui.BLANC, 0, "#8a0000");
            case BOUTIQUE -> boutique(ui);
            case FIN -> fin(ui);
            case JEU, PHOTO -> { }
        }
    }
    /** Rien que les touches, en bas ; la photo ne les montre pas. */
    private static void photo(Ui ui) {
        String t = Manette.branchee() ? "A : photo · B : retour" : "Espace : photo · Échap : retour";
        double l = largeur(ui.g, t, police(12.5, true, 0)) + 24;
        ui.g.setColor(new Color(0, 0, 0, 165));
        rect(ui.g, ui.cx() - l / 2, ui.h - 36, l, 26);
        ui.texte(t, ui.cx(), ui.h - 18.5, 12.5, true, Ui.BLANC);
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
    public double sousLaBarre() { return etat != Etat.JEU ? 0 : p.boss != null ? 70 : 34; }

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
            Contrat c = p.vagues.contrat;
            if (c != null) {
                v.addAll(List.of(" · ", Ui.BLANC, c.icone, "", " " + c.nom, p.vagues.rate ? "#888888" : CONTRAT));
                if (p.vagues.amende > 0) v.addAll(List.of(" −" + p.vagues.amende, "#ff6b6b"));
            }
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
        double y = ui.bilan("VAGUE " + v.numero + " TERMINÉE", Ui.OR), x = ui.cx() - Ui.LARGE / 2;
        ui.gauche("Points : " + p.score, x + 14, v.verse != 0 ? y - 32 : y - 24, 14, true, Ui.OR);
        if (v.verse != 0) ui.gauche(v.verse > 0 ? "Contrat réussi : +" + v.verse : "Contrat raté", x + 14, y - 15, 12, true, v.verse > 0 ? "#6fbf4a" : "#ff6b6b");
        if (!Attente.existe()) ui.bouton("PLUS TARD", x + Ui.LARGE - 124, y - 44, 114, 28, 13, Ui.Style.CONTOUR, () -> { if (boutiquePrete()) plusTard(); });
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
        boolean vie = p.viePossible(), pret = boutiquePrete();
        alpha(ui.g, vie ? 1 : 0.5);
        ui.tuile(x, y + 304, demi, 44, false, vie && pret ? () -> { if (p.acheterVie()) Son.effet("pouvoirPret"); } : null);
        alpha(ui.g, vie ? 1 : 0.5);
        ui.emoji("vie", x + 24, y + 326, 17);
        ui.gauche("Acheter une vie (" + p.vies + ")", x + 44, y + 331, 14.4, true, Ui.BLANC);
        ui.droite(p.prixVie + " pts", x + demi - 14, y + 331, 14.4, true, Ui.OR);
        alpha(ui.g, 1);
        ui.ajuste(v.suite(), ui.cx(), y + 296, 12, true, Ui.LARGE, "#8fc0ff", 0);
        ui.parDefaut();
        boolean survol = ui.zone(x + demi + 8, y + 304, demi, 44, pret, this::vagueSuivante) && pret;
        alpha(ui.g, pret ? 1 : 0.4);
        rect(ui.g, x + demi + 8, y + 304, demi, 44, survol ? "#ff5a5a" : Ui.ROUGE);
        ui.texte("VAGUE SUIVANTE ▶", x + demi * 1.5 + 8, y + 332, 18, true, Ui.BLANC);
        alpha(ui.g, 1);
    }

    private static final String CONTRAT = "#ff9a4a";
    /** Un pari pour la prochaine vague : un clic le prend, un autre y renonce. */
    private void contrat(Ui ui, Vagues v, double x, double y, double l) {
        Contrat c = v.propose;
        double m = x + l / 2;
        ui.texte("Contrat pour la prochaine vague", m, y - 9, 14, true, CONTRAT);
        ui.tuile(x, y, l, 154, false, boutiquePrete() ? () -> { v.changerAvis(); f.ui.revenir(); } : null);
        ui.cadre(x, y, l, 154, v.accepte ? 2 : 1, v.accepte ? "#6fbf4a" : CONTRAT);
        ui.emoji(c.icone, m, y + 26, 28);
        ui.ajuste(c.nom, m, y + 60, 15.2, true, l - 14, Ui.BLANC, 0);
        ui.ajuste(c.gain(), m, y + 79, 13.5, true, l - 14, Ui.OR, 0);
        paragraphe(ui.g, c.contrainte, m, y + 97, l - 20, 14, police(11.5, false, 0), Ui.GRIS, 0);
        ui.texte(v.accepte ? "Accepté · Annuler" : "Accepter", m, y + 146, 13.5, true, v.accepte ? "#6fbf4a" : Ui.BLANC);
    }

    private void amelioration(Ui ui, Vagues v, Vagues.Amelioration a, double x, double y, double l) {
        boolean prise = a == v.choisie, possible = v.abordable(a), pret = boutiquePrete();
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
        ui.tuile(x, y, l, 82, false, possible && boutiquePrete() ? () -> v.acheter(o) : null);
        if (enService) ui.cadre(x, y, l, 82, 2, "#6fbf4a");
        alpha(ui.g, enService || possible ? 1 : 0.5);
        ui.emoji(o.icone, x + 18, y + 18, 18);
        ui.ajuste(o.nom, x + 33, y + 22, 12.5, true, l - 40, Ui.BLANC, -1);
        paragraphe(ui.g, o.description, x + 10, y + 39, l - 16, 12, police(10.2, false, 0), Ui.GRIS, -1);
        ui.droite(enService ? "En réserve" : o.prix() + " pts", x + l - 9, y + 76, 12, true, enService ? "#6fbf4a" : Ui.OR);
        alpha(ui.g, 1);
    }

    /* ---------- La fin de la partie ---------- */
    private void fin(Ui ui) {
        if (duo instanceof Duel d) { finDuel(ui, d); return; }
        if (duo instanceof BoxeADeux b) { finBoxe(ui, b); return; }
        boolean gagne = mission != null ? mission.victoire : scenario != null && scenario.victoire(), secrete = mission != null && mission.finSecrete;
        Donnees suivante = gagne && mission != null ? Campagne.suivante(mission.d) : null;
        if (!gagne) ui.voile(50, 0, 0, 0.75);
        double y = ui.bilan(mission != null ? mission.titreFin() : scenario != null ? scenario.titreFin() : "VOUS ÊTES MORT", secrete ? "#d08aff" : gagne ? "#7dff9a" : Ui.ROUGE), x = ui.cx() - Ui.LARGE / 2;
        resume(ui, x, y, (Ui.LARGE - 8) / 2);
        victimes(ui, x + (Ui.LARGE + 8) / 2, y, (Ui.LARGE - 8) / 2);
        ui.parDefaut();
        if (mission != null) { boutonsMission(ui, suivante, x, y + 300); return; }
        ui.bouton("RÉESSAYER", "Entrée", x, y + 300, 380, 48, 18, Ui.Style.PLEIN, this::rejouer);
        ui.bouton("RETOUR MENU", "Échap", x + 388, y + 300, 380, 48, 18, Ui.Style.CONTOUR, this::quitter);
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
            ui.gauche("Dernier coup", m, y + 38, 12.5, false, Ui.GRIS);
            ui.ajuste(dernierCoup(), m, y + 60, 17, true, l / 2 - 14, Ui.BLANC, -1);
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
        int rangs = 2 + (sansCranes() ? 0 : 1) + (modeVagues ? 1 : 0) + (relais && !dernierCoup().isEmpty() ? 1 : 0) + (ecart.isEmpty() ? 0 : 1);
        double ly = y + 114, pas = rangs > 4 ? 26 : 30;
        chiffre(ui, "⏱", "Temps", temps, x, ly, l, Ui.BLANC);
        chiffre(ui, "🎯", "Score", EcranStats.nombre(p.score), x, ly += pas, l, Ui.BLANC);
        if (!sansCranes()) chiffre(ui, "💀", "Crânes gagnés", "+" + EcranStats.nombre(cranes), x, ly += pas, l, "#ffb04a");
        if (modeVagues) chiffre(ui, "🌊", "Vague atteinte", "" + p.vagues.numero, x, ly += pas, l, "#8fc0ff");
        if (relais && !dernierCoup().isEmpty()) chiffre(ui, "💥", "Dernier coup", dernierCoup(), x, ly += pas, l, Ui.BLANC);
        if (!ecart.isEmpty()) chiffre(ui, "🏅", "Record", ecart, x, ly += pas, l, ecart.startsWith("+") ? "#7dff9a" : ALERTE);
        if (record.isEmpty()) return;
        Font police = police(12.5, true, 0);
        int n = lignes(g, record, l - 66, police);
        double hr = 18 + 15 * n, ry = y + 284 - hr;
        rect(g, x + 8, ry, l - 16, hr, Ui.CHOISI);
        ui.cadre(x + 8, ry, l - 16, hr, 1, Ui.OR);
        ui.emoji("medaille", x + 28, ry + hr / 2, 18);
        paragraphe(g, record, x + 46, ry + 21, l - 66, 15, police, Ui.OR, -1);
    }
    /** Qui a donné le dernier coup, ou rien. */
    private String dernierCoup() { return p.parLeTrain ? "Le train fantôme" : p.dernierCoup == null ? "" : Fiche.nom(p.dernierCoup); }
    private java.awt.image.BufferedImage tueur() { return p.parLeTrain ? jeu.partie.Surprises.locomotive : p.dernierCoup.marche[0]; }
    /** De combien on a battu ou manqué le record d'avant (rien s'il n'y en avait pas). */
    private String ecart() {
        if (recordAvant == 0 || !p.suivi.actif) return "";
        int e = (scenario instanceof Relais ? (int) p.temps : p.gagnes) - recordAvant;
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
        java.awt.geom.Path2D aire = new java.awt.geom.Path2D.Double();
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
        double cote = Math.min(52, (bas - vy) / rangs - 4), large = (l - 28 + 6) / 5;   // cinq par rangée, serrées s'il y en a beaucoup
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
        if (courbe) { courbe(ui, x + 12, bas + 4, l - 24, hc); bas += hc + 8; }
        bas += 10;
        if (!defis.isEmpty()) bas = paragraphe(g, defis, x + 14, bas, l - 28, 14, petite, "#8fc0ff", -1);
        if (!succes.isEmpty()) paragraphe(g, succes, x + 14, bas, l - 28, 14, petite, "#ffe38a", -1);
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
        ui.bouton("REVANCHE", "Entrée", x, y + 300, b, 48, 18, Ui.Style.PLEIN, this::rejouer);
        boolean pareils = d.equipe().get(0) == d.equipe().get(1);
        if (!pareils) ui.bouton("ÉCHANGER LES PERSOS", x + b + 8, y + 300, b, 48, 15, Ui.Style.CONTOUR, () -> { Son.ambiance(""); f.montrer(new EcranJeu(f, d.echange())); });
        ui.bouton("RETOUR MENU", "Échap", pareils ? x + b + 8 : x + 2 * (b + 8), y + 300, pareils ? 2 * b + 8 : b, 48, 16, Ui.Style.CONTOUR, this::quitter);
    }
    private void joueurDuel(Ui ui, Duel d, int i, double x, double y) {
        Joueur j = p.joueurs.get(i);
        ui.bloc(x, y, 380, 250, d.vainqueur() == i ? Duo.COULEURS[i] : Ui.BORD);
        image(ui.g, d.tete(i), x + 12, y + 10, 52, 52);
        ui.gauche("JOUEUR " + (i + 1), x + 76, y + 31, 14, true, Duo.COULEURS[i]);
        ui.gauche(j.victimes < 2 ? j.victimes + " zombie abattu" : j.victimes + " zombies abattus", x + 76, y + 51, 12, false, "#cccccc");
        ui.droite(d.points(i) + " pts", x + 366, y + 44, 24, true, d.points(i) < 0 ? ALERTE : Ui.BLANC);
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
        ui.bouton(b instanceof Championnat c ? c.suite() : paris ? "NOUVEAU COMBAT" : "REVANCHE", "Entrée", x, y + 300, 380, 48, 18, Ui.Style.PLEIN, paris ? () -> { Son.ambiance("menu"); f.montrer(new EcranBots(f)); } : this::rejouer);
        ui.bouton("RETOUR MENU", "Échap", x + 388, y + 300, 380, 48, 18, Ui.Style.CONTOUR, this::quitter);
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
        if (suivante == null) {
            ui.bouton(mission.victoire ? "REJOUER" : "RÉESSAYER", "Entrée", x, y, b, 48, 18, Ui.Style.PLEIN, this::rejouer);
            ui.bouton("RETOUR CAMPAGNE", x + b + 8, y, b, 48, 16, Ui.Style.DORE, campagne);
            ui.bouton("RETOUR MENU", "Échap", x + 2 * (b + 8), y, b, 48, 16, Ui.Style.CONTOUR, this::quitter);
            return;
        }
        ui.colore("MISSION SUIVANTE", x, y, q, 48, 15.5, "#2e9a4a", "#2e9a4a", Ui.BLANC, () -> Campagne.lancer(f, suivante.texte("id"), null));
        ui.bouton("REJOUER", x + q + 8, y, q, 48, 16, Ui.Style.CONTOUR, this::rejouer);
        ui.bouton("RETOUR CAMPAGNE", x + 2 * (q + 8), y, q, 48, 15.5, Ui.Style.DORE, campagne);
        ui.bouton("RETOUR MENU", "Échap", x + 3 * (q + 8), y, q, 48, 15, Ui.Style.CONTOUR, this::quitter);
    }
    public Partie partie() { return p; }
    /** Pour les décalages de l'écran qui tremble (fenêtre). */
    public double tremblementX() { return etat == Etat.JEU ? p.decalageX() : 0; }
    public double tremblementY() { return etat == Etat.JEU ? p.decalageY() : 0; }
}
