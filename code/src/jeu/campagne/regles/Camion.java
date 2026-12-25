package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.HashSet;
import java.util.Set;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Decors;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;

/** « Le Convoi » : le camion roule vers le camp ; ceux qui l'attrapent s'agrippent à l'arrière et l'abîment. */
public class Camion extends Regle {
    // Sa caisse dans le dessin de 128 sur 128, et l'arrière où l'on s'agrippe
    private static final double CX = 6, CY = 54, CL = 116, CH = 66, ARRIERE = 96;
    private final Set<Monstre> visent = new HashSet<>(), agrippes = new HashSet<>();
    private double x, y, pv, pvMax, vitesse;
    private boolean detruit;
    private Son.Voix moteur;

    @Override public void demarrer() {
        x = Monde.largeur + 30; y = d.nombre("y");
        pv = pvMax = mode("pv");
        vitesse = (Monde.largeur + 170) / mode("duree");
        moteur = Son.boucle("moteur", 1);   // on l'entend arriver avant de le voir
    }
    private void couperMoteur(double fondu) { if (moteur != null) moteur.arreter(fondu); moteur = null; }
    @Override public void arreter() { couperMoteur(0.5); }

    @Override public boolean maj(double dt) {
        if (p.temps >= d.nombre("depart")) x -= vitesse * dt;
        double bx = x + CX, by = y + CY, voie = by + CH / 2 - 40;
        agrippes.retainAll(p.monstres);
        for (Monstre z : p.monstres) {
            if (visent.contains(z) && !agrippes.contains(z) && z.x > x + ARRIERE) z.y += Math.signum(voie - z.y) * Math.min(Math.abs(voie - z.y), 45 * dt);
            if (z.x + 16 < bx + CL && z.x + 48 > bx && z.y + 20 < by + CH && z.y + 60 > by) agrippes.add(z);
            if (!agrippes.contains(z)) continue;
            z.x = x + ARRIERE;
            if (m.bebe) { m.rattrapages++; continue; }
            pv -= d.nombre(z.espece == Espece.TANK ? "degatsTank" : "degats") * dt;
        }
        if (pv <= 0) {
            detruit = true;
            couperMoteur(0.1);
            Son.effet("explosion");
            p.secouer(4);
            m.terminer(false);
        } else if (bx + CL < 0) { couperMoteur(0.5); m.terminer(true); }
        return false;
    }
    @Override public double limite(Monstre z) { return visent.contains(z) || z.y + 20 < y + CY + CH && z.y + 60 > y + CY ? Math.max(super.limite(z), x + CX + CL) : super.limite(z); }
    @Override public boolean porte(Monstre z) { return agrippes.contains(z); }
    @Override public void apparu(Monstre z, Donnees a) {
        if (m.bebe && z.x - x - ARRIERE < 260) {   // collé au camion, il n'aurait laissé aucune chance
            if (z.y + 60 > y + CY - 6) z.y = Monde.hasard(Monde.Y_MIN, y + CY - 68);
            return;
        }
        if (z.x < x + CX + CL + 40 && z.y + 60 > y + CY && z.y + 20 < y + CY + CH) z.y = Math.max(Monde.Y_MIN, y + CY - 70);   // jamais directement sur le camion
        if (z.espece == Espece.TANK || Math.random() < a.nombre("versCamion")) visent.add(z);
    }
    @Override public boolean tue(Monstre z) { return true; }
    private double part() { return Math.max(0, pv / pvMax); }
    private int chemin() { return (int) Math.round(100 * Monde.borner((Monde.largeur + 30 - x) / (Monde.largeur + 170), 0, 1)); }
    @Override public String hud() { return "🚚 " + (int) Math.ceil(100 * part()) + " % · ➜ " + chemin() + " %"; }

    @Override public void dessinerSol(Graphics2D g) {
        if (detruit) return;
        double px = Math.round(x), py = Math.round(y);
        Decors.poser(g, Decors.CAMION, px, py + (int) (p.temps * 8) % 2);   // le moteur fait vibrer la caisse
        teinte(g, 0, 0.6); rect(g, px + 30, py + 44, 70, 6);
        rect(g, px + 31, py + 45, Math.round(68 * part()), 4, part() > 0.5 ? "#4ad060" : part() > 0.25 ? "#e8c24a" : "#e83a3a");
    }
    @Override public String resume() { return "Escorter le camion jusqu'au camp"; }
    @Override public String texteEchec() { return p.vies > 0 ? "Le camion n'est jamais arrivé. Le labo attendra ses échantillons. Le Sergent, son café." : ""; }
}
