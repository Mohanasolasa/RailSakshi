import React, { useEffect, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowRight, Camera, Package, Upload } from 'lucide-react';
import { apiClient } from '../services/apiClient';
import { localMirror } from '../utils/localFallbackStore';

export function ProductEvidencePage() {
  const { incidentId } = useParams();
  const navigate = useNavigate();

  const [bundle, setBundle] = useState(null);
  const [productName, setProductName] = useState('');
  const [brand, setBrand] = useState('');
  const [packageSize, setPackageSize] = useState('');
  const [quantity, setQuantity] = useState('1');
  const [printedMrp, setPrintedMrp] = useState('');
  const [amountDemanded, setAmountDemanded] = useState('');
  const [amountPaid, setAmountPaid] = useState('');
  const [purchaseCompleted, setPurchaseCompleted] = useState(true);
  const [ocrText, setOcrText] = useState('');

  const [cameraActive, setCameraActive] = useState(false);
  const [cameraError, setCameraError] = useState('');
  const [statusMessage, setStatusMessage] = useState('');
  const [ocrMessage, setOcrMessage] = useState('');
  const [previewUrl, setPreviewUrl] = useState('');

  const videoRef = useRef(null);
  const streamRef = useRef(null);

  useEffect(() => {
    let cancelled = false;
    async function load() {
      try {
        const data = await apiClient.getIncidentBundle(incidentId);
        if (!cancelled && data) {
          setBundle(data);
          localMirror.saveBundle(incidentId, data);
          const inc = data.incident || {};
          setProductName(inc.productName || '');
          setBrand(inc.brand || '');
          setPackageSize(inc.packageSize || '');
          setQuantity(String(inc.quantity || 1));
          setPrintedMrp(inc.printedMrp != null ? String(inc.printedMrp) : '');
          setAmountDemanded(inc.amountDemanded != null ? String(inc.amountDemanded) : '');
          setAmountPaid(inc.amountPaid != null ? String(inc.amountPaid) : '');
          setPurchaseCompleted(inc.purchaseCompleted ?? true);
          const img = (data.evidences || []).find(
            (e) => e.evidenceType === 'PRODUCT_IMAGE' || e.evidenceType === 'RECEIPT_IMAGE'
          );
          if (img?.fileUrl) setPreviewUrl(img.fileUrl);
          if (img?.ocrRawText) setOcrText(img.ocrRawText);
        }
      } catch {
        const local = localMirror.getBundle(incidentId);
        if (!cancelled && local?.incident) {
          setBundle(local);
          setProductName(local.incident.productName || '');
          setBrand(local.incident.brand || '');
          setPackageSize(local.incident.packageSize || '');
          setQuantity(String(local.incident.quantity || 1));
          setPrintedMrp(local.incident.printedMrp != null ? String(local.incident.printedMrp) : '');
          setAmountDemanded(local.incident.amountDemanded != null ? String(local.incident.amountDemanded) : '');
          setAmountPaid(local.incident.amountPaid != null ? String(local.incident.amountPaid) : '');
          setPurchaseCompleted(local.incident.purchaseCompleted ?? true);
        }
      }
    }
    load();
    return () => {
      cancelled = true;
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((t) => t.stop());
      }
    };
  }, [incidentId]);

  async function processUploadedImage(file) {
    const localUrl = URL.createObjectURL(file);
    setPreviewUrl(localUrl);
    setStatusMessage('');
    setOcrMessage('');

    try {
      const saved = await apiClient.uploadEvidence({
        incidentId,
        evidenceType: 'PRODUCT_IMAGE',
        file,
        mimeType: file.type,
        ocrRawText: ocrText || null
      });
      if (saved?.fileUrl) setPreviewUrl(saved.fileUrl);
      setStatusMessage(`Product image saved (${(saved.fileSize / 1024).toFixed(1)} KB).`);
    } catch {
      setStatusMessage('Image previewed locally. Backend upload failed or offline.');
    }

    // Attempt optional server OCR if image is manageable; fail honestly if key unconfigured
    try {
      const base64 = await new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(String(reader.result || ''));
        reader.onerror = reject;
        reader.readAsDataURL(file);
      });
      const ocrRes = await apiClient.runOcr({ imageBase64: base64, evidenceType: 'PRODUCT_IMAGE' });
      if (ocrRes.rawText) setOcrText(ocrRes.rawText);
      if (ocrRes.productName && !productName) setProductName(ocrRes.productName);
      if (ocrRes.brand && !brand) setBrand(ocrRes.brand);
      if (ocrRes.packageSize && !packageSize) setPackageSize(ocrRes.packageSize);
      if (ocrRes.printedMrp != null && !printedMrp) setPrintedMrp(String(ocrRes.printedMrp));
      setOcrMessage('OCR extracted fields below. Review and correct before proceeding.');
    } catch (err) {
      setOcrMessage(err.message || 'Automated server OCR unavailable; enter printed MRP and product details manually.');
    }
  }

  async function handleStartCamera() {
    setCameraError('');
    if (!navigator.mediaDevices?.getUserMedia) {
      setCameraError('Camera capture is unavailable in this browser. Upload an image file instead.');
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } });
      streamRef.current = stream;
      setCameraActive(true);
      setTimeout(() => {
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
        }
      }, 50);
    } catch (err) {
      setCameraError(err?.message || 'Camera permission denied. Upload an existing product photo instead.');
    }
  }

  function handleStopCamera() {
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((t) => t.stop());
      streamRef.current = null;
    }
    setCameraActive(false);
  }

  function handleCaptureSnapshot() {
    const video = videoRef.current;
    if (!video) return;
    const canvas = document.createElement('canvas');
    canvas.width = video.videoWidth || 640;
    canvas.height = video.videoHeight || 480;
    const ctx = canvas.getContext('2d');
    ctx.drawImage(video, 0, 0, canvas.width, canvas.height);
    canvas.toBlob(
      (blob) => {
        if (blob) {
          const file = new File([blob], `product_${Date.now()}.jpg`, { type: 'image/jpeg' });
          handleStopCamera();
          processUploadedImage(file);
        }
      },
      'image/jpeg',
      0.9
    );
  }

  async function handleSaveAndAnalyze(e) {
    e.preventDefault();
    const patch = {
      productName: productName.trim() || null,
      brand: brand.trim() || null,
      packageSize: packageSize.trim() || null,
      quantity: Math.max(1, Number.parseInt(quantity, 10) || 1),
      printedMrp: printedMrp !== '' ? Number(printedMrp) : null,
      amountDemanded: amountDemanded !== '' ? Number(amountDemanded) : null,
      amountPaid: purchaseCompleted ? (amountPaid !== '' ? Number(amountPaid) : null) : 0,
      purchaseCompleted,
      status: 'EVIDENCE_COLLECTED'
    };

    try {
      await apiClient.updateIncident(incidentId, patch);
    } catch {
      const local = localMirror.getBundle(incidentId) || { incident: { id: incidentId }, evidences: [], transcripts: [] };
      localMirror.saveBundle(incidentId, {
        ...local,
        incident: { ...local.incident, ...patch }
      });
    }
    navigate(`/incidents/${incidentId}/analysis`);
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Product & Receipt Evidence</h1>
          <p className="page-subtitle">Upload or capture product photos and review transaction amounts.</p>
        </div>
        <span className="badge badge-amber">VERIFY ALL EXTRACTED VALUES</span>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">
            <Camera size={18} />
            Product / Receipt Photo
          </h2>
          <div className="btn-row">
            <label className="btn btn-secondary" style={{ cursor: 'pointer' }}>
              <Upload size={16} />
              Upload Image
              <input
                type="file"
                accept="image/*"
                style={{ display: 'none' }}
                onChange={(e) => {
                  const file = e.target.files?.[0];
                  if (file) processUploadedImage(file);
                }}
              />
            </label>
            {!cameraActive ? (
              <button type="button" className="btn btn-secondary" onClick={handleStartCamera}>
                <Camera size={16} />
                Capture via Camera
              </button>
            ) : (
              <button type="button" className="btn btn-danger" onClick={handleStopCamera}>
                Close Camera
              </button>
            )}
          </div>
        </div>

        {cameraError && (
          <div className="notice notice-amber" role="alert">
            <span>{cameraError}</span>
          </div>
        )}

        {cameraActive && (
          <div style={{ marginBottom: 14 }}>
            <video ref={videoRef} autoPlay playsInline style={{ width: '100%', maxHeight: 280, background: '#000' }} />
            <div className="btn-row" style={{ marginTop: 8 }}>
              <button type="button" className="btn btn-primary" onClick={handleCaptureSnapshot}>
                Capture Snapshot
              </button>
            </div>
          </div>
        )}

        {previewUrl && (
          <div style={{ marginBottom: 12 }}>
            <img src={previewUrl} alt="Uploaded product evidence" className="image-preview" />
          </div>
        )}

        {statusMessage && (
          <div className="notice notice-green">
            <span>{statusMessage}</span>
          </div>
        )}
        {ocrMessage && (
          <div className="notice notice-blue">
            <span>{ocrMessage}</span>
          </div>
        )}

        <div className="field-group">
          <label className="field-label" htmlFor="ocrRawText">OCR / Label Text (Editable for Verification)</label>
          <textarea
            id="ocrRawText"
            rows={2}
            className="field-textarea"
            value={ocrText}
            onChange={(e) => setOcrText(e.target.value)}
            placeholder="Optional label text, e.g. M.R.P. Rs. 15.00"
          />
        </div>
      </div>

      <form className="card" onSubmit={handleSaveAndAnalyze}>
        <div className="card-header">
          <h2 className="card-title">
            <Package size={18} />
            Product & Pricing Details
          </h2>
        </div>

        <div className="grid-2">
          <div className="field-group">
            <label className="field-label" htmlFor="productName">Product Name</label>
            <input
              id="productName"
              className="field-input"
              value={productName}
              onChange={(e) => setProductName(e.target.value)}
              placeholder="e.g. Rail Neer Packaged Drinking Water"
            />
          </div>
          <div className="field-group">
            <label className="field-label" htmlFor="brand">Brand</label>
            <input
              id="brand"
              className="field-input"
              value={brand}
              onChange={(e) => setBrand(e.target.value)}
              placeholder="e.g. Rail Neer"
            />
          </div>
        </div>

        <div className="grid-3">
          <div className="field-group">
            <label className="field-label" htmlFor="packageSize">Package Size</label>
            <input
              id="packageSize"
              className="field-input"
              value={packageSize}
              onChange={(e) => setPackageSize(e.target.value)}
              placeholder="e.g. 1L"
            />
          </div>
          <div className="field-group">
            <label className="field-label" htmlFor="quantity">Quantity</label>
            <input
              id="quantity"
              type="number"
              min="1"
              className="field-input tabular"
              value={quantity}
              onChange={(e) => setQuantity(e.target.value)}
            />
          </div>
          <div className="field-group">
            <label className="field-label" htmlFor="printedMrp">Printed MRP (Rs.)</label>
            <input
              id="printedMrp"
              type="number"
              min="0"
              step="0.5"
              className="field-input tabular"
              value={printedMrp}
              onChange={(e) => setPrintedMrp(e.target.value)}
              placeholder="e.g. 15"
            />
          </div>
        </div>

        <div className="grid-2">
          <div className="field-group">
            <label className="field-label" htmlFor="amountDemanded">Amount Demanded (Rs.)</label>
            <input
              id="amountDemanded"
              type="number"
              min="0"
              step="0.5"
              className="field-input tabular"
              value={amountDemanded}
              onChange={(e) => setAmountDemanded(e.target.value)}
              placeholder="e.g. 25"
            />
          </div>
          <div className="field-group">
            <label className="field-label" htmlFor="amountPaid">Amount Paid (Rs.)</label>
            <input
              id="amountPaid"
              type="number"
              min="0"
              step="0.5"
              disabled={!purchaseCompleted}
              className="field-input tabular"
              value={purchaseCompleted ? amountPaid : '0'}
              onChange={(e) => setAmountPaid(e.target.value)}
              placeholder="e.g. 25"
            />
          </div>
        </div>

        <div className="field-group">
          <label style={{ display: 'inline-flex', alignItems: 'center', gap: 8, cursor: 'pointer' }}>
            <input
              type="checkbox"
              checked={purchaseCompleted}
              onChange={(e) => setPurchaseCompleted(e.target.checked)}
            />
            <span>Purchase was completed (uncheck if you refused to purchase at the higher price)</span>
          </label>
        </div>

        <div className="btn-row">
          <button type="submit" className="btn btn-primary">
            Save & Run Evidence Analysis <ArrowRight size={17} />
          </button>
        </div>
      </form>
    </div>
  );
}
