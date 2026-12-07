package game;

import graphics.Sprite;
import java.awt.Graphics2D;
import java.util.Objects;

public class Sensor extends RingEntity {
  private final Sprite spriteL;
  private final Sprite spriteU;
  private boolean activated;
  private boolean locked;

  public Sensor(Sprite lockSprite, Sprite unlockSprite, int slot, float zDepth) {
    super(4, slot, zDepth);
    this.spriteL = Objects.requireNonNull(lockSprite, "sprite");
    this.spriteU = Objects.requireNonNull(unlockSprite, "sprite");
    locked = true;
  }

  public Sprite getSprite() {
    return (locked ? spriteL : spriteU);
  }

  @Override
  public void render(Graphics2D g) {
    Graphics2D local = (Graphics2D) g.create();
    try {
      local.translate(getX(), getY());
      local.rotate(getRotationRadians());
      if (locked)
        spriteL.render(local);
      else
        spriteU.render(local);
    } finally {
      local.dispose();
    }
  }

  public int getPos() {
    return getSlot();
  }

  public boolean isActivated() {
    return activated;
  }

  public void setActivated(boolean activated) {
    this.activated = activated;
  }

  public void ToggleLock(boolean isLocked) {
    locked = isLocked;
    activated = !isLocked;
  }
}
