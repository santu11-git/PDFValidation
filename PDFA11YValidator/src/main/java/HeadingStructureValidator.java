

import java.io.File;
import java.io.IOException;
import java.util.*;
import org.apache.pdfbox.cos.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureElement;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureTreeRoot;
import org.apache.pdfbox.text.*;

/**
 * ✅ Heading Structure Validator Utility (Consolidated Compatible)
 * ---------------------------------------------------------------
 * Validates heading and paragraph structures for PDF accessibility.
 *  - Checks tagged heading elements (H1–H6)
 *  - Checks paragraph (<P>) tags
 *  - Switches to heuristic mode when structure tags are missing
 *  - Detects likely headings using font size differences
 *  - Reports results page-wise using List<ValidationResultModel>
 *
 * Author: Santu Banerjee
 * Version: 3.0
 */
public class HeadingStructureValidator {

    // Internal heading element model (used only within this class)
    private static class HeadingElement {
        String tag;
        String text;
        int pageNumber;
        float fontSize;

        HeadingElement(String tag, String text, int pageNumber, float fontSize) {
            this.tag = tag;
            this.text = text;
            this.pageNumber = pageNumber;
            this.fontSize = fontSize;
        }
    }

    /**
     * Main validation method.
     *
     * @param filePath Path of the input PDF file
     * @return List<ValidationResultModel> for consolidated reporting
     */
    public static List<ValidationResultModel> validateHeadingStructure(String filePath) {
        List<ValidationResultModel> results = new ArrayList<>();
        File file = new File(filePath);

        System.out.println("====================================================");
        System.out.println("🔍 Starting Heading Structure Validation: " + filePath);
        System.out.println("====================================================");

        if (!file.exists()) {
            results.add(new ValidationResultModel(0, "HeadingStructureValidator", "File Check", "Fail", "File not found."));
            return results;
        }

        try (PDDocument document = PDDocument.load(file)) {
            PDStructureTreeRoot structureTree = document.getDocumentCatalog().getStructureTreeRoot();

            // ✅ Case 1: No structure tags (heuristic mode)
            if (structureTree == null) {
                System.out.println("\n⚠️ No structure tree or heading tags found. Switching to heuristic mode...");
                List<HeadingElement> heuristicHeadings = detectHeuristicHeadings(document);

                if (heuristicHeadings.isEmpty()) {
                    System.out.println("\n❌ No font-based heading candidates detected.\n");
                    results.add(new ValidationResultModel(0, "HeadingStructureValidator", "Heading Presence", "Fail",
                            "No headings detected in this PDF."));
                } else {
                    System.out.println("\n📄 Detected Heuristic Headings (font-based):");
                    Map<Integer, List<HeadingElement>> pageHeadings = new TreeMap<>();
                    for (HeadingElement h : heuristicHeadings) {
                        pageHeadings.computeIfAbsent(h.pageNumber, k -> new ArrayList<>()).add(h);
                    }

                    for (Map.Entry<Integer, List<HeadingElement>> entry : pageHeadings.entrySet()) {
                        System.out.println("\n📄 Page " + entry.getKey() + " - Headings:");
                        for (HeadingElement h : entry.getValue()) {
                            System.out.printf("   • Possible Heading: \"%s\" (Font Size: %.1fpt)\n", h.text, h.fontSize);
                            results.add(new ValidationResultModel(entry.getKey(), "HeadingStructureValidator", "Heuristic Heading", "Pass",
                                    "Possible heading detected: \"" + h.text + "\" (Font size: " + h.fontSize + "pt)"));
                        }
                    }

                    results.add(new ValidationResultModel(0, "HeadingStructureValidator", "Heading Presence", "Pass",
                            "Heuristic headings detected successfully."));
                }

                results.add(new ValidationResultModel(0, "HeadingStructureValidator", "Paragraph Tagging", "Fail",
                        "No paragraph (<P>) tags found."));
            }

            // ✅ Case 2: Tagged (semantic) mode
            else {
                List<PDStructureElement> elements = new ArrayList<>();
                extractStructureElements(structureTree, elements);

                boolean hasHeadings = elements.stream()
                        .anyMatch(el -> el.getStructureType() != null && el.getStructureType().matches("H[1-6]"));
                boolean hasParagraphs = elements.stream()
                        .anyMatch(el -> "P".equalsIgnoreCase(el.getStructureType()));

                if (hasHeadings) {
                    results.add(new ValidationResultModel(0, "HeadingStructureValidator", "Heading Presence", "Pass",
                            "Headings detected (H1–H6)."));
                } else {
                    results.add(new ValidationResultModel(0, "HeadingStructureValidator", "Heading Presence", "Fail",
                            "No heading tags (H1–H6) found."));
                }

                if (hasParagraphs) {
                    results.add(new ValidationResultModel(0, "HeadingStructureValidator", "Paragraph Tagging", "Pass",
                            "Paragraph tags (<P>) found."));
                } else {
                    results.add(new ValidationResultModel(0, "HeadingStructureValidator", "Paragraph Tagging", "Fail",
                            "No paragraph (<P>) tags found."));
                }
            }

            // Print summary report
            System.out.println("\n📊 SUMMARY:");
            for (ValidationResultModel r : results) {
                System.out.println(r);
            }

            System.out.println("\n✅ Heading structure validation completed.\n");

        } catch (IOException e) {
            results.add(new ValidationResultModel(0, "HeadingStructureValidator", "Exception", "Fail", e.getMessage()));
            System.err.println("❌ Error reading PDF: " + e.getMessage());
        }

        return results;
    }

    /**
     * Recursively extracts structure elements (safe public API)
     */
    private static void extractStructureElements(Object node, List<PDStructureElement> elements) {
        if (node instanceof PDStructureTreeRoot) {
            Object kids = ((PDStructureTreeRoot) node).getK();
            if (kids instanceof COSArray) {
                for (COSBase base : (COSArray) kids) {
                    if (base instanceof COSDictionary) {
                        PDStructureElement child = new PDStructureElement((COSDictionary) base);
                        extractStructureElements(child, elements);
                    }
                }
            } else if (kids instanceof COSDictionary) {
                PDStructureElement child = new PDStructureElement((COSDictionary) kids);
                extractStructureElements(child, elements);
            }
        } else if (node instanceof PDStructureElement) {
            PDStructureElement element = (PDStructureElement) node;
            elements.add(element);
            Object kids = element.getKids();
            if (kids instanceof List<?>) {
                for (Object child : (List<?>) kids) {
                    extractStructureElements(child, elements);
                }
            } else if (kids instanceof COSArray) {
                for (COSBase base : (COSArray) kids) {
                    if (base instanceof COSDictionary) {
                        PDStructureElement child = new PDStructureElement((COSDictionary) base);
                        extractStructureElements(child, elements);
                    }
                }
            }
        }
    }

    /**
     * Adaptive font-based heuristic heading detection.
     */
    private static List<HeadingElement> detectHeuristicHeadings(PDDocument document) throws IOException {
        List<HeadingElement> detected = new ArrayList<>();
        Map<Float, Integer> fontSizeFrequency = new HashMap<>();

        // Pass 1: collect font sizes
        PDFTextStripper sizeCollector = new PDFTextStripper() {
            @Override
            protected void writeString(String text, List<TextPosition> positions) throws IOException {
                for (TextPosition pos : positions) {
                    float size = Math.round(pos.getFontSizeInPt() * 10) / 10f;
                    fontSizeFrequency.put(size, fontSizeFrequency.getOrDefault(size, 0) + 1);
                }
            }
        };
        sizeCollector.getText(document);

        float bodyFontSize = fontSizeFrequency.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(12f);

        float headingThreshold = bodyFontSize + 1.5f;

        // Pass 2: identify larger text as headings
        PDFTextStripper stripper = new PDFTextStripper() {
            int pageNum = 0;

            @Override
            protected void startPage(PDPage page) throws IOException {
                super.startPage(page);
                pageNum++;
            }

            @Override
            protected void writeString(String text, List<TextPosition> textPositions) throws IOException {
                if (text.trim().isEmpty()) return;
                float avgFontSize = 0;
                for (TextPosition pos : textPositions) {
                    avgFontSize += pos.getFontSizeInPt();
                }
                avgFontSize /= textPositions.size();

                if (avgFontSize > headingThreshold) {
                    detected.add(new HeadingElement("H?", text.trim(), pageNum, avgFontSize));
                }
            }
        };
        stripper.getText(document);

        System.out.printf("📏 Detected body font size: %.1fpt → Using threshold: %.1fpt%n", bodyFontSize, headingThreshold);
        return detected;
    }

    /**
     * Simple main() for standalone testing
     */
    public static void main(String[] args) {
        String pdfPath = "src/main/resources/ACK203266690310825.pdf";
        List<ValidationResultModel> results = validateHeadingStructure(pdfPath);

        System.out.println("\n✅ Returned " + results.size() + " validation entries for reporting.");
    }
}
