package ui;

import core.InputManager;
import game.Entity;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

public class TextBox extends Entity {
  private String text;
  private final int maxLength;
  private int width;
  private int height;
  private boolean focused;
  private boolean selectAll;

  public TextBox(String text, int maxLength) {
    super(0, 0, 100.0f);
    this.text = text;
    this.maxLength = maxLength;
  }

  public void setBounds(int x, int y, int width, int height) {
    setPosition(x + width / 2.0f, y + height / 2.0f);
    this.width = width;
    this.height = height;
  }

  private Rectangle getBounds() {
    return new Rectangle(Math.round(getX() - width / 2.0f), Math.round(getY() - height / 2.0f), width, height);
  }

  public boolean contains(double x, double y) {
    return getBounds().contains(x, y);
  }

  public String getText() {
    return text;
  }

  public void setFocused(boolean focused) {
    if (this.focused != focused)
      selectAll = focused;
    this.focused = focused;
  }

  public boolean isFocused() {
    return focused;
  }

  public void handleInput(InputManager input) {
    if (!focused)
      return;

    for (char character : input.getTypedText().toCharArray()) {
      if (character == 1) {
        // Ctrl+A selects the entire field
        selectAll = true;
      } else if (character == '\b') {
        if (selectAll)
          text = "";
        else if (!text.isEmpty())
          text = text.substring(0, text.offsetByCodePoints(text.length(), -1));
        selectAll = false;
      } else if (!Character.isISOControl(character) && character != '|') {
        if (selectAll)
          text = "";
        selectAll = false;
        if (text.length() < maxLength)
          text += character;
      }
    }
  }

  @Override
  public void update(float deltaTime) {
  }

  @Override
  public void render(Graphics2D g2d) {
    Graphics2D g = (Graphics2D) g2d.create();
    Rectangle bounds = getBounds();
    g.setColor(Color.WHITE);
    g.fillRoundRect(bounds.x, bounds.y, width, height, 8, 8);
    g.setColor(focused ? new Color(40, 69, 153) : new Color(148, 174, 235));
    g.setStroke(new BasicStroke(focused ? 2f : 1f));
    g.drawRoundRect(bounds.x, bounds.y, width, height, 8, 8);
    g.clipRect(bounds.x + 5, bounds.y + 2, width - 10, height - 4);
    g.setFont(new Font("SansSerif", Font.PLAIN, 13));
    FontMetrics fm = g.getFontMetrics();
    int x = bounds.x + 5;
    if (focused)
      x -= Math.max(0, fm.stringWidth(text) - width + 12);
    int y = bounds.y + (height + fm.getAscent() - fm.getDescent()) / 2;
    if (focused && selectAll) {
      g.setColor(new Color(220, 232, 255));
      g.fillRect(x, y - fm.getAscent(), fm.stringWidth(text), fm.getHeight());
    }
    g.setColor(new Color(29, 49, 118));
    g.drawString(text, x, y);
    if (focused && !selectAll) {
      int caret = x + fm.stringWidth(text);
      g.drawLine(caret, y - fm.getAscent(), caret, y + fm.getDescent());
    }
    g.dispose();
  }
}
