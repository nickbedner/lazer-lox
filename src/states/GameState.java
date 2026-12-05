package states;

import laserlox.*;
import core.*;
import game.*;
import graphics.*;

import ui.Button;

import javax.swing.SwingUtilities;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.awt.image.BufferedImage;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;


public class GameState implements State {
  private static final int SLOTS = 12;
  private static final int RING_COUNT = 3;
  private static final int RING_SPACING = 40;
  backGround bg;


  // Sensor should have lowest depth value because farthest from the camera
  private static final float SENSOR_DEPTH = 0.0f;

  private final boolean[] goalRing = new boolean[SLOTS];
  private final LoxNode[][] rings = new LoxNode[RING_COUNT][SLOTS];

  private final List<Entity> entities = new ArrayList<>();

  private String currentLevel = "";
  // "Level 1|Efrice|110000101000|000010004400|000000010140|144444444100|00";
  // "Level 2 Test|Efrice|1010001001|000010001|1444441|41014|00";
  private int cLevelInd = 0;
  private boolean levelLoaded = false;

  private int tunnelCount = 0;
  private boolean megaLaser = false;
  private boolean portalPuzzle = false;
  private boolean togglePuzzle = false;
  private boolean hasWon = false;
  private final int winTimerMax = 45;
  private int winTimer = 0;

  private int selected_ring = 0;
  private RingRotationAnimation ringRotation;

  private final App app;
  private static final String NORMAL_BACKGROUND = "window.png";
  private static final String WON_BACKGROUND = "windowAcessGranted.png";

  private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  private boolean downloadingLevel = false;

  //Game State Buttons
  private static final int BUTTON_WIDTH = 100;
  private static final int BUTTON_HEIGHT = 30;
  //private static final int BUTTON_GAP = 16;

  private int btn_start = 0;
  private int selectedIndex = 0;

  public GameState(App app, int level) {
    bg = new backGround(app.getWidth(), app.getHeight());
    this.app = app;
    cLevelInd = level;
    setupLevel();
  }

  @Override
  public void update(float deltaTime, InputManager input) {
    bg.update(deltaTime);
    layoutButtons();
    for (Entity entity : entities)
      entity.update(deltaTime);

    updateGame(deltaTime, input);

    if (input.wasMouseMoved()) {
      for (int i = btn_start; i < entities.size(); i++) {
        Button btn = buttonAt(i);
        if (btn != null && btn.isHovered(input)) {
          selectedIndex = i;
          break;
        }
      }
    }

    for (int i = btn_start; i < entities.size(); i++) {
      if (buttonAt(i).wasClicked(input)) {
        selectedIndex = i;
        buttonAt(i).activate();
        return;
      }
    }
  }

  @Override
  public void render(Graphics2D g2d) {
    int width = app.getWidth();
    int height = app.getHeight();
    bg.render(g2d, width, height);
    buttonRender(g2d);
    gameRender(g2d);
  }

  public void gameRender(Graphics2D g2d){
    // Background color
    g2d.setColor(new Color(255, 255, 255));
    g2d.fillRect(0, 0, app.getWidth(), app.getHeight());

    BufferedImage background = app.getTextureManager().getTexture(hasWon ? WON_BACKGROUND : NORMAL_BACKGROUND);

    if (background != null) {
      int side = Math.min(app.getWidth(), app.getHeight());
      Graphics2D backgroundGraphics = (Graphics2D) g2d.create();

      try {
        backgroundGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        backgroundGraphics.drawImage(background, (app.getWidth() - side) / 2, (app.getHeight() - side) / 2, side, side,
            null);
      } finally {
        backgroundGraphics.dispose();
      }
    }

    Graphics2D centered = (Graphics2D) g2d.create();

    try {
      centered.translate(app.getWidth() / 2.0, app.getHeight() / 2.0);

      // Calculate the white interior of window.png
      int side = Math.min(app.getWidth(), app.getHeight());
      int bgX = (app.getWidth() - side) / 2;
      int bgY = (app.getHeight() - side) / 2;

      // The white area inside the 256x256 background sprite
      int clipX = bgX + side * 8 / 256;
      int clipY = bgY + side * 31 / 256;
      int clipW = side * 240 / 256;
      int clipH = side * 201 / 256;

      // Convert screen coordinates to centered game coordinates
      Rectangle laserClip = new Rectangle(clipX - app.getWidth() / 2, clipY - app.getHeight() / 2, clipW, clipH);

      // Depth sort entities
      entities.sort((a, b) -> Float.compare(a.getZDepth(), b.getZDepth()));

      for (Entity entity : entities) {

        if (entity instanceof LaserBeam) {

          // Clip only the lasers, not the other entities
          Graphics2D beamGraphics = (Graphics2D) centered.create();

          try {
            beamGraphics.setClip(laserClip);
            entity.render(beamGraphics);
          } finally {
            beamGraphics.dispose();
          }

        } else{
          if (!(entity instanceof Button))
            entity.render(centered);
          else
            entity.render(g2d);
        }
      }

    } finally {
      centered.dispose();
    }

    // Draw the selection right
    if (!hasWon)
      drawSelectedRing(g2d);
  }


  public void buttonRender(Graphics2D g) {
    // Positions buttons on the screen
    layoutButtons();
    int width = app.getWidth();
    int height = app.getHeight();

    // Draws background blue
    g.setColor(new Color(61, 88, 179));
    g.fillRect(0, 0, width, height);

    // Title text and font
    //g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    //g.setColor(Color.WHITE);
    //g.setFont(new Font("SansSerif", Font.BOLD, 48));
    //drawCentered(g, "Back", height / 2 - 95);

    // Update state of buttons using input manager
    InputManager input = app.getInputManager();
    for (int i = btn_start; i < entities.size(); i++)
      buttonAt(i).setVisualState(i == selectedIndex, buttonAt(i).isHovered(input));

    // Depth sort the entites so they render in the correct order
    entities.sort((a, b) -> Float.compare(a.getZDepth(), b.getZDepth()));
    for (int i = btn_start; i < entities.size(); i++)
      buttonAt(i).render(g);
  }

  private void setupLevel() {
    if (levelLoaded)
      return;

    if (currentLevel == null || currentLevel.isEmpty()) {
      LevelLoader levelLoader = new LevelLoader();
      if (!levelLoader.LoadLevel(cLevelInd)) {
        System.err.println("No level available at index " + cLevelInd);
        return;
      }
      currentLevel = levelLoader.GetCurrentLevel();
    }

    String[] levelParts = currentLevel.split("\\|", -1);
    if (levelParts.length != 7) {
      throw new IllegalArgumentException("Expected seven level fields");
    }

    entities.clear();
    tunnelCount = 0;
    megaLaser = false;
    portalPuzzle = false;
    togglePuzzle = levelParts[6].charAt(0) == '1';
    winTimer = 0;
    hasWon = false;
    selected_ring = 0;
    ringRotation = null;

    for (int slot = 0; slot < SLOTS; slot++) {
      goalRing[slot] = slot < levelParts[2].length() && levelParts[2].charAt(slot) == '1';
      if (goalRing[slot])
        entities.add(new Sensor(new Sprite(app.getTextureManager().getTexture("lock.png")), new Sprite(app.getTextureManager().getTexture("unlockedLock.png")), slot, SENSOR_DEPTH));
    }

    for (int ring = 0; ring < RING_COUNT; ring++) {
      for (int slot = 0; slot < SLOTS; slot++) {
        LoxNode node = null;
        char type = (slot < levelParts[ring + 3].length()) ? levelParts[ring + 3].charAt(slot) : '0';
        
        switch(type){
            case '1':
              node = new Laser(new Sprite(app.getTextureManager().getTexture("lasperPointer.png")), ring + 1, true,
              slot, (int)(type - '0'), goalRing);
              break;
            case '2':
              node = new Laser(new Sprite(app.getTextureManager().getTexture("doubleLaserPointer.png")), ring + 1, true,
              slot, (int)(type - '0'), goalRing);
              break;
            case '3':
              //node = new Laser(new Sprite(app.getTextureManager().getTexture("megaLasperPointer.png")), ring + 1, true,
              //slot, type - '0', goalRing);
              node = new Laser(new Sprite(app.getTextureManager().getTexture("lasperPointer.png")), ring + 1, true,
              slot, (int)(type - '0'), goalRing);
              megaLaser = true;
              break;
            case '4':
              node = new Blocker(new Sprite(app.getTextureManager().getTexture("Blocker.png")), ring + 1, true,
              slot, (int)(type - '0'));
              break;
            case '5':
              node = new Blocker(new Sprite(app.getTextureManager().getTexture("gate.png")),
              new Sprite(app.getTextureManager().getTexture("gateOpen.png")), ring + 1, true,
              slot, (int)(type - '0'));
              tunnelCount++;
              break;
            default:
              node = new Blocker(new Sprite(app.getTextureManager().getTexture("EmptySpace.png")),
              new Sprite(app.getTextureManager().getTexture("gateOpen.png")), ring + 1, true,
              slot, (int)(type - '0'));
              break;
        }

        rings[ring][slot] = node;
        if (node != null) {
          Entity entity = (Entity) node;
          entities.add(entity);

          if (node instanceof Laser) {
            entities.add(new LaserBeam((Laser) node, false, app.getTextureManager().getTexture("laser.png"),
                app.getTextureManager().getTexture("LaserEnd.png"),
                app.getTextureManager().getTexture("laserGreen.png"),
                app.getTextureManager().getTexture("LaserEndGreen.png")));
            if (node.GetType() == 2){
              entities.add(new LaserBeam((Laser) node, true, app.getTextureManager().getTexture("laser.png"),
                app.getTextureManager().getTexture("LaserEnd.png"),
                app.getTextureManager().getTexture("laserGreen.png"),
                app.getTextureManager().getTexture("LaserEndGreen.png")));
            }
          }

        }
      }
    }
    //3 Buttons:
    //Back button renders during level. Returns player to level select.
    //Levels button renders on win. Returns player to level select.
    //Next button renders on win. Loads level after this level.
    btn_start = entities.size();
    final List<Entity> btn_ents = new ArrayList<>();
    btn_ents.add(new Button("Back", () -> app.changeState(new LevelSelectState(app))));
    btn_ents.add(new Button("Levels", () -> app.changeState(new LevelSelectState(app))));
    btn_ents.add(new Button("Next", () -> this.loadNextLevel()));
    entities.addAll(btn_ents);

    refreshLaserBeams();
    levelLoaded = true;
  }

  private void loadLevelFromServer(int levelId) {
    if (downloadingLevel)
      return;
    downloadingLevel = true;

    String url = "http://130.131.97.156/api/level.php?id=" + levelId;
    HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(url))
        .timeout(Duration.ofSeconds(10))
        .GET().build();

    System.out.println("Downloading level " + levelId);
    httpClient.sendAsync(request,
        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        .whenComplete((response, error) -> SwingUtilities.invokeLater(() -> {
          downloadingLevel = false;
          if (app.getCurrentState() != this)
            return;
          if (error != null) {
            System.err.println("Download failed: " + error.getMessage());
            return;
          }
          if (response.statusCode() != 200) {
            System.err.println("Server returned HTTP " + response.statusCode());
            return;
          }

          String downloadedLevel = response.body().stripTrailing();
          String[] parts = downloadedLevel.split("\\|", -1);
          if (parts.length != 7
              || parts[0].isBlank() || parts[0].length() > 32
              || parts[1].isBlank() || parts[1].length() > 32
              || !parts[2].matches("[01]{12}")
              || !parts[3].matches("[0-6]{12}")
              || !parts[4].matches("[0-6]{12}")
              || !parts[5].matches("[0-6]{12}")
              || !parts[6].matches("[01]{2}")) {
            System.err.println("Invalid level data received.");
            return;
          }

          app.getInputManager().clearTransitions();
          currentLevel = downloadedLevel;
          levelLoaded = false;
          setupLevel();
          app.repaint();
          System.out.println("Successfully loaded level " + levelId);
        }));
  }

  private void updateGame(float deltaTime, InputManager input) {
    // Pressing escape switches to menu state
    if (input.wasPressed(KeyEvent.VK_ESCAPE)) {
      app.changeState(new MenuState(app));
      return;
    }

    // TODO: This is temp, pressing L loads a level from the server
    if (input.wasPressed(KeyEvent.VK_L))
      loadLevelFromServer(1);

    if (!hasWon && winTimer == 0) {
      if (ringRotation != null) {
        boolean completed = ringRotation.update(deltaTime);

        // Recalculate as rings move, so beams follow moving emitters/blockers.
        refreshLaserBeams();

        if (completed) {
          ringRotation = null;
          checkForWin();
        }
      } else {
        doLevelInteract(input);
      }
    } else if (winTimer > 0) {
      winTimer++;
      if (winTimer >= winTimerMax) {
        hasWon = true;
        winTimer = winTimerMax;
      }
    }

    // Update game entity logics
    for (Entity entity : entities)
      entity.update(deltaTime);
  }

  private void refreshLaserBeams() {
    for (Entity entity : entities) {
      if (entity instanceof LoxNode && ((LoxNode) entity).GetType() == 5) {
        ((Blocker) ((LoxNode) entity)).ToggleSprite(false);
      }
    }

    for (Entity entity : entities) {
      if (entity instanceof Sensor)
        ((Sensor) entity).ToggleLock(true);

      else if (entity instanceof LaserBeam)
        ((LaserBeam) entity).recalculateCollision(entities);
    }
  }

  private void doLevelInteract(InputManager input) {
    boolean downPressed = input.wasPressed(KeyEvent.VK_DOWN);
    boolean upPressed = input.wasPressed(KeyEvent.VK_UP);
    boolean leftPressed = input.wasPressed(KeyEvent.VK_LEFT);
    boolean rightPressed = input.wasPressed(KeyEvent.VK_RIGHT);
    boolean spacePressed = input.wasPressed(KeyEvent.VK_SPACE);

    if (downPressed)
      selected_ring = (selected_ring - 1 + RING_COUNT) % RING_COUNT;

    if (upPressed)
      selected_ring = (selected_ring + 1) % RING_COUNT;

    // Only accept one rotation at a time
    if (leftPressed != rightPressed) {
      ringRotation = new RingRotationAnimation(
          rings[selected_ring],
          rightPressed ? 1 : -1);
      return;
    }

    if (spacePressed && togglePuzzle) {
      for (LoxNode node : rings[selected_ring]) {
        if (node != null)
          node.Toggle();
      }
      refreshLaserBeams();
    }

    if (upPressed || downPressed || spacePressed)
      checkForWin();
  }

  private void checkForWin() {
    WinChecker wc = new WinChecker(megaLaser, tunnelCount);

    if (wc.checkWin(goalRing, rings)) {
      System.out.println("Level Complete!");
      winTimer = 1;
    }
  }

  private void loadNextLevel(){
    cLevelInd++;
    currentLevel = "";
    levelLoaded = false;
    setupLevel();

    if (!levelLoaded) {
      app.changeState(new MenuState(app));
      return;
    }
  }

  private void drawSelectedRing(Graphics2D g2d) {
    Color ringColor = Color.BLUE;
    for (LoxNode node : rings[selected_ring]) {
      if (node != null) {
        ringColor = node.IsOn() ? Color.GREEN : new Color(255, 0, 0, 128);
        break;
      }
    }
    g2d.setColor(ringColor);
    g2d.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

    int radius = RING_SPACING * (selected_ring + 1);
    g2d.drawOval(app.getWidth() / 2 - radius, app.getHeight() / 2 - radius,
        radius * 2, radius * 2);
  }

  private Button buttonAt(int index) {
    if (index > btn_start - 1)
      return (Button) entities.get(index);
    else return null;
  }

  private void layoutButtons() {
    for (int i = btn_start; i < entities.size(); i++) {
      int btn_ind = i - btn_start;
      if (btn_ind == 0){
        if (winTimer > 0)
          buttonAt(i).setBounds(app.getWidth() * 3, 1, BUTTON_WIDTH, BUTTON_HEIGHT);
        else
          buttonAt(i).setBounds(1, 1, BUTTON_WIDTH, BUTTON_HEIGHT);
      }
      else if (btn_ind == 1){
        if (hasWon)
          buttonAt(i).setBounds(app.getWidth() / 2 - (int)(BUTTON_WIDTH * 1.75f), app.getHeight() / 2 - BUTTON_HEIGHT,
          BUTTON_WIDTH, BUTTON_HEIGHT * 2);
        else
          buttonAt(i).setBounds(app.getWidth() * 3, app.getHeight() / 2, BUTTON_WIDTH, BUTTON_HEIGHT);
      }
      else if (btn_ind == 2){
        if (hasWon)
          buttonAt(i).setBounds(app.getWidth() / 2 + (int)(BUTTON_WIDTH * 0.75f), app.getHeight() / 2 - BUTTON_HEIGHT,
          BUTTON_WIDTH, BUTTON_HEIGHT * 2);
        else
          buttonAt(i).setBounds(app.getWidth() * 3, app.getHeight() / 2, BUTTON_WIDTH, BUTTON_HEIGHT);
      }
    }
  }
}
