import { authService } from "../services/auth-service.js";
import {
    applyBackendValidationErrors,
    clearAlert,
    initSharedLayout,
    setButtonLoading,
    setFieldError,
    showAlert
} from "../ui/layout.js";

const form = document.getElementById("registerForm");
const alertBox = document.getElementById("registerAlert");
const submitBtn = document.getElementById("registerSubmitBtn");

initSharedLayout();

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearAlert(alertBox);

    const fullName = document.getElementById("regFullName").value.trim();
    const city = document.getElementById("regCity").value.trim();
    const email = document.getElementById("regEmail").value.trim();
    const password = document.getElementById("regPassword").value;
    const confirmPassword = document.getElementById("regConfirmPassword").value;

    let valid = true;

    if (fullName.length < 2) {
        setFieldError("regFullName", "Full name must be at least 2 characters.");
        valid = false;
    } else {
        setFieldError("regFullName", "");
    }

    if (city.length < 2) {
        setFieldError("regCity", "Enter your city.");
        valid = false;
    } else {
        setFieldError("regCity", "");
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        setFieldError("regEmail", "Enter a valid email address.");
        valid = false;
    } else {
        setFieldError("regEmail", "");
    }

    if (password.length < 8) {
        setFieldError("regPassword", "Password must be at least 8 characters.");
        valid = false;
    } else {
        setFieldError("regPassword", "");
    }

    if (confirmPassword !== password || !confirmPassword) {
        setFieldError("regConfirmPassword", "Passwords do not match.");
        valid = false;
    } else {
        setFieldError("regConfirmPassword", "");
    }

    if (!valid) return;

    setButtonLoading(submitBtn, true, "Creating Account...", "Create Account");
    try {
        const auth = await authService.register({ fullName, city, email, password });
        showAlert(
            alertBox,
            "success",
            `Account created for ${auth.user?.fullName || fullName}! Redirecting to your dashboard...`
        );
        window.setTimeout(() => {
            window.location.href = "dashboard.html";
        }, 550);
    } catch (error) {
        applyBackendValidationErrors(error.validationErrors, {
            fullName: "regFullName",
            city: "regCity",
            email: "regEmail",
            password: "regPassword"
        });
        showAlert(alertBox, "error", error.message);
    } finally {
        setButtonLoading(submitBtn, false, "Creating Account...", "Create Account");
    }
});
