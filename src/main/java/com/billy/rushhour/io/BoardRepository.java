package com.billy.rushhour.io;

import com.billy.rushhour.model.Board;
import com.billy.rushhour.model.Coordinate;
import com.billy.rushhour.model.Orientation;
import com.billy.rushhour.model.Vehicle;
import com.billy.rushhour.model.VehicleKind;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Local H2 SQL repository for saving, listing, and loading edited Rush Hour boards.
 */
public class BoardRepository {

    public static final String DEFAULT_JDBC_URL = "jdbc:h2:./data/rushhour";
    public static final String DEFAULT_USER = "sa";
    public static final String DEFAULT_PASSWORD = "";

    private final String jdbcUrl;
    private final String username;
    private final String password;

    /**
     * Creates a repository pointing to the default local file-backed H2 database.
     */
    public BoardRepository() {
        this(DEFAULT_JDBC_URL, DEFAULT_USER, DEFAULT_PASSWORD);
    }

    /**
     * Creates a repository with a custom JDBC connection configuration
     * (such as an in-memory H2 database for tests).
     *
     * @param jdbcUrl  JDBC connection string
     * @param username database user name
     * @param password database password
     */
    public BoardRepository(String jdbcUrl, String username, String password) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            throw new IllegalArgumentException("JDBC URL must not be null or blank");
        }
        this.jdbcUrl = jdbcUrl;
        this.username = username == null ? "" : username;
        this.password = password == null ? "" : password;
    }

    /**
     * Initializes the required H2 tables if they do not already exist.
     *
     * @throws SQLException if a database error occurs
     */
    public void initializeSchema() throws SQLException {
        String createBoardsSql = """
                CREATE TABLE IF NOT EXISTS saved_boards (
                    name VARCHAR(120) PRIMARY KEY,
                    rows_count INT NOT NULL,
                    cols_count INT NOT NULL,
                    exit_a VARCHAR(16) NOT NULL,
                    exit_b VARCHAR(16) NOT NULL
                )
                """;
        String createVehiclesSql = """
                CREATE TABLE IF NOT EXISTS board_vehicles (
                    board_name VARCHAR(120) NOT NULL,
                    vehicle_order INT NOT NULL,
                    vehicle_id VARCHAR(32) NOT NULL,
                    vehicle_kind VARCHAR(32) NOT NULL,
                    vehicle_length INT NOT NULL,
                    orientation VARCHAR(16) NOT NULL,
                    anchor_label VARCHAR(16) NOT NULL,
                    PRIMARY KEY (board_name, vehicle_order),
                    FOREIGN KEY (board_name) REFERENCES saved_boards(name) ON DELETE CASCADE
                )
                """;
        try (Connection conn = openConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(createBoardsSql);
            stmt.execute(createVehiclesSql);
        }
    }

    /**
     * Saves or replaces an edited board under the given level/save name.
     *
     * @param name  unique save name
     * @param board board state to persist
     * @throws SQLException if a database error occurs
     */
    public void saveBoard(String name, Board board) throws SQLException {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Board save name must not be null or blank");
        }
        if (board == null) {
            throw new IllegalArgumentException("Board must not be null");
        }
        initializeSchema();
        String trimmedName = name.trim();

        String deleteVehiclesSql = "DELETE FROM board_vehicles WHERE board_name = ?";
        String deleteBoardSql = "DELETE FROM saved_boards WHERE name = ?";
        String insertBoardSql = """
                INSERT INTO saved_boards (name, rows_count, cols_count, exit_a, exit_b)
                VALUES (?, ?, ?, ?, ?)
                """;
        String insertVehicleSql = """
                INSERT INTO board_vehicles
                    (board_name, vehicle_order, vehicle_id, vehicle_kind, vehicle_length, orientation, anchor_label)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = openConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(deleteVehiclesSql)) {
                    ps.setString(1, trimmedName);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(deleteBoardSql)) {
                    ps.setString(1, trimmedName);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(insertBoardSql)) {
                    ps.setString(1, trimmedName);
                    ps.setInt(2, board.getRows());
                    ps.setInt(3, board.getCols());
                    ps.setString(4, board.getExitA().toLabel());
                    ps.setString(5, board.getExitB().toLabel());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(insertVehicleSql)) {
                    List<Vehicle> vehicles = board.getVehicles();
                    for (int i = 0; i < vehicles.size(); i++) {
                        Vehicle v = vehicles.get(i);
                        ps.setString(1, trimmedName);
                        ps.setInt(2, i);
                        ps.setString(3, v.getId());
                        ps.setString(4, v.getKind().name());
                        ps.setInt(5, v.getLength());
                        ps.setString(6, v.getOrientation().name());
                        ps.setString(7, v.getAnchor().toLabel());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Loads a previously saved board by name.
     *
     * @param name save name
     * @return an {@link Optional} containing the reconstructed {@link Board}, or empty if not found
     * @throws SQLException if a database error occurs
     */
    public Optional<Board> loadBoard(String name) throws SQLException {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        initializeSchema();
        String trimmedName = name.trim();
        String selectBoardSql = """
                SELECT rows_count, cols_count, exit_a, exit_b
                FROM saved_boards
                WHERE name = ?
                """;
        String selectVehiclesSql = """
                SELECT vehicle_id, vehicle_kind, vehicle_length, orientation, anchor_label
                FROM board_vehicles
                WHERE board_name = ?
                ORDER BY vehicle_order ASC
                """;

        try (Connection conn = openConnection()) {
            int rows;
            int cols;
            Coordinate exitA;
            Coordinate exitB;
            try (PreparedStatement ps = conn.prepareStatement(selectBoardSql)) {
                ps.setString(1, trimmedName);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    rows = rs.getInt("rows_count");
                    cols = rs.getInt("cols_count");
                    exitA = Coordinate.fromLabel(rs.getString("exit_a"));
                    exitB = Coordinate.fromLabel(rs.getString("exit_b"));
                }
            }

            List<Vehicle> vehicles = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(selectVehiclesSql)) {
                ps.setString(1, trimmedName);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String id = rs.getString("vehicle_id");
                        VehicleKind kind = VehicleKind.valueOf(rs.getString("vehicle_kind"));
                        int length = rs.getInt("vehicle_length");
                        Orientation orientation = Orientation.valueOf(rs.getString("orientation"));
                        Coordinate anchor = Coordinate.fromLabel(rs.getString("anchor_label"));
                        vehicles.add(new Vehicle(id, kind, length, orientation, anchor));
                    }
                }
            }
            return Optional.of(new Board(rows, cols, vehicles, exitA, exitB));
        }
    }

    /**
     * Lists all saved board names ordered alphabetically.
     *
     * @return list of saved board names
     * @throws SQLException if a database error occurs
     */
    public List<String> listSavedBoardNames() throws SQLException {
        initializeSchema();
        List<String> names = new ArrayList<>();
        String sql = "SELECT name FROM saved_boards ORDER BY name ASC";
        try (Connection conn = openConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                names.add(rs.getString("name"));
            }
        }
        return names;
    }

    /**
     * Opens a JDBC connection to the configured H2 database.
     *
     * @return open {@link Connection}
     * @throws SQLException if connection fails
     */
    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, username, password);
    }
}
