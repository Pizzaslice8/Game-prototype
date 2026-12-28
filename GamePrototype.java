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
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.Arrays;
import java.util.Random;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectInputStream;
import java.io.IOException;
import java.io.Serializable;

/*

PASTE INTO TERMINAL:
& "C:\Users\cbh5981\Documents\jdk-27\bin\java.exe" "C:\Users\cbh5981\Documents\Game-prototype\GamePrototype.java"

*/
interface CompileTime {
    int rd = 2;
    int per = 3;
    double grain = 0.33333;
    Color sky = new Color(185, 220, 245);
    Color ground = new Color(96, 185, 68); // brighter green
    Color hill = new Color(114, 165, 101); // really pale, unsaturated green
    Color valley = new Color(55, 130, 77); // almost turquoise
    Color bush = new Color(41, 150, 27); // dark green
    Color canopyGreen = new Color(30, 94, 47); // really dark green
    Color stem = new Color(94, 70, 62); // dark brown
    Dimension windowSize = new Dimension(1000, 600);
    List<Chunk> loadedChunks = new ArrayList<>();
}
class Chunk implements Serializable {
    private final int chunkX;
    private final int chunkY;
    private final double[][] terrain;
    Chunk(int chunkX, int chunkY, double[][] terrain) {
        this.chunkX = chunkX;
        this.chunkY = chunkY;
        this.terrain = terrain;
    }
}
class Renderer extends JPanel implements CompileTime {
    private record RenderQuad(Path2D.Double path, double avgDistSq, Color color) {}
    private boolean showGrid = false;
    Renderer() {
        setPreferredSize(windowSize);
        setBackground(sky); // sky tint
        setFocusable(true);
        /*addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                GamePrototype.updateVectors();
                int key = e.getKeyCode();
                if (key == KeyEvent.VK_Q) GamePrototype.yaw -= 0.03;
                else if (key == KeyEvent.VK_E) GamePrototype.yaw += 0.03;
                else if (key == KeyEvent.VK_X) GamePrototype.pitch -= (GamePrototype.pitch < -1.56) ? 0 : 0.03;
                else if (key == KeyEvent.VK_2) GamePrototype.pitch += (GamePrototype.pitch > 1.56) ? 0 : 0.03;
                else {
                    double dx = 0.0, dy = 0.0;
                    switch(key) {
                        case KeyEvent.VK_A:
                            dx = -0.5 * GamePrototype.right[0];
                            dy = -0.5 * GamePrototype.right[1];
                            break;
                        case KeyEvent.VK_D:
                            dx = 0.5 * GamePrototype.right[0];
                            dy = 0.5 * GamePrototype.right[1];
                            break;
                        case KeyEvent.VK_S:
                            dx = -0.5 * GamePrototype.forward[0];
                            dy = -0.5 * GamePrototype.forward[1];
                            break;
                        case KeyEvent.VK_W:
                            dx = 0.5 * GamePrototype.forward[0];
                            dy = 0.5 * GamePrototype.forward[1];
                            break;
                    }
                    GamePrototype.x += dx;
                    GamePrototype.y += dy;
                }
                int gridX = (int) Math.round(GamePrototype.x * per) - minGrain;
                int gridY = (int) Math.round(GamePrototype.y * per) - minGrain;
                GamePrototype.z = wholeWorld[gridX][gridY] + 3.0;
                if (key == KeyEvent.VK_Y) showGrid = !showGrid;
                repaint();
            }
        });*/
    }
    Color avgColor(Color... colors) {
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
public class GamePrototype implements CompileTime {
    public static void main(String[] args) {
        System.out.println("Loading...");
        SwingUtilities.invokeLater(() -> {
            String seedInput = JOptionPane.showInputDialog(null, "Seed: ");
            if (seedInput != null && !seedInput.trim().isEmpty()) {
                try {
                    startWorld(Long.parseLong(seedInput, 16));
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(null, "Invalid seed format", ":(", JOptionPane.ERROR_MESSAGE);
                }
            } else startWorld(Math.round((Math.random() * 2 - 1) * Long.MAX_VALUE));
            JFrame frame = new JFrame("GamePrototype.java");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            Renderer renderer = new Renderer();
            frame.add(renderer);
            renderer.requestFocusInWindow();
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
        System.out.println("Successful!");
    }
    static void startWorld(long worldSeed) {
        Random rng = new Random(worldSeed);

    }
    static final double fov = Math.PI / 2;
    static final double screenWidth = 1000;
    static final double screenHeight = 600;
    static double x = 0.0;
    static double y = 0.0;
    static double z = 3.0;
    static double pitch = 0.0;
    static double yaw = 0.0;
    static double[] forward = {
        Math.cos(yaw) * Math.cos(pitch),
        Math.sin(yaw) * Math.cos(pitch),
        Math.sin(pitch)
    };
    static double[] right = {
        -Math.sin(yaw),
        Math.cos(yaw),
        0
    };
    static double[] up = {
        -Math.cos(yaw) * Math.sin(pitch),
        -Math.sin(yaw) * Math.sin(pitch),
        Math.cos(pitch)
    };
    static double focalLength = (screenWidth / 2.0) / Math.tan(fov / 2.0);
    static double clip = 0.1;
    static void updateVectors() {
        forward[0] = Math.cos(yaw) * Math.cos(pitch);
        forward[1] = Math.sin(yaw) * Math.cos(pitch);
        forward[2] = Math.sin(pitch);
        right[0] = -Math.sin(yaw);
        right[1] = Math.cos(yaw);
        up[0] = -Math.cos(yaw) * Math.sin(pitch);
        up[1] = -Math.sin(yaw) * Math.sin(pitch);
        up[2] = Math.cos(pitch);
    }
    static double dotProduct(double[] u, double[] v) {
        double output = 0.0;
        for (int i = 0; i < 3; i++) output += u[i] * v[i];
        return output;
    }
    static double[] project(double fixedX, double fixedY, double fixedZ) {
        double[] diffVector = {
            fixedX - x,
            fixedY - y,
            fixedZ - z
        };
        double xCam = dotProduct(diffVector, right);
        double yCam = dotProduct(diffVector, up);
        double zCam = dotProduct(diffVector, forward);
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
    static void unload(Chunk chunk) {
        byte[] bytes;
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bos)) {
            out.writeObject(chunk);
            out.flush();
            bytes = bos.toByteArray();
        } catch (IOException ioe) {
            JOptionPane.showMessageDialog(null, "Crashed: chunk serialization failed", ":(", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
    static void load(byte[] bytes) {
        Chunk chunk;
        try (ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
        ObjectInputStream in = new ObjectInputStream(bis)) {
            chunk = (Chunk) in.readObject();
        } catch (IOException ioe) {
            JOptionPane.showMessageDialog(null, "Crashed: chunk serialization failed", ":(", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        } catch (ClassNotFoundException c) {
            JOptionPane.showMessageDialog(null, "Crashed: Debug: need class Chunk", ":(", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
