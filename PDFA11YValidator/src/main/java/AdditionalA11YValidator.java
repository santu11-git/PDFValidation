

import java.io.File;
import java.io.IOException;
import java.util.*;
import org.apache.pdfbox.cos.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDMetadata;
import org.apache.pdfbox.pdmodel.common.PDPageLabels;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.*;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.*;

/**
 * ✅ Additional Accessibility Validator (Consolidated Compatible)
 * --------------------------------------------------------------
 * Validates:
 *  - Bookmarks / Outline presence & accessibility
 *  - Inline and document-level language consistency
 *  - Logical page label alignment (visual vs logical)
 *
 * Future enhancements planned:
 *  - Bookmark destination validation (broken links)
 *  - Duplicate / empty bookmark title detection
 *
 * Author: Santu Banerjee
 * Version: 3.0
 */
public class AdditionalA11YValidator {

    /**
     * Main validator entry point.
     * @param filePath PDF path
     * @return List<ValidationResultModel>
     */
    public static List<ValidationResultModel> validateAdditionalA11Y(String filePath) {
        List<ValidationResultModel> results = new ArrayList<>();

        System.out.println("====================================================");
        System.out.println("🔍 Starting Additional A11Y Validation: " + filePath);
        System.out.println("====================================================");

        File file = new File(filePath);
        if (!file.exists()) {
            results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "File Presence", "Fail", "File not found."));
            return results;
        }

        try (PDDocument document = PDDocument.load(file)) {

            validateBookmarks(document, results);
            validateLanguageChanges(document, results);
            validateLogicalPageLabels(document, results);

            // Summary Print
            System.out.println("\n📊 SUMMARY:");
            long pass = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Pass")).count();
            long fail = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Fail")).count();
            long info = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Info")).count();
            long warn = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Warning")).count();

            System.out.printf("• Pass: %d | Fail: %d | Info: %d | Warning: %d%n", pass, fail, info, warn);
            System.out.println("✅ Additional A11Y validation completed.\n");

        } catch (IOException e) {
            results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "File Read", "Fail", e.getMessage()));
            System.err.println("❌ Error reading PDF: " + e.getMessage());
        }

        return results;
    }

    // -----------------------------------------------------------------------------------------
    // 1️⃣ Bookmark / Outline Validation
    // -----------------------------------------------------------------------------------------
    private static void validateBookmarks(PDDocument document, List<ValidationResultModel> results) {
        try {
            PDDocumentOutline outline = document.getDocumentCatalog().getDocumentOutline();
            if (outline == null) {
                results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Bookmarks/Outline", "Fail",
                        "No bookmarks or outline found in the document."));
                return;
            }

            List<String> bookmarkTitles = new ArrayList<>();
            PDOutlineItem item = outline.getFirstChild();
            while (item != null) {
                bookmarkTitles.add(item.getTitle());
                item = item.getNextSibling();
            }

            if (bookmarkTitles.isEmpty()) {
                results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Bookmarks/Outline", "Fail",
                        "Outline exists but no labeled bookmarks found."));
            } else {
                results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Bookmarks/Outline", "Pass",
                        "Found " + bookmarkTitles.size() + " accessible bookmarks."));

                // ⚙️ (Phase 2) Bookmark destination validation placeholder
                long emptyTitles = bookmarkTitles.stream().filter(t -> t == null || t.trim().isEmpty()).count();
                if (emptyTitles > 0) {
                    results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Bookmarks/Outline", "Warning",
                            "Detected " + emptyTitles + " empty or untitled bookmarks."));
                }

                long duplicates = bookmarkTitles.size() - bookmarkTitles.stream().distinct().count();
                if (duplicates > 0) {
                    results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Bookmarks/Outline", "Warning",
                            "Detected " + duplicates + " duplicate bookmark titles."));
                }
            }

        } catch (Exception e) {
            results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Bookmarks/Outline", "Fail",
                    "Error reading bookmarks: " + e.getMessage()));
        }
    }

    // -----------------------------------------------------------------------------------------
    // 2️⃣ Language Changes Inline / Document-level
    // -----------------------------------------------------------------------------------------
    private static void validateLanguageChanges(PDDocument document, List<ValidationResultModel> results) {
        try {
            String docLang = document.getDocumentCatalog().getLanguage();
            if (docLang == null || docLang.isEmpty()) {
                results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Language Changes Inline", "Fail",
                        "No document-level language specified."));
            } else {
                results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Language Changes Inline", "Pass",
                        "Primary document language: " + docLang));
            }

            PDMetadata metadata = document.getDocumentCatalog().getMetadata();
            if (metadata != null) {
                String xml = new String(metadata.toByteArray());
                Set<String> langs = extractLanguagesFromMetadata(xml);

                if (langs.size() > 1) {
                    results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Language Changes Inline", "Info",
                            "Detected multiple language codes inline: " + langs));
                } else {
                    results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Language Changes Inline", "Info",
                            "No inline language changes detected."));
                }
            } else {
                results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Language Changes Inline", "Warning",
                        "No metadata section found to verify inline languages."));
            }

        } catch (Exception e) {
            results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Language Changes Inline", "Fail",
                    "Error detecting language changes: " + e.getMessage()));
        }
    }

    // Utility — extract xml:lang codes
    private static Set<String> extractLanguagesFromMetadata(String xml) {
        Set<String> langs = new HashSet<>();
        try {
            int index = 0;
            while ((index = xml.indexOf("xml:lang=\"", index)) != -1) {
                index += 10;
                int end = xml.indexOf("\"", index);
                if (end > index) langs.add(xml.substring(index, end));
                index = end + 1;
            }
        } catch (Exception ignored) {}
        return langs;
    }

    // -----------------------------------------------------------------------------------------
    // 3️⃣ Logical Page Label Validation
    // -----------------------------------------------------------------------------------------
    private static void validateLogicalPageLabels(PDDocument document, List<ValidationResultModel> results) {
        try {
            PDPageLabels labels = document.getDocumentCatalog().getPageLabels();
            if (labels == null) {
                results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Logical Page Labels", "Fail",
                        "No logical page labels found (visual numbering mismatch possible)."));
                return;
            }

            String[] labelArray = labels.getLabelsByPageIndices();
            if (labelArray == null || labelArray.length == 0) {
                results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Logical Page Labels", "Fail",
                        "Page labels exist but are empty."));
                return;
            }

            int mismatchCount = 0;
            for (int i = 0; i < labelArray.length; i++) {
                String logical = labelArray[i];
                String visual = String.valueOf(i + 1);
                if (!logical.equals(visual)) {
                    mismatchCount++;
                    results.add(new ValidationResultModel(i + 1, "AdditionalA11YValidator", "Logical Page Labels", "Info",
                            String.format("Page %d label mismatch: logical='%s', visual='%s'", i + 1, logical, visual)));
                }
            }

            if (mismatchCount == 0) {
                results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Logical Page Labels", "Pass",
                        "All logical page labels match visual numbering."));
            }

        } catch (Exception e) {
            results.add(new ValidationResultModel(0, "AdditionalA11YValidator", "Logical Page Labels", "Fail",
                    "Error validating page labels: " + e.getMessage()));
        }
    }

    // -----------------------------------------------------------------------------------------
    // 🔹 Standalone Runner
    // -----------------------------------------------------------------------------------------
    public static void main(String[] args) {
        String pdfPath = "src/main/resources/ACK203266690310825.pdf";
        List<ValidationResultModel> results = validateAdditionalA11Y(pdfPath);

        System.out.println("\nDetailed Report:");
        for (ValidationResultModel r : results) {
            System.out.println(r);
        }

        System.out.println("\n✅ Returned " + results.size() + " validation entries for reporting.");
    }
}
