package com.dota2coach.recorder;

import java.awt.AWTException;
import java.awt.BasicStroke;
import java.awt.CheckboxMenuItem;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.RenderingHints;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ícone perto do relógio do Windows: mostra a situação e tem o menu do app. Não mostra nada durante a partida
 * além do próprio ícone (o ponto fica vermelho enquanto grava).
 */
public final class TrayUi {

    private static final Logger log = LoggerFactory.getLogger(TrayUi.class);
    private static final Color GOLD = new Color(0xC8, 0x9B, 0x3C);
    private static final Color RED = new Color(0xD3, 0x3B, 0x2C);
    private static final Color GREEN = new Color(0x5A, 0xAA, 0x5F);
    private static final Color GRAY = new Color(0x80, 0x84, 0x8C);

    private final AppController app;
    private final ScheduledExecutorService background;
    private final Runnable exit;
    private final TrayIcon icon;
    private final MenuItem statusItem = new MenuItem("Iniciando…");
    private final MenuItem dotaItem = new MenuItem("");
    private final MenuItem accountItem = new MenuItem("Conectar conta…");
    private final MenuItem sendItem = new MenuItem("Enviar gravações agora");
    private final CheckboxMenuItem startItem = new CheckboxMenuItem("Abrir com o Windows");
    private JDialog pairingDialog;

    private TrayUi(AppController app, ScheduledExecutorService background, Runnable exit) {
        this.app = app;
        this.background = background;
        this.exit = exit;
        this.icon = new TrayIcon(image(GRAY), "Dota 2 Coach - Gravador");
        icon.setImageAutoSize(true);
    }

    /** Põe o ícone na bandeja. */
    public static TrayUi show(AppController app, ScheduledExecutorService background, Runnable exit)
            throws AWTException {
        TrayUi ui = new TrayUi(app, background, exit);
        ui.build();
        return ui;
    }

    private void build() throws AWTException {
        PopupMenu menu = new PopupMenu();
        statusItem.setEnabled(false);
        dotaItem.setEnabled(false);
        menu.add(statusItem);
        menu.add(dotaItem);
        menu.addSeparator();
        accountItem.addActionListener(e -> onAccount());
        menu.add(accountItem);
        MenuItem site = new MenuItem("Abrir o Dota 2 Coach");
        site.addActionListener(e -> openSite());
        menu.add(site);
        sendItem.addActionListener(e -> background.execute(app::tick));
        menu.add(sendItem);
        MenuItem folder = new MenuItem("Procurar o Dota de novo");
        folder.addActionListener(e -> background.execute(app::installDotaConfig));
        menu.add(folder);
        if (Autostart.supported()) {
            startItem.setState(app.settings().startWithWindows());
            startItem.addItemListener(e -> background.execute(() -> {
                try {
                    app.setStartWithWindows(startItem.getState());
                } catch (IOException ex) {
                    log.warn("Não foi possível salvar: {}", ex.getMessage());
                }
            }));
            menu.add(startItem);
        }
        menu.addSeparator();
        MenuItem quit = new MenuItem("Sair");
        quit.addActionListener(e -> new Thread(exit, "sair").start());
        menu.add(quit);
        icon.setPopupMenu(menu);
        icon.addActionListener(e -> openSite());
        SystemTray.getSystemTray().add(icon);
        app.onChange(status -> SwingUtilities.invokeLater(() -> update(status)));
        update(app.status());
    }

    /** Mostra um aviso do Windows (balão) uma vez. */
    public void notify(String title, String message) {
        icon.displayMessage(title, message, TrayIcon.MessageType.INFO);
    }

    public void remove() {
        SystemTray.getSystemTray().remove(icon);
    }

    private void update(AppController.Status s) {
        String line;
        Color dot;
        if (!s.paired()) {
            line = "Conta não conectada";
            dot = GRAY;
        } else if (s.recordingMatchId() != null) {
            line = "Gravando a partida " + s.recordingMatchId();
            dot = RED;
        } else if (s.dotaConnected()) {
            line = "Dota conectado, esperando partida";
            dot = GREEN;
        } else {
            line = "Pronto. Abra o Dota para gravar";
            dot = GREEN;
        }
        if (s.pending() > 0) {
            line += s.serverReachable() ? " (" + s.pending() + " para enviar)" : " (sem internet, " + s.pending()
                    + " para enviar)";
        }
        statusItem.setLabel(line);
        dotaItem.setLabel(s.dotaFolder() == null ? "Dota 2 não encontrado" : "Dota 2 encontrado");
        accountItem.setLabel(s.paired() ? "Conta " + s.accountId() + " (desconectar)" : "Conectar conta…");
        sendItem.setEnabled(s.paired() && s.pending() > 0);
        icon.setToolTip("Dota 2 Coach - " + line);
        icon.setImage(image(dot));
    }

    private void onAccount() {
        if (app.settings().paired()) {
            background.execute(() -> {
                try {
                    app.disconnect();
                    notify("Conta desconectada", "Este computador não grava mais as suas partidas.");
                    showPairing();
                } catch (IOException e) {
                    log.warn("Não foi possível desconectar: {}", e.getMessage());
                }
            });
        } else {
            showPairing();
        }
    }

    /** Janela com o código para digitar no site; fecha sozinha quando a conta conecta. */
    public void showPairing() {
        SwingUtilities.invokeLater(() -> {
            if (pairingDialog != null && pairingDialog.isShowing()) {
                pairingDialog.toFront();
                return;
            }
            JDialog dialog = new JDialog((java.awt.Frame) null, "Dota 2 Coach - Conectar conta", false);
            JLabel intro = new JLabel("Pedindo um código ao servidor…", SwingConstants.CENTER);
            JLabel code = new JLabel(" ", SwingConstants.CENTER);
            code.setFont(code.getFont().deriveFont(Font.BOLD, 40f));
            JLabel hint = new JLabel("<html><div style='text-align:center;width:300px'>No site, entre com a Steam, "
                    + "abra a página Gravação e digite o código. Esta janela fecha sozinha.</div></html>",
                    SwingConstants.CENTER);
            JButton open = new JButton("Abrir o site");
            open.addActionListener(e -> openSite());
            JButton cancel = new JButton("Cancelar");
            JPanel buttons = new JPanel();
            buttons.add(open);
            buttons.add(cancel);
            JPanel panel = new JPanel();
            panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
            panel.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
            for (JLabel l : new JLabel[] {intro, code, hint}) {
                l.setAlignmentX(0.5f);
                panel.add(l);
                panel.add(Box.createVerticalStrut(10));
            }
            buttons.setAlignmentX(0.5f);
            panel.add(buttons);
            dialog.setContentPane(panel);
            dialog.pack();
            dialog.setLocationRelativeTo(null);
            dialog.setAlwaysOnTop(true);
            dialog.setVisible(true);
            pairingDialog = dialog;
            ScheduledFuture<?>[] polling = new ScheduledFuture<?>[1];
            cancel.addActionListener(e -> {
                if (polling[0] != null) {
                    polling[0].cancel(false);
                }
                dialog.dispose();
            });
            background.execute(() -> startPairing(dialog, intro, code, polling));
        });
    }

    private void startPairing(JDialog dialog, JLabel intro, JLabel code, ScheduledFuture<?>[] polling) {
        try {
            ServerClient.PairingStarted started = app.startPairing();
            String shown = started.code().substring(0, 3) + "-" + started.code().substring(3);
            SwingUtilities.invokeLater(() -> {
                intro.setText("Digite este código no site:");
                code.setText(shown);
                dialog.pack();
            });
            polling[0] = background.scheduleWithFixedDelay(() -> poll(dialog, intro, started.pairingId(), polling),
                    3, 3, TimeUnit.SECONDS);
        } catch (IOException e) {
            SwingUtilities.invokeLater(() -> intro.setText("Sem contato com o servidor. Tente de novo em instantes."));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void poll(JDialog dialog, JLabel intro, String pairingId, ScheduledFuture<?>[] polling) {
        if (!dialog.isDisplayable()) {
            polling[0].cancel(false);
            return;
        }
        try {
            ServerClient.PairingResult result = app.pollPairing(pairingId);
            switch (result.status()) {
                case "PAIRED" -> {
                    polling[0].cancel(false);
                    SwingUtilities.invokeLater(dialog::dispose);
                    notify("Conta conectada", "Pronto! Suas partidas serão gravadas e enviadas depois de cada jogo.");
                    background.execute(app::tick);
                }
                case "EXPIRED" -> {
                    polling[0].cancel(false);
                    SwingUtilities.invokeLater(() -> intro.setText("O código expirou. Feche e peça outro."));
                }
                default -> { }
            }
        } catch (IOException e) {
            log.info("Sem contato com o servidor durante o pareamento: {}", e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void openSite() {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(app.settings().siteUrl() + "/gravacao"));
            }
        } catch (IOException | UnsupportedOperationException e) {
            log.warn("Não foi possível abrir o navegador: {}", e.getMessage());
        }
    }

    /** Ícone desenhado aqui (sem arte do jogo): anel dourado com um ponto da cor da situação. */
    static Image image(Color dot) {
        int size = 32;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(3.5f));
        g.drawOval(3, 3, size - 7, size - 7);
        g.setColor(dot);
        g.fillOval(10, 10, size - 20, size - 20);
        g.dispose();
        return img;
    }
}
