package jeu.base;

import java.util.Arrays;

/** Notre décodeur MP3 (MPEG 1, 2 et 2.5, couche III), sans rien demander à Windows.
 *  Un MP3 est une suite de trames. Pour chacune : on lit les nombres compressés (Huffman), on leur rend leur vraie taille,
 *  on sépare gauche et droite, puis on repasse des fréquences au son en deux temps (IMDCT, puis filtre à 32 bandes). */
public final class DecodeurMp3 implements AutoCloseable {
    private static final int LIGNES = 576;                        // fréquences par granule et par canal
    private static final int[][] FREQUENCES = { { 11025, 12000, 8000 }, null, { 22050, 24000, 16000 }, { 44100, 48000, 32000 } };
    private static final int[] DEBITS1 = { 0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320 };
    private static final int[] DEBITS2 = { 0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160 };

    public final int frequence, canaux;
    private final byte[] mp3;
    private final int version;                                    // 3 : MPEG 1, 2 : MPEG 2, 0 : MPEG 2.5
    private final boolean un;                                     // MPEG 1 : deux granules par trame, sinon un seul
    private final int[] longues, courtes;                         // limites des bandes, selon la fréquence
    private int position;
    private final int premiere;                                   // où commence la première trame
    private int mode;                                             // stéréo : 1 intensité, 2 somme et différence (3 : les deux)
    // Les données d'une trame peuvent commencer dans les trames d'avant : on garde la fin de celles-ci
    private byte[] reserve = new byte[8192];
    private int rempli;
    private final Bits bits = new Bits();
    private final Granule[][] granules = new Granule[2][2];
    private final float[][] spectre = new float[2][LIGNES], recouvrement = new float[2][LIGNES], lignes = new float[2][LIGNES];
    private final float[] melange = new float[LIGNES], onde = new float[36];
    private final float[][] memoire = new float[2][1024];         // le passé du filtre à 32 bandes
    private final int[] tete = new int[2];

    public DecodeurMp3(byte[] mp3) {
        this.mp3 = mp3;
        position = trameSuivante(mp3.length > 10 && mp3[0] == 'I' && mp3[1] == 'D' && mp3[2] == '3' ? 10 + (mp3[6] << 21 | mp3[7] << 14 | mp3[8] << 7 | mp3[9]) : 0, -1);
        if (position < 0) throw new IllegalStateException("pas un MP3");
        premiere = position;
        version = mp3[position + 1] >> 3 & 3;
        un = version == 3;
        int f = mp3[position + 2] >> 2 & 3;
        frequence = FREQUENCES[version][f];
        canaux = (mp3[position + 3] >> 6 & 3) == 3 ? 1 : 2;
        int k = un ? f : version == 2 ? 3 + f : f == 2 ? 6 : 5;   // le 2.5 reprend les bandes du 16 kHz, sauf à 8 kHz
        longues = Tables.LONGUES[k];
        courtes = Tables.COURTES[k];
        for (Granule[] g : granules) for (int c = 0; c < 2; c++) g[c] = new Granule();
    }

    /* ---------- Les trames ---------- */
    // La prochaine trame à partir de i, suivie d'une autre (ou de la fin) ; modele : elle doit ressembler à celle-là
    private int trameSuivante(int i, int modele) {
        for (; i < mp3.length - 4; i++) {
            int l = longueurTrame(i);
            if (l == 0 || i + l > mp3.length || modele >= 0 && !pareilles(i, modele)) continue;
            if (i + l >= mp3.length - 4 || modele >= 0 || longueurTrame(i + l) > 0) return i;
        }
        return -1;
    }
    private boolean pareilles(int a, int b) {
        return (mp3[a + 1] & 0x1e) == (mp3[b + 1] & 0x1e) && (mp3[a + 2] & 0xc) == (mp3[b + 2] & 0xc) && (mp3[a + 3] & 0xc0) == 0xc0 == ((mp3[b + 3] & 0xc0) == 0xc0);
    }
    private int longueurTrame(int i) {
        int b0 = mp3[i] & 255, b1 = mp3[i + 1] & 255, b2 = mp3[i + 2] & 255;
        int v = b1 >> 3 & 3, debit = b2 >> 4, f = b2 >> 2 & 3;
        if (b0 != 255 || (b1 & 0xe0) != 0xe0 || v == 1 || (b1 >> 1 & 3) != 1 || debit == 0 || debit == 15 || f == 3) return 0;
        return (v == 3 ? 144 : 72) * 1000 * (v == 3 ? DEBITS1 : DEBITS2)[debit] / FREQUENCES[v][f] + (b2 >> 1 & 1);
    }

    /** La durée du morceau, en secondes : on compte ses trames sans les décoder. */
    public double duree() {
        int n = 0;
        for (int i = premiere; i >= 0; i = trameSuivante(i + longueurTrame(i), i)) n++;
        return (double) n * (un ? 2 : 1) * LIGNES / frequence;
    }
    /** Va à cet instant du morceau. Rend les échantillons de la trame où il se trouve, à partir de lui. */
    public short[] aller(double secondes) {
        int parTrame = (un ? 2 : 1) * LIGNES, voulu = (int) (secondes * frequence), trame = voulu / parTrame;
        position = premiere;
        rempli = 0;
        for (int c = 0; c < 2; c++) { Arrays.fill(recouvrement[c], 0); Arrays.fill(memoire[c], 0); tete[c] = 0; }
        for (int k = 0; k < trame - 10 && position >= 0; k++) position = trameSuivante(position + longueurTrame(position), position);
        for (int k = Math.max(0, trame - 10); k < trame; k++) suivants();   // les trames d'avant remplissent la réserve et les filtres
        short[] s = suivants();
        return s == null ? new short[0] : Arrays.copyOfRange(s, voulu % parTrame * canaux, s.length);
    }
    /** Les échantillons suivants (canaux entrelacés), ou null à la fin du morceau. */
    public short[] suivants() {
        if (position < 0) return null;
        int debut = position, longueur = longueurTrame(debut);
        position = trameSuivante(debut + longueur, debut);
        short[] sortie = new short[(un ? 2 : 1) * LIGNES * canaux];
        boolean lisible = lireTrame(debut, longueur);
        for (int g = 0; g < (un ? 2 : 1); g++) {
            for (int c = 0; c < canaux; c++) {
                Arrays.fill(spectre[c], 0);
                if (lisible) lireSpectre(granules[g][c], g, c);
            }
            if (lisible && canaux == 2) separer(granules[g][0], granules[g][1]);
            for (int c = 0; c < canaux; c++) {
                if (lisible) ranger(granules[g][c], spectre[c]);
                versLignes(granules[g][c], c);
                versSon(c, sortie, g * LIGNES * canaux + c);
            }
        }
        return sortie;
    }

    /** Ce que la trame dit d'un granule, pour un canal. */
    private static final class Granule {
        int taille, grandes, gain, compression, type, region1, region2, partage;
        boolean mixte, preaccent, fin, tableUn;
        final int[] tables = new int[3], gainCourt = new int[3];
        // Les bandes : où elles finissent, leur fenêtre (-1 : blocs longs), et leur facteur d'échelle
        int bandes, longues;
        final int[] fins = new int[40], fenetre = new int[40], facteur = new int[40], interdit = new int[40];
        int dernier;                                              // après la dernière fréquence non nulle
    }

    // L'en-tête de la trame, puis ses données, rangées à la suite de la réserve ; faux s'il manque un morceau
    private boolean lireTrame(int debut, int longueur) {
        bits.ouvrir(mp3, debut + 4 + ((mp3[debut + 1] & 1) == 0 ? 2 : 0));
        mode = (mp3[debut + 3] >> 6 & 3) == 1 ? mp3[debut + 3] >> 4 & 3 : 0;
        int recul = bits.lire(un ? 9 : 8);
        bits.lire(un ? canaux == 1 ? 5 : 3 : canaux);
        for (int c = 0; c < canaux; c++) granules[1][c].partage = un ? bits.lire(4) : 0;
        boolean bon = true;
        for (int g = 0; g < (un ? 2 : 1); g++) for (int c = 0; c < canaux; c++) bon &= lireGranule(granules[g][c]);
        int donnees = bits.position >> 3, n = debut + longueur - donnees;
        if (n < 0) return false;
        if (rempli + n > reserve.length) {                        // on ne peut reculer que de 511 octets
            int garde = Math.min(rempli, 511);
            System.arraycopy(reserve, rempli - garde, reserve, 0, garde);
            rempli = garde;
        }
        System.arraycopy(mp3, donnees, reserve, rempli, n);
        int depart = rempli - recul;
        rempli += n;
        Arrays.fill(reserve, rempli, reserve.length, (byte) 0);
        if (depart < 0) return false;
        bits.ouvrir(reserve, depart);
        return bon;
    }

    private boolean lireGranule(Granule g) {
        g.taille = bits.lire(12);
        g.grandes = bits.lire(9) * 2;
        g.gain = bits.lire(8);
        g.compression = bits.lire(un ? 4 : 9);
        g.type = 0;
        g.mixte = false;
        Arrays.fill(g.gainCourt, 0);
        boolean change = bits.lire(1) == 1;
        if (change) {
            g.type = bits.lire(2);
            g.mixte = bits.lire(1) == 1;
            for (int i = 0; i < 2; i++) g.tables[i] = bits.lire(5);
            for (int i = 0; i < 3; i++) g.gainCourt[i] = bits.lire(3);
        } else {
            for (int i = 0; i < 3; i++) g.tables[i] = bits.lire(5);
            int a = bits.lire(4) + 1, b = a + bits.lire(3) + 1;
            g.region1 = longues[Math.min(a, 22)];
            g.region2 = longues[Math.min(b, 22)];
        }
        g.preaccent = un && bits.lire(1) == 1;
        g.fin = bits.lire(1) == 1;
        g.tableUn = bits.lire(1) == 1;
        // Le découpage en bandes : longues, courtes (trois fenêtres chacune), ou un peu des deux
        boolean courts = g.type == 2;
        g.longues = !courts ? 22 : !g.mixte ? 0 : un ? 8 : 6;
        g.bandes = 0;
        for (; g.bandes < g.longues; g.bandes++) { g.fins[g.bandes] = longues[g.bandes + 1]; g.fenetre[g.bandes] = -1; }
        if (courts) for (int b = g.mixte ? 3 : 0, fin = courtes[b] * 3; b < 13; b++) for (int f = 0; f < 3; f++) {
            g.fins[g.bandes] = fin += courtes[b + 1] - courtes[b];
            g.fenetre[g.bandes++] = f;
        }
        if (change) { g.region1 = g.fins[g.type == 2 && !g.mixte ? 8 : 7]; g.region2 = LIGNES; }
        return g.grandes <= LIGNES;
    }

    /* ---------- Les facteurs d'échelle : la finesse de chaque bande ---------- */
    private void lireFacteurs(Granule g, int numero, int canal, boolean intensite) {
        int n = g.bandes - (g.type == 2 ? 3 : 1), b = 0;          // la dernière bande n'en a pas
        if (un) {
            int t1 = Tables.TAILLES1[g.compression], t2 = Tables.TAILLES2[g.compression];
            int coupure = g.type != 2 ? 11 : g.mixte ? 17 : 18;
            int[] avant = granules[0][canal].facteur;
            for (; b < n; b++) {
                boolean repris = numero == 1 && g.type != 2 && (g.partage >> 3 - (b < 6 ? 0 : (b - 1) / 5) & 1) == 1;
                g.facteur[b] = repris ? avant[b] : bits.lire(b < coupure ? t1 : t2);
                g.interdit[b] = 7;
            }
        } else {
            int c = g.compression, t;
            int[] tailles;
            if (intensite) {
                c >>= 1;
                if (c < 180) { t = 3; tailles = new int[] { c / 36, c % 36 / 6, c % 6, 0 }; }
                else if (c < 244) { t = 4; c -= 180; tailles = new int[] { c >> 4, c >> 2 & 3, c & 3, 0 }; }
                else { t = 5; c -= 244; tailles = new int[] { c / 3, c % 3, 0, 0 }; }
            } else if (c < 400) { t = 0; tailles = new int[] { (c >> 4) / 5, (c >> 4) % 5, c >> 2 & 3, c & 3 }; }
            else if (c < 500) { t = 1; c -= 400; tailles = new int[] { (c >> 2) / 5, (c >> 2) % 5, c & 3, 0 }; }
            else { t = 2; c -= 500; tailles = new int[] { c / 3, c % 3, 0, 0 }; g.preaccent = true; }
            int[] nombres = Tables.PARTAGE[t][g.type != 2 ? 0 : g.mixte ? 2 : 1];
            for (int i = 0; i < 4; i++) for (int j = 0; j < nombres[i] && b < n; j++, b++) {
                g.facteur[b] = bits.lire(tailles[i]);
                g.interdit[b] = (1 << tailles[i]) - 1;
            }
        }
        // En stéréo d'intensité, la dernière bande suit celle d'avant (de la même fenêtre)
        int pas = g.bandes - n;
        for (int i = n; i < g.bandes; i++) { g.facteur[i] = intensite ? g.facteur[i - pas] : 0; g.interdit[i] = intensite ? g.interdit[i - pas] : 7; }
    }

    /* ---------- Les fréquences ---------- */
    private void lireSpectre(Granule g, int numero, int canal) {
        int fin = bits.position + g.taille;
        boolean intensite = canal == 1 && (mode & 1) == 1;
        lireFacteurs(g, numero, canal, intensite);
        float[] x = spectre[canal];
        int i = 0;
        for (; i < g.grandes && bits.position < fin; i += 2) {
            int t = g.tables[i < g.region1 ? 0 : i < g.region2 ? 1 : 2];
            int[] arbre = Tables.HUFFMAN[t];
            if (arbre == null) continue;                          // table 0 : que des zéros
            int code = bits.code(arbre), bonus = Tables.BONUS[t];
            x[i] = valeur(code >> 4, bonus);
            x[i + 1] = valeur(code & 15, bonus);
        }
        // Puis des valeurs de -1 à 1, quatre par quatre, jusqu'au bout des données
        for (; i <= LIGNES - 4 && bits.position < fin; i += 4) {
            int code = g.tableUn ? 15 - bits.lire(4) : bits.code(Tables.QUATRE);
            for (int k = 0; k < 4; k++) if ((code >> 3 - k & 1) == 1) x[i + k] = bits.lire(1) == 1 ? -1 : 1;
            if (bits.position > fin) { Arrays.fill(x, i, i + 4, 0); break; }
        }
        bits.position = fin;
        g.dernier = LIGNES;
        while (g.dernier > 0 && x[g.dernier - 1] == 0) g.dernier--;

        // Leur vraie taille : puissance 4/3, puis le volume du granule et celui de la bande
        for (int b = 0, k = 0; b < g.bandes && k < g.dernier; b++) {
            int f = g.fenetre[b], echelle = (g.facteur[b] + (f < 0 && g.preaccent ? Tables.PREACCENT[b] : 0)) * (g.fin ? 4 : 2);
            float force = (float) Math.pow(2, (g.gain - 210 - (f < 0 ? 0 : 8 * g.gainCourt[f]) - echelle) / 4.0);
            for (; k < g.fins[b]; k++) if (x[k] != 0) x[k] = Math.copySign(Tables.PUISSANCES[(int) Math.abs(x[k])], x[k]) * force;
        }
    }
    private int valeur(int v, int bonus) {
        if (v == 15 && bonus > 0) v += bits.lire(bonus);
        return v != 0 && bits.lire(1) == 1 ? -v : v;
    }

    /* ---------- La stéréo ---------- */
    private void separer(Granule gauche, Granule droite) {
        if (mode == 0) return;
        float[] g = spectre[0], d = spectre[1];
        // L'intensité commence après la dernière bande non vide du canal droit (pour chaque fenêtre, s'il y en a trois)
        int[] vide = { 0, 0, 0 };
        int videLong = 0;
        if ((mode & 1) == 1) for (int b = 0, k = 0; b < droite.bandes; k = droite.fins[b++]) {
            boolean plein = false;
            for (int i = k; i < droite.fins[b]; i++) plein |= d[i] != 0;
            if (plein && droite.fenetre[b] < 0) videLong = b + 1;
            if (plein && droite.fenetre[b] >= 0) { vide[droite.fenetre[b]] = b + 1; videLong = droite.longues; }
        }
        float pas = (droite.compression & 1) == 1 ? 0.70710678f : 0.84089642f;
        for (int b = 0, k = 0; b < droite.bandes; k = droite.fins[b++]) {
            int f = droite.fenetre[b], place = droite.facteur[b];
            if ((mode & 1) == 1 && b >= (f < 0 ? videLong : vide[f]) && place != droite.interdit[b]) {
                float a, z;
                if (un) { double r = Math.tan(place * Math.PI / 12); a = place == 6 ? 1 : (float) (r / (1 + r)); z = place == 6 ? 0 : (float) (1 / (1 + r)); }
                else { float p = (float) Math.pow(pas, place + 1 >> 1); a = (place & 1) == 1 ? p : 1; z = (place & 1) == 1 ? 1 : p; }
                for (int i = k; i < droite.fins[b]; i++) { d[i] = g[i] * z; g[i] *= a; }
            } else if ((mode & 2) != 0) for (int i = k; i < droite.fins[b]; i++) {
                float s = g[i], e = d[i];
                g[i] = (s + e) * 0.70710678f;
                d[i] = (s - e) * 0.70710678f;
            }
        }
        gauche.dernier = droite.dernier = Math.max(gauche.dernier, droite.dernier);
    }

    // Les blocs courts arrivent fenêtre par fenêtre : on les range par fréquence. Puis on efface les bavures entre les bandes.
    private void ranger(Granule g, float[] x) {
        if (g.type == 2) {
            int debut = g.longues == 0 ? 0 : g.fins[g.longues - 1];
            for (int b = g.longues, k = debut; b < g.bandes; b += 3) {
                int n = g.fins[b] - k;
                for (int i = 0; i < n; i++) for (int f = 0; f < 3; f++) melange[k + 3 * i + f] = x[k + f * n + i];
                k += 3 * n;
            }
            System.arraycopy(melange, debut, x, debut, LIGNES - debut);
        }
        int bords = g.type != 2 ? 31 : g.mixte ? 1 : 0;
        for (int b = 1; b <= bords; b++) for (int i = 0; i < 8; i++) {
            float haut = x[18 * b - 1 - i], bas = x[18 * b + i];
            x[18 * b - 1 - i] = haut * Tables.CS[i] - bas * Tables.CA[i];
            x[18 * b + i] = bas * Tables.CS[i] + haut * Tables.CA[i];
        }
    }

    /* ---------- Des fréquences au son ---------- */
    // IMDCT : chaque bande de 18 fréquences devient 36 instants, dont la moitié se mélange avec le granule suivant
    private void versLignes(Granule g, int c) {
        float[] x = spectre[c], avant = recouvrement[c], sortie = lignes[c];
        for (int b = 0; b < 32; b++) {
            Arrays.fill(onde, 0);
            float[][] vagues = Tables.IMDCT[g.mixte && b < 2 ? 0 : g.type];
            for (int k = 0; k < 18; k++) {
                float v = x[18 * b + k];
                if (v == 0) continue;
                float[] vague = vagues[k];
                for (int i = 0; i < 36; i++) onde[i] += v * vague[i];
            }
            for (int i = 0; i < 18; i++) {
                float s = onde[i] + avant[18 * b + i];
                sortie[32 * i + b] = (b & i & 1) == 1 ? -s : s;
                avant[18 * b + i] = onde[18 + i];
            }
        }
    }
    // Le filtre à 32 bandes : 32 valeurs deviennent 32 échantillons, en tenant compte des 15 tours d'avant
    private void versSon(int c, short[] sortie, int place) {
        float[] m = memoire[c], somme = onde;
        for (int tour = 0; tour < 18; tour++) {
            int t = tete[c] = tete[c] - 64 & 1023;
            Arrays.fill(m, t, t + 64, 0);
            for (int k = 0; k < 32; k++) {
                float v = lignes[c][32 * tour + k];
                if (v == 0) continue;
                float[] vague = Tables.FILTRE[k];
                for (int i = 0; i < 64; i++) m[t + i] += v * vague[i];
            }
            Arrays.fill(somme, 0, 32, 0);
            for (int i = 0; i < 16; i++) {
                int d = t + 64 * i + 32 * (i & 1) & 1023;
                float[] f = Tables.FENETRE[i];
                for (int j = 0; j < 32; j++) somme[j] += m[d + j] * f[j];
            }
            for (int j = 0; j < 32; j++, place += canaux) sortie[place] = (short) Math.clamp(Math.round(somme[j]), -32768, 32767);
        }
    }

    /** Rien à rendre : tout est en mémoire Java (l'appli Android, elle, a un codec à fermer). */
    @Override public void close() { }

    /** Lit un tableau d'octets bit par bit (des zéros après la fin). */
    private static final class Bits {
        private byte[] octets;
        int position;
        void ouvrir(byte[] octets, int debut) { this.octets = octets; position = debut * 8; }
        int lire(int n) {
            int o = position >> 3, v = 0;
            for (int i = 0; i < 4; i++) v = v << 8 | (o + i < octets.length ? octets[o + i] & 255 : 0);
            v = v << (position & 7) >>> 1 >>> 31 - n;             // (en deux fois : lire 0 bit donne bien 0)
            position += n;
            return v;
        }
        // Descend dans l'arbre jusqu'à une feuille (rangée en négatif)
        int code(int[] arbre) {
            int n = 0;
            do { int o = position >> 3; n = arbre[n + (o < octets.length ? octets[o] >> 7 - (position++ & 7) & 1 : 0)]; } while (n >= 0);
            return ~n;
        }
    }

    /** Les tables de la norme MP3. */
    private static final class Tables {
        // Les limites des bandes : 44,1 - 48 - 32 - 22,05 - 24 - 16 - 8 kHz
        static final int[][] LONGUES = {
            { 0, 4, 8, 12, 16, 20, 24, 30, 36, 44, 52, 62, 74, 90, 110, 134, 162, 196, 238, 288, 342, 418, 576 },
            { 0, 4, 8, 12, 16, 20, 24, 30, 36, 42, 50, 60, 72, 88, 106, 128, 156, 190, 230, 276, 330, 384, 576 },
            { 0, 4, 8, 12, 16, 20, 24, 30, 36, 44, 54, 66, 82, 102, 126, 156, 194, 240, 296, 364, 448, 550, 576 },
            { 0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 116, 140, 168, 200, 238, 284, 336, 396, 464, 522, 576 },
            { 0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 114, 136, 162, 194, 232, 278, 332, 394, 464, 540, 576 },
            { 0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 116, 140, 168, 200, 238, 284, 336, 396, 464, 522, 576 },
            { 0, 12, 24, 36, 48, 60, 72, 88, 108, 132, 160, 192, 232, 280, 336, 400, 476, 566, 568, 570, 572, 574, 576 } };
        static final int[][] COURTES = {
            { 0, 4, 8, 12, 16, 22, 30, 40, 52, 66, 84, 106, 136, 192 },
            { 0, 4, 8, 12, 16, 22, 28, 38, 50, 64, 80, 100, 126, 192 },
            { 0, 4, 8, 12, 16, 22, 30, 42, 58, 78, 104, 138, 180, 192 },
            { 0, 4, 8, 12, 18, 24, 32, 42, 56, 74, 100, 132, 174, 192 },
            { 0, 4, 8, 12, 18, 26, 36, 48, 62, 80, 104, 136, 180, 192 },
            { 0, 4, 8, 12, 18, 26, 36, 48, 62, 80, 104, 134, 174, 192 },
            { 0, 8, 16, 24, 36, 52, 72, 96, 124, 160, 162, 164, 166, 192 } };
        static final int[] TAILLES1 = { 0, 0, 0, 0, 3, 1, 1, 1, 2, 2, 2, 3, 3, 3, 4, 4 }, TAILLES2 = { 0, 1, 2, 3, 0, 1, 2, 3, 1, 2, 3, 1, 2, 3, 2, 3 };
        static final int[] PREACCENT = { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 3, 3, 3, 2, 0 };
        // MPEG 2 : combien de facteurs pour chaque taille (blocs longs, courts, mixtes)
        static final int[][][] PARTAGE = {
            { { 6, 5, 5, 5 }, { 9, 9, 9, 9 }, { 6, 9, 9, 9 } }, { { 6, 5, 7, 3 }, { 9, 9, 12, 6 }, { 6, 9, 12, 6 } },
            { { 11, 10, 0, 0 }, { 18, 18, 0, 0 }, { 15, 18, 0, 0 } }, { { 7, 7, 7, 0 }, { 12, 12, 12, 0 }, { 6, 15, 12, 0 } },
            { { 6, 6, 6, 3 }, { 12, 9, 9, 6 }, { 6, 12, 9, 6 } }, { { 8, 8, 5, 0 }, { 15, 12, 9, 0 }, { 6, 18, 9, 0 } } };
        private static final String DEMI_FENETRE = """
            0 -1 -1 -1 -1 -1 -1 -2 -2 -2 -2 -3 -3 -4 -4 -5 -5 -6 -7 -7 -8 -9 -10 -11 -13 -14 -16 -17 -19 -21 -24 -26 -29 -31 -35 -38 -41 -45 -49 -53 -58 -63 -68 -73 -79 -85 -91 -97 -104 -111 -117 -125
            -132 -139 -147 -154 -161 -169 -176 -183 -190 -196 -202 -208 213 218 222 225 227 228 228 227 224 221 215 208 200 189 177 163 146 127 106 83 57 29 -2 -36 -72 -111 -153 -197 -244 -294 -347 -401
            -459 -519 -581 -645 -711 -779 -848 -919 -991 -1064 -1137 -1210 -1283 -1356 -1428 -1498 -1567 -1634 -1698 -1759 -1817 -1870 -1919 -1962 -2001 -2032 -2057 -2075 -2085 -2087 -2080 -2063 2037
            2000 1952 1893 1822 1739 1644 1535 1414 1280 1131 970 794 605 402 185 -45 -288 -545 -814 -1095 -1388 -1692 -2006 -2330 -2663 -3004 -3351 -3705 -4063 -4425 -4788 -5153 -5517 -5879 -6237 -6589
            -6935 -7271 -7597 -7910 -8209 -8491 -8755 -8998 -9219 -9416 -9585 -9727 -9838 -9916 -9959 -9966 -9935 -9863 -9750 -9592 -9389 -9139 -8840 -8492 -8092 -7640 -7134 6574 5959 5288 4561 3776
            2935 2037 1082 70 -998 -2122 -3300 -4533 -5818 -7154 -8540 -9975 -11455 -12980 -14548 -16155 -17799 -19478 -21189 -22929 -24694 -26482 -28289 -30112 -31947 -33791 -35640 -37489 -39336 -41176
            -43006 -44821 -46617 -48390 -50137 -51853 -53534 -55178 -56778 -58333 -59838 -61289 -62684 -64019 -65290 -66494 -67629 -68692 -69679 -70590 -71420 -72169 -72835 -73415 -73908 -74313 -74630
            -74856 -74992 75038""";
        static final float[] PUISSANCES = new float[8207], CS = new float[8], CA = new float[8];
        static final float[][][] IMDCT = new float[4][18][36];
        static final float[][] FILTRE = new float[32][64], FENETRE = new float[16][32];
        static final int[][] HUFFMAN = new int[32][];
        static final int[] BONUS = { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3, 4, 6, 8, 10, 13, 4, 5, 6, 7, 8, 9, 11, 13 };
        static final int[] QUATRE;

        static {
            for (int i = 0; i < PUISSANCES.length; i++) PUISSANCES[i] = (float) Math.pow(i, 4 / 3.0);
            double[] c = { -0.6, -0.535, -0.33, -0.185, -0.095, -0.041, -0.0142, -0.0037 };
            for (int i = 0; i < 8; i++) { CS[i] = (float) (1 / Math.sqrt(1 + c[i] * c[i])); CA[i] = (float) (c[i] / Math.sqrt(1 + c[i] * c[i])); }
            for (int k = 0; k < 18; k++) for (int i = 0; i < 36; i++) {
                double onde = Math.cos(Math.PI / 72 * (2 * i + 19) * (2 * k + 1)), longue = Math.sin(Math.PI / 36 * (i + 0.5));
                double montee = i < 18 ? longue : i < 24 ? 1 : i < 30 ? Math.sin(Math.PI / 12 * (i - 17.5)) : 0;
                double descente = i >= 18 ? longue : i >= 12 ? 1 : i >= 6 ? Math.sin(Math.PI / 12 * (i - 5.5)) : 0;
                IMDCT[0][k][i] = (float) (onde * longue);
                IMDCT[1][k][i] = (float) (onde * montee);
                IMDCT[3][k][i] = (float) (onde * descente);
            }
            // Blocs courts : trois petites fenêtres de 12 instants, décalées de 6
            for (int k = 0; k < 18; k++) for (int i = 0; i < 12; i++)
                IMDCT[2][k][6 + k % 3 * 6 + i] = (float) (Math.cos(Math.PI / 24 * (2 * i + 7) * (2 * (k / 3) + 1)) * Math.sin(Math.PI / 12 * (i + 0.5)));
            for (int k = 0; k < 32; k++) for (int i = 0; i < 64; i++) FILTRE[k][i] = (float) Math.cos(Math.PI / 64 * (16 + i) * (2 * k + 1));
            // La fenêtre du filtre est symétrique : la norme en donne 512 valeurs, la moitié suffit
            int[] f = nombres(DEMI_FENETRE);
            for (int i = 0; i < 512; i++) FENETRE[i / 32][i % 32] = (i <= 256 ? f[i] : i % 64 == 0 ? f[512 - i] : -f[512 - i]) / 2f;

            huffman();
            for (int i = 17; i < 24; i++) HUFFMAN[i] = HUFFMAN[16];
            for (int i = 25; i < 32; i++) HUFFMAN[i] = HUFFMAN[24];
            QUATRE = arbre(0, "1 5 4 5 6 5 4 4 7 3 6 0 7 2 3 1", "1445465645565666");
        }
        private static int[] nombres(String s) { return Arrays.stream(s.strip().split("\\s+")).mapToInt(Integer::parseInt).toArray(); }

        // Un arbre de Huffman : deux cases par nœud (bit 0, bit 1), une suite ou une feuille (~valeur). cote 0 : la valeur est l'indice
        private static int[] arbre(int cote, String codes, String tailles) {
            int[] c = nombres(codes), arbre = new int[c.length * 2];
            int libre = 2;
            for (int i = 0; i < c.length; i++) {
                int n = 0;
                for (int b = Character.digit(tailles.charAt(i), 36) - 1; b >= 0; b--) {
                    int ici = n + (c[i] >> b & 1);
                    if (b == 0) arbre[ici] = ~(cote == 0 ? i : i / cote << 4 | i % cote);
                    else { if (arbre[ici] == 0) { arbre[ici] = libre; libre += 2; } n = arbre[ici]; }
                }
            }
            return arbre;
        }

        // Pour chaque table : les codes, puis leur longueur en bits (en base 36)
        private static void huffman() {
            HUFFMAN[1] = arbre(2, "1 1 1 0", "1323");
            HUFFMAN[2] = arbre(3, "1 2 1 3 1 1 3 2 0", "136335556");
            HUFFMAN[3] = arbre(3, "3 2 1 1 1 1 3 2 0", "226325556");
            HUFFMAN[5] = arbre(4, "1 2 6 5 3 1 4 4 7 5 7 1 6 1 1 0", "1367336766787678");
            HUFFMAN[6] = arbre(4, "7 3 5 1 6 2 3 2 5 4 4 1 3 3 2 0", "3357324544566567");
            HUFFMAN[7] = arbre(6, "1 2 10 19 16 10 3 3 7 10 5 3 11 4 13 17 8 4 12 11 18 15 11 2 7 6 9 14 3 1 6 4 5 3 2 0", "13688934677865788977899977899a889aaa");
            HUFFMAN[8] = arbre(6, "3 4 6 18 12 5 5 1 2 16 9 3 7 3 5 14 7 3 19 17 15 13 10 4 13 5 8 11 5 1 12 4 4 1 1 0", "23688932488864688988899a8789aa9899bb");
            HUFFMAN[9] = arbre(6, "7 5 9 14 15 7 6 4 5 5 6 7 7 6 8 8 8 5 15 6 9 10 5 1 11 7 9 6 4 1 14 4 6 2 6 0", "335689334568445678656778767789878899");
            HUFFMAN[10] = arbre(8, "1 2 10 23 35 30 12 17 3 3 8 12 18 21 12 7 11 9 15 21 32 40 19 6 14 13 22 34 46 23 18 7 20 19 33 47 27 22 9 3 31 22 41 26 21 20 5 3 14 13 10 11 16 6 5 1 9 8 7 8 4 4 2 0", "1368999a3467898866789a997789aa9a889aaaaa99aabbab889aaabb989aabbb");
            HUFFMAN[11] = arbre(8, "3 4 10 24 34 33 21 15 5 3 4 10 32 17 11 10 11 7 13 18 30 31 20 5 25 11 19 59 27 18 12 5 35 33 31 58 30 16 7 5 28 26 32 19 17 15 8 14 14 12 9 13 14 9 4 1 11 4 6 6 6 3 2 0", "23578989334688785567898876798a8988899a9a889aabab87789aaa8789aaaa");
            HUFFMAN[12] = arbre(8, "9 6 16 33 41 39 38 26 7 5 6 9 23 16 26 11 17 7 11 14 21 30 10 7 17 10 15 12 18 28 14 5 32 13 22 19 18 16 9 5 40 17 31 29 17 13 4 2 27 12 11 15 10 7 4 1 27 12 8 12 6 3 1 0", "4357899933457788545678786566788876778889878889898778899a9889999a");
            HUFFMAN[13] = arbre(16, """
                1 5 14 21 34 51 46 71 42 52 68 52 67 44 43 19 3 4 12 19 31 26 44 33 31 24 32 24 31 35 22 14 15 13 23 36 59 49 77 65 29 40 30 40 27 33 42 16 22 20 37 61 56 79 73 64 43 76 56 37 26 31 25 14 35
                16 60 57 97 75 114 91 54 73 55 41 48 53 23 24 58 27 50 96 76 70 93 84 77 58 79 29 74 49 41 17 47 45 78 74 115 94 90 79 69 83 71 50 59 38 36 15 72 34 56 95 92 85 91 90 86 73 77 65 51 44 43 42
                43 20 30 44 55 78 72 87 78 61 46 54 37 30 20 16 53 25 41 37 44 59 54 81 66 76 57 54 37 18 39 11 35 33 31 57 42 82 72 80 47 58 55 21 22 26 38 22 53 25 23 38 70 60 51 36 55 26 34 23 27 14 9 7
                34 32 28 39 49 75 30 52 48 40 52 28 18 17 9 5 45 21 34 64 56 50 49 45 31 19 12 15 10 7 6 3 48 23 20 39 36 35 53 21 16 23 13 10 6 1 4 2 16 15 17 27 25 20 29 11 17 12 16 8 1 1 0 1""", "1467899a9abbccdd3467889999aabccc667899aa9aabbcdd77899aaaabbbbcdd8799aabbabbccdde989aaabbbbcbddee99aabbbbbcccddeea9abbbccccdddegg989aabbccccddeffa9aabbbdcddeeegfaaabbccdcdedefghbaabccccdddefffgbbbccdcdeefffgggcbcdddeeeeefgfggdccdddfeehfffhggccdeeefeffggjijg");
            HUFFMAN[15] = arbre(16, """
                7 12 18 53 47 76 124 108 89 123 108 119 107 81 122 63 13 5 16 27 46 36 61 51 42 70 52 83 65 41 59 36 19 17 15 24 41 34 59 48 40 64 50 78 62 80 56 33 29 28 25 43 39 63 55 93 76 59 93 72 54 75
                50 29 52 22 42 40 67 57 95 79 72 57 89 69 49 66 46 27 77 37 35 66 58 52 91 74 62 48 79 63 90 62 40 38 125 32 60 56 50 92 78 65 55 87 71 51 73 51 70 30 109 53 49 94 88 75 66 122 91 73 56 42
                64 44 21 25 90 43 41 77 73 63 56 92 77 66 47 67 48 53 36 20 71 34 67 60 58 49 88 76 67 106 71 54 38 39 23 15 109 53 51 47 90 82 58 57 48 72 57 41 23 27 62 9 86 42 40 37 70 64 52 43 70 55 42
                25 29 18 11 11 118 68 30 55 50 46 74 65 49 39 24 16 22 13 14 7 91 44 39 38 34 63 52 45 31 52 28 19 14 8 9 3 123 60 58 53 47 43 32 22 37 24 17 12 15 10 2 1 71 37 34 30 28 20 17 26 21 16 10 6
                8 6 2 0""", "345778999aabbbcd43567788899aaabb55567788899aabbb6667788999aaabbb7677889999aaabbb8778889999aabbbc978889999aaabbcc9889999aaaaabbbc9889999aaaabbccc989999aaabbbbccca999aaaaabbbbcdca999aaaabbbbcccdba9aaabbbbbbccddbaaaabbbbcccccddcbbbbbbbccccddcdcbbbbbbcccccdddd");
            HUFFMAN[16] = arbre(16, """
                1 5 14 44 74 63 110 93 172 149 138 242 225 195 376 17 3 4 12 20 35 62 53 47 83 75 68 119 201 107 207 9 15 13 23 38 67 58 103 90 161 72 127 117 110 209 206 16 45 21 39 69 64 114 99 87 158 140
                252 212 199 387 365 26 75 36 68 65 115 101 179 164 155 264 246 226 395 382 362 9 66 30 59 56 102 185 173 265 142 253 232 400 388 378 445 16 111 54 52 100 184 178 160 133 257 244 228 217 385
                366 715 10 98 48 91 88 165 157 148 261 248 407 397 372 380 889 884 8 85 84 81 159 156 143 260 249 427 401 392 383 727 713 708 7 154 76 73 141 131 256 245 426 406 394 384 735 359 710 352 11
                139 129 67 125 247 233 229 219 393 743 737 720 885 882 439 4 243 120 118 115 227 223 396 746 742 736 721 712 706 223 436 6 202 224 222 218 216 389 386 381 364 888 443 707 440 437 1728 4 747
                211 210 208 370 379 734 723 714 1735 883 877 876 3459 865 2 377 369 102 187 726 722 358 711 709 866 1734 871 3458 870 434 0 12 10 7 11 10 17 11 9 13 12 10 7 5 3 1 3""", "146899aabbbcccd934678999aaabcbc8667899aababbbcc987899aaabbcccdda9899aabbbcccddd99899abbcbccdddeaa99abbbbccccddeaa9aabbbccddddffaaaabbbccddddeeeabaabbccddddededbbbabccccdeeeffeacbbbccdeeeeeedebcccccddddfeeeegbecccddeeegfffhfbddbceedeefgfhfeb98899aaabbbbbbb8");
            HUFFMAN[24] = arbre(16, """
                15 13 46 80 146 262 248 434 426 669 653 649 621 517 1032 88 14 12 21 38 71 130 122 216 209 198 327 345 319 297 279 42 47 22 41 74 68 128 120 221 207 194 182 340 315 295 541 18 81 39 75 70
                134 125 116 220 204 190 178 325 311 293 271 16 147 72 69 135 127 118 112 210 200 188 352 323 306 285 540 14 263 66 129 126 119 114 214 202 192 180 341 317 301 281 262 12 249 123 121 117 113
                215 206 195 185 347 330 308 291 272 520 10 435 115 111 109 211 203 196 187 353 332 313 298 283 531 381 17 427 212 208 205 201 193 186 177 169 320 303 286 268 514 377 16 335 199 197 191 189
                181 174 333 321 305 289 275 521 379 371 11 668 184 183 179 175 344 331 314 304 290 277 530 383 373 366 10 652 346 171 168 164 318 309 299 287 276 263 513 375 368 362 6 648 322 316 312 307
                302 292 284 269 261 512 376 370 364 359 4 620 300 296 294 288 282 273 266 515 380 374 369 365 361 357 2 1033 280 278 274 267 264 259 382 378 372 367 363 360 358 356 0 43 20 19 17 15 13 11 9
                7 6 4 7 5 3 1 3""", "4467899aabbbbbc94456788999aaaaa865677889999aaab776778889999aaaa78778888999aaaab79788889999aaaaa7988889999aaaaab7a8889999aaaaabb8a99999999aaaabb8a999999aaaaabbb8b9999aaaaaabbbb8ba999aaaaaabbbb8baaaaaaaaabbbbb8baaaaaaabbbbbbb8caaaaaabbbbbbbb88777777777788884");
        }
    }
}
