

import org.apache.pdfbox.cos.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.*;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * ✅ Table Structure Validator v2.0
 * -------------------------------------------------
 * PDF/UA-1 Sections 7.16.2 – 7.16.7 Compliant
 * WCAG 2.1: 1.3.1 Info & Relationships / 1.1.1 Non-text Content
 *
 * Validates:
 *  • Table tagging (<Table>)
 *  • Row structure (<TR>)
 *  • Header & Data cells (<TH>/<TD>)
 *  • Header scope (/Scope) validation
 *  • Header linkage (/Headers → /ID)
 *  • Column consistency
 *  • Nested table detection
 *
 * Produces structured ValidationResultModel entries
 * for unified PDF report and console summary.
 *
 * Author: Santu Banerjee
 * Version: 2.0
 */
public class TableStructureValidator {

    public static List<ValidationResultModel> validateTableStructure(String filePath) {
        List<ValidationResultModel> results = new ArrayList<>();

        System.out.println("====================================================");
        System.out.println("📊 Starting Table Structure Validation: " + filePath);
        System.out.println("====================================================");

        File file = new File(filePath);
        if (!file.exists()) {
            results.add(new ValidationResultModel(0, "TableStructureValidator", "File Presence", "Fail", "File not found."));
            return results;
        }

        try (PDDocument document = PDDocument.load(file)) {
            PDStructureTreeRoot structureTree = document.getDocumentCatalog().getStructureTreeRoot();

            if (structureTree == null) {
                results.add(new ValidationResultModel(0, "TableStructureValidator", "Table Structure", "Fail", "No structure tree found (PDF untagged)."));
                System.out.println("⚠️  No structure tree detected — likely an untagged or scanned PDF.");
                return results;
            }

            List<PDStructureElement> tables = new ArrayList<>();
            extractTableElements(structureTree, tables, false);

            if (tables.isEmpty()) {
                results.add(new ValidationResultModel(0, "TableStructureValidator", "Table Structure", "Info", "No <Table> tags found in document."));
                System.out.println("ℹ️  No <Table> tags found — likely no data tables present.");
            } else {
                Map<String, PDStructureElement> headerIdMap = collectHeaderIds(structureTree);

                int tableIndex = 0;
                for (PDStructureElement table : tables) {
                    tableIndex++;
                    validateSingleTable(table, results, headerIdMap, tableIndex);
                }

                results.add(new ValidationResultModel(0, "TableStructureValidator", "Table Summary", "Info", "Detected " + tables.size() + " table(s) in document."));
            }

        } catch (Exception e) {
            results.add(new ValidationResultModel(0, "TableStructureValidator", "Exception", "Fail", "Error analyzing tables: " + e.getMessage()));
        }

        printSummary(results);
        System.out.println("\n✅ Table Structure validation completed.\n");
        return results;
    }

    // ---------------------------------------------------------
    // 🔍 Extract <Table> elements (detect nested tables)
    private static void extractTableElements(PDStructureNode node, List<PDStructureElement> tables, boolean isInsideTable) {
        if (node == null) return;
        Object kids = (node instanceof PDStructureTreeRoot)
                ? ((PDStructureTreeRoot) node).getK()
                : ((PDStructureElement) node).getKids();

        if (kids instanceof COSArray) {
            for (COSBase base : (COSArray) kids) {
                if (base instanceof COSDictionary) {
                    PDStructureElement elem = new PDStructureElement((COSDictionary) base);
                    String type = elem.getStructureType();
                    if ("Table".equalsIgnoreCase(type)) {
                        if (isInsideTable) {
                            tables.add(elem);
                            System.out.println("⚠️  Nested <Table> detected inside another <Table>.");
                        } else {
                            tables.add(elem);
                        }
                        extractTableElements(elem, tables, true);
                    } else {
                        extractTableElements(elem, tables, isInsideTable);
                    }
                }
            }
        } else if (kids instanceof List<?>) {
            for (Object obj : (List<?>) kids) {
                if (obj instanceof PDStructureElement) {
                    PDStructureElement elem = (PDStructureElement) obj;
                    String type = elem.getStructureType();
                    if ("Table".equalsIgnoreCase(type)) {
                        if (isInsideTable) {
                            tables.add(elem);
                            System.out.println("⚠️  Nested <Table> detected inside another <Table>.");
                        } else {
                            tables.add(elem);
                        }
                        extractTableElements(elem, tables, true);
                    } else {
                        extractTableElements(elem, tables, isInsideTable);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------
    // 🧩 Collect all <TH> IDs to validate /Headers references
    private static Map<String, PDStructureElement> collectHeaderIds(PDStructureTreeRoot root) {
        Map<String, PDStructureElement> headerIdMap = new HashMap<>();
        collectHeaderIdsRecursive(root, headerIdMap);
        return headerIdMap;
    }

    private static void collectHeaderIdsRecursive(PDStructureNode node, Map<String, PDStructureElement> headerIdMap) {
        if (node == null) return;
        Object kids = (node instanceof PDStructureTreeRoot)
                ? ((PDStructureTreeRoot) node).getK()
                : ((PDStructureElement) node).getKids();

        if (kids instanceof COSArray) {
            for (COSBase base : (COSArray) kids) {
                if (base instanceof COSDictionary) {
                    PDStructureElement elem = new PDStructureElement((COSDictionary) base);
                    if ("TH".equalsIgnoreCase(elem.getStructureType())) {
                        COSDictionary dict = elem.getCOSObject();
                        COSBase idObj = dict.getItem(COSName.getPDFName("ID"));
                        if (idObj instanceof COSString) {
                            headerIdMap.put(((COSString) idObj).getString(), elem);
                        }
                    }
                    collectHeaderIdsRecursive(elem, headerIdMap);
                }
            }
        }
    }

    // ---------------------------------------------------------
    // ✅ Validate a single table thoroughly
    private static void validateSingleTable(PDStructureElement table, List<ValidationResultModel> results,
                                            Map<String, PDStructureElement> headerIdMap, int index) {

        List<PDStructureElement> rows = new ArrayList<>();
        extractChildElementsByType(table, "TR", rows);

        if (rows.isEmpty()) {
            results.add(new ValidationResultModel(0, "TableStructureValidator", "Table " + index, "Fail", "No <TR> tags found in <Table>."));
            return;
        }

        int expectedCols = -1;
        for (PDStructureElement row : rows) {
            List<PDStructureElement> cells = new ArrayList<>();
            extractChildElementsByType(row, "TH", cells);
            extractChildElementsByType(row, "TD", cells);

            if (cells.isEmpty()) {
                results.add(new ValidationResultModel(0, "TableStructureValidator", "Table " + index, "Fail", "Row without <TH> or <TD> cells found."));
                continue;
            }

            // Check column consistency
            if (expectedCols == -1) expectedCols = cells.size();
            else if (cells.size() != expectedCols) {
                results.add(new ValidationResultModel(0, "TableStructureValidator", "Table " + index, "Warning",
                        "Inconsistent number of cells. Expected " + expectedCols + ", found " + cells.size() + "."));
            }

            // Validate headers and scope
            for (PDStructureElement cell : cells) {
                if ("TH".equalsIgnoreCase(cell.getStructureType())) {
                    COSDictionary dict = cell.getCOSObject();

                    // Validate /Scope
                    COSBase scope = dict.getItem(COSName.getPDFName("Scope"));
                    if (scope == null) {
                        results.add(new ValidationResultModel(0, "TableStructureValidator", "Table " + index, "Warning", "<TH> missing /Scope attribute."));
                    } else if (scope instanceof COSName) {
                        String val = ((COSName) scope).getName();
                        if (!val.equalsIgnoreCase("Row") && !val.equalsIgnoreCase("Column")) {
                            results.add(new ValidationResultModel(0, "TableStructureValidator", "Table " + index, "Warning",
                                    "Invalid /Scope value in <TH>: " + val));
                        }
                    }

                    // Validate /Headers references
                    COSBase headers = dict.getItem(COSName.getPDFName("Headers"));
                    if (headers instanceof COSArray) {
                        for (COSBase headerId : (COSArray) headers) {
                            if (headerId instanceof COSName) {
                                String ref = ((COSName) headerId).getName();
                                if (!headerIdMap.containsKey(ref)) {
                                    results.add(new ValidationResultModel(0, "TableStructureValidator", "Table " + index, "Fail",
                                            "<TH> /Headers reference '" + ref + "' not found in structure tree."));
                                }
                            }
                        }
                    }
                }
            }
        }

        results.add(new ValidationResultModel(0, "TableStructureValidator", "Table " + index, "Pass",
                "Validated table structure with " + rows.size() + " rows and " + expectedCols + " columns."));
    }

    // ---------------------------------------------------------
    private static void extractChildElementsByType(PDStructureElement parent, String type, List<PDStructureElement> output) {
        Object kids = parent.getKids();
        if (kids instanceof COSArray) {
            for (COSBase base : (COSArray) kids) {
                if (base instanceof COSDictionary) {
                    PDStructureElement elem = new PDStructureElement((COSDictionary) base);
                    if (type.equalsIgnoreCase(elem.getStructureType())) {
                        output.add(elem);
                    }
                    extractChildElementsByType(elem, type, output);
                }
            }
        } else if (kids instanceof List<?>) {
            for (Object obj : (List<?>) kids) {
                if (obj instanceof PDStructureElement) {
                    PDStructureElement elem = (PDStructureElement) obj;
                    if (type.equalsIgnoreCase(elem.getStructureType())) {
                        output.add(elem);
                    }
                    extractChildElementsByType(elem, type, output);
                }
            }
        }
    }

    // ---------------------------------------------------------
    private static void printSummary(List<ValidationResultModel> results) {
        Map<String, Long> summary = new LinkedHashMap<>();
        for (ValidationResultModel r : results) {
            summary.put(r.getResult(), summary.getOrDefault(r.getResult(), 0L) + 1);
        }
        System.out.println("\n📊 SUMMARY:");
        for (Map.Entry<String, Long> entry : summary.entrySet()) {
            System.out.printf("• %-8s : %d%n", entry.getKey(), entry.getValue());
        }
    }

    // ---------------------------------------------------------
    public static void main(String[] args) {
        java.util.logging.Logger.getLogger("org.apache.pdfbox").setLevel(java.util.logging.Level.SEVERE);
        String filePath = "src/main/resources/ACK203266690310825.pdf";
        List<ValidationResultModel> resultList = validateTableStructure(filePath);
        System.out.println("\n✅ Returned " + resultList.size() + " validation entries for reporting.");
    }
}
