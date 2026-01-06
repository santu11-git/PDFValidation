import java.io.File;
import java.io.IOException;
import java.util.*;
import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDMetadata;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * ✅ PDF Metadata Validator Utility (v4.1)
 * ------------------------------------------------------------
 * Validates core accessibility-related metadata:
 *  - Title Presence
 *  - Author Presence
 *  - Language Definition
 *  - PDF Version
 *  - Tagged PDF Flag
 *  - PDF/UA Conformance
 *  - Image-only PDF
 *  - Accessibility Permission Flag
 *  - Tag Annotation (/MarkInfo)
 *
 * Compatible with ConsolidatedReportGenerator (v3.x)
 * Author: Santu Banerjee
 * Version: 4.1 (Consolidated Compatible)
 */
public class MetadataValidator {

    public static List<ValidationResultModel> validatePDFMetadata(String filePath) {
        List<ValidationResultModel> results = new ArrayList<>();

        System.out.println("====================================================");
        System.out.println("📋 Starting Metadata Validation: " + filePath);
        System.out.println("====================================================");

        File file = new File(filePath);
        if (!file.exists()) {
            System.err.println("❌ File not found: " + filePath);
            results.add(new ValidationResultModel(0, "MetadataValidator", "File Presence", "Fail", "File not found"));
            return results;
        }

        try (PDDocument document = PDDocument.load(file)) {

            PDDocumentInformation info = document.getDocumentInformation();
            PDDocumentCatalog catalog = document.getDocumentCatalog();
            PDMetadata metadata = catalog.getMetadata();
            AccessPermission permission = document.getCurrentAccessPermission();

            int totalPages = document.getNumberOfPages();
            System.out.println("📄 Total Pages: " + totalPages);

            // --- BASIC METADATA ---
            System.out.println("\n📘 --- BASIC METADATA ---");
            String title = info.getTitle();
            String author = info.getAuthor();

            if (title != null && !title.isEmpty()) {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Title Presence", "Pass", title));
            } else {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Title Presence", "Fail", "No title found"));
            }

            if (author != null && !author.isEmpty()) {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Author Presence", "Pass", author));
            } else {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Author Presence", "Fail", "No author found"));
            }

            // --- PDF VERSION ---
            float version = document.getVersion();
            results.add(new ValidationResultModel(1, "MetadataValidator", "PDF Version", "Info", "Version: " + version));

            // --- TAGGED PDF CHECK ---
            if (catalog.getStructureTreeRoot() != null) {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Tagged PDF", "Pass", "Document is tagged"));
            } else {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Tagged PDF", "Fail", "No structure tags found"));
            }

            // --- LANGUAGE DETECTION ---
            if (metadata != null) {
                String xml = new String(metadata.toByteArray());
                String lang = extractLanguageFromMetadata(xml);
                if (lang != null) {
                    results.add(new ValidationResultModel(1, "MetadataValidator", "Language Definition", "Pass", lang));
                } else {
                    results.add(new ValidationResultModel(1, "MetadataValidator", "Language Definition", "Fail", "Not defined in XMP metadata"));
                }
            } else {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Language Definition", "Warning", "No XMP metadata found"));
            }

            // --- PDF/UA CONFORMANCE ---
            if (metadata != null) {
                String xml = new String(metadata.toByteArray());
                if (xml.contains("pdfuaid:part")) {
                    results.add(new ValidationResultModel(1, "MetadataValidator", "PDF/UA Conformance", "Pass", "Conformance tag found"));
                } else {
                    results.add(new ValidationResultModel(1, "MetadataValidator", "PDF/UA Conformance", "Fail", "Conformance tag missing"));
                }
            } else {
                results.add(new ValidationResultModel(1, "MetadataValidator", "PDF/UA Conformance", "Warning", "No metadata found"));
            }

            // --- NEW CHECK 1️⃣: IMAGE-ONLY PDF ---
            try {
                PDFTextStripper stripper = new PDFTextStripper();
                String text = stripper.getText(document).trim();
                if (text.isEmpty()) {
                    results.add(new ValidationResultModel(1, "MetadataValidator", "Image-only PDF", "Warning",
                            "No selectable text detected — possibly scanned or image-based PDF."));
                } else {
                    results.add(new ValidationResultModel(1, "MetadataValidator", "Image-only PDF", "Pass",
                            "Selectable text detected (" + text.length() + " characters)."));
                }
            } catch (Exception e) {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Image-only PDF", "Error",
                        "Error extracting text: " + e.getMessage()));
            }

            // --- NEW CHECK 2️⃣: ACCESSIBILITY PERMISSION FLAG ---
            if (permission.canExtractForAccessibility()) {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Accessibility Permission Flag", "Pass",
                        "Text extraction for accessibility is allowed."));
            } else {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Accessibility Permission Flag", "Fail",
                        "Accessibility extraction not permitted (PDF restricted)."));
            }

            // --- NEW CHECK 3️⃣: TAG ANNOTATION / MARKINFO ---
            COSDictionary catalogDict = catalog.getCOSObject();
            COSDictionary markInfo = (COSDictionary) catalogDict.getDictionaryObject(COSName.MARK_INFO);

            if (markInfo != null && markInfo.getBoolean(COSName.getPDFName("Marked"), false)) {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Tag Annotation", "Pass",
                        "/MarkInfo dictionary present and /Marked = true."));
            } else {
                results.add(new ValidationResultModel(1, "MetadataValidator", "Tag Annotation", "Fail",
                        "Missing or unmarked /MarkInfo entry — annotations may not be tagged."));
            }

            System.out.println("\n✅ Metadata validation completed successfully.\n");

        } catch (IOException e) {
            System.err.println("❌ Error reading PDF: " + e.getMessage());
            results.add(new ValidationResultModel(0, "MetadataValidator", "File Read", "Fail", e.getMessage()));
        }

        // --- CONSOLE SUMMARY TABLE ---
        System.out.println("🧾 Metadata Validation Summary:");
        System.out.println("----------------------------------------------------");
        for (ValidationResultModel r : results) {
            System.out.printf("[%s] %-30s → %s%n",
                    r.getResult(), r.getCheckDescription(), r.getComments());
        }
        System.out.println("----------------------------------------------------");
        System.out.println("✅ Returned " + results.size() + " validation entries for reporting.\n");

        return results;
    }

    /**
     * Extracts xml:lang attribute from XMP metadata string.
     */
    private static String extractLanguageFromMetadata(String xml) {
        try {
            int start = xml.indexOf("xml:lang=\"");
            if (start == -1) return null;
            start += 10;
            int end = xml.indexOf("\"", start);
            if (end > start) return xml.substring(start, end);
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    // 🔹 Standalone main() for testing
    public static void main(String[] args) {
        java.util.logging.Logger.getLogger("org.apache.pdfbox").setLevel(java.util.logging.Level.SEVERE);

        String pdfPath = "src/main/resources/ACK203266690310825.pdf";
        List<ValidationResultModel> resultList = validatePDFMetadata(pdfPath);

        System.out.println("\n✅ Metadata validation completed with " + resultList.size() + " entries.");
    }
}
