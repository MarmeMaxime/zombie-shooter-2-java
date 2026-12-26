package jeu.campagne.regles;

import java.awt.Graphics2D;
import jeu.base.Boite;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.campagne.LieuxRage;
import jeu.monstres.Monstre;
import jeu.partie.Orateur;
import jeu.persos.Tirs;

/** Des tuyaux d'eau : un tir dans la vanne la fait couler. Les enragés reculent devant l'eau, le Patient zéro aussi. */
public class Labo extends Regle {
    private Vannes vannes;
    /** On se bat au bout du labo, dans la salle de la cuve. */
    private static double debut() { return LieuxRage.LABO - Monde.largeur; }

    @Override public void demarrer() {
        vannes = new Vannes(p, mode("remplit"));
        for (Donnees q : d.liste("tuyaux")) { double x = q.liste().get(0).nombre() - debut(); if (x > 170) vannes.ajouter(x, q.liste().get(1).nombre()); }   // (sur un petit écran, le premier serait sur le joueur)
    }
    @Override public boolean maj(double dt) { vannes.maj(dt); return false; }
    @Override public void apres(double dt) { vannes.arroser(dt); }
    @Override public boolean barre(Tirs.Projectile q, Boite trajet, Monstre cible) {
        if (!vannes.ouvrir(trajet, cible)) return false;
        if (m.bebe) m.dire(Orateur.SERGENT, "");   // c'est le moment de sa phrase
        return true;
    }
    @Override public String resume() { return "Vaincre le premier de tous"; }
    @Override public double cible() { return vannes.cible(); }
    @Override public boolean tirUtile(double y) { return vannes.tirUtile(y); }

    @Override public boolean fond(Graphics2D g) { LieuxRage.fondLabo(g, debut(), p.horloge); return true; }
    @Override public void dessinerSol(Graphics2D g) { vannes.dessinerSol(g); }
    @Override public void dessinerDessus(Graphics2D g) { vannes.dessinerDessus(g); }
}
