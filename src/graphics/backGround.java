package graphics;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Random;
import javax.imageio.ImageIO;
import java.awt.GraphicsConfiguration;

public class backGround {
    private int width;
    private int height;
    private final Random r = new Random();
    private BufferedImage one;
    private BufferedImage zero;
    private GraphicsConfiguration gc;
    private Graphics2D g2d;
    private boolean[][] grid;
    private int timer = 0;
    private int maxTime = 10;

    public backGround(int width, int height) {
        this.width = width;
        this.height = height;
        try {
            String assetsPath = System.getProperty("lazerlox.assets", "assets");

            one = ImageIO.read(new File(assetsPath + "/sprites/1Green.png"));
            zero = ImageIO.read(new File(assetsPath + "/sprites/0.png"));
        } catch (IOException e) {
            System.err.println("Could not load background sprites: " + e.getMessage());
        }
        grid = new boolean[500][500];
    }

    public void update(float deltaTime) {
        timer++;
    }

    public void render(Graphics2D g, int width, int height) {
        // this.width = width;
        // this.height = height;
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, width, height);
        for (int i = 0; i < width / 10; i++) {
            for (int j = 0; j < height / 10; j++) {
                if (timer >= maxTime) {
                    grid[i][j] = r.nextBoolean();
                }
                if (grid[i][j]) {
                    g.drawImage(one, i * 10, j * 10, null);
                } else {
                    g.drawImage(zero, i * 10, j * 10, null);
                }
            }
        }
        if (timer >= maxTime) {
            timer = 0;
        }
    }
}
