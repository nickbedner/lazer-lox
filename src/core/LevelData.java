package core;

import java.util.Objects;

public final class LevelData {
  private final String name;
  private final String author;
  private final String goals;
  private final String ring1;
  private final String ring2;
  private final String ring3;
  private final String flags;

  public LevelData(String name, String author, String goals, String ring1, String ring2, String ring3, String flags) {
    checkText(name, "Level name");
    checkText(author, "Author");

    this.name = name;
    this.author = author;
    this.goals = pad(goals, "[01]{1,12}");
    this.ring1 = pad(ring1, "[0-6]{1,12}");
    this.ring2 = pad(ring2, "[0-6]{1,12}");
    this.ring3 = pad(ring3, "[0-6]{1,12}");
    if (flags == null || !flags.matches("[01]{2}"))
      throw new IllegalArgumentException("Invalid level flags.");
    this.flags = flags;
  }

  public String name() {
    return name;
  }

  public String author() {
    return author;
  }

  public String goals() {
    return goals;
  }

  public String ring1() {
    return ring1;
  }

  public String ring2() {
    return ring2;
  }

  public String ring3() {
    return ring3;
  }

  public String flags() {
    return flags;
  }

  public static LevelData parse(String line) {
    String[] parts = Objects.requireNonNull(line).stripTrailing().split("\\|", -1);
    if (parts.length != 7)
      throw new IllegalArgumentException("Expected seven level fields.");

    return new LevelData(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5], parts[6]);
  }

  public static LevelData parseNetwork(String line) {
    // Downloaded levels must contain all 12 slots per ring
    String[] parts = line.stripTrailing().split("\\|", -1);
    if (parts.length != 7 || parts[2].length() != 12 || parts[3].length() != 12
        || parts[4].length() != 12 || parts[5].length() != 12)
      throw new IllegalArgumentException("Server returned invalid ring lengths.");

    return parse(line);
  }

  public String encode() {
    return String.join("|", name, author, goals, ring1, ring2, ring3, flags);
  }

  public void requirePlayable() {
    String nodes = ring1 + ring2 + ring3;
    if (!goals.contains("1"))
      throw new IllegalArgumentException("Place at least one goal on the outer guide.");
    if (!nodes.matches(".*[123].*"))
      throw new IllegalArgumentException("Place at least one laser.");
    if (nodes.contains("6") || flags.charAt(1) == '1')
      throw new IllegalArgumentException("Portals and ring carrying are not implemented in gameplay.");
  }

  private static void checkText(String text, String label) {
    if (text == null || text.isBlank() || text.length() > 32 || text.indexOf('|') >= 0
        || text.codePoints().anyMatch(Character::isISOControl))
      throw new IllegalArgumentException(label + " must contain 1-32 characters, without pipes or control characters.");
  }

  private static String pad(String text, String pattern) {
    if (text == null || !text.matches(pattern))
      throw new IllegalArgumentException("Invalid ring data.");
    return text + "0".repeat(12 - text.length());
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj)
      return true;
    if (!(obj instanceof LevelData))
      return false;

    LevelData data = (LevelData) obj;
    return name.equals(data.name) && author.equals(data.author) && goals.equals(data.goals)
        && ring1.equals(data.ring1) && ring2.equals(data.ring2) && ring3.equals(data.ring3) && flags.equals(data.flags);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, author, goals, ring1, ring2, ring3, flags);
  }

  @Override
  public String toString() {
    return "LevelData[name=" + name + ", author=" + author + ", goals=" + goals + ", ring1=" + ring1
        + ", ring2=" + ring2 + ", ring3=" + ring3 + ", flags=" + flags + "]";
  }
}
