Harshil Gandhi
I added A* pathfinding on certain types of enemies so that they would always take 
the shortest path to the player.

This twist makes the game harder because the enemies always take the optimal path to the player, so I need to encode the map for A* and 
rerun it for every enemy each loop, since the player keeps moving. 
I also need to test the pathfinding, check it isn't too computationally expensive, and make sure the enemies actually move.

Decompsition
Step 1: Player renders + arrow-key movement
Oracle: run + eyes

Step 2: Collisions (walls block the player)
Oracle: test/run

Step 3: Title screen to start the game
Oracle: eyes

Step 4: Basic enemies that greedily chase the player and 
can get stuck on walls + lose condition
Oracle: eyes + run

Step 5: Hazards that explode
Oracle: eyes

Step 6: Coins to collect for points, health, time, level
Oracle: eyes + run

Step 7: Victory condition (all coins collected) + restart
Oracle: run

Step 8: Levels 2 & 3
Oracle: test/run

Step 9: Animations for the player, enemies, and pickups
Oracle: eyes

Step 10: Twist: adjust the greedy enemy to use A\* pathfinding instead
(encode the map, rerun A\* each loop as the player moves)
Oracle: eyes + run

Step 11: Twist: cap how many A\* enemies spawn based on how many are 
already on the map, so it isn't too computationally expensive
Oracle: eyes + run

For each entry, I used architect mode to plan 
and then approve the plan for coding I believe its good.

Entry 1: Basic Movement
Prompt: "I want to create an RPG style game in Java. I have uploaded the barebones. 
Use the provided barebones to create a square that moves around the screen with arrows keys."
Result: ACCEPTED: Created a white square on green screen movable with Arrow keys. The movement was fluid in vscode, 
but when I tested it in Ed, it was a little bit more chopppy.
Verified by: I ran Main.java and used the arrows keys to move the square around. It worked.
Went wrong: N/A

Entry 2: Walls + Collisions
Prompt: I have a 2D game where the player moves with the arrow keys. 
I want to add walls the player can't walk through. 
Plan how to do this and keep the walls easy to turn into a grid for A* later.
Result: ACCEPTED: Added a set of walls on the screen. After testing, I see that the player cannot go
through the walls.
Verified by: I ran Main.java and used the arrows keys to collide the square and walls. 
The player couldn't go through walls.
Went wrong: N/A

Entry 3: Greedy Enemies:
Prompt: I have a 2D RPG game with a player, walls, and splash screen. 
I want to add enemies (red squares) that periodically spawn from the edges and greedily 
try to get to the player
Result: REJECTED: the diff added enemies spawning too quickly. 
Verified by: ran java Main.java, the enemies spawned too quick and moved fast.
Reprompted: Don't spawn enemies so quickly and make them smaller
Second diff: ACCEPTED: The enemies were smaller and slower. Each enemy seemed to follow a greedy approach to finding the player.
I could tell because sometimes the enemy got stuck in a nook in the wall and couldn't leave efficiently.
Verified by: ran java Main.java, the enemies spwaned slower, smaller, and I could tell there was a greedy algorithm in use.
Went Wrong: The enemy logic was correct, but I wasn't specific enough in what I wanted my enemies to do.
Therefore, they ended up being too fast and too many for the game to work.

Entry 4: Exploding enemies
Prompt: I'm building a 2D RPG. Right now it has one enemy type, which follows the player. 
I want to add a second type: a hazard that spawns on the map, blinks on and off a few times, and then explodes into spikes that fly out in 8 directions. 
Each spike keeps going until it hits a wall or times out. 
Plan out how you would build this.
Result: ACCEPTED: The diff added hazards that random spawn on the map and explode. These hazards send out spikes
in 8 directions and these spikes despawn after a certain time, or if they hit a wall or player.
Verified by: ran java Main.java, visually saw the hazards randomly spawn and explode on the map.
Went Wrong: N/A

Entry 5: Adding coins and health
Prompt: I'm building a 2D RPG and want to add two features:

1. Coins: Place coins around the map that the player can collect. All coins should exist from the start of the game. Don't spawn new ones later.
2. Health: The player loses health when an enemy touches them, and keeps losing health for as long as the enemy stays in contact.

On screen, show the player's health as both a bar and a number, and show how many coins they've collected.
Result: REJECTED: this diff shows that coins can be spawned in impossible locations (within a closed off section of wall)
Reprompted: The coins can be spawned in areas the player can't reach and also the health decreases super quick, make it ticks of decreasing health for the moving enemies.
Result: ACCEPTED: Coins were all reachable by the player and as the player moved over them, they were collected.
The player also now has a health bar that decreases as the enemy contacts it.
Verified by: ran java Main.java and visually saw the coins. Also, moved the player 
to enemies and saw that their health decreased.
Went wrong: Qwen wrote code to spawn coins in places that coulnd't be reached.

Entry 6: Adding Levels
Prompt: I'm building a 2D RPG and want to add 3 levels. 
To complete a level, the player has to collect all the coins and then reach the exit, which is somewhere along the edge of the map. 
Each level should be harder than the one before where enemies spawn more quickly, and there are more hazards and more obstacles.
Result: ACCEPTED: Qwen thought a lot about this prompt. Firstly, it architected
the levels and then created a temporary flood fill to ensure all levels were passable and coins were reachable.
Verified by: ran Main.java and visually played through all three levels.
Went wrong: small formatting issues, but I was able to fix it with a couple more follow ups.

Entry 7: Adding A* to enemies
Prompt: Right now the enemies use a greedy approach to navigate to the players, implement A* pathfinding instead where the target is the player. 
This should constantly update as the player moves.
Result: ACCEPTED: Qwen was fairly quick at implementing A* and it made a big difference
in the difficulty of gameplay. It was able to quickly implement A* because the map was already set up
as a 2D array, so A* was easy to implement.
Verified by: ran Main.java and saw the players were much more efficient in getting to the player.
Also, looked at the code to ensure the A* was being used.
Went wrong: N/A