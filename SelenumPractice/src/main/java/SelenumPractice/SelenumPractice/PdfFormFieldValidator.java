package SelenumPractice.SelenumPractice;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.form.PDAcroForm;
import org.apache.pdfbox.pdmodel.interactive.form.PDField;

import java.io.File;
import java.util.List;

public class PdfFormFieldValidator {

	public static void validateFormFields(String pdfFilePath) {
        try (PDDocument document = PDDocument.load(new File(pdfFilePath))) {
            PDAcroForm acroForm = document.getDocumentCatalog().getAcroForm();

            if (acroForm == null || acroForm.getFields().isEmpty()) {
                System.out.println("✅ No form fields found in this PDF.");
                return;
            }

            System.out.println("\n=== PDF Form Fields Report ===");

            List<PDField> fields = acroForm.getFields();
            for (PDField field : fields) {
                String fieldName = field.getFullyQualifiedName();
                String fieldType = field.getClass().getSimpleName();
                String alternateName = field.getAlternateFieldName();

                System.out.printf("Field: %-20s | Type: %-15s | Tooltip: %s%n",
                        fieldName,
                        fieldType,
                        (alternateName == null || alternateName.isEmpty()) ? "❌ Missing (A11Y Issue)" : alternateName);
            }
        } catch (Exception e) {
            System.out.println("❌ Error during form field validation: " + e.getMessage());
        }
    }

}
