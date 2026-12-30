package tsn.jdbc.h2;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.Random;
import java.util.function.IntConsumer;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Игровое поле. Щелчок по звезде – плюс очко, мимо – минус очко (но не меньше нуля).
 */
public class GamePanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int GAME_SECONDS = 20;

    private final Random random = new Random();
    private final int[][] sky = new int[120][2];     // мелкие звёзды фона
    private final transient IntConsumer onFinish;    // кому сообщить очки в конце игры
    private final Timer secondTimer = new Timer(1000, e -> tick());
    private final Timer jumpTimer = new Timer(1000, e -> moveStar());

    private Level level = Level.EASY;
    private boolean running;
    private int points;
    private int secondsLeft;
    private int starX;
    private int starY;

    public GamePanel(IntConsumer onFinish) {
        this.onFinish = onFinish;
        setPreferredSize(new Dimension(520, 420));
        setBackground(new Color(12, 16, 48));
        for (int[] s : sky) {
            s[0] = random.nextInt(1000);
            s[1] = random.nextInt(1000);
        }
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                shot(e.getX(), e.getY());
            }
        });
    }

    public boolean isRunning() {
        return running;
    }

    /** Начинает новую игру. */
    public void start(Level newLevel) {
        level = newLevel;
        points = 0;
        secondsLeft = GAME_SECONDS;
        running = true;
        jumpTimer.setInitialDelay(level.jumpMillis());
        jumpTimer.setDelay(level.jumpMillis());
        secondTimer.restart();
        moveStar();
    }

    /** Останавливает таймеры, например при закрытии окна. */
    public void stop() {
        running = false;
        secondTimer.stop();
        jumpTimer.stop();
    }

    private void tick() {
        secondsLeft--;
        repaint();
        if (secondsLeft <= 0) {
            stop();
            onFinish.accept(points);
        }
    }

    private void moveStar() {
        int half = level.starSize() / 2;
        starX = half + random.nextInt(Math.max(1, getWidth() - 2 * half));
        starY = half + 30 + random.nextInt(Math.max(1, getHeight() - 2 * half - 30));
        jumpTimer.restart();
        repaint();
    }

    private void shot(int x, int y) {
        if (!running) {
            return;
        }
        if (Math.hypot(x - starX, y - starY) <= level.starSize() / 2.0) {
            points++;
            moveStar();
        } else {
            points = Math.max(0, points - 1);
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(150, 160, 210));
        for (int[] s : sky) {
            g2.fillRect(s[0] * getWidth() / 1000, s[1] * getHeight() / 1000, 2, 2);
        }
        g2.setFont(getFont().deriveFont(Font.BOLD, 16f));
        g2.setColor(Color.WHITE);
        if (running) {
            g2.drawString("Очки: " + points + "     Осталось: " + secondsLeft + " с", 12, 22);
            g2.setColor(new Color(255, 214, 64));
            g2.fill(star(starX, starY, level.starSize() / 2.0));
        } else {
            g2.drawString("Введите имя и нажмите «Играть»", 12, 22);
        }
        g2.dispose();
    }

    /** Строит пятиконечную звезду: 10 вершин, внешние и внутренние по очереди. */
    private static Path2D star(double cx, double cy, double r) {
        Path2D path = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double radius = (i % 2 == 0) ? r : r * 0.45;
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            double x = cx + radius * Math.cos(angle);
            double y = cy + radius * Math.sin(angle);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        return path;
    }
}
