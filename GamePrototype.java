import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.Arrays;
import java.util.Random;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/*

PASTE INTO TERMINAL:
& "C:\Users\cbh5981\Documents\jdk-27\bin\java.exe" "C:\Users\cbh5981\Documents\Game-prototype\GamePrototype.java"

*/
interface CompileTime {
    int rd = 2;
    int per = 3;
    double grain = 0.33333;
    Color ground = new Color(96, 185, 68); // brighter green
    Color hill = new Color(114, 165, 101); // really pale, unsaturated green
    Color valley = new Color(55, 130, 77); // almost turquoise
    Color bush = new Color(41, 150, 27); // dark green
    Color canopyGreen = new Color(30, 94, 47); // really dark green
    Color stem = new Color(94, 70, 62); // dark brown
    double[][] wholeWorld = new double[577][577]; //(rd * 2 - 1) * 64 * per
    int minGrain = -288; //half of wholeWorld dimension
    Color[][] colors = new Color[577][577];
    List<Double> treeStemX = new ArrayList<>();
    List<Double> treeStemY = new ArrayList<>();
    List<double[][]> trees = new ArrayList<>();
}
class World implements CompileTime {
    World() {
        this(Math.round((Math.random() * 2 - 1) * Long.MAX_VALUE));
    }
    World(long worldSeed) {
        Random rng = new Random(worldSeed);
        for (int i = 1 - rd; i <= rd - 1; i++) {
            for (int j = 1 - rd; j <= rd - 1; j++) {
                int terrainQuantity = Math.abs(rng.nextInt()) % 4; //max 3 terrain features
                int bushQuantity = Math.abs(rng.nextInt()) % 26; //max 25 bushes
                int treeQuantity = Math.abs(rng.nextInt()) % 19; //max 18 trees
                for (int sp = 0; sp < terrainQuantity; sp++) {
                    double fx = (rng.nextDouble() * 64.0) - 32.0;
                    double fy = (rng.nextDouble() * 64.0) - 32.0;
                    double fsize = rng.nextDouble() * 20.0 + 5.0;
                    int ftype = Math.abs(rng.nextInt()) % 3;
                    for (double relX = -fsize; relX < fsize; relX += grain) {
                        for (double relY = -fsize; relY < fsize; relY += grain) {
                            double sqDiff = (fsize * fsize) - (relX * relX) - (relY * relY);
                            if (sqDiff > 0) {
                                double realX = i * 64 + fx + relX;
                                double realY = j * 64 + fy + relY;
                                int gridX = (int) (Math.round(realX * per) - minGrain);
                                int gridY = (int) (Math.round(realY * per) - minGrain);
                                if (gridX >= 0 && gridY >= 0 && gridX < 577 && gridY < 577) {
                                    wholeWorld[gridX][gridY] += switch (ftype) {
                                        case 0 -> fsize * Math.exp((-0.3 / fsize) * (relX * relX + relY * relY));
                                        case 1 -> -fsize * Math.exp((-0.3 / fsize) * (relX * relX / 3 + relY * relY * 2));
                                        case 2 -> -fsize * Math.exp((-0.3 / fsize) * (relX * relX * 2 + relY * relY / 3));
                                        default -> 0.0;
                                    };
                                    colors[gridX][gridY] = switch (ftype) {
                                        case 0 -> hill;
                                        case 1, 2 -> valley;
                                        default -> ground;
                                    };
                                }
                            }
                        }
                    }
                }
                for (int k = 0; k < bushQuantity; k++) {
                    double bx = (rng.nextDouble() * 64.0) - 32.0;
                    double by = (rng.nextDouble() * 64.0) - 32.0;
                    double bsize = rng.nextDouble() + 1.0;
                    for (double relX = -bsize; relX < bsize; relX += grain) {
                        for (double relY = -bsize; relY < bsize; relY += grain) {
                            double sqDiff = (bsize * bsize) - (relX * relX) - (relY * relY);
                            if (sqDiff > 0) {
                                double realX = i * 64 + bx + relX;
                                double realY = j * 64 + by + relY;
                                int gridX = (int) (Math.round(realX * per) - minGrain);
                                int gridY = (int) (Math.round(realY * per) - minGrain);
                                if (gridX >= 0 && gridY >= 0 && gridX < 577 && gridY < 577) {
                                    wholeWorld[gridX][gridY] += Math.sqrt(sqDiff);
                                    colors[gridX][gridY] = bush;
                                }
                            }
                        }
                    }
                }
                /*for (int k = 0; k < treeQuantity; k++) {
                    double tx = (rng.nextDouble() * 64.0) - 32.0;
                    double ty = (rng.nextDouble() * 64.0) - 32.0;
                    double tsize = (rng.nextDouble() * 3) + 2.0;
                    int canopySize = (int) Math.round(2.0 * tsize * grain);
                    treeStemX.add(i * 64 + tx);
                    treeStemY.add(j * 64 + ty);
                    double[][] canopy = new double[canopySize][canopySize];
                    for (double relX = -tsize; relX < tsize; relX += grain) {
                        for (double relY = -tsize; relX < tsize; relX += grain) {
                            double distSq = i * i + j * j;
                            if (distSq > tsize * tsize * 0.01 && distSq < distSq * tsize) {
                                double realX = i * 64 + tx + relX;
                                double realY = j * 64 + ty + relY;
                                int gridX = (int) (Math.round(realX * per) - minGrain);
                                int gridY = (int) (Math.round(realY * per) - minGrain);
                                if (gridX >= 0 && gridY >= 0 && gridX < canopySize && gridY < canopySize)
                                canopy[gridX][gridY] = 3 * tsize - Math.sqrt(relX * relX + relY * relY);
                            }
                        }
                    }
                    trees.add(canopy);
                }*/
            }
        }
    }
}
class Renderer extends JPanel implements CompileTime {
    private record RenderQuad(Path2D.Double path, double avgDistSq, Color color) {}
    private boolean showGrid = false;
    Renderer() {
        setPreferredSize(new Dimension(1000, 600));
        setBackground(new Color(185, 220, 245)); // sky tint
        setFocusable(true);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                GamePrototype.Camera.updateVectors();
                int key = e.getKeyCode();
                if (key == KeyEvent.VK_Q) GamePrototype.Camera.yaw -= 0.03;
                else if (key == KeyEvent.VK_E) GamePrototype.Camera.yaw += 0.03;
                else if (key == KeyEvent.VK_X) GamePrototype.Camera.pitch -= (GamePrototype.Camera.pitch < -1.56) ? 0 : 0.03;
                else if (key == KeyEvent.VK_2) GamePrototype.Camera.pitch += (GamePrototype.Camera.pitch > 1.56) ? 0 : 0.03;
                else {
                    double dx = 0.0, dy = 0.0;
                    switch(key) {
                        case KeyEvent.VK_A:
                            dx = -0.5 * GamePrototype.Camera.right[0];
                            dy = -0.5 * GamePrototype.Camera.right[1];
                            break;
                        case KeyEvent.VK_D:
                            dx = 0.5 * GamePrototype.Camera.right[0];
                            dy = 0.5 * GamePrototype.Camera.right[1];
                            break;
                        case KeyEvent.VK_S:
                            dx = -0.5 * GamePrototype.Camera.forward[0];
                            dy = -0.5 * GamePrototype.Camera.forward[1];
                            break;
                        case KeyEvent.VK_W:
                            dx = 0.5 * GamePrototype.Camera.forward[0];
                            dy = 0.5 * GamePrototype.Camera.forward[1];
                            break;
                    }
                    GamePrototype.Camera.x += dx;
                    GamePrototype.Camera.y += dy;
                }
                int gridX = (int) Math.round(GamePrototype.Camera.x * per) - minGrain;
                int gridY = (int) Math.round(GamePrototype.Camera.y * per) - minGrain;
                GamePrototype.Camera.z = wholeWorld[gridX][gridY] + 3.0;
                if (key == KeyEvent.VK_Y) showGrid = !showGrid;
                repaint();
            }
        });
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
        if (GamePrototype.world == null) return;
        Graphics2D g2d = (Graphics2D) g;
        List<RenderQuad> visibleQuads = new ArrayList<>();
        for (int i = 0; i < wholeWorld.length-1; i++) {
            for (int j = 0; j < wholeWorld[0].length-1; j++) {
                double realX = (i + minGrain) * grain;
                double realY = (j + minGrain) * grain;
                double[] p1 = GamePrototype.Camera.project(realX, realY, wholeWorld[i][j]);
                double[] p2 = GamePrototype.Camera.project(realX + grain, realY, wholeWorld[i + 1][j]);
                double[] p3 = GamePrototype.Camera.project(realX + grain, realY + grain, wholeWorld[i + 1][j + 1]);
                double[] p4 = GamePrototype.Camera.project(realX, realY + grain, wholeWorld[i][j + 1]);
                if (p1 != null && p2 != null && p3 != null && p4 != null) {
                    Path2D.Double quad = new Path2D.Double();
                    quad.moveTo(p1[0], p1[1]);
                    quad.lineTo(p2[0], p2[1]);
                    quad.lineTo(p3[0], p3[1]);
                    quad.lineTo(p4[0], p4[1]);
                    double avgX = realX + grain / 2;
                    double avgY = realY + grain / 2;
                    double avgZ = (
                        wholeWorld[i][j]
                        + wholeWorld[i + 1][j]
                        + wholeWorld[i][j + 1]
                        + wholeWorld[i + 1][j + 1]
                    ) / 0.25;
                    double dx = avgX - GamePrototype.Camera.x;
                    double dy = avgY - GamePrototype.Camera.y;
                    double dz = avgZ - GamePrototype.Camera.z;
                    double distSq = dx * dx + dy * dy + dz * dz;
                    Color fill = avgColor(
                        (colors[i][j] == null ? ground : colors[i][j]),
                        (colors[i+1][j] == null ? ground : colors[i+1][j]),
                        (colors[i][j+1] == null ? ground : colors[i][j+1]),
                        (colors[i+1][j+1] == null ? ground : colors[i+1][j+1])
                    );
                    visibleQuads.add(new RenderQuad(quad, distSq, fill));
                }
            }
        }
        for (int i = 0; i < trees.size(); i++) {
            double centerX = treeStemX.get(i);
            double centerY = treeStemY.get(i);
            double[][] canopy = trees.get(i);
            for (int j = 0; j < canopy.length-1; j++) {
                for (int k = 0; k < canopy[0].length-1; k++) {
                    double realX = centerX * grain + j - (canopy.length / 2);
                    double realY = centerY * grain + k - (canopy.length / 2);
                    double[] p1 = GamePrototype.Camera.project(realX, realY, canopy[j][k]);
                    double[] p2 = GamePrototype.Camera.project(realX + grain, realY, canopy[j+1][k]);
                    double[] p3 = GamePrototype.Camera.project(realX + grain, realY + grain, canopy[j+1][k+1]);
                    double[] p4 = GamePrototype.Camera.project(realX, realY + grain, canopy[j][k+1]);
                    if (p1 != null && p2 != null && p3 != null && p4 != null) {
                        Path2D.Double quad = new Path2D.Double();
                        quad.moveTo(p1[0], p1[1]);
                        quad.lineTo(p2[0], p2[1]);
                        quad.lineTo(p3[0], p3[1]);
                        quad.lineTo(p4[0], p4[1]);
                        double avgX = realX + grain / 2;
                        double avgY = realY + grain / 2;
                        double avgZ = (
                            canopy[j][k]
                            + canopy[j+1][k]
                            + canopy[j+1][k+1]
                            + canopy[j][k+1]
                        ) / 0.25;
                        double dx = avgX - GamePrototype.Camera.x;
                        double dy = avgY - GamePrototype.Camera.y;
                        double dz = avgZ - GamePrototype.Camera.z;
                        double distSq = dx * dx + dy * dy + dz * dz;
                        visibleQuads.add(new RenderQuad(quad, distSq, canopyGreen));
                    }
                }
            }
            for (double theta = 0; theta < (2 * Math.PI - (Math.PI * 0.25 * grain) + 0.01); theta += Math.PI * 0.25 * grain) {
                double deltaX1 = 0.1 * Math.cos(theta);
                double deltaY1 = 0.1 * Math.sin(theta);
                double deltaX2 = 0.1 * Math.cos(Math.PI * 0.25 * grain + theta);
                double deltaY2 = 0.1 * Math.sin(Math.PI * 0.25 * grain + theta);
                double realX1 = centerX + deltaX1;
                double realY1 = centerY + deltaY1;
                double realX2 = centerX + deltaX2;
                double realY2 = centerY + deltaY2;
                int gridX1 = (int) Math.round(realX1 * per - minGrain);
                int gridY1 = (int) Math.round(realY1 * per - minGrain);
                int gridX2 = (int) Math.round(realX2 * per - minGrain);
                int gridY2 = (int) Math.round(realY2 * per - minGrain);
                double[] p1 = GamePrototype.Camera.project(realX1, realY1, wholeWorld[gridX1][gridY1]);
                double[] p2 = GamePrototype.Camera.project(realX2, realY2, wholeWorld[gridX2][gridY2]);
                double[] p3 = GamePrototype.Camera.project(realX2, realY2, wholeWorld[gridX2][gridY2] + 5.0);
                double[] p4 = GamePrototype.Camera.project(realX1, realY1, wholeWorld[gridX1][gridY1] + 5.0);
                if (p1 != null && p2 != null && p3 != null && p4 != null) {
                    Path2D.Double quad = new Path2D.Double();
                    quad.moveTo(p1[0], p1[1]);
                    quad.lineTo(p2[0], p2[1]);
                    quad.lineTo(p3[0], p3[1]);
                    quad.lineTo(p4[0], p4[1]);
                    double dx = realX1 - GamePrototype.Camera.x;
                    double dy = realY1 - GamePrototype.Camera.y;
                    double dz = wholeWorld[gridX1][gridX2];
                    double distSq = dx * dx + dy * dy + dz * dz;
                    visibleQuads.add(new RenderQuad(quad, distSq, stem));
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
public class GamePrototype implements CompileTime {
    static World world;
    public static void main(String[] args) {
        System.out.println("Loading...");
        SwingUtilities.invokeLater(() -> {
            String seedInput = JOptionPane.showInputDialog(null, "Seed: ");
            if (seedInput != null && !seedInput.trim().isEmpty()) {
                try {
                    world = new World(Long.parseLong(seedInput, 16));
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(null, "Invalid seed format", ":(", JOptionPane.ERROR_MESSAGE);
                }
            } else world = new World();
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
    static class Camera {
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
    }
}
