package states;

import laserlox.App;
import core.InputManager;
import core.LevelData;
import core.LevelService;
import core.State;
<<<<<<< HEAD
import game.Entity;
import ui.Button;
import graphics.backGround;
=======
>>>>>>> 51cc70294e2ef5f28730c09aa8f8cc5ded65a3ca

import ui.Button;
import ui.TextBox;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

public class EditorState implements State {
  private static final int WIDTH = 640;
  private static final int HEIGHT = 512;
  private static final int CENTER_X = 173;
  private static final int CENTER_Y = 245;
  private static final int RING_SPACING = 39;
  private static final int SLOTS = 12;
  private static final Color INK = new Color(35, 44, 60);
  private static final String[] TEXTURES = {"lasperPointer.png", "doubleLaserPointer.png", "MegaLaser.png",
      "Blocker.png", "gate.png"};
  private static final Rectangle UPLOAD = new Rectangle(365, 290, 250, 42);
  private static final Rectangle BACK = new Rectangle(12, 12, 80, 30);


  private final App app;
<<<<<<< HEAD
  private final List<Entity> entities = new ArrayList<>();
  private int selectedIndex = 0;
  backGround bg;

=======
  private final TextBox name = new TextBox("Untitled", 32);
  private final TextBox author = new TextBox("", 32);
  private final Button backButton;
  private final Button uploadButton;
  private final Button toggleButton;
  private final Button[] tools = new Button[TEXTURES.length + 1];
  private final char[][] rings = new char[4][SLOTS];
  private final LevelService service = new LevelService();
  private int selectedTool = 1;
  private boolean toggle = false;
  private boolean busy = false;
  private String status = "";
>>>>>>> 51cc70294e2ef5f28730c09aa8f8cc5ded65a3ca

  public EditorState(App app) {
    bg = new backGround(app.getWidth(), app.getHeight());
    this.app = app;

    // Start with empty rings, including the goal ring
    for (char[] ring : rings)
      Arrays.fill(ring, '0');

    name.setBounds(437, 47, 178, 24);
    author.setBounds(437, 77, 178, 24);

    backButton = new Button("Back", () -> app.changeState(new BoDState(app)));
    backButton.setBounds(BACK.x, BACK.y, BACK.width, BACK.height);
    backButton.setFontSize(13);
    uploadButton = new Button("Upload", this::upload);
    uploadButton.setBounds(UPLOAD.x, UPLOAD.y, UPLOAD.width, UPLOAD.height);
    uploadButton.setFontSize(16);
    toggleButton = new Button("Allow ring toggling", () -> {
      toggle = !toggle;
      status = toggle ? "Ring toggling enabled." : "Ring toggling disabled.";
    });
    toggleButton.setBounds(365, 229, 250, 30);
    toggleButton.setFontSize(13);

    for (int i = 0; i < tools.length; i++) {
      final int tool = i == 5 ? 0 : i + 1;
      tools[i] = new Button("", () -> selectedTool = tool);
      Rectangle bounds = toolRect(i);
      tools[i].setBounds(bounds.x, bounds.y, bounds.width, bounds.height);
    }
  }

  private void focusField(TextBox field) {
    name.setFocused(field == name);
    author.setFocused(field == author);
  }

  private boolean clicked(Button button, InputManager input) {
    return button.wasClicked(input, getOffsetX(), getOffsetY(), getScale());
  }

  private void renderButton(Graphics2D g, Button button, boolean selected) {
    button.setVisualState(selected, button.isHovered(app.getInputManager(), getOffsetX(), getOffsetY(), getScale()));
    button.render(g);
  }

  @Override
  public void update(float deltaTime, InputManager input) {
<<<<<<< HEAD
    bg.update(deltaTime);
    layoutButtons();
    for (Entity entity : entities)
      entity.update(deltaTime);
=======
    if (busy)
      return;
>>>>>>> 51cc70294e2ef5f28730c09aa8f8cc5ded65a3ca

    if (input.wasPressed(KeyEvent.VK_ESCAPE)) {
      app.changeState(new BoDState(app));
      return;
    }

    name.handleInput(input);
    author.handleInput(input);

    if (input.wasPressed(KeyEvent.VK_TAB)) {
      if (name.isFocused())
        focusField(author);
      else
        focusField(name);
    }
    if (input.wasPressed(KeyEvent.VK_ENTER))
      focusField(null);

    int button = 0;
    if (input.wasMouseReleased(MouseEvent.BUTTON1))
      button = MouseEvent.BUTTON1;
    else if (input.wasMouseReleased(MouseEvent.BUTTON3))
      button = MouseEvent.BUTTON3;

    if (button == 0)
      return;

    double scale = getScale();
    int x = (int) ((input.getMouseReleaseX(button) - getOffsetX()) / scale);
    int y = (int) ((input.getMouseReleaseY(button) - getOffsetY()) / scale);
    if (button == MouseEvent.BUTTON1) {
      if (name.contains(x, y)) {
        focusField(name);
        return;
      }
      if (author.contains(x, y)) {
        focusField(author);
        return;
      }
      focusField(null);
      if (clicked(backButton, input)) {
        backButton.activate();
        return;
      }
      if (clicked(uploadButton, input)) {
        uploadButton.activate();
        return;
      }
      if (clicked(toggleButton, input)) {
        toggleButton.activate();
        return;
      }
      for (Button tool : tools) {
        if (clicked(tool, input)) {
          tool.activate();
          return;
        }
      }
    }

    // Find the closest slot to where the mouse was released
    int bestRing = -1;
    int bestSlot = -1;
    double bestDistance = 17;
    for (int r = 0; r < rings.length; r++) {
      for (int slot = 0; slot < SLOTS; slot++) {
        double distance = Math.hypot(x - slotX(r, slot), y - slotY(r, slot));
        if (distance < bestDistance) {
          bestDistance = distance;
          bestRing = r;
          bestSlot = slot;
        }
      }
    }

    if (bestRing < 0)
      return;

    char old = rings[bestRing][bestSlot];
    char value;
    if (button == MouseEvent.BUTTON3)
      value = '0';
    else if (bestRing == 3)
      value = selectedTool == 0 || old == '1' ? '0' : '1';
    else
      value = (char) ('0' + selectedTool);

    rings[bestRing][bestSlot] = value;
    if (value != old)
      status = "";
  }

  @Override
<<<<<<< HEAD
  public void render(Graphics2D g) {
    // Positions buttons on the screen
    layoutButtons();
    int width = app.getWidth();
    int height = app.getHeight();
    bg.render(g, width, height);
=======
  public void render(Graphics2D original) {
    original.setColor(Color.WHITE);
    original.fillRect(0, 0, app.getWidth(), app.getHeight());
    Graphics2D g = (Graphics2D) original.create();
>>>>>>> 51cc70294e2ef5f28730c09aa8f8cc5ded65a3ca

    try {
      g.translate(getOffsetX(), getOffsetY());
      g.scale(getScale(), getScale());
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

      // Draw the editor panel on the right
      g.setColor(new Color(247, 249, 253));
      g.fillRect(344, 5, 291, 502);
      g.setColor(INK);
      g.drawRect(344, 5, 291, 502);
      g.setFont(new Font("SansSerif", Font.BOLD, 17));
      g.drawString("Level editor", 365, 30);
      g.setFont(new Font("SansSerif", Font.PLAIN, 13));
      g.drawString("Level name", 365, 64);
      g.drawString("Author", 365, 94);

      drawRings(g);
      renderButton(g, backButton, false);
      name.render(g);
      author.render(g);

      drawTools(g);
      renderButton(g, toggleButton, toggle);
      renderButton(g, uploadButton, false);
      g.setColor(INK);
      g.setFont(new Font("SansSerif", Font.PLAIN, 11));
      drawWrapped(g, status, 365, 355, 255);
    } finally {
      g.dispose();
    }
  }

  private void drawRings(Graphics2D g) {
    for (int r = 0; r < rings.length; r++) {
      int radius = (r + 1) * RING_SPACING;
      g.setColor(r == 3 ? new Color(145, 157, 173) : INK);

      // The dashed outer ring holds goals, not player nodes
      if (r == 3)
        g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]{4, 5}, 0));
      else
        g.setStroke(new BasicStroke(1.6f));

      g.drawOval(CENTER_X - radius, CENTER_Y - radius, 2 * radius, 2 * radius);
      g.setStroke(new BasicStroke(1));

      for (int slot = 0; slot < SLOTS; slot++) {
        int x = slotX(r, slot);
        int y = slotY(r, slot);
        char node = rings[r][slot];

        if (node == '0') {
          g.setColor(r == 3 ? new Color(165, 180, 196) : new Color(209, 215, 224));
          g.fillOval(x - 3, y - 3, 6, 6);
        } else if (r == 3) {
          drawIcon(g, "lock.png", x, y, 22, 0);
        } else {
          int type = node - '1';
          double angle = type < 3 ? slot * Math.PI / 6 + Math.PI / 2 : 0;
          drawIcon(g, TEXTURES[type], x, y, 25, angle);
        }
      }
    }
  }

  private void drawTools(Graphics2D g) {
    for (int i = 0; i < tools.length; i++) {
      Rectangle bounds = toolRect(i);
      boolean selected = selectedTool == (i == 5 ? 0 : i + 1);
      renderButton(g, tools[i], selected);
      g.setColor(selected || tools[i].isHovered(app.getInputManager(), getOffsetX(), getOffsetY(), getScale())
          ? INK : Color.WHITE);

      int x = bounds.x + bounds.width / 2;
      int y = bounds.y + bounds.height / 2;
      if (i < 5) {
        drawIcon(g, TEXTURES[i], x, y, 32, 0);
      } else {
        g.setStroke(new BasicStroke(2));
        g.drawLine(x - 8, y - 8, x + 8, y + 8);
        g.drawLine(x + 8, y - 8, x - 8, y + 8);
        g.setStroke(new BasicStroke(1));
      }
    }
  }

  private LevelData getLevelData() {
    return new LevelData(name.getText().strip(), author.getText().strip(), new String(rings[3]),
        new String(rings[0]), new String(rings[1]), new String(rings[2]), toggle ? "10" : "00");
  }

  private void setBusy(boolean busy) {
    this.busy = busy;
    backButton.setEnabled(!busy);
    uploadButton.setEnabled(!busy);
    toggleButton.setEnabled(!busy);
    for (Button tool : tools)
      tool.setEnabled(!busy);
    focusField(null);
  }

  private void upload() {
    final LevelData data;
    try {
      data = getLevelData();
      data.requirePlayable();
    } catch (IllegalArgumentException e) {
      status = message(e);
      return;
    }

    setBusy(true);
    status = "Uploading...";
    try {
      // Upload on another thread so the game does not freeze
      service.upload(data).whenComplete((id, error) -> SwingUtilities.invokeLater(() -> {
        setBusy(false);
        if (app.getCurrentState() == this)
          status = error == null ? "Uploaded as level #" + id + "." : message(error);
      }));
    } catch (Exception e) {
      setBusy(false);
      status = message(e);
    }
  }

  private double getScale() {
    return Math.max(0.01, Math.min(app.getWidth() / (double) WIDTH, app.getHeight() / (double) HEIGHT));
  }

  private double getOffsetX() {
    return (app.getWidth() - WIDTH * getScale()) / 2;
  }

  private double getOffsetY() {
    return (app.getHeight() - HEIGHT * getScale()) / 2;
  }

  private Rectangle toolRect(int index) {
    return new Rectangle(365 + (index % 3) * 85, 116 + (index / 3) * 53, 77, 46);
  }

  private int slotX(int ring, int slot) {
    return CENTER_X + (int) Math.round((ring + 1) * RING_SPACING * Math.cos(slot * Math.PI / 6));
  }

  private int slotY(int ring, int slot) {
    return CENTER_Y + (int) Math.round((ring + 1) * RING_SPACING * Math.sin(slot * Math.PI / 6));
  }

  private void drawIcon(Graphics2D g, String texture, int x, int y, int size, double angle) {
    BufferedImage image = app.getTextureManager().getTexture(texture);
    if (image == null)
      return;

    Graphics2D copy = (Graphics2D) g.create();
    copy.translate(x, y);
    copy.rotate(angle);
    copy.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    copy.drawImage(image, -size / 2, -size / 2, size, size, null);
    copy.dispose();
  }

  static void drawWrapped(Graphics2D g, String text, int x, int y, int width) {
    StringBuilder line = new StringBuilder();
    int n = 0;
    for (String word : text.split("\\s+")) {
      if (g.getFontMetrics().stringWidth(line + " " + word) > width && line.length() > 0) {
        g.drawString(line.toString(), x, y + n++ * 14);
        line.setLength(0);
        if (n == 3)
          return;
      }
      if (line.length() > 0)
        line.append(' ');
      line.append(word);
    }
    if (n < 3)
      g.drawString(line.toString(), x, y + n * 14);
  }

  static String message(Throwable e) {
    while (e.getCause() != null && (e instanceof CompletionException || e instanceof ExecutionException))
      e = e.getCause();

    return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
  }
}
