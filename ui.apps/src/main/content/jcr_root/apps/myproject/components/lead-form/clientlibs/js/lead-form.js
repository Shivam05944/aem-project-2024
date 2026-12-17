(function () {
  "use strict";

  async function fetchCsrfToken() {
    try {
      const res = await fetch("/libs/granite/csrf/token.json", { credentials: "same-origin" });
      if (!res.ok) return "";
      const data = await res.json();
      return data.token || "";
    } catch (e) {
      return "";
    }
  }

  function initLeadForm(root) {
    if (root.dataset.initialized === "true") return;
    root.dataset.initialized = "true";

    const form = root.querySelector(".cmp-leadform__form");
    const banner = root.querySelector(".cmp-leadform__banner");
    const submitBtn = root.querySelector(".cmp-leadform__submit");
    const endpoint = root.dataset.endpoint;

    function clearErrors() {
      banner.hidden = true;
      banner.className = "cmp-leadform__banner";
      banner.textContent = "";

      root.querySelectorAll("[data-error-for]").forEach((el) => {
        el.textContent = "";
      });
      root.querySelectorAll("[aria-invalid]").forEach((el) => {
        el.removeAttribute("aria-invalid");
      });
    }

    function showBanner(type, text) {
      banner.textContent = text;
      banner.className = `cmp-leadform__banner is-${type}`;
      banner.hidden = false;
    }

    function showFieldErrors(errors) {
      let firstInvalid = null;
      Object.entries(errors).forEach(([field, msg]) => {
        const errEl = root.querySelector(`[data-error-for="${field}"]`);
        const input = form.elements[field];
        if (errEl) errEl.textContent = msg;
        if (input) {
          input.setAttribute("aria-invalid", "true");
          if (!firstInvalid) firstInvalid = input;
        }
      });
      if (firstInvalid) firstInvalid.focus();
    }

    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      clearErrors();

      const payload = {
        fullName: form.elements.fullName.value.trim(),
        email: form.elements.email.value.trim(),
        company: form.elements.company.value.trim(),
        topic: form.elements.topic ? form.elements.topic.value : "",
        message: form.elements.message.value.trim(),
        consent: form.elements.consent.checked,
        website: form.elements.website.value
      };

      submitBtn.disabled = true;
      try {
        const csrfToken = await fetchCsrfToken();
        const headers = { "Content-Type": "application/json" };
        if (csrfToken) headers["CSRF-Token"] = csrfToken;

        const res = await fetch(endpoint, {
          method: "POST",
          credentials: "same-origin",
          headers,
          body: JSON.stringify(payload)
        });

        let data = {};
        try {
          data = await res.json();
        } catch (e) {
          data = {};
        }

        if (res.ok && data.success) {
          const refText = data.referenceId ? ` (Reference: ${data.referenceId})` : "";
          showBanner("success", `${data.message}${refText}`);
          form.reset();
        } else if (res.status === 400 && data.fieldErrors) {
          showFieldErrors(data.fieldErrors);
          showBanner("error", data.message || "Please review the highlighted fields.");
        } else {
          showBanner("error", data.message || "Unable to submit right now. Please try again.");
        }
      } catch (err) {
        showBanner("error", "Network error while submitting your inquiry.");
      } finally {
        submitBtn.disabled = false;
      }
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll('[data-cmp-is="lead-form"]').forEach(initLeadForm);
  });
})();