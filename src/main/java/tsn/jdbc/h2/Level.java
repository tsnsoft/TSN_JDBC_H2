package tsn.jdbc.h2;

/**
 * Уровень сложности игры: размер звезды и время, через которое она перелетает на новое место.
 */
public enum Level {

    EASY("Лёгкий", 60, 1200),
    NORMAL("Средний", 42, 850),
    HARD("Сложный", 28, 600);

    private final String title;
    private final int starSize;
    private final int jumpMillis;

    Level(String title, int starSize, int jumpMillis) {
        this.title = title;
        this.starSize = starSize;
        this.jumpMillis = jumpMillis;
    }

    /** Размер звезды в точках. */
    public int starSize() {
        return starSize;
    }

    /** Время в миллисекундах, после которого звезда перелетает сама. */
    public int jumpMillis() {
        return jumpMillis;
    }

    /** Название для списков и таблицы. В базе хранится короткое имя: EASY, NORMAL, HARD. */
    @Override
    public String toString() {
        return title;
    }
}
