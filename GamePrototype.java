import javax.swing.*;

public class GamePrototype {
    private static void display() {
        JFrame windowFrame = new JFrame("HelloWorld");
        JLabel label = new JLabel("Hello World!", SwingContents.CENTER);
        windowFrame.getContentPane().add(label);
        windowFrame.setSize(300, 200);
        windowFrame.setLocationRelativeTo(null);
        windowFrame.setVisible(true);
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> display());
    }
}