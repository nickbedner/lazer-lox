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


    public backGround() {
        try {
            one = ImageIO.read(new File("assets/sprites/1Green.png"));
            zero = ImageIO.read(new File("assets/sprites/0.png"));
        } catch (IOException e) {
            System.err.println("Could not load background sprites: " + e.getMessage());
        }
       

    }

    public void update(float deltaTime) {
    }

  public void render(Graphics2D g2d) {
    GraphicsConfiguration gc = g2d.getDeviceConfiguration();;
    width = gc.getBounds().width;
    height = gc.getBounds().height;
    Graphics2D g = (Graphics2D) g2d.create();
    g2d.setColor(Color.BLACK);
    g2d.fillRect(0, 0, width, height);
    boolean[][] grid = new boolean[width / 10][height / 10];
    for (int i = 0; i < width/10; i++) {
        for (int j = 0; j < height/10; j++) {
            grid[i][j] = r.nextBoolean();
            if(grid[i][j]) {
                g2d.drawImage(one, i * 10, j * 10, null);
            } else {
                g2d.drawImage(zero, i * 10, j * 10, null);
            }
        }
    }
  } 
}
