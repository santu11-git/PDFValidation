package SelenumPractice.SelenumPractice;

import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Map;

public class PdfImageValidator {
	
	public static void validatePdfImages(String pdfFilePath) {
        File file = new File(pdfFilePath);

        if (!file.exists()) {
            System.out.println("❌ PDF file not found at: " + pdfFilePath);
            return;
        }

        try (PDDocument document = PDDocument.load(file)) {
            int pageNumber = 1;
            boolean foundAnyImage = false;

            for (PDPage page : document.getPages()) {
                PDResources resources = page.getResources();

                for (COSName name : resources.getXObjectNames()) {
                    if (resources.isImageXObject(name)) {
                        foundAnyImage = true;
                        PDImageXObject image = (PDImageXObject) resources.getXObject(name);

                        BufferedImage bufferedImage = image.getImage();
                        if (bufferedImage == null) {
                            System.out.println("❌ Page " + pageNumber + ": Found broken/corrupted image.");
                        } else {
                            System.out.println("✅ Page " + pageNumber + ": Found valid image.");
                        }

                        String altText = image.getCOSObject().getString("Alt");
                        if (altText == null || altText.trim().isEmpty()) {
                            System.out.println("⚠️ Page " + pageNumber + ": Image is missing Alt-Text (Accessibility Violation).");
                        } else {
                            System.out.println("✅ Page " + pageNumber + ": Image Alt-Text: \"" + altText + "\"");
                        }
                    }
                }
                pageNumber++;
            }

            if (!foundAnyImage) {
                System.out.println("ℹ️ No images found in the PDF.");
            }
        } catch (Exception e) {
            System.out.println("❌ Error reading PDF: " + e.getMessage());
        }
    }
}


