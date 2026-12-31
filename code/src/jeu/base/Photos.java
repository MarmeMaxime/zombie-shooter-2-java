package jeu.base;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.imageio.ImageIO;

/** Où vont les photos prises en jeu, et comment elles s'écrivent. Rien d'autre dans le jeu ne connaît ce dossier. */
public final class Photos {
    private static final String NOM = "Zombie Shooter 2";
    /** Le même endroit, avec le nom que lui donne l'Explorateur. */
    public static final String LIEU = "Images\\" + NOM;
    private static Path dossier;

    /** Dans les images de l'utilisateur, même s'il les a déplacées. */
    public static synchronized Path dossier() {
        if (dossier != null) return dossier;
        String voulu = System.getProperty("photos");           // (pour les essais)
        return dossier = voulu != null ? Path.of(voulu) : images().resolve(NOM);
    }
    private static Path images() {
        try (Arena a = Arena.ofConfined()) {                   // Windows sait où est « Images » : ce n'est pas toujours au même endroit
            SymbolLookup shell = SymbolLookup.libraryLookup("shell32.dll", a), ole = SymbolLookup.libraryLookup("ole32.dll", a);
            MethodHandle trouver = Linker.nativeLinker().downcallHandle(shell.find("SHGetKnownFolderPath").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
            MethodHandle liberer = Linker.nativeLinker().downcallHandle(ole.find("CoTaskMemFree").orElseThrow(), FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
            MemorySegment id = a.allocate(16, 4), sortie = a.allocate(ValueLayout.ADDRESS);
            id.set(ValueLayout.JAVA_INT, 0, 0x33E28130);       // FOLDERID_Pictures
            id.set(ValueLayout.JAVA_SHORT, 4, (short) 0x4E1E);
            id.set(ValueLayout.JAVA_SHORT, 6, (short) 0x4676);
            byte[] fin = { (byte) 0x83, 0x5A, (byte) 0x98, 0x39, 0x5C, 0x3B, (byte) 0xC3, (byte) 0xBB };
            MemorySegment.copy(fin, 0, id, ValueLayout.JAVA_BYTE, 8, 8);
            if ((int) trouver.invokeExact(id, 0, MemorySegment.NULL, sortie) != 0) throw new IOException("dossier inconnu");
            MemorySegment texte = sortie.get(ValueLayout.ADDRESS, 0);
            String chemin = texte.reinterpret(Long.MAX_VALUE).getString(0, java.nio.charset.StandardCharsets.UTF_16LE);
            liberer.invokeExact(texte);
            return Path.of(chemin);
        } catch (Throwable e) {
            System.err.println("Dossier des images : " + e.getMessage());
            return Path.of(System.getProperty("user.home"), "Pictures");
        }
    }
    /** Écrit l'image dans un fichier neuf, daté. */
    public static Path ecrire(BufferedImage image) throws IOException {
        return ecrire(".png", f -> { if (!ImageIO.write(image, "png", f.toFile())) throw new IOException("png impossible"); });
    }
    /** Une scène animée, au même endroit. */
    public static Path ecrire(List<BufferedImage> images, List<Integer> durees) throws IOException { return ecrire(".gif", f -> Gif.ecrire(images, durees, f)); }
    private interface Ecriture { void vers(Path f) throws IOException; }
    private static synchronized Path ecrire(String genre, Ecriture e) throws IOException {
        Files.createDirectories(dossier());
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss"));
        Path f = dossier().resolve(date + genre);
        for (int n = 2; Files.exists(f); n++) f = dossier().resolve(date + " (" + n + ")" + genre);
        Path neuf = f.resolveSibling(f.getFileName() + ".tmp");
        try {
            e.vers(neuf);
            Files.move(neuf, f);
        } finally { Files.deleteIfExists(neuf); }
        return f;
    }

    private Photos() { }
}
