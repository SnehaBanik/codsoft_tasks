Number Guessing Game - Java web project
Requires JDK 11 or newer. No external libraries required.
Run commands from this folder:
  javac NumberGuessingGame.java
  java NumberGuessingGame
Open http://localhost:8080 in your browser.
Stop the server with Ctrl+C. Do not open index.html directly or use Live Server.
Each browser session has its own game; state is in memory and resets when server stops.
A valid guess uses one attempt. Correct guesses earn (8 - attempts) * 10 points.
Next round retains score and wins. Restart resets all statistics.
