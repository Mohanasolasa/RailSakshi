# Evidence Intelligence Engine

Implemented in `com.railsakshi.app.domain.usecase.EvidenceIntelligenceEngine` (Android) and mirrored in `backend/src/services/evidenceIntelligenceService.js` (Node.js).

## Processing Pipeline
1. **Structured Extraction**: Parses currency amounts (`₹`, `Rs.`, `INR`, `rupees`), product names, quantities, printed MRP, amount demanded, amount paid, and purchase completion status from transcripts, OCR, and form inputs.
2. **Evidence Reconciliation**: Compares vendor transcript, passenger statement, OCR fields, and passenger form entries without merging raw sources.
3. **Contradiction Detection**: Flags discrepancies across `printedMrp` (entered vs OCR), `amountDemanded` (vendor transcript vs passenger claim), `purchaseStatus` (refused vs non-zero paid), and `productName` (entered vs OCR).
4. **Missing Information Detection**: Reports missing vendor audio, passenger audio, product name, demanded amount, or product/receipt photo.
5. **Price Verification (`PriceVerificationService`)**:
   - Priority 1: Printed MRP on packaged product (`VERIFIED_MRP`).
   - Priority 2: Documented static IRCTC menu tariff (`VERIFIED_RAILWAY_TARIFF`, referencing `https://menurates.irctc.co.in/`).
   - Otherwise: `UNVERIFIED` with exact message `"Price could not be independently verified."`.
6. **Non-Judgmental Findings**: Produces one of `POTENTIAL_OVERCHARGING`, `NO_APPARENT_DISCREPANCY`, `INSUFFICIENT_EVIDENCE`, or `UNABLE_TO_VERIFY_PRICE` without declaring guilt or generating misleading confidence scores.
7. **Passenger Review**: Requires explicit passenger confirmation before report generation and approval.
