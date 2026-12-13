# Survivor RPG

## How to Run

Open a terminal in this folder and run:

```
j_AWT_MAX_POLL_TIMEOUT=10 java Main.java
```

Press **Enter** on the title screen to start, or **I** to see the instructions.

Note: The game runs smoothly in VS Code but can be a little laggy in Ed.

To run tests:
```
javac -cp junit-platform-console-standalone-1.14.3.jar *.java
java -jar junit-platform-console-standalone-1.14.3.jar execute -cp . --scan-class-path
```