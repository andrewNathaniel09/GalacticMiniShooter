package main;

import objects.*;
import enemies.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

public class GamePanel extends JPanel implements Runnable, KeyListener {

    private Thread gameThread;
    private volatile boolean running = false;
    private volatile boolean paused = false;

    private PlayerShip player;
    private List<Bullet> bullets = Collections.synchronizedList(new ArrayList<>());
    private List<Enemy> enemies = Collections.synchronizedList(new ArrayList<>());
    private List<EnemyBullet> enemyBullets = Collections.synchronizedList(new ArrayList<>());
    private List<Explosion> explosions = Collections.synchronizedList(new ArrayList<>());
    private List<PowerUp> powerUps = Collections.synchronizedList(new ArrayList<>());

    private int score = 0;
    private int level = 1;
    private boolean bossPresent = false;
    private Random rand = new Random();

    private long lastSpawn = 0;
    private long lastPowerUpDrop = 0;

    private GameFrame parent;

    public GamePanel(GameFrame parent) {
        this.parent = parent;

        setPreferredSize(new Dimension(600, 700));
        setBackground(Color.BLACK);

        setFocusable(true);
        requestFocusInWindow();

        addKeyListener(this);
    }

    /* ------------------------------
                GAME CONTROL
    ------------------------------- */

    public void startNewGame() {
        stopGameLoop();

        bullets.clear();
        enemies.clear();
        enemyBullets.clear();
        explosions.clear();
        powerUps.clear();

        score = 0;
        level = 1;
        bossPresent = false;

        player = new PlayerShip(275, 620);

        running = true;
        gameThread = new Thread(this);
        gameThread.start();

        requestFocusInWindow(); // ensure keyboard focus
    }

    public void stopGameLoop() {
        running = false;
        paused = false;

        if (gameThread != null && gameThread.isAlive()) {
            try { gameThread.join(); } catch (Exception ignored) {}
        }
    }

    /* ------------------------------
                GAME LOOP
    ------------------------------- */

    @Override
    public void run() {
        lastSpawn = System.currentTimeMillis();
        long spawnInterval;

        while (running) {

            if (!paused) {
                updateGame();
                repaint();
            }

            spawnInterval = Math.max(400, 1000 - level * 80);

            if (!bossPresent && System.currentTimeMillis() - lastSpawn > spawnInterval) {
                spawnEnemy();
                lastSpawn = System.currentTimeMillis();
            }

            if (!bossPresent && level % 3 == 0 && score >= (level - 1) * 100) {
                enemies.add(new BossEnemy(200, 30, level));
                bossPresent = true;
            }

            if (System.currentTimeMillis() - lastPowerUpDrop > 8000 && rand.nextInt(100) < 20) {
                spawnPowerUp(rand.nextInt(540), -20);
                lastPowerUpDrop = System.currentTimeMillis();
            }

            try { Thread.sleep(16); } catch (Exception ignored) {}
        }
    }

    /* ------------------------------
                SPAWN FUNCTIONS
    ------------------------------- */

    private void spawnEnemy() {
        int type = rand.nextInt(100);
        int x = rand.nextInt(560);

        if (type < 55) enemies.add(new SlowEnemy(x, -20, level));
        else enemies.add(new FastEnemy(x, -20, level));
    }

    private void spawnPowerUp(int x, int y) {
        PowerUp.Type t = rand.nextBoolean() ? PowerUp.Type.HEALTH : PowerUp.Type.DOUBLE_SHOT;
        powerUps.add(new PowerUp(x, y, t));
    }

    /* ------------------------------
                UPDATE LOGIC
    ------------------------------- */

    public void updateGame() {

        player.update();
        bullets.forEach(Bullet::update);
        enemies.forEach(Enemy::update);
        enemyBullets.forEach(EnemyBullet::update);
        explosions.forEach(Explosion::update);
        powerUps.forEach(PowerUp::update);

        // boss shooting
        for (Enemy e : new ArrayList<>(enemies)) {
            if (e instanceof BossEnemy boss && boss.canShoot()) {

                int step = boss.getWidth() / 5;

                for (int i = 1; i <= 3; i++) {
                    enemyBullets.add(new EnemyBullet(
                            boss.getX() + i * step,
                            boss.getY() + boss.getHeight()
                    ));
                }
            }
        }

        /* ----------------------- COLLISIONS ---------------------- */

        // bullets -> enemies
        for (Enemy e : new ArrayList<>(enemies)) {
            for (Bullet b : new ArrayList<>(bullets)) {

                if (!e.isDestroyed() && !b.isDestroyed() && checkCollision(e, b)) {

                    b.destroy();
                    explosions.add(new Explosion(b.getX(), b.getY()));

                    if (e instanceof BossEnemy boss) {
                        boss.hit();
                        if (boss.isDestroyed()) {
                            bossPresent = false;
                            score += 200;
                            if (rand.nextInt(100) < 60) spawnPowerUp(e.getX(), e.getY());
                        }
                    } else {
                        e.destroy();
                        score += 10;
                        if (rand.nextInt(100) < 25) spawnPowerUp(e.getX(), e.getY());
                    }

                    if (score / 100 + 1 > level) level = score / 100 + 1;
                }
            }
        }

        // enemy bullet → player
        for (EnemyBullet eb : new ArrayList<>(enemyBullets)) {
            if (!eb.isDestroyed() && checkCollision(player, eb)) {
                eb.destroy();
                player.hit();

                explosions.add(new Explosion(
                        player.getX() + player.getWidth() / 2,
                        player.getY() + player.getHeight() / 2
                ));

                if (player.getHealth() <= 0) gameOver();
            }
        }

        // enemy → player
        for (Enemy e : new ArrayList<>(enemies)) {
            if (!e.isDestroyed() && checkCollision(player, e)) {
                player.hit();
                e.destroy();
                explosions.add(new Explosion(e.getX(), e.getY()));
                if (player.getHealth() <= 0) gameOver();
            }
        }

        // power up collected
        for (PowerUp p : new ArrayList<>(powerUps)) {
            if (!p.isCollected() && checkCollision(player, p)) {
                p.collect();
                if (p.getType() == PowerUp.Type.HEALTH) player.addHealth(1);
                else player.enableDoubleShot(8000);
            }
        }

        bullets.removeIf(Bullet::isDestroyed);
        enemies.removeIf(Enemy::isDestroyed);
        enemyBullets.removeIf(EnemyBullet::isDestroyed);
        explosions.removeIf(Explosion::isDone);
        powerUps.removeIf(PowerUp::isCollected);
    }

    /* ------------------------------
                DRAWING
    ------------------------------- */

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());

        player.draw(g);
        bullets.forEach(b -> b.draw(g));
        enemies.forEach(e -> e.draw(g));
        enemyBullets.forEach(eb -> eb.draw(g));
        explosions.forEach(ex -> ex.draw(g));
        powerUps.forEach(p -> p.draw(g));

        g.setColor(Color.WHITE);
        g.drawString("Score: " + score, 10, 20);
        g.drawString("Level: " + level, 10, 40);
        g.drawString("HP: " + player.getHealth(), 10, 60);

        if (paused) {
            g.setColor(new Color(255, 255, 255, 120));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Color.BLACK);
            g.drawString("PAUSED", getWidth() / 2 - 20, getHeight() / 2);
        }
    }

    /* ------------------------------
                INPUT
    ------------------------------- */

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();

        if (code == KeyEvent.VK_LEFT) player.setLeft(true);
        if (code == KeyEvent.VK_RIGHT) player.setRight(true);

        if (code == KeyEvent.VK_SPACE) {
            Bullet[] shots = player.shoot();
            Collections.addAll(bullets, shots);
        }

        if (code == KeyEvent.VK_P) paused = !paused;
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();

        if (code == KeyEvent.VK_LEFT) player.setLeft(false);
        if (code == KeyEvent.VK_RIGHT) player.setRight(false);
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    /* ------------------------------
                COLLISION
    ------------------------------- */

    private boolean checkCollision(GameObject a, GameObject b) {
        return a.getX() < b.getX() + b.getWidth() &&
               a.getX() + a.getWidth() > b.getX() &&
               a.getY() < b.getY() + b.getHeight() &&
               a.getY() + a.getHeight() > b.getY();
    }

    /* ------------------------------
                GAME OVER
    ------------------------------- */

    private void gameOver() {
        running = false;

        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this,
                    "GAME OVER!\nScore: " + score + "\nLevel: " + level);

            parent.showMenu();
        });
    }
}
