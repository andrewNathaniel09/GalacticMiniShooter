package main;

import javax.swing.*;
import java.awt.*;

public class GameFrame extends JFrame {

    private CardLayout cardLayout;
    private JPanel mainPanel;

    private MenuPanel menuPanel;
    private GamePanel gamePanel;

    public GameFrame() {
        setTitle("Space Shooter");
        setSize(600, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        menuPanel = new MenuPanel(this);
        gamePanel = new GamePanel(this);

        mainPanel.add(menuPanel, "menu");
        mainPanel.add(gamePanel, "game");

        add(mainPanel);
    }

    public void showMenu() {
        cardLayout.show(mainPanel, "menu");
        gamePanel.stopGameLoop();  // pastikan thread mati
    }

    public void showGame() {
    cardLayout.show(mainPanel, "game");

    JPanel panel = (JPanel) mainPanel.getComponent(1);
    if (panel instanceof GamePanel) {
        ((GamePanel) panel).startNewGame();

        panel.setFocusable(true);
        panel.requestFocusInWindow();  // ← WAJIB agar keyboard bekerja!
    }
}

}
