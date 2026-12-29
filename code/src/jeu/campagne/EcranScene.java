package jeu.campagne;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.*;
import jeu.Fenetre;
import jeu.base.Confort;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.commandes.Commande;
import jeu.commandes.Manette;
import jeu.ecrans.Ecran;
import jeu.ecrans.EcranCampagne;
import jeu.ecrans.MenuPause;
import jeu.ecrans.MenuPrincipal;
import jeu.ecrans.Options;
import jeu.ecrans.Ui;
import jeu.partie.Dialogue;
import jeu.partie.Orateur;
import jeu.persos.Perso;
import jeu.progression.Sauvegarde;

/** Une scène de la campagne : un lieu, des gens qui parlent, et ce qui arrive pendant qu'ils parlent. */
public final class EcranScene implements Ecran {
    private static final Map<String, Lieu> LIEUX = Map.of(
        "route", LieuxMira::route, "lotissement", LieuxMira::route, "bouchon", LieuxMira::route, "casse", LieuxMira::route, "caserne", LieuxMira::caserne,
        "centrale", LieuxLassie::centrale, "eboulement", LieuxLassie::eboulement, "prefecture", LieuxLassie::prefecture, "entrepot", LieuxLassie::entrepot, "gala", LieuxLassie::gala),
        LIEUX_RAGE = Map.of("batiment", LieuxRage::batiment, "archives", LieuxRage::archives, "labo", LieuxRage::labo);
    private static final Map<String, String> BRUITS = Map.ofEntries(Map.entry("coup", "impactTerre"), Map.entry("chute", "impactTerre"), Map.entry("etiquette", "impactTerre"), Map.entry("livraison", "impactTerre"),
        Map.entry("sirene", "sirene"), Map.entry("tonnerre", "tonnerre"), Map.entry("etincelle", "foudreImpact"), Map.entry("branche", "foudre"), Map.entry("lumieres", "foudre"), Map.entry("boum", "explosion"),
        Map.entry("fissure", "grognementTank"), Map.entry("reveil", "grognementTank"), Map.entry("ondes", "megaphone"), Map.entry("sonnette", "megaphone"), Map.entry("mur", "eboulement"),
        Map.entry("appel", "radio"), Map.entry("tasse", "pouvoirPret"), Map.entry("glouglou", "pschitt"));

    /** Une action peut en déclencher plusieurs, l'un après l'autre. */
    private record Bruit(double quand, String nom, double ton) { }
    private static final Map<String, List<Bruit>> SUITES = Map.of("plafond", List.of(new Bruit(LieuxRage.NOIR, "panneCourant", 1), new Bruit(LieuxRage.OEIL, "grognementTank", 0.7),
        new Bruit(LieuxRage.FACE, "cri", 0.5), new Bruit(LieuxRage.SOL, "impactTerre", 1)));

    public final String id;
    final Donnees d;
    final Perso perso;
    final boolean sortie;                 // une scène d'après la mission (sinon, son introduction)
    private final Fenetre f;
    private final List<Dialogue.Replique> lignes, voulues;
    private final Runnable ensuite;
    private final Lieu lieu;
    private final Dialogue dialogue = new Dialogue();
    private final MenuPause menu = new MenuPause();
    private final Map<String, Double> actions = new HashMap<>();
    private double t;
    private int ligne = -1, vue = -1;
    private boolean pause, finie;
    private Son.Voix moteur, pluie;

    /** lignes : ce qui se dit après la mission, ou null pour l'introduction ; perso : celui qui la joue, ou null (alors celui de la mission). */
    public EcranScene(Fenetre f, String id, List<Dialogue.Replique> lignes, Perso perso, Runnable ensuite) {
        this.f = f; this.id = id; this.ensuite = ensuite;
        voulues = lignes;
        sortie = lignes != null;
        this.perso = perso != null ? perso : Campagne.MISSIONS.stream().filter(m -> m.texte("id").equals(id)).findFirst().map(Campagne::dernierPerso).orElse(f.perso);
        Donnees base = Campagne.scene(id);
        d = sortie ? base.avec(base.de("decorOutro")) : base;
        this.lignes = sortie ? lignes : Dialogue.Replique.toutes(d.de("lignes").pour(this.perso.id));
        lieu = LIEUX.getOrDefault(d.texte("lieu"), LIEUX_RAGE.getOrDefault(d.texte("lieu"), LieuCamp::dessiner));
        Son.ambiance("menu");
        if (d.a("jeep")) moteur = Son.boucle("moteur", 0.8);   // la jeep qui arrive
    }

    /* ---------- Pour les lieux ---------- */
    /** Secondes depuis cette action ; -1 si elle n'a pas eu lieu. */
    double depuis(String action) { return actions.containsKey(action) ? t - actions.get(action) : -1; }
    /** L'âge de la dernière action (pour les essais). */
    public double derniereAction() { return t - actions.values().stream().mapToDouble(x -> x).max().orElse(-1e9); }
    boolean parle(Orateur o) { return dialogue.parle(o); }
    boolean bouche(Orateur o) { return dialogue.bouche(o); }
    /** Il sautille un peu en parlant. */
    double saute(Orateur o) { return parle(o) ? Math.round(Math.abs(Math.sin(t * 10)) * 1.5) : 0; }
    public int ligne() { return ligne; }
    public int nombreLignes() { return lignes.size(); }

    /* ---------- Déroulement ---------- */
    @Override public void dessinerFond(Graphics2D g, double dt) {
        if (!pause && !finie) {
            t += dt;
            if (moteur != null && t > 2.3) { moteur.arreter(0.6); moteur = null; }
            if (ligne < 0 && t >= d.nombre("attente") / 1000) dire(0);
            dialogue.maj(dt);
            SUITES.forEach((action, bruits) -> { double a = depuis(action); for (Bruit b : bruits) if (a >= b.quand && a - dt < b.quand) Son.effet(b.nom, b.ton); });
        }
        // On voit 300 de haut, à partir de « camera »
        var avant = g.getTransform();
        double ech = 4 / 3.0, l = Math.max(Monde.largeur / ech, Decors.CAMP_BORD + 40), coup = depuis("coup");
        g.scale(ech, ech);
        g.translate(0, -d.nombre("camera", 40));
        if (coup >= 0 && coup < 0.35) g.translate((Math.random() - 0.5) * 4, (Math.random() - 0.5) * 4);
        lieu.dessiner(g, l, t, this);
        g.setTransform(avant);
        alpha(g, 1);
        if (depuis("sirene") >= 0) { teinte(g, 0xC80000, 0.12 + Confort.doux(0.12) * Math.sin(depuis("sirene") * 1000 / 120)); rect(g, 0, 0, Monde.largeur, Monde.HAUTEUR); }
    }
    private void dire(int i) {
        if (finie) return;
        if (i >= lignes.size()) { terminer(); return; }
        Dialogue.Replique r = lignes.get(i);
        boolean relue = i <= vue;   // revenu en arrière : ce qui s'est passé reste fait, et on n'attend plus
        ligne = i;
        vue = Math.max(vue, i);
        if (!r.action().isEmpty() && !relue) agir(r.action());
        Orateur qui = r.qui() == Orateur.SERGENT && d.de("sergent").a("pyjama") ? Orateur.SERGENT_PYJAMA : r.qui();
        dialogue.dire(qui, r.texte(), r.bouton().isEmpty() ? "Suite ▶" : r.bouton(), relue ? 0 : r.action().equals("plafond") ? LieuxRage.SOL + 0.6 : Dialogue.LECTURE, false, () -> dire(i + 1), i > 0 ? () -> dire(i - 1) : null);
        f.ui.changerEcran();
    }
    private void agir(String action) {
        actions.put(action, t);
        if (action.equals("bave")) Son.retenir(60); else if (action.equals("plafond")) Son.retenir(LieuxRage.SOL);   // plus un bruit, avant
        if (action.equals("pluie")) { if (pluie == null) pluie = Son.boucle("pluie", 1); }
        else if (BRUITS.containsKey(action)) Son.effet(BRUITS.get(action));
    }
    private void taire() {
        if (moteur != null) moteur.arreter(0.2);
        if (pluie != null) pluie.arreter(0.4);
        moteur = pluie = null;
        Son.couper("sirene");
    }
    /** Jusqu'au bout, ou passée : la suite. */
    public void terminer() {
        if (finie) return;
        finie = true;
        pause = false;
        dialogue.fermer();
        taire();
        if (!Bebe.estScene(id)) Sauvegarde.poser("campagne.intro." + id, 1);
        Sauvegarde.sauver();
        ensuite.run();
    }
    private void recommencer() { taire(); f.montrer(new EcranScene(f, id, voulues, perso, ensuite)); }
    private void abandonner() {
        if (sortie) { terminer(); return; }   // la mission est déjà jouée : on garde son bilan
        taire();
        f.montrer(Campagne.commencee() ? new EcranCampagne(f) : new MenuPrincipal(f));
    }

    /* ---------- Commandes ---------- */
    private void pauser(boolean oui) { pause = oui; menu.oublier(); Son.pause(oui); f.ui.changerEcran(); }
    @Override public void retour() { pauser(!pause); }
    @Override public boolean calme() { return pause; }
    @Override public void perdreFocus() { if (!pause) pauser(true); }
    @Override public boolean touche(int code, boolean appui) {
        if (appui && Commande.de(code) == Commande.PAUSE) { retour(); return true; }
        if (pause || code == KeyEvent.VK_ESCAPE) return false;
        if (appui && code == KeyEvent.VK_TAB) terminer();
        else if (appui) dialogue.touche(code);
        return true;
    }
    @Override public boolean manette(Manette.Bouton b) {
        if (b == Manette.Bouton.START) { retour(); return true; }
        if (pause) return false;
        if (b == Manette.Bouton.Y) terminer(); else dialogue.manette(b);
        return true;
    }

    /* ---------- Interface ---------- */
    @Override public void dessiner(Ui ui) {
        if (finie) return;
        if (pause) { menu.dessiner(ui, false, () -> pauser(false), () -> { Son.pause(false); recommencer(); }, () -> { Son.pause(false); abandonner(); }, null); return; }
        if (!LieuxRage.surprise(depuis("plafond"))) dialogue.dessiner(ui, true, depuis("cuve") >= 0);   // elle laisse voir la cuve
        ui.rond("pause", 10, 10, 34, 16, new Color(0, 0, 0, 102), new Color(255, 255, 255, 153), this::retour);
        ui.engrenage(() -> { pauser(true); f.montrer(new Options(f, this)); });
        String nom = sortie || Bebe.estOutro(id) ? "Passer ▶" : "Passer l'intro ▶", touche = Manette.branchee() ? "Y" : "Tab";
        double l = largeur(ui.g, nom, police(12, false, 0)) + 10 + largeur(ui.g, touche, police(8.3, false, 0)) + 28;
        ui.g.setColor(new Color(0, 0, 0, 153));
        rect(ui.g, ui.l - 70 - l, 12, l, 28.7);
        ui.bouton(nom, touche, ui.l - 70 - l, 12, l, 28.7, 12, Ui.Style.CONTOUR, this::terminer);
    }
}
