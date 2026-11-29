import React, { useEffect, useRef, useState } from 'react';
import { AlertTriangle, Mic, RotateCcw, Square, Trash2 } from 'lucide-react';

function formatTimer(seconds) {
  const mins = String(Math.floor(seconds / 60)).padStart(2, '0');
  const secs = String(seconds % 60).padStart(2, '0');
  return `${mins}:${secs}`;
}

export function AudioRecorderPanel({
  title,
  instruction,
  savedAudioUrl,
  savedFileSize,
  onRecordingComplete,
  onDeleteSaved
}) {
  const [status, setStatus] = useState('idle'); // idle | requesting | recording | error
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const [errorMessage, setErrorMessage] = useState('');
  const [localBlobUrl, setLocalBlobUrl] = useState(null);
  const [localBlobSize, setLocalBlobSize] = useState(0);

  const recorderRef = useRef(null);
  const streamRef = useRef(null);
  const timerRef = useRef(null);
  const chunksRef = useRef([]);

  const browserSupported =
    typeof navigator !== 'undefined' &&
    Boolean(navigator.mediaDevices?.getUserMedia) &&
    typeof window !== 'undefined' &&
    typeof window.MediaRecorder !== 'undefined';

  useEffect(() => {
    return () => {
      if (timerRef.current) clearInterval(timerRef.current);
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((t) => t.stop());
      }
      if (localBlobUrl) {
        URL.revokeObjectURL(localBlobUrl);
      }
    };
  }, [localBlobUrl]);

  async function handleStart() {
    setErrorMessage('');
    if (!browserSupported) {
      setStatus('error');
      setErrorMessage(
        'Audio recording via MediaRecorder is unavailable in this browser or context (HTTPS or localhost is required). Use manual text entry below.'
      );
      return;
    }

    setStatus('requesting');
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      streamRef.current = stream;
      chunksRef.current = [];

      const mimeType = window.MediaRecorder.isTypeSupported('audio/webm')
        ? 'audio/webm'
        : window.MediaRecorder.isTypeSupported('audio/mp4')
          ? 'audio/mp4'
          : '';

      const recorder = mimeType
        ? new window.MediaRecorder(stream, { mimeType })
        : new window.MediaRecorder(stream);

      recorder.ondataavailable = (event) => {
        if (event.data && event.data.size > 0) {
          chunksRef.current.push(event.data);
        }
      };

      recorder.onstop = () => {
        if (timerRef.current) clearInterval(timerRef.current);
        stream.getTracks().forEach((t) => t.stop());
        const resolvedMime = recorder.mimeType || mimeType || 'audio/webm';
        const blob = new Blob(chunksRef.current, { type: resolvedMime });

        if (localBlobUrl) URL.revokeObjectURL(localBlobUrl);
        const objectUrl = URL.createObjectURL(blob);
        setLocalBlobUrl(objectUrl);
        setLocalBlobSize(blob.size);
        setStatus('idle');

        if (onRecordingComplete) {
          const ext = resolvedMime.includes('mp4') ? 'm4a' : 'webm';
          const file = new File([blob], `recording_${Date.now()}.${ext}`, { type: resolvedMime });
          onRecordingComplete(file, objectUrl);
        }
      };

      recorder.onerror = () => {
        setStatus('error');
        setErrorMessage('Recording interrupted by browser audio device error.');
      };

      recorderRef.current = recorder;
      recorder.start(250);
      setElapsedSeconds(0);
      setStatus('recording');
      timerRef.current = setInterval(() => {
        setElapsedSeconds((prev) => prev + 1);
      }, 1000);
    } catch (err) {
      setStatus('error');
      if (err?.name === 'NotAllowedError' || err?.name === 'PermissionDeniedError') {
        setErrorMessage('Microphone permission denied. Allow microphone access in browser settings or use manual transcript entry.');
      } else {
        setErrorMessage(err?.message || 'Unable to access microphone.');
      }
    }
  }

  function handleStop() {
    if (recorderRef.current && recorderRef.current.state !== 'inactive') {
      recorderRef.current.stop();
    }
  }

  function handleDiscard() {
    if (localBlobUrl) {
      URL.revokeObjectURL(localBlobUrl);
      setLocalBlobUrl(null);
      setLocalBlobSize(0);
    }
    setElapsedSeconds(0);
    setErrorMessage('');
    setStatus('idle');
    if (onDeleteSaved) {
      onDeleteSaved();
    }
  }

  const activePlaybackUrl = localBlobUrl || savedAudioUrl;
  const displayBytes = localBlobSize || savedFileSize || 0;

  return (
    <div className={`recording-panel${status === 'recording' ? ' active' : ''}`}>
      <div className="card-header">
        <h3 className="card-title">
          <Mic size={18} aria-hidden="true" />
          {title}
        </h3>
        {status === 'recording' ? (
          <span className="badge badge-red" role="status" aria-live="polite">
            RECORDING IN PROGRESS
          </span>
        ) : activePlaybackUrl ? (
          <span className="badge badge-green">ORIGINAL AUDIO PRESERVED</span>
        ) : (
          <span className="badge badge-neutral">READY</span>
        )}
      </div>

      <p style={{ marginTop: 0, color: 'var(--rs-ink-secondary)', fontSize: '0.9rem' }}>
        {instruction}
      </p>

      {!browserSupported && (
        <div className="notice notice-amber" role="alert">
          <AlertTriangle size={18} />
          <span>Browser MediaRecorder or microphone API is unavailable in this environment. You may still enter transcripts manually.</span>
        </div>
      )}

      {errorMessage && (
        <div className="notice notice-red" role="alert">
          <AlertTriangle size={18} />
          <span>{errorMessage}</span>
        </div>
      )}

      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12 }}>
        <div className={`timer-display${status === 'recording' ? ' active' : ''}`}>
          {formatTimer(elapsedSeconds)}
        </div>

        <div className="btn-row">
          {status !== 'recording' ? (
            <button
              type="button"
              className="btn btn-record"
              onClick={handleStart}
              disabled={status === 'requesting'}
            >
              <Mic size={17} />
              {activePlaybackUrl ? 'Re-record (Retry)' : 'Start Recording'}
            </button>
          ) : (
            <button type="button" className="btn btn-primary" onClick={handleStop}>
              <Square size={17} />
              Stop and Save Recording
            </button>
          )}

          {activePlaybackUrl && status !== 'recording' && (
            <button type="button" className="btn btn-danger" onClick={handleDiscard}>
              <Trash2 size={17} />
              Delete Recording
            </button>
          )}

          {status === 'error' && (
            <button type="button" className="btn btn-secondary" onClick={handleStart}>
              <RotateCcw size={17} />
              Retry Microphone
            </button>
          )}
        </div>
      </div>

      {activePlaybackUrl && (
        <div style={{ marginTop: 14 }}>
          <div style={{ fontSize: '0.82rem', color: 'var(--rs-ink-secondary)' }}>
            Preserved Audio Playback {displayBytes > 0 ? `(${(displayBytes / 1024).toFixed(1)} KB)` : ''}
          </div>
          <audio className="audio-player" controls src={activePlaybackUrl} />
        </div>
      )}
    </div>
  );
}
