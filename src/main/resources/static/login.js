const loginMessage = document.getElementById("loginMessage");
const loginSubmit = document.getElementById("loginSubmit");
const csrfToken = document.getElementById("csrfToken");

const params = new URLSearchParams(window.location.search);

if (params.has("error")) {
    loginMessage.textContent = "Incorrect email or password";
}

if (params.has("logout")) {
    loginMessage.textContent = "You have successfully logged out";
}

if (params.has("registered")) {
    loginMessage.textContent = "Registration successful. You can now log in";
}

async function loadCsrfToken() {
    try {
        const response = await fetch("/api/auth/csrf");

        if (!response.ok) {
            throw new Error("Failed to get CSRF token");
        }

        csrfToken.value = await response.text();
        loginSubmit.disabled = false;

    } catch (error) {
        loginMessage.textContent = "Could not prepare login. Please refresh the page";
    }
}

loadCsrfToken();