package com.gameplay.uiux.screen.save;

import com.gameplay.uiux.core.Screen;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.function.Consumer;

public class NameSettingScreen implements Screen {

    /*------------------------------------------------------------------------------------------------------------------
    .  Theme                                                                               */

    private static final Color BG_TOP      = new Color(4, 6, 18);
    private static final Color BG_BOTTOM   = new Color(16, 10, 40);
    private static final Color NEON_CYAN   = new Color(0, 229, 255);
    private static final Color NEON_VIOLET = new Color(176, 92, 255);
    private static final double HEX_RADIUS = 30;
    private static final Path2D HEX = hexagon(0, 0, HEX_RADIUS - 1.5);

    // Font công nghệ, hỗ trợ tiếng Việt. Ưu tiên file trong resources, sau đó font cài sẵn, cuối cùng là font mặc định.
    private static final Font TECH_FONT = loadTechFont();

    private static Font loadTechFont() {
       try (InputStream in = NameSettingScreen.class.getResourceAsStream("/fonts/ChakraPetch-Bold.ttf")) {
          if (in != null) {
             return Font.createFont(Font.TRUETYPE_FONT, in);
          }
       } catch (Exception ignored) {
          // rơi xuống fallback
       }
       String[] candidates = {"Chakra Petch", "Exo 2", "Oxanium", "Bahnschrift", "Segoe UI", "Dialog"};
       String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
       for (String want : candidates) {
          for (String have : installed) {
             if (have.equalsIgnoreCase(want)) {
                return new Font(have, Font.BOLD, 12);
             }
          }
       }
       return new Font(Font.SANS_SERIF, Font.BOLD, 12);
    }

    /*------------------------------------------------------------------------------------------------------------------
    .  Fields                                                                               */

    private final String prompt;
    private final int maxLength;
    private final Consumer<String> onConfirm;
    private final Runnable onCancel;                  // Có thể null: không cho quay lại
    private final StringBuilder text = new StringBuilder();

    private BufferedImage gradientCache;              // Nền gradient, dựng lại khi đổi kích thước
    private BufferedImage vignetteCache;              // Lớp tối dần ra rìa, vẽ đè lên lưới

    /*------------------------------------------------------------------------------------------------------------------
    .  Constructor                                                                               */

    public NameSettingScreen(String prompt, int maxLength, Consumer<String> onConfirm, Runnable onCancel) {
       this.prompt = prompt;
       this.maxLength = maxLength;
       this.onConfirm = onConfirm;
       this.onCancel = onCancel;
    }

    /*------------------------------------------------------------------------------------------------------------------
    .  Rendering                                                                             */

    @Override
    public void paint(Graphics2D g, int width, int height) {
       g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
       g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
       g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

       Stroke oldStroke = g.getStroke();
       double t = System.nanoTime() / 1_000_000_000.0;
       double pulse = 0.65 + 0.35 * Math.sin(t * 2.2);          // 0.3 .. 1.0

       // 1. Nền: gradient → lưới lục giác chuyển động → vignette
       if (gradientCache == null || gradientCache.getWidth() != width || gradientCache.getHeight() != height) {
          buildBackgroundLayers(width, height);
       }
       g.drawImage(gradientCache, 0, 0, null);
       drawMovingHexGrid(g, width, height, t);
       g.drawImage(vignetteCache, 0, 0, null);

       // 2. Vầng sáng nhẹ sau ô nhập
       int cx = width / 2, cy = height / 2;
       g.setPaint(new RadialGradientPaint(cx, cy, 420f, new float[]{0f, 1f},
             new Color[]{withAlpha(NEON_CYAN, (int) (38 * pulse)), withAlpha(NEON_CYAN, 0)}));
       g.fillRect(0, 0, width, height);

       // 3. Tiêu đề
       drawGlowText(g, prompt.toUpperCase(), cx, cy - 64, 28f, Color.WHITE, NEON_CYAN, 0.6 + 0.4 * pulse);
       int lineW = 140;
       g.setPaint(new GradientPaint(cx - lineW, 0, withAlpha(NEON_CYAN, 0), cx, 0, NEON_CYAN));
       g.fillRect(cx - lineW, cy - 50, lineW, 2);
       g.setPaint(new GradientPaint(cx, 0, NEON_VIOLET, cx + lineW, 0, withAlpha(NEON_VIOLET, 0)));
       g.fillRect(cx, cy - 50, lineW, 2);

       // 4. Ô nhập: khung vát góc + viền phát sáng
       int boxW = 520, boxH = 60;
       int bx = cx - boxW / 2, by = cy - 30;
       Shape box = chamferRect(bx, by, boxW, boxH, 14);

       g.setPaint(new GradientPaint(0, by, new Color(20, 30, 60, 190), 0, by + boxH, new Color(10, 12, 30, 190)));
       g.fill(box);
       drawNeonOutline(g, box, bx, bx + boxW, pulse);
       drawCornerTicks(g, bx, by, boxW, boxH);

       // 5. Chữ đang gõ + con trỏ (thanh sáng, không làm lệch chữ)
       g.setFont(TECH_FONT.deriveFont(Font.BOLD, 26f));
       FontMetrics fm = g.getFontMetrics();
       String s = text.toString();
       int textW = fm.stringWidth(s);
       int textX = cx - textW / 2;
       int baseline = by + (boxH + fm.getAscent() - fm.getDescent()) / 2;

       drawGlowText(g, s, cx, baseline, 26f, Color.WHITE, NEON_CYAN, 0.5);

       boolean caret = (System.nanoTime() / 500_000_000L) % 2 == 0;
       if (caret) {
          int caretX = textX + textW + 4;
          g.setColor(withAlpha(NEON_CYAN, 70));
          g.fillRect(caretX - 2, by + 14, 7, boxH - 28);
          g.setColor(NEON_CYAN);
          g.fillRect(caretX, by + 16, 3, boxH - 32);
       }

       // 6. Bộ đếm ký tự + gợi ý phím
       drawCentered(g, text.length() + " / " + maxLength, bx + boxW - 40, by + boxH + 22, 13f,
             new Color(150, 200, 255, 140));

       String hint = (onCancel == null) ? "ENTER  Confirm" : "ENTER  Confirm      ESC  Return";
       drawCentered(g, hint, cx, by + boxH + 60, 15f, new Color(190, 215, 255, 150));

       g.setStroke(oldStroke);
    }

    /*------------------------------------------------------------------------------------------------------------------
    .  Background                                                                           */

    private void buildBackgroundLayers(int width, int height) {
       gradientCache = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
       Graphics2D g = gradientCache.createGraphics();
       g.setPaint(new GradientPaint(0, 0, BG_TOP, 0, height, BG_BOTTOM));
       g.fillRect(0, 0, width, height);
       g.dispose();

       vignetteCache = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
       g = vignetteCache.createGraphics();
       g.setPaint(new RadialGradientPaint(width / 2f, height / 2f, Math.max(width, height) * 0.75f,
             new float[]{0.35f, 1f},
             new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 190)}));
       g.fillRect(0, 0, width, height);
       g.dispose();
    }

    private void drawMovingHexGrid(Graphics2D g, int width, int height, double t) {
       double r = HEX_RADIUS;
       double hexW = Math.sqrt(3) * r;
       double rowH = 1.5 * r;

       // Lưới trôi chéo. Offset lặp theo chu kỳ của lưới nên không bị giật khi quay vòng.
       double offX = (t * 14) % hexW;
       double offY = (t * 9) % (2 * rowH);

       double cx = width / 2.0, cy = height / 2.0;
       double maxR = Math.hypot(cx, cy);
       double ringR = (t * 180) % (maxR + 250);       // vòng sáng lan từ tâm ra rìa

       AffineTransform saved = g.getTransform();
       g.setStroke(new BasicStroke(1f));

       int rows = (int) (height / rowH) + 3;
       int cols = (int) (width / hexW) + 3;
       for (int row = -2; row < rows; row++) {
          for (int col = -2; col < cols; col++) {
             double hx = col * hexW + ((row & 1) != 0 ? hexW / 2 : 0) + offX;
             double hy = row * rowH + offY;

             // Độ sáng chỉ phụ thuộc vị trí trên màn hình + thời gian → liền mạch khi lưới trôi
             double dist = Math.hypot(hx - cx, hy - cy);
             double d = (dist - ringR) / 55.0;
             double ring = Math.exp(-d * d);

             double wave = 0.5 + 0.5 * Math.sin(hx * 0.012 + hy * 0.009 - t * 1.1);
             wave = Math.pow(wave, 4);

             double spark = (0.5 + 0.5 * Math.sin(hx * 0.037 - t * 1.7))
                   * (0.5 + 0.5 * Math.sin(hy * 0.041 + t * 1.3));
             spark = Math.pow(spark, 6);

             double b = Math.min(1.0, ring * 0.9 + wave * 0.45 + spark * 0.6);

             double mix = Math.max(0, Math.min(1, hx / width));
             Color base = lerp(NEON_CYAN, NEON_VIOLET, mix);

             g.translate(hx, hy);
             if (b > 0.08) {
                g.setColor(withAlpha(base, (int) (8 + 70 * b)));
                g.fill(HEX);
             }
             g.setColor(withAlpha(base, (int) (24 + 150 * b)));
             g.draw(HEX);
             g.setTransform(saved);
          }
       }
    }

    private static Path2D hexagon(double cx, double cy, double r) {
       Path2D p = new Path2D.Double();
       for (int i = 0; i < 6; i++) {
          double a = Math.toRadians(60 * i + 30);
          double x = cx + r * Math.cos(a);
          double y = cy + r * Math.sin(a);
          if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
       }
       p.closePath();
       return p;
    }

    /*------------------------------------------------------------------------------------------------------------------
    .  Neon helpers                                                                          */

    // Hình chữ nhật vát 2 góc chéo (trên-trái, dưới-phải) cho cảm giác sci-fi
    private static Shape chamferRect(int x, int y, int w, int h, int c) {
       Path2D p = new Path2D.Double();
       p.moveTo(x + c, y);
       p.lineTo(x + w, y);
       p.lineTo(x + w, y + h - c);
       p.lineTo(x + w - c, y + h);
       p.lineTo(x, y + h);
       p.lineTo(x, y + c);
       p.closePath();
       return p;
    }

    // Viền phát sáng: nhiều lớp nét mờ dần bên ngoài + lõi sáng gradient cyan → tím
    private static void drawNeonOutline(Graphics2D g, Shape shape, int x1, int x2, double pulse) {
       for (int i = 7; i >= 1; i--) {
          int alpha = (int) ((10 + (8 - i) * 3) * pulse);
          g.setStroke(new BasicStroke(2f + i * 2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
          g.setPaint(new GradientPaint(x1, 0, withAlpha(NEON_CYAN, alpha), x2, 0, withAlpha(NEON_VIOLET, alpha)));
          g.draw(shape);
       }
       g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
       g.setPaint(new GradientPaint(x1, 0, NEON_CYAN, x2, 0, NEON_VIOLET));
       g.draw(shape);
    }

    // Vạch trang trí ở các góc, nhô ra ngoài khung
    private static void drawCornerTicks(Graphics2D g, int x, int y, int w, int h) {
       g.setStroke(new BasicStroke(2f));
       g.setColor(NEON_CYAN);
       g.drawLine(x - 8, y + 24, x - 8, y + 6);
       g.drawLine(x - 8, y + 6, x + 10, y - 8);
       g.setColor(NEON_VIOLET);
       g.drawLine(x + w + 8, y + h - 24, x + w + 8, y + h - 6);
       g.drawLine(x + w + 8, y + h - 6, x + w - 10, y + h + 8);
    }

    private static void drawGlowText(Graphics2D g, String s, int centerX, int baseline, float size,
                                     Color core, Color glow, double intensity) {
       g.setFont(TECH_FONT.deriveFont(Font.BOLD, size));
       int x = centerX - g.getFontMetrics().stringWidth(s) / 2;

       for (int r = 4; r >= 1; r--) {
          g.setColor(withAlpha(glow, (int) (22 * intensity)));
          for (int dx = -r; dx <= r; dx += r) {
             for (int dy = -r; dy <= r; dy += r) {
                if (dx != 0 || dy != 0) {
                   g.drawString(s, x + dx, baseline + dy);
                }
             }
          }
       }
       g.setColor(core);
       g.drawString(s, x, baseline);
    }

    private static void drawCentered(Graphics2D g, String s, int centerX, int baseline, float size, Color color) {
       g.setFont(TECH_FONT.deriveFont(Font.BOLD, size));
       g.setColor(color);
       g.drawString(s, centerX - g.getFontMetrics().stringWidth(s) / 2, baseline);
    }

    private static Color withAlpha(Color c, int alpha) {
       return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    private static Color lerp(Color a, Color b, double f) {
       return new Color(
             (int) (a.getRed() + (b.getRed() - a.getRed()) * f),
             (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * f),
             (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * f));
    }

    /*------------------------------------------------------------------------------------------------------------------
    .  Input                                                                                */

    // Chữ gõ vào đến từ KEY_TYPED (có hỗ trợ bộ gõ tiếng Việt); Enter / Esc / Backspace đến từ KEY_PRESSED
    @Override
    public void onKey(KeyEvent event) {
       if (event.getID() == KeyEvent.KEY_TYPED) {
          char c = event.getKeyChar();
          if (!Character.isISOControl(c) && text.length() < maxLength) {
             text.append(c);
          }
          return;
       }
       if (event.getID() != KeyEvent.KEY_PRESSED) {
          return;
       }

       switch (event.getKeyCode()) {
          case KeyEvent.VK_BACK_SPACE -> {
             if (!text.isEmpty()) {
                text.deleteCharAt(text.length() - 1);
             }
          }
          case KeyEvent.VK_ENTER -> {
             String name = text.toString().strip();
             if (!name.isEmpty()) {
                onConfirm.accept(name);
             }
          }
          case KeyEvent.VK_ESCAPE -> {
             if (onCancel != null) {
                onCancel.run();
             }
          }
          default -> {
          }
       }
    }
}