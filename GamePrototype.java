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
    private final float grain = 0.33333f;
    private final int hillFrequency = 625 * per * per;
    private final float hillSize = 1.0f;
    private final float fov = (float) (Math.PI / 2);
    private final int screenWidth = 1200;
    private final int screenHeight = 720;
    private final float focalLength = (float) ((screenWidth / 2.0f) / Math.tan(fov / 2.0f));
    private final float clip = 0.01f;
    private final Color sky = new Color(185, 220, 245);
    private final Color ground = new Color(96, 185, 68); // brighter green
    private final Color hill = new Color(114, 165, 101); // pale green
    private final Color bush = new Color(41, 150, 27); // dark green
    private final Color canopy = new Color(30, 94, 47); // really dark green
    private final Color stem = new Color(94, 70, 62); // dark brown
    private final Dimension windowSize = new Dimension(screenWidth, screenHeight);
    private final Runtime runtime = Runtime.getRuntime();
    private final Path2D.Double path = new Path2D.Double();
    private final float[][] renderedSquare = new float[rd*chunkSize*per*2][rd*chunkSize*per*2];
    private final float[][] visibleQuads = new float[rd*rd*chunkSize*chunkSize*per*per*4][10];
    private int minX = -1 * rd * chunkSize;
    private int minY = -1 * rd * chunkSize;
    private boolean showDebug = false;
    private float cameraX = 0.01f;
    private float cameraY = 0.01f;
    private float cameraZ = 3.0f;
    private float pitch = 0.0f;
    private float yaw = 0.0f;
    private float forwardX = 1.0f;
    private float forwardY = 0.0f;
    private float forwardZ = 0.0f;
    private float rightX = 0.0f;
    private float rightY = 1.0f;
    private float upX = 0.0f;
    private float upY = 0.0f;
    private float upZ = 1.0f;
    private float p1x, p1y, p2x, p2y, p3x, p3y, p4x, p4y;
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
                if (key == KeyEvent.VK_Q) yaw -= 0.03f;
                else if (key == KeyEvent.VK_E) yaw += 0.03f;
                else if (key == KeyEvent.VK_X) pitch -= (pitch < -1.56f) ? 0.0f : 0.03f;
                else if (key == KeyEvent.VK_2) pitch += (pitch > 1.56f) ? 0.0f : 0.03f;
                else {
                    float dx = 0.0f, dy = 0.0f;
                    switch(key) {
                        case KeyEvent.VK_A:
                            dx = -0.5f * rightX;
                            dy = -0.5f * rightY;
                            break;
                        case KeyEvent.VK_D:
                            dx = 0.5f * rightX;
                            dy = 0.5f * rightY;
                            break;
                        case KeyEvent.VK_S:
                            dx = -0.5f * forwardX;
                            dy = -0.5f * forwardY;
                            break;
                        case KeyEvent.VK_W:
                            dx = 0.5f * forwardX;
                            dy = 0.5f * forwardY;
                            break;
                    }
                    float xBefore = cameraX;
                    float yBefore = cameraY;
                    cameraX += dx;
                    cameraY += dy;
                    int gridX = (int) Math.round((cameraX - minX) * per);
                    int gridY = (int) Math.round((cameraY - minY) * per);
                    cameraZ = 3.0f + renderedSquare[gridX][gridY];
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
    private long chaos(long input) {
        long z = input + 0x9e3779b97f4a7c15L;
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }
    private int hillTest(float x, float y) {
        //between 3 and 8
        long chaosX = chaos(Math.round(x*per));
        long chaosY = chaos(Math.round(y*per));
        long use = (chaosX ^ chaosY) ^ worldSeed;
        long mod = use % (hillFrequency * 5);
        if (mod <= 5) return (int) mod + 3;
        return 0;
    }
    private float gaussianHill(float relativeX, float relativeY, float size) {
        return (float) (size * Math.exp(-1
        * (relativeX * relativeX + relativeY * relativeY)
        / (size * size)));
    }
    private void update() {
        for (int i = -1 * chunkSize * per;
        i < chunkSize * per + renderedSquare.length; i++) {
            for (int j = -1 * chunkSize * per;
            j < chunkSize * per + renderedSquare.length; j++) {
                float realX = grain * i + minX;
                float realY = grain * j + minY;
                if (i >= 0 && i < renderedSquare.length
                && j >= 0 && j < renderedSquare.length)
                renderedSquare[i][j] = 0.0f;
                int hillRadius = hillTest(realX, realY);
                if (hillRadius > 0) {
                    for (int k = i - 2 * hillRadius * per; k < i + 2 * hillRadius * per; k++) {
                        for (int l = j - 2 * hillRadius * per; l < j + 2 * hillRadius * per; l++) {
                            float pointX = grain * k + minX;
                            float pointY = grain * l + minY;
                            if (k >= 0 && k < renderedSquare.length
                            && l >= 0 && l < renderedSquare.length)
                            renderedSquare[k][l] += gaussianHill(
                                Math.abs(pointX - realX),
                                Math.abs(pointY - realY),
                                hillRadius
                            );
                        }
                    }
                }
            }
        }
    }
    private void updateVectors() {
        forwardX = (float) (Math.cos(yaw) * Math.cos(pitch));
        forwardY = (float) (Math.sin(yaw) * Math.cos(pitch));
        forwardZ = (float) (Math.sin(pitch));
        rightX = (float) (-Math.sin(yaw));
        rightY = (float) (Math.cos(yaw));
        upX = (float) (-Math.cos(yaw) * Math.sin(pitch));
        upY = (float) (-Math.sin(yaw) * Math.sin(pitch));
        upZ = (float) (Math.cos(pitch));
    }
    private void project(float fixedX, float fixedY, float fixedZ, int pointid) {
        float diffX = fixedX - cameraX;
        float diffY = fixedY - cameraY;
        float diffZ = fixedZ - cameraZ;
        float xCam = diffX * rightX + diffY * rightY;
        float yCam = diffX * upX + diffY * upY + diffZ * upZ;
        float zCam = diffX * forwardX + diffY * forwardY + diffZ * forwardZ;
        float screenX = 1e38f;
        float screenY = 1e38f;
        // Behind camera or too close
        if (zCam > clip) {
            screenX = screenWidth / 2.0f
            + focalLength * xCam / zCam;
            screenY = screenHeight / 2.0f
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
            g.drawString("x: " + (Math.round(cameraX * 100.0f) / 100.0f)
            + " y: " + (Math.round(cameraY * 100.0f) / 100.0f)
            + " z: " + (Math.round(cameraZ * 100.0f) / 100.0f), 15, 25);
            g.drawString("Pitch: " + (Math.round(pitch * 100.0f) / 100.0f), 15, 40);
            g.drawString("Yaw: " + (Math.round(yaw * 100.0f) / 100.0f), 15, 55);
            g.drawString("Render distance: " + rd, 15, 70);
            g.drawString("Grain: " + per, 15, 85);
            g.drawString("Grid size: " + renderedSquare.length + "x" + renderedSquare[0].length, 15, 100);
        }
        Graphics2D g2d = (Graphics2D) g;
        int counter = 0;
        for (int i = 0; i < renderedSquare.length-1; i++) {
            for (int j = 0; j < renderedSquare.length-1; j++) {
                float realX = grain * i + minX;
                float realY = grain * j + minY;
                float realZ = renderedSquare[i][j];
                project(realX, realY, renderedSquare[i][j], 1);
                project(realX + grain, realY, renderedSquare[i+1][j], 2);
                project(realX + grain, realY + grain, renderedSquare[i+1][j+1], 3);
                project(realX, realY + grain, renderedSquare[i][j+1], 4);
                if (p1x < 1e37f && p1y < 1e37f && p2x < 1e37f && p2y < 1e37f
                && p3x < 1e37f && p3y < 1e37f && p4x < 1e37f && p4y < 1e37f) {
                    float avgX = realX + grain / 2.0f;
                    float avgY = realY + grain / 2.0f;
                    float avgZ = (
                        renderedSquare[i][j]
                        + renderedSquare[i+1][j]
                        + renderedSquare[i+1][j+1]
                        + renderedSquare[i][j+1]
                    ) / 4.0f;
                    float dx = avgX - cameraX;
                    float dy = avgY - cameraY;
                    float dz = avgZ - cameraZ;
                    float distSq = dx * dx + dy * dy + dz * dz;
                    visibleQuads[counter][0] = p1x;
                    visibleQuads[counter][1] = p1y;
                    visibleQuads[counter][2] = p2x;
                    visibleQuads[counter][3] = p2y;
                    visibleQuads[counter][4] = p3x;
                    visibleQuads[counter][5] = p3y;
                    visibleQuads[counter][6] = p4x;
                    visibleQuads[counter][7] = p4y;
                    visibleQuads[counter][8] = distSq;
                    visibleQuads[counter][9] = 0.0f;
                    counter++;
                }
            }
        }
        // Painter's algorithm: farthest quads drawn first
        Arrays.sort(visibleQuads, (a, b) -> Double.compare(b[8], a[8]));
        if (showDebug) {
            float max = Math.round(runtime.maxMemory() / (10.24f * 1024.0f)) / 100.0f;
            float total = Math.round(runtime.totalMemory() / (10.24f * 1024.0f)) / 100.0f;
            float free = Math.round(runtime.freeMemory() / (10.24f * 1024.0f)) / 100.0f;
            float used = Math.round((total - free) * 100.0f) / 100.0f;
            float freeTotal = Math.round((max - used) * 100.0f) / 100.0f;
            g.drawString("Shapes on screen: " + counter, 15, 115);
            g.drawString("Max heap: " + max + "MB", 15, 130);
            g.drawString("Used heap: " + used + "MB", 15, 145);
            g.drawString("Total free heap: " + freeTotal + "MB", 15, 160);
        }
        for (float[] rq : visibleQuads) {
            path.reset();
            if (rq[9] < -0.9f) break;
            if (Math.abs(rq[9]) < 0.001f) g2d.setColor(ground);
            else if (Math.abs(rq[9] - 1.0f) < 0.001f) g2d.setColor(hill);
            else if (Math.abs(rq[9] - 2.0f) < 0.001f) g2d.setColor(bush);
            else if (Math.abs(rq[9] - 3.0f) < 0.001f) g2d.setColor(canopy);
            else if (Math.abs(rq[9] - 4.0f) < 0.001f) g2d.setColor(stem);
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
            rq[9] = -1.0f;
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
