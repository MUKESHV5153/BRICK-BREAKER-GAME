import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.Random;

public class UltraBrickBreaker extends JPanel implements ActionListener, KeyListener {

    enum GameState { MENU, PLAYING, PAUSED, GAME_OVER }
    private GameState state = GameState.MENU;

    private Timer timer;
    private int delay = 8;

    private int score = 0;
    private int lives = 3;
    private int level = 1;

    private int paddleX = 300;
    private int paddleWidth = 100;

    private double ballX = 350;
    private double ballY = 400;
    private double ballDX = -2;
    private double ballDY = -3;

    private long startTime;
    private long elapsedTime;

    private BrickMap map;
    private Random random = new Random();

    private boolean expandPaddle = false;
    private boolean slowBall = false;
    private long powerUpEndTime = 0;

    public UltraBrickBreaker() {
        setFocusable(true);
        addKeyListener(this);
        timer = new Timer(delay, this);
        timer.start();
        startGame();
    }

    private void startGame() {
        map = new BrickMap(4, 8);
        score = 0;
        lives = 3;
        level = 1;
        paddleWidth = 100;
        ballX = 350;
        ballY = 400;
        ballDX = -2;
        ballDY = -3;
        startTime = System.currentTimeMillis();
        state = GameState.MENU;
    }

    public void paint(Graphics g) {

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        // Background
        g2.setColor(new Color(30, 30, 60));
        g2.fillRect(0, 0, 700, 600);

        // Header
        g2.setColor(Color.darkGray);
        g2.fillRect(0, 0, 700, 40);

        g2.setColor(Color.white);
        g2.setFont(new Font("Arial", Font.BOLD, 16));

        if (state == GameState.PLAYING)
            elapsedTime = (System.currentTimeMillis() - startTime) / 1000;

        g2.drawString("Score: " + score, 550, 25);
        g2.drawString("Lives: " + lives, 450, 25);
        g2.drawString("Level: " + level, 350, 25);
        g2.drawString("Time: " + elapsedTime + "s", 200, 25);

        map.draw(g2);

        // Paddle
        g2.setColor(Color.green);
        g2.fillRoundRect(paddleX, 540, paddleWidth, 12, 10, 10);

        // Ball
        g2.setColor(Color.orange);
        g2.fillOval((int) ballX, (int) ballY, 18, 18);

        g2.setFont(new Font("Arial", Font.BOLD, 28));

        if (state == GameState.MENU)
            g2.drawString("Press ENTER to Start", 200, 300);

        if (state == GameState.PAUSED)
            g2.drawString("PAUSED", 280, 300);

        if (state == GameState.GAME_OVER) {
            g2.drawString("GAME OVER", 250, 280);
            g2.drawString("Press ENTER to Restart", 170, 330);
        }
    }

    public void actionPerformed(ActionEvent e) {

        if (state == GameState.PLAYING) {

            ballX += ballDX;
            ballY += ballDY;

            Rectangle ballRect = new Rectangle((int) ballX, (int) ballY, 18, 18);

            // Paddle collision
            if (ballRect.intersects(new Rectangle(paddleX, 540, paddleWidth, 12))) {
                double hitPos = (ballX - paddleX) / paddleWidth;
                ballDX = (hitPos - 0.5) * 6;
                ballDY = -Math.abs(ballDY);
            }

            // Walls
            if (ballX <= 0 || ballX >= 680) ballDX = -ballDX;
            if (ballY <= 40) ballDY = -ballDY;

            // Brick collision (rectangle logic for performance)
            for (int i = 0; i < map.rows; i++) {
                for (int j = 0; j < map.cols; j++) {
                    if (map.bricks[i][j] > 0) {

                        Rectangle brickRect = map.getBrickRect(i, j);

                        if (ballRect.intersects(brickRect)) {
                            map.hitBrick(i, j);
                            score += 10;

                            if (random.nextInt(10) == 0)
                                activatePowerUp();

                            ballDY = -ballDY;
                            break;
                        }
                    }
                }
            }

            if (ballY > 580) {
                lives--;
                if (lives <= 0)
                    state = GameState.GAME_OVER;
                else
                    resetBall();
            }

            if (map.isCleared()) {
                level++;
                delay = Math.max(3, delay - 1);
                timer.setDelay(delay);
                map = new BrickMap(4 + level, 8);
                resetBall();
            }

            if (expandPaddle && System.currentTimeMillis() > powerUpEndTime) {
                paddleWidth = 100;
                expandPaddle = false;
            }

            if (slowBall && System.currentTimeMillis() > powerUpEndTime) {
                ballDX *= 2;
                ballDY *= 2;
                slowBall = false;
            }
        }

        repaint();
    }

    private void resetBall() {
        ballX = 350;
        ballY = 400;
        ballDX = -2;
        ballDY = -3;
    }

    private void activatePowerUp() {
        int type = random.nextInt(3);

        if (type == 0) {
            paddleWidth = 160;
            expandPaddle = true;
        }
        if (type == 1) {
            ballDX /= 2;
            ballDY /= 2;
            slowBall = true;
        }
        if (type == 2) {
            lives++;
        }

        powerUpEndTime = System.currentTimeMillis() + 5000;
    }

    public void keyPressed(KeyEvent e) {

        if (e.getKeyCode() == KeyEvent.VK_LEFT)
            paddleX = Math.max(0, paddleX - 25);

        if (e.getKeyCode() == KeyEvent.VK_RIGHT)
            paddleX = Math.min(700 - paddleWidth, paddleX + 25);

        if (e.getKeyCode() == KeyEvent.VK_ENTER) {
            if (state == GameState.MENU || state == GameState.GAME_OVER) {
                startGame();
                state = GameState.PLAYING;
            }
        }

        if (e.getKeyCode() == KeyEvent.VK_P) {
            if (state == GameState.PLAYING)
                state = GameState.PAUSED;
            else if (state == GameState.PAUSED)
                state = GameState.PLAYING;
        }
    }

    public void keyReleased(KeyEvent e) {}
    public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        JFrame frame = new JFrame("Ultra Brick Breaker - Cloud Edition");
        UltraBrickBreaker game = new UltraBrickBreaker();
        frame.setBounds(50, 50, 700, 600);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.add(game);
        frame.setVisible(true);
    }
}

// ---------------- CLOUD BRICK MAP ----------------
class BrickMap {

    int rows, cols;
    int[][] bricks;
    int brickWidth, brickHeight;

    public BrickMap(int r, int c) {
        rows = r;
        cols = c;
        bricks = new int[r][c];

        for (int i = 0; i < r; i++)
            for (int j = 0; j < c; j++)
                bricks[i][j] = (i % 2 == 0) ? 2 : 1;

        brickWidth = 600 / c;
        brickHeight = 200 / r;
    }

    public void draw(Graphics2D g) {

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {

                if (bricks[i][j] > 0) {

                    int x = j * brickWidth + 50;
                    int y = i * brickHeight + 60;

                    Shape cloud = createCloud(x, y, brickWidth, brickHeight);

                    if (bricks[i][j] == 2)
                        g.setColor(new Color(180, 220, 255));
                    else
                        g.setColor(Color.white);

                    g.fill(cloud);

                    g.setColor(Color.gray);
                    g.draw(cloud);
                }
            }
        }
    }

    private Shape createCloud(int x, int y, int w, int h) {

        Area cloud = new Area(new Rectangle(x + w/6, y + h/3,
                w*2/3, h/2));

        cloud.add(new Area(new Ellipse2D.Double(
                x + w/4, y + h/4,
                w/2, h/2)));

        cloud.add(new Area(new Ellipse2D.Double(
                x + w/8, y + h/3,
                w/2, h/2)));

        cloud.add(new Area(new Ellipse2D.Double(
                x + w/2, y + h/3,
                w/2, h/2)));

        return cloud;
    }

    public Rectangle getBrickRect(int i, int j) {
        return new Rectangle(
                j * brickWidth + 50,
                i * brickHeight + 60,
                brickWidth, brickHeight
        );
    }

    public void hitBrick(int i, int j) {
        bricks[i][j]--;
    }

    public boolean isCleared() {
        for (int[] row : bricks)
            for (int b : row)
                if (b > 0) return false;
        return true;
    }
}