import javax.swing.*;
import java.util.*;
import java.awt.*;
import java.awt.geom.Path2D;

interface Renderable {
    //includes both Feature and Mobile classes
    double renderZ(double exactX, double exactY);
    double withinSize(double exactX, double exactY);
}
abstract class Feature implements Renderable {
    protected final int x;
    protected final int y;
    protected final double size;
    Feature(int x, int y, double size) {
        this.x = x;
        this.y = y;
        this.size = size;
    }
    int getX() {return x;}
    int getY() {return y;}
    double getSize() {return size;}
}
abstract class Mobile implements Renderable {
    protected int x;
    protected int y;
    protected double size;
    Mobile(int x, int y, double size) {
        this.x = x;
        this.y = y;
        this.size = size;
    }
    int getX() {return x;}
    int getY() {return y;}
    double getSize() {return size;}
}
class Chunk  {
    //8 by 8
    private final int minX, minY, maxX, maxY;
    //private final List<Feature> features;
    //private final List<Mobile> mobiles;
    private final double FEATURE_FREQUENCY = 0.1;
    private final double MOBILE_FREQUENCY = 0.1;
    java.util.List<Feature> terrain = new ArrayList<>();
    java.util.List<Mobile> mobiles = new ArrayList<>();
    Chunk(int x, int y, long chunkSeed) {
        this.minX = x * 8 - 4;
        this.maxX = x * 8 + 4;
        this.minY = y * 8 - 4;
        this.maxY = y * 8 + 4;
        Random fromChunkSeed = new Random(chunkSeed);
        for (int i = 0; i < 10; i++) {
            int pick1 = Math.abs(fromChunkSeed.nextInt());
            int pick2 = Math.abs(fromChunkSeed.nextInt());
            double choose1 = pick1 / Integer.MAX_VALUE;
            double choose2 = pick2 / Integer.MAX_VALUE;
            if (choose1 < FEATURE_FREQUENCY) {
                //spawn a random Feature
            }
            if (choose2 < MOBILE_FREQUENCY) {
                //spawn a random Mobile
            }
        }
    }
}
class World {
    long SEED = 7515882917387510608L;
    int RENDER_DISTANCE = 8;
    Random fromSeed = new Random(SEED);
    java.util.List<Chunk> renderedChunks = new ArrayList<>();
    void generate() {
        for (int i = -RENDER_DISTANCE; i <= RENDER_DISTANCE; i++) {
            for (int j = -RENDER_DISTANCE; j <= RENDER_DISTANCE; j++) {
                Chunk newAddition = new Chunk(i, j, fromSeed.nextLong());
                renderedChunks.add(newAddition);
            }
        }
    }
}
public class GamePrototype {
    /*

    PASTE INTO TERMINAL:
    & "C:\Users\cbh5981\Documents\jdk-27\bin\java.exe" "C:\Users\cbh5981\Documents\Game-prototype\GamePrototype.java"

    */
    private static final java.util.List<Path2D.Double> quads = new ArrayList<>();
    private static JPanel panel;
    private static JFrame frame;
    private static void render(double x1, double y1, double x2, double y2, double x3, double y3, double x4, double y4) {
        Path2D.Double quad = new Path2D.Double();
        quad.moveTo(x1, y1);
        quad.lineTo(x2, y2);
        quad.lineTo(x3, y3);
        quad.lineTo(x4, y4);
        quad.closePath();

        quads.add(quad);
        panel.repaint();
    }
    private static void display() {
        frame = new JFrame("GamePrototype.java");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(300, 200);
        panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 20));
        panel.setBackground(Color.WHITE);
        JLabel label = new JLabel("Hello World!", SwingConstants.CENTER);
        panel.add(label);
        frame.add(panel);
        frame.setVisible(true);
    }
    public static void main(String[] args) {
        System.out.println("Loading...");
        SwingUtilities.invokeLater(() -> display());
        System.out.println("Successful!");
    }
}