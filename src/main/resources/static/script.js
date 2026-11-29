const searchForm = document.getElementById('searchForm');
const tripResults = document.getElementById('tripResults');
const message = document.getElementById('message');
const resultsCount = document.getElementById('resultsCount');
const departureTimeInput = document.getElementById('departureTime');
const pickupLocation = document.getElementById("pickupLocation");
const dropoffLocation = document.getElementById("dropoffLocation");
const loginButton = document.getElementById("loginButton");
const username = document.getElementById("username");
const logoutButton = document.getElementById("logoutButton");

const tomorrow = new Date();
tomorrow.setDate(tomorrow.getDate() + 1);
tomorrow.setHours(15, 10, 0, 0);

const year = tomorrow.getFullYear();
const month = String(tomorrow.getMonth() + 1).padStart(2, "0");
const day = String(tomorrow.getDate()).padStart(2, "0");

departureTimeInput.value = `${year}-${month}-${day}T15:10`;

searchForm.addEventListener('submit', function (event) {
    event.preventDefault();
    searchTrips();
});

function showMessage(text, success) {

    message.textContent = text;
    message.className = success ? "message-success" : "message-error";
}

async function searchTrips() {

    message.textContent = "";
    message.className = "";
    tripResults.innerHTML = "";

    const departureCity = document.getElementById("departureCity").value;
    const arrivalCity = document.getElementById("arrivalCity").value;
    const departureTime = departureTimeInput.value;

    const params = new URLSearchParams({
        departureCity: departureCity,
        arrivalCity: arrivalCity,
        departureTime: departureTime,
    });

    params.set("pickupLocation", pickupLocation.value);
    params.set("dropoffLocation", dropoffLocation.value);

    try {
        const response = await fetch("/api/trips/search?" + params);

        if (!response.ok) {
            throw new Error(await response.text());
        }

        const trips = await response.json();
        displayTrips(trips);

    } catch (error) {
        resultsCount.textContent = "0 found";
        showMessage(error.message, false);
    }
}

function displayTrips(trips) {
    tripResults.innerHTML = "";
    resultsCount.textContent = trips.length + " found";

    if (trips.length === 0) {
        tripResults.innerHTML =
            '<p class="empty-message">No rides found for your search.</p>';
        return;
    }

    trips.forEach(function (trip) {
        const card = document.createElement("div");
        card.className = "trip-card";

        const driver = document.createElement("div");
        driver.className = "driver-info";

        const avatar = document.createElement("div");
        avatar.className = "avatar";
        avatar.textContent = "👤";

        const driverText = document.createElement("div");

        const name = document.createElement("h3");
        name.textContent = trip.driverName;

        const rating = document.createElement("div");
        rating.className = "rating";
        rating.textContent = "⭐ " + trip.driverRating;

        driverText.append(name, rating);
        driver.append(avatar, driverText);

        const route = document.createElement("div");
        route.className = "trip-details";

        const from = document.createElement("p");
        from.textContent = "📍 " + trip.departureCity;

        const to = document.createElement("p");
        to.textContent = "📍 " + trip.arrivalCity;

        route.append(from, to);

        const dateInfo = document.createElement("div");
        dateInfo.className = "trip-details";

        const date = document.createElement("p");
        date.textContent = "📅 " + trip.departureTime.substring(0, 10);

        const time = document.createElement("p");
        time.textContent = "🕒 " + trip.departureTime.substring(11, 16);

        dateInfo.append(date, time);

        const seatsInfo = document.createElement("div");
        seatsInfo.className = "trip-details";

        const seats = document.createElement("p");
        seats.textContent = "👥 " + trip.availableSeats + " seats available";

        const detour = document.createElement("small");
        detour.textContent = "Detour: " + trip.detourMinutes + " min";

        seatsInfo.append(seats, detour);

        const actions = document.createElement("div");
        actions.className = "trip-actions";

        const price = document.createElement("div");
        price.className = "trip-price";
        price.textContent = trip.pricePerPerson.toFixed(2) + " €";

        const reserveButton = document.createElement("button");
        reserveButton.textContent = "Reserve";

        reserveButton.addEventListener("click", function () {
            bookTrip(trip.id, reserveButton);
        });

        actions.append(price, reserveButton);
        card.append(driver, route, dateInfo, seatsInfo, actions);
        tripResults.appendChild(card);
    });
}

async function getCsrfToken() {
    const response = await fetch("/api/auth/csrf");

    if (!response.ok) {
        throw new Error("Failed to get CSRF token");
    }

    return await response.text();
}

async function bookTrip(tripId, button) {
    button.disabled = true;
    message.textContent = "";

    try {
        const csrfToken = await getCsrfToken();
        const response = await fetch("/api/bookings?tripId=" + tripId, {
            method: "POST",
            headers: {
                "X-CSRF-TOKEN": csrfToken
            }
        });

        if (!response.ok) {
            throw new Error(await response.text());
        }

        await searchTrips();
        showMessage("Seat reserved successfully!", true);

    } catch (error) {
        showMessage(error.message, false);
    } finally {
        button.disabled = false;
    }
}

async function loadCurrentUser() {

    try {
        const response = await fetch("/api/auth/me", {
            headers: {"Accept": "application/json"}
        });

        if (!response.ok || response.redirected) {
            return;
        }

        const user = await response.json();

        username.textContent = user.name;
        username.style.display = "inline";
        loginButton.style.display = "none";
        logoutButton.style.display = "inline";

    } catch (error) {
        console.error("Failed to load user:", error);
    }
}

logoutButton.addEventListener("click", async () => {
    try {
        const csrfResponse = await fetch("/api/auth/csrf");
        if (!csrfResponse.ok) {
            throw new Error("Failed to get CSRF token");
        }

        const csrfToken = await csrfResponse.text();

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