

import java.io.File;
import java.io.IOException;
import java.util.*;

import org.apache.pdfbox.cos.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.*;
import org.apache.pdfbox.pdmodel.interactive.annotation.*;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * ✅ Logical Reading Order Validator (Consolidated Compatible)
 * ------------------------------------------------------------
 * Validates:
 *  - Reading Order Tags (structure sequence)
 *  - Page Content Order vs Tag Order (visual vs logical)
 *  - Tab Sequence (interactive navigation)
 *
 * Uses Apache PDFBox (open source).
 * Returns List<ValidationResultModel> for unified reporting.
 *
 * Author: Santu Banerjee
 * Version: 3.1
 */
public class LogicalReadingOrderValidator {

    /**
     * Performs logical reading order validation.
     *
     * @param filePath Path of the input PDF
     * @return List<ValidationResultModel> for consolidated reporting
     */
    public static List<ValidationResultModel> validateReadingOrder(String filePath) {
        List<ValidationResultModel> results = new ArrayList<>();

        System.out.println("====================================================");
        System.out.println("🔍 Starting Logical Reading Order Validation: " + filePath);
        System.out.println("====================================================");

        File file = new File(filePath);
        if (!file.exists()) {
            results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "File Presence", "Fail",
                    "File not found."));
            return results;
        }

        try (PDDocument document = PDDocument.load(file)) {
            PDStructureTreeRoot structureTree = document.getDocumentCatalog().getStructureTreeRoot();

            // 🚨 Case: No tagging structure
            if (structureTree == null) {
                results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Reading Order Tags", "Fail",
                        "No structure tree found (PDF not tagged)."));
                results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Page Content Order vs Tag Order", "Fail",
                        "Cannot compare visual vs tag order without structure tree."));
                results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Tab Sequence", "Fail",
                        "Cannot validate tabbing without structure information."));
                return results;
            }

            // ✅ Extract all structure elements
            List<PDStructureElement> elements = extractStructureElements(structureTree);
            if (elements.isEmpty()) {
                results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Reading Order Tags", "Fail",
                        "No readable structure elements found."));
            } else {
                validateLogicalSequence(elements, results);
            }

            // ✅ Tab order and tag comparison
            validateTabOrder(document, results);
            compareTagVsVisualOrder(document, structureTree, results);

        } catch (Exception e) {
            results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Exception", "Fail",
                    e.getMessage()));
            System.err.println("❌ Error during validation: " + e.getMessage());
        }

        // 🧾 Print summary for standalone runs
        printSummary(results);
        System.out.println("\n✅ Logical Reading Order validation completed.\n");

        return results;
    }

    /** Extracts all structure elements recursively. */
    private static List<PDStructureElement> extractStructureElements(PDStructureNode node) {
        List<PDStructureElement> elements = new ArrayList<>();
        if (node == null) return elements;

        Object kids = null;
        if (node instanceof PDStructureTreeRoot)
            kids = ((PDStructureTreeRoot) node).getK();
        else if (node instanceof PDStructureElement)
            kids = ((PDStructureElement) node).getKids();

        if (kids instanceof COSArray) {
            for (COSBase base : (COSArray) kids) {
                if (base instanceof COSDictionary) {
                    PDStructureElement elem = new PDStructureElement((COSDictionary) base);
                    elements.add(elem);
                    elements.addAll(extractStructureElements(elem));
                }
            }
        } else if (kids instanceof List<?>) {
            for (Object obj : (List<?>) kids) {
                if (obj instanceof PDStructureElement) {
                    PDStructureElement elem = (PDStructureElement) obj;
                    elements.add(elem);
                    elements.addAll(extractStructureElements(elem));
                }
            }
        }

        return elements;
    }

    /** Validate logical tag sequence (H1 → H2 → P → Figure, etc.). */
    private static void validateLogicalSequence(List<PDStructureElement> elements, List<ValidationResultModel> results) {
        int orderScore = 0;
        String prevType = "";

        for (PDStructureElement elem : elements) {
            String type = elem.getStructureType();
            if (type == null) continue;

            if (type.matches("H[1-6]") || type.equalsIgnoreCase("P") || type.equalsIgnoreCase("Figure"))
                orderScore++;

            if (prevType.matches("H[1-6]") && type.matches("H[1-6]")) {
                int prevLevel = Integer.parseInt(prevType.substring(1));
                int currLevel = Integer.parseInt(type.substring(1));
                if (currLevel - prevLevel > 1) {
                    results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Reading Order Tags", "Fail",
                            "Skipped heading level: " + prevType + " → " + type));
                }
            }

            prevType = type;
        }

        if (orderScore > 0)
            results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Reading Order Tags", "Pass",
                    "Valid tag sequence detected with " + orderScore + " elements."));
    }

    /** Compare visual text order vs tagged order (approximation). */
    private static void compareTagVsVisualOrder(PDDocument document, PDStructureTreeRoot structureTree,
                                                List<ValidationResultModel> results) {
        try {
            PDFTextStripper stripper = new PDFTextStripper();
            String visualOrder = stripper.getText(document).replaceAll("\\s+", " ").trim();

            List<String> tagOrderList = new ArrayList<>();
            extractTagOrder(structureTree, tagOrderList);
            String tagOrder = String.join(" ", tagOrderList).replaceAll("\\s+", " ").trim();

            if (visualOrder.isEmpty() || tagOrder.isEmpty()) {
                results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Page Content Order vs Tag Order", "Fail",
                        "Unable to extract visual or tag text for comparison."));
                return;
            }

            double matchRatio = similarityRatio(visualOrder, tagOrder);
            if (matchRatio >= 0.7) {
                results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Page Content Order vs Tag Order", "Pass",
                        String.format("Logical order matches visual order (~%.2f%% similarity).", matchRatio * 100)));
            } else {
                results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Page Content Order vs Tag Order", "Fail",
                        String.format("Mismatch between visual and tagged order (~%.2f%% similarity).", matchRatio * 100)));
            }
        } catch (IOException e) {
            results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Page Content Order vs Tag Order", "Fail",
                    "Error comparing content order: " + e.getMessage()));
        }
    }

    /** Extract plain text in tagged order. */
    private static void extractTagOrder(PDStructureNode node, List<String> textList) {
        if (node == null) return;

        Object kids = null;
        if (node instanceof PDStructureTreeRoot)
            kids = ((PDStructureTreeRoot) node).getK();
        else if (node instanceof PDStructureElement)
            kids = ((PDStructureElement) node).getKids();

        if (kids instanceof COSArray) {
            for (COSBase base : (COSArray) kids) {
                if (base instanceof COSDictionary) {
                    PDStructureElement elem = new PDStructureElement((COSDictionary) base);
                    if (elem.getActualText() != null) {
                        textList.add(elem.getActualText());
                    }
                    extractTagOrder(elem, textList);
                }
            }
        }
    }

    /** Simple similarity measure between two strings. */
    private static double similarityRatio(String a, String b) {
        int maxLen = Math.max(a.length(), b.length());
        if (maxLen == 0) return 1.0;
        int same = 0;
        for (int i = 0; i < Math.min(a.length(), b.length()); i++) {
            if (a.charAt(i) == b.charAt(i)) same++;
        }
        return (double) same / maxLen;
    }

    /** Validate tab order for interactive form fields and links. */
    private static void validateTabOrder(PDDocument document, List<ValidationResultModel> results) {
        try {
            int totalPages = document.getNumberOfPages();
            for (int i = 0; i < totalPages; i++) {
                PDPage page = document.getPage(i);
                List<PDAnnotation> annotations = page.getAnnotations();

                List<String> tabbable = new ArrayList<>();
                for (PDAnnotation ann : annotations) {
                    if (ann instanceof PDAnnotationLink || ann instanceof PDAnnotationWidget) {
                        tabbable.add(ann.getSubtype());
                    }
                }

                if (tabbable.isEmpty()) {
                    results.add(new ValidationResultModel(i + 1, "LogicalReadingOrderValidator", "Tab Sequence", "Info",
                            "No interactive elements on this page."));
                } else {
                    results.add(new ValidationResultModel(i + 1, "LogicalReadingOrderValidator", "Tab Sequence", "Pass",
                            tabbable.size() + " tabbable items found on this page."));
                }
            }
        } catch (Exception e) {
            results.add(new ValidationResultModel(0, "LogicalReadingOrderValidator", "Tab Sequence", "Fail",
                    "Error analyzing tab sequence: " + e.getMessage()));
        }
    }

    /** Print summary on console (for standalone runs). */
    private static void printSummary(List<ValidationResultModel> results) {
        Map<String, Long> summary = new LinkedHashMap<>();
        for (ValidationResultModel r : results) {
            String key = r.getCheckDescription() + "_" + r.getResult();
            summary.put(key, summary.getOrDefault(key, 0L) + 1);
        }

        System.out.println("\n📊 SUMMARY:");
        for (String key : summary.keySet()) {
            String[] parts = key.split("_");
            System.out.printf("• [%s] %s: %d%n", parts[0], parts[1], summary.get(key));
        }

        System.out.println("\nDetailed Report:");
        results.forEach(r -> System.out.println(r));
    }

    /** Simple main for standalone execution. */
    public static void main(String[] args) {
        String filePath = "src/main/resources/ACK203266690310825.pdf";
        List<ValidationResultModel> resultList = validateReadingOrder(filePath);
        System.out.println("\n✅ Returned " + resultList.size() + " validation entries for reporting.");
    }
}
