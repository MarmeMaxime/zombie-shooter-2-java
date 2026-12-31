package jeu.partie;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.*;
import java.util.function.DoubleConsumer;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.persos.Joueur;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Le mode Vagues : des groupes, un assaut final, un boss toutes les 5 vagues et une boutique entre deux. */
public final class Vagues {
    private record Special(Espece espece, int premiere, double parVague, int max, boolean hardcoreSeul) { }
    private static final Special[] SPECIAUX = {
        new Special(Espece.TANK, 2, 0.5, 6, false), new Special(Espece.JOGGEUR, 3, 0.4, 5, false), new Special(Espece.EMEUTE, 4, 0.35, 4, false),
        new Special(Espece.PONDEUSE, 5, 0.35, 4, false), new Special(Espece.INFIRMIER, 6, 0.25, 3, false), new Special(Espece.MAGICALGIRL, 3, 0.4, 5, true),
        new Special(Espece.BOXEUR, 7, 0.3, 4, true), new Special(Espece.POURRI, 2, 0.4, 5, false), new Special(Espece.PROMENEUR, 4, 0.3, 3, false),
        new Special(Espece.CHANTEUSE, 6, 0.25, 2, true), new Special(Espece.MINEUR, 5, 0.3, 3, false), new Special(Espece.EMEUTIER, 4, 0.35, 4, false),
        new Special(Espece.GUETTEUR, 6, 0.2, 2, false), new Special(Espece.ARCHIVISTE, 11, 0.2, 4, false)   // (lui, seulement au métro)
    };
    private record Theme(String nom, int premiere, double nombre, double rythme, boolean nuit, boolean hardcoreSeul, Map<Espece, Double> parts) { }
    private static final Theme[] THEMES = {
        new Theme("LA HORDE", 2, 1.5, 0.7, false, false, Map.of()),
        new Theme("LE FOOTING", 4, 0.9, 1, false, false, Map.of(Espece.JOGGEUR, 0.4)),
        new Theme("L'ÉMEUTE", 4, 0.8, 1, false, false, Map.of(Espece.EMEUTE, 0.15, Espece.EMEUTIER, 0.3)),
        new Theme("LES REVENANTS", 4, 0.85, 1, true, false, Map.of(Espece.POURRI, 0.5)),
        new Theme("LE CHANTIER", 7, 0.8, 1, false, false, Map.of(Espece.MINEUR, 0.25, Espece.TANK, 0.15)),
        new Theme("LA COUVÉE", 7, 0.75, 1, false, false, Map.of(Espece.PONDEUSE, 0.25, Espece.INFIRMIER, 0.1)),
        new Theme("LE CHENIL", 7, 0.75, 1, false, false, Map.of(Espece.PROMENEUR, 0.3)),
        new Theme("LE GALA", 9, 0.8, 1, false, true, Map.of(Espece.MAGICALGIRL, 0.25, Espece.BOXEUR, 0.15, Espece.CHANTEUSE, 0.06))
    };
    private static final class Groupe { final Deque<Espece> liste = new ArrayDeque<>(); boolean assaut, annonce; }
    private record Plan(int n, List<Theme> themes, boolean boss, boolean nuit, double rythme, Deque<Groupe> groupes) {
        String annonce() {
            List<String> l = new ArrayList<>();
            if (boss) l.add("BOSS");
            if (!themes.isEmpty()) l.add(String.join(" + ", themes.stream().map(Theme::nom).toList()));
            if (nuit) l.add("DE NUIT");
            return String.join(" · ", l);
        }
    }

    /** Une carte de la boutique, valable jusqu'à la fin de la partie. */
    public static final class Amelioration {
        public final String icone, nom, description;
        public final int prixDepart, max;
        final double hausse, valeur;
        final DoubleConsumer effet;
        public int niveau;
        Amelioration(String icone, String nom, String description, int prix, double hausse, int max, double valeur, DoubleConsumer effet) {
            this.icone = icone; this.nom = nom; this.description = description; this.prixDepart = prix; this.hausse = hausse; this.max = max; this.valeur = valeur; this.effet = effet;
        }
        public int prix() { return (int) Math.round(prixDepart * Math.pow(hausse, niveau)); }
    }
    /** Un objet : il sert une fois, et son prix monte à chaque achat. */
    public static final class Objet {
        public final String icone, nom, description;
        private final int prixDepart;
        private int achats;
        boolean enReserve;
        Objet(String icone, String nom, String description, int prix) { this.icone = icone; this.nom = nom; this.description = description; this.prixDepart = prix; }
        public int prix() { return (int) Math.round(prixDepart * Math.pow(1.5, achats)); }
    }

    private final Partie p;
    private final List<Amelioration> ameliorations;
    private final Amelioration elan;
    final Objet gilet = new Objet("gilet", "Gilet pare-balles", "Encaisse le prochain coup à ta place.", 100);
    final Objet trousse = new Objet("trousse", "Trousse de secours", "Si tu meurs, tu repars avec une vie.", 200);
    final Objet incendiaire = new Objet("incendiaire", "Munitions incendiaires", "Pendant la prochaine vague, chaque tir fait un dégât de plus.", 120);
    final Objet barricade = new Objet("barricade", "Barricade", "Un mur sur ta ligne, à la prochaine vague. Il tient jusqu'à ce qu'ils le cassent.", 130);
    public final List<Objet> objets = List.of(gilet, trousse, incendiaire, barricade);

    public int numero;
    public boolean boutique;
    public List<Amelioration> propositions = List.of();
    public Amelioration choisie;
    private Plan plan;
    private double chrono, ralenti = 1;
    private boolean enRepit;
    private Theme dernierTheme;
    public final Surprises surprises;
    private double murX, murHaut, murBas, murPv;
    /** Celui qu'on propose à la boutique (ou null), s'il est pris, et celui de la vague en cours (ou null). */
    public Contrat propose, contrat;
    public boolean accepte, rate;
    /** Le second, quand il n'y a plus d'amélioration à acheter. Celui-là se paie. */
    public Contrat propose2, contrat2;
    public boolean accepte2;
    public static final int PRIX_SECOND = 200, PRIX_THEME = 250;
    private int relances;           // les cartes déjà changées dans cette boutique
    /** À la boutique : ce que le contrat de la vague finie a rapporté (-1 : raté, 0 : il n'y en avait pas). */
    public int verse;
    public int amende;              // Économe : ce que les tirs ratés ont coûté
    private Contrat dernierContrat;
    private int gagnesAvant;

    Vagues(Partie p) {
        this.p = p;
        surprises = p.surprises;
        elan = new Amelioration("elan", "Élan", "Chaque vague commence avec 20\u00a0% de jauge ★ en plus.", 60, 1.6, 3, 0.2, e -> { });
        ameliorations = List.of(
            new Amelioration("cadence", "Cadence de tir", "Tu tires plus souvent (+11\u00a0%).", 80, 1.7, 5, 0.9, e -> p.joueur.cadence *= e),
            new Amelioration("vitesse", "Bottes de course", "Tu te déplaces plus vite (+8\u00a0%).", 60, 1.6, 4, 1.08, e -> p.joueur.vitesse *= e),
            new Amelioration("pouvoir", "Entraînement spécial", "Ton pouvoir demande 15\u00a0% de victimes en moins.", 70, 1.7, 4, 0.85, e -> p.pouvoir.reduction *= e),
            new Amelioration("critique", "Balles perforantes", "+10\u00a0% de chances de faire un dégât de plus.", 75, 1.7, 4, 0.1, e -> p.joueur.critique += e),
            elan,
            new Amelioration("barbeles", "Barbelés", "Les monstres arrivent moins vite (-6\u00a0%).", 70, 1.7, 3, 0.94, e -> ralenti *= e),
            new Amelioration("butin", "Butin", "150 points, à dépenser tout de suite ou à garder.", 0, 1, 0, 150, e -> p.score += (int) e));
    }

    /* ---------- Préparer une vague ---------- */
    private static boolean deBoss(int n) { return n % 5 == 0; }
    /** Chacun chez lui : dans le sable, en ville ou au métro. À chaque retour au même endroit, c'est le tour du suivant. */
    Espece bossDuLieu() {
        List<Espece> l = switch (decor()) {
            case "ville" -> List.of(Espece.FOSSOYEUR, Espece.CANDIDAT);
            case "metro" -> List.of(Espece.FERRAILLEUR);
            default -> Espece.PATIENT.connue() ? List.of(Espece.MASTODONTE, Espece.PATIENT) : List.of(Espece.MASTODONTE);
        };
        return l.get(Math.max(0, numero - 1) / 15 % l.size());
    }
    private static int auDela(int n) { return Math.max(0, n - 15); }

    private List<Theme> choisirThemes(int n) {
        if (n % 5 != 2 && n % 5 != 4) return List.of();
        List<Theme> possibles = new ArrayList<>();
        for (Theme t : THEMES) if (n >= t.premiere && (p.hardcore || !t.hardcoreSeul) && t != dernierTheme) possibles.add(t);
        Collections.shuffle(possibles);
        List<Theme> choisis = List.copyOf(possibles.subList(0, Math.min(possibles.size(), auDela(n) > 0 ? 2 : 1)));
        dernierTheme = choisis.isEmpty() ? null : choisis.getFirst();
        return choisis;
    }

    private List<Espece> composer(int n, List<Theme> themes) {
        int normaux = Math.min(40, 8 + 3 * n);
        List<Espece> l = new ArrayList<>();
        if (!themes.isEmpty()) {
            double nombre = themes.stream().mapToDouble(Theme::nombre).average().orElse(1);
            long total = Math.round(normaux * nombre * (1 + 0.06 * auDela(n) / 2));
            for (Theme t : themes) t.parts.forEach((e, part) -> ajouter(l, e, Math.max(1, Math.round(total * part * (themes.size() > 1 ? 0.67 : 1)))));
            ajouter(l, Espece.NORMAL, total - l.size());
        } else {
            double moitie = deBoss(n) ? 0.5 : 1;   // le boss prend la place de la moitié des monstres
            ajouter(l, Espece.NORMAL, Math.round(normaux * moitie));
            for (Special s : SPECIAUX) {
                if (n < s.premiere || s.hardcoreSeul && !p.hardcore || !s.espece.connue() || s.espece == Espece.ARCHIVISTE && !decor(n).equals("metro")) continue;
                double plafond = s.max * (1 + 0.06 * auDela(n));
                ajouter(l, s.espece, (long) Math.ceil(Math.floor(Math.min(plafond, 1 + Math.floor((n - s.premiere) * s.parVague))) * moitie));
            }
        }
        Collections.shuffle(l);
        return l;
    }
    private static void ajouter(List<Espece> l, Espece e, long n) { for (long k = 0; k < n; k++) l.add(e); }

    private Deque<Groupe> decouper(int n, List<Espece> monstres) {
        Deque<Groupe> groupes = new ArrayDeque<>();
        Deque<Espece> l = new ArrayDeque<>(monstres);
        int taille = (int) Math.round(Math.min(10, 4 + 0.34 * n));
        Groupe assaut = new Groupe();
        assaut.assaut = true;
        if (!deBoss(n)) for (long k = Math.round(l.size() * 0.3); k > 0; k--) assaut.liste.add(l.poll());
        while (!l.isEmpty()) {
            Groupe g = new Groupe();
            for (int k = l.size() < taille + 3 ? l.size() : taille; k > 0; k--) g.liste.add(l.poll());
            groupes.add(g);
        }
        if (deBoss(n)) { Groupe g = new Groupe(); g.liste.add(Espece.MASTODONTE); groupes.addFirst(g); }   // (le boss du moment : faireVenirBoss)
        if (!assaut.liste.isEmpty()) groupes.add(assaut);
        return groupes;
    }

    private Plan preparer(int n) { return preparer(n, choisirThemes(n)); }
    private Plan preparer(int n, List<Theme> themes) {
        boolean nuit = themes.isEmpty() ? !deBoss(n) && n >= 3 && Math.random() < 0.25 : themes.stream().anyMatch(Theme::nuit);
        double rythme = themes.stream().mapToDouble(Theme::rythme).min().orElse(1);
        return new Plan(n, themes, deBoss(n), nuit, rythme, decouper(n, composer(n, themes)));
    }

    /* ---------- Déroulement ---------- */
    public String decor() { return decor(numero); }
    private static String decor(int n) { return new String[] { "desert", "ville", "metro" }[Math.max(0, n - 1) / 5 % 3]; }
    public String suite() { return "Vague " + plan.n + (plan.annonce().isEmpty() ? "" : " : " + plan.annonce()); }
    public int restants() { return plan.groupes.stream().mapToInt(g -> g.liste.size()).sum() + p.monstres.size(); }

    void demarrer() { p.vies = 5; plan = preparer(1); lancer(); }

    public void suivante() { if (boutique) lancer(); }

    private void lancer() {
        numero = plan.n;
        chrono = -1.5;
        enRepit = false;
        boutique = false;
        contrat = null;
        if (elan.niveau > 0) p.pouvoir.remplir((int) Math.round(p.pouvoir.requis() * 0.2 * elan.niveau));   // (avant un contrat « Sans pouvoir »)
        signer();
        p.nuit.regler(plan.nuit || a(Contrat.SANS_LAMPE), decor().equals("metro"));
        p.joueur.incendiaire = false;
        sortirObjets();
        surprises.preparer(numero, plan.boss, plan.nuit || a(Contrat.SANS_LAMPE));
        String lieu = numero > 1 && numero % 5 == 1 ? switch (decor()) { case "ville" -> " · LA VILLE"; case "metro" -> " · LE MÉTRO"; default -> " · LE DÉSERT"; } : "";
        p.bandeau("VAGUE " + numero + lieu + (plan.annonce().isEmpty() ? "" : " · " + plan.annonce()));
    }

    /* ---------- Le contrat ---------- */
    /** Celui-là est-il en cours ? */
    public boolean a(Contrat c) { return (contrat == c || contrat2 == c) && !boutique; }
    /** On le prend, ou on y renonce, tant que la vague n'est pas partie. */
    public void changerAvis() {
        if (!boutique || propose == null) return;
        accepte = !accepte;
        Son.effet(accepte ? "pouvoirPret" : "ton440");
    }
    /** Le second : payé d'avance, rendu si on y renonce. */
    public boolean secondPossible() { return propose2 != null && (accepte2 || p.score >= PRIX_SECOND); }
    public void changerAvisSecond() {
        if (!boutique || !secondPossible()) return;
        accepte2 = !accepte2;
        p.score += accepte2 ? -PRIX_SECOND : PRIX_SECOND;
        Son.effet(accepte2 ? "pouvoirPret" : "ton440");
    }
    private void signer() {
        contrat = accepte ? propose : null;
        contrat2 = accepte2 ? propose2 : null;
        propose = propose2 = null;
        accepte = accepte2 = rate = false;
        amende = verse = 0;
        gagnesAvant = p.gagnes;
        if (contrat == Contrat.FOULE || contrat2 == Contrat.FOULE) for (Groupe g : plan.groupes) grossir(g);
    }
    /** Un sur trois vient en double : la foule ressemble à la vague prévue. */
    private int rang;
    private void grossir(Groupe g) {
        List<Espece> l = new ArrayList<>();
        for (Espece e : g.liste) { l.add(e); if (++rang % 3 == 0) l.add(e); }
        g.liste.clear();
        g.liste.addAll(l);
    }
    /** Une vie est partie. */
    void blesse() { if (a(Contrat.INTOUCHABLE) && !rate) { rate = true; p.bandeau("CONTRAT RATÉ"); } }
    public void tirRate() {
        int n = Math.min(p.score, Contrat.TIR_RATE);
        p.score -= n;
        amende += n;
    }
    private void payer() {
        int gagnes = p.gagnes - gagnesAvant, total = 0;
        boolean perdu = false;
        for (Contrat c : new Contrat[] { contrat, contrat2 }) {
            if (c == null) continue;
            if (rate && c == Contrat.INTOUCHABLE) perdu = true;
            else total += (int) Math.round(gagnes * (c.bonus - 1));
        }
        p.score += total;
        p.gagnes += total;
        verse = perdu && total == 0 ? -1 : total;
        if (contrat != null && contrat2 != null && !perdu) p.suivi.atteindre("vagues.deuxContrats", 1);
        contrat = contrat2 = null;
    }
    private void proposer() {
        propose = Contrat.proposer(plan.n, plan.boss, dernierContrat);
        if (propose != null) dernierContrat = propose;
        propose2 = propose == null || !complet() ? null : Contrat.proposer(plan.n, plan.boss, propose, propose.jumeau());
        accepte = accepte2 = false;
    }

    /* ---------- Quand tout est acheté, on choisit la suite ---------- */
    /** Plus une seule amélioration à acheter. */
    public boolean complet() { return ameliorations.stream().noneMatch(a -> a.max > 0 && a.niveau < a.max); }
    /** Un thème qu'on peut demander pour la prochaine vague, et le monstre qui le représente. */
    public record Choix(String nom, Espece monstre) { }
    /** Vide quand on n'a pas le choix : il reste des améliorations, ou c'est la vague d'un boss. */
    public List<Choix> choix() {
        if (!boutique || !complet() || plan.boss) return List.of();
        return Arrays.stream(THEMES).filter(t -> plan.n >= t.premiere && (p.hardcore || !t.hardcoreSeul))
            .map(t -> new Choix(t.nom, t.parts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(Espece.NORMAL))).toList();
    }
    /** Est-ce déjà ce qui arrive ? */
    public boolean prevu(Choix c) { return plan.themes.size() == 1 && plan.themes.getFirst().nom.equals(c.nom); }
    public boolean demandable(Choix c) { return p.score >= PRIX_THEME && !prevu(c); }
    public void demander(Choix c) {
        if (!choix().contains(c) || !demandable(c)) return;
        p.score -= PRIX_THEME;
        dernierTheme = Arrays.stream(THEMES).filter(t -> t.nom.equals(c.nom)).findFirst().orElseThrow();
        plan = preparer(plan.n, List.of(dernierTheme));
        Son.effet("pouvoirPret");
    }

    private void sortirObjets() {
        p.joueur.incendiaire |= incendiaire.enReserve;
        incendiaire.enReserve = false;
        if (!barricade.enReserve) return;
        barricade.enReserve = false;
        double ligne = p.joueur.y + Joueur.CANON_Y;
        murX = Math.round(0.3 * Monde.largeur); murHaut = ligne - 60; murBas = ligne + 60; murPv = 25;
    }
    /* La console de triche */
    public void toutDonner() { for (Objet o : objets) o.enReserve = true; if (!boutique) sortirObjets(); }
    public void aller(int n) {
        propose = propose2 = null;
        plan = preparer(n);
        p.monstres.clear();
        if (p.boss != null) p.finBoss();
        lancer();
    }

    void maj(double dt) {
        if (boutique) return;
        chrono += dt;
        Deque<Groupe> groupes = plan.groupes;
        if (enRepit && p.monstres.isEmpty()) chrono = Math.max(chrono, -0.3);   // plus personne : on n'attend pas
        while (!groupes.isEmpty() && chrono >= 0) {
            Groupe g = groupes.peek();
            if (g.assaut && !g.annonce) { g.annonce = true; p.bandeau("ASSAUT FINAL"); Son.effet("grognementTank"); }
            enRepit = false;
            Espece e = g.liste.poll();
            if (e.estBoss()) p.faireVenirBoss();
            else p.ajouter(Triche.voulue(e)).vitesse *= Math.min(2, 1 + 0.025 * auDela(numero)) * ralenti;
            if (!g.liste.isEmpty()) chrono -= Math.max(0.5, 1.2 - 0.04 * numero) * (p.hardcore ? 1.1 : 1) * plan.rythme * (g.assaut ? 0.8 : 1);
            else { groupes.poll(); chrono = -Math.max(1, 1.8 - 0.05 * numero); enRepit = true; }
        }
        cogner(dt);
        surprises.maj(dt);
        if (groupes.isEmpty() && p.monstres.isEmpty() && p.enCours && !surprises.trainLa()) terminer();
    }

    public boolean battu;   // le record de vague est tombé pendant cette partie
    private void terminer() {
        payer();
        boutique = true;
        p.joueur.incendiaire = false;
        p.joueur.relacher();
        surprises.ramasser();
        surprises.arreter();
        Son.effet("succes");
        battu |= numero > Progres.compte(Sauvegarde.cle(p.joueur.perso, p.regles(), true, "vague"));
        p.suivi.vagueTerminee(numero);
        plan = preparer(numero + 1);
        proposer();
        choisie = null;
        relances = 0;
        List<Amelioration> l = new ArrayList<>(ameliorations.stream().filter(a -> a.max == 0 || a.niveau < a.max).toList());
        Collections.shuffle(l);
        propositions = List.copyOf(l.subList(0, 2 > l.size() ? l.size() : 2));
    }

    /* ---------- Mise de côté à la boutique, et reprise plus tard ---------- */
    private static String noms(Collection<Amelioration> l) { return Attente.joindre(l.stream().map(a -> a.icone).toList()); }
    void garder() {
        for (Amelioration a : ameliorations) Attente.poser("niveau." + a.icone, a.niveau);
        for (Objet o : objets) { Attente.poser("achats." + o.icone, o.achats); Attente.poser("reserve." + o.icone, o.enReserve); }
        Attente.poser("propositions", noms(propositions));
        Attente.poser("choisie", choisie == null ? "" : choisie.icone);
        Attente.poser("battu", battu);
        Attente.poser("contrat", propose == null ? "" : propose.name());
        Attente.poser("contrat.pris", accepte);
        Attente.poser("contrat2", propose2 == null ? "" : propose2.name());
        Attente.poser("contrat2.pris", accepte2);
        Attente.poser("relances", relances);
        Attente.poser("contrat.dernier", dernierContrat == null ? "" : dernierContrat.name());
        Attente.poser("mur", murHaut + "," + murBas + "," + murPv);
        Attente.poser("surprise", surprises.derniere());
        // La vague suivante est déjà tirée au sort : la reprendre n'en tire pas une autre
        Attente.poser("suite.themes", String.join(",", plan.themes.stream().map(Theme::nom).toList()));
        Attente.poser("suite.nuit", plan.nuit);
        Attente.poser("suite.groupes", String.join("/", plan.groupes.stream().map(g -> (g.assaut ? "!" : "") + Attente.joindre(g.liste.stream().map(Espece::name).toList())).toList()));
    }
    void reprendre(int n) {
        for (Amelioration a : ameliorations) {
            a.niveau = Attente.nombre("niveau." + a.icone);
            if (a.prixDepart > 0) for (int k = 0; k < a.niveau; k++) a.effet.accept(a.valeur);   // (le butin, lui, est déjà dans les points)
        }
        for (Objet o : objets) { o.achats = Attente.nombre("achats." + o.icone); o.enReserve = Boolean.parseBoolean(Attente.lire("reserve." + o.icone)); }
        List<String> noms = Attente.liste("propositions", ",");
        propositions = ameliorations.stream().filter(a -> noms.contains(a.icone)).sorted(Comparator.comparingInt(a -> noms.indexOf(a.icone))).toList();
        choisie = ameliorations.stream().filter(a -> a.icone.equals(Attente.lire("choisie"))).findFirst().orElse(null);
        battu = Boolean.parseBoolean(Attente.lire("battu"));
        propose = Attente.valeur(Contrat.class, Attente.lire("contrat"));
        accepte = propose != null && Boolean.parseBoolean(Attente.lire("contrat.pris"));
        propose2 = Attente.valeur(Contrat.class, Attente.lire("contrat2"));
        accepte2 = propose2 != null && Boolean.parseBoolean(Attente.lire("contrat2.pris"));
        relances = Attente.nombre("relances");
        dernierContrat = Attente.valeur(Contrat.class, Attente.lire("contrat.dernier"));
        double[] mur = Attente.liste("mur", ",").stream().mapToDouble(Double::parseDouble).toArray();
        murX = Math.round(0.3 * Monde.largeur); murHaut = mur[0]; murBas = mur[1]; murPv = mur[2];
        surprises.arreter();
        surprises.reprendre(Attente.valeur(Surprises.Sorte.class, Attente.lire("surprise")));
        numero = n;
        boutique = true;
        p.nuit.regler(false, decor().equals("metro"));
        plan = planGarde(n + 1);
    }
    private Plan planGarde(int n) {
        List<String> noms = Attente.liste("suite.themes", ",");
        List<Theme> themes = Arrays.stream(THEMES).filter(t -> noms.contains(t.nom)).sorted(Comparator.comparingInt(t -> noms.indexOf(t.nom))).toList();
        dernierTheme = themes.isEmpty() ? null : themes.getFirst();
        Deque<Groupe> groupes = new ArrayDeque<>();
        for (String t : Attente.liste("suite.groupes", "/")) {
            Groupe g = new Groupe();
            g.assaut = t.startsWith("!");
            for (String e : t.substring(g.assaut ? 1 : 0).split(",")) { Espece q = Attente.valeur(Espece.class, e); if (q != null) g.liste.add(q); }
            if (!g.liste.isEmpty()) groupes.add(g);
        }
        if (groupes.isEmpty()) return preparer(n);
        return new Plan(n, themes, deBoss(n), Boolean.parseBoolean(Attente.lire("suite.nuit")), themes.stream().mapToDouble(Theme::rythme).min().orElse(1), groupes);
    }

    /* ---------- La boutique ---------- */
    public boolean abordable(Amelioration a) { return choisie == null && p.score >= a.prix(); }
    public void choisir(Amelioration a) {
        if (!boutique || !abordable(a)) return;
        choisie = a;
        p.score -= a.prix();
        a.niveau++;
        a.effet.accept(a.valeur);
        if (complet()) p.suivi.atteindre("vagues.complet", 1);
        Son.effet("pouvoirPret");
    }
    /** D'autres cartes, contre des points : de plus en plus cher dans la même boutique, et jamais de butin. */
    public int prixRelance() { return (int) (Math.round((20 + 4 * numero) * Math.pow(1.6, relances) / 5) * 5); }
    private List<Amelioration> autres() { return ameliorations.stream().filter(a -> a.max > 0 && a.niveau < a.max && !propositions.contains(a)).toList(); }
    public boolean relancable() { return boutique && choisie == null && !autres().isEmpty(); }
    public void relancer() {
        if (!relancable() || p.score < prixRelance()) return;
        p.score -= prixRelance();
        relances++;
        List<Amelioration> l = new ArrayList<>(autres());
        Collections.shuffle(l);
        if (l.size() < 2) l.add(propositions.stream().filter(a -> a.max > 0).findFirst().orElse(propositions.getFirst()));
        propositions = List.copyOf(l.subList(0, 2));
        Son.effet("esquive", 1.6);
    }
    public boolean enService(Objet o) { return o.enReserve || o == barricade && murPv > 0; }
    public boolean possible(Objet o) { return !enService(o) && p.score >= o.prix(); }
    public void acheter(Objet o) {
        if (!boutique || !possible(o)) return;
        p.score -= o.prix();
        o.achats++;
        o.enReserve = true;
        Son.effet("pouvoirPret");
    }

    boolean gilet() {
        if (!gilet.enReserve) return false;
        gilet.enReserve = false;
        p.bandeau("Le gilet a encaissé le coup !");
        Son.effet("degat");
        return true;
    }
    boolean trousse() {
        if (!trousse.enReserve) return false;
        trousse.enReserve = false;
        p.bandeau("Trousse de secours : encore une vie !");
        p.vies = 1;
        return true;
    }
    /** Les objets en réserve ou en service, pour la barre du haut. */
    public List<String> reserve() { return objets.stream().filter(o -> enService(o) || o == incendiaire && p.joueur.incendiaire).map(o -> o.icone).toList(); }

    /* ---------- La barricade : ceux qui arrivent dessus restent collés derrière et la cognent ---------- */
    private void cogner(double dt) {
        if (murPv <= 0) return;
        int coups = 0;
        for (Monstre z : p.monstres) {
            if (z.espece.estBoss() || z.espece == Espece.CHIEN || z.sousTerre()) continue;
            double ligne = z.y + z.taille - 34, devant = z.x + z.taille * 0.32;
            if (ligne < murHaut || ligne > murBas || devant > murX + 14 || devant < murX - 6) continue;
            z.x = murX + 14 - z.taille * 0.32;
            coups++;
        }
        murPv -= coups * dt;
        if (murPv <= 0) { murPv = 0; Son.effet("explosion"); }
    }
    /** Une barricade tient-elle debout là, entre ces deux hauteurs de pieds ? */
    boolean barre(double haut, double bas) { return murPv > 0 && murHaut + 30 < bas && murBas + 30 > haut; }
    void dessinerBarricade(Graphics2D g) {
        if (murPv <= 0) return;
        double y0 = murHaut + 26, y1 = murBas + 40, usure = 1 - murPv / 25;
        rect(g, murX - 1, y0 - 1, 16, y1 - y0 + 2, "#3a2614");
        int k = 0;
        for (double y = y0; y < y1; y += 10, k++) {
            rect(g, murX, y, 14, Math.min(9, y1 - y), k % 2 == 1 ? "#8a5a2c" : "#9c6a34");
            rect(g, murX + 2, y + 4, 2, 2, "#c8c0b0"); rect(g, murX + 10, y + 4, 2, 2);
            if (usure > 0.4 && k % 3 == 1) rect(g, murX + 5, y + 1, 2, 7, "#2a1a0c");
            if (usure > 0.75 && k % 4 == 2) rect(g, murX, y, 7, 9, "#2a1a0c");
        }
    }
}
