import { useCallback, useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import { loginRequest } from "../lib/auth";
import { debounce } from "../lib/debounce";
import { hasFieldErrors, validateLoginForm } from "../lib/validation";
import type { AuthUser, FieldErrors } from "../types/auth";

const SUBMIT_DEBOUNCE_MS = 400;

type UseLoginFormOptions = {
  onSuccess: (user: AuthUser) => void;
};

export function useLoginForm({ onSuccess }: UseLoginFormOptions) {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [formError, setFormError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const inFlightRef = useRef(false);

  const submitLogin = useCallback(async () => {
    if (inFlightRef.current) {
      return;
    }

    const nextErrors = validateLoginForm(username, password);
    setFieldErrors(nextErrors);
    setFormError("");

    if (hasFieldErrors(nextErrors)) {
      return;
    }

    inFlightRef.current = true;
    setSubmitting(true);

    try {
      const user = await loginRequest(username.trim(), password);
      setPassword("");
      onSuccess(user);
    } catch (error) {
      const message = error instanceof Error ? error.message : "登录失败，请稍后重试";
      setFormError(message);
    } finally {
      inFlightRef.current = false;
      setSubmitting(false);
    }
  }, [username, password, onSuccess]);

  const debouncedSubmit = useMemo(
    () => debounce(() => {
      void submitLogin();
    }, SUBMIT_DEBOUNCE_MS),
    [submitLogin],
  );

  useEffect(() => () => debouncedSubmit.cancel(), [debouncedSubmit]);

  const handleSubmit = useCallback(
    (event: FormEvent<HTMLFormElement>) => {
      event.preventDefault();
      debouncedSubmit();
    },
    [debouncedSubmit],
  );

  const updateUsername = useCallback((value: string) => {
    setUsername(value);
    setFieldErrors((current) => (current.username ? { ...current, username: undefined } : current));
    setFormError("");
  }, []);

  const updatePassword = useCallback((value: string) => {
    setPassword(value);
    setFieldErrors((current) => (current.password ? { ...current, password: undefined } : current));
    setFormError("");
  }, []);

  return {
    username,
    password,
    fieldErrors,
    formError,
    submitting,
    handleSubmit,
    updateUsername,
    updatePassword,
  };
}
