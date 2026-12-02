package com.billy.rushhour.logging;

import com.billy.rushhour.engine.Move;
import com.billy.rushhour.engine.Player;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Central logger for two-player Rush Hour events, recording moves, editor actions,
 * database saves, and terminal outcomes to both console and a log file.
 */
public class GameLogger {

    public static final Path DEFAULT_LOG_FILE = Path.of("logs", "rush-hour.log");

    private final Logger logger;

    /**
     * Creates a logger writing to both console and the default log file.
     */
    public GameLogger() {
        this(DEFAULT_LOG_FILE);
    }

    /**
     * Creates a logger writing to console and the specified log file path.
     *
     * @param logFilePath path to the target log file
     */
    public GameLogger(Path logFilePath) {
        this.logger = Logger.getLogger("com.billy.rushhour");
        this.logger.setUseParentHandlers(false);
        this.logger.setLevel(Level.INFO);

        ConsoleHandler consoleHandler = new ConsoleHandler();
        consoleHandler.setLevel(Level.INFO);
        consoleHandler.setFormatter(new SimpleFormatter());
        this.logger.addHandler(consoleHandler);

        if (logFilePath != null) {
            try {
                if (logFilePath.getParent() != null) {
                    Files.createDirectories(logFilePath.getParent());
                }
                FileHandler fileHandler = new FileHandler(logFilePath.toString(), true);
                fileHandler.setLevel(Level.INFO);
                fileHandler.setFormatter(new SimpleFormatter());
                this.logger.addHandler(fileHandler);
            } catch (IOException ex) {
                this.logger.log(Level.WARNING, "Unable to attach file handler at " + logFilePath, ex);
            }
        }
    }

    /**
     * Logs an informational message.
     *
     * @param message message to record
     */
    public void info(String message) {
        logger.info(message);
    }

    /**
     * Logs a warning message.
     *
     * @param message warning message to record
     */
    public void warn(String message) {
        logger.warning(message);
    }

    /**
     * Logs a move executed by a player.
     *
     * @param player player who performed the move
     * @param move   executed {@link Move}
     */
    public void logMove(Player player, Move move) {
        logger.info("Player " + player + " executed move " + move);
    }

    /**
     * Logs a board save operation to the local SQL database.
     *
     * @param boardName name under which the board was saved
     */
    public void logBoardSaved(String boardName) {
        logger.info("Saved board '" + boardName + "' to local H2 database");
    }

    /**
     * Logs the end of a game and the winning player.
     *
     * @param winner winning {@link Player}
     */
    public void logGameWon(Player winner) {
        logger.info("Game over: winner is " + winner);
    }
}
