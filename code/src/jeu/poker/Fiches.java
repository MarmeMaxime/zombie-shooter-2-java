package jeu.poker;

import static jeu.base.Dessin.*;
import java.util.List;
import jeu.ecrans.Ui;

/** Les deux fiches qu'on ouvre à tout moment : les règles, et les mains de la plus forte à la plus faible. */
final class Fiches {
    private static final String[][] REGLES = {
        { "Le but", "Tu as deux cartes. Les cinq de la table servent à tout le monde. La meilleure main prend le pot." },
        { "Une main", "Trois cartes sur la table, puis une, puis une. À chaque fois : suivre, relancer ou se coucher. Deux joueurs misent d'office, à tour de rôle : les blindes." },
        { "Tricher", "Sors un as, ou espionne quelqu'un. Une barre se remplit. Jaune : quelqu'un va te regarder, annule ! Rouge : on te regarde." },
        { "Se faire prendre", "Tu perds ta mise. La deuxième fois, tu quittes la table jusqu'à ta prochaine partie." },
        { "Accuser", "Quelqu'un fait un geste louche ? S'il trichait, sa mise est à toi. S'il était juste maladroit, tu lui paies autant que la tienne." } };
    /** Une ligne par règle, avec ce qu'on verra vraiment à la table. */
    static void regles(Ui ui, Runnable fermer) {
        double y0 = ui.page("Règles", Ui.OR, -1, fermer), x = ui.cx() - 384, h = 66;
        List<Carte> c = exemple(1);
        for (int i = 0; i < REGLES.length; i++) {
            double y = y0 + i * (h + 4.5);
            ui.bloc(x, y, 768, h, Ui.BORD);
            switch (i) {
                case 0 -> { for (int k = 0; k < 2; k++) Tapis.carte(ui.g, c.get(k), x + 12 + k * 28, y + 14, 26); ui.texte("+", x + 78, y + 38, 15, true, Ui.BLANC); for (int k = 0; k < 5; k++) Tapis.carte(ui.g, exemple(k < 3 ? 1 : 9).get(k < 3 ? k + 2 : k - 3), x + 90 + k * 17, y + 19, 18); }
                case 1 -> { for (int k = 0; k < 5; k++) Tapis.carte(ui.g, exemple(0).get(k), x + 12 + k * 29 + (k > 2 ? (k - 2) * 8 : 0), y + 15, 26); }
                case 2 -> { EcranPoker.signe(ui, false, x + 62, y + 20); EcranPoker.signe(ui, true, x + 112, y + 20); rect(ui.g, x + 22, y + 42, 130, 12, "#111111"); rect(ui.g, x + 22, y + 42, 80, 12, Ui.OR); ui.cadre(x + 22, y + 42, 130, 12, 1, Ui.BLANC); }
                default -> { var g = (java.awt.Graphics2D) ui.g.create(); g.clip(new java.awt.geom.Rectangle2D.Double(x + 2, y + 2, 180, h - 4)); Tics.dessiner(g, i == 3 ? Caractere.SERGENT : Caractere.BRUTUS, i == 3 ? "accuse" : "triche", 0, x + 32, y - 2, 110, 82.5); g.dispose(); }
            }
            ui.gauche(REGLES[i][0], x + 192, y + 19, 14, true, Ui.OR);
            paragraphe(ui.g, REGLES[i][1], x + 192, y + 36, 564, 14, police(12, false, 0), "#e6e6e6", -1);
        }
    }

    private static final String[] EXEMPLES = { "10P 11P 12P 13P 14P", "5C 6C 7C 8C 9C", "9P 9C 9K 9T 14P", "13P 13C 13K 4T 4P", "2K 6K 9K 11K 14K", "5P 6C 7T 8K 9P", "7P 7C 7K 12T 2P", "12P 12C 3K 3T 9P", "10P 10C 13K 6T 4P", "14P 11C 8K 5T 3P" };
    private static final String[] DITS = { "10 V D R A du même symbole", "Cinq qui se suivent, même symbole", "Quatre pareilles", "Trois pareilles et une paire", "Cinq du même symbole", "Cinq qui se suivent", "Trois pareilles", "Deux paires", "Deux pareilles", "Rien : la plus haute compte" };
    static List<Carte> exemple(int i) {
        return java.util.Arrays.stream(EXEMPLES[i].split(" ")).map(t -> new Carte(Integer.parseInt(t.substring(0, t.length() - 1)), Carte.Couleur.values()["PCKT".indexOf(t.charAt(t.length() - 1))])).toList();
    }
    /** ici : la figure qu'on a en main, ou null. */
    static void mains(Ui ui, Combinaison.Figure ici, Runnable fermer) {
        double y0 = ui.page("Les mains", Ui.OR, -1, fermer), x0 = ui.cx() - 384, l = 380, h = 66;
        for (int i = 0; i < 10; i++) {
            Combinaison.Figure f = Combinaison.Figure.values()[9 - i];
            double x = x0 + i / 5 * (l + 8), y = y0 + i % 5 * (h + 4.5);
            boolean la = f == ici;
            ui.bloc(x, y, l, h, la ? Ui.OR : Ui.BORD);
            if (la) rect(ui.g, x + 2, y + 2, l - 4, h - 4, Ui.CHOISI);
            ui.droite("" + (i + 1), x + 24, y + 38, 15, true, la ? Ui.OR : Ui.GRIS);
            List<Carte> c = exemple(i);
            for (int k = 0; k < 5; k++) {
                Tapis.carte(ui.g, c.get(k), x + 30 + k * 34, y + 5, 40);
                if (!Combinaison.compte(c, c.get(k))) { teinte(ui.g, 0x1a1a1a, 0.6); rect(ui.g, x + 30 + k * 34, y + 5, 40, 40 * Tapis.RAPPORT); }   // elles ne comptent pas
            }
            ui.ajuste(f.nom, x + 214, y + 27, 14, true, l - 222, la ? Ui.OR : Ui.BLANC, -1);
            paragraphe(ui.g, DITS[i], x + 214, y + 43, l - 222, 13, police(11, false, 0), "#bbbbbb", -1);
        }
    }
    private Fiches() { }
}
