package game;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Random;

public class TETRIS extends JFrame {
    private TetrisPanel panel;
    
    public TETRIS() {
        setTitle("Tetris");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        panel = new TetrisPanel();
        add(panel);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TETRIS());
    }
}

class Tetromino {
    int[][] shape;
    int x, y;
    Color color;
    
    public Tetromino(int type) {
        this.x = 120;
        this.y = 0;
        
        switch(type) {
            case 0: // I
                shape = new int[][]{{1, 1, 1, 1}};
                color = Color.CYAN;
                break;
            case 1: // O
                shape = new int[][]{{1, 1}, {1, 1}};
                color = Color.YELLOW;
                break;
            case 2: // T
                shape = new int[][]{{0, 1, 0}, {1, 1, 1}};
                color = Color.MAGENTA;
                break;
            case 3: // S
                shape = new int[][]{{0, 1, 1}, {1, 1, 0}};
                color = Color.GREEN;
                break;
            case 4: // Z
                shape = new int[][]{{1, 1, 0}, {0, 1, 1}};
                color = Color.RED;
                break;
            case 5: // J
                shape = new int[][]{{1, 0, 0}, {1, 1, 1}};
                color = Color.BLUE;
                break;
            case 6: // L
                shape = new int[][]{{0, 0, 1}, {1, 1, 1}};
                color = Color.ORANGE;
                break;
        }
    }
    
    public void moveLeft() {
        x -= 30;
    }
    
    public void moveRight() {
        x += 30;
    }
    
    public void moveDown() {
        y += 30;
    }
    
    public void moveUp() {
        y -= 30;
    }
    
    public void rotate() {
        int rows = shape.length;
        int cols = shape[0].length;
        int[][] rotated = new int[cols][rows];
        
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                rotated[j][rows - 1 - i] = shape[i][j];
            }
        }
        
        shape = rotated;
    }
}

class TetrisPanel extends JPanel {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 600;
    private static final int BLOCK_SIZE = 30;
    private static final int ROWS = HEIGHT / BLOCK_SIZE;
    private static final int COLS = WIDTH / BLOCK_SIZE;
    
    private boolean[][] grid = new boolean[ROWS][COLS];
    private boolean gameOver = false;
    private Tetromino currentPiece;
    private Random random = new Random();
    private int score = 0;
    private int level = 1;
    private Timer gameTimer;
    private int gameSpeed = 500;
    
    public TetrisPanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        
        initGame();
        
        // Kontrol keyboard
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (gameOver) {
                    if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                        restartGame();
                    }
                    return;
                }
                
                if (e.getKeyCode() == KeyEvent.VK_LEFT) {
                    currentPiece.moveLeft();
                    if (!isValidMove()) {
                        currentPiece.moveRight();
                    }
                } else if (e.getKeyCode() == KeyEvent.VK_RIGHT) {
                    currentPiece.moveRight();
                    if (!isValidMove()) {
                        currentPiece.moveLeft();
                    }
                } else if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                    currentPiece.moveDown();
                    if (!isValidMove()) {
                        currentPiece.moveUp();
                    }
                } else if (e.getKeyCode() == KeyEvent.VK_R) {
                    int[][] originalShape = currentPiece.shape;
                    currentPiece.rotate();
                    if (!isValidMove()) {
                        currentPiece.shape = originalShape;
                    }
                }
                repaint();
            }
        });
    }
    
    private void initGame() {
        gameOver = false;
        score = 0;
        level = 1;
        gameSpeed = 500;
        grid = new boolean[ROWS][COLS];
        spawnNewBlock();
        
        if (gameTimer != null) {
            gameTimer.stop();
        }
        
        gameTimer = new Timer(gameSpeed, e -> updateGame());
        gameTimer.start();
    }
    
    private void restartGame() {
        initGame();
        repaint();
    }
    
    private void updateGame() {
        if (gameOver) return;
        
        currentPiece.moveDown();
        
        if (!isValidMove()) {
            currentPiece.moveUp();
            placePiece();
            int linesCleared = checkLines();
            
            if (linesCleared > 0) {
                score += linesCleared * 100;
                level = 1 + score / 400;
                updateGameSpeed();
            }
            
            spawnNewBlock();
            
            if (!isValidMove()) {
                gameOver = true;
            }
        }
        
        repaint();
    }
    
    private void updateGameSpeed() {
        gameTimer.setDelay(Math.max(100, 500 - (level - 1) * 50));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        drawGrid(g);
        drawPlacedBlocks(g);
        drawCurrentPiece(g);
        drawScore(g);
        
        if (gameOver) {
            drawGameOver(g);
        }
    }
    
    private void drawScore(Graphics g) {
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.drawString("Score: " + score, 10, 20);
        g.drawString("Level: " + level, 10, 40);
    }
    
    private void drawGameOver(Graphics g) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        
        g.setColor(Color.RED);
        g.setFont(new Font("Arial", Font.BOLD, 40));
        g.drawString("GAME OVER", 30, 250);
        
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.PLAIN, 16));
        g.drawString("Final Score: " + score, 80, 320);
        g.drawString("Press SPACE to Restart", 50, 360);
    }

    private void drawGrid(Graphics g) {
        g.setColor(Color.DARK_GRAY);
        for (int i = 0; i <= WIDTH; i += BLOCK_SIZE) {
            g.drawLine(i, 0, i, HEIGHT);
        }
        for (int i = 0; i <= HEIGHT; i += BLOCK_SIZE) {
            g.drawLine(0, i, WIDTH, i);
        }
    }
    
    private void drawPlacedBlocks(Graphics g) {
        for (int i = 0; i < ROWS; i++) {
            for (int j = 0; j < COLS; j++) {
                if (grid[i][j]) {
                    int x = j * BLOCK_SIZE;
                    int y = i * BLOCK_SIZE;
                    g.setColor(Color.YELLOW);
                    g.fillRect(x, y, BLOCK_SIZE, BLOCK_SIZE);
                    g.setColor(Color.WHITE);
                    g.drawRect(x, y, BLOCK_SIZE, BLOCK_SIZE);
                }
            }
        }
    }

    private void drawCurrentPiece(Graphics g) {
        if (currentPiece == null) return;
        
        g.setColor(currentPiece.color);
        for (int i = 0; i < currentPiece.shape.length; i++) {
            for (int j = 0; j < currentPiece.shape[i].length; j++) {
                if (currentPiece.shape[i][j] == 1) {
                    int px = currentPiece.x + j * BLOCK_SIZE;
                    int py = currentPiece.y + i * BLOCK_SIZE;
                    g.fillRect(px, py, BLOCK_SIZE, BLOCK_SIZE);
                    g.setColor(Color.WHITE);
                    g.drawRect(px, py, BLOCK_SIZE, BLOCK_SIZE);
                    g.setColor(currentPiece.color);
                }
            }
        }
    }
    
    private void placePiece() {
        for (int i = 0; i < currentPiece.shape.length; i++) {
            for (int j = 0; j < currentPiece.shape[i].length; j++) {
                if (currentPiece.shape[i][j] == 1) {
                    int col = (currentPiece.x + j * BLOCK_SIZE) / BLOCK_SIZE;
                    int row = (currentPiece.y + i * BLOCK_SIZE) / BLOCK_SIZE;
                    if (row < ROWS && col < COLS && row >= 0 && col >= 0) {
                        grid[row][col] = true;
                    }
                }
            }
        }
    }
    
    private void spawnNewBlock() {
        currentPiece = new Tetromino(random.nextInt(7));
    }
    
    private int checkLines() {
        int linesCleared = 0;
        for (int i = ROWS - 1; i >= 0; i--) {
            boolean fullLine = true;
            for (int j = 0; j < COLS; j++) {
                if (!grid[i][j]) {
                    fullLine = false;
                    break;
                }
            }
            if (fullLine) {
                linesCleared++;
                for (int k = i; k > 0; k--) {
                    for (int j = 0; j < COLS; j++) {
                        grid[k][j] = grid[k - 1][j];
                    }
                }
                for (int j = 0; j < COLS; j++) {
                    grid[0][j] = false;
                }
                i++;
            }
        }
        return linesCleared;
    }
    
    private boolean isValidMove() {
        for (int i = 0; i < currentPiece.shape.length; i++) {
            for (int j = 0; j < currentPiece.shape[i].length; j++) {
                if (currentPiece.shape[i][j] == 1) {
                    int col = (currentPiece.x + j * BLOCK_SIZE) / BLOCK_SIZE;
                    int row = (currentPiece.y + i * BLOCK_SIZE) / BLOCK_SIZE;
                    
                    if (row < 0 || row >= ROWS || col < 0 || col >= COLS || grid[row][col]) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}