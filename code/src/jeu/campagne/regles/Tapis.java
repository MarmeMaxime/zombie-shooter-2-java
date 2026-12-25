package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.*;
import jeu.base.Boite;
import jeu.base.Confort;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Decors;
import jeu.campagne.Mission;
import jeu.monstres.Cadavre;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.partie.Bavardage;
import jeu.persos.Joueur;

/** « Retour à l'envoyeur » : trois tapis roulants qui s'emballent ou repartent en arrière, et des caisses à attraper au bout. */
public class Tapis extends Regle {
    private enum Marche { ARRET("#5a1c18"), NORMAL("#60e070"), EMBALLE("#ff9020"), ARRIERE("#50b0ff"); final String voyant; Marche(String v) { voyant = v; } String cle() { return name().toLowerCase(); } }
    private static final class Bande { double v, reste, alerte, defile; Marche marche = Marche.ARRET, vers; }
    private static final class Caisse { int k; double x, tombe; boolean prise; boolean la() { return !prise && tombe == 0; } }
    private static final class Eclats { double x, y, age; }
    private static final double COTE = 34;

    private Bavardage paroles;
    private final Bande[] bandes = { new Bande(), new Bande(), new Bande() };
    private final List<Caisse> caisses = new ArrayList<>();
    private final List<Eclats> eclats = new ArrayList<>();
    private double temps, finale = -1, prochaineCaisse = 2, prochainEvenement = 9, secousse;
    private int prises, derniere = -1, coups;
    private boolean enMarche, foudre, casse, raymondAttendu;
    private Monstre raymond;

    private double part() { return finale < 0 ? 0 : Math.min(1, finale / mode("finale")); }
    private double entre(String cle) { double[] v = d.de(cle).mode(p.hardcore).liste().stream().mapToDouble(Donnees::nombre).toArray(); return Monde.hasard(v[0], v[1]); }
    private void uneFois(String sujet) { if (d.de("repliques").a(sujet)) paroles.uneFois(sujet, d.de("repliques").liste(sujet)); }
    private static void regler(Bande b, Marche m, double duree) { b.marche = m; b.reste = duree; b.vers = null; }

    @Override public void demarrer() { paroles = new Bavardage(m, 3.8); }
    @Override public void terminer(boolean victoire) { if (victoire && !casse && !m.bebe) Mission.exploit("caissesIntactes", 1); }
    @Override public double cible() {
        return caisses.stream().filter(Caisse::la).min(Comparator.comparingDouble(c -> c.x)).filter(c -> c.x < Monde.largeur * 0.6).map(c -> Decors.LIGNES[c.k]).orElse(Double.NaN);
    }
    @Override public Donnees apparition() { return finale < 0 ? Donnees.RIEN : m.d.de("apparition").mode(p.hardcore).avec(d.de("partsFinale")); }
    @Override public void apparu(Monstre z, Donnees a) { if (raymondAttendu && z.espece == Espece.NORMAL) { raymondAttendu = false; raymond = z; uneFois("raymond"); } }

    @Override public boolean maj(double dt) {
        temps += dt;
        secousse = Math.max(0, secousse - dt);
        for (Eclats e : eclats) e.age += dt;
        eclats.removeIf(e -> e.age >= 0.6);
        if (!enMarche && temps > d.nombre("demarrage")) {
            enMarche = true;
            for (Bande b : bandes) regler(b, Marche.NORMAL, 0);
            Son.effet("foudre");
            p.bandeau(d.texte("bandeau"));
            uneFois("debut");
        }
        majBandes(dt);
        majCaisses(dt);
        if (finale >= 0) {
            finale += dt;
            if (part() >= 0.5) uneFois("brutusArrive");
            if (coups < d.liste("coups").size() + (int) (part() * 4)) cogner();
        }
        paroles.maj(dt);
        if (part() >= 1) m.terminer(true);
        return false;
    }
    private void cogner() { coups++; secousse = 0.5; Son.effet("impactTerre"); p.secouer(2); }   // Brutus, dehors, contre le mur

    private void majBandes(double dt) {
        for (Bande b : bandes) {
            if (b.vers != null && (b.alerte -= dt) <= 0) { Marche vers = b.vers; regler(b, vers, d.de("duree").nombre(vers.cle())); uneFois(vers.cle()); }
            if (b.reste > 0 && (b.reste -= dt) <= 0) b.marche = Marche.NORMAL;
            double but = d.nombre("vitesse") * switch (b.marche) { case ARRET -> 0; case NORMAL -> 1; case EMBALLE -> d.nombre("emballe"); case ARRIERE -> -d.nombre("arriere"); };
            b.v += Monde.borner(but - b.v, -420 * dt, 420 * dt);
            b.defile += b.v * Monde.echelleX * dt;
        }
        if (enMarche && (prochainEvenement -= dt) <= 0) {
            List<Bande> libres = Arrays.stream(bandes).filter(b -> b.marche == Marche.NORMAL && b.vers == null).toList();
            if (!libres.isEmpty()) {
                Bande b = libres.get((int) (Math.random() * libres.size()));
                b.vers = Math.random() < d.nombre("partArriere") ? Marche.ARRIERE : Marche.EMBALLE;
                b.alerte = d.nombre("prevenir");
                Son.effet("clang");
            }
            prochainEvenement = entre("evenements") * (finale < 0 ? 1 : 0.6);
        }
        boolean eclair = p.pouvoir.foudroie();
        if (eclair && !foudre && enMarche) { for (Bande b : bandes) regler(b, Marche.ARRIERE, d.de("duree").nombre("foudre")); uneFois("foudre"); }
        foudre = eclair;
        for (Monstre z : p.monstres) if (!z.espece.estBoss() && !z.sousTerre()) z.x = Math.min(Math.max(z.x, Monde.largeur), z.x + porter(z.cx(), z.y, dt));
        for (Cadavre c : p.cadavres) c.decaler(-porter(c.milieu(), c.y(), dt));
        p.fumee.porter((x, y) -> porter(x, y - 58, dt));
    }
    private double porter(double x, double y, double dt) {
        if (x < Decors.FIN_TAPIS) return 0;
        for (int k = 0; k < 3; k++) if (Math.abs(y - Decors.LIGNES[k]) <= Decors.DEMI_TAPIS) return -bandes[k].v * Monde.echelleX * dt;
        return 0;
    }

    private void majCaisses(double dt) {
        if (enMarche && finale < 0 && (prochaineCaisse -= dt) <= 0 && caisses.stream().filter(Caisse::la).count() < d.nombre("ensemble")) {
            Caisse c = new Caisse();
            int n = (int) (Math.random() * (derniere < 0 ? 3 : 2));
            c.k = derniere = derniere >= 0 && n >= derniere ? n + 1 : n;
            c.x = Monde.largeur + 4;
            caisses.add(c);
            prochaineCaisse = entre("cadence");
        }
        for (Caisse c : List.copyOf(caisses)) {
            if (!c.la()) { c.tombe += dt; continue; }
            c.x = Math.min(Monde.largeur + 4, c.x - bandes[c.k].v * Monde.echelleX * dt);
            if (c.x > Decors.FIN_TAPIS) continue;
            if (Math.abs(p.joueur.y - Decors.LIGNES[c.k]) <= d.nombre("zone")) { attraper(c); continue; }
            c.tombe = dt;   // dans la trappe : une autre viendra
            Son.effet("clang");
            uneFois("ratee");
            prochaineCaisse = Math.min(prochaineCaisse, 2.5);
        }
        caisses.removeIf(c -> c.tombe > 0.4);
    }
    private void attraper(Caisse c) {
        c.prise = true;
        prises++;
        Son.effet("pouvoirPret");
        uneFois("prise" + prises);
        if (prises == d.nombre("raymond")) raymondAttendu = true;
        if (d.liste("coups").stream().anyMatch(n -> n.nombre() == prises)) cogner();
        if (prises < d.nombre("caisses") || finale >= 0) return;
        finale = 0;
        caisses.removeIf(o -> o != c);
        p.bandeau(d.texte("bandeauFinale"));
        uneFois("finale");
    }
    @Override public boolean arrete(Boite t) {
        for (Caisse c : caisses) {
            double y = Decors.LIGNES[c.k];
            if (!c.la() || c.x >= Monde.largeur - 8 || !t.touche(new Boite(c.x + 2, y + 18, COTE - 4, 34))) continue;
            casse = true;
            caisses.remove(c);
            Eclats e = new Eclats();
            e.x = c.x + COTE / 2; e.y = y + 42;
            eclats.add(e);
            Son.effet("eboulement");
            p.fumee.lacher(e.x, y + 36, y + 56, (int) mode("cartouches"));
            uneFois("cassee");
            prochaineCaisse = Math.min(prochaineCaisse, 2.5);
            return true;
        }
        return false;
    }
    /** Un tir du perso à cette hauteur toucherait une caisse avant ce x (pour les essais). */
    public boolean gene(double y, double x) { return caisses.stream().anyMatch(c -> c.la() && c.x < x && y + Joueur.CANON_Y + 10 > Decors.LIGNES[c.k] + 18 && y + Joueur.CANON_Y < Decors.LIGNES[c.k] + 52); }
    @Override public boolean epargne(double y, double x) { return gene(y, x); }
    @Override public double elan() { return d.nombre("vitesse") * d.nombre("emballe") * 0.6 * Monde.echelleX; }
    @Override public boolean pouvoirPermis() { return finale >= 0; }
    @Override public boolean tue(Monstre z) { if (z == raymond) uneFois("adieuRaymond"); return true; }
    @Override public String hud() { return finale < 0 ? "📦 " + prises + " / " + (int) d.nombre("caisses") : "🔓 Bureau : " + (int) (100 * part()) + " %"; }

    @Override public void dessinerSol(Graphics2D g) {
        if (prises < 2) Decors.brutusCoince(g, temps);
        Decors.murBrutus(g, coups / (d.liste("coups").size() + 4.0), secousse);
        for (int k = 0; k < 3; k++) {
            Bande b = bandes[k];
            boolean eteint = b.vers != null && (int) (b.alerte * 8) % 2 == 1;
            Decors.tapis(g, Monde.largeur, k, b.defile, (eteint ? Marche.ARRET : b.vers != null ? b.vers : b.marche).voyant);
        }
        for (Caisse c : caisses) {
            double x = Math.round(c.x), y = Decors.LIGNES[c.k] + 22, f = Math.min(1, c.tombe / 0.4);
            if (c.prise) { alpha(g, 1 - f); Decors.poser(g, Decors.CAISSE, x - f * 60, y - Math.sin(f * Math.PI) * 14); alpha(g, 1); }
            else if (c.tombe > 0) { double l = COTE * (1 - f); image(g, Decors.CAISSE, x - 20 * f + (COTE - l) / 2, y + 4 + (COTE - l) / 2, l, l); }
            else { teinte(g, 0x08080A, 0.4); rect(g, x + 3, y + 8, COTE, COTE - 6); Decors.poser(g, Decors.CAISSE, x, y); }
        }
        Decors.pile(g, prises);
        Decors.serrure(g, finale < 0 ? -1 : part(), temps);
    }
    @Override public void dessinerDessus(Graphics2D g) {
        for (Eclats e : eclats) {
            alpha(g, 1 - e.age / 0.6);
            for (int k = 0; k < 12; k++) {
                double a = k * 0.55, v = 40 + k * 37 % 60;
                pave(g, e.x + Math.cos(a) * v * e.age * 2, e.y + Math.sin(a) * v * e.age * 1.6 + 120 * e.age * e.age, 9 - k % 3 * 2, 3, k % 2 == 1 ? "#b08850" : "#8a6434");
            }
        }
        alpha(g, 1);
        if (raymond != null && p.monstres.contains(raymond))   // son chapeau de pot de départ
            motif(g, Math.round(raymond.x + raymond.taille * 0.46), Math.round(raymond.y + raymond.etape % 2), "0,-11,2,2,ffe060 -1,-9,4,2,e84a7a -2,-7,6,2,f4f0e0 -3,-5,8,2,e84a7a -4,-3,10,2,f4f0e0 -5,-1,12,2,e84a7a");
        if (Math.sin(temps * 2.1) + Math.sin(temps * 13.7) > 1.75) { teinte(g, 0x060A12, Confort.doux(0.16)); rect(g, 0, 0, Monde.largeur, Monde.HAUTEUR); }   // les néons fatiguent
    }
    @Override public String resume() { return "Récupérer " + (int) d.nombre("caisses") + " caisses marquées, puis ouvrir le bureau"; }
}
