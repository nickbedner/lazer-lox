package game;

//import java.awt.BasicStroke;
//import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
//import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class LaserBeam extends Entity {
  private static final float MAX_DISTANCE = 10000f;
  private static final float COLLISION_RADIUS = 16f;
  private static final int UNBLOCKED_BEAM_LENGTH = 1000;

  // Laser appearance
  private static final int SPRITE_SIZE = 20;
  private static final int END_HIT_OVERLAP = 12;

  private final Laser source;
  private final BufferedImage redBodyTexture;
  private final BufferedImage redEndTexture;
  private final BufferedImage greenBodyTexture;
  private final BufferedImage greenEndTexture;

  private float endX;
  private float endY;
  private RingEntity hitEntity;
  private boolean flipped;

  public LaserBeam(Laser source, boolean flip, BufferedImage redBodyTexture, BufferedImage redEndTexture,
      BufferedImage greenBodyTexture, BufferedImage greenEndTexture) {
    super(source.getX(), source.getY(), 0.5f);
    this.source = source;
    this.flipped = flip;
    this.redBodyTexture = redBodyTexture;
    this.redEndTexture = redEndTexture;
    this.greenBodyTexture = greenBodyTexture;
    this.greenEndTexture = greenEndTexture;
  }

  @Override
  public void update(float deltaTime) {
  }

  @Override
  public void render(Graphics2D g2d) {
    if (!source.IsOn())
      return;

    double angle = source.getRotationRadians() + Math.PI / 2;
    if (flipped)
      angle = source.getRotationRadians() + 3 * Math.PI / 2;
    boolean hit = hitEntity != null;

    // Green when hitting a goal sensor, red otherwise
    boolean hitGoal = hitEntity instanceof Sensor;
    BufferedImage bodyTexture = hitGoal ? greenBodyTexture : redBodyTexture;
    BufferedImage endTexture = hitGoal ? greenEndTexture : redEndTexture;

    // If no collision extend far beyond the visible window because GameState will
    // clip the beam at the window border
    int length = hit
        ? Math.round((float) Math.hypot(endX - getX(), endY - getY()))
        : UNBLOCKED_BEAM_LENGTH;

    if (length <= 0)
      return;

    Graphics2D g = (Graphics2D) g2d.create();

    try {
      g.translate(getX(), getY());
      g.rotate(angle);

      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

      if (bodyTexture != null && endTexture != null) {
        int endWidth = Math.min(SPRITE_SIZE, length);
        int bodyWidth = hit ? Math.max(0, length - endWidth + END_HIT_OVERLAP) : length;

        // Draw the laser beam
        g.drawImage(bodyTexture, 0, -SPRITE_SIZE / 2, bodyWidth + END_HIT_OVERLAP, SPRITE_SIZE, null);

        // Only draw laser end when an entity is hit
        if (hit) {
          g.drawImage(endTexture, bodyWidth, -SPRITE_SIZE / 2, bodyWidth + endWidth, SPRITE_SIZE / 2,
              endTexture.getWidth(), 0, 0, endTexture.getHeight(), null);
        }
      }
    } finally {
      g.dispose();
    }
  }

  // Ray-circle intersection algorithm, basically check if an entity was hit
  // first, then check on a circle where specifically the entity was hit
  public void recalculateCollision(List<Entity> entities) {
    double angle = source.getRotationRadians() + Math.PI / 2;
    if (flipped)
      angle = source.getRotationRadians() + 3 * Math.PI / 2;

    // Laser slope
    float dx = (float) Math.cos(angle);
    float dy = (float) Math.sin(angle);

    setPosition(source.getX(), source.getY());

    float startX = getX();
    float startY = getY();
    float closest = MAX_DISTANCE;
    float secondClosest = MAX_DISTANCE;
    RingEntity secondHit = null;

    hitEntity = null;

    if (!source.IsOn())
      return;

    Map<Blocker, Float> tunnels = new HashMap<>();

    // Loop through and find viable entities
    for (Entity entity : entities) {
      if (entity == source || !(entity instanceof RingEntity)
          || (entity instanceof LoxNode && (!((LoxNode) entity).IsOn())))
        continue;

      RingEntity target = (RingEntity) entity;

      float ox = target.getX() - startX;
      float oy = target.getY() - startY;

      // Dot product to check if laser is within perpendicular distance of margin to
      // consider a hit
      float projection = ox * dx + oy * dy;
      float distanceSquared = ox * ox + oy * oy - projection * projection;
      float radiusSquared = COLLISION_RADIUS * COLLISION_RADIUS;

      if (distanceSquared > radiusSquared)
        continue;

      // If there's a hit now we calculate a small offset based on a circle
      float offset = (float) Math.sqrt(Math.max(0f, radiusSquared - distanceSquared));

      float hitDistance = projection - offset;

      if (hitDistance < 0)
        hitDistance = projection + offset;

      if (hitDistance >= 0 && hitDistance < MAX_DISTANCE) {
        if (entity instanceof LoxNode && ((LoxNode) entity).GetType() == 5) {
          tunnels.put((Blocker) entity, hitDistance);
        } else if (!(entity instanceof LoxNode) || ((LoxNode) entity).GetType() > 0) {
          if (hitDistance < closest) {
            secondClosest = closest;
            secondHit = hitEntity;
            closest = hitDistance;
            hitEntity = target;
          } else if (hitDistance < secondClosest) {
            secondClosest = hitDistance;
            secondHit = target;
          }
        }
      }
    }

    // Mega lasers can pass through one blocking node. Can be a blocker. Can be another laser emitter.
    if (source.GetType() == 3 && hitEntity instanceof LoxNode
        && ((LoxNode) hitEntity).GetType() != 5) {
      closest = secondClosest;
      hitEntity = secondHit;
    }

    for (Map.Entry<Blocker, Float> tunnel : tunnels.entrySet()) {
      if (tunnel.getValue() < closest)
        tunnel.getKey().ToggleSprite(true);
    }

    endX = startX + dx * closest;
    endY = startY + dy * closest;

    if (hitEntity instanceof Sensor) {
      ((Sensor) hitEntity).ToggleLock(false);
    }
  }
}