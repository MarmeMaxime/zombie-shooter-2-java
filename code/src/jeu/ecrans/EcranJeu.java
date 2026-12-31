package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import jeu.Fenetre;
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
import jeu.modes.Cauchemar;
import jeu.modes.Duo;
import jeu.modes.Entrainement;
import jeu.modes.Relais;
import jeu.partie.Attente;
import jeu.partie.Dialogue;
import jeu.partie.Partie;
import jeu.partie.Scenario;
import jeu.partie.Triche;
import jeu.partie.Vertige;
import jeu.persos.Joueur;
import jeu.poker.Bourses;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** La partie à l'écran : son déroulement et ses commandes. Ce qu'on y lit est dans BarreDuHaut, BoutiqueVagues et FinDePartie. */
public final class EcranJeu implements Ecran {
    private enum Etat { JEU, PAUSE, PHOTO, DECOMPTE, BOUTIQUE, FIN, REVOIR }

    final Fenetre f;
    private final Partie p;
    private final boolean modeVagues;
    private final Scenario scenario;
    private final Duo duo;                // à deux, ou null
    private final Mission mission;        // la mission de la campagne, ou null
    private final Dialogue dialogue = new Dialogue();
    private final MenuPause menu = new MenuPause();
    private final BarreDuHaut barre;
    private final BarreDesMonstres monstres;   // on joue les monstres (mode Cauchemar), ou null
    private final BoutiqueVagues boutique;
    private final FinDePartie fin;
    private Etat etat = Etat.JEU;
    int cranes;            // gagnés à la fin de la partie
    private double decompte, ageFin, images = 60;
    String record = "";
    int recordAvant;       // celui à battre, avant cette partie : des points, ou des secondes au relais
    private boolean paye;          // ses crânes sont déjà donnés
    private final Ralenti ralenti = new Ralenti();
    private final Rappel rappel;
    private final RecordEnDirect direct;
    private final Revoir revoir;   // ses dernières secondes, ou null là où on ne les garde pas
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
        barre = new BarreDuHaut(this);
        monstres = scenario instanceof Cauchemar c ? new BarreDesMonstres(c) : null;
        boutique = new BoutiqueVagues(this);
        fin = new FinDePartie(this);
        rappel = new Rappel(p);
        direct = new RecordEnDirect(p);
        revoir = scenario == null || mission != null && !mission.bebe ? new Revoir(p) : null;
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
        if (r.partie().vagues.battu) j.direct.dejaBattu();
        j.etat = Etat.BOUTIQUE;
        return j;
    }
    void plusTard() {
        if (!Attente.garder(p, recordAvant, record)) { Progres.annoncerVite("Sauvegarde impossible"); return; }
        f.montrer(new MenuPrincipal(f));
    }

    private void changer(Etat e) { etat = e; menu.oublier(); ralenti.oublier(); for (Joueur j : p.joueurs) j.relacher(); if (monstres != null) monstres.relacher(); f.ui.changerEcran(); }

    /* ---------- Déroulement ---------- */
    @Override public void dessinerFond(Graphics2D g, double dt) {
        if (etat == Etat.DECOMPTE) {
            double avant = decompte;
            decompte -= dt;
            if (decompte <= 0) { etat = Etat.JEU; Son.pause(false); reprendreLesGestes(); }
            else if (Math.ceil(decompte * 2) != Math.ceil(avant * 2)) Son.effet(decompte <= 0.5 ? "ton660" : "ton440");
        }
        if (etat == Etat.REVOIR) { ageFin += dt; if (!revoir.maj(dt)) changer(Etat.FIN); else { revoir.dessiner(g); return; } }
        if (etat == Etat.JEU && dialogue.ouvert()) dialogue.maj(dt);
        else if (etat == Etat.JEU && !ralenti.fige(dt)) {
            double reste = ralenti.temps() * Triche.vitesse;   // jeu accéléré : plusieurs petits pas, jamais un grand
            if (monstres != null) monstres.maj(reste);
            do { p.maj(Math.min(reste, Partie.DT_MAX)); reste -= Partie.DT_MAX; } while (reste > 0 && p.enCours && !dialogue.ouvert() && f.ecran() == this && (p.vagues == null || !p.vagues.boutique));
            ralenti.apres(p);
            direct.maj(dt);
            if (dialogue.ouvert()) { ralenti.oublier(); p.joueur.relacher(); f.ui.changerEcran(); }
            if (!p.enCours) finir();
            else if (p.vagues != null && p.vagues.boutique && !ralenti.boss() && !direct.annonce()) { enregistrer(); changer(Etat.BOUTIQUE); }
        }
        if (finie() || etat == Etat.BOUTIQUE || duo != null && etat == Etat.PAUSE) ageFin += dt; else ageFin = 0;
        if (dt > 0) images += (1 / dt - images) * Math.min(1, dt * 3);
        p.dessiner(g);
        if (revoir != null && etat == Etat.JEU && p.enCours && !dialogue.ouvert() && (scenario == null || !scenario.termine())) revoir.prendre();
    }

    /** C'est fini, et tout a été raconté : le bilan. */
    private void bilan() { p.enCours = false; if (f.ecran() != this) f.montrer(this); finir(); }
    private void finir() {
        if (finie()) return;
        p.arreter();
        if (scenario instanceof Championnat c && c.defi()) { Progres.verifierSucces(); Sauvegarde.sauver(); f.montrer(new EcranJeu(f, new CombatSergent(c.coins.get(0), true))); return; }
        enregistrer();
        if (mission != null && mission.victoire && !regarde()) {
            Campagne.debloquerPersos(true);
            if (!mission.battus.isEmpty()) record = "Record de la mission : " + String.join(" et ", mission.battus) + " !";
        } else if (mission == null && scenario != null) record = scenario.record();
        Accueil.finie(p, scenario == null && !record.isEmpty());
        p.suivi.finPartie();
        if (p.suivi.actif) Bourses.regagner();
        payer();
        Progres.verifierSucces();
        Sauvegarde.point("Fin de partie (" + p.joueur.perso.nom + ", score " + p.score + ")");
        changer(Etat.FIN);
        Son.ambiance("");
    }

    private boolean finie() { return etat == Etat.FIN || etat == Etat.REVOIR; }
    /** On a perdu, et les dernières secondes sont là. */
    boolean revoyable() { return revoir != null && revoir.possible() && (mission == null || !mission.victoire && !mission.finSecrete); }
    void revoir() { if (etat != Etat.FIN || !revoyable()) return; changer(Etat.REVOIR); revoir.lancer(); ageFin = 0; }
    /** On n'y joue plus : les images des dernières secondes ne servent plus à rien. */
    public static void oublier() { Revoir.rendre(); }
    private void passer() { if (ageFin > 0.3) changer(Etat.FIN); }

    /** Ses crânes, une seule fois par partie. */
    private void payer() {
        if (paye) return;
        paye = true;
        cranes = sansCranes() ? 0 : p.score / 10;
        Progres.plus("cranes", cranes);
    }
    /** On la laisse avant la fin : ses records sont gardés et, en Classique ou en Vagues, elle rapporte autant qu'une mort. */
    private void laisser() {
        if (finie()) return;
        enregistrer();
        if (scenario != null || paye) return;
        payer();
        if (cranes > 0) Progres.annoncerVite("+" + EcranStats.nombre(cranes) + " 💀");
        Progres.verifierSucces();
        Sauvegarde.sauver();
    }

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

    void pause() { if (etat == Etat.JEU || etat == Etat.DECOMPTE) { changer(Etat.PAUSE); Son.pause(true); } }
    private void reprendre() { if (dialogue.ouvert()) { repartir(); return; } changer(Etat.DECOMPTE); decompte = 1.5; Son.effet("ton440"); }
    void rejouer() {
        p.arreter();
        Son.ambiance("");
        if (scenario != null) f.montrer(new EcranJeu(f, scenario.nouveau()));
        else if (reprise) f.montrer(new EcranJeu(f, new Partie(p.joueur.perso, p.hardcore, true, p.cafe)));
        else f.jouer(modeVagues);
    }
    void quitter() { laisser(); p.arreter(); f.montrer(new MenuPrincipal(f)); }
    /** Une mission déjà gagnée garde son bilan, même si on n'écoute pas la fin. */
    private void abandonner() { if (mission != null && mission.termine()) { dialogue.fermer(); Son.pause(false); bilan(); } else quitter(); }
    /** Rien à perdre : un seul clic suffit. */
    private boolean sansRisque() { return scenario != null && !(scenario instanceof Championnat) && !(scenario instanceof CombatDeBots b && b.pari != null) && (scenario.termine() || scenario instanceof Entrainement || sansRecompense()); }
    private boolean sansRecompense() { return scenario != null && scenario.sansRecompense(); }
    boolean sansCranes() { return scenario != null && (scenario.sansRecompense() || scenario.sansCranes()); }
    private void recommencer() { laisser(); rejouer(); }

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
            case TIR -> ralenti.gachette(j, appui);
            case POUVOIR -> { if (appui) j.pouvoir.activer(); }
            case VIE -> { if (appui) acheterVie(); }
            default -> { }
        }
    }
    private void reprendreLesGestes() { for (Geste c : tenues) if (c.action() == Commande.BAS || c.action() == Commande.HAUT && !p.regle().toutSeule()) agir(p.joueurs.get(c.joueur()), c.action(), true); }
    /** En pleine partie, un clic est un tir : il ne presse aucun bouton. */
    @Override public boolean souris(int bouton, boolean appui) {
        if (etat == Etat.REVOIR && f.ui.surBouton()) return bouton != Reglable.CLIC_GAUCHE;
        if (etat == Etat.REVOIR) { if (appui) passer(); return true; }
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
        if (!appui) { if (monstres != null) { if (bouton == Reglable.CLIC_GAUCHE) monstres.clic(f.ui, false); } else touche(bouton, false); return false; }
        Commande c = Commande.de(bouton);
        if (monstres != null && etat == Etat.JEU) { if (bouton != Reglable.CLIC_GAUCHE) return true; if (f.ui.surBouton()) return false; monstres.clic(f.ui, true); return true; }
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
            case REVOIR -> passer();
            case BOUTIQUE -> boutique.retour(f.ui);
        }
    }
    @Override public boolean calme() { return etat == Etat.PAUSE || etat == Etat.PHOTO; }
    @Override public void molette(double crans) { if (monstres != null && etat == Etat.JEU) monstres.molette(crans); }
    @Override public double reserve() { return monstres != null && (etat == Etat.JEU || etat == Etat.PAUSE || etat == Etat.DECOMPTE) ? BarreDesMonstres.LARGE : 0; }
    @Override public void perdreFocus() { tenues.clear(); pause(); }
    @Override public boolean touche(int code, boolean appui) {
        if (etat == Etat.REVOIR) { if (appui && code == KeyEvent.VK_G) revoir.garder(f); else if (appui) passer(); return true; }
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
        if (monstres != null) { monstres.touche(c, appui); return true; }
        if (p.regle().commande(c, appui)) return true;
        switch (c) {
            case HAUT -> p.joueur.haut = appui;
            case BAS -> p.joueur.bas = appui;
            case TIR -> ralenti.gachette(p.joueur, appui);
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
    /** On ferme la fenêtre en pleine partie : comme en l'abandonnant. */
    public void fermer() { laisser(); Sauvegarde.sauver(); }
    private void acheterVie() { if (!modeVagues && p.acheterVie()) Son.effet("pouvoirPret"); }

    /** La manette : ce qui est tenu… */
    public void commander(double axe, boolean tir, boolean avancer, boolean reculer) {
        if (etat != Etat.JEU || !aLaManette()) return;
        if (regarde()) { if (axe != 0 || tir || avancer) mission.agacer(); return; }
        if (monstres != null) { monstres.stick(axe, tir); return; }
        Joueur j = manetteDe();
        j.axe = axe; j.tirManette = tir || ralenti.arrete() && j.tirManette; j.avancerManette = avancer; j.reculerManette = reculer;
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
            case JEU -> {
                if (b == Manette.Bouton.START) { pause(); return true; }
                if (regarde()) { mission.agacer(); return true; }
                if (!aLaManette()) return true;
                if (monstres != null) { monstres.manette(b); return true; }
                switch (b) {
                    case X, LB, RB -> { if (duo != null) agir(manetteDe(), Commande.POUVOIR, true); else if (!p.regle().commande(Commande.POUVOIR, true)) p.pouvoir.activer(); }
                    case Y -> { if (duo != null) agir(manetteDe(), Commande.VIE, true); else acheterVie(); }
                    case A, GACHETTE -> manetteDe().appuyerManette();
                    default -> { }
                }
            }
            case PHOTO -> { if (b == Manette.Bouton.A) f.photographier(); else if (b == Manette.Bouton.B || b == Manette.Bouton.START) changer(Etat.PAUSE); }
            case DECOMPTE -> { if (b == Manette.Bouton.START) pause(); }
            case PAUSE -> {
                switch (b) {
                    case START -> reprendre();
                    case X -> menu.presser("RECOMMENCER", sansRisque(), this::recommencer);
                    case B -> menu.presser("ABANDONNER", sansRisque(), this::abandonner);
                    default -> { return false; }
                }
            }
            case BOUTIQUE -> { if (!boutiquePrete()) return true; if (b == Manette.Bouton.START) vagueSuivante(); else return false; }
            case REVOIR -> { if (b == Manette.Bouton.Y) revoir.garder(f); else passer(); }
            case FIN -> { return ageFin < (duo != null ? ATTENTE_DUO : 0.6); }
        }
        return true;
    }
    /** Comme les dialogues : au début, rien ne s'y achète et rien ne la ferme. On tirait encore, il ne faut pas la passer sans l'avoir vue. */
    boolean boutiquePrete() { return ageFin >= Dialogue.LECTURE; }
    void vagueSuivante() { if (!boutiquePrete()) return; changer(Etat.JEU); p.vagues.suivante(); }
    /** La console de triche : la partie repart tout de suite, sans décompte. */
    public void repartir() { f.montrer(this); changer(Etat.JEU); Son.pause(false); }

    /* ---------- Interface ---------- */
    @Override public void dessiner(Ui ui) {
        if (etat == Etat.PHOTO) { photo(ui); return; }
        if (etat == Etat.REVOIR) { revoir.dessiner(ui, () -> revoir.garder(f)); return; }
        double large = ui.l;
        ui.l -= reserve();                                // (tout se centre sur le terrain)
        barre.dessiner(ui, etat == Etat.JEU);
        if (Triche.infos) barre.infos(ui, images);
        if (etat == Etat.JEU && p.ageBandeau < 2.4) barre.bandeau(ui);
        if (etat == Etat.JEU && scenario instanceof Entrainement) passerEntrainement(ui);
        if (etat == Etat.JEU && scenario instanceof LeconBoxe b) b.interfaceLecon(ui, this::quitterLecon);
        if (scenario != null && etat != Etat.FIN) barre.sousTitre(ui);
        ui.l = large;
        if (monstres != null && etat != Etat.FIN) monstres.dessiner(ui, etat == Etat.JEU);
        if (etat == Etat.JEU && !dialogue.ouvert()) { rappel.dessiner(ui); direct.dessiner(ui); }
        if (etat == Etat.JEU) dialogue.dessiner(ui, false);
        switch (etat) {
            case PAUSE -> menu.dessiner(ui, sansRisque(), this::reprendre, this::recommencer, this::abandonner, () -> changer(Etat.PHOTO));
            case DECOMPTE -> texte(ui.g, "" + (int) Math.ceil(decompte * 2), ui.cx(), ui.h * 0.34 + 72, police(80, true, 0), Ui.BLANC, 0, "#8a0000");
            case BOUTIQUE -> boutique.dessiner(ui);
            case FIN -> fin.dessiner(ui);
            case JEU, PHOTO, REVOIR -> { }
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

    /** Où descendre une annonce pour qu'elle ne cache ni la barre du haut, ni la vie du boss. */
    public double sousLaBarre() { return etat != Etat.JEU ? 0 : p.boss != null ? 70 : 34; }

    private void passerEntrainement(Ui ui) {
        ui.g.setColor(new Color(0, 0, 0, 153));
        rect(ui.g, ui.l - 212.3, 66, 192.3, 28.7);
        ui.bouton("Passer l'entraînement ⏭", ui.l - 212.3, 66, 192.3, 28.7, 12, Ui.Style.CONTOUR, this::quitter);
    }
    void options() { tenues.clear(); pause(); f.montrer(new Options(f, this)); }

    public Partie partie() { return p; }
    /** Pour les décalages de l'écran qui tremble (fenêtre). */
    public double tremblementX() { return etat == Etat.JEU ? p.decalageX() : 0; }
    public double tremblementY() { return etat == Etat.JEU ? p.decalageY() : 0; }
}
