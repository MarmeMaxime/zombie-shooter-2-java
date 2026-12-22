package jeu;

/** L'option « Secousses et flashs » : réduits, l'écran bouge et s'illumine cinq fois moins. Ça ne change que l'image, jamais les règles. */
final class Confort {
    static boolean reduit;
    /** Une force de secousse ou une opacité de flash, adoucie si le joueur l'a demandé. */
    static double doux(double force) { return reduit ? force * 0.2 : force; }
    private Confort() { }
}
