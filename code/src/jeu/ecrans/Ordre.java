package jeu.ecrans;

import java.util.*;
import java.util.function.BiFunction;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.boutique.Caisse;
import jeu.boutique.EcranCaisses;
import jeu.boxe.BoxeADeux;
import jeu.boxe.CombatSergent;
import jeu.camp.Horloge;
import jeu.camp.Visite;
import jeu.campagne.Campagne;
import jeu.campagne.EcranScene;
import jeu.campagne.Mission;
import jeu.modes.BossALaChaine;
import jeu.modes.Cauchemar;
import jeu.modes.Duo;
import jeu.modes.Relais;
import jeu.modes.SurMesure;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.partie.Partie;
import jeu.partie.Surprises;
import jeu.partie.Triche;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.persos.Rarete;
import jeu.persos.Tenue;
import jeu.progression.Fiche;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;
import jeu.progression.Succes;

/** Une commande de la console de triche. En ajouter une ligne dans LISTE suffit : elle apparaît toute seule à l'écran.
 *  « faire » rend le message à afficher, ou lance Refus. Une commande « libre » n'est pas une triche : elle ne fait
 *  que montrer quelque chose, ou compliquer le jeu. Sans « faire », c'est un titre. */
public record Ordre(String nom, String args, String description, boolean libre, BiFunction<Console, String[], String> faire) {
    static final class Refus extends RuntimeException { Refus(String message) { super(message); } }
    private static Refus non(String message) { return new Refus(message); }
    private static Ordre titre(String t) { return new Ordre(t, "", "", true, null); }
    private static Ordre triche(String nom, String args, String d, BiFunction<Console, String[], String> faire) { return new Ordre(nom, args, d, false, faire); }
    private static Ordre libre(String nom, String args, String d, BiFunction<Console, String[], String> faire) { return new Ordre(nom, args, d, true, faire); }

    /* ---------- Lire ce qui a été tapé ---------- */
    private static String mot(String[] a) { return a.length > 0 ? a[0] : null; }
    private static int combien(String t, int defaut, int max) {
        if (t == null) return defaut;
        try { long n = Long.parseLong(t); if (n >= 1) return (int) Math.min(n, max); } catch (NumberFormatException e) { /* refusé juste après */ }
        throw non("« " + t + " » : il faut un nombre entier, à partir de 1.");
    }
    private static Perso perso(String t) {
        if (t != null) for (Perso p : Perso.values()) if (p.name().equalsIgnoreCase(t)) return p;
        throw non("Au choix : soldat, brutus, mira, lassie.");
    }
    private static List<Espece> especes(boolean boss) { return Arrays.stream(Espece.values()).filter(e -> e.estBoss() == boss && e != Espece.TOMBE).toList(); }
    private static String noms(boolean boss) { return String.join(", ", especes(boss).stream().map(Espece::id).toList()); }
    /** Un monstre par son nom de commande (« emeute ») ou celui du bestiaire (« Anti-émeute »). */
    private static Espece monstre(String t, boolean boss) {
        for (Espece e : especes(boss)) if (e.id().equals(t) || Console.simplifier(e.nom).replaceFirst("^(le |la |l')", "").equals(t)) return e;
        throw non("Au choix : " + noms(boss) + ".");
    }
    private static final List<String> DECORS = List.of("desert", "ville", "metro", "entrainement", "arene", "caserne", "pont", "lotissement", "bouchon", "casse", "mine", "prefecture", "entrepot", "gala");
    private static final int MISSIONS = Campagne.MISSIONS.size();
    private static String mission(int n) { return "c" + (n / 5 + 1) + "m" + (n % 5 + 1); }
    private static void reussir(int combien) { for (int n = 0; n < combien; n++) Progres.auMoins("campagne." + mission(n) + ".normal", 1); }

    /* ---------- Ce qu'on peut faire, et quand ---------- */
    private static Partie partie(Console c) {
        if (c.jeu() == null) throw non("Il faut être dans une partie.");
        Partie p = c.jeu().partie();
        if (p.enMission() && p.scenario.termine()) throw non("La mission est déjà finie.");
        p.suivi.actif = false;   // elle ne comptera pas
        return p;
    }
    /** Une partie où l'on tire : pas une mission de la campagne, qui a ses propres règles. */
    private static Partie horsCampagne(Console c) {
        if (c.jeu() != null && c.jeu().partie().enMission()) throw non("Pas dans une mission de la campagne.");
        return partie(c);
    }
    private static Partie terrain(Console c) {
        if (c.jeu() != null && c.jeu().partie().regle().toutSeule()) throw non("Pas pendant le combat de boxe.");
        return partie(c);
    }
    private static Donnees mission(String t) {
        String id = t == null ? "" : t.replaceAll("^c?(\\d)[ .-]?m?(\\d)$", "c$1m$2");
        return Campagne.MISSIONS.stream().filter(m -> m.texte("id").equals(id)).findFirst().orElseThrow(() -> non("Quelle mission ? Par exemple : c3m2."));
    }
    /** Ce perso, s'il peut jouer cette mission. */
    private static Perso pour(Donnees m, String t) {
        if (t == null) return null;
        Perso q = perso(t);
        if (!(m.a("persos") ? Campagne.persos(m).contains(q) : Campagne.perso(m) == q)) throw non("Cette mission ne se joue pas avec ce perso.");
        return q;
    }
    private static void persos() { for (Perso q : Perso.values()) Progres.ajouter("persosDebloques", q.name().toLowerCase()); }
    private static void pasSousCafe() { if (Vertige.sousCafe()) throw non("Tu es sous café : demande l'antidote à Monsieur Andrée."); }
    private static void auMenu(Console c) { if (c.jeu() != null) throw non("Reviens d'abord au menu."); }
    private static String bascule(String nom, boolean oui) { return nom + " : " + (oui ? "oui" : "non") + "."; }
    private static int niveau(String t, int actuel) {
        if (t == null) return actuel > 0 ? 0 : Vertige.MAX;
        if (!t.matches("[1-3]")) throw non("De 1 à 3.");
        return Integer.parseInt(t);
    }
    /** Géants, minis, ou de nouveau normaux si on redemande la même taille (aussi pour ceux déjà là). */
    private static String tailler(Console c, double facteur, String message) {
        Triche.taille = Triche.taille == facteur ? 1 : facteur;
        retailler(c);
        return Triche.taille == 1 ? "Taille normale." : message;
    }
    /** Remet ceux déjà là à la taille du moment. */
    private static void retailler(Console c) { if (c.jeu() != null) for (Monstre z : c.jeu().partie().monstres) if (!z.espece.estBoss()) z.tailler(c.jeu().partie().facteur(z)); }
    private static boolean fini(Partie p) { return p.scenario != null && p.scenario.termine(); }
    private static void toutTuer(Partie p, Monstre sauf) { for (Monstre z : List.copyOf(p.monstres)) if (z != sauf && !fini(p)) p.toucher(z, 1e6, p.tirs.nouveauTir()); }

    private static void tenues() { for (Tenue t : Tenue.LISTE) for (Perso p : t.perso() != null ? new Perso[] { t.perso() } : Perso.values()) Progres.ajouter("tenues", t.cle(p)); }
    private static void bestiaire() { for (Fiche f : Fiche.LISTE) Progres.ajouter("bestiaire", f.espece().id()); }
    private static void succes() { for (Succes s : Succes.LISTE) if (!s.cache()) Progres.ajouter("succes", s.id()); }

    public static final List<Ordre> LISTE = List.of(
        titre("Progression"),
        triche("debloquer", "", "Tout débloquer d'un coup : campagne, persos, tenues, bestiaire, succès, 100 000 💀 et 1 000 grains", (c, a) -> {
            succes(); reussir(MISSIONS); persos(); tenues(); bestiaire(); Progres.plus("cranes", 100000); Progres.plus("grains", 1000); return "Tout est débloqué."; }),
        triche("cranes", "[nombre]", "Des crânes pour la boutique (10 000 sans nombre)", (c, a) -> { Progres.plus("cranes", combien(mot(a), 10000, 100_000_000)); return "Tu as " + EcranStats.nombre(Progres.compte("cranes")) + " 💀."; }),
        triche("grains", "[nombre]", "Des grains de café (500 sans nombre)", (c, a) -> { Progres.plus("grains", combien(mot(a), 500, 100_000_000)); return "Tu as " + EcranStats.nombre(Progres.compte("grains")) + " grains."; }),
        triche("persos", "", "Débloquer les quatre personnages", (c, a) -> { persos(); return "Tous les personnages sont là."; }),
        triche("tenues", "", "Avoir toutes les tenues", (c, a) -> { tenues(); return "Le vestiaire est plein."; }),
        triche("bestiaire", "", "Découvrir tous les monstres", (c, a) -> { bestiaire(); return "Le bestiaire est complet."; }),
        triche("succes", "", "Débloquer tous les succès (sans leurs 💀)", (c, a) -> { succes(); return "Tous les succès sont débloqués."; }),
        triche("campagne", "[mission]", "Ouvrir la campagne jusqu'à une mission (c3m2), ou en entier ; « campagne zero » la recommence du début", (c, a) -> {
            if (a.length == 0) { reussir(MISSIONS); return "Toute la campagne est réussie."; }
            if (a[0].equals("zero") || a[0].equals("0")) { auMenu(c); Campagne.oublier(); return "La campagne est à recommencer. Tes persos et tes tenues restent là."; }
            Donnees m = mission(a[0]);
            reussir(Campagne.MISSIONS.indexOf(m));
            return "La campagne est ouverte jusqu'à " + m.texte("id") + "."; }),
        triche("restaurer", "", "Retrouver la progression d'avant la première triche", (c, a) -> {
            auMenu(c);
            if (!Sauvegarde.annulerTriches()) throw non("Rien à annuler.");
            c.f.relire();
            return "C'est comme si rien ne s'était passé."; }),

        titre("Aller quelque part"),
        triche("mission", "[mission] [perso]", "Lancer une mission, même verrouillée, dans la difficulté du menu. Par exemple : mission c3m2", (c, a) -> {
            Donnees m = mission(mot(a));
            Perso q = pour(m, a.length > 1 ? a[1] : null);
            c.partir(() -> Campagne.lancer(c.f, m.texte("id"), q));
            return ""; }),
        triche("scene", "[mission] [fin] [perso]", "Voir l'intro d'une mission sans la jouer, ou sa fin. Par exemple : scene c1m2, ou scene c1m2 fin", (c, a) -> {
            Donnees m = mission(mot(a));
            List<String> reste = List.of(a).subList(1, a.length);
            Perso q = pour(m, reste.stream().filter(t -> !t.equals("fin")).findFirst().orElse(null));
            Runnable ensuite = () -> c.f.montrer(Campagne.commencee() ? new EcranCampagne(c.f) : new MenuPrincipal(c.f));
            c.partir(() -> { if (reste.contains("fin")) Campagne.revoirFin(c.f, m, q != null ? q : m.a("persos") ? Campagne.dernierPerso(m) : Campagne.perso(m), c.f.hardcore, ensuite);
                else c.f.montrer(new EcranScene(c.f, m.texte("id"), null, q, ensuite)); });
            return ""; }),
        triche("vague", "[numéro]", "Aller à une vague (lance le mode Vagues s'il le faut). Par exemple : vague 10", (c, a) -> {
            int n = combien(mot(a), 10, 999);
            if (c.jeu() == null || c.jeu().partie().vagues == null) c.lancer(true); else c.jeu().repartir();
            partie(c).vagues.aller(n);
            return ""; }),

        titre("Pendant la partie"),
        triche("invincible", "", "Ne plus perdre de vie (à refaire pour arrêter)", (c, a) -> bascule("Invincible", Triche.invincible = !Triche.invincible)),
        triche("pouvoir", "", "Le pouvoir spécial toujours prêt (à refaire pour arrêter)", (c, a) -> bascule("Pouvoir infini", Triche.pouvoir = !Triche.pouvoir)),
        triche("vies", "[nombre]", "Des vies en plus (10 sans nombre)", (c, a) -> { int n = combien(mot(a), 10, 9999); Partie p = partie(c); p.vies += n; return p.vies + " vies."; }),
        triche("score", "[nombre]", "Des points en plus (5 000 sans nombre)", (c, a) -> { int n = combien(mot(a), 5000, 10_000_000); Partie p = partie(c); p.score += n; return EcranStats.nombre(p.score) + " points."; }),
        triche("zombie", "[monstre] [nombre]", "Faire venir un monstre : " + noms(false), (c, a) -> {
            Espece e = monstre(mot(a), false);
            int n = combien(a.length > 1 ? a[1] : null, 1, 50);
            Partie p = terrain(c);
            for (int k = 0; k < n; k++) p.ajouter(e);
            return n + " × " + e.id() + " en approche."; }),
        triche("boss", "[nom]", "Faire venir un boss : " + noms(true) + " (sans nom : le Mastodonte)", (c, a) -> {
            Espece e = a.length == 0 ? Espece.MASTODONTE : monstre(a[0], true);
            Partie p = horsCampagne(c);
            if (p.boss != null) throw non("Il y a déjà un boss.");
            p.faireVenirBoss(e);
            return "Il arrive."; }),
        triche("tuer", "", "Tuer tout ce qui est à l'écran", (c, a) -> {
            Partie p = terrain(c);
            c.jeu().repartir();
            // Plusieurs passages : un bouclier encaisse d'abord, le Pourri se relève en Rampant…
            for (int k = 0; k < 40 && !p.monstres.isEmpty() && !fini(p); k++) toutTuer(p, null);
            return ""; }),
        triche("gagner", "", "Réussir tout de suite la mission en cours", (c, a) -> {
            if (!(partie(c).scenario instanceof Mission m)) throw non("Seulement dans une mission de la campagne.");
            c.jeu().repartir();
            m.dialogue.fermer();
            m.terminer(true);
            return ""; }),
        triche("avancer", "[secondes]", "Avancer d'un coup en tuant tout ce qui arrive (30 sans nombre) ; s'arrête à un boss", (c, a) -> {
            int n = combien(mot(a), 30, 600);
            Partie p = terrain(c);
            if (p.boss != null) throw non("Pas pendant un boss.");
            c.jeu().repartir();
            boolean avant = Triche.invincible;
            double debut = p.temps;
            Son.muet = Triche.invincible = true;
            try { while (p.temps - debut < n && p.enCours && p.boss == null && !fini(p) && (p.vagues == null || !p.vagues.boutique)) {
                if (p.dialogue != null && p.dialogue.ouvert()) p.dialogue.toutPasser();
                // Ce que la mission attend du perso : avancer, se mettre au bon endroit, poser ses charges
                p.joueur.avancer = true;
                if (!Double.isNaN(p.regle().cible())) p.joueur.y = Monde.borner(p.regle().cible(), Monde.Y_MIN, Monde.Y_MAX);
                if (p.regle().special() != null) p.pouvoir.activer();
                p.maj(Partie.DT_MAX);
                if (!fini(p)) toutTuer(p, p.boss);
            } }
            finally { Son.muet = false; Triche.invincible = avant; p.joueur.avancer = false; }
            if (!fini(p)) p.bandeau("+ " + Math.round(p.temps - debut) + " s");
            return ""; }),
        triche("perdre", "", "Échouer tout de suite : la mission, ou la partie", (c, a) -> {
            Partie p = partie(c);
            c.jeu().repartir();
            if (p.scenario instanceof Cauchemar q) q.leverLeJour();
            else if (p.scenario instanceof Mission m) { m.dialogue.fermer(); m.terminer(false); } else { p.vies = 0; p.enCours = false; }
            return ""; }),
        triche("jouer", "[perso]", "Changer de perso en pleine partie (Classique et Vagues) : soldat, brutus, mira, lassie", (c, a) -> {
            Perso q = perso(mot(a));
            Partie p = horsCampagne(c);
            if (p.scenario instanceof Relais) throw non("Pas pendant un relais : l'équipe est déjà choisie.");
            if (p.scenario instanceof Duo) throw non("Pas à deux : choisissez vos persos avant la partie.");
            if (p.scenario instanceof Cauchemar) throw non("Seulement en Classique et en Vagues.");
            p.joueur.changer(q);
            p.pouvoir.vider();
            return "Perso : " + q.nom + "."; }),
        triche("nuit", "", "Faire tomber la nuit, ou lever le jour (Classique et Vagues)", (c, a) -> {
            Partie p = horsCampagne(c);
            if (p.boss != null && p.vagues == null) throw non("Pas pendant un boss : le jour se relèverait aussitôt.");
            c.jeu().repartir();
            p.nuit.basculer();
            return ""; }),
        triche("orage", "", "Faire éclater l'orage (Classique)", (c, a) -> {
            Partie p = horsCampagne(c);
            if (!p.tempete.lancer()) throw non("Seulement en Classique, de jour et sans boss.");
            c.jeu().repartir();
            return ""; }),
        triche("objets", "", "Les quatre objets du mode Vagues", (c, a) -> {
            Partie p = partie(c);
            if (p.vagues == null) throw non("Seulement en mode Vagues.");
            p.vagues.toutDonner();
            return "Gilet, trousse, munitions et barricade."; }),
        triche("surprise", "[nom]", "Un événement surprise du mode Vagues : train, caisse, brouillard", (c, a) -> {
            Surprises.Sorte s = Arrays.stream(Surprises.Sorte.values()).filter(x -> x.name().equalsIgnoreCase(mot(a))).findFirst().orElseThrow(() -> non("Au choix : train, caisse, brouillard."));
            Partie p = partie(c);
            if (p.surprises == null || p.vagues == null && s != Surprises.Sorte.TRAIN) throw non("Seulement en mode Vagues.");
            if (!p.surprises.lancer(s)) throw non("Pas de voie libre ici : il faut des rails, sans barricade dessus.");
            c.jeu().repartir();
            return ""; }),
        triche("espece", "[monstre]", "Une seule espèce de monstre vient (sans nom : tout le monde). Par exemple : espece tank", (c, a) -> {
            Triche.seul = a.length == 0 ? null : monstre(a[0], false);
            return Triche.seul == null ? "Tout le monde revient." : "Seulement : " + Triche.seul.id() + "."; }),

        titre("Régler le jeu"),
        libre("stop", "", "Arrêter d'un coup toutes les commandes qui durent", (c, a) -> {
            Triche.toutArreter();
            retailler(c);
            return Vertige.sousCafe() ? "Tout est redevenu normal, sauf le café : seul Monsieur Andrée a l'antidote." : "Tout est redevenu normal."; }),
        libre("difficulte", "[normal ou hardcore]", "Changer de difficulté ; la partie en cours recommence dedans", (c, a) -> {
            if (a.length > 0 && !List.of("normal", "hardcore").contains(a[0])) throw non("Au choix : normal, hardcore.");
            pasSousCafe();
            c.f.difficulte(a.length > 0 ? a[0].equals("hardcore") : !c.f.hardcore);
            if (c.jeu() != null && c.jeu().partie().scenario instanceof Mission m) c.partir(() -> Campagne.lancer(c.f, m.id(), m.perso));
            else if (c.jeu() != null && c.jeu().partie().scenario instanceof BossALaChaine) c.partir(() -> c.f.montrer(new EcranJeu(c.f, new BossALaChaine(c.f.perso, c.f.hardcore, false))));
            else if (c.jeu() != null && c.jeu().partie().scenario instanceof Relais r) c.partir(() -> c.f.montrer(new EcranJeu(c.f, new Relais(r.equipe(), c.f.hardcore, false))));
            else if (c.jeu() != null && c.jeu().partie().scenario instanceof Duo d) c.partir(() -> c.f.montrer(new EcranJeu(c.f, d.avec(c.f.hardcore))));
            else if (c.jeu() != null && c.jeu().partie().scenario instanceof Cauchemar q) c.partir(() -> c.f.montrer(new EcranJeu(c.f, q.avec(c.f.hardcore))));
            else if (c.jeu() != null && c.jeu().partie().scenario instanceof SurMesure) c.partir(() -> c.f.montrer(new EcranJeu(c.f, new SurMesure(c.f.perso, c.f.hardcore, false))));
            else if (c.jeu() != null) c.lancer(c.jeu().partie().vagues != null);
            return "Difficulté : " + c.f.regles() + "."; }),
        triche("vitesse", "[nombre]", "Accélérer ou ralentir le jeu, de 0.1 à 10 (1 ou rien : normal)", (c, a) -> {
            double v = -1;
            try { v = a.length == 0 ? 1 : Double.parseDouble(a[0].replace(',', '.')); } catch (NumberFormatException e) { /* refusé juste après */ }
            if (!(v >= 0.1 && v <= 10)) throw non("De 0.1 à 10.");
            Triche.vitesse = v;
            return v == 1 ? "Vitesse normale." : "Vitesse " + Triche.fois() + "."; }),
        triche("geler", "", "Figer les monstres sur place (à refaire pour arrêter)", (c, a) -> bascule("Monstres figés", Triche.gel = !Triche.gel)),
        libre("infos", "", "Afficher les images par seconde, les monstres, le temps et la position du perso", (c, a) -> "Infos : " + ((Triche.infos = !Triche.infos) ? "affichées" : "cachées") + "."),

        titre("Voir et entendre"),
        libre("contacts", "", "Montrer les contacts. Vert : ton perso ; rouge : ce qui te touche ; jaune : où tirer ; blanc : tes tirs", (c, a) -> "Contacts : " + ((Triche.contacts = !Triche.contacts) ? "affichés" : "cachés") + "."),
        libre("decor", "[lieu]", "Changer le décor (sans nom : le vrai) : " + String.join(", ", DECORS), (c, a) -> {
            if (a.length > 0 && !DECORS.contains(a[0])) throw non("Au choix : " + String.join(", ", DECORS) + ".");
            Triche.decor = mot(a);
            return a.length > 0 ? "Décor : " + a[0] + "." : "Le vrai décor est de retour."; }),
        libre("camp", "[étape]", "Montrer le camp du menu à une étape, de 0 à 5 (sans nombre : la vraie)", (c, a) -> {
            if (a.length > 0 && !a[0].matches("[0-5]")) throw non("De 0 à 5.");
            Triche.camp = a.length == 0 ? -1 : Integer.parseInt(a[0]);
            return a.length == 0 ? "Le camp est comme dans ta campagne." : "Camp à l'étape " + a[0] + " : ferme la console pour le voir au menu."; }),
        libre("heure", "[heure]", "Mettre le camp à une heure, de 0 à 23 (sans nombre : la vraie)", (c, a) -> {
            if (a.length > 0 && !a[0].matches("1?\\d|2[0-3]")) throw non("De 0 à 23.");
            Horloge.heure = a.length == 0 ? -1 : Integer.parseInt(a[0]);
            return a.length == 0 ? "Le camp est à l'heure." : "Il est " + a[0] + " h au camp."; }),
        libre("date", "[jour/mois]", "Mettre le camp à une date (sans date : la vraie). Par exemple : date 25/12", (c, a) -> {
            try { Horloge.jour = a.length == 0 ? null : java.time.MonthDay.of(Integer.parseInt(a[0].split("/")[1]), Integer.parseInt(a[0].split("/")[0])); }
            catch (RuntimeException e) { throw non("Par exemple : date 25/12."); }
            return a.length == 0 ? "Le camp est à la bonne date." : "Au camp, on est le " + a[0] + "."; }),
        libre("visite", "[nom]", "Choisir qui l'on surprend dans sa tente (sans nom : au hasard)", (c, a) -> {
            Visite v = a.length == 0 ? null : Visite.LISTE.stream().filter(q -> q.id().equalsIgnoreCase(a[0])).findFirst().orElseThrow(() -> non("Au choix : " + String.join(", ", Visite.LISTE.stream().map(Visite::id).toList()) + "."));
            Visite.forcee = v == null ? null : v.id();
            return v == null ? "Les visites se font au hasard." : v.tente().titre + " : va voir."; }),
        libre("son", "[bruitage]", "Jouer un bruitage (sans nom : la liste)", (c, a) -> {
            String nom = Son.noms().stream().filter(n -> n.equalsIgnoreCase(mot(a))).findFirst().orElseThrow(() -> non("Au choix : " + String.join(", ", Son.noms()) + "."));
            if (!Son.actif) throw non("Le son est coupé dans les options.");
            Son.effet(nom);
            return "♪ " + nom; }),
        triche("caisse", "[rang]", "Ouvrir une caisse gratuite d'un rang choisi : commun, rare, epique, legendaire, mythique, unique", (c, a) -> {
            Rarete r = Arrays.stream(Rarete.values()).filter(x -> x.name().equalsIgnoreCase(mot(a))).findFirst().orElseThrow(() -> non("Au choix : commun, rare, epique, legendaire, mythique, unique."));
            auMenu(c);
            if (r == Rarete.UNIQUE && !Caisse.chances().containsKey(r)) throw non("Tu as déjà toutes les tenues uniques.");
            Progres.plus("cranes", Caisse.PRIX);   // (offerte)
            Triche.rarete = r;
            EcranCaisses e = new EcranCaisses(c.f);
            c.f.montrer(e);
            e.ouvrir(1);
            return ""; }),

        titre("Pour rire"),
        libre("disco", "[1 à 3]", "Des lumières de toutes les couleurs (niveau 3 sans nombre ; à refaire pour arrêter)", (c, a) -> {
            int n = niveau(mot(a), Vertige.disco);
            pasSousCafe();
            return new String[] { "La fête est finie.", "On tamise.", "Que la fête commence.", "Montez le son !" }[Vertige.disco = n]; }),
        triche("danseur", "", "Faire venir le Danseur", (c, a) -> { partie(c).ajouter(Espece.DANSEUR); return "Regarde bien ses pieds."; }),
        libre("cafe", "", "Boire le café bizarre de Monsieur Andrée, ou son antidote (hors partie)", (c, a) -> {
            auMenu(c);
            Sauvegarde.ecrire("sousCafe", !Vertige.sousCafe());
            return Vertige.sousCafe() ? "Tu es sous café." : "L'antidote fait effet."; }),
        libre("ivre", "[1 à 3]", "Le terrain ondule et le perso glisse (niveau 3 sans nombre ; à refaire pour arrêter)", (c, a) -> {
            int n = niveau(mot(a), Vertige.ivresse);
            pasSousCafe();
            return new String[] { "Tu as dessaoulé.", "Un petit verre.", "Tu tiens debout ?", "C'est lequel, le vrai zombie ?" }[Vertige.ivresse = n]; }),
        libre("inverse", "", "Haut et bas échangés (à refaire pour arrêter)", (c, a) -> bascule("Commandes inversées", Triche.inverse = !Triche.inverse)),
        libre("moonwalk", "", "Les monstres marchent à reculons (à refaire pour arrêter)", (c, a) -> bascule("Moonwalk", Triche.moonwalk = !Triche.moonwalk)),
        triche("geant", "", "Des monstres géants (à refaire pour arrêter ; pas les boss)", (c, a) -> tailler(c, 1.8, "Ils ont bien mangé.")),
        triche("mini", "", "Des monstres minuscules (à refaire pour arrêter ; pas les boss)", (c, a) -> tailler(c, 0.5, "Vise bien.")),
        triche("chiens", "[nombre]", "Il pleut des Chiens (20 sans nombre)", (c, a) -> { int n = combien(mot(a), 20, 100); Partie p = partie(c); c.jeu().repartir(); p.pluie.tomber(n); return ""; })
    );
    // Les noms d'avant marchent encore
    private static final Map<String, String> ANCIENS = Map.of("tout", "debloquer", "annuler", "restaurer", "sauter", "avancer", "perso", "jouer", "seul", "espece", "normal", "stop", "zones", "contacts", "pluie", "chiens");
    /** Celles qu'on ne montre pas dans la liste. */
    private static final List<Ordre> CACHEES = List.of(
        triche("sergent", "[battu]", "", (c, a) -> {
            if (a.length > 0) { if (!a[0].equals("battu")) throw non("Au choix : sergent, ou sergent battu."); CombatSergent.debloquer(); return "Il dit qu'il a glissé."; }
            c.partir(() -> c.f.montrer(new EcranJeu(c.f, new CombatSergent(BoxeADeux.boxeurs(true).getFirst(), true, true))));
            return ""; }));
    public static Ordre trouver(String nom) {
        String n = ANCIENS.getOrDefault(nom, nom);
        return java.util.stream.Stream.concat(LISTE.stream(), CACHEES.stream()).filter(o -> o.faire != null && o.nom.equals(n)).findFirst().orElse(null);
    }
}
