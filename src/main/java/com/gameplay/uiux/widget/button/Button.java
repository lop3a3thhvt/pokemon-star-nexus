package com.gameplay.uiux.widget.button;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class Button {

    /*--------------------------------------------------------------------------------------------------------------
    .  Fields                                                                            */

    private final String label;
    private final Runnable action;
    private final Rectangle bounds = new Rectangle();

    private boolean hovered;
    private boolean pressed;
    private boolean enabled = true;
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
          g2.setPaint(new GradientPaint(0, bounds.y, new Color(44, 92, 190, alpha),
                0, bounds.y + bounds.height, new Color(18, 44, 116, alpha)));
          g2.fill(shape);

          //  Vệt sáng mỏng ở nửa trên cho cảm giác kính
          g2.setColor(new Color(255, 255, 255, hovered ? 55 : 28));
          g2.fill(new RoundRectangle2D.Float(bounds.x + 3, bounds.y + 3, bounds.width - 6, bounds.height * 0.45f, 15, 15));

          g2.setColor(new Color(255, 255, 255, hovered ? 255 : 170));
          g2.setStroke(new BasicStroke(2f));
          g2.draw(shape);
       }

       //  Nút cao (vd. save đầu tiên) dùng chữ lớn hơn
       g2.setFont(g2.getFont().deriveFont(Font.BOLD, bounds.height >= 70 ? 26f : 22f));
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

    public boolean click(int x, int y) {
       if (!enabled || !bounds.contains(x, y)) {
          return false;
       }
       action.run();
       return true;
    }
}
