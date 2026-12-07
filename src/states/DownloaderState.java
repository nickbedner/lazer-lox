package states;

import laserlox.App;
import core.InputManager;
import core.LevelService;
import core.State;
import ui.Button;
import graphics.backGround;

import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import java.util.concurrent.CompletableFuture;

public class DownloaderState implements State {
  private static final int BUTTON_WIDTH = 220;
  private static final int BUTTON_HEIGHT = 50;
  private static final int BUTTON_GAP = 5;

  private final App app;
  private final List<Button> buttons = new ArrayList<>();
  private final LevelService service = new LevelService();
  private List<LevelService.Summary> rows = List.of();
  private int page = 0;
  private int selectedIndex = 0;
  private backGround bg;

  private boolean busy = false;
  private boolean hasNextPage = false;

  public DownloaderState(App app) {
    bg = new backGround(app.getWidth(), app.getHeight());
    this.app = app;
    buttons.add(new Button("Return", () -> app.changeState(new BoDState(app))));
    buttons.add(new Button("Prev Page", () -> fetch(page - 1)));
    buttons.add(new Button("Next Page", () -> fetch(page + 1)));
    fetch(page);
  }

  private boolean isEnabled(int index) {
    if (index == 0)
      return true;
    if (busy)
      return false;
    if (index == 1)
      return page > 0;
    if (index == 2)
      return hasNextPage;
    return true;
  }

  private void updateButtons() {
    for (int i = 0; i < buttons.size(); i++)
      buttons.get(i).setEnabled(isEnabled(i));
    if (!isEnabled(selectedIndex))
      selectedIndex = 0;
  }

  private void moveSelection(int direction) {
    do {
      selectedIndex = (selectedIndex + direction + buttons.size()) % buttons.size();
    } while (!isEnabled(selectedIndex));
  }

  @Override
  public void update(float deltaTime, InputManager input) {
    bg.update(deltaTime);
    layoutButtons();
    updateButtons();
    for (Button button : buttons)
      button.update(deltaTime);

    if (input.wasPressed(KeyEvent.VK_ESCAPE)) {
      app.changeState(new BoDState(app));
      return;
    }

    if (input.wasPressed(KeyEvent.VK_UP))
      moveSelection(-1);
    if (input.wasPressed(KeyEvent.VK_DOWN))
      moveSelection(1);

    if (input.wasMouseMoved()) {
      for (int i = 0; i < buttons.size(); i++) {
        if (buttons.get(i).isHovered(input)) {
          selectedIndex = i;
          break;
        }
      }
    }

    for (int i = 0; i < buttons.size(); i++) {
      if (buttons.get(i).wasClicked(input)) {
        selectedIndex = i;
        buttons.get(i).activate();
        return;
      }
    }

    if (input.wasPressed(KeyEvent.VK_ENTER) || input.wasPressed(KeyEvent.VK_SPACE))
      buttons.get(selectedIndex).activate();
  }

  @Override
  public void render(Graphics2D g) {
    int width = app.getWidth();
    int height = app.getHeight();
    bg.render(g, width, height);

    layoutButtons();
    updateButtons();

    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setColor(Color.WHITE);
    g.setFont(new Font("SansSerif", Font.BOLD, 48));
    drawCentered(g, "Level Downloader", 100);

    g.setFont(new Font("SansSerif", Font.BOLD, 16));
    drawCentered(g, "Page " + (page + 1), height - 20);

    int left = 20;
    int authorX = width * 3 / 5;
    g.setFont(new Font("SansSerif", Font.BOLD, 16));
    g.drawString("Level Name", left + 12, 130);
    g.drawString("Author", authorX, 130);

    // Update state of buttons using input manager
    InputManager input = app.getInputManager();
    for (int i = 0; i < buttons.size(); i++) {
      Button button = buttons.get(i);
      boolean selected = i == selectedIndex;
      boolean hovered = button.isHovered(input);
      button.setVisualState(selected, hovered);
      button.render(g);

      if (i >= 3) {
        LevelService.Summary row = rows.get(i - 3);
        g.setColor(!isEnabled(i) ? new Color(124, 134, 149)
            : (selected || hovered) ? new Color(29, 49, 118) : Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        FontMetrics fm = g.getFontMetrics();
        int y = Math.round(button.getY()) + (fm.getAscent() - fm.getDescent()) / 2;
        g.drawString(shorten(g, row.name(), authorX - left - 24), left + 12, y);
        g.drawString(shorten(g, row.author(), width - authorX - 32), authorX, y);
      }
    }
  }

  private void layoutButtons() {
    int width = app.getWidth();
    int height = app.getHeight();
    int rowHeight = Math.max(1, Math.min(BUTTON_HEIGHT,
        (height - BUTTON_HEIGHT - 1 - 140 - BUTTON_GAP * LevelService.PAGE_SIZE) / LevelService.PAGE_SIZE));
    buttons.get(0).setBounds(1, 1, BUTTON_WIDTH, BUTTON_HEIGHT);
    buttons.get(1).setBounds(1, height - BUTTON_HEIGHT - 1, BUTTON_WIDTH, BUTTON_HEIGHT);
    buttons.get(2).setBounds(width - BUTTON_WIDTH - 1, height - BUTTON_HEIGHT - 1, BUTTON_WIDTH, BUTTON_HEIGHT);
    for (int i = 3; i < buttons.size(); i++)
      buttons.get(i).setBounds(20, 140 + (i - 3) * (rowHeight + BUTTON_GAP), width - 40, rowHeight);
  }

  private void fetch(int target) {
    if (busy || target < 0)
      return;

    busy = true;
    try {
      record PageResult(List<LevelService.Summary> rows, boolean hasNext) {
      }

      service.list(target).thenCompose(list -> {
        if (list.size() < LevelService.PAGE_SIZE)
          return CompletableFuture.completedFuture(new PageResult(list, false));

        // Check if the next page actually contains levels
        return service.list(target + 1).handle((next, error) -> new PageResult(list, error != null || !next.isEmpty()));

      }).whenComplete((result, error) -> SwingUtilities.invokeLater(() -> {
        busy = false;
        if (app.getCurrentState() != this)
          return;
        if (error != null) {
          System.err.println("Could not load levels: " + error.getMessage());
          return;
        }

        List<LevelService.Summary> list = result.rows();

        if (list.isEmpty() && target > page) {
          hasNextPage = false;
          return;
        }

        rows = list;
        page = target;
        hasNextPage = result.hasNext();
        buttons.subList(3, buttons.size()).clear();
        for (LevelService.Summary row : rows)
          buttons.add(new Button("", () -> play(row.id())));
        selectedIndex = 0;
      }));
    } catch (Exception e) {
      busy = false;
      System.err.println("Could not load levels: " + e.getMessage());
    }

  }

  private void play(int id) {
    if (busy)
      return;

    busy = true;
    try {
      service.download(id).whenComplete((data, error) -> SwingUtilities.invokeLater(() -> {
        busy = false;
        if (app.getCurrentState() != this)
          return;
        if (error != null) {
          System.err.println("Could not download level: " + error.getMessage());
          return;
        }

        try {
          app.changeState(new GameState(app, data));
        } catch (Exception e) {
          System.err.println("Could not play level: " + e.getMessage());
        }
      }));
    } catch (Exception e) {
      busy = false;
      System.err.println("Could not download level: " + e.getMessage());
    }
  }

  private void drawCentered(Graphics2D g, String text, int y) {
    FontMetrics fm = g.getFontMetrics();
    g.drawString(text, (app.getWidth() - fm.stringWidth(text)) / 2, y);
  }

  private String shorten(Graphics2D g, String text, int max) {
    if (g.getFontMetrics().stringWidth(text) <= max)
      return text;
    while (text.length() > 0 && g.getFontMetrics().stringWidth(text + "...") > max)
      text = text.substring(0, text.length() - 1);
    return text + "...";
  }
}
