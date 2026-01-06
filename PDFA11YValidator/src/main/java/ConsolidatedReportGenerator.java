

import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.pdmodel.PDPageContentStream.AppendMode;
import org.apache.pdfbox.pdmodel.common.filespecification.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Consolidated Accessibility Report Generator v3.5
 * ------------------------------------------------
 * Professional-grade WCAG/PDF-UA report generator with:
 *  - Document overview page (title, tags, size, thumbnail)
 *  - Summary and validator sections
 *  - Color-coded results
 *  - Zebra rows and aligned table layout
 *  - Footer with page number
 *  - 📎 Embedded Input PDF as Attachment
 *
 * Author: Santu Banerjee
 * Version: 3.5
 */
public class ConsolidatedReportGenerator {

    // Margins & layout
    private static final float MARGIN_LEFT = 45f;
    private static final float MARGIN_RIGHT = 45f;
    private static final float MARGIN_TOP = 60f;
    private static final float MARGIN_BOTTOM = 50f;
    private static final float LEADING = 11.5f;

    // Fonts
    private static final PDType1Font FONT_TITLE = PDType1Font.HELVETICA_BOLD;
    private static final PDType1Font FONT_BODY = PDType1Font.HELVETICA;
    private static final PDType1Font FONT_BOLD = PDType1Font.HELVETICA_BOLD;
    private static final int SIZE_TITLE = 16;
    private static final int SIZE_BODY = 9;

    // Table columns
    private static final float[] COL_WIDTHS = {50, 100, 145, 60, 150};
    private static final String[] COL_TITLES = {
            "Page", "Validator", "Check Description", "Result", "Comments"
    };

    // Colors (RGB)
    private static final int[] COLOR_PASS = {0, 153, 0};
    private static final int[] COLOR_FAIL = {204, 0, 0};
    private static final int[] COLOR_INFO = {0, 102, 204};
    private static final int[] COLOR_WARN = {230, 140, 0};
    private static final int[] COLOR_BORDER = {180, 180, 180};
    private static final int[] COLOR_ZEBRA = {245, 245, 245};

    // State
    private PDDocument doc;
    private PDPage page;
    private PDPageContentStream cs;
    private float cursorY;
    private int pageNumber = 0;
    private List<PDPage> pages = new ArrayList<>();

    // ---------------------------------------------------------
    
    private static boolean isPasswordProtected(File pdf) {
        try {
            PDDocument.load(pdf).close();
            return false;
        } catch (org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException e) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    
    public static void main(String[] args) throws Exception {
       
    	
    	
    	java.util.logging.Logger.getLogger("org.apache.pdfbox").setLevel(java.util.logging.Level.SEVERE);

        System.out.println("====================================================");
        System.out.println("PDF Accessibility - Consolidated Report Generator v3.5");
        System.out.println("====================================================");

        Scanner sc = new Scanner(System.in);
        System.out.print("Enter PDF file path to validate: ");
        String pdfPath = sc.nextLine().trim();
        sc.close();

        File input = new File(pdfPath);
        
        boolean protectedPDF = isPasswordProtected(input);

        Map<String, List<ValidationResultModel>> all = new LinkedHashMap<>();

        if (protectedPDF) {
            System.out.println("🔐 Password-protected PDF detected.");
            System.out.println("⚠️ As of now we are not supporting the Password protected PDFs");
        }
        
        if (!input.exists()) {
            System.err.println("❌ File not found: " + pdfPath);
            return;
        }

        
        if (protectedPDF) {

            all.put("Metadata Validator",
                Collections.singletonList(
                    new ValidationResultModel(0, "MetadataValidator",
                        "Password Protection", "Fail",
                        "PDF is password protected. Metadata cannot be accessed.")
                )
            );

            all.put("Tag Structure Validator",
                Collections.singletonList(
                    new ValidationResultModel(0, "TagStructureValidator",
                        "Password Protection", "Fail",
                        "PDF structure is inaccessible due to encryption.")
                )
            );
            
        }
        else {
        Map<String, List<ValidationResultModel>> all1 = new LinkedHashMap<>();
        System.out.println("Running validators...");

        all1.put("Metadata Validator", MetadataValidator.validatePDFMetadata(pdfPath));
        all1.put("Tag Structure Validator", TagStructureValidator.validateTagStructure(pdfPath));
        all1.put("Image Validator", ImageValidator.validateImageAccessibility(pdfPath));
        all1.put("Heading Structure Validator", HeadingStructureValidator.validateHeadingStructure(pdfPath));
        all1.put("Logical Reading Order Validator", LogicalReadingOrderValidator.validateReadingOrder(pdfPath));
        all1.put("Link & Navigation Validator", LinkNavigationValidator.validateLinkNavigation(pdfPath, false));
        all1.put("Forms & Fields Validator", FieldFormValidator.validateFormsAndFields(pdfPath));
        all1.put("Text & Fonts Validator", TextAndFontsValidator.validateTextAndFonts(pdfPath));
        all1.put("Security & Accessibility Validator", SecurityAndAccessibilityValidator.validateSecurityAndAccessibility(pdfPath));
        all1.put("Additional A11Y Validator", AdditionalA11YValidator.validateAdditionalA11Y(pdfPath));
        all1.put("Table Structure Validator", TableStructureValidator.validateTableStructure(pdfPath));
        all1.put("Color Contrast Validator", ColorContrastValidator.validateColorContrast(pdfPath));
        all1.put("Miscellaneous Validator", MiscellaneousValidator.validateMiscChecks(pdfPath));

        
        String outFile = "src/main/resources/Output/Accessibility_Report_"
                + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".pdf";

        new ConsolidatedReportGenerator().build(all1, outFile, input);
        System.out.println("✅ Report generated: " + outFile);
    }
        }

    // ---------------------------------------------------------
    public void build(Map<String, List<ValidationResultModel>> all,
            String outFile,
            File input) throws IOException {

doc = new PDDocument();

boolean isProtected = false;
PDDocument inputDoc = null;

// 🔐 Try loading input PDF safely
try {
  inputDoc = PDDocument.load(input);
} catch (org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException e) {
  isProtected = true;
}

// 📄 Document Overview + Summary
newPage();

if (isProtected) {
  drawProtectedDocumentOverview(input);
} else {
  drawDocumentOverview(input); // existing logic untouched
}

drawSummary(all, input.getName());

// 📋 Validator sections
for (Map.Entry<String, List<ValidationResultModel>> entry : all.entrySet()) {
  drawSection(entry.getKey(), entry.getValue());
}

cs.close();

// 🔢 Page footers
addPageFooters();

// 📎 Attach input PDF (works even if protected)
attachInputPDF(doc, input);

doc.save(outFile);
doc.close();

if (inputDoc != null) {
  inputDoc.close();
}

System.out.println("📎 Input PDF successfully embedded in output report.");
}


    // ---------------------------------------------------------
    private void drawDocumentOverview(File input) throws IOException {
        PDDocument inputDoc = PDDocument.load(input);
        PDDocumentInformation info = inputDoc.getDocumentInformation();

        String title = info.getTitle() != null ? info.getTitle() : "(no title)";
        String lang = inputDoc.getDocumentCatalog().getLanguage();
        if (lang == null || lang.isEmpty()) lang = "(no language)";

        int pagesCount = inputDoc.getNumberOfPages();
        int tagCount = 0;
        try {
            COSDictionary structTree = (COSDictionary) inputDoc.getDocumentCatalog().getCOSObject().getDictionaryObject(COSName.STRUCT_TREE_ROOT);
            if (structTree != null && structTree.containsKey(COSName.K)) tagCount = 1;
        } catch (Exception ignored) { }

        long sizeBytes = input.length();
        String sizeMB = String.format("%.1f MB", sizeBytes / (1024f * 1024f));

        // --- Draw header
        cs.setFont(FONT_TITLE, SIZE_TITLE);
        cs.beginText();
        cs.newLineAtOffset(MARGIN_LEFT, cursorY);
        cs.showText("DOCUMENT OVERVIEW");
        cs.endText();
        cursorY -= 20;

        float imageX = MARGIN_LEFT;
        float textX = imageX + 130;
        float textY = cursorY - 10;

        // --- Thumbnail of first page
        try {
            PDPage firstPage = inputDoc.getPage(0);
            PDImageXObject thumb = LosslessFactory.createFromImage(doc, new PDFRenderer(inputDoc).renderImageWithDPI(0, 100));
            cs.drawImage(thumb, imageX, textY - 100, 100, 120);
        } catch (Exception e) {
            cs.beginText();
            cs.setFont(FONT_BODY, SIZE_BODY);
            cs.newLineAtOffset(imageX, textY - 40);
            cs.showText("[Thumbnail unavailable]");
            cs.endText();
        }

        // --- Metadata text
        cs.setFont(FONT_BODY, SIZE_BODY + 1);
        cs.beginText();
        cs.newLineAtOffset(textX, textY);
        cs.showText("Title: " + title);
        cs.newLineAtOffset(0, -14);
        cs.showText("Filename: " + input.getName());
        cs.newLineAtOffset(0, -14);
        cs.showText("Language: " + lang);
        cs.newLineAtOffset(0, -14);
        cs.showText("Tags: " + tagCount);
        cs.newLineAtOffset(0, -14);
        cs.showText("Pages: " + pagesCount);
        cs.newLineAtOffset(0, -14);
        cs.showText("Size: " + sizeMB);
        cs.endText();

        // --- Warning for untagged PDF
        if (tagCount == 0) {
            cs.setNonStrokingColor(204, 0, 0);
            cs.setFont(FONT_BODY, SIZE_BODY + 1);
            cs.beginText();
            cs.newLineAtOffset(textX, textY - 100);
            cs.showText("[Warning] No structure tags found — PDF not tagged (may fail PDF/UA compliance)");
            cs.endText();
            cs.setNonStrokingColor(0);
        }

        inputDoc.close();
        cursorY -= 150;
    }

    // ---------------------------------------------------------
    private void newPage() throws IOException {
        if (cs != null) cs.close();
        page = new PDPage(PDRectangle.A4);
        doc.addPage(page);
        pages.add(page);
        pageNumber++;
        cs = new PDPageContentStream(doc, page, AppendMode.OVERWRITE, false);
        cursorY = page.getMediaBox().getHeight() - MARGIN_TOP;
    }

    private void ensureSpace(float needed) throws IOException {
        if (cursorY - needed < MARGIN_BOTTOM) newPage();
    }

    // ---------------------------------------------------------
    private void drawSummary(Map<String, List<ValidationResultModel>> all, String pdfName) throws IOException {
        cs.setFont(FONT_TITLE, SIZE_TITLE);
        cs.beginText();
        cs.newLineAtOffset(MARGIN_LEFT, cursorY);
        cs.showText("PDF ACCESSIBILITY VALIDATION REPORT");
        cs.endText();
        cursorY -= 20;

        cs.setFont(FONT_BODY, 10);
        writeLine("Generated on: " + new SimpleDateFormat("dd-MMM-yyyy HH:mm:ss").format(new Date()));
        writeLine("Validated PDF: " + pdfName);
        cursorY -= 10;

        int total = 0, pass = 0, fail = 0, info = 0, warn = 0;
        for (List<ValidationResultModel> list : all.values()) {
            for (ValidationResultModel v : list) {
                total++;
                switch (v.getResult().toLowerCase()) {
                    case "pass": pass++; break;
                    case "fail": fail++; break;
                    case "info": info++; break;
                    case "warning": warn++; break;
                }
            }
        }

        cursorY -= 4;
        cs.setFont(FONT_BODY, SIZE_BODY);
        writeColored("Total Checks: " + total, new int[]{0, 0, 0});
        writeColored("Pass: " + pass + pct(pass, total), COLOR_PASS);
        writeColored("Fail: " + fail + pct(fail, total), COLOR_FAIL);
        writeColored("Info: " + info + pct(info, total), COLOR_INFO);
        writeColored("Warning: " + warn + pct(warn, total), COLOR_WARN);
        cursorY -= 15;
    }

    private String pct(int val, int total) {
        return total == 0 ? "" : String.format(Locale.US, " (%.1f%%)", (val * 100.0 / total));
    }

    // ---------------------------------------------------------
    private void drawSection(String title, List<ValidationResultModel> rows) throws IOException {
        if (rows == null || rows.isEmpty()) return;
        ensureSpace(40);
        cs.setFont(FONT_BOLD, SIZE_BODY + 2);
        cs.beginText();
        cs.newLineAtOffset(MARGIN_LEFT, cursorY);
        cs.showText("Validator: " + title);
        cs.endText();
        cursorY -= 12;

        drawTableHeader();

        boolean zebra = false;
        for (ValidationResultModel r : rows) {
            float h = calcRowHeight(r);
            ensureSpace(h + 6);
            if (zebra) drawZebra(h);
            drawRow(r, h);
            zebra = !zebra;
            cursorY -= h;
        }
        cursorY -= 10;
    }

    private void drawZebra(float height) throws IOException {
        cs.setNonStrokingColor(COLOR_ZEBRA[0], COLOR_ZEBRA[1], COLOR_ZEBRA[2]);
        cs.addRect(MARGIN_LEFT, cursorY - height + 3, totalWidth(), height);
        cs.fill();
        cs.setNonStrokingColor(0);
    }

    private void drawTableHeader() throws IOException {
        float yTop = cursorY + 2;
        float yBottom = cursorY - LEADING - 3;
        float x = MARGIN_LEFT;

        cs.setStrokingColor(COLOR_BORDER[0], COLOR_BORDER[1], COLOR_BORDER[2]);
        cs.addRect(x, yBottom, totalWidth(), (yTop - yBottom));
        cs.stroke();

        float tx = x;
        float ty = cursorY - 9;
        for (int i = 0; i < COL_TITLES.length; i++) {
            cs.setFont(FONT_BOLD, SIZE_BODY);
            cs.beginText();
            cs.newLineAtOffset(tx + 3, ty);
            cs.showText(COL_TITLES[i]);
            cs.endText();
            tx += COL_WIDTHS[i];
            if (i < COL_TITLES.length - 1) {
                cs.moveTo(tx, yTop);
                cs.lineTo(tx, yBottom);
                cs.stroke();
            }
        }
        cursorY -= (LEADING + 3);
    }

    private void drawRow(ValidationResultModel r, float height) throws IOException {
        float yTop = cursorY + 3;
        float yBottom = cursorY - height + 3;
        float x = MARGIN_LEFT;

        cs.setStrokingColor(COLOR_BORDER[0], COLOR_BORDER[1], COLOR_BORDER[2]);
        cs.addRect(x, yBottom, totalWidth(), (yTop - yBottom));
        cs.stroke();

        String[] cols = {
                "Page " + r.getPageNumber(),
                truncate(r.getValidatorName(), 20),
                safe(r.getCheckDescription()),
                safe(r.getResult()),
                safe(r.getComments())
        };

        float tx = x;
        for (int i = 0; i < cols.length; i++) {
            List<String> lines = wrap(cols[i], FONT_BODY, SIZE_BODY, COL_WIDTHS[i] - 6);
            float ty = cursorY - 10;

            if (i == 3) {
                int[] rgb = colorForResult(cols[3]);
                cs.setNonStrokingColor(rgb[0], rgb[1], rgb[2]);
            } else {
                cs.setNonStrokingColor(0);
            }

            for (String ln : lines) {
                cs.beginText();
                cs.setFont(FONT_BODY, SIZE_BODY);
                cs.newLineAtOffset(tx + 3, ty);
                cs.showText(ln);
                cs.endText();
                ty -= LEADING;
            }

            tx += COL_WIDTHS[i];
            if (i < COL_WIDTHS.length - 1) {
                cs.moveTo(tx, yTop);
                cs.lineTo(tx, yBottom);
                cs.stroke();
            }
        }
        cs.setNonStrokingColor(0);
    }

    private float calcRowHeight(ValidationResultModel r) throws IOException {
        String[] cols = {
                "Page " + r.getPageNumber(),
                truncate(r.getValidatorName(), 20),
                safe(r.getCheckDescription()),
                safe(r.getResult()),
                safe(r.getComments())
        };
        float lines = 1;
        for (String col : cols)
            lines = Math.max(lines, wrap(col, FONT_BODY, SIZE_BODY, 150).size());
        return lines * LEADING + 4;
    }

    // ---------------------------------------------------------
    private void addPageFooters() throws IOException {
        int total = pages.size();
        int n = 1;
        for (PDPage p : pages) {
            PDPageContentStream footer = new PDPageContentStream(doc, p, AppendMode.APPEND, true);
            footer.setFont(FONT_BODY, 8);
            footer.beginText();
            footer.newLineAtOffset(p.getMediaBox().getWidth() / 2 - 25, MARGIN_BOTTOM - 20);
            footer.showText("Page " + n + " of " + total);
            footer.endText();
            footer.close();
            n++;
        }
    }

    // ---------------------------------------------------------
    private void attachInputPDF(PDDocument reportDoc, File inputFile) throws IOException {
        if (inputFile == null || !inputFile.exists()) {
            System.out.println("⚠️ Skipping attachment — input PDF not found.");
            return;
        }

        PDComplexFileSpecification fs = new PDComplexFileSpecification();
        fs.setFile(inputFile.getName());

        try (FileInputStream fis = new FileInputStream(inputFile)) {
            PDEmbeddedFile embeddedFile = new PDEmbeddedFile(reportDoc, fis);
            embeddedFile.setSubtype("application/pdf");
            embeddedFile.setSize((int) inputFile.length());
            embeddedFile.setCreationDate(new GregorianCalendar());
            fs.setEmbeddedFile(embeddedFile);
        }

        PDDocumentNameDictionary names = new PDDocumentNameDictionary(reportDoc.getDocumentCatalog());
        PDEmbeddedFilesNameTreeNode efTree = names.getEmbeddedFiles();
        if (efTree == null) efTree = new PDEmbeddedFilesNameTreeNode();

        Map<String, PDComplexFileSpecification> efMap = new HashMap<>();
        efMap.put(inputFile.getName(), fs);
        efTree.setNames(efMap);
        names.setEmbeddedFiles(efTree);
        reportDoc.getDocumentCatalog().setNames(names);

        System.out.println("📎 Attached input PDF: " + inputFile.getName() + " inside output report.");
    }

    //--------------------------------------------------------------------
    
    private void drawProtectedDocumentOverview(File input) throws IOException {
        cs.setFont(FONT_BOLD, SIZE_TITLE);
        cs.beginText();
        cs.newLineAtOffset(MARGIN_LEFT, cursorY);
        cs.showText("DOCUMENT OVERVIEW");
        cs.endText();
        cursorY -= 20;

        cs.setFont(FONT_BODY, SIZE_BODY + 1);

        writeLine("Title: (restricted – password protected)");
        writeLine("Filename: " + input.getName());
        writeLine("Language: (unknown)");
        writeLine("Tags: (unknown)");
        writeLine("Pages: (unknown)");
        writeLine("Size: " + (input.length() / (1024 * 1024)) + " MB");

        cursorY -= 10;

        writeColored(
            "⚠️ This PDF is password protected. "
          + "Metadata, structure, and content-level accessibility checks may be incomplete.",
            COLOR_INFO
        );

        cursorY -= 20;
    }


    // ---------------------------------------------------------
    private void writeLine(String text) throws IOException {
        cs.beginText();
        cs.newLineAtOffset(MARGIN_LEFT, cursorY);
        cs.showText(text);
        cs.endText();
        cursorY -= 12;
    }

    private void writeColored(String text, int[] rgb) throws IOException {
        cs.setNonStrokingColor(rgb[0], rgb[1], rgb[2]);
        writeLine(text);
        cs.setNonStrokingColor(0);
    }

    private int[] colorForResult(String val) {
        val = val.toLowerCase();
        if (val.equals("pass")) return COLOR_PASS;
        if (val.equals("fail")) return COLOR_FAIL;
        if (val.equals("info")) return COLOR_INFO;
        if (val.equals("warning")) return COLOR_WARN;
        return new int[]{0, 0, 0};
    }

    private float totalWidth() {
        float t = 0;
        for (float w : COL_WIDTHS) t += w;
        return t;
    }

    private String safe(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) sb.append(c <= 255 ? c : '?');
        return sb.toString();
    }

    private String truncate(String s, int max) {
        s = safe(s);
        return s.length() > max ? s.substring(0, max - 3) + "..." : s;
    }

    private List<String> wrap(String text, PDType1Font font, int size, float width) throws IOException {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) return Collections.singletonList("");
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        for (String w : words) {
            String tryLine = line.length() == 0 ? w : line + " " + w;
            if (font.getStringWidth(tryLine) / 1000 * size > width) {
                if (line.length() > 0) lines.add(line.toString());
                line = new StringBuilder(w);
            } else line = new StringBuilder(tryLine);
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }
}
