package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.partie.Partie;

/** Détruite à temps, rien n'en sort ; sinon un zombie en surgit. */
public class Tombe extends Monstre {
    private double ouverture = 3.2;
    Tombe(Partie p) { super(p, Espece.TOMBE); }
    @Override void maj(double dt) {
        if ((ouverture -= dt) > 0) return;
        Monstre z = p.ajouter(Espece.NORMAL);
        z.x = x - 16;
        z.y = y - 32;
        retirer = true;
    }
    @Override double vitesseDuMoment() { return 0; }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.FACE, 10, "#8a8c90", "#5a4026", "#5c5e62"); }
    @Override public int[][] yeux() { return new int[0][]; }
    @Override public void dessiner(Graphics2D g) {
        int stade = ouverture < 1 ? 2 : pv < pvMax ? 1 : 0;   // intacte, fissurée, une main qui sort
        image(g, eclairee(espece.marche[stade]), x + (stade == 2 ? (Math.random() - 0.5) * 2 : 0), y, taille, taille);
    }
}
