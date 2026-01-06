

import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.cos.*;
import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Miscellaneous Accessibility Validator v2.2
 * ------------------------------------------
 * Covers additional Acrobat Pro-style accessibility checks:
 *  - List structure (L, LI, Lbl, LBody)
 *  - Character encoding (Unicode font mapping)
 *  - Tagged Multimedia / Figure elements
 *  - Screen flicker / time-triggered scripts
 *  - Embedded JavaScript detection
 *  - Time response & auto actions
 *  - "Manual Check Needed" summary (Warnings + Info)
 *
 * Author: Santu Banerjee
 * Version: 2.2
 */
public class MiscellaneousValidator {

    // ---------------------------------------------------------
    public static List<ValidationResultModel> validateMiscChecks(String pdfPath) {
        List<ValidationResultModel> results = new ArrayList<>();
        System.out.println("====================================================");
        System.out.println("🧩 Starting Miscellaneous Validation: " + pdfPath);
        System.out.println("====================================================");

        try (PDDocument doc = PDDocument.load(new File(pdfPath))) {
            PDDocumentCatalog catalog = doc.getDocumentCatalog();
            COSDictionary dict = catalog.getCOSObject();

            // 1️⃣ Embedded JavaScript detection
            if (containsJavaScript(dict)) {
                results.add(new ValidationResultModel(0, "Scripts",
                        "Document contains embedded JavaScript.", "Fail",
                        "Embedded JS actions or triggers detected."));
                System.out.println("⚠️ JavaScript detected in PDF actions or annotations.");
            } else {
                results.add(new ValidationResultModel(0, "Scripts",
                        "No embedded JavaScript detected.", "Pass",
                        "Static content only."));
            }

            // 2️⃣ Character Encoding (Unicode-capable fonts)
            int totalFonts = 0, nonUnicode = 0;
            for (PDPage page : doc.getPages()) {
                if (page.getResources() == null) continue;
                for (COSName name : page.getResources().getFontNames()) {
                    PDFont font = page.getResources().getFont(name);
                    if (font == null) continue;
                    totalFonts++;

                    boolean unicodeCapable = false;
                    try {
                        if (font instanceof PDType0Font) {
                            unicodeCapable = ((PDType0Font) font).toUnicode(65) != null;
                        } else if (font instanceof PDTrueTypeFont) {
                            PDTrueTypeFont ttf = (PDTrueTypeFont) font;
                            String test = ttf.toUnicode(65);
                            unicodeCapable = (test != null && !test.isEmpty());
                        } else if (font instanceof PDType1Font) {
                            unicodeCapable = true; // Base14 fonts
                        }
                    } catch (Exception e) {
                        unicodeCapable = false;
                    }

                    if (!unicodeCapable)
                        nonUnicode++;
                }
            }

            if (totalFonts == 0) {
                results.add(new ValidationResultModel(0, "Character Encoding",
                        "No fonts detected.", "Info", "Possibly scanned or image-based PDF."));
            } else if (nonUnicode > 0) {
                results.add(new ValidationResultModel(0, "Character Encoding",
                        "Some fonts lack Unicode mapping.", "Warning",
                        nonUnicode + " / " + totalFonts + " fonts are non-Unicode."));
            } else {
                results.add(new ValidationResultModel(0, "Character Encoding",
                        "All fonts have Unicode mappings.", "Pass", ""));
            }

            // 3️⃣ Screen Flicker / Time-based triggers
            if (containsTimeTrigger(dict)) {
                results.add(new ValidationResultModel(0, "Screen Flicker / Time Response",
                        "Potential timed script or page transition detected.", "Warning",
                        "Manual verification recommended."));
                System.out.println("⚠️ Potential timed or auto actions detected.");
            } else {
                results.add(new ValidationResultModel(0, "Screen Flicker / Time Response",
                        "No time-triggered actions detected.", "Pass", ""));
            }

            // 4️⃣ Tagged Multimedia or Figure elements
            int figureCount = countFigures(doc);
            if (figureCount > 0) {
                results.add(new ValidationResultModel(0, "Tagged Multimedia",
                        "Found " + figureCount + " <Figure> or multimedia elements.", "Info",
                        "Check for alternate text (Alt) and captions."));
            } else {
                results.add(new ValidationResultModel(0, "Tagged Multimedia",
                        "No <Figure> or multimedia elements detected.", "Info", ""));
            }

            // 5️⃣ List Structure (L, LI, Lbl, LBody)
            results.addAll(validateListStructure(doc));

            // 6️⃣ Manual Check Needed summary
            long warningCount = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Warning")).count();
            long infoCount = results.stream().filter(r -> r.getResult().equalsIgnoreCase("Info")).count();
            long manualCheck = warningCount + infoCount;

            results.add(new ValidationResultModel(0, "Manual Check Needed",
                    "Items requiring manual verification.", "Info",
                    manualCheck + " total checks flagged for manual review."));

            System.out.println("✅ Miscellaneous validation completed successfully.");
            System.out.println("📊 Total checks performed: " + results.size());
            System.out.println("🕵️ Manual review suggested for " + manualCheck + " checks (Warnings + Info).");

        } catch (Exception e) {
            results.add(new ValidationResultModel(0, "Miscellaneous Validator",
                    "Unexpected error: " + e.getMessage(), "Fail", ""));
            System.err.println("❌ Error during Miscellaneous Validation: " + e.getMessage());
        }

        System.out.println("✅ Returned " + results.size() + " validation entries for reporting.\n");
        return results;
    }

    // ---------------------------------------------------------
    // Helper Methods
    // ---------------------------------------------------------

    private static boolean containsJavaScript(COSDictionary dict) {
        for (COSName key : dict.keySet()) {
            COSBase value = dict.getDictionaryObject(key);
            if (value instanceof COSDictionary) {
                COSDictionary subDict = (COSDictionary) value;
                if (subDict.containsKey(COSName.JS) || subDict.containsKey(COSName.JAVA_SCRIPT))
                    return true;
                if (containsJavaScript(subDict))
                    return true;
            }
        }
        return false;
    }

    private static boolean containsTimeTrigger(COSDictionary dict) {
        for (COSName key : dict.keySet()) {
            COSBase val = dict.getDictionaryObject(key);
            if (val instanceof COSString) {
                String js = ((COSString) val).getString();
                if (js.matches(".*(setTimeout|setInterval|AutoSubmit|delay|transition).*"))
                    return true;
            } else if (val instanceof COSDictionary && containsTimeTrigger((COSDictionary) val))
                return true;
        }
        return false;
    }

    private static int countFigures(PDDocument doc) {
        int count = 0;
        COSDictionary catalogDict = doc.getDocumentCatalog().getCOSObject();
        COSBase structTree = catalogDict.getDictionaryObject(COSName.STRUCT_TREE_ROOT);
        if (structTree instanceof COSDictionary) {
            count += countTag((COSDictionary) structTree, "Figure");
        }
        return count;
    }

    private static int countTag(COSDictionary node, String tag) {
        int count = 0;
        COSName type = node.getCOSName(COSName.S);
        if (type != null && tag.equalsIgnoreCase(type.getName())) count++;
        COSBase kids = node.getDictionaryObject(COSName.K);
        if (kids instanceof COSArray) {
            for (COSBase kid : (COSArray) kids) {
                if (kid instanceof COSDictionary)
                    count += countTag((COSDictionary) kid, tag);
            }
        }
        return count;
    }

    private static List<ValidationResultModel> validateListStructure(PDDocument doc) {
        List<ValidationResultModel> res = new ArrayList<>();
        COSDictionary catalogDict = doc.getDocumentCatalog().getCOSObject();
        COSBase structTree = catalogDict.getDictionaryObject(COSName.STRUCT_TREE_ROOT);
        if (structTree instanceof COSDictionary) {
            checkListTags((COSDictionary) structTree, res);
        } else {
            res.add(new ValidationResultModel(0, "List Structure", "No structure tree found.", "Info",
                    "Document may not be tagged."));
        }
        return res;
    }

    private static void checkListTags(COSDictionary node, List<ValidationResultModel> res) {
        COSName type = node.getCOSName(COSName.S);
        if (type != null) {
            if (type.getName().equalsIgnoreCase("L")) {
                res.add(new ValidationResultModel(0, "List Structure", "<L> list element detected.", "Info", ""));
            } else if (type.getName().equalsIgnoreCase("LI")) {
                boolean hasLbl = false, hasBody = false;
                COSBase kids = node.getDictionaryObject(COSName.K);
                if (kids instanceof COSArray) {
                    for (COSBase kid : (COSArray) kids) {
                        if (kid instanceof COSDictionary) {
                            COSName kidType = ((COSDictionary) kid).getCOSName(COSName.S);
                            if (kidType != null) {
                                if (kidType.getName().equalsIgnoreCase("Lbl")) hasLbl = true;
                                if (kidType.getName().equalsIgnoreCase("LBody")) hasBody = true;
                            }
                        }
                    }
                }
                if (!hasLbl || !hasBody) {
                    res.add(new ValidationResultModel(0, "List Structure",
                            "List item (<LI>) missing <Lbl> or <LBody>.", "Warning", ""));
                }
            }
        }

        COSBase kids = node.getDictionaryObject(COSName.K);
        if (kids instanceof COSArray) {
            for (COSBase kid : (COSArray) kids) {
                if (kid instanceof COSDictionary)
                    checkListTags((COSDictionary) kid, res);
            }
        }
    }

    // ---------------------------------------------------------
    // Standalone runner for this validator
    // ---------------------------------------------------------
    public static void main(String[] args) throws Exception {
        java.util.logging.Logger.getLogger("org.apache.pdfbox").setLevel(java.util.logging.Level.SEVERE);
        Scanner sc = new Scanner(System.in);
        System.out.print("Enter PDF file path to validate (Miscellaneous Validator): ");
        String pdfPath = sc.nextLine().trim();
        sc.close();

        List<ValidationResultModel> result = validateMiscChecks(pdfPath);

        System.out.println("====================================================");
        System.out.println("📋 Miscellaneous Validation Summary");
        System.out.println("====================================================");
        for (ValidationResultModel r : result) {
            System.out.printf("[%s] %s - %s%n", r.getResult(), r.getValidatorName(), r.getCheckDescription());
        }

        long warnings = result.stream().filter(r -> r.getResult().equalsIgnoreCase("Warning")).count();
        long info = result.stream().filter(r -> r.getResult().equalsIgnoreCase("Info")).count();

        System.out.println("====================================================");
        System.out.println("✅ Total Checks: " + result.size());
        System.out.println("🕵️ Manual Check Needed: " + (warnings + info) +
                " (" + warnings + " Warnings, " + info + " Info)");
        System.out.println("====================================================");
    }
}
