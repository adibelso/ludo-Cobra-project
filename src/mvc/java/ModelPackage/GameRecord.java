package ModelPackage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One completed game as a history row in the order of {@link SysData#HISTORY_HEADER}.
 *
 * <p>New games use the course CSV format. Previously saved rows with an ISO date and
 * uppercase difficulty remain readable and retain their original format on round-trip.
 * Duration has at least two hour digits and two digits each for minutes and seconds.
 * The reader expects eight fields and the history store requires one physical line per row.</p>
 */
public class GameRecord {
    private static final int MAX_PLAYERS = 4;
    private static final int COLUMN_COUNT = 8;
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu;HH:mm:ss", Locale.ROOT)
                    .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter LEGACY_TIMESTAMP =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss", Locale.ROOT)
                    .withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern DURATION_FORMAT = Pattern.compile("([0-9]{2,}):([0-5][0-9]):([0-5][0-9])");

    private boolean legacyFormat;
    private String gameId;
    private Difficulty difficulty;
    private LocalDateTime timestamp;
    private List<String> rankedPlayerNames;
    private long durationSeconds;

    /**
     * Captures the final state of a completed game at the time the record is created.
     *
     * @param game game whose current state is being processed
     * @return completed game snapshot for history
     * @throws IllegalArgumentException if the game is missing, unfinished or has invalid rankings
     */
    public static GameRecord fromGame(Game game) {
        if (game == null || !game.isFinished()) {
            throw new IllegalArgumentException("A history record requires a completed game.");
        }
        List<String> names = game.getFinishingOrder().stream().map(Player::getName).toList();
        if (names.size() != game.getPlayers().size()) {
            throw new IllegalArgumentException("Every participant must have a finishing place.");
        }
        return create(game.getGameId(), game.getDifficulty(),
                LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), names, game.getElapsedSeconds());
    }

    /**
     * Returns the recorded difficulty.
     *
     * @return difficulty chosen at game setup
     */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /**
     * Returns the local time when the record was created.
     *
     * @return recorded local finish time
     */
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    /**
     * Returns the immutable list of player names in finishing order.
     *
     * @return names from first to last place
     */
    public List<String> getRankedPlayerNames() {
        return rankedPlayerNames;
    }

    /**
     * Returns the final game duration in seconds.
     *
     * @return recorded game duration in seconds
     */
    public long getDurationSeconds() {
        return durationSeconds;
    }

    /**
     * Returns a single CSV line suitable for appending through SysData.
     *
     * @return single history row without a line terminator
     */
    public String toCsvRow() {
        if (rankedPlayerNames == null) {
            throw new IllegalStateException("Create a history record with fromGame or fromCsvRow.");
        }

        List<String> fields = new ArrayList<>(COLUMN_COUNT);
        fields.add(escape(gameId));
        fields.add(legacyFormat ? difficulty.name() : difficulty.name().toLowerCase(Locale.ROOT));
        fields.add((legacyFormat ? LEGACY_TIMESTAMP : TIMESTAMP_FORMAT).format(timestamp));
        for (String name : rankedPlayerNames) {
            fields.add(escape(name));
        }
        while (fields.size() < COLUMN_COUNT - 1) {
            fields.add("");
        }
        fields.add(String.format(Locale.ROOT, "%02d:%02d:%02d",
                durationSeconds / 3600, durationSeconds / 60 % 60, durationSeconds % 60));
        return String.join(",", fields);
    }

    /**
     * Parses one history data row, preserving rank order and player names.
     *
     * @param row one history row without a line terminator
     * @return validated game record from the supplied row
     * @throws IllegalArgumentException if the row is malformed or contains invalid record values
     */
    public static GameRecord fromCsvRow(String row) {
        List<String> fields = parseFields(row);
        if (fields.size() != COLUMN_COUNT) {
            throw new IllegalArgumentException("A history row must have eight fields.");
        }

        int endOfRankings = COLUMN_COUNT - 1;
        while (endOfRankings > 3 && fields.get(endOfRankings - 1).isEmpty()) {
            endOfRankings--;
        }
        try {
            String date = fields.get(2).strip();
            boolean legacy = date.indexOf('/') < 0;
            GameRecord record = create(fields.get(0), Difficulty.valueOf(fields.get(1).toUpperCase(Locale.ROOT)),
                    LocalDateTime.parse(date, legacy ? LEGACY_TIMESTAMP : TIMESTAMP_FORMAT),
                    fields.subList(3, endOfRankings), parseDuration(fields.get(COLUMN_COUNT - 1)));
            record.legacyFormat = legacy;
            return record;
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Invalid history timestamp.", exception);
        }
    }

    /**
     * Validates the record and copies the rankings for both completed games and imported rows.
     *
     * @param id unique game identifier
     * @param difficulty difficulty of the completed game
     * @param timestamp local completion date and time
     * @param names player names in finishing order
     * @param durationSeconds total elapsed game time in seconds
     * @return validated history record
     */
    private static GameRecord create(String id, Difficulty difficulty, LocalDateTime timestamp,
                                     List<String> names, long durationSeconds) {
        if (id.isBlank() || hasLineBreak(id) || difficulty == null || durationSeconds < 0) {
            throw new IllegalArgumentException("Invalid history ID, difficulty or duration.");
        }
        if (names.size() < 2 || names.size() > MAX_PLAYERS) {
            throw new IllegalArgumentException("History requires two to four ranked players.");
        }
        Set<String> uniqueNames = new HashSet<>();
        for (String name : names) {
            if (name == null || name.isBlank() || hasLineBreak(name)
                    || !uniqueNames.add(name.strip().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Ranked names must be nonblank, single-line and distinct.");
            }
        }

        GameRecord record = new GameRecord();
        record.gameId = id;
        record.difficulty = difficulty;
        record.timestamp = timestamp;
        record.rankedPlayerNames = List.copyOf(names);
        record.durationSeconds = durationSeconds;
        return record;
    }

    /**
     * Converts a CSV duration to seconds, rejecting malformed values and overflow.
     *
     * @param value duration in hours, minutes and seconds
     * @return elapsed seconds represented by the duration
     */
    private static long parseDuration(String value) {
        Matcher duration = DURATION_FORMAT.matcher(value);
        if (!duration.matches()) {
            throw new IllegalArgumentException("History duration must use HH:MM:SS.");
        }
        try {
            long hours = Long.parseLong(duration.group(1));
            long remainder = Integer.parseInt(duration.group(2)) * 60L + Integer.parseInt(duration.group(3));
            return Math.addExact(Math.multiplyExact(hours, 3600L), remainder);
        } catch (ArithmeticException | NumberFormatException exception) {
            throw new IllegalArgumentException("History duration is out of range.", exception);
        }
    }

    /**
     * Checks whether a name would span multiple CSV records.
     *
     * @param text candidate single-line field
     * @return true if the text contains a carriage return or line feed
     */
    private static boolean hasLineBreak(String text) {
        return text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0;
    }

    /**
     * Protects CSV delimiters and embedded quotes when writing history.
     *
     * @param field history value before quoting
     * @return CSV-safe field with quoting when needed
     */
    private static String escape(String field) {
        if (field.indexOf(',') >= 0 || field.indexOf('"') >= 0) {
            return '"' + field.replace("\"", "\"\"") + '"';
        }
        return field;
    }

    /**
     * Splits one history row while preserving empty places and quoted names.
     *
     * @param row one history row without a line terminator
     * @return decoded field values in input order
     */
    private static List<String> parseFields(String row) {
        if (row == null || hasLineBreak(row)) {
            throw new IllegalArgumentException("History requires a single CSV line.");
        }

        List<String> fields = new ArrayList<>(COLUMN_COUNT);
        int start = 0;
        while (start <= row.length()) {
            int end = start;
            StringBuilder value = new StringBuilder();
            if (start < row.length() && row.charAt(start) == '"') {
                end = readQuotedField(row, start + 1, value);
            } else {
                while (end < row.length() && row.charAt(end) != ',') {
                    char character = row.charAt(end++);
                    if (character == '"') {
                        throw new IllegalArgumentException("Unexpected quote in a history field.");
                    }
                    value.append(character);
                }
            }
            if (end < row.length() && row.charAt(end) != ',') {
                throw new IllegalArgumentException("Expected a comma after a quoted history field.");
            }
            fields.add(value.toString());
            if (fields.size() > COLUMN_COUNT) {
                throw new IllegalArgumentException("A history row must have eight fields.");
            }
            start = end + 1;
        }
        return fields;
    }

    /**
     * Appends the unescaped field to value and returns the index after its closing quote.
     *
     * @param row one history row without a line terminator
     * @param start offset of the opening quote
     * @param value buffer receiving the unescaped field
     * @return position immediately after the closing quote
     */
    private static int readQuotedField(String row, int start, StringBuilder value) {
        for (int index = start; index < row.length(); index++) {
            char character = row.charAt(index);
            if (character == '"') {
                if (index + 1 == row.length() || row.charAt(index + 1) != '"') {
                    return index + 1;
                }
                index++;
            }
            value.append(character);
        }
        throw new IllegalArgumentException("Unclosed quoted history field.");
    }
}
