package com.example.snake;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
// import java.awt.event.KeyAdapter;
// import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedList;
import java.util.Random;
import java.awt.FontMetrics;


import javax.swing.*;

public class GamePanel extends JPanel implements ActionListener {

    private static final int TILE_SIZE   = 20;
    private static final int COLS        = 30;
    private static final int ROWS        = 30;
    private static final int START_DELAY = 150;
    private static final int MIN_DELAY   = 60;

    private enum Direction {
        UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);
        final int dx, dy;
        Direction(int dx, int dy) { this.dx = dx; this.dy = dy; }
    }

    private final LinkedList<Point> snake = new LinkedList<>();
    private final Random random = new Random();
    private final Timer timer;

    private Point food;
    private Direction direction = Direction.RIGHT;
    private Direction pendingDirection = Direction.RIGHT;

    private boolean running;
    private boolean paused;
    private boolean gameOver;
    private int score;
    private int bestScore;

    public GamePanel() {
        setPreferredSize(new Dimension(COLS * TILE_SIZE, ROWS * TILE_SIZE));
        setBackground(new Color(20, 20, 20));
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);

        // Клик по панели возвращает фокус
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
            }
        });

        registerKeyBindings();

        timer = new Timer(START_DELAY, this);
        startGame();
    }

    /* --- Ввод через KeyBindings (надёжнее KeyListener) --- */

    private void registerKeyBindings() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke("UP"),    "up");
        im.put(KeyStroke.getKeyStroke("W"),     "up");
        im.put(KeyStroke.getKeyStroke("DOWN"),  "down");
        im.put(KeyStroke.getKeyStroke("S"),     "down");
        im.put(KeyStroke.getKeyStroke("LEFT"),  "left");
        im.put(KeyStroke.getKeyStroke("A"),     "left");
        im.put(KeyStroke.getKeyStroke("RIGHT"), "right");
        im.put(KeyStroke.getKeyStroke("D"),     "right");
        im.put(KeyStroke.getKeyStroke("SPACE"), "pause");
        im.put(KeyStroke.getKeyStroke("R"),     "restart");

        am.put("up",    new AbstractAction() { public void actionPerformed(ActionEvent e) { turnTo(Direction.UP); } });
        am.put("down",  new AbstractAction() { public void actionPerformed(ActionEvent e) { turnTo(Direction.DOWN); } });
        am.put("left",  new AbstractAction() { public void actionPerformed(ActionEvent e) { turnTo(Direction.LEFT); } });
        am.put("right", new AbstractAction() { public void actionPerformed(ActionEvent e) { turnTo(Direction.RIGHT); } });
        am.put("pause", new AbstractAction() { public void actionPerformed(ActionEvent e) { togglePauseOrRestart(); } });
        am.put("restart", new AbstractAction() { public void actionPerformed(ActionEvent e) { startGame(); } });
    }

    private void turnTo(Direction d) {
        if (!running || paused || gameOver) return;
        // запрет разворота на 180° относительно ТЕКУЩЕГО направления
        if (d.dx == -direction.dx && d.dy == -direction.dy) return;
        pendingDirection = d;
    }

    private void togglePauseOrRestart() {
        if (gameOver) { startGame(); return; }
        if (!running) return;
        paused = !paused;
        if (paused) timer.stop(); else timer.start();
        repaint();
    }

    /* --- Управление игрой --- */

    public void startGame() {
        snake.clear();
        int sx = COLS / 2, sy = ROWS / 2;
        snake.add(new Point(sx, sy));
        snake.add(new Point(sx - 1, sy));
        snake.add(new Point(sx - 2, sy));

        direction = Direction.RIGHT;
        pendingDirection = Direction.RIGHT;
        score = 0;
        gameOver = false;
        paused = false;
        running = true;                 // ← ИСПРАВЛЕНО (было false)

        spawnFood();

        timer.setDelay(START_DELAY);    // сброс скорости
        timer.start();                  // ← ДОБАВЛЕНО (таймер не запускался)

        repaint();
        requestFocusInWindow();
    }

    private void spawnFood() {
        while (true) {
            Point p = new Point(random.nextInt(COLS), random.nextInt(ROWS));
            if (!snake.contains(p)) { food = p; return; }
        }
    }

    private void endGame() {
        running = false;
        gameOver = true;
        timer.stop();
        repaint();
    }

    /* --- Игровой тик --- */

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!running || paused || gameOver) return;
        tick();
        repaint();
    }

    private void tick() {
        direction = pendingDirection;
        Point head = snake.getFirst();
        Point newHead = new Point(head.x + direction.dx, head.y + direction.dy);

        // Стены
        if (newHead.x < 0 || newHead.x >= COLS || newHead.y < 0 || newHead.y >= ROWS) {
            endGame();
            return;
        }

        boolean eating = newHead.equals(food);

        // Столкновение с собой (хвост "уходит", если не едим)
        LinkedList<Point> check = new LinkedList<>(snake);
        if (!eating) check.removeLast();
        if (check.contains(newHead)) {
            endGame();
            return;
        }

        snake.addFirst(newHead);

        if (eating) {
            score += 10;
            if (score > bestScore) bestScore = score;
            spawnFood();
            timer.setDelay(Math.max(MIN_DELAY, timer.getDelay() - 3));
        } else {
            snake.removeLast();
        }
    }

    /* --- Отрисовка --- */

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Сетка
        g2.setColor(new Color(30, 30, 30));
        for (int x = 0; x <= COLS; x++)
            g2.drawLine(x * TILE_SIZE, 0, x * TILE_SIZE, ROWS * TILE_SIZE);
        for (int y = 0; y <= ROWS; y++)
            g2.drawLine(0, y * TILE_SIZE, COLS * TILE_SIZE, y * TILE_SIZE);

        // Еда
        if (food != null) {
            g2.setColor(new Color(230, 60, 60));
            g2.fillOval(food.x * TILE_SIZE + 2,
                        food.y * TILE_SIZE + 2,          // ← ИСПРАВЛЕНО (было food.y + TILE_SIZE + 2)
                        TILE_SIZE - 4, TILE_SIZE - 4);
        }

        // Змейка
        int i = 0;
        int n = Math.max(1, snake.size() - 1);
        for (Point p : snake) {
            float t = (float) i / n;
            g2.setColor(Color.getHSBColor(0.33f, 0.8f, 1.0f - 0.4f * t));
            g2.fillRoundRect(p.x * TILE_SIZE + 1, p.y * TILE_SIZE + 1,
                             TILE_SIZE - 2, TILE_SIZE - 2, 6, 6);
            i++;
        }

        // Счёт
        g2.setColor(new Color(255, 255, 255, 250));
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2.drawString("Score: " + score, 10, 22);
        g2.drawString("Best: " + bestScore, 10, 44);

        // Оверлеи
        if (paused && !gameOver)
            drawOverlay(g2, "PAUSED", "SPACE — продолжить");
        if (gameOver)
            drawOverlay(g2, "GAME OVER", "Score: " + score + "  •  SPACE / R — заново");
    }

    private void drawOverlay(Graphics2D g2, String title, String subtitle) {
        g2.setColor(new Color(0, 0, 0, 170));
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 36));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, (getWidth() - fm.stringWidth(title)) / 2, getHeight() / 2 - 10);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 18));
        fm = g2.getFontMetrics();
        g2.drawString(subtitle, (getWidth() - fm.stringWidth(subtitle)) / 2, getHeight() / 2 + 30);
    }
}