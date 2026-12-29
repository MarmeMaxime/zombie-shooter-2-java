package lanceur;

import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.swing.JOptionPane;

/**
 * Démarre le jeu avec les paquets que nomme app/version.properties. Une mise à jour (jeu.miseajour.MiseAJour) ajoute des paquets
 * et change ce petit fichier : rien n'est jamais remplacé pendant que le jeu s'en sert.
 * Si une nouvelle version n'arrive pas à démarrer, on revient à celle d'avant (precedente.properties).
 * Ce lanceur-ci ne se met pas à jour tout seul : il doit rester tout petit.
 */
public final class Lanceur {
    /** À augmenter si une version du jeu a besoin d'un nouveau lanceur ou d'un nouveau Java : il faudra la retélécharger en entier. */
    private static final int NUMERO = 1;
    private static final int ESSAIS_MAX = 3;
    private static Path dossier;

    public static void main(String[] args) throws Exception {
        dossier = Path.of(Lanceur.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
        Properties version = choisir();
        if (version == null) { dire("Il manque des fichiers du jeu. Retélécharge-le : ta progression, elle, est gardée à part."); return; }
        System.setProperty("jeu.dossier", dossier.toString());
        System.setProperty("jeu.lanceur", "" + NUMERO);
        try {
            List<URL> adresses = new ArrayList<>();
            for (Path p : paquets(version)) adresses.add(p.toUri().toURL());
            URLClassLoader jeu = new URLClassLoader(adresses.toArray(URL[]::new));
            Thread.currentThread().setContextClassLoader(jeu);
            jeu.loadClass("jeu.Fenetre").getMethod("main", String[].class).invoke(null, (Object) args);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            Throwable cause = e instanceof InvocationTargetException i ? i.getCause() : e;
            cause.printStackTrace();
            if (Files.exists(essai()) && revenir()) relancer();
            else dire("Le jeu n'a pas pu démarrer : " + cause);
            System.exit(1);
        }
    }

    /** La version à lancer. La nouvelle a droit à quelques essais : le jeu efface essai.txt dès qu'il tourne. */
    private static Properties choisir() {
        Properties version = lire("version.properties");
        if (!Files.exists(essai())) return complete(version) ? version : complete(lire("precedente.properties")) ? lire("precedente.properties") : null;
        int essais = ESSAIS_MAX;
        try { essais = Integer.parseInt(Files.readString(essai()).strip()); } catch (IOException | NumberFormatException e) { System.err.println("essai.txt : " + e.getMessage()); }
        if ((essais >= ESSAIS_MAX || !complete(version)) && revenir()) return lire("version.properties");
        try { Files.writeString(essai(), "" + (essais + 1)); } catch (IOException e) { System.err.println("essai.txt : " + e.getMessage()); }
        return complete(version) ? version : null;
    }
    /** Remet la version d'avant, et retient que celle-ci ne marche pas ici. */
    private static boolean revenir() {
        if (!complete(lire("precedente.properties"))) return false;
        try {
            Files.writeString(dossier.resolve("refusee.txt"), lire("version.properties").getProperty("version", ""));
            Path neuf = dossier.resolve("version.tmp");
            Files.copy(dossier.resolve("precedente.properties"), neuf, StandardCopyOption.REPLACE_EXISTING);
            Files.move(neuf, dossier.resolve("version.properties"), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            Files.deleteIfExists(essai());
            return true;
        } catch (IOException e) { System.err.println("Retour impossible : " + e.getMessage()); return false; }
    }
    private static void relancer() {
        Path exe = dossier.resolveSibling("Zombie Shooter 2.exe");
        try { new ProcessBuilder(exe.toString()).directory(dossier.getParent().toFile()).start(); }
        catch (IOException e) { dire("La mise à jour n'a pas marché : l'ancienne version est revenue. Relance le jeu."); }
    }

    private static Path essai() { return dossier.resolve("essai.txt"); }
    private static Properties lire(String nom) {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(dossier.resolve(nom), StandardCharsets.UTF_8)) { p.load(r); }
        catch (IOException | IllegalArgumentException e) { p.clear(); }
        return p;
    }
    /** Une ligne par paquet : paquet.nom=fichier empreinte taille étiquette. */
    private static List<Path> paquets(Properties p) {
        return p.stringPropertyNames().stream().filter(c -> c.startsWith("paquet.")).sorted()
            .map(c -> dossier.resolve("paquets").resolve(p.getProperty(c).split(" ")[0])).toList();
    }
    private static boolean complete(Properties p) {
        try {
            for (String c : p.stringPropertyNames()) if (c.startsWith("paquet.")) {
                String[] m = p.getProperty(c).split(" ");
                if (Files.size(dossier.resolve("paquets").resolve(m[0])) != Long.parseLong(m[2])) return false;
            }
            return p.containsKey("paquet.jeu");
        } catch (IOException | RuntimeException e) { return false; }
    }
    private static void dire(String t) { JOptionPane.showMessageDialog(null, t, "Zombie Shooter 2", JOptionPane.ERROR_MESSAGE); }
}
