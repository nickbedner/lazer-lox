package game;

import java.util.List;

public class WinChecker {
    private boolean megaCheck;
    // private boolean twoSideCheck;
    private int tunnelCheck;

    public WinChecker() {
        this(false, 0);
    }

    public WinChecker(boolean hasMega, int hasTunnel) {
        megaCheck = hasMega;
        tunnelCheck = hasTunnel;
    }

    // This function checks if the player has won
    public boolean checkWin(boolean[] goals, LoxNode[][] rings, List<Entity> entities) {
        for (int g = 0; g < goals.length; g++) {
            boolean hitGoal = false;
            boolean canMega = megaCheck;
            boolean needMega = false;
            boolean hasLaser = false;
            if (goals[g]) {
                for (int r = rings.length - 1; r > -1; r--) {
                    if (rings[r][g] == null || !rings[r][g].IsOn() || rings[r][g].GetType() == 0) {
                        // System.out.println("Ring Off at first pass.
                        // break;
                        continue;
                    } else if (rings[r][g].GetType() > 0) {
                        int tmp = rings[r][g].GetType();
                        // Double-sided laser with nothing blocking it
                        if (!needMega && tmp == 2) {
                            System.out.println("Double-Sided Laser found at goal " + g + ", goal is hit.");
                            hasLaser = true;
                            hitGoal = true;
                            break;
                        }
                        // First blocking node found
                        else if (canMega && tmp == 4) {
                            canMega = false;
                            needMega = true;
                        }
                        // Additional blocking node found, goal is blocked
                        else if (tmp > 0 && tmp != 5) {
                            System.out.println("Too many obstacles at goal " + g + ", goal is blocked.");
                            needMega = false;
                            return false;
                        }
                    }
                }
                if (!hasLaser) {
                    for (int r = 0; r < rings.length; r++) {
                        // Checking nodes on the opposite side of the same ring as the goal.
                        int offset = g + 6;
                        if (offset > 11)
                            offset -= 12;
                        if (rings[r][offset] == null || !rings[r][offset].IsOn()
                                || rings[r][offset].GetType() == 0) {
                            continue;
                            // break;
                        } else if (rings[r][offset].GetType() > 0) {
                            int tmp = rings[r][offset].GetType();
                            if (!hasLaser && tmp < 4) {
                                // Laser found with nothing blocking it
                                if (!needMega) {
                                    System.out.println("Laser found at goal " + g + ", goal is hit.");
                                    hasLaser = true;
                                    hitGoal = true;
                                    break;
                                }
                                // There is one blocking node between this mega laser and the goal
                                else if (tmp == 3) {
                                    System.out.println("Mega Laser found at goal " + g + ", goal is hit.");
                                    hasLaser = true;
                                    needMega = false;
                                    hitGoal = true;
                                    break;
                                }
                                // there is one blocking node between this laser and the goal
                                else {
                                    System.out.println("Too many obstacles at goal " + g + ", goal is blocked.");
                                    needMega = false;
                                    return false;
                                }
                            }
                            // The first blocking node was hit. We now need the laser to be a mega laser
                            else if (canMega && tmp == 4) {
                                canMega = false;
                                needMega = true;
                            }
                            // Another blocking node was found, goal is blocked
                            else if (tmp > 0 && tmp != 5) {
                                System.out.println("Too many obstacles at goal " + g + ", goal is blocked.");
                                needMega = false;
                                return false;
                            }
                        }
                    }
                }
                if (g < goals.length && !hitGoal) {
                    System.out.println("No laser found at goal " + g + ".");
                    return false;
                }
            }
        }

        // Check if all tunnels have been hit
        for (Entity entity : entities) {
            if (entity instanceof Blocker && ((Blocker) entity).GetType() == 5) {
                //If a tunnel is ON and not open, lose immediately.
                if (((LoxNode) entity).IsOn() && !((Blocker) entity).isOpen())
                    return false;
            }
        }

        // If this point is reached, every goal and every tunnel (if any) was hit.
        return true;
    }
}
