# Decisions

**Harshil Gandhi**

## Twist

I added A\* pathfinding to certain enemy types so they always take the shortest path to the player, and capped how many of them can spawn to save computation, since their paths have to keep updating as the player moves.

This twist makes the game harder because the enemies always take the optimal path to the player, so I need to encode the map for A\* and rerun it for every enemy each loop, since the player keeps moving. I also need to test the pathfinding, check that it isn't too computationally expensive, and make sure the enemies actually move.

---

## Decomposition

| Step | Goal | Oracle |
|:---:|---|---|
| 1 | Player renders + arrow-key movement | run + eyes |
| 2 | Collisions (walls block the player) | test/run |
| 3 | Title screen to start the game | eyes |
| 4 | Basic enemies that greedily chase the player and can get stuck on walls + lose condition | eyes + run |
| 5 | Hazards that explode | eyes |
| 6 | Coins to collect for points, health, time, level | eyes + run |
| 7 | Victory condition (all coins collected) + restart | run |
| 8 | Levels 2 & 3 | test/run |
| 9 | Animations for the player, enemies, and pickups | eyes |
| 10 | Twist: adjust the greedy enemy to use A\* pathfinding instead (encode the map, rerun A\* each loop as the player moves) | eyes + run |
| 11 | Twist: cap how many A\* enemies spawn based on how many are already on the map, so it isn't too computationally expensive | eyes + run |

---

## Grader Tour

> **Tip:** Use **N** to skip a level if needed.

### Title Screen, Status, Win/Loss condition, Restarting

**Where to see it:** When you first run Main.java, you will start on the title screen (press Enter to continue). Once you are in the game, the health, level, and coins are shown at the top of the screen. After your health drops to 0, you will see a "You Lose" screen with a way to restart. After passing all three levels, you will see a win screen.

### Player with player controls

**Where to see it:** The knight can be moved around with the arrow keys. It faces the direction it's moving.

### Two kinds of opponents

**Where to see it:** Scorpions will spawn from the edges of the screen and chase the knight. Hazards will periodically pop up on the screen and explode.

### Three kinds of things that affect world play

**Where to see it:** There are walls in the game, coins to collect to advance, and an exit to reach once all coins are collected.

### At least three stages

**Where to see it:** There are three levels of gameplay. The level you are on is shown at the top of the screen.

### Every kind of object has a picture

**Where to see it:** Coins, walls, and hazards are drawn with Graphics2D. The player and enemies are animated with free sprites I found online.

### Player and enemy have animations

**Where to see it:** The player is animated as a knight with a 7-frame walking sequence. The enemies (scorpions) are animated with a 4-frame walking sequence.

### At least 10 JUnit tests

**Where to see it:** The GameTest.java file has 10 JUnit tests that all pass. The last 3 are focused on my twist of having enemies with A\* pathfinding.

### Twist: A\* pathfinding in enemies and enemies are capped

**Where to see it:** In the code, you can find AStar.java, an A\* algorithm that the enemies use to pathfind to the player. You can also play the game and see that enemies constantly take the best path to the player. I have also capped the number of enemies that spawn to prevent too much computation.

---

## Entries

For each entry, I used architect mode to plan, and then approved the plan for coding if I believed it was good.

### Entry 1: Basic Movement

**Prompt:**

> "I want to create an RPG style game in Java. I have uploaded the barebones.
> Use the provided barebones to create a square that moves around the screen with arrows keys."

**Result:** **ACCEPTED**: Created a white square on a green screen, movable with the arrow keys. The movement was fluid in VS Code, but when I tested it in Ed, it was a little bit more choppy.

**Verified by:** I ran Main.java and used the arrow keys to move the square around. It worked.

**Went wrong:** N/A

### Entry 2: Walls + Collisions

**Prompt:**

> "I have a 2D game where the player moves with the arrow keys.
> I want to add walls the player can't walk through. Plan how to do this and keep the walls easy to turn into a grid for A* later."

**Result:** **ACCEPTED**: Added a set of walls on the screen. After testing, I saw that the player cannot go through the walls.

**Verified by:** I ran Main.java and used the arrow keys to collide the square with the walls. The player couldn't go through walls.

**Went wrong:** N/A

### Entry 3: Greedy Enemies

**Prompt:**

> "I have a 2D RPG game with a player, walls, and splash screen.
> I want to add enemies (red squares) that periodically spawn from the edges and greedily
> try to get to the player."

**Result:** **REJECTED**: The diff made enemies spawn too quickly.

**Verified by:** Ran java Main.java; the enemies spawned too quickly and moved fast.

**Reprompted:**

> "Don't spawn enemies so quickly and make them smaller"

**Second diff:** **ACCEPTED**: The enemies were smaller and slower. Each enemy seemed to follow a greedy approach to finding the player. I could tell because sometimes an enemy got stuck in a nook in the wall and couldn't leave efficiently.

**Verified by:** Ran java Main.java; the enemies spawned more slowly and were smaller, and I could tell there was a greedy algorithm in use.

**Went wrong:** The enemy logic was correct, but I wasn't specific enough about what I wanted my enemies to do. Therefore, they ended up being too fast and too many for the game to work.

### Entry 4: Exploding enemies

**Prompt:**

> "I'm building a 2D RPG. Right now it has one enemy type, which follows the player.
> I want to add a second type which is a hazard that spawns on the map, blinks on and off a few times, and then explodes into spikes that fly out in 8 directions.
> Each spike keeps going until it hits a wall or times out.
> Plan out how you would build this."

**Result:** **ACCEPTED**: The diff added hazards that randomly spawn on the map and explode. These hazards send out spikes in 8 directions, and these spikes despawn after a certain time or if they hit a wall or the player.

**Verified by:** Ran java Main.java and visually saw the hazards randomly spawn and explode on the map.

**Went wrong:** N/A

### Entry 5: Adding coins and health

**Prompt:**

> "I'm building a 2D RPG and want to add two features:
>
> 1. Coins: Place coins around the map that the player can collect. All coins should exist from the start of the game. Don't spawn new ones later.
> 2. Health: The player loses health when an enemy touches them, and keeps losing health for as long as the enemy stays in contact.
>
> On screen, show the player's health as both a bar and a number, and show how many coins they've collected."

**Result:** **REJECTED**: This diff showed that coins could be spawned in impossible locations (within a closed-off section of wall).

**Reprompted:**

> "The coins can be spawned in areas the player can't reach and also the health decreases super quick, make it ticks of decreasing health for the moving enemies."

**Result:** **ACCEPTED**: All coins were reachable by the player, and as the player moved over them, they were collected. The player also now has a health bar that decreases as an enemy contacts it.

**Verified by:** Ran java Main.java and visually saw the coins. Also, moved the player to enemies and saw that the health decreased.

**Went wrong:** Qwen wrote code to spawn coins in places that couldn't be reached.

### Entry 6: Adding Levels

**Prompt:**

> "I'm building a 2D RPG and want to add 3 levels.
> To complete a level, the player has to collect all the coins and then reach the exit, which is somewhere along the edge of the map.
> Each level should be harder than the one before where enemies spawn more quickly, and there are more hazards and more obstacles."

**Result:** **ACCEPTED**: Qwen thought a lot about this prompt. First, it architected the levels and then created a temporary flood fill to ensure all levels were passable and coins were reachable.

**Verified by:** Ran Main.java and visually played through all three levels.

**Went wrong:** Small formatting issues, but I was able to fix them with a couple more follow-ups.

### Entry 7: Adding A\* to enemies

**Prompt:**

> "Right now the enemies use a greedy approach to navigate to the players, implement A* pathfinding instead where the target is the player.
> This should constantly update as the player moves."

**Result:** **ACCEPTED**: Qwen was fairly quick at implementing A\*, and it made a big difference in the difficulty of gameplay. It was able to quickly implement A\* because the map was already set up as a 2D array.

**Verified by:** Ran Main.java and saw the enemies were much more efficient in getting to the player. Also, looked at the code to ensure A\* was being used.

**Went wrong:** N/A
