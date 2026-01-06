

import java.io.File;
import java.io.IOException;
import java.util.*;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureElement;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureNode;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureTreeRoot;

/**
 * ✅ TagStructureValidator (Consolidated Compatible)
 *
 * Validates structure & tagging related accessibility aspects:
 *  - Structure Tree Presence
 *  - Tagging of Content
 *  - Heading Levels (H)
 *  - Paragraph Tagging (P)
 *  - Table Tagging (Table / TR / TH / TD)
 *  - List Tagging (L / LI)
 *  - Artifact Tagging (Artifact)
 *
 * Returns List<ValidationResultModel> for unified reporting.
 *
 * Author: Santu Banerjee
 * Version: 3.0 (Integrated with Common Model)
 */
public class TagStructureValidator {

    /**
     * Main entry. Walks the structure tree (if present) and collects validations.
     *
     * @param filePath path to PDF
     * @return list of ValidationResultModel records
     */
    public static List<ValidationResultModel> validateTagStructure(String filePath) {
        List<ValidationResultModel> results = new ArrayList<>();
        File file = new File(filePath);

        System.out.println("====================================================");
        System.out.println("🔍 Starting Tag Structure Validation: " + filePath);
        System.out.println("====================================================");

        if (!file.exists()) {
            System.err.println("❌ File not found: " + filePath);
            results.add(new ValidationResultModel(0, "TagStructureValidator", "File Presence", "Fail", "File not found"));
            return results;
        }

        try (PDDocument document = PDDocument.load(file)) {
            PDStructureTreeRoot treeRoot = document.getDocumentCatalog().getStructureTreeRoot();

            // 1️⃣ Structure Tree Presence
            if (treeRoot != null) {
                System.out.println("✅ Structure Tree Root present (PDF is tagged).");
                results.add(new ValidationResultModel(0, "TagStructureValidator", "Structure Tree Presence", "Pass", "Structure tree root exists"));
            } else {
                System.out.println("❌ Structure Tree Root missing (PDF not tagged).");
                results.add(new ValidationResultModel(0, "TagStructureValidator", "Structure Tree Presence", "Fail", "No structure tree root found"));
                results.add(new ValidationResultModel(0, "TagStructureValidator", "Tagging of Content", "Fail", "No tagging available to inspect further"));
                return results;
            }

            // 2️⃣ Walk structure tree and gather counts & per-page entries
            Map<String, Integer> typeCounts = new HashMap<>();
            Map<Integer, List<String>> pageFindings = new HashMap<>();

            List<Object> kids = treeRoot.getKids();
            if (kids == null || kids.isEmpty()) {
                results.add(new ValidationResultModel(0, "TagStructureValidator", "Tagging of Content", "Warning", "Structure root has no kids"));
            } else {
                Deque<PDStructureNode> stack = new ArrayDeque<>();
                for (Object kid : kids) {
                    if (kid instanceof PDStructureNode) stack.push((PDStructureNode) kid);
                    else if (kid instanceof PDStructureElement) stack.push((PDStructureElement) kid);
                }

                while (!stack.isEmpty()) {
                    PDStructureNode node = stack.pop();
                    if (node == null) continue;

                    if (node instanceof PDStructureElement) {
                        PDStructureElement elem = (PDStructureElement) node;
                        String sType = safeGetStructureType(elem);
                        String normalized = normalizeStructureType(sType);

                        typeCounts.put(normalized, typeCounts.getOrDefault(normalized, 0) + 1);

                        int pageNo = 0;
                        try {
                            PDPage page = elem.getPage();
                            if (page != null) {
                                pageNo = document.getPages().indexOf(page) + 1;
                            }
                        } catch (Exception ignored) {}

                        String msg = String.format("Found tag: %s (raw:%s) at page:%s", normalized, sType, pageNo == 0 ? "(not-linked)" : pageNo);
                        pageFindings.computeIfAbsent(pageNo, k -> new ArrayList<>()).add(msg);

                        List<Object> childObjs = elem.getKids();
                        if (childObjs != null) {
                            for (Object child : childObjs) {
                                if (child instanceof PDStructureNode) stack.push((PDStructureNode) child);
                                else if (child instanceof PDStructureElement) stack.push((PDStructureElement) child);
                            }
                        }
                    } else {
                        try {
                            List<Object> childObjs = node.getKids();
                            if (childObjs != null) {
                                for (Object child : childObjs) {
                                    if (child instanceof PDStructureNode) stack.push((PDStructureNode) child);
                                    else if (child instanceof PDStructureElement) stack.push((PDStructureElement) child);
                                }
                            }
                        } catch (Exception ignored) {}
                    }
                }

                // 3️⃣ After traversal: produce summary results
                int totalTags = typeCounts.values().stream().mapToInt(Integer::intValue).sum();
                if (totalTags > 0)
                    results.add(new ValidationResultModel(0, "TagStructureValidator", "Tagging of Content", "Pass", "Total tags found: " + totalTags));
                else
                    results.add(new ValidationResultModel(0, "TagStructureValidator", "Tagging of Content", "Fail", "No structure elements found under root"));

                int headings = typeCounts.getOrDefault("H", 0);
                results.add(new ValidationResultModel(0, "TagStructureValidator", "Heading Tags (H)",
                        headings > 0 ? "Pass" : "Fail",
                        headings > 0 ? "Heading elements found: " + headings : "No heading tags detected"));

                int paras = typeCounts.getOrDefault("P", 0);
                results.add(new ValidationResultModel(0, "TagStructureValidator", "Paragraph Tags (P)",
                        paras > 0 ? "Pass" : "Warning",
                        paras > 0 ? "Paragraph elements found: " + paras : "No paragraph elements detected"));

                int tables = typeCounts.getOrDefault("Table", 0)
                        + typeCounts.getOrDefault("TR", 0)
                        + typeCounts.getOrDefault("TD", 0)
                        + typeCounts.getOrDefault("TH", 0);
                results.add(new ValidationResultModel(0, "TagStructureValidator", "Table Tagging",
                        tables > 0 ? "Pass" : "Warning",
                        tables > 0 ? "Table related tags found: " + tables : "No table related tags found"));

                int lists = typeCounts.getOrDefault("L", 0) + typeCounts.getOrDefault("LI", 0);
                results.add(new ValidationResultModel(0, "TagStructureValidator", "List Tagging",
                        lists > 0 ? "Pass" : "Warning",
                        lists > 0 ? "List related tags found: " + lists : "No list tags found"));

                int artifacts = typeCounts.getOrDefault("Artifact", 0);
                results.add(new ValidationResultModel(0, "TagStructureValidator", "Artifact Tagging",
                        artifacts > 0 ? "Pass" : "Info",
                        artifacts > 0 ? "Artifacts found: " + artifacts : "No artifacts flagged"));

                // Add per-page findings
                for (Map.Entry<Integer, List<String>> e : pageFindings.entrySet()) {
                    int pageNo = e.getKey();
                    for (String m : e.getValue()) {
                        results.add(new ValidationResultModel(pageNo, "TagStructureValidator", "Structure Element", "Info", m));
                    }
                }
            }

            // Print summary
            System.out.println("\n🧾 Summary of Tag Structure Validation:");
            for (ValidationResultModel r : results) System.out.println(r);

        } catch (IOException ioe) {
            System.err.println("❌ Error reading PDF: " + ioe.getMessage());
            results.add(new ValidationResultModel(0, "TagStructureValidator", "File Read", "Fail", ioe.getMessage()));
        }

        return results;
    }

    // Safely get structure type
    private static String safeGetStructureType(PDStructureElement elem) {
        try {
            String t = elem.getStructureType();
            return t != null ? t : "";
        } catch (Exception e) {
            return "";
        }
    }

    // Normalize structure type
    private static String normalizeStructureType(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "Other";
        String r = raw.trim();
        if (r.equalsIgnoreCase("H") || r.toUpperCase().startsWith("H")) return "H";
        if (r.equalsIgnoreCase("P") || r.equalsIgnoreCase("Paragraph")) return "P";
        if (r.toLowerCase().contains("table")) return "Table";
        if (r.equalsIgnoreCase("TR") || r.equalsIgnoreCase("TROW")) return "TR";
        if (r.equalsIgnoreCase("TD") || r.equalsIgnoreCase("Cell")) return "TD";
        if (r.equalsIgnoreCase("TH")) return "TH";
        if (r.equalsIgnoreCase("L") || r.equalsIgnoreCase("List")) return "L";
        if (r.equalsIgnoreCase("LI") || r.equalsIgnoreCase("ListItem")) return "LI";
        if (r.equalsIgnoreCase("Artifact")) return "Artifact";
        return r;
    }

    // Test main
    public static void main(String[] args) {
        String pdfPath = "src/main/resources/ACK203266690310825.pdf";
        List<ValidationResultModel> results = validateTagStructure(pdfPath);
        System.out.println("\nTotal validation entries: " + results.size());
    }
}
