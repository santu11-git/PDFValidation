

import java.io.File;
import java.io.IOException;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.*;
import org.apache.pdfbox.cos.*;

/**
 * ✅::Image Validator Utility (v3.1 Smart Skip Edition)::
 * --------------------------------------------------------
 * Validates accessibility for all <Figure> tags:
 *  - Figures alternate text
 *  - Nested alternate text
 *  - Associated content
 *  - Hides annotation
 *  - Decorative images (empty /Alt)
 *  - Long description (/ActualText)
 *  - Page-wise missing alt summary
 *  - Smart skip mode for untagged PDFs
 *
 * Compatible with: Apache PDFBox 2.x / 3.x
 * Author: Santu Banerjee
 * Version: 3.1
 **/
public class ImageValidator {

    public static List<ValidationResultModel> validateImageAccessibility(String pdfPath) {
        List<ValidationResultModel> results = new ArrayList<>();

        System.out.println("====================================================");
        System.out.println("🖼️  Starting Image Accessibility Validation: " + pdfPath);
        System.out.println("====================================================");

        File file = new File(pdfPath);
        if (!file.exists()) {
            results.add(new ValidationResultModel(0, "ImageValidator", "File Presence", "Fail", "File not found"));
            System.err.println("❌ File not found: " + pdfPath);
            return results;
        }

        try (PDDocument document = PDDocument.load(file)) {
            PDStructureTreeRoot treeRoot = document.getDocumentCatalog().getStructureTreeRoot();

            // ✅ SMART SKIP: handle untagged PDFs gracefully
            if (treeRoot == null) {
                results.add(new ValidationResultModel(0, "ImageValidator", "Figure Validation Skipped", "Info",
                        "Manual tagging required for accessibility evaluation. PDF lacks structure tree (/StructTreeRoot)."));
                results.add(new ValidationResultModel(0, "ImageValidator", "Structure Tree", "Fail",
                        "PDF not tagged — cannot verify alt text or figure structure."));

                System.out.println("❌ Structure Tree Root missing — this document is untagged.");
                System.out.println("ℹ️  Figure validation skipped. Manual tagging required (PDF/UA-1 §7.9.2).");
                System.out.println("====================================================");
                System.out.println("✅ Smart-Skip completed. 2 validation entries returned.");
                System.out.println("====================================================");
                return results;
            }

            // Normal validation path for tagged PDFs
            List<PDStructureElement> figures = new ArrayList<>();
            extractFigureElements(treeRoot, figures);

            if (figures.isEmpty()) {
                results.add(new ValidationResultModel(0, "ImageValidator", "Figure Elements", "Info",
                        "No <Figure> elements found in structure tree."));
                System.out.println("ℹ️  No <Figure> elements found — possibly decorative or scanned content.");
                return results;
            }

            Map<Integer, Integer> missingAltPerPage = new HashMap<>();
            for (PDStructureElement fig : figures) {
                String alt = getAltText(fig);
                String actualText = getActualText(fig);
                String type = getType(fig);
                if (!"Figure".equalsIgnoreCase(type)) continue;

                int pageNo = 0;
                try {
                    PDPage page = fig.getPage();
                    if (page != null) pageNo = document.getPages().indexOf(page) + 1;
                } catch (Exception ignored) {}

                // 1️⃣ Figures alternate text
                if (alt == null || alt.trim().isEmpty()) {
                    results.add(new ValidationResultModel(pageNo, "ImageValidator",
                            "Figures Alternate Text", "Fail", "Missing or empty /Alt text."));
                    missingAltPerPage.put(pageNo, missingAltPerPage.getOrDefault(pageNo, 0) + 1);
                } else {
                    results.add(new ValidationResultModel(pageNo, "ImageValidator",
                            "Figures Alternate Text", "Pass", "Alt text present: '" + alt + "'"));
                }

                // 2️⃣ Nested alternate text
                if (hasNestedAlt(fig)) {
                    results.add(new ValidationResultModel(pageNo, "ImageValidator",
                            "Nested Alternate Text", "Warning", "Nested <Figure> with redundant /Alt detected."));
                }

                // 3️⃣ Associated with content
                if (!isAssociatedWithContent(fig)) {
                    results.add(new ValidationResultModel(pageNo, "ImageValidator",
                            "Associated with Content", "Fail",
                            "<Figure> not linked to content (/K missing or invalid)."));
                } else {
                    results.add(new ValidationResultModel(pageNo, "ImageValidator",
                            "Associated with Content", "Pass", "Figure correctly linked with page content."));
                }

                // 4️⃣ Hides annotation
                if (isHiddenFromAssistiveTech(fig)) {
                    results.add(new ValidationResultModel(pageNo, "ImageValidator",
                            "Hides Annotation", "Warning",
                            "Figure marked hidden from assistive technologies (/H = true)."));
                }

                // 5️⃣ Decorative images
                if (alt != null && alt.trim().isEmpty()) {
                    results.add(new ValidationResultModel(pageNo, "ImageValidator",
                            "Decorative Image", "Pass", "Decorative image marked correctly (empty /Alt)."));
                }

                // 6️⃣ Long description check
                if (isComplexImage(fig, alt, actualText)) {
                    if (actualText == null || actualText.isEmpty()) {
                        results.add(new ValidationResultModel(pageNo, "ImageValidator",
                                "Long Description", "Warning",
                                "Complex image missing /ActualText (long description)."));
                    } else {
                        results.add(new ValidationResultModel(pageNo, "ImageValidator",
                                "Long Description", "Pass",
                                "Complex image has long description (/ActualText)."));
                    }
                }
            }

            // 7️⃣ Page summaries
            for (Map.Entry<Integer, Integer> entry : missingAltPerPage.entrySet()) {
                int pageNo = entry.getKey();
                int missing = entry.getValue();
                results.add(new ValidationResultModel(pageNo, "ImageValidator", "Page Summary",
                        missing > 0 ? "Fail" : "Pass",
                        "Page " + pageNo + ": " + missing + " figure(s) missing alt text."));
            }

        } catch (IOException e) {
            results.add(new ValidationResultModel(0, "ImageValidator", "File Load", "Error", e.getMessage()));
            System.err.println("❌ Error reading PDF: " + e.getMessage());
        }

        System.out.println("====================================================");
        System.out.println("✅ Image Validation Completed with " + results.size() + " checks.");
        System.out.println("====================================================");
        return results;
    }

    // ---------------------------------------------------------
    // Helper methods
    // ---------------------------------------------------------

    private static void extractFigureElements(Object root, List<PDStructureElement> figures) {
        if (root == null) return;
        if (root instanceof PDStructureTreeRoot treeRoot) {
            processKids(treeRoot.getK(), figures);
        } else if (root instanceof PDStructureElement elem) {
            processKids(elem.getKids(), figures);
        }
    }

    private static void processKids(Object kids, List<PDStructureElement> figures) {
        if (kids == null) return;
        if (kids instanceof List<?>) {
            for (Object kid : (List<?>) kids) {
                if (kid instanceof PDStructureElement elem) {
                    if ("Figure".equalsIgnoreCase(getType(elem))) figures.add(elem);
                    extractFigureElements(elem, figures);
                }
            }
        } else if (kids instanceof PDStructureElement elem) {
            if ("Figure".equalsIgnoreCase(getType(elem))) figures.add(elem);
            extractFigureElements(elem, figures);
        }
    }

    private static String getAltText(PDStructureElement element) {
        COSDictionary dict = element.getCOSObject();
        COSBase alt = dict.getDictionaryObject(COSName.ALT);
        return alt != null ? alt.toString().replace("()", "").trim() : null;
    }

    private static String getActualText(PDStructureElement element) {
        COSDictionary dict = element.getCOSObject();
        COSBase actual = dict.getDictionaryObject(COSName.ACTUAL_TEXT);
        return actual != null ? actual.toString().replace("()", "").trim() : null;
    }

    private static String getType(PDStructureElement element) {
        COSDictionary dict = element.getCOSObject();
        COSBase s = dict.getDictionaryObject(COSName.S);
        return s != null ? s.toString().replace("/", "").trim() : "";
    }

    private static boolean hasNestedAlt(PDStructureElement element) {
        COSBase kids = element.getCOSObject().getDictionaryObject(COSName.K);
        if (kids instanceof COSArray arr) {
            for (COSBase kid : arr) {
                if (kid instanceof COSDictionary childDict) {
                    if (childDict.containsKey(COSName.ALT)) return true;
                }
            }
        }
        return false;
    }

    private static boolean isAssociatedWithContent(PDStructureElement element) {
        COSBase kids = element.getCOSObject().getDictionaryObject(COSName.K);
        if (kids instanceof COSArray arr) {
            for (COSBase kid : arr) {
                if (kid instanceof COSDictionary || kid instanceof COSInteger) return true;
            }
        } else if (kids instanceof COSDictionary || kids instanceof COSInteger) {
            return true;
        }
        return false;
    }

    private static boolean isHiddenFromAssistiveTech(PDStructureElement element) {
        COSDictionary dict = element.getCOSObject();
        COSBase hidden = dict.getDictionaryObject(COSName.H);
        return hidden instanceof COSBoolean && ((COSBoolean) hidden).getValue();
    }

    private static boolean isComplexImage(PDStructureElement element, String alt, String actualText) {
        if (alt == null) return false;
        String altLower = alt.toLowerCase();
        return altLower.contains("chart") || altLower.contains("graph") ||
               altLower.contains("map") || altLower.contains("diagram");
    }

    // ---------------------------------------------------------
    // Standalone test
    // ---------------------------------------------------------
    public static void main(String[] args) {
        java.util.logging.Logger.getLogger("org.apache.pdfbox").setLevel(java.util.logging.Level.SEVERE);
        String pdfPath = "src/main/resources/ACK203266690310825.pdf";
        List<ValidationResultModel> results = validateImageAccessibility(pdfPath);

        System.out.println("\n📋 Summary:");
        for (ValidationResultModel r : results) {
            System.out.printf("[%s] %s - %s → %s%n",
                    r.getResult(), r.getValidatorName(), r.getCheckDescription(), r.getComments());
        }
        System.out.println("\n✅ Returned " + results.size() + " validation entries for reporting.");
    }
}
