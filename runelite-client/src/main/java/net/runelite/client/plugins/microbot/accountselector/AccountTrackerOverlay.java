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

        long uptimeMillis = plugin.getUptimeMillis();
        long uptimeHours = uptimeMillis / (1000 * 60 * 60);
        String formattedUptime = formatDuration(uptimeMillis);

        String milestoneLabel = "";
        Color milestoneColor = Color.WHITE;

        if (uptimeHours >= 420) {
            milestoneLabel = "420hrs";
            milestoneColor = Color.RED;
        } else {
            long base = (uptimeHours / 100) * 100;
            long offset = uptimeHours - base;

            if (offset == 0) {
                milestoneLabel = base + "hrs";
                switch ((int) base) {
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

        String milestoneRawLabel = milestoneLabel.isEmpty()
                ? "" : " - " + milestoneLabel;
        String header = "ACCOUNT SESSION TRACKER - " + formattedUptime;
        lines.add(header + milestoneRawLabel);

        for (int i = 0; i < 12; i++) {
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
                gainedXp = data.currentDefXp - data.startDefXp;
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
            if (line.startsWith("ACCOUNT SESSION TRACKER")) {
                // Draw header
                graphics.setColor(Color.WHITE);
                graphics.drawString(header, x, y);

                // Draw milestone label in color (manually positioned)
                if (!milestoneLabel.isEmpty()) {
                    int headerWidth = graphics.getFontMetrics().stringWidth(header);
                    graphics.setColor(milestoneColor);
                    graphics.drawString(" - " + milestoneLabel, x + headerWidth, y);
                }

            } else if (line.contains("00NLINE")) {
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

