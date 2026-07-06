import { memo } from "react";
import styles from "./LoginPage.module.css";

type LoginFieldProps = {
  id: string;
  label: string;
  type?: "text" | "password";
  name: string;
  value: string;
  autoComplete: string;
  placeholder: string;
  error?: string;
  onChange: (value: string) => void;
};

export const LoginField = memo(function LoginField({
  id,
  label,
  type = "text",
  name,
  value,
  autoComplete,
  placeholder,
  error,
  onChange,
}: LoginFieldProps) {
  const errorId = error ? `${id}-error` : undefined;

  return (
    <div className={styles.field}>
      <label className={styles.label} htmlFor={id}>
        {label}
      </label>
      <input
        id={id}
        className={`${styles.input} ${error ? styles.inputError : ""}`}
        type={type}
        name={name}
        value={value}
        autoComplete={autoComplete}
        placeholder={placeholder}
        spellCheck={false}
        aria-invalid={Boolean(error)}
        aria-describedby={errorId}
        onChange={(event) => onChange(event.target.value)}
      />
      {error ? (
        <p id={errorId} className={styles.fieldError} role="alert">
          {error}
        </p>
      ) : null}
    </div>
  );
});
