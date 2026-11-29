const bookingResults = document.getElementById("bookingResults");
const bookingMessage = document.getElementById("bookingMessage");
const refreshBookings = document.getElementById("refreshBookings");
const username = document.getElementById("username");
const logoutButton = document.getElementById("logoutButton");

async function getCsrfToken() {
    const response = await fetch("/api/auth/csrf");

    if (!response.ok) {
        throw new Error("Failed to get CSRF token");
    }

    return await response.text();
}

async function loadBookings() {
    bookingResults.replaceChildren();
    bookingMessage.textContent = "";

    try {
        const response = await fetch("/api/bookings");

        if (!response.ok) {
            throw new Error(await response.text());
        }

        const bookings = await response.json();
        displayBookings(bookings);

    } catch (error) {
        bookingMessage.textContent = error.message;
        bookingMessage.style.color = "#dc2626";
    }
}

function displayBookings(bookings) {
    bookingResults.replaceChildren();

    if (bookings.length === 0) {
        const empty = document.createElement("p");
        empty.className = "empty-message";
        empty.textContent = "No bookings found.";
        bookingResults.appendChild(empty);
        return;
    }

    bookings.forEach(function (booking) {
        const card = document.createElement("div");
        card.className = "booking-card";

        const details = document.createElement("div");

        const title = document.createElement("h3");
        title.textContent = booking.trip.departureCity + " → " + booking.trip.arrivalCity;

        const driver = document.createElement("p");
        driver.textContent = "Driver: " + booking.trip.driverName;

        const date = document.createElement("p");
        date.textContent = "Departure: " + booking.trip.departureTime.replace("T", " ").substring(0, 16);

        const number = document.createElement("p");
        number.textContent = "Booking #" + booking.id;

        details.append(title, driver, date, number);

        const actions = document.createElement("div");

        actions.className = "booking-actions";

        const status = document.createElement("span");
        status.className = "booking-status";

        if (booking.cancelled) {
            status.textContent = "Cancelled";
            status.classList.add("status-cancelled");
        } else {
            status.textContent = "Active";
            status.classList.add("status-active");
        }

        actions.appendChild(status);

        if (!booking.cancelled) {
            const cancelButton = document.createElement("button");
            cancelButton.className = "cancel-button";
            cancelButton.textContent = "Cancel Booking";

            cancelButton.addEventListener("click", function () {
                cancelBooking(booking.id, cancelButton);
            });

            actions.appendChild(cancelButton);
        }

        card.append(details, actions);
        bookingResults.appendChild(card);
    });
}

async function cancelBooking(bookingId, button) {
    if (!confirm("Are you sure you want to cancel this booking?")) {
        return;
    }

    button.disabled = true;

    try {
        const csrfToken = await getCsrfToken();

        const response = await fetch("/api/bookings/" + bookingId + "/cancel", {
            method: "PATCH",
            headers: {
                "X-CSRF-TOKEN": csrfToken
            }
        });

        if (!response.ok) {
            throw new Error(await response.text());
        }

        await loadBookings();

        bookingMessage.textContent = "Booking cancelled successfully!";
        bookingMessage.style.color = "#16734F";

    } catch (error) {
        bookingMessage.textContent = error.message;
        bookingMessage.style.color = "#dc2626";
        button.disabled = false;
    }
}

async function loadCurrentUser() {
    try {
        const response = await fetch("/api/auth/me");

        if (!response.ok || response.redirected) {
            return;
        }

        const user = await response.json();
        username.textContent = user.name;

    } catch (error) {
        console.error("Failed to load user:", error);
    }
}

logoutButton.addEventListener("click", async function () {
    try {
        const csrfToken = await getCsrfToken();

        const response = await fetch("/logout", {
            method: "POST",
            headers: {"X-CSRF-TOKEN": csrfToken}
        });

        if (!response.ok) {
            throw new Error("Logout failed");
        }

        window.location.href = "/login.html?logout";

    } catch (error) {
        console.error("Logout error:", error);
    }
});

refreshBookings.addEventListener("click", loadBookings);

async function initializeBookings() {
    await loadCurrentUser();
    await loadBookings();
}

initializeBookings();
