package jeu.partie;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.*;
import jeu.base.Boite;
import jeu.base.Confort;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Mission;
import jeu.campagne.regles.Regle;
import jeu.campagne.regles.Vannes;
import jeu.commandes.Manette;
import jeu.modes.Bizarrerie;
import jeu.monstres.AntiEmeute;
import jeu.monstres.Boss;
import jeu.monstres.Cadavre;
import jeu.monstres.Chanteuse;
import jeu.monstres.Danseur;
import jeu.monstres.Espece;
import jeu.monstres.MagicalGirl;
import jeu.monstres.Monstre;
import jeu.persos.Joueur;
import jeu.persos.Perso;
import jeu.persos.Pouvoir;
import jeu.persos.Tirs;
import jeu.progression.Suivi;

/** Une partie, du premier zombie à la dernière vie. Elle ne connaît ni la fenêtre, ni les menus. */
public final class Partie {
    public static final double DT_MAX = 0.05;
    private static final int PRIX_VIE = 100, PRIX_VIE_MAX = 400;

    public final boolean hardcore, cafe;                 // cafe : le café bizarre, avec les règles du hardcore
    public final Joueur joueur;                          // le premier, et le seul sauf à deux
    public final List<Joueur> joueurs = new ArrayList<>();
    public final Suivi suivi;
    public final Tirs tirs = new Tirs(this);
    public final Pouvoir pouvoir;
    public final Effets effets = new Effets();
    public final Fumee fumee = new Fumee();
    public final Danseur.Piste piste = new Danseur.Piste(this);
    public final Triche.Pluie pluie = new Triche.Pluie(this);
    public final Nuit nuit = new Nuit(this);
    public Vannes vannes;                               // de l'eau contre le Patient zéro, dans le désert (null sinon)
    public final Tempete tempete = new Tempete(this);
    public final Vagues vagues;                          // null en Classique
    public final Classique classique;                    // les ruées, les lieux et la série (null dans les autres modes)
    public final Surprises surprises;                    // le train fantôme et le reste (null là où il n'y en a pas)
    public final Vengeance vengeance;                    // celui qui nous a eus la dernière fois (null hors du Classique et des Vagues)
    private final Set<Bizarrerie> bizarreries;    // celles de la partie sur mesure
    private final List<double[]> grains = new ArrayList<>();   // Popcorn : où des petits vont sortir
    public final Scenario scenario;                      // l'entraînement, une mission… (null sinon)
    public Dialogue dialogue;                            // celui de l'écran, où parle le Sergent (null pour les essais sans écran)
    public final List<Monstre> monstres = new ArrayList<>();
    public final List<Boss.Attaque> attaques = new ArrayList<>();
    public final List<Cadavre> cadavres = new ArrayList<>();
    public final Map<Espece, Integer> victimes = new EnumMap<>(Espece.class);
    private final Map<Espece, Double> chronos = new EnumMap<>(Espece.class);

    public boolean enCours = true;
    public boolean trichee;                              // une commande de triche l'a changée : aucun record
    public int score, gagnes, vies = 3, viesPerdues, prixVie = PRIX_VIE, bossApparus;
    public double temps, horloge;
    /** Pour l'écran, qui les remet à false : un gros coup vient de porter, un boss vient de tomber. Les règles n'en font rien. */
    public boolean grosCoup, bossTombe;
    private int coup, tombes;                           // le tir du moment, et combien il en a déjà abattu
    private double debutCoup, dernierImpact = -9, dernierRale = -9;
    public Boss boss;
    public String bandeau = "";
    public double ageBandeau = 9;
    /** Le dernier coup reçu : ce monstre, ou le train (sinon null et false). */
    public Espece dernierCoup;
    public boolean parLeTrain;
    /** Le coup qui a pris la dernière vie : ce monstre, le train ou une explosion (null : la partie s'est finie autrement). */
    public record Fatal(Espece espece, Monstre monstre, boolean train, boolean explosion) { }
    public Fatal fatal;
    private Monstre agresseur;                          // celui dont on compte le coup en ce moment
    private boolean explosion;
    /** Les points gagnés au fil du temps, à intervalles réguliers (l'écran de fin en fait une courbe). */
    public final List<Integer> courbe = new ArrayList<>();
    double pasCourbe = 1;
    private double prochainBoss = 180, chronoGrognement = 2, tremble, dureeTremble = 1, forceTremble, depuisBoss = 99;

    public Partie(Perso perso, boolean hardcore, boolean modeVagues) { this(perso, hardcore, modeVagues, false); }
    public Partie(Perso perso, boolean hardcore, boolean modeVagues, boolean cafe) { this(perso, hardcore, modeVagues, cafe, null); }
    public Partie(Perso perso, boolean hardcore, Scenario s) { this(perso, hardcore, false, false, s); }
    public Partie(Perso perso, boolean hardcore, boolean modeVagues, boolean cafe, Scenario s) {
        scenario = s;
        if (s != null) s.p = this;
        this.hardcore = hardcore || cafe;
        this.cafe = cafe;
        bizarreries = s == null ? Set.of() : s.bizarreries();
        joueur = new Joueur(perso);
        suivi = new Suivi(this);
        pouvoir = installer(joueur);
        surprises = s == null || s.train() ? new Surprises(this) : null;
        vagues = modeVagues ? new Vagues(this) : null;
        classique = s == null && !modeVagues ? new Classique(this) : null;
        vengeance = s == null ? new Vengeance(this) : null;
        if (vagues != null) vagues.demarrer();
    }

    private Pouvoir installer(Joueur j) { joueurs.add(j); return j.pouvoir = new Pouvoir(this, j); }
    /** Quelqu'un joue en même temps que le premier. */
    public Joueur rejoindre(Perso perso) {
        Joueur j = new Joueur(perso);
        installer(j);
        suivi.rejoint(perso);
        return j;
    }
    /** Celui que vise un monstre : le plus proche de cette hauteur. */
    public Joueur vise(double cy) {
        Joueur proche = joueur;
        for (Joueur j : joueurs) if (Math.abs(j.cy() - cy) < Math.abs(proche.cy() - cy)) proche = j;
        return proche;
    }
    /** Ce coup atteint quelqu'un : une seule vie en moins, même s'ils sont deux dessous (mais au duel, chacun paie). */
    public boolean frapper(java.util.function.Predicate<Joueur> atteint) {
        boolean touche = false;
        for (Joueur j : joueurs) if (atteint.test(j) && (!touche || scenario.chacunPourSoi())) { agresseur = boss; perdreVie(j, boss == null ? null : boss.espece, false); agresseur = null; touche = true; }
        return touche;
    }
    public boolean frapper(Boite b) { return frapper(j -> j.boite().touche(b)); }

    /** Ce contrat est-il en cours ? (en Vagues seulement) */
    public boolean sousContrat(Contrat c) { return vagues != null && vagues.a(c); }
    /** Où ranger ses records. */
    public String regles() { return cafe ? "cafe" : hardcore ? "hardcore" : "normal"; }
    public void bandeau(String texte) { bandeau = texte; ageBandeau = 0; }
    /** Ce que la mission change aux tirs, au pouvoir et aux monstres. */
    public Regle regle() { return scenario == null ? Scenario.AUCUNE : scenario.regle(); }
    /** Cette règle bizarre est-elle en marche ? */
    public boolean a(Bizarrerie b) { return bizarreries.contains(b); }
    /** De combien ce monstre est plus grand ou plus petit que d'habitude (null : un nouveau). */
    public double facteur(Monstre z) {
        double k = Triche.taille * (a(Bizarrerie.GEANTS) ? 1.6 : a(Bizarrerie.MINUSCULES) ? 0.55 : 1);
        if (z != null && z.popcorn) k *= 0.55;
        if (z != null && a(Bizarrerie.LEVURE)) k = Math.max(k, Math.min(2.4, k * (1 + z.levain / 15)));
        return Math.max(0.3, k);
    }
    /** Le décor qu'on voit vraiment (la console peut en changer). */
    public String decor() { return Triche.decor != null ? Triche.decor : scenario != null ? scenario.decor() : vagues == null ? classique.decor() : vagues.decor(); }
    /** Un boss vient d'arriver, ou va le faire : pas d'autre annonce en même temps. */
    public boolean bossArrive() { return depuisBoss < 5 || boss == null && bossDans() < 5; }
    double bossDans() { return prochainBoss - temps; }
    public boolean enMission() { return scenario instanceof Mission; }
    /** Le monde recule (on avance sur une route) : les monstres et tout ce qui est posé par terre. */
    public void decalerMonde(double dx) {
        for (Monstre z : monstres) z.x -= dx;
        for (Cadavre c : cadavres) c.decaler(dx);
        effets.decaler(dx);
        fumee.decaler(dx);
    }

    /** Une secousse brève : force en pixels, durée en secondes. */
    public void secouer(double force, double duree) { forceTremble = Confort.doux(force); tremble = dureeTremble = duree; }
    /** Tremblement de l'écran, de 1 (léger) à 4 (fort). */
    public void secouer(int force) {
        int niveau = Math.min(4, force);
        forceTremble = Confort.doux(new double[] { 2, 4, 7, 11 }[niveau - 1]);
        tremble = dureeTremble = new double[] { 0.5, 0.6, 0.75, 0.84 }[niveau - 1];
    }
    public double decalageX() { return tremble > 0 ? forceTremble * Math.sin(horloge * 70) * tremble / dureeTremble : 0; }
    public double decalageY() { return tremble > 0 ? forceTremble * 0.6 * Math.cos(horloge * 83) * tremble / dureeTremble : 0; }

    /** Une partie trichée ne compte pas. */
    public void tricher() { trichee = true; suivi.actif = false; }

    /* ---------- Un pas de jeu ---------- */
    public void maj(double dt) {
        if (Triche.actives()) tricher();
        temps += dt;
        horloge += dt;
        ageBandeau += dt;
        tremble = Math.max(0, tremble - dt);
        if (regle().toutSeule()) { scenario.maj(dt); suivi.maj(dt); return; }   // la boxe remplace tout le reste
        for (Joueur j : joueurs) { j.maj(dt, this); j.pouvoir.maj(dt); }
        tirs.maj(dt);
        if (scenario != null) scenario.toujours(dt);
        boolean fige = a(Bizarrerie.SOLEIL) && joueurs.stream().noneMatch(Joueur::agit);   // Un, deux, trois, soleil : tout s'arrête, même ce qui est en l'air
        if (Triche.gel) majCorps(dt);
        else if (fige) { effets.maj(dt); fumee.maj(dt); majCorps(dt); }
        else majMonstres(dt);
        relever();
        nuit.maj(dt);
        tempete.maj(dt);
        piste.maj(dt);
        if (!fige) pluie.maj(dt);
        if (vengeance != null) vengeance.maj(dt);
        suivi.maj(dt);
    }

    /** On quitte la partie, ou elle est finie. */
    public void arreter() { Son.boss(""); if (scenario != null) scenario.arreter(); tempete.arreter(); }

    /** Un point de la courbe ; trop longue, elle en garde un sur deux et ralentit. */
    private void relever() {
        if (temps < courbe.size() * pasCourbe) return;
        courbe.add(gagnes);
        if (courbe.size() < 200) return;
        for (int i = courbe.size() - 1; i > 0; i -= 2) courbe.remove(i);
        pasCourbe *= 2;
    }

    private void majMonstres(double dt) {
        depuisBoss += dt;
        eclore();
        if (surprises != null && vagues == null) surprises.maj(dt);
        grogner(dt);
        if (scenario != null) scenario.maj(dt); else if (vagues != null) vagues.maj(dt); else apparitions(dt);
        // Attention : perdre la dernière vie pendant la boucle arrête la partie, pas la liste
        for (Boss.Attaque a : List.copyOf(attaques)) if (!a.maj(dt)) attaques.remove(a);
        for (int i = monstres.size() - 1; i >= 0; i--) {   // à l'envers : les nouveaux arrivent en fin de liste
            if (i >= monstres.size()) continue;   // (celui d'avant en a emporté d'autres avec lui)
            Monstre z = monstres.get(i);
            if (!z.vu) { z.vu = true; suivi.rencontre(z.espece); }
            if (a(Bizarrerie.LEVURE) && !z.espece.estBoss()) { z.levain += dt; z.tailler(facteur(z)); }
            if (!z.avancer(dt)) { monstres.remove(z); continue; }
            if (z.traque > 0) z.traquer(dt);
            if (z.acclame > 0) { z.acclame -= dt; z.x -= z.vitesseActuelle * 0.5 * Monde.echelleX * dt * (z.versDroite ? -1 : 1); }
            Joueur attrape = attrape(z);
            if (attrape != null || z.x + z.taille < 0 && !z.versDroite) {
                monstres.remove(z);
                if (attrape == null && regle().sansLigne()) continue;   // (rien à défendre derrière)
                if (scenario != null && scenario.arrive(z)) { if (z == boss) { finBoss(); secouer(3); } else if (z instanceof Chanteuse) z.meurt(); continue; }
                if (z != boss) { if (z instanceof Chanteuse) z.meurt(); agresseur = z; perdreVie(attrape, z.espece, false); agresseur = null; continue; }
                finBoss();
                secouer(3);
                agresseur = z;
                if (!enMission()) for (int k = scenario != null && scenario.unSeulCoup() ? 2 : 0; k < 3; k++) perdreVie(null, z.espece, false);   // (dans une mission, il est dans le camp : c'est un échec)
                agresseur = null;
            }
        }
        regle().apres(dt);
        if (vannes != null) { vannes.maj(dt); vannes.arroser(dt); }
        effets.maj(dt);
        fumee.maj(dt);
        majCorps(dt);
    }
    private Joueur attrape(Monstre z) {
        for (Joueur j : joueurs) if (j.boite().touche(z.boite())) return j;
        return null;
    }
    private void majCorps(double dt) {
        for (Cadavre c : cadavres) c.maj(dt);
        cadavres.removeIf(Cadavre::fini);
    }

    /** Une voix de zombie, plus ou moins loin, toujours derrière les armes. */
    private static void voix(String nom) { Son.Voix v = Son.effet(nom); if (v != null) v.force(Monde.hasard(0.35, 0.6)); }
    private void grogner(double dt) {
        chronoGrognement -= dt;
        if (chronoGrognement > 0 || monstres.isEmpty()) return;
        chronoGrognement = Monde.hasard(7, 18);   // de temps en temps, qu'ils soient deux ou trente
        Monstre z = monstres.get((int) (Math.random() * monstres.size()));
        if (z != boss && z.espece.parle()) voix(z.espece == Espece.TANK ? "grognementTank" : "grognement");
    }

    /* ---------- Apparitions du mode Classique ---------- */
    private double intervalle(Espece e) {
        if (e == Espece.NORMAL) return Math.max(hardcore ? 1.8 : 1.5, 2.5 - temps * 0.005) / (scenario == null ? 1 : scenario.renfort());
        return hardcore ? e.intervalleH : e.intervalleN;
    }
    public void apparitions(double dt) {
        if (boss != null) return;   // pendant un boss, seules ses invocations
        if (classique != null && classique.maj(dt)) return;
        if (temps >= prochainBoss) { faireVenirBoss(); return; }
        int speciaux = 0;
        for (Monstre z : monstres) if (z.espece.intervalleH > 0) speciaux++;
        for (Espece e : Espece.values()) {
            if (!arrive(e)) continue;
            double chrono = chronos.merge(e, dt, Double::sum);
            if (chrono < intervalle(e)) continue;
            boolean special = e != Espece.NORMAL;
            if (special && speciaux >= (scenario != null ? scenario.places() : hardcore ? 4 : 3)) continue;   // il attend une place
            chronos.put(e, 0.0);
            ajouter(Triche.voulue(e));
            if (special) {   // il prend la place d'une partie d'un zombie normal
                speciaux++;
                chronos.merge(Espece.NORMAL, -e.remplacement * intervalle(Espece.NORMAL), Double::sum);
            }
        }
    }

    /** Cette espèce vient-elle déjà, à ce moment de la partie ? */
    boolean arrive(Espece e) { return (e == Espece.NORMAL || intervalle(e) > 0) && e.connue() && temps >= (hardcore ? e.premiereH : e.premiereN); }
    /** On change de lieu : il ne reste rien de l'ancien. */
    void vider() {
        for (Monstre z : monstres) if (z instanceof Chanteuse) z.meurt();
        monstres.clear();
        cadavres.clear();
        attaques.clear();
        grains.clear();
        chronos.clear();
        effets.vider();
        fumee.vider();
        if (surprises != null) surprises.arreter();
    }

    public Monstre ajouter(Espece e) {
        Monstre z = e.creer(this);
        if (facteur(z) != 1 && !e.estBoss()) z.tailler(facteur(z));
        if (sousContrat(Contrat.PRESSES)) z.vitesse *= Contrat.PRESSE;
        z.apparait();
        monstres.add(z);
        if (vengeance != null) vengeance.arrive(z);
        return z;
    }

    /** Popcorn : deux petits sortent d'un mort. */
    private void eclore() {
        for (double[] q : grains) for (int k = -1; k <= 1; k += 2) {
            Monstre z = ajouter(Espece.NORMAL);
            z.popcorn = true;
            z.tailler(facteur(z));
            z.x = Math.max(Joueur.X + 130, q[0] + k * 14);   // (jamais collés au joueur)
            z.y = Monde.borner(q[1] + k * 16, Monde.Y_MIN + 40, Monde.Y_MAX + 60) - z.taille;
            effets.eclat(z.cx(), z.cy(), k * 60, -120, 0.5, "#fff4d0");
        }
        grains.clear();
    }

    /** Chacun son tour. En Vagues, celui du décor. Le Patient zéro ferme la marche, une fois croisé dans la campagne. */
    void faireVenirBoss() {
        int rang = bossApparus++;
        if (vagues != null || classique != null) { faireVenirBoss(vagues != null ? vagues.bossDuLieu() : classique.boss()); return; }
        int tour = Espece.BOSS.length + (decor().equals("desert") && Espece.PATIENT.connue() ? 1 : 0);
        faireVenirBoss(rang % tour < Espece.BOSS.length ? Espece.BOSS[rang % tour] : Espece.PATIENT);
    }
    public void faireVenirBoss(Espece e) {
        vannes = e == Espece.PATIENT && !enMission() && decor().equals("desert") ? new Vannes(this) : null;
        boss = (Boss) ajouter(e);
        if (vannes != null) { boss.pv = boss.pvMax = Monde.borner(23 + 3 * bossApparus, 38, 60); bandeau("TIRE DANS LES VANNES !"); }
        depuisBoss = 0;
        for (Joueur j : joueurs) j.surBoss = 0;
        if (scenario != null) boss.pv = boss.pvMax *= scenario.renfort();
        Son.effet("bossArrive");
        Son.boss(e.name().toLowerCase());
        secouer(2);
    }
    void finBoss() {
        boss = null;
        vannes = null;
        attaques.clear();   // ce qu'il avait encore en l'air retombe sans effet
        prochainBoss = temps + 180;
        Son.boss("");
        if (classique != null) classique.finBoss();
    }

    /* ---------- Coups reçus et donnés ---------- */
    public void toucher(Monstre z, double degats, int tir) {
        tirs.reussi(tir);
        if (!monstres.contains(z)) return;   // déjà mort
        degats = scenario != null && scenario.infaillible() && !z.espece.estBoss() ? z.pv : z.degats(degats, tir);
        if (degats < 0) return;
        if (a(Bizarrerie.VERRE) && degats > 0) degats = Math.max(degats, z.pv);
        Joueur auteur = tirs.auteur(tir).joueur();
        if (z == boss) auteur.surBoss += Math.min(degats, z.pv);
        z.pv -= degats;
        if (z.pv > 0) { if (degats > 0) impact(z); z.blesse(); regle().blesse(z); return; }
        compterCoup(z, tir);
        monstres.remove(z);
        if (vengeance != null) vengeance.abattu(z);
        if (!z.pasDeCadavre()) cadavres.add(new Cadavre(this, z));
        z.meurt();
        int points = (int) Math.round(z.espece.points * nuit.bonus() * (classique == null ? 1 : classique.bonus()));
        score += points;
        gagnes += points;
        if (scenario != null) scenario.marquer(z, auteur, points);
        if (a(Bizarrerie.POPCORN) && !z.popcorn && z != boss && monstres.size() + 2 * grains.size() < 30 && Math.random() < 0.35) grains.add(new double[] { z.x, z.y + z.taille });
        Son.effet("mort");
        if (z != boss && z.espece.parle() && horloge - dernierRale > 1.5 && Math.random() < 0.35) { dernierRale = horloge; voix(z.espece.femme() ? "criFemme" : "rale"); }   // (un sur trois, et jamais deux à la fois)
        if (z.espece == Espece.POURRI) return;   // son buste continue : une seule victime pour les deux
        if (classique != null) classique.victime();
        victimes.merge(z.espece, 1, Integer::sum);
        auteur.victimes++;
        auteur.tues.merge(z.espece, 1, Integer::sum);
        auteur.pouvoir.victime();
        if (z == boss) { finBoss(); secouer(4); Son.effet("bossMort"); }
        suivi.victime(z.espece, tir);
        Conseils.scoreVert(this);
        if (scenario != null) scenario.tue(z);
    }

    /** Il a survécu : ça se voit, et ça s'entend un peu (une salve de plombs ne fait qu'un bruit ; un bouclier a déjà le sien). */
    private void impact(Monstre z) {
        z.encaisser();
        if (horloge - dernierImpact < 0.07 || z instanceof AntiEmeute) return;
        dernierImpact = horloge;
        Son.effet("impact", Monde.hasard(0.9, 1.12));
    }
    /** Un Tank, ou trois monstres d'un seul coup. */
    private void compterCoup(Monstre z, int tir) {
        if (tir != coup || horloge - debutCoup > 0.15) { coup = tir; debutCoup = horloge; tombes = 0; }
        if (++tombes == 3 || z.espece == Espece.TANK) grosCoup = true;
        if (z == boss) bossTombe = true;
    }

    public void perdreVie() { perdreVie(null, null, false); }
    /** Trop près de ce qui vient de sauter. */
    public void souffle() { explosion = true; perdreVie(); explosion = false; }
    /** touche : celui qui prend le coup (null : un monstre est passé, ça concerne tout le monde) ; par : le monstre, s'il y en a un. */
    void perdreVie(Joueur touche, Espece par, boolean train) {
        if (!enCours || scenario != null && (scenario.termine() || scenario.finale())) return;
        if (scenario != null && scenario.intouchable()) return;
        if (scenario != null && scenario.perd(touche)) return;
        if (Triche.invincible || scenario != null && scenario.sansDanger()) { Son.effet("degat"); sursaut(touche); return; }
        if (vagues != null && vagues.gilet()) return;
        dernierCoup = par;
        parLeTrain = train;
        boolean fatal = sousContrat(Contrat.TOUT_OU_RIEN);
        vies = fatal ? 0 : vies - 1;
        viesPerdues++;
        if (vagues != null) vagues.blesse();
        if (classique != null) classique.blesse();
        suivi.degat();
        Son.effet("degat");
        if (touche == null) Manette.vibrer(1, 200); else Manette.vibrer(joueurs.indexOf(touche), 1, 200);
        sursaut(touche);
        if (vies <= 0 && (vagues == null || fatal || !vagues.trousse()) && (scenario == null || !scenario.releve())) { enCours = false; this.fatal = new Fatal(par, agresseur, train, explosion); if (vengeance != null) vengeance.perdu(par); }
    }

    private void sursaut(Joueur touche) { for (Joueur j : joueurs) if (touche == null || j == touche) j.touche(); }

    /** Les vies s'achètent-elles ici ? */
    public boolean achat() { return scenario == null || !scenario.sansAchat(); }
    public boolean viePossible() { return achat() && score >= prixVie; }
    /** V en jeu, ou le bouton entre deux vagues. Le prix n'a de plafond qu'en mission et à deux. */
    public boolean acheterVie() {
        if (!viePossible()) return false;
        score -= prixVie;
        vies++;
        if (classique != null) { prixVie += Classique.PRIX_EN_PLUS; return true; }
        prixVie = (int) (prixVie * 1.5);
        if (vagues == null) prixVie = Math.min(PRIX_VIE_MAX, prixVie);
        return true;
    }

    /* ---------- Dessin ---------- */
    /** Un décor existe en beaucoup de largeurs : toutes les 8, ou celles des écrans courants (puis toutes les 40, très large). On prend le premier
     *  assez grand et on le dessine sans jamais l'étirer : ce qui dépasse sort de l'écran. */
    public static void dessinerDecor(Graphics2D g, String nom) { dessinerDecor(g, nom, Monde.largeur); }
    public static void dessinerDecor(Graphics2D g, String nom, double largeur) {
        int choix = choixDecor(nom, largeur - 0.5);
        image(g, Images.une("decors/" + nom + "-" + choix), 0, 0, Math.max(choix, largeur - 0.5), Monde.HAUTEUR);   // (au-delà de 1440, il faut bien étirer)
    }
    private static int choixDecor(String nom, double l) {
        int choix = (int) Math.min(1440, 600 + 8 * Math.ceil(Math.max(0, l - 600) / 8));
        while (choix < 1440 && !Images.existe("decors/" + nom + "-" + choix)) choix += 8;
        return choix;
    }
    /** La vraie largeur du décor choisi : ce qui est animé par-dessus se place d'après elle. */
    public static double largeurDecor(String nom, double largeur) { return Math.max(choixDecor(nom, largeur - 0.5), largeur - 0.5); }

    public void dessiner(Graphics2D g) {
        AffineTransform droit = g.getTransform();
        if (scenario != null && scenario.miroir()) { g.translate(Monde.largeur, 0); g.scale(-1, 1); }
        dessinerMonde(g);
        g.setTransform(droit);
    }
    private void dessinerMonde(Graphics2D g) {
        if (Triche.decor != null || scenario == null || !scenario.fond(g))
            dessinerDecor(g, decor());
        if (regle().toutSeule()) { scenario.dessinerDessus(g); return; }
        if (vannes != null) vannes.dessinerSol(g); else if (!enMission() && decor().equals("desert")) Vannes.dessinerBornes(g);
        if (enMission()) scenario.dessinerSol(g);
        for (Cadavre c : cadavres) c.dessiner(g);
        if (scenario != null && !enMission()) scenario.dessinerSol(g);
        List<Joueur> devant = new ArrayList<>(joueurs), enfumes = new ArrayList<>(), derriere = new ArrayList<>();
        if (surprises != null) for (Joueur j : joueurs) if (surprises.derriere(j)) { devant.remove(j); derriere.add(j); }   // (un train passe devant lui)
        if (surprises != null) {
            for (Monstre z : monstres) if (surprises.derriere(z)) dessiner(g, z);
            dessiner(g, derriere);
            surprises.dessinerTrain(g);
            surprises.dessinerCaisse(g);
        }
        for (Monstre z : monstres) if (surprises == null || !surprises.derriere(z)) dessiner(g, z);
        effets.dessiner(g);
        piste.dessiner(g);
        pluie.dessiner(g);
        for (Joueur j : List.copyOf(devant)) if (fumee.surJoueur(j)) { devant.remove(j); enfumes.add(j); }
        dessiner(g, enfumes);
        fumee.dessiner(g);
        if (vagues != null) vagues.dessinerBarricade(g);
        for (Boss.Attaque a : attaques) a.dessiner(g);
        tirs.dessiner(g);
        for (Joueur j : joueurs) j.pouvoir.dessiner(g);
        dessiner(g, devant);
        if (surprises != null) surprises.dessinerBrouillard(g);
        if (vannes != null) vannes.dessinerDessus(g);
        tempete.dessiner(g);
        nuit.dessiner(g);
        for (Joueur j : joueurs) j.pouvoir.dessinerEtoiles(g);
        if (vengeance != null) vengeance.dessiner(g);
        if (surprises != null) surprises.dessinerAlerte(g);
        if (scenario != null) scenario.dessinerDessus(g);
        for (Joueur j : joueurs) j.pouvoir.dessinerFlash(g);
        if (classique != null && classique.voile() > 0) { alpha(g, classique.voile()); rect(g, 0, 0, Monde.largeur + 1, Monde.HAUTEUR, "#000000"); alpha(g, 1); }
        if (Triche.contacts) Triche.dessinerContacts(g, this);
    }
    /** Du plus loin au plus proche : celui du bas passe devant. */
    private void dessiner(Graphics2D g, List<Joueur> l) { l.sort(Comparator.comparingDouble(j -> j.y)); for (Joueur j : l) j.dessiner(g, horloge); }
    private void dessiner(Graphics2D g, Monstre z) {
        if (z instanceof MagicalGirl m) m.dessinerAnnonce(g);
        var droit = g.getTransform();
        g.translate(z.sursaut(), 0);
        if (z.aLEnvers()) { g.translate(2 * z.x + z.taille, 0); g.scale(-1, 1); }
        z.dessiner(g);
        g.setTransform(droit);
        if (z == boss || z.sousTerre()) return;
        if (z.pv < z.pvMax) { rect(g, z.x + 8, z.y - 6, z.taille - 16, 4, "#440000"); rect(g, z.x + 8, z.y - 6, (z.taille - 16) * z.pv / z.pvMax, 4, "#ff3333"); }
        if (z.acclame > 0) confettis(g, z);
        if (z.traque > Monstre.TRAQUE - 0.8) texte(g, "!", z.cx(), z.y - 6, police(20, true, 0), "#ffe14d", 0, "#000000");
    }
    private static void confettis(Graphics2D g, Monstre z) {
        String[] couleurs = { "#ffe060", "#e84a7a", "#5ac8e0", "#f4f0e0" };
        for (int k = 0; k < 4; k++) rect(g, z.x + z.taille * 0.35 + k * 6, z.y - 2 - (1 - (z.acclame * 1.6 + k * 0.25) % 1) * 12, 3, 2, couleurs[k]);
    }
}
