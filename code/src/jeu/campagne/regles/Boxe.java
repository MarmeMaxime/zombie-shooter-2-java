package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Dessin;
import jeu.base.Donnees;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.boxe.Ring;
import jeu.campagne.Mission;
import jeu.commandes.Commande;
import jeu.commandes.Manette;
import jeu.partie.Orateur;
import jeu.partie.Triche;
import jeu.persos.Joueur;
import jeu.persos.Perso;
import jeu.persos.Tenue;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** « Le Ring » : Brutus contre Gégé, à mains nues. On frappe, on esquive au « ! », on contre ; la rage donne l'uppercut. */
public class Boxe extends Regle {
    private enum Coup { GARDE, JAB, DIRECT, UPPERCUT, ESQUIVE, SONNE, KO, VICTOIRE }
    private enum Geste { ATTENTE, GARDE, ARMER, FRAPPE, RECUP, OUVERT, RUGIR, KO }
    private static final double ECH = 2.25, SOL = Ring.SOL;

    /** Un des deux boxeurs : ce qu'il fait, et depuis quand. */
    private static class Boxeur<E> {
        double pv, max, age, duree;
        E etat;
        Boxeur(E etat, double pv) { this.etat = etat; this.pv = max = pv; }
        void changer(E e, double d) { etat = e; age = 0; duree = d; }
        double part() { return Math.max(0, pv / max); }
        double avance() { return duree > 0 ? age / duree : 0; }
    }

    private Donnees r;
    private Boxeur<Coup> b;
    private Boxeur<Geste> g;
    private Ring ring;
    private boolean lance, frappe, direct, avantTir, avantEsquive, rate, parfait, feinte, premier, rugira, issue;
    private double t, debut, fin, repos, rage, esquive = -9, flash, ageCri;
    private int serie, phase = 1, combo, bloques, parfaits;
    private String cri = "";

    @Override public void demarrer() {
        r = d.mode(p.hardcore);
        b = new Boxeur<>(Coup.GARDE, 100);
        g = new Boxeur<>(Geste.ATTENTE, r.nombre("pv"));
        ring = new Ring();
    }
    /** Après la présentation : la cloche sonne. */
    @Override public void go() {
        if (lance) return;
        lance = true;
        debut = t;
        g.changer(Geste.GARDE, 1.2);
        Son.effet("cloche");
        mot("COMBAT !", Monde.largeur / 2, 150, "#ffd060", 26, 1.4);
    }
    @Override public void terminer(boolean victoire) {
        if (m.bebe) return;
        if (parfaits > Progres.compte("campagne.exploit.esquivesParfaites")) Mission.exploit("esquivesParfaites", parfaits);
        if (victoire && b.pv >= 100) Mission.exploit("gegeIntouchable", 1);
        Sauvegarde.sauver();
        Progres.verifierSucces();
    }
    @Override public boolean toutSeule() { return true; }
    @Override public String hud() { return ""; }
    @Override public String resume() { return "Battre Gégé sur le ring"; }
    boolean combat() { return lance && fin == 0; }
    /** Gégé est ouvert : c'est le moment de contrer (pour les essais). */
    boolean ouvert() { return g.etat == Geste.OUVERT || g.etat == Geste.RUGIR; }
    public boolean impactDans(double s) { return g.etat == Geste.ARMER && g.duree - g.age < s; }

    /* ---------- Outils ---------- */
    private void mot(String s, double x, double y, String c, double taille, double duree) { ring.mot(s, x, y, c, taille, duree); }
    private void eclat(double x, double y, boolean gros) { ring.eclat(x, y, gros); }
    private void enrager(double n) { rage = Math.min(100, rage + n); }
    private void chauffer(double n) { ring.chauffer(n); }

    /* ---------- Brutus ---------- */
    private void changer(Coup c, double duree) { b.changer(c, duree); frappe = false; }
    @Override public boolean commande(Commande c, boolean appui) {
        if (c == Commande.POUVOIR && appui && lance && (rage >= 100 || Triche.pouvoir) && (b.etat == Coup.GARDE || b.etat == Coup.JAB || b.etat == Coup.DIRECT) && g.etat != Geste.KO) {
            rage = 0;
            changer(Coup.UPPERCUT, 0.55);
        }
        return c == Commande.POUVOIR || c == Commande.VIE;
    }
    private void majBrutus(double dt) {
        Joueur j = p.joueur;
        boolean esq = j.haut || j.bas || Math.abs(j.axe) > 0.5, tir = j.tir || j.tirManette, appuiTir = tir && !avantTir, appuiEsq = esq && !avantEsquive;
        avantTir = tir;
        avantEsquive = esq;
        b.age += dt;
        repos = Math.max(0, repos - dt);
        if (b.etat == Coup.KO || b.etat == Coup.VICTOIRE) return;
        boolean poing = b.etat == Coup.JAB || b.etat == Coup.DIRECT;
        if (lance && appuiEsq && (b.etat == Coup.GARDE || poing && b.age > 0.12) && repos <= 0) {
            changer(Coup.ESQUIVE, 0.4);
            esquive = t;
            Son.effet("esquive");
        } else if (lance && appuiTir && b.etat == Coup.GARDE && repos <= 0) {
            changer(direct ? Coup.DIRECT : Coup.JAB, 0.24);
            direct = !direct;
        }
        if ((b.etat == Coup.JAB || b.etat == Coup.DIRECT) && !frappe && b.age >= 0.08) { frappe = true; toucherGege(false); }   // il touche à la deuxième image
        if (b.etat == Coup.UPPERCUT && !frappe && b.age >= 0.26) { frappe = true; toucherGege(true); }
        if (b.etat == Coup.VICTOIRE || b.etat == Coup.GARDE || b.age < b.duree) return;
        repos = b.etat == Coup.ESQUIVE ? 0.12 : b.etat == Coup.JAB || b.etat == Coup.DIRECT ? 0.06 : repos;
        changer(Coup.GARDE, 0);
    }
    private void toucherGege(boolean uppercut) {
        double x = Monde.largeur / 2 - 4, y = SOL - 150;
        if (g.etat == Geste.KO || g.etat == Geste.ATTENTE) return;
        if (uppercut) {
            blesser(r.nombre("super"), "#ffb040", "UPPERCUT !", true);
            p.secouer(4);
            if (g.pv > 0) g.changer(Geste.OUVERT, 1.1);
        } else if (g.etat == Geste.GARDE || g.etat == Geste.FRAPPE || g.etat == Geste.RECUP) {
            Son.effet("coupBloque");
            mot("BLOQUÉ", x + Monde.hasard(-10, 10), y, "#b8b8c0", 11, 0.6);
            flash = 0.06;
            if (g.etat == Geste.GARDE && ++bloques >= 3) { bloques = 0; g.duree = Math.min(g.duree, g.age + 0.15); }   // à force de taper dans ses gants, il riposte
        } else if (ouvert()) {
            combo++;
            blesser(r.nombre("contre") + (combo - 1) * 2, "#ffd060", combo == 1 ? "CONTRE !" : "CONTRE ×" + combo, combo >= 3);
            enrager(7);
        } else blesser(r.nombre("jab"), "#ffffff", "", false);   // il armait son coup : touché, mais il ne s'arrête pas
    }
    private void blesser(double n, String c, String cri, boolean gros) {
        double x = Monde.largeur / 2 - 4, y = SOL - 150;
        g.pv = Math.max(0, g.pv - n);
        flash = 0.14;
        Son.effet(gros ? "coupFort" : "coupPoing");
        eclat(x - 10 + Monde.hasard(-6, 6), y + Monde.hasard(-10, 10), gros);
        mot("-" + (int) n, x + Monde.hasard(-14, 14), y - 18, c, gros ? 16 : 12, 0.9);
        if (!cri.isEmpty()) mot(cri, x, y - 40, c, 15, 1);
        chauffer(gros ? 0.25 : 0.08);
        if (gros) Son.effet("foule");
        if (g.pv > 0) return;
        g.changer(Geste.KO, 0);
        changer(Coup.VICTOIRE, 0);
        finir(true, 2.6, "K.O. !", "#ffd060");
        chauffer(1);
        Son.effet("foule");
        p.secouer(5);
    }
    private void finir(boolean gagne, double dans, String t, String c) {
        issue = gagne;
        fin = dans;
        Son.effet("cloche");
        mot(t, Monde.largeur / 2, 180, c, 30, dans - 0.3);
    }

    /* ---------- Gégé ---------- */
    private void armer() {
        double a = r.nombre("armer");
        feinte = phase >= 2 && premier && Math.random() < r.nombre("feintes");
        rate = parfait = false;
        g.changer(Geste.ARMER, premier ? a * (phase == 3 ? 0.88 : 1) : Math.max(0.46, a * 0.7));
    }
    private void majGege(double dt) {
        g.age += dt;
        flash = Math.max(0, flash - dt);
        ageCri = Math.max(0, ageCri - dt);
        if (g.etat == Geste.ATTENTE || g.etat == Geste.KO) return;
        int ph = g.part() > 0.66 ? 1 : g.part() > 0.33 ? 2 : 3;
        if (ph > phase) { phase = ph; rugira = true; }
        if (g.etat == Geste.ARMER && feinte && g.age >= g.duree * 0.7) {
            mot("?", Monde.largeur / 2 + 30, SOL - 196, "#ffd060", 16, 0.6);
            feinte = false;
            g.changer(Geste.GARDE, 0.35);
            return;
        }
        if (g.age < g.duree) return;
        switch (g.etat) {
            case GARDE, RECUP -> {
                bloques = 0;
                if (rugira) { rugira = false; rugir(); break; }
                boolean court = Math.random() < 0.5;
                serie = phase == 1 ? 1 : phase == 2 ? (court ? 1 : 2) : court ? 2 : 3;
                premier = true;
                armer();
            }
            case ARMER -> impact();
            case FRAPPE -> {
                premier = false;
                if (--serie > 0 && b.etat != Coup.KO) armer();
                else if (rate) { combo = 0; g.changer(Geste.OUVERT, r.nombre("ouvert") * (parfait ? 1.45 : 1)); }
                else g.changer(Geste.RECUP, 0.5);
            }
            default -> {
                combo = 0;
                double[] garde = r.nombres("garde");
                g.changer(Geste.GARDE, Monde.hasard(garde[0], garde[1]) * (phase == 3 ? 0.7 : 1));
            }
        }
    }
    private void impact() {
        g.changer(Geste.FRAPPE, 0.2);
        Son.effet("esquive");
        if (b.etat == Coup.ESQUIVE) {
            rate = true;
            parfait = t - esquive <= r.nombre("parfait");   // lancée au tout dernier moment
            if (parfait) parfaits++;
            mot(parfait ? "PARFAIT !" : "ESQUIVÉ !", Monde.largeur / 2 - 150, SOL - 150, parfait ? "#7aff9a" : "#c8e8ff", parfait ? 16 : 13, 0.8);
            enrager(parfait ? 15 : 8);
            chauffer(0.1);
        } else if (b.etat == Coup.UPPERCUT) rate = true;
        else if (b.etat != Coup.KO) toucherBrutus();
    }
    private void rugir() {
        g.changer(Geste.RUGIR, 1.6);
        combo = 0;
        cri = phase == 2 ? "Tu frappes comme tu portes : de travers !" : "Je vais te faire monter le piano… avec les dents !";
        ageCri = m.bebe ? 0 : 2.2;
        Son.effet("rugissement");
        chauffer(1);
    }
    private void toucherBrutus() {
        if (m.bebe) { m.rattrapages++; return; }
        p.viesPerdues++;   // (il ne perd pas de vie : ses points de boxeur baissent)
        if (!Triche.invincible) b.pv = Math.max(0, b.pv - r.nombre("degats"));
        changer(Coup.SONNE, 0.5);
        Son.effet("coupFort");
        p.secouer(3);
        Manette.vibrer(1, 150);
        eclat(Monde.largeur / 2 - 92, SOL - 104, true);
        mot("-" + (int) r.nombre("degats"), Monde.largeur / 2 - 110, SOL - 140, "#ff5a4a", 15, 0.9);
        enrager(4);
        chauffer(0.15);
        if (b.pv > 0) return;
        changer(Coup.KO, 0);
        g.changer(Geste.RECUP, 99);
        finir(false, 2.2, "K.O.", "#ff5a4a");
    }

    @Override public boolean maj(double dt) {
        t += dt;
        majBrutus(dt);
        majGege(dt);
        ring.maj(dt);
        if (fin > 0 && (fin -= dt) <= 0) { fin = -1; m.terminer(issue); }
        return true;
    }

    /* ---------- Dessin ---------- */
    private BufferedImage image(String nom) {
        if (m.bebe) return Images.une("campagne/sergent/boxe/" + nom);
        return Images.une(Tenue.dossier(Perso.BRUTUS, Tenue.portee(Perso.BRUTUS)) + "boxe/" + nom);
    }
    private BufferedImage imageBrutus() {
        double k = b.avance();
        return image(switch (b.etat) {
            case JAB -> b.age < 0.08 ? "jab1" : "jab2";
            case DIRECT -> b.age < 0.08 ? "direct1" : "direct2";
            case UPPERCUT -> "uppercut" + (1 + (int) Math.min(2, k * 3.2));
            case ESQUIVE -> k < 0.25 || k > 0.8 ? "esquive1" : "esquive2";
            case SONNE -> "touche";
            case KO -> "ko";
            case VICTOIRE -> "victoire";
            case GARDE -> "garde" + (1 + (int) (t * 6) % 4);
        });
    }
    private BufferedImage imageGege() {
        String nom = switch (g.etat) {
            case ARMER -> g.avance() < 0.45 ? "armer1" : "armer2";
            case FRAPPE -> g.age < 0.08 ? "frappe1" : "frappe2";
            case OUVERT -> "ouvert" + (1 + (int) (t * 4) % 2);
            case RUGIR -> "rugir" + (1 + (int) (t * 8) % 2);
            case KO -> "ko";
            case ATTENTE -> m.dialogue != null && (m.dialogue.bouche(Orateur.GORILLE) || m.dialogue.bouche(Orateur.GORILLE_INCONNU)) ? "parle" : "garde" + (1 + (int) (t * 4) % 4);
            case GARDE, RECUP -> "garde" + (1 + (int) (t * 5) % 4);
        };
        return Images.une("campagne/gege/" + (flash > 0 && g.etat != Geste.KO ? "touche" : nom));
    }
    @Override public void dessinerDessus(Graphics2D ecran) {
        double cx = Monde.largeur / 2;
        ring.derriere(ecran);
        teinte(ecran, 0, 0.35);
        ovale(ecran, cx - 86, SOL - 2, 38, 7);
        ovale(ecran, cx + 40, SOL - 2, 62, 9);
        double dg = switch (g.etat) { case FRAPPE -> -16; case ARMER -> 6; case OUVERT -> -10; case KO -> 20; default -> flash > 0 ? 8 : 0; };
        Dessin.image(ecran, imageGege(), Math.round(cx - 60 + dg), Math.round(SOL - 81 * ECH), 84 * ECH, 84 * ECH);
        double db = switch (b.etat) { case ESQUIVE -> -14; case SONNE -> -18 * (1 - b.age / 0.5); case JAB, DIRECT -> 6; case UPPERCUT -> 10; case KO -> -24; default -> 0; };
        Dessin.image(ecran, imageBrutus(), Math.round(cx - 140 - 8 * ECH + db), Math.round(SOL - 71 * ECH), 80 * ECH, 80 * ECH);
        ring.devant(ecran);
        if (g.etat == Geste.ARMER) cerne(ecran, "!", cx + 30, SOL - 196, 30 * (1 + Math.sin(t * 30) * 0.08), 5, g.avance() > 0.65 ? "#ff4a3a" : "#ffd060", 0);
        if (g.etat == Geste.KO) ring.etoiles(ecran, cx + 128, SOL - 46);
        else if (g.etat == Geste.OUVERT) ring.etoiles(ecran, cx - 10 + dg, SOL - 140);
        ring.eclats(ecran);
        if (ageCri > 0) bulle(ecran, cri, cx + 20, SOL - 222);
        ring.mots(ecran);
        jauges(ecran);
    }
    private static void bulle(Graphics2D g, String s, double x, double y) {
        double l = Math.min(Monde.largeur - 20, largeur(g, s, police(11, true, 0)) + 16), bx = Math.round(Monde.borner(x - l / 2, 10, Monde.largeur - 10 - l));
        rect(g, bx - 1, y - 15, l + 2, 22, "#000000");
        rect(g, bx + 1, y - 13, l - 2, 18, "#ffffff");
        rect(g, Math.round(x) - 3, y + 5, 6, 6);
        texte(g, s, bx + l / 2, y, police(11, true, 0), "#1a1a1a", 0, null);
    }
    private void jauges(Graphics2D ecran) {
        double large = Monde.largeur, l = Math.min(260, large * 0.36), y = 124;
        Ring.jauge(ecran, 16, l, b.part(), b.pv > 35 ? "#4ad060" : "#e83a3a", m.bebe ? "SERGENT" : "BRUTUS", false);
        Ring.jauge(ecran, large - 16 - l, l, g.part(), "#e8a030", "GÉGÉ", true);
        teinte(ecran, 0, 0.6); rect(ecran, 14, y + 14, l * 0.6 + 4, 8);
        rect(ecran, 16, y + 16, l * 0.6 * rage / 100, 4, rage >= 100 && (int) (t * 6) % 2 == 1 ? "#fff0a0" : "#ff8a2a");
        if (rage >= 100) cerne(ecran, "★ UPPERCUT PRÊT (" + Commande.POUVOIR.libelle() + ")", 26 + l * 0.6, y + 22, 10, 3, "#ffd060", -1);
        double depuis = t - debut;
        if (m.bebe || !lance || depuis >= 10) return;
        String s = Commande.TIR.libelle() + " : frapper · " + Commande.HAUT.libelle() + "/" + Commande.BAS.libelle() + " : esquiver au « ! » · " + Commande.POUVOIR.libelle() + " : uppercut";
        double lt = Math.min(large - 12, largeur(ecran, s, police(11, true, 0)) + 20);
        alpha(ecran, 0.75 * Math.min(1, (10 - depuis) / 1.5)); rect(ecran, large / 2 - lt / 2, 372, lt, 20, "#000000");
        alpha(ecran, Math.min(1, (10 - depuis) / 1.5)); texte(ecran, s, large / 2, 386, police(11, true, 0), "#ffffff", 0, null);
        alpha(ecran, 1);
    }
}
