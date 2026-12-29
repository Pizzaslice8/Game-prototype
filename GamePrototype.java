import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Objects;
import java.util.List;
import java.util.ArrayList;

/*

PASTE INTO TERMINAL:
& "C:\Users\cbh5981\Documents\jdk-27\bin\java.exe" "C:\Users\cbh5981\Documents\Game-prototype\GamePrototype.java"

*/
class Chunk {
    //64 by 64
    private final int minX;
    private final int minY;
    private final double[][] zCoords;
    public Chunk(int minX, int minY, double[][] zCoords) {
        this.minX = minX;
        this.minY = minY;
        this.zCoords = new double[zCoords.length][zCoords.length];
        for (int i = 0; i < zCoords.length; i++) {
            System.arraycopy(zCoords[i], 0, this.zCoords[i], 0, zCoords.length);
        }
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Chunk c = (Chunk) o;
        if (c.minX != minX) return false;
        if (c.minY != minY) return false;
        for (int i = 0; i < zCoords.length; i++) {
            for (int j = 0; j < zCoords.length; j++) {
                if (Math.abs(c.zCoords[i][j] - zCoords[i][j]) > 0.001) return false;
            }
        }
        return true;
    }
    @Override
    public int hashCode() {
        return Objects.hash(minX, minY, zCoords);
    }
}
class Renderer extends JPanel {
    private record RenderQuad(Path2D.Double path, double avgDistSq, Color color) {}
    private final long worldSeed;
    private final int rd = 1;
    private final int per = 3;
    private final double grain = 0.33333;
    private final int hillFrequency = 100 * per * per;
    private final int freqSqrt = 10 * per;
    private final double fov = Math.PI / 2;
    private final int screenWidth = 1000;
    private final int screenHeight = 600;
    private final double focalLength = (screenWidth / 2.0) / Math.tan(fov / 2.0);
    private final double clip = 0.1;
    private final Color sky = new Color(185, 220, 245);
    private final Color ground = new Color(96, 185, 68); // brighter green
    private final Color hill = new Color(114, 165, 101); // really pale, unsaturated green
    private final Color bush = new Color(41, 150, 27); // dark green
    private final Color canopyGreen = new Color(30, 94, 47); // really dark green
    private final Color stem = new Color(94, 70, 62); // dark brown
    private final Dimension windowSize = new Dimension(screenWidth, screenHeight);
    private final Chunk[][] loadedSquare = new Chunk[rd * 2][rd * 2];
    private boolean showGrid = false;
    private double cameraX = 0.0;
    private double cameraY = 0.0;
    private double cameraZ = 0.0;
    private double pitch = 0.0;
    private double yaw = 0.0;
    private double forwardX = 1.0;
    private double forwardY = 0.0;
    private double forwardZ = 0.0;
    private double rightX = 0.0;
    private double rightY = 1.0;
    private double upX = 0.0;
    private double upY = 0.0;
    private double upZ = 1.0;
    public Renderer(long worldSeed) {
        this.worldSeed = worldSeed;
        setPreferredSize(windowSize);
        setBackground(sky);
        setFocusable(true);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                updateVectors();
                int key = e.getKeyCode();
                if (key == KeyEvent.VK_Q) yaw -= 0.03;
                else if (key == KeyEvent.VK_E) yaw += 0.03;
                else if (key == KeyEvent.VK_X) pitch -= (pitch < -1.56) ? 0 : 0.03;
                else if (key == KeyEvent.VK_2) yaw += (yaw > 1.56) ? 0 : 0.03;
                else {
                    double dx = 0.0, dy = 0.0;
                    switch(key) {
                        case KeyEvent.VK_A:
                            dx = -0.5 * rightX;
                            dy = -0.5 * rightY;
                            break;
                        case KeyEvent.VK_D:
                            dx = 0.5 * rightX;
                            dy = 0.5 * rightY;
                            break;
                        case KeyEvent.VK_S:
                            dx = -0.5 * forwardX;
                            dy = -0.5 * forwardY;
                            break;
                        case KeyEvent.VK_W:
                            dx = 0.5 * forwardX;
                            dy = 0.5 * forwardY;
                            break;
                    }
                    cameraX += dx;
                    cameraY += dy;
                }
                if (key == KeyEvent.VK_Y) showGrid = !showGrid;
                repaint();
            }
        });
    }
    private boolean testHill(int grainX, int grainY) {
        long testX = grainX;
        long testY = grainY;
        while (Math.abs(testX) < Long.MAX_VALUE / 10) testX *= 10;
        while (Math.abs(testY) < Long.MAX_VALUE / 10) testY *= 10;
        testX ^= worldSeed;
        testY ^= worldSeed;
        return testX % freqSqrt == 0 && testY % freqSqrt == 0;
    }
    private void updateVectors() {
        forwardX = Math.cos(yaw) * Math.cos(pitch);
        forwardY = Math.sin(yaw) * Math.cos(pitch);
        forwardZ = Math.sin(pitch);
        rightX = -Math.sin(yaw);
        rightY = Math.cos(yaw);
        upX = -Math.cos(yaw) * Math.sin(pitch);
        upY = -Math.sin(yaw) * Math.sin(pitch);
        upZ = Math.cos(pitch);
    }
    private double[] project(double fixedX, double fixedY, double fixedZ) {
        double diffX = fixedX - cameraX;
        double diffY = fixedY - cameraY;
        double diffZ = fixedZ - cameraZ;
        double xCam = diffX * rightX + diffY * rightY;
        double yCam = diffX * upX + diffY * upY + diffZ * upZ;
        double zCam = diffX * forwardX + diffY * forwardY + diffZ * forwardZ;
        // Behind camera or too close
        if (zCam <= clip) {
            return null;
        }
        double screenX = screenWidth / 2.0
        + focalLength * xCam / zCam;
        double screenY = screenHeight / 2.0
        - focalLength * yCam / zCam;
        return new double[]{screenX, screenY};
    }
    private Color avgColor(Color... colors) {
        int redSum = 0, greenSum = 0, blueSum = 0;
        for (Color c : colors) {
            redSum += c.getRed();
            greenSum += c.getGreen();
            blueSum += c.getBlue();
        }
        redSum /= colors.length;
        greenSum /= colors.length;
        blueSum /= colors.length;
        return new Color(redSum, greenSum, blueSum);
    }
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        List<RenderQuad> visibleQuads = new ArrayList<>();
        for (Chunk[] row : loadedSquare) {
            for (Chunk chunk : row) {

            }
        }
        // Painter's algorithm: farthest quads drawn first
        visibleQuads.sort((a, b) -> Double.compare(b.avgDistSq(), a.avgDistSq()));
        for (RenderQuad rq : visibleQuads) {
            g2d.setColor(rq.color());
            g2d.fill(rq.path());
            if (showGrid) {
                g2d.setColor(rq.color().darker());
                g2d.draw(rq.path());
            }
        }
    }
}
public class GamePrototype {
    public static void main(String[] args) {
        System.out.println("Loading...");
        SwingUtilities.invokeLater(() -> {
            String seedInput = JOptionPane.showInputDialog(null, "Seed: ");
            JFrame frame = new JFrame("GamePrototype.java");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            long seed = Math.round((Math.random() * 2 - 1) * Long.MAX_VALUE);
            if (seedInput != null && !seedInput.trim().isEmpty()) {
                try {
                    seed = Long.parseLong(seedInput, 16);
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(null, "Invalid seed format", ":(", JOptionPane.ERROR_MESSAGE);
                }
            }
            Renderer renderer = new Renderer(seed);
            frame.add(renderer);
            renderer.requestFocusInWindow();
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
        System.out.println("Successful!");
    }
}
