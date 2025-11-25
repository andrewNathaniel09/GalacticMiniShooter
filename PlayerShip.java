package objects;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.event.KeyEvent;

public class PlayerShip extends GameObject {

    private int speed = 6;
    private boolean left, right;
    private int health = 3;
    private long lastShot = 0;
    private int shotCooldown = 300; // ms
    private boolean doubleShot = false;
    private long doubleShotExpires = 0;

    public PlayerShip(int x, int y) {
        this.x = x;
        this.y = y;
        this.width = 50;
        this.height = 20;
    }

    public void setLeft(boolean val) { left = val; }
    public void setRight(boolean val) { right = val; }

    @Override
    public void update() {
        if (left && x > 0) x -= speed;
        if (right && x < 600 - width) x += speed;

        // cek waktu habis untuk double-shot
        if (doubleShot && System.currentTimeMillis() > doubleShotExpires) {
            doubleShot = false;
        }
    }

    @Override
    public void draw(Graphics g) {
        g.setColor(Color.CYAN);
        g.fillRect(x, y, width, height);
    }

    // ===========================
    //   SHOOTING
    // ===========================
    public Bullet[] shoot() {
        long now = System.currentTimeMillis();
        if (now - lastShot < shotCooldown) return new Bullet[0];
        lastShot = now;

        if (!doubleShot) {
            return new Bullet[]{ new Bullet(x + width/2 - 2, y - 12) };
        } else {
            return new Bullet[]{
                new Bullet(x + 8, y - 12),
                new Bullet(x + width - 12, y - 12)
            };
        }
    }

    // ===========================
    //   INPUT HANDLING FIX 🚀
    // ===========================
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();

        if (code == KeyEvent.VK_LEFT) left = true;
        if (code == KeyEvent.VK_RIGHT) right = true;

        // tembak
        if (code == KeyEvent.VK_SPACE) {
            shoot();
        }
    }

    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();

        if (code == KeyEvent.VK_LEFT) left = false;
        if (code == KeyEvent.VK_RIGHT) right = false;
    }

    // ===========================
    //   HEALTH & POWERUP
    // ===========================
    public void hit() { health--; }
    public int getHealth() { return health; }

    public void addHealth(int v) { health += v; }

    public void enableDoubleShot(long durationMs) {
        doubleShot = true;
        doubleShotExpires = System.currentTimeMillis() + durationMs;
    }
}