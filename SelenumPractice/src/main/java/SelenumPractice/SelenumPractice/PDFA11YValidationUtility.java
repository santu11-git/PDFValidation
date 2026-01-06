package SelenumPractice.SelenumPractice;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.languagetool.JLanguageTool;
import org.languagetool.language.AmericanEnglish;
import org.languagetool.rules.RuleMatch;

// PDF A11Y Validation:

import java.io.File;
import java.util.List;

public class PDFA11YValidationUtility {

    public static void validatePdfA11Y(String pdfFilePath) {
        try (PDDocument document = PDDocument.load(new File(pdfFilePath))) {

            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);

			/*
			 * System.out.println("------ PDF Content Preview ------");
			 * System.out.println(text.substring(0, Math.min(text.length(), 500)));
			 * System.out.println("---------------------------------");
			 */

            // Validate grammar
            JLanguageTool langTool = new JLanguageTool(new AmericanEnglish());
            List<RuleMatch> matches = langTool.check(text);

            System.out.println("\n------ Grammar / A11Y Issues Found ------");
            if (matches.isEmpty()) {
                System.out.println("No spelling or grammar issues found.");
            } else {
                for (RuleMatch match : matches) {
                    System.out.println("Line " + match.getLine() + ": " + match.getMessage());
                    System.out.println("Suggested Correction(s): " + match.getSuggestedReplacements());
                    System.out.println("---");
                }
            }

            System.out.println("Total Grammar Issues Found: " + matches.size());

        } catch (Exception e) {
            System.out.println("Error reading or validating PDF: " + e.getMessage());
        }
    }
}