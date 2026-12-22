package jeu;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import static java.lang.foreign.ValueLayout.*;

/** Décode un MP3 avec le codec de Windows (msacm32.dll) : aucune bibliothèque à ajouter.
 *  Le MP3 entre par petits morceaux et ressort en échantillons 16 bits. */
final class DecodeurMp3 implements AutoCloseable {
    private static final int ENTREE = 4096, SORTIE = 65536;
    private static final int[][] FREQUENCES = { { 11025, 12000, 8000 }, null, { 22050, 24000, 16000 }, { 44100, 48000, 32000 } };
    private static final int[] DEBITS1 = { 0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320 };
    private static final int[] DEBITS2 = { 0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160 };
    private static final MethodHandle OUVRIR, PREPARER, CONVERTIR, LIBERER, FERMER;

    static {
        SymbolLookup dll = SymbolLookup.libraryLookup("msacm32.dll", Arena.global());
        OUVRIR = fonction(dll, "acmStreamOpen", ADDRESS, ADDRESS, ADDRESS, ADDRESS, ADDRESS, JAVA_LONG, JAVA_LONG, JAVA_INT);
        PREPARER = fonction(dll, "acmStreamPrepareHeader", ADDRESS, ADDRESS, JAVA_INT);
        CONVERTIR = fonction(dll, "acmStreamConvert", ADDRESS, ADDRESS, JAVA_INT);
        LIBERER = fonction(dll, "acmStreamUnprepareHeader", ADDRESS, ADDRESS, JAVA_INT);
        FERMER = fonction(dll, "acmStreamClose", ADDRESS, JAVA_INT);
    }
    private static MethodHandle fonction(SymbolLookup dll, String nom, MemoryLayout... arguments) {
        return Linker.nativeLinker().downcallHandle(dll.find(nom).orElseThrow(), FunctionDescriptor.of(JAVA_INT, arguments));
    }

    final int frequence, canaux;
    private final byte[] mp3;
    private final Arena memoire = Arena.ofShared();
    private final MemorySegment flux, entete, entree, sortie;
    private int position, reste;
    private boolean premier = true;

    DecodeurMp3(byte[] mp3) {
        this.mp3 = mp3;
        position = premiereTrame();
        int b1 = mp3[position + 1] & 255, b2 = mp3[position + 2] & 255, b3 = mp3[position + 3] & 255;
        frequence = FREQUENCES[b1 >> 3 & 3][b2 >> 2 & 3];
        canaux = (b3 >> 6) == 3 ? 1 : 2;
        int trame = longueurTrame(position);

        MemorySegment source = format(0x55, trame * frequence / 1152, 1, 0, 12);
        source.set(JAVA_SHORT_UNALIGNED, 18, (short) 1);          // MPEGLAYER3_ID_MPEG
        source.set(JAVA_INT_UNALIGNED, 20, 2);                    // sans bourrage
        source.set(JAVA_SHORT_UNALIGNED, 24, (short) trame);
        source.set(JAVA_SHORT_UNALIGNED, 26, (short) 1);
        source.set(JAVA_SHORT_UNALIGNED, 28, (short) 0);
        MemorySegment destination = format(1, frequence * canaux * 2, canaux * 2, 16, 0);
        MemorySegment poignee = memoire.allocate(ADDRESS);
        try {
            verifier((int) OUVRIR.invokeExact(poignee, MemorySegment.NULL, source, destination, MemorySegment.NULL, 0L, 0L, 4), "ouverture");
            flux = poignee.get(ADDRESS, 0);
            entree = memoire.allocate(ENTREE);
            sortie = memoire.allocate(SORTIE);
            entete = memoire.allocate(128, 8);                    // ACMSTREAMHEADER
            entete.set(JAVA_INT, 0, 128);
            entete.set(ADDRESS, 16, entree);
            entete.set(JAVA_INT, 24, ENTREE);
            entete.set(ADDRESS, 40, sortie);
            entete.set(JAVA_INT, 48, SORTIE);
            verifier((int) PREPARER.invokeExact(flux, entete, 0), "préparation");
        } catch (Throwable e) { throw new IllegalStateException("MP3 : " + e.getMessage(), e); }
    }

    private MemorySegment format(int type, int octetsParSeconde, int bloc, int bits, int suite) {
        MemorySegment f = memoire.allocate(32, 8);
        f.set(JAVA_SHORT_UNALIGNED, 0, (short) type);
        f.set(JAVA_SHORT_UNALIGNED, 2, (short) canaux);
        f.set(JAVA_INT_UNALIGNED, 4, frequence);
        f.set(JAVA_INT_UNALIGNED, 8, octetsParSeconde);
        f.set(JAVA_SHORT_UNALIGNED, 12, (short) bloc);
        f.set(JAVA_SHORT_UNALIGNED, 14, (short) bits);
        f.set(JAVA_SHORT_UNALIGNED, 16, (short) suite);
        return f;
    }

    private static void verifier(int code, String etape) {
        if (code != 0) throw new IllegalStateException(etape + " refusée par Windows (code " + code + ")");
    }

    // La première vraie trame : après l'étiquette ID3, et suivie d'une autre trame
    private int premiereTrame() {
        int i = 0;
        if (mp3[0] == 'I' && mp3[1] == 'D' && mp3[2] == '3') i = 10 + (mp3[6] << 21 | mp3[7] << 14 | mp3[8] << 7 | mp3[9]);
        for (; i < mp3.length - 4; i++) {
            int l = longueurTrame(i);
            if (l > 0 && (i + l >= mp3.length - 4 || longueurTrame(i + l) > 0)) return i;
        }
        throw new IllegalStateException("pas un MP3");
    }

    private int longueurTrame(int i) {
        int b0 = mp3[i] & 255, b1 = mp3[i + 1] & 255, b2 = mp3[i + 2] & 255;
        int version = b1 >> 3 & 3, debit = b2 >> 4, f = b2 >> 2 & 3;
        if (b0 != 255 || (b1 & 0xe0) != 0xe0 || version == 1 || (b1 >> 1 & 3) != 1 || debit == 0 || debit == 15 || f == 3) return 0;
        boolean un = version == 3;
        return (un ? 144 : 72) * 1000 * (un ? DEBITS1 : DEBITS2)[debit] / FREQUENCES[version][f] + (b2 >> 1 & 1);
    }

    /** Les échantillons suivants (canaux entrelacés), ou null à la fin du morceau. */
    short[] suivants() {
        try {
            while (true) {
                int n = Math.min(ENTREE - reste, mp3.length - position);
                boolean fin = n <= 0;
                if (n > 0) MemorySegment.copy(mp3, position, entree, JAVA_BYTE, reste, n);
                position += Math.max(0, n);
                int total = reste + Math.max(0, n);
                if (total == 0) return null;
                entete.set(JAVA_INT, 24, total);
                verifier((int) CONVERTIR.invokeExact(flux, entete, premier ? 0x14 : 4), "conversion");
                premier = false;
                int lus = entete.get(JAVA_INT, 28), ecrits = entete.get(JAVA_INT, 52);
                reste = total - lus;
                if (reste > 0) MemorySegment.copy(entree, lus, entree, 0, reste);
                if (ecrits > 0) return sortie.asSlice(0, ecrits).toArray(JAVA_SHORT);
                if (fin || lus == 0 && reste == ENTREE) return null;
            }
        } catch (Throwable e) { throw new IllegalStateException("MP3 : " + e.getMessage(), e); }
    }

    @Override public void close() {
        try {
            entete.set(JAVA_INT, 24, ENTREE);
            int a = (int) LIBERER.invokeExact(flux, entete, 0), b = (int) FERMER.invokeExact(flux, 0);
        } catch (Throwable e) { throw new IllegalStateException(e); }
        memoire.close();
    }
}
