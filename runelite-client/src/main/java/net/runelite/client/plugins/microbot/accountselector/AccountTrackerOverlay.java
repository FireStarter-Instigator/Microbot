package net.runelite.client.plugins.microbot.accountselector;

import com.google.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class AccountTrackerOverlay extends OverlayPanel {

    @Inject
    private Client client;
    @Inject
    AutoLoginPlugin plugin;

    public AccountTrackerOverlay() {
        setPosition(OverlayPosition.TOP_LEFT);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
    }

    @Override
    public Dimension render(Graphics2D graphics) {
        int x = 10;
        int y = 20;
        int lineHeight = 16;
        int padding = 8;
        int maxWidth = 500;

        List<String> lines = new ArrayList<>();

        long currentSessionMillis = plugin.getUptimeMillis();
        long currentSessionHours = currentSessionMillis / (1000 * 60 * 60);
        String formattedCurrentSession = formatDuration(currentSessionMillis);

        long absoluteMillis = plugin.getTotalAbsoluteMillis();
        String formattedAbsolute = formatDuration(absoluteMillis);

        String milestoneLabel = "";
        Color milestoneColor = Color.WHITE;

        if (currentSessionHours >= 420) {
            milestoneLabel = "420hrs";
            milestoneColor = Color.RED;
        } else {
            long base = (currentSessionHours / 100) * 100;
            long offset = currentSessionHours - base;

            // Always show milestone for 0 hours and above
            if (currentSessionHours >= 0) {
                if (offset == 0) {
                    milestoneLabel = base + "hrs";
                    switch ((int) base) {
                        case 0:
                            milestoneColor = Color.CYAN; // Color for 0hrs
                            break;
                        case 100:
                        case 400:
                            milestoneColor = Color.MAGENTA;
                            break;
                        case 200:
                            milestoneColor = Color.YELLOW;
                            break;
                        case 300:
                            milestoneColor = Color.BLUE;
                            break;
                        default:
                            milestoneColor = Color.WHITE;
                            break;
                    }
                } else if (offset <= 72) {
                    milestoneLabel = base + " + " + offset + "hrs";
                    if (offset <= 24) milestoneColor = Color.GREEN;
                    else if (offset <= 48) milestoneColor = Color.ORANGE;
                    else milestoneColor = Color.YELLOW;
                }
            }
        }

        String milestoneRawLabel = milestoneLabel.isEmpty() ? "" : " - " + milestoneLabel;

        String header = "ACC SESSION TRACKER: " + formattedCurrentSession + milestoneRawLabel + " | TOTAL: " + formattedAbsolute;
        lines.add(header);

        for (int i = 0; i < 9; i++) {
            Microbot.AccountSessionData data = Microbot.accountSessionMap.getOrDefault(i, new Microbot.AccountSessionData());

            String status = data.isOnline ? "O0NLINE" : "OFFLINE";
            long duration = data.totalLoginTime;
            if (data.isOnline && data.loginTime != -1) {
                duration += System.currentTimeMillis() - data.loginTime;
            }

            String time = formatDuration(duration);
            int gainedXp = 0;

            if (data.isOnline && data.startDefXp != -1) {
                gainedXp = Microbot.getClient().getSkillExperience(Skill.DEFENCE) - data.startDefXp;
            } else if (data.currentDefXp != -1 && data.startDefXp != -1) {
                gainedXp = Math.max(0, data.currentDefXp - data.startDefXp);
            } else if (Microbot.sealedDefXp > 0 && data.startDefXp != -1) {
                gainedXp = Math.max(0, Microbot.sealedDefXp - data.startDefXp);
            } 

            String line;
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("ACC %02d \"%s\" - ", i, time));

            if (data.isBanned) {
                sb.append("BANANAS");
            } else {
                sb.append(status);
            }

            sb.append(" - DEF XP: ").append(gainedXp).append(" xp");

            if (data.isFreshie) {
                sb.append(" - FRESHIE [Round ").append(data.freshieRoundCount).append("]");
            }

            line = sb.toString();
            lines.add(line);
        }

        // Background
        int boxHeight = lines.size() * lineHeight + padding * 2;
        graphics.setColor(new Color(0, 0, 0, 160));
        graphics.fillRoundRect(x - padding, y - lineHeight + 2, maxWidth, boxHeight, 10, 10);

        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        y += padding;

        for (String line : lines) {
            if (line.startsWith("ACC SESSION TRACKER:")) {
                // Split the header to color differently
                String[] parts = line.split(" \\| ");
                String sessionPart = parts[0]; // "ACC SESSION TRACKER: XX.XX.XX - milestone"
                String totalPart = parts.length > 1 ? parts[1] : ""; // "TOTAL: XX.XX.XX"

                // Draw session part with existing milestone logic
                if (milestoneRawLabel.isEmpty()) {
                    graphics.setColor(Color.WHITE);
                    graphics.drawString(sessionPart, x, y);
                } else {
                    String sessionBase = sessionPart.replace(milestoneRawLabel, "");
                    graphics.setColor(Color.WHITE);
                    graphics.drawString(sessionBase, x, y);

                    int baseWidth = graphics.getFontMetrics().stringWidth(sessionBase);
                    graphics.setColor(milestoneColor);
                    graphics.drawString(milestoneRawLabel, x + baseWidth, y);
                }

                // Draw total part in white (changed from black to white for visibility)
                if (!totalPart.isEmpty()) {
                    String sessionPartFull = milestoneRawLabel.isEmpty() ? sessionPart : sessionPart.replace(milestoneRawLabel, "") + milestoneRawLabel;
                    int sessionWidth = graphics.getFontMetrics().stringWidth(sessionPartFull); // FIXED: Use sessionPartFull instead of sessionPart
                    graphics.setColor(Color.WHITE);
                    graphics.drawString(" | " + totalPart, x + sessionWidth, y);
                }

            } else if (line.contains("O0NLINE")) {
                graphics.setColor(Color.GREEN);
                graphics.drawString(line, x, y);
            } else if (line.contains("OFFLINE")) {
                graphics.setColor(Color.WHITE);
                graphics.drawString(line, x, y);
            } else if (line.contains("BANNED")) {
                graphics.setColor(Color.RED);
                graphics.drawString(line, x, y);
            } else {
                graphics.setColor(Color.GREEN);
                graphics.drawString(line, x, y);
            }

            y += lineHeight;
        }

        return new Dimension(maxWidth, y);
    }

    private String safeColorWrap(String text, Color color) {
        String hex = String.format("%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
        return "<col=" + hex + ">" + text + "</col>";
    }

    private String formatDuration(long millis) {
        long seconds = millis / 1000;
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        return String.format("%02d.%02d.%02d", hours, minutes, secs);
    }
}