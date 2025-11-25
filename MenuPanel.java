package main;

import javax.swing.*;
import java.awt.*;

public class MenuPanel extends JPanel {

    public MenuPanel(GameFrame mainFrame) {
        setLayout(new BorderLayout());

        JLabel title = new JLabel("Space Shooter", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 40));

        JButton startBtn = new JButton("Start Game");
        startBtn.setFont(new Font("Arial", Font.PLAIN, 28));
        startBtn.addActionListener(e -> mainFrame.showGame());

        add(title, BorderLayout.NORTH);
        add(startBtn, BorderLayout.CENTER);
    }
}
