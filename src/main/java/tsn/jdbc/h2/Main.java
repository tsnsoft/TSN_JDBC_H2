package tsn.jdbc.h2;

import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Точка входа (кнопка Run / F6 в NetBeans).
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ScoreDao dao = new ScoreDao(ScoreDao.DEFAULT_URL);
            try {
                dao.init();
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(null, "Не удалось открыть базу данных: " + e.getMessage()
                        + "\nПроверьте, что подключён файл h2-2.3.232.jar и файл базы не открыт в другой программе.",
                        "Ошибка", JOptionPane.ERROR_MESSAGE);
                return;
            }
            new MainFrame(dao).setVisible(true);
        });
    }
}
