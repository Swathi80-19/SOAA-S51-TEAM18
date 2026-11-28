import { useEffect, useRef, useId } from 'react';

export default function ConfirmationDialog({ open, title, children, onClose, onConfirm, confirmLabel, busy = false, danger = false, error }) {
  const dialog = useRef(null);
  const safeButton = useRef(null);
  const titleId = useId();
  const descriptionId = useId();
  useEffect(() => {
    const element = dialog.current;
    if (!open) return;
    const previousFocus = document.activeElement;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    if (!element.open) element.showModal();
    safeButton.current?.focus();
    return () => { element.close(); document.body.style.overflow = previousOverflow; if (previousFocus?.isConnected) previousFocus.focus(); };
  }, [open]);

  return <dialog ref={dialog} className="confirmation-dialog" aria-labelledby={titleId} aria-describedby={descriptionId}
    onCancel={(event) => { event.preventDefault(); if (!busy) onClose(); }}>
    <h2 id={titleId}>{title}</h2>
    <div id={descriptionId} className="dialog-description">{children}</div>
    {error && <div className="form-alert" role="alert">{error}</div>}
    <div className="dialog-actions">
      <button ref={safeButton} className="button button--outline" onClick={onClose} disabled={busy}>Keep working</button>
      <button className={`button ${danger ? 'button--danger' : 'button--dark'}`} onClick={onConfirm} disabled={busy}>
        {busy ? <><span className="spinner spinner--small" /> Working…</> : confirmLabel}
      </button>
    </div>
  </dialog>;
}
