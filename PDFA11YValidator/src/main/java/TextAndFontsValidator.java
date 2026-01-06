

import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.graphics.state.PDGraphicsState;
import org.apache.pdfbox.pdmodel.graphics.color.PDColor;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * ✅ Text & Fonts Validator (Consolidated Compatible)
 * ---------------------------------------------------------
 * Validates:
 *  - Embedded fonts
 *  - Unicode mappings (ToUnicode CMap)
 *  - Contrast ratio compliance (≥4.5:1)
 *  - Hidden text / overlay detection
 *  - Image-only (scanned) pages
 *
 * Uses: Apache PDFBox
 * Returns: List<ValidationResultModel> for unified accessibility reporting
 *
 * Author: Santu Banerjee
 * Version: 3.0
 */
public class TextAndFontsValidator {

    /**
     * Main validation entry point.
     */
    public static List<ValidationResultModel> validateTextAndFonts(String filePath) {
        List<ValidationResultModel> results = new ArrayList<>();

        System.out.println("====================================================");
        System.out.println("🔍 Starting Text & Fonts Validation: " + filePath);
        System.out.println("====================================================");

        File file = new File(filePath);
        if (!file.exists()) {
            results.add(new ValidationResultModel(0, "TextAndFontsValidator", "File Check", "Fail", "File not found."));
            return results;
        }

        try (PDDocument document = PDDocument.load(file)) {
            int totalPages = document.getNumberOfPages();
            if (totalPages == 0) {
                results.add(new ValidationResultModel(0, "TextAndFontsValidator", "Page Check", "Fail", "PDF contains no pages."));
                return results;
            }

            boolean allPagesImageOnly = true;
            int pageIndex = 0;

            for (PDPage page : document.getPages()) {
                pageIndex++;
                PDResources resources = page.getResources();

                if (resources == null) {
                    results.add(new ValidationResultModel(pageIndex, "TextAndFontsValidator", "Resource Check", "Fail",
                            "No resources found (possibly image-only)."));
                    continue;
                }

                // ------------------------------------------------------
                // 🅰️ Font Embedding & Unicode Mapping Validation
                // ------------------------------------------------------
                Iterable<COSName> fontNames = resources.getFontNames();
                boolean hasFonts = false;

                for (COSName fontName : fontNames) {
                    hasFonts = true;
                    allPagesImageOnly = false;

                    try {
                        PDFont font = resources.getFont(fontName);
                        if (font == null) continue;

                        String fontDisplay = font.getName();
                        PDFontDescriptor descriptor = font.getFontDescriptor();

                        // ---- Embedded font check ----
                        boolean embedded = descriptor != null && (
                                descriptor.getFontFile() != null ||
                                        descriptor.getFontFile2() != null ||
                                        descriptor.getFontFile3() != null);

                        if (embedded) {
                            results.add(new ValidationResultModel(pageIndex, "TextAndFontsValidator",
                                    "Embedded Fonts", "Pass", "Font embedded: " + fontDisplay));
                        } else {
                            results.add(new ValidationResultModel(pageIndex, "TextAndFontsValidator",
                                    "Embedded Fonts", "Fail", "Font not embedded: " + fontDisplay));
                        }

                        // ---- Unicode Mapping ----
                        try {
                            String unicodeTest = font.toUnicode(65);
                            if (unicodeTest == null) {
                                results.add(new ValidationResultModel(pageIndex, "TextAndFontsValidator",
                                        "Unicode Mapping", "Fail", "Missing ToUnicode CMap: " + fontDisplay));
                            } else {
                                results.add(new ValidationResultModel(pageIndex, "TextAndFontsValidator",
                                        "Unicode Mapping", "Pass", "Valid ToUnicode CMap: " + fontDisplay));
                            }
                        } catch (Exception e) {
                            results.add(new ValidationResultModel(pageIndex, "TextAndFontsValidator",
                                    "Unicode Mapping", "Fail", "Error checking CMap for " + fontDisplay + ": " + e.getMessage()));
                        }

                    } catch (Exception e) {
                        results.add(new ValidationResultModel(pageIndex, "TextAndFontsValidator",
                                "Font Extraction", "Fail", "Error extracting font: " + e.getMessage()));
                    }
                }

                // ------------------------------------------------------
                // 📄 Handle pages without fonts
                // ------------------------------------------------------
                if (!hasFonts) {
                    boolean hasText = false;
                    try {
                        PDFTextStripper stripper = new PDFTextStripper();
                        stripper.setStartPage(pageIndex);
                        stripper.setEndPage(pageIndex);
                        String text = stripper.getText(document);
                        hasText = text != null && !text.trim().isEmpty();
                    } catch (Exception ignored) {}

                    if (!hasText) {
                        results.add(new ValidationResultModel(pageIndex, "TextAndFontsValidator",
                                "Scanned Page", "Fail", "No selectable text or fonts found — possible image-only page."));
                    } else {
                        allPagesImageOnly = false;
                        results.add(new ValidationResultModel(pageIndex, "TextAndFontsValidator",
                                "Font Check", "Fail", "Fonts missing but selectable text found (may be unembedded)."));
                    }
                }

                // ------------------------------------------------------
                // 🎨 Contrast Ratio & Hidden Text Detection
                // ------------------------------------------------------
                try {
                    ContrastAndOpacityAnalyzer analyzer = new ContrastAndOpacityAnalyzer(pageIndex);
                    analyzer.processPage(page);
                    results.addAll(analyzer.getContrastResults());
                    results.addAll(analyzer.getHiddenTextResults());
                } catch (Exception e) {
                    results.add(new ValidationResultModel(pageIndex, "TextAndFontsValidator",
                            "Contrast/Opacity", "Fail", "Error analyzing text contrast/opacity: " +
                                    (e.getMessage() == null ? "Unknown" : e.getMessage())));
                }
            }

            // ------------------------------------------------------
            // ⚠️ Global summary and OCR detection
            // ------------------------------------------------------
            if (allPagesImageOnly) {
                System.out.println("⚠️  PDF appears to be image-only (no selectable text).");
                results.add(new ValidationResultModel(0, "TextAndFontsValidator", "OCR Requirement", "Fail",
                        "Entire document appears image-based — OCR required for accessibility."));
            }

            long passCount = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Pass")).count();
            long failCount = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Fail")).count();

            System.out.println("\n📊 SUMMARY:");
            System.out.println("• Total Pages: " + totalPages);
            System.out.println("• Embedded Fonts: Pass=" + passCount + ", Fail=" + failCount);
            System.out.println("• Unicode Mapping: Checked");
            System.out.println("• Contrast Ratio: Evaluated (≥4.5:1)");
            System.out.println("• Hidden Text/Overlays: Evaluated\n");
            System.out.println("✅ Text & Fonts validation completed.\n");

        } catch (Exception e) {
            results.add(new ValidationResultModel(0, "TextAndFontsValidator", "Exception", "Fail",
                    (e.getMessage() != null ? e.getMessage() : e.toString())));
        }

        return results;
    }

    // =======================================================
    // 🎨 Contrast & Hidden Text Analyzer
    // =======================================================
    private static class ContrastAndOpacityAnalyzer extends PDFTextStripper {
        private final int pageNumber;
        private final List<ValidationResultModel> contrastResults = new ArrayList<>();
        private final List<ValidationResultModel> hiddenTextResults = new ArrayList<>();

        public ContrastAndOpacityAnalyzer(int pageNumber) throws IOException {
            this.pageNumber = pageNumber;
        }

        @Override
        protected void processTextPosition(org.apache.pdfbox.text.TextPosition text) {
            try {
                PDGraphicsState gs = getGraphicsState();
                if (gs == null) return;

                PDColor color = gs.getNonStrokingColor();
                float opacity = (float) gs.getAlphaConstant();

                float[] rgb = getRGBColor(color);
                if (rgb == null) return;

                double luminance = 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2];
                double contrast = (Math.max(luminance, 1.0) + 0.05) / (Math.min(luminance, 1.0) + 0.05);

                if (contrast < 4.5) {
                    contrastResults.add(new ValidationResultModel(pageNumber, "TextAndFontsValidator", "Contrast Ratio", "Fail",
                            String.format("Low contrast (%.2f:1) for text: \"%s\"", contrast, text.getUnicode())));
                } else {
                    contrastResults.add(new ValidationResultModel(pageNumber, "TextAndFontsValidator", "Contrast Ratio", "Pass",
                            String.format("Good contrast (%.2f:1) for text: \"%s\"", contrast, text.getUnicode())));
                }

                if (opacity < 0.1) {
                    hiddenTextResults.add(new ValidationResultModel(pageNumber, "TextAndFontsValidator", "Hidden Text/Overlay", "Fail",
                            "Invisible text detected: \"" + text.getUnicode() + "\" (opacity=" + opacity + ")"));
                }

            } catch (Exception ignored) {
            }
        }

        private float[] getRGBColor(PDColor color) {
            try {
                if (color == null || color.getColorSpace() == null) return null;
                float[] rgb = color.getColorSpace().toRGB(color.getComponents());
                if (rgb.length == 3) return rgb;
            } catch (IOException ignored) {}
            return new float[]{0, 0, 0};
        }

        public List<ValidationResultModel> getContrastResults() {
            return contrastResults;
        }

        public List<ValidationResultModel> getHiddenTextResults() {
            return hiddenTextResults;
        }
    }

    // =======================================================
    // 🧪 Standalone Test Harness
    // =======================================================
    public static void main(String[] args) {
        String pdfPath = "src/main/resources/ACK203266690310825.pdf";
        List<ValidationResultModel> report = validateTextAndFonts(pdfPath);

        System.out.println("Detailed Report:");
        for (ValidationResultModel r : report) {
            System.out.println(r);
        }

        System.out.println("\n✅ Returned " + report.size() + " validation entries for reporting.");
    }
}
