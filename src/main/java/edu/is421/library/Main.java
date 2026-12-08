package edu.is421.library;

import javax.swing.SwingUtilities;

import edu.is421.library.dao.Jpa;
import edu.is421.library.data.SeedData;
import edu.is421.library.service.LibraryService;
import edu.is421.library.ui.LibraryFrame;

/**
 * Entry point.
 *
 * <pre>
 *   java -cp "build/classes:lib/objectdb.jar" edu.is421.library.Main        # GUI
 *   java -cp "build/classes:lib/objectdb.jar" edu.is421.library.Main demo   # console smoke test
 * </pre>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0].trim().toLowerCase(java.util.Locale.ROOT) : "gui";

        if ("demo".equals(mode)) {
            Demo.main(new String[0]);
            return;
        }
        if (!"gui".equals(mode)) {
            System.out.println("Usage: Main [gui|demo]");
            return;
        }

        LibraryFrame.useSystemLookAndFeel();
        LibraryService service = new LibraryService();
        SeedData.seedIfEmpty(service);
        Runtime.getRuntime().addShutdownHook(new Thread(Jpa::close));

        SwingUtilities.invokeLater(() -> {
            LibraryFrame frame = new LibraryFrame(service);
            frame.setVisible(true);
        });
    }
}
