package jeu.campagne;

import java.util.List;
import jeu.Fenetre;
import jeu.base.Donnees;
import jeu.base.Images;
import jeu.boxe.BoxeADeux;
import jeu.partie.Dialogue;
import jeu.partie.Orateur;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.persos.Tenue;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** La difficulté « Bébé » de la campagne : on ne joue pas, on regarde. Le Sergent fait tout, et raconte sa version de l'histoire.
 *  Elle ouvre la suite, les persos et les modes, mais ne donne ni succès, ni crânes, ni tenues, ni records. */
public final class Bebe {
    private static final Donnees RECIT = Donnees.lire("campagne/bebe");
    public static final List<Dialogue.Replique> COMMANDES = Dialogue.Replique.toutes(RECIT.de("commandes"));   // quand on touche aux commandes
    private static final String SCENE = "bebe.", APRES = SCENE + "apres.", FIN = SCENE + "fin";

    /* ---------- Le choix ---------- */
    public static boolean choisi() { return Progres.compte("campagne.choixBebe") > 0 && !Vertige.sousCafe(); }
    public static void choisir(boolean oui) { Sauvegarde.poser("campagne.choixBebe", oui ? 1 : 0); Sauvegarde.sauver(); }

    /** On a déjà commencé l'histoire du Sergent. */
    static boolean lancee() { return Progres.compte("campagne.bebeLancee") > 0; }
    static void lancer() { Sauvegarde.poser("campagne.bebeLancee", 1); Sauvegarde.sauver(); }

    /* ---------- La progression ---------- */
    private static String cle(String id) { return "campagne." + id + ".bebe"; }
    /** Seulement regardée : le biberon reste dans la liste jusqu'à une vraie victoire. */
    public static boolean regardee(String id) { return Progres.compte(cle(id)) > 0 && !Campagne.reussie(id); }
    /** Regardée un jour, même si elle a été gagnée depuis. */
    public static boolean dejaVu(String id) { return Progres.compte(cle(id)) > 0; }
    /** Le Sergent a gagné : la suite s'ouvre, et rien d'autre. */
    public static void gagner(String id) {
        if (Campagne.reussie(id)) {   // rien à ouvrir : on note seulement qu'on l'a vu faire, pour revoir ses scènes
            Sauvegarde.poser(cle(id), 1);
            Sauvegarde.sauver();
            return;
        }
        boolean boxe = BoxeADeux.possible();
        List<Perso> avant = java.util.Arrays.stream(Perso.values()).filter(Campagne::debloque).toList();
        Sauvegarde.poser(cle(id), 1);
        Sauvegarde.sauver();
        for (Perso p : Perso.values()) if (!avant.contains(p) && Campagne.debloque(p)) Campagne.annoncer(p);
        if (!boxe && BoxeADeux.possible()) Progres.annoncer("🥊 Gégé te prête son ring : le mode Boxe est ouvert !");
    }

    /* ---------- Le récit ---------- */
    public static Donnees recit(String id) { return RECIT.de("missions").de(id); }
    static boolean estScene(String id) { return id.startsWith(SCENE); }
    /** Une scène d'après la mission. */
    static boolean estOutro(String id) { return id.equals(FIN) || id.startsWith(APRES); }
    /** Au coin du feu : ce qu'il raconte avant ou après la mission, ou la toute fin. */
    static Donnees scene(String id) {
        if (id.equals(FIN)) return RECIT.de("fin");
        boolean apres = estOutro(id);
        Donnees m = recit(id.substring((apres ? APRES : SCENE).length()));
        Donnees lignes = m.de(apres ? "apres" : m.a("avant") ? "avant" : "debut");   // (sur le ring, il raconte juste avant le combat)
        return RECIT.de("scene").avec(m.de("scene")).avec(new Donnees(java.util.Map.of("lignes", lignes.valeur())));
    }
    /** Celle d'avant la mission ; null si cette mission commence sans scène. */
    public static EcranScene avant(Fenetre f, String id, Runnable ensuite) { return recit(id).a("avant") ? new EcranScene(f, SCENE + id, null, null, ensuite) : null; }
    /** Depuis la liste : ce qu'il raconte au début… */
    public static EcranScene revoirIntro(Fenetre f, String id, Runnable ensuite) { return new EcranScene(f, SCENE + id, null, null, ensuite); }
    /** … et après sa victoire, suivi de la toute fin pour la dernière. */
    public static EcranScene revoirOutro(Fenetre f, String id, Runnable ensuite) {
        boolean derniere = Campagne.suivante(Campagne.mission(id)) == null;
        return new EcranScene(f, APRES + id, null, null, derniere ? () -> f.montrer(fin(f, ensuite)) : ensuite);
    }
    public static EcranScene fin(Fenetre f, Runnable ensuite) { return new EcranScene(f, FIN, null, null, ensuite); }

    /** Le Sergent prend l'arme de la mission. */
    public static Tenue.Sprites sprites(Perso p, String id) {
        boolean pyjama = recit(id).a("pyjama");
        String d = "campagne/sergent" + (pyjama ? "-pyjama" : "") + "/armes/" + (pyjama ? "fusil" : switch (p) { case SOLDAT -> "fusil"; case BRUTUS -> "pompe"; case MIRA -> "grenade"; case LASSIE -> "electrique"; }) + "/";
        return new Tenue.Sprites(Images.une(d + "arret"), Images.une(d + "tir"), Images.serie(d + "marche", 8));
    }
    static Orateur orateur(String id) { return recit(id).a("pyjama") ? Orateur.SERGENT_PYJAMA : Orateur.SERGENT; }

    private Bebe() { }
}
