export default function FormField({ name, label, error, hint, children, className = '' }) {
  return <div className={`form-field ${className}`}>
    <label htmlFor={name}>{label}</label>
    {children}
    {hint && <p className="field-hint" id={`${name}-hint`}>{hint}</p>}
    <p className="field-error" id={`${name}-error`}>{error || '\u00a0'}</p>
  </div>;
}
