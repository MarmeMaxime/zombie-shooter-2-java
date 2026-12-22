package jeu;

import java.awt.Graphics2D;
import java.util.*;

/** Une mission de la campagne. Deux buts possibles, « repousser des zombies » ou « une horde, puis un boss » ; tout le reste vient de sa règle. */
final class Mission extends Scenario {
    static final Espece[] SPECIAUX = { Espece.TANK, Espece.JOGGEUR, Espece.INFIRMIER, Espece.EMEUTE, Espece.PONDEUSE, Espece.POURRI, Espece.PROMENEUR, Espece.MINEUR, Espece.EMEUTIER, Espece.CHANTEUSE };
    static final double SOUS_TITRE = 4.5;
    private static final class Attente { double reste; final Runnable action; Attente(double reste, Runnable action) { this.reste = reste; this.action = action; } }

    final Donnees d;
    final Perso perso;
    final boolean hardcore, cafe;
    final Regle regle;
    Fenetre fenetre;                  // pour les scènes de fin (null dans les essais sans écran)
    boolean victoire, finSecrete, finChapitre;
    String raison = "";               // pourquoi elle a échoué, quand la règle le dit (« panne »)
    List<String> battus = List.of();  // les records battus
    private final List<Attente> attentes = new ArrayList<>();
    private double chrono = 1.5;
    private int tues, dits, soins;
    private boolean fini, phaseBoss;
    // Ce que dit quelqu'un sans arrêter le jeu
    Orateur sousTitreQui;
    String sousTitre = "";
    double ageSousTitre;

    Mission(Donnees d, Perso perso, boolean hardcore, boolean cafe) {
        this.d = d; this.perso = perso; this.hardcore = hardcore || cafe; this.cafe = cafe;
        regle = Regle.pour(d);
        regle.m = this;
    }
    String id() { return d.texte("id"); }

    @Override Partie partie() { return new Partie(perso, hardcore, false, cafe, this); }
    @Override Scenario nouveau() { return new Mission(d, perso, hardcore, cafe); }
    @Override String musique() { return hardcore ? "hardcore" : "normal"; }
    @Override String decor() { return d.a("decor") ? d.texte("decor") : "desert"; }
    @Override boolean miroir() { return d.a("miroir"); }
    @Override boolean termine() { return fini; }
    @Override boolean finale() { return !fini && regle.finale(); }
    @Override Regle regle() { return regle; }
    @Override void soin() { soins++; }

    @Override void demarrer() {
        regle.p = p;
        regle.demarrer();
        p.bandeau("MISSION " + (int) d.nombre("numero") + "\n" + d.texte("titre").toUpperCase());
        Runnable go = () -> { if (d.a("bandeauRue")) p.bandeau(d.texte("bandeauRue")); regle.go(); };
        List<Dialogue.Replique> debut = d.de("debut").pour(perso).repliques();
        plusTard(1.7, debut.isEmpty() ? go : () -> { if (!fini) dialogue.raconter(debut, go); });
    }
    @Override void arreter() { regle.arreter(); }

    /* ---------- Outils des règles ---------- */
    /** Dans un moment de jeu : le temps des pauses et des discussions ne compte pas. */
    void plusTard(double delai, Runnable action) { attentes.add(new Attente(delai, action)); }
    void raconter(List<Dialogue.Replique> lignes, Runnable ensuite) { dialogue.raconter(lignes, ensuite); }
    void dire(Orateur qui, String texte) { sousTitreQui = qui; sousTitre = texte; ageSousTitre = 0; }
    void taire() { sousTitre = ""; }
    /** La fin secrète : ni gagnée, ni perdue. */
    void finSecrete() { fini = finSecrete = true; fin.run(); }
    boolean dialogueOuvert() { return dialogue != null && dialogue.ouvert(); }
    static void exploit(String nom, int valeur) { Sauvegarde.poser("campagne.exploit." + nom, valeur); }

    /* ---------- Déroulement ---------- */
    int objectif() { return (int) (d.a("boss") ? d.de("boss").de("avant") : d.de("objectif")).mode(hardcore).nombre(); }

    /** Ce que montre la barre du haut ; vide pendant un boss (sa barre de vie suffit). */
    @Override String hud() {
        String propre = regle.hud();
        if (propre != null) return propre;
        return phaseBoss ? "" : "🎯 " + Math.min(tues, objectif()) + " / " + objectif() + regle.suffixe();
    }

    @Override void maj(double dt) {
        if (fini) return;
        for (Attente a : List.copyOf(attentes)) if ((a.reste -= dt) <= 0) { attentes.remove(a); a.action.run(); }
        if (!sousTitre.isEmpty() && (ageSousTitre += dt) > SOUS_TITRE) sousTitre = "";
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

    @Override void tue(Monstre z) {
        if (fini || regle.tue(z)) return;
        if (phaseBoss) { if (z.espece.estBoss()) terminer(true); return; }
        tues++;
        List<Donnees> pendant = d.liste("pendant");
        if (dits < pendant.size() && tues >= pendant.get(dits).nombre("a") * objectif()) {
            Donnees l = pendant.get(dits++);
            dialogue.dire(Donnees.orateur(l.texte("qui")), l.texte("texte"), "Compris !", Dialogue.LECTURE, false, null, null);
        }
        if (tues < objectif()) return;
        if (!d.a("boss")) { if (!regle.objectifAtteint()) terminer(true); return; }
        phaseBoss = true;
        Donnees b = d.de("boss");
        p.faireVenirBoss(Espece.valueOf(b.a("type") ? b.texte("type").toUpperCase() : "MASTODONTE"));
        if (b.a("pv")) p.boss.pv = p.boss.pvMax = b.de("pv").mode(hardcore).nombre();
        p.bandeau(b.a("bandeau") ? b.texte("bandeau") : "ELLE ARRIVE…");
    }

    void terminer(boolean gagnee) { terminer(gagnee, ""); }
    void terminer(boolean gagnee, String pourquoi) {
        if (fini) return;
        fini = true;
        victoire = gagnee;
        raison = pourquoi;
        taire();
        regle.terminer(gagnee);
        Son.couper("chant");
        List<Dialogue.Replique> epilogue = List.of();
        if (gagnee) {
            Son.effet("fanfare");
            p.monstres.clear();
            finChapitre = Campagne.derniere(d) && !Campagne.chapitreFini(chapitre());
            if (finChapitre) epilogue = Campagne.epilogue(chapitre());
            battus = Campagne.gagner(this, soins);
        }
        // D'abord le débriefing, puis la scène de sortie, le retour au camp, l'épilogue du chapitre, et l'écran de fin
        List<Dialogue.Replique> sortie = gagnee ? d.de("sortie").pour(perso).repliques() : List.of(), retour = gagnee ? d.de("retour").pour(perso).repliques() : List.of(), ep = epilogue;
        String scene = "epilogue" + chapitre();
        Runnable fin2 = fin, dernier = ep.isEmpty() ? fin2 : Campagne.aScene(scene) ? () -> scene(scene, ep, fin2) : () -> dialogue.raconter(ep, fin2);
        Runnable apres = retour.isEmpty() ? dernier : () -> scene(id() + "retour", retour, dernier);
        Runnable suite = sortie.isEmpty() ? apres : () -> scene(id(), sortie, apres);
        Donnees texte = gagnee ? d.de("debrief").pour(perso).mode(hardcore) : (d.a(raison) ? d.de(raison) : d.de("echec")).pour(perso);
        if (texte.vide()) { suite.run(); return; }
        String qui = d.de("debriefQui").pour(perso).texte();
        dialogue.dire(Donnees.orateur(qui.isEmpty() ? "sergent" : qui), texte.texte(), gagnee ? "Mission accomplie !" : d.a("echecBouton") ? d.texte("echecBouton") : "Compris, sergent…", Dialogue.LECTURE, false, suite, null);
    }
    private int chapitre() { return (int) d.nombre("chapitre"); }
    private void scene(String id, List<Dialogue.Replique> lignes, Runnable ensuite) {
        if (fenetre == null) ensuite.run(); else fenetre.montrer(new EcranScene(fenetre, id, lignes, perso, ensuite));
    }

    /** Ce que raconte l'écran de fin. */
    String texteFin() {
        if (finSecrete) return "Ça ne compte pas : Brutus va bien. Enfin, il ira bien.";
        int n = chapitre();
        if (finChapitre) return Campagne.CHAPITRES.size() > n ? "Fin du chapitre " + n + ". Le chapitre " + (n + 1) + " t'attend dans la campagne." : "Fin du chapitre " + n + ". La suite de l'histoire arrive bientôt…";
        Donnees t = d.de("texteFin");
        if (!t.vide()) return (victoire ? t.de("victoire") : t.a(raison) ? t.de(raison) : t.de("echec")).pour(perso).texte();
        if (victoire) return "Le camp tient. Le labo aussi. Pour l'instant.";
        if (!regle.texteEchec().isEmpty()) return regle.texteEchec();
        return d.a("boss") && p.vies > 0 ? "Elle est entrée dans le camp. Elle te cherche toujours. Le Sergent s'est caché dans la jeep." : "Le camp est tombé. Le labo avec. Le Sergent va être de très mauvaise humeur.";
    }
    String titreFin() { return finSecrete ? "FIN SECRÈTE : TIR AMI" : finChapitre ? "CHAPITRE " + chapitre() + " TERMINÉ" : victoire ? "MISSION ACCOMPLIE" : "MISSION ÉCHOUÉE"; }

    /** Son but, en une ligne, pour la liste des missions. */
    static String resume(Donnees m, boolean hardcore) {
        Regle r = Regle.pour(m);
        if (!r.resume().isEmpty()) return r.resume();
        return m.a("boss") ? "Repousser la horde, puis l'abattre" : "Repousser " + (int) m.de("objectif").mode(hardcore).nombre() + " zombies";
    }

    /* ---------- Dessin ---------- */
    @Override boolean fond(Graphics2D g) { return regle.fond(g); }
    @Override void dessinerSol(Graphics2D g) { regle.dessinerSol(g); }
    @Override void dessinerDessus(Graphics2D g) { regle.dessinerDessus(g); }
    @Override double nuit() { return d.a("nuit") ? 1 : regle.nuit(); }
    @Override double[][] neons() { return regle.neons() != null ? regle.neons() : decor().equals("metro") ? Nuit.NEONS_METRO : null; }
}
