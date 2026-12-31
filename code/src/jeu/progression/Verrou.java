package jeu.progression;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import javax.swing.JOptionPane;

/** Un seul jeu ouvert à la fois sur une même sauvegarde : deux s'écraseraient l'un l'autre. C'est le système qui tient le verrou, il le lâche donc
 *  tout seul si le jeu plante. Au moindre doute, le jeu démarre. */
public final class Verrou {
    private static final int PATIENCE = 3000;              // millisecondes : le jeu d'avant finit peut-être de se fermer
    private static FileChannel tenu;                       // (gardé ouvert jusqu'à la fin)

    /** Rend true, après l'avoir dit, si le jeu tourne déjà. */
    public static boolean dejaOuvert() {
        if (prendre(PATIENCE)) return false;
        rendreEssai();
        JOptionPane.showMessageDialog(null, Sauvegarde.dansSaLangue("Le jeu est déjà ouvert."), "Zombie Shooter 2", JOptionPane.INFORMATION_MESSAGE);
        return true;
    }
    static boolean prendre(int patience) {
        Path fichier = Sauvegarde.verrou();
        try {
            Files.createDirectories(fichier.toAbsolutePath().getParent());
            FileChannel c = FileChannel.open(fichier, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            for (long fin = System.nanoTime() + patience * 1_000_000L; ; Thread.sleep(100)) {
                if (c.tryLock() != null) { tenu = c; return true; }
                if (System.nanoTime() > fin) { c.close(); return false; }
            }
        } catch (IOException | RuntimeException e) { System.err.println("Verrou impossible : " + e); return true; }
        catch (InterruptedException e) { return true; }
    }
    /** Le lanceur compte les démarrages ratés d'une nouvelle version : celui-ci n'en est pas un. */
    private static void rendreEssai() {
        String d = System.getProperty("jeu.dossier");
        if (d == null) return;
        Path essai = Path.of(d, "essai.txt");
        try { if (Files.exists(essai)) Files.writeString(essai, "" + Math.max(0, Integer.parseInt(Files.readString(essai).strip()) - 1)); }
        catch (IOException | NumberFormatException e) { System.err.println("essai.txt : " + e.getMessage()); }
    }
    private Verrou() { }
}
