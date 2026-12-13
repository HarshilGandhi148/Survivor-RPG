# Reflection

## Entry 3: Greedy Enemies

### First Attempt

**Exact Prompt**

"I have a 2D RPG game with a player, walls, and splash screen.
I want to add enemies (red squares) that periodically spawn from the edges and greedily try to get to the player."

**Result: REJECTED**

The enemies spawned too frequently. I used the word “periodically” without specifying an interval, so Zoo Code set the spawn interval to 120 frames in `GamePanel.java`. 
At 60 frames per second, a new enemy appeared every two seconds.

```java
private static final int SPAWN_INTERVAL = 120;

// Periodically spawn a new enemy
spawnCounter++;

if (spawnCounter >= SPAWN_INTERVAL && tileGrid != null && playerTarget != null) {
    spawnCounter = 0;
    spawnEnemy();
}
```

### Second Attempt

**Exact Prompt**

"Don't spawn enemies so quickly and make them smaller"

**Result: ACCEPTED**

The enemies were smaller and spawned less frequently. Zoo Code set the enemy size to 20 pixels and increased the spawn interval to 300 frames, or about five seconds at 60 frames per second.

```java
private static final int SPAWN_INTERVAL = 300; // frames between enemy spawns (~5s at 60fps)
private static final int ENEMY_SIZE = 20;
```

### How I Verified the Changes

I ran `java Main.java` and confirmed that the enemies were smaller and spawned less often. 
I also noticed that enemies sometimes got stuck in corners while chasing the player. 
This behavior implied that the enemies used a greedy approach because getting around a wall 
sometimes required moving away from the player first.

### What I'd Do Differently Next Time

Next time, I'd include the enemy size and spawn interval in my first prompt. 
For example, I'd ask Zoo Code to spawn one 20-pixel red square every five seconds. 
That would prevent Zoo Code from assuming parameters.