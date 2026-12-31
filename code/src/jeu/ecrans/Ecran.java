package jeu.ecrans;

import java.awt.Graphics2D;
import jeu.commandes.Manette;

/** Un écran de l'appli : le titre, le menu, la partie… La fenêtre en montre un à la fois. */
public interface Ecran {
    /** L'écran sur lequel celui-ci est ouvert, et où il reviendra (ou null). */
    default Ecran dessous() { return null; }
    /** La place gardée à droite pour l'interface, en unités de l'interface : le terrain s'arrête là. */
    default double reserve() { return dessous() != null ? dessous().reserve() : 0; }
    /** Ce qui est derrière l'interface, en coordonnées du monde (400 de haut). */
    void dessinerFond(Graphics2D g, double dt);
    /** Les textes et les boutons. */
    void dessiner(Ui ui);
    /** Échap. */
    void retour();
    /** Une touche vient d'être enfoncée ou relâchée ; rend true si l'écran s'en est servi. */
    default boolean touche(int code, boolean appui) { return false; }
    /** Un caractère vient d'être tapé (pour les champs de texte). */
    default void caractere(char c) { }
    /** Un clic à côté de tous les boutons, en unités de l'interface. */
    default void clic(double x, double y) { }
    /** Un bouton de la manette ; rend true si l'écran s'en est servi (sinon : choisir, valider, revenir). */
    default boolean manette(Manette.Bouton b) { return false; }
    /** La molette de la souris a tourné (positif : vers le bas). */
    default void molette(double crans) { }
    /** Un bouton de la souris (numéros de Reglable) ; rend true si l'écran s'en est servi, sans regarder ce qu'il y a dessous. */
    default boolean souris(int bouton, boolean appui) { return false; }
    /** Rien n'y demande des gestes précis : 60 images par seconde suffisent. */
    default boolean calme() { return false; }
    /** La fenêtre n'est plus au premier plan. */
    default void perdreFocus() { }
}
