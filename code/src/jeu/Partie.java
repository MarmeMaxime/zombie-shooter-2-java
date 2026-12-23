package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.*;

/** Une partie, du premier zombie à la dernière vie. Elle ne connaît ni la fenêtre, ni les menus. */
final class Partie {
    static final double DT_MAX = 0.05;
    private static final int PRIX_VIE = 100, PRIX_VIE_MAX = 400;

    final boolean hardcore, cafe;                 // cafe : le café bizarre, avec les règles du hardcore
    final Joueur joueur;
    final Suivi suivi;
    final Tirs tirs = new Tirs(this);
    final Pouvoir pouvoir;
    final Effets effets = new Effets();
    final Fumee fumee = new Fumee();
    final Danseur.Piste piste = new Danseur.Piste(this);
    final Triche.Pluie pluie = new Triche.Pluie(this);
    final Nuit nuit = new Nuit(this);
    final Vagues vagues;                          // null en Classique
    final Scenario scenario;                      // l'entraînement, une mission… (null sinon)
    Dialogue dialogue;                            // celui de l'écran, où parle le Sergent (null pour les essais sans écran)
    final List<Monstre> monstres = new ArrayList<>();
    final List<Boss.Attaque> attaques = new ArrayList<>();
    final List<Cadavre> cadavres = new ArrayList<>();
    final Map<Espece, Integer> victimes = new EnumMap<>(Espece.class);
    private final Map<Espece, Double> chronos = new EnumMap<>(Espece.class);

    boolean enCours = true;
    int score, gagnes, vies = 3, viesPerdues, prixVie = PRIX_VIE, bossApparus;
    double temps, horloge;
    Boss boss;
    String bandeau = "";
    double ageBandeau = 9;
    private double prochainBoss = 180, chronoGrognement = 2, tremble, dureeTremble = 1, forceTremble;

    Partie(Perso perso, boolean hardcore, boolean modeVagues) { this(perso, hardcore, modeVagues, false); }
    Partie(Perso perso, boolean hardcore, boolean modeVagues, boolean cafe) { this(perso, hardcore, modeVagues, cafe, null); }
    Partie(Perso perso, boolean hardcore, Scenario s) { this(perso, hardcore, false, false, s); }
    Partie(Perso perso, boolean hardcore, boolean modeVagues, boolean cafe, Scenario s) {
        scenario = s;
        if (s != null) s.p = this;
        this.hardcore = hardcore || cafe;
        this.cafe = cafe;
        joueur = new Joueur(perso);
        suivi = new Suivi(this);
        pouvoir = new Pouvoir(this);
        vagues = modeVagues ? new Vagues(this) : null;
        if (vagues != null) vagues.demarrer();
    }

    /** Où ranger ses records. */
    String regles() { return cafe ? "cafe" : hardcore ? "hardcore" : "normal"; }
    void bandeau(String texte) { bandeau = texte; ageBandeau = 0; }
    /** Ce que la mission change aux tirs, au pouvoir et aux monstres. */
    Regle regle() { return scenario == null ? Scenario.AUCUNE : scenario.regle(); }
    boolean enMission() { return scenario instanceof Mission; }
    /** Le monde recule (on avance sur une route) : les monstres et tout ce qui est posé par terre. */
    void decalerMonde(double dx) {
        for (Monstre z : monstres) z.x -= dx;
        for (Cadavre c : cadavres) c.decaler(dx);
        effets.decaler(dx);
        fumee.decaler(dx);
    }

    /** Tremblement de l'écran, de 1 (léger) à 4 (fort). */
    void secouer(int force) {
        int niveau = Math.min(4, force);
        forceTremble = Confort.doux(new double[] { 2, 4, 7, 11 }[niveau - 1]);
        tremble = dureeTremble = new double[] { 0.5, 0.6, 0.75, 0.84 }[niveau - 1];
    }
    double decalageX() { return tremble > 0 ? forceTremble * Math.sin(horloge * 70) * tremble / dureeTremble : 0; }
    double decalageY() { return tremble > 0 ? forceTremble * 0.6 * Math.cos(horloge * 83) * tremble / dureeTremble : 0; }

    /* ---------- Un pas de jeu ---------- */
    void maj(double dt) {
        if (Triche.actives()) suivi.actif = false;   // une partie trichée ne compte pas
        temps += dt;
        horloge += dt;
        ageBandeau += dt;
        tremble = Math.max(0, tremble - dt);
        if (regle().toutSeule()) { scenario.maj(dt); suivi.maj(dt); return; }   // la boxe remplace tout le reste
        joueur.maj(dt, this);
        pouvoir.maj(dt);
        tirs.maj(dt);
        if (Triche.gel) majCorps(dt); else majMonstres(dt);
        nuit.maj(dt);
        piste.maj(dt);
        pluie.maj(dt);
        suivi.maj(dt);
    }

    private void majMonstres(double dt) {
        grogner(dt);
        if (scenario != null) scenario.maj(dt); else if (vagues != null) vagues.maj(dt); else apparitions(dt);
        // Attention : perdre la dernière vie pendant la boucle arrête la partie, pas la liste
        for (Boss.Attaque a : List.copyOf(attaques)) if (!a.maj(dt)) attaques.remove(a);
        Boite zone = joueur.boite();
        for (int i = monstres.size() - 1; i >= 0; i--) {   // à l'envers : les nouveaux arrivent en fin de liste
            if (i >= monstres.size()) continue;   // (celui d'avant en a emporté d'autres avec lui)
            Monstre z = monstres.get(i);
            if (!z.vu) { z.vu = true; suivi.rencontre(z.espece); }
            if (!z.avancer(dt)) { monstres.remove(z); continue; }
            if (z.acclame > 0) { z.acclame -= dt; z.x -= z.vitesseActuelle * 0.5 * Monde.echelleX * dt; }
            if (zone.touche(z.boite()) || z.x + z.taille < 0) {
                monstres.remove(z);
                if (z != boss) { if (z instanceof Chanteuse) z.meurt(); perdreVie(); continue; }
                finBoss();
                secouer(3);
                if (!enMission()) for (int k = scenario != null && scenario.unSeulCoup() ? 2 : 0; k < 3; k++) perdreVie();   // (dans une mission, il est dans le camp : c'est un échec)
            }
        }
        regle().apres(dt);
        effets.maj(dt);
        fumee.maj(dt);
        majCorps(dt);
    }
    private void majCorps(double dt) {
        for (Cadavre c : cadavres) c.maj(dt);
        cadavres.removeIf(Cadavre::fini);
    }

    private void grogner(double dt) {
        chronoGrognement -= dt;
        if (chronoGrognement > 0 || monstres.isEmpty()) return;
        chronoGrognement = Math.max(1.5, (2.5 + Math.random() * 4) / Math.sqrt(monstres.size()));
        Monstre z = monstres.get((int) (Math.random() * monstres.size()));
        if (z != boss) Son.effet(z.espece == Espece.TANK ? "grognementTank" : "grognement");
    }

    /* ---------- Apparitions du mode Classique ---------- */
    private double intervalle(Espece e) {
        if (e == Espece.NORMAL) return Math.max(hardcore ? 1.8 : 1.5, 2.5 - temps * 0.005);
        return hardcore ? e.intervalleH : e.intervalleN;
    }
    void apparitions(double dt) {
        if (boss != null) return;   // pendant un boss, seules ses invocations
        if (temps >= prochainBoss) { faireVenirBoss(); return; }
        int speciaux = 0;
        for (Monstre z : monstres) if (z.espece.intervalleH > 0) speciaux++;
        for (Espece e : Espece.values()) {
            if (e != Espece.NORMAL && intervalle(e) <= 0 || temps < (hardcore ? e.premiereH : e.premiereN)) continue;
            double chrono = chronos.merge(e, dt, Double::sum);
            if (chrono < intervalle(e)) continue;
            boolean special = e != Espece.NORMAL;
            if (special && speciaux >= (hardcore ? 4 : 3)) continue;   // il attend une place
            chronos.put(e, 0.0);
            ajouter(Triche.voulue(e));
            if (special) {   // il prend la place d'une partie d'un zombie normal
                speciaux++;
                chronos.merge(Espece.NORMAL, -e.remplacement * intervalle(Espece.NORMAL), Double::sum);
            }
        }
    }

    Monstre ajouter(Espece e) {
        Monstre z = e.creer(this);
        if (Triche.taille != 1 && !e.estBoss()) z.tailler(Triche.taille);
        z.apparait();
        monstres.add(z);
        return z;
    }

    void faireVenirBoss() { faireVenirBoss(Espece.BOSS[bossApparus++ % Espece.BOSS.length]); }
    void faireVenirBoss(Espece e) {
        boss = (Boss) ajouter(e);
        Son.effet("bossArrive");
        secouer(2);
    }
    void finBoss() {
        boss = null;
        attaques.clear();   // ce qu'il avait encore en l'air retombe sans effet
        prochainBoss = temps + 180;
    }

    /* ---------- Coups reçus et donnés ---------- */
    void toucher(Monstre z, double degats, int tir) {
        if (!monstres.contains(z)) return;   // déjà mort
        degats = z.degats(degats, tir);
        if (degats < 0) return;
        z.pv -= degats;
        if (z.pv > 0) { z.blesse(); return; }
        monstres.remove(z);
        if (!z.pasDeCadavre()) cadavres.add(new Cadavre(this, z));
        z.meurt();
        int points = (int) Math.round(z.espece.points * nuit.bonus());
        score += points;
        gagnes += points;
        Son.effet("mort");
        if (z.espece == Espece.POURRI) return;   // son buste continue : une seule victime pour les deux
        victimes.merge(z.espece, 1, Integer::sum);
        pouvoir.victime();
        if (z == boss) { finBoss(); secouer(4); Son.effet("bossMort"); }
        suivi.victime(z.espece, tir);
        Conseils.scoreVert(this);
        if (scenario != null) scenario.tue(z);
    }

    void perdreVie() {
        if (!enCours || scenario != null && (scenario.termine() || scenario.finale())) return;
        if (scenario != null && scenario.intouchable()) return;
        if (Triche.invincible || scenario != null && scenario.sansDanger()) { Son.effet("degat"); joueur.touche(); return; }
        if (vagues != null && vagues.gilet()) return;
        vies--;
        viesPerdues++;
        suivi.degat();
        Son.effet("degat");
        Manette.vibrer(1, 200);
        joueur.touche();
        if (vies <= 0 && (vagues == null || !vagues.trousse()) && (scenario == null || !scenario.releve())) enCours = false;
    }

    /** Les vies s'achètent-elles ici ? */
    boolean achat() { return scenario == null || !scenario.sansAchat(); }
    boolean viePossible() { return achat() && score >= prixVie; }
    /** V en Classique, ou le bouton entre deux vagues (là, le prix n'a pas de plafond). */
    boolean acheterVie() {
        if (!viePossible()) return false;
        score -= prixVie;
        vies++;
        prixVie = (int) (prixVie * 1.5);
        if (vagues == null) prixVie = Math.min(PRIX_VIE_MAX, prixVie);
        return true;
    }

    /* ---------- Dessin ---------- */
    /** Un décor existe en beaucoup de largeurs : toutes les 8, ou celles des écrans courants (puis toutes les 40, très large). On prend le premier
     *  assez grand et on le dessine sans jamais l'étirer : ce qui dépasse sort de l'écran. */
    static void dessinerDecor(Graphics2D g, String nom) { dessinerDecor(g, nom, Monde.largeur); }
    static void dessinerDecor(Graphics2D g, String nom, double largeur) {
        int choix = choixDecor(nom, largeur - 0.5);
        image(g, Images.une("decors/" + nom + "-" + choix), 0, 0, Math.max(choix, largeur - 0.5), Monde.HAUTEUR);   // (au-delà de 1440, il faut bien étirer)
    }
    private static int choixDecor(String nom, double l) {
        int choix = (int) Math.min(1440, 600 + 8 * Math.ceil(Math.max(0, l - 600) / 8));
        while (choix < 1440 && !Images.existe("decors/" + nom + "-" + choix)) choix += 8;
        return choix;
    }
    /** La vraie largeur du décor choisi : ce qui est animé par-dessus se place d'après elle. */
    static double largeurDecor(String nom, double largeur) { return Math.max(choixDecor(nom, largeur - 0.5), largeur - 0.5); }

    void dessiner(Graphics2D g) {
        AffineTransform droit = g.getTransform();
        if (scenario != null && scenario.miroir()) { g.translate(Monde.largeur, 0); g.scale(-1, 1); }
        dessinerMonde(g);
        g.setTransform(droit);
    }
    private void dessinerMonde(Graphics2D g) {
        if (Triche.decor != null || scenario == null || !scenario.fond(g))
            dessinerDecor(g, Triche.decor != null ? Triche.decor : scenario != null ? scenario.decor() : vagues == null ? "desert" : vagues.decor());
        if (regle().toutSeule()) { scenario.dessinerDessus(g); return; }
        if (enMission()) scenario.dessinerSol(g);
        for (Cadavre c : cadavres) c.dessiner(g);
        if (scenario != null && !enMission()) scenario.dessinerSol(g);
        Surprises surprises = vagues == null ? null : vagues.surprises;
        boolean derriere = surprises != null && surprises.derriere(joueur);   // (un train passe devant lui)
        if (surprises != null) {
            for (Monstre z : monstres) if (surprises.derriere(z)) dessiner(g, z);
            if (derriere) joueur.dessiner(g, horloge);
            surprises.dessinerTrain(g);
            surprises.dessinerCaisse(g);
        }
        for (Monstre z : monstres) if (surprises == null || !surprises.derriere(z)) dessiner(g, z);
        effets.dessiner(g);
        piste.dessiner(g);
        pluie.dessiner(g);
        boolean enfume = derriere || fumee.surJoueur(joueur);
        if (enfume && !derriere) joueur.dessiner(g, horloge);
        fumee.dessiner(g);
        if (vagues != null) vagues.dessinerBarricade(g);
        for (Boss.Attaque a : attaques) a.dessiner(g);
        tirs.dessiner(g);
        pouvoir.dessiner(g);
        if (!enfume) joueur.dessiner(g, horloge);
        if (surprises != null) surprises.dessinerBrouillard(g);
        nuit.dessiner(g);
        pouvoir.dessinerEtoiles(g);
        if (surprises != null) surprises.dessinerAlerte(g);
        if (scenario != null) scenario.dessinerDessus(g);
        pouvoir.dessinerFlash(g);
        if (Triche.contacts) Triche.dessinerContacts(g, this);
    }
    private void dessiner(Graphics2D g, Monstre z) {
        if (z instanceof MagicalGirl m) m.dessinerAnnonce(g);
        var droit = g.getTransform();
        if (z.aLEnvers()) { g.translate(2 * z.x + z.taille, 0); g.scale(-1, 1); }
        z.dessiner(g);
        g.setTransform(droit);
        if (z == boss || z.sousTerre()) return;
        if (z.pv < z.pvMax) { rect(g, z.x + 8, z.y - 6, z.taille - 16, 4, "#440000"); rect(g, z.x + 8, z.y - 6, (z.taille - 16) * z.pv / z.pvMax, 4, "#ff3333"); }
        if (z.acclame > 0) confettis(g, z);
    }
    private static void confettis(Graphics2D g, Monstre z) {
        String[] couleurs = { "#ffe060", "#e84a7a", "#5ac8e0", "#f4f0e0" };
        for (int k = 0; k < 4; k++) rect(g, z.x + z.taille * 0.35 + k * 6, z.y - 2 - (1 - (z.acclame * 1.6 + k * 0.25) % 1) * 12, 3, 2, couleurs[k]);
    }
}
