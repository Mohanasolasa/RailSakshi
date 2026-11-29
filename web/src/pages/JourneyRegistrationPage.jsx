import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AlertTriangle, CheckCircle2, Train } from 'lucide-react';
import { apiClient } from '../services/apiClient';
import { localMirror } from '../utils/localFallbackStore';

export function validateIdentifier(journeyType, rawValue) {
  const clean = String(rawValue || '').trim().toUpperCase().replace(/\s+/g, '');
  if (!clean) return 'Enter your ticket identifier.';
  if (journeyType === 'PNR' && !/^\d{10}$/.test(clean)) {
    return 'PNR must be exactly 10 digits. RailSakshi never guesses missing digits.';
  }
  if (journeyType === 'UTS' && (!/^[A-Z0-9]{8,12}$/.test(clean) || !/\d/.test(clean))) {
    return 'UTS ticket number must be 8 to 12 alphanumeric characters containing digits.';
  }
  if (journeyType === 'MANUAL' && clean.length < 4) {
    return 'Manual journey reference must be at least 4 characters.';
  }
  return '';
}

export function JourneyRegistrationPage() {
  const navigate = useNavigate();
  const [journeyType, setJourneyType] = useState('PNR');
  const [identifier, setIdentifier] = useState('');
  const [trainNumber, setTrainNumber] = useState('');
  const [trainName, setTrainName] = useState('');
  const [source, setSource] = useState('');
  const [destination, setDestination] = useState('');
  const [journeyDate, setJourneyDate] = useState(new Date().toISOString().slice(0, 10));
  const [validationError, setValidationError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    const err = validateIdentifier(journeyType, identifier);
    if (err) {
      setValidationError(err);
      return;
    }

    setValidationError('');
    setSubmitting(true);
    const now = Date.now();
    const journey = {
      id: crypto.randomUUID(),
      journeyType,
      identifier: identifier.trim().toUpperCase().replace(/\s+/g, ''),
      trainNumber: trainNumber.trim(),
      trainName: trainName.trim(),
      source: source.trim().toUpperCase(),
      destination: destination.trim().toUpperCase(),
      journeyDate,
      status: 'ACTIVE',
      // Authorised railway PNR API is unavailable; all manual entries are marked unverified.
      isVerified: false,
      createdAt: now,
      updatedAt: now
    };

    try {
      await apiClient.createJourney(journey);
    } catch {
      // Save locally even if backend is unreachable
    }
    localMirror.saveJourney(journey);
    setSubmitting(false);
    navigate('/');
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Register Journey</h1>
          <p className="page-subtitle">Enter your PNR, UTS, or train journey reference manually.</p>
        </div>
        <span className="badge badge-amber">UNVERIFIED MANUAL ENTRY</span>
      </div>

      <div className="notice notice-amber">
        <AlertTriangle size={18} />
        <span>
          Live Indian Railways / IRCTC PNR lookup is unavailable without authorised partner credentials. Manually entered journey details are saved clearly marked as unverified.
        </span>
      </div>

      <form className="card" onSubmit={handleSubmit} noValidate>
        <div className="card-header">
          <h2 className="card-title">
            <Train size={18} />
            Ticket & Train Information
          </h2>
        </div>

        <div className="field-group">
          <label className="field-label" htmlFor="journeyType">Ticket Category</label>
          <select
            id="journeyType"
            className="field-select"
            value={journeyType}
            onChange={(e) => {
              setJourneyType(e.target.value);
              setValidationError('');
            }}
          >
            <option value="PNR">PNR (10-digit reserved ticket)</option>
            <option value="UTS">UTS (8-12 char unreserved ticket)</option>
            <option value="MANUAL">Manual Reference</option>
          </select>
        </div>

        <div className="field-group">
          <label className="field-label" htmlFor="identifier">
            {journeyType === 'PNR' ? 'PNR Number (10 digits)' : journeyType === 'UTS' ? 'UTS Ticket Number' : 'Journey Reference'}
          </label>
          <input
            id="identifier"
            className="field-input tabular"
            value={identifier}
            onChange={(e) => {
              setIdentifier(e.target.value);
              setValidationError('');
            }}
            placeholder={journeyType === 'PNR' ? 'e.g. 1123456789' : 'e.g. UTS12345678'}
          />
        </div>

        {validationError && (
          <div className="notice notice-red" role="alert">
            <span>{validationError}</span>
          </div>
        )}

        <div className="grid-2">
          <div className="field-group">
            <label className="field-label" htmlFor="trainNumber">Train Number</label>
            <input
              id="trainNumber"
              className="field-input tabular"
              value={trainNumber}
              onChange={(e) => setTrainNumber(e.target.value)}
              placeholder="e.g. 12951"
            />
          </div>
          <div className="field-group">
            <label className="field-label" htmlFor="journeyDate">Journey Date</label>
            <input
              id="journeyDate"
              type="date"
              className="field-input tabular"
              value={journeyDate}
              onChange={(e) => setJourneyDate(e.target.value)}
            />
          </div>
        </div>

        <div className="field-group">
          <label className="field-label" htmlFor="trainName">Train Name</label>
          <input
            id="trainName"
            className="field-input"
            value={trainName}
            onChange={(e) => setTrainName(e.target.value)}
            placeholder="e.g. Mumbai Central - New Delhi Rajdhani Express"
          />
        </div>

        <div className="grid-2">
          <div className="field-group">
            <label className="field-label" htmlFor="source">Source Station</label>
            <input
              id="source"
              className="field-input"
              value={source}
              onChange={(e) => setSource(e.target.value)}
              placeholder="e.g. MMCT"
            />
          </div>
          <div className="field-group">
            <label className="field-label" htmlFor="destination">Destination Station</label>
            <input
              id="destination"
              className="field-input"
              value={destination}
              onChange={(e) => setDestination(e.target.value)}
              placeholder="e.g. NDLS"
            />
          </div>
        </div>

        <div className="btn-row">
          <button type="submit" className="btn btn-primary" disabled={submitting}>
            <CheckCircle2 size={17} />
            {submitting ? 'Saving Journey...' : 'Confirm and Save Journey'}
          </button>
          <button type="button" className="btn btn-secondary" onClick={() => navigate('/')}>
            Cancel
          </button>
        </div>
      </form>
    </div>
  );
}
