package com.gameplay.uiux.widget.collection.unit;

import com.gameplay.data.masterdata.template.pokemon.form.PokemonForm;
import com.utils.StringUtils;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class UnitIconCache {

    /*------------------------------------------------------------------------------------------------------------------
    .  Constants                                                                             */

    private static final String FOLDER = "unit/icon/";
    private static final String POKEMON_FOLDER = "pokemon/icon/";

    private static final double POKEMON_CROP = 0.6;						//	Icon pokemon chỉ lấy phần đầu ảnh: 60% chiều cao tính từ trên

    private static final BufferedImage MISSING = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

    /*------------------------------------------------------------------------------------------------------------------
    .  Fields                                                                               */

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();		//	Khoá theo đường dẫn file nên icon unit và icon pokemon không lẫn nhau

    /*------------------------------------------------------------------------------------------------------------------
    .  Constructor                                                                               */

    private UnitIconCache() {}

    /*------------------------------------------------------------------------------------------------------------------
    .  Draw                                                                                 */

    // Vẽ icon của unit vào ô (x, y, size x size); không có file thì vẽ ô xám kèm id
    public static void draw(Graphics2D g, String starUnitId, int x, int y, int size) {
       draw(g, starUnitId, null, x, y, size);
    }

    // Như trên, nhưng unit không có icon riêng thì dùng icon của pokemon theo form hiện tại (form null = bỏ qua bước này)
    public static void draw(Graphics2D g, String starUnitId, PokemonForm pokemonForm, int x, int y, int size) {
       BufferedImage icon = get(unitPath(starUnitId));
       double crop = 1.0;
       if (icon == MISSING && pokemonForm != null) {
          icon = get(pokemonPath(pokemonForm));
          crop = POKEMON_CROP;
       }

       if (icon != MISSING) {
          Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
          g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
          paintImage(g, icon, x, y, size, crop);
          if (old != null) {
             g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
          }
          return;
       }

       g.setColor(new Color(255, 255, 255, 40));
       g.fillRoundRect(x, y, size, size, 16, 16);
       g.setColor(new Color(255, 255, 255, 150));
       g.setFont(g.getFont().deriveFont(Font.BOLD, Math.max(12f, size / 5f)));
       FontMetrics fm = g.getFontMetrics();
       g.drawString(starUnitId, x + (size - fm.stringWidth(starUnitId)) / 2, y + (size + fm.getAscent()) / 2 - 4);
    }

    //	Lấy phần trên cùng cao crop * chiều cao ảnh, rồi cắt thành hình vuông ở giữa theo chiều ngang để lấp đầy ô mà không méo
    private static void paintImage(Graphics2D g, BufferedImage icon, int x, int y, int size, double crop) {
       int w = icon.getWidth();
       int h = Math.max(1, (int) Math.round(icon.getHeight() * crop));
       int side = Math.min(w, h);
       int sx = (w - side) / 2;
       g.drawImage(icon, x, y, x + size, y + size, 0, 0, side, side, null);
    }

    /*------------------------------------------------------------------------------------------------------------------
    .  Paths                                                                                  */

    private static String unitPath(String starUnitId) {
       return FOLDER + "icon" + StringUtils.lowerSnakeCase(starUnitId) + ".png";
    }

    private static String pokemonPath(PokemonForm pokemonForm) {
       return POKEMON_FOLDER + "icon" +
             String.format("%04d_f%02d_s%01d", pokemonForm.getPokedexNumber(), pokemonForm.getPokemonFormId(), 0) + ".png";
    }

    /*------------------------------------------------------------------------------------------------------------------
    .  Loading                                                                                  */

    private static BufferedImage get(String path) {
       return CACHE.computeIfAbsent(path, UnitIconCache::load);
    }

    private static BufferedImage load(String path) {
       try (InputStream in = UnitIconCache.class.getResourceAsStream("/assets/" + path)) {
          if (in != null) {
             return ImageIO.read(in);
          }
          Path file = Path.of("resources", "assets", path);
          return Files.exists(file) ? ImageIO.read(file.toFile()) : MISSING;
       } catch (IOException e) {
          return MISSING;
       }
    }
}