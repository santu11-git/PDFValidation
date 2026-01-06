

import java.io.File;
import java.io.IOException;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.interactive.action.*;
import org.apache.pdfbox.pdmodel.interactive.annotation.*;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.*;

/**
 * ✅ Link & Navigation Validator (Consolidated Compatible)
 * ---------------------------------------------------------
 * Validates:
 *  - Link text meaningfulness
 *  - Bookmarks structure and page hierarchy
 *  - Page titles or heading presence
 *  - Internal link anchors (destinations)
 * 
 * Features:
 *  - Cycle detection for bookmarks
 *  - Hierarchical numbering for bookmarks
 *  - Verbose / concise output mode
 *  - Returns List<ValidationResultModel> for unified report
 * 
 * Dependencies: Apache PDFBox
 * Author: Santu Banerjee
 * Version: 3.0
 */
public class LinkNavigationValidator {

    /**
     * Main validator entry.
     */
    public static List<ValidationResultModel> validateLinkNavigation(String filePath, boolean verboseMode) {
        List<ValidationResultModel> results = new ArrayList<>();

        System.out.println("====================================================");
        System.out.println("🔍 Starting Link & Navigation Validation: " + filePath);
        System.out.println("====================================================");

        File file = new File(filePath);
        if (!file.exists()) {
            results.add(new ValidationResultModel(0, "LinkNavigationValidator", "File Presence", "Fail", "File not found."));
            return results;
        }

        try (PDDocument document = PDDocument.load(file)) {

            validateLinkAnnotations(document, results, verboseMode);
            validateBookmarks(document, results, verboseMode);
            validateDocumentTitle(document, results);

            // Summary Print
            printSummary(results);

        } catch (IOException e) {
            results.add(new ValidationResultModel(0, "LinkNavigationValidator", "IOException", "Fail", e.getMessage()));
        }

        System.out.println("\n✅ Link & Navigation validation completed.\n");
        return results;
    }

    // -----------------------------------------------------------------------------------------
    // 1️⃣ Validate Link Annotations & Internal Anchors
    // -----------------------------------------------------------------------------------------
    private static void validateLinkAnnotations(PDDocument document, List<ValidationResultModel> results, boolean verboseMode)
            throws IOException {
        System.out.println("\n🔗 Validating links and internal anchors...");
        int pageIndex = 0;

        for (PDPage page : document.getPages()) {
            pageIndex++;
            List<PDAnnotation> annotations = page.getAnnotations();
            for (PDAnnotation annotation : annotations) {
                if (annotation instanceof PDAnnotationLink) {
                    PDAnnotationLink link = (PDAnnotationLink) annotation;
                    String text = link.getContents();

                    // 🔹 Link text validation
                    if (text == null || text.trim().isEmpty()) {
                        results.add(new ValidationResultModel(pageIndex, "LinkNavigationValidator", "Link Text", "Fail",
                                "Empty or non-descriptive link text."));
                    } else if (verboseMode) {
                        System.out.println("  • Link on Page " + pageIndex + ": " + text);
                        results.add(new ValidationResultModel(pageIndex, "LinkNavigationValidator", "Link Text", "Pass",
                                "Descriptive link found: " + text));
                    }

                    // 🔹 Internal destination check
                    PDAction action = link.getAction();
                    if (action instanceof PDActionGoTo) {
                        PDActionGoTo goTo = (PDActionGoTo) action;
                        try {
                            if (goTo.getDestination() instanceof PDPageDestination) {
                                PDPageDestination dest = (PDPageDestination) goTo.getDestination();
                                int destPage = dest.retrievePageNumber() + 1;
                                if (destPage > 0 && destPage <= document.getNumberOfPages()) {
                                    results.add(new ValidationResultModel(pageIndex, "LinkNavigationValidator", "Internal Anchor", "Pass",
                                            "Valid link destination → Page " + destPage));
                                } else {
                                    results.add(new ValidationResultModel(pageIndex, "LinkNavigationValidator", "Internal Anchor", "Fail",
                                            "Invalid link destination (Page out of range)."));
                                }
                            }
                        } catch (Exception e) {
                            results.add(new ValidationResultModel(pageIndex, "LinkNavigationValidator", "Internal Anchor", "Fail",
                                    "Error parsing destination: " + e.getMessage()));
                        }
                    }
                }
            }
        }
    }

    // -----------------------------------------------------------------------------------------
    // 2️⃣ Bookmark Structure Validation
    // -----------------------------------------------------------------------------------------
    private static void validateBookmarks(PDDocument document, List<ValidationResultModel> results, boolean verboseMode) {
        System.out.println("\n📘 Validating bookmarks hierarchy...");
        PDDocumentOutline outline = document.getDocumentCatalog().getDocumentOutline();

        if (outline == null) {
            results.add(new ValidationResultModel(0, "LinkNavigationValidator", "Bookmarks Structure", "Fail", "No bookmarks found."));
            return;
        }

        Set<PDOutlineItem> visited = new HashSet<>();
        List<String> numberingStack = new ArrayList<>();
        traverseBookmarks(outline.getFirstChild(), 1, numberingStack, results, visited, verboseMode);
    }

    private static void traverseBookmarks(PDOutlineItem item, int level, List<String> numberingStack,
                                          List<ValidationResultModel> results, Set<PDOutlineItem> visited, boolean verboseMode) {
        int counter = 1;
        while (item != null) {
            if (visited.contains(item)) break; // prevent cycles
            visited.add(item);

            while (numberingStack.size() >= level) numberingStack.remove(numberingStack.size() - 1);
            numberingStack.add(String.valueOf(counter));

            String numbering = String.join(".", numberingStack);
            String title = (item.getTitle() != null && !item.getTitle().trim().isEmpty()) ? item.getTitle() : "(Untitled)";

            if (verboseMode)
                System.out.println("  " + numbering + " " + title);

            results.add(new ValidationResultModel(level, "LinkNavigationValidator", "Bookmarks Structure", "Pass",
                    "Bookmark " + numbering + ": " + title));

            // 🔹 Bookmark → Page link validation
            try {
                if (item.getDestination() instanceof PDPageDestination) {
                    PDPageDestination dest = (PDPageDestination) item.getDestination();
                    int pageNum = dest.retrievePageNumber() + 1;
                    if (pageNum > 0) {
                        results.add(new ValidationResultModel(pageNum, "LinkNavigationValidator", "Bookmark → Page", "Pass",
                                "Bookmark linked to valid page " + pageNum));
                    } else {
                        results.add(new ValidationResultModel(level, "LinkNavigationValidator", "Bookmark → Page", "Fail",
                                "Invalid page reference for bookmark."));
                    }
                }
            } catch (Exception e) {
                results.add(new ValidationResultModel(level, "LinkNavigationValidator", "Bookmark → Page", "Fail",
                        "Error reading destination: " + e.getMessage()));
            }

            // Recurse
            if (item.getFirstChild() != null)
                traverseBookmarks(item.getFirstChild(), level + 1, numberingStack, results, visited, verboseMode);

            item = item.getNextSibling();
            counter++;
        }
    }

    // -----------------------------------------------------------------------------------------
    // 3️⃣ Page Title / Heading Validation
    // -----------------------------------------------------------------------------------------
    private static void validateDocumentTitle(PDDocument document, List<ValidationResultModel> results) {
        PDDocumentInformation info = document.getDocumentInformation();
        String title = info.getTitle();

        if (title == null || title.trim().isEmpty()) {
            title = extractFallbackTitle(document);
            results.add(new ValidationResultModel(0, "LinkNavigationValidator", "Page Titles / Headings", "Fail",
                    "Missing title; fallback: " + title));
        } else {
            results.add(new ValidationResultModel(0, "LinkNavigationValidator", "Page Titles / Headings", "Pass",
                    "Document title found: " + title));
        }
    }

    private static String extractFallbackTitle(PDDocument document) {
        try {
            String custom = document.getDocumentInformation().getCustomMetadataValue("FilePath");
            if (custom != null && !custom.isEmpty()) {
                return new File(custom).getName();
            }
        } catch (Exception ignored) {}
        return "Untitled PDF";
    }

    // -----------------------------------------------------------------------------------------
    // 🧾 Summary Printer
    // -----------------------------------------------------------------------------------------
    private static void printSummary(List<ValidationResultModel> results) {
        System.out.println("\n📊 SUMMARY:");
        Map<String, long[]> summary = new LinkedHashMap<>();

        for (ValidationResultModel r : results) {
            summary.putIfAbsent(r.getCheckDescription(), new long[]{0, 0});
            if (r.getResult().equalsIgnoreCase("Pass"))
                summary.get(r.getCheckDescription())[0]++;
            else
                summary.get(r.getCheckDescription())[1]++;
        }

        for (Map.Entry<String, long[]> entry : summary.entrySet()) {
            System.out.printf("• [%s] Pass: %d, Fail: %d%n", entry.getKey(), entry.getValue()[0], entry.getValue()[1]);
        }
    }

    // -----------------------------------------------------------------------------------------
    // 🔹 Test Harness (Standalone)
    // -----------------------------------------------------------------------------------------
    public static void main(String[] args) {
        String pdfPath = "src/main/resources/ACK203266690310825.pdf";
        boolean verbose = false;
        List<ValidationResultModel> results = validateLinkNavigation(pdfPath, verbose);

        System.out.println("\nDetailed Report:");
        for (ValidationResultModel r : results) {
            System.out.println(r);
        }

        System.out.println("\n✅ Returned " + results.size() + " validation entries for reporting.");
    }
}
