import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Image;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import org.openstreetmap.gui.jmapviewer.Coordinate;
import org.openstreetmap.gui.jmapviewer.JMapViewer;
import org.openstreetmap.gui.jmapviewer.MapPolygonImpl;
import org.openstreetmap.gui.jmapviewer.OsmTileLoader;

public class Driver {

    // Declare class data
    private static JMapViewer map;
    private static JComboBox<String> timeBox;
    private static JCheckBox stopsBox;
    private static JButton playBtn;
    private static Timer timer;
    private static Image raccoon;
    private static List<TripPoint> allPoints;
    private static List<TripPoint> movingPoints;

    public static void main(String[] args) throws FileNotFoundException, IOException {

        // Read file and call stop detection
        TripPoint.readFile("triplog.csv");
        TripPoint.h1StopDetection();
        allPoints = TripPoint.getTrip();
        movingPoints = TripPoint.getMovingTrip();
        raccoon = ImageIO.read(new File("raccoon.png"));

        // Set up frame, include your name in the title
        JFrame frame = new JFrame("Project 4 - Leo");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 700);
        frame.setLayout(new BorderLayout());

        // Set up Panel for input selections
        JPanel top = new JPanel();

        // Play Button
        playBtn = new JButton("Play");

        // CheckBox to enable/disable stops
        stopsBox = new JCheckBox("Include Stops");

        // ComboBox to pick animation time
        timeBox = new JComboBox<>(new String[]{"Animation Time", "15", "30", "60", "90"});

        // Add all to top panel
        top.add(timeBox);
        top.add(stopsBox);
        top.add(playBtn);

        // Set up mapViewer
        map = new JMapViewer();
        OsmTileLoader loader = new OsmTileLoader(map);
        loader.headers.put("User-Agent", "TUBS-Exchange-Student-Project4/1.0");
        map.setTileLoader(loader);
        frame.add(top, BorderLayout.NORTH);
        frame.add(map, BorderLayout.CENTER);

        // Add listeners for GUI components
        playBtn.addActionListener(e -> animate());

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        // Set the map center and zoom level
        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        double minLon = Double.MAX_VALUE, maxLon = -Double.MAX_VALUE;
        for (TripPoint p : allPoints) {
            minLat = Math.min(minLat, p.getLat());
            maxLat = Math.max(maxLat, p.getLat());
            minLon = Math.min(minLon, p.getLon());
            maxLon = Math.max(maxLon, p.getLon());
        }
                Coordinate center = new Coordinate((minLat + maxLat) / 2, (minLon + maxLon) / 2);
        int zoom = 10;
        while (zoom > 2) {
            map.setDisplayPosition(center, zoom);
            boolean allVisible = true;
            for (TripPoint p : allPoints) {
                java.awt.Point pos = map.getMapPosition(p.getLat(), p.getLon(), false);
                if (pos == null || pos.x < 20 || pos.y < 20
                        || pos.x > map.getWidth() - 20 || pos.y > map.getHeight() - 20) {
                    allVisible = false;
                    break;
                }
            }
            if (allVisible) break;
            zoom--;
        }
    }

    // Animate the trip based on selections from the GUI components
    private static void animate() {
        if (timeBox.getSelectedIndex() == 0) {
            JOptionPane.showMessageDialog(null, "Please select an animation time.");
            return;
        }
        if (timer != null) timer.stop();
        map.removeAllMapMarkers();
        map.removeAllMapPolygons();

        List<TripPoint> pts = stopsBox.isSelected() ? allPoints : movingPoints;
        long totalMs = Integer.parseInt((String) timeBox.getSelectedItem()) * 1000L;
        long start = System.currentTimeMillis();
        int[] last = {0};
        IconMarker[] marker = {null};

        timer = new Timer(15, e -> {
            double frac = Math.min(1.0, (System.currentTimeMillis() - start) / (double) totalMs);
            int idx = (int) Math.round(frac * (pts.size() - 1));

            for (int i = last[0]; i < idx; i++) {
                Coordinate a = new Coordinate(pts.get(i).getLat(), pts.get(i).getLon());
                Coordinate b = new Coordinate(pts.get(i + 1).getLat(), pts.get(i + 1).getLon());
                MapPolygonImpl line = new MapPolygonImpl(List.of(a, b, a));
                line.setColor(Color.RED);
                map.addMapPolygon(line);
            }
            last[0] = idx;

            if (marker[0] != null) map.removeMapMarker(marker[0]);
            marker[0] = new IconMarker(
                new Coordinate(pts.get(idx).getLat(), pts.get(idx).getLon()), raccoon);
            map.addMapMarker(marker[0]);

            if (frac >= 1.0) ((Timer) e.getSource()).stop();
        });
        timer.start();
    }
}