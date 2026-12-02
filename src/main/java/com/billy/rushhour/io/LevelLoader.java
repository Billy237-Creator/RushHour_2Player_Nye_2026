package com.billy.rushhour.io;

import com.billy.rushhour.model.Board;
import com.billy.rushhour.model.Coordinate;
import com.billy.rushhour.model.Orientation;
import com.billy.rushhour.model.Vehicle;
import com.billy.rushhour.model.VehicleKind;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Loads Rush Hour board configurations from external files (.txt, .xml, .json)
 * and falls back to a valid default two-player board when needed.
 */
public class LevelLoader {

    private static final int DEFAULT_ROWS = 6;
    private static final int DEFAULT_COLS = 12;

    private final ObjectMapper jsonMapper = new ObjectMapper();
    private final XmlMapper xmlMapper = new XmlMapper();

    /**
     * Loads a board from the specified file path (.txt, .xml, or .json),
     * falling back to {@link #createDefaultBoard()} if the file is missing or malformed.
     *
     * @param filePath path to the level definition file
     * @return loaded {@link Board} or default fallback {@link Board}
     */
    public Board loadOrDefault(Path filePath) {
        if (filePath == null || !Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            return createDefaultBoard();
        }
        try {
            String name = filePath.getFileName().toString().toLowerCase(Locale.ROOT);
            if (name.endsWith(".json")) {
                return parseJson(Files.readString(filePath));
            }
            if (name.endsWith(".xml")) {
                return parseXml(Files.readString(filePath));
            }
            if (name.endsWith(".txt")) {
                return parseTxt(Files.readAllLines(filePath));
            }
            return createDefaultBoard();
        } catch (IOException | IllegalArgumentException ex) {
            return createDefaultBoard();
        }
    }

    /**
     * Creates a valid default 6x12 two-player board with Hero Car A (human)
     * and Hero Car B (machine) plus neutral obstacles.
     *
     * @return default two-player {@link Board}
     */
    public Board createDefaultBoard() {
        List<Vehicle> vehicles = List.of(
                new Vehicle("A", VehicleKind.HERO_A, 2, Orientation.HORIZONTAL, new Coordinate(2, 1)),
                new Vehicle("B", VehicleKind.HERO_B, 2, Orientation.HORIZONTAL, new Coordinate(3, 8)),
                new Vehicle("O1", VehicleKind.OBSTACLE, 3, Orientation.VERTICAL, new Coordinate(1, 4)),
                new Vehicle("O2", VehicleKind.OBSTACLE, 2, Orientation.HORIZONTAL, new Coordinate(0, 6)),
                new Vehicle("O3", VehicleKind.OBSTACLE, 3, Orientation.VERTICAL, new Coordinate(2, 7)),
                new Vehicle("O4", VehicleKind.OBSTACLE, 2, Orientation.VERTICAL, new Coordinate(4, 2))
        );
        Coordinate exitA = new Coordinate(2, DEFAULT_COLS - 1);
        Coordinate exitB = new Coordinate(3, 0);
        return new Board(DEFAULT_ROWS, DEFAULT_COLS, vehicles, exitA, exitB);
    }

    /**
     * Parses a plain-text level format.
     * Expected non-comment lines (ignoring blank lines and '#' comments):
     * - Line 1: {@code ROWS COLS}
     * - Line 2: {@code EXIT_A EXIT_B} (e.g., {@code l3 a4})
     * - Remaining lines: {@code ID KIND LENGTH ORIENTATION ANCHOR}
     *   where KIND is {@code HERO_A}, {@code HERO_B}, or {@code OBSTACLE},
     *   ORIENTATION is {@code H}/{@code HORIZONTAL} or {@code V}/{@code VERTICAL},
     *   and ANCHOR is a label such as {@code b3}.
     *
     * @param lines text lines to parse
     * @return parsed {@link Board}
     */
    public Board parseTxt(List<String> lines) {
        if (lines == null) {
            throw new IllegalArgumentException("Lines must not be null");
        }
        List<String> cleaned = new ArrayList<>();
        for (String line : lines) {
            String trimmed = line == null ? "" : line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                cleaned.add(trimmed);
            }
        }
        if (cleaned.size() < 2) {
            throw new IllegalArgumentException("TXT level must define dimensions and exits");
        }

        String[] dims = cleaned.get(0).split("\\s+");
        if (dims.length != 2) {
            throw new IllegalArgumentException("Invalid dimensions line: " + cleaned.get(0));
        }
        int rows = Integer.parseInt(dims[0]);
        int cols = Integer.parseInt(dims[1]);

        String[] exits = cleaned.get(1).split("\\s+");
        if (exits.length != 2) {
            throw new IllegalArgumentException("Invalid exits line: " + cleaned.get(1));
        }
        Coordinate exitA = Coordinate.fromLabel(exits[0]);
        Coordinate exitB = Coordinate.fromLabel(exits[1]);

        List<Vehicle> vehicles = new ArrayList<>();
        for (int i = 2; i < cleaned.size(); i++) {
            String[] parts = cleaned.get(i).split("\\s+");
            if (parts.length != 5) {
                throw new IllegalArgumentException("Invalid vehicle line: " + cleaned.get(i));
            }
            String id = parts[0];
            VehicleKind kind = VehicleKind.valueOf(parts[1].toUpperCase(Locale.ROOT));
            int length = Integer.parseInt(parts[2]);
            Orientation orientation = parseOrientation(parts[3]);
            Coordinate anchor = Coordinate.fromLabel(parts[4]);
            vehicles.add(new Vehicle(id, kind, length, orientation, anchor));
        }
        return new Board(rows, cols, vehicles, exitA, exitB);
    }

    /**
     * Parses a JSON level definition.
     *
     * @param jsonContent JSON string
     * @return parsed {@link Board}
     * @throws IOException if JSON parsing fails
     */
    public Board parseJson(String jsonContent) throws IOException {
        JsonNode root = jsonMapper.readTree(jsonContent);
        return parseTree(root);
    }

    /**
     * Parses an XML level definition.
     *
     * @param xmlContent XML string
     * @return parsed {@link Board}
     * @throws IOException if XML parsing fails
     */
    public Board parseXml(String xmlContent) throws IOException {
        JsonNode root = xmlMapper.readTree(xmlContent);
        return parseTree(root);
    }

    /**
     * Converts a parsed JSON/XML tree node into a {@link Board}.
     *
     * @param root root tree node
     * @return validated {@link Board}
     */
    private Board parseTree(JsonNode root) {
        if (root == null || root.isMissingNode()) {
            throw new IllegalArgumentException("Missing root node");
        }
        int rows = root.path("rows").asInt(-1);
        int cols = root.path("cols").asInt(-1);
        Coordinate exitA = Coordinate.fromLabel(root.path("exitA").asText(""));
        Coordinate exitB = Coordinate.fromLabel(root.path("exitB").asText(""));

        List<Vehicle> vehicles = new ArrayList<>();
        JsonNode vehiclesNode = root.path("vehicles");
        if (vehiclesNode.isArray()) {
            for (JsonNode node : vehiclesNode) {
                vehicles.add(parseVehicleNode(node));
            }
        } else if (vehiclesNode.isObject() && vehiclesNode.has("vehicle")) {
            JsonNode v = vehiclesNode.get("vehicle");
            if (v.isArray()) {
                for (JsonNode node : v) {
                    vehicles.add(parseVehicleNode(node));
                }
            } else if (v.isObject()) {
                vehicles.add(parseVehicleNode(v));
            }
        }
        return new Board(rows, cols, vehicles, exitA, exitB);
    }

    /**
     * Parses a single vehicle node from JSON or XML.
     *
     * @param node vehicle node
     * @return constructed {@link Vehicle}
     */
    private Vehicle parseVehicleNode(JsonNode node) {
        String id = node.path("id").asText("");
        VehicleKind kind = VehicleKind.valueOf(node.path("kind").asText("").toUpperCase(Locale.ROOT));
        int length = node.path("length").asInt(-1);
        Orientation orientation = parseOrientation(node.path("orientation").asText(""));
        Coordinate anchor = Coordinate.fromLabel(node.path("anchor").asText(""));
        return new Vehicle(id, kind, length, orientation, anchor);
    }

    /**
     * Parses short or full orientation names ("H"/"HORIZONTAL", "V"/"VERTICAL").
     *
     * @param raw orientation token
     * @return parsed {@link Orientation}
     */
    private Orientation parseOrientation(String raw) {
        String norm = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        if ("H".equals(norm) || "HORIZONTAL".equals(norm)) {
            return Orientation.HORIZONTAL;
        }
        if ("V".equals(norm) || "VERTICAL".equals(norm)) {
            return Orientation.VERTICAL;
        }
        throw new IllegalArgumentException("Invalid orientation: " + raw);
    }
}
