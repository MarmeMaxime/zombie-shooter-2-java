package jeu.base;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.*;

/** Le son : un petit mélangeur maison. Les bruitages sont décodés au lancement, la musique au fil de la lecture. */
public final class Son {
    private static final double MORT = 5;          // le fichier est enregistré très bas : 14 dB de plus
    private static final int FREQUENCE = 48000, BLOC = 512, MAX_PAREILS = 6;
    public static final String MUSIQUE_DU_DUEL = "sergentVSzombie";
    private static final Map<String, String> FICHIERS = new LinkedHashMap<>();
    private static final Set<String> VARIES = Set.of("grognement", "grognementTank", "clang", "armure", "voix", "chevre", "rale", "criFemme", "hurlement");   // un peu différents à chaque fois

    /** Les bruitages qui ont plusieurs enregistrements, « nom-2 », « nom-3 »… : à chaque fois, on en tire un au sort. */
    private static final Map<String, Integer> PRISES = Map.of("grognement", 7, "grognementTank", 4, "rale", 4, "criFemme", 4, "hurlement", 3);

    static {
        String[] liste = {
            "fusil", "armes/america", "pompe", "armes/rebecca", "grenade", "armes/grenada", "foudre", "armes/zeus", "foudreImpact", "armes/zeus-partage",
            "explosion", "armes/boom", "artifice", "armes/artifiSon", "pschitt", "armes/petard-mouillee", "pouvoirPret", "pouvoirs/pouvoir-pret", "rafale", "pouvoirs/rafale",
            "onde", "pouvoirs/onde", "sifflement", "pouvoirs/sifflement", "orage", "pouvoirs/orage", "degat", "joueur/skill-issue", "succes", "joueur/timothe", "chevre", "joueur/chevreSon",
            "mort", "zombies/gg", "grognement", "zombies/grognement", "grognementTank", "zombies/grognement-tank", "cri", "zombies/cri-joggeur",
            "rale", "zombies/rale-1", "criFemme", "zombies/cri-femme-1", "hurlement", "zombies/hurlement-1",
            "eclatement", "zombies/sploutch", "soin", "zombies/soin", "esquive", "zombies/tu-miss", "ricochet", "zombies/foutu-ricochet",
            "bouclierBrise", "zombies/bouclier-mort", "pelletee", "zombies/creuse", "impactTerre", "zombies/impact-creuse", "tombe", "zombies/toi",
            "aboiement", "zombies/kobi", "couinement", "zombies/kobi-miaule", "chant", "zombies/chant-faux", "bossArrive", "boss/boss-arrive",
            "bossMort", "boss/boss-mort", "crachat", "boss/crachat", "clang", "boss/clang", "roulement", "boss/ferraille-roule", "creuse", "boss/creuse",
            "armure", "boss/plot-armor", "foule", "boxe/foule", "coupPoing", "boxe/daron", "coupFort", "boxe/daron-prime", "coupBloque", "boxe/anti-daron",
            "cloche", "boxe/ding-ding", "rugissement", "boxe/rugissement", "fanfare", "campagne/la-win", "sirene", "campagne/alerte-psychopate",
            "tonnerre", "campagne/pika-pika", "pierre", "campagne/tape-pierre", "eboulement", "campagne/mort-pierre", "bipCharge", "campagne/bip-boom",
            "panneCourant", "campagne/panne-courant", "moteur", "boucles/horreur", "pluie", "boucles/pluie", "alarme", "boucles/car-jacking"
        };
        for (int i = 0; i < liste.length; i += 2) FICHIERS.put(liste[i], "bruitages/" + liste[i + 1]);
        PRISES.forEach((nom, n) -> { for (int k = 2; k <= n; k++) FICHIERS.put(nom + "-" + k, FICHIERS.get(nom).replaceFirst("-1$", "") + "-" + k); });
        for (String c : new String[] { "commun", "rare", "epique", "legendaire", "mythique", "unique", "ouverture", "tick" }) FICHIERS.put("caisse-" + c, "bruitages/caisses/" + c);
        for (String v : new String[] { "Sergent", "Brutus", "Labo", "Mira", "Commandant", "Radio", "Odette", "Lassie" }) FICHIERS.put("voix" + v, "bruitages/voix/" + v.toLowerCase());
        FICHIERS.put("radio", "bruitages/voix/radio-gresillement");
        FICHIERS.put("bouton", "button_sound");
    }

    private record Bruitage(short[] donnees, int canaux, double frequence) { }

    /** Un bruitage en train d'être joué. */
    public static final class Voix {
        private final String nom;
        private final Bruitage b;
        private final double pas, volume;
        private double position, regime, gain = 1;
        private boolean boucle;
        private volatile double force = 1, vitesse = 1, fondu;   // fondu : secondes pour s'éteindre
        private volatile boolean finie;
        private Voix(String nom, Bruitage b, double vitesse, double volume) { this.nom = nom; this.b = b; this.pas = b.frequence / FREQUENCE * vitesse; this.volume = volume; }
        public void arreter() { finie = true; }
        public void arreter(double duree) { if (fondu == 0) fondu = duree; }
        public void force(double f) { force = f; }
    }
    /** Un son qui tourne jusqu'à ce qu'on l'arrête : un moteur, la pluie, une alarme (null s'il n'est pas là). */
    public static Voix boucle(String nom, double force) {
        Bruitage b = BRUITAGES.get(nom);
        if (b == null || muet) return null;
        Voix v = new Voix(nom, b, 1, nom.equals("pluie") ? 0.4 : 1);   // (la pluie couvrait la musique et les voix)
        v.boucle = true;
        v.force = force;
        synchronized (VOIX) { VOIX.add(v); }
        return v;
    }
    /** Arrête ce bruitage partout où il joue. */
    public static void couper(String nom) { synchronized (VOIX) { VOIX.removeIf(v -> v.nom.equals(nom)); } }

    private static final class Musique {
        final DecodeurMp3 mp3;
        final double volume;
        short[] tampon = {};
        double position;
        boolean finie;
        double presence = 1, montee = MONTEE;       // elle s'éteint et revient en fondu, jamais d'un coup
        Musique(DecodeurMp3 mp3, double volume) { this.mp3 = mp3; this.volume = volume; }

        void aller(double secondes) { tampon = mp3.aller(secondes); position = 0; presence = 0; montee = 0.012; }
        // Ajoute la musique au mélange (rapprochée de 48 kHz par interpolation)
        void meler(double[] m, double volume, boolean seTait) {
            double vitesse = seTait ? -1 / (EXTINCTION * FREQUENCE) : 1 / (montee * FREQUENCE);
            int c = mp3.canaux;
            double pas = (double) mp3.frequence / FREQUENCE;
            for (int i = 0; i < BLOC; i++) {
                int k = (int) position;
                while ((k + 1) * c + c > tampon.length) {
                    short[] suite = mp3.suivants();
                    if (suite == null) { finie = true; return; }
                    int garde = Math.max(0, tampon.length - k * c);
                    short[] neuf = new short[garde + suite.length];
                    System.arraycopy(tampon, tampon.length - garde, neuf, 0, garde);
                    System.arraycopy(suite, 0, neuf, garde, suite.length);
                    tampon = neuf;
                    position -= k;
                    k = 0;
                }
                presence = Monde.borner(presence + vitesse, 0, 1);
                double f = position - k, gain = volume * presence * presence * (3 - 2 * presence);
                for (int cote = 0; cote < 2; cote++) {
                    int d = cote % c;
                    m[i * 2 + cote] += gain * (tampon[k * c + d] * (1 - f) + tampon[(k + 1) * c + d] * f);
                }
                position += pas;
            }
            if (presence == 1) montee = MONTEE;
        }
    }

    private static final double EXTINCTION = 0.35, MONTEE = 0.25;     // secondes
    public static volatile double volumeMusique = 0.8, volumeEffets = 0.8;
    public static volatile boolean actif = true;
    public static volatile boolean muet;                  // la console avance la partie d'un coup : pas des centaines de bruits à la fois
    private static volatile boolean enPause;
    private static double retenue;                  // secondes pendant lesquelles la musique se tait encore (protégée par VOIX)
    private static final Map<String, Bruitage> BRUITAGES = new ConcurrentHashMap<>();
    private static final List<Voix> VOIX = new ArrayList<>();
    private static final ExecutorService CHARGEUR = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "chargeur"); t.setDaemon(true); return t; });
    private static volatile boolean demarre;
    private static Musique duBoss;                  // celle du boss, tant qu'il est là ; l'autre attend, sans rien perdre (protégée par VOIX)
    private static volatile String bossVoulu = "";
    private static Musique musique, extrait;        // extrait : celle qu'on écoute depuis le jukebox, à la place (protégées par VOIX, comme la liste)
    private static volatile Playlist.Morceau ecoute, enCours;
    private static volatile double ecoule, duree;   // où en est l'extrait, en secondes
    private static volatile String ambiance = "";
    private static volatile int demande;            // numéro de la dernière musique demandée
    private static int indexHardcore;

    public static void demarrer() {
        demarre = true;
        CHARGEUR.execute(() -> {
            synthetiser();
            FICHIERS.forEach((nom, chemin) -> {
                try { BRUITAGES.put(nom, decoder(chemin)); }
                catch (RuntimeException | IOException e) { System.err.println("Son ignoré, " + chemin + " : " + e.getMessage()); }
            });
            bouquet();
        });
        Thread t = new Thread(Son::melanger, "son");
        t.setDaemon(true);
        t.setPriority(Thread.MAX_PRIORITY);
        t.start();
    }

    private static byte[] octets(String chemin) throws IOException {
        try (InputStream flux = Son.class.getResourceAsStream("/son/" + chemin + ".mp3")) {
            if (flux == null) throw new IOException("fichier absent");
            return flux.readAllBytes();
        }
    }

    private static Bruitage decoder(String chemin) throws IOException {
        try (DecodeurMp3 d = new DecodeurMp3(octets(chemin))) {
            List<short[]> morceaux = new ArrayList<>();
            int total = 0;
            for (short[] m; (m = d.suivants()) != null; total += m.length) morceaux.add(m);
            short[] tout = new short[total];
            int i = 0;
            for (short[] m : morceaux) { System.arraycopy(m, 0, tout, i, m.length); i += m.length; }
            return new Bruitage(tout, d.canaux, d.frequence);
        }
    }

    /* ---------- Bruitages ---------- */
    public static List<String> noms() { return FICHIERS.keySet().stream().filter(n -> !n.matches(".*-\\d")).toList(); }
    public static Voix effet(String nom) { return effet(nom, 1); }
    /** ton : plus de 1 pour plus aigu (et plus rapide). */
    public static Voix effet(String nom, double ton) {
        int prise = PRISES.containsKey(nom) ? 1 + (int) (Math.random() * PRISES.get(nom)) : 1;
        Bruitage b = BRUITAGES.getOrDefault(nom + "-" + prise, BRUITAGES.get(nom));
        if (b == null || !actif || muet) return null;
        double vitesse = nom.equals("voix") ? Monde.hasard(0.88, 1.13) * ton : VARIES.contains(nom) || nom.startsWith("voix") ? Monde.hasard(0.92, 1.08) : ton;
        Voix v = new Voix(nom, b, vitesse, nom.equals("fusil") || nom.equals("chevre") ? 0.4 : nom.equals("bouton") || nom.equals("artifice") ? 0.5 : nom.equals("mort") ? MORT : prise == 1 && nom.startsWith("grognement") ? 3.5 : 1);   // (les deux premiers grognements sont enregistrés plus bas que les autres)
        synchronized (VOIX) {
            List<Voix> pareilles = VOIX.stream().filter(o -> o.nom.equals(nom)).toList();
            if (nom.equals("mort")) v.force = 1 / Math.sqrt(1 + pareilles.stream().filter(o -> o.position < 0.12 * o.b.frequence).count());   // (plusieurs morts d'un coup ne saturent pas)
            if (pareilles.size() >= MAX_PAREILS) VOIX.remove(pareilles.getFirst());
            VOIX.add(v);
        }
        return v;
    }

    /** L'air de la Diva, qui doit finir en même temps que sa jauge. */
    public static Voix chanter(double duree) {
        Voix v = effet("chant");
        if (v != null) v.position = Math.max(0, v.b.donnees.length / v.b.canaux - duree * v.b.frequence);
        return v;
    }

    /* ---------- Musique ---------- */
    /** "menu", "normal", "hardcore" (playlists), ou "" pour le silence. */
    public static void ambiance(String nom) {
        boss("");
        enPause = false;
        retenir(0);
        if (nom.equals(ambiance)) return;
        ambiance = nom;
        indexHardcore = (int) (Math.random() * 10);
        synchronized (VOIX) { VOIX.removeIf(v -> v.nom.equals("chant")); }
        lancer();
    }

    /** Un boss arrive (son nom) ou s'en va (""). Les morceaux que le joueur a choisis passent avant : ni jukebox, ni playlist classique du Hardcore interrompus. */
    public static void boss(String nom) {
        if (!demarre || nom.equals(bossVoulu)) return;
        if (!nom.isEmpty() && !bossPermis()) return;
        boolean alternatif = ambiance.equals("hardcore");
        bossVoulu = nom;
        if (nom.isEmpty()) return;                  // (le mélangeur la baisse, puis la ferme)
        CHARGEUR.execute(() -> {
            Musique neuve = nom.equals(bossVoulu) ? ouvrir(Playlist.duBoss(nom, alternatif)) : null, ancienne;
            if (neuve == null) return;
            neuve.presence = 0;
            synchronized (VOIX) { ancienne = duBoss; duBoss = neuve; }
            if (ancienne != null) ancienne.mp3.close();
        });
    }

    private static boolean bossPermis() { return Playlist.cochees() == 0 && (ambiance.equals("normal") || ambiance.equals("hardcore") && Playlist.eurobeat()); }

    private static void lancer() {
        int numero = ++demande;
        String nom = ambiance;
        CHARGEUR.execute(() -> {
            Musique neuve = null;
            if (numero == demande && !nom.isEmpty()) {
                enCours = prochaine(nom);
                neuve = ouvrir(enCours);
            }
            Musique ancienne;
            synchronized (VOIX) { ancienne = musique; musique = neuve; }
            if (ancienne != null) ancienne.mp3.close();
        });
    }

    private static Playlist.Morceau prochaine(String nom) {
        List<Playlist.Morceau> l = new ArrayList<>(Playlist.possibles(nom));
        if (l.isEmpty()) return new Playlist.Morceau("musiques/" + nom, "", nom.equals(MUSIQUE_DU_DUEL) ? 0.06 : 1);   // (celle du duel est enregistrée beaucoup plus fort)
        if (nom.equals("hardcore") && Playlist.cochees() == 0) return l.get(indexHardcore++ % l.size());               // dans l'ordre, depuis n'importe où
        if (l.size() > 1) l.remove(enCours);                                                                           // au hasard, jamais deux fois la même de suite
        return l.get((int) (Math.random() * l.size()));
    }
    private static Musique ouvrir(Playlist.Morceau m) {
        try { return new Musique(new DecodeurMp3(octets(m.fichier())), m.volume()); }
        catch (RuntimeException | IOException e) { System.err.println("Musique ignorée, " + m.fichier() + " : " + e.getMessage()); return null; }
    }
    /** Le joueur a changé ses playlists : si ce qui passe n'en fait plus partie, on enchaîne. */
    public static void choixChange() {
        if (!bossPermis()) boss("");
        List<Playlist.Morceau> l = Playlist.possibles(ambiance);
        if (!l.isEmpty() && !l.contains(enCours)) lancer();
    }
    /** Joue ce morceau par-dessus tout, même en pause ; null : on s'arrête, et la musique d'avant reprend où elle en était. */
    public static void ecouter(Playlist.Morceau m) {
        ecoute = m;
        duree = 0;
        CHARGEUR.execute(() -> {
            Musique neuf = m == null || m != ecoute ? null : ouvrir(m), ancien;
            double d = neuf == null ? 0 : neuf.mp3.duree();
            synchronized (VOIX) { ancien = extrait; extrait = neuf; ecoule = 0; duree = d; }
            if (ancien != null) ancien.mp3.close();
        });
    }
    public static Playlist.Morceau ecoute() { return ecoute; }
    public static double ecoule() { return Math.min(ecoule, duree); }
    /** Zéro tant que l'extrait n'est pas prêt. */
    public static double duree() { return duree; }

    /** Écran PAUSE : la musique et les bruitages en cours s'arrêtent, et reprendront où ils en étaient. */
    public static void pause(boolean valeur) { enPause = valeur; }

    /** La musique se tait, sans rien perdre, pour ces quelques secondes : à redemander tant que le silence doit durer. */
    public static void retenir(double secondes) { synchronized (VOIX) { retenue = secondes; } }

    /** Fin du silence : si c'est bien ce morceau qui joue, il repart de cet instant, tout de suite. */
    public static void reprendre(String nom, double secondes) {
        synchronized (VOIX) {
            retenue = 0;
            if (musique != null && nom.equals(ambiance)) musique.aller(secondes);
        }
    }

    /* ---------- Le mélangeur ---------- */
    /** Si la sortie son disparaît (casque débranché…), on réessaie toutes les deux secondes. */
    private static void melanger() {
        while (true) {
            jouer();
            try { Thread.sleep(2000); } catch (InterruptedException e) { return; }
        }
    }
    private static void jouer() {
        AudioFormat format = new AudioFormat(FREQUENCE, 16, 2, true, false);
        try (SourceDataLine ligne = AudioSystem.getSourceDataLine(format)) {
            ligne.open(format, BLOC * 4 * 5);
            ligne.start();
            double[] m = new double[BLOC * 2];
            byte[] sortie = new byte[BLOC * 4];
            while (true) {
                Arrays.fill(m, 0);
                boolean suivante = false;
                synchronized (VOIX) {
                    suivante = melerMusique(m);
                    for (Voix v : VOIX) if (!enPause || !v.boucle && !v.nom.equals("chant")) meler(m, v);
                    VOIX.removeIf(v -> v.finie);
                }
                if (suivante) lancer();   // la playlist continue (et la musique du menu tourne en boucle)
                for (int i = 0; i < m.length; i++) {
                    int s = (int) Monde.borner(actif ? m[i] : 0, -32768, 32767);
                    sortie[2 * i] = (byte) s;
                    sortie[2 * i + 1] = (byte) (s >> 8);
                }
                if (ligne.write(sortie, 0, sortie.length) < sortie.length) throw new LineUnavailableException("elle s'est arrêtée");
            }
        } catch (LineUnavailableException | RuntimeException e) {
            System.err.println("Pas de sortie son : " + e.getMessage());
        }
    }

    /** Rend true quand le morceau est fini. (VOIX est déjà prise) */
    private static boolean melerMusique(double[] m) {
        if (extrait != null) {
            if (!actif) return false;
            extrait.meler(m, extrait.volume * volumeMusique, false);
            ecoule += (double) BLOC / FREQUENCE;
            if (extrait.finie) { CHARGEUR.execute(extrait.mp3::close); extrait = null; ecoute = null; }
            return false;
        }
        if (enPause) return false;
        boolean silence = retenue > 0, seTait = silence;
        if (silence) retenue -= (double) BLOC / FREQUENCE;
        if (duBoss != null && actif) {
            boolean parti = bossVoulu.isEmpty();
            duBoss.meler(m, duBoss.volume * volumeMusique, parti || silence);
            if (duBoss.finie) { duBoss.aller(0); duBoss.finie = false; }        // elle tourne en boucle
            if (parti && duBoss.presence == 0) { CHARGEUR.execute(duBoss.mp3::close); duBoss = null; }
            seTait |= !parti;
        }
        if (musique == null || !actif || seTait && musique.presence == 0) return false;
        musique.meler(m, musique.volume * volumeMusique, seTait);
        if (!musique.finie) return false;
        Musique vieille = musique;
        musique = null;
        CHARGEUR.execute(vieille.mp3::close);
        return true;
    }

    private static void meler(double[] m, Voix v) {
        short[] d = v.b.donnees;
        int c = v.b.canaux;
        if (v.nom.equals("moteur") && (v.regime -= (double) BLOC / FREQUENCE) <= 0) { v.regime = Monde.hasard(0.9, 1.5); v.vitesse = Monde.hasard(0.88, 1.22); }   // il accélère, puis retombe
        for (int i = 0; i < BLOC; i++) {
            if (v.fondu > 0 && (v.gain -= 1 / (v.fondu * FREQUENCE)) <= 0) v.finie = true;
            if (v.boucle && ((int) v.position + 1) * c + c > d.length) v.position = 0;
            int k = (int) v.position;
            if (v.finie || (k + 1) * c + c > d.length) { v.finie = true; return; }
            double f = v.position - k, gain = v.volume * volumeEffets * v.force * v.gain;
            for (int cote = 0; cote < 2; cote++) m[i * 2 + cote] += gain * (d[k * c + cote % c] * (1 - f) + d[(k + 1) * c + cote % c] * f);
            v.position += v.pas * v.vitesse;
        }
    }

    /* ---------- Les quelques sons sans fichier (le Candidat, les fumigènes, le décompte) ---------- */
    private static void synthetiser() {
        double[] s = new double[FREQUENCE / 3];
        for (int k = 0; k < 3; k++) ton(s, 1500 + k * 162, 1500 + k * 162, k * 0.09, 0.05, 0.07, false);
        garder("muselet", s);
        s = new double[FREQUENCE * 7 / 100];     // un monstre encaisse un coup sans tomber
        ton(s, 210, 90, 0, 0.06, 0.036, false); souffle(s, 0, 0.03, 0.022, 0.5);
        garder("impact", s);
        s = new double[FREQUENCE * 6 / 10];
        ton(s, 240, 900, 0, 0.09, 0.4, false); souffle(s, 0.04, 0.5, 0.12, 0.9);
        garder("bouchon", s);
        s = new double[FREQUENCE * 21 / 10];
        ton(s, 1900, 2300, 0, 0.35, 0.04, false);
        for (double t : new double[] { 0.4, 0.56, 0.7, 0.9, 1.25, 1.4, 1.55, 1.75, 1.9 }) { ton(s, Monde.hasard(210, 270), 180, t, 0.12, 0.05, true); souffle(s, t, 0.1, 0.05, 0.2); }
        garder("megaphone", s);
        s = new double[FREQUENCE * 17 / 10];   // le Danseur : quelques notes de basse funk, puis une cymbale quand il pose
        double[] basse = { 82.4, 0, 82.4, 0.25, 98, 0.38, 110, 0.63, 123.5, 0.88, 110, 1.01, 146.8, 1.26, 82.4, 1.51 };
        for (int i = 0; i < basse.length; i += 2) { for (int k = 1; k < 6; k++) ton(s, basse[i] * k, basse[i] * 0.97 * k, basse[i + 1], 0.13, 0.06 / k, false); ton(s, basse[i] * 2, basse[i] * 2, basse[i + 1], 0.06, 0.03, true); }
        garder("danseur", s);
        s = new double[FREQUENCE / 2];
        souffle(s, 0, 0.5, 0.09, 1); ton(s, 1318, 1318, 0, 0.12, 0.07, false); ton(s, 1760, 1760, 0.1, 0.25, 0.07, false);
        garder("pose", s);
        s = new double[FREQUENCE / 10];   // une syllabe de Monsieur Andrée : basse, ronde et posée
        ton(s, 135, 116, 0, 0.09, 0.12, false); ton(s, 270, 270, 0, 0.06, 0.03, false);
        garder("voix", s);
        s = new double[FREQUENCE];               // le piano invendu : un do, un peu faux (les autres notes en viennent)
        for (int k = 1; k < 6; k++) ton(s, 261.6 * k, 261.2 * k, 0, 1 - k * 0.13, 0.16 / (k * k * 0.7), false);
        ton(s, 264.5, 264.5, 0, 0.7, 0.05, false); souffle(s, 0, 0.02, 0.1, 0.4);
        garder("piano", s);
        s = new double[FREQUENCE * 13 / 10];     // le chat ronronne
        for (int k = 0; k < 28; k++) souffle(s, k * 0.045, 0.035, 0.35 * Math.sin(Math.PI * (k + 1) / 29), 0.12);
        garder("ronron", s);
        s = new double[FREQUENCE * 18 / 10];
        souffle(s, 0.15, 1.6, 0.09, 0.35);
        garder("fumigene", s);
        s = new double[FREQUENCE * 35 / 100];   // Kasane Teto : la fusée monte au lancer (le claquement est un fichier)
        ton(s, 900, 2600, 0, 0.32, 0.07, false); souffle(s, 0, 0.3, 0.025, 1);
        garder("fusee", s);
        s = new double[FREQUENCE * 19 / 10];   // le train fantôme : deux coups de klaxon, puis son passage
        for (double[] coup : new double[][] { { 0, 0.5 }, { 0.65, 1.1 } }) for (int f : new int[] { 311, 370, 466, 554 }) { ton(s, f, f * 0.985, coup[0], coup[1], 0.045, true); ton(s, f, f * 0.985, coup[0], coup[1], 0.05, false); }
        garder("klaxonTrain", s);
        s = new double[FREQUENCE * 22 / 10];
        souffle(s, 0, 2.1, 0.5, 0.12);
        for (int k = 0; k < 14; k++) for (double d : new double[] { 0, 0.055 }) { souffle(s, k * 0.14 + d, 0.05, 0.28, 0.5); ton(s, 92, 60, k * 0.14 + d, 0.07, 0.16, false); }
        garder("train", s);
        for (int f : new int[] { 440, 660 }) { s = new double[FREQUENCE / 10]; ton(s, f, f, 0, 0.08, 0.04, true); garder("ton" + f, s); }
    }
    /** Le feu d'artifice de Kasane Teto : le claquement, juste après l'explosion, puis plein de petits plus aigus qui s'éteignent. */
    private static void bouquet() {
        Bruitage b = BRUITAGES.get("artifice");
        if (b == null) return;
        double[] s = new double[FREQUENCE * 2];
        copier(s, b, 0.1, 1, 0.85, 1.6);
        for (int k = 0; k < 34; k++) {
            double t = 0.24 + 1.3 * Math.pow(Math.random(), 1.3);
            copier(s, b, t, Monde.hasard(1.5, 2.8), Monde.hasard(0.12, 0.42) * (1.75 - t) / 1.5, 0.12);
        }
        garder("artifice", s);
    }
    /** Recopie un bruitage dans un autre (son début est muet : les petits claquements le sautent). */
    private static void copier(double[] s, Bruitage b, double debut, double vitesse, double volume, double duree) {
        double pas = b.frequence / FREQUENCE * vitesse, depart = vitesse > 1 ? 0.045 * b.frequence : 0;
        for (int i = 0, n = (int) (duree * FREQUENCE), d = (int) (debut * FREQUENCE); i < n && d + i < s.length; i++) {
            int k = (int) (depart + i * pas) * b.canaux;
            if (k >= b.donnees.length) return;
            s[d + i] += volume * b.donnees[k] / 32768 * Math.min(1, 4 * (1 - (double) i / n));
        }
    }
    private static void ton(double[] s, double f1, double f2, double debut, double duree, double volume, boolean carre) {
        double phase = 0;
        for (int i = 0, n = (int) (duree * FREQUENCE), d = (int) (debut * FREQUENCE); i < n && d + i < s.length; i++) {
            double p = (double) i / n;
            phase += 2 * Math.PI * (f1 + (f2 - f1) * p) / FREQUENCE;
            s[d + i] += volume * (1 - p) * (carre ? Math.signum(Math.sin(phase)) : Math.sin(phase));
        }
    }
    private static void souffle(double[] s, double debut, double duree, double volume, double clarte) {
        double grave = 0;
        for (int i = 0, n = (int) (duree * FREQUENCE), d = (int) (debut * FREQUENCE); i < n && d + i < s.length; i++) {
            double b = Math.random() * 2 - 1;
            grave += 0.12 * (b - grave);
            s[d + i] += volume * (1 - (double) i / n) * (grave * 2 * (1 - clarte) + (b - grave) * clarte);
        }
    }
    private static void garder(String nom, double[] s) {
        short[] d = new short[s.length];
        for (int i = 0; i < d.length; i++) d[i] = (short) (Monde.borner(s[i], -1, 1) * 32767);
        BRUITAGES.put(nom, new Bruitage(d, 1, FREQUENCE));
    }

    private Son() { }
}
