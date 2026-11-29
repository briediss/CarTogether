const myTripsResults = document.getElementById("myTripsResults");
const myTripsMessage = document.getElementById("myTripsMessage");
const username = document.getElementById("username");
const logoutButton = document.getElementById("logoutButton");

async function getCsrfToken() {
    const response = await fetch("/api/auth/csrf");

    if (!response.ok) {
        throw new Error("Failed to get CSRF token");
    }

    return await response.text();
}

async function loadMyTrips() {
    myTripsResults.replaceChildren();
    myTripsMessage.textContent = "";

    try {
        const response = await fetch("/api/trips/mine");

        if (!response.ok) {
            throw new Error(await response.text());
        }

        const trips = await response.json();

        if (trips.length === 0) {
            myTripsResults.textContent = "You haven't published any trips yet.";
            return;
        }

        trips.forEach(trip => {
            const card = document.createElement("div");
            card.className = "my-trip-card";

            const details = document.createElement("div");

            const title = document.createElement("h3");
            title.textContent = trip.departureCity + " → " + trip.arrivalCity;

            const date = document.createElement("p");
            date.textContent = "Departure: " + trip.departureTime.replace("T", " ").substring(0, 16);

            const seats = document.createElement("p");
            seats.textContent = "Available seats: " + trip.availableSeats;

            const tripId = document.createElement("p");
            tripId.textContent = "Trip #" + trip.id;

            details.append(title, date, seats, tripId);

            const actions = document.createElement("div");
            actions.className = "my-trip-actions";

            const price = document.createElement("strong");
            price.textContent = Number(trip.pricePerPerson).toFixed(2) + " €";

            const status = document.createElement("span");
            status.className = "my-trip-status";

            if (trip.cancelled) {
                status.textContent = "Cancelled";
                status.classList.add("trip-cancelled");
            } else {
                status.textContent = "Active";
                status.classList.add("trip-active");

                const cancelButton = document.createElement("button");
                cancelButton.textContent = "Cancel Trip";
                cancelButton.className = "cancel-trip-button";

                cancelButton.addEventListener("click", function () {
                    cancelTrip(trip.id, cancelButton);
                });

                actions.appendChild(cancelButton);
            }

            actions.prepend(price, status);
            card.append(details, actions);
            myTripsResults.appendChild(card);
        });

    } catch (error) {
        myTripsMessage.textContent = "Failed to load trips: " + error.message;
        myTripsMessage.style.color = "#dc2626";
    }
}

async function cancelTrip(tripId, button) {

    if (!confirm("Are you sure you want to cancel this trip? All passenger bookings will also be cancelled.")) {
        return;
    }

    button.disabled = true;

    try {
        const csrfToken = await getCsrfToken();

        const response = await fetch("/api/trips/" + tripId + "/cancel", {
            method: "PATCH",
            headers: {
                "X-CSRF-TOKEN": csrfToken
            }
        });

        if (!response.ok) {
            throw new Error(await response.text());
        }

        await loadMyTrips();

        myTripsMessage.textContent = "Trip cancelled successfully!";
        myTripsMessage.style.color = "#16734F";

    } catch (error) {
        myTripsMessage.textContent = "Failed to cancel trip: " + error.message;
        myTripsMessage.style.color = "#dc2626";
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
            headers: {
                "X-CSRF-TOKEN": csrfToken
            }
        });

        if (!response.ok) {
            throw new Error("Logout failed");
        }

        window.location.href = "/login.html?logout";

    } catch (error) {
        console.error("Logout error:", error);
    }
});

loadCurrentUser();
loadMyTrips();
