package core;

import java.awt.Point;
import java.awt.event.KeyEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.github.strikerx3.jxinput.XInputAxes;
import com.github.strikerx3.jxinput.XInputButtons;
import com.github.strikerx3.jxinput.XInputComponents;
import com.github.strikerx3.jxinput.XInputDevice;
import com.github.strikerx3.jxinput.exceptions.XInputNotLoadedException;

public class InputManager {
  private final StringBuilder typedText = new StringBuilder();
  private final Set<Integer> held = new HashSet<>();
  private final Set<Integer> pressed = new HashSet<>();
  private final Set<Integer> released = new HashSet<>();

  private final Set<Integer> controllerHeld = new HashSet<>();
  private final Set<Integer> controllerPressed = new HashSet<>();
  private final Set<Integer> controllerReleased = new HashSet<>();
  private final XInputDevice controller;
  private final Set<Integer> mouseHeld = new HashSet<>();
  private final Set<Integer> mousePressed = new HashSet<>();
  private final Set<Integer> mouseReleased = new HashSet<>();
  private final Map<Integer, Point> mousePressPositions = new HashMap<>();
  private final Map<Integer, Point> mouseReleasePositions = new HashMap<>();
  private int mouseX = -1;
  private int mouseY = -1;
  private boolean mouseMovedThisFrame = false;

  public InputManager() {
    XInputDevice device = null;

    boolean isWindows = System.getProperty("os.name")
        .toLowerCase(java.util.Locale.ROOT)
        .startsWith("windows");

    if (isWindows) {
      try {
        if (XInputDevice.isAvailable()) {
          device = XInputDevice.getDeviceFor(0);
        }
      } catch (XInputNotLoadedException | LinkageError e) {
        System.err.println("Controller unavailable: " + e.getMessage());
      }
    }

    controller = device;
  }

  public void keyTyped(char character) {
    typedText.append(character);
  }

  public String getTypedText() {
    return typedText.toString();
  }

  public void keyPressed(int keyCode) {
    if (held.add(keyCode))
      pressed.add(keyCode);
  }

  public void keyReleased(int keyCode) {
    if (held.remove(keyCode))
      released.add(keyCode);
  }

  public boolean isDown(int keyCode) {
    return held.contains(keyCode) || controllerHeld.contains(keyCode);
  }

  public boolean wasPressed(int keyCode) {
    return pressed.contains(keyCode) || controllerPressed.contains(keyCode);
  }

  public boolean wasReleased(int keyCode) {
    return released.contains(keyCode) || controllerReleased.contains(keyCode);
  }

  public void pollController() {
    if (controller == null || !controller.poll()) {
      controllerReleased.addAll(controllerHeld);
      controllerHeld.clear();
      return;
    }

    XInputComponents components = controller.getComponents();
    XInputButtons buttons = components.getButtons();
    XInputAxes stick = components.getAxes();

    setControllerKey(KeyEvent.VK_UP, buttons.up || stick.ly > 0.6f);
    setControllerKey(KeyEvent.VK_DOWN, buttons.down || stick.ly < -0.6f);
    setControllerKey(KeyEvent.VK_LEFT, buttons.left || buttons.lShoulder || stick.lx < -0.6f);
    setControllerKey(KeyEvent.VK_RIGHT, buttons.right || buttons.rShoulder || stick.lx > 0.6f);
    setControllerKey(KeyEvent.VK_ENTER, buttons.a || buttons.start);
    setControllerKey(KeyEvent.VK_SPACE, buttons.a || buttons.x);
    setControllerKey(KeyEvent.VK_ESCAPE, buttons.b || buttons.back);
  }

  private void setControllerKey(int key, boolean down) {
    if (down) {
      if (controllerHeld.add(key))
        controllerPressed.add(key);
    } else if (controllerHeld.remove(key))
      controllerReleased.add(key);
  }

  public void mouseMoved(int x, int y) {
    if (mouseX != x || mouseY != y)
      mouseMovedThisFrame = true;

    mouseX = x;
    mouseY = y;
  }

  public void mouseExited() {
    mouseMoved(-1, -1);
  }

  public void mousePressed(int button, int x, int y) {
    mouseMoved(x, y);
    if (mouseHeld.add(button)) {
      mousePressed.add(button);
      mousePressPositions.put(button, new Point(x, y));
    }
  }

  public void mouseReleased(int button, int x, int y) {
    mouseMoved(x, y);
    if (mouseHeld.remove(button)) {
      mouseReleased.add(button);
      mouseReleasePositions.put(button, new Point(x, y));
    }
  }

  public int getMouseX() {
    return mouseX;
  }

  public int getMouseY() {
    return mouseY;
  }

  public boolean wasMouseMoved() {
    return mouseMovedThisFrame;
  }

  public boolean isMouseDown(int button) {
    return mouseHeld.contains(button);
  }

  public boolean wasMousePressed(int button) {
    return mousePressed.contains(button);
  }

  public boolean wasMouseReleased(int button) {
    return mouseReleased.contains(button);
  }

  public int getMousePressX(int button) {
    Point point = mousePressPositions.get(button);
    return point == null ? -1 : point.x;
  }

  public int getMousePressY(int button) {
    Point point = mousePressPositions.get(button);
    return point == null ? -1 : point.y;
  }

  public int getMouseReleaseX(int button) {
    Point point = mouseReleasePositions.get(button);
    return point == null ? -1 : point.x;
  }

  public int getMouseReleaseY(int button) {
    Point point = mouseReleasePositions.get(button);
    return point == null ? -1 : point.y;
  }

  public void endFrame() {
    clearTransitions();
  }

  public void clearTransitions() {
    typedText.setLength(0);
    pressed.clear();
    released.clear();
    controllerPressed.clear();
    controllerReleased.clear();
    mousePressed.clear();
    mouseReleased.clear();
    mouseMovedThisFrame = false;
  }

  public void reset() {
    held.clear();
    controllerHeld.clear();
    mouseHeld.clear();
    mousePressPositions.clear();
    mouseReleasePositions.clear();
    mouseExited();
    clearTransitions();
  }
}
