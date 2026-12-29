package jeu.base;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.regex.Pattern;

/** Le numéro de cette version du jeu (version.txt), et comment en comparer deux. */
public final class Version {
    public static final Pattern NUMERO = Pattern.compile("\\d{1,4}(\\.\\d{1,4}){1,3}");
    public static final String ACTUELLE = lire();

    private static String lire() {
        try (InputStream flux = Version.class.getResourceAsStream("/version.txt")) { return flux == null ? "?" : new String(flux.readAllBytes(), StandardCharsets.UTF_8).strip(); }
        catch (IOException e) { return "?"; }
    }
    /** 1.10 est plus récente que 1.9. */
    public static boolean plusRecente(String a, String b) {
        if (!NUMERO.matcher(a).matches() || !NUMERO.matcher(b).matches()) return false;
        int[] x = Arrays.stream(a.split("\\.")).mapToInt(Integer::parseInt).toArray(), y = Arrays.stream(b.split("\\.")).mapToInt(Integer::parseInt).toArray();
        return Arrays.compare(Arrays.copyOf(x, 4), Arrays.copyOf(y, 4)) > 0;
    }
    private Version() { }
}
