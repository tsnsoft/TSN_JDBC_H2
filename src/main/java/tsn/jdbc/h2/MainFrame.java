package tsn.jdbc.h2;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Главное окно: слева игра, справа таблица рекордов из базы данных.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String ALL = "Все уровни";
    private static final int TOP_LIMIT = 10;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final transient ScoreDao dao;
    private final transient List<Score> shown = new ArrayList<>();   // записи, которые сейчас видны в таблице

    private final GamePanel game = new GamePanel(this::gameFinished);
    private final JTextField nameField = new JTextField("Игрок", 12);
    private final JComboBox<Level> levelBox = new JComboBox<>(Level.values());
    private final JButton playButton = new JButton("Играть");
    private final JComboBox<Object> filterBox = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Место", "Игрок", "Уровень", "Очки", "Когда"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public MainFrame(ScoreDao dao) {
        super("Поймай звезду – рекорды в базе H2");
        this.dao = dao;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                game.stop();
            }
        });

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Имя:"));
        top.add(nameField);
        top.add(new JLabel("Уровень:"));
        top.add(levelBox);
        top.add(playButton);
        add(top, BorderLayout.NORTH);
        add(game, BorderLayout.CENTER);
        add(createRecordsPanel(), BorderLayout.EAST);

        playButton.addActionListener(e -> play());
        filterBox.addActionListener(e -> refresh());
        pack();
        setLocationRelativeTo(null);
        refresh();
    }

    private JPanel createRecordsPanel() {
        filterBox.addItem(ALL);
        for (Level l : Level.values()) {
            filterBox.addItem(l);
        }
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setPreferredWidth(45);
        table.getColumnModel().getColumn(3).setPreferredWidth(45);
        table.getColumnModel().getColumn(4).setPreferredWidth(115);

        JButton statButton = new JButton("Статистика");
        JButton deleteButton = new JButton("Удалить");
        statButton.addActionListener(e -> showStatistics());
        deleteButton.addActionListener(e -> deleteSelected());

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filter.add(new JLabel("Показать:"));
        filter.add(filterBox);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(statButton);
        buttons.add(deleteButton);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Лучшие результаты"));
        panel.setPreferredSize(new Dimension(400, 420));
        panel.add(filter, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private void play() {
        String name = nameField.getText().trim();
        if (name.isEmpty() || name.length() > ScoreDao.MAX_NAME) {
            JOptionPane.showMessageDialog(this, "Введите имя: от 1 до " + ScoreDao.MAX_NAME + " знаков.");
            nameField.requestFocusInWindow();
            return;
        }
        setControlsEnabled(false);      // во время игры имя и уровень не меняются
        game.start((Level) levelBox.getSelectedItem());
    }

    /** Вызывается игровым полем, когда время вышло. */
    private void gameFinished(int points) {
        setControlsEnabled(true);
        try {
            dao.add(nameField.getText(), (Level) levelBox.getSelectedItem(), points);
            refresh();
            JOptionPane.showMessageDialog(this, "Время вышло! Очки: " + points + ". Результат сохранён в базе.");
        } catch (SQLException e) {
            showError(e);
        }
    }

    private void setControlsEnabled(boolean enabled) {
        nameField.setEnabled(enabled);
        levelBox.setEnabled(enabled);
        playButton.setEnabled(enabled);
    }

    /** Читает рекорды из базы и заново заполняет таблицу. */
    private void refresh() {
        Level level = (filterBox.getSelectedItem() instanceof Level l) ? l : null;
        try {
            List<Score> scores = dao.top(level, TOP_LIMIT);
            shown.clear();
            shown.addAll(scores);
            model.setRowCount(0);       // без очистки строки накапливались бы
            for (int i = 0; i < scores.size(); i++) {
                Score s = scores.get(i);
                model.addRow(new Object[]{i + 1, s.player(), s.level(), s.points(), s.playedAt().format(TIME)});
            }
        } catch (SQLException e) {
            showError(e);
        }
    }

    private void showStatistics() {
        try {
            List<String> lines = dao.statistics();
            String text = lines.isEmpty() ? "Игр ещё не было." : String.join("\n", lines);
            JOptionPane.showMessageDialog(this, text, "Статистика игроков", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            showError(e);
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Сначала выберите строку в таблице.");
            return;
        }
        Score s = shown.get(row);
        int answer = JOptionPane.showConfirmDialog(this,
                "Удалить результат: " + s.player() + ", очки " + s.points() + "?", "Удаление", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (!dao.delete(s.id())) {
                JOptionPane.showMessageDialog(this, "Такой записи уже нет.");
            }
            refresh();
        } catch (SQLException e) {
            showError(e);
        }
    }

    private void showError(SQLException e) {
        JOptionPane.showMessageDialog(this, "Ошибка базы данных: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
    }
}
