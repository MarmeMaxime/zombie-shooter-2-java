package jeu.campagne;

import java.util.*;
import jeu.Fenetre;
import jeu.base.Donnees;
import jeu.base.Langue;
import jeu.boutique.Caisse;
import jeu.boxe.BoxeADeux;
import jeu.ecrans.ChoixPersoMission;
import jeu.ecrans.EcranCampagne;
import jeu.ecrans.EcranJeu;
import jeu.partie.Dialogue;
import jeu.partie.Orateur;
import jeu.partie.Triche;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.progression.Defi;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** L'histoire du camp : ses chapitres, ses missions, et où le joueur en est. */
public final class Campagne {
    public record Chapitre(int numero, String titre) { }

    private static final Donnees HISTOIRE = Donnees.lire("campagne/histoire");
    public static final List<Chapitre> CHAPITRES = HISTOIRE.liste("chapitres").stream().map(c -> new Chapitre((int) c.nombre("numero"), c.texte("titre"))).toList();
    public static final List<Donnees> MISSIONS = HISTOIRE.liste("missions");
    private static final String[] ETAPES_CAMP = { "c1m4", "c2m1", "c3m5", "c4m1", "c4m3" };   // le camp grandit après chacune

    public static Donnees mission(String id) { return MISSIONS.stream().filter(m -> m.texte("id").equals(id)).findFirst().orElseThrow(); }
    private static int rang(Donnees m) { for (int i = 0; i < MISSIONS.size(); i++) if (MISSIONS.get(i).texte("id").equals(m.texte("id"))) return i; return -1; }
    public static Donnees suivante(Donnees m) { int i = rang(m) + 1; return i < MISSIONS.size() ? MISSIONS.get(i) : null; }
    static boolean derniere(Donnees m) { Donnees s = suivante(m); return s == null || s.nombre("chapitre") != m.nombre("chapitre"); }
    static List<Dialogue.Replique> epilogue(int chapitre) { return Dialogue.Replique.toutes(HISTOIRE.de("epilogues").de("" + chapitre)); }
    static boolean aScene(String id) { return HISTOIRE.de("scenes").a(id); }
    static Donnees scene(String id) { return Bebe.estScene(id) ? Bebe.scene(id) : HISTOIRE.de("scenes").de(id); }
    public static Perso perso(Donnees m) { return Perso.de(m.de("perso")); }
    /** Au choix parmi ceux-là ; vide si la mission a son perso. */
    public static List<Perso> persos(Donnees m) { return m.liste("persos").stream().map(Perso::de).toList(); }

    /* ---------- Progression ---------- */
    private static boolean vrai(String cle) { return Progres.compte("campagne." + cle) > 0; }
    public static boolean reussie(String id, String mode) { return vrai(id + "." + mode); }
    public static boolean reussie(String id) { return reussie(id, "normal") || reussie(id, "hardcore"); }
    /** Réussie, ou regardée en Bébé : la suite de l'histoire s'ouvre. */
    public static boolean passee(String id) { return reussie(id) || Bebe.regardee(id); }
    /** Une mission s'ouvre en passant la précédente, dans n'importe quelle difficulté. */
    public static boolean ouverte(Donnees m) { int i = rang(m); return i <= 0 || passee(MISSIONS.get(i - 1).texte("id")); }
    public static boolean introVue(String id) { return vrai("intro." + id) || id.equals("c1m1") && vrai("introVue"); }
    public static boolean chapitreFini(int n) { return vrai("chapitre." + n); }
    /** De 0 à 5 : ce que le camp a gagné (palissade, tentes, courant). */
    public static int etape() {
        if (Triche.camp >= 0) return Triche.camp;
        int e = 0;
        for (int i = 0; i < ETAPES_CAMP.length; i++) if (passee(ETAPES_CAMP[i])) e = i + 1;
        return e;
    }
    /** On a déjà mis les pieds dans l'histoire. */
    public static boolean commencee() { return introVue("c1m1") || passee("c1m1") || Bebe.lancee(); }
    /** La première mission pas encore réussie (en Bébé : pas encore passée), une fois l'histoire commencée ; sinon null. */
    public static Donnees prochaine() {
        boolean bebe = Bebe.choisi();
        return commencee() ? MISSIONS.stream().filter(m -> !(bebe ? passee(m.texte("id")) : reussie(m.texte("id")))).findFirst().orElse(null) : null;
    }

    /** Tout recommencer : les missions, les scènes et les records. */
    public static void oublier() { Sauvegarde.effacer("campagne."); }

    /* ---------- Une victoire ---------- */
    public static String duree(int s) { return s / 60 + ":" + String.format("%02d", s % 60); }
    /** Note la réussite d'une mission ; rend les records battus. */
    public static List<String> gagner(Mission m, int soins) {
        String id = m.id(), mode = m.hardcore ? "hardcore" : "normal";
        boolean avant = Caisse.cafeOuvert(), boxe = BoxeADeux.possible();
        Progres.auMoins("campagne." + id + "." + mode, 1);
        if (m.cafe && m.p.suivi.actif) Progres.auMoins("campagne." + id + ".cafe", 1);
        if (m.p.viesPerdues == 0) Progres.auMoins("campagne.parfaite." + id, 1);
        if (id.equals("c2m3") && soins == 0) Mission.exploit("terminusSansSoin", 1);
        if (m.finChapitre) Progres.auMoins("campagne.chapitre." + (int) m.d.nombre("chapitre"), 1);
        List<String> battus = m.p.suivi.actif ? record(m, mode) : List.of();
        Sauvegarde.sauver();
        if (!avant && Caisse.cafeOuvert()) Progres.annoncer("☕ Le café est arrivé : Monsieur Andrée ouvre sa réserve, dans la boutique !");
        if (!boxe && BoxeADeux.possible()) Progres.annoncer("🥊 Gégé te prête son ring : le mode Boxe est ouvert !");
        return battus;
    }
    public static String cleRecord(String id, Perso p, String mode, String quoi) { return "campagne.record." + id + (p == null ? "" : "." + p.name().toLowerCase()) + "." + mode + "." + quoi; }
    /** Le temps le plus court et le plus de vies restantes ; au choix, on annonce le record du perso. */
    private static List<String> record(Mission m, String mode) {
        List<String> battus = new ArrayList<>();
        int temps = (int) m.p.temps, vies = m.p.vies;
        boolean auChoix = m.d.a("persos");
        for (Perso q : auChoix ? new Perso[] { null, m.perso } : new Perso[] { null }) {
            String ct = cleRecord(m.id(), q, mode, "temps"), cv = cleRecord(m.id(), q, mode, "vies");
            int t = Progres.compte(ct), v = Progres.compte(cv);
            if (t > 0 && (q != null || !auChoix)) {
                if (temps < t) battus.add("temps (avant : " + duree(t) + ")");
                if (vies > v) battus.add("vies (avant : " + v + ")");
            }
            Sauvegarde.poser(ct, t > 0 ? Math.min(t, temps) : Math.max(1, temps));
            Sauvegarde.poser(cv, Math.max(v, vies));
        }
        return battus;
    }

    /* ---------- Lancer, revoir ---------- */
    /** Joue la mission, avec son intro la première fois ; perso : celui qu'on a choisi, ou null. */
    public static void lancer(Fenetre f, String id, Perso perso) {
        Donnees m = mission(id);
        if (Bebe.choisi()) {
            Bebe.lancer();
            Runnable jouer = () -> f.montrer(new EcranJeu(f, new Mission(m, perso(m), false, false, true)));
            EcranScene avant = Bebe.avant(f, id, jouer);
            if (avant == null) jouer.run(); else f.montrer(avant);
            return;
        }
        if (!introVue(id)) { f.montrer(new EcranScene(f, id, null, perso, () -> lancer(f, id, perso))); return; }
        if (m.a("persos") && perso == null) { f.montrer(new ChoixPersoMission(f, m)); return; }
        if (perso != null) Sauvegarde.ecrire("campagne.perso." + id, perso.name());
        f.montrer(new EcranJeu(f, new Mission(m, perso != null ? perso : perso(m), f.hardcore, Vertige.sousCafe())));
    }
    /** Le bouton CAMPAGNE : la toute première fois, on plonge dans l'histoire. */
    public static void ouvrir(Fenetre f) { if (commencee()) f.montrer(new EcranCampagne(f)); else lancer(f, "c1m1", null); }

    /** Le perso de la fin d'une mission au choix : le dernier choisi. */
    public static Perso dernierPerso(Donnees m) {
        String nom = Sauvegarde.lire("campagne.perso." + m.texte("id"), "");
        return persos(m).stream().filter(p -> p.name().equals(nom)).findFirst().orElse(perso(m));
    }
    /** La fin d'une mission dans cette difficulté : retrouvailles, débriefing, sortie, retour au camp et épilogue. */
    public static void revoirFin(Fenetre f, Donnees m, Perso perso, boolean hardcore, Runnable ensuite) {
        String id = m.texte("id");
        int chapitre = (int) m.nombre("chapitre");
        List<Dialogue.Replique> lignes = new ArrayList<>(Dialogue.Replique.toutes(m.de("brutus")));
        String qui = m.de("debriefQui").pour(perso.id).texte();
        if (m.a("debrief")) lignes.add(Dialogue.Replique.de(Orateur.de(qui.isEmpty() ? "sergent" : qui), m.de("debrief").pour(perso.id).mode(hardcore).texte()));
        lignes.addAll(Dialogue.Replique.toutes(m.de("sortie").pour(perso.id)));
        String scene = "epilogue" + chapitre;
        List<Dialogue.Replique> ep = derniere(m) ? epilogue(chapitre) : List.of(), retour = Dialogue.Replique.toutes(m.de("retour").pour(perso.id));
        if (!aScene(scene)) lignes.addAll(ep);
        if (lignes.getLast().bouton().isEmpty()) lignes.add(lignes.removeLast().bouton("Fin ▶"));
        Runnable dernier = !ep.isEmpty() && aScene(scene) ? () -> f.montrer(new EcranScene(f, scene, ep, perso, ensuite)) : ensuite;
        Runnable apres = retour.isEmpty() ? dernier : () -> f.montrer(new EcranScene(f, id + "retour", retour, perso, dernier));
        f.montrer(new EcranScene(f, id, lignes, perso, apres));
    }

    /* ---------- Les persos à débloquer ---------- */
    /** La mission à réussir pour débloquer ce perso : celle d'avant sa première mission à lui ; null pour le Soldat. */
    public static Donnees condition(Perso p) {
        if (p == Perso.SOLDAT) return null;
        for (int i = 1; i < MISSIONS.size(); i++) if (perso(MISSIONS.get(i)) == p && !MISSIONS.get(i).a("persos")) return MISSIONS.get(i - 1);
        return null;
    }
    public static boolean debloque(Perso p) { return gagne(p) || passee(condition(p).texte("id")); }
    /** Débloqué pour de vrai, pas seulement en regardant le Sergent jouer. */
    public static boolean gagne(Perso p) { return p == Perso.SOLDAT || Progres.liste("persosDebloques").contains(p.name().toLowerCase()); }
    public static void debloquerPersos(boolean annoncer) {
        for (Perso p : Perso.values()) {
            if (gagne(p) || !reussie(condition(p).texte("id"))) continue;
            boolean nouveau = !Bebe.dejaVu(condition(p).texte("id"));
            Progres.ajouter("persosDebloques", p.name().toLowerCase());
            if (annoncer && nouveau) annoncer(p);
        }
        Sauvegarde.sauver();
        if (annoncer) Progres.verifierSucces();
    }
    static void annoncer(Perso p) {
        Progres.annoncer("🔓 Nouveau personnage débloqué : " + p.nom + " !");
        for (Langue l : Langue.TOUTES) if (p.id.equals(l.perso)) Progres.annoncer("💬 Nouvelle langue dans les options : " + l.nom);
    }
    /** Une sauvegarde d'avant le déblocage garde les persos déjà joués. */
    public static void migrer() {
        if (Progres.compte("deblocageMigre") == 0) {
            for (Perso p : Perso.values()) if (Progres.liste("persosJoues").contains(p.name().toLowerCase()) || Progres.compte(p, "parties") > 0 || Defi.reussis(p) > 0) Progres.ajouter("persosDebloques", p.name().toLowerCase());
            Sauvegarde.poser("deblocageMigre", 1);
        }
        debloquerPersos(false);
    }

    private Campagne() { }
}
