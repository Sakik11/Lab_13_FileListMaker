import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class FileListMaker {

    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);

        ArrayList<String> list = new ArrayList<>();
        String currentFileName = null;        // e.g. "groceries.txt"
        boolean needsToBeSaved = false;       // dirty flag
        boolean done = false;

        System.out.println("Welcome to File List Maker (Lab 13)");

        while (!done) {
            displayMenu();
            String choice = SafeInput.getRegExString(in,
                    "Enter your choice",
                    "[AaDdIiVvMmOoSsCcQq]").toUpperCase();

            switch (choice) {
                case "A":   // Add item
                    addItem(in, list);
                    needsToBeSaved = true;
                    break;

                case "D":   // Delete item
                    deleteItem(in, list);
                    needsToBeSaved = true;
                    break;

                case "I":   // Insert item
                    insertItem(in, list);
                    needsToBeSaved = true;
                    break;

                case "V":   // View list (replaces P)
                    viewList(list);
                    break;

                case "M":   // Move item
                    moveItem(in, list);
                    needsToBeSaved = true;
                    break;

                case "C":   // Clear list
                    clearList(in, list);
                    needsToBeSaved = true;
                    break;

                case "O":   // Open list from disk
                    // if current list is dirty, prompt to save first
                    if (needsToBeSaved && !list.isEmpty()) {
                        boolean saveFirst = SafeInput.getYNConfirm(in,
                                "You have unsaved changes. Save current list before loading a new file");
                        if (saveFirst) {
                            if (currentFileName == null) {
                                currentFileName = promptForFileName(in);
                            }
                            try {
                                saveFile(currentFileName, list);
                                needsToBeSaved = false;
                                System.out.println("List saved to " + currentFileName);
                            } catch (IOException e) {
                                System.out.println("Error saving file: " + e.getMessage());
                            }
                        }
                    }

                    String fileToOpen = promptForFileName(in);
                    try {
                        list = loadFile(fileToOpen);
                        currentFileName = fileToOpen;
                        needsToBeSaved = false;
                        System.out.println("Loaded " + list.size() + " items from " + currentFileName);
                    } catch (IOException e) {
                        System.out.println("Error loading file: " + e.getMessage());
                    }
                    break;

                case "S":   // Save current list
                    if (currentFileName == null) {      // new list – need a base name
                        currentFileName = promptForFileName(in);
                    }
                    try {
                        saveFile(currentFileName, list);
                        needsToBeSaved = false;
                        System.out.println("List saved to " + currentFileName);
                    } catch (IOException e) {
                        System.out.println("Error saving file: " + e.getMessage());
                    }
                    break;

                case "Q":   // Quit
                    if (needsToBeSaved && !list.isEmpty()) {
                        boolean saveBeforeQuit = SafeInput.getYNConfirm(in,
                                "You have unsaved changes. Save before quitting");
                        if (saveBeforeQuit) {
                            if (currentFileName == null) {
                                currentFileName = promptForFileName(in);
                            }
                            try {
                                saveFile(currentFileName, list);
                                System.out.println("List saved to " + currentFileName);
                            } catch (IOException e) {
                                System.out.println("Error saving file: " + e.getMessage());
                            }
                        }
                    }
                    System.out.println("Goodbye!");
                    done = true;
                    break;
            }
        }

        in.close();
    }

    // ================== MENU & LIST OPS ==================

    private static void displayMenu() {
        System.out.println();
        System.out.println("A – Add an item");
        System.out.println("D – Delete an item");
        System.out.println("I – Insert an item");
        System.out.println("M – Move an item");
        System.out.println("C – Clear the list");
        System.out.println("V – View the list");
        System.out.println("O – Open a list file from disk");
        System.out.println("S – Save the current list to disk");
        System.out.println("Q – Quit");
    }

    private static void viewList(ArrayList<String> list) {
        System.out.println("\nCurrent List:");
        if (list.isEmpty()) {
            System.out.println("[List is empty]");
        } else {
            for (int i = 0; i < list.size(); i++) {
                System.out.printf("%d: %s%n", i + 1, list.get(i));
            }
        }
    }

    private static void addItem(Scanner in, ArrayList<String> list) {
        String item = SafeInput.getNonZeroLenString(in, "Enter item to add: ");
        list.add(item);
    }

    private static void deleteItem(Scanner in, ArrayList<String> list) {
        if (list.isEmpty()) {
            System.out.println("List is empty. Nothing to delete.");
            return;
        }
        viewList(list);
        int index = SafeInput.getRangedInt(in,
                "Enter the number of the item to delete",
                1, list.size());
        String removed = list.remove(index - 1);
        System.out.println("Removed: " + removed);
    }

    private static void insertItem(Scanner in, ArrayList<String> list) {
        String item = SafeInput.getNonZeroLenString(in, "Enter item to insert: ");
        int position = SafeInput.getRangedInt(in,
                "Enter position to insert at (1 to " + (list.size() + 1) + ")",
                1, list.size() + 1);
        list.add(position - 1, item);
    }

    private static void moveItem(Scanner in, ArrayList<String> list) {
        if (list.isEmpty()) {
            System.out.println("List is empty. Nothing to move.");
            return;
        }
        viewList(list);
        int from = SafeInput.getRangedInt(in,
                "Enter the number of the item to move",
                1, list.size());
        String item = list.remove(from - 1);

        int to = SafeInput.getRangedInt(in,
                "Enter the new position for this item (1 to " + (list.size() + 1) + ")",
                1, list.size() + 1);
        list.add(to - 1, item);
        System.out.println("Moved item to position " + to);
    }

    private static void clearList(Scanner in, ArrayList<String> list) {
        if (list.isEmpty()) {
            System.out.println("List is already empty.");
            return;
        }
        boolean confirm = SafeInput.getYNConfirm(in,
                "This will remove ALL items from the list. Are you sure");
        if (confirm) {
            list.clear();
            System.out.println("List cleared.");
        } else {
            System.out.println("Clear cancelled.");
        }
    }

    // ================== FILE HELPERS (NIO) ==================

    private static String promptForFileName(Scanner in) {
        String base = SafeInput.getNonZeroLenString(in,
                "Enter base file name (no extension or with .txt)");
        if (!base.toLowerCase().endsWith(".txt")) {
            base = base + ".txt";
        }
        return base;
    }

    /** Load list from a text file (one item per line). */
    private static ArrayList<String> loadFile(String fileName) throws IOException {
        // store files under src, like in Lab 12
        Path path = Paths.get("src", fileName);
        List<String> lines = Files.readAllLines(path);
        return new ArrayList<>(lines);
    }

    /** Save list to a text file (one item per line). */
    private static void saveFile(String fileName, ArrayList<String> list) throws IOException {
        Path path = Paths.get("src", fileName);
        Files.write(path, list,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING);
    }
}
