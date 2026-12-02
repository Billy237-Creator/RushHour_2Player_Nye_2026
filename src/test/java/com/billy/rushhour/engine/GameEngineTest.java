package com.billy.rushhour.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.billy.rushhour.io.BoardRepository;
import com.billy.rushhour.io.LevelLoader;
import com.billy.rushhour.model.Board;
import com.billy.rushhour.model.Coordinate;
import com.billy.rushhour.model.Orientation;
import com.billy.rushhour.model.Vehicle;
import com.billy.rushhour.model.VehicleKind;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Unit tests covering coordinates, fixed-orientation sliding rules,
 * long multi-cell slides, hero exits, random machine play, level loading,
 * and H2 SQL persistence.
 */
class GameEngineTest {

    private final GameEngine engine = new GameEngine();
    private final LevelLoader levelLoader = new LevelLoader();

    @Test
    void shouldConvertCoordinatesBetweenLabelsAndZeroBasedIndices() {
        Coordinate coord = Coordinate.fromLabel("c2");
        assertEquals(1, coord.getRow());
        assertEquals(2, coord.getCol());
        assertEquals("c2", coord.toLabel());

        assertThrows(IllegalArgumentException.class, () -> Coordinate.fromLabel("invalid"));
        assertThrows(IllegalArgumentException.class, () -> Coordinate.fromLabel("a0"));
    }

    @Test
    void shouldAllowLongContiguousSlidesAlongFixedAxisOnly() {
        Vehicle heroA = new Vehicle("A", VehicleKind.HERO_A, 2, Orientation.HORIZONTAL, new Coordinate(0, 0));
        Vehicle verticalBlocker = new Vehicle("V1", VehicleKind.OBSTACLE, 2, Orientation.VERTICAL, new Coordinate(1, 2));
        Board board = new Board(4, 6, List.of(heroA, verticalBlocker), new Coordinate(0, 5), new Coordinate(3, 0));

        List<Move> heroMoves = engine.getValidMovesForVehicle(board, heroA);
        assertTrue(heroMoves.contains(new Move("A", 1)));
        assertTrue(heroMoves.contains(new Move("A", 3)));
        assertFalse(heroMoves.contains(new Move("A", 5)));

        Board afterLongSlide = engine.applyMove(board, new Move("A", 3));
        assertEquals(new Coordinate(0, 3), afterLongSlide.findVehicleById("A").orElseThrow().getAnchor());
    }

    @Test
    void shouldDetectWinWhenHeroExitsThroughDedicatedExit() {
        Vehicle heroA = new Vehicle("A", VehicleKind.HERO_A, 2, Orientation.HORIZONTAL, new Coordinate(1, 3));
        Vehicle heroB = new Vehicle("B", VehicleKind.HERO_B, 2, Orientation.HORIZONTAL, new Coordinate(2, 2));
        Board board = new Board(4, 5, List.of(heroA, heroB), new Coordinate(1, 4), new Coordinate(2, 0));

        Move winMoveA = new Move("A", 5);
        assertTrue(engine.getValidMovesForVehicle(board, heroA).contains(winMoveA));

        Board afterWin = engine.applyMove(board, winMoveA);
        assertTrue(engine.hasWon(afterWin, Player.HUMAN));
        assertEquals(Optional.of(Player.HUMAN), engine.getWinner(afterWin));
        assertFalse(engine.hasWon(afterWin, Player.MACHINE));
    }

    @Test
    void shouldPickReachableStateUniformlyForMachinePlayer() {
        Board defaultBoard = levelLoader.createDefaultBoard();
        List<Board> reachable = engine.getReachableBoardsInOneTurn(defaultBoard);
        assertFalse(reachable.isEmpty());

        RandomMachinePlayer machine = new RandomMachinePlayer(engine, new Random(42L));
        Optional<Board> chosen = machine.chooseNextBoard(defaultBoard);
        assertTrue(chosen.isPresent());
        assertTrue(reachable.contains(chosen.get()));
    }

    @Test
    void shouldFallbackToDefaultBoardWhenFileMissingAndPersistInH2() throws SQLException {
        Board fallback = levelLoader.loadOrDefault(Path.of("non-existent-level-file.json"));
        assertEquals(6, fallback.getRows());
        assertEquals(12, fallback.getCols());

        BoardRepository repo = new BoardRepository("jdbc:h2:mem:rushhour_test;DB_CLOSE_DELAY=-1", "sa", "");
        repo.saveBoard("test_level_1", fallback);

        assertTrue(repo.listSavedBoardNames().contains("test_level_1"));
        Optional<Board> loaded = repo.loadBoard("test_level_1");
        assertTrue(loaded.isPresent());
        assertEquals(fallback, loaded.get());
    }
}