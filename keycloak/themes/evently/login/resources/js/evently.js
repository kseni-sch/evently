document.addEventListener("DOMContentLoaded", () => {
    const email = document.querySelector("#kc-form-login #username[autofocus]");
    if (email) {
        email.removeAttribute("autofocus");
        if (document.activeElement === email) {
            email.blur();
        }
    }
});
