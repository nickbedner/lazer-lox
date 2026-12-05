package game;

public class WinChecker {
    private boolean megaCheck;
    //private boolean twoSideCheck;
    private int tunnelCheck;

    public WinChecker() {
        this(false, 0);
    }

    public WinChecker(boolean hasMega, int hasTunnel) {
        megaCheck = hasMega;
        tunnelCheck = hasTunnel;
    }

    // This function checks if the player has won
    public boolean checkWin(boolean[] goals, LoxNode[][] rings) {
        //CHECK FOR WIN WITHOUT TUNNELS
        if (tunnelCheck == 0){
            boolean hitGoal = false;
            boolean canMega = megaCheck;
            boolean needMega = false;
            for (int g = 0; g < goals.length; g++) {
                if (goals[g]) {
                    hitGoal = false;
                    boolean hasLaser = false;
                    for (int r = rings.length - 1; r > -1; r--) {
                        if (rings[r][g] == null || !rings[r][g].IsOn()) {
                            //System.out.println("Ring Off at first pass.
                            // break;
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
                            else if (canMega && tmp > 0 && tmp != 5) {
                                canMega = false;
                                needMega = true;
                            }
                            // Additional blocking node found, goal is blocked
                            else if (!canMega && tmp > 0 && tmp != 5) {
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
                            if (rings[r][offset] == null || !rings[r][offset].IsOn()) {
                                System.out.println("Ring Off at second pass.");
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
                                else if (canMega && tmp > 0 && tmp != 5) {
                                    canMega = false;
                                }
                                // Another blocking node was found, goal is blocked
                                else if (!canMega && tmp > 0 && tmp != 5) {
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
        }
        //CHECK INCLUDES FINDING TUNNELS
        else{
            boolean canMega = megaCheck;
            boolean needMega = false;
            //Unlike above, this is just in reference to a laser pointing to goal[g + offset]
            //As such, it is being toggled a lot if several lasers are on a single stripe.
            boolean hasLaser = false;
            int tunnelCount = 0;
            //We only need to check half the ring since a stripe checks both sides!
            for (int g = 0; g < goals.length / 2; g++) {
                //Used for the second Ring Loop
                int offset = g + 6;
                if (offset > 11)
                    offset -= 12;

                //goalHit is now complicated and replaces hasLaser.
                // -5 - Goal at g, needs laser
                // -3 - Goal at g and g+offset, both need lasers
                // -1 - Goal at g+offset, needs laser
                // 0  - No goals this stripe.
                // 1  - Goal at g+offset hit!
                // 2  - Goal at g+offset hit! Need hit at goal g (This is theoretically impossible logically)
                // 3  - Goal at g and g+offset hit!
                // 4  - Goal at g hit! Need to hit at goal g+offset
                // 5  - Goal at g hit!
                int goalHit = 0;
                if (goals[g] && goals[offset]) goalHit = -3;
                else if (goals[g]) goalHit = -5;
                else if (goals[offset]) goalHit = -1;
                
                //int dubLaser = -1;  //-1 - no doubleLaser found, 0- laser found, 1- laser found and blocked
                int tmpTunnel = 0;

                //Check nodes closest to goal ring slot.
                for (int r = rings.length - 1; r > -1; r--) {
                    //First check that there's a node here and its on.
                    if (rings[r][g] == null || !rings[r][g].IsOn() || rings[r][g].GetType() == 0) {
                        //System.out.println("Ring Off at first pass.");
                        // break;
                        continue;
                    }
                    //Check if node is a tunnel. Tunnels don't block anything and must be hit
                    else if (rings[r][g].GetType() == 5){
                        tmpTunnel++;
                        //If a laser is not yet blocked, just count the tunnels as you find them.
                        if (hasLaser){
                            tunnelCount += tmpTunnel;
                            System.out.println("(Laser already active!) Tunnels: " + tunnelCount + "/" + tunnelCheck);
                            tmpTunnel = 0;
                        }
                    //Check for double laser. Bc it fires a laser both ways, it kind of doesn't matter if
                    //it was hit.
                    }else if (rings[r][g].GetType() == 2) {
                        //dubLaser = 0;
                        if (tmpTunnel > 0) {
                            tunnelCount += tmpTunnel;
                            System.out.println("(Double Laser firing backwards!) Tunnels: " + tunnelCount + "/" + tunnelCheck);
                            tmpTunnel = 0;
                        }
                        hasLaser = true;
                        if (!needMega && goals[g] && goals[offset]) {
                            goalHit = 4;
                        }
                        else if (!needMega && goals[g]) {
                            goalHit = 5;
                        }
                    //Check for anything else. Everything else blocks lasers.
                    }else if (rings[r][g].GetType() > 0){
                        //If a goal[g] exists, and nothing has hit it yet, and 2 obstacles are blocking it
                        //the puzzle definitely is not solved.
                        if (needMega && goalHit == -5 || goalHit == -3 || (!hasLaser && tmpTunnel > 0)){
                            System.out.println("Too many obstacles @ " + g);
                            return false;
                        }

                        //If this is the first blocking node encountered this stripe, a MegaLaser may still
                        //be able to shoot through it.
                        if (canMega) {
                            canMega = false;
                            needMega = true;
                        }

                        //The goal[offset] can be hit by lasers still!
                        if (rings[r][g].GetType() > 0 || rings[r][g].GetType() < 4) hasLaser = true;
                        else hasLaser = false;
                    }
                }
                //Check nodes on opposite side of goal ring.
                for (int r = 0; r < rings.length; r++) {
                    //First check that there's a node here and its on.
                    if (rings[r][offset] == null || !rings[r][offset].IsOn() || rings[r][g].GetType() == 0) {
                        //System.out.println("Ring Off at first pass.");
                        // break;
                        continue;
                    }
                    //Check if node is a tunnel. Tunnels don't block anything and must be hit
                    else if (rings[r][offset].GetType() == 5){
                        tmpTunnel++;
                        //If a laser was found, collect the tunnels.
                        if (hasLaser){
                            tunnelCount += tmpTunnel;
                            System.out.println("(Laser already active!) Tunnels: " + tunnelCount + "/" + tunnelCheck);
                            tmpTunnel = 0;
                        }
                    //Check for double laser. Bc it fires a laser both ways, it kind of doesn't matter if
                    //it was hit.
                    }else if (rings[r][offset].GetType() == 2) {
                        //dubLaser = 0;
                        if (tmpTunnel > 0){
                            tunnelCount += tmpTunnel;
                            System.out.println("(Double Laser firing backwards!) Tunnels: " + tunnelCount + "/" + tunnelCheck);
                            tmpTunnel = 0;
                        }
                        hasLaser = true;
                        if (!needMega && goals[g] && goals[offset]) {
                            goalHit = 4;
                        }
                        else if (!needMega && goals[g]) {
                            goalHit = 5;
                        }
                    //Check for anything else. Everything else blocks lasers.
                    }else if (rings[r][offset].GetType() > 0){
                        //If a goal[g] exists, and nothing has hit it yet, and 2 obstacles are blocking it
                        //the puzzle definitely is not solved.
                        if (needMega && goalHit == -5 || goalHit == -3 || (!hasLaser && tmpTunnel > 0)){
                            System.out.println("Too many obstacles @ " + offset);
                            return false;
                        }
                        
                        //If this is the first blocking node encountered this stripe, a MegaLaser may still
                        //be able to shoot through it.
                        if (canMega) {
                            canMega = false;
                            needMega = true;
                        }

                        //The goal[offset] can be hit by lasers still!
                        if (rings[r][offset].GetType() > 0 || rings[r][offset].GetType() < 3) hasLaser = true;
                        else hasLaser = false;
                    }
                }
                if (hasLaser){
                    //tunnelCount += tmpTunnel;
                    //System.out.println("Tunnels: " + tunnelCount + "/" + tunnelCheck);
                    //tmpTunnel = 0;
                    if (goalHit == -1){
                        goalHit = 1;
                    }
                    else if (goalHit == 4) {
                        goalHit = 3;
                    }
                }
                //Check if goals were hit.
                //If the goalHit is negative, a goal was not hit.
                //If the goalHit was 2 or 4, one of two goals was hit
                //Either case, a goal miss is an instant fail.
                //(Technically a goalHit of 4 should not be possible since this condition
                // fails the level far earlier.)
                /*if (goalHit < 0 && goalHit != 1 && goalHit != 3 && goalHit != 5) {
                    System.out.println("Missed a Goal!");
                    return false;
                }*/
            }
            //Finally check if the tunnels hit matches the total number of tunnels. If one was missed,
            //the level was not beaten.
            System.out.println("All Goals Hit! Tunnels: " + tunnelCount + "/" + tunnelCheck);
            if (tunnelCount != tunnelCheck){
                return false;
            }
        }
        //If this point is reached, every goal and every tunnel (if any) was hit.
        return true;
    }
}
