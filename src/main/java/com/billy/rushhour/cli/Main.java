package com.billy.rushhour.cli;

import com.billy.rushhour.engine.GameEngine;
import com.billy.rushhour.engine.Move;
import com.billy.rushhour.engine.Player;
import com.billy.rushhour.engine.RandomMachinePlayer;
import com.billy.rushhour.io.BoardRepository;
import com.billy.rushhour.io.LevelLoader;
import com.billy.rushhour.logging.GameLogger;
import com.billy.rushhour.model.Board;
import com.billy.rushhour.model.Coordinate;
import com.billy.rushhour.model.Orientation;
import com.billy.rushhour.model.Vehicle;
import com.billy.rushhour.model.VehicleKind;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Scanner;

/**
 * Command-line entry point for the two-player Rush Hour game and board editor.
 */
public class Main {

    private final LevelLoader levelLoader;
    private final BoardRepository repository;
    private final GameEngine engine;
    private final RandomMachinePlayer machinePlayer;
    private final ConsoleRenderer renderer;
    private final GameLogger gameLogger;

    /**
     * Creates a CLI application instance wired with all required domain and IO services.
     */
    public Main() {
        this.levelLoader = new LevelLoader();
        this.repository = new BoardRepository();
        this.engine = new GameEngine();
        this.machinePlayer = new RandomMachinePlayer(engine);
        this.renderer = new ConsoleRenderer();
        this.gameLogger = new GameLogger();
    }

    /**
     * Application entry point.
     *
     * @param args optional path to a level file (.txt, .xml, or .json)
     */
    public static void main(String[] args) {
        Main app = new Main();
        Path initialLevel = (args != null && args.length > 0) ? Path.of(args[0]) : null;
        app.run(initialLevel);
    }

    /**
     * Runs the main interactive CLI loop.
     *
     * @param initialLevelPath optional level file path passed at startup
     */
    public void run(Path initialLevelPath) {
        Board currentBoard = levelLoader.loadOrDefault(initialLevelPath);
        gameLogger.info("Loaded initial board (" + currentBoard.getRows() + "x" + currentBoard.getCols() + ")");

        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                System.out.println();
                System.out.println("=== RUSH HOUR 2-PLAYER ===");
                System.out.println(renderer.render(currentBoard));
                System.out.println("1. Play game (Human = Hero A, Machine = Hero B)");
                System.out.println("2. Board editor (edit & save/load in local H2 SQL)");
                System.out.println("3. Load level file (.txt / .xml / .json)");
                System.out.println("4. Reset to default board");
                System.out.println("0. Quit");
                System.out.print("Choice: ");

                if (!scanner.hasNextLine()) {
                    break;
                }
                String choice = scanner.nextLine().trim();
                switch (choice) {
                    case "1" -> currentBoard = playGame(scanner, currentBoard);
                    case "2" -> currentBoard = runEditor(scanner, currentBoard);
                    case "3" -> currentBoard = promptLoadFile(scanner, currentBoard);
                    case "4" -> currentBoard = levelLoader.createDefaultBoard();
                    case "0" -> running = false;
                    default -> System.out.println("Invalid option.");
                }
            }
        }
    }

    /**
     * Runs a two-player match between Human (Hero Car A) and Machine (Hero Car B).
     *
     * @param scanner      console input scanner
     * @param initialBoard starting board state
     * @return board state when the match ends or is aborted
     */
    private Board playGame(Scanner scanner, Board initialBoard) {
        Board board = initialBoard;
        Player turn = Player.HUMAN;

        while (true) {
            Optional<Player> winner = engine.getWinner(board);
            if (winner.isPresent()) {
                gameLogger.logGameWon(winner.get());
                System.out.println("Winner: " + winner.get() + "!");
                break;
            }

            System.out.println();
            System.out.println(renderer.render(board));
            if (turn == Player.HUMAN) {
                System.out.print("Your turn (Human / Hero A) - enter '<vehicleId> <steps>' or 'menu': ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String input = scanner.nextLine().trim();
                if ("menu".equalsIgnoreCase(input)) {
                    break;
                }
                String[] parts = input.split("\\s+");
                if (parts.length != 2) {
                    System.out.println("Expected format: <vehicleId> <signedSteps>, e.g. A 3 or O1 -2");
                    continue;
                }
                try {
                    int steps = Integer.parseInt(parts[1]);
                    Move move = new Move(parts[0], steps);
                    board = engine.applyMove(board, move);
                    gameLogger.logMove(Player.HUMAN, move);
                    turn = Player.MACHINE;
                } catch (IllegalArgumentException ex) {
                    System.out.println("Invalid move: " + ex.getMessage());
                }
            } else {
                System.out.println("Machine turn (Hero B)...");
                Optional<Board> nextMachineBoard = machinePlayer.chooseNextBoard(board);
                if (nextMachineBoard.isEmpty()) {
                    System.out.println("Machine has no valid moves.");
                    break;
                }
                board = nextMachineBoard.get();
                gameLogger.info("Machine completed its turn");
                turn = Player.HUMAN;
            }
        }
        return board;
    }

    /**
     * Runs the interactive board editor with local H2 SQL persistence.
     *
     * @param scanner      console input scanner
     * @param initialBoard board being edited
     * @return updated board state
     */
    private Board runEditor(Scanner scanner, Board initialBoard) {
        Board board = initialBoard;
        boolean editing = true;
        while (editing) {
            System.out.println();
            System.out.println("--- BOARD EDITOR ---");
            System.out.println(renderer.render(board));
            System.out.println("a. Add/update vehicle (<id> <HERO_A|HERO_B|OBSTACLE> <len> <H|V> <anchorLabel>)");
            System.out.println("r. Remove vehicle (<id>)");
            System.out.println("g. Resize grid & exits (<rows> <cols> <exitALabel> <exitBLabel>)");
            System.out.println("s. Save board to H2 SQL (<saveName>)");
            System.out.println("l. Load board from H2 SQL (<saveName>)");
            System.out.println("list. List saved H2 boards");
            System.out.println("done. Return to main menu");
            System.out.print("Editor command: ");

            if (!scanner.hasNextLine()) {
                break;
            }
            String line = scanner.nextLine().trim();
            if (line.equalsIgnoreCase("done")) {
                editing = false;
                continue;
            }
            String[] parts = line.split("\\s+");
            try {
                switch (parts[0].toLowerCase(Locale.ROOT)) {
                    case "a" -> {
                        if (parts.length != 6) {
                            System.out.println("Usage: a <id> <HERO_A|HERO_B|OBSTACLE> <len> <H|V> <anchor>");
                            continue;
                        }
                        VehicleKind kind = VehicleKind.valueOf(parts[2].toUpperCase(Locale.ROOT));
                        int len = Integer.parseInt(parts[3]);
                        Orientation ori = parseOri(parts[4]);
                        Coordinate anchor = Coordinate.fromLabel(parts[5]);
                        Vehicle v = new Vehicle(parts[1], kind, len, ori, anchor);
                        board = board.withUpsertedVehicle(v);
                    }
                    case "r" -> {
                        if (parts.length != 2) {
                            System.out.println("Usage: r <id>");
                            continue;
                        }
                        board = board.withoutVehicle(parts[1]);
                    }
                    case "g" -> {
                        if (parts.length != 5) {
                            System.out.println("Usage: g <rows> <cols> <exitA> <exitB>");
                            continue;
                        }
                        int rows = Integer.parseInt(parts[1]);
                        int cols = Integer.parseInt(parts[2]);
                        Coordinate exitA = Coordinate.fromLabel(parts[3]);
                        Coordinate exitB = Coordinate.fromLabel(parts[4]);
                        board = new Board(rows, cols, board.getVehicles(), exitA, exitB);
                    }
                    case "s" -> {
                        if (parts.length < 2) {
                            System.out.println("Usage: s <saveName>");
                            continue;
                        }
                        String saveName = line.substring(line.indexOf(' ') + 1).trim();
                        repository.saveBoard(saveName, board);
                        gameLogger.logBoardSaved(saveName);
                        System.out.println("Saved '" + saveName + "' to H2.");
                    }
                    case "l" -> {
                        if (parts.length < 2) {
                            System.out.println("Usage: l <saveName>");
                            continue;
                        }
                        String saveName = line.substring(line.indexOf(' ') + 1).trim();
                        Optional<Board> loaded = repository.loadBoard(saveName);
                        if (loaded.isPresent()) {
                            board = loaded.get();
                            System.out.println("Loaded '" + saveName + "'.");
                        } else {
                            System.out.println("No saved board found named '" + saveName + "'.");
                        }
                    }
                    case "list" -> {
                        List<String> names = repository.listSavedBoardNames();
                        System.out.println("Saved boards: " + names);
                    }
                    default -> System.out.println("Unknown editor command.");
                }
            } catch (IllegalArgumentException | SQLException ex) {
                System.out.println("Editor error: " + ex.getMessage());
            }
        }
        return board;
    }

    /**
     * Prompts the user for a file path (.txt, .xml, .json) and loads it with fallback.
     *
     * @param scanner       console input scanner
     * @param fallbackBoard current board if prompt is empty
     * @return loaded board or fallback board
     */
    private Board promptLoadFile(Scanner scanner, Board fallbackBoard) {
        System.out.print("Enter file path (.txt, .xml, .json): ");
        if (!scanner.hasNextLine()) {
            return fallbackBoard;
        }
        String rawPath = scanner.nextLine().trim();
        if (rawPath.isEmpty()) {
            return fallbackBoard;
        }
        Board loaded = levelLoader.loadOrDefault(Path.of(rawPath));
        gameLogger.info("Loaded level file from " + rawPath);
        return loaded;
    }

    /**
     * Parses orientation shorthand ("H" or "V").
     *
     * @param token orientation token
     * @return parsed {@link Orientation}
     */
    private Orientation parseOri(String token) {
        return switch (token.trim().toUpperCase(Locale.ROOT)) {
            case "H", "HORIZONTAL" -> Orientation.HORIZONTAL;
            case "V", "VERTICAL" -> Orientation.VERTICAL;
            default -> throw new IllegalArgumentException("Invalid orientation: " + token);
        };
    }
}