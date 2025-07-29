import org.testng.annotations.BeforeTest;
import org.testng.annotations.Test;

import SelenumPractice.SelenumPractice.PDFA11YValidationUtility;
import SelenumPractice.SelenumPractice.PDFsaveReport;
import SelenumPractice.SelenumPractice.PdfFormFieldValidator;
import SelenumPractice.SelenumPractice.PdfImageValidator;
import SelenumPractice.SelenumPractice.PdfTitleValidator;

public class PDFA11YValidation {
	
	@BeforeTest 
	public void lunchPDF () {
		
		
	}
	
	@Test 
	
	public void PDFValidation () {
		String pdfFilePath = "C:\\Users\\SREETOMA\\OneDrive\\Desktop\\seleniumE2EPractice\\SelenumPractice\\src\\main\\resources\\PDF\\m2--f2.pdf";
		PDFsaveReport.startCapture();
		
		PDFA11YValidationUtility.validatePdfA11Y(pdfFilePath);
		PdfTitleValidator.validatePdfTitle(pdfFilePath);
		PdfImageValidator.validatePdfImages(pdfFilePath);
		PdfFormFieldValidator.validateFormFields(pdfFilePath);
		
		PDFsaveReport.saveReport();
	}
}
