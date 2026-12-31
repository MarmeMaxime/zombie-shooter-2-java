package jeu;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferStrategy;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.LockSupport;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.util.Arrays;
import jeu.base.Confort;
import jeu.base.Images;
import jeu.base.Langue;
import jeu.miseajour.MiseAJour;
import jeu.base.Monde;
import jeu.base.Photos;
import jeu.base.Playlist;
import jeu.base.Son;
import jeu.boxe.Parfait;
import jeu.camp.Tente;
import jeu.campagne.Bebe;
import jeu.campagne.Campagne;
import jeu.campagne.EcranScene;
import jeu.commandes.Manette;
import jeu.commandes.Reglable;
import jeu.ecrans.Ecran;
import jeu.ecrans.EcranJeu;
import jeu.ecrans.EcranTitre;
import jeu.ecrans.FondMenu;
import jeu.ecrans.Menu;
import jeu.ecrans.MenuPrincipal;
import jeu.ecrans.QuoiDeNeuf;
import jeu.ecrans.Ui;
import jeu.miseajour.PanneauMiseAJour;
import jeu.modes.Cauchemar;
import jeu.modes.Entrainement;
import jeu.partie.Conseils;
import jeu.partie.Partie;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.poker.Bourses;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;
import jeu.progression.Verrou;
import jeu.persos.Joueur;

/** La fenêtre de l'appli et la boucle de jeu : lire les commandes, avancer, dessiner, recommencer. */
public final class Fenetre {
    public final Ui ui = new Ui();
    public final FondMenu fond;
    public Perso perso;
    public boolean hardcore, pleinEcran;
    private final Vertige vertige = new Vertige();
    private final Manette manette = new Manette(new Manette.XInput(), new Manette.XInput());
    private Ecran ecran;
    private JFrame cadre;
    private Canvas toile;
    private volatile boolean ouverte = true, reduite;   // reduite : rangée dans la barre des tâches
    volatile int images;                          // nombre d'images affichées (pour les tests)
    // Les événements arrivent d'un autre fil d'exécution : ils attendent ici que la boucle les traite
    private final ConcurrentLinkedQueue<Runnable> evenements = new ConcurrentLinkedQueue<>();
    private final Set<Integer> enfoncees = new HashSet<>();

    Fenetre() {
        relire();
        fond = new FondMenu();
        ecran = new EcranTitre(this);
    }

    public Ecran ecran() { return ecran; }
    /** Les règles de la prochaine partie : normal, hardcore ou cafe. */
    public String regles() { return Vertige.sousCafe() ? "cafe" : hardcore ? "hardcore" : "normal"; }
    /** Reprend les réglages de la sauvegarde (au lancement, et après un import). */
    public void relire() {
        Campagne.migrer();
        Tente.migrer();
        Bourses.rendre();                                // on avait fermé le jeu assis à la table
        Langue.debloque = id -> Arrays.stream(Perso.values()).anyMatch(q -> q.id.equals(id) && Campagne.debloque(q));
        Langue.choisir(Sauvegarde.lire("langue", "fr"));
        String nom = Sauvegarde.lire("perso", "SOLDAT");
        perso = Perso.SOLDAT;
        for (Perso q : Perso.values()) if (q.name().equals(nom) && Campagne.debloque(q)) perso = q;
        hardcore = Boolean.parseBoolean(Sauvegarde.lire("hardcore", "false"));
        pleinEcran = Boolean.parseBoolean(Sauvegarde.lire("pleinEcran", "false"));
        Son.actif = Boolean.parseBoolean(Sauvegarde.lire("son", "true"));
        Son.volumeMusique = Sauvegarde.nombre("volume.musique", 80) / 100.0;
        Son.volumeEffets = Sauvegarde.nombre("volume.effets", 80) / 100.0;
        Playlist.eurobeat(Sauvegarde.lire("musique.hardcore", "").equals("eurobeat"));
        Playlist.lire(Sauvegarde.lire("musique.jukebox", ""));
        Son.choixChange();
        Manette.vibrations = Boolean.parseBoolean(Sauvegarde.lire("vibrations", "true"));
        Joueur.tirAuto = Boolean.parseBoolean(Sauvegarde.lire("tirAuto", "false"));
        Conseils.actifs = Boolean.parseBoolean(Sauvegarde.lire("conseils", "true"));
        Confort.reduit = Boolean.parseBoolean(Sauvegarde.lire("confort", "false"));
        MiseAJour.actives = Boolean.parseBoolean(Sauvegarde.lire("maj", "true"));
    }
    /** Ouvre la fenêtre « Enregistrer sous » ou « Ouvrir » de Windows ; la suite est appelée avec le fichier choisi. */
    public void choisirFichier(boolean ouvrir, String nom, java.util.function.Consumer<java.nio.file.Path> suite) {
        EventQueue.invokeLater(() -> {
            FileDialog d = new FileDialog(cadre, ouvrir ? "Importer une sauvegarde" : "Enregistrer la sauvegarde", ouvrir ? FileDialog.LOAD : FileDialog.SAVE);
            d.setFile(nom);
            d.setVisible(true);
            if (d.getFile() != null) { var fichier = java.nio.file.Path.of(d.getDirectory(), d.getFile()); evenements.add(() -> suite.accept(fichier)); }
        });
    }

    /* ---------- Navigation ---------- */
    public void montrer(Ecran e) {
        ecran = e;
        ui.changerEcran();
        if (e instanceof MenuPrincipal) { Son.ambiance("menu"); if (Cauchemar.ouvrir()) Progres.annoncer("🌙 Nouveau mode de jeu : CAUCHEMAR"); }
        if (!(e instanceof EcranJeu || e instanceof EcranScene) && e.dessous() == null) EcranJeu.oublier();
    }
    public void jouer(boolean vagues) { montrer(new EcranJeu(this, vagues)); }
    public void entrainer() { montrer(new EcranJeu(this, new Entrainement())); }
    public void choisir(Perso p) { perso = p; Sauvegarde.ecrire("perso", p.name()); }
    /** Normal ou hardcore : l'un comme l'autre retire la difficulté Bébé. */
    public void difficulte(boolean h) { Bebe.choisir(false); hardcore = h; Sauvegarde.ecrire("hardcore", h); }
    public void quitter() { Sauvegarde.sauver(); ouverte = false; }

    /* ---------- La fenêtre ---------- */
    private void ouvrir() {
        if (cadre != null) cadre.dispose();
        enfoncees.clear();
        cadre = new JFrame("Zombie Shooter 2");
        cadre.setIconImage(Images.une("icone"));
        cadre.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        toile = new Canvas();
        toile.setBackground(Color.BLACK);
        toile.setIgnoreRepaint(true);
        toile.setFocusTraversalKeysEnabled(false);
        cadre.add(toile);
        Rectangle bureau = cadre.getGraphicsConfiguration().getBounds();
        if (pleinEcran) { cadre.setUndecorated(true); cadre.setBounds(bureau); }
        else {
            toile.setPreferredSize(new Dimension(bureau.width * 3 / 4, bureau.width * 3 / 4 * 9 / 16));
            cadre.setMinimumSize(new Dimension(640, 400));
            cadre.pack();
            cadre.setLocationRelativeTo(null);
        }
        reduite = false;
        cadre.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { quitter(); }
            @Override public void windowIconified(WindowEvent e) { reduite = true; }
            @Override public void windowDeiconified(WindowEvent e) { reduite = false; }
        });
        toile.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { evenements.add(() -> { enfoncees.clear(); ecran.perdreFocus(); }); }
        });
        toile.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { int c = code(e); if (!e.isAltDown()) evenements.add(() -> touche(c, true)); }
            @Override public void keyReleased(KeyEvent e) { int c = code(e); evenements.add(() -> touche(c, false)); }
            @Override public void keyTyped(KeyEvent e) { char c = e.getKeyChar(); if (c >= ' ' || c == '\b') evenements.add(() -> ecran.caractere(c)); }
        });
        MouseAdapter souris = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { evenements.add(() -> ui.souris(e.getX(), e.getY())); }
            @Override public void mouseDragged(MouseEvent e) { evenements.add(() -> ui.glisser(e.getX(), e.getY())); }
            @Override public void mouseWheelMoved(MouseWheelEvent e) { double n = e.getPreciseWheelRotation(); evenements.add(() -> ecran.molette(n)); }
            @Override public void mouseReleased(MouseEvent e) { int b = -e.getButton(); evenements.add(() -> { ecran.souris(b, false); ui.lacher(); }); }
            @Override public void mousePressed(MouseEvent e) {
                int b = -e.getButton();
                evenements.add(() -> { Manette.sert = false; ui.souris(e.getX(), e.getY()); if (ecran.souris(b, true) || b != Reglable.CLIC_GAUCHE) return; if (ecran instanceof EcranTitre t) t.touche(0, true); else if (!ui.clic(e.getX(), e.getY())) ui.dehors(ecran); });
            }
        };
        toile.addMouseListener(souris);
        toile.addMouseMotionListener(souris);
        toile.addMouseWheelListener(souris);
        cadre.setVisible(true);
        toile.createBufferStrategy(2);
        toile.requestFocus();
    }

    public void basculerPleinEcran() {
        pleinEcran = !pleinEcran;
        Sauvegarde.ecrire("pleinEcran", pleinEcran);
        surLeFilGraphique(this::ouvrir);
    }
    /* À deux, la souris ne sert qu'à cliquer : on la garde au milieu de la fenêtre, sinon un clic à côté mettrait la partie en pause.
     * Elle est rendue dès qu'on n'y joue plus : pause, fin, ou autre fenêtre devant. */
    private static final Cursor INVISIBLE = GraphicsEnvironment.isHeadless() ? null : Toolkit.getDefaultToolkit().createCustomCursor(new java.awt.image.BufferedImage(32, 32, java.awt.image.BufferedImage.TYPE_INT_ARGB), new Point(), "");
    private Robot main;
    private void tenirSouris() {
        boolean tenue = ecran instanceof EcranJeu j && j.tientLaSouris() && cadre.isActive() && toile.isShowing();
        Cursor voulu = tenue ? INVISIBLE : Cursor.getDefaultCursor();
        if (toile.getCursor() != voulu) toile.setCursor(voulu);
        PointerInfo ou = tenue ? MouseInfo.getPointerInfo() : null;
        if (ou == null) return;
        try {
            Point retour = ramener(new Rectangle(toile.getLocationOnScreen(), toile.getSize()), ou.getLocation());
            if (retour == null) return;
            if (main == null) main = new Robot();
            main.mouseMove(retour.x, retour.y);
        } catch (AWTException | IllegalComponentStateException | SecurityException e) { /* tant pis : un clic à côté mettra en pause */ }
    }
    /** Où remettre la souris (null : elle est encore bien au milieu). */
    static Point ramener(Rectangle zone, Point souris) {
        boolean loin = Math.abs(souris.x - zone.getCenterX()) > zone.width / 8.0 || Math.abs(souris.y - zone.getCenterY()) > zone.height / 8.0;
        return loin ? new Point((int) zone.getCenterX(), (int) zone.getCenterY()) : null;
    }
    private static void surLeFilGraphique(Runnable r) {
        try { SwingUtilities.invokeAndWait(r); }
        catch (InterruptedException | java.lang.reflect.InvocationTargetException e) { throw new IllegalStateException(e); }
    }

    /** é, è, à et ç n'ont pas de numéro à eux : on prend leur numéro étendu. */
    private static int code(KeyEvent e) { return e.getKeyCode() == KeyEvent.VK_UNDEFINED ? e.getExtendedKeyCode() : e.getKeyCode(); }
    private void touche(int code, boolean appui) {
        if (appui && !enfoncees.add(code)) { if (ecran instanceof EcranJeu j) j.repeter(code); return; }   // répétition automatique du clavier
        if (!appui) enfoncees.remove(code);
        if (appui) Manette.sert = false;
        if (appui && Parfait.code(code)) return;
        if (appui && code == KeyEvent.VK_F11) { basculerPleinEcran(); return; }
        if (ecran.touche(code, appui) || !appui) return;
        switch (code) {
            case KeyEvent.VK_ESCAPE -> ecran.retour();
            case KeyEvent.VK_UP -> ui.deplacer(0, -1);
            case KeyEvent.VK_DOWN -> ui.deplacer(0, 1);
            case KeyEvent.VK_LEFT -> ui.deplacer(-1, 0);
            case KeyEvent.VK_RIGHT -> ui.deplacer(1, 0);
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> ui.valider();
            default -> { }
        }
    }

    /* ---------- La boucle ---------- */
    private static final long SECONDE = 1_000_000_000L, CALME = SECONDE / 60, REDUITE = SECONDE / 20;   // le temps entre deux tours
    void lancer() {
        surLeFilGraphique(this::ouvrir);
        Son.ambiance("menu");
        int hz = cadre.getGraphicsConfiguration().getDevice().getDisplayMode().getRefreshRate();
        long rapide = SECONDE / (hz < 30 ? 60 : Math.min(hz, 240)), prochaine = System.nanoTime(), dernier = prochaine;
        int rates = 0;
        while (ouverte) {
            try {
                for (Runnable r; (r = evenements.poll()) != null; ) r.run();
                manette.maj(this, cadre.isActive());
                tenirSouris();
                long maintenant = System.nanoTime();
                double dt = Math.min(Partie.DT_MAX, (maintenant - dernier) / 1e9);
                dernier = maintenant;
                if (!reduite) image(dt);                       // (rangée, elle ne fait plus que lire les événements)
                rates = 0;
                if (images >= 120) { QuoiDeNeuf.noter(); MiseAJour.demarrer(); }
            } catch (RuntimeException | StackOverflowError e) {   // plutôt que de figer la fenêtre : on le note, et on revient au menu
                Sauvegarde.noter(e);
                if (++rates > 5) break;
                Son.pause(false);
                Progres.annoncer("Oups, une erreur : retour au menu. Le détail est dans erreurs.txt.");
                montrer(new MenuPrincipal(this));
            }
            boolean calme = reduite || ecran.calme();
            long pas = reduite ? REDUITE : calme ? Math.max(CALME, rapide) : rapide;
            prochaine = Math.max(prochaine + pas, System.nanoTime() - pas);
            attendre(prochaine, !calme);
        }
        Ecran partie = ecran;
        while (partie.dessous() != null) partie = partie.dessous();   // (les options ouvertes en pleine partie)
        if (partie instanceof EcranJeu j) j.fermer();
        System.exit(0);
    }

    /** precis : la fin de l'attente se fait à vide. Ça coûte, mais Windows réveille trop irrégulièrement pour les images d'une partie. */
    private static void attendre(long fin, boolean precis) {
        for (long reste; (reste = fin - System.nanoTime()) > 0; ) {
            if (!precis) LockSupport.parkNanos(reste);
            else if (reste > 2_000_000) LockSupport.parkNanos(reste - 1_500_000);
            else Thread.onSpinWait();
        }
    }

    private void image(double dt) {
        BufferStrategy s = toile.getBufferStrategy();
        int l = toile.getWidth(), h = toile.getHeight();
        if (s == null || l < 10 || h < 10) return;
        Graphics2D g = (Graphics2D) s.getDrawGraphics();
        try { peindre(g, l, h, dt); } finally { g.dispose(); }
        s.show();
        images++;
        Toolkit.getDefaultToolkit().sync();
    }

    /** Une photo de l'écran tel qu'il est, sans rien de l'interface. Elle s'écrit pendant que le jeu continue de répondre. */
    public void photographier() {
        int l = toile == null ? 1280 : toile.getWidth(), h = toile == null ? 720 : toile.getHeight();
        var image = new java.awt.image.BufferedImage(Math.max(10, l), Math.max(10, h), java.awt.image.BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        nue = true;
        try { peindre(g, image.getWidth(), image.getHeight(), 0); } finally { nue = false; g.dispose(); }
        garder(() -> Photos.ecrire(image), "Photo enregistrée : ", "Photo impossible");
    }
    /** Écrit dans le dossier des images sans arrêter le jeu, puis dit comment ça s'est passé. */
    public void garder(java.util.concurrent.Callable<?> ecriture, String fait, String rate) {
        Thread.ofVirtual().start(() -> {
            String mot;
            try { ecriture.call(); mot = fait + Photos.LIEU; }
            catch (Exception | OutOfMemoryError e) { System.err.println("Photo : " + e.getMessage()); mot = rate; }
            String dit = mot;
            evenements.add(() -> Progres.annoncerVite(dit));
        });
    }
    private boolean nue;                          // sans l'interface

    /** Dessine l'écran en cours dans une surface de cette taille (la fenêtre, ou une image pour les tests). */
    public void peindre(Graphics2D g, int l, int h, double dt) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        // Le monde fait 400 de haut et au moins 600 de large : sur un écran trop étroit, des bandes noires
        int terrain = nue ? l : l - (int) Math.round(ecran.reserve() * Ui.echelle(l, h));
        double echelle = Math.min(h / Monde.HAUTEUR, terrain / 600.0);
        Monde.regler(terrain / echelle);
        double bande = (h - Monde.HAUTEUR * echelle) / 2;
        var origine = g.getTransform();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, l, h);
        g.clip(new Rectangle(0, (int) bande, terrain, (int) Math.ceil(h - 2 * bande)));
        double tx = 0, ty = 0;
        if (ecran instanceof EcranJeu j) { tx = j.tremblementX(); ty = j.tremblementY(); }
        g.translate(tx * echelle, bande + ty * echelle);
        Partie p = ecran instanceof EcranJeu j ? j.partie() : null;
        int disco = p != null ? Vertige.disco(p) : ecran instanceof Menu && Vertige.sousCafe() ? 1 : 0, ivresse = p != null ? Vertige.ivresse(p) : 0;
        if (disco + ivresse == 0) { g.scale(echelle, echelle); ecran.dessinerFond(g, dt); }
        else {   // on dessine à part (540 pixels de haut suffisent : tout ondule), puis on fait tanguer l'image
            double k = Math.min(1, 540 / (Monde.HAUTEUR * echelle)), e = echelle * k;
            var toile = vertige.toile((int) Math.ceil(l * k), (int) Math.ceil(Monde.HAUTEUR * e));
            Graphics2D t = toile.createGraphics();
            t.setRenderingHints(g.getRenderingHints());
            t.scale(e, e);
            ecran.dessinerFond(t, dt);
            t.dispose();
            g.scale(1 / k, 1 / k);
            if (k < 1) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(vertige.appliquer(e, disco, ivresse), 0, 0, null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        }
        g.setTransform(origine);
        g.setClip(null);
        g.setComposite(AlphaComposite.SrcOver);
        if (nue) return;
        ui.commencer(g, l, h);
        ecran.dessiner(ui);
        PanneauMiseAJour.dessiner(ui, ecran instanceof MenuPrincipal || ecran instanceof EcranTitre);
        ui.annonce(dt, ecran instanceof EcranJeu j ? j.sousLaBarre() : 0);
        g.setTransform(origine);
    }

    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale", "1");   // un pixel du jeu = un vrai pixel de l'écran, même si Windows agrandit
        if (Verrou.dejaOuvert()) System.exit(0);
        Sauvegarde.charger();
        Sauvegarde.point("Lancement du jeu");
        Son.demarrer();
        new Fenetre().lancer();
    }
}
