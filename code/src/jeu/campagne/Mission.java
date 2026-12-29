package jeu.campagne;

import java.awt.Graphics2D;
import java.util.*;
import jeu.Fenetre;
import jeu.base.Donnees;
import jeu.base.Son;
import jeu.campagne.regles.Regle;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.partie.Dialogue;
import jeu.partie.Nuit;
import jeu.partie.Orateur;
import jeu.partie.Partie;
import jeu.partie.Scenario;
import jeu.partie.Triche;
import jeu.persos.Joueur;
import jeu.persos.Perso;
import jeu.progression.Sauvegarde;

/** Une mission de la campagne. Deux buts possibles, « repousser des zombies » ou « une horde, puis un boss » ; tout le reste vient de sa règle. */
public final class Mission extends Scenario {
    static final Espece[] SPECIAUX = { Espece.TANK, Espece.JOGGEUR, Espece.INFIRMIER, Espece.EMEUTE, Espece.PONDEUSE, Espece.POURRI, Espece.PROMENEUR, Espece.MINEUR, Espece.EMEUTIER, Espece.CHANTEUSE, Espece.ARCHIVISTE, Espece.COBAYE };
    private static final class Attente { double reste; final Runnable action; Attente(double reste, Runnable action) { this.reste = reste; this.action = action; } }

    public final Donnees d;
    public final Perso perso;
    public final boolean hardcore, cafe, bebe;   // bebe : le Sergent joue, et raconte
    final Regle regle;
    public Fenetre fenetre;                  // pour les scènes de fin (null dans les essais sans écran)
    public boolean victoire, finSecrete, finChapitre;
    String raison = "";               // pourquoi elle a échoué, quand la règle le dit (« panne »)
    public List<String> battus = List.of();  // les records battus
    private final List<Attente> attentes = new ArrayList<>();
    private double chrono = 1.5;
    private int tues, dits, soins;
    private boolean fini, phaseBoss;
    public Pilote pilote;            // celui qui joue, en Bébé
    private double depuisBoss;
    private boolean raconte;
    public int rattrapages;                  // en Bébé : les coups qu'il aurait dû prendre (pour les essais)

    public Mission(Donnees d, Perso perso, boolean hardcore, boolean cafe) { this(d, perso, hardcore, cafe, false); }
    public Mission(Donnees d, Perso perso, boolean hardcore, boolean cafe, boolean bebe) {
        this.bebe = bebe;
        this.d = d; this.perso = perso; this.hardcore = hardcore || cafe; this.cafe = cafe;
        regle = Regle.pour(d);
        regle.m = this;
    }
    public String id() { return d.texte("id"); }

    @Override public Partie partie() { return new Partie(perso, hardcore, false, cafe, this); }
    @Override public Scenario nouveau() { return new Mission(d, perso, hardcore, cafe, bebe); }
    @Override public String musique() { return hardcore ? "hardcore" : "normal"; }
    @Override public String decor() { return d.a("decor") ? d.texte("decor") : "desert"; }
    @Override public boolean miroir() { return d.a("miroir"); }
    @Override public boolean termine() { return fini; }
    @Override public boolean finale() { return !fini && regle.finale(); }
    @Override public Regle regle() { return regle; }
    @Override public void soin() { soins++; }

    @Override public boolean sansRecompense() { return bebe; }
    @Override public boolean sansAchat() { return bebe; }
    @Override public boolean deborde() { return bebe && pilote.deborde(); }
    @Override public boolean infaillible() { return bebe; }
    @Override public boolean perd(Joueur j) { if (bebe) rattrapages++; return bebe; }
    @Override public void toujours(double dt) { if (pilote != null) pilote.maj(dt); }

    @Override public void demarrer() {
        regle.p = p;
        if (bebe) {
            p.suivi.actif = false;
            p.joueur.incarner(Bebe.sprites(perso, id()));
            pilote = new Pilote(this);
        }
        regle.demarrer();
        p.bandeau("MISSION " + (int) d.nombre("numero") + "\n" + d.texte("titre").toUpperCase());
        Runnable go = () -> { if (d.a("bandeauRue")) p.bandeau(d.texte("bandeauRue")); regle.go(); };
        List<Dialogue.Replique> debut = bebe ? Dialogue.Replique.toutes(recit().de("debut")) : Dialogue.Replique.toutes(d.de("debut").pour(perso.id));
        plusTard(1.7, debut.isEmpty() ? go : () -> { if (!fini) dialogue.raconter(debut, go); });
    }
    @Override public void arreter() { regle.arreter(); }

    /* ---------- Outils des règles ---------- */
    /** Dans un moment de jeu : le temps des pauses et des discussions ne compte pas. */
    public void plusTard(double delai, Runnable action) { attentes.add(new Attente(delai, action)); }
    public void raconter(List<Dialogue.Replique> lignes, Runnable ensuite) { if (bebe) ensuite.run(); else dialogue.raconter(lignes, ensuite); }
    /** En Bébé, c'est le Sergent qui raconte : les autres se taisent. */
    @Override public void dire(Orateur qui, String texte) { if (!bebe) super.dire(qui, texte); else if (recit().de("pendant").a("evenement") && p.temps > 8) commenter(); }
    /** La fin secrète : ni gagnée, ni perdue. */
    public void finSecrete() { fini = finSecrete = true; fin.run(); }
    public static void exploit(String nom, int valeur) { Sauvegarde.poser("campagne.exploit." + nom, valeur); }

    /* ---------- En Bébé ---------- */
    private Donnees recit() { return Bebe.recit(id()); }
    void parler(String texte) { super.dire(Bebe.orateur(id()), texte); }
    /** Sa phrase de la mission, une seule fois. */
    private void commenter() { if (!raconte && !fini && recit().a("pendant")) { raconte = true; parler(recit().de("pendant").texte("texte")); } }
    private void majRecit(double dt) {
        Donnees q = recit().de("pendant");
        if (p.boss != null) depuisBoss += dt;
        if (q.a("boss") ? depuisBoss > q.nombre("boss") : p.temps > q.nombre("a", 50)) commenter();
    }
    /** Le joueur a touché à une commande. */
    public void agacer() { if (pilote != null) pilote.agacer(); }

    /* ---------- Déroulement ---------- */
    int objectif() { return (int) (d.a("boss") ? d.de("boss").de("avant") : d.de("objectif")).mode(hardcore).nombre(); }

    /** Ce que montre la barre du haut ; vide pendant un boss (sa barre de vie suffit). */
    @Override public String hud() {
        String propre = regle.hud();
        if (propre != null) return propre;
        return phaseBoss ? "" : "🎯 " + Math.min(tues, objectif()) + " / " + objectif() + regle.suffixe();
    }

    @Override public void maj(double dt) {
        if (fini) return;
        for (Attente a : List.copyOf(attentes)) if ((a.reste -= dt) <= 0) { attentes.remove(a); a.action.run(); }
        majSousTitre(dt);
        if (bebe) { majRecit(dt); if (regle.toutSeule()) pilote.maj(dt); }
        if (regle.maj(dt) || fini) return;
        if (phaseBoss && p.boss == null) { terminer(false); return; }   // il est passé : il est dans le camp
        Donnees a = regle.apparition().vide() ? d.de("apparition").mode(hardcore) : regle.apparition();
        chrono -= phaseBoss ? dt / d.de("boss").de("ralenti").mode(hardcore).nombre() : dt;
        double max = a.nombre("max", 1000);
        if (chrono > 0 || p.monstres.size() >= max) return;
        chrono = Math.max(a.nombre("min"), a.nombre("depart") - p.temps * a.nombre("acceleration"));
        apparaitre(a);
        if (Math.random() < a.nombre("groupe") && p.monstres.size() < max) apparaitre(a);
    }
    private void apparaitre(Donnees a) {
        double r = Math.random(), cumul = 0;
        Espece e = Espece.NORMAL;
        for (Espece s : SPECIAUX) if (r < (cumul += a.nombre(s.id()))) { e = s; break; }
        Monstre z = p.ajouter(Triche.voulue(e));
        if (a.a("panique")) z.vitesse *= a.nombre("panique");
        regle.apparu(z, a);
    }

    @Override public void tue(Monstre z) {
        if (bebe && recit().de("pendant").texte("espece").equals(z.espece.id())) commenter();
        if (fini || regle.tue(z)) return;
        if (phaseBoss) { if (z.espece.estBoss()) terminer(true); return; }
        tues++;
        List<Donnees> pendant = bebe ? List.of() : d.liste("pendant");
        if (dits < pendant.size() && tues >= pendant.get(dits).nombre("a") * objectif()) {
            Donnees l = pendant.get(dits++);
            dialogue.dire(Orateur.de(l.texte("qui")), l.texte("texte"), "Compris !", Dialogue.LECTURE, false, null, null);
        }
        if (tues < objectif()) return;
        if (!d.a("boss")) { if (!regle.objectifAtteint()) terminer(true); return; }
        phaseBoss = true;
        Donnees b = d.de("boss");
        p.faireVenirBoss(Espece.valueOf(b.a("type") ? b.texte("type").toUpperCase() : "MASTODONTE"));
        if (b.a("pv")) p.boss.pv = p.boss.pvMax = b.de("pv").mode(hardcore).nombre();
        p.bandeau(b.a("bandeau") ? b.texte("bandeau") : "ELLE ARRIVE…");
    }

    public void terminer(boolean gagnee) { terminer(gagnee, ""); }
    public void terminer(boolean gagnee, String pourquoi) {
        if (fini) return;
        fini = true;
        victoire = gagnee;
        raison = pourquoi;
        taire();
        regle.terminer(gagnee);
        Son.couper("chant");
        if (bebe) { finBebe(); return; }
        List<Dialogue.Replique> epilogue = List.of();
        if (gagnee) {
            Son.effet("fanfare");
            p.monstres.clear();
            finChapitre = Campagne.derniere(d) && !Campagne.chapitreFini(chapitre());
            if (finChapitre) epilogue = Campagne.epilogue(chapitre());
            battus = Campagne.gagner(this, soins);
        }
        // D'abord le débriefing, puis la scène de sortie, le retour au camp, l'épilogue du chapitre, et l'écran de fin
        List<Dialogue.Replique> sortie = gagnee ? Dialogue.Replique.toutes(d.de("sortie").pour(perso.id)) : List.of(), retour = gagnee ? Dialogue.Replique.toutes(d.de("retour").pour(perso.id)) : List.of(), ep = epilogue;
        String scene = "epilogue" + chapitre();
        Runnable fin2 = fin, dernier = ep.isEmpty() ? fin2 : Campagne.aScene(scene) ? () -> scene(scene, ep, fin2) : () -> dialogue.raconter(ep, fin2);
        Runnable apres = retour.isEmpty() ? dernier : () -> scene(id() + "retour", retour, dernier);
        Runnable suite = sortie.isEmpty() ? apres : () -> scene(id(), sortie, apres);
        Donnees texte = gagnee ? d.de("debrief").pour(perso.id).mode(hardcore) : (d.a(raison) ? d.de(raison) : d.de("echec")).pour(perso.id);
        if (texte.vide()) { suite.run(); return; }
        String qui = d.de("debriefQui").pour(perso.id).texte();
        dialogue.dire(Orateur.de(qui.isEmpty() ? "sergent" : qui), texte.texte(), gagnee ? "Mission accomplie !" : d.a("echecBouton") ? d.texte("echecBouton") : "Compris, sergent…", Dialogue.LECTURE, false, suite, null);
    }
    private void finBebe() {
        p.monstres.clear();
        if (!victoire) { fin.run(); return; }
        Son.effet("fanfare");
        Bebe.gagner(id());
        List<Dialogue.Replique> apres = new ArrayList<>(Dialogue.Replique.toutes(recit().de("apres")));
        apres.add(apres.removeLast().bouton("Mission accomplie !"));
        dialogue.raconter(apres, Campagne.suivante(d) != null || fenetre == null ? fin : () -> fenetre.montrer(Bebe.fin(fenetre, fin)));
    }
    private int chapitre() { return (int) d.nombre("chapitre"); }
    private void scene(String id, List<Dialogue.Replique> lignes, Runnable ensuite) {
        if (fenetre == null) ensuite.run(); else fenetre.montrer(new EcranScene(fenetre, id, lignes, perso, ensuite));
    }

    /** Ce que raconte l'écran de fin. */
    public String texteFin() {
        if (finSecrete) return "Ça ne compte pas : Brutus va bien. Enfin, il ira bien.";
        if (bebe && victoire) return recit().liste("apres").getLast().texte("texte");
        int n = chapitre();
        if (finChapitre) return Campagne.CHAPITRES.size() > n ? "Fin du chapitre " + n + ". Le chapitre " + (n + 1) + " t'attend dans la campagne." : "Fin du chapitre " + n + ". La suite de l'histoire arrive bientôt…";
        Donnees t = d.de("texteFin");
        if (!t.vide()) return (victoire ? t.de("victoire") : t.a(raison) ? t.de(raison) : t.de("echec")).pour(perso.id).texte();
        if (victoire) return "Le camp tient. Le labo aussi. Pour l'instant.";
        if (!regle.texteEchec().isEmpty()) return regle.texteEchec();
        return d.a("boss") && p.vies > 0 ? "Elle est entrée dans le camp. Elle te cherche toujours. Le Sergent s'est caché dans la jeep." : "Le camp est tombé. Le labo avec. Le Sergent va être de très mauvaise humeur.";
    }
    public String titreFin() { return finSecrete ? "FIN SECRÈTE : TIR AMI" : finChapitre ? "CHAPITRE " + chapitre() + " TERMINÉ" : victoire ? "MISSION ACCOMPLIE" : "MISSION ÉCHOUÉE"; }

    /** Son but, en une ligne, pour la liste des missions. */
    public static String resume(Donnees m, boolean hardcore) {
        Regle r = Regle.pour(m);
        if (!r.resume().isEmpty()) return r.resume();
        return m.a("boss") ? "Repousser la horde, puis l'abattre" : "Repousser " + (int) m.de("objectif").mode(hardcore).nombre() + " zombies";
    }

    /* ---------- Dessin ---------- */
    @Override public boolean fond(Graphics2D g) { return regle.fond(g); }
    @Override public void dessinerSol(Graphics2D g) { regle.dessinerSol(g); }
    @Override public void dessinerDessus(Graphics2D g) { regle.dessinerDessus(g); }
    @Override public double nuit() { return d.a("nuit") ? 1 : regle.nuit(); }
    @Override public double[][] neons() { return regle.neons() != null ? regle.neons() : decor().equals("metro") ? Nuit.NEONS_METRO : null; }
}
