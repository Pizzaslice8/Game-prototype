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
import java.io.Serializable;
import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ObjectInputStream;
import java.io.IOException;

/*

PASTE INTO TERMINAL:
& "C:\Users\cbh5981\Documents\jdk-27\bin\java.exe" "C:\Users\cbh5981\Documents\Game-prototype\GamePrototype.java"

*/
class Chunk implements Serializable {
    public int minX;
    public int minY;
    public double[][] zCoords;
    public Color[][] colors;
    public Chunk(int minX, int minY, double[][] zCoords, Color[][] colors) {
        this.minX = minX;
        this.minY = minY;
        this.zCoords = new double[zCoords.length][zCoords.length];
        this.colors = new Color[colors.length][colors.length];
        for (int i = 0; i < zCoords.length; i++)
        System.arraycopy(zCoords[i], 0, this.zCoords[i], 0, zCoords.length);
        for (int i = 0; i < colors.length; i++)
        System.arraycopy(colors[i], 0, this.colors[i], 0, colors.length);
    }
    public Chunk(byte[] bytes) {
        try (ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
        ObjectInputStream in = new ObjectInputStream(bis)) {
            Chunk copy = (Chunk) in.readObject();
            this.minX = copy.minX;
            this.minY = copy.minY;
            this.zCoords = new double[copy.zCoords.length][copy.zCoords.length];
            this.colors = new Color[copy.colors.length][copy.colors.length];
            for (int i = 0; i < copy.zCoords.length; i++)
            System.arraycopy(copy.zCoords[i], 0, this.zCoords[i], 0, copy.zCoords.length);
            for (int i = 0; i < copy.colors.length; i++)
            System.arraycopy(copy.colors[i], 0, this.colors[i], 0, copy.colors.length);
        } catch (IOException ioe) {
            JOptionPane.showMessageDialog(
                null,
                "Crashed: Chunk serialization failed",
                ":(",
                JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        } catch (ClassNotFoundException c) {}
    }
    public byte[] getBytes() {
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bos)) {
            out.writeObject(this);
            out.flush();
            return bos.toByteArray();
        } catch (IOException ioe) {
            JOptionPane.showMessageDialog(
                null,
                "Crashed: Chunk deserialization failed",
                ":(",
                JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        }
        return null;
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
    private final int rd = 2;
    private final int chunkSize = 16;
    private final int per = 3;
    private final double grain = 0.33333;
    private final int hillFrequency = 625 * per * per;
    private final double hillSize = 1.0;
    private final double fov = Math.PI / 2;
    private final int screenWidth = 1200;
    private final int screenHeight = 720;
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
    private boolean showGrid = true;
    private double cameraX = 0.0;
    private double cameraY = 0.0;
    private double cameraZ = 3.0;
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
                else if (key == KeyEvent.VK_2) pitch += (pitch > 1.56) ? 0 : 0.03;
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
        for (int i = 0; i < loadedSquare[0].length; i++) {
            for (int j = 0; j < loadedSquare[0].length; j++) {
                int minX = (i - rd) * chunkSize;
                int minY = (j - rd) * chunkSize;
                double[][] zCoords = new double[chunkSize * per + 1][chunkSize * per + 1];
                Color[][] colors = new Color[chunkSize * per + 1][chunkSize * per + 1];
                for (int k = 0; k < chunkSize * per + 1; k++) {
                    for (int l = 0; l < chunkSize * per + 1; l++) {
                        double realX = grain * k + minX;
                        double realY = grain * l + minY;
                        zCoords[k][l] = 5 * Math.sin(realX * 0.02) * Math.cos(realY * 0.02); // rolling hills
                        colors[k][l] = ground;
                        for (double testX = realX - hillSize; testX < realX + hillSize; testX += grain) {
                            for (double testY = realY - hillSize; testY < realY + hillSize; testY += grain) {
                                if (!hillTest(testX, testY)) continue;
                                double relX = realX - testX;
                                double relY = realY - testY;
                                //if ((relX * relX + relY * relY) > (hillSize * hillSize)) continue;
                                zCoords[k][l] += hillSize * Math.exp(
                                    -1
                                    * (relX * relX + relY * relY)
                                    / (hillSize * hillSize)
                                );
                                colors[k][l] = hill;
                            }
                        }
                    }
                }
                loadedSquare[i][j] = new Chunk(minX, minY, zCoords, colors);
            }
        }
    }
    private long chaos(long input) {
        long z = input + 0x9e3779b97f4a7c15L;
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }
    private boolean hillTest(double x, double y) {
        long snapX = Math.round(x * per);
        long snapY = Math.round(y * per);
        long chaosX = chaos(snapX);
        long chaosY = chaos(snapY);
        long use = (chaosX ^ chaosY) ^ worldSeed;
        return (use % hillFrequency) == 0;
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
                if (chunk == null) continue;
                for (int i = 0; i < chunk.zCoords.length-1; i++) {
                    for (int j = 0; j < chunk.zCoords[0].length-1; j++) {
                        double realX = grain * i + chunk.minX;
                        double realY = grain * j + chunk.minY;
                        double realZ = chunk.zCoords[i][j];
                        double[] p1 = project(realX, realY, chunk.zCoords[i][j]);
                        double[] p2 = project(realX + grain, realY, chunk.zCoords[i+1][j]);
                        double[] p3 = project(realX + grain, realY + grain, chunk.zCoords[i+1][j+1]);
                        double[] p4 = project(realX, realY + grain, chunk.zCoords[i][j+1]);
                        if (p1 != null && p2 != null && p3 != null && p4 != null) {
                            Path2D.Double path = new Path2D.Double();
                            path.moveTo(p1[0], p1[1]);
                            path.lineTo(p2[0], p2[1]);
                            path.lineTo(p3[0], p3[1]);
                            path.lineTo(p4[0], p4[1]);
                            double avgX = realX + grain / 2.0;
                            double avgY = realY + grain / 2.0;
                            double avgZ = (
                                chunk.zCoords[i][j]
                                + chunk.zCoords[i+1][j]
                                + chunk.zCoords[i+1][j+1]
                                + chunk.zCoords[i][j+1]
                            ) / 4.0;
                            double dx = avgX - cameraX;
                            double dy = avgY - cameraY;
                            double dz = avgZ - cameraZ;
                            double distSq = dx * dx + dy * dy + dz * dz;
                            Color fill = avgColor(
                                chunk.colors[i][j],
                                chunk.colors[i+1][j],
                                chunk.colors[i+1][j+1],
                                chunk.colors[i][j+1]
                            );
                            visibleQuads.add(new RenderQuad(path, distSq, fill));
                        }
                    }
                }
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
class GamePrototype {
    static void main(String[] args) {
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
                    JOptionPane.showMessageDialog(
                        null,
                        "Invalid seed format",
                        ":(",
                        JOptionPane.ERROR_MESSAGE
                    );
                    System.exit(1);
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
public class Main {
    public static void main(String[] args) {
        GamePrototype.main(args);
    }
}
