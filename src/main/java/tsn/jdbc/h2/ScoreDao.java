package tsn.jdbc.h2;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Вся работа с базой данных собрана в одном классе (приём называется DAO – Data Access Object).
 * Окно игры ничего не знает об SQL, оно только вызывает методы этого класса.
 */
public class ScoreDao {

    /** База в файле data/stars.mv.db рядом с программой. Файл создаётся сам при первом запуске. */
    public static final String DEFAULT_URL = "jdbc:h2:./data/stars";

    /** Наибольшая длина имени игрока, как в таблице базы. */
    public static final int MAX_NAME = 30;

    private final String url;

    public ScoreDao(String url) {
        this.url = url;
    }

    private Connection connect() throws SQLException {
        // У новой базы H2 логин и пароль пустые. Сервер запускать не нужно.
        return DriverManager.getConnection(url);
    }

    /** Создаёт таблицу, если её ещё нет. */
    public void init() throws SQLException {
        String sql = """
                CREATE TABLE IF NOT EXISTS score (
                    id         INT AUTO_INCREMENT PRIMARY KEY,
                    player     VARCHAR(30) NOT NULL,
                    game_level VARCHAR(10) NOT NULL,
                    points     INT NOT NULL,
                    played_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )""";
        // try-with-resources сам закроет соединение, даже если случится ошибка
        try (Connection con = connect(); Statement st = con.createStatement()) {
            st.execute(sql);
        }
    }

    /** Сохраняет результат игры и возвращает номер новой записи. */
    public int add(String player, Level level, int points) throws SQLException {
        String name = (player == null) ? "" : player.trim();
        if (name.isEmpty() || name.length() > MAX_NAME) {
            throw new IllegalArgumentException("Имя игрока – от 1 до " + MAX_NAME + " знаков");
        }
        if (points < 0) {
            throw new IllegalArgumentException("Очки не могут быть отрицательными");
        }
        String sql = "INSERT INTO score (player, game_level, points) VALUES (?, ?, ?)";
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            // Значения подставляются через параметры, поэтому кавычки в имени запрос не испортят
            ps.setString(1, name);
            ps.setString(2, level.name());
            ps.setInt(3, points);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /**
     * Лучшие результаты.
     *
     * @param level уровень или null, если нужны все уровни
     * @param limit сколько строк вернуть
     */
    public List<Score> top(Level level, int limit) throws SQLException {
        // Приём «(? IS NULL OR поле = ?)»: один запрос работает и с отбором, и без него
        String sql = """
                SELECT id, player, game_level, points, played_at
                FROM score
                WHERE (CAST(? AS VARCHAR) IS NULL OR game_level = ?)
                ORDER BY points DESC, played_at, id
                LIMIT ?""";
        String code = (level == null) ? null : level.name();
        List<Score> list = new ArrayList<>();
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setString(2, code);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Score(
                            rs.getInt("id"),
                            rs.getString("player"),
                            Level.valueOf(rs.getString("game_level")),
                            rs.getInt("points"),
                            rs.getTimestamp("played_at").toLocalDateTime()));
                }
            }
        }
        return list;
    }

    /** Статистика по игрокам: считает сама база (COUNT, MAX, AVG и GROUP BY). */
    public List<String> statistics() throws SQLException {
        String sql = """
                SELECT player, COUNT(*) AS games, MAX(points) AS best, AVG(CAST(points AS DOUBLE PRECISION)) AS average
                FROM score
                GROUP BY player
                ORDER BY best DESC, player""";
        List<String> list = new ArrayList<>();
        try (Connection con = connect(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(String.format("%s: игр %d, лучший результат %d, в среднем %.1f",
                        rs.getString("player"), rs.getInt("games"), rs.getInt("best"), rs.getDouble("average")));
            }
        }
        return list;
    }

    /** Удаляет запись по номеру. Возвращает false, если такой записи нет. */
    public boolean delete(int id) throws SQLException {
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement("DELETE FROM score WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;   // executeUpdate возвращает число удалённых строк
        }
    }
}
