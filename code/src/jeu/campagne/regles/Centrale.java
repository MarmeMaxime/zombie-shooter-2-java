package jeu.campagne.regles;

import java.awt.Graphics2D;
import java.util.*;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Decors;
import jeu.commandes.Commande;
import jeu.monstres.Monstre;
import jeu.partie.Orateur;
import jeu.persos.Joueur;

/** « Le Courant » : avancer jusqu'à la centrale avant que les batteries du camp ne soient vides. */
public class Centrale extends Regle {
    private double parcouru, jauge;
    private List<Donnees> lignes = List.of();
    private final Set<Donnees> dites = new HashSet<>();

    @Override public void demarrer() { jauge = mode("jauge"); lignes = d.de("repliques").pour(m.perso.id).liste(); }
    @Override public void go() { if (!m.bebe) p.bandeau("AVANCER : " + Commande.AVANCER.libelle()); }
    private double distance() { return d.nombre("distance"); }
    private double partJauge() { return jauge / mode("jauge"); }
    private double partRoute() { return parcouru / distance(); }
    private double xCentrale() { return Joueur.X + Joueur.TAILLE + (30 + distance() - parcouru) * Monde.echelleX - Decors.GRILLAGE; }

    @Override public boolean maj(double dt) {
        p.joueur.avance = (p.joueur.avancer || p.joueur.avancerManette) && parcouru < distance();
        if (p.joueur.avance) {
            double pas = Math.min(d.nombre("vitesse") * dt, distance() - parcouru);
            parcouru += pas;
            p.decalerMonde(pas * Monde.echelleX);
        }
        jauge = Math.max(0, jauge - dt);
        if (parcouru >= distance()) { m.terminer(true); return true; }
        if (jauge <= 0) { Son.effet("panneCourant"); m.terminer(false, "panne"); return true; }
        for (Donnees l : lignes) {
            boolean courant = l.a("jauge");
            if (dites.contains(l) || (courant ? partJauge() > l.nombre("jauge") : partRoute() < l.nombre("route"))) continue;
            if (!m.sousTitre.isEmpty() && m.ageSousTitre < 2.5 && !courant) continue;   // (un avertissement du courant passe avant)
            dites.add(l);
            m.dire(Orateur.de(l.texte("qui")), l.texte("texte"));
        }
        return xCentrale() < Monde.largeur + 40;   // arrivé devant, plus personne ne sort
    }
    @Override public void terminer(boolean victoire) { p.joueur.avance = false; }
    @Override public boolean tue(Monstre z) { return true; }
    @Override public boolean alerte() { return partJauge() <= 0.25; }
    @Override public String hud() { return "⚡ Courant : " + (int) Math.ceil(100 * partJauge()) + " % · ➜ " + (int) (100 * partRoute()) + " %"; }
    @Override public boolean fond(Graphics2D g) { Decors.route(g, parcouru * Monde.echelleX, Monde.largeur); return true; }
    @Override public void dessinerSol(Graphics2D g) { double x = Math.round(xCentrale()); if (x <= Monde.largeur + 20) Decors.centrale(g, x, p.temps); }
    @Override public String resume() { return "Rejoindre la centrale avant que le courant ne lâche"; }
}
