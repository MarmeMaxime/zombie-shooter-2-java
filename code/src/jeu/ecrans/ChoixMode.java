package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Donnees;
import jeu.base.Images;
import jeu.boxe.BoxeADeux;
import jeu.campagne.Campagne;
import jeu.commandes.Manette;
import jeu.modes.BossALaChaine;
import jeu.modes.Cauchemar;
import jeu.modes.Duo;
import jeu.modes.Relais;
import jeu.modes.SurMesure;
import jeu.monstres.Espece;
import jeu.partie.Attente;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.progression.Sauvegarde;

/** Les modes de jeu, chacun avec sa petite scène : les trois grands en haut, les autres en dessous. */
public class ChoixMode extends Menu {
    /** jouer nul : le mode est encore fermé. */
    private record Mode(String icone, String nom, String description, String bas, boolean record, Runnable jouer, Scene scene) { }
    private interface Scene { void dessiner(Graphics2D g, double x, double y, double l, double h); }

    public ChoixMode(Fenetre f) { super(f); }
    @Override public boolean manette(Manette.Bouton b) { if (b == Manette.Bouton.X) jouerVagues(); return b == Manette.Bouton.X; }
    @Override public void dessiner(Ui ui) {
        double y = page(ui, "MODE DE JEU"), x = ui.cx() - Ui.LARGE / 2;
        List<Mode> grands = grands(), petits = petits();
        double l = (Ui.LARGE - 16) / 3, p = (Ui.LARGE - 8 * (petits.size() - 1)) / petits.size();
        for (int i = 0; i < 3; i++) {
            if (i == 1) ui.parDefaut();      // (Entrée lance le Classique, comme toujours)
            grand(ui, grands.get(i), x + i * (l + 8), y, l);
        }
        for (int i = 0; i < petits.size(); i++) petit(ui, petits.get(i), x + i * (p + 8), y + 204, p);
    }

    /* ---------- Les modes ---------- */
    /** Une partie laissée à la boutique passe avant une nouvelle. */
    private void jouerVagues() { if (Attente.existe()) f.montrer(new EcranAttente(f)); else f.jouer(true); }
    private int record(String quoi, boolean vagues) { return Sauvegarde.nombre(Sauvegarde.cle(f.perso, f.regles(), vagues, quoi), 0); }
    private List<Mode> grands() {
        int temps = record("temps", false), vague = record("vague", true), missions = (int) Campagne.MISSIONS.stream().filter(m -> Campagne.reussie(m.texte("id"))).count();
        String aucun = "Pas encore de record pour " + f.perso.nom;
        boolean attend = Attente.existe();
        return List.of(
            new Mode("u1f4d6", "CAMPAGNE", "L'histoire du camp, mission par mission.", missions + " / " + Campagne.MISSIONS.size() + " missions", true, () -> Campagne.ouvrir(f), this::campagne),
            new Mode("u267e", "CLASSIQUE", "Les zombies arrivent sans fin, de plus en plus nombreux.", temps == 0 ? aucun : "🏅 " + f.perso.nom + " : " + Campagne.duree(temps) + " · " + EcranStats.nombre(record("score", false)) + " pts", temps > 0, () -> f.jouer(false), this::classique),
            new Mode("u1f30a", "VAGUES", "Une amélioration entre chaque vague, un boss toutes les 5.", attend ? "En attente : " + Attente.perso().nom + ", vague " + Attente.vague() : vague == 0 ? aucun : "🏅 " + f.perso.nom + " : vague " + vague + " · " + EcranStats.nombre(record("score", true)) + " pts", attend || vague > 0, this::jouerVagues, this::vagues));
    }
    private List<Mode> petits() {
        int boss = BossALaChaine.record(f.perso, f.regles()), equipe = Relais.equipeChoisie().size(), relais = Relais.record(equipe, f.regles()), duo = Duo.record(f.regles(), "temps");
        int nuits = (int) java.util.Arrays.stream(Perso.values()).filter(q -> Cauchemar.record(q, f.hardcore) > 0).count();   // ceux qu'on a fait tomber
        String aucun = "Pas encore de record", rire = "Pour s'amuser";
        List<Mode> l = new ArrayList<>();
        l.add(new Mode("u1f479", "BOSS", "À la chaîne, contre la montre", boss == 0 ? aucun : "🏅 " + BossALaChaine.duree(boss), boss > 0, () -> f.montrer(new EcranJeu(f, new BossALaChaine(f.perso, f.hardcore, Vertige.sousCafe()))), this::boss));
        l.add(Relais.ouvert() ? new Mode("u1f3c1", "RELAIS", "Une seule vie chacun", relais == 0 ? aucun : "🏅 À " + equipe + " : " + Campagne.duree(relais), relais > 0, () -> f.montrer(new EcranRelais(f)), this::relais)
            : new Mode("u1f512", "RELAIS", "Débloque un autre personnage dans la campagne.", "", false, null, this::relais));
        l.add(new Mode("u1f3ae", "À DEUX", "En équipe, ou en duel", duo == 0 ? aucun : "🏅 " + Campagne.duree(duo) + " · " + EcranStats.nombre(Duo.record(f.regles(), "score")) + " pts", duo > 0, () -> f.montrer(new EcranDuo(f)), this::duo));
        if (BoxeADeux.possible()) l.add(new Mode("u1f94a", "BOXE", "Sur le ring de Gégé", rire, false, () -> f.montrer(new EcranBoxe(f)), (g, x, y, w, h) -> lieu(g, "c2m4", x, y, w, h, 0.5, 1)));
        if (Cauchemar.ouvert()) l.add(new Mode("u1f319", "CAUCHEMAR", "Envoie les monstres", nuits == 0 ? aucun : "🏅 " + nuits + " / " + Perso.values().length, nuits > 0, () -> f.montrer(new EcranCauchemar(f)), this::cauchemar));
        l.add(new Mode("u2699", "SUR MESURE", "Tes règles, ton décor", rire, false, () -> f.montrer(new EcranSurMesure(f)), this::surMesure));
        return l;
    }

    /* ---------- Leurs cases ---------- */
    private void grand(Ui ui, Mode m, double x, double y, double l) {
        AffineTransform avant = ui.g.getTransform();
        if (cadre(ui, m, x, y, l, 196, 112)) ui.cadre(x, y, l, 196, 2, Ui.OR);
        ui.emoji(m.icone, x + 22, y + 130, 18);
        ui.ajuste(m.nom, x + 38, y + 135, 16, true, l - 48, Ui.BLANC, -1);
        paragraphe(ui.g, m.description, x + 14, y + 152, l - 24, 13, police(11, false, 0), Ui.GRIS, -1);
        ui.ajuste(m.bas, x + 14, y + 187, 11, true, l - 24, m.record ? Ui.OR : "#888888", -1);
        ui.g.setTransform(avant);
    }
    private void petit(Ui ui, Mode m, double x, double y, double l) {
        AffineTransform avant = ui.g.getTransform();
        if (cadre(ui, m, x, y, l, 144, 78)) ui.cadre(x, y, l, 144, 2, Ui.OR);
        ui.emoji(m.icone, x + 18, y + 91, 15);
        ui.ajuste(m.nom, x + 31, y + 96, 13.5, true, l - 38, m.jouer == null ? "#888888" : Ui.BLANC, -1);
        paragraphe(ui.g, m.description, x + 10, y + 110, l - 14, 11.5, police(10, false, 0), Ui.GRIS, -1);
        ui.ajuste(m.bas, x + 10, y + 137, 10, true, l - 18, m.record ? Ui.OR : "#888888", -1);
        ui.g.setTransform(avant);
    }
    /** Le panneau et sa scène ; rend true s'il est survolé (il grossit un peu). */
    private boolean cadre(Ui ui, Mode m, double x, double y, double l, double h, double image) {
        Graphics2D g = ui.g;
        boolean survol = ui.zone(x, y, l, h, m.jouer != null, m.jouer) && m.jouer != null;
        if (survol) ui.grossir(x, y, l, h, 1.02);
        ui.bloc(x, y, l, h, Ui.BORD);
        Shape avant = g.getClip();
        g.clip(new java.awt.geom.Rectangle2D.Double(x + 1, y + 1, l - 2, image));
        m.scene.dessiner(g, x + 1, y + 1, l - 2, image);
        if (m.jouer == null) { teinte(g, 0, 0.55); rect(g, x, y, l, image + 2); }
        fondu(g, x + 1, y + image - 25, l - 2, 26);
        g.setClip(avant);
        return survol;
    }

    /* ---------- Leurs scènes ---------- */
    /** Un monstre qui avance sur place ; en ombre tant qu'on ne l'a jamais croisé. */
    private void zombie(Graphics2D g, Espece e, double x, double y, double taille) {
        BufferedImage v = e.marche[(int) (temps() / e.dureeImage + e.ordinal()) % e.marche.length];
        if (SurMesure.connu(e)) image(g, v, x, y, taille, taille); else { alpha(g, 0.7); image(g, Images.ombre(v), x, y, taille, taille); alpha(g, 1); }
    }
    private void campagne(Graphics2D g, double x, double y, double l, double h) {
        Donnees m = Campagne.prochaine();
        lieu(g, (m == null ? Campagne.MISSIONS.getLast() : m).texte("id"), x, y, l, h, 1, 1);
        image(g, Images.une("campagne/sergent/repos"), x + 14, y + 20, 88, 88);
        heros(g, f.perso, x + 72, y + 24, 84);
    }
    private void classique(Graphics2D g, double x, double y, double l, double h) {
        lieu(g, "c1m1", x, y, l, h, 1, 1.35);
        heros(g, f.perso, x + 4, y + 32, 76);
        zombie(g, Espece.NORMAL, x + 108, y + 34, 72); zombie(g, Espece.JOGGEUR, x + 174, y + 30, 72);
    }
    private void vagues(Graphics2D g, double x, double y, double l, double h) {
        lieu(g, "c2m2", x, y, l, h, 1, 1.35);
        Espece[] tous = { Espece.NORMAL, Espece.TANK, Espece.EMEUTE, Espece.INFIRMIER, Espece.PONDEUSE, Espece.NORMAL };
        for (int i = 0; i < tous.length; i++) zombie(g, tous[i], x + 2 + i * 36, y + (i % 2 == 0 ? 16 : 36), 70);
    }
    private void boss(Graphics2D g, double x, double y, double l, double h) {
        rect(g, x, y, l, h, "#4a2020");
        zombie(g, Espece.MASTODONTE, x + l / 2 - 72, y + 2, 78); zombie(g, Espece.CANDIDAT, x + l / 2 - 6, y + 2, 78);
    }
    private void relais(Graphics2D g, double x, double y, double l, double h) {
        rect(g, x, y, l, h, "#33402a");
        for (Perso p : Perso.values()) heros(g, p, x + l / 2 - 78 + p.ordinal() * 31, y + 14, 62);
    }
    private void duo(Graphics2D g, double x, double y, double l, double h) {
        rect(g, x, y, l, h, "#2a3a55");
        List<Perso> deux = Duo.equipeChoisie();
        heros(g, deux.get(0), x + l / 2 - 66, y + 8, 70); heros(g, deux.get(1), x + l / 2 - 8, y + 8, 70);
    }
    private void cauchemar(Graphics2D g, double x, double y, double l, double h) {
        rect(g, x, y, l, h, "#241a4a");
        heros(g, f.perso, x + l / 2 - 64, y + 10, 64);
        zombie(g, Espece.TANK, x + l / 2 - 4, y + 10, 64);
    }
    private void surMesure(Graphics2D g, double x, double y, double l, double h) {
        rect(g, x, y, l, h, "#3a3a3a");
        zombie(g, Espece.JOGGEUR, x + l / 2 - 66, y + 8, 68); zombie(g, Espece.MAGICALGIRL, x + l / 2, y + 8, 68);
    }
}
