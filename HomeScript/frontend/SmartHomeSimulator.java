
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SmartHomeSimulator extends JPanel {

    private static final Color BACKGROUND =
        new Color(15, 23, 42);

    private static final Color CARD =
        new Color(30, 41, 59);

    private static final Color GREEN =
        new Color(34, 197, 94);

    private static final Color RED =
        new Color(239, 68, 68);

    private final JPanel devicePanel;

    private final JLabel summary;

    private final List<DeviceIcon> icons =
        new ArrayList<>();

    private final Timer animationTimer;

    public SmartHomeSimulator() {

        setLayout(new BorderLayout(10, 10));

        setBackground(BACKGROUND);

        setBorder(
            BorderFactory.createEmptyBorder(
                15, 15, 15, 15
            )
        );

        JLabel title =
            new JLabel("Smart Home Simulator");

        title.setFont(
            new Font("SansSerif", Font.BOLD, 24)
        );

        title.setForeground(Color.WHITE);

        summary = new JLabel("No devices available");

        summary.setForeground(
            new Color(148, 163, 184)
        );

        summary.setFont(
            new Font("SansSerif", Font.PLAIN, 14)
        );

        JPanel header = new JPanel();

        header.setLayout(
            new BoxLayout(header, BoxLayout.Y_AXIS)
        );

        header.setBackground(BACKGROUND);

        header.add(title);
        header.add(Box.createVerticalStrut(8));
        header.add(summary);

        add(header, BorderLayout.NORTH);

        devicePanel = new JPanel(
            new GridLayout(0, 2, 12, 12)
        );

        devicePanel.setBackground(BACKGROUND);

        JPanel container = new JPanel(
            new BorderLayout()
        );

        container.setBackground(BACKGROUND);

        container.add(
            devicePanel, BorderLayout.NORTH
        );

        JScrollPane scrollPane =
            new JScrollPane(container);

        scrollPane.setBorder(null);

        scrollPane.getVerticalScrollBar()
                  .setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);

        animationTimer = new Timer(40, e -> {

            if (isShowing()) {

                for (DeviceIcon icon : icons) {
                    icon.animate();
                }
            }
        });
    }

    @Override
    public void addNotify() {

        super.addNotify();

        animationTimer.start();
    }

    @Override
    public void removeNotify() {

        animationTimer.stop();

        super.removeNotify();
    }

    public void setDevices(
            Map<String, VirtualMachine.DeviceState> devices) {

        devicePanel.removeAll();

        icons.clear();

        int active = 0;

        for (VirtualMachine.DeviceState device
                : devices.values()) {

            devicePanel.add(createDeviceCard(device));

            if (device.on()) {
                active++;
            }
        }

        summary.setText(
            "Total Devices: " + devices.size()
            + "    |    Active: " + active
            + "    |    Inactive: "
            + (devices.size() - active)
        );

        if (devices.isEmpty()) {
            summary.setText("No devices available");
        }

        devicePanel.revalidate();

        devicePanel.repaint();
    }

    public void clearDevices() {

        setDevices(Map.of());
    }

    private JPanel createDeviceCard(
            VirtualMachine.DeviceState device) {

        JPanel card = new JPanel();

        card.setLayout(
            new BoxLayout(card, BoxLayout.Y_AXIS)
        );

        card.setBackground(CARD);

        card.setBorder(
            BorderFactory.createCompoundBorder(

                BorderFactory.createLineBorder(
                    device.on() ? GREEN :
                    new Color(71, 85, 105)
                ),

                BorderFactory.createEmptyBorder(
                    12, 12, 12, 12
                )
            )
        );

        JLabel name = new JLabel(device.name());

        name.setFont(
            new Font("SansSerif", Font.BOLD, 17)
        );

        name.setForeground(Color.WHITE);

        name.setAlignmentX(
            Component.CENTER_ALIGNMENT
        );

        JLabel type = new JLabel(
            device.type().toUpperCase()
        );

        type.setForeground(
            new Color(148, 163, 184)
        );

        type.setAlignmentX(
            Component.CENTER_ALIGNMENT
        );

        DeviceIcon icon = new DeviceIcon(device);

        icons.add(icon);

        icon.setAlignmentX(
            Component.CENTER_ALIGNMENT
        );

        JLabel status = new JLabel(
            device.on() ? "ON" : "OFF"
        );

        status.setFont(
            new Font("SansSerif", Font.BOLD, 18)
        );

        status.setForeground(
            device.on() ? GREEN : RED
        );

        status.setAlignmentX(
            Component.CENTER_ALIGNMENT
        );

        card.add(name);

        card.add(Box.createVerticalStrut(5));

        card.add(type);

        card.add(Box.createVerticalStrut(10));

        card.add(icon);

        card.add(Box.createVerticalStrut(10));

        card.add(status);

        String detail = switch (device.type()) {

            case "fan" ->
                "Speed: " + device.speed() + "%";

            case "ac" ->
                "Temperature: "
                + device.temperature() + "\u00B0C";

            case "light" ->
                device.on()
                ? "Light is glowing"
                : "Light is switched off";

            default -> "";
        };

        JLabel information = new JLabel(detail);

        information.setForeground(Color.WHITE);

        information.setFont(
            new Font("SansSerif", Font.PLAIN, 13)
        );

        information.setAlignmentX(
            Component.CENTER_ALIGNMENT
        );

        card.add(Box.createVerticalStrut(8));

        card.add(information);

        return card;
    }

    private static class DeviceIcon extends JPanel {

        private final VirtualMachine.DeviceState device;

        private double angle = 0;

        DeviceIcon(
                VirtualMachine.DeviceState device) {

            this.device = device;

            setOpaque(false);

            setPreferredSize(
                new Dimension(130, 110)
            );

            setMaximumSize(
                new Dimension(150, 120)
            );
        }

        public void animate() {

            if (device.type().equals("fan")
                    && device.on()
                    && device.speed() > 0) {

                angle += device.speed() * 0.004;

                angle %= Math.PI * 2;

                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 =
                (Graphics2D) g.create();

            g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.translate(
                getWidth() / 2.0,
                getHeight() / 2.0
            );

            switch (device.type()) {

                case "light" -> drawLight(g2);

                case "fan" -> drawFan(g2);

                case "ac" -> drawAC(g2);
            }

            g2.dispose();
        }

        private void drawLight(Graphics2D g2) {

            if (device.on()) {

                g2.setColor(
                    new Color(250, 204, 21, 40)
                );

                g2.fillOval(-48, -48, 96, 96);

                g2.setColor(
                    new Color(250, 204, 21, 80)
                );

                g2.fillOval(-38, -38, 76, 76);
            }

            g2.setColor(
                device.on()
                ? new Color(253, 224, 71)
                : new Color(100, 116, 139)
            );

            g2.fillOval(-26, -32, 52, 55);

            g2.fillRoundRect(
                -13, 10, 26, 25, 8, 8
            );

            g2.setColor(
                new Color(148, 163, 184)
            );

            g2.fillRoundRect(
                -14, 27, 28, 12, 5, 5
            );

            g2.setColor(
                new Color(71, 85, 105)
            );

            g2.fillRoundRect(
                -9, 39, 18, 6, 3, 3
            );

            if (device.on()) {

                g2.setColor(
                    new Color(253, 224, 71)
                );

                g2.setStroke(new BasicStroke(3));

                for (int i = 0; i < 8; i++) {

                    double theta =
                        i * Math.PI / 4;

                    int x1 =
                        (int) (39 * Math.cos(theta));

                    int y1 =
                        (int) (39 * Math.sin(theta));

                    int x2 =
                        (int) (47 * Math.cos(theta));

                    int y2 =
                        (int) (47 * Math.sin(theta));

                    g2.drawLine(x1, y1, x2, y2);
                }
            }
        }

        private void drawFan(Graphics2D g2) {

            g2.setColor(
                new Color(71, 85, 105)
            );

            g2.setStroke(new BasicStroke(3));

            g2.drawOval(-46, -46, 92, 92);

            Graphics2D blades =
                (Graphics2D) g2.create();

            blades.rotate(angle);

            blades.setColor(
                device.on()
                ? new Color(74, 222, 128)
                : new Color(100, 116, 139)
            );

            for (int i = 0; i < 3; i++) {

                blades.fill(
                    new Ellipse2D.Double(
                        -10, -39, 20, 35
                    )
                );

                blades.rotate(
                    Math.PI * 2 / 3
                );
            }

            blades.dispose();

            g2.setColor(
                new Color(203, 213, 225)
            );

            g2.fillOval(-9, -9, 18, 18);
        }

        private void drawAC(Graphics2D g2) {

            g2.setColor(
                new Color(226, 232, 240)
            );

            g2.fillRoundRect(
                -58, -28, 116, 50, 12, 12
            );

            g2.setColor(
                new Color(51, 65, 85)
            );

            g2.fillRoundRect(
                4, -20, 45, 22, 5, 5
            );

            g2.setColor(
                device.on()
                ? new Color(74, 222, 128)
                : new Color(148, 163, 184)
            );

            g2.setFont(
                new Font(
                    "SansSerif", Font.BOLD, 13
                )
            );

            g2.drawString(
                device.on()
                ? device.temperature() + "\u00B0C"
                : "--",
                10, -4
            );

            g2.setColor(
                new Color(100, 116, 139)
            );

            for (int i = 0; i < 3; i++) {

                g2.drawLine(
                    -45, 9 + i * 4,
                     45, 9 + i * 4
                );
            }

            if (device.on()) {

                g2.setColor(
                    new Color(56, 189, 248)
                );

                g2.setStroke(
                    new BasicStroke(2)
                );

                for (int i = -35; i <= 35; i += 35) {

                    g2.drawLine(
                        i, 28, i, 45
                    );

                    g2.drawLine(
                        i, 45, i - 5, 39
                    );

                    g2.drawLine(
                        i, 45, i + 5, 39
                    );
                }
            }
        }
    }
}

