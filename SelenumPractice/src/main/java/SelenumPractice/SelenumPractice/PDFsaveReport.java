package SelenumPractice.SelenumPractice;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class PDFsaveReport {

    private static ByteArrayOutputStream baos = new ByteArrayOutputStream();
    private static PrintStream originalOut = System.out;

    /**
     * Redirects System.out to capture all console output.
     */
    public static void startCapture() {
        baos.reset();
        PrintStream ps = new PrintStream(baos);
        System.setOut(ps);
    }

    /**
     * Restores console and writes captured logs to a timestamped PDF file.
     */
    public static void saveReport() {
        // Restore original console
        System.setOut(originalOut);

        // Fetch logs captured from System.out
        String logs = baos.toString();

        // Generate timestamp
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmm").format(new Date());

        // Output folder and filename
        String outputDirPath = "C:\\Users\\SREETOMA\\OneDrive\\Desktop\\seleniumE2EPractice\\SelenumPractice\\src\\main\\resources\\Output";
        String outputFilePath = outputDirPath + File.separator + "ValidationReport_" + timestamp + ".pdf";

        Document document = new Document();
        try {
            // Create folder if not present
            File outputDir = new File(outputDirPath);
            if (!outputDir.exists()) {
                outputDir.mkdirs();
            }

            PdfWriter.getInstance(document, new FileOutputStream(outputFilePath));
            document.open();

            // Add report content
            document.add(new Paragraph("PDF Accessibility Validation Report"));
            document.add(new Paragraph("Generated On: " + new Date()));
            document.add(new Paragraph("===================================================="));
            document.add(new Paragraph("\n"));
            document.add(new Paragraph(logs));

            System.out.println("PDF report generated at: " + outputFilePath);

        } catch (DocumentException | IOException e) {
            System.err.println("Error generating PDF report: " + e.getMessage());
        } finally {
            document.close();
        }
    }
}