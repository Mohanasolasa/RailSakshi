# OCR Design

## On-Device OCR (`OcrProcessor`)
- Uses `com.google.mlkit:text-recognition:16.0.1` completely offline on Android.
- Supports CameraX captured JPEGs and gallery-selected images copied into app-private storage.
- Extracts raw text plus structured heuristic candidates:
  - **Printed MRP**: Regex matching `M.R.P.`, `Max. Retail Price`, `Rs.`, `₹`, `INR`.
  - **Package Size**: Regex matching `ml`, `l`, `ltr`, `litre`, `g`, `gm`, `kg`, `pcs`.
  - **Known Brands**: Matches common railway packaged brands (`Rail Neer`, `Bisleri`, `Kinley`, `Aquafina`, `IRCTC`, `Britannia`, `Parle`, `Amul`, `Haldiram`, `Lays`).
  - **Ticket Number**: Delegates raw ticket OCR text to `PnrUtsExtractor`.

## Mandatory Review Safeguard
- `SupportingEvidenceScreen` displays an `OCR EXTRACTED - REVIEW` badge and requires passenger verification before saving product/MRP values.
- Raw `ocrRawText` is preserved on `EvidenceEntity` independently of corrected `IncidentEntity` fields.
