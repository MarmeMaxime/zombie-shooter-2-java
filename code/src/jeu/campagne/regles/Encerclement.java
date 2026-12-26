package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.*;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.commandes.Commande;
import jeu.monstres.Monstre;
import jeu.persos.Joueur;

/** Le joueur est au milieu, sans rien à défendre : ils viennent d'un côté, de l'autre, puis des deux. */
public class Encerclement extends Regle {
    private enum Cote { DROITE("À DROITE !"), GAUCHE("À GAUCHE !"), DEUX("DES DEUX CÔTÉS !"); final String bandeau; Cote(String b) { bandeau = b; } }
    private final List<Cote> cotes = new ArrayList<>();
    private final List<Integer> seuils = new ArrayList<>();   // combien de victimes avant de changer
    private int tues, moment;
    private double annonce;
    private boolean autre;

    @Override public boolean sansLigne() { return true; }
    @Override public String resume() { return "Tenir au milieu : ils viennent des deux côtés"; }
    private double centre() { return Monde.largeur / 2 - Joueur.TAILLE / 2; }
    private Cote cote() { return cotes.get(moment); }
    @Override public void demarrer() {
        for (Donnees q : d.liste("moments")) { cotes.add(Cote.valueOf(q.texte("cote").toUpperCase())); seuils.add((int) Math.round(q.nombre("jusqua") * m.d.de("objectif").mode(p.hardcore).nombre())); }
        p.joueur.x = centre();
    }
    @Override public void go() { if (!m.bebe) p.bandeau("SE RETOURNER : " + Commande.GAUCHE.libelle() + " / " + Commande.AVANCER.libelle()); }

    @Override public boolean maj(double dt) {
        Joueur j = p.joueur;
        j.x = centre();
        boolean gauche = j.reculer || j.reculerManette, droite = j.avancer || j.avancerManette;
        if (gauche != droite) j.gauche = gauche;
        annonce = Math.max(0, annonce - dt);
        return annonce > 1.4;   // le temps de se retourner
    }
    @Override public boolean tue(Monstre z) {
        tues++;
        if (moment < cotes.size() - 1 && tues >= seuils.get(moment)) { moment++; annonce = 2.6; p.bandeau(cote().bandeau); Son.effet("cloche"); }
        return false;
    }
    @Override public void apparu(Monstre z, Donnees apparition) {
        autre = !autre;
        z.vitesse *= d.nombre("allure", 0.6);
        if (cote() == Cote.GAUCHE || cote() == Cote.DEUX && autre) { z.versDroite = true; z.x = -z.taille; }
    }
    @Override public void apres(double dt) {
        for (Monstre z : p.monstres) {
            double dx = z.cx() - p.joueur.cx(), dy = p.joueur.y + Joueur.TAILLE - z.y - z.taille;
            if (z.versDroite ? dx > 90 : dx < -90) z.versDroite = !z.versDroite;   // il l'a manqué : il revient
            z.y += Math.signum(dy) * Math.min(Math.abs(dy), mode("glisse") * dt);
        }
    }

    /** Le Sergent se tourne vers le plus proche, se met en face, et tire. */
    @Override public boolean pilote(Joueur j, double dt) {
        Monstre z = p.monstres.stream().filter(q -> q.x < Monde.largeur - 14 && q.x + q.taille > 14).min(Comparator.comparingDouble(q -> Math.abs(q.cx() - j.cx()) / Math.max(20, q.vitesse))).orElse(null);
        if (z == null) { j.axe = 0; return true; }
        j.reculer = z.cx() < j.cx();
        j.avancer = !j.reculer;
        double dy = z.silhouette().y() + z.silhouette().h() / 2 - Joueur.CANON_Y - 5 - j.y;
        j.axe = Math.abs(dy) < 3 ? 0 : Monde.borner(dy / (j.vitesse * Math.max(dt, 1e-3)), -1, 1);
        j.tirManette = Math.abs(dy) < z.silhouette().h() * 0.35 && j.gauche == j.reculer;
        if (p.pouvoir.pret() && p.monstres.size() >= 4) p.pouvoir.activer();
        return true;
    }

    @Override public void dessinerDessus(Graphics2D g) {
        if (annonce <= 0) return;
        alpha(g, 0.4 + 0.4 * Math.sin(p.horloge * 14));
        couleur(g, "#ff4a2a");
        if (cote() != Cote.DROITE) fleche(g, 14, 1);
        if (cote() != Cote.GAUCHE) fleche(g, Monde.largeur - 14, -1);
        alpha(g, 1);
    }
    private static void fleche(Graphics2D g, double x, int sens) {
        for (int k = 0; k < 3; k++) { Path2D f = new Path2D.Double(); double y = 90 + k * 100; f.moveTo(x, y); f.lineTo(x + sens * 26, y + 18); f.lineTo(x, y + 36); f.closePath(); g.fill(f); }
    }
}
