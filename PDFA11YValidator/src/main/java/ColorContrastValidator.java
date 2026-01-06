

import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.graphics.color.PDColor;
import org.apache.pdfbox.pdmodel.graphics.image.PDImage;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.contentstream.PDFGraphicsStreamEngine;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.util.Matrix;
import org.apache.pdfbox.util.Vector;
import java.awt.geom.Point2D;
import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * ✅ ColorContrastValidator v3.4
 * -----------------------------------------------------------
 * Extracts actual text colors from a PDF using PDFGraphicsStreamEngine,
 * computes WCAG 2.1 contrast ratio vs white background,
 * and reports Fail if contrast < 4.5:1.
 *
 * Adds fallback messages when PDF has no selectable text
 * (e.g., scanned or image-only documents).
 *
 * Compatible with ConsolidatedReportGenerator (v3.3+)
 * Author: Santu Banerjee
 * Version: 3.4
 */
public class ColorContrastValidator {

    /**
     * Main validator entry point (returns structured results)
     */
    public static List<ValidationResultModel> validateColorContrast(String filePath) {
        List<ValidationResultModel> results = new ArrayList<>();
        System.out.println("====================================================");
        System.out.println("🎨 Starting Color Contrast Validation: " + filePath);
        System.out.println("====================================================");

        File file = new File(filePath);
        if (!file.exists()) {
            results.add(new ValidationResultModel(0, "ColorContrastValidator", "File Presence", "Fail", "File not found."));
            return results;
        }

        try (PDDocument doc = PDDocument.load(file)) {
            int totalPages = doc.getNumberOfPages();
            boolean anyTextFound = false;
            int checks = 0;

            for (int i = 0; i < totalPages; i++) {
                PDPage page = doc.getPage(i);
                ColorExtractionEngine engine = new ColorExtractionEngine(page);
                engine.processPage(page);

                List<ColorData> colorData = engine.getColorDataList();
                if (!colorData.isEmpty()) {
                    anyTextFound = true;
                }

                for (ColorData cd : colorData) {
                    double contrast = calculateContrast(cd.rgb, new float[]{1f, 1f, 1f}); // vs white
                    checks++;

                    if (contrast < 4.5) {
                        results.add(new ValidationResultModel(
                                i + 1,
                                "ColorContrastValidator",
                                "Text Contrast",
                                "Fail",
                                String.format("Low contrast %.2f:1 for text \"%s\"", contrast, truncate(cd.text, 30)),
                                String.format("FG: #%02X%02X%02X", (int)(cd.rgb[0]*255), (int)(cd.rgb[1]*255), (int)(cd.rgb[2]*255)),
                                contrast
                        ));
                    } else {
                        results.add(new ValidationResultModel(
                                i + 1,
                                "ColorContrastValidator",
                                "Text Contrast",
                                "Pass",
                                String.format("Good contrast %.2f:1 for text \"%s\"", contrast, truncate(cd.text, 30)),
                                String.format("FG: #%02X%02X%02X", (int)(cd.rgb[0]*255), (int)(cd.rgb[1]*255), (int)(cd.rgb[2]*255)),
                                contrast
                        ));
                    }
                }
            }

            // 🔍 No selectable text case (image/scanned)
            if (!anyTextFound) {
                String msg = "No selectable text detected — likely scanned/image-based PDF. " +
                             "Color contrast cannot be analyzed without OCR or pixel-level inspection.";
                results.add(new ValidationResultModel(
                        0,
                        "ColorContrastValidator",
                        "Text Presence",
                        "Info",
                        msg
                ));
                System.out.println("⚠️  " + msg);
            }

            System.out.println("✅ Color Contrast validation completed for " + totalPages + " pages.");
            System.out.println("\n📊 Summary: " + checks + " text contrast checks completed.");
            System.out.println("✅ Returned " + results.size() + " validation entries for reporting.\n");

        } catch (Exception e) {
            results.add(new ValidationResultModel(0, "ColorContrastValidator", "Exception", "Fail",
                    "Error analyzing color contrast: " + e.getMessage()));
            System.err.println("❌ Error analyzing color contrast: " + e.getMessage());
        }

        return results;
    }

    // ----------------------------------------------------------------
    // 🎨 Internal Graphics Engine for extracting text & color
    // ----------------------------------------------------------------
    private static class ColorExtractionEngine extends PDFGraphicsStreamEngine {
        private final List<ColorData> colorDataList = new ArrayList<>();
        private PDColor currentColor = null;

        protected ColorExtractionEngine(PDPage page) { super(page); }

        @Override
        protected void showGlyph(Matrix textRenderingMatrix, PDFont font, int code, String unicode, Vector displacement)
                throws IOException {
            if (unicode != null && currentColor != null) {
                float[] rgb;
                try {
                    rgb = currentColor.getColorSpace().toRGB(currentColor.getComponents());
                } catch (Exception e) {
                    rgb = new float[]{0, 0, 0};
                }
                colorDataList.add(new ColorData(unicode.trim(), rgb));
            }
        }

        public void setNonStrokingColor(PDColor color) {
            this.currentColor = color;
        }

        public List<ColorData> getColorDataList() {
            return colorDataList;
        }

        // --- Unused methods ---
        @Override public void strokePath() {}
        @Override public void fillPath(int windingRule) {}
        @Override public void fillAndStrokePath(int windingRule) {}
        @Override public void clip(int windingRule) {}
        @Override public void moveTo(float x, float y) {}
        @Override public void lineTo(float x, float y) {}
        @Override public void curveTo(float x1, float y1, float x2, float y2, float x3, float y3) {}
        @Override public Point2D getCurrentPoint() { return null; }
        @Override public void closePath() {}
        @Override public void endPath() {}

		@Override
		public void appendRectangle(Point2D p0, Point2D p1, Point2D p2, Point2D p3) throws IOException {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void drawImage(PDImage pdImage) throws IOException {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void shadingFill(COSName shadingName) throws IOException {
			// TODO Auto-generated method stub
			
		}
    }

    // ----------------------------------------------------------------
    // 📦 Simple data holder for text and color
    // ----------------------------------------------------------------
    private static class ColorData {
        String text;
        float[] rgb;
        ColorData(String t, float[] c) { text = t; rgb = c; }
    }

    // ----------------------------------------------------------------
    // 🧮 WCAG 2.1 contrast ratio calculation
    // ----------------------------------------------------------------
    private static double calculateContrast(float[] fg, float[] bg) {
        double L1 = relLuminance(fg);
        double L2 = relLuminance(bg);
        double lighter = Math.max(L1, L2);
        double darker = Math.min(L1, L2);
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double relLuminance(float[] rgb) {
        double R = adjust(rgb[0]);
        double G = adjust(rgb[1]);
        double B = adjust(rgb[2]);
        return 0.2126 * R + 0.7152 * G + 0.0722 * B;
    }

    private static double adjust(float c) {
        return (c <= 0.03928) ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    // ----------------------------------------------------------------
    // 🔤 Utility methods
    // ----------------------------------------------------------------
    private static String truncate(String s, int max) {
        if (s == null) return "";
        s = s.replaceAll("\\s+", " ").trim();
        return s.length() > max ? s.substring(0, max - 3) + "..." : s;
    }

    // ----------------------------------------------------------------
    // 🧪 Standalone test
    // ----------------------------------------------------------------
    public static void main(String[] args) {
        String pdfPath = "src/main/resources/ACK203266690310825.pdf";
        List<ValidationResultModel> resultList = validateColorContrast(pdfPath);

        System.out.println("Detailed Report:");
        for (ValidationResultModel v : resultList) System.out.println(v);

        System.out.println("\n✅ Total Entries Returned: " + resultList.size());
    }
}
