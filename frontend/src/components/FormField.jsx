import { cloneElement, useId } from 'react'

/** Label + kontrol + pesan galat, dengan atribut aria yang menghubungkan ketiganya. */
export default function FormField({ label, error, hint, children, required = false }) {
  const id = useId()
  const messageId = `${id}-msg`
  const control = cloneElement(children, {
    id,
    'aria-invalid': error ? 'true' : undefined,
    'aria-describedby': error || hint ? messageId : undefined,
  })
  return (
    <div className={`field${error ? ' field-error' : ''}`}>
      <label htmlFor={id}>
        {label}
        {required && <span className="required" aria-hidden="true"> *</span>}
      </label>
      {control}
      {error ? (
        <p className="field-message" id={messageId} role="alert">
          {error}
        </p>
      ) : (
        hint && (
          <p className="field-hint" id={messageId}>
            {hint}
          </p>
        )
      )}
    </div>
  )
}
