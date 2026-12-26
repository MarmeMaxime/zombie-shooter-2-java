package jeu.campagne.regles;

import java.util.*;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.commandes.Commande;
import jeu.monstres.Monstre;
import jeu.persos.Joueur;

/** Le joueur est au milieu, sans rien à défendre : ils viennent d'un côté, de l'autre, puis des deux. Rien n'annonce lequel. */
public class Encerclement extends Regle {
    private enum Cote { DROITE, GAUCHE, DEUX }
    private final List<Cote> cotes = new ArrayList<>();
    private final List<Integer> seuils = new ArrayList<>();   // combien de victimes avant de changer
    private int tues, moment;
    private double calme;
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
        return (calme -= dt) > 0;   // le temps de se retourner
    }
    @Override public boolean tue(Monstre z) {
        tues++;
        if (moment < cotes.size() - 1 && tues >= seuils.get(moment)) { moment++; calme = 1.2; Son.effet("cloche"); }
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
}
