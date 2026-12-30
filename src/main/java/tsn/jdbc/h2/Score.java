package tsn.jdbc.h2;

import java.time.LocalDateTime;

/**
 * Одна строка таблицы рекордов.
 */
public record Score(int id, String player, Level level, int points, LocalDateTime playedAt) {
}
