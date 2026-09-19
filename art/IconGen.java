import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.File;

/**
 * Generates the mod icon: Create: Power Grid's logo with a screwdriver in front.
 * Usage: java art/IconGen.java <powergrid-icon.png> <out-dir>
 */
public class IconGen {
    static final int S = 1024; // working resolution, downscaled at the end

    public static void main(String[] args) throws Exception {
        BufferedImage base = ImageIO.read(new File(args[0]));
        File outDir = new File(args[1]);
        outDir.mkdirs();

        BufferedImage canvas = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = hq(canvas.createGraphics());
        g.drawImage(scale(base, S), 0, 0, null);

        // Screwdriver: handle in the bottom-right corner, tip pointing at the center.
        AffineTransform place = new AffineTransform();
        place.translate(905, 905);
        place.scale(1.18, 1.18);
        place.rotate(Math.toRadians(225));

        Shape handle = handleShape();
        Shape ferrule = new RoundRectangle2D.Double(262, -40, 44, 80, 14, 14);
        Shape shaft = shaftShape();
        Area silhouette = new Area(handle);
        silhouette.add(new Area(ferrule));
        silhouette.add(new Area(shaft));
        Shape sil = place.createTransformedShape(silhouette);

        // Soft drop shadow
        BufferedImage shadow = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = hq(shadow.createGraphics());
        sg.translate(14, 18);
        sg.setColor(new Color(0, 0, 0, 150));
        sg.fill(sil);
        sg.setStroke(new BasicStroke(44, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        sg.draw(sil);
        sg.dispose();
        g.drawImage(blur(blur(shadow, 9), 9), 0, 0, null);

        // White sticker border (matches the white ring of the original logo)
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(40, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(sil);
        g.fill(sil);

        // Dark outline
        Color outline = new Color(0x1E2630);
        g.setColor(outline);
        g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(sil);

        Graphics2D d = (Graphics2D) g.create();
        d.transform(place);

        // Shaft (steel)
        d.setPaint(new GradientPaint(0, -26, new Color(0xF4F7FA), 0, 26, new Color(0x6F7C88)));
        d.fill(shaft);
        d.setColor(new Color(255, 255, 255, 170));
        d.fill(new Rectangle2D.Double(306, -17, 246, 9));
        // Flat tip facet
        d.setColor(new Color(0x9AA7B3));
        d.fill(new Polygon(new int[]{556, 598, 598, 556}, new int[]{-23, -33, 33, 23}, 4));
        d.setColor(new Color(0x56616C));
        d.setStroke(new BasicStroke(4));
        d.draw(new Line2D.Double(556, -23, 556, 23));

        // Ferrule (brass, a nod to Create)
        d.setPaint(new GradientPaint(0, -40, new Color(0xFFE08A), 0, 40, new Color(0xB07A22)));
        d.fill(ferrule);
        d.setColor(new Color(0x7A5212));
        d.setStroke(new BasicStroke(4));
        d.draw(new Line2D.Double(284, -38, 284, 38));

        // Handle (orange, complementary to the blue background)
        d.setPaint(new GradientPaint(0, -62, new Color(0xFFA35C), 0, 62, new Color(0xC2410C)));
        d.fill(handle);
        // Grip grooves
        d.setColor(new Color(0x8A2C06));
        for (int x = 60; x <= 220; x += 40)
            d.fill(new RoundRectangle2D.Double(x, -46, 16, 92, 16, 16));
        // Highlight
        d.setColor(new Color(255, 255, 255, 110));
        d.fill(new RoundRectangle2D.Double(24, -48, 230, 16, 16, 16));
        d.dispose();

        // Re-stroke the outline on top so internal fills don't cover it
        g.setColor(outline);
        g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(sil);
        g.dispose();

        ImageIO.write(canvas, "png", new File(outDir, "icon_1024.png"));
        ImageIO.write(scale(canvas, 512), "png", new File(outDir, "icon_512.png"));
        ImageIO.write(scale(canvas, 256), "png", new File(outDir, "icon_256.png"));
    }

    static Shape handleShape() {
        // Slightly bulged handle, rounded butt end at x=0, joins the ferrule at x~270.
        Path2D p = new Path2D.Double();
        p.moveTo(40, -54);
        p.curveTo(120, -66, 200, -64, 270, -50);
        p.lineTo(270, 50);
        p.curveTo(200, 64, 120, 66, 40, 54);
        p.curveTo(-8, 48, -8, -48, 40, -54);
        p.closePath();
        return p;
    }

    static Shape shaftShape() {
        Path2D p = new Path2D.Double();
        p.moveTo(300, -23);
        p.lineTo(556, -23);
        p.lineTo(598, -33);
        p.lineTo(606, -33);
        p.lineTo(606, 33);
        p.lineTo(598, 33);
        p.lineTo(556, 23);
        p.lineTo(300, 23);
        p.closePath();
        return p;
    }

    static Graphics2D hq(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    /** Progressive halving for clean downscales. */
    static BufferedImage scale(BufferedImage src, int size) {
        BufferedImage cur = src;
        int w = src.getWidth();
        while (w / 2 >= size) {
            w /= 2;
            cur = resize(cur, w);
        }
        return w == size ? cur : resize(cur, size);
    }

    static BufferedImage resize(BufferedImage src, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = hq(out.createGraphics());
        g.drawImage(src, 0, 0, size, size, null);
        g.dispose();
        return out;
    }

    static BufferedImage blur(BufferedImage src, int r) {
        int n = r * 2 + 1;
        float[] k = new float[n];
        java.util.Arrays.fill(k, 1f / n);
        BufferedImage h = new ConvolveOp(new Kernel(n, 1, k), ConvolveOp.EDGE_NO_OP, null).filter(src, null);
        return new ConvolveOp(new Kernel(1, n, k), ConvolveOp.EDGE_NO_OP, null).filter(h, null);
    }
}
