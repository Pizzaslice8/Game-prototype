import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.util.Random;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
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
interface Grid {
    boolean[] showGrid = {false};
}
interface RenderDistance {
    int rd = 2;
}
interface Grain {
    int per = 3;
    int perReduced = 2;
    double grain = 0.33333;
    double grainReduced = 0.5;
}
interface TerrainColors {
    Color ground = new Color(96, 185, 68); // brighter green
    Color hill = new Color(114, 165, 101); // really pale, unsaturated green
    Color valley = new Color(55, 130, 77); // almost turquoise
}
enum FeatureType {
    HILL,
    VALLEY_X,
    VALLEY_Y,
}
record Point2D(double x, double y) {}
record Snap2D(int x, int y) {}
record Point3D(double x, double y, double z, Color fill) {}
record Vertical(double x, double y, double bottomZ, double height) {}
class TerrainFeature implements TerrainColors {
    final double x;
    final double y;
    final double size;
    final FeatureType type;
    final Color fill;
    final HashMap<Snap2D, Double> renderZ = new HashMap<>();
    final HashMap<Snap2D, Double> renderZReduced = new HashMap<>();
    TerrainFeature(double x, double y, double size, FeatureType type) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.type = type;
        switch (type) {
            case HILL: fill = hill; break;
            case VALLEY_X: case VALLEY_Y: fill = valley; break;
            default: fill = ground; break;
        }
        for (double i = -size; i < size; i += Grain.grain) {
            for (double j = -size; j < size; j += Grain.grain) {
                double sqDiff = (size*size) - (i*i) - (j*j);
                if (sqDiff > 0) {
                    Snap2D key = new Snap2D((int) Math.round((i + x) * Grain.per), (int) Math.round((j + y) * Grain.per));
                    Snap2D keyReduced = new Snap2D((int) Math.round((i + x) * Grain.perReduced), (int) Math.round((j + y) * Grain.perReduced));
                    double value = 0.0;
                    switch (type) {
                        case HILL:
                            //3d gaussian-type
                            value = size * Math.exp((-0.3 / size) * (i*i + j*j));
                            break;
                        case VALLEY_X:
                            //upside down elliptical gaussian-type
                            value = -size * 3 * Math.exp((-0.3 / size) * (i*i/3 + j*j*2));
                            break;
                        case VALLEY_Y:
                            value = -size * 3 * Math.exp((-0.3 / size) * (i*i*2 + j*j/3));
                            break;
                    }
                    renderZ.put(key, value);
                    renderZReduced.put(keyReduced, value);
                }
            }
        }
    }
}
class Tree {
    final double x;
    final double y;
    final double size;
    static final Color canopy = new Color(33, 92, 39);
    static final Color stem = new Color(92, 54, 48);
    final HashMap<Snap2D, Double> renderCanopy = new HashMap<>();
    final HashMap<Snap2D, Double> renderCanopyReduced = new HashMap<>();
    final List<Point2D> renderStem = new ArrayList<>();
    Tree(double x, double y, double size) {
        this.x = x;
        this.y = y;
        this.size = size;
        for (double i = -size; i < size; i += Grain.grain) {
            for (double j = -size; j < size; j += Grain.grain) {
                double distSq = (i*i) + (j*j);
                if (distSq > size * size * 0.01 && distSq < size * size) { //don't overwrite the stem
                    Snap2D key = new Snap2D((int) Math.round((i + x) * Grain.per), (int) Math.round((j + y) * Grain.per));
                    Snap2D keyReduced = new Snap2D((int) Math.round((i + x) * Grain.perReduced), (int) Math.round((j + y) * Grain.perReduced));
                    double value = 3 * size - Math.sqrt(i*i + j*j);
                    renderCanopy.put(key, value);
                    renderCanopyReduced.put(keyReduced, value);
                }
            }
        }
        for (double theta = 0; theta < (2 * Math.PI + 0.01); theta += Math.PI * 0.25 * Grain.grain) {
            //Grain.per divisions for every 90 degrees
            double deltaX = size * 0.1 * Math.cos(theta);
            double deltaY = size * 0.1 * Math.sin(theta);
            Point2D place = new Point2D(x + deltaX, y + deltaY);
            renderStem.add(place);
        }
    }
}
class Bush {
    final double x;
    final double y;
    final double size;
    static final Color bush = new Color(31, 140, 58);
    final HashMap<Snap2D, Double> renderZ = new HashMap<>();
    final HashMap<Snap2D, Double> renderZReduced = new HashMap<>();
    Bush(double x, double y, double size) {
        this.x = x;
        this.y = y;
        this.size = size;
        for (double i = -size; i < size; i += Grain.grain) {
            for (double j = -size; j < size; j += Grain.grain) {
                double sqDiff = (size*size) - (i*i) - (j*j);
                if (sqDiff > 0) {
                    Snap2D key = new Snap2D((int) Math.round((i + x) * Grain.per), (int) Math.round((j + y) * Grain.per));
                    Snap2D keyReduced = new Snap2D((int) Math.round((i + x) * Grain.perReduced), (int) Math.round((j + y) * Grain.perReduced));
                    double value = Math.sqrt(sqDiff);
                    renderZ.put(key, value);
                    renderZReduced.put(keyReduced, value);
                }
            }
        }
    }
}
class Chunk {
    //64 by 64
    final int chunkX;
    final int chunkY;
    final HashMap<Snap2D, Double> renderZ = new HashMap<>();
    final HashMap<Snap2D, Double> renderZReduced = new HashMap<>();
    final Point3D[][] grid = new Point3D[64 * Grain.per + 1][64 * Grain.per + 1];
    final Point3D[][] overhangs = new Point3D[64 * Grain.per + 1][64 * Grain.per + 1];
    final Point3D[][] gridReduced = new Point3D[64 * Grain.perReduced + 1][64 * Grain.perReduced + 1];
    final Point3D[][] overhangsReduced = new Point3D[64 * Grain.perReduced + 1][64 * Grain.perReduced + 1];
    final List<List<Vertical>> treeStems = new ArrayList<>();
    Chunk(int chunkX, int chunkY,
    List<TerrainFeature> features,
    List<Bush> bushes,
    List<Tree> trees) {
        this.chunkX = chunkX;
        this.chunkY = chunkY;
        for (int gridX = 0; gridX <= 64 * Grain.per; gridX++) {
            for (int gridY = 0; gridY <= 64 * Grain.per; gridY++) {
                Color dominant = TerrainColors.ground;
                double x = (chunkX * 64.0) - 32.0 + (gridX * Grain.grain);
                double y = (chunkY * 64.0) - 32.0 + (gridY * Grain.grain);
                Snap2D pt = new Snap2D(
                    (int) Math.round(x * Grain.per),
                    (int) Math.round(y * Grain.per)
                );
                double actualZ = /*3 * Math.sin(x * 0.01) * Math.cos(y * 0.01);*/0.0;
                for (TerrainFeature tf : features) {
                    if (tf.renderZ.containsKey(pt)) {
                        actualZ += tf.renderZ.get(pt);
                        dominant = tf.fill;
                    }
                }
                for (Bush b : bushes) {
                    if (b.renderZ.containsKey(pt)) {
                        actualZ += b.renderZ.get(pt);
                        dominant = Bush.bush;
                    }
                }
                grid[gridX][gridY] = new Point3D(x, y, actualZ, dominant);
                renderZ.put(pt, actualZ);
                for (Tree t : trees) {
                    if (t.renderCanopy.containsKey(pt))
                    overhangs[gridX][gridY] = new Point3D(x, y, t.renderCanopy.get(pt), Tree.canopy);
                }
            }
        }
        for (int gridX = 0; gridX <= 64 * Grain.perReduced; gridX++) {
            for (int gridY = 0; gridY <= 64 * Grain.perReduced; gridY++) {
                Color dominant = TerrainColors.ground;
                double x = (chunkX * 64.0) - 32.0 + (gridX * Grain.grainReduced);
                double y = (chunkY * 64.0) - 32.0 + (gridY * Grain.grainReduced);
                Snap2D ptReduced = new Snap2D(
                    (int) Math.round(x * Grain.perReduced),
                    (int) Math.round(y * Grain.perReduced)
                );
                double actualZ = /*3 * Math.sin(x * 0.01) * Math.cos(y * 0.01);*/0.0;
                for (TerrainFeature tf : features) {
                    if (tf.renderZReduced.containsKey(ptReduced)) {
                        actualZ += tf.renderZReduced.get(ptReduced);
                        dominant = tf.fill;
                    }
                }
                for (Bush b : bushes) {
                    if (b.renderZReduced.containsKey(ptReduced)) {
                        actualZ += b.renderZReduced.get(ptReduced);
                        dominant = Bush.bush;
                    }
                }
                gridReduced[gridX][gridY] = new Point3D(x, y, actualZ, dominant);
                renderZReduced.put(ptReduced, actualZ);
                for (Tree t : trees) {
                    if (t.renderCanopyReduced.containsKey(ptReduced))
                    overhangsReduced[gridX][gridY] = new Point3D(x, y, t.renderCanopyReduced.get(ptReduced), Tree.canopy);
                }
            }
        }
        for (Tree t : trees) {
            treeStems.add(new ArrayList<>());
            for (Point2D pt2 : t.renderStem) {
                treeStems.get(treeStems.size()-1).add(new Vertical(
                    pt2.x(),
                    pt2.y(),
                    0.0,
                    t.size * 2.8
                ));
            }
        }
    }
}
class World {
    final List<Chunk> chunks = new ArrayList<>();
    World() {
        this(Math.round((Math.random() * 2 - 1) * Long.MAX_VALUE));
    }
    World(long worldSeed) {
        Random rng = new Random(worldSeed);
        for (int i = 1 - RenderDistance.rd; i <= RenderDistance.rd - 1; i++) {
            for (int j = 1 - RenderDistance.rd; j <= RenderDistance.rd - 1; j++) {
                List<TerrainFeature> features = new ArrayList<>();
                List<Bush> bushes = new ArrayList<>();
                List<Tree> trees = new ArrayList<>();
                int terrainQuantity = Math.abs(rng.nextInt()) % 4; //max 3 terrain features
                int bushQuantity = Math.abs(rng.nextInt()) % 26; //max 25 bushes
                int treeQuantity = Math.abs(rng.nextInt()) % 19; //max 18 trees
                for (int k = 0; k < terrainQuantity; k++) {
                    double fx = (rng.nextDouble() * 64.0) - 32.0;
                    double fy = (rng.nextDouble() * 64.0) - 32.0;
                    double fsize = rng.nextDouble() * 20.0 + 5.0;
                    int ftype = Math.abs(rng.nextInt()) % FeatureType.values().length;
                    features.add(new TerrainFeature(i * 64 + fx, j * 64 + fy, fsize, FeatureType.values()[ftype]));
                }
                for (int k = 0; k < bushQuantity; k++) {
                    double bx = (rng.nextDouble() * 64.0) - 32.0;
                    double by = (rng.nextDouble() * 64.0) - 32.0;
                    double bsize = rng.nextDouble() + 1.0;
                    bushes.add(new Bush(i * 64 + bx, j * 64 + by, bsize));
                }
                for (int k = 0; k < treeQuantity; k++) {
                    double tx = (rng.nextDouble() * 64.0) - 32.0;
                    double ty = (rng.nextDouble() * 64.0) - 32.0;
                    double tsize = (rng.nextDouble() * 3) + 2.0;
                    trees.add(new Tree(i * 64 + tx, j * 64 + ty, tsize));
                }
                chunks.add(new Chunk(i, j, features, bushes, trees));
            }
        }
    }
}
class Renderer extends JPanel {
    private record RenderQuad(Path2D.Double path, double avgDistSq, Color color) {}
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
                Snap2D currentSnap = new Snap2D(
                    (int) Math.round(GamePrototype.Camera.x * Grain.per),
                    (int) Math.round(GamePrototype.Camera.y * Grain.per)
                );
                for (Chunk c : GamePrototype.world.chunks) {
                    if (c.renderZ.containsKey(currentSnap)) {
                        GamePrototype.Camera.z = c.renderZ.get(currentSnap) + 3.0;
                        break;
                    }
                }
                if (key == KeyEvent.VK_Y) Grid.showGrid[0] = !Grid.showGrid[0];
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
        //g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        List<RenderQuad> visibleQuads = new ArrayList<>();
        Chunk currentChunk = GamePrototype.getCurrentChunk();
        for (Chunk chunk : GamePrototype.world.chunks) {
            boolean sameChunk = chunk.equals(currentChunk);
            Point3D[][] grid = (sameChunk) ? chunk.grid : chunk.gridReduced; // rows x cols for this chunk
            Point3D[][] overhangs = (sameChunk) ? chunk.overhangs : chunk.overhangsReduced;
            for (int r = 0; r < grid.length - 1; r++) {
                for (int c = 0; c < grid[r].length - 1; c++) {
                    Point3D p00 = grid[r][c];
                    Point3D p10 = grid[r + 1][c];
                    Point3D p11 = grid[r + 1][c + 1];
                    Point3D p01 = grid[r][c + 1];
                    Point2D s00 = GamePrototype.Camera.project(p00);
                    Point2D s10 = GamePrototype.Camera.project(p10);
                    Point2D s11 = GamePrototype.Camera.project(p11);
                    Point2D s01 = GamePrototype.Camera.project(p01);
                    if (s00 != null && s10 != null && s11 != null && s01 != null) {
                        Path2D.Double quad = new Path2D.Double();
                        quad.moveTo(s00.x(), s00.y());
                        quad.lineTo(s10.x(), s10.y());
                        quad.lineTo(s11.x(), s11.y());
                        quad.lineTo(s01.x(), s01.y());
                        quad.closePath();
                        double cx = (p00.x() + p10.x() + p11.x() + p01.x()) * 0.25;
                        double cy = (p00.y() + p10.y() + p11.y() + p01.y()) * 0.25;
                        double cz = (p00.z() + p10.z() + p11.z() + p01.z()) * 0.25;
                        double dx = cx - GamePrototype.Camera.x;
                        double dy = cy - GamePrototype.Camera.y;
                        double dz = cz - GamePrototype.Camera.z;
                        double distSq = dx * dx + dy * dy + dz * dz;
                        Color fill = avgColor(p00.fill(), p01.fill(), p11.fill(), p10.fill());
                        visibleQuads.add(new RenderQuad(quad, distSq, fill));
                    }
                    Point3D q00 = overhangs[r][c];
                    Point3D q10 = overhangs[r + 1][c];
                    Point3D q11 = overhangs[r + 1][c + 1];
                    Point3D q01 = overhangs[r][c + 1];
                    if (q00 == null || q10 == null || q11 == null || q01 == null) continue;
                    Point2D r00 = GamePrototype.Camera.project(q00);
                    Point2D r10 = GamePrototype.Camera.project(q10);
                    Point2D r11 = GamePrototype.Camera.project(q11);
                    Point2D r01 = GamePrototype.Camera.project(q01);
                    if (r00 != null && r10 != null && r11 != null && r01 != null) {
                        Path2D.Double quad = new Path2D.Double();
                        quad.moveTo(r00.x(), r00.y());
                        quad.lineTo(r10.x(), r10.y());
                        quad.lineTo(r11.x(), r11.y());
                        quad.lineTo(r01.x(), r01.y());
                        quad.closePath();
                        double cx = (q00.x() + q10.x() + q11.x() + q01.x()) * 0.25;
                        double cy = (q00.y() + q10.y() + q11.y() + q01.y()) * 0.25;
                        double cz = (q00.z() + q10.z() + q11.z() + q01.z()) * 0.25;
                        double dx = cx - GamePrototype.Camera.x;
                        double dy = cy - GamePrototype.Camera.y;
                        double dz = cz - GamePrototype.Camera.z;
                        double distSq = dx * dx + dy * dy + dz * dz;
                        Color fill =
                        (q00.fill().equals(q01.fill()) && q01.fill().equals(q11.fill()) && q11.fill().equals(q10.fill()))
                        ? q00.fill()
                        : avgColor(q00.fill(), q01.fill(), q11.fill(), q10.fill());
                        visibleQuads.add(new RenderQuad(quad, distSq, fill));
                    }
                }
            }
            List<List<Vertical>> treeStems = chunk.treeStems;
            for (List<Vertical> l : treeStems) {
                for (int i = 0; i < l.size(); i++) {
                    Point3D p1 = new Point3D(l.get(i).x(), l.get(i).y(), l.get(i).bottomZ(), Tree.stem);
                    Point3D p2 = new Point3D(l.get(i).x(), l.get(i).y(), l.get(i).bottomZ() + l.get(i).height(), Tree.stem);
                    Point3D p3 = (i == l.size() - 1)
                    ? new Point3D(l.get(0).x(), l.get(0).y(), l.get(0).bottomZ() + l.get(0).height(), Tree.stem)
                    : new Point3D(l.get(i+1).x(), l.get(i+1).y(), l.get(i+1).bottomZ() + l.get(i+1).height(), Tree.stem);
                    Point3D p4 = (i == l.size() - 1)
                    ? new Point3D(l.get(0).x(), l.get(0).y(), l.get(0).bottomZ(), Tree.stem)
                    : new Point3D(l.get(i+1).x(), l.get(i+1).y(), l.get(i+1).bottomZ(), Tree.stem);
                    Point2D s1 = GamePrototype.Camera.project(p1);
                    Point2D s2 = GamePrototype.Camera.project(p2);
                    Point2D s3 = GamePrototype.Camera.project(p3);
                    Point2D s4 = GamePrototype.Camera.project(p4);
                    if (s1 == null || s2 == null || s3 == null || s4 == null) continue;
                    Path2D.Double quad = new Path2D.Double();
                    quad.moveTo(s1.x(), s1.y());
                    quad.lineTo(s2.x(), s2.y());
                    quad.lineTo(s3.x(), s3.y());
                    quad.lineTo(s4.x(), s4.y());
                    quad.closePath();
                    double cx = (p1.x() + p2.x() + p3.x() + p4.x()) * 0.25;
                    double cy = (p1.y() + p2.y() + p3.y() + p4.y()) * 0.25;
                    double cz = (p1.z() + p2.z() + p3.z() + p4.z()) * 0.25;
                    double dx = cx - GamePrototype.Camera.x;
                    double dy = cy - GamePrototype.Camera.y;
                    double dz = cz - GamePrototype.Camera.z;
                    double distSq = dx * dx + dy * dy + dz * dz;
                    Color fill = avgColor(p1.fill(), p2.fill(), p3.fill(), p4.fill());
                    visibleQuads.add(new RenderQuad(quad, distSq, fill));
                }
            }
        }
        // Painter's algorithm: farthest quads drawn first
        visibleQuads.sort((a, b) -> Double.compare(b.avgDistSq(), a.avgDistSq()));
        for (RenderQuad rq : visibleQuads) {
            g2d.setColor(rq.color());
            g2d.fill(rq.path());
            if (Grid.showGrid[0]) {
                g2d.setColor(rq.color().darker());
                g2d.draw(rq.path());
            }
        }
    }
}
class GamePrototype {
    private static final List<Path2D.Double> quads = new ArrayList<>();
    static World world;
    static void main(String[] args) {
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
    static Chunk getCurrentChunk() {
        Snap2D currentSnap = new Snap2D(
            (int) Math.round(GamePrototype.Camera.x * Grain.per),
            (int) Math.round(GamePrototype.Camera.y * Grain.per)
        );
        for (Chunk c : GamePrototype.world.chunks) {
            if (c.renderZ.containsKey(currentSnap)) return c;
        }
        throw new IllegalStateException("Could not find current chunk :(");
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
        static Point2D project(Point3D fixedWorldPoint) {
            double[] diffVector = {
                fixedWorldPoint.x() - x,
                fixedWorldPoint.y() - y,
                fixedWorldPoint.z() - z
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
            return new Point2D(screenX, screenY);
        }
    }
}
public class Main {
    public static void main(String[] args) {
        GamePrototype.main(args);
    }
}
