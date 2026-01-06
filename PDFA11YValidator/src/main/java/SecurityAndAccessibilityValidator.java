

import java.io.File;
import java.io.IOException;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.ProtectionPolicy;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;

/**
 * ✅ Security & Accessibility Validator (Consolidated Compatible)
 * ------------------------------------------------------------------
 * Validates:
 *  - Password / encryption presence
 *  - Digital signature fields
 *  - Copy/Paste (text extraction) permission
 *
 * Uses Apache PDFBox (open source)
 * Returns List<ValidationResultModel> for consolidated reporting
 *
 * Author: Santu Banerjee
 * Version: 3.0
 */
public class SecurityAndAccessibilityValidator {

    /**
     * Main method to validate security and accessibility attributes.
     *
     * @param filePath PDF path
     * @return List<ValidationResultModel>
     */
    public static List<ValidationResultModel> validateSecurityAndAccessibility(String filePath) {
        List<ValidationResultModel> results = new ArrayList<>();

        System.out.println("====================================================");
        System.out.println("🔍 Starting Security & Accessibility Validation: " + filePath);
        System.out.println("====================================================");

        File file = new File(filePath);
        if (!file.exists()) {
            results.add(new ValidationResultModel(0, "SecurityAndAccessibilityValidator", "File Presence", "Fail", "File not found."));
            return results;
        }

        try (PDDocument document = PDDocument.load(file)) {

            // 1️⃣ Password / Encryption Check
            if (document.isEncrypted()) {
                results.add(new ValidationResultModel(0, "SecurityAndAccessibilityValidator",
                        "Password Protection", "Fail", "PDF is encrypted or password-protected — may not be accessible."));
                System.out.println("❌ PDF is encrypted or password-protected.");
            } else {
                results.add(new ValidationResultModel(0, "SecurityAndAccessibilityValidator",
                        "Password Protection", "Pass", "PDF is not encrypted or password protected."));
                System.out.println("✅ PDF is not password protected.");
            }

            // 2️⃣ Copy/Paste / Text Extraction Permission
            AccessPermission permission = document.getCurrentAccessPermission();
            if (permission != null) {
                if (permission.canExtractContent()) {
                    results.add(new ValidationResultModel(0, "SecurityAndAccessibilityValidator",
                            "Copy/Paste Restriction", "Pass", "Text extraction allowed (accessible to screen readers)."));
                    System.out.println("✅ Text extraction allowed.");
                } else {
                    results.add(new ValidationResultModel(0, "SecurityAndAccessibilityValidator",
                            "Copy/Paste Restriction", "Fail", "Text extraction disabled — accessibility tools cannot read content."));
                    System.out.println("❌ Text extraction restricted.");
                }
            } else {
                results.add(new ValidationResultModel(0, "SecurityAndAccessibilityValidator",
                        "Copy/Paste Restriction", "Warning", "Access permissions unavailable — unable to verify text extraction rights."));
                System.out.println("⚠️ Unable to determine access permissions.");
            }

            // 3️⃣ Digital Signatures Check
            List<PDSignature> signatures = document.getSignatureDictionaries();
            if (signatures == null || signatures.isEmpty()) {
                results.add(new ValidationResultModel(0, "SecurityAndAccessibilityValidator",
                        "Digital Signatures", "Info", "No digital signatures found in document."));
                System.out.println("ℹ️ No digital signatures found.");
            } else {
                System.out.println("🖊️ Digital Signatures Detected: " + signatures.size());
                for (PDSignature sig : signatures) {
                    String name = (sig.getName() != null) ? sig.getName() : "Unknown Signer";
                    String location = (sig.getLocation() != null) ? sig.getLocation() : "Unknown Location";
                    String reason = (sig.getReason() != null) ? sig.getReason() : "No reason provided";
                    String filter = sig.getFilter() != null ? sig.getFilter() : "Unknown Filter";

                    String comment = String.format("Signature: %s (Reason: %s, Location: %s, Filter: %s)",
                            name, reason, location, filter);

                    results.add(new ValidationResultModel(0, "SecurityAndAccessibilityValidator",
                            "Digital Signatures", "Pass", comment));
                }
            }

            // ✅ Summary Print
            System.out.println("\n📊 SUMMARY:");
            long pass = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Pass")).count();
            long fail = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Fail")).count();
            long info = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Info")).count();
            long warn = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Warning")).count();

            System.out.printf("• [Password Protection] - %s%n", results.stream().anyMatch(r -> r.getCheckDescription().contains("Password Protection")) ? "Checked" : "Skipped");
            System.out.printf("• [Digital Signatures]  - %d found%n", (signatures == null) ? 0 : signatures.size());
            System.out.printf("• [Copy/Paste Restriction] Fail: %d, Pass: %d%n", fail, pass);
            System.out.printf("• Info: %d, Warning: %d%n", info, warn);

            System.out.println("\n✅ Security & Accessibility validation completed.\n");

        } catch (IOException e) {
            results.add(new ValidationResultModel(0, "SecurityAndAccessibilityValidator", "File Read", "Fail", e.getMessage()));
            System.err.println("❌ Error reading PDF: " + e.getMessage());
        }

        return results;
    }

    /**
     * 🔹 Simple main method for standalone testing.
     */
    public static void main(String[] args) {
        String pdfPath = "src/main/resources/ACK203266690310825.pdf";
        List<ValidationResultModel> results = validateSecurityAndAccessibility(pdfPath);

        System.out.println("\nDetailed Report:");
        for (ValidationResultModel r : results) {
            System.out.println(r);
        }

        System.out.println("\n✅ Returned " + results.size() + " validation entries for reporting.");
    }
}
