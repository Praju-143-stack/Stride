import { authService } from "../services/auth-service.js";
import {
    applyBackendValidationErrors,
    clearAlert,
    initSharedLayout,
    setButtonLoading,
    setFieldError,
    showAlert
} from "../ui/layout.js";

const form = document.getElementById("loginForm");
const alertBox = document.getElementById("loginAlert");
const submitBtn = document.getElementById("loginSubmitBtn");

initSharedLayout();

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearAlert(alertBox);

    const email = document.getElementById("loginEmail").value.trim();
    const password = document.getElementById("loginPassword").value;

    let valid = true;
    if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        setFieldError("loginEmail", "Enter a valid email address.");
        valid = false;
    } else {
        setFieldError("loginEmail", "");
    }

    if (!password || password.length < 6) {
        setFieldError("loginPassword", "Password must be at least 6 characters.");
        valid = false;
    } else {
        setFieldError("loginPassword", "");
    }

    if (!valid) return;

    setButtonLoading(submitBtn, true, "Signing In...", "Sign In");
    try {
        const auth = await authService.login({ email, password });
        showAlert(alertBox, "success", `Welcome back, ${auth.user?.fullName || email}! Redirecting...`);

        const nextParam = new URLSearchParams(window.location.search).get("next");
        const fallback = auth.user?.role === "ADMIN" ? "admin.html" : "dashboard.html";
        const target = nextParam && !nextParam.startsWith("http") ? nextParam : fallback;

        window.setTimeout(() => {
            window.location.href = target;
        }, 450);
    } catch (error) {
        applyBackendValidationErrors(error.validationErrors, {
            email: "loginEmail",
            password: "loginPassword"
        });
        showAlert(alertBox, "error", error.message);
    } finally {
        setButtonLoading(submitBtn, false, "Signing In...", "Sign In");
    }
});
