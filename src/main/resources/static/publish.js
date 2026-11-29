const publishForm = document.getElementById("publishForm");
const publishMessage = document.getElementById("publishMessage");
const publishTime = document.getElementById("publishTime");

async function getCsrfToken() {
    const response = await fetch("/api/auth/csrf");

    if (!response.ok) {
        throw new Error("Failed to get CSRF token");
    }

    return await response.text();
}

function updatePublishMinTime() {
    const now = new Date();
    const localTime = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
    publishTime.min = localTime.toISOString().slice(0, 16);
}

updatePublishMinTime();
publishTime.addEventListener("focus", updatePublishMinTime);

publishForm.addEventListener("submit", async function (event) {
    event.preventDefault();

    publishMessage.textContent = "";

    const trip = {
        departureCity: document.getElementById("publishDeparture").value,
        arrivalCity: document.getElementById("publishArrival").value,
        departureTime: publishTime.value,
        totalSeats: Number(document.getElementById("publishSeats").value),
        distanceKm: Number(document.getElementById("publishDistance").value),
        fuelConsumption: Number(document.getElementById("publishConsumption").value),
        fuelPrice: Number(document.getElementById("publishFuelPrice").value)
    };

    if (trip.departureCity === trip.arrivalCity) {
        publishMessage.textContent = "Departure and arrival cities must be different";
        return;
    }

    try {
        const csrfToken = await getCsrfToken();

        const response = await fetch("/api/trips", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "X-CSRF-TOKEN": csrfToken
            },
            body: JSON.stringify(trip)
        });

        if (!response.ok) {
            throw new Error(await response.text());
        }

        const tripId = await response.text();

        publishMessage.textContent = "Trip published successfully! ID: " + tripId;
        publishMessage.style.color = "#16734F";

        publishForm.reset();

    } catch (error) {
        publishMessage.textContent = "Failed to publish trip: " + error.message;
        publishMessage.style.color = "#dc2626";
    }
});

async function loadPublishUser() {
    try {
        const response = await fetch("/api/auth/me", {
            headers: {"Accept": "application/json"}
        });

        if (!response.ok || response.redirected) {
            return;
        }

        const user = await response.json();

        document.getElementById("username").textContent = user.name;
        document.getElementById("username").style.display = "inline";
        document.getElementById("logoutButton").style.display = "inline";

    } catch (error) {
        console.error("Failed to load user:", error);
    }
}

document.getElementById("logoutButton").addEventListener("click", async () => {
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

loadPublishUser();
