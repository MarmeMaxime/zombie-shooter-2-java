package jeu.base;

import static jeu.base.Dessin.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.regex.Pattern;
import jeu.ecrans.QuoiDeNeuf;
import jeu.ecrans.Ui;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/**
 * Les mises à jour automatiques. Au lancement, on lit le numéro de la dernière version publiée pour les joueurs (les « releases »
 * du dépôt, jamais le code en cours) : s'il n'a pas bougé, c'est tout. Sinon, les paquets qui ont changé se téléchargent pendant qu'on joue, et le lanceur prend la nouvelle version au prochain lancement.
 */
public final class MiseAJour {
    public static final String VERSION = version();
    private static final String DEPOT = "MarmeMaxime/zombie-shooter-2-java";

    private static final String PUBLIEES = System.getProperty("maj.publiees", "https://github.com/" + DEPOT + "/releases");
    private static final Pattern NUMERO = Pattern.compile("\\d{1,4}(\\.\\d{1,4}){1,3}"), NOM = Pattern.compile("[a-z0-9-]+\\.jar"), EMPREINTE = Pattern.compile("[0-9a-f]{64}");
    private static final long TAILLE_MAX = 500_000_000;

    /** Une nouvelle version est là : ce qui en est arrivé (en %), et si elle attend le prochain lancement. */
    public record Avancee(String version, int pour, boolean prete) { }

    public static boolean actives = true;
    public static volatile Avancee avancee;             // null : rien de neuf
    private static String annoncee = "";          // ce que le bandeau doré a déjà dit
    private static double vu;                    // la barre avance doucement vers le vrai pourcentage, sans jamais le dépasser
    private static long derniere;
    private static volatile String etat = "";
    private static boolean demarre;
    private static Thread fil;

    /** Ce qu'en disent les options. */
    public static String etat() { return "Version " + VERSION + etat; }
    private static Path dossier() { String d = System.getProperty("jeu.dossier"); return d == null ? null : Path.of(d); }   // (null : lancé sans le lanceur)

    private static String version() {
        try (InputStream flux = MiseAJour.class.getResourceAsStream("/version.txt")) { return flux == null ? "?" : new String(flux.readAllBytes(), StandardCharsets.UTF_8).strip(); }
        catch (IOException e) { return "?"; }
    }

    /** Le jeu tourne pour de bon : cette version est la bonne. On cherche la suivante. */
    public static void demarrer() {
        if (demarre) return;
        demarre = true;
        String vue = Sauvegarde.lire("versionVue", "");
        if (!vue.equals(VERSION)) {
            Sauvegarde.ecrire("versionVue", VERSION);
            if (!vue.isEmpty() && !QuoiDeNeuf.prevu()) Progres.annoncer("Le jeu est passé à la version " + VERSION);
        }
        if (dossier() == null) return;
        try { Files.deleteIfExists(dossier().resolve("essai.txt")); } catch (IOException e) { System.err.println(e.getMessage()); }
        if (actives) chercher();
    }
    public static void basculer() {
        actives = !actives;
        Sauvegarde.ecrire("maj", actives);
        if (actives && dossier() != null) chercher();
    }
    private static void chercher() {
        if (fil != null && fil.isAlive()) return;
        fil = new Thread(() -> {
            try { etat = comparer(); }
            catch (IOException | RuntimeException e) { avancee = null; System.err.println("Mise à jour : " + e); etat = " · recherche impossible pour l'instant"; }
        }, "mise à jour");
        fil.setDaemon(true);
        fil.setPriority(Thread.MIN_PRIORITY);
        fil.start();
    }

    /* ---------- Ce que le joueur en voit ---------- */
    /** À chaque image : prévient quand elle arrive, puis quand elle est prête ; dans le menu, un panneau montre où elle en est. */
    public static void dessiner(Ui ui, boolean menu) {
        Avancee a = avancee;
        long t = System.nanoTime();
        double dt = Math.min(0.05, (t - derniere) / 1e9);
        derniere = t;
        if (a == null) { vu = 0; return; }
        vu = Math.min(a.pour, vu + 60 * dt);
        boolean prete = a.prete && vu >= 100;
        String dire = a.version + (prete ? " prête" : " arrive");
        if (!annoncee.equals(dire)) {
            annoncee = dire;
            Progres.annoncer(prete ? "✅ Mise à jour " + a.version + " prête : relance le jeu pour l'installer" : "⬇ Mise à jour " + a.version + " : elle se télécharge pendant que tu joues");
        }
        if (!menu) return;
        double l = 188, x = ui.l - l - 12, y = 70;   // sous les boutons du coin, loin de la barre du menu
        teinte(ui.g, 0x0C0A0E, 0.8);
        rect(ui.g, x, y, l, 42);
        ui.cadre(x, y, l, 42, 1.5, prete ? "#7dff6a" : Ui.OR);
        ui.gauche("Mise à jour " + a.version, x + 9, y + 15, 11.5, true, prete ? "#7dff6a" : Ui.OR);
        if (!prete) ui.droite((int) vu + " %", x + l - 9, y + 15, 11.5, true, Ui.BLANC);
        barre(ui, x + 9, y + 20, l - 18, 7);
        ui.gauche(prete ? "Prête : relance le jeu" : "Téléchargement en cours…", x + 9, y + 37, 9.5, false, "#cccccc");
    }
    /** La barre de chargement (rien, si aucune version n'arrive). */
    public static void barre(Ui ui, double x, double y, double l, double h) {
        Avancee a = avancee;
        if (a == null) return;
        rect(ui.g, x, y, l, h, "#3a3640");
        rect(ui.g, x, y, l * vu / 100, h, a.prete && vu >= 100 ? "#4fbf3f" : Ui.OR);
    }

    private static String comparer() throws IOException {
        Path d = dossier();
        Properties ici = Sauvegarde.lireDans(d.resolve("version.properties"));
        if (!VERSION.equals(ici.getProperty("version"))) return attend(ici.getProperty("version"));   // déjà installée, pour le prochain lancement
        etat = " · recherche…";
        String refusee = Files.exists(d.resolve("refusee.txt")) ? Files.readString(d.resolve("refusee.txt")).strip() : "";

        Properties neuve = new Properties();
        neuve.load(new StringReader(new String(lire(PUBLIEES + "/latest/download/version.properties"), StandardCharsets.UTF_8)));
        String v = neuve.getProperty("version", "");
        if (!plusRecente(v, VERSION) || v.equals(refusee)) { ranger(d, ici); return " · à jour"; }
        if (Integer.parseInt(neuve.getProperty("lanceur", "1")) > Integer.getInteger("jeu.lanceur", 1)) return " · la " + v + " est à retélécharger en entier, sur GitHub";

        List<Paquet> paquets = new ArrayList<>();
        for (String c : neuve.stringPropertyNames()) if (c.startsWith("paquet.")) paquets.add(Paquet.lire(neuve.getProperty(c)));
        if (!neuve.containsKey("paquet.jeu")) throw new IOException("version sans jeu");
        Path range = d.resolve("paquets");
        ranger(d, ici, neuve);
        paquets.removeIf(p -> p.present(range));
        long total = paquets.stream().mapToLong(Paquet::taille).sum(), fait = 0;
        avancee = new Avancee(v, 0, false);
        for (Paquet p : paquets) { telecharger(p, range, v, fait, total); fait += p.taille; }

        // Tout est là et vérifié. Dans cet ordre, une coupure ne casse rien : le lanceur lit version.properties en dernier
        ecrire(d.resolve("precedente.properties"), ici);
        Files.writeString(d.resolve("essai.txt"), "0");
        ecrire(d.resolve("version.properties"), neuve);
        return attend(v);
    }
    /** Efface les paquets (et les bouts de paquets) qui ne servent ni à ces versions, ni à la précédente. */
    private static void ranger(Path d, Properties... versions) throws IOException {
        Set<String> utiles = new HashSet<>();
        List<Properties> toutes = new ArrayList<>(List.of(versions));
        if (Files.exists(d.resolve("precedente.properties"))) toutes.add(Sauvegarde.lireDans(d.resolve("precedente.properties")));
        for (Properties p : toutes) for (String c : p.stringPropertyNames()) if (c.startsWith("paquet.")) utiles.add(p.getProperty(c).split(" ")[0]);
        try (var fichiers = Files.newDirectoryStream(d.resolve("paquets"), "*.{jar,part}")) {
            for (Path f : fichiers) if (!utiles.contains(f.getFileName().toString().replace(".part", ""))) Files.deleteIfExists(f);
        }
    }
    private static String attend(String v) { avancee = new Avancee(v, 100, true); return " · la " + v + " s'installera au prochain lancement"; }
    private static void ecrire(Path fichier, Properties p) throws IOException {
        Path neuf = fichier.resolveSibling(fichier.getFileName() + ".tmp");
        Sauvegarde.ecrireDans(neuf, p);
        Files.move(neuf, fichier, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
    /** 1.10 est plus récente que 1.9. */
    public static boolean plusRecente(String a, String b) {
        if (!NUMERO.matcher(a).matches() || !NUMERO.matcher(b).matches()) return false;
        int[] x = Arrays.stream(a.split("\\.")).mapToInt(Integer::parseInt).toArray(), y = Arrays.stream(b.split("\\.")).mapToInt(Integer::parseInt).toArray();
        return Arrays.compare(Arrays.copyOf(x, 4), Arrays.copyOf(y, 4)) > 0;
    }

    /* ---------- Les paquets ---------- */
    /** Une archive du jeu ; son nom contient le début de son empreinte : même nom, même contenu. */
    private record Paquet(String nom, String empreinte, long taille, String etiquette) {
        static Paquet lire(String ligne) throws IOException {
            String[] m = ligne.split(" ");
            if (m.length < 4 || !NOM.matcher(m[0]).matches() || !EMPREINTE.matcher(m[1]).matches() || !m[2].matches("\\d{1,9}") || !m[3].startsWith("v") || !NUMERO.matcher(m[3].substring(1)).matches())
                throw new IOException("paquet incompris : " + ligne);
            return new Paquet(m[0], m[1], Long.parseLong(m[2]), m[3]);
        }
        boolean present(Path range) {
            Path f = range.resolve(nom);
            try { return Files.exists(f) && Files.size(f) == taille && empreinteDe(f).equals(empreinte); } catch (IOException e) { return false; }
        }
    }
    static String empreinteDe(Path fichier) throws IOException {
        try (InputStream f = Files.newInputStream(fichier)) {
            MessageDigest m = MessageDigest.getInstance("SHA-256");
            byte[] bloc = new byte[1 << 16];
            for (int n; (n = f.read(bloc)) > 0; ) m.update(bloc, 0, n);
            return HexFormat.of().formatHex(m.digest());
        } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
    }
    /** Reprend là où le dernier téléchargement s'est arrêté : on peut quitter le jeu au milieu. */
    private static void telecharger(Paquet p, Path range, String v, long avant, long total) throws IOException {
        if (p.taille > TAILLE_MAX) throw new IOException("paquet trop gros");
        Path part = range.resolve(p.nom + ".part");
        long recu = Files.exists(part) ? Files.size(part) : 0;
        if (recu > p.taille) recu = 0;
        if (recu < p.taille) {
            HttpURLConnection c = ouvrir(PUBLIEES + "/download/" + p.etiquette + "/" + p.nom);
            if (recu > 0) c.setRequestProperty("Range", "bytes=" + recu + "-");
            int code = c.getResponseCode();
            if (code != 200 && code != 206) throw new IOException("réponse " + code);
            if (code == 200) recu = 0;
            try (InputStream flux = c.getInputStream();
                 OutputStream f = Files.newOutputStream(part, StandardOpenOption.CREATE, recu > 0 ? StandardOpenOption.APPEND : StandardOpenOption.TRUNCATE_EXISTING)) {
                byte[] bloc = new byte[1 << 16];
                for (int n; (n = flux.read(bloc)) > 0; ) {
                    if (!actives) throw new IOException("mises à jour coupées");
                    if ((recu += n) > p.taille) break;
                    f.write(bloc, 0, n);
                    int pour = (int) ((avant + recu) * 100 / Math.max(1, total));
                    etat = " · la " + v + " arrive : " + pour + " %";
                    avancee = new Avancee(v, pour, false);
                }
            }
            if (recu < p.taille) throw new IOException("téléchargement coupé");
        }
        if (Files.size(part) != p.taille || !empreinteDe(part).equals(p.empreinte)) { Files.delete(part); throw new IOException("paquet abîmé : " + p.nom); }
        Files.move(part, range.resolve(p.nom), StandardCopyOption.REPLACE_EXISTING);
    }
    private static HttpURLConnection ouvrir(String adresse) throws IOException {
        HttpURLConnection c = (HttpURLConnection) URI.create(adresse).toURL().openConnection();
        c.setConnectTimeout(10_000);
        c.setReadTimeout(30_000);
        c.setUseCaches(false);
        return c;
    }
    private static byte[] lire(String adresse) throws IOException {
        try (InputStream f = ouvrir(adresse).getInputStream()) { return f.readNBytes(20_000); }
    }
    private MiseAJour() { }
}
