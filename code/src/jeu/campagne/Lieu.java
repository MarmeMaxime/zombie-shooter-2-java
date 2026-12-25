package jeu.campagne;

import java.awt.Graphics2D;

/** Un endroit où se passe une scène de la campagne ; l est la largeur visible, t le temps depuis le début. */
interface Lieu { void dessiner(Graphics2D g, double l, double t, EcranScene scene); }
