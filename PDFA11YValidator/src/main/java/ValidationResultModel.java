/**
 * ✅ Shared model to hold validator results.
 * --------------------------------------------------------
 * Used by all PDF accessibility validators for consolidated
 * reporting (Metadata, Structure, Fonts, Links, etc.)
 *
 * Enhanced for ColorContrastValidator to store:
 *  - colorInfo → Foreground/Background color details (optional)
 *  - contrastRatio → Computed contrast ratio (optional)
 *
 * Author: Santu Banerjee
 * Version: 3.1
 */
public class ValidationResultModel {

    private int pageNumber;
    private String validatorName;
    private String checkDescription;
    private String result;       // Pass / Fail / Warning / Info / Error
    private String comments;

    // 🆕 Optional fields for color contrast or extended checks
    private String colorInfo;         // e.g. "FG:#000000 BG:#FFFFFF"
    private Double contrastRatio;     // WCAG contrast ratio (e.g., 4.52)

    // ------------------------------------------------------------------
    // 🔹 Constructors
    // ------------------------------------------------------------------

    /** Default constructor (for general validators) */
    public ValidationResultModel(int pageNumber, String validatorName, String checkDescription,
                                 String result, String comments) {
        this.pageNumber = pageNumber;
        this.validatorName = validatorName;
        this.checkDescription = checkDescription;
        this.result = result;
        this.comments = comments;
    }

    /** Overloaded constructor (for color contrast or advanced validators) */
    public ValidationResultModel(int pageNumber, String validatorName, String checkDescription,
                                 String result, String comments,
                                 String colorInfo, Double contrastRatio) {
        this(pageNumber, validatorName, checkDescription, result, comments);
        this.colorInfo = colorInfo;
        this.contrastRatio = contrastRatio;
    }

    // ------------------------------------------------------------------
    // 🔹 Getters & Setters
    // ------------------------------------------------------------------

    public int getPageNumber() { return pageNumber; }
    public String getValidatorName() { return validatorName; }
    public String getCheckDescription() { return checkDescription; }
    public String getResult() { return result; }
    public String getComments() { return comments; }
    public String getColorInfo() { return colorInfo; }
    public Double getContrastRatio() { return contrastRatio; }

    public void setColorInfo(String colorInfo) { this.colorInfo = colorInfo; }
    public void setContrastRatio(Double contrastRatio) { this.contrastRatio = contrastRatio; }

    // ------------------------------------------------------------------
    // 🔹 ToString — unified formatted representation for all validators
    // ------------------------------------------------------------------
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(
                "Page %d | %-22s | %-28s | %-8s | %s",
                pageNumber,
                validatorName,
                checkDescription,
                result,
                (comments != null ? comments : "")
        ));

        if (colorInfo != null || contrastRatio != null) {
            sb.append(" | ")
              .append(colorInfo != null ? colorInfo : "Color:N/A");

            if (contrastRatio != null && contrastRatio > 0)
                sb.append(String.format(" | Contrast: %.2f:1", contrastRatio));
        }
        return sb.toString();
    }
}
