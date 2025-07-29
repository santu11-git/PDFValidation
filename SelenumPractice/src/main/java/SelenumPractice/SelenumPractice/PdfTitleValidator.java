package SelenumPractice.SelenumPractice;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;

import java.io.File;
import java.io.IOException;

public class PdfTitleValidator {

    /**
     * Validate if PDF contains a valid title in metadata.
     *
     * @param pdfFilePath Absolute path of the PDF file.
     */
    public static void validatePdfTitle(String pdfFilePath) {
        File file = new File(pdfFilePath);

        if (!file.exists()) {
            System.out.println("❌ PDF file not found at: " + pdfFilePath);
            return;
        }

        try (PDDocument document = PDDocument.load(file)) {
            PDDocumentInformation info = document.getDocumentInformation();
            String title = info.getTitle();

            System.out.println("✅ File Loaded: " + pdfFilePath);

            if (title == null || title.trim().isEmpty()) {
                System.out.println("❌ Accessibility Violation: PDF is missing a Title in metadata.");
                System.out.println("Recommendation: Add a meaningful document title in PDF properties (e.g., \"Invoice Report - June 2025\").");
            } else {
                System.out.println("✅ PDF Title Found: " + title);
                System.out.println("Accessibility Status: PASS ✅");
            }
        } catch (IOException e) {
            System.out.println("❌ Error while reading the PDF file: " + e.getMessage());
        }
    }
}