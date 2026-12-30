package tsn.jdbc.h2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Тесты работают с базой в памяти (jdbc:h2:mem), файл рекордов не трогают.
 */
class ScoreDaoTest {

    private ScoreDao dao;

    @BeforeEach
    void setUp() throws SQLException {
        // DB_CLOSE_DELAY=-1: база в памяти живёт между подключениями
        dao = new ScoreDao("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        dao.init();
    }

    @Test
    void newBaseIsEmpty() throws SQLException {
        assertTrue(dao.top(null, 10).isEmpty());
        assertTrue(dao.statistics().isEmpty());
    }

    @Test
    void topIsSortedByPoints() throws SQLException {
        dao.add("Аня", Level.EASY, 5);
        dao.add("Боря", Level.EASY, 9);
        dao.add("Вика", Level.HARD, 7);
        assertEquals(List.of("Боря", "Вика", "Аня"), dao.top(null, 10).stream().map(Score::player).toList());
    }

    @Test
    void equalPointsKeepOrder() throws SQLException {
        dao.add("Первый", Level.EASY, 5);
        dao.add("Второй", Level.EASY, 5);
        assertEquals("Первый", dao.top(null, 10).get(0).player());
    }

    @Test
    void filterAndLimit() throws SQLException {
        dao.add("Аня", Level.EASY, 5);
        dao.add("Боря", Level.HARD, 9);
        dao.add("Вика", Level.HARD, 7);
        assertEquals(2, dao.top(Level.HARD, 10).size());
        assertEquals(0, dao.top(Level.NORMAL, 10).size());
        assertEquals(1, dao.top(null, 1).size());
    }

    @Test
    void quoteInNameIsSafe() throws SQLException {
        dao.add("O'Neil'); DROP TABLE score; --", Level.EASY, 1);
        assertEquals("O'Neil'); DROP TABLE score; --", dao.top(null, 10).get(0).player());
    }

    @Test
    void wrongDataIsRejected() throws SQLException {
        assertThrows(IllegalArgumentException.class, () -> dao.add("   ", Level.EASY, 1));
        assertThrows(IllegalArgumentException.class, () -> dao.add("я".repeat(31), Level.EASY, 1));
        assertThrows(IllegalArgumentException.class, () -> dao.add("Аня", Level.EASY, -1));
        assertTrue(dao.top(null, 10).isEmpty());
    }

    @Test
    void deleteReportsResult() throws SQLException {
        int id = dao.add("Аня", Level.EASY, 5);
        assertTrue(dao.delete(id));
        assertFalse(dao.delete(id));
    }

    @Test
    void statisticsCountsGames() throws SQLException {
        dao.add("Аня", Level.EASY, 5);
        dao.add("Аня", Level.HARD, 8);
        List<String> lines = dao.statistics();
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).startsWith("Аня: игр 2, лучший результат 8, в среднем 6"));
    }
}
