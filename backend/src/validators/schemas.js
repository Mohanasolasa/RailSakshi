import { z } from 'zod';

export const journeySyncSchema = z.object({
  id: z.string().uuid(),
  journeyType: z.enum(['PNR', 'UTS', 'MANUAL']),
  identifier: z.string().min(4).max(20),
  trainNumber: z.string().max(16).optional().default(''),
  trainName: z.string().max(120).optional().default(''),
  source: z.string().max(64).optional().default(''),
  destination: z.string().max(64).optional().default(''),
  journeyDate: z.string().max(32).optional().default(''),
  status: z.enum(['ACTIVE', 'ARRIVAL_PENDING', 'COMPLETED', 'ARCHIVED']),
  isVerified: z.boolean().default(false),
  createdAt: z.number().int().nonnegative(),
  updatedAt: z.number().int().nonnegative()
});

export const incidentSyncSchema = z.object({
  id: z.string().uuid(),
  journeyId: z.string().uuid(),
  productName: z.string().max(140).nullable().optional(),
  brand: z.string().max(100).nullable().optional(),
  packageSize: z.string().max(60).nullable().optional(),
  quantity: z.number().int().min(1).max(500).default(1),
  printedMrp: z.number().nonnegative().max(100000).nullable().optional(),
  amountDemanded: z.number().nonnegative().max(100000).nullable().optional(),
  amountPaid: z.number().nonnegative().max(100000).nullable().optional(),
  purchaseCompleted: z.boolean().default(true),
  status: z.enum([
    'DRAFT',
    'RECORDING_VENDOR',
    'RECORDING_PASSENGER',
    'EVIDENCE_COLLECTED',
    'ANALYZED',
    'REPORT_APPROVED',
    'COMPLAINT_PREPARED'
  ]),
  complaintReference: z.string().max(80).nullable().optional(),
  createdAt: z.number().int().nonnegative(),
  updatedAt: z.number().int().nonnegative()
});

export const ocrRequestSchema = z.object({
  imageBase64: z.string().min(16).max(15_000_000),
  evidenceType: z.enum(['PRODUCT_IMAGE', 'RECEIPT_IMAGE', 'TICKET_IMAGE']).default('PRODUCT_IMAGE')
});

export const analyzeEvidenceRequestSchema = z.object({
  incidentId: z.string().uuid(),
  vendorTranscript: z.string().max(15000).nullable().optional(),
  passengerTranscript: z.string().max(15000).nullable().optional(),
  productOcrText: z.string().max(10000).nullable().optional(),
  receiptOcrText: z.string().max(10000).nullable().optional(),
  passengerProvidedDetails: z.object({
    productName: z.string().max(140).nullable().optional(),
    brand: z.string().max(100).nullable().optional(),
    packageSize: z.string().max(60).nullable().optional(),
    quantity: z.number().int().min(1).max(500).default(1),
    printedMrp: z.number().nonnegative().nullable().optional(),
    amountDemanded: z.number().nonnegative().nullable().optional(),
    amountPaid: z.number().nonnegative().nullable().optional(),
    purchaseCompleted: z.boolean().default(true)
  })
});

export const llmAnalysisOutputSchema = z.object({
  extractedData: z.object({
    productName: z.string().nullable().optional(),
    brand: z.string().nullable().optional(),
    packageSize: z.string().nullable().optional(),
    quantity: z.number().int().nullable().optional(),
    printedMrp: z.number().nullable().optional(),
    amountDemanded: z.number().nullable().optional(),
    amountPaid: z.number().nullable().optional(),
    purchaseCompleted: z.boolean().nullable().optional(),
    vendorStatements: z.array(z.string()).default([]),
    passengerClaims: z.array(z.string()).default([])
  }),
  contradictions: z.array(
    z.object({
      field: z.string(),
      sourceA: z.string(),
      valueA: z.string(),
      sourceB: z.string(),
      valueB: z.string(),
      description: z.string()
    })
  ).default([]),
  missingInformation: z.array(z.string()).default([]),
  findingsSummary: z.string().min(5),
  outcome: z.enum([
    'POTENTIAL_OVERCHARGING',
    'NO_APPARENT_DISCREPANCY',
    'INSUFFICIENT_EVIDENCE',
    'UNABLE_TO_VERIFY_PRICE'
  ])
});

export const reportSyncSchema = z.object({
  id: z.string().uuid(),
  incidentId: z.string().uuid(),
  complaintSummary: z.string().min(10).max(30000),
  helplineScript: z.string().min(10).max(15000),
  passengerApproved: z.boolean(),
  createdAt: z.number().int().nonnegative()
});

export const incidentPatchSchema = z.object({
  productName: z.string().max(140).nullable().optional(),
  brand: z.string().max(100).nullable().optional(),
  packageSize: z.string().max(60).nullable().optional(),
  quantity: z.number().int().min(1).max(500).optional(),
  printedMrp: z.number().nonnegative().max(100000).nullable().optional(),
  amountDemanded: z.number().nonnegative().max(100000).nullable().optional(),
  amountPaid: z.number().nonnegative().max(100000).nullable().optional(),
  purchaseCompleted: z.boolean().optional(),
  status: z.enum([
    'DRAFT',
    'RECORDING_VENDOR',
    'RECORDING_PASSENGER',
    'EVIDENCE_COLLECTED',
    'ANALYZED',
    'REPORT_APPROVED',
    'COMPLAINT_PREPARED'
  ]).optional(),
  complaintReference: z.string().max(80).nullable().optional()
});

export const transcriptUpsertSchema = z.object({
  id: z.string().uuid().optional(),
  incidentId: z.string().uuid(),
  evidenceId: z.string().uuid().nullable().optional(),
  transcriptType: z.enum(['VENDOR_CONVERSATION', 'PASSENGER_STATEMENT']),
  language: z.string().max(16).default('en'),
  originalText: z.string().max(15000).default(''),
  correctedText: z.string().max(15000).nullable().optional(),
  uncertaintyNote: z.string().max(500).nullable().optional()
});
