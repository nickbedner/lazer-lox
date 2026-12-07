package states;

import laserlox.App;
import core.InputManager;
import core.LevelLoader;
import core.State;
import game.Entity;
import ui.Button;
import graphics.backGround;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

public class LevelSelectState implements State {
  private static final int BUTTON_WIDTH = 220;
  private static final int BUTTON_HEIGHT = 50;
  private static final int BUTTON_GAP = 16;
  private backGround bg;

  private final App app;
  private final List<Entity> entities = new ArrayList<>();
  private int selectedIndex = 0;

  private static final int PAGE_SIZE = 16;
  private int page = 0;
  private final int levels;

  public LevelSelectState(App app) {
    bg = new backGround(app.getWidth(), app.getHeight());
    this.app = app;

    LevelLoader ll = new LevelLoader();
    levels = Math.max(0, ll.GetNumLevels());

    entities.add(new Button("Return", () -> app.changeState(new MenuState(app))));
    entities.add(new Button("Prev Page", () -> setPage(page - 1)));
    entities.add(new Button("Next Page", () -> setPage(page + 1)));

    setPage(0);
  }

  @Override
  public void update(float deltaTime, InputManager input) {
    bg.update(deltaTime);
    layoutButtons();
    for (Entity entity : entities)
      entity.update(deltaTime);

    // Escape quits from the main menu, Escape in GameState returns here
    if (input.wasPressed(KeyEvent.VK_ESCAPE)) {
      System.exit(0);
      return;
    }

    if (input.wasPressed(KeyEvent.VK_UP)) {
      moveSelection(-1);
    }
    if (input.wasPressed(KeyEvent.VK_DOWN)) {
      moveSelection(1);
    }

    if (input.wasMouseMoved()) {
      for (int i = 0; i < entities.size(); i++) {
        if (buttonAt(i).isHovered(input)) {
          selectedIndex = i;
          break;
        }
      }
    }

    for (int i = 0; i < entities.size(); i++) {
      if (buttonAt(i).wasClicked(input)) {
        selectedIndex = i;
        buttonAt(i).activate();
        return;
      }
    }

    // Space to select a button
    if (input.wasPressed(KeyEvent.VK_ENTER) || input.wasPressed(KeyEvent.VK_SPACE))
      buttonAt(selectedIndex).activate();
  }

  @Override
  public void render(Graphics2D g) {
    // Positions buttons on the screen
    layoutButtons();
    int width = app.getWidth();
    int height = app.getHeight();
    bg.render(g, width, height);

    // Title text and font
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setColor(Color.WHITE);
    g.setFont(new Font("SansSerif", Font.BOLD, 48));
    drawCentered(g, "Level Selector", height / 2 - 125);

    g.setFont(new Font("SansSerif", Font.BOLD, 16));
    drawCentered(g, "Page " + (page + 1) + " / "
        + Math.max(1, (levels + PAGE_SIZE - 1) / PAGE_SIZE), height - 20);

    // Update state of buttons using input manager
    InputManager input = app.getInputManager();
    for (int i = 0; i < entities.size(); i++)
      buttonAt(i).setVisualState(i == selectedIndex, buttonAt(i).isHovered(input));

    // Depth sort the entites so they render in the correct order
    entities.sort((a, b) -> Float.compare(a.getZDepth(), b.getZDepth()));
    for (Entity entity : entities)
      entity.render(g);
  }

  private Button buttonAt(int index) {
    return (Button) entities.get(index);
  }

  private void layoutButtons() {
    // Normal Button Positioning. Used by other states.
    // int x1 = (app.getWidth() - BUTTON_WIDTH) / 2;
    // Grid Button Positioning
    int x2 = (app.getWidth() - BUTTON_HEIGHT * 4 - BUTTON_GAP * 3) / 2;
    int y2 = (app.getHeight() - BUTTON_HEIGHT * 4 - BUTTON_GAP * 3) / 2 + 20;
    for (int i = 0; i < entities.size(); i++) {
      // Normal Buttons are placed like any other menu
      if (i == 0)
        buttonAt(i).setBounds(1, 1, BUTTON_WIDTH, BUTTON_HEIGHT);
      else if (i == 1)
        buttonAt(i).setBounds(1, app.getHeight() - BUTTON_HEIGHT - 1, BUTTON_WIDTH, BUTTON_HEIGHT);
      else if (i == 2)
        buttonAt(i).setBounds(app.getWidth() - BUTTON_WIDTH - 1, app.getHeight() - BUTTON_HEIGHT - 1, BUTTON_WIDTH,
            BUTTON_HEIGHT);

      // Grid Buttons are placed in a grid.
      else {
        int row = (i - 3) / 4;
        int col = (i - 3) % 4;
        buttonAt(i).setBounds(x2 + col * (BUTTON_HEIGHT + BUTTON_GAP), y2 + row * (BUTTON_HEIGHT + BUTTON_GAP),
            BUTTON_HEIGHT, BUTTON_HEIGHT);
      }
    }
  }

  private void drawCentered(Graphics2D g, String text, int y) {
    FontMetrics fm = g.getFontMetrics();
    g.drawString(text, (app.getWidth() - fm.stringWidth(text)) / 2, y);
  }

  private void setPage(int target) {
    if (target < 0 || target >= Math.max(1, (levels + PAGE_SIZE - 1) / PAGE_SIZE))
      return;

    page = target;
    entities.subList(3, entities.size()).clear();

    for (int i = page * PAGE_SIZE; i < Math.min(levels, (page + 1) * PAGE_SIZE); i++) {
      int tmp = i;

      // Remember level 0 is level 1!
      if (i < 9)
        entities.add(new Button("0" + (tmp + 1), () -> app.changeState(new GameState(app, tmp))));
      else
        entities.add(new Button("" + (tmp + 1), () -> app.changeState(new GameState(app, tmp))));
    }

    buttonAt(1).setEnabled(page > 0);
    buttonAt(2).setEnabled((page + 1) * PAGE_SIZE < levels);
    selectedIndex = 0;
  }

  private boolean isEnabled(int index) {
    if (index == 1)
      return page > 0;
    if (index == 2)
      return (page + 1) * PAGE_SIZE < levels;

    return true;
  }

  private void moveSelection(int direction) {
    do {
      selectedIndex = (selectedIndex + direction + entities.size()) % entities.size();
    } while (!isEnabled(selectedIndex));
  }
}
