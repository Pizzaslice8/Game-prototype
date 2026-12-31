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
import java.util.Arrays;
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
class Renderer extends JPanel {
    private final long worldSeed;
    private final int rd = 3;
    private final int chunkSize = 8;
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
    private final Color hill = new Color(114, 165, 101); // pale green
    private final Color bush = new Color(41, 150, 27); // dark green
    private final Color canopy = new Color(30, 94, 47); // really dark green
    private final Color stem = new Color(94, 70, 62); // dark brown
    private final Dimension windowSize = new Dimension(screenWidth, screenHeight);
    private final Runtime runtime = Runtime.getRuntime();
    private final Path2D.Double path = new Path2D.Double();
    private final double[][] loadedSquare = new double[rd*chunkSize*per*2][rd*chunkSize*per*2];
    private final double[][] visibleQuads = new double[rd*rd*chunkSize*chunkSize*per*per*4][10];
    private int minX = -1 * rd * chunkSize;
    private int minY = -1 * rd * chunkSize;
    private boolean showDebug = false;
    private double cameraX = 0.01;
    private double cameraY = 0.01;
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
    private double p1x, p1y, p2x, p2y, p3x, p3y, p4x, p4y;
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
                    double xBefore = cameraX;
                    double yBefore = cameraY;
                    cameraX += dx;
                    cameraY += dy;
                    int gridX = (int) Math.round((cameraX - minX) * per);
                    int gridY = (int) Math.round((cameraY - minY) * per);
                    cameraZ = 3.0 + loadedSquare[gridX][gridY];
                    int chunkXBefore = (int) Math.round(xBefore / chunkSize);
                    int chunkYBefore = (int) Math.round(yBefore / chunkSize);
                    int chunkXAfter = (int) Math.round(cameraX / chunkSize);
                    int chunkYAfter = (int) Math.round(cameraY / chunkSize);
                    if (chunkXAfter > chunkXBefore) {
                        minX += chunkSize;
                        update();
                    }
                    if (chunkXAfter < chunkXBefore) {
                        minX -= chunkSize;
                        update();
                    }
                    if (chunkYAfter > chunkYBefore) {
                        minY += chunkSize;
                        update();
                    }
                    if (chunkYAfter < chunkYBefore) {
                        minY -= chunkSize;
                        update();
                    }
                }
                if (key == KeyEvent.VK_Y) showDebug = !showDebug;
                repaint();
            }
        });
        update();
    }
    private void update() {
        for (int i = 0; i < loadedSquare.length; i++) {
            for (int j = 0; j < loadedSquare.length; j++) {
                double realX = grain * i + minX;
                double realY = grain * j + minY;
                loadedSquare[i][j] = 0.0;
            }
        }
    }
    private long chaos(long input) {
        long z = input + 0x9e3779b97f4a7c15L;
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }
    private int hillTest(int gridX, int gridY) {
        //between 3 and 8
        long chaosX = chaos(gridX);
        long chaosY = chaos(gridY);
        long use = (chaosX ^ chaosY) ^ worldSeed;
        long mod = use % (hillFrequency * 5);
        if (mod <= 5) return (int) mod + 3;
        return 0;
    }
    private double gaussianHill(double relativeX, double relativeY, double size) {
        return size * Math.exp(-1
        * (relativeX * relativeX + relativeY * relativeY)
        / (size * size));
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
    private void project(double fixedX, double fixedY, double fixedZ, int pointid) {
        double diffX = fixedX - cameraX;
        double diffY = fixedY - cameraY;
        double diffZ = fixedZ - cameraZ;
        double xCam = diffX * rightX + diffY * rightY;
        double yCam = diffX * upX + diffY * upY + diffZ * upZ;
        double zCam = diffX * forwardX + diffY * forwardY + diffZ * forwardZ;
        double screenX = 1e38;
        double screenY = 1e38;
        // Behind camera or too close
        if (zCam > clip) {
            screenX = screenWidth / 2.0
            + focalLength * xCam / zCam;
            screenY = screenHeight / 2.0
            - focalLength * yCam / zCam;
        }
        switch (pointid) {
            case 1:
                p1x = screenX;
                p1y = screenY;
                break;
            case 2:
                p2x = screenX;
                p2y = screenY;
                break;
            case 3:
                p3x = screenX;
                p3y = screenY;
                break;
            case 4:
                p4x = screenX;
                p4y = screenY;
                break;
        }
    }
    private byte[] serialize(Serializable s) {
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bos)) {
            out.writeObject(s);
            out.flush();
            return bos.toByteArray();
        } catch (IOException ioe) {
            JOptionPane.showMessageDialog(
                null,
                "Crashed: Chunk deserialization failed",
                null,
                JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        }
        return null;
    }
    private Serializable unserialize(byte[] bytes) {
        try (ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
        ObjectInputStream in = new ObjectInputStream(bis)) {
            return (Serializable) in.readObject();
        } catch (IOException ioe) {
            JOptionPane.showMessageDialog(
                null,
                "Crashed: Chunk serialization failed",
                null,
                JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        } catch (ClassNotFoundException c) {}
        return null;
    }
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (showDebug) {
            g.drawString("x: " + (Math.round(cameraX * 100.0) / 100.0)
            + " y: " + (Math.round(cameraY * 100.0) / 100.0)
            + " z: " + (Math.round(cameraZ * 100.0) / 100.0), 15, 25);
            g.drawString("Pitch: " + (Math.round(pitch * 100.0) / 100.0), 15, 40);
            g.drawString("Yaw: " + (Math.round(yaw * 100.0) / 100.0), 15, 55);
            g.drawString("Render distance: " + rd, 15, 70);
            g.drawString("Grain: " + per, 15, 85);
            g.drawString("Grid size: " + loadedSquare.length + "x" + loadedSquare[0].length, 15, 100);
        }
        Graphics2D g2d = (Graphics2D) g;
        int counter = 0;
        for (int i = 0; i < loadedSquare.length-1; i++) {
            for (int j = 0; j < loadedSquare.length-1; j++) {
                double realX = grain * i + minX;
                double realY = grain * j + minY;
                double realZ = loadedSquare[i][j];
                project(realX, realY, loadedSquare[i][j], 1);
                project(realX + grain, realY, loadedSquare[i+1][j], 2);
                project(realX + grain, realY + grain, loadedSquare[i+1][j+1], 3);
                project(realX, realY + grain, loadedSquare[i][j+1], 4);
                if (p1x < 1e37 && p1y < 1e37 && p2x < 1e37 && p2y < 1e37
                && p3x < 1e37 && p3y < 1e37 && p4x < 1e37 && p4y < 1e37) {
                    double avgX = realX + grain / 2.0;
                    double avgY = realY + grain / 2.0;
                    double avgZ = (
                        loadedSquare[i][j]
                        + loadedSquare[i+1][j]
                        + loadedSquare[i+1][j+1]
                        + loadedSquare[i][j+1]
                    ) / 4.0;
                    double dx = avgX - cameraX;
                    double dy = avgY - cameraY;
                    double dz = avgZ - cameraZ;
                    double distSq = dx * dx + dy * dy + dz * dz;
                    visibleQuads[counter][0] = p1x;
                    visibleQuads[counter][1] = p1y;
                    visibleQuads[counter][2] = p2x;
                    visibleQuads[counter][3] = p2y;
                    visibleQuads[counter][4] = p3x;
                    visibleQuads[counter][5] = p3y;
                    visibleQuads[counter][6] = p4x;
                    visibleQuads[counter][7] = p4y;
                    visibleQuads[counter][8] = distSq;
                    visibleQuads[counter][9] = 0.0;
                    counter++;
                }
            }
        }
        // Painter's algorithm: farthest quads drawn first
        Arrays.sort(visibleQuads, (a, b) -> Double.compare(b[8], a[8]));
        if (showDebug) {
            double max = Math.round(runtime.maxMemory() / (10.24 * 1024.0)) / 100.0;
            double total = Math.round(runtime.totalMemory() / (10.24 * 1024.0)) / 100.0;
            double free = Math.round(runtime.freeMemory() / (10.24 * 1024.0)) / 100.0;
            double used = Math.round((total - free) * 100.0) / 100.0;
            double freeTotal = Math.round((max - used) * 100.0) / 100.0;
            g.drawString("Shapes on screen: " + counter, 15, 115);
            g.drawString("Max heap: " + max + "MB", 15, 130);
            g.drawString("Used heap: " + used + "MB", 15, 145);
            g.drawString("Total free heap: " + freeTotal + "MB", 15, 160);
        }
        for (double[] rq : visibleQuads) {
            path.reset();
            if (rq[9] < -0.9) break;
            if (Math.abs(rq[9]) < 0.001) g2d.setColor(ground);
            else if (Math.abs(rq[9] - 1.0) < 0.001) g2d.setColor(hill);
            else if (Math.abs(rq[9] - 2.0) < 0.001) g2d.setColor(bush);
            else if (Math.abs(rq[9] - 3.0) < 0.001) g2d.setColor(canopy);
            else if (Math.abs(rq[9] - 4.0) < 0.001) g2d.setColor(stem);
            path.moveTo(rq[0], rq[1]);
            path.lineTo(rq[2], rq[3]);
            path.lineTo(rq[4], rq[5]);
            path.lineTo(rq[6], rq[7]);
            g2d.fill(path);
            if (showDebug) {
                g2d.setColor(Color.GRAY);
                g2d.draw(path);
            }
            //reset
            rq[9] = -1.0;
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
                    JOptionPane.showMessageDialog(
                        null,
                        "Invalid seed format",
                        null,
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
