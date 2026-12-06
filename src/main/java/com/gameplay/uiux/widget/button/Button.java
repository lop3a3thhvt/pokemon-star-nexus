package com.gameplay.uiux.widget.button;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

public class Button {

    /*--------------------------------------------------------------------------------------------------------------
    .  Fields                                                                            */

    private final String label;
    private final Runnable action;
    private final Rectangle bounds = new Rectangle();

    private boolean hovered;
    private boolean pressed;
    private boolean enabled = true;
    private BufferedImage frame;                               //  Khung ảnh 9-slice (vd. save đầu tiên); null = không dùng
    private int frameSlice;                                    //  Độ dày góc của ảnh khung (px trong ảnh gốc)
    private float fontSize;                                    //  0 = tự chọn theo chiều cao nút
    private int fontStyle = -1;                                //  -1 = theo font; hoặc Font.PLAIN / Font.BOLD
    private Font font;                                        //  Font riêng của nút (null = font mặc định, in đậm)
    private boolean card;                                      //  true: thẻ giấy da (viền kép + đinh tán ở góc)
    private Color fillTop, fillBottom;                         //  Màu riêng cho kiểu mặc định (null = xanh kính)
    private boolean light;                                     //  true: nền trắng, chữ xanh đậm (nút nổi bật)

    /*--------------------------------------------------------------------------------------------------------------
    .  Constructor                                                                            */

    public Button(String label, Runnable action) {
       this.label = label;
       this.action = action;
    }

    /*--------------------------------------------------------------------------------------------------------------
    .  Layout                                                                            */

    // Đặt vị trí / kích thước (toạ độ của màn hình logic, không phải pixel cửa sổ)
    public Button setBounds(int x, int y, int width, int height) {
       bounds.setBounds(x, y, width, height);
       return this;
    }

    public Button setEnabled(boolean enabled) {
       this.enabled = enabled;
       if (!enabled) {
          hovered = pressed = false;
       }
       return this;
    }

    //  Dùng chính ảnh làm khung: 4 góc giữ nguyên, 4 cạnh và phần giữa co giãn (9-slice)
    public Button setFrame(BufferedImage frame, int slice) {
       this.frame = frame;
       this.frameSlice = slice;
       return this;
    }

    //  Font riêng cho chữ của nút; kiểu chữ (đậm/thường) lấy theo chính font truyền vào
    public Button setFont(Font font) {
       this.font = font;
       return this;
    }

    //  Ép cỡ chữ cho nút này (0 = tự chọn theo chiều cao nút)
    public Button setFontSize(float fontSize) {
       this.fontSize = fontSize;
       return this;
    }

    //  Ép kiểu chữ: Font.PLAIN hoặc Font.BOLD (-1 = theo font của nút, mặc định in đậm)
    public Button setFontStyle(int fontStyle) {
       this.fontStyle = fontStyle;
       return this;
    }

    public Button setCard(boolean card) {
       this.card = card;
       return this;
    }

    public Button setColors(Color top, Color bottom) {
       this.fillTop = top;
       this.fillBottom = bottom;
       return this;
    }

    //  Kiểu nút nền trắng (vd. save đầu tiên)
    public Button setLight(boolean light) {
       this.light = light;
       return this;
    }

    /*--------------------------------------------------------------------------------------------------------------
    .  Input (Screen gọi vào)                                                                */

    public void mouseMoved(int x, int y) {
       hovered = enabled && bounds.contains(x, y);
    }

    public void mousePressed(int x, int y) {
       pressed = enabled && bounds.contains(x, y);
    }

    // Thả chuột trong vùng nút mà lúc nhấn cũng ở trong nút thì mới tính là bấm
    public boolean mouseReleased(int x, int y) {
       boolean clicked = enabled && pressed && bounds.contains(x, y);
       pressed = false;
       if (clicked) {
          action.run();
       }
       return clicked;
    }

    /*--------------------------------------------------------------------------------------------------------------
    .  Paint                                                                             */

    public void paint(Graphics2D g) {
       Graphics2D g2 = (Graphics2D) g.create();
       g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
       g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

       if (frame != null) {
          paintFramed(g2);
          g2.dispose();
          return;
       }

       if (card && !light) {                                  //  Nút nền trắng (save đầu) được ưu tiên hơn kiểu thẻ
          paintCard(g2);
          g2.dispose();
          return;
       }

       Shape shape = new RoundRectangle2D.Float(bounds.x, bounds.y, bounds.width, bounds.height, 18, 18);

       if (light) {
          //  Nền trắng: sáng dần khi hover, hơi xám xanh khi bấm
          int a = !enabled ? 150 : 255;
          Color top = pressed ? new Color(214, 228, 250, a) : hovered ? new Color(255, 255, 255, a) : new Color(255, 255, 255, a);
          Color bottom = pressed ? new Color(196, 214, 244, a) : hovered ? new Color(240, 247, 255, a) : new Color(228, 239, 255, a);
          g2.setPaint(new GradientPaint(0, bounds.y, top, 0, bounds.y + bounds.height, bottom));
          g2.fill(shape);

          g2.setColor(hovered ? new Color(50, 110, 215) : new Color(110, 160, 235));
          g2.setStroke(new BasicStroke(2f));
          g2.draw(shape);
       } else {
          //  Nền xanh đậm đủ đặc: chữ trắng vẫn đọc được kể cả khi nút nằm trên vùng sáng chói của nền
          int alpha = !enabled ? 120 : pressed ? 250 : hovered ? 232 : 212;
          Color topColor = (fillTop != null) ? fillTop : new Color(44, 92, 190);
          Color bottomColor = (fillBottom != null) ? fillBottom : new Color(18, 44, 116);
          g2.setPaint(new GradientPaint(0, bounds.y, withAlpha(topColor, alpha),
                0, bounds.y + bounds.height, withAlpha(bottomColor, alpha)));
          g2.fill(shape);

          //  Vệt sáng mỏng ở nửa trên cho cảm giác kính
          g2.setColor(new Color(255, 255, 255, hovered ? 55 : 28));
          g2.fill(new RoundRectangle2D.Float(bounds.x + 3, bounds.y + 3, bounds.width - 6, bounds.height * 0.45f, 15, 15));

          g2.setColor(new Color(255, 255, 255, hovered ? 255 : 170));
          g2.setStroke(new BasicStroke(2f));
          g2.draw(shape);
       }

       //  Nút cao (vd. save đầu tiên) dùng chữ lớn hơn
       g2.setFont(fontFor(g2, bounds.height >= 70 ? 26f : 22f));
       FontMetrics fm = g2.getFontMetrics();
       int textX = bounds.x + (bounds.width - fm.stringWidth(label)) / 2;
       int textY = bounds.y + (bounds.height - fm.getHeight()) / 2 + fm.getAscent() + (pressed ? 2 : 0);

       if (light) {
          g2.setColor(enabled ? new Color(18, 52, 120) : new Color(18, 52, 120, 120));
          g2.drawString(label, textX, textY);
       } else {
          if (enabled) {
             g2.setColor(new Color(0, 20, 70, 120));
             g2.drawString(label, textX + 1, textY + 2);       //  bóng chữ
          }
          g2.setColor(enabled ? Color.WHITE : new Color(255, 255, 255, 110));
          g2.drawString(label, textX, textY);
       }
       g2.dispose();
    }

    private void paintFramed(Graphics2D g2) {
       int x = bounds.x, y = bounds.y, w = bounds.width, h = bounds.height;
       int iw = frame.getWidth(), ih = frame.getHeight(), sl = frameSlice;

       //  Pixel art: phóng to theo số nguyên, không làm mờ. Góc không lớn quá nửa nút
       int scale = 1;                                         //  Mọi nút dùng chung độ dày khung (đổi số này để phóng to khung)
       int c = Math.min(sl * scale, Math.min(w, h) / 2);

       int[] sx = {0, sl, iw - sl, iw};
       int[] sy = {0, sl, ih - sl, ih};
       int[] dx = {x, x + c, x + w - c, x + w};
       int[] dy = {y, y + c, y + h - c, y + h};

       g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
       Composite old = g2.getComposite();
       if (!enabled) {
          g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
       }
       for (int r = 0; r < 3; r++) {
          for (int k = 0; k < 3; k++) {
             g2.drawImage(frame, dx[k], dy[r], dx[k + 1], dy[r + 1], sx[k], sy[r], sx[k + 1], sy[r + 1], null);
          }
       }
       g2.setComposite(old);

       //  Phản hồi hover / bấm trên phần nền trắng bên trong
       if (pressed) {
          g2.setColor(new Color(0, 0, 0, 24));
          g2.fillRect(dx[1], dy[1], dx[2] - dx[1], dy[2] - dy[1]);
       } else if (hovered) {
          g2.setColor(new Color(96, 152, 240, 36));
          g2.fillRect(dx[1], dy[1], dx[2] - dx[1], dy[2] - dy[1]);
       }

       //  Chữ canh trái, nằm trong phần nền trắng
       g2.setFont(fontFor(g2, 20f));
       FontMetrics fm = g2.getFontMetrics();
       int textX = dx[1] + 14;
       int textY = y + (h - fm.getHeight()) / 2 + fm.getAscent() + (pressed ? 2 : 0);
       g2.setColor(enabled ? new Color(40, 34, 52) : new Color(40, 34, 52, 120));
       g2.drawString(label, textX, textY);
    }

    private Font fontFor(Graphics2D g2, float size) {
       if (fontSize > 0) {
          size = fontSize;
       }
       Font base = (font != null) ? font : g2.getFont();
       if (fontStyle >= 0) {
          return base.deriveFont(fontStyle, size);
       }
       return (font != null) ? font.deriveFont(size) : base.deriveFont(Font.BOLD, size);
    }

    private static Color withAlpha(Color c, int alpha) {
       return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    private void paintCard(Graphics2D g2) {
       int x = bounds.x, y = bounds.y, w = bounds.width, h = bounds.height;
       int in = 10;
       Color dark = new Color(84, 62, 42);
       Color cream = new Color(238, 224, 198);

       //  Giấy nền kem
       RoundRectangle2D paper = new RoundRectangle2D.Float(x, y, w, h, 10, 10);
       g2.setColor(enabled ? cream : withAlpha(cream, 140));
       g2.fill(paper);
       g2.setColor(new Color(150, 120, 88));
       g2.setStroke(new BasicStroke(1.5f));
       g2.draw(paper);

       //  Mặt thẻ màu da bò: sáng hơn khi hover, tối hơn khi bấm
       Color tanTop = pressed ? new Color(194, 170, 132) : hovered ? new Color(224, 203, 166) : new Color(214, 192, 155);
       Color tanBottom = pressed ? new Color(182, 158, 120) : hovered ? new Color(212, 190, 152) : new Color(200, 177, 140);
       g2.setPaint(new GradientPaint(0, y + in, tanTop, 0, y + h - in, tanBottom));
       g2.fillRect(x + in, y + in, w - 2 * in, h - 2 * in);

       //  Viền kép: nét dày sát mặt thẻ, nét mảnh bên ngoài
       g2.setColor(dark);
       g2.setStroke(new BasicStroke(3f));
       g2.drawRect(x + in, y + in, w - 2 * in, h - 2 * in);
       g2.setColor(new Color(110, 86, 60));
       g2.setStroke(new BasicStroke(1.2f));
       g2.drawRect(x + 6, y + 6, w - 12, h - 12);

       //  Đinh tán ở 4 góc
       g2.setStroke(new BasicStroke(1.5f));
       for (int cx : new int[]{x + 6, x + w - 6}) {
          for (int cy : new int[]{y + 6, y + h - 6}) {
             g2.setColor(cream);
             g2.fillOval(cx - 4, cy - 4, 8, 8);
             g2.setColor(dark);
             g2.drawOval(cx - 4, cy - 4, 8, 8);
          }
       }

       //  Chữ nâu đậm, canh trái như ảnh mẫu
       g2.setFont(fontFor(g2, 20f));
       FontMetrics fm = g2.getFontMetrics();
       int textX = x + in + 18;
       int textY = y + (h - fm.getHeight()) / 2 + fm.getAscent() + (pressed ? 2 : 0);
       g2.setColor(enabled ? new Color(50, 37, 23) : new Color(50, 37, 23, 120));
       g2.drawString(label, textX, textY);
    }

    public boolean click(int x, int y) {
       if (!enabled || !bounds.contains(x, y)) {
          return false;
       }
       action.run();
       return true;
    }
}